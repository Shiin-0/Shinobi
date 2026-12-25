package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.registries.NarutoRegistries;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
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
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Uchiha Guardian Boss (Uchiha Shrine Guardian).
 * Waits peacefully inside the Grand Uchiha Shrine until challenged via right-click or attack.
 * Delegates phase transitions/effects to {@link UchihaBossPhaseHelper} and special attack execution
 * to {@link UchihaBossAttackHelper}.
 * Entity drops are defined in {@code data/shinobi/loot_table/entities/uchiha_boss.json}.
 */
public class UchihaGuardianBossEntity extends PathfinderMob implements NinjaJutsuUser, ChakraWaterWalker {

    public static final Identifier SHARINGAN_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
    public static final double BOSS_PARTICIPATION_RADIUS = 32.0D;
    public static final int SHARINGAN_MASTERY_BONUS = 150;
    public static final int SUSANOO_STAGE_NONE = 0;
    public static final int SUSANOO_STAGE_RIBCAGE = 1;
    public static final int SUSANOO_STAGE_ARMORED = 2;
    public static final float RIBCAGE_HP_THRESHOLD = 0.75F;
    public static final float ARMORED_HP_THRESHOLD = 0.40F;
    public static final float PHASE_ONE_DAMAGE_REDUCTION = 0.25F;
    public static final float PHASE_TWO_DAMAGE_REDUCTION = 0.40F;

    public static final int AMATERASU_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.AMATERASU_BURST.getDefaultWindupTicks();
    public static final int SUSANOO_SLASH_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.SUSANOO_SLASH.getDefaultWindupTicks();
    public static final int SUSANOO_SHOCKWAVE_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.SUSANOO_SHOCKWAVE.getDefaultWindupTicks();
    public static final int CHAKRA_DASH_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.CHAKRA_DASH.getDefaultWindupTicks();

    private static final EntityDataAccessor<Boolean> DATA_DUEL_ACTIVE =
            SynchedEntityData.defineId(UchihaGuardianBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SUSANOO_STAGE =
            SynchedEntityData.defineId(UchihaGuardianBossEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            Component.translatable("entity.shinobi.uchiha_boss"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private final Set<ServerPlayer> trackingPlayers = new HashSet<>();
    private final Set<UUID> participantUuids = new HashSet<>();
    private final NinjaJutsuCooldowns jutsuCooldowns = new NinjaJutsuCooldowns(32);

    private int dashCooldown = 55;
    private int amaterasuCooldown = 85;
    private int susanooSlashCooldown = 70;
    private int shockwaveCooldown = 120;
    private boolean duelActive = false;
    private int susanooStage = SUSANOO_STAGE_NONE;
    private boolean pendingPhase2Shockwave = false;

    private BossTelegraphHelper.TelegraphType activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
    private int telegraphTicksRemaining = 0;
    private int telegraphTotalTicks = 0;
    @Nullable
    private Vec3 telegraphLockedTargetPos = null;
    private Vec3 telegraphLockedDir = Vec3.ZERO;
    private double pendingShockwaveRadius = 5.2D;
    private float pendingShockwaveDamage = 5.5F;

    public UchihaGuardianBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 220;
        this.bossEvent.setVisible(false);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new ShinobiWaterWalkNavigation(this, level);
    }

    public BossTelegraphHelper.TelegraphType getActiveTelegraph() {
        return this.activeTelegraph;
    }

    public int getTelegraphTicksRemaining() {
        return this.telegraphTicksRemaining;
    }

    @Override
    public boolean isBossTelegraphWindingUp() {
        return BossTelegraphHelper.isWindingUp(this.activeTelegraph, this.telegraphTicksRemaining);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DUEL_ACTIVE, false);
        builder.define(DATA_SUSANOO_STAGE, SUSANOO_STAGE_NONE);
    }

    public boolean isDuelActive() {
        return this.duelActive || this.entityData.get(DATA_DUEL_ACTIVE);
    }

    public int getSusanooStage() {
        return Mth.clamp(this.entityData.get(DATA_SUSANOO_STAGE), SUSANOO_STAGE_NONE, SUSANOO_STAGE_ARMORED);
    }

    void setSusanooStage(int stage) {
        int clamped = Mth.clamp(stage, SUSANOO_STAGE_NONE, SUSANOO_STAGE_ARMORED);
        this.susanooStage = clamped;
        this.entityData.set(DATA_SUSANOO_STAGE, clamped);
    }

    Set<ServerPlayer> getTrackingPlayers() {
        return this.trackingPlayers;
    }

    void applyArmoredTransitionCooldowns() {
        this.dashCooldown = Math.min(this.dashCooldown, 20);
        this.susanooSlashCooldown = 30;
        this.shockwaveCooldown = 110;
        this.pendingPhase2Shockwave = true;
    }

    public boolean isPhaseTwo() {
        return this.getSusanooStage() >= SUSANOO_STAGE_ARMORED;
    }

    public static NinjaJutsuProfile createUchihaBossProfile() {
        return new NinjaJutsuProfile.Builder()
                .rangedDistances(7.0D, 24.0D)
                .closeThreatDistance(6.5D)
                .criticalHealthRatio(0.35F)
                .globalCooldownTicks(32)
                .handSealWindupTicks(7)
                .fireball(true, 55, 20)
                .waterBullet(false, 90, 20, 9.0F, 32, 1.25D)
                .kawarimi(true, 150, 5.5D, 70, 1)
                .build();
    }

    @Override
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 260.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 38.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new NinjaJutsuAttackGoal<>(this, createUchihaBossProfile()));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.32D, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this,
                VillageNinjaEntity.class, ShinobiVillagerEntity.class, ChuninChampionEntity.class,
                SageTrialBossEntity.class, UchihaGuardianBossEntity.class, AbstractVillager.class, AbstractGolem.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (target, serverLevel) -> this.duelActive));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AkatsukiNinjaEntity.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, RogueNinjaEntity.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                (target, serverLevel) -> isValidHostileTarget(target)
                        && !(target instanceof RogueNinjaEntity)
                        && !(target instanceof AkatsukiNinjaEntity)));
    }

    public static boolean isProtectedFriendly(@Nullable Entity target) {
        return target instanceof VillageNinjaEntity
                || target instanceof ShinobiVillagerEntity
                || target instanceof ChuninChampionEntity
                || target instanceof SageTrialBossEntity
                || target instanceof UchihaGuardianBossEntity
                || target instanceof AbstractVillager
                || target instanceof AbstractGolem;
    }

    public static boolean isProtectedFriendlyClass(@Nullable Class<?> targetClass) {
        if (targetClass == null) {
            return false;
        }
        return VillageNinjaEntity.class.isAssignableFrom(targetClass)
                || ShinobiVillagerEntity.class.isAssignableFrom(targetClass)
                || ChuninChampionEntity.class.isAssignableFrom(targetClass)
                || SageTrialBossEntity.class.isAssignableFrom(targetClass)
                || UchihaGuardianBossEntity.class.isAssignableFrom(targetClass)
                || AbstractVillager.class.isAssignableFrom(targetClass)
                || AbstractGolem.class.isAssignableFrom(targetClass);
    }

    public static boolean isValidHostileTarget(@Nullable LivingEntity target) {
        return target != null
                && !isProtectedFriendly(target)
                && !(target instanceof Player)
                && !(target instanceof ShadowCloneEntity);
    }

    public static boolean canAttackTargetClass(@Nullable Class<?> targetClass, boolean duelActive) {
        if (targetClass == null || isProtectedFriendlyClass(targetClass)) {
            return false;
        }
        if (Player.class.isAssignableFrom(targetClass) || ShadowCloneEntity.class.isAssignableFrom(targetClass)) {
            return duelActive;
        }
        return true;
    }

    public static boolean shouldClearTargetOutsideDuel(@Nullable LivingEntity currentTarget, boolean duelActive) {
        return !duelActive && (currentTarget instanceof Player || currentTarget instanceof ShadowCloneEntity);
    }

    public static boolean shouldTriggerRibcage(float health, float maxHealth, int currentStage) {
        return UchihaBossPhaseHelper.shouldTriggerRibcage(health, maxHealth, currentStage);
    }

    public static boolean shouldTriggerArmoredSusanoo(float health, float maxHealth, int currentStage) {
        return UchihaBossPhaseHelper.shouldTriggerArmoredSusanoo(health, maxHealth, currentStage);
    }

    public static float applySusanooDamageReduction(float amount, int susanooStage) {
        return UchihaBossPhaseHelper.applySusanooDamageReduction(amount, susanooStage);
    }

    public static int computeSharinganMasteryBonus(@Nullable Identifier clanId, boolean sharinganUnlocked) {
        return UchihaBossPhaseHelper.computeSharinganMasteryBonus(clanId, sharinganUnlocked);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (isProtectedFriendly(target)) {
            return false;
        }
        if (target instanceof Player || target instanceof ShadowCloneEntity) {
            return this.duelActive && super.canAttack(target);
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
        this.populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        this.setPersistenceRequired();
        return data;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        this.equipDefaultGear();
    }

    private void equipDefaultGear() {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(NarutoItems.GUNBAI_UCHIWA.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.duelActive) {
            if (!this.level().isClientSide()) {
                this.activateDuel(player);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        float effectiveAmount = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                ? amount
                : applySusanooDamageReduction(amount, this.susanooStage);

        boolean result = super.hurtServer(serverLevel, source, effectiveAmount);
        if (result) {
            Entity controller = WorldProtectionHelper.resolveControllingEntity(serverLevel, source.getEntity());
            if (controller instanceof Player player) {
                this.participantUuids.add(player.getUUID());
                if (!this.duelActive) {
                    this.activateDuel(player);
                }
            }
        }
        return result;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NarutoSounds.UCHIHA_BOSS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NarutoSounds.UCHIHA_BOSS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NarutoSounds.UCHIHA_BOSS_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.96F + (this.random.nextFloat() - 0.5F) * 0.08F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        if (!this.isAlive() || this.isDeadOrDying() || this.isBossTelegraphWindingUp()) {
            return false;
        }
        boolean armored = this.susanooStage >= SUSANOO_STAGE_ARMORED;
        AttributeInstance attackAttr = UchihaBossPhaseHelper.applyArmoredMeleeBonus(this, armored);
        boolean hit;
        try {
            hit = super.doHurtTarget(serverLevel, target);
        } finally {
            UchihaBossPhaseHelper.removeArmoredMeleeBonus(attackAttr);
        }
        if (hit && armored && target instanceof LivingEntity living) {
            UchihaBossPhaseHelper.playArmoredMeleeHitEffects(this, serverLevel, living);
        }
        return hit;
    }

    public void activateDuel(@Nullable Player challenger) {
        if (challenger != null) {
            this.participantUuids.add(challenger.getUUID());
        }
        if (this.duelActive) {
            return;
        }
        this.duelActive = true;
        this.entityData.set(DATA_DUEL_ACTIVE, true);
        this.bossEvent.setVisible(true);
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (challenger != null) {
            this.setTarget(challenger);
        }
        for (ServerPlayer sp : this.trackingPlayers) {
            this.bossEvent.addPlayer(sp);
        }
        if (challenger instanceof ServerPlayer sp) {
            this.bossEvent.addPlayer(sp);
        }
        UchihaBossPhaseHelper.playDuelActivationEffects(this, challenger, this.trackingPlayers);
    }

    @Override
    public void tick() {
        super.tick();
        ShinobiWaterWalkHelper.tickWaterWalk(this);

        if (this.level().isClientSide()) {
            UchihaBossPhaseHelper.spawnClientAmbientParticles(this);
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!this.isAlive() || this.isDeadOrDying()) {
            this.clearTelegraph();
            return;
        }
        if (this.tickCount == 1 && this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            this.equipDefaultGear();
        }
        if (shouldClearTargetOutsideDuel(this.getTarget(), this.duelActive)) {
            this.setTarget(null);
        }

        this.jutsuCooldowns.tick();
        if (this.dashCooldown > 0) this.dashCooldown--;
        if (this.amaterasuCooldown > 0) this.amaterasuCooldown--;
        if (this.susanooSlashCooldown > 0) this.susanooSlashCooldown--;
        if (this.shockwaveCooldown > 0) this.shockwaveCooldown--;

        if (!this.duelActive) {
            return;
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (shouldTriggerArmoredSusanoo(this.getHealth(), this.getMaxHealth(), this.susanooStage)) {
            UchihaBossPhaseHelper.triggerArmoredSusanoo(this, serverLevel);
        } else if (shouldTriggerRibcage(this.getHealth(), this.getMaxHealth(), this.susanooStage)) {
            UchihaBossPhaseHelper.triggerSusanooRibcage(this, serverLevel);
        }

        if (this.susanooStage >= SUSANOO_STAGE_ARMORED && this.tickCount % 12 == 0) {
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY() + 1.1D, this.getZ(),
                    3, 0.5D, 0.6D, 0.5D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (BossTelegraphHelper.isWindingUp(this.activeTelegraph, this.telegraphTicksRemaining)) {
            this.tickActiveTelegraph(serverLevel);
            return;
        }

        if (this.pendingPhase2Shockwave) {
            this.pendingPhase2Shockwave = false;
            this.beginShockwaveTelegraph(serverLevel, 5.5D, 6.0F);
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        double distSqr = this.distanceToSqr(target);
        boolean armoredActive = this.susanooStage >= SUSANOO_STAGE_ARMORED;

        if (armoredActive && this.shockwaveCooldown <= 0 && distSqr <= 6.5D * 6.5D) {
            this.beginShockwaveTelegraph(serverLevel, 5.2D, 5.5F);
        } else if (armoredActive && this.susanooSlashCooldown <= 0 && distSqr <= 24.0D * 24.0D && this.hasLineOfSight(target)) {
            this.beginTargetedTelegraph(serverLevel, BossTelegraphHelper.TelegraphType.SUSANOO_SLASH, target);
        } else if (this.amaterasuCooldown <= 0 && distSqr <= 26.0D * 26.0D && this.hasLineOfSight(target)) {
            this.beginTargetedTelegraph(serverLevel, BossTelegraphHelper.TelegraphType.AMATERASU_BURST, target);
        } else if (distSqr >= 20.0D && distSqr <= 90.0D && this.dashCooldown <= 0 && this.onGround()) {
            this.beginTargetedTelegraph(serverLevel, BossTelegraphHelper.TelegraphType.CHAKRA_DASH, target);
        }
    }

    private void beginTargetedTelegraph(ServerLevel serverLevel, BossTelegraphHelper.TelegraphType type,
                                        LivingEntity target) {
        this.activeTelegraph = type;
        this.telegraphTotalTicks = BossTelegraphHelper.getDefaultWindupTicks(type);
        this.telegraphTicksRemaining = this.telegraphTotalTicks;

        if (type == BossTelegraphHelper.TelegraphType.AMATERASU_BURST) {
            this.telegraphLockedTargetPos = target.position();
            Vec3 aimPoint = this.telegraphLockedTargetPos.add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            this.telegraphLockedDir = BossTelegraphHelper.computeLockedDirection(
                    this.getEyePosition(), aimPoint, this.getLookAngle());
        } else if (type == BossTelegraphHelper.TelegraphType.CHAKRA_DASH) {
            this.telegraphLockedTargetPos = target.position();
            this.telegraphLockedDir = BossTelegraphHelper.computeHorizontalDirection(
                    this.position(), this.telegraphLockedTargetPos, this.getLookAngle());
        } else {
            this.telegraphLockedTargetPos = target.getEyePosition();
            this.telegraphLockedDir = BossTelegraphHelper.computeLockedDirection(
                    this.getEyePosition(), this.telegraphLockedTargetPos, this.getLookAngle());
        }

        BossTelegraphHelper.emitTelegraphSound(serverLevel, this, type);
        BossTelegraphHelper.emitTelegraphParticles(
                serverLevel, this, type,
                this.telegraphLockedTargetPos, this.telegraphLockedDir,
                this.telegraphTicksRemaining, this.telegraphTotalTicks);
    }

    private void beginShockwaveTelegraph(ServerLevel serverLevel, double radius, float damage) {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.SUSANOO_SHOCKWAVE;
        this.telegraphTotalTicks = BossTelegraphHelper.getDefaultWindupTicks(this.activeTelegraph);
        this.telegraphTicksRemaining = this.telegraphTotalTicks;
        this.pendingShockwaveRadius = radius;
        this.pendingShockwaveDamage = damage;
        LivingEntity target = this.getTarget();
        this.telegraphLockedTargetPos = target != null ? target.position() : this.position();
        this.telegraphLockedDir = BossTelegraphHelper.computeHorizontalDirection(
                this.position(), this.telegraphLockedTargetPos, this.getLookAngle());

        BossTelegraphHelper.emitTelegraphSound(serverLevel, this, this.activeTelegraph);
        BossTelegraphHelper.emitTelegraphParticles(
                serverLevel, this, this.activeTelegraph,
                this.telegraphLockedTargetPos, this.telegraphLockedDir,
                this.telegraphTicksRemaining, this.telegraphTotalTicks,
                this.pendingShockwaveRadius);
    }

    private void tickActiveTelegraph(ServerLevel serverLevel) {
        if (this.activeTelegraph != BossTelegraphHelper.TelegraphType.SUSANOO_SHOCKWAVE) {
            LivingEntity currentTarget = this.getTarget();
            if (currentTarget == null || !currentTarget.isAlive()) {
                this.clearTelegraph();
                return;
            }
        }

        BossTelegraphHelper.applyWindupMovementControl(this, this.telegraphLockedTargetPos);
        BossTelegraphHelper.emitTelegraphParticles(
                serverLevel, this, this.activeTelegraph,
                this.telegraphLockedTargetPos, this.telegraphLockedDir,
                this.telegraphTicksRemaining, this.telegraphTotalTicks,
                this.pendingShockwaveRadius);

        int before = this.telegraphTicksRemaining;
        int after = BossTelegraphHelper.tickWindup(before);
        this.telegraphTicksRemaining = after;
        if (BossTelegraphHelper.isReadyToExecute(before, after)) {
            this.executeActiveTelegraph(serverLevel);
        }
    }

    private void executeActiveTelegraph(ServerLevel serverLevel) {
        BossTelegraphHelper.TelegraphType executed = this.activeTelegraph;
        Vec3 lockedPos = this.telegraphLockedTargetPos != null ? this.telegraphLockedTargetPos : this.position();
        Vec3 lockedDir = this.telegraphLockedDir;
        double shockwaveRadius = this.pendingShockwaveRadius;
        float shockwaveDamage = this.pendingShockwaveDamage;
        this.clearTelegraph();

        if (!this.isAlive() || this.isDeadOrDying()) {
            return;
        }

        boolean armoredActive = this.susanooStage >= SUSANOO_STAGE_ARMORED;
        LivingEntity currentTarget = this.getTarget();
        switch (executed) {
            case AMATERASU_BURST -> {
                if (BossTelegraphHelper.canExecuteWindup(this, currentTarget, 30.0D * 30.0D)) {
                    UchihaBossAttackHelper.performAmaterasuBurst(this, serverLevel, lockedPos, lockedDir);
                    this.amaterasuCooldown = armoredActive
                            ? (95 + this.random.nextInt(35))
                            : (120 + this.random.nextInt(40));
                } else {
                    this.amaterasuCooldown = 25;
                }
            }
            case SUSANOO_SLASH -> {
                if (BossTelegraphHelper.canExecuteWindup(this, currentTarget, 28.0D * 28.0D)) {
                    UchihaBossAttackHelper.performSusanooSlashWave(this, serverLevel, lockedDir);
                    this.susanooSlashCooldown = 90 + this.random.nextInt(30);
                } else {
                    this.susanooSlashCooldown = 25;
                }
            }
            case SUSANOO_SHOCKWAVE -> {
                if (BossTelegraphHelper.hasValidTargetInRadius(serverLevel, this, shockwaveRadius + 1.5D,
                        e -> !isProtectedFriendly(e) && (!(e instanceof Player || e instanceof ShadowCloneEntity) || this.duelActive))) {
                    UchihaBossAttackHelper.performSusanooShockwave(this, serverLevel, shockwaveRadius, shockwaveDamage);
                    this.shockwaveCooldown = 125 + this.random.nextInt(35);
                } else {
                    this.shockwaveCooldown = 30;
                }
            }
            case CHAKRA_DASH -> {
                if (BossTelegraphHelper.canExecuteWindup(this, currentTarget, 12.0D * 12.0D) && this.onGround()) {
                    UchihaBossAttackHelper.performChakraDash(this, serverLevel, lockedDir);
                    this.dashCooldown = armoredActive
                            ? (50 + this.random.nextInt(20))
                            : (75 + this.random.nextInt(25));
                } else {
                    this.dashCooldown = 20;
                }
            }
            default -> {
            }
        }
    }

    private void clearTelegraph() {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
        this.telegraphTicksRemaining = 0;
        this.telegraphTotalTicks = 0;
        this.telegraphLockedTargetPos = null;
        this.telegraphLockedDir = Vec3.ZERO;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.trackingPlayers.add(player);
        if (this.duelActive) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.trackingPlayers.remove(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("DuelActive", this.duelActive);
        output.putInt("SusanooStage", this.susanooStage);
        output.store("Participants", UUIDUtil.CODEC.listOf(), List.copyOf(this.participantUuids));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.duelActive = input.getBooleanOr("DuelActive", false);
        int loadedStage = input.getIntOr(
                "SusanooStage",
                input.getBooleanOr("PhaseTwoTriggered", false) ? SUSANOO_STAGE_ARMORED : SUSANOO_STAGE_NONE
        );
        this.entityData.set(DATA_DUEL_ACTIVE, this.duelActive);
        this.setSusanooStage(loadedStage);
        this.bossEvent.setVisible(this.duelActive);
        this.participantUuids.clear();
        input.read("Participants", UUIDUtil.CODEC.listOf()).ifPresent(this.participantUuids::addAll);
    }

    @Override
    public void die(DamageSource source) {
        this.clearTelegraph();
        this.pendingPhase2Shockwave = false;
        super.die(source);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            Set<ServerPlayer> winners = new HashSet<>();
            if (source.getEntity() instanceof ServerPlayer killer) {
                winners.add(killer);
            }

            double maxDistSq = BOSS_PARTICIPATION_RADIUS * BOSS_PARTICIPATION_RADIUS;
            for (ServerPlayer sp : serverLevel.players()) {
                if (sp.distanceToSqr(this) <= maxDistSq
                        && (this.participantUuids.contains(sp.getUUID()) || this.bossEvent.getPlayers().contains(sp))) {
                    winners.add(sp);
                }
            }

            this.bossEvent.removeAllPlayers();
            this.trackingPlayers.clear();

            Component victoryMsg = Component.translatable("entity.shinobi.uchiha_boss.victory")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);

            for (ServerPlayer winner : winners) {
                NinjaData data = winner.getData(NinjaCapabilityHandler.NINJA_DATA);
                int sharinganBonus = computeSharinganMasteryBonus(data.getClan(), data.isAbilityUnlocked(SHARINGAN_ID));
                if (sharinganBonus > 0) {
                    data.addMastery(SHARINGAN_ID, sharinganBonus);
                }
                winner.sendSystemMessage(victoryMsg);
                winner.sendOverlayMessage(victoryMsg);
                NarutoRegistries.NINJA_PROGRESS_TRIGGER.get().trigger(
                        winner, NinjaProgressTrigger.Action.DEFEAT_BOSS, "uchiha_boss");
                SageTrialBossEntity.notifyBossDefeatMissionProgress(winner, data);
            }

            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    32, 0.7D, 0.8D, 0.7D, 0.15D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    20, 0.6D, 0.7D, 0.6D, 0.18D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.trackingPlayers.clear();
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }
}
