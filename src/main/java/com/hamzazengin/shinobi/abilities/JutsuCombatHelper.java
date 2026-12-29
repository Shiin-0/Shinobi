package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.util.PlayerUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Shared ally-safe AOE targeting, damage source resolution, and velocity synchronization helpers for jutsus.
 */
public final class JutsuCombatHelper {

    private JutsuCombatHelper() {}

    /**
     * Queries all living hostile entities inside {@code box}, excluding the caster and allied shadow clones/summons.
     */
    public static List<LivingEntity> findHostileTargetsInBox(ServerLevel level, @Nullable LivingEntity caster, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator()
                        && (caster == null || (!e.equals(caster) && !ShadowCloneEntity.areAllies(caster, e))));
    }

    /**
     * Queries all living hostile entities within cylindrical/spherical horizontal radius around {@code center}.
     */
    public static List<LivingEntity> findHostileTargetsInRadius(ServerLevel level, @Nullable LivingEntity caster,
                                                                Vec3 center, double radius, double halfHeight) {
        AABB box = new AABB(
                center.x - radius, center.y - halfHeight, center.z - radius,
                center.x + radius, center.y + halfHeight, center.z + radius);
        double radiusSq = radius * radius;
        return level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator()
                        && (caster == null || (!e.equals(caster) && !ShadowCloneEntity.areAllies(caster, e)))
                        && horizDistSq(e.position(), center) <= radiusSq);
    }

    private static double horizDistSq(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    /**
     * Applies velocity reliably to both Players (via {@link PlayerUtil#setVelocity}) and non-player entities.
     */
    public static void applyVelocity(LivingEntity target, Vec3 velocity, boolean ignoreGround) {
        if (target == null || velocity == null) {
            return;
        }
        if (target instanceof Player player) {
            PlayerUtil.setVelocity(player, velocity, ignoreGround);
        } else {
            target.setDeltaMovement(velocity);
            target.needsSync = true;
        }
    }

    /**
     * Resolves an appropriate damage source for jutsu effects given an optional caster.
     */
    public static DamageSource playerOrMagicDamage(ServerLevel level, @Nullable LivingEntity caster) {
        if (caster instanceof Player player) {
            return level.damageSources().playerAttack(player);
        }
        if (caster != null) {
            return level.damageSources().mobAttack(caster);
        }
        return level.damageSources().magic();
    }

    /**
     * Resolves a {@link DamageTypes#LIGHTNING_BOLT} damage source with proper direct and causing entity attribution.
     */
    public static DamageSource lightningDamage(ServerLevel level, @Nullable Entity directEntity, @Nullable LivingEntity caster) {
        if (directEntity == null && caster == null) {
            return level.damageSources().lightningBolt();
        }
        Holder<DamageType> type = level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(DamageTypes.LIGHTNING_BOLT);
        return new DamageSource(type, directEntity != null ? directEntity : caster, caster);
    }

    /**
     * Awards melee combat mastery with a per-entity cooldown and respawn/tick-reset safety.
     */
    public static boolean awardMeleeCombatMastery(INinjaData ninjaData, CompoundTag persistentData, String tickKey,
                                                  Identifier abilityId, int currentTick, int cooldownTicks, int gain) {
        if (ninjaData == null || persistentData == null || tickKey == null || abilityId == null) {
            return false;
        }
        int lastTick = persistentData.getIntOr(tickKey, -cooldownTicks);
        if (currentTick - lastTick >= cooldownTicks || currentTick < lastTick) {
            persistentData.putInt(tickKey, currentTick);
            ninjaData.addMastery(abilityId, gain);
            return true;
        }
        return false;
    }

    // --- PvP Damage Scaling (Soft-Cap) & Multi-Hit i-Frame Reset ---

    public static final float PVP_STANDARD_RATIO = 0.55F;
    public static final float PVP_STANDARD_KNEE = 12.0F;
    public static final float PVP_STANDARD_EXCESS_SLOPE = 0.25F;
    public static final float PVP_STANDARD_MAX = 16.0F;

    public static final float PVP_FORBIDDEN_RATIO = 0.65F;
    public static final float PVP_FORBIDDEN_KNEE = 16.0F;
    public static final float PVP_FORBIDDEN_EXCESS_SLOPE = 0.35F;
    public static final float PVP_FORBIDDEN_MAX = 22.0F;

    private static final java.lang.reflect.Field INVULNERABLE_TIME_FIELD = resolveInvulnerableTimeField();

    @Nullable
    private static java.lang.reflect.Field resolveInvulnerableTimeField() {
        try {
            java.lang.reflect.Field field = Entity.class.getDeclaredField("invulnerableTime");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            com.hamzazengin.shinobi.ShinobiMod.LOGGER.warn(
                    "Could not access Entity.invulnerableTime for multi-hit jutsu reset", e);
            return null;
        }
    }

    /**
     * Soft-caps high-burst jutsu damage against {@link Player} targets while keeping PvE at 100%.
     * Standard Kage ultimates land in the threatening but non-oneshot band ({@code <= 16.0 HP});
     * forbidden techniques (e.g. {@code eight_gates_death}) keep a higher critical ceiling ({@code <= 22.0 HP}).
     */
    public static float scalePvpDamage(float rawDamage, boolean isTargetPlayer, boolean isForbidden) {
        if (!Float.isFinite(rawDamage) || rawDamage <= 0.0F) {
            return 0.0F;
        }
        if (!isTargetPlayer) {
            return rawDamage;
        }
        if (isForbidden) {
            float scaled = rawDamage * PVP_FORBIDDEN_RATIO;
            if (scaled > PVP_FORBIDDEN_KNEE) {
                scaled = Math.min(PVP_FORBIDDEN_MAX, PVP_FORBIDDEN_KNEE + (scaled - PVP_FORBIDDEN_KNEE) * PVP_FORBIDDEN_EXCESS_SLOPE);
            }
            return scaled;
        }
        float scaled = rawDamage * PVP_STANDARD_RATIO;
        if (scaled > PVP_STANDARD_KNEE) {
            scaled = Math.min(PVP_STANDARD_MAX, PVP_STANDARD_KNEE + (scaled - PVP_STANDARD_KNEE) * PVP_STANDARD_EXCESS_SLOPE);
        }
        return scaled;
    }

    public static float scalePvpDamage(float rawDamage, @Nullable LivingEntity target, boolean isForbidden) {
        return scalePvpDamage(rawDamage, target instanceof Player, isForbidden);
    }

    public static float scalePvpDamage(float rawDamage, @Nullable LivingEntity target) {
        return scalePvpDamage(rawDamage, target instanceof Player, false);
    }

    /**
     * Clears {@code Entity.invulnerableTime} so scheduled multi-hit/DoT jutsu ticks are not swallowed.
     */
    public static void resetInvulnerableTime(@Nullable LivingEntity target) {
        if (target == null || INVULNERABLE_TIME_FIELD == null) {
            return;
        }
        try {
            INVULNERABLE_TIME_FIELD.setInt(target, 0);
        } catch (IllegalAccessException e) {
            com.hamzazengin.shinobi.ShinobiMod.LOGGER.debug(
                    "Failed to reset invulnerableTime on {}", target.getName().getString(), e);
        }
    }
}
