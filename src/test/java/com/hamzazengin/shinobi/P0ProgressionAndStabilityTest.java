package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for P0 Phases 4 &amp; 5 progression, loot tables, data synchronization,
 * and chunk-load safety fixes.
 */
public class P0ProgressionAndStabilityTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanupTemporaryLights() {
        TemporaryLightManager.clearAll();
    }

    @Test
    @DisplayName("NinjaData.resetData() resets maxChakra/maxStamina to starting defaults and clears regen cooldowns")
    public void testResetDataRestoresStartingResourceDefaults() {
        NinjaData data = new NinjaData(true);
        data.setBaseMaxChakra(500.0f);
        data.setBaseMaxStamina(400.0f);
        data.setChakraExp(25.0f);
        data.setStaminaExp(25.0f);
        data.useChakra(10.0f, 50);
        data.useStamina(10.0f, 50);

        data.resetData();

        float expectedStartingChakra = ShinobiConfig.startingChakra > 0 ? ShinobiConfig.startingChakra : 100.0f;
        float expectedStartingStamina = ShinobiConfig.startingStamina > 0 ? ShinobiConfig.startingStamina : 100.0f;

        assertEquals(expectedStartingChakra, data.getBaseMaxChakra(), 0.001f);
        assertEquals(expectedStartingStamina, data.getBaseMaxStamina(), 0.001f);
        assertEquals(expectedStartingChakra, data.getMaxChakra(), 0.001f);
        assertEquals(expectedStartingStamina, data.getMaxStamina(), 0.001f);
        assertEquals(expectedStartingChakra, data.getChakra(), 0.001f);
        assertEquals(expectedStartingStamina, data.getStamina(), 0.001f);
        assertEquals(0.0f, data.getChakraExp(), 0.001f);
        assertEquals(0.0f, data.getStaminaExp(), 0.001f);
        assertEquals(0, data.getChakraRegenCooldown());
    }

    @Test
    @DisplayName("ChakraStaminaLogic.addChakraExp and addStaminaExp roll over across multiple +5 steps on large XP rewards")
    public void testMultiLevelXpRolloverAndCap() {
        NinjaData chakraData = new NinjaData(true);
        // From 100.0: steps cost 30, 32.5, 35, 37.5, 40, 42.5, 45, 47.5, 50 (sum = 360.0), leaving 15.0 XP at 145.0 max
        ChakraStaminaLogic.addChakraExp(chakraData, 375.0f);
        assertEquals(145.0f, chakraData.getBaseMaxChakra(), 0.001f);
        assertEquals(15.0f, chakraData.getChakraExp(), 0.001f);

        NinjaData staminaData = new NinjaData(true);
        // From 100.0: steps cost 50, 55.5, 61, 66.5, 72 (sum = 305.0), leaving 70.0 XP at 125.0 max
        ChakraStaminaLogic.addStaminaExp(staminaData, 375.0f);
        assertEquals(125.0f, staminaData.getBaseMaxStamina(), 0.001f);
        assertEquals(70.0f, staminaData.getStaminaExp(), 0.001f);

        // Huge XP reward stops cleanly at configured caps with 0 leftover XP
        ChakraStaminaLogic.addChakraExp(chakraData, 1_000_000.0f);
        ChakraStaminaLogic.addStaminaExp(staminaData, 1_000_000.0f);
        float chakraCap = ShinobiConfig.maxChakra > 0 ? ShinobiConfig.maxChakra : 1000.0f;
        float staminaCap = ShinobiConfig.maxStamina > 0 ? ShinobiConfig.maxStamina : 800.0f;
        assertEquals(chakraCap, chakraData.getBaseMaxChakra(), 0.001f);
        assertEquals(0.0f, chakraData.getChakraExp(), 0.001f);
        assertEquals(staminaCap, staminaData.getBaseMaxStamina(), 0.001f);
        assertEquals(0.0f, staminaData.getStaminaExp(), 0.001f);
    }

    @Test
    @DisplayName("VISIT_STRUCTURE deduplication uses ChunkPos.pack() and tolerates malformed legacy entries")
    public void testVisitStructureDeduplicationHelper() {
        ChunkPos villageA = new ChunkPos(-12, 34);
        ChunkPos villageB = new ChunkPos(5, -9);

        String afterFirst = PlayerEvents.markStructureVisited("", villageA);
        assertNotNull(afterFirst, "First visit to villageA must succeed");
        assertEquals(Long.toString(villageA.pack()), afterFirst);

        // Visiting the exact same ChunkPos again must be rejected (null)
        assertNull(PlayerEvents.markStructureVisited(afterFirst, villageA),
                "Second visit to same ChunkPos must be deduplicated");

        // Visiting a different ChunkPos must succeed
        String afterSecond = PlayerEvents.markStructureVisited(afterFirst, villageB);
        assertNotNull(afterSecond, "Visit to a different ChunkPos must succeed");
        assertNull(PlayerEvents.markStructureVisited(afterSecond, villageA));
        assertNull(PlayerEvents.markStructureVisited(afterSecond, villageB));

        // Legacy malformed ChunkPos.toString() "[x, z]" entries must not crash parsing
        String legacyMalformed = "[-12, 34],corrupt_entry";
        String recovered = PlayerEvents.markStructureVisited(legacyMalformed, villageA);
        assertNotNull(recovered);
        assertNull(PlayerEvents.markStructureVisited(recovered, villageA));
    }

    @Test
    @DisplayName("Missing block loot tables bonsai_tree.json and paper_bomb.json exist and follow MC 26.3 schema")
    public void testBlockLootTablesExistAndAreValid() throws IOException {
        Path blocksLootDir = Paths.get("src/main/resources/data/shinobi/loot_table/blocks");
        for (String blockName : List.of("bonsai_tree", "paper_bomb")) {
            Path file = blocksLootDir.resolve(blockName + ".json");
            assertTrue(Files.isRegularFile(file), "Missing block loot table: " + file);

            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertEquals("minecraft:block", root.get("type").getAsString());

            JsonArray pools = root.getAsJsonArray("pools");
            assertNotNull(pools);
            assertEquals(1, pools.size());

            JsonObject pool = pools.get(0).getAsJsonObject();
            assertEquals(1, pool.get("rolls").getAsInt());
            assertFalse(pool.has("conditions"), "MC 26.3 loot pools use 'condition' instead of legacy 'conditions'");
            assertTrue(pool.has("condition"), blockName + " pool must define survives_explosion condition");
            JsonObject condition = pool.getAsJsonObject("condition");
            assertEquals("minecraft:survives_explosion", condition.get("type").getAsString());

            JsonArray entries = pool.getAsJsonArray("entries");
            assertNotNull(entries);
            assertEquals(1, entries.size());
            JsonObject entry = entries.get(0).getAsJsonObject();
            assertEquals("minecraft:item", entry.get("type").getAsString());
            assertEquals("shinobi:" + blockName, entry.get("name").getAsString());
        }
    }

    @Test
    @DisplayName("JutsuDataManager and MissionDataManager perform atomic unmodifiable snapshot swaps")
    public void testAtomicDataManagerSwaps() {
        Map<Identifier, JutsuDataManager.JutsuStats> originalJutsus = JutsuDataManager.getAll();
        List<MissionDefinition> originalMissions = MissionDataManager.getAll();

        try {
            Identifier customJutsuId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "p0_test_jutsu");
            JutsuDataManager.JutsuStats stats = new JutsuDataManager.JutsuStats(
                    42.0f, 5.0f, 60, 12.0f, "GENIN", Map.of("scale", 1.5f));
            JutsuDataManager.applySynced(Map.of(customJutsuId, stats));

            Map<Identifier, JutsuDataManager.JutsuStats> snapshotAfter = JutsuDataManager.getAll();
            assertEquals(1, snapshotAfter.size());
            assertEquals(stats, JutsuDataManager.get(customJutsuId));
            assertThrows(UnsupportedOperationException.class,
                    () -> snapshotAfter.put(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "mutate"), stats));

            // Swapping again must not mutate the previously captured snapshot
            JutsuDataManager.applySynced(Map.of());
            assertEquals(1, snapshotAfter.size());
            assertTrue(JutsuDataManager.getAll().isEmpty());

            MissionDefinition missionA = new MissionDefinition(
                    "p0_mission_a", "D-Rank", NinjaRank.ACADEMY_STUDENT,
                    NinjaMission.TargetType.KILL_ENEMY, 5, 100, List.of());
            MissionDataManager.applySynced(List.of(missionA));
            List<MissionDefinition> missionSnapshot = MissionDataManager.getAll();
            assertEquals(1, missionSnapshot.size());
            assertEquals(missionA, MissionDataManager.get("p0_mission_a"));
            assertThrows(UnsupportedOperationException.class, () -> missionSnapshot.add(missionA));

            MissionDefinition missionB = new MissionDefinition(
                    "p0_mission_b", "C-Rank", NinjaRank.GENIN,
                    NinjaMission.TargetType.CAST_JUTSU, 3, 150, List.of());
            MissionDataManager.applySynced(List.of(missionB));
            assertEquals(1, missionSnapshot.size(), "Prior mission snapshot must stay consistent across swaps");
            assertEquals("p0_mission_a", missionSnapshot.get(0).id());
            assertEquals(missionB, MissionDataManager.get("p0_mission_b"));
        } finally {
            JutsuDataManager.applySynced(originalJutsus);
            MissionDataManager.applySynced(originalMissions);
        }
    }

    @Test
    @DisplayName("TemporaryLightManager skips block access when LightWorldAdapter.isLoaded returns false")
    public void testTemporaryLightManagerIsLoadedGuard() {
        final class GuardedFakeWorld implements TemporaryLightManager.LightWorldAdapter {
            private final Map<BlockPos, BlockState> blocks = new HashMap<>();
            private boolean loaded = false;
            private long gameTime = 0L;
            private int getBlockStateCalls = 0;
            private int setBlockCalls = 0;

            @Override
            public ResourceKey<Level> dimension() {
                return Level.OVERWORLD;
            }

            @Override
            public long getGameTime() {
                return this.gameTime;
            }

            @Override
            public boolean isInWorldBounds(BlockPos pos) {
                return pos.getY() >= -64 && pos.getY() < 320;
            }

            @Override
            public boolean isLoaded(BlockPos pos) {
                return this.loaded;
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                this.getBlockStateCalls++;
                return this.blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
            }

            @Override
            @Nullable
            public BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            @Override
            public boolean setBlock(BlockPos pos, BlockState state) {
                this.setBlockCalls++;
                this.blocks.put(pos.immutable(), state);
                return true;
            }
        }

        GuardedFakeWorld world = new GuardedFakeWorld();
        BlockPos pos = new BlockPos(100, 64, 100);

        // Unloaded chunk: placement must fail without touching getBlockState or setBlock
        assertFalse(TemporaryLightManager.placeTemporaryLight(world, pos, 200));
        assertEquals(0, world.getBlockStateCalls);
        assertEquals(0, world.setBlockCalls);
        assertEquals(0, TemporaryLightManager.getActiveLightCount());

        // Loaded chunk: placement succeeds, then chunk unloads before expiry
        world.loaded = true;
        assertTrue(TemporaryLightManager.placeTemporaryLight(world, pos, 20));
        assertEquals(1, TemporaryLightManager.getActiveLightCount());
        int callsAfterPlace = world.getBlockStateCalls;
        int setsAfterPlace = world.setBlockCalls;

        world.loaded = false;
        world.gameTime = 25L;
        TemporaryLightManager.tickLevel(world);
        assertEquals(0, TemporaryLightManager.getActiveLightCount(),
                "Expired light entry must still be pruned when chunk is unloaded");
        assertEquals(callsAfterPlace, world.getBlockStateCalls,
                "tickLevel must not call getBlockState on an unloaded chunk");
        assertEquals(setsAfterPlace, world.setBlockCalls,
                "tickLevel must not call setBlock on an unloaded chunk");
    }
}
