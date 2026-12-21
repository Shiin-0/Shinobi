package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.registries.NarutoRegistries;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Chūnin Arena Champion Boss
 * Waits passively in the Chūnin Arena until challenged via right-click or attack.
 * Features a yellow notched Boss Bar, multi-element jutsu AI, Chakra Dash blitzes,
 * a Phase 2 chakra shockwave below 50% HP, and high-tier scroll rewards.
 */
public class ChuninChampionEntity extends PathfinderMob implements NinjaJutsuUser, com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker {

    public static final int CHAKRA_DASH_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.CHAKRA_DASH.getDefaultWindupTicks();
    public static final int CHUNIN_SHOCKWAVE_WINDUP_TICKS =
            BossTelegraphHelper.TelegraphType.CHUNIN_SHOCKWAVE.getDefaultWindupTicks();

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            Component.translatable("entity.shinobi.chunin_champion"),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private final Set<ServerPlayer> trackingPlayers = new HashSet<>();
    private final NinjaJutsuCooldowns jutsuCooldowns = new NinjaJutsuCooldowns(30);
    private int dashCooldown = 50;
    private boolean duelActive = false;
    private boolean phaseTwoTriggered = false;
    private boolean pendingPhase2Shockwave = false;

    private BossTelegraphHelper.TelegraphType activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
    private int telegraphTicksRemaining = 0;
    private int telegraphTotalTicks = 0;
    @Nullable
    private Vec3 telegraphLockedTargetPos = null;
    private Vec3 telegraphLockedDir = Vec3.ZERO;

    public ChuninChampionEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 120;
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
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.37D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55D)
                .add(Attributes.FOLLOW_RANGE, 36.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new NinjaJutsuAttackGoal<>(this, NinjaJutsuProfile.chuninChampionPreset()));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this,
                VillageNinjaEntity.class, ShinobiVillagerEntity.class, ChuninChampionEntity.class,
                AbstractVillager.class, AbstractGolem.class));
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
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(NarutoItems.ANBU_TANTO.get()));
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(NarutoItems.HEADBAND_LEAF.get()));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(NarutoItems.CHUNIN_VEST.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);
        this.setDropChance(EquipmentSlot.HEAD, 0.05F);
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
        if (result && !this.duelActive) {
            Entity controller = com.hamzazengin.shinobi.util.WorldProtectionHelper
                    .resolveControllingEntity(serverLevel, source.getEntity());
            if (controller instanceof Player player) {
                this.activateDuel(player);
            }
        }
        return result;
    }

    public void activateDuel(Player challenger) {
        if (this.duelActive) {
            return;
        }
        this.duelActive = true;
        this.bossEvent.setVisible(true);
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.setTarget(challenger);

        for (ServerPlayer sp : this.trackingPlayers) {
            this.bossEvent.addPlayer(sp);
        }
        if (challenger instanceof ServerPlayer sp) {
            this.bossEvent.addPlayer(sp);
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.blockPosition(), NarutoSounds.CHUNIN_BOSS_AMBIENT.get(), SoundSource.HOSTILE, 1.3F, 1.05F);
            serverLevel.playSound(null, this.blockPosition(), NarutoSounds.JUTSU_CAST.get(), SoundSource.HOSTILE, 1.2F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0D, this.getZ(),
                    20, 0.45D, 0.5D, 0.45D, 0.06D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        Component msg = Component.translatable("naruto.boss.chunin_champion.challenge")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer sp : this.trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
        if (challenger instanceof ServerPlayer sp && !this.trackingPlayers.contains(sp)) {
            sp.sendSystemMessage(msg);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NarutoSounds.CHUNIN_BOSS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NarutoSounds.CHUNIN_BOSS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NarutoSounds.CHUNIN_BOSS_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return 0.96F + (this.random.nextFloat() - 0.5F) * 0.08F;
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        if (!this.isAlive() || this.isDeadOrDying() || this.isBossTelegraphWindingUp()) {
            return false;
        }
        return super.doHurtTarget(serverLevel, target);
    }

    @Override
    public void tick() {
        super.tick();
        com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker.spawnWaterWalkRipples(this);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (!this.isAlive() || this.isDeadOrDying()) {
                this.clearTelegraph();
                return;
            }

            // Ensure structure-spawned champions always have their iconic gear
            if (this.tickCount == 1 && this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
                this.equipDefaultGear();
            }

            if (shouldClearTargetOutsideDuel(this.getTarget(), this.duelActive)) {
                this.setTarget(null);
            }

            if (this.duelActive) {
                this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
                if (!this.phaseTwoTriggered && this.getHealth() <= this.getMaxHealth() * 0.5F) {
                    triggerPhaseTwo(serverLevel);
                }
            }

            this.jutsuCooldowns.tick();
            if (this.dashCooldown > 0) {
                this.dashCooldown--;
            }

            if (BossTelegraphHelper.isWindingUp(this.activeTelegraph, this.telegraphTicksRemaining)) {
                this.tickActiveTelegraph(serverLevel);
                return;
            }

            if (this.pendingPhase2Shockwave) {
                this.pendingPhase2Shockwave = false;
                this.beginChuninShockwaveTelegraph(serverLevel);
                return;
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive()) {
                double distSqr = this.distanceToSqr(target);
                if (distSqr >= 20.0D && distSqr <= 81.0D && this.dashCooldown <= 0 && this.onGround()) {
                    this.beginChakraDashTelegraph(serverLevel, target);
                    return;
                }
            }
        }
    }

    private void beginChakraDashTelegraph(ServerLevel serverLevel, LivingEntity target) {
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

    private void beginChuninShockwaveTelegraph(ServerLevel serverLevel) {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.CHUNIN_SHOCKWAVE;
        this.telegraphTotalTicks = BossTelegraphHelper.getDefaultWindupTicks(this.activeTelegraph);
        this.telegraphTicksRemaining = this.telegraphTotalTicks;
        LivingEntity target = this.getTarget();
        this.telegraphLockedTargetPos = target != null ? target.position() : this.position();
        this.telegraphLockedDir = BossTelegraphHelper.computeHorizontalDirection(
                this.position(), this.telegraphLockedTargetPos, this.getLookAngle());

        BossTelegraphHelper.emitTelegraphSound(serverLevel, this, this.activeTelegraph);
        BossTelegraphHelper.emitTelegraphParticles(
                serverLevel, this, this.activeTelegraph,
                this.telegraphLockedTargetPos, this.telegraphLockedDir,
                this.telegraphTicksRemaining, this.telegraphTotalTicks, 4.5D);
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
                this.telegraphTicksRemaining, this.telegraphTotalTicks, 4.5D);

        int before = this.telegraphTicksRemaining;
        int after = BossTelegraphHelper.tickWindup(before);
        this.telegraphTicksRemaining = after;
        if (BossTelegraphHelper.isReadyToExecute(before, after)) {
            BossTelegraphHelper.TelegraphType executed = this.activeTelegraph;
            Vec3 lockedDir = this.telegraphLockedDir;
            this.clearTelegraph();
            if (!this.isAlive() || this.isDeadOrDying()) {
                return;
            }
            if (executed == BossTelegraphHelper.TelegraphType.CHUNIN_SHOCKWAVE) {
                if (BossTelegraphHelper.hasValidTargetInRadius(serverLevel, this, 4.5D + 1.5D,
                        e -> !isProtectedFriendly(e) && (!(e instanceof Player || e instanceof ShadowCloneEntity) || this.duelActive))) {
                    this.performChuninShockwave(serverLevel);
                }
            } else if (executed == BossTelegraphHelper.TelegraphType.CHAKRA_DASH) {
                LivingEntity target = this.getTarget();
                if (BossTelegraphHelper.canExecuteWindup(this, target, 12.0D * 12.0D) && this.onGround()) {
                    this.performChakraDash(serverLevel, lockedDir);
                    this.dashCooldown = this.phaseTwoTriggered
                            ? (45 + this.random.nextInt(20))
                            : (85 + this.random.nextInt(25));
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

    private void triggerPhaseTwo(ServerLevel serverLevel) {
        this.phaseTwoTriggered = true;
        this.dashCooldown = Math.min(this.dashCooldown, 20);
        this.pendingPhase2Shockwave = true;

        this.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
        this.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0));

        serverLevel.playSound(null, this.blockPosition(), NarutoSounds.CHUNIN_BOSS_AMBIENT.get(), SoundSource.HOSTILE, 1.35F, 0.92F);

        Component msg = Component.translatable("naruto.boss.chunin_champion.phase2")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer sp : this.trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
    }

    private void performChuninShockwave(ServerLevel serverLevel) {
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 1.1F);
        serverLevel.playSound(null, this.blockPosition(), NarutoSounds.CHIDORI.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0D, this.getZ(),
                4, 0.6D, 0.4D, 0.6D, 0.02D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.0D, this.getZ(),
                32, 1.2D, 0.8D, 1.2D, 0.15D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.5D))) {
            if (entity == this || !entity.isAlive() || entity.isSpectator() || isProtectedFriendly(entity)) {
                continue;
            }
            if ((entity instanceof Player || entity instanceof ShadowCloneEntity) && !this.duelActive) {
                continue;
            }
            if (entity.distanceToSqr(this) <= 4.5D * 4.5D) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this), 6.0F);
                Vec3 diff = entity.position().subtract(this.position());
                Vec3 horizontal = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 push = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                entity.push(push.x * 1.35D, 0.45D, push.z * 1.35D);
                entity.needsSync = true;
            }
        }
    }

    private void performChakraDash(ServerLevel serverLevel, Vec3 lockedDir) {
        Vec3 dir = lockedDir.lengthSqr() > 1.0E-5D ? lockedDir.normalize()
                : BossTelegraphHelper.computeHorizontalDirection(this.position(), null, this.getLookAngle());
        this.setDeltaMovement(dir.x * 1.4D, 0.32D, dir.z * 1.4D);
        this.needsSync = true;
        serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2D, this.getZ(),
                10, 0.25D, 0.1D, 0.25D, 0.04D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, this.blockPosition(), NarutoSounds.LEAP.get(), SoundSource.HOSTILE, 1.0F, 1.15F);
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
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.duelActive = input.getBooleanOr("DuelActive", false);
        this.phaseTwoTriggered = input.getBooleanOr("PhaseTwoTriggered", false);
        this.bossEvent.setVisible(this.duelActive);
    }

    @Override
    public void die(DamageSource source) {
        this.clearTelegraph();
        this.pendingPhase2Shockwave = false;
        super.die(source);
        if (!this.level().isClientSide()) {
            this.bossEvent.removeAllPlayers();
            this.trackingPlayers.clear();
            if (source.getEntity() instanceof ServerPlayer killer) {
                // Award +9 bonus enemy defeats (+1 from LivingDeathEvent = +10 total) and +5 rogue ninja defeats
                var data = killer.getData(NinjaCapabilityHandler.NINJA_DATA);
                for (int i = 0; i < 9; i++) {
                    data.addEnemyDefeated();
                }
                for (int i = 0; i < 5; i++) {
                    data.addRogueNinjaDefeated();
                }
                NarutoRegistries.NINJA_PROGRESS_TRIGGER.get().trigger(
                        killer, NinjaProgressTrigger.Action.DEFEAT_BOSS, "chunin_champion");
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.trackingPlayers.clear();
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel serverLevel, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(serverLevel, source, recentlyHit);

        this.spawnAtLocation(serverLevel, new ItemStack(NarutoItems.CHUNIN_VEST.get(), 1));
        this.spawnAtLocation(serverLevel, new ItemStack(NarutoItems.CHAKRA_METAL.get(), 2 + this.random.nextInt(3)));
        this.spawnAtLocation(serverLevel, new ItemStack(NarutoItems.ICHIRAKU_RAMEN.get(), 1 + this.random.nextInt(2)));

        Item[] scrolls = {
                NarutoItems.SCROLL_RASENGAN.get(),
                NarutoItems.SCROLL_CHIDORI.get(),
                NarutoItems.SCROLL_RASENSHURIKEN.get(),
                NarutoItems.SCROLL_KIRIN.get(),
                NarutoItems.SCROLL_WATER_DRAGON.get()
        };
        Item chosenScroll = scrolls[this.random.nextInt(scrolls.length)];
        this.spawnAtLocation(serverLevel, new ItemStack(chosenScroll, 1));
    }
}
