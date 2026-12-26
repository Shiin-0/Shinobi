package com.hamzazengin.shinobi.abilities.utility;

import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure gameplay math and server-side state tracking for stamina-based mid-air Double Jump.
 * Grants exactly 1 extra short-range jump while airborne; resets on landing or clinging to a wall.
 */
public final class DoubleJumpHelper {

    public static final float DEFAULT_STAMINA_COST = 16.0F;
    public static final double VERTICAL_VELOCITY = 0.50D;
    public static final double HORIZONTAL_BOOST = 0.22D;
    public static final int ANTI_KICK_GRACE_TICKS = 30;
    public static final int STAMINA_REGEN_LOCK_TICKS = 15;
    public static final double MAX_VERTICAL_RISE_BLOCKS = 4.5D;

    private record GraceWindow(long untilTick, double originY) {
    }

    private static final Set<UUID> USED_AIR_JUMP = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, GraceWindow> ANTI_KICK_WINDOWS = new ConcurrentHashMap<>();

    private DoubleJumpHelper() {
    }

    public static boolean canDoubleJump(boolean enabled,
                                        boolean onGround,
                                        boolean onWaterSurface,
                                        boolean onWall,
                                        boolean creativeFlying,
                                        boolean spectator,
                                        boolean fallFlying,
                                        boolean inFluid,
                                        boolean onClimbable,
                                        boolean passenger,
                                        boolean alreadyUsedInAir,
                                        float currentStamina,
                                        float requiredStamina) {
        if (!enabled || onGround || onWaterSurface || onWall) {
            return false;
        }
        if (creativeFlying || spectator || fallFlying || inFluid || onClimbable || passenger) {
            return false;
        }
        if (alreadyUsedInAir) {
            return false;
        }
        return currentStamina >= requiredStamina;
    }

    /**
     * Checks state eligibility ignoring stamina so the client can show a low-stamina HUD warning.
     */
    public static boolean isEligibleIgnoringStamina(boolean enabled,
                                                    boolean onGround,
                                                    boolean onWaterSurface,
                                                    boolean onWall,
                                                    boolean creativeFlying,
                                                    boolean spectator,
                                                    boolean fallFlying,
                                                    boolean inFluid,
                                                    boolean onClimbable,
                                                    boolean passenger,
                                                    boolean alreadyUsedInAir) {
        return canDoubleJump(enabled, onGround, onWaterSurface, onWall, creativeFlying, spectator,
                fallFlying, inFluid, onClimbable, passenger, alreadyUsedInAir, Float.MAX_VALUE, 0.0F);
    }

    /**
     * Computes crisp upward velocity with a subtle directional adjustment along the player's movement input.
     */
    public static Vec3 computeDoubleJumpVelocity(Vec3 currentMotion, float yRotDegrees,
                                                 float forwardInput, float strafeInput) {
        double baseX = currentMotion != null ? currentMotion.x : 0.0D;
        double baseZ = currentMotion != null ? currentMotion.z : 0.0D;

        double fwd = Math.max(-1.0D, Math.min(1.0D, forwardInput));
        double str = Math.max(-1.0D, Math.min(1.0D, strafeInput));
        double inputLen = Math.hypot(fwd, str);
        if (inputLen > 0.05D) {
            double normFwd = fwd / inputLen;
            double normStr = str / inputLen;
            double yawRad = Math.toRadians(yRotDegrees);
            double sin = Math.sin(yawRad);
            double cos = Math.cos(yawRad);
            // Forward vector: (-sin, cos), Left/strafe-positive vector: (cos, sin)
            double dirX = -sin * normFwd + cos * normStr;
            double dirZ = cos * normFwd + sin * normStr;
            baseX = baseX * 0.55D + dirX * HORIZONTAL_BOOST;
            baseZ = baseZ * 0.55D + dirZ * HORIZONTAL_BOOST;
        }
        return new Vec3(baseX, VERTICAL_VELOCITY, baseZ);
    }

    public static boolean hasUsedAirJump(UUID playerId) {
        return playerId != null && USED_AIR_JUMP.contains(playerId);
    }

    public static void markAirJumpUsed(UUID playerId, long gameTime) {
        markAirJumpUsed(playerId, gameTime, Double.NaN);
    }

    public static void markAirJumpUsed(UUID playerId, long gameTime, double originY) {
        if (playerId == null) {
            return;
        }
        USED_AIR_JUMP.add(playerId);
        ANTI_KICK_WINDOWS.put(playerId, new GraceWindow(gameTime + ANTI_KICK_GRACE_TICKS, originY));
    }

    public static void resetAirJump(UUID playerId) {
        if (playerId != null) {
            USED_AIR_JUMP.remove(playerId);
            ANTI_KICK_WINDOWS.remove(playerId);
        }
    }

    public static boolean hasAntiKickGrace(UUID playerId, long gameTime) {
        return hasAntiKickGrace(playerId, gameTime, Double.NaN, false);
    }

    public static boolean hasAntiKickGrace(UUID playerId, long gameTime, double currentY, boolean onGround) {
        if (playerId == null) {
            return false;
        }
        GraceWindow window = ANTI_KICK_WINDOWS.get(playerId);
        if (window == null) {
            return false;
        }
        if (gameTime > window.untilTick() || onGround) {
            ANTI_KICK_WINDOWS.remove(playerId);
            return false;
        }
        if (!Double.isNaN(window.originY()) && !Double.isNaN(currentY)
                && currentY > window.originY() + MAX_VERTICAL_RISE_BLOCKS) {
            return false;
        }
        return true;
    }

    public static void clearPlayerState(UUID playerId) {
        if (playerId != null) {
            USED_AIR_JUMP.remove(playerId);
            ANTI_KICK_WINDOWS.remove(playerId);
        }
    }

    public static void clearAllState() {
        USED_AIR_JUMP.clear();
        ANTI_KICK_WINDOWS.clear();
    }
}
