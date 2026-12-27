package com.hamzazengin.shinobi.entity.ai;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Pure tactical math and line-of-fire helpers shared by Shadow Clones and Ninja AI goals.
 */
public final class NinjaTacticalAIHelper {

    public static final float LEAD_FACTOR_BASIC_MOB = 0.35F;
    public static final float LEAD_FACTOR_CLONE = 0.45F;
    public static final float LEAD_FACTOR_ELITE_OR_BOSS = 0.65F;
    public static final double ALLY_LINE_OF_FIRE_RANGE = 3.5D;

    private NinjaTacticalAIHelper() {}

    public static Vec3 computeLeadAimDirection(Vec3 shooterEye, Vec3 targetEye, Vec3 targetVelocity,
                                               double projectileSpeed, float leadFactor) {
        if (shooterEye == null || targetEye == null) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 direct = targetEye.subtract(shooterEye);
        double dist = direct.length();
        if (dist < 1.0E-5D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        if (!ShinobiConfig.aiLeadAimEnabled || leadFactor <= 0.0F || targetVelocity == null) {
            return direct.scale(1.0D / dist);
        }
        double travelTicks = Math.min(25.0D, dist / Math.max(0.4D, projectileSpeed));
        Vec3 predicted = targetEye.add(
                targetVelocity.x * travelTicks * leadFactor,
                0.0D,
                targetVelocity.z * travelTicks * leadFactor
        );
        Vec3 aim = predicted.subtract(shooterEye);
        double aimLen = aim.length();
        return aimLen > 1.0E-5D ? aim.scale(1.0D / aimLen) : direct.scale(1.0D / dist);
    }

    public static Vec3 computeFormationOffset(@Nullable UUID entityId, double radius) {
        if (entityId == null || radius <= 0.0D) {
            return Vec3.ZERO;
        }
        long bits = entityId.getLeastSignificantBits() ^ (entityId.getMostSignificantBits() * 31L);
        double angle = ((bits & 0xFFFFL) / 65536.0D) * (Math.PI * 2.0D);
        return new Vec3(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
    }

    public static boolean isAllyInLineOfFire(@Nullable ServerLevel level, @Nullable LivingEntity shooter, @Nullable Vec3 aimDir) {
        if (level == null || shooter == null || aimDir == null || !ShinobiConfig.aiAllyLineOfFireCheck) {
            return false;
        }
        double range = Math.max(1.0D, ShinobiConfig.aiAllyLineOfFireRange);
        Vec3 normAim = aimDir.lengthSqr() > 1.0E-5D ? aimDir.normalize() : shooter.getLookAngle().normalize();
        Vec3 start = shooter.getEyePosition();
        Vec3 end = start.add(normAim.scale(range));
        AABB box = new AABB(start, end).inflate(0.85D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != shooter && e.isAlive() && isSameFaction(shooter, e));
        for (LivingEntity ally : candidates) {
            Vec3 toAlly = ally.getEyePosition().subtract(start);
            double distSq = toAlly.lengthSqr();
            if (distSq > 0.01D && distSq <= range * range) {
                double dot = toAlly.normalize().dot(normAim);
                if (dot > 0.70D) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isSameFaction(LivingEntity a, LivingEntity b) {
        if (ShadowCloneEntity.areAllies(a, b)) {
            return true;
        }
        boolean aHostile = a instanceof RogueNinjaEntity || a instanceof AkatsukiNinjaEntity;
        boolean bHostile = b instanceof RogueNinjaEntity || b instanceof AkatsukiNinjaEntity;
        return aHostile && bHostile;
    }
}
