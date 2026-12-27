package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.damagesource.ShinobiDamageSource;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Package-private execution helper for {@link UchihaGuardianBossEntity}'s telegraphed
 * special attacks: Amaterasu Burst, Chakra Dash, Susanoo Slash wave, and Susanoo Shockwave.
 */
final class UchihaBossAttackHelper {

    private UchihaBossAttackHelper() {
    }

    static void performAmaterasuBurst(UchihaGuardianBossEntity boss, ServerLevel serverLevel,
                                      Vec3 lockedPos, Vec3 lockedDir) {
        Vec3 eyePos = boss.getEyePosition();
        Vec3 targetCenter = lockedPos.add(0.0D, 0.9D, 0.0D);
        Vec3 delta = targetCenter.subtract(eyePos);
        double dist = delta.length();
        Vec3 dir = dist > 1.0E-5D ? delta.scale(1.0D / dist)
                : (lockedDir.lengthSqr() > 1.0E-5D ? lockedDir.normalize() : boss.getLookAngle());

        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.AMATERASU_IGNITE.get(),
                SoundSource.HOSTILE, 1.25F, 0.90F);
        serverLevel.playSound(null, BlockPos.containing(lockedPos), SoundEvents.WITHER_SHOOT,
                SoundSource.HOSTILE, 0.95F, 0.65F);

        for (double d = 0.5D; d < dist; d += 0.8D) {
            Vec3 p = eyePos.add(dir.scale(d));
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 2,
                    0.06D, 0.06D, 0.06D, 0.01D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 1,
                    0.04D, 0.04D, 0.04D, 0.01D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        JutsuVisualEffectEntity pillar = JutsuVisualEffectEntity.create(
                serverLevel, lockedPos.x, lockedPos.y, lockedPos.z,
                JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR, 65, boss.getYRot());
        pillar.setCasterUUID(boss.getUUID());
        LivingEntity currentTarget = boss.getTarget();
        if (currentTarget != null) {
            pillar.setTargetId(currentTarget.getId());
        }
        pillar.setEffectDamage(0.0F);
        serverLevel.addFreshEntity(pillar);

        float dmg = boss.getSusanooStage() >= UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED ? 10.5F : 8.0F;
        double hitRadiusSq = 2.4D * 2.4D;
        boolean duelActive = boss.isDuelActive();
        AABB hitBox = new AABB(
                lockedPos.x - 2.4D, lockedPos.y - 1.0D, lockedPos.z - 2.4D,
                lockedPos.x + 2.4D, lockedPos.y + 2.5D, lockedPos.z + 2.4D);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e.isAlive() && e != boss && !e.isSpectator()
                        && !UchihaGuardianBossEntity.isProtectedFriendly(e)
                        && (!(e instanceof Player || e instanceof ShadowCloneEntity) || duelActive));
        for (LivingEntity victim : victims) {
            double dx = victim.getX() - lockedPos.x;
            double dz = victim.getZ() - lockedPos.z;
            if (dx * dx + dz * dz <= hitRadiusSq) {
                victim.hurtServer(serverLevel, ShinobiDamageSource.amaterasu(serverLevel, boss, boss), dmg);
                victim.setRemainingFireTicks(120);
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
            }
        }

        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                targetCenter.x, targetCenter.y, targetCenter.z,
                22, 0.45D, 0.55D, 0.45D, 0.05D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    static void performChakraDash(UchihaGuardianBossEntity boss, ServerLevel serverLevel, Vec3 lockedDir) {
        Vec3 horizontal = new Vec3(lockedDir.x, 0.0D, lockedDir.z);
        Vec3 dir = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize()
                : BossTelegraphHelper.computeHorizontalDirection(boss.position(), null, boss.getLookAngle());
        boss.setDeltaMovement(dir.x * 1.32D, 0.38D, dir.z * 1.32D);
        boss.needsSync = true;

        serverLevel.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.25D, boss.getZ(),
                10, 0.35D, 0.15D, 0.35D, 0.04D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, boss.getX(), boss.getY() + 0.8D, boss.getZ(),
                8, 0.3D, 0.35D, 0.3D, 0.03D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.LEAP.get(),
                SoundSource.HOSTILE, 1.1F, 1.05F);
    }

    static void performSusanooSlashWave(UchihaGuardianBossEntity boss, ServerLevel serverLevel, Vec3 lockedDir) {
        Vec3 eyePos = boss.getEyePosition();
        Vec3 look = lockedDir.lengthSqr() > 1.0E-5D ? lockedDir.normalize() : boss.getLookAngle().normalize();
        float yaw = (float) (Mth.atan2(look.z, look.x) * (180.0D / Math.PI)) - 90.0F;

        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.SUSANOO_ARMOR.get(),
                SoundSource.HOSTILE, 1.25F, 1.05F);
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.HOSTILE, 1.3F, 0.65F);

        JutsuVisualEffectEntity slash = JutsuVisualEffectEntity.create(
                serverLevel,
                boss.getX() + look.x * 1.5D,
                boss.getY() + 0.6D,
                boss.getZ() + look.z * 1.5D,
                JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH,
                24,
                yaw);
        slash.setCasterUUID(boss.getUUID());
        slash.setEffectDamage(12.0F);
        slash.setDeltaMovement(look.scale(1.15D));
        serverLevel.addFreshEntity(slash);

        boolean duelActive = boss.isDuelActive();
        Set<Integer> hitIds = new HashSet<>();
        for (int i = 2; i <= 18; i += 2) {
            Vec3 pos = eyePos.add(look.scale(i));
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z,
                    8, 0.95D, 0.75D, 0.95D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z,
                    2, 0.7D, 0.4D, 0.7D, 0.0D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            AABB slashBox = new AABB(pos.x - 2.3D, pos.y - 1.8D, pos.z - 2.3D,
                    pos.x + 2.3D, pos.y + 1.8D, pos.z + 2.3D);
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, slashBox,
                    e -> e.isAlive() && e != boss && !e.isSpectator()
                            && !UchihaGuardianBossEntity.isProtectedFriendly(e)
                            && (!(e instanceof Player || e instanceof ShadowCloneEntity) || duelActive));
            for (LivingEntity hit : targets) {
                if (hitIds.add(hit.getId())) {
                    hit.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(boss), 11.5F);
                    hit.push(look.x * 1.35D, 0.45D, look.z * 1.35D);
                    hit.needsSync = true;
                }
            }
        }
    }

    static void performSusanooShockwave(UchihaGuardianBossEntity boss, ServerLevel serverLevel,
                                        double radius, float damage) {
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.95F, 0.95F);
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 0.8D, boss.getZ(),
                26, radius * 0.4D, 0.35D, radius * 0.4D, 0.07D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, boss.getX(), boss.getY() + 0.9D, boss.getZ(),
                20, radius * 0.35D, 0.35D, radius * 0.35D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        double radiusSq = radius * radius;
        boolean duelActive = boss.isDuelActive();
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(radius))) {
            if (entity == boss || !entity.isAlive() || entity.isSpectator()
                    || UchihaGuardianBossEntity.isProtectedFriendly(entity)) {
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
                entity.push(push.x * 1.45D, 0.48D, push.z * 1.45D);
                entity.needsSync = true;
            }
        }
    }
}
