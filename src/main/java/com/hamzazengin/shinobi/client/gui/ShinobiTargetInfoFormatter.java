package com.hamzazengin.shinobi.client.gui;

import javax.annotation.Nullable;

/**
 * Pure formatting helper for {@link ShinobiTargetHudOverlay} so logic can be unit-tested headlessly.
 */
public final class ShinobiTargetInfoFormatter {

    private ShinobiTargetInfoFormatter() {
    }

    public static int computeHealthPercent(float health, float maxHealth) {
        if (maxHealth <= 0.0F || Float.isNaN(health) || Float.isNaN(maxHealth)) {
            return 0;
        }
        float ratio = Math.max(0.0F, Math.min(1.0F, health / maxHealth));
        return Math.round(ratio * 100.0F);
    }

    public static String formatHealthText(float health, float maxHealth) {
        int cur = Math.max(0, Math.round(health));
        int max = Math.max(1, Math.round(maxHealth));
        return cur + " / " + max + " HP";
    }

    public static String formatSubtitle(@Nullable String archetypeLabel,
                                        boolean isSquadMate,
                                        @Nullable Integer squadChakraPercent,
                                        @Nullable String publicAuraTag) {
        StringBuilder sb = new StringBuilder();
        if (isSquadMate) {
            sb.append("[Squad]");
            if (squadChakraPercent != null) {
                sb.append(" CP ").append(Math.max(0, Math.min(100, squadChakraPercent))).append("%");
            }
        } else if (archetypeLabel != null && !archetypeLabel.isBlank()) {
            sb.append(archetypeLabel);
        }
        if (publicAuraTag != null && !publicAuraTag.isBlank()) {
            if (sb.length() > 0) {
                sb.append(" • ");
            }
            sb.append(publicAuraTag);
        }
        return sb.toString();
    }

    public static int resolveBarColor(boolean isSquadMate, boolean isHostile) {
        if (isSquadMate) {
            return 0xFF22C55E; // emerald green
        }
        if (isHostile) {
            return 0xFFEF4444; // crimson red
        }
        return 0xFF38BDF8; // sky blue
    }
}
