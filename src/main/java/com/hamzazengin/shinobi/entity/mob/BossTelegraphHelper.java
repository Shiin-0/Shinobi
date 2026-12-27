package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * Shared state-machine and visual/audio telegraph helper for boss special attack windups.
 * Ensures previously instant boss abilities enter a 10-16 tick windup window with
 * movement slowdown, target direction/position locking, warning particles, and audio cues
 * before executing at tick 0.
 */
public final class BossTelegraphHelper {

    public static final int MIN_WINDUP_TICKS = 10;
    public static final int MAX_WINDUP_TICKS = 16;
    public static final double WINDUP_MOVEMENT_SPEED_MODIFIER = 0.38D;
    public static final double WINDUP_HORIZONTAL_VELOCITY_SCALE = 0.45D;

    private static final PowerParticleOption DRAGON_BREATH_PARTICLE =
            PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F);
    private static final DustParticleOptions GOLDEN_WARNING_DUST =
            new DustParticleOptions(0xFFD700, 1.35F);
    private static final DustParticleOptions PURPLE_WARNING_DUST =
            new DustParticleOptions(0xAA33FF, 1.35F);

    public enum TelegraphType {
        NONE(0),
        AMATERASU_BURST(14),
        SUSANOO_SLASH(16),
        SUSANOO_SHOCKWAVE(15),
        CHAKRA_DASH(10),
        NATURE_SHOCKWAVE(16),
        CHUNIN_SHOCKWAVE(14);

        private final int defaultWindupTicks;

        TelegraphType(int defaultWindupTicks) {
            this.defaultWindupTicks = defaultWindupTicks;
        }

        public int getDefaultWindupTicks() {
            return this.defaultWindupTicks;
        }
    }

    private BossTelegraphHelper() {
    }

    /**
     * Advances a windup countdown by one server tick, clamping at 0.
     */
    public static int tickWindup(int remaining) {
        return remaining > 0 ? remaining - 1 : 0;
    }

    /**
     * Returns true ONLY on the exact transition tick where windup reaches 0 from a positive count.
     */
    public static boolean isReadyToExecute(int before, int after) {
        return before > 0 && after == 0;
    }

    /**
     * Returns true when an active telegraph windup is currently counting down.
     */
    public static boolean isWindingUp(@Nullable TelegraphType type, int remaining) {
        return type != null && type != TelegraphType.NONE && remaining > 0;
    }

    public static int getDefaultWindupTicks(@Nullable TelegraphType type) {
        return type != null ? type.getDefaultWindupTicks() : 0;
    }

    /**
     * Normalized windup completion progress in [0.0F, 1.0F].
     */
    public static float getWindupProgress(int remaining, int totalTicks) {
        if (totalTicks <= 0) {
            return remaining <= 0 ? 1.0F : 0.0F;
        }
        return 1.0F - Mth.clamp((float) remaining / (float) totalTicks, 0.0F, 1.0F);
    }

    /**
     * Computes a normalized 3D direction vector from origin to targetPos, falling back cleanly.
     */
    public static Vec3 computeLockedDirection(Vec3 origin, @Nullable Vec3 targetPos, @Nullable Vec3 fallbackLook) {
        if (targetPos != null) {
            Vec3 delta = targetPos.subtract(origin);
            if (delta.lengthSqr() > 1.0E-5D) {
                return delta.normalize();
            }
        }
        if (fallbackLook != null && fallbackLook.lengthSqr() > 1.0E-5D) {
            return fallbackLook.normalize();
        }
        return new Vec3(0.0D, 0.0D, 1.0D);
    }

    /**
     * Computes a normalized horizontal XZ direction vector for dashes and ground waves.
     */
    public static Vec3 computeHorizontalDirection(Vec3 origin, @Nullable Vec3 targetPos, @Nullable Vec3 fallbackLook) {
        if (targetPos != null) {
            Vec3 delta = new Vec3(targetPos.x - origin.x, 0.0D, targetPos.z - origin.z);
            if (delta.lengthSqr() > 1.0E-5D) {
                return delta.normalize();
            }
        }
        if (fallbackLook != null) {
            Vec3 horizFallback = new Vec3(fallbackLook.x, 0.0D, fallbackLook.z);
            if (horizFallback.lengthSqr() > 1.0E-5D) {
                return horizFallback.normalize();
            }
        }
        return new Vec3(0.0D, 0.0D, 1.0D);
    }

    /**
     * Resolves telegraph direction, preserving an explicit lockedDir when present instead of recomputing 3D aim.
     */
    public static Vec3 resolveTelegraphDirection(
            Vec3 origin,
            @Nullable Vec3 lockedTargetPos,
            @Nullable Vec3 lockedDir,
            @Nullable Vec3 fallbackLook) {
        if (lockedDir != null && lockedDir.lengthSqr() > 1.0E-5D) {
            return lockedDir.normalize();
        }
        return computeLockedDirection(origin, lockedTargetPos, fallbackLook);
    }

    /**
     * Pure windup execution readiness check for unit tests and entity execution guards.
     */
    public static boolean canExecuteWindupState(
            boolean mobAlive,
            boolean targetAlive,
            double distSq,
            double maxTargetDistSq) {
        if (!mobAlive || !targetAlive) {
            return false;
        }
        return maxTargetDistSq <= 0.0D || distSq <= maxTargetDistSq;
    }

    /**
     * Validates that both the boss and target are alive/not dying and within maxTargetDistSq (if positive).
     */
    public static boolean canExecuteWindup(
            @Nullable LivingEntity mob,
            @Nullable LivingEntity target,
            double maxTargetDistSq) {
        if (mob == null || !mob.isAlive() || mob.isDeadOrDying()) {
            return false;
        }
        if (target == null || !target.isAlive() || target.isDeadOrDying()) {
            return false;
        }
        return canExecuteWindupState(true, true, mob.distanceToSqr(target), maxTargetDistSq);
    }

    /**
     * Checks whether at least one live, non-spectator target matching {@code targetPredicate} is within {@code radius}.
     */
    public static boolean hasValidTargetInRadius(
            @Nullable ServerLevel serverLevel,
            @Nullable LivingEntity mob,
            double radius,
            Predicate<LivingEntity> targetPredicate) {
        if (serverLevel == null || mob == null || !mob.isAlive() || mob.isDeadOrDying() || radius <= 0.0D || targetPredicate == null) {
            return false;
        }
        double radiusSq = radius * radius;
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(radius))) {
            if (entity != mob && entity.isAlive() && !entity.isDeadOrDying() && !entity.isSpectator()
                    && entity.distanceToSqr(mob) <= radiusSq
                    && targetPredicate.test(entity)) {
                return true;
            }
        }
        return false;
    }

    public static double getDefaultShockwaveRadius(@Nullable TelegraphType type) {
        if (type == null) {
            return 0.0D;
        }
        return switch (type) {
            case SUSANOO_SHOCKWAVE, NATURE_SHOCKWAVE -> 5.5D;
            case CHUNIN_SHOCKWAVE -> 4.5D;
            default -> 0.0D;
        };
    }

    /**
     * Scales horizontal movement velocity during windup while preserving vertical velocity/gravity.
     */
    public static Vec3 applyWindupSlowdown(Vec3 currentVelocity, double horizontalScale) {
        double scale = Mth.clamp(horizontalScale, 0.0D, 1.0D);
        return new Vec3(currentVelocity.x * scale, currentVelocity.y, currentVelocity.z * scale);
    }

    /**
     * Stops navigation, zeroes horizontal XZ velocity while preserving gravity, and locks gaze onto the telegraphed target position.
     */
    public static void applyWindupMovementControl(@Nullable Mob mob, @Nullable Vec3 lockedTargetPos) {
        if (mob == null) {
            return;
        }
        mob.getNavigation().stop();
        Vec3 currentVel = mob.getDeltaMovement();
        mob.setDeltaMovement(0.0D, currentVel.y, 0.0D);
        if (lockedTargetPos != null) {
            mob.getLookControl().setLookAt(lockedTargetPos.x, lockedTargetPos.y, lockedTargetPos.z, 45.0F, 45.0F);
        }
    }

    /**
     * Returns the deferred SoundEvent holder associated with a telegraph windup type, or null for NONE.
     */
    @Nullable
    public static DeferredHolder<SoundEvent, SoundEvent> getTelegraphSoundHolder(@Nullable TelegraphType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case NONE -> null;
            case AMATERASU_BURST -> ShinobiSounds.SHARINGAN_ACTIVATE;
            case SUSANOO_SLASH, SUSANOO_SHOCKWAVE -> ShinobiSounds.SUSANOO_ARMOR;
            case NATURE_SHOCKWAVE -> ShinobiSounds.SAGE_BOSS_ROAR;
            case CHAKRA_DASH, CHUNIN_SHOCKWAVE -> ShinobiSounds.SEAL_A;
        };
    }

    public static float getTelegraphSoundVolume(@Nullable TelegraphType type) {
        if (type == null || type == TelegraphType.NONE) {
            return 0.0F;
        }
        return switch (type) {
            case AMATERASU_BURST -> 1.20F;
            case SUSANOO_SLASH -> 1.15F;
            case SUSANOO_SHOCKWAVE -> 1.10F;
            case CHAKRA_DASH -> 1.05F;
            case NATURE_SHOCKWAVE -> 1.25F;
            case CHUNIN_SHOCKWAVE -> 1.15F;
            case NONE -> 0.0F;
        };
    }

    public static float getTelegraphSoundPitch(@Nullable TelegraphType type) {
        if (type == null || type == TelegraphType.NONE) {
            return 1.0F;
        }
        return switch (type) {
            case AMATERASU_BURST -> 1.12F;
            case SUSANOO_SLASH -> 0.85F;
            case SUSANOO_SHOCKWAVE -> 0.72F;
            case CHAKRA_DASH -> 1.15F;
            case NATURE_SHOCKWAVE -> 0.72F;
            case CHUNIN_SHOCKWAVE -> 0.88F;
            case NONE -> 1.0F;
        };
    }

    /**
     * Plays the warning audio cue at the start of a telegraph windup.
     */
    public static void emitTelegraphSound(ServerLevel serverLevel, Mob mob, TelegraphType type) {
        if (serverLevel == null || mob == null || type == null || type == TelegraphType.NONE) {
            return;
        }
        DeferredHolder<SoundEvent, SoundEvent> holder = getTelegraphSoundHolder(type);
        if (holder != null) {
            serverLevel.playSound(null, mob.blockPosition(), holder.get(),
                    SoundSource.HOSTILE, getTelegraphSoundVolume(type), getTelegraphSoundPitch(type));
        }
    }

    /**
     * Emits telegraph warning particles appropriate to the active windup type and completion progress.
     */
    public static void emitTelegraphParticles(
            ServerLevel serverLevel,
            Mob mob,
            TelegraphType type,
            @Nullable Vec3 lockedTargetPos,
            @Nullable Vec3 lockedDir,
            int remainingTicks,
            int totalTicks) {
        emitTelegraphParticles(serverLevel, mob, type, lockedTargetPos, lockedDir,
                remainingTicks, totalTicks, getDefaultShockwaveRadius(type));
    }

    /**
     * Emits telegraph warning particles with an explicit shockwave outer ring radius.
     */
    public static void emitTelegraphParticles(
            ServerLevel serverLevel,
            Mob mob,
            TelegraphType type,
            @Nullable Vec3 lockedTargetPos,
            @Nullable Vec3 lockedDir,
            int remainingTicks,
            int totalTicks,
            double shockwaveRadius) {
        if (serverLevel == null || mob == null || type == null || type == TelegraphType.NONE) {
            return;
        }
        float progress = getWindupProgress(remainingTicks, totalTicks);
        Vec3 dir = resolveTelegraphDirection(mob.getEyePosition(), lockedTargetPos, lockedDir, mob.getLookAngle());

        switch (type) {
            case AMATERASU_BURST -> emitAmaterasuTelegraph(serverLevel, mob, lockedTargetPos, dir, progress);
            case SUSANOO_SLASH -> emitSusanooSlashTelegraph(serverLevel, mob, dir, progress);
            case SUSANOO_SHOCKWAVE -> emitSusanooShockwaveTelegraph(serverLevel, mob, progress, shockwaveRadius);
            case CHAKRA_DASH -> emitChakraDashTelegraph(serverLevel, mob, dir, progress);
            case NATURE_SHOCKWAVE -> emitNatureShockwaveTelegraph(serverLevel, mob, progress, shockwaveRadius);
            case CHUNIN_SHOCKWAVE -> emitChuninShockwaveTelegraph(serverLevel, mob, progress, shockwaveRadius);
            case NONE -> {
            }
        }
    }

    private static void emitAmaterasuTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            @Nullable Vec3 lockedTargetPos,
            Vec3 dir,
            float progress) {
        Vec3 eyePos = mob.getEyePosition();
        // Crimson & black ocular sparks around the boss's eyes
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                eyePos.x, eyePos.y, eyePos.z,
                4, 0.22D, 0.14D, 0.22D, 0.02D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                eyePos.x, eyePos.y, eyePos.z,
                2, 0.14D, 0.10D, 0.14D, 0.01D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.FLAME,
                eyePos.x + dir.x * 0.45D, eyePos.y + dir.y * 0.45D, eyePos.z + dir.z * 0.45D,
                2, 0.12D, 0.12D, 0.12D, 0.01D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        // Tightening ground warning ring at the locked target position
        if (lockedTargetPos != null) {
            double ringRadius = Mth.lerp(progress, 2.3D, 0.85D);
            emitParticleRing(serverLevel, ParticleTypes.FLAME,
                    lockedTargetPos.x, lockedTargetPos.y + 0.15D, lockedTargetPos.z,
                    ringRadius, 8, 0.01D);
            emitParticleRing(serverLevel, ParticleTypes.SOUL_FIRE_FLAME,
                    lockedTargetPos.x, lockedTargetPos.y + 0.25D, lockedTargetPos.z,
                    ringRadius * 0.75D, 6, 0.02D);
        }
    }

    private static void emitSusanooSlashTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            Vec3 dir,
            float progress) {
        double chargeRadius = Mth.lerp(progress, 1.1D, 1.9D);
        emitParticleRing(serverLevel, ParticleTypes.WITCH,
                mob.getX(), mob.getY() + 0.9D, mob.getZ(),
                chargeRadius, 8, 0.02D);

        Vec3 horiz = new Vec3(dir.x, 0.0D, dir.z);
        Vec3 forward = horiz.lengthSqr() > 1.0E-5D ? horiz.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);

        // Sweeping purple arc charge in front of the boss along the locked slash trajectory
        for (int i = -3; i <= 3; i++) {
            double angleOffset = i * 0.26D;
            double dist = 1.6D + progress * 1.4D;
            Vec3 arcPos = mob.position()
                    .add(0.0D, 1.05D, 0.0D)
                    .add(forward.scale(Math.cos(angleOffset) * dist))
                    .add(right.scale(Math.sin(angleOffset) * dist));
            serverLevel.sendParticles(DRAGON_BREATH_PARTICLE,
                    arcPos.x, arcPos.y, arcPos.z,
                    1, 0.06D, 0.06D, 0.06D, 0.01D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    private static void emitSusanooShockwaveTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            float progress,
            double shockwaveRadius) {
        double outerRadius = shockwaveRadius > 0.0D ? shockwaveRadius : 5.5D;
        double radius = Mth.lerp(progress, 1.2D, outerRadius);
        double groundY = mob.getY() + 0.15D;
        emitParticleRing(serverLevel, ParticleTypes.WITCH, mob.getX(), groundY, mob.getZ(), radius, 12, 0.02D);
        emitParticleRing(serverLevel, DRAGON_BREATH_PARTICLE, mob.getX(), groundY + 0.2D, mob.getZ(), radius * 0.85D, 8, 0.01D);
        emitParticleRing(serverLevel, PURPLE_WARNING_DUST, mob.getX(), groundY + 0.05D, mob.getZ(), outerRadius, 14, 0.0D);
    }

    private static void emitChakraDashTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            Vec3 dir,
            float progress) {
        double ringRadius = Mth.lerp(progress, 1.3D, 0.55D);
        emitParticleRing(serverLevel, ParticleTypes.ELECTRIC_SPARK,
                mob.getX(), mob.getY() + 0.35D, mob.getZ(),
                ringRadius, 6, 0.03D);
        serverLevel.sendParticles(ParticleTypes.CRIT,
                mob.getX(), mob.getY() + 0.9D, mob.getZ(),
                4, 0.35D, 0.35D, 0.35D, 0.05D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        Vec3 horiz = new Vec3(dir.x, 0.0D, dir.z);
        Vec3 forward = horiz.lengthSqr() > 1.0E-5D ? horiz.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        for (int step = 1; step <= 3; step++) {
            Vec3 marker = mob.position().add(forward.scale(step * 1.1D));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    marker.x, mob.getY() + 0.2D, marker.z,
                    1, 0.08D, 0.05D, 0.08D, 0.01D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    private static void emitNatureShockwaveTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            float progress,
            double shockwaveRadius) {
        double outerRadius = shockwaveRadius > 0.0D ? shockwaveRadius : 5.5D;
        double radius = Mth.lerp(progress, 1.2D, outerRadius);
        double groundY = mob.getY() + 0.15D;
        emitParticleRing(serverLevel, ParticleTypes.HAPPY_VILLAGER, mob.getX(), groundY + 0.1D, mob.getZ(), radius, 12, 0.02D);
        emitParticleRing(serverLevel, ParticleTypes.COMPOSTER, mob.getX(), groundY, mob.getZ(), outerRadius, 14, 0.01D);
    }

    private static void emitChuninShockwaveTelegraph(
            ServerLevel serverLevel,
            Mob mob,
            float progress,
            double shockwaveRadius) {
        double outerRadius = shockwaveRadius > 0.0D ? shockwaveRadius : 4.5D;
        double radius = Mth.lerp(progress, 1.0D, outerRadius);
        double groundY = mob.getY() + 0.15D;
        emitParticleRing(serverLevel, GOLDEN_WARNING_DUST, mob.getX(), groundY, mob.getZ(), radius, 12, 0.0D);
        emitParticleRing(serverLevel, GOLDEN_WARNING_DUST, mob.getX(), groundY + 0.05D, mob.getZ(), outerRadius, 14, 0.0D);
        emitParticleRing(serverLevel, ParticleTypes.ELECTRIC_SPARK, mob.getX(), groundY + 0.2D, mob.getZ(), radius * 0.8D, 8, 0.02D);
        serverLevel.sendParticles(ParticleTypes.CRIT,
                mob.getX(), mob.getY() + 0.9D, mob.getZ(),
                4, 0.4D, 0.3D, 0.4D, 0.04D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    public static void emitParticleRing(
            ServerLevel serverLevel,
            ParticleOptions particle,
            double cx,
            double cy,
            double cz,
            double radius,
            int points,
            double speed) {
        if (serverLevel == null || particle == null || points <= 0) {
            return;
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersNear(
                serverLevel,
                null,
                cx, cy, cz,
                64.0D,
                new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "boss_telegraph_ring"),
                        new Vec3(cx, cy, cz),
                        new Vec3(0.0D, 1.0D, 0.0D),
                        (float) radius,
                        points
                ));
    }
}
