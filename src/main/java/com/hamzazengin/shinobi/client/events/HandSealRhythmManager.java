package com.hamzazengin.shinobi.client.events;

import net.minecraft.util.Mth;

/**
 * Lightweight monotonic {@link System#nanoTime()} client timer driving the first-person
 * hand-seal chakra pulse and subtle wrist rhythm in {@code FirstPersonJutsuRenderer}.
 * Replaces any in-flight sequence cleanly to prevent audio/visual overlap.
 */
public final class HandSealRhythmManager {

    public static final long DEFAULT_VISUAL_DURATION_MS = 280L;

    private static long startedAtMs = 0L;
    private static long durationMs = 0L;
    private static int beatCount = 0;
    private static int accentColorRgb = 0x88CCFF;

    private HandSealRhythmManager() {
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void trigger(int colorRgb, int beats, long visualDurationMs) {
        triggerRaw(colorRgb, beats, visualDurationMs, nowMs());
    }

    /**
     * Pure testable entry point starting (or cleanly replacing) the active hand-seal visual sequence.
     */
    public static void triggerRaw(int colorRgb, int beats, long visualDurationMs, long nowMillis) {
        if (beats <= 0 || visualDurationMs <= 0L) {
            return;
        }
        accentColorRgb = colorRgb & 0x00FFFFFF;
        beatCount = Math.max(1, Math.min(3, beats));
        durationMs = visualDurationMs;
        startedAtMs = nowMillis;
    }

    public static float samplePulseIntensity() {
        return samplePulseIntensity(nowMs());
    }

    /**
     * Returns a sharp rhythmic pulse envelope in {@code [0..1]} with {@code beatCount} peaks
     * across {@code durationMs}, or {@code 0.0F} when inactive/expired.
     */
    public static float samplePulseIntensity(long nowMillis) {
        if (beatCount <= 0 || durationMs <= 0L) {
            return 0.0F;
        }
        long elapsed = nowMillis - startedAtMs;
        if (elapsed < 0L || elapsed >= durationMs) {
            return 0.0F;
        }
        float progress = elapsed / (float) durationMs;
        float envelope = 1.0F - progress * progress;
        float wave = Math.abs(Mth.sin(progress * beatCount * (float) Math.PI));
        return Mth.clamp(wave * envelope, 0.0F, 1.0F);
    }

    public static float sampleProgress(long nowMillis) {
        if (beatCount <= 0 || durationMs <= 0L) {
            return 0.0F;
        }
        long elapsed = nowMillis - startedAtMs;
        if (elapsed < 0L || elapsed >= durationMs) {
            return 0.0F;
        }
        return Mth.clamp(elapsed / (float) durationMs, 0.0F, 1.0F);
    }

    public static int getAccentColorRgb() {
        return accentColorRgb;
    }

    public static int getBeatCount() {
        return beatCount;
    }

    public static boolean isActive(long nowMillis) {
        return beatCount > 0 && durationMs > 0L && nowMillis >= startedAtMs && (nowMillis - startedAtMs) < durationMs;
    }

    public static void clear() {
        startedAtMs = 0L;
        durationMs = 0L;
        beatCount = 0;
        accentColorRgb = 0x88CCFF;
    }
}
