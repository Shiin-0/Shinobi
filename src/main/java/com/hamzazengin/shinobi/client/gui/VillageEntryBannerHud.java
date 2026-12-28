package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * Minimalist dark-themed top-center village entry banner matching {@link ElementalComboHud}.
 * Dynamically shifts below {@link ElementalComboHud} whenever both are active so they never overlap.
 */
public final class VillageEntryBannerHud {

    public static final long FADE_IN_MS = 200L;
    public static final long HOLD_MS = 1800L;
    public static final long FADE_OUT_MS = 400L;
    public static final long TOTAL_DURATION_MS = FADE_IN_MS + HOLD_MS + FADE_OUT_MS;
    public static final int STACK_OFFSET_Y = 22;

    @Nullable
    private static ShinobiVillage currentVillage = null;
    private static int currentScore = 0;
    private static long startedAtMs = 0L;

    private VillageEntryBannerHud() {
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void show(@Nullable String villageId, int score) {
        ShinobiVillage village = ShinobiVillage.byId(villageId);
        if (village == null) {
            return;
        }
        showRaw(village, score, nowMs());
    }

    /**
     * Pure testable entry point updating the single village banner slot.
     */
    public static void showRaw(@Nullable ShinobiVillage village, int score, long nowMillis) {
        if (village == null) {
            return;
        }
        currentVillage = village;
        currentScore = VillageReputationTier.clampScore(score);
        startedAtMs = nowMillis;
    }

    public static float computeAlpha(long nowMillis) {
        if (currentVillage == null) {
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

    public static int computeBannerY(boolean mobHudTopCenter, boolean comboHudActive) {
        return computeBannerY(0, mobHudTopCenter, comboHudActive);
    }

    public static int computeBannerY(int bossBarCount, boolean mobHudTopCenter, boolean comboHudActive) {
        int baseY = ElementalComboHud.computeComboY(bossBarCount, mobHudTopCenter);
        return comboHudActive ? baseY + STACK_OFFSET_Y : baseY;
    }

    @Nullable
    public static ShinobiVillage getCurrentVillage() {
        return currentVillage;
    }

    public static int getCurrentScore() {
        return currentScore;
    }

    public static void clear() {
        currentVillage = null;
        currentScore = 0;
        startedAtMs = 0L;
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (guiGraphics == null || !ShinobiConfig.showVillageEntryBanner || currentVillage == null) {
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

        VillageReputationTier tier = VillageReputationTier.fromScore(currentScore);
        String villageName = Component.translatable(currentVillage.getTranslationKey()).getString();
        String tierName = Component.translatable(tier.getTranslationKey()).getString();
        String text = villageName + " · " + tierName;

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
        int y = computeBannerY(mobHudTopCenter, ElementalComboHud.isActive());

        int bgAlpha = Mth.clamp(Math.round(alpha * 0xCC), 0, 255);
        int borderAlpha = Mth.clamp(Math.round(alpha * 0xFF), 0, 255);
        int textAlpha = Mth.clamp(Math.round(alpha * 0xFF), 0, 255);

        int accentRgb = currentVillage.getAccentColor();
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
