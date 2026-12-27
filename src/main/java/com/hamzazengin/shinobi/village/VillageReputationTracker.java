package com.hamzazengin.shinobi.village;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure, headless-testable anti-farm, debounce, and village-entry banner cooldown tracker.
 */
public final class VillageReputationTracker {

    public static final long DEFENSE_WINDOW_TICKS = 6000L;
    public static final int DEFENSE_WINDOW_CAP = 60;
    public static final long ATTACK_DEBOUNCE_TICKS = 40L;
    public static final long ENTRY_BANNER_COOLDOWN_TICKS = 6000L;

    private record PlayerVillageKey(UUID playerId, ShinobiVillage village) {
    }

    private record PlayerEntityKey(UUID playerId, int entityId) {
    }

    private static final class DefenseWindow {
        long windowStartTick;
        int gainedInWindow;

        DefenseWindow(long windowStartTick, int gainedInWindow) {
            this.windowStartTick = windowStartTick;
            this.gainedInWindow = gainedInWindow;
        }
    }

    private final Map<PlayerVillageKey, DefenseWindow> defenseWindows = new ConcurrentHashMap<>();
    private final Map<PlayerEntityKey, Long> attackDebounces = new ConcurrentHashMap<>();
    private final Map<PlayerVillageKey, Long> entryBannerCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, ShinobiVillage> lastKnownVillage = new ConcurrentHashMap<>();

    /**
     * Applies the sliding-window anti-farm cap for defense kills in a village.
     *
     * @return the actual positive reputation allowed (0 if capped).
     */
    public int consumeDefenseKillGain(UUID playerId, ShinobiVillage village, int requestedGain, long gameTime) {
        if (playerId == null || village == null || requestedGain <= 0) {
            return 0;
        }
        PlayerVillageKey key = new PlayerVillageKey(playerId, village);
        DefenseWindow window = this.defenseWindows.compute(key, (k, existing) -> {
            if (existing == null || (gameTime - existing.windowStartTick) >= DEFENSE_WINDOW_TICKS || gameTime < existing.windowStartTick) {
                return new DefenseWindow(gameTime, 0);
            }
            return existing;
        });
        synchronized (window) {
            int remaining = DEFENSE_WINDOW_CAP - window.gainedInWindow;
            if (remaining <= 0) {
                return 0;
            }
            int granted = Math.min(remaining, requestedGain);
            window.gainedInWindow += granted;
            return granted;
        }
    }

    /**
     * Checks and records the short debounce preventing a single melee combo from penalizing multiple times.
     */
    public boolean tryConsumeAttackPenaltyDebounce(UUID playerId, int targetEntityId, long gameTime) {
        if (playerId == null) {
            return false;
        }
        PlayerEntityKey key = new PlayerEntityKey(playerId, targetEntityId);
        Long last = this.attackDebounces.get(key);
        if (last != null && gameTime >= last && (gameTime - last) < ATTACK_DEBOUNCE_TICKS) {
            return false;
        }
        this.attackDebounces.put(key, gameTime);
        return true;
    }

    /**
     * Updates the player's last known village and returns {@code true} only when the player enters
     * a village from outside (or from a different village) and the 5-minute banner cooldown has expired.
     */
    public boolean checkAndRecordVillageEntry(UUID playerId, @Nullable ShinobiVillage currentVillage, long gameTime) {
        if (playerId == null) {
            return false;
        }
        if (currentVillage == null) {
            this.lastKnownVillage.remove(playerId);
            return false;
        }
        ShinobiVillage previous = this.lastKnownVillage.put(playerId, currentVillage);
        if (previous == currentVillage) {
            return false;
        }
        PlayerVillageKey key = new PlayerVillageKey(playerId, currentVillage);
        Long lastShown = this.entryBannerCooldowns.get(key);
        if (lastShown != null && gameTime >= lastShown && (gameTime - lastShown) < ENTRY_BANNER_COOLDOWN_TICKS) {
            return false;
        }
        this.entryBannerCooldowns.put(key, gameTime);
        return true;
    }

    public void clearPlayer(@Nullable UUID playerId) {
        if (playerId == null) {
            return;
        }
        this.defenseWindows.keySet().removeIf(key -> playerId.equals(key.playerId()));
        this.attackDebounces.keySet().removeIf(key -> playerId.equals(key.playerId()));
        this.entryBannerCooldowns.keySet().removeIf(key -> playerId.equals(key.playerId()));
        this.lastKnownVillage.remove(playerId);
    }

    public void clearAll() {
        this.defenseWindows.clear();
        this.attackDebounces.clear();
        this.entryBannerCooldowns.clear();
        this.lastKnownVillage.clear();
    }

    public int trackedEntryCount() {
        return this.defenseWindows.size() + this.attackDebounces.size()
                + this.entryBannerCooldowns.size() + this.lastKnownVillage.size();
    }
}
