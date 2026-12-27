package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.config.ShinobiConfig;

import javax.annotation.Nullable;

/**
 * Pure formatting and layout helper for {@link ShinobiTargetHudOverlay} so logic can be unit-tested headlessly.
 */
public final class ShinobiTargetInfoFormatter {

    public static final int COMPACT_WIDTH = 98;
    public static final int COMPACT_HEIGHT = 20;
    public static final int MARGIN = 8;
    public static final int BOSS_BAR_STEP_Y = 19;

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

    public static String formatCompactHealthText(float health, float maxHealth) {
        int cur = Math.max(0, Math.round(health));
        int max = Math.max(1, Math.round(maxHealth));
        return cur + "/" + max;
    }

    /**
     * Computes green -> yellow -> red ARGB health bar color based on remaining HP percentage (0..100).
     */
    public static int resolveHealthGradientColor(int hpPercent) {
        int p = Math.max(0, Math.min(100, hpPercent));
        if (p >= 60) {
            // Green (#22C55E) -> Yellow (#EAB308)
            float t = (100 - p) / 40.0F;
            int r = Math.round(0x22 + (0xEA - 0x22) * t);
            int g = Math.round(0xC5 + (0xB3 - 0xC5) * t);
            int b = Math.round(0x5E + (0x08 - 0x5E) * t);
            return (0xFF << 24) | (r << 16) | (g << 8) | b;
        }
        // Yellow (#EAB308) -> Red (#EF4444)
        float t = (60 - p) / 60.0F;
        int r = Math.round(0xEA + (0xEF - 0xEA) * t);
        int g = Math.round(0xB3 + (0x44 - 0xB3) * t);
        int b = Math.round(0x08 + (0x44 - 0x08) * t);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    public static int computeHudX(ShinobiConfig.MobHudPosition position, int screenWidth, int boxWidth) {
        if (position == ShinobiConfig.MobHudPosition.TOP_CENTER) {
            return Math.max(MARGIN, (screenWidth - boxWidth) / 2);
        }
        return MARGIN;
    }

    public static int computeHudY(ShinobiConfig.MobHudPosition position, int activeBossBarCount) {
        if (position == ShinobiConfig.MobHudPosition.TOP_CENTER && activeBossBarCount > 0) {
            return MARGIN + activeBossBarCount * BOSS_BAR_STEP_Y;
        }
        return MARGIN;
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
