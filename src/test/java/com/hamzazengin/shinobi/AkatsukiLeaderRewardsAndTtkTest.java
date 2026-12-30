package com.hamzazengin.shinobi;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossRules;
import com.hamzazengin.shinobi.item.armor.AkatsukiLeaderCloakItem;
import com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem;
import com.hamzazengin.shinobi.village.SenseiTradeOffer;
import com.hamzazengin.shinobi.village.VillagerTradeDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AkatsukiLeaderRewardsAndTtkTest {

    private static final Gson GSON = new Gson();
    private static final List<String> ALL_LOCALES = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");

    @Test
    void bossLootTableAndBetterCombatJsonAreValid() throws IOException {
        Path lootPath = Path.of("src/main/resources/data/shinobi/loot_table/entities/akatsuki_leader_boss.json");
        assertTrue(Files.exists(lootPath), "Missing akatsuki_leader_boss.json loot table");
        String lootRaw = Files.readString(lootPath, StandardCharsets.UTF_8);
        JsonObject loot = GSON.fromJson(lootRaw, JsonObject.class);
        assertEquals("minecraft:entity", loot.get("type").getAsString());
        JsonArray pools = loot.getAsJsonArray("pools");
        assertEquals(4, pools.size(), "Expected 4 pools (relic core, signature drop, emeralds, chakra metal)");
        assertTrue(lootRaw.contains("shinobi:chakra_relic_core"));
        assertTrue(lootRaw.contains("shinobi:chakra_receiver_rod"));
        assertTrue(lootRaw.contains("shinobi:akatsuki_leader_cloak"));
        assertTrue(lootRaw.contains("minecraft:emerald"));
        assertTrue(lootRaw.contains("shinobi:chakra_metal"));

        Path bcPath = Path.of("src/main/resources/data/shinobi/weapon_attributes/chakra_receiver_rod.json");
        assertTrue(Files.exists(bcPath), "Missing Better Combat weapon_attributes JSON");
        JsonObject bc = GSON.fromJson(Files.readString(bcPath, StandardCharsets.UTF_8), JsonObject.class);
        assertTrue(bc.has("parent") && bc.get("parent").getAsString().startsWith("bettercombat:"));
    }

    @Test
    void economyRedlineBlocksNewSignatureDropsFromAllTrades() throws IOException {
        for (String id : List.of("chakra_receiver_rod", "akatsuki_leader_cloak",
                "shinobi:chakra_receiver_rod", "shinobi:akatsuki_leader_cloak")) {
            assertTrue(SenseiTradeOffer.isForbiddenSenseiItem(id), "Must be forbidden in Sensei trades: " + id);
            assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem(id), "Must be forbidden in Villager trades: " + id);
        }

        for (String dir : List.of(
                "src/main/resources/data/shinobi/sensei_trades",
                "src/main/resources/data/shinobi/villager_trades")) {
            try (Stream<Path> stream = Files.list(Path.of(dir))) {
                for (Path file : stream.filter(p -> p.toString().endsWith(".json")).toList()) {
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    assertFalse(content.contains("chakra_receiver_rod"), file + " must not trade chakra_receiver_rod");
                    assertFalse(content.contains("akatsuki_leader_cloak"), file + " must not trade akatsuki_leader_cloak");
                }
            }
        }
    }

    @Test
    void itemPassivesAndAntiAfkContributionRulesAreBounded() {
        assertTrue(ChakraReceiverRodItem.isDisruptOnCooldown(100L, 139L));
        assertFalse(ChakraReceiverRodItem.isDisruptOnCooldown(100L, 140L));
        assertEquals(14.0F, ChakraReceiverRodItem.computeDrainedChakra(50.0F), 0.01F);
        assertEquals(5.0F, ChakraReceiverRodItem.computeDrainedChakra(5.0F), 0.01F);
        assertEquals(0.0F, ChakraReceiverRodItem.computeDrainedChakra(0.0F), 0.01F);

        assertEquals(94.0F, AkatsukiLeaderCloakItem.applyCostEfficiency(100.0F), 0.01F);
        assertEquals(1.0F, AkatsukiLeaderCloakItem.applyCostEfficiency(0.5F), 0.01F);
        assertEquals(0.0F, AkatsukiLeaderCloakItem.applyCostEfficiency(0.0F), 0.01F);

        assertFalse(AkatsukiLeaderBossRules.meetsRewardContribution(49.9F, false));
        assertTrue(AkatsukiLeaderBossRules.meetsRewardContribution(50.0F, false));
        assertTrue(AkatsukiLeaderBossRules.meetsRewardContribution(0.0F, true));
        assertEquals(100, AkatsukiLeaderBossRules.HEROIC_REPUTATION_REWARD);
    }

    @Test
    void ttkSimulationStaysInHealthyEndgameBandAgainstV14KageUltimates() {
        // Solo player averaging ~16 effective DPS (with 60 avg hit) -> ~66.5s (> 45s floor, < 180s sponge cap)
        double soloTtk = AkatsukiLeaderBossRules.simulateTtkSeconds(1, 16.0, 60.0);
        assertTrue(soloTtk >= 45.0 && soloTtk <= 180.0, "Unexpected solo TTK: " + soloTtk);

        // 4-player squad averaging ~16 effective DPS each against 1750 HP -> ~31.3s
        double squadTtk = AkatsukiLeaderBossRules.simulateTtkSeconds(4, 16.0, 60.0);
        assertTrue(squadTtk >= 25.0 && squadTtk <= 120.0, "Unexpected 4-player TTK: " + squadTtk);
    }

    @Test
    void phase4AssetsAndTranslationsExistInAllEightLocales() throws IOException {
        for (String rel : List.of(
                "src/main/resources/assets/shinobi/items/chakra_receiver_rod.json",
                "src/main/resources/assets/shinobi/models/item/chakra_receiver_rod.json",
                "src/main/resources/assets/shinobi/textures/item/chakra_receiver_rod.png",
                "src/main/resources/assets/shinobi/items/akatsuki_leader_cloak.json",
                "src/main/resources/assets/shinobi/models/item/akatsuki_leader_cloak.json",
                "src/main/resources/assets/shinobi/textures/item/akatsuki_leader_cloak.png"
        )) {
            assertTrue(Files.exists(Path.of(rel)), "Missing Phase 4 asset: " + rel);
        }

        List<String> keys = List.of(
                "item.shinobi.chakra_receiver_rod",
                "item.shinobi.chakra_receiver_rod.desc",
                "item.shinobi.chakra_receiver_rod.hint",
                "item.shinobi.akatsuki_leader_cloak",
                "item.shinobi.akatsuki_leader_cloak.desc",
                "item.shinobi.akatsuki_leader_cloak.hint",
                "shinobi.boss.akatsuki_leader.heroic_victory",
                "shinobi.boss.akatsuki_leader.insufficient_contribution"
        );
        for (String loc : ALL_LOCALES) {
            JsonObject obj = GSON.fromJson(
                    Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + loc + ".json"), StandardCharsets.UTF_8),
                    JsonObject.class);
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing '" + key + "' in " + loc + ".json");
            }
        }
    }
}
