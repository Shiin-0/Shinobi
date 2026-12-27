package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.squad.SharedMissionHelper;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Shinobi v1.1.1 Phase 2 (shared mission rank/progress rules,
 * Academy -> Genin stamina parity, JSON entity loot tables, JutsuUnlockRules sage_mode,
 * and SusanooRibcageAbility fallback parity).
 */
class V111Phase2GameplayAndDataTest {

    @Test
    void sharedMissionHelperEnforcesRankCheckAndProgressEligibility() {
        MissionDefinition sRank = new MissionDefinition(
                "s_test", "S-Rank", NinjaRank.JONIN,
                NinjaMission.TargetType.DEFEAT_BOSS, 1, 500, List.of()
        );
        assertFalse(SharedMissionHelper.canReceiveSharedMission(
                NinjaRank.ACADEMY_STUDENT, sRank, NinjaMission.MissionStatus.NONE, false));
        assertFalse(SharedMissionHelper.canReceiveSharedMission(
                NinjaRank.GENIN, sRank, NinjaMission.MissionStatus.NONE, false));
        assertTrue(SharedMissionHelper.canReceiveSharedMission(
                NinjaRank.JONIN, sRank, NinjaMission.MissionStatus.NONE, false));
        assertFalse(SharedMissionHelper.canReceiveSharedMission(
                NinjaRank.JONIN, sRank, NinjaMission.MissionStatus.IN_PROGRESS, false));
        assertFalse(SharedMissionHelper.canReceiveSharedMission(
                NinjaRank.JONIN, sRank, NinjaMission.MissionStatus.NONE, true));

        // Progress sharing checks: dimension, range, alive, same missionId, IN_PROGRESS
        assertTrue(SharedMissionHelper.canReceiveSharedProgress(
                true, 64.0D * 64.0D, 64.0D, true, "m1", "m1", NinjaMission.MissionStatus.IN_PROGRESS));
        assertFalse(SharedMissionHelper.canReceiveSharedProgress(
                true, 64.1D * 64.1D, 64.0D, true, "m1", "m1", NinjaMission.MissionStatus.IN_PROGRESS));
        assertFalse(SharedMissionHelper.canReceiveSharedProgress(
                false, 4.0D, 64.0D, true, "m1", "m1", NinjaMission.MissionStatus.IN_PROGRESS));
        assertFalse(SharedMissionHelper.canReceiveSharedProgress(
                true, 4.0D, 64.0D, false, "m1", "m1", NinjaMission.MissionStatus.IN_PROGRESS));
        assertFalse(SharedMissionHelper.canReceiveSharedProgress(
                true, 4.0D, 64.0D, true, "m2", "m1", NinjaMission.MissionStatus.IN_PROGRESS));
        assertFalse(SharedMissionHelper.canReceiveSharedProgress(
                true, 4.0D, 64.0D, true, "m1", "m1", NinjaMission.MissionStatus.COMPLETED));
    }

    @Test
    void nonKillMissionCallersPropagateSharedProgress() throws IOException {
        List<Path> callers = List.of(
                Path.of("src/main/java/com/hamzazengin/shinobi/events/PlayerWorldTickHandler.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/events/ElementalInteractionHandler.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/SummoningAbility.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/SageTrialBossEntity.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/network/c2s/ServerAbilityActivatePacket.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/network/c2s/ServerAbilityChannelPacket.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/SageModeAbility.java")
        );
        for (Path path : callers) {
            String src = Files.readString(path);
            assertTrue(src.contains("SharedMissionHelper.propagate"),
                    path + " must propagate shared mission progress");
        }
    }

    @Test
    void ninjaRankAcademyToGeninStaminaParity() {
        NinjaData data = new NinjaData(false);
        data.setRank(NinjaRank.ACADEMY_STUDENT.name());
        data.setBaseMaxChakra(120.0f);
        data.setJutsusCastCount(8);

        data.setRawMaxStamina(99.0f);
        assertFalse(NinjaRank.ACADEMY_STUDENT.canRankUp(data),
                "Academy student with < 100 stamina must not be allowed to rank up");
        assertFalse(NinjaRank.ACADEMY_STUDENT.getMissingRequirements(data).isEmpty(),
                "Missing requirements must report missing stamina when stamina < 100");

        data.setRawMaxStamina(100.0f);
        assertTrue(NinjaRank.ACADEMY_STUDENT.canRankUp(data),
                "Academy student with >= 100 stamina, 120 chakra, and 8 casts must rank up");
        assertTrue(NinjaRank.ACADEMY_STUDENT.getMissingRequirements(data).isEmpty(),
                "Missing requirements must be empty when all requirements are met");
    }

    @Test
    void championAndAkatsukiLootTablesExistAndReplaceHardcodedDrops() throws IOException {
        Path championJson = Path.of("src/main/resources/data/shinobi/loot_table/entities/chunin_champion.json");
        Path akatsukiJson = Path.of("src/main/resources/data/shinobi/loot_table/entities/akatsuki_ninja.json");
        assertTrue(Files.isRegularFile(championJson), "chunin_champion.json loot table must exist");
        assertTrue(Files.isRegularFile(akatsukiJson), "akatsuki_ninja.json loot table must exist");

        JsonObject championObj = JsonParser.parseString(Files.readString(championJson)).getAsJsonObject();
        assertEquals("minecraft:entity", championObj.get("type").getAsString());
        assertEquals(5, championObj.getAsJsonArray("pools").size());

        JsonObject akatsukiObj = JsonParser.parseString(Files.readString(akatsukiJson)).getAsJsonObject();
        assertEquals("minecraft:entity", akatsukiObj.get("type").getAsString());
        JsonArray akatsukiPools = akatsukiObj.getAsJsonArray("pools");
        assertEquals(6, akatsukiPools.size());

        int scrollWeightSum = 0;
        for (JsonElement entry : akatsukiPools.get(3).getAsJsonObject().getAsJsonArray("entries")) {
            scrollWeightSum += entry.getAsJsonObject().get("weight").getAsInt();
        }
        assertEquals(100, scrollWeightSum, "Akatsuki scroll pool weights must sum to 100 (including 8 empty)");

        String championSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/ChuninChampionEntity.java"));
        String akatsukiSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/AkatsukiNinjaEntity.java"));
        assertFalse(championSrc.contains("dropCustomDeathLoot"),
                "ChuninChampionEntity must rely on JSON loot table instead of hardcoded dropCustomDeathLoot");
        assertFalse(akatsukiSrc.contains("dropCustomDeathLoot"),
                "AkatsukiNinjaEntity must rely on JSON loot table instead of hardcoded dropCustomDeathLoot");
    }

    @Test
    void jutsuUnlockRulesIncludesSageModeAndSusanooFallbackMatchesJson() throws IOException {
        Identifier sageModeId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sage_mode");
        assertTrue(JutsuUnlockRules.isScrollRequiredJutsu(sageModeId),
                "sage_mode must be in JutsuUnlockRules.isScrollRequiredJutsu");

        Path susanooJsonPath = Path.of("src/main/resources/data/shinobi/jutsus/susanoo_ribcage.json");
        JsonObject susanooJson = JsonParser.parseString(Files.readString(susanooJsonPath)).getAsJsonObject();
        float jsonDrain = susanooJson.getAsJsonObject("extra_params").get("drain_per_tick").getAsFloat();
        assertEquals(0.35f, jsonDrain, 0.0001f);

        SusanooRibcageAbility ability = new SusanooRibcageAbility();
        NinjaData data = new NinjaData(false);
        assertEquals(0.35f, ability.getSustainedChakraCost(data), 0.0001f,
                "SusanooRibcageAbility fallback drain_per_tick must match JSON value 0.35");
    }
}
