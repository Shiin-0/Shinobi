package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.combat.ElementalComboType;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * Minimalist dark-themed top-center HUD badge displayed when an elemental synergy combo triggers.
 * Uses monotonic {@link System#nanoTime()} timing for smooth fade-in / hold / fade-out transitions.
 */
public final class ElementalComboHud {

    public static final long FADE_IN_MS = 150L;
    public static final long HOLD_MS = 1500L;
    public static final long FADE_OUT_MS = 350L;
    public static final long TOTAL_DURATION_MS = FADE_IN_MS + HOLD_MS + FADE_OUT_MS;

    @Nullable
    private static ElementalComboType currentCombo = null;
    private static boolean currentBonusXp = false;
    private static int currentMasteryGain = 0;
    private static long startedAtMs = 0L;

    private ElementalComboHud() {
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void show(@Nullable String comboTypeId, boolean bonusXpAwarded, int masteryGain) {
        ElementalComboType type = ElementalComboType.fromId(comboTypeId);
        if (type == null) {
            return;
        }
        showRaw(type, bonusXpAwarded, masteryGain, nowMs());
    }

    /**
     * Pure testable entry point updating the single combo notification slot.
     */
    public static void showRaw(@Nullable ElementalComboType type,
                               boolean bonusXpAwarded,
                               int masteryGain,
                               long nowMillis) {
        if (type == null) {
            return;
        }
        currentCombo = type;
        currentBonusXp = bonusXpAwarded;
        currentMasteryGain = Math.max(0, masteryGain);
        startedAtMs = nowMillis;
    }

    public static float computeAlpha(long nowMillis) {
        if (currentCombo == null) {
            return 0.0F;
        }
        long elapsed = nowMillis - startedAtMs;
        if (elapsed < 0L || elapsed >= TOTAL_DURATION_MS) {
            return 0.0F;
        }
        if (elapsed < FADE_IN_MS) {
            return Math.max(0.0F, Math.min(1.0F, elapsed / (float) FADE_IN_MS));
        }
        long holdEnd = FADE_IN_MS + HOLD_MS;
        if (elapsed <= holdEnd) {
            return 1.0F;
        }
        long fadeElapsed = elapsed - holdEnd;
        return Math.max(0.0F, Math.min(1.0F, 1.0F - (fadeElapsed / (float) FADE_OUT_MS)));
    }

    @Nullable
    public static ElementalComboType getCurrentCombo() {
        return currentCombo;
    }

    public static boolean isCurrentBonusXp() {
        return currentBonusXp;
    }

    public static int getCurrentMasteryGain() {
        return currentMasteryGain;
    }

    public static boolean isActive() {
        return currentCombo != null && computeAlpha(nowMs()) > 0.01F;
    }

    public static void clear() {
        currentCombo = null;
        currentBonusXp = false;
        currentMasteryGain = 0;
        startedAtMs = 0L;
    }

    public static final int BOSS_BAR_STEP_Y = 19;
    public static final int MAX_STACKED_BOSS_BARS = 3;

    public static int computeComboY(int bossBarCount, boolean mobHudTopCenter) {
        int clampedBars = Math.max(0, Math.min(MAX_STACKED_BOSS_BARS, bossBarCount));
        int baseY = (mobHudTopCenter ? 50 : 18) + (clampedBars * BOSS_BAR_STEP_Y);
        return baseY;
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (guiGraphics == null || !ShinobiConfig.showElementalComboHud || currentCombo == null) {
            return;
        }
        long now = nowMs();
        float alpha = computeAlpha(now);
        if (alpha <= 0.01F) {
            clear();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) {
            return;
        }
        Font font = mc.font;

        String name = Component.translatable(currentCombo.translationKey()).getString();
        String effect = Component.translatable(currentCombo.effectTranslationKey()).getString();
        StringBuilder line = new StringBuilder(name).append(" · ").append(effect);
        if (currentBonusXp) {
            line.append("  +XP");
            if (currentMasteryGain > 0) {
                line.append(" +").append(currentMasteryGain).append("M");
            }
        }
        String text = line.toString();

        int screenW = guiGraphics.guiWidth();
        int padX = 7;
        int accentW = 2;
        int cardH = 16;
        int maxCardW = Math.max(80, screenW - 24);
        int maxTextW = maxCardW - (padX * 2 + accentW + 2);
        if (font.width(text) > maxTextW) {
            text = font.plainSubstrByWidth(text, Math.max(20, maxTextW - 6)) + "…";
        }
        int cardW = font.width(text) + padX * 2 + accentW + 2;
        int x = (screenW - cardW) / 2;
        boolean mobHudTopCenter = ShinobiConfig.mobHealthHudEnabled
                && ShinobiConfig.mobHealthHudPosition == ShinobiConfig.MobHudPosition.TOP_CENTER;
        int y = computeComboY(0, mobHudTopCenter);

        int bgAlpha = Mth.clamp(Math.round(alpha * 0xCC), 0, 255);
        int borderAlpha = Mth.clamp(Math.round(alpha * 0xFF), 0, 255);
        int textAlpha = Mth.clamp(Math.round(alpha * 0xFF), 0, 255);

        int accentRgb = currentCombo.accentColorArgb() & 0x00FFFFFF;
        int bgColor = (bgAlpha << 24) | 0x0F111A;
        int outlineColor = (borderAlpha << 24) | 0x33384F;
        int accentColor = (borderAlpha << 24) | accentRgb;
        int textColor = (textAlpha << 24) | 0xF1F5F9;

        guiGraphics.fill(x, y, x + cardW, y + cardH, bgColor);
        guiGraphics.outline(x, y, cardW, cardH, outlineColor);
        guiGraphics.fill(x + 1, y + 1, x + 1 + accentW, y + cardH - 1, accentColor);
        guiGraphics.text(font, text, x + accentW + padX, y + 4, textColor, true);
    }
}
