package com.hamzazengin.shinobi.entity;

import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight server-side per-owner and global tracker for active {@link ShadowCloneEntity} instances.
 * Enforces {@link com.hamzazengin.shinobi.config.ShinobiConfig#maxActiveClonesPerPlayer} and
 * {@link com.hamzazengin.shinobi.config.ShinobiConfig#maxGlobalActiveClones} using
 * FIFO eviction so players cannot accumulate unbounded AI clones across repeated casts or
 * chunk reloads. Short-lived Kawarimi decoy clones ({@link ShadowCloneEntity#isDecoyMode()})
 * are excluded from combat clone caps.
 */
public final class ShadowCloneTracker {

    private static final Map<UUID, Deque<ShadowCloneEntity>> ACTIVE_CLONES = new ConcurrentHashMap<>();
    private static final Deque<ShadowCloneEntity> GLOBAL_CLONES = new ArrayDeque<>();

    private ShadowCloneTracker() {
    }

    /**
     * Registers a live, non-decoy clone under its owner's FIFO queue and the server-wide FIFO queue.
     * Automatically prunes dead or removed references before appending.
     */
    public static void registerClone(@Nullable UUID ownerId, @Nullable ShadowCloneEntity clone) {
        if (ownerId == null || clone == null || clone.isDecoyMode() || clone.isRemoved() || !clone.isAlive()) {
            return;
        }
        Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.computeIfAbsent(ownerId, id -> new ArrayDeque<>());
        synchronized (queue) {
            pruneInvalidLocked(queue);
            if (!queue.contains(clone)) {
                queue.addLast(clone);
            }
        }
        synchronized (GLOBAL_CLONES) {
            pruneInvalidLocked(GLOBAL_CLONES);
            if (!GLOBAL_CLONES.contains(clone)) {
                GLOBAL_CLONES.addLast(clone);
            }
        }
    }

    /**
     * Unregisters a clone when it dies, discards, or unloads from its level.
     */
    public static void unregisterClone(@Nullable ShadowCloneEntity clone) {
        if (clone == null) {
            return;
        }
        synchronized (GLOBAL_CLONES) {
            GLOBAL_CLONES.remove(clone);
            pruneInvalidLocked(GLOBAL_CLONES);
        }
        UUID ownerId = clone.getOwnerUUID();
        if (ownerId != null) {
            Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.get(ownerId);
            if (queue != null) {
                boolean empty;
                synchronized (queue) {
                    queue.remove(clone);
                    pruneInvalidLocked(queue);
                    empty = queue.isEmpty();
                }
                if (empty) {
                    ACTIVE_CLONES.remove(ownerId, queue);
                }
                return;
            }
        }
        // Fallback scan if owner UUID was unavailable at removal time.
        for (Map.Entry<UUID, Deque<ShadowCloneEntity>> entry : ACTIVE_CLONES.entrySet()) {
            Deque<ShadowCloneEntity> queue = entry.getValue();
            boolean empty;
            synchronized (queue) {
                queue.remove(clone);
                pruneInvalidLocked(queue);
                empty = queue.isEmpty();
            }
            if (empty) {
                ACTIVE_CLONES.remove(entry.getKey(), queue);
            }
        }
    }

    /**
     * Evicts the oldest active clones in FIFO order so that {@code active + incomingCount <= maxClones}.
     * Evicted clones are detached from the queue into a local list before calling {@link ShadowCloneEntity#poof()}
     * to prevent re-entrant {@link java.util.ConcurrentModificationException} when {@code poof() -> remove() -> unregisterClone()} runs.
     *
     * @return number of clones evicted
     */
    public static int enforceLimitForNewSpawn(@Nullable UUID ownerId, int incomingCount, int maxClones) {
        if (ownerId == null) {
            return 0;
        }
        int safeMax = Math.max(1, maxClones);
        int safeIncoming = Math.max(0, Math.min(incomingCount, safeMax));
        int allowedExisting = Math.max(0, safeMax - safeIncoming);

        Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.get(ownerId);
        if (queue == null) {
            return 0;
        }

        List<ShadowCloneEntity> toEvict = new ArrayList<>();
        boolean empty;
        synchronized (queue) {
            pruneInvalidLocked(queue);
            while (queue.size() > allowedExisting) {
                ShadowCloneEntity oldest = queue.pollFirst();
                if (oldest != null) {
                    toEvict.add(oldest);
                }
            }
            empty = queue.isEmpty();
        }
        if (empty) {
            ACTIVE_CLONES.remove(ownerId, queue);
        }
        if (!toEvict.isEmpty()) {
            synchronized (GLOBAL_CLONES) {
                GLOBAL_CLONES.removeAll(toEvict);
            }
        }

        return poofClones(toEvict);
    }

    /**
     * Evicts the oldest active non-decoy clones server-wide in FIFO order so that
     * {@code globalActive + incomingCount <= maxGlobalClones}.
     *
     * @return number of clones evicted globally
     */
    public static int enforceGlobalLimitForNewSpawn(int incomingCount, int maxGlobalClones) {
        int safeMax = Math.max(1, maxGlobalClones);
        int safeIncoming = Math.max(0, Math.min(incomingCount, safeMax));
        int allowedExisting = Math.max(0, safeMax - safeIncoming);

        List<ShadowCloneEntity> toEvict = new ArrayList<>();
        synchronized (GLOBAL_CLONES) {
            pruneInvalidLocked(GLOBAL_CLONES);
            while (GLOBAL_CLONES.size() > allowedExisting) {
                ShadowCloneEntity oldest = GLOBAL_CLONES.pollFirst();
                if (oldest != null) {
                    toEvict.add(oldest);
                }
            }
        }
        if (toEvict.isEmpty()) {
            return 0;
        }
        for (ShadowCloneEntity clone : toEvict) {
            removeFromOwnerQueue(clone);
        }
        return poofClones(toEvict);
    }

    /**
     * Ensures already-registered clones for {@code ownerId} do not exceed {@code maxClones}
     * (for example after chunk reloads re-adding persisted clones).
     */
    public static int enforceLimitForExisting(@Nullable UUID ownerId, int maxClones) {
        return enforceLimitForNewSpawn(ownerId, 0, maxClones);
    }

    /**
     * Ensures already-registered global clones do not exceed {@code maxGlobalClones}.
     */
    public static int enforceGlobalLimitForExisting(int maxGlobalClones) {
        return enforceGlobalLimitForNewSpawn(0, maxGlobalClones);
    }

    /**
     * Returns the current number of valid, alive tracked clones for {@code ownerId}.
     */
    public static int getActiveCount(@Nullable UUID ownerId) {
        if (ownerId == null) {
            return 0;
        }
        Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.get(ownerId);
        if (queue == null) {
            return 0;
        }
        int size;
        synchronized (queue) {
            pruneInvalidLocked(queue);
            size = queue.size();
        }
        if (size == 0) {
            ACTIVE_CLONES.remove(ownerId, queue);
        }
        return size;
    }

    /**
     * Returns the current total number of valid, alive non-decoy clones tracked server-wide.
     */
    public static int getGlobalActiveCount() {
        synchronized (GLOBAL_CLONES) {
            pruneInvalidLocked(GLOBAL_CLONES);
            return GLOBAL_CLONES.size();
        }
    }

    /**
     * Removes all tracked clones for {@code ownerId}, optionally poofing any still-loaded
     * server-side instances safely across dimensions.
     */
    public static int clearOwnerClones(@Nullable UUID ownerId, boolean poofEntities) {
        if (ownerId == null) {
            return 0;
        }
        Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.remove(ownerId);
        if (queue == null) {
            return 0;
        }
        List<ShadowCloneEntity> snapshot;
        synchronized (queue) {
            snapshot = new ArrayList<>(queue);
            queue.clear();
        }
        if (!snapshot.isEmpty()) {
            synchronized (GLOBAL_CLONES) {
                GLOBAL_CLONES.removeAll(snapshot);
            }
        }
        int cleared = 0;
        for (ShadowCloneEntity clone : snapshot) {
            if (clone == null || clone.isRemoved()) {
                continue;
            }
            if (poofEntities && clone.level() instanceof ServerLevel) {
                clone.poof();
                cleared++;
            } else if (!poofEntities) {
                cleared++;
            }
        }
        return cleared;
    }

    /**
     * Clears all tracked entries on server start/stop.
     */
    public static void clearAll() {
        ACTIVE_CLONES.clear();
        synchronized (GLOBAL_CLONES) {
            GLOBAL_CLONES.clear();
        }
    }

    /**
     * Pure FIFO eviction count helper for unit tests without requiring live Minecraft entities.
     */
    public static int computeEvictionCount(int currentActive, int incomingCount, int maxClones) {
        int safeMax = Math.max(1, maxClones);
        int safeActive = Math.max(0, currentActive);
        int safeIncoming = Math.max(0, Math.min(incomingCount, safeMax));
        int overflow = (safeActive + safeIncoming) - safeMax;
        return Math.max(0, Math.min(safeActive, overflow));
    }

    /**
     * Pure global FIFO eviction helper operating on arbitrary owner-tagged entries so unit tests
     * can verify cross-owner eviction order and decoy exclusion without live Minecraft entities.
     */
    public static List<String> computeGlobalFifoEvictions(List<String> existingNonDecoyIds,
                                                          int incomingCount,
                                                          int maxGlobalClones) {
        if (existingNonDecoyIds == null || existingNonDecoyIds.isEmpty()) {
            return List.of();
        }
        int evictCount = computeEvictionCount(existingNonDecoyIds.size(), incomingCount, maxGlobalClones);
        if (evictCount <= 0) {
            return List.of();
        }
        return new ArrayList<>(existingNonDecoyIds.subList(0, evictCount));
    }

    private static void removeFromOwnerQueue(ShadowCloneEntity clone) {
        UUID ownerId = clone.getOwnerUUID();
        if (ownerId != null) {
            Deque<ShadowCloneEntity> queue = ACTIVE_CLONES.get(ownerId);
            if (queue != null) {
                boolean empty;
                synchronized (queue) {
                    queue.remove(clone);
                    pruneInvalidLocked(queue);
                    empty = queue.isEmpty();
                }
                if (empty) {
                    ACTIVE_CLONES.remove(ownerId, queue);
                }
                return;
            }
        }
        for (Map.Entry<UUID, Deque<ShadowCloneEntity>> entry : ACTIVE_CLONES.entrySet()) {
            Deque<ShadowCloneEntity> queue = entry.getValue();
            boolean empty;
            synchronized (queue) {
                queue.remove(clone);
                pruneInvalidLocked(queue);
                empty = queue.isEmpty();
            }
            if (empty) {
                ACTIVE_CLONES.remove(entry.getKey(), queue);
            }
        }
    }

    private static int poofClones(List<ShadowCloneEntity> toEvict) {
        int evicted = 0;
        for (ShadowCloneEntity clone : toEvict) {
            if (!clone.isRemoved() && clone.level() instanceof ServerLevel) {
                clone.poof();
                evicted++;
            }
        }
        return evicted;
    }

    private static void pruneInvalidLocked(Deque<ShadowCloneEntity> queue) {
        Iterator<ShadowCloneEntity> it = queue.iterator();
        while (it.hasNext()) {
            ShadowCloneEntity clone = it.next();
            if (clone == null || clone.isRemoved() || !clone.isAlive() || clone.isDecoyMode()) {
                it.remove();
            }
        }
    }
}
