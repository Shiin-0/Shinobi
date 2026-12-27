package com.hamzazengin.shinobi.village;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity;
import com.hamzazengin.shinobi.worldgen.VillageMissionBoardPostProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VillageSenseiTest {

    @AfterEach
    void cleanup() {
        VillageSenseiAnchorHelper.clearAll();
    }

    @Test
    void allFiveSenseiSkinsAndSpawnEggAssetsExistAndAreValid() throws IOException {
        Path mobDir = Path.of("src/main/resources/assets/shinobi/textures/entity/mob");
        for (ShinobiVillage village : ShinobiVillage.values()) {
            Path skin = mobDir.resolve(village.getId() + "_sensei.png");
            assertTrue(Files.isRegularFile(skin), "Missing Sensei skin: " + skin);
            BufferedImage img = ImageIO.read(skin.toFile());
            assertNotNull(img, "Unreadable Sensei PNG: " + skin);
            assertEquals(64, img.getWidth(), skin + " width must be 64");
            assertEquals(64, img.getHeight(), skin + " height must be 64");
        }

        Path eggTex = Path.of("src/main/resources/assets/shinobi/textures/item/village_sensei_spawn_egg.png");
        assertTrue(Files.isRegularFile(eggTex));
        BufferedImage eggImg = ImageIO.read(eggTex.toFile());
        assertNotNull(eggImg);
        assertEquals(64, eggImg.getWidth());
        assertEquals(64, eggImg.getHeight());

        assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/shinobi/models/item/village_sensei_spawn_egg.json")));
        assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/shinobi/items/village_sensei_spawn_egg.json")));
    }

    @Test
    void senseiPresetsStrictlyMatchVillageElements() {
        NinjaJutsuProfile konoha = NinjaJutsuProfile.senseiPreset("konoha");
        assertTrue(konoha.isFireballEnabled());
        assertFalse(konoha.isWaterBulletEnabled());
        assertFalse(konoha.isVacuumSpheresEnabled());
        assertFalse(konoha.isChidoriSparkEnabled());
        assertFalse(konoha.isEarthBulletEnabled());
        assertTrue(konoha.isKawarimiEnabled());

        NinjaJutsuProfile suna = NinjaJutsuProfile.senseiPreset("suna");
        assertTrue(suna.isVacuumSpheresEnabled());
        assertFalse(suna.isFireballEnabled());
        assertFalse(suna.isWaterBulletEnabled());

        NinjaJutsuProfile kiri = NinjaJutsuProfile.senseiPreset("kiri");
        assertTrue(kiri.isWaterBulletEnabled());
        assertFalse(kiri.isFireballEnabled());

        NinjaJutsuProfile kumo = NinjaJutsuProfile.senseiPreset("kumo");
        assertTrue(kumo.isChidoriSparkEnabled());
        assertFalse(kumo.isVacuumSpheresEnabled());
        assertFalse(kumo.isWaterBulletEnabled());

        NinjaJutsuProfile iwa = NinjaJutsuProfile.senseiPreset("iwa");
        assertTrue(iwa.isEarthBulletEnabled());
        assertTrue(iwa.isMudWallEnabled());
        assertFalse(iwa.isWaterBulletEnabled());

        assertTrue(konoha.getGlobalCooldownTicks() < NinjaJutsuProfile.villagePreset("konoha", true).getGlobalCooldownTicks());
    }

    @Test
    void anchorHelperPreventsDuplicatesOutsideBoardsAndEnforcesDeathCooldown() {
        // Player-placed board outside a Shinobi village never spawns a Sensei
        assertFalse(VillageSenseiAnchorHelper.canSpawnSensei(false, false, false, 1000L, -1L));
        // Duplicate nearby always blocked
        assertFalse(VillageSenseiAnchorHelper.canSpawnSensei(true, true, false, 1000L, -1L));
        // Active threat pauses spawning
        assertFalse(VillageSenseiAnchorHelper.canSpawnSensei(true, false, true, 1000L, -1L));
        // Legacy world with no prior death spawns immediately
        assertTrue(VillageSenseiAnchorHelper.canSpawnSensei(true, false, false, 100L, -1L));
        // Death recovery waits 12000 ticks
        assertFalse(VillageSenseiAnchorHelper.canSpawnSensei(true, false, false, 5000L, 1000L));
        assertTrue(VillageSenseiAnchorHelper.canSpawnSensei(true, false, false, 13000L, 1000L));

        VillageSenseiAnchorHelper.recordSenseiDeath(ShinobiVillage.KIRI, 2500L);
        assertEquals(2500L, VillageSenseiAnchorHelper.getLastDeathTick(ShinobiVillage.KIRI));
        VillageSenseiAnchorHelper.clearAll();
        assertEquals(-1L, VillageSenseiAnchorHelper.getLastDeathTick(ShinobiVillage.KIRI));
    }

    @Test
    void templatePathsMapToAllFiveVillagesAndConstantsAreSane() {
        assertEquals(ShinobiVillage.KONOHA, VillageMissionBoardPostProcessor.resolveVillageForTemplate("konoha_plaza"));
        assertEquals(ShinobiVillage.SUNA, VillageMissionBoardPostProcessor.resolveVillageForTemplate("suna_dome"));
        assertEquals(ShinobiVillage.KIRI, VillageMissionBoardPostProcessor.resolveVillageForTemplate("kiri_tower"));
        assertEquals(ShinobiVillage.KUMO, VillageMissionBoardPostProcessor.resolveVillageForTemplate("kumo_peak_tower"));
        assertEquals(ShinobiVillage.IWA, VillageMissionBoardPostProcessor.resolveVillageForTemplate("iwa_keep"));
        assertNull(VillageMissionBoardPostProcessor.resolveVillageForTemplate("akatsuki_hideout"));

        assertEquals(12, VillageSenseiEntity.DEFAULT_HOME_RADIUS);
        assertEquals(26.0D, VillageSenseiEntity.COMBAT_LEASH_DISTANCE);
        assertEquals(-25, VillageReputationService.SENSEI_ATTACK_PENALTY);
        assertEquals(-80, VillageReputationService.SENSEI_KILL_PENALTY);
    }

    @Test
    void allNewPhase3KeysExistInAllEightLocales() throws IOException {
        List<String> locales = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        List<String> keys = List.of(
                "entity.shinobi.village_sensei",
                "entity.shinobi.village_sensei.konoha",
                "entity.shinobi.village_sensei.suna",
                "entity.shinobi.village_sensei.kiri",
                "entity.shinobi.village_sensei.kumo",
                "entity.shinobi.village_sensei.iwa",
                "item.shinobi.village_sensei_spawn_egg",
                "shinobi.sensei.hostile_refusal",
                "shinobi.sensei.greeting"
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
