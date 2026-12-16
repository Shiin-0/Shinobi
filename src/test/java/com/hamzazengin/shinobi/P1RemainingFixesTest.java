package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.FireballJutsuRenderer;
import com.hamzazengin.shinobi.util.PersistentLightData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P1RemainingFixesTest {

    @Test
    @DisplayName("PersistentLightData tracks, bounds, untracks, and drains water/air lights cleanly")
    void persistentLightDataLifecycle() {
        PersistentLightData data = new PersistentLightData();
        BlockPos airPos = new BlockPos(12, 64, -8);
        BlockPos waterPos = new BlockPos(-4, 62, 19);

        data.track(airPos, false);
        data.track(waterPos, true);
        assertEquals(2, data.size());
        assertTrue(data.isTracked(airPos));
        assertTrue(data.isTracked(waterPos));

        data.untrack(airPos);
        assertFalse(data.isTracked(airPos));
        assertEquals(1, data.size());

        Map<BlockPos, BlockState> drained = data.drainTrackedEntries();
        assertTrue(data.isEmpty());
        assertEquals(1, drained.size());
        assertEquals(Blocks.WATER.defaultBlockState(), drained.get(waterPos));
    }

    @Test
    @DisplayName("PersistentLightData enforces MAX_TRACKED_LIGHTS cap")
    void persistentLightDataEnforcesCap() {
        PersistentLightData data = new PersistentLightData();
        for (int i = 0; i < PersistentLightData.MAX_TRACKED_LIGHTS + 50; i++) {
            data.track(new BlockPos(i, 64, 0), false);
        }
        assertEquals(PersistentLightData.MAX_TRACKED_LIGHTS, data.size());
    }

    @Test
    @DisplayName("Fireball dual-LOD OBJ meshes meet polygon budgets and renderer references FIREBALL_LOD_OBJ")
    void fireballDualLodMeshesAndRenderer() throws IOException {
        Path corePath = Path.of("src/main/resources/assets/shinobi/models/entity/jutsu/fireball_core.obj");
        Path lodPath = Path.of("src/main/resources/assets/shinobi/models/entity/jutsu/fireball_lod.obj");

        JutsuObjMesh coreMesh = JutsuObjMesh.parse(Files.readAllLines(corePath, StandardCharsets.UTF_8));
        JutsuObjMesh lodMesh = JutsuObjMesh.parse(Files.readAllLines(lodPath, StandardCharsets.UTF_8));

        assertNotNull(coreMesh);
        assertNotNull(lodMesh);
        assertTrue(coreMesh.getTriangleCount() <= 512, "fireball_core.obj must stay <= 512 triangles");
        assertTrue(lodMesh.getTriangleCount() <= 220, "fireball_lod.obj must stay <= 220 triangles");
        assertTrue(lodMesh.getTriangleCount() < coreMesh.getTriangleCount(),
                "fireball_lod.obj must be lighter than fireball_core.obj");
        assertEquals("fireball_lod.obj", FireballJutsuRenderer.FIREBALL_LOD_OBJ.getPath().substring(
                FireballJutsuRenderer.FIREBALL_LOD_OBJ.getPath().lastIndexOf('/') + 1));
    }

    @Test
    @DisplayName("Worldgen inner loops use RockyEdgeColumn cache and nearbyBoxes pre-filtering")
    void worldgenInnerLoopOptimizationsPresent() throws IOException {
        String foundationSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/worldgen/StructureFoundationBuilder.java"),
                StandardCharsets.UTF_8);
        assertTrue(foundationSrc.contains("RockyEdgeColumn") && foundationSrc.contains("edgeColumnCache"),
                "StructureFoundationBuilder must cache rocky edge column scans");
        assertTrue(foundationSrc.contains("collectNearbyOtherBoxes") && foundationSrc.contains("isInsideAnyBox"),
                "StructureFoundationBuilder must pre-filter neighbor piece boxes");

        String entranceSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/worldgen/StructureEntranceClearer.java"),
                StandardCharsets.UTF_8);
        assertTrue(entranceSrc.contains("collectNearbyOtherBoxes") && entranceSrc.contains("isInsideAnyBox"),
                "StructureEntranceClearer must pre-filter neighbor piece boxes");

        String anchoredSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/worldgen/AnchoredJigsawStructure.java"),
                StandardCharsets.UTF_8);
        assertTrue(anchoredSrc.contains("collectNearbyOtherBoxes") && anchoredSrc.contains("isInsideAnyBox"),
                "AnchoredJigsawStructure must expose and use collectNearbyOtherBoxes / isInsideAnyBox");
    }
}
