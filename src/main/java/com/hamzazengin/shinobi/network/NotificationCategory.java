package com.hamzazengin.shinobi.network;

/**
 * Dedicated-server-safe notification priority categories for Shinobi messaging and HUD routing.
 */
public enum NotificationCategory {
    /** Always shown in persistent chat/HUD; never suppressed by MINIMAL mode or throttling. */
    CRITICAL,
    /** Routine gameplay feedback (chakra/stamina/cooldown/range/lock); routed to HUD with per-key 3s throttle. */
    ROUTINE_ACTION_BAR,
    /** Secondary ambient hints; hidden in MINIMAL mode and throttled per key (3s). */
    AMBIENT_HINT;

    private static final NotificationCategory[] VALUES = values();

    public static NotificationCategory fromOrdinal(int ordinal) {
        if (ordinal >= 0 && ordinal < VALUES.length) {
            return VALUES[ordinal];
        }
        return ROUTINE_ACTION_BAR;
    }
}
