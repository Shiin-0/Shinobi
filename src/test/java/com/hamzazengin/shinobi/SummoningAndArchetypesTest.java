package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.model.entity.NinkenSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SlugSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SnakeSummonModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSummonModel;
import com.hamzazengin.shinobi.client.renderer.entity.AkatsukiMobRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ShinobiSummonRenderer;
import com.hamzazengin.shinobi.entity.ShinobiSummonEntity;
import com.hamzazengin.shinobi.entity.SummoningContract;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SummoningAndArchetypesTest {

    private static final Path MISSIONS_DIR = Path.of("src/main/resources/data/shinobi/missions");
    private static final Path STRUCTURE_SET_DIR = Path.of("src/main/resources/data/shinobi/worldgen/structure_set");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void allFourSummoningContractsHaveValidIdsAndMultipliers() {
        SummoningContract[] contracts = SummoningContract.values();
        assertEquals(4, contracts.length, "Expected 4 summoning contracts");

        for (SummoningContract c : contracts) {
            assertNotNull(c.getId());
            assertFalse(c.getId().isBlank());
            assertEquals(c, SummoningContract.fromId(c.getId()));
            assertTrue(c.getHealthMultiplier() > 0.0D);
            assertTrue(c.getSpeedMultiplier() > 0.0D);
            assertTrue(c.getAttackDamageMultiplier() > 0.0D);
        }
        assertEquals(SummoningContract.NINKEN, SummoningContract.fromId("unknown_contract"));
        assertEquals(SummoningContract.NINKEN, SummoningContract.fromId(null));
    }

    @Test
    void shinobiSummonEntityHasContractDimensionsAndClampedMasteryScaling() {
        EntityDimensions ninkenBase = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.NINKEN, 1.0F);
        EntityDimensions toadBase = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.TOAD, 1.0F);
        EntityDimensions snakeBase = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.SNAKE, 1.0F);
        EntityDimensions slugBase = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.SLUG, 1.0F);

        assertEquals(0.85F, ninkenBase.width(), 1.0E-5F);
        assertEquals(0.90F, ninkenBase.height(), 1.0E-5F);
        assertEquals(1.80F, toadBase.width(), 1.0E-5F);
        assertEquals(1.70F, toadBase.height(), 1.0E-5F);
        assertEquals(1.50F, snakeBase.width(), 1.0E-5F);
        assertEquals(1.35F, snakeBase.height(), 1.0E-5F);
        assertEquals(1.60F, slugBase.width(), 1.0E-5F);
        assertEquals(1.15F, slugBase.height(), 1.0E-5F);

        // Mastery scale clamps cleanly to [1.0F, 1.25F]
        EntityDimensions toadMax = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.TOAD, 1.25F);
        assertEquals(1.80F * 1.25F, toadMax.width(), 1.0E-5F);
        assertEquals(1.70F * 1.25F, toadMax.height(), 1.0E-5F);

        EntityDimensions clampedLow = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.NINKEN, 0.50F);
        assertEquals(0.85F, clampedLow.width(), 1.0E-5F);
        EntityDimensions clampedHigh = ShinobiSummonEntity.getDimensionsForContract(SummoningContract.NINKEN, 2.00F);
        assertEquals(0.85F * 1.25F, clampedHigh.width(), 1.0E-5F);
    }

    @Test
    void allFourSummonModelsBakeInstantiateAndAnimateCleanly() {
        NinkenSummonModel ninken = new NinkenSummonModel(NinkenSummonModel.createBodyLayer().bakeRoot());
        ToadSummonModel toad = new ToadSummonModel(ToadSummonModel.createBodyLayer().bakeRoot());
        SnakeSummonModel snake = new SnakeSummonModel(SnakeSummonModel.createBodyLayer().bakeRoot());
        SlugSummonModel slug = new SlugSummonModel(SlugSummonModel.createBodyLayer().bakeRoot());

        ShinobiSummonRenderer.SummonRenderState state = new ShinobiSummonRenderer.SummonRenderState();
        state.ageInTicks = 25.0F;
        state.walkAnimationPos = 4.0F;
        state.walkAnimationSpeed = 0.75F;
        state.yRot = 15.0F;
        state.xRot = -10.0F;
        state.actionAnim = 0.5F;
        state.attackAnim = 0.35F;

        assertDoesNotThrow(() -> ninken.setupAnim(state));
        assertDoesNotThrow(() -> toad.setupAnim(state));
        assertDoesNotThrow(() -> snake.setupAnim(state));
        assertDoesNotThrow(() -> slug.setupAnim(state));
    }

    @Test
    void allThreeAkatsukiArchetypesExistAndResolveDistinctTextures() {
        AkatsukiNinjaEntity.AkatsukiArchetype[] archetypes = AkatsukiNinjaEntity.AkatsukiArchetype.values();
        assertEquals(3, archetypes.length, "Expected 3 Akatsuki archetypes");
        assertNotNull(AkatsukiNinjaEntity.AkatsukiArchetype.FLAME_ILLUSION);
        assertNotNull(AkatsukiNinjaEntity.AkatsukiArchetype.TIDE_SHARK);
        assertNotNull(AkatsukiNinjaEntity.AkatsukiArchetype.CLAY_TEMPEST);

        Identifier flameTex = AkatsukiMobRenderer.resolveTexture(AkatsukiNinjaEntity.AkatsukiArchetype.FLAME_ILLUSION);
        Identifier tideTex = AkatsukiMobRenderer.resolveTexture(AkatsukiNinjaEntity.AkatsukiArchetype.TIDE_SHARK);
        Identifier clayTex = AkatsukiMobRenderer.resolveTexture(AkatsukiNinjaEntity.AkatsukiArchetype.CLAY_TEMPEST);

        assertTrue(flameTex.getPath().endsWith("akatsuki_flame.png"));
        assertTrue(tideTex.getPath().endsWith("akatsuki_tide.png"));
        assertTrue(clayTex.getPath().endsWith("akatsuki_clay.png"));

        Set<Identifier> distinct = new HashSet<>(List.of(flameTex, tideTex, clayTex));
        assertEquals(3, distinct.size(), "All 3 Akatsuki archetypes must resolve to distinct textures");
        assertTrue(AkatsukiMobRenderer.resolveTexture(null).getPath().endsWith("akatsuki_ninja.png"));
    }

    @Test
    void all15MissionJsonsExistAndAreValid() throws IOException {
        assertTrue(Files.isDirectory(MISSIONS_DIR), "Missions data directory must exist");
        List<Path> missionFiles;
        try (Stream<Path> stream = Files.list(MISSIONS_DIR)) {
            missionFiles = stream.filter(p -> p.toString().endsWith(".json")).toList();
        }
        assertEquals(16, missionFiles.size(), "Expected 16 mission JSON definitions");

        for (Path file : missionFiles) {
            JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertTrue(obj.has("rank_label"), "Mission JSON missing rank_label: " + file.getFileName());
            assertTrue(obj.has("required_rank"), "Mission JSON missing required_rank: " + file.getFileName());
            assertTrue(obj.has("target_type"), "Mission JSON missing target_type: " + file.getFileName());
            assertTrue(obj.has("target_count"), "Mission JSON missing target_count: " + file.getFileName());
        }
    }

    @Test
    void villageAndLandmarkStructureSetsExistAndAreValid() throws IOException {
        assertFalse(Files.exists(STRUCTURE_SET_DIR.resolve("shinobi_structures.json")),
                "shinobi_structures.json must be replaced by shinobi_villages.json and shinobi_landmarks.json");

        Path villages = STRUCTURE_SET_DIR.resolve("shinobi_villages.json");
        Path landmarks = STRUCTURE_SET_DIR.resolve("shinobi_landmarks.json");
        assertTrue(Files.exists(villages), "shinobi_villages.json must exist");
        assertTrue(Files.exists(landmarks), "shinobi_landmarks.json must exist");

        JsonObject villagesJson = JsonParser.parseString(Files.readString(villages)).getAsJsonObject();
        assertTrue(villagesJson.has("structures") && villagesJson.getAsJsonArray("structures").size() == 5,
                "shinobi_villages.json must contain all 5 village structures");
        JsonObject villagePlacement = villagesJson.getAsJsonObject("placement");
        assertTrue(villagePlacement != null && villagePlacement.get("spacing").getAsInt() >= 36);
        assertTrue(villagePlacement.get("separation").getAsInt() >= 18);
        assertTrue(villagePlacement.has("exclusion_zone"));

        JsonObject landmarksJson = JsonParser.parseString(Files.readString(landmarks)).getAsJsonObject();
        assertTrue(landmarksJson.has("structures") && landmarksJson.getAsJsonArray("structures").size() == 4,
                "shinobi_landmarks.json must contain the 4 non-Valley landmark structures");
        JsonObject landmarkPlacement = landmarksJson.getAsJsonObject("placement");
        assertTrue(landmarkPlacement != null && landmarkPlacement.get("spacing").getAsInt() >= 36);
        assertTrue(landmarkPlacement.get("separation").getAsInt() >= 18);
        assertTrue(landmarkPlacement.has("exclusion_zone"));
    }
}
