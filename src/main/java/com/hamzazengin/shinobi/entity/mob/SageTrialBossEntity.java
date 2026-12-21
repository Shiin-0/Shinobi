package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.registries.NarutoRegistries;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Toad Sage Trial Boss (Kurbağa Bilge Sınavı Bossu)
 * Waits peacefully at the Myōbokuzan Shrine until challenged via right-click or attack.
 * Phase 1 uses Water/Wind jutsus, melee, and toad leap-slams; Phase 2 (<50% HP) unleashes
 * Nature Energy bursts, self-buffs, and periodic knockback shockwaves.
 * Defeating this boss unlocks {@code shinobi:sage_mode} for participating duelists.
 * Entity drops are defined in {@code data/shinobi/loot_table/entities/sage_trial_boss.json}.
 */
public class SageTrialBossEntity extends PathfinderMob implements NinjaJutsuUser, com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker {

    public static final Identifier SAGE_MODE_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sage_mode");
    public static final double BOSS_PARTICIPATION_RADIUS = 32.0D;
    public static final int NATURE_SHOCKWAVE_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.NATURE_SHOCKWAVE.getDefaultWindupTicks();
    public static final int CHAKRA_DASH_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.CHAKRA_DASH.getDefaultWindupTicks();
    private static final int LEAP_ANIM_DURATION = 18;

    private static final EntityDataAccessor<Boolean> DATA_DUEL_ACTIVE =
            SynchedEntityData.defineId(SageTrialBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(SageTrialBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_LEAP_TICKS =
            SynchedEntityData.defineId(SageTrialBossEntity.class, EntityDataSerializers.INT);

    @Nullable
    private static BiConsumer<ServerPlayer, INinjaData> bossDefeatMissionHook;

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            Component.translatable("entity.shinobi.sage_trial_boss"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private final Set<ServerPlayer> trackingPlayers = new HashSet<>();
    private final Set<UUID> participantUuids = new HashSet<>();
    private final NinjaJutsuCooldowns jutsuCooldowns = new NinjaJutsuCooldowns(36);
    private int dashCooldown = 50;
    private int shockwaveCooldown = 130;
    private int leapAirTicks = 0;
    private int prevLeapTicks = 0;
    private boolean leapSlamArmed = false;
    private boolean duelActive = false;
    private boolean phaseTwoTriggered = false;
    private boolean pendingPhase2Shockwave = false;

    private BossTelegraphHelper.TelegraphType activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
    private int telegraphTicksRemaining = 0;
    private int telegraphTotalTicks = 0;
    @Nullable
    private Vec3 telegraphLockedTargetPos = null;
    private Vec3 telegraphLockedDir = Vec3.ZERO;
    private double pendingShockwaveRadius = 5.0D;
    private float pendingShockwaveDamage = 4.0F;

    public SageTrialBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 200;
        this.bossEvent.setVisible(false);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation(this, level);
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
        builder.define(DATA_PHASE_TWO, false);
        builder.define(DATA_LEAP_TICKS, 0);
    }

    public boolean isDuelActive() {
        return this.duelActive || this.entityData.get(DATA_DUEL_ACTIVE);
    }

    public boolean isPhaseTwo() {
        return this.phaseTwoTriggered || this.entityData.get(DATA_PHASE_TWO);
    }

    public float getLeapAnimation(float partialTick) {
        int current = this.entityData.get(DATA_LEAP_TICKS);
        if (current <= 0 && this.prevLeapTicks <= 0) {
            return 0.0F;
        }
        float interpolated = Mth.lerp(partialTick, (float) this.prevLeapTicks, (float) current);
        return Mth.clamp(1.0F - (interpolated / (float) LEAP_ANIM_DURATION), 0.0F, 1.0F);
    }

    public static void setBossDefeatMissionHook(@Nullable BiConsumer<ServerPlayer, INinjaData> hook) {
        bossDefeatMissionHook = hook;
    }

    /**
     * Advances active DEFEAT_BOSS mission progress and invokes optional Stage 2 hook.
     */
    public static void notifyBossDefeatMissionProgress(ServerPlayer player, NinjaData ninjaData) {
        if (player == null || ninjaData == null) {
            return;
        }
        if (bossDefeatMissionHook != null) {
            bossDefeatMissionHook.accept(player, ninjaData);
            return;
        }
        if (NinjaMission.MissionStatus.fromString(ninjaData.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        MissionDefinition active = MissionDataManager.get(ninjaData.getActiveMissionId());
        if (active != null && active.targetType() == NinjaMission.TargetType.DEFEAT_BOSS) {
            boolean justCompleted = MissionLogic.incrementMissionProgress(ninjaData, 1);
            if (justCompleted) {
                player.sendSystemMessage(Component.translatable("naruto.mission.completed", active.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    public static NinjaJutsuProfile createSageTrialProfile() {
        return new NinjaJutsuProfile.Builder()
                .rangedDistances(7.0D, 24.0D)
                .closeThreatDistance(6.5D)
                .criticalHealthRatio(0.35F)
                .globalCooldownTicks(36)
                .handSealWindupTicks(8)
                .waterBullet(true, 85, 20, 8.0F, 36, 1.35D)
                .vacuumSpheres(true, 90, 20, 4.5F, 32, 1.60D)
                .kawarimi(true, 220, 5.5D, 75, 1)
                .build();
    }

    @Override
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 38.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new NinjaJutsuAttackGoal<>(this, createSageTrialProfile()));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.35D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this,
                VillageNinjaEntity.class, ShinobiVillagerEntity.class, ChuninChampionEntity.class,
                SageTrialBossEntity.class, AbstractVillager.class, AbstractGolem.class));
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

    public static boolean shouldTriggerPhaseTwo(float health, float maxHealth, boolean phaseTwoTriggered) {
        return !phaseTwoTriggered && maxHealth > 0.0F && health <= maxHealth * 0.5F;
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
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(NarutoItems.SAGE_CLOAK.get()));
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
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
        boolean result = super.hurtServer(serverLevel, source, amount);
        if (result) {
            Entity controller = com.hamzazengin.shinobi.util.WorldProtectionHelper
                    .resolveControllingEntity(serverLevel, source.getEntity());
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
        return NarutoSounds.SAGE_BOSS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NarutoSounds.SAGE_BOSS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NarutoSounds.SAGE_BOSS_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.96F + (this.random.nextFloat() - 0.5F) * 0.08F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 140;
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        if (!this.isAlive() || this.isDeadOrDying() || this.isBossTelegraphWindingUp()) {
            return false;
        }
        boolean hit = super.doHurtTarget(serverLevel, target);
        if (hit) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.HOSTILE, 1.0F, 0.72F);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.FROG_STEP,
                    SoundSource.HOSTILE, 0.9F, 0.55F);
        }
        return hit;
    }

    public void activateDuel(Player challenger) {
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

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.blockPosition(), NarutoSounds.SAGE_BOSS_ROAR.get(),
                    SoundSource.HOSTILE, 1.35F, 0.98F);
            serverLevel.playSound(null, this.blockPosition(), NarutoSounds.JUTSU_CAST.get(),
                    SoundSource.HOSTILE, 1.1F, 0.90F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0D, this.getZ(),
                    20, 0.55D, 0.6D, 0.55D, 0.05D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.1D, this.getZ(),
                    14, 0.45D, 0.5D, 0.45D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        Component msg = Component.translatable("entity.shinobi.sage_trial_boss.challenge")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
        for (ServerPlayer sp : this.trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
        if (challenger instanceof ServerPlayer sp && !this.trackingPlayers.contains(sp)) {
            sp.sendSystemMessage(msg);
        }
    }

    @Override
    public void tick() {
        this.prevLeapTicks = this.entityData.get(DATA_LEAP_TICKS);
        super.tick();
        com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker.spawnWaterWalkRipples(this);

        if (this.level().isClientSide()) {
            this.spawnClientAmbientParticles();
            return;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            if (!this.isAlive() || this.isDeadOrDying()) {
                this.clearTelegraph();
                this.leapSlamArmed = false;
                this.leapAirTicks = 0;
                return;
            }

            if (this.tickCount == 1 && this.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                this.equipDefaultGear();
            }

            int currentLeap = this.entityData.get(DATA_LEAP_TICKS);
            if (currentLeap > 0) {
                this.entityData.set(DATA_LEAP_TICKS, currentLeap - 1);
            }

            if (this.leapSlamArmed) {
                this.leapAirTicks++;
                if (this.onGround() && this.leapAirTicks >= 4) {
                    this.performToadGroundSlam(serverLevel);
                    this.leapSlamArmed = false;
                    this.leapAirTicks = 0;
                } else if (this.leapAirTicks > 40) {
                    this.leapSlamArmed = false;
                    this.leapAirTicks = 0;
                }
            }

            if (shouldClearTargetOutsideDuel(this.getTarget(), this.duelActive)) {
                this.setTarget(null);
            }

            if (this.duelActive) {
                this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
                if (shouldTriggerPhaseTwo(this.getHealth(), this.getMaxHealth(), this.phaseTwoTriggered)) {
                    this.triggerPhaseTwo(serverLevel);
                }

                if (this.phaseTwoTriggered && this.tickCount % 10 == 0) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 1.0D, this.getZ(),
                            3, 0.4D, 0.5D, 0.4D, 0.02D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            this.getX(), this.getY() + 1.0D, this.getZ(),
                            1, 0.3D, 0.4D, 0.3D, 0.01D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }

            this.jutsuCooldowns.tick();
            if (this.dashCooldown > 0) {
                this.dashCooldown--;
            }
            if (this.phaseTwoTriggered && this.shockwaveCooldown > 0) {
                this.shockwaveCooldown--;
            }

            if (BossTelegraphHelper.isWindingUp(this.activeTelegraph, this.telegraphTicksRemaining)) {
                this.tickActiveTelegraph(serverLevel);
                return;
            }

            if (this.pendingPhase2Shockwave) {
                this.pendingPhase2Shockwave = false;
                this.beginNatureShockwaveTelegraph(serverLevel, 5.5D, 5.5F);
                return;
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
                double distSqr = this.distanceToSqr(target);
                if (this.duelActive && this.phaseTwoTriggered && this.shockwaveCooldown <= 0 && distSqr <= 6.5D * 6.5D) {
                    this.beginNatureShockwaveTelegraph(serverLevel, 5.0D, 4.0F);
                    return;
                }
                if (distSqr >= 20.0D && distSqr <= 90.0D && this.dashCooldown <= 0 && this.onGround()) {
                    this.beginNatureDashTelegraph(serverLevel, target);
                    return;
                }
            }
        }
    }

    private void beginNatureDashTelegraph(ServerLevel serverLevel, LivingEntity target) {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.CHAKRA_DASH;
        this.telegraphTotalTicks = BossTelegraphHelper.getDefaultWindupTicks(this.activeTelegraph);
        this.telegraphTicksRemaining = this.telegraphTotalTicks;
        this.telegraphLockedTargetPos = target.position();
        this.telegraphLockedDir = BossTelegraphHelper.computeHorizontalDirection(
                this.position(), this.telegraphLockedTargetPos, this.getLookAngle());

        BossTelegraphHelper.emitTelegraphSound(serverLevel, this, this.activeTelegraph);
        BossTelegraphHelper.emitTelegraphParticles(
                serverLevel, this, this.activeTelegraph,
                this.telegraphLockedTargetPos, this.telegraphLockedDir,
                this.telegraphTicksRemaining, this.telegraphTotalTicks);
    }

    private void beginNatureShockwaveTelegraph(ServerLevel serverLevel, double radius, float damage) {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.NATURE_SHOCKWAVE;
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
        if (this.activeTelegraph == BossTelegraphHelper.TelegraphType.CHAKRA_DASH) {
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
            BossTelegraphHelper.TelegraphType executed = this.activeTelegraph;
            Vec3 lockedDir = this.telegraphLockedDir;
            double radius = this.pendingShockwaveRadius;
            float damage = this.pendingShockwaveDamage;
            this.clearTelegraph();
            if (!this.isAlive() || this.isDeadOrDying()) {
                return;
            }
            if (executed == BossTelegraphHelper.TelegraphType.NATURE_SHOCKWAVE) {
                if (BossTelegraphHelper.hasValidTargetInRadius(serverLevel, this, radius + 1.5D,
                        e -> !isProtectedFriendly(e) && (!(e instanceof Player || e instanceof ShadowCloneEntity) || this.duelActive))) {
                    this.performNatureEnergyShockwave(serverLevel, radius, damage);
                    this.shockwaveCooldown = 130 + this.random.nextInt(40);
                } else {
                    this.shockwaveCooldown = 30;
                }
            } else if (executed == BossTelegraphHelper.TelegraphType.CHAKRA_DASH) {
                LivingEntity target = this.getTarget();
                if (BossTelegraphHelper.canExecuteWindup(this, target, 12.0D * 12.0D) && this.onGround()) {
                    this.performNatureDash(serverLevel, lockedDir);
                    this.dashCooldown = this.phaseTwoTriggered
                            ? (45 + this.random.nextInt(20))
                            : (75 + this.random.nextInt(25));
                } else {
                    this.dashCooldown = 20;
                }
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

    private void spawnClientAmbientParticles() {
        // Subtle kiseru pipe smoke wisps drifting up from the side-mounted brass bowl tip
        if (this.tickCount % 9 == 0) {
            boolean phaseTwo = this.isPhaseTwo();
            float effectiveYaw = this.yBodyRot
                    + Mth.clamp(Mth.wrapDegrees(this.yHeadRot - this.yBodyRot), -45.0F, 45.0F) * 0.65F;
            float yawRad = effectiveYaw * Mth.DEG_TO_RAD;
            double forwardX = -Mth.sin(yawRad);
            double forwardZ = Mth.cos(yawRad);
            double leftX = Mth.cos(yawRad);
            double leftZ = Mth.sin(yawRad);

            double forwardOffset = phaseTwo ? 1.15D : 1.05D;
            double leftOffset = phaseTwo ? 1.17D : 1.12D;
            double heightOffset = phaseTwo ? 1.37D : 1.56D;

            double pipeX = this.getX() + forwardX * forwardOffset + leftX * leftOffset;
            double pipeY = this.getY() + heightOffset;
            double pipeZ = this.getZ() + forwardZ * forwardOffset + leftZ * leftOffset;

            this.level().addParticle(ParticleTypes.SMOKE,
                    pipeX, pipeY, pipeZ,
                    (this.random.nextDouble() - 0.5D) * 0.008D,
                    0.022D + this.random.nextDouble() * 0.010D,
                    (this.random.nextDouble() - 0.5D) * 0.008D);
        }

        // Phase 2 Senjutsu aura particles swirling around the boss
        if (this.isPhaseTwo() && this.tickCount % 4 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.75D + this.random.nextDouble() * 0.65D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.35D + this.random.nextDouble() * 1.45D;
            double pz = this.getZ() + Math.sin(angle) * radius;
            this.level().addParticle(
                    this.random.nextBoolean() ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.END_ROD,
                    px, py, pz, 0.0D, 0.04D, 0.0D);
        }
    }

    private void triggerPhaseTwo(ServerLevel serverLevel) {
        this.phaseTwoTriggered = true;
        this.entityData.set(DATA_PHASE_TWO, true);
        this.dashCooldown = Math.min(this.dashCooldown, 20);
        this.shockwaveCooldown = 130;
        this.pendingPhase2Shockwave = true;

        this.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
        this.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0));

        serverLevel.playSound(null, this.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 0.9F, 1.05F);
        serverLevel.playSound(null, this.blockPosition(), NarutoSounds.JUTSU_CAST.get(), SoundSource.HOSTILE, 1.2F, 0.9F);
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getY() + 1.0D, this.getZ(),
                30, 0.8D, 0.7D, 0.8D, 0.18D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0D, this.getZ(),
                28, 1.0D, 0.8D, 1.0D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0D, this.getZ(),
                24, 0.9D, 0.7D, 0.9D, 0.10D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        Component msg = Component.translatable("entity.shinobi.sage_trial_boss.phase2")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer sp : this.trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
    }

    private void performNatureEnergyShockwave(ServerLevel serverLevel, double radius, float damage) {
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.95F, 1.15F);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.8D, this.getZ(),
                24, radius * 0.4D, 0.35D, radius * 0.4D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.9D, this.getZ(),
                18, radius * 0.35D, 0.35D, radius * 0.35D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getY() + 0.9D, this.getZ(),
                14, radius * 0.3D, 0.35D, radius * 0.3D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        double radiusSq = radius * radius;
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius))) {
            if (entity == this || !entity.isAlive() || entity.isSpectator() || isProtectedFriendly(entity)) {
                continue;
            }
            if ((entity instanceof Player || entity instanceof ShadowCloneEntity) && !this.duelActive) {
                continue;
            }
            if (entity.distanceToSqr(this) <= radiusSq) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this), damage);
                Vec3 diff = entity.position().subtract(this.position());
                Vec3 horizontal = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 push = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                entity.push(push.x * 1.45D, 0.45D, push.z * 1.45D);
                entity.needsSync = true;
            }
        }
    }

    private void performNatureDash(ServerLevel serverLevel, Vec3 lockedDir) {
        Vec3 horizontal = new Vec3(lockedDir.x, 0.0D, lockedDir.z);
        Vec3 dir = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize()
                : BossTelegraphHelper.computeHorizontalDirection(this.position(), null, this.getLookAngle());
        this.setDeltaMovement(dir.x * 1.25D, 0.62D, dir.z * 1.25D);
        this.needsSync = true;
        this.leapSlamArmed = true;
        this.leapAirTicks = 0;
        this.entityData.set(DATA_LEAP_TICKS, LEAP_ANIM_DURATION);

        serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.25D, this.getZ(),
                14, 0.55D, 0.2D, 0.55D, 0.05D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.FROG_LONG_JUMP, SoundSource.HOSTILE, 1.3F, 0.55F);
        serverLevel.playSound(null, this.blockPosition(), NarutoSounds.LEAP.get(), SoundSource.HOSTILE, 1.0F, 0.95F);
    }

    private void performToadGroundSlam(ServerLevel serverLevel) {
        double radius = this.phaseTwoTriggered ? 6.0D : 4.8D;
        float damage = this.phaseTwoTriggered ? 6.0F : 4.5F;

        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.9F, 0.72F);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.FROG_STEP,
                SoundSource.HOSTILE, 1.2F, 0.50F);

        serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2D, this.getZ(),
                26, radius * 0.42D, 0.15D, radius * 0.42D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.3D, this.getZ(),
                22, radius * 0.38D, 0.25D, radius * 0.38D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        double radiusSq = radius * radius;
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius))) {
            if (entity == this || !entity.isAlive() || entity.isSpectator() || isProtectedFriendly(entity)) {
                continue;
            }
            if ((entity instanceof Player || entity instanceof ShadowCloneEntity) && !this.duelActive) {
                continue;
            }
            if (entity.distanceToSqr(this) <= radiusSq) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this), damage);
                Vec3 diff = entity.position().subtract(this.position());
                Vec3 horizontal = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 push = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                entity.push(push.x * 1.25D, 0.58D, push.z * 1.25D);
                entity.needsSync = true;
            }
        }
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
        output.putBoolean("PhaseTwoTriggered", this.phaseTwoTriggered);
        output.store("Participants", UUIDUtil.CODEC.listOf(), List.copyOf(this.participantUuids));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.duelActive = input.getBooleanOr("DuelActive", false);
        this.phaseTwoTriggered = input.getBooleanOr("PhaseTwoTriggered", false);
        this.entityData.set(DATA_DUEL_ACTIVE, this.duelActive);
        this.entityData.set(DATA_PHASE_TWO, this.phaseTwoTriggered);
        this.bossEvent.setVisible(this.duelActive);
        this.participantUuids.clear();
        input.read("Participants", UUIDUtil.CODEC.listOf()).ifPresent(this.participantUuids::addAll);
    }

    @Override
    public void die(DamageSource source) {
        this.clearTelegraph();
        this.pendingPhase2Shockwave = false;
        this.leapSlamArmed = false;
        this.leapAirTicks = 0;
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

            Component victoryMsg = Component.translatable("entity.shinobi.sage_trial_boss.victory")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);

            for (ServerPlayer winner : winners) {
                NinjaData data = winner.getData(NinjaCapabilityHandler.NINJA_DATA);
                data.unlockAbility(SAGE_MODE_ID);
                winner.sendSystemMessage(victoryMsg);
                winner.sendOverlayMessage(victoryMsg);
                NarutoRegistries.NINJA_PROGRESS_TRIGGER.get().trigger(
                        winner, NinjaProgressTrigger.Action.DEFEAT_BOSS, "sage_trial_boss");
                notifyBossDefeatMissionProgress(winner, data);
            }

            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    32, 0.7D, 0.8D, 0.7D, 0.2D,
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
