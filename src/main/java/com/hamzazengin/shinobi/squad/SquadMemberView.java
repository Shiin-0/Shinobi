package com.hamzazengin.shinobi.squad;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Lightweight immutable snapshot of a squad member sent to clients.
 */
public record SquadMemberView(
        UUID playerId,
        String name,
        boolean online,
        boolean leader,
        int healthPercent,
        int chakraPercent
) {
    public SquadMemberView {
        if (name == null || name.isBlank()) {
            name = "Shinobi";
        }
        healthPercent = clampPercent(healthPercent);
        chakraPercent = clampPercent(chakraPercent);
    }

    public static int clampPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public static boolean matchesId(@Nullable SquadMemberView view, @Nullable UUID id) {
        return view != null && id != null && id.equals(view.playerId());
    }
}
