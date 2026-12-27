package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for Phase 3 (P2 FPS/TPS Optimization & Modpack Compatibility).
 */
public class P2PerformanceAndCompatibilityTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ToggleAbilityData.getAbilitiesSnapshot returns empty list without allocating when empty")
    void testToggleAbilitySnapshotEmptySingleton() {
        ToggleAbilityData toggle = new ToggleAbilityData();
        List<net.minecraft.resources.Identifier> first = toggle.getAbilitiesSnapshot();
        List<net.minecraft.resources.Identifier> second = toggle.getAbilitiesSnapshot();
        assertTrue(first.isEmpty());
        assertSame(first, second);
    }

    @Test
    @DisplayName("MissionDataManager.getAll returns cached sorted list across repeated calls")
    void testMissionDataManagerCachedSortedList() {
        MissionDataManager.applySynced(List.of());
        List<MissionDefinition> first = MissionDataManager.getAll();
        List<MissionDefinition> second = MissionDataManager.getAll();
        assertFalse(first.isEmpty());
        assertSame(first, second);
    }

    @Test
    @DisplayName("NinjaRenderStateData.EMPTY singleton is exposed for zero-allocation idle state")
    void testNinjaRenderStateDataEmptySingleton() {
        assertNotNull(ShinobiRenderEvents.NinjaRenderStateData.EMPTY);
        assertSame(ShinobiRenderEvents.NinjaRenderStateData.EMPTY,
                ShinobiRenderEvents.NinjaRenderStateData.fromPlayer(null));
    }

    @Test
    @DisplayName("All structure JSONs using has_structure biome tags point to existing biome tag files")
    void testStructureBiomeTagsConsistency() throws IOException {
        Path dataDir = Paths.get("src/main/resources/data/shinobi");
        String[] structures = {
                "chunin_arena", "iwa_village", "kiri_village",
                "kumo_village", "myobokuzan_shrine", "suna_village"
        };
        for (String name : structures) {
            Path structFile = dataDir.resolve("worldgen/structure/" + name + ".json");
            JsonObject obj = JsonParser.parseString(Files.readString(structFile)).getAsJsonObject();
            assertTrue(obj.get("biomes").isJsonPrimitive(),
                    name + ".json biomes must be a #shinobi:has_structure/... tag string");
            assertEquals("#shinobi:has_structure/" + name, obj.get("biomes").getAsString());

            Path tagFile = dataDir.resolve("tags/worldgen/biome/has_structure/" + name + ".json");
            assertTrue(Files.isRegularFile(tagFile), "Missing biome tag file: " + tagFile);
        }
    }

    @Test
    @DisplayName("LiquidBlockWalkMixin uses shared FluidTags.WATER helper and ElementalInteractionHandler uses DamageTypeTags.IS_LIGHTNING")
    void testModdedFluidAndDamageTagCompatibility() throws IOException {
        String liquidMixin = Files.readString(Paths.get(
                "src/main/java/com/hamzazengin/shinobi/mixin/common/LiquidBlockWalkMixin.java"));
        assertTrue(liquidMixin.contains("WaterWalkAbility.isWalkableWaterFluid("));

        String waterWalk = Files.readString(Paths.get(
                "src/main/java/com/hamzazengin/shinobi/abilities/utility/WaterWalkAbility.java"));
        assertTrue(waterWalk.contains("FluidTags.WATER"));

        String elementalHandler = Files.readString(Paths.get(
                "src/main/java/com/hamzazengin/shinobi/events/ElementalInteractionHandler.java"));
        assertTrue(elementalHandler.contains("DamageTypeTags.IS_LIGHTNING"));
    }
}
