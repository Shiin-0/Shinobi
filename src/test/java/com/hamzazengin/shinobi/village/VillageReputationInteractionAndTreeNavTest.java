package com.hamzazengin.shinobi.village;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VillageReputationInteractionAndTreeNavTest {

    @Test
    void testJutsuTreeViewportZoomBoundsAndCursorAnchor() {
        JutsuTreeViewport vp = new JutsuTreeViewport();
        int viewX = 20;
        int viewY = 40;
        int viewW = 280;
        int viewH = 180;
        int contentW = 700;
        int contentH = 500;

        // Cursor-anchored zoom keeps canvas coordinate under mouse fixed (before clamp hits)
        double mx = viewX + 120;
        double my = viewY + 90;
        vp.beginPointer(mx, my);
        vp.dragPointer(mx - 40, my - 30, -40, -30, viewW, viewH, contentW, contentH);
        vp.endPointer();

        double beforeX = vp.screenToCanvasX(mx, viewX);
        double beforeY = vp.screenToCanvasY(my, viewY);
        vp.zoomAt(mx, my, 1.0, viewX, viewY, viewW, viewH, contentW, contentH);
        double afterX = vp.screenToCanvasX(mx, viewX);
        double afterY = vp.screenToCanvasY(my, viewY);

        assertEquals(beforeX, afterX, 1e-3);
        assertEquals(beforeY, afterY, 1e-3);

        // Inverse transform round-trip
        assertEquals(mx, vp.canvasToScreenX(afterX, viewX), 1e-3);
        assertEquals(my, vp.canvasToScreenY(afterY, viewY), 1e-3);

        // Upper and lower zoom bounds
        for (int i = 0; i < 20; i++) {
            vp.zoomAt(mx, my, 1.0, viewX, viewY, viewW, viewH, contentW, contentH);
        }
        assertEquals(JutsuTreeViewport.MAX_ZOOM, vp.getZoom(), 1e-4F);

        for (int i = 0; i < 30; i++) {
            vp.zoomAt(mx, my, -1.0, viewX, viewY, viewW, viewH, contentW, contentH);
        }
        assertEquals(0.35F, JutsuTreeViewport.MIN_ZOOM, 1e-4F);
        assertEquals(JutsuTreeViewport.MIN_ZOOM, vp.getZoom(), 1e-4F);

        vp.resetView(viewW, viewH, contentW, contentH);
        assertEquals(1.0F, vp.getZoom(), 1e-4F);
        assertEquals(0.0, vp.getPanX(), 1e-4);
        assertEquals(0.0, vp.getPanY(), 1e-4);
    }

    @Test
    void testClickVsDragThresholdAndPanClamping() {
        JutsuTreeViewport vp = new JutsuTreeViewport();
        vp.beginPointer(100, 100);
        // Movement under 5px threshold must be treated as a short click
        assertFalse(vp.dragPointer(102, 102, 2, 2, 280, 180, 600, 400));
        assertFalse(vp.endPointer());

        // Movement >= 5px threshold starts dragging and suppresses click selection
        vp.beginPointer(100, 100);
        assertTrue(vp.dragPointer(106, 100, -100, -80, 280, 180, 600, 400));
        assertTrue(vp.getPanX() > 0.0);
        assertTrue(vp.getPanY() > 0.0);
        assertTrue(vp.endPointer());

        // Free 2D pan allows dragging corner (0,0) and (contentW,contentH) to viewport center
        vp.resetView(280, 180, 600, 400);
        vp.beginPointer(100, 100);
        vp.dragPointer(400, 300, 300, 200, 280, 180, 600, 400);
        vp.endPointer();
        assertTrue(vp.getPanX() < -100.0, "Should pan past left edge to center top-left node");
        assertTrue(vp.getPanY() < -80.0, "Should pan past top edge to center top-left node");

        // Fallback pointer delta tracking when caller supplies 0 dragX/dragY
        vp.resetView(280, 180, 600, 400);
        vp.beginPointer(150, 120);
        assertTrue(vp.dragPointer(120, 100, 0.0, 0.0, 280, 180, 600, 400));
        assertTrue(vp.getPanX() > 0.0);
        assertTrue(vp.getPanY() > 0.0);
        assertTrue(vp.endPointer());
    }

    @Test
    void testAll5VillageSenseiTradeTablesNonEmpty() throws Exception {
        for (String village : List.of("konoha", "suna", "kiri", "kumo", "iwa")) {
            Path p = Path.of("src/main/resources/data/shinobi/sensei_trades/" + village + ".json");
            assertTrue(Files.exists(p), "Missing sensei_trades JSON for " + village);
            JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            assertTrue(obj.has("offers") && obj.getAsJsonArray("offers").size() > 0,
                    "Empty offers in sensei_trades/" + village + ".json");
        }
    }
}
