package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.projectile.KunaiEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Village Guard Shinobi (Konoha, Suna, Kiri, Kumo, Iwa)
 * Neutral to peaceful players, defends villages from Rogue Ninjas, Akatsuki, and hostile monsters.
 * Uses village-specific headband, Jonin flak vest, and elemental jutsu AI profile.
 */
public class VillageNinjaEntity extends PathfinderMob implements NinjaJutsuUser, com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker {

    public enum VillageType {
        KONOHA("konoha"),
        SUNA("suna"),
        KIRI("kiri"),
        KUMO("kumo"),
        IWA("iwa");

        private final String id;

        VillageType(String id) {
            this.id = id;
        }

        public String getId() {
            return this.id;
        }

        public static VillageType fromId(String id) {
            if (id != null) {
                String lower = id.toLowerCase(Locale.ROOT);
                for (VillageType type : values()) {
                    if (type.id.equals(lower)) {
                        return type;
                    }
                }
            }
            return KONOHA;
        }

        public static VillageType fromBiome(@Nullable Holder<Biome> biomeHolder) {
            if (biomeHolder != null) {
                if (biomeHolder.is(net.minecraft.tags.BiomeTags.IS_BADLANDS)) {
                    return SUNA;
                }
                if (biomeHolder.is(net.minecraft.tags.BiomeTags.IS_OCEAN)
                        || biomeHolder.is(net.minecraft.tags.BiomeTags.IS_RIVER)
                        || biomeHolder.is(net.minecraft.tags.BiomeTags.IS_BEACH)) {
                    return KIRI;
                }
                if (biomeHolder.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN)) {
                    return KUMO;
                }
                if (biomeHolder.is(net.minecraft.tags.BiomeTags.IS_HILL)
                        || biomeHolder.is(net.minecraft.tags.BiomeTags.IS_SAVANNA)) {
                    return IWA;
                }
                String biomePath = biomeHolder.unwrapKey().map(k -> k.identifier().getPath()).orElse("plains");
                return fromBiomePath(biomePath);
            }
            return KONOHA;
        }

        public static VillageType fromBiomePath(String biomePath) {
            if (biomePath == null) {
                return KONOHA;
            }
            String lower = biomePath.toLowerCase(Locale.ROOT);
            if (lower.contains("desert") || lower.contains("badlands")) {
                return SUNA;
            }
            if (lower.contains("ocean") || lower.contains("river") || lower.contains("swamp") || lower.contains("beach") || lower.contains("mangrove")) {
                return KIRI;
            }
            if (lower.contains("jagged") || lower.contains("frozen") || lower.contains("stony_peaks") || lower.contains("windswept")) {
                return KUMO;
            }
            if (lower.contains("mountain") || lower.contains("hill") || lower.contains("savanna") || lower.contains("dripstone")) {
                return IWA;
            }
            return KONOHA;
        }
    }

    public static final int DEFAULT_HOME_RADIUS = 48;

    public enum NinjaRankVariant {
        CHUNIN("chunin"),
        JONIN("jonin");

        private final String id;

        NinjaRankVariant(String id) {
            this.id = id;
        }

        public String getId() {
            return this.id;
        }

        public boolean isJonin() {
            return this == JONIN;
        }

        public static NinjaRankVariant fromId(@Nullable String raw) {
            if (raw != null && "jonin".equalsIgnoreCase(raw.trim())) {
                return JONIN;
            }
            return CHUNIN;
        }

        public static NinjaRankVariant fromUuid(@Nullable java.util.UUID uuid) {
            if (uuid == null) {
                return CHUNIN;
            }
            return Math.floorMod(uuid.hashCode(), 4) == 0 ? JONIN : CHUNIN;
        }
    }

    private static final EntityDataAccessor<String> DATA_VILLAGE_TYPE =
            SynchedEntityData.defineId(VillageNinjaEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_RANK_VARIANT =
            SynchedEntityData.defineId(VillageNinjaEntity.class, EntityDataSerializers.STRING);

    private final NinjaJutsuCooldowns jutsuCooldowns = new NinjaJutsuCooldowns(45);
    private int kunaiCooldown = 40;
    @Nullable
    private final VillageType fixedVillageType;
    @Nullable
    private BlockPos homePos;
    private int homeRadius = DEFAULT_HOME_RADIUS;
    private boolean rankAssigned = false;

    public VillageNinjaEntity(EntityType<? extends PathfinderMob> type, Level level) {
        this(type, level, null);
    }

    public VillageNinjaEntity(EntityType<? extends PathfinderMob> type, Level level, @Nullable VillageType fixedVillageType) {
        super(type, level);
        this.xpReward = 18;
        this.fixedVillageType = fixedVillageType;
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
        if (fixedVillageType != null) {
            this.setVillageType(fixedVillageType);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VILLAGE_TYPE, VillageType.KONOHA.getId());
        builder.define(DATA_RANK_VARIANT, NinjaRankVariant.CHUNIN.getId());
    }

    public VillageType getVillageType() {
        return this.fixedVillageType != null ? this.fixedVillageType : VillageType.fromId(this.entityData.get(DATA_VILLAGE_TYPE));
    }

    public void setVillageType(VillageType type) {
        VillageType resolved = this.fixedVillageType != null ? this.fixedVillageType : (type != null ? type : VillageType.KONOHA);
        this.entityData.set(DATA_VILLAGE_TYPE, resolved.getId());
    }

    public NinjaRankVariant getRankVariant() {
        return NinjaRankVariant.fromId(this.entityData.get(DATA_RANK_VARIANT));
    }

    public boolean isJonin() {
        return getRankVariant().isJonin();
    }

    public void setRankVariant(NinjaRankVariant rank) {
        NinjaRankVariant resolved = rank != null ? rank : NinjaRankVariant.CHUNIN;
        this.entityData.set(DATA_RANK_VARIANT, resolved.getId());
        this.rankAssigned = true;
        applyRankStats(resolved);
    }

    private void applyRankStats(NinjaRankVariant rank) {
        boolean jonin = rank.isJonin();
        var maxHp = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(jonin ? 75.0D : 60.0D);
            if (this.getHealth() > this.getMaxHealth()) {
                this.setHealth(this.getMaxHealth());
            }
        }
        var armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(jonin ? 8.0D : 6.0D);
        }
        var attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(jonin ? 8.0D : 6.5D);
        }
        this.xpReward = jonin ? 24 : 18;
    }

    @Nullable
    public BlockPos getHomePos() {
        return this.homePos;
    }

    public void setHomePos(@Nullable BlockPos pos) {
        this.homePos = pos != null ? pos.immutable() : null;
    }

    public int getHomeRadius() {
        return this.homeRadius;
    }

    public void setHomeRadius(int radius) {
        this.homeRadius = Math.max(12, Math.min(96, radius));
    }

    @Override
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 6.5D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new NinjaJutsuAttackGoal<>(this,
                () -> NinjaJutsuProfile.villagePreset(this.getVillageType().getId(), this.isJonin())));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25D, false));
        this.goalSelector.addGoal(4, new com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals.ReturnToHomeGoal(
                this, this::getHomePos, this::getHomeRadius, 1.05D));
        this.goalSelector.addGoal(5, new com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals.NinjaTrainingDummyGoal(this));
        this.goalSelector.addGoal(6, new com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals.NinjaNightPatrolGoal(
                this, this::getHomePos));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false,
                (target, serverLevel) -> com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseRaider(target)
                        && target.blockPosition().distSqr(this.blockPosition())
                        <= com.hamzazengin.shinobi.village.VillageDefenseManager.GUARD_ASSIST_RANGE
                        * com.hamzazengin.shinobi.village.VillageDefenseManager.GUARD_ASSIST_RANGE));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AkatsukiNinjaEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RogueNinjaEntity.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (target, serverLevel) -> target instanceof Player player
                        && !player.isCreative()
                        && !player.isSpectator()
                        && com.hamzazengin.shinobi.village.VillageReputationService.getTier(
                                player,
                                com.hamzazengin.shinobi.village.ShinobiVillage.fromVillageType(this.getVillageType())
                        ).isHostile()));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                (target, serverLevel) -> !(target instanceof RogueNinjaEntity) && !(target instanceof AkatsukiNinjaEntity)));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof VillageNinjaEntity || target instanceof ShinobiVillagerEntity || target instanceof ShadowCloneEntity) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                        @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
        VillageType resolved;
        if (this.fixedVillageType != null) {
            resolved = this.fixedVillageType;
        } else {
            BlockPos pos = this.blockPosition();
            Holder<Biome> biomeHolder = level.getBiome(pos);
            resolved = VillageType.fromBiome(biomeHolder);
        }
        this.setVillageType(resolved);
        if (!this.rankAssigned) {
            this.setRankVariant(NinjaRankVariant.fromUuid(this.getUUID()));
        }
        if (this.homePos == null) {
            this.setHomePos(this.blockPosition());
        }
        this.equipForVillage(resolved, level.getRandom());
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
        return data;
    }

    public void equipForVillage(VillageType type, RandomSource random) {
        Item headband = switch (type) {
            case SUNA -> ShinobiItems.HEADBAND_SAND.get();
            case KIRI -> ShinobiItems.HEADBAND_MIST.get();
            case KUMO -> ShinobiItems.HEADBAND_CLOUD.get();
            case IWA -> ShinobiItems.HEADBAND_ROCK.get();
            case KONOHA -> ShinobiItems.HEADBAND_LEAF.get();
        };
        Item vest = switch (type) {
            case SUNA -> ShinobiItems.SAND_JONIN_VEST.get();
            case KIRI -> ShinobiItems.MIST_JONIN_VEST.get();
            case KUMO -> ShinobiItems.CLOUD_JONIN_VEST.get();
            case IWA -> ShinobiItems.ROCK_JONIN_VEST.get();
            case KONOHA -> ShinobiItems.JONIN_VEST.get();
        };
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(headband));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(vest));
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);

        if (this.isJonin()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ShinobiItems.ANBU_TANTO.get()));
        } else {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(
                    random.nextBoolean() ? ShinobiItems.KUNAI.get() : ShinobiItems.SHURIKEN.get()));
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static boolean shouldEquipDefaultGear(boolean mainHandEmpty, boolean chestEmpty, boolean headEmpty) {
        return mainHandEmpty && chestEmpty && headEmpty;
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        var nav = new com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation(this, level);
        nav.setCanOpenDoors(true);
        return nav;
    }

    @Override
    public void tick() {
        super.tick();
        com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.tickWaterWalk(this);
        if (!this.level().isClientSide()) {
            if (this.tickCount == 1 && shouldEquipDefaultGear(
                    this.getMainHandItem().isEmpty(),
                    this.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),
                    this.getItemBySlot(EquipmentSlot.HEAD).isEmpty())) {
                this.equipForVillage(this.getVillageType(), this.random);
            }
            this.jutsuCooldowns.tick();
            if (this.kunaiCooldown > 0) {
                this.kunaiCooldown--;
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
                double distSqr = this.distanceToSqr(target);
                if (distSqr >= 25.0D && distSqr <= 100.0D && this.kunaiCooldown <= 0 && this.hasLineOfSight(target)) {
                    throwKunaiAtTarget(target);
                    this.kunaiCooldown = 50 + this.random.nextInt(25);
                }
            }
        }
    }

    private void throwKunaiAtTarget(LivingEntity target) {
        KunaiEntity kunai = new KunaiEntity(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333333333333333D) - kunai.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        kunai.shoot(dx, dy + horiz * 0.15D, dz, 2.25F, 3.5F);
        kunai.setBaseDamage(3.5D);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.2F);
        this.level().addFreshEntity(kunai);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("VillageType", this.getVillageType().getId());
        output.putString("NinjaRankVariant", this.getRankVariant().getId());
        output.putBoolean("RankAssigned", this.rankAssigned);
        if (this.homePos != null) {
            output.putBoolean("HasHomePos", true);
            output.putInt("HomeX", this.homePos.getX());
            output.putInt("HomeY", this.homePos.getY());
            output.putInt("HomeZ", this.homePos.getZ());
        }
        output.putInt("HomeRadius", this.homeRadius);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVillageType(VillageType.fromId(input.getStringOr("VillageType", VillageType.KONOHA.getId())));
        boolean hadRank = input.getBooleanOr("RankAssigned", false);
        String savedRank = input.getStringOr("NinjaRankVariant", "");
        if (hadRank || !savedRank.isBlank()) {
            this.setRankVariant(NinjaRankVariant.fromId(savedRank));
        } else {
            this.setRankVariant(NinjaRankVariant.fromUuid(this.getUUID()));
        }
        if (input.getBooleanOr("HasHomePos", false)) {
            this.setHomePos(new BlockPos(
                    input.getIntOr("HomeX", this.blockPosition().getX()),
                    input.getIntOr("HomeY", this.blockPosition().getY()),
                    input.getIntOr("HomeZ", this.blockPosition().getZ())
            ));
        } else {
            this.setHomePos(this.blockPosition());
        }
        this.setHomeRadius(input.getIntOr("HomeRadius", DEFAULT_HOME_RADIUS));
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel serverLevel, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(serverLevel, source, recentlyHit);
        this.spawnAtLocation(serverLevel, new ItemStack(ShinobiItems.KUNAI.get(), 1 + this.random.nextInt(3)));
        if (this.random.nextFloat() < 0.35F) {
            this.spawnAtLocation(serverLevel, new ItemStack(ShinobiItems.CHAKRA_METAL.get(), 1));
        }
        if (this.random.nextFloat() < 0.20F) {
            this.spawnAtLocation(serverLevel, new ItemStack(ShinobiItems.MILITARY_RATIONS_PILL.get(), 1));
        }
    }
}
