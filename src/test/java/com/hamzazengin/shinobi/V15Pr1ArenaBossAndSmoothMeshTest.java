package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for Shinobi v1.5 PR 1:
 * - Valley river jigsaw final_state = minecraft:water (no air gaps on lake surface)
 * - Boss & PathEcho deterministic stuck recovery rules
 * - SmoothMeshHelper unit normals & near-camera fade
 * - Single-piece neoforge:obj chakra_receiver_rod model assets
 * - Lowered/slimmed AkatsukiLeaderModel collar & removed blocky orbs
 */
class V15Pr1ArenaBossAndSmoothMeshTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/shinobi");
    private static final Path STRUCTURES = Path.of("src/main/resources/data/shinobi/structure");
    private static final Path JAVA_SRC = Path.of("src/main/java/com/hamzazengin/shinobi");

    private static void assertRiverJigsawsUseWaterFinalState(String nbtName) throws IOException {
        Path path = STRUCTURES.resolve(nbtName);
        assertTrue(Files.exists(path), "Missing structure NBT: " + path);
        CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
        ListTag blocks = root.getListOrEmpty("blocks");
        int waterRiverJigsaws = 0;
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag b = blocks.getCompoundOrEmpty(i);
            CompoundTag nbt = b.getCompoundOrEmpty("nbt");
            if (!"minecraft:jigsaw".equals(nbt.getStringOr("id", ""))) {
                continue;
            }
            String pool = nbt.getStringOr("pool", "");
            String name = nbt.getStringOr("name", "");
            // Ignore upper canyon/addon jigsaws
            if ("shinobi:valley_of_the_end_addons".equals(pool)) {
                continue;
            }
            if ("shinobi:out".equals(name) || "shinobi:entry".equals(name)) {
                String finalState = nbt.getStringOr("final_state", "");
                assertEquals("minecraft:water", finalState,
                        nbtName + " river jigsaw (pool=" + pool + ", name=" + name + ") must use final_state=minecraft:water");
                waterRiverJigsaws++;
            }
        }
        assertTrue(waterRiverJigsaws > 0, "Expected at least one river jigsaw in " + nbtName);
    }

    @Test
    void valleyRiverJigsawsSetFinalStateToWater() throws IOException {
        assertRiverJigsawsUseWaterFinalState("valley_waterfall.nbt");
        assertRiverJigsawsUseWaterFinalState("valley_lower_river.nbt");
        assertRiverJigsawsUseWaterFinalState("valley_hashirama_statue.nbt");
        assertRiverJigsawsUseWaterFinalState("valley_madara_statue.nbt");
    }

    @Test
    void stuckRecoveryRulesAreDeterministic() {
        assertFalse(AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(20, 0.01D, 0, false));
        assertFalse(AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(10, 0.01D, 0, true));
        assertFalse(AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(20, 1.0D, 0, true));
        assertFalse(AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(20, 0.01D, 15, true));
        assertTrue(AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(
                AkatsukiLeaderBossRules.STUCK_CHECK_TICKS, 0.05D, 0, true));
    }

    @Test
    void smoothMeshHelperNormalsAndNearCameraFadeAreValid() {
        assertEquals(0.0F, SmoothMeshHelper.computeNearCameraAlpha(0.5D), 1.0E-5F);
        assertEquals(0.0F, SmoothMeshHelper.computeNearCameraAlpha(0.65D), 1.0E-5F);
        assertEquals(1.0F, SmoothMeshHelper.computeNearCameraAlpha(1.25D), 1.0E-5F);
        assertEquals(1.0F, SmoothMeshHelper.computeNearCameraAlpha(3.0D), 1.0E-5F);
        float mid = SmoothMeshHelper.computeNearCameraAlpha(0.95D);
        assertTrue(mid > 0.45F && mid < 0.55F, "Expected smooth midpoint near-camera alpha, got " + mid);

        float[] n = SmoothMeshHelper.sphereUnitNormal(2.0F, -1.0F, 3.0F);
        double len = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        assertEquals(1.0D, len, 1.0E-4D);
    }

    @Test
    void chakraReceiverRodUsesSinglePieceObjModel() throws IOException {
        JsonObject model3d = JsonParser.parseString(
                Files.readString(ASSETS.resolve("models/item/weapons/chakra_receiver_rod_3d.json"))).getAsJsonObject();
        assertEquals("neoforge:obj", model3d.get("loader").getAsString());
        assertEquals("shinobi:models/item/weapons/chakra_receiver_rod.obj", model3d.get("model").getAsString());

        assertTrue(Files.exists(ASSETS.resolve("models/item/weapons/chakra_receiver_rod.obj")));
        assertTrue(Files.exists(ASSETS.resolve("models/item/weapons/chakra_receiver_rod.mtl")));
        assertTrue(Files.exists(ASSETS.resolve("textures/item/weapons/chakra_receiver_rod_3d.png")));

        JsonObject itemDef = JsonParser.parseString(
                Files.readString(ASSETS.resolve("items/chakra_receiver_rod.json"))).getAsJsonObject();
        assertEquals("minecraft:select", itemDef.getAsJsonObject("model").get("type").getAsString());
        assertTrue(itemDef.toString().contains("chakra_receiver_rod_3d"));
    }

    @Test
    void akatsukiLeaderModelCollarIsLoweredAndBlockyOrbsRemoved() throws IOException {
        String modelSrc = Files.readString(JAVA_SRC.resolve("client/model/AkatsukiLeaderModel.java"));
        assertFalse(modelSrc.contains("orbiting_gravity_orbs"),
                "Blocky cube orbiting_gravity_orbs must be removed from AkatsukiLeaderModel");
        assertTrue(modelSrc.contains(".addBox(-4.6F, -1.5F, -3.4F, 9.2F, 3.0F, 6.8F"),
                "cloak_collar must be lowered/slimmed so it does not cover the face/nose/piercings");

        String rendererSrc = Files.readString(JAVA_SRC.resolve("client/renderer/entity/AkatsukiLeaderRenderer.java"));
        assertTrue(rendererSrc.contains("SmoothMeshHelper.renderSphere"),
                "AkatsukiLeaderRenderer must draw smooth orbiting spheres via SmoothMeshHelper");
        assertTrue(rendererSrc.contains("SmoothMeshHelper.computeNearCameraAlpha"),
                "AkatsukiLeaderRenderer must apply near-camera fade");
    }
}
