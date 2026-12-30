package com.hamzazengin.shinobi;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hamzazengin.shinobi.bingo.BingoHuntManager;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.CompassDirection;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.DistanceBand;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.StartRejectReason;
import com.hamzazengin.shinobi.bingo.BingoTargetDataManager;
import com.hamzazengin.shinobi.bingo.BingoTargetDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BingoHuntTest {

    private static final Gson GSON = new Gson();
    private static final List<String> ALL_LOCALES = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");

    @AfterEach
    void tearDown() {
        BingoHuntManager.clearAll();
        BingoTargetDataManager.setDefinitionsForTesting(List.of());
    }

    @Test
    void loadsSixValidBingoTargetsDistributedAcrossRanks() throws IOException {
        Path dir = Path.of("src/main/resources/data/shinobi/bingo_targets");
        assertTrue(Files.isDirectory(dir), "bingo_targets directory must exist");

        List<BingoTargetDefinition> loaded = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonElement json = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonElement.class);
                var result = BingoTargetDefinition.CODEC.parse(JsonOps.INSTANCE, json);
                assertTrue(result.result().isPresent(), "Failed to parse " + file.getFileName() + ": " + result.error());
                loaded.add(result.result().get());
            }
        }

        assertEquals(6, loaded.size(), "Expected exactly 6 S-Rank Bingo targets");

        Map<NinjaRank, Integer> byRank = new EnumMap<>(NinjaRank.class);
        for (BingoTargetDefinition def : loaded) {
            assertFalse(def.id().isBlank());
            assertTrue(def.minRank().getLevel() >= NinjaRank.JONIN.getLevel());
            assertEquals(1, def.sealFragmentCount());
            assertTrue(def.reputationReward() >= 50 && def.reputationReward() <= 80);
            assertTrue(def.xpReward() > 0);
            byRank.merge(def.minRank(), 1, Integer::sum);
        }

        assertEquals(2, byRank.getOrDefault(NinjaRank.JONIN, 0));
        assertEquals(2, byRank.getOrDefault(NinjaRank.ANBU, 0));
        assertEquals(2, byRank.getOrDefault(NinjaRank.KAGE, 0));

        BingoTargetDataManager.setDefinitionsForTesting(loaded);
        assertEquals(0, BingoTargetDataManager.getEligibleTargets(NinjaRank.CHUNIN).size());
        assertEquals(2, BingoTargetDataManager.getEligibleTargets(NinjaRank.JONIN).size());
        assertEquals(4, BingoTargetDataManager.getEligibleTargets(NinjaRank.ANBU).size());
        assertEquals(6, BingoTargetDataManager.getEligibleTargets(NinjaRank.KAGE).size());
    }

    @Test
    void recipeModelsAndTexturesExistForCrimsonSealItems() throws IOException {
        Path recipePath = Path.of("src/main/resources/data/shinobi/recipe/crimson_summoning_seal.json");
        assertTrue(Files.exists(recipePath));
        JsonObject recipe = GSON.fromJson(Files.readString(recipePath, StandardCharsets.UTF_8), JsonObject.class);
        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
        assertEquals("shinobi:crimson_summoning_seal", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals("shinobi:crimson_seal_fragment", recipe.getAsJsonObject("key").get("F").getAsString());

        for (String item : List.of("crimson_seal_fragment", "crimson_summoning_seal")) {
            assertTrue(Files.exists(Path.of("src/main/resources/assets/shinobi/items/" + item + ".json")));
            assertTrue(Files.exists(Path.of("src/main/resources/assets/shinobi/models/item/" + item + ".json")));
            assertTrue(Files.exists(Path.of("src/main/resources/assets/shinobi/textures/item/" + item + ".png")));
        }
    }

    @Test
    void compassDirectionCoversAllEightSectors() {
        assertEquals(CompassDirection.N, BingoHuntManager.computeCompassDirection(0, -100));
        assertEquals(CompassDirection.NE, BingoHuntManager.computeCompassDirection(100, -100));
        assertEquals(CompassDirection.E, BingoHuntManager.computeCompassDirection(100, 0));
        assertEquals(CompassDirection.SE, BingoHuntManager.computeCompassDirection(100, 100));
        assertEquals(CompassDirection.S, BingoHuntManager.computeCompassDirection(0, 100));
        assertEquals(CompassDirection.SW, BingoHuntManager.computeCompassDirection(-100, 100));
        assertEquals(CompassDirection.W, BingoHuntManager.computeCompassDirection(-100, 0));
        assertEquals(CompassDirection.NW, BingoHuntManager.computeCompassDirection(-100, -100));
    }

    @Test
    void distanceBandsAndAnchorSafetyRules() {
        assertEquals(DistanceBand.CLOSE, BingoHuntManager.computeDistanceBand(25.0));
        assertEquals(DistanceBand.CLOSE, BingoHuntManager.computeDistanceBand(47.9));
        assertEquals(DistanceBand.MEDIUM, BingoHuntManager.computeDistanceBand(48.0));
        assertEquals(DistanceBand.MEDIUM, BingoHuntManager.computeDistanceBand(149.9));
        assertEquals(DistanceBand.FAR, BingoHuntManager.computeDistanceBand(150.0));
        assertEquals(DistanceBand.FAR, BingoHuntManager.computeDistanceBand(300.0));
        assertEquals(DistanceBand.VERY_FAR, BingoHuntManager.computeDistanceBand(300.1));

        assertFalse(BingoHuntManager.isAnchorDistanceValid(179.9));
        assertTrue(BingoHuntManager.isAnchorDistanceValid(180.0));
        assertTrue(BingoHuntManager.isAnchorDistanceValid(320.0));
        assertFalse(BingoHuntManager.isAnchorDistanceValid(320.1));

        assertFalse(BingoHuntManager.isOutsideVillageSafeZones(95.9));
        assertTrue(BingoHuntManager.isOutsideVillageSafeZones(96.0));
    }

    @Test
    void antiAfkRankEligibilityTimeoutAndOneTimeDefenseIntel() {
        assertFalse(BingoHuntManager.meetsContributionThreshold(19.9F, false));
        assertTrue(BingoHuntManager.meetsContributionThreshold(20.0F, false));
        assertTrue(BingoHuntManager.meetsContributionThreshold(0.0F, true));

        assertEquals(StartRejectReason.RANK_TOO_LOW,
                BingoHuntManager.checkStartEligibility(NinjaRank.CHUNIN, false, 6));
        assertEquals(StartRejectReason.ALREADY_ACTIVE,
                BingoHuntManager.checkStartEligibility(NinjaRank.JONIN, true, 2));
        assertEquals(StartRejectReason.NO_ELIGIBLE_TARGETS,
                BingoHuntManager.checkStartEligibility(NinjaRank.JONIN, false, 0));
        assertEquals(StartRejectReason.NONE,
                BingoHuntManager.checkStartEligibility(NinjaRank.JONIN, false, 2));

        assertFalse(BingoHuntManager.isContractExpired(24000L, 23999L));
        assertTrue(BingoHuntManager.isContractExpired(24000L, 24000L));

        assertTrue(BingoHuntManager.isCompassOnCooldown(100L, 139L));
        assertFalse(BingoHuntManager.isCompassOnCooldown(100L, 140L));

        assertTrue(BingoHuntManager.claimDefenseIntelForSession("konoha:leader-1"));
        assertFalse(BingoHuntManager.claimDefenseIntelForSession("konoha:leader-1"));
        assertTrue(BingoHuntManager.claimDefenseIntelForSession("konoha:leader-2"));

        BingoHuntManager.onServerStopping(null);
        assertTrue(BingoHuntManager.claimDefenseIntelForSession("konoha:leader-1"));
    }

    @Test
    void tooltipKeysExistInAllEightLocales() throws IOException {
        List<String> requiredKeys = List.of(
                "item.shinobi.chakra_relic_core.desc",
                "item.shinobi.chakra_relic_core.hint",
                "item.shinobi.crimson_seal_fragment",
                "item.shinobi.crimson_seal_fragment.desc",
                "item.shinobi.crimson_seal_fragment.hint",
                "item.shinobi.crimson_summoning_seal",
                "item.shinobi.crimson_summoning_seal.desc",
                "item.shinobi.crimson_summoning_seal.hint",
                "item.shinobi.crimson_summoning_seal.use_hint"
        );
        for (String locale : ALL_LOCALES) {
            Path langPath = Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json");
            JsonObject obj = GSON.fromJson(Files.readString(langPath, StandardCharsets.UTF_8), JsonObject.class);
            for (String key : requiredKeys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing translation key '" + key + "' in " + locale + ".json");
            }
        }
    }
}
