package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for v1.4 Pre-Phase 4 fixes:
 * <ol>
 *   <li>Chakra Metal Ore diamond-depth worldgen, deepslate targeting &amp; Silk Touch/Fortune loot</li>
 *   <li>Chakra refund invariant (never refund more than deducted, 0 in creative)</li>
 *   <li>JutsuTreeViewport free 2D pan (left-click threshold + immediate middle-click)</li>
 * </ol>
 */
class PrePhase4FixesTest {

    @Test
    void chakraMetalOreUsesDiamondDepthDeepslateAndFortuneSilkTouchLoot() throws IOException {
        Path featurePath = Path.of("src/main/resources/data/shinobi/worldgen/feature/ore_chakra_metal.json");
        JsonObject feature = JsonParser.parseString(Files.readString(featurePath, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(0.5D, feature.get("discard_chance_on_air_exposure").getAsDouble(), 0.001D);
        assertEquals(5, feature.get("size").getAsInt());

        String featureRaw = feature.toString();
        assertTrue(featureRaw.contains("minecraft:stone_ore_replaceables"));
        assertTrue(featureRaw.contains("minecraft:deepslate_ore_replaceables"));
        assertTrue(featureRaw.contains("shinobi:chakra_metal_ore"));
        assertTrue(featureRaw.contains("shinobi:deepslate_chakra_metal_ore"));

        Path placedPath = Path.of("src/main/resources/data/shinobi/worldgen/placed_feature/ore_chakra_metal_placed.json");
        JsonObject placed = JsonParser.parseString(Files.readString(placedPath, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray placements = placed.getAsJsonArray("placement");
        boolean foundCount = false;
        boolean foundHeight = false;
        for (JsonElement el : placements) {
            JsonObject obj = el.getAsJsonObject();
            String type = obj.get("type").getAsString();
            if ("minecraft:count".equals(type)) {
                assertEquals(6, obj.get("count").getAsInt());
                foundCount = true;
            } else if ("minecraft:height_range".equals(type)) {
                JsonObject h = obj.getAsJsonObject("height");
                assertEquals("minecraft:trapezoid", h.get("type").getAsString());
                assertEquals(-64, h.getAsJsonObject("min_inclusive").get("absolute").getAsInt());
                assertEquals(16, h.getAsJsonObject("max_inclusive").get("absolute").getAsInt());
                foundHeight = true;
            }
        }
        assertTrue(foundCount && foundHeight, "Both count and height_range placements must be defined");

        for (String lootFile : new String[]{"chakra_metal_ore.json", "deepslate_chakra_metal_ore.json"}) {
            Path lootPath = Path.of("src/main/resources/data/shinobi/loot_table/blocks", lootFile);
            String lootRaw = Files.readString(lootPath, StandardCharsets.UTF_8);
            assertTrue(lootRaw.contains("minecraft:silk_touch"), lootFile + " must support Silk Touch");
            assertTrue(lootRaw.contains("minecraft:fortune"), lootFile + " must support Fortune");
            assertTrue(lootRaw.contains("minecraft:ore_drops"), lootFile + " must use ore_drops formula");
        }
    }

    @Test
    void chakraRefundInvariantNeverOverRefundsOrRefundsInCreative() {
        // Suppose discounted cast deducted 72.0 instead of base 120.0
        float preCast = 200.0F;
        float actualDeducted = 72.0F;
        float afterDeduct = preCast - actualDeducted;
        float afterRefund = afterDeduct + Ability.computeRefundAmount(actualDeducted, false);
        assertEquals(preCast, afterRefund, 0.001F, "Net chakra change on empty cast must be exactly 0.0");

        // Creative mode must never receive phantom chakra refunds
        assertEquals(0.0F, Ability.computeRefundAmount(actualDeducted, true), 0.001F);
        assertEquals(0.0F, Ability.computeRefundAmount(0.0F, false), 0.001F);
        assertEquals(0.0F, Ability.computeRefundAmount(-5.0F, false), 0.001F);
    }

    @Test
    void jutsuTreeViewportSupportsFree2DPanWithLeftAndMiddleMouseAcrossZoomLevels() {
        int viewW = 400;
        int viewH = 260;
        int contentW = 900;
        int contentH = 600;

        for (float targetZoom : new float[]{0.50F, 1.00F, 1.65F}) {
            JutsuTreeViewport vp = new JutsuTreeViewport();
            // Adjust zoom via zoomAt steps
            while (vp.getZoom() > targetZoom + 0.06F) {
                vp.zoomByCenter(-1.0D, 0, 0, viewW, viewH, contentW, contentH);
            }
            while (vp.getZoom() < targetZoom - 0.06F) {
                vp.zoomByCenter(1.0D, 0, 0, viewW, viewH, contentW, contentH);
            }

            // Short left-click (< 5px) must NOT register as drag
            vp.beginPointer(100.0D, 100.0D, 0);
            assertFalse(vp.dragPointer(102.0D, 101.0D, 2.0D, 1.0D, viewW, viewH, contentW, contentH));
            assertFalse(vp.endPointer());

            // Left-click drag (>= 5px) pans both X and Y
            double beforeX = vp.getPanX();
            double beforeY = vp.getPanY();
            vp.beginPointer(100.0D, 100.0D, 0);
            assertTrue(vp.dragPointer(70.0D, 80.0D, -30.0D, -20.0D, viewW, viewH, contentW, contentH));
            assertTrue(vp.getPanX() > beforeX, "Left drag left must increase panX at zoom " + vp.getZoom());
            assertTrue(vp.getPanY() > beforeY, "Left drag up must increase panY at zoom " + vp.getZoom());
            assertTrue(vp.endPointer());

            // Middle-click (button 2) immediately pans without 5px threshold
            double midBeforeX = vp.getPanX();
            vp.beginPointer(100.0D, 100.0D, 2);
            assertTrue(vp.dragPointer(98.0D, 100.0D, -2.0D, 0.0D, viewW, viewH, contentW, contentH));
            assertTrue(vp.getPanX() > midBeforeX, "Middle drag must pan immediately with < 5px delta");
            assertTrue(vp.endPointer());
        }
    }
}
