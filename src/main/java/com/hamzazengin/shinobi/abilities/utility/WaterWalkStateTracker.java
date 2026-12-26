package com.hamzazengin.shinobi.abilities.utility;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maintains side-isolated ({@code isClientSide}) state maps for water-surface diving,
 * wall-walk clinging, detach cooldowns, intentional contact ticks, wall jumps, and
 * server-authoritative wall chakra consumption.
 */
final class WaterWalkStateTracker {

    private static final Map<UUID, Long> LAST_WALL_JUMP_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WALL_CHAKRA_CONSUME_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> SERVER_WALL_DETACH_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_WALL_CONTACT_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_SHIFT_HOLD_TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> SERVER_ACTIVELY_CLINGING_WALL = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, Long> CLIENT_WALL_DETACH_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_WALL_CONTACT_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_SHIFT_HOLD_TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> CLIENT_ACTIVELY_CLINGING_WALL = ConcurrentHashMap.newKeySet();

    private WaterWalkStateTracker() {
    }

    private static Set<UUID> clingingWallSet(boolean isClientSide) {
        return isClientSide ? CLIENT_ACTIVELY_CLINGING_WALL : SERVER_ACTIVELY_CLINGING_WALL;
    }

    private static Map<UUID, Long> wallDetachMap(boolean isClientSide) {
        return isClientSide ? CLIENT_WALL_DETACH_UNTIL_TICK : SERVER_WALL_DETACH_UNTIL_TICK;
    }

    private static Map<UUID, Integer> wallContactMap(boolean isClientSide) {
        return isClientSide ? CLIENT_WALL_CONTACT_TICKS : SERVER_WALL_CONTACT_TICKS;
    }

    private static Map<UUID, Integer> shiftHoldMap(boolean isClientSide) {
        return isClientSide ? CLIENT_SHIFT_HOLD_TICKS : SERVER_SHIFT_HOLD_TICKS;
    }

    static int updateShiftHoldTicks(@Nullable UUID playerId, boolean shiftDown, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        Map<UUID, Integer> map = shiftHoldMap(isClientSide);
        if (shiftDown) {
            return map.merge(playerId, 1, (cur, add) -> Math.min(40, cur + add));
        }
        map.remove(playerId);
        return 0;
    }

    static int getShiftHoldTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        return shiftHoldMap(isClientSide).getOrDefault(playerId, 0);
    }

    static void clearShiftHoldTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId != null) {
            shiftHoldMap(isClientSide).remove(playerId);
        }
    }

    static boolean isActivelyClingingToWall(@Nullable UUID playerId, boolean isClientSide) {
        return playerId != null && clingingWallSet(isClientSide).contains(playerId);
    }

    static void setActivelyClingingToWall(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId != null) {
            clingingWallSet(isClientSide).add(playerId);
        }
    }

    static void clearActivelyClingingToWall(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId != null) {
            clingingWallSet(isClientSide).remove(playerId);
        }
    }

    static boolean isOnWallDetachCooldown(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        if (playerId == null) {
            return false;
        }
        Map<UUID, Long> map = wallDetachMap(isClientSide);
        Long until = map.get(playerId);
        if (until == null) {
            return false;
        }
        if (currentTick >= until) {
            map.remove(playerId);
            return false;
        }
        return true;
    }

    static void recordWallDetach(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        if (playerId == null) {
            return;
        }
        clingingWallSet(isClientSide).remove(playerId);
        wallContactMap(isClientSide).remove(playerId);
        wallDetachMap(isClientSide).put(playerId, currentTick + WaterWalkAbility.WALL_DETACH_COOLDOWN_TICKS);
        if (!isClientSide) {
            LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
        }
    }

    static int incrementWallContactTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        return wallContactMap(isClientSide).merge(playerId, 1, Integer::sum);
    }

    static void resetWallContactTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId != null) {
            wallContactMap(isClientSide).remove(playerId);
        }
    }

    static void recordWallChakraConsumption(@Nullable UUID playerId, long gameTime) {
        if (playerId != null) {
            LAST_WALL_CHAKRA_CONSUME_TICK.put(playerId, gameTime);
        }
    }

    static void clearWallChakraConsumption(@Nullable UUID playerId) {
        if (playerId != null) {
            LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
        }
    }

    static boolean hasRecentWallChakraConsumption(@Nullable UUID playerId, long currentTick) {
        if (playerId == null) {
            return false;
        }
        Long lastTick = LAST_WALL_CHAKRA_CONSUME_TICK.get(playerId);
        if (lastTick == null) {
            return false;
        }
        long age = currentTick - lastTick;
        if (age < 0L || age > WaterWalkAbility.WALL_CHAKRA_CONSUME_MAX_STALE_TICKS) {
            if (age > WaterWalkAbility.WALL_CHAKRA_CONSUME_MAX_STALE_TICKS) {
                LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
            }
            return false;
        }
        return true;
    }

    static boolean canWallJump(@Nullable UUID playerId, long currentTick, float stamina) {
        if (playerId == null || stamina < WaterWalkAbility.WALL_JUMP_STAMINA_COST) {
            return false;
        }
        long last = LAST_WALL_JUMP_TICK.getOrDefault(playerId, Long.MIN_VALUE);
        return last == Long.MIN_VALUE || (currentTick - last) >= WaterWalkAbility.WALL_JUMP_COOLDOWN_TICKS;
    }

    static void recordWallJump(@Nullable UUID playerId, long currentTick) {
        if (playerId != null) {
            LAST_WALL_JUMP_TICK.put(playerId, currentTick);
        }
    }

    static void clearPlayerSideState(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId == null) {
            return;
        }
        wallDetachMap(isClientSide).remove(playerId);
        wallContactMap(isClientSide).remove(playerId);
        shiftHoldMap(isClientSide).remove(playerId);
        clingingWallSet(isClientSide).remove(playerId);
        if (!isClientSide) {
            LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
        }
    }

    static void clearPlayerState(@Nullable UUID playerId) {
        if (playerId != null) {
            LAST_WALL_JUMP_TICK.remove(playerId);
            clearPlayerSideState(playerId, false);
            clearPlayerSideState(playerId, true);
        }
    }

    static void clearAllClientState() {
        CLIENT_WALL_DETACH_UNTIL_TICK.clear();
        CLIENT_WALL_CONTACT_TICKS.clear();
        CLIENT_SHIFT_HOLD_TICKS.clear();
        CLIENT_ACTIVELY_CLINGING_WALL.clear();
    }

    static void clearAllState() {
        LAST_WALL_JUMP_TICK.clear();
        LAST_WALL_CHAKRA_CONSUME_TICK.clear();
        SERVER_WALL_DETACH_UNTIL_TICK.clear();
        SERVER_WALL_CONTACT_TICKS.clear();
        SERVER_SHIFT_HOLD_TICKS.clear();
        SERVER_ACTIVELY_CLINGING_WALL.clear();
        clearAllClientState();
    }
}
