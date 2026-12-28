package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Village-specific civilian merchant NPC for each of the Five Great Nations
 * (Konoha, Suna, Kiri, Kumo, Iwa). Provides thematic shinobi equipment and scroll trades.
 */
public class ShinobiVillagerEntity extends PathfinderMob implements Merchant {

    public static final long RESTOCK_INTERVAL_TICKS = 12000L;
    public static final int DEFAULT_HOME_RADIUS = 36;
    public static final double GUARD_ALERT_RADIUS = 28.0D;

    public enum VillagerRole {
        SUPPLIER("supplier"),
        ARTISAN("artisan"),
        CIVILIAN("civilian");

        private final String id;

        VillagerRole(String id) {
            this.id = id;
        }

        public String getId() {
            return this.id;
        }

        public static VillagerRole fromId(@Nullable String raw) {
            if (raw != null) {
                String lower = raw.toLowerCase(java.util.Locale.ROOT);
                for (VillagerRole role : values()) {
                    if (role.id.equals(lower)) {
                        return role;
                    }
                }
            }
            return CIVILIAN;
        }

        public static VillagerRole fromUuid(@Nullable java.util.UUID uuid) {
            if (uuid == null) {
                return CIVILIAN;
            }
            int bucket = Math.floorMod(uuid.hashCode(), 10);
            if (bucket < 3) {
                return SUPPLIER;
            }
            if (bucket < 6) {
                return ARTISAN;
            }
            return CIVILIAN;
        }
    }

    private static final EntityDataAccessor<String> DATA_VILLAGE_TYPE =
            SynchedEntityData.defineId(ShinobiVillagerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_ROLE =
            SynchedEntityData.defineId(ShinobiVillagerEntity.class, EntityDataSerializers.STRING);

    private final VillageNinjaEntity.VillageType fixedVillageType;
    @Nullable
    private Player tradingPlayer;
    @Nullable
    private MerchantOffers offers;
    private int villagerXp = 0;
    private long lastRestockGameTime = -1L;
    @Nullable
    private net.minecraft.core.BlockPos homePos;
    private int homeRadius = DEFAULT_HOME_RADIUS;
    private boolean roleAssigned = false;

    public ShinobiVillagerEntity(EntityType<? extends PathfinderMob> type, Level level,
                                 VillageNinjaEntity.VillageType villageType) {
        super(type, level);
        this.fixedVillageType = villageType != null ? villageType : VillageNinjaEntity.VillageType.KONOHA;
        this.setVillageType(this.fixedVillageType);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VILLAGE_TYPE, VillageNinjaEntity.VillageType.KONOHA.getId());
        builder.define(DATA_ROLE, VillagerRole.CIVILIAN.getId());
    }

    public VillageNinjaEntity.VillageType getVillageType() {
        return VillageNinjaEntity.VillageType.fromId(this.entityData.get(DATA_VILLAGE_TYPE));
    }

    public void setVillageType(VillageNinjaEntity.VillageType type) {
        VillageNinjaEntity.VillageType resolved = type != null ? type : this.fixedVillageType;
        this.entityData.set(DATA_VILLAGE_TYPE, resolved.getId());
    }

    public VillagerRole getRole() {
        return VillagerRole.fromId(this.entityData.get(DATA_ROLE));
    }

    public void setRole(VillagerRole role) {
        VillagerRole resolved = role != null ? role : VillagerRole.CIVILIAN;
        this.entityData.set(DATA_ROLE, resolved.getId());
        this.roleAssigned = true;
    }

    @Nullable
    public net.minecraft.core.BlockPos getHomePos() {
        return this.homePos;
    }

    public void setHomePos(@Nullable net.minecraft.core.BlockPos pos) {
        this.homePos = pos != null ? pos.immutable() : null;
    }

    public int getHomeRadius() {
        return this.homeRadius;
    }

    public void setHomeRadius(int radius) {
        this.homeRadius = Math.max(8, Math.min(96, radius));
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav =
                new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this, level);
        nav.setCanOpenDoors(true);
        return nav;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.35D));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, RogueNinjaEntity.class, 10.0F, 1.15D, 1.35D));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, AkatsukiNinjaEntity.class, 10.0F, 1.15D, 1.35D));
        this.goalSelector.addGoal(3, new com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals.VillagerNightShelterGoal(
                this, this::getHomePos, 1.05D));
        this.goalSelector.addGoal(4, new com.hamzazengin.shinobi.entity.ai.VillageNpcRoutineGoals.ReturnToHomeGoal(
                this, this::getHomePos, this::getHomeRadius, 0.95D));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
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
        this.setVillageType(this.fixedVillageType);
        if (!this.roleAssigned) {
            this.setRole(VillagerRole.fromUuid(this.getUUID()));
        }
        if (this.homePos == null) {
            this.setHomePos(this.blockPosition());
        }
        this.offers = buildRoleOffers(this.getRole(), this.fixedVillageType,
                com.hamzazengin.shinobi.village.VillageReputationTier.OUTSIDER);
        this.setPersistenceRequired();
        return data;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean damaged = super.hurtServer(level, source, amount);
        if (damaged && source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker && attacker != this) {
            alertNearbyGuards(level, attacker);
        }
        return damaged;
    }

    private void alertNearbyGuards(ServerLevel level, net.minecraft.world.entity.LivingEntity attacker) {
        if (attacker instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        if (attacker instanceof VillageNinjaEntity || attacker instanceof ShinobiVillagerEntity) {
            return;
        }
        if (com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(this, attacker)) {
            return;
        }
        net.minecraft.world.phys.AABB searchBox = this.getBoundingBox().inflate(GUARD_ALERT_RADIUS);
        for (VillageNinjaEntity guard : level.getEntitiesOfClass(VillageNinjaEntity.class, searchBox)) {
            if (!guard.isAlive()) {
                continue;
            }
            if (guard.getVillageType() == this.getVillageType() || guard.getTarget() == null) {
                guard.setTarget(attacker);
            }
        }
        com.hamzazengin.shinobi.village.ShinobiVillage myVillage =
                com.hamzazengin.shinobi.village.ShinobiVillage.fromVillageType(this.getVillageType());
        for (VillageSenseiEntity sensei : level.getEntitiesOfClass(VillageSenseiEntity.class, searchBox)) {
            if (!sensei.isAlive()) {
                continue;
            }
            if (sensei.getVillage() == myVillage || sensei.getTarget() == null) {
                sensei.setTarget(attacker);
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.tradingPlayer != null && (!this.tradingPlayer.isAlive()
                || this.tradingPlayer.isRemoved()
                || this.distanceToSqr(this.tradingPlayer) > 64.0D)) {
            this.setTradingPlayer(null);
        }
        if (this.isAlive() && this.getTradingPlayer() == null && !player.isSecondaryUseActive()) {
            if (!this.level().isClientSide()) {
                if (!this.roleAssigned) {
                    this.setRole(VillagerRole.fromUuid(this.getUUID()));
                }
                com.hamzazengin.shinobi.village.ShinobiVillage village =
                        com.hamzazengin.shinobi.village.ShinobiVillage.fromVillageType(this.getVillageType());
                com.hamzazengin.shinobi.village.VillageReputationTier tier =
                        com.hamzazengin.shinobi.village.VillageReputationService.getTier(player, village);
                if (tier.isHostile()) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                            "shinobi.villager.trade_refused",
                            net.minecraft.network.chat.Component.translatable(village.getTranslationKey())
                    ).withStyle(net.minecraft.ChatFormatting.RED));
                    return InteractionResult.SUCCESS_SERVER;
                }
                if (this.getRole() == VillagerRole.CIVILIAN) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                            "shinobi.villager.civilian_tip",
                            net.minecraft.network.chat.Component.translatable(village.getTranslationKey()),
                            net.minecraft.network.chat.Component.translatable(tier.getTranslationKey())
                    ).withStyle(net.minecraft.ChatFormatting.GRAY));
                    return InteractionResult.SUCCESS_SERVER;
                }
                MerchantOffers dynamicOffers = buildRoleOffers(this.getRole(), this.getVillageType(), tier);
                if (!dynamicOffers.isEmpty()) {
                    this.offers = dynamicOffers;
                }
                this.setTradingPlayer(player);
                this.openTradingScreen(player, net.minecraft.network.chat.Component.translatable(
                        "shinobi.villager.role." + this.getRole().getId()), 1);
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    public static MerchantOffers buildRoleOffers(VillagerRole role,
                                                 VillageNinjaEntity.VillageType villageType,
                                                 com.hamzazengin.shinobi.village.VillageReputationTier tier) {
        if (role == VillagerRole.CIVILIAN) {
            return new MerchantOffers();
        }
        MerchantOffers loaded = com.hamzazengin.shinobi.village.VillagerTradeDataManager.buildOffers(role, villageType, tier);
        if (!loaded.isEmpty()) {
            return loaded;
        }
        return buildVillageOffers(villageType);
    }

    @Override
    public void die(DamageSource source) {
        this.setTradingPlayer(null);
        super.die(source);
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        this.tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return this.tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (this.offers == null) {
            this.offers = buildVillageOffers(this.getVillageType());
        }
        return this.offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        this.villagerXp += offer.getXp();
        this.ambientSoundTime = -this.getAmbientSoundInterval();
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
        if (!this.level().isClientSide() && this.ambientSoundTime > -this.getAmbientSoundInterval() + 20) {
            this.ambientSoundTime = -this.getAmbientSoundInterval();
            this.playSound(this.getNotifyTradeSound(), this.getSoundVolume(), this.getVoicePitch());
        }
    }

    @Override
    public int getVillagerXp() {
        return this.villagerXp;
    }

    @Override
    public void overrideXp(int xp) {
        this.villagerXp = xp;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.getTradingPlayer() != null ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public boolean isClientSide() {
        return this.level().isClientSide();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.getTradingPlayer() == player && this.isAlive() && player.distanceToSqr(this) <= 64.0D;
    }

    @Override
    public boolean canRestock() {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("VillageType", this.getVillageType().getId());
        output.putString("VillagerRole", this.getRole().getId());
        output.putBoolean("RoleAssigned", this.roleAssigned);
        if (this.homePos != null) {
            output.putBoolean("HasHomePos", true);
            output.putInt("HomeX", this.homePos.getX());
            output.putInt("HomeY", this.homePos.getY());
            output.putInt("HomeZ", this.homePos.getZ());
        }
        output.putInt("HomeRadius", this.homeRadius);
        output.putInt("VillagerXp", this.villagerXp);
        output.putLong("LastRestockGameTime", this.lastRestockGameTime);
        if (this.offers != null && !this.offers.isEmpty()) {
            output.store("Offers", MerchantOffers.CODEC, this.offers);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVillageType(VillageNinjaEntity.VillageType.fromId(
                input.getStringOr("VillageType", this.fixedVillageType.getId())));
        boolean hadRole = input.getBooleanOr("RoleAssigned", false);
        String savedRole = input.getStringOr("VillagerRole", "");
        if (hadRole || !savedRole.isBlank()) {
            this.setRole(VillagerRole.fromId(savedRole));
        } else {
            this.setRole(VillagerRole.fromUuid(this.getUUID()));
        }
        if (input.getBooleanOr("HasHomePos", false)) {
            this.setHomePos(new net.minecraft.core.BlockPos(
                    input.getIntOr("HomeX", this.blockPosition().getX()),
                    input.getIntOr("HomeY", this.blockPosition().getY()),
                    input.getIntOr("HomeZ", this.blockPosition().getZ())
            ));
        } else {
            this.setHomePos(this.blockPosition());
        }
        this.setHomeRadius(input.getIntOr("HomeRadius", DEFAULT_HOME_RADIUS));
        this.villagerXp = input.getIntOr("VillagerXp", 0);
        this.lastRestockGameTime = input.getLongOr("LastRestockGameTime", -1L);
        input.read("Offers", MerchantOffers.CODEC).ifPresent(loaded -> this.offers = loaded);
    }

    public static boolean shouldRestock(long currentGameTime, long lastRestockGameTime) {
        if (lastRestockGameTime < 0L || currentGameTime < lastRestockGameTime) {
            return false;
        }
        return (currentGameTime - lastRestockGameTime) >= RESTOCK_INTERVAL_TICKS;
    }

    public long getLastRestockGameTime() {
        return this.lastRestockGameTime;
    }

    public boolean restockIfDue(long currentGameTime) {
        if (this.lastRestockGameTime < 0L || currentGameTime < this.lastRestockGameTime) {
            this.lastRestockGameTime = currentGameTime;
            return false;
        }
        if (!shouldRestock(currentGameTime, this.lastRestockGameTime)) {
            return false;
        }
        boolean anyUsed = false;
        if (this.offers != null) {
            for (MerchantOffer offer : this.offers) {
                if (offer.getUses() > 0 || offer.isOutOfStock()) {
                    anyUsed = true;
                }
                offer.resetUses();
            }
        }
        this.lastRestockGameTime = currentGameTime;
        if (anyUsed && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 1.4D, this.getZ(),
                    6, 0.3D, 0.3D, 0.3D, 0.02D);
            this.playSound(SoundEvents.VILLAGER_YES, this.getSoundVolume(), this.getVoicePitch());
        }
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tradingPlayer != null && (!this.tradingPlayer.isAlive() || this.tradingPlayer.distanceToSqr(this) > 64.0D)) {
            this.setTradingPlayer(null);
        }
        this.restockIfDue(level.getGameTime());
    }

    public static java.util.List<String> getVillageSpecialtyItemIds(VillageNinjaEntity.VillageType type) {
        VillageNinjaEntity.VillageType village = type != null ? type : VillageNinjaEntity.VillageType.KONOHA;
        return switch (village) {
            case KONOHA -> java.util.List.of("ichiraku_ramen", "headband_leaf", "scroll_shadow_clone");
            case SUNA -> java.util.List.of("senbon", "headband_sand", "fuma_shuriken");
            case KIRI -> java.util.List.of("headband_mist", "anbu_tanto", "scroll_water_dragon");
            case KUMO -> java.util.List.of("headband_cloud", "anbu_tanto", "scroll_chidori_stream");
            case IWA -> java.util.List.of("headband_rock", "chakra_metal", "scroll_stone_spikes");
        };
    }

    public static MerchantOffers buildVillageOffers(VillageNinjaEntity.VillageType type) {
        MerchantOffers list = new MerchantOffers();
        VillageNinjaEntity.VillageType village = type != null ? type : VillageNinjaEntity.VillageType.KONOHA;

        // Shared shinobi supply trades
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 6), Optional.empty(),
                new ItemStack(ShinobiItems.KUNAI.get(), 8), 16, 2, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 5), Optional.empty(),
                new ItemStack(ShinobiItems.SHURIKEN.get(), 8), 16, 2, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 12), Optional.empty(),
                new ItemStack(ShinobiItems.EXPLOSIVE_KUNAI.get(), 4), 10, 4, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 8), Optional.empty(),
                new ItemStack(ShinobiItems.SMOKE_BOMB.get(), 4), 12, 3, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), Optional.empty(),
                new ItemStack(ShinobiItems.MILITARY_RATIONS_PILL.get(), 2), 12, 3, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), Optional.empty(),
                new ItemStack(ShinobiItems.CHAKRA_PAPER.get(), 1), 12, 3, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 16), Optional.empty(),
                new ItemStack(ShinobiItems.BINGO_BOOK.get(), 1), 6, 8, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 18),
                Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 2)),
                new ItemStack(ShinobiItems.SEALED_AMMO_SCROLL.get(), 1), 6, 8, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 24),
                Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 3)),
                new ItemStack(ShinobiItems.BLANK_JUTSU_SCROLL.get(), 1), 6, 10, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14),
                Optional.of(new ItemCost(Items.COMPASS, 1)),
                new ItemStack(ShinobiItems.SHINOBI_TRACKER_SCROLL.get(), 1), 8, 6, 0.05F));
        list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 28),
                Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 4)),
                new ItemStack(ShinobiItems.SUMMONING_CONTRACT_SCROLL.get(), 1), 4, 12, 0.05F));

        // Village-unique specialty offers
        switch (village) {
            case KONOHA -> {
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3), Optional.empty(),
                        new ItemStack(ShinobiItems.ICHIRAKU_RAMEN.get(), 2), 16, 2, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.empty(),
                        new ItemStack(ShinobiItems.HEADBAND_LEAF.get(), 1), 8, 5, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 34),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 4)),
                        new ItemStack(ShinobiItems.SCROLL_SHADOW_CLONE.get(), 1), 3, 15, 0.05F));
            }
            case SUNA -> {
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), Optional.empty(),
                        new ItemStack(ShinobiItems.SENBON.get(), 12), 16, 2, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.empty(),
                        new ItemStack(ShinobiItems.HEADBAND_SAND.get(), 1), 8, 5, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 30),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 4)),
                        new ItemStack(ShinobiItems.FUMA_SHURIKEN.get(), 1), 4, 12, 0.05F));
            }
            case KIRI -> {
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.empty(),
                        new ItemStack(ShinobiItems.HEADBAND_MIST.get(), 1), 8, 5, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 26),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 2)),
                        new ItemStack(ShinobiItems.ANBU_TANTO.get(), 1), 4, 10, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 42),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 6)),
                        new ItemStack(ShinobiItems.SCROLL_WATER_DRAGON.get(), 1), 3, 18, 0.05F));
            }
            case KUMO -> {
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.empty(),
                        new ItemStack(ShinobiItems.HEADBAND_CLOUD.get(), 1), 8, 5, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 28),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 3)),
                        new ItemStack(ShinobiItems.ANBU_TANTO.get(), 1), 4, 12, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 42),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 6)),
                        new ItemStack(ShinobiItems.SCROLL_CHIDORI_STREAM.get(), 1), 3, 18, 0.05F));
            }
            case IWA -> {
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 14), Optional.empty(),
                        new ItemStack(ShinobiItems.HEADBAND_ROCK.get(), 1), 8, 5, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), Optional.empty(),
                        new ItemStack(ShinobiItems.CHAKRA_METAL.get(), 2), 12, 4, 0.05F));
                list.add(new MerchantOffer(new ItemCost(Items.EMERALD, 42),
                        Optional.of(new ItemCost(ShinobiItems.CHAKRA_METAL.get(), 6)),
                        new ItemStack(ShinobiItems.SCROLL_STONE_SPIKES.get(), 1), 3, 18, 0.05F));
            }
        }
        return list;
    }
}
