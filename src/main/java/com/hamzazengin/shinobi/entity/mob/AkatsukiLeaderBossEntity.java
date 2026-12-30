package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.endgame.ValleyArenaManager;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Three-phase endgame Valley of the End boss ({@code shinobi:akatsuki_leader_boss}).
 * Features 1000..1750 scaled HP, 135.0 single-hit cap, 66%/33% forced phase locks with
 * 40t shields, water walking, Path Echo summons, telegraphed Shinra/Bansho attacks,
 * interruptible Phase 3 Chibaku planetary collapse (zero block grief), arena leash/reset,
 * and a clean Phase 4 defeat callback.
 */
public class AkatsukiLeaderBossEntity extends AbstractShinobiBossEntity {

    @FunctionalInterface
    public interface BossDefeatHook {
        void onBossDefeated(ServerLevel level, AkatsukiLeaderBossEntity boss, @Nullable BlockPos altarPos);
    }

    private static final List<BossDefeatHook> DEFEAT_HOOKS = new CopyOnWriteArrayList<>();

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(AkatsukiLeaderBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHIBAKU_CHANNELING =
            SynchedEntityData.defineId(AkatsukiLeaderBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_PHASE_SHIELD =
            SynchedEntityData.defineId(AkatsukiLeaderBossEntity.class, EntityDataSerializers.INT);

    @Nullable
    private BlockPos arenaAltarPos = null;
    private int phaseShieldTicks = 0;
    private int staggerTicks = 0;
    private int emptyArenaTicks = 0;

    private int shinraCooldown = 80;
    private int shinraWindup = 0;

    private int banshoCooldown = 140;
    private int banshoWindup = 0;

    private int echoCooldown = 120;

    private int chibakuCooldown = 160;
    private int chibakuChannelTicks = 0;
    private float chibakuInterruptDamage = 0.0F;
    @Nullable
    private Vec3 chibakuCenter = null;
    private final java.util.Map<java.util.UUID, Float> damageByPlayer = new java.util.HashMap<>();
    private double lastCheckX = 0.0D;
    private double lastCheckZ = 0.0D;
    private int stuckTicks = 0;
    private int stuckRecoveryCooldown = 0;

    public AkatsukiLeaderBossEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(
                type,
                level,
                Component.translatable("entity.shinobi.akatsuki_leader_boss.phase1")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.PROGRESS,
                400,
                36,
                AkatsukiLeaderBossRules.SHINRA_RADIUS,
                AkatsukiLeaderBossRules.SHINRA_DAMAGE
        );
        this.duelActive = true;
        this.bossEvent.setVisible(true);
    }

    public static void registerDefeatHook(BossDefeatHook hook) {
        if (hook != null && !DEFEAT_HOOKS.contains(hook)) {
            DEFEAT_HOOKS.add(hook);
        }
    }

    public static void clearDefeatHooks() {
        DEFEAT_HOOKS.clear();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AkatsukiLeaderBossRules.BASE_MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.ARMOR, AkatsukiLeaderBossRules.ARMOR)
                .add(Attributes.ARMOR_TOUGHNESS, AkatsukiLeaderBossRules.ARMOR_TOUGHNESS)
                .add(Attributes.KNOCKBACK_RESISTANCE, AkatsukiLeaderBossRules.KNOCKBACK_RESISTANCE)
                .add(Attributes.FOLLOW_RANGE, 56.0D);
    }

    private static NinjaJutsuProfile createRangedProfile() {
        return new NinjaJutsuProfile.Builder()
                .rangedDistances(9.0D, 28.0D)
                .closeThreatDistance(7.0D)
                .criticalHealthRatio(0.33F)
                .globalCooldownTicks(44)
                .handSealWindupTicks(8)
                .vacuumSpheres(true, 95, 30, 6.0F, 34, 1.45D)
                .build();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_CHIBAKU_CHANNELING, false);
        builder.define(DATA_PHASE_SHIELD, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new NinjaJutsuAttackGoal<>(this, createRangedProfile()));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.18D, true));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getPhase() {
        return Mth.clamp(this.entityData.get(DATA_PHASE), 1, 3);
    }

    private void setPhase(int phase) {
        int clamped = Mth.clamp(phase, 1, 3);
        this.entityData.set(DATA_PHASE, clamped);
        String key = switch (clamped) {
            case 2 -> "entity.shinobi.akatsuki_leader_boss.phase2";
            case 3 -> "entity.shinobi.akatsuki_leader_boss.phase3";
            default -> "entity.shinobi.akatsuki_leader_boss.phase1";
        };
        this.bossEvent.setName(Component.translatable(key).withStyle(
                clamped == 3 ? ChatFormatting.WHITE : ChatFormatting.GOLD, ChatFormatting.BOLD));
        this.bossEvent.setColor(clamped == 3 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
    }

    public boolean isChibakuChanneling() {
        return this.entityData.get(DATA_CHIBAKU_CHANNELING);
    }

    public int getPhaseShieldTicks() {
        return this.entityData.get(DATA_PHASE_SHIELD);
    }

    public void setArenaAltarPos(@Nullable BlockPos altarPos) {
        this.arenaAltarPos = altarPos != null ? altarPos.immutable() : null;
    }

    @Nullable
    public BlockPos getArenaAltarPos() {
        return this.arenaAltarPos;
    }

    @Override
    public boolean isDuelActive() {
        return this.duelActive;
    }

    @Override
    public boolean isPhaseTwo() {
        return this.getPhase() >= 2;
    }

    @Override
    public boolean canWalkOnWater() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        ShinobiWaterWalkHelper.tickWaterWalk(this);
    }

    /**
     * ValleyArenaManager summon callback wired in {@code ShinobiMod}.
     */
    public static boolean summonFromAltar(ServerLevel level, BlockPos altarPos, ServerPlayer summoner) {
        AkatsukiLeaderBossEntity boss = ShinobiEntities.AKATSUKI_LEADER_BOSS.get().create(level, EntitySpawnReason.EVENT);
        if (boss == null) {
            return false;
        }
        AABB scan = new AABB(altarPos).inflate(48.0D);
        int nearbyPlayers = Math.max(1, level.getEntitiesOfClass(ServerPlayer.class, scan,
                p -> p.isAlive() && !p.isSpectator()).size());
        double scaledHp = AkatsukiLeaderBossRules.calculateScaledMaxHealth(nearbyPlayers);
        var maxHpAttr = boss.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(scaledHp);
        }
        boss.setHealth((float) scaledHp);
        boss.setArenaAltarPos(altarPos);
        boss.setPos(altarPos.getX() + 0.5D, altarPos.getY() + 1.5D, altarPos.getZ() + 0.5D);
        boss.setPersistenceRequired();
        boss.setTarget(summoner);
        level.addFreshEntity(boss);

        level.playSound(null, altarPos, ShinobiSounds.AKATSUKI_LEADER_SUMMON.get(),
                SoundSource.HOSTILE, 1.35F, 1.0F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                altarPos.getX() + 0.5D, altarPos.getY() + 2.0D, altarPos.getZ() + 0.5D,
                40, 1.2D, 1.4D, 1.2D, 0.08D);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, scan, LivingEntity::isAlive)) {
            p.sendSystemMessage(Component.translatable("shinobi.boss.akatsuki_leader.summoned")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        }
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.phaseShieldTicks > 0) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK.value(),
                    SoundSource.HOSTILE, 0.75F, 1.2F);
            return false;
        }
        float currentHp = this.getHealth();
        float maxHp = this.getMaxHealth();
        int currentPhase = this.getPhase();
        var eval = AkatsukiLeaderBossRules.evaluateDamageAndPhase(currentHp, maxHp, currentPhase, amount);
        float effectiveDamage = Math.max(0.0F, currentHp - eval.resultingHp());

        boolean hit = super.hurtServer(serverLevel, source, effectiveDamage);
        if (!hit) {
            return false;
        }

        java.util.UUID contributorId = resolveContributorUuid(source.getEntity());
        if (contributorId != null && effectiveDamage > 0.0F) {
            this.damageByPlayer.merge(contributorId, effectiveDamage, Float::sum);
        }

        if (this.chibakuChannelTicks > 0) {
            this.chibakuInterruptDamage += effectiveDamage;
            if (AkatsukiLeaderBossRules.isChibakuInterrupted(this.chibakuInterruptDamage)) {
                interruptChibaku(serverLevel);
            }
        }

        if (eval.triggeredTransition() && this.isAlive()) {
            enterPhase(serverLevel, eval.nextPhase());
        }
        return true;
    }

    private void enterPhase(ServerLevel level, int nextPhase) {
        this.setPhase(nextPhase);
        this.phaseShieldTicks = AkatsukiLeaderBossRules.PHASE_SHIELD_TICKS;
        this.entityData.set(DATA_PHASE_SHIELD, this.phaseShieldTicks);
        this.chibakuChannelTicks = 0;
        this.entityData.set(DATA_CHIBAKU_CHANNELING, false);
        this.shinraWindup = 0;
        this.banshoWindup = 0;

        level.playSound(null, this.blockPosition(), ShinobiSounds.AKATSUKI_LEADER_SUMMON.get(),
                SoundSource.HOSTILE, 1.25F, nextPhase == 3 ? 0.85F : 1.05F);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE,
                this.getX(), this.getY() + 1.2D, this.getZ(), 35, 1.8D, 1.2D, 1.8D, 0.05D);

        // Gently push nearby fighters away during phase transition shield
        AABB pushBox = this.getBoundingBox().inflate(7.5D);
        for (Player player : level.getEntitiesOfClass(Player.class, pushBox, LivingEntity::isAlive)) {
            Vec3 away = player.position().subtract(this.position());
            Vec3 h = new Vec3(away.x, 0.0D, away.z);
            Vec3 dir = h.lengthSqr() > 1.0E-4D ? h.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            player.push(dir.x * 1.15D, 0.42D, dir.z * 1.15D);
            player.needsSync = true;
        }

        if (nextPhase == 3) {
            PathEchoEntity.discardEchoesForBoss(this.getUUID());
            this.chibakuCooldown = 60;
        }

        String msgKey = nextPhase == 2
                ? "shinobi.boss.akatsuki_leader.phase2_start"
                : "shinobi.boss.akatsuki_leader.phase3_start";
        notifyArenaPlayers(level, Component.translatable(msgKey)
                .withStyle(nextPhase == 3 ? ChatFormatting.DARK_RED : ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
    }

    private void interruptChibaku(ServerLevel level) {
        this.chibakuChannelTicks = 0;
        this.chibakuInterruptDamage = 0.0F;
        this.entityData.set(DATA_CHIBAKU_CHANNELING, false);
        this.staggerTicks = AkatsukiLeaderBossRules.CHIBAKU_STAGGER_TICKS;
        this.chibakuCooldown = AkatsukiLeaderBossRules.CHIBAKU_COOLDOWN_TICKS;
        level.playSound(null, this.blockPosition(), SoundEvents.ANVIL_BREAK,
                SoundSource.HOSTILE, 1.2F, 0.85F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                this.getX(), this.getY() + 6.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        notifyArenaPlayers(level, Component.translatable("shinobi.boss.akatsuki_leader.chibaku_interrupted")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / Math.max(1.0F, this.getMaxHealth()), 0.0F, 1.0F));
        updateBossBarPlayers(level);

        if (handleLeashAndEmptyArena(level)) {
            return;
        }

        if (this.phaseShieldTicks > 0) {
            this.phaseShieldTicks--;
            this.entityData.set(DATA_PHASE_SHIELD, this.phaseShieldTicks);
            return;
        }

        if (this.staggerTicks > 0) {
            this.staggerTicks--;
            this.getNavigation().stop();
            return;
        }

        tickAttacks(level);
        if (this.chibakuChannelTicks <= 0) {
            tickStuckRecovery();
        }
    }

    private void tickStuckRecovery() {
        if (this.stuckRecoveryCooldown > 0) {
            this.stuckRecoveryCooldown--;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.distanceToSqr(target) < 6.25D) {
            this.stuckTicks = 0;
            this.lastCheckX = this.getX();
            this.lastCheckZ = this.getZ();
            return;
        }
        this.stuckTicks++;
        if (this.stuckTicks < AkatsukiLeaderBossRules.STUCK_CHECK_TICKS) {
            return;
        }
        double dx = this.getX() - this.lastCheckX;
        double dz = this.getZ() - this.lastCheckZ;
        double distSq = dx * dx + dz * dz;
        if (AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(this.stuckTicks, distSq, this.stuckRecoveryCooldown, true)) {
            Vec3 toward = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
            if (toward.lengthSqr() > 1.0E-4D) {
                Vec3 dir = toward.normalize();
                this.setDeltaMovement(dir.x * 0.48D, 0.40D, dir.z * 0.48D);
                this.needsSync = true;
            }
            this.stuckRecoveryCooldown = AkatsukiLeaderBossRules.STUCK_RECOVERY_COOLDOWN_TICKS;
        }
        this.stuckTicks = 0;
        this.lastCheckX = this.getX();
        this.lastCheckZ = this.getZ();
    }

    private void updateBossBarPlayers(ServerLevel level) {
        double rangeSqr = AkatsukiLeaderBossRules.BOSS_BAR_RANGE * AkatsukiLeaderBossRules.BOSS_BAR_RANGE;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) <= rangeSqr) {
                this.bossEvent.addPlayer(player);
            } else {
                this.bossEvent.removePlayer(player);
            }
        }
    }

    private boolean handleLeashAndEmptyArena(ServerLevel level) {
        if (this.arenaAltarPos == null) {
            return false;
        }
        double distSqr = this.blockPosition().distSqr(this.arenaAltarPos);
        if (distSqr > AkatsukiLeaderBossRules.LEASH_RADIUS * AkatsukiLeaderBossRules.LEASH_RADIUS) {
            this.teleportTo(this.arenaAltarPos.getX() + 0.5D, this.arenaAltarPos.getY() + 1.5D, this.arenaAltarPos.getZ() + 0.5D);
            this.setDeltaMovement(Vec3.ZERO);
        }

        AABB playerScan = new AABB(this.arenaAltarPos).inflate(AkatsukiLeaderBossRules.DESPAWN_PLAYER_RADIUS);
        boolean anyPlayer = !level.getEntitiesOfClass(ServerPlayer.class, playerScan,
                p -> p.isAlive() && !p.isSpectator()).isEmpty();
        if (anyPlayer) {
            this.emptyArenaTicks = 0;
            return false;
        }

        this.emptyArenaTicks++;
        if (AkatsukiLeaderBossRules.isEmptyArenaExpired(this.emptyArenaTicks)) {
            PathEchoEntity.discardEchoesForBoss(this.getUUID());
            this.bossEvent.removeAllPlayers();
            ValleyArenaManager.completeArenaEncounter(level, this.arenaAltarPos, false);
            this.discard();
            return true;
        }
        return false;
    }

    private void tickAttacks(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        int phase = this.getPhase();
        if (this.shinraCooldown > 0) this.shinraCooldown--;
        if (this.banshoCooldown > 0) this.banshoCooldown--;
        if (this.echoCooldown > 0) this.echoCooldown--;
        if (this.chibakuCooldown > 0) this.chibakuCooldown--;

        // Active Chibaku channel (Phase 3)
        if (this.chibakuChannelTicks > 0) {
            this.getNavigation().stop();
            int elapsed = AkatsukiLeaderBossRules.CHIBAKU_CHANNEL_TICKS - this.chibakuChannelTicks;
            if (elapsed % AkatsukiLeaderBossRules.CHIBAKU_PULSE_INTERVAL_TICKS == 0) {
                applyChibakuPulse(level);
            }
            this.chibakuChannelTicks--;
            if (this.chibakuChannelTicks == 0) {
                triggerChibakuCollapse(level);
            }
            return;
        }

        // Shinra windup -> execute
        if (this.shinraWindup > 0) {
            this.shinraWindup--;
            if (this.shinraWindup == 0) {
                executeShinraPush(level);
            }
            return;
        }

        // Bansho windup -> execute
        if (this.banshoWindup > 0) {
            this.banshoWindup--;
            if (this.banshoWindup == 0) {
                executeBanshoPull(level, target);
            }
            return;
        }

        // Start Phase 3 Chibaku
        if (phase >= 3 && this.chibakuCooldown <= 0) {
            startChibaku(level);
            return;
        }

        // Phase 2 Path Echo summons
        if (phase == 2 && this.echoCooldown <= 0
                && AkatsukiLeaderBossRules.canSpawnMoreEchoes(PathEchoEntity.countEchoesForBoss(this.getUUID()))) {
            spawnPathEcho(level, target);
            this.echoCooldown = 260;
        }

        double dist = this.distanceTo(target);
        if (dist <= 7.5D && this.shinraCooldown <= 0) {
            this.shinraWindup = AkatsukiLeaderBossRules.SHINRA_WINDUP_TICKS;
            this.shinraCooldown = phase >= 3 ? 110 : 150;
            spawnVisualEffect(level, JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH,
                    this.position(), AkatsukiLeaderBossRules.SHINRA_WINDUP_TICKS);
            level.playSound(null, this.blockPosition(), ShinobiSounds.SHINRA_TENSEI.get(),
                    SoundSource.HOSTILE, 0.9F, 1.3F);
            return;
        }

        if (phase >= 2 && dist >= 7.0D && dist <= AkatsukiLeaderBossRules.BANSHO_RADIUS && this.banshoCooldown <= 0) {
            this.banshoWindup = AkatsukiLeaderBossRules.BANSHO_WINDUP_TICKS;
            this.banshoCooldown = phase >= 3 ? 140 : 190;
            spawnVisualEffect(level, JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH,
                    target.position(), AkatsukiLeaderBossRules.BANSHO_WINDUP_TICKS);
            level.playSound(null, this.blockPosition(), ShinobiSounds.AKATSUKI_LEADER_GRAVITY_PULL.get(),
                    SoundSource.HOSTILE, 1.15F, 1.0F);
        }
    }

    private void startChibaku(ServerLevel level) {
        this.chibakuChannelTicks = AkatsukiLeaderBossRules.CHIBAKU_CHANNEL_TICKS;
        this.chibakuInterruptDamage = 0.0F;
        this.chibakuCenter = this.position().add(0.0D, 10.0D, 0.0D);
        this.entityData.set(DATA_CHIBAKU_CHANNELING, true);
        this.chibakuCooldown = AkatsukiLeaderBossRules.CHIBAKU_COOLDOWN_TICKS;

        spawnVisualEffect(level, JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE,
                this.chibakuCenter, AkatsukiLeaderBossRules.CHIBAKU_CHANNEL_TICKS + 12);
        level.playSound(null, this.blockPosition(), ShinobiSounds.AKATSUKI_LEADER_CHIBAKU.get(),
                SoundSource.HOSTILE, 1.5F, 0.9F);
        notifyArenaPlayers(level, Component.translatable("shinobi.boss.akatsuki_leader.chibaku_start")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    private void applyChibakuPulse(ServerLevel level) {
        Vec3 center = this.chibakuCenter != null ? this.chibakuCenter : this.position().add(0.0D, 10.0D, 0.0D);
        AABB box = new AABB(BlockPos.containing(center)).inflate(AkatsukiLeaderBossRules.CHIBAKU_PULL_RADIUS);
        for (Player player : level.getEntitiesOfClass(Player.class, box, p -> p.isAlive() && !p.isSpectator())) {
            Vec3 toCenter = center.subtract(player.position());
            Vec3 pull = toCenter.lengthSqr() > 1.0E-4D ? toCenter.normalize().scale(0.55D) : Vec3.ZERO;
            player.push(pull.x, 0.16D, pull.z);
            player.needsSync = true;
            player.hurtServer(level, this.damageSources().mobAttack(this), AkatsukiLeaderBossRules.CHIBAKU_PULSE_DAMAGE);
        }
    }

    private void triggerChibakuCollapse(ServerLevel level) {
        this.entityData.set(DATA_CHIBAKU_CHANNELING, false);
        this.chibakuInterruptDamage = 0.0F;
        Vec3 impact = this.chibakuCenter != null ? this.chibakuCenter : this.position().add(0.0D, 4.0D, 0.0D);
        AABB box = new AABB(BlockPos.containing(impact)).inflate(AkatsukiLeaderBossRules.CHIBAKU_PULL_RADIUS);
        for (Player player : level.getEntitiesOfClass(Player.class, box, p -> p.isAlive() && !p.isSpectator())) {
            player.hurtServer(level, this.damageSources().mobAttack(this), AkatsukiLeaderBossRules.CHIBAKU_COLLAPSE_DAMAGE);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, this.getY() + 1.5D, impact.z, 2, 1.5D, 0.5D, 1.5D, 0.0D);
        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 1.4F, 0.7F);
    }

    private void executeShinraPush(ServerLevel level) {
        AABB box = this.getBoundingBox().inflate(AkatsukiLeaderBossRules.SHINRA_RADIUS);
        for (Player player : level.getEntitiesOfClass(Player.class, box, p -> p.isAlive() && !p.isSpectator())) {
            Vec3 delta = player.position().subtract(this.position());
            Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
            Vec3 dir = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            player.push(dir.x * 1.45D, 0.48D, dir.z * 1.45D);
            player.needsSync = true;
            player.hurtServer(level, this.damageSources().mobAttack(this), AkatsukiLeaderBossRules.SHINRA_DAMAGE);
        }
        spawnVisualEffect(level, JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE,
                this.position(), com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility.VISUAL_LIFE_TICKS);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, this.blockPosition(), ShinobiSounds.SHINRA_TENSEI.get(), SoundSource.HOSTILE, 1.3F, 0.9F);
    }

    private void executeBanshoPull(ServerLevel level, LivingEntity target) {
        JutsuVisualEffectEntity pullFx = JutsuVisualEffectEntity.create(
                level, target.getX(), target.getY() + 0.9D, target.getZ(),
                JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL,
                com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility.VISUAL_LIFE_TICKS,
                this.getYRot());
        pullFx.setCasterUUID(this.getUUID());
        pullFx.setOriginPos((float) this.getX(), (float) (this.getY() + 1.1D), (float) this.getZ());
        level.addFreshEntity(pullFx);

        Vec3 toBoss = this.position().subtract(target.position());
        if (toBoss.lengthSqr() > 1.0E-4D) {
            Vec3 pull = toBoss.normalize().scale(1.65D);
            target.push(pull.x, 0.35D, pull.z);
            target.needsSync = true;
        }
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0));
        if (target.distanceTo(this) <= 10.0D) {
            target.hurtServer(level, this.damageSources().mobAttack(this), AkatsukiLeaderBossRules.BANSHO_FOLLOWUP_DAMAGE);
        }
    }

    private void spawnPathEcho(ServerLevel level, LivingEntity target) {
        PathEchoEntity echo = ShinobiEntities.PATH_ECHO.get().create(level, EntitySpawnReason.EVENT);
        if (echo == null) {
            return;
        }
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        echo.setPos(this.getX() + Math.cos(angle) * 3.5D, this.getY() + 0.2D, this.getZ() + Math.sin(angle) * 3.5D);
        echo.setOwnerBossUuid(this.getUUID());
        echo.setTarget(target);
        level.addFreshEntity(echo);
        level.sendParticles(ParticleTypes.SOUL, echo.getX(), echo.getY() + 1.0D, echo.getZ(), 16, 0.4D, 0.6D, 0.4D, 0.02D);
    }

    private void spawnVisualEffect(ServerLevel level, int visualType, Vec3 pos, int maxLife) {
        JutsuVisualEffectEntity fx = ShinobiEntities.JUTSU_VISUAL_EFFECT.get().create(level, EntitySpawnReason.EVENT);
        if (fx != null) {
            fx.setPos(pos.x, pos.y, pos.z);
            fx.setVisualType(visualType);
            fx.setMaxLife(maxLife);
            fx.setEffectYaw(this.getYRot());
            fx.setEffectDamage(0.0F);
            level.addFreshEntity(fx);
        }
    }

    private void notifyArenaPlayers(ServerLevel level, Component msg) {
        AABB box = this.getBoundingBox().inflate(AkatsukiLeaderBossRules.BOSS_BAR_RANGE);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box, LivingEntity::isAlive)) {
            player.sendSystemMessage(msg);
        }
    }

    @Nullable
    private static java.util.UUID resolveContributorUuid(@Nullable net.minecraft.world.entity.Entity entity) {
        if (entity instanceof Player p) {
            return p.getUUID();
        }
        if (entity instanceof com.hamzazengin.shinobi.entity.ShadowCloneEntity clone && clone.getOwnerUUID() != null) {
            return clone.getOwnerUUID();
        }
        if (entity instanceof com.hamzazengin.shinobi.entity.ShinobiSummonEntity summon && summon.getOwnerUUID() != null) {
            return summon.getOwnerUUID();
        }
        return null;
    }

    @Override
    public void die(DamageSource source) {
        PathEchoEntity.discardEchoesForBoss(this.getUUID());
        this.bossEvent.removeAllPlayers();
        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.arenaAltarPos != null) {
                ValleyArenaManager.completeArenaEncounter(serverLevel, this.arenaAltarPos, true);
            }
            java.util.UUID killerId = resolveContributorUuid(source.getEntity());
            awardHeroicReputation(serverLevel, killerId);
            serverLevel.playSound(null, this.blockPosition(), ShinobiSounds.AKATSUKI_BOSS_DEATH.get(),
                    SoundSource.HOSTILE, 1.3F, 0.85F);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.getX(), this.getY() + 1.2D, this.getZ(), 2, 1.0D, 0.8D, 1.0D, 0.0D);
            for (BossDefeatHook hook : DEFEAT_HOOKS) {
                hook.onBossDefeated(serverLevel, this, this.arenaAltarPos);
            }
        }
        this.damageByPlayer.clear();
        super.die(source);
    }

    private void awardHeroicReputation(ServerLevel serverLevel, @Nullable java.util.UUID killerId) {
        AABB box = this.getBoundingBox().inflate(AkatsukiLeaderBossRules.REWARD_RADIUS);
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, box, LivingEntity::isAlive)) {
            float dmg = this.damageByPlayer.getOrDefault(player.getUUID(), 0.0F);
            boolean isKiller = player.getUUID().equals(killerId);
            if (!AkatsukiLeaderBossRules.meetsRewardContribution(dmg, isKiller)) {
                player.sendSystemMessage(Component.translatable("shinobi.boss.akatsuki_leader.insufficient_contribution")
                        .withStyle(ChatFormatting.YELLOW));
                continue;
            }
            for (com.hamzazengin.shinobi.village.ShinobiVillage village : com.hamzazengin.shinobi.village.ShinobiVillage.values()) {
                com.hamzazengin.shinobi.village.VillageReputationService.modifyReputation(
                        player, village, AkatsukiLeaderBossRules.HEROIC_REPUTATION_REWARD, false);
            }
            com.hamzazengin.shinobi.village.VillageReputationService.syncToPlayer(player);
            player.giveExperiencePoints(AkatsukiLeaderBossRules.BONUS_VICTORY_XP);
            var ninjaData = player.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA);
            if (ninjaData != null) {
                ninjaData.unlockAbility(com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility.SHINRA_ID);
                ninjaData.unlockAbility(com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility.BANSHO_TENIN_ID);
                ninjaData.unlockAbility(com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiAbility.CHIBAKU_TENSEI_ID);
            }
            player.sendSystemMessage(Component.translatable(
                    "shinobi.boss.akatsuki_leader.heroic_victory",
                    AkatsukiLeaderBossRules.HEROIC_REPUTATION_REWARD)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    /**
     * Dual-target Chibaku interrupt: damage dealt to the airborne core counts toward
     * the same 90.0f interrupt threshold as direct damage to the boss.
     */
    public void recordChibakuCoreDamage(ServerLevel serverLevel, float coreDamage) {
        if (this.chibakuChannelTicks <= 0 || coreDamage <= 0.0F || !this.isAlive()) {
            return;
        }
        this.chibakuInterruptDamage += coreDamage;
        if (AkatsukiLeaderBossRules.isChibakuInterrupted(this.chibakuInterruptDamage)) {
            interruptChibaku(serverLevel);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        PathEchoEntity.discardEchoesForBoss(this.getUUID());
        this.damageByPlayer.clear();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("BossPhase", this.getPhase());
        if (this.arenaAltarPos != null) {
            output.putLong("ArenaAltarPos", this.arenaAltarPos.asLong());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setPhase(input.getIntOr("BossPhase", 1));
        long packed = input.getLongOr("ArenaAltarPos", Long.MIN_VALUE);
        if (packed != Long.MIN_VALUE) {
            this.arenaAltarPos = BlockPos.of(packed);
        }
    }
}
