package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.client.gui.ShinobiGuideScreen;
import com.hamzazengin.shinobi.client.gui.ShinobiGuideScreen.LinkHitbox;
import com.hamzazengin.shinobi.client.gui.ShinobiTargetHudOverlay;
import com.hamzazengin.shinobi.client.guide.GuideChapter;
import com.hamzazengin.shinobi.client.guide.GuideRepository;
import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Shinobi v1.1.1 Phase 3 (clickable guide links, resource reload cache clear,
 * reflection-free target HUD boss bar tracking, and EMI compat cleanup).
 */
class V111Phase3ClientGuideCompatTest {

    @AfterEach
    void cleanup() {
        ShinobiTargetHudOverlay.clear();
        GuideRepository.clearCache();
    }

    @Test
    void guideRepositoryResolvesLinksAndClearsCache() throws IOException {
        List<GuideChapter> chapters = List.of(
                new GuideChapter("getting_started", "Getting Started", "01-getting-started.md", List.of(), ""),
                new GuideChapter("jutsus", "Jutsus", "02-jutsus.md", List.of(), ""),
                new GuideChapter("bosses", "Bosses", "03-bosses.md", List.of(), "")
        );

        assertEquals(0, GuideRepository.resolveChapterIndexByLink(chapters, "01-getting-started.md"));
        assertEquals(1, GuideRepository.resolveChapterIndexByLink(chapters, "../02-jutsus.md#fire-style"));
        assertEquals(2, GuideRepository.resolveChapterIndexByLink(chapters, "bosses"));
        assertEquals(-1, GuideRepository.resolveChapterIndexByLink(chapters, "https://example.com"));
        assertEquals(-1, GuideRepository.resolveChapterIndexByLink(chapters, "missing.md"));
        assertEquals(-1, GuideRepository.resolveChapterIndexByLink(chapters, ""));
        assertEquals(-1, GuideRepository.resolveChapterIndexByLink(chapters, null));

        String rendererSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/client/renderer/ShinobiRenderer.java"));
        assertTrue(rendererSrc.contains("GuideRepository.clearCache()"),
                "ShinobiRenderer#onResourceManagerReload must clear GuideRepository cache");
    }

    @Test
    void guideLinkHitTestingRespectsViewportBounds() {
        List<LinkHitbox> hitboxes = List.of(
                new LinkHitbox(20, 40, 90, 50, "02-jutsus.md"),
                new LinkHitbox(20, 120, 90, 130, "03-bosses.md")
        );

        // Inside viewport and inside hitbox
        LinkHitbox hit = ShinobiGuideScreen.findLinkAt(hitboxes, 50, 45, 10, 30, 200, 100);
        assertNotNull(hit);
        assertEquals("02-jutsus.md", hit.target());

        // Inside hitbox coordinates, but clipped outside scissored viewport
        assertNull(ShinobiGuideScreen.findLinkAt(hitboxes, 50, 125, 10, 30, 200, 100));

        // Inside viewport, outside hitbox
        assertNull(ShinobiGuideScreen.findLinkAt(hitboxes, 150, 45, 10, 30, 200, 100));
    }

    @Test
    void targetHudOverlayUsesZeroReflectionAndTracksBossBarOffsets() throws IOException {
        String src = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/client/gui/ShinobiTargetHudOverlay.java"));
        assertFalse(src.contains("java.lang.reflect"), "ShinobiTargetHudOverlay must not import java.lang.reflect");
        assertFalse(src.contains("getDeclaredField"), "ShinobiTargetHudOverlay must not call getDeclaredField");
        assertFalse(src.contains("setAccessible"), "ShinobiTargetHudOverlay must not call setAccessible");
        assertFalse(src.contains("getMethod("), "ShinobiTargetHudOverlay must not call getMethod");
        assertTrue(src.contains("CustomizeGuiOverlayEvent.BossEventProgress"),
                "ShinobiTargetHudOverlay must track boss bars via CustomizeGuiOverlayEvent.BossEventProgress");

        assertEquals(0, ShinobiTargetHudOverlay.getTrackedBossBarCount());
        ShinobiTargetHudOverlay.beginGuiFrame();
        ShinobiTargetHudOverlay.recordBossBarRendered();
        ShinobiTargetHudOverlay.recordBossBarRendered();
        assertEquals(2, ShinobiTargetHudOverlay.getTrackedBossBarCount());
        ShinobiTargetHudOverlay.beginGuiFrame();
        assertEquals(2, ShinobiTargetHudOverlay.getTrackedBossBarCount(),
                "Previous completed frame count remains visible while new frame renders");
        ShinobiTargetHudOverlay.beginGuiFrame();
        assertEquals(0, ShinobiTargetHudOverlay.getTrackedBossBarCount(),
                "Count resets once a frame completes with 0 boss bars");

        int y0 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_CENTER, 0);
        int y1 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_CENTER, 1);
        int y2 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_CENTER, 2);
        int y3 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_CENTER, 3);
        assertTrue(y1 > y0 && y2 > y1 && y3 >= y2,
                "TOP_CENTER HUD Y-offset must increase when boss bars are active");

        int left0 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_LEFT, 0);
        int left2 = ShinobiTargetHudOverlay.computeBossBarYOffset(ShinobiConfig.MobHudPosition.TOP_LEFT, 2);
        assertEquals(left0, left2, "TOP_LEFT HUD Y-offset does not collide with centered boss bars");
    }

    @Test
    void shinobiCompatRemovesDeadEmiCheckWhileKeepingActiveChecks() throws IOException {
        String compatSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/compat/ShinobiCompat.java"));
        assertFalse(compatSrc.contains("isEmiLoaded"), "Dead isEmiLoaded() must be removed");
        assertFalse(compatSrc.contains("EMI"), "Dead EMI constant must be removed");
        assertFalse(ShinobiCompat.isJeiLoaded());
        assertFalse(ShinobiCompat.isCuriosLoaded());
        assertFalse(ShinobiCompat.isAccessoriesLoaded());
        assertFalse(ShinobiCompat.isBetterCombatLoaded());
        assertFalse(ShinobiCompat.isJadeLoaded());
        assertFalse(ShinobiCompat.isWthitLoaded());
    }
}
