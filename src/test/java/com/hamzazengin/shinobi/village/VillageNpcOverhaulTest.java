package com.hamzazengin.shinobi.village;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class VillageNpcOverhaulTest {

    @Test
    void villagerRolesAndNinjaRanksParseAndFallbackDeterministically() {
        assertEquals(ShinobiVillagerEntity.VillagerRole.SUPPLIER, ShinobiVillagerEntity.VillagerRole.fromId("supplier"));
        assertEquals(ShinobiVillagerEntity.VillagerRole.ARTISAN, ShinobiVillagerEntity.VillagerRole.fromId("ARTISAN"));
        assertEquals(ShinobiVillagerEntity.VillagerRole.CIVILIAN, ShinobiVillagerEntity.VillagerRole.fromId("unknown"));

        UUID sample = UUID.fromString("12345678-1234-1234-1234-1234567890ab");
        assertEquals(
                ShinobiVillagerEntity.VillagerRole.fromUuid(sample),
                ShinobiVillagerEntity.VillagerRole.fromUuid(sample)
        );

        assertEquals(VillageNinjaEntity.NinjaRankVariant.CHUNIN, VillageNinjaEntity.NinjaRankVariant.fromId("chunin"));
        assertEquals(VillageNinjaEntity.NinjaRankVariant.JONIN, VillageNinjaEntity.NinjaRankVariant.fromId("jonin"));
        assertTrue(VillageNinjaEntity.NinjaRankVariant.JONIN.isJonin());
        assertFalse(VillageNinjaEntity.NinjaRankVariant.CHUNIN.isJonin());
        assertEquals(
                VillageNinjaEntity.NinjaRankVariant.fromUuid(sample),
                VillageNinjaEntity.NinjaRankVariant.fromUuid(sample)
        );
    }

    @Test
    void reputationDiscountAndForbiddenItemsAreEnforced() {
        assertEquals(10, VillagerTradeDefinition.applyReputationDiscount(10, VillageReputationTier.OUTSIDER));
        assertEquals(10, VillagerTradeDefinition.applyReputationDiscount(10, VillageReputationTier.ALLY));
        assertEquals(9, VillagerTradeDefinition.applyReputationDiscount(10, VillageReputationTier.HONORED));
        assertEquals(8, VillagerTradeDefinition.applyReputationDiscount(10, VillageReputationTier.HERO));
        assertEquals(1, VillagerTradeDefinition.applyReputationDiscount(1, VillageReputationTier.HERO));

        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:samehada"));
        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:scroll_water_dragon"));
        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:hokage_hat"));
        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:jonin_vest"));
        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:warring_states_armor"));
        assertTrue(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:blank_jutsu_scroll"));
        assertFalse(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:ichiraku_ramen"));
        assertFalse(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:tatami"));
        assertFalse(VillagerTradeDefinition.isForbiddenVillagerItem("shinobi:kunai"));
    }

    @Test
    void allVillagerTradeJsonFilesAreValidAndContainNoForbiddenItems() throws IOException {
        Path tradeDir = Path.of("src/main/resources/data/shinobi/villager_trades");
        assertTrue(Files.isDirectory(tradeDir), "Missing villager_trades directory");

        List<Path> files;
        try (Stream<Path> s = Files.list(tradeDir)) {
            files = s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        assertEquals(7, files.size(), "Expected 7 villager trade JSON files");

        for (Path file : files) {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            assertTrue(root.has("trades"), file.getFileName() + " missing 'trades' array");
            JsonArray trades = root.getAsJsonArray("trades");
            assertFalse(trades.isEmpty(), file.getFileName() + " has empty trades array");

            for (JsonElement el : trades) {
                JsonObject obj = el.getAsJsonObject();
                String costItem = obj.get("cost_item").getAsString();
                String resultItem = obj.get("result_item").getAsString();
                int costCount = obj.get("cost_count").getAsInt();
                int resultCount = obj.get("result_count").getAsInt();
                assertTrue(costCount >= 1 && resultCount >= 1, "Counts must be positive in " + file.getFileName());
                assertFalse(VillagerTradeDefinition.isForbiddenVillagerItem(costItem),
                        "Forbidden cost item " + costItem + " in " + file.getFileName());
                assertFalse(VillagerTradeDefinition.isForbiddenVillagerItem(resultItem),
                        "Forbidden result item " + resultItem + " in " + file.getFileName());
            }
        }
    }

    @Test
    void villageElementProfilesAreStrictAndJoninIsFaster() {
        NinjaJutsuProfile konoha = NinjaJutsuProfile.villagePreset("konoha");
        assertTrue(konoha.isFireballEnabled());
        assertFalse(konoha.isWaterBulletEnabled());
        assertFalse(konoha.isVacuumSpheresEnabled());
        assertFalse(konoha.isChidoriSparkEnabled());
        assertFalse(konoha.isEarthBulletEnabled());

        NinjaJutsuProfile suna = NinjaJutsuProfile.villagePreset("suna");
        assertTrue(suna.isVacuumSpheresEnabled());
        assertFalse(suna.isFireballEnabled());
        assertFalse(suna.isWaterBulletEnabled());

        NinjaJutsuProfile kiri = NinjaJutsuProfile.villagePreset("kiri");
        assertTrue(kiri.isWaterBulletEnabled());
        assertFalse(kiri.isFireballEnabled());

        NinjaJutsuProfile kumo = NinjaJutsuProfile.villagePreset("kumo");
        assertTrue(kumo.isChidoriSparkEnabled());
        assertFalse(kumo.isVacuumSpheresEnabled());
        assertFalse(kumo.isWaterBulletEnabled());

        NinjaJutsuProfile iwa = NinjaJutsuProfile.villagePreset("iwa");
        assertTrue(iwa.isEarthBulletEnabled());
        assertTrue(iwa.isMudWallEnabled());
        assertFalse(iwa.isWaterBulletEnabled());

        NinjaJutsuProfile jonin = NinjaJutsuProfile.villagePreset("konoha", true);
        assertTrue(jonin.getGlobalCooldownTicks() < konoha.getGlobalCooldownTicks());
    }

    @Test
    void populationManagerEnforcesThresholdsCapsCooldownAndThreatPause() {
        // Threat active -> never spawn
        var duringThreat = VillagePopulationManager.computeReplenishPlan(1, 0, 0, true, 20000L, -1L);
        assertTrue(duringThreat.isEmpty());

        // Cooldown active -> never spawn
        var onCooldown = VillagePopulationManager.computeReplenishPlan(1, 0, 0, false, 5000L, 1000L);
        assertTrue(onCooldown.isEmpty());

        // Healthy population -> never spawn
        var healthy = VillagePopulationManager.computeReplenishPlan(8, 4, 1, false, 20000L, -1L);
        assertTrue(healthy.isEmpty());

        // Below critical threshold -> caps spawn at MAX_SPAWN_PER_CYCLE (2)
        var low = VillagePopulationManager.computeReplenishPlan(2, 1, 0, false, 20000L, -1L);
        assertFalse(low.isEmpty());
        assertTrue(low.villagersToSpawn() + low.ninjasToSpawn() <= VillagePopulationManager.MAX_SPAWN_PER_CYCLE);

        // Only ninjas low & no jonin -> spawns at least 1 jonin
        var lowNinjas = VillagePopulationManager.computeReplenishPlan(9, 1, 0, false, 20000L, -1L);
        assertEquals(0, lowNinjas.villagersToSpawn());
        assertEquals(2, lowNinjas.ninjasToSpawn());
        assertEquals(1, lowNinjas.joninToSpawn());
    }

    @Test
    void allTwentyOneVillageNpcSkinsAre64x64Png() throws IOException {
        Path mobDir = Path.of("src/main/resources/assets/shinobi/textures/entity/mob");
        List<String> villages = List.of("konoha", "suna", "kiri", "kumo", "iwa");
        int checked = 0;
        for (String v : villages) {
            for (String suffix : List.of("_villager.png", "_villager_artisan.png", "_ninja.png", "_ninja_jonin.png")) {
                Path file = mobDir.resolve(v + suffix);
                assertTrue(Files.isRegularFile(file), "Missing skin: " + file);
                BufferedImage img = ImageIO.read(file.toFile());
                assertNotNull(img, "Unreadable PNG: " + file);
                assertEquals(64, img.getWidth(), file + " width must be 64");
                assertEquals(64, img.getHeight(), file + " height must be 64");
                checked++;
            }
        }
        Path fallback = mobDir.resolve("village_ninja.png");
        BufferedImage img = ImageIO.read(fallback.toFile());
        assertNotNull(img);
        assertEquals(64, img.getWidth());
        assertEquals(64, img.getHeight());
        checked++;
        assertEquals(21, checked);
    }

    @Test
    void allNewPhase2KeysExistInAllEightLocales() throws IOException {
        List<String> locales = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        List<String> keys = List.of(
                "shinobi.villager.role.supplier",
                "shinobi.villager.role.artisan",
                "shinobi.villager.role.civilian",
                "shinobi.ninja.rank.chunin",
                "shinobi.ninja.rank.jonin",
                "shinobi.villager.trade_refused",
                "shinobi.villager.civilian_tip"
        );
        Path langDir = Path.of("src/main/resources/assets/shinobi/lang");
        for (String loc : locales) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(langDir.resolve(loc + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing or blank key '" + key + "' in " + loc + ".json");
            }
        }
    }
}
