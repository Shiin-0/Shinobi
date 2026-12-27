package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import com.hamzazengin.shinobi.worldgen.AnchoredJigsawStructure;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Unit tests for Phase 4 P1 worldgen placement tuning, canopy/vine overhang clearing,
 * and waterlogged dynamic light restoration in {@link JutsuLightManager}.
 */
public class P1WorldgenAndLightTest {

    private static final Path STRUCTURE_DIR = Path.of("src/main/resources/data/shinobi/worldgen/structure");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("kumo_village, kiri_village, and myobokuzan_shrine JSON thresholds reflect P1 Phase 4 tuning")
    void testUpdatedStructureJsonPlacementThresholds() throws IOException {
        JsonObject kumo = JsonParser.parseString(
                Files.readString(STRUCTURE_DIR.resolve("kumo_village.json"))).getAsJsonObject();
        Assertions.assertEquals(36, kumo.get("max_height_variance").getAsInt());
        Assertions.assertEquals(32, kumo.get("sample_radius").getAsInt());
        Assertions.assertEquals(44, kumo.get("max_foundation_depth").getAsInt());
        Assertions.assertFalse(kumo.get("allow_shallow_water").getAsBoolean());
        Assertions.assertEquals("beard_box", kumo.get("terrain_adaptation").getAsString());

        JsonObject kiri = JsonParser.parseString(
                Files.readString(STRUCTURE_DIR.resolve("kiri_village.json"))).getAsJsonObject();
        Assertions.assertEquals(22, kiri.get("max_height_variance").getAsInt());
        Assertions.assertEquals(32, kiri.get("sample_radius").getAsInt());
        Assertions.assertEquals(36, kiri.get("max_foundation_depth").getAsInt());
        Assertions.assertTrue(kiri.get("allow_shallow_water").getAsBoolean());
        Assertions.assertEquals("none", kiri.get("terrain_adaptation").getAsString());

        JsonObject myobokuzan = JsonParser.parseString(
                Files.readString(STRUCTURE_DIR.resolve("myobokuzan_shrine.json"))).getAsJsonObject();
        Assertions.assertEquals(22, myobokuzan.get("max_height_variance").getAsInt());
        Assertions.assertEquals(70, myobokuzan.get("min_surface_y").getAsInt());
        Assertions.assertEquals(24, myobokuzan.get("sample_radius").getAsInt());
        Assertions.assertEquals(32, myobokuzan.get("max_foundation_depth").getAsInt());
        Assertions.assertFalse(myobokuzan.get("allow_shallow_water").getAsBoolean());
        Assertions.assertEquals("beard_thin", myobokuzan.get("terrain_adaptation").getAsString());
    }

    @Test
    @DisplayName("AnchoredJigsawStructure.isNaturalOverhangBlock clears canopy logs/leaves/vines while keeping planks, bricks, and shinobi blocks")
    void testNaturalOverhangClassificationIncludesCanopyAndExcludesStructureBlocks() {
        // Logs & wood
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_LOG.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.JUNGLE_LOG.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.JUNGLE_WOOD.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DARK_OAK_LOG.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.CHERRY_LOG.defaultBlockState()));

        // Leaves
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_LEAVES.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.JUNGLE_LEAVES.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.AZALEA_LEAVES.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.MANGROVE_LEAVES.defaultBlockState()));

        // Vines & jungle/forest ground cover
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.VINE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.COCOA.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.MOSS_CARPET.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.BAMBOO.defaultBlockState()));

        // Structure planks, bricks, fences, and lights must remain untouched
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.JUNGLE_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DARK_OAK_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.BAMBOO_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STONE_BRICKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.MOSSY_STONE_BRICKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_FENCE.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.LANTERN.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.AIR.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.WATER.defaultBlockState()));

        // Shinobi namespace blocks must never be classified as natural overhang blocks
        List<DeferredBlock<?>> modBlocks = List.of(
                ShinobiBlocks.TATAMI,
                ShinobiBlocks.TATAMI_SLAB,
                ShinobiBlocks.SHOJI_PANEL,
                ShinobiBlocks.STONE_LANTERN,
                ShinobiBlocks.BONSAI_TREE,
                ShinobiBlocks.TRAINING_DUMMY,
                ShinobiBlocks.WEAPON_RACK,
                ShinobiBlocks.MISSION_BOARD,
                ShinobiBlocks.CHAKRA_METAL_BLOCK
        );
        for (DeferredBlock<?> modBlock : modBlocks) {
            Assertions.assertEquals(ShinobiMod.MOD_ID, modBlock.getId().getNamespace());
            BuiltInRegistries.BLOCK.getOptional(modBlock.getId()).ifPresent(block ->
                    Assertions.assertFalse(
                            AnchoredJigsawStructure.isNaturalOverhangBlock(block.defaultBlockState()),
                            "Shinobi block " + modBlock.getId() + " must not be classified as natural overhang"));
        }
        BuiltInRegistries.BLOCK.entrySet().stream()
                .filter(entry -> ShinobiMod.MOD_ID.equals(entry.getKey().identifier().getNamespace()))
                .forEach(entry -> Assertions.assertFalse(
                        AnchoredJigsawStructure.isNaturalOverhangBlock(entry.getValue().defaultBlockState()),
                        "Shinobi block " + entry.getKey().identifier() + " must not be classified as natural overhang"));
    }

    @Test
    @DisplayName("JutsuLightManager.resolveRestoredStateAfterLight restores WATER for waterlogged lights and AIR otherwise")
    void testJutsuLightWaterloggedRestorationHelper() {
        BlockState waterloggedJutsuLight = Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, JutsuLightManager.LIGHT_FIRE_LIGHTNING)
                .setValue(LightBlock.WATERLOGGED, true);
        Assertions.assertEquals(Blocks.WATER.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(waterloggedJutsuLight));

        BlockState waterloggedTempLight = TemporaryLightManager.createLightState(Blocks.WATER.defaultBlockState(), 15);
        Assertions.assertEquals(Blocks.WATER.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(waterloggedTempLight),
                "Clearing an overlapping TemporaryLightManager waterlogged light must preserve the water source");

        BlockState dryJutsuLight = Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, JutsuLightManager.LIGHT_CHAKRA)
                .setValue(LightBlock.WATERLOGGED, false);
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(dryJutsuLight));

        BlockState dryTempLight = TemporaryLightManager.createLightState(Blocks.AIR.defaultBlockState(), 15);
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(dryTempLight));

        Assertions.assertEquals(Blocks.AIR.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(Blocks.LIGHT.defaultBlockState()));
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(Blocks.AIR.defaultBlockState()));
        Assertions.assertEquals(Blocks.AIR.defaultBlockState(),
                JutsuLightManager.resolveRestoredStateAfterLight(null));
    }
}
