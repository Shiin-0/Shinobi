package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.network.s2c.ClientWarningPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Single-slot centralized compact warning HUD rendered cleanly above the hotbar (~0.78x scale,
 * 1.4s duration with 0.3s fade-out). Includes built-in spam protection:
 * <ul>
 *     <li>Same message while active: refreshes timer cleanly (zero flicker or stacking).</li>
 *     <li>Different message while active: replaces the single slot immediately.</li>
 * </ul>
 */
public final class ShinobiWarningHud {

    public static final long DISPLAY_DURATION_MS = 1400L;
    public static final long FADE_OUT_MS = 300L;
    public static final float TEXT_SCALE = 0.78F;

    private static String currentText = "";
    private static int currentColor = ClientWarningPacket.RESOURCE_WARNING_COLOR;
    private static long expiresAtMs = 0L;

    private ShinobiWarningHud() {
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    public static void show(Component component) {
        show(component, ClientWarningPacket.RESOURCE_WARNING_COLOR);
    }

    public static void show(Component component, int colorArgb) {
        if (component == null) {
            return;
        }
        showRaw(component.getString(), colorArgb, nowMs());
    }

    /**
     * Pure testable entry point managing single-slot debounce/replacement.
     */
    public static void showRaw(String text, int colorArgb, long nowMillis) {
        if (text == null || text.isBlank()) {
            return;
        }
        if (text.equals(currentText) && nowMillis < expiresAtMs) {
            // Debounce: extend visibility cleanly without flicker or stacking.
            expiresAtMs = nowMillis + DISPLAY_DURATION_MS;
            return;
        }
        currentText = text;
        currentColor = colorArgb;
        expiresAtMs = nowMillis + DISPLAY_DURATION_MS;
    }

    public static float computeAlpha(long nowMillis) {
        long remaining = expiresAtMs - nowMillis;
        if (remaining <= 0L || currentText.isEmpty()) {
            return 0.0F;
        }
        if (remaining < FADE_OUT_MS) {
            return Math.max(0.0F, Math.min(1.0F, remaining / (float) FADE_OUT_MS));
        }
        return 1.0F;
    }

    public static String getCurrentText() {
        return currentText;
    }

    public static void clear() {
        currentText = "";
        expiresAtMs = 0L;
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (guiGraphics == null || currentText.isEmpty()) {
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
        int alphaByte = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
        int textColor = (alphaByte << 24) | (currentColor & 0x00FFFFFF);

        int screenW = guiGraphics.guiWidth();
        int screenH = guiGraphics.guiHeight();
        int textW = font.width(currentText);
        float scaledW = textW * TEXT_SCALE;
        float drawX = (screenW - scaledW) * 0.5F;
        float drawY = screenH - 52.0F;

        guiGraphics.pose().pushMatrix();
        try {
            guiGraphics.pose().translate(drawX, drawY);
            guiGraphics.pose().scale(TEXT_SCALE, TEXT_SCALE);
            guiGraphics.text(font, currentText, 0, 0, textColor, true);
        } finally {
            guiGraphics.pose().popMatrix();
        }
    }
}
