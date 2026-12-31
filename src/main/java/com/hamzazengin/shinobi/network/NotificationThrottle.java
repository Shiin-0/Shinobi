package com.hamzazengin.shinobi.network;

import com.hamzazengin.shinobi.config.ShinobiConfig;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dedicated-server-safe per-player, per-key 3-second notification throttle and client verbosity filter.
 * Uses injectable {@code nowMs} timestamps so unit tests stay deterministic without sleeping.
 */
public final class NotificationThrottle {

    public static final long THROTTLE_WINDOW_MS = 3000L;

    private static final Map<UUID, Map<String, Long>> LAST_SENT_MS = new ConcurrentHashMap<>();

    private NotificationThrottle() {
    }

    /**
     * Checks whether a notification with the given {@code key} and {@code category} may be sent to
     * {@code playerId} at {@code nowMs}. {@link NotificationCategory#CRITICAL} always bypasses throttling.
     * Different keys are tracked independently so one throttled alert never suppresses another.
     */
    public static boolean shouldAllow(@Nullable UUID playerId,
                                      @Nullable String key,
                                      NotificationCategory category,
                                      long nowMs) {
        if (category == NotificationCategory.CRITICAL) {
            return true;
        }
        if (playerId == null || key == null || key.isEmpty()) {
            return true;
        }
        Map<String, Long> perKey = LAST_SENT_MS.computeIfAbsent(playerId, id -> new ConcurrentHashMap<>());
        final boolean[] allowed = {false};
        perKey.compute(key, (k, lastMs) -> {
            if (lastMs == null || nowMs < lastMs || (nowMs - lastMs) >= THROTTLE_WINDOW_MS) {
                allowed[0] = true;
                return nowMs;
            }
            return lastMs;
        });
        return allowed[0];
    }

    /**
     * Client-side filter deciding whether a received notification should render under the player's
     * configured {@link ShinobiConfig.MessageVerbosity}. Never called on dedicated servers.
     */
    public static boolean shouldDisplayOnClient(NotificationCategory category,
                                                @Nullable ShinobiConfig.MessageVerbosity verbosity) {
        if (category == NotificationCategory.CRITICAL) {
            return true;
        }
        return verbosity == null || verbosity != ShinobiConfig.MessageVerbosity.MINIMAL;
    }

    public static int getTrackedPlayerCount() {
        return LAST_SENT_MS.size();
    }

    public static void clearPlayer(@Nullable UUID playerId) {
        if (playerId != null) {
            LAST_SENT_MS.remove(playerId);
        }
    }

    public static void clearAll() {
        LAST_SENT_MS.clear();
    }
}
