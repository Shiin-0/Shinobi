package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageRegionHelper;
import com.hamzazengin.shinobi.village.VillageReputationService;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import com.hamzazengin.shinobi.village.VillageSenseiAnchorHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

/**
 * Senior village Sensei NPC anchored near each Great Shinobi Village's {@code MissionBoardBlock}.
 * Defends the village with its native element and zero block griefing, and provides the clean
 * {@link #onValidPlayerInteract(ServerPlayer, VillageReputationTier)} hook for Phase 4 {@code SenseiScreen}.
 */
public class VillageSenseiEntity extends PathfinderMob implements NinjaJutsuUser, ChakraWaterWalker {

    public static final int DEFAULT_HOME_RADIUS = 12;
    public static final double COMBAT_LEASH_DISTANCE = 26.0D;

    private static final EntityDataAccessor<String> DATA_VILLAGE_ID =
            SynchedEntityData.defineId(VillageSenseiEntity.class, EntityDataSerializers.STRING);

    private final NinjaJutsuCooldowns jutsuCooldowns = new NinjaJutsuCooldowns(28);
    @Nullable
    private BlockPos homePos;
    private int homeRadius = DEFAULT_HOME_RADIUS;
    private boolean villageAssigned = false;

    public VillageSenseiEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VILLAGE_ID, ShinobiVillage.KONOHA.getId());
    }

    public ShinobiVillage getVillage() {
        ShinobiVillage parsed = ShinobiVillage.byId(this.entityData.get(DATA_VILLAGE_ID));
        return parsed != null ? parsed : ShinobiVillage.KONOHA;
    }

    public void setVillage(@Nullable ShinobiVillage village) {
        ShinobiVillage resolved = village != null ? village : ShinobiVillage.KONOHA;
        this.entityData.set(DATA_VILLAGE_ID, resolved.getId());
        this.villageAssigned = true;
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
        this.homeRadius = Math.max(6, Math.min(32, radius));
    }

    @Override
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity.shinobi.village_sensei." + this.getVillage().getId());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 110.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 7.5D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new NinjaJutsuAttackGoal<>(this,
                () -> NinjaJutsuProfile.senseiPreset(this.getVillage().getId())));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, false));
        this.goalSelector.addGoal(4, new VillageNpcRoutineGoals.ReturnToHomeGoal(
                this, this::getHomePos, this::getHomeRadius, 1.05D));
        this.goalSelector.addGoal(5, new VillageNpcRoutineGoals.NinjaTrainingDummyGoal(this));
        this.goalSelector.addGoal(6, new VillageNpcRoutineGoals.NinjaNightPatrolGoal(
                this, this::getHomePos));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.85D));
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
                        && VillageReputationService.getTier(player, this.getVillage()).isHostile()));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                (target, serverLevel) -> !(target instanceof RogueNinjaEntity) && !(target instanceof AkatsukiNinjaEntity)));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        ShinobiWaterWalkNavigation nav = new ShinobiWaterWalkNavigation(this, level);
        nav.setCanOpenDoors(true);
        return nav;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof VillageSenseiEntity
                || target instanceof VillageNinjaEntity
                || target instanceof ShinobiVillagerEntity
                || target instanceof ShadowCloneEntity) {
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
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
        if (!this.villageAssigned) {
            ShinobiVillage resolved = null;
            if (level instanceof ServerLevel sl) {
                resolved = VillageRegionHelper.findVillageAt(sl, this.blockPosition());
            }
            if (resolved == null) {
                resolved = ShinobiVillage.fromVillageType(VillageNinjaEntity.VillageType.fromBiome(level.getBiome(this.blockPosition())));
            }
            this.setVillage(resolved);
        }
        if (this.homePos == null) {
            this.setHomePos(this.blockPosition());
        }
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ShinobiItems.ANBU_TANTO.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.setDropChance(EquipmentSlot.HEAD, 0.0F);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        this.setPersistenceRequired();
        return data;
    }

    @Override
    public void tick() {
        super.tick();
        ShinobiWaterWalkHelper.tickWaterWalk(this);
        if (!this.level().isClientSide()) {
            this.jutsuCooldowns.tick();
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.homePos != null && this.getTarget() != null) {
            double leashSqr = COMBAT_LEASH_DISTANCE * COMBAT_LEASH_DISTANCE;
            if (this.blockPosition().distSqr(this.homePos) > leashSqr) {
                this.setTarget(null);
                this.getNavigation().moveTo(
                        this.homePos.getX() + 0.5D,
                        this.homePos.getY(),
                        this.homePos.getZ() + 0.5D,
                        1.1D
                );
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.isAlive() && !player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (!this.villageAssigned) {
                    ShinobiVillage regionVillage = VillageRegionHelper.findVillageAt(serverPlayer.level(), this.blockPosition());
                    if (regionVillage != null) {
                        this.setVillage(regionVillage);
                    }
                }
                ShinobiVillage village = this.getVillage();
                VillageReputationTier tier = VillageReputationService.getTier(serverPlayer, village);
                if (tier.isHostile()) {
                    serverPlayer.sendSystemMessage(Component.translatable(
                            "shinobi.sensei.hostile_refusal",
                            Component.translatable(village.getTranslationKey())
                    ).withStyle(ChatFormatting.RED));
                    return InteractionResult.SUCCESS_SERVER;
                }
                this.onValidPlayerInteract(serverPlayer, tier);
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /**
     * Clean interaction hook for Phase 4 ({@code SenseiScreen}).
     * Phase 3 displays the Sensei's village, current standing, and elemental specialty.
     */
    protected void onValidPlayerInteract(ServerPlayer player, VillageReputationTier tier) {
        ShinobiVillage village = this.getVillage();
        int repScore = VillageReputationService.getScore(player, village);
        com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket.sendRefresh(
                player, this, village, repScore, "", false);
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel serverLevel) {
            VillageSenseiAnchorHelper.recordSenseiDeath(this.getVillage(), serverLevel.getGameTime());
        }
        super.die(source);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("VillageId", this.getVillage().getId());
        output.putBoolean("VillageAssigned", this.villageAssigned);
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
        String savedVillage = input.getStringOr("VillageId", "");
        ShinobiVillage parsed = ShinobiVillage.byId(savedVillage);
        if (parsed != null) {
            this.setVillage(parsed);
        }
        this.villageAssigned = input.getBooleanOr("VillageAssigned", parsed != null);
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
}
