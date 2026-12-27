package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Package-private execution helper for {@link SageTrialBossEntity}'s special attacks:
 * Nature Energy Shockwave, Nature Dash, and Toad Ground Slam.
 */
final class SageTrialBossAttackHelper {

    private SageTrialBossAttackHelper() {
    }

    static double getToadGroundSlamRadius(boolean phaseTwo) {
        return phaseTwo ? 6.0D : 4.8D;
    }

    static float getToadGroundSlamDamage(boolean phaseTwo) {
        return phaseTwo ? 6.0F : 4.5F;
    }

    static void performNatureEnergyShockwave(SageTrialBossEntity boss, ServerLevel serverLevel,
                                             double radius, float damage) {
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.95F, 1.15F);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 0.8D, boss.getZ(),
                24, radius * 0.4D, 0.35D, radius * 0.4D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 0.9D, boss.getZ(),
                18, radius * 0.35D, 0.35D, radius * 0.35D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, boss.getX(), boss.getY() + 0.9D, boss.getZ(),
                14, radius * 0.3D, 0.35D, radius * 0.3D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        double radiusSq = radius * radius;
        boolean duelActive = boss.isDuelActive();
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(radius))) {
            if (entity == boss || !entity.isAlive() || entity.isSpectator()
                    || SageTrialBossEntity.isProtectedFriendly(entity)) {
                continue;
            }
            if ((entity instanceof Player || entity instanceof ShadowCloneEntity) && !duelActive) {
                continue;
            }
            if (entity.distanceToSqr(boss) <= radiusSq) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(boss), damage);
                Vec3 diff = entity.position().subtract(boss.position());
                Vec3 horizontal = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 push = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                entity.push(push.x * 1.45D, 0.45D, push.z * 1.45D);
                entity.needsSync = true;
            }
        }
    }

    static void performNatureDash(SageTrialBossEntity boss, ServerLevel serverLevel, Vec3 lockedDir) {
        Vec3 horizontal = new Vec3(lockedDir.x, 0.0D, lockedDir.z);
        Vec3 dir = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize()
                : BossTelegraphHelper.computeHorizontalDirection(boss.position(), null, boss.getLookAngle());
        boss.setDeltaMovement(dir.x * 1.25D, 0.62D, dir.z * 1.25D);
        boss.needsSync = true;
        boss.armLeapSlam();

        serverLevel.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.25D, boss.getZ(),
                14, 0.55D, 0.2D, 0.55D, 0.05D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.FROG_LONG_JUMP, SoundSource.HOSTILE, 1.3F, 0.55F);
        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.LEAP.get(), SoundSource.HOSTILE, 1.0F, 0.95F);
    }

    static void performToadGroundSlam(SageTrialBossEntity boss, ServerLevel serverLevel) {
        boolean phaseTwo = boss.isPhaseTwo();
        double radius = getToadGroundSlamRadius(phaseTwo);
        float damage = getToadGroundSlamDamage(phaseTwo);

        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.9F, 0.72F);
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.FROG_STEP,
                SoundSource.HOSTILE, 1.2F, 0.50F);

        serverLevel.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.2D, boss.getZ(),
                26, radius * 0.42D, 0.15D, radius * 0.42D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.SPLASH, boss.getX(), boss.getY() + 0.3D, boss.getZ(),
                22, radius * 0.38D, 0.25D, radius * 0.38D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        double radiusSq = radius * radius;
        boolean duelActive = boss.isDuelActive();
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(radius))) {
            if (entity == boss || !entity.isAlive() || entity.isSpectator()
                    || SageTrialBossEntity.isProtectedFriendly(entity)) {
                continue;
            }
            if ((entity instanceof Player || entity instanceof ShadowCloneEntity) && !duelActive) {
                continue;
            }
            if (entity.distanceToSqr(boss) <= radiusSq) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(boss), damage);
                Vec3 diff = entity.position().subtract(boss.position());
                Vec3 horizontal = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 push = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
                entity.push(push.x * 1.25D, 0.58D, push.z * 1.25D);
                entity.needsSync = true;
            }
        }
    }
}
