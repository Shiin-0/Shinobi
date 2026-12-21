package com.hamzazengin.shinobi.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Client-only overlay state manager for the Flash Bomb (Hikaridama) high-intensity white screen flash.
 * Capped strictly at 2.0 seconds (40 ticks): 35% full-blind hold phase + 65% smooth ease-out fade.
 */
public final class FlashOverlayManager {

    public static final int MAX_DURATION_TICKS = 40;
    public static final float HOLD_RATIO = 0.35F;
    private static final float MAX_PEAK_ALPHA = 1.0F;

    private static float flashAlpha = 0.0F;
    private static int remainingTicks = 0;
    private static int totalDurationTicks = 0;
    private static ResourceKey<Level> lastDimension = null;

    private FlashOverlayManager() {
    }

    public static void triggerFlash(float intensity, int durationTicks) {
        if (!Float.isFinite(intensity) || intensity <= 0.0F || durationTicks <= 0) {
            return;
        }
        float clampedIntensity = Mth.clamp(intensity, 0.0F, 1.0F);
        int clampedDuration = Mth.clamp(durationTicks, 1, MAX_DURATION_TICKS);

        if (remainingTicks <= 0 || totalDurationTicks <= 0) {
            flashAlpha = clampedIntensity;
            remainingTicks = clampedDuration;
            totalDurationTicks = clampedDuration;
            return;
        }

        float currentEffectiveIntensity = computeOverlayAlpha(flashAlpha, remainingTicks, totalDurationTicks);
        int refreshedRemaining = Math.min(MAX_DURATION_TICKS, Math.max(remainingTicks, clampedDuration));

        if (clampedIntensity >= currentEffectiveIntensity) {
            flashAlpha = clampedIntensity;
            remainingTicks = refreshedRemaining;
            totalDurationTicks = refreshedRemaining;
        } else if (clampedDuration > remainingTicks) {
            flashAlpha = Math.max(currentEffectiveIntensity, clampedIntensity);
            remainingTicks = refreshedRemaining;
            totalDurationTicks = refreshedRemaining;
        }
    }

    public static void tick() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.player == null || !mc.player.isAlive() || mc.player.isDeadOrDying()) {
            clear();
            lastDimension = null;
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        if (lastDimension != null && !lastDimension.equals(dim)) {
            clear();
        }
        lastDimension = dim;

        if (mc.isPaused()) {
            return;
        }
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks <= 0) {
                clear();
            }
        }
    }

    public static void render(GuiGraphicsExtractor guiGraphics, float partialTick) {
        if (guiGraphics == null || remainingTicks <= 0 || totalDurationTicks <= 0 || flashAlpha <= 0.0F) {
            return;
        }
        float clampedPartial = Mth.clamp(partialTick, 0.0F, 1.0F);
        float remainingWithPartial = Math.max(0.0F, remainingTicks - clampedPartial);
        if (remainingWithPartial <= 0.0F) {
            return;
        }

        float alpha = computeOverlayAlpha(flashAlpha, remainingWithPartial, totalDurationTicks);
        if (alpha <= 0.001F) {
            return;
        }

        float elapsedRatio = 1.0F - Mth.clamp(remainingWithPartial / (float) totalDurationTicks, 0.0F, 1.0F);
        float fadeBlend = elapsedRatio <= HOLD_RATIO
                ? 0.0F
                : Mth.clamp((elapsedRatio - HOLD_RATIO) / (1.0F - HOLD_RATIO), 0.0F, 1.0F);
        float r = 1.0F;
        float g = Mth.lerp(fadeBlend, 1.0F, 0.96F);
        float b = Mth.lerp(fadeBlend, 1.0F, 0.90F);

        int color = ARGB.colorFromFloat(alpha, r, g, b);
        guiGraphics.fill(0, 0, guiGraphics.guiWidth(), guiGraphics.guiHeight(), color);
    }

    /**
     * Computes the two-phase overlay alpha:
     * <ul>
     *     <li>Hold phase (first {@link #HOLD_RATIO} of duration): constant peak intensity.</li>
     *     <li>Fade phase (remaining 65%): smooth ease-out decay to 0.</li>
     * </ul>
     */
    public static float computeOverlayAlpha(float peakIntensity, float remainingWithPartial, int totalTicks) {
        if (!Float.isFinite(peakIntensity) || peakIntensity <= 0.0F || totalTicks <= 0 || remainingWithPartial <= 0.0F) {
            return 0.0F;
        }
        float clampedPeak = Mth.clamp(peakIntensity, 0.0F, 1.0F) * MAX_PEAK_ALPHA;
        float remainingRatio = Mth.clamp(remainingWithPartial / (float) totalTicks, 0.0F, 1.0F);
        float elapsedRatio = 1.0F - remainingRatio;
        if (elapsedRatio <= HOLD_RATIO) {
            return clampedPeak;
        }
        float fadeRemaining = Mth.clamp((1.0F - elapsedRatio) / (1.0F - HOLD_RATIO), 0.0F, 1.0F);
        return Mth.clamp(clampedPeak * easeOutSmooth(fadeRemaining), 0.0F, 1.0F);
    }

    public static void clear() {
        flashAlpha = 0.0F;
        remainingTicks = 0;
        totalDurationTicks = 0;
    }

    public static boolean isActive() {
        return remainingTicks > 0 && totalDurationTicks > 0 && flashAlpha > 0.0F;
    }

    public static int getRemainingTicks() {
        return remainingTicks;
    }

    public static int getTotalDurationTicks() {
        return totalDurationTicks;
    }

    private static float easeOutSmooth(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        return p * p * (3.0F - 2.0F * p);
    }
}
