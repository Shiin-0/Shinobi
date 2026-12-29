package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.ArmoredSusanooAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaDataSerializer;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EndgameJutsusAndRankExamTest {

    private static final Path JUTSU_DIR = Path.of("src/main/resources/data/shinobi/jutsus");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void all47JutsusHaveValidJsonDefinitions() throws IOException {
        assertTrue(Files.isDirectory(JUTSU_DIR), "Jutsu data directory must exist");
        List<Path> jsonFiles;
        try (Stream<Path> stream = Files.list(JUTSU_DIR)) {
            jsonFiles = stream.filter(p -> p.toString().endsWith(".json")).toList();
        }
        assertEquals(54, jsonFiles.size(), "Expected 54 jutsu JSON definitions");

        for (Path file : jsonFiles) {
            String content = Files.readString(file);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            assertNotNull(obj, "Invalid JSON in " + file.getFileName());
            assertTrue(obj.has("chakra_cost") || obj.has("stamina_cost") || obj.has("cooldown"),
                    "Jutsu JSON should define cost or cooldown: " + file.getFileName());
        }
    }

    @Test
    void nineNewJutsusHaveExpectedFilesAndGates() throws IOException {
        List<String> newJutsus = List.of(
                "summoning",
                "armored_susanoo",
                "byakugo_seal",
                "adamantine_chains",
                "hakke_kusho",
                "shadow_strangle",
                "digital_shrapnel",
                "hiraishin_level_two",
                "shinra_tensei"
        );
        for (String id : newJutsus) {
            Path file = JUTSU_DIR.resolve(id + ".json");
            assertTrue(Files.exists(file), "Missing jutsu JSON: " + id);
            JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertTrue(obj.has("chakra_cost"), "Missing chakra_cost in " + id);
            assertTrue(obj.has("cooldown_ticks"), "Missing cooldown_ticks in " + id);
        }
    }

    @Test
    void armoredSusanooIsToggleAndEnforcesToggleLifecycle() {
        ArmoredSusanooAbility ability = new ArmoredSusanooAbility();
        Identifier id = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armored_susanoo");
        ability.setRegistryName(id);

        assertEquals(Ability.ActivationType.TOGGLE, ability.activationType(),
                "armored_susanoo must use ActivationType.TOGGLE");
        assertInstanceOf(Ability.Toggled.class, ability,
                "ArmoredSusanooAbility must implement Ability.Toggled");
        assertInstanceOf(Ability.HandleEnded.class, ability,
                "ArmoredSusanooAbility must implement Ability.HandleEnded");
        assertEquals(NinjaRank.KAGE, ability.getRequiredRank());
        assertEquals("uchiha", ability.getRequiredClanPath());
        assertEquals(ShinobiAbilities.ARMORED_SUSANOO.getId(), id);

        NinjaData data = new NinjaData(true);
        data.setRank(NinjaRank.KAGE.name());
        data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        assertFalse(ability.canActivate(null, data), "Armored Susanoo must require Mangekyou Sharingan");

        Identifier sharinganId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
        data.addMastery(sharinganId, SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery());
        assertTrue(ability.canActivate(null, data), "Kage Uchiha with Mangekyou must pass canActivate");

        data.setChakra(160.0f);
        assertTrue(ability.handleCost(null, data, 0), "Initial activation cost must succeed");
        assertEquals(160.0f - ability.getInitialChakraCost(data), data.getChakra(), 0.01f);

        assertTrue(data.getToggleAbilityData().addAbilityStarted(null, data, ability),
                "ToggleAbilityData should register armored_susanoo as active");
        assertTrue(data.getToggleAbilityData().hasToggleAbility(id));
        assertEquals(1, data.getToggleAbilityData().incrementAbilityTicks(id));

        float beforeSustained = data.getChakra();
        assertTrue(ability.handleCost(null, data, 0), "Sustained chakra drain must succeed while chakra >= drain");
        assertEquals(beforeSustained - ability.getSustainedChakraCost(data), data.getChakra(), 0.01f);

        data.setChakra(0.1f);
        assertFalse(ability.handleCost(null, data, 0), "Sustained toggle must fail when chakra falls below drain");

        assertTrue(data.getToggleAbilityData().removeAbilityEnded(null, data, ability));
        assertFalse(data.getToggleAbilityData().hasToggleAbility(id));
    }

    @Test
    void anbuRankExamRequires80Enemies2BossesOrAkatsuki3Missions4Jutsus() {
        NinjaData data = new NinjaData(true);
        data.setRank("JONIN");
        data.setBaseMaxChakra(380.0f);
        data.setBaseMaxStamina(260.0f);
        data.setEnemiesDefeated(80);
        data.setAkatsukiNinjasDefeated(1);
        data.setBossesDefeated(1);
        data.setCompletedMissionsCount(3);
        for (int i = 0; i < 4; i++) {
            data.unlockAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_" + i));
        }

        assertTrue(NinjaRank.JONIN.canRankUp(data), "JONIN meeting all new ANBU criteria should pass");

        // Missing boss/akatsuki
        data.setBossesDefeated(0);
        assertFalse(NinjaRank.JONIN.canRankUp(data), "JONIN with only 1 akatsuki+boss should not pass");
        data.setBossesDefeated(1);

        // Missing missions
        data.setCompletedMissionsCount(2);
        assertFalse(NinjaRank.JONIN.canRankUp(data), "JONIN with only 2 completed missions should not pass");
        data.setCompletedMissionsCount(3);

        // Missing enemies
        data.setEnemiesDefeated(79);
        assertFalse(NinjaRank.JONIN.canRankUp(data), "JONIN with only 79 enemies should not pass");
    }

    @Test
    void kageRankExamRequires100Enemies1Boss1SRankMission5Jutsus() {
        NinjaData data = new NinjaData(true);
        data.setRank("ANBU");
        data.setBaseMaxChakra(500.0f);
        data.setBaseMaxStamina(350.0f);
        data.setEnemiesDefeated(100);
        data.setBossesDefeated(1);
        data.setSRankMissionsCompleted(1);
        for (int i = 0; i < 5; i++) {
            data.unlockAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_" + i));
        }

        assertTrue(NinjaRank.ANBU.canRankUp(data), "ANBU meeting all new Kage criteria should pass");

        data.setSRankMissionsCompleted(0);
        assertFalse(NinjaRank.ANBU.canRankUp(data), "ANBU without S-Rank mission should not pass");
        data.setSRankMissionsCompleted(1);

        data.setBossesDefeated(0);
        assertFalse(NinjaRank.ANBU.canRankUp(data), "ANBU without boss defeated should not pass");
    }

    @Test
    void nbtRoundTripAndLegacyDefaultsForNewCapabilityFields() {
        NinjaData original = new NinjaData(true);
        original.setSummoningContract("toad");
        original.addBossDefeated();
        original.addBossDefeated();
        original.addSRankMissionCompleted();

        CompoundTag tag = new CompoundTag();
        NinjaDataSerializer.serializeNBT(original, tag);

        NinjaData restored = new NinjaData(true);
        NinjaDataSerializer.deserializeNBT(restored, tag);
        assertEquals("toad", restored.getSummoningContract());
        assertEquals(2, restored.getBossesDefeated());
        assertEquals(1, restored.getSRankMissionsCompleted());

        // Legacy NBT without the new keys should safely default
        CompoundTag legacy = new CompoundTag();
        NinjaData fromLegacy = new NinjaData(true);
        NinjaDataSerializer.deserializeNBT(fromLegacy, legacy);
        assertEquals("ninken", fromLegacy.getSummoningContract());
        assertEquals(0, fromLegacy.getBossesDefeated());
        assertEquals(0, fromLegacy.getSRankMissionsCompleted());
    }
}
