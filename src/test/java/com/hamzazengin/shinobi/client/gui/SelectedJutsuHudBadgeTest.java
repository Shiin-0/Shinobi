package com.hamzazengin.shinobi.client.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SelectedJutsuHudBadgeTest {

    @Test
    public void badgeStaysAboveStaminaBarAndTextAcrossGuiScales() {
        int pillH = 14;
        int pillW = 90;
        int[][] scaledResolutions = {
                {320, 180},
                {427, 240},
                {480, 270},
                {640, 360},
                {960, 540}
        };

        for (int[] res : scaledResolutions) {
            int screenW = res[0];
            int screenH = res[1];
            int[] pos = ShinobiInGameGUI.computeBadgePosition(screenW, screenH, pillW, pillH);
            int pillX = pos[0];
            int pillY = pos[1];

            int staminaTextTop = screenH - 27;
            assertTrue(pillY + pillH < staminaTextTop,
                    "Badge bottom should stay above stamina text top at " + screenW + "x" + screenH);
            assertTrue(pillX >= 8, "Badge X should respect left margin at " + screenW + "x" + screenH);
            assertTrue(pillX + pillW <= screenW - 8 || pillX == 8,
                    "Badge should align to right margin unless clamped at left");
        }
    }

    @Test
    public void badgeClampsLeftMarginOnVeryNarrowScreen() {
        int[] pos = ShinobiInGameGUI.computeBadgePosition(100, 200, 120, 14);
        assertEquals(8, pos[0]);
        assertEquals(155, pos[1]);
    }

    @Test
    public void maxBadgeWidthScalesWithinBounds() {
        assertEquals(64, ShinobiInGameGUI.clampMaxBadgeWidth(120));
        assertEquals(128, ShinobiInGameGUI.clampMaxBadgeWidth(320));
        assertEquals(180, ShinobiInGameGUI.clampMaxBadgeWidth(480));
        assertEquals(180, ShinobiInGameGUI.clampMaxBadgeWidth(960));
    }

    @Test
    public void guiTickAndRenderAreSafeWhenMinecraftInstanceIsNull() {
        ShinobiInGameGUI inGameGui = new ShinobiInGameGUI();
        ChakraAndStaminaGUI barsGui = new ChakraAndStaminaGUI();

        inGameGui.clientTickEvent(null);
        inGameGui.renderGameOverlay(null);
        inGameGui.renderSelectedJutsuHudBadge(null);

        barsGui.tick();
        barsGui.render(null);
    }
}
