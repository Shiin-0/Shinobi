package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.bingo.BingoHuntManager.ActiveHunt;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Package-private static state holder for active Bingo hunts, target entity reverse lookups,
 * compass cooldowns, and village defense intelligence deduplication.
 */
final class BingoHuntState {

    private static final Map<UUID, ActiveHunt> ACTIVE_HUNTS = new HashMap<>();
    private static final Map<UUID, UUID> TARGET_ENTITY_TO_OWNER = new HashMap<>();
    private static final Map<UUID, Long> COMPASS_COOLDOWNS = new HashMap<>();
    private static final Set<String> INTEL_AWARDED_SESSIONS = new HashSet<>();

    private BingoHuntState() {
    }

    static boolean isEmpty() {
        return ACTIVE_HUNTS.isEmpty();
    }

    static int activeHuntCount() {
        return ACTIVE_HUNTS.size();
    }

    static int targetMappingCount() {
        return TARGET_ENTITY_TO_OWNER.size();
    }

    static int compassCooldownCount() {
        return COMPASS_COOLDOWNS.size();
    }

    static int intelSessionCount() {
        return INTEL_AWARDED_SESSIONS.size();
    }

    static boolean hasActiveHunt(@Nullable UUID playerId) {
        return playerId != null && ACTIVE_HUNTS.containsKey(playerId);
    }

    @Nullable
    static ActiveHunt getActiveHunt(@Nullable UUID playerId) {
        return playerId != null ? ACTIVE_HUNTS.get(playerId) : null;
    }

    static void putHunt(UUID ownerId, ActiveHunt hunt) {
        ACTIVE_HUNTS.put(ownerId, hunt);
    }

    @Nullable
    static ActiveHunt removeHunt(UUID ownerId) {
        ActiveHunt removed = ACTIVE_HUNTS.remove(ownerId);
        if (removed != null && removed.spawnedEntityId != null) {
            TARGET_ENTITY_TO_OWNER.remove(removed.spawnedEntityId);
        }
        return removed;
    }

    static Collection<ActiveHunt> activeHunts() {
        return ACTIVE_HUNTS.values();
    }

    static void bindTargetEntity(UUID entityId, UUID ownerId) {
        TARGET_ENTITY_TO_OWNER.put(entityId, ownerId);
    }

    @Nullable
    static UUID getOwnerForTargetEntity(@Nullable UUID entityId) {
        return entityId != null ? TARGET_ENTITY_TO_OWNER.get(entityId) : null;
    }

    @Nullable
    static UUID removeOwnerForTargetEntity(@Nullable UUID entityId) {
        return entityId != null ? TARGET_ENTITY_TO_OWNER.remove(entityId) : null;
    }

    static boolean containsTargetEntity(@Nullable UUID entityId) {
        return entityId != null && TARGET_ENTITY_TO_OWNER.containsKey(entityId);
    }

    static long getLastCompassPulse(UUID playerId, long defaultValue) {
        return COMPASS_COOLDOWNS.getOrDefault(playerId, defaultValue);
    }

    static void setLastCompassPulse(UUID playerId, long tick) {
        COMPASS_COOLDOWNS.put(playerId, tick);
    }

    static void clearCompassCooldown(@Nullable UUID playerId) {
        if (playerId != null) {
            COMPASS_COOLDOWNS.remove(playerId);
        }
    }

    static boolean claimDefenseIntel(@Nullable String sessionKey) {
        if (sessionKey == null || sessionKey.isBlank()) {
            return false;
        }
        return INTEL_AWARDED_SESSIONS.add(sessionKey);
    }

    @Nullable
    static ActiveHunt clearPlayer(@Nullable UUID playerId) {
        if (playerId == null) {
            return null;
        }
        COMPASS_COOLDOWNS.remove(playerId);
        return removeHunt(playerId);
    }

    static void clearAll() {
        ACTIVE_HUNTS.clear();
        TARGET_ENTITY_TO_OWNER.clear();
        COMPASS_COOLDOWNS.clear();
        INTEL_AWARDED_SESSIONS.clear();
    }
}
