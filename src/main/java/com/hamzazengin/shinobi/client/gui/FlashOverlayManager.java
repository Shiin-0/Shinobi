package com.hamzazengin.shinobi.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Client-only overlay state manager for the Flash Bomb (Hikaridama) high-intensity white screen flash.
 * Uses monotonic system time capped strictly at 2000 ms (2.0 s):
 * 35% full-blind hold phase + 65% smooth ease-out fade.
 */
public final class FlashOverlayManager {

    public static final int MAX_DURATION_TICKS = 40;
    public static final long MAX_DURATION_MS = 2000L;
    public static final float HOLD_RATIO = 0.35F;

    private static float peakIntensity = 0.0F;
    private static long startTimeMs = 0L;
    private static long durationMs = 0L;
    private static ResourceKey<Level> lastDimension = null;

    private FlashOverlayManager() {
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void triggerFlash(float intensity, int durationTicks) {
        if (!Float.isFinite(intensity) || intensity <= 0.0F || durationTicks <= 0) {
            return;
        }
        float clampedIntensity = Mth.clamp(intensity, 0.0F, 1.0F);
        int clampedTicks = Mth.clamp(durationTicks, 1, MAX_DURATION_TICKS);
        long requestedMs = Math.min(clampedTicks * 50L, MAX_DURATION_MS);
        long now = nowMs();

        if (!isActiveAt(now)) {
            peakIntensity = clampedIntensity;
            startTimeMs = now;
            durationMs = requestedMs;
            return;
        }

        long elapsedMs = Math.max(0L, now - startTimeMs);
        long remainingMs = Math.max(0L, durationMs - elapsedMs);
        float currentEffective = computeOverlayAlphaMs(peakIntensity, elapsedMs, durationMs);
        long refreshedDurationMs = Math.min(MAX_DURATION_MS, Math.max(remainingMs, requestedMs));

        if (clampedIntensity >= currentEffective) {
            peakIntensity = clampedIntensity;
            startTimeMs = now;
            durationMs = refreshedDurationMs;
        } else if (requestedMs > remainingMs) {
            peakIntensity = Math.max(currentEffective, clampedIntensity);
            startTimeMs = now;
            durationMs = refreshedDurationMs;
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

        if (!isActiveAt(nowMs())) {
            clear();
        }
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (guiGraphics == null) {
            return;
        }
        long now = nowMs();
        if (!isActiveAt(now)) {
            clear();
            return;
        }
        long elapsedMs = Math.max(0L, now - startTimeMs);
        float alpha = computeOverlayAlphaMs(peakIntensity, elapsedMs, durationMs);
        int alphaByte = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
        if (alphaByte <= 0) {
            return;
        }
        int argb = (alphaByte << 24) | 0x00FFFFFF;
        guiGraphics.fill(0, 0, guiGraphics.guiWidth(), guiGraphics.guiHeight(), argb);
    }

    public static void render(GuiGraphicsExtractor guiGraphics, float partialTick) {
        render(guiGraphics);
    }

    /**
     * Two-phase overlay alpha curve using elapsed milliseconds:
     * <ul>
     *     <li>Hold phase (first {@link #HOLD_RATIO} of duration): constant peak intensity.</li>
     *     <li>Fade phase (remaining 65%): smooth ease-out decay to 0.</li>
     * </ul>
     */
    public static float computeOverlayAlphaMs(float peak, long elapsedMs, long totalDurationMs) {
        if (!Float.isFinite(peak) || peak <= 0.0F || totalDurationMs <= 0L || elapsedMs >= totalDurationMs) {
            return 0.0F;
        }
        float clampedPeak = Mth.clamp(peak, 0.0F, 1.0F);
        float elapsedRatio = Mth.clamp((float) Math.max(0L, elapsedMs) / (float) totalDurationMs, 0.0F, 1.0F);
        if (elapsedRatio <= HOLD_RATIO) {
            return clampedPeak;
        }
        float fadeRemaining = Mth.clamp((1.0F - elapsedRatio) / (1.0F - HOLD_RATIO), 0.0F, 1.0F);
        return Mth.clamp(clampedPeak * easeOutSmooth(fadeRemaining), 0.0F, 1.0F);
    }

    public static float computeOverlayAlpha(float peak, float remainingWithPartial, int totalTicks) {
        if (totalTicks <= 0 || remainingWithPartial <= 0.0F) {
            return 0.0F;
        }
        long totalMs = Math.min(totalTicks * 50L, MAX_DURATION_MS);
        long remainingMs = Math.round(Mth.clamp(remainingWithPartial / (float) totalTicks, 0.0F, 1.0F) * totalMs);
        return computeOverlayAlphaMs(peak, Math.max(0L, totalMs - remainingMs), totalMs);
    }

    public static void clear() {
        peakIntensity = 0.0F;
        startTimeMs = 0L;
        durationMs = 0L;
    }

    private static boolean isActiveAt(long now) {
        return durationMs > 0L && peakIntensity > 0.0F && (now - startTimeMs) < durationMs;
    }

    public static boolean isActive() {
        return isActiveAt(nowMs());
    }

    public static long getDurationMs() {
        return durationMs;
    }

    public static int getRemainingTicks() {
        long now = nowMs();
        if (!isActiveAt(now)) {
            return 0;
        }
        long remainingMs = Math.max(0L, durationMs - Math.max(0L, now - startTimeMs));
        return (int) Math.min(MAX_DURATION_TICKS, (remainingMs + 49L) / 50L);
    }

    public static int getTotalDurationTicks() {
        return (int) Math.min(MAX_DURATION_TICKS, (durationMs + 49L) / 50L);
    }

    private static float easeOutSmooth(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        return p * p * (3.0F - 2.0F * p);
    }
}
