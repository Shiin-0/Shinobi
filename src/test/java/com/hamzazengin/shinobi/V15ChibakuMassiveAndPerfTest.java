package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Shinobi v1.5 massive Chibaku Tensei meteor, 360-degree 4-quadrant symmetric concentric crater shells,
 * exact t=110 synced impact timing, near-camera debris fade/cull, and +-22m / -4..+32m culling box.
 */
class V15ChibakuMassiveAndPerfTest {

    @Test
    void concentricCraterShellsAreFullySymmetricInAllFourQuadrants() {
        for (double radius : new double[]{6.0D, 14.0D}) {
            List<List<int[]>> shells = ChibakuTenseiRules.computeCraterColumnsByShell(radius, ChibakuTenseiRules.CRATER_SHELL_TICKS);
            assertEquals(5, shells.size(), "Crater must be split across 5 concentric tick shells");

            int pp = 0, np = 0, pn = 0, nn = 0;
            for (List<int[]> shell : shells) {
                assertFalse(shell.isEmpty(), "Every shell must contain columns for radius " + radius);
                for (int[] col : shell) {
                    int dx = col[0];
                    int dz = col[1];
                    if (dx > 0 && dz > 0) pp++;
                    if (dx < 0 && dz > 0) np++;
                    if (dx > 0 && dz < 0) pn++;
                    if (dx < 0 && dz < 0) nn++;
                }
            }
            assertTrue(pp > 0, "Positive-positive quadrant must be populated");
            assertEquals(pp, np, "Crater must be symmetric across X axis");
            assertEquals(pp, pn, "Crater must be symmetric across Z axis");
            assertEquals(pp, nn, "Crater must be 4-quadrant symmetric");
        }
    }

    @Test
    void massiveMeteorScaleRiseHeightAndSyncedImpactTimingAreValid() {
        assertFalse(ShinobiConfig.chibakuBreakBlocks, "Default must remain false");
        assertEquals(3.0F, ChibakuTenseiRules.computeMeteorRadius(0), 0.001F);
        assertEquals(7.5F, ChibakuTenseiRules.computeMeteorRadius(700), 0.001F);
        assertEquals(12.0D, ChibakuTenseiRules.computeRiseHeight(0), 0.001D);
        assertEquals(16.0D, ChibakuTenseiRules.computeRiseHeight(700), 0.001D);
        assertEquals(4, ChibakuTenseiRules.computeCraterDepth(0));
        assertEquals(9, ChibakuTenseiRules.computeCraterDepth(700));

        // Exact synced impact at t=110 with resting burst window 110..140
        assertEquals(-16.0F, ChibakuTenseiRules.computeSyncedVerticalOffset(0.0F, 16.0D), 0.01F);
        assertEquals(0.0F, ChibakuTenseiRules.computeSyncedVerticalOffset(50.0F, 16.0D), 0.01F);
        assertTrue(ChibakuTenseiRules.computeSyncedVerticalOffset(100.0F, 16.0D) < 0.0F);
        assertTrue(ChibakuTenseiRules.computeSyncedVerticalOffset(100.0F, 16.0D) > -16.0F);
        assertEquals(-16.0F, ChibakuTenseiRules.computeSyncedVerticalOffset(110.0F, 16.0D), 0.01F);
        assertEquals(-16.0F, ChibakuTenseiRules.computeSyncedVerticalOffset(140.0F, 16.0D), 0.01F);
    }

    @Test
    void debrisCameraFadeAndWideCullingBoxPreventClippingAndPopOut() {
        assertEquals(0.0F, ChibakuTenseiRules.computeDebrisCameraAlpha(0.5D), 0.001F);
        assertEquals(0.0F, ChibakuTenseiRules.computeDebrisCameraAlpha(1.99D), 0.001F);
        assertEquals(0.0F, ChibakuTenseiRules.computeDebrisCameraAlpha(2.0D), 0.001F);
        float mid = ChibakuTenseiRules.computeDebrisCameraAlpha(2.5D);
        assertEquals(0.5F, mid, 0.001F, "Midpoint camera fade between 2.0m and 3.0m should be 0.5");
        assertEquals(1.0F, ChibakuTenseiRules.computeDebrisCameraAlpha(3.0D), 0.001F);
        assertEquals(1.0F, ChibakuTenseiRules.computeDebrisCameraAlpha(10.0D), 0.001F);

        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE, new Vec3(0, 64, 0), null, new AABB(0, 0, 0, 1, 1, 1));
        assertEquals(-22.0D, box.minX, 0.001D);
        assertEquals(22.0D, box.maxX, 0.001D);
        assertEquals(60.0D, box.minY, 0.001D);
        assertEquals(96.0D, box.maxY, 0.001D);
        assertEquals(-22.0D, box.minZ, 0.001D);
        assertEquals(22.0D, box.maxZ, 0.001D);
    }

    @Test
    void floatingFoliageSelectorRockCoreColorsAndImpactFadeAreValid() {
        // Floating foliage selector: clears only non-solid replaceable/foliage without BE or protection
        assertTrue(ChibakuTenseiRules.shouldClearFloatingFoliage(false, true, false, false));
        assertFalse(ChibakuTenseiRules.shouldClearFloatingFoliage(true, true, false, false), "Solid blocks never cleared");
        assertFalse(ChibakuTenseiRules.shouldClearFloatingFoliage(false, false, false, false), "Non-foliage never cleared");
        assertFalse(ChibakuTenseiRules.shouldClearFloatingFoliage(false, true, true, false), "BlockEntities never cleared");
        assertFalse(ChibakuTenseiRules.shouldClearFloatingFoliage(false, true, false, true), "Protected blocks never cleared");

        // Rock core colors must NOT be bright purple or muddy black
        for (ChibakuTenseiRules.BiomePalette pal : ChibakuTenseiRules.BiomePalette.values()) {
            float[] rgb = ChibakuTenseiRules.computeMeteorCoreColor(pal);
            assertEquals(3, rgb.length);
            boolean isBrightPurple = rgb[2] > rgb[0] + 0.12F && rgb[2] > rgb[1] + 0.12F;
            assertFalse(isBrightPurple, "Meteor rock core color must not be purple for palette " + pal);
            float luminance = 0.2126F * rgb[0] + 0.7152F * rgb[1] + 0.0722F * rgb[2];
            assertTrue(luminance >= 0.30F,
                    "Meteor rock core color must have natural daylight luminance >= 0.30 for " + pal + ", got " + luminance);
        }

        // Impact fade duration stays in 24..28 tick cinematic window
        assertTrue(ChibakuTenseiRules.IMPACT_FADE_TICKS >= 24 && ChibakuTenseiRules.IMPACT_FADE_TICKS <= 28);
        assertEquals(ChibakuTenseiRules.TOTAL_LIFE_TICKS + ChibakuTenseiRules.IMPACT_FADE_TICKS,
                ChibakuTenseiRules.VISUAL_TOTAL_TICKS);
    }
}
