package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.INinjaData;

import javax.annotation.Nullable;

/**
 * Shared 5-second (100 tick) Deva Path lockout helper preventing infinite
 * {@code bansho_tenin -> melee -> shinra -> bansho_tenin} loops.
 * Also provides pure testable projectile reflection math.
 */
public final class DevaPathLockoutHelper {

    public static final int SHARED_LOCKOUT_TICKS = 100;
    public static final String KEY_SHINRA = "ability.shinobi.shinra";
    public static final String KEY_BANSHO_TENIN = "ability.shinobi.bansho_tenin";
    public static final String REFLECTED_TAG = "shinobi_shinra_reflected";

    private DevaPathLockoutHelper() {
    }

    /**
     * Raises the cooldown for {@code translationKey} to at least {@code minTicks}
     * without shortening any existing longer cooldown.
     */
    public static int applyMinimumCooldown(@Nullable INinjaData ninjaData, String translationKey, int minTicks) {
        if (ninjaData == null || translationKey == null || minTicks <= 0) {
            return 0;
        }
        var cooldowns = ninjaData.getCooldownEvents();
        CooldownTickEvent existing = cooldowns.get(translationKey);
        int current = (existing != null && !existing.isComplete()) ? existing.ticks : 0;
        int next = Math.max(current, minTicks);
        if (next > current) {
            cooldowns.put(translationKey, new CooldownTickEvent(next));
        }
        return next;
    }

    /**
     * Applies the 5-second Deva Path shared lockout to sibling abilities.
     */
    public static void applySiblingLockout(@Nullable INinjaData ninjaData, String usedAbilityKey) {
        if (ninjaData == null || usedAbilityKey == null) {
            return;
        }
        if (KEY_SHINRA.equals(usedAbilityKey)) {
            applyMinimumCooldown(ninjaData, KEY_BANSHO_TENIN, SHARED_LOCKOUT_TICKS);
        } else if (KEY_BANSHO_TENIN.equals(usedAbilityKey)) {
            applyMinimumCooldown(ninjaData, KEY_SHINRA, SHARED_LOCKOUT_TICKS);
        } else {
            // shinra_tensei locks both tactical Deva Path siblings
            applyMinimumCooldown(ninjaData, KEY_SHINRA, SHARED_LOCKOUT_TICKS);
            applyMinimumCooldown(ninjaData, KEY_BANSHO_TENIN, SHARED_LOCKOUT_TICKS);
        }
    }

    /**
     * Pure deterministic check for projectile reflection velocity scaling (x1.25 outward).
     */
    public static double[] computeReflectedVelocity(double dirX, double dirY, double dirZ, double currentSpeed) {
        double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (len < 1.0E-5D) {
            return new double[]{0.0D, 0.3D, 1.0D};
        }
        double targetSpeed = Math.max(0.85D, currentSpeed * 1.25D);
        return new double[]{
                (dirX / len) * targetSpeed,
                (dirY / len) * targetSpeed,
                (dirZ / len) * targetSpeed
        };
    }
}
