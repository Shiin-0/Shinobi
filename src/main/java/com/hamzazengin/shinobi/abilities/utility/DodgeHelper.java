package com.hamzazengin.shinobi.abilities.utility;

import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure gameplay math and server-side state tracking for stamina-based double-tap dodge/sidestep.
 */
public final class DodgeHelper {

    public static final float DODGE_STAMINA_COST = 20.0F;
    public static final int DODGE_COOLDOWN_TICKS = 30; // 1.5s
    public static final int DODGE_IFRAME_TICKS = 2;    // 0.1s
    public static final long DOUBLE_TAP_WINDOW_MS = 160L;
    public static final double DODGE_HORIZONTAL_SPEED = 0.95D;
    public static final double DODGE_VERTICAL_BOOST = 0.14D;

    public enum DodgeDirection {
        LEFT,
        RIGHT,
        BACK
    }

    private static final Map<UUID, Long> LAST_DODGE_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> IFRAME_UNTIL_TICK = new ConcurrentHashMap<>();

    private DodgeHelper() {}

    public static Vec3 computeDodgeVelocity(float yRotDegrees, DodgeDirection dir) {
        return computeDodgeVelocity(yRotDegrees, dir, DODGE_HORIZONTAL_SPEED, DODGE_VERTICAL_BOOST);
    }

    public static Vec3 computeDodgeVelocity(float yRotDegrees, DodgeDirection dir,
                                            double horizontalSpeed, double verticalBoost) {
        if (dir == null) {
            return Vec3.ZERO;
        }
        float offsetDegrees = switch (dir) {
            case LEFT -> -90.0F;
            case RIGHT -> 90.0F;
            case BACK -> 180.0F;
        };
        double yawRad = Math.toRadians(yRotDegrees + offsetDegrees);
        double vx = -Math.sin(yawRad) * horizontalSpeed;
        double vz = Math.cos(yawRad) * horizontalSpeed;
        return new Vec3(vx, verticalBoost, vz);
    }

    public static boolean canDodge(boolean onGroundOrWater, boolean inWater, boolean isSpectator,
                                   boolean isFlying, float currentStamina, long currentTick, long lastDodgeTick) {
        return canDodge(onGroundOrWater, inWater, isSpectator, isFlying, currentStamina,
                DODGE_STAMINA_COST, currentTick, lastDodgeTick, DODGE_COOLDOWN_TICKS);
    }

    public static boolean canDodge(boolean onGroundOrWater, boolean inWater, boolean isSpectator,
                                   boolean isFlying, float currentStamina, float requiredStamina,
                                   long currentTick, long lastDodgeTick, int cooldownTicks) {
        if (!onGroundOrWater || inWater || isSpectator || isFlying) {
            return false;
        }
        if (currentStamina < requiredStamina) {
            return false;
        }
        return lastDodgeTick == Long.MIN_VALUE || (currentTick - lastDodgeTick) >= cooldownTicks;
    }

    public static long getLastDodgeTick(UUID playerId) {
        if (playerId == null) {
            return Long.MIN_VALUE;
        }
        return LAST_DODGE_TICK.getOrDefault(playerId, Long.MIN_VALUE);
    }

    public static void recordDodge(UUID playerId, long currentTick) {
        recordDodge(playerId, currentTick, DODGE_IFRAME_TICKS);
    }

    public static void recordDodge(UUID playerId, long currentTick, int iframeTicks) {
        if (playerId == null) {
            return;
        }
        LAST_DODGE_TICK.put(playerId, currentTick);
        if (iframeTicks > 0) {
            IFRAME_UNTIL_TICK.put(playerId, currentTick + iframeTicks);
        }
    }

    public static boolean hasActiveIFrames(UUID playerId, long currentTick) {
        if (playerId == null) {
            return false;
        }
        Long until = IFRAME_UNTIL_TICK.get(playerId);
        return until != null && currentTick <= until;
    }

    public static void clearPlayerState(UUID playerId) {
        if (playerId == null) {
            return;
        }
        LAST_DODGE_TICK.remove(playerId);
        IFRAME_UNTIL_TICK.remove(playerId);
    }
}
