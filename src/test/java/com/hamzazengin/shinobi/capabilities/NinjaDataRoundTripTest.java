package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.network.sync.NinjaSyncFields;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that NinjaData preserves:
 * 1) Exact persisted NBT serialization keys, types, and round-trip values,
 * 2) Encapsulated private state with O(1) dirty-bitmask tracking across all 33 synced fields.
 */
public class NinjaDataRoundTripTest {

    @Test
    @DisplayName("Legacy NBT tag format loads and re-saves identically through refactored NinjaData")
    void testLegacyNbtRoundTripAndExactKeys() {
        CompoundTag legacyNbt = new CompoundTag();
        legacyNbt.putBoolean("shimonPenaltyActive", true);
        legacyNbt.putFloat("chakra", 142.75f);
        legacyNbt.putFloat("stamina", 91.5f);
        legacyNbt.putFloat("maxChakra", 320.0f);
        legacyNbt.putFloat("maxStamina", 210.0f);
        legacyNbt.putString("clan", "shinobi:uzumaki");
        legacyNbt.putBoolean("clanLocked", true);
        legacyNbt.putString("rank", "JONIN");
        legacyNbt.putFloat("chakraExp", 64.25f);
        legacyNbt.putFloat("staminaExp", 18.75f);
        legacyNbt.putInt("enemiesDefeated", 88);
        legacyNbt.putInt("rogueNinjasDefeated", 14);
        legacyNbt.putInt("akatsukiNinjasDefeated", 4);
        legacyNbt.putInt("jutsusCast", 250);
        legacyNbt.putString("unlockedJutsus", "shinobi:rasengan,shinobi:shadow_clone");
        legacyNbt.putString("equippedJutsus", "shinobi:rasengan;;shinobi:shadow_clone;;;;;");
        legacyNbt.putInt("selectedJutsuSlot", 2);
        legacyNbt.putString("activeHandJutsu", "rasengan");
        legacyNbt.putInt("activeHandJutsuTicks", 35);
        legacyNbt.putInt("activeJutsusFlag", INinjaData.JUTSU_FLAG_SHARINGAN | INinjaData.JUTSU_FLAG_WATER_WALK);
        legacyNbt.putInt("chakraRegenCooldown", 12);
        legacyNbt.putString("activeMissionId", "jonin_bounty");
        legacyNbt.putInt("missionProgress", 3);
        legacyNbt.putInt("completedMissionsCount", 11);
        legacyNbt.putString("missionStatus", "IN_PROGRESS");
        legacyNbt.putString("summoningContract", "toad");
        legacyNbt.putInt("bossesDefeated", 6);
        legacyNbt.putInt("sRankMissionsCompleted", 2);

        CompoundTag masteryTag = new CompoundTag();
        masteryTag.putInt("shinobi:rasengan", 275);
        masteryTag.putInt("shinobi:shadow_clone", 90);
        legacyNbt.put("jutsuMastery", masteryTag);

        NinjaData loaded = new NinjaData(true);
        loaded.loadNBTData(legacyNbt);

        assertTrue(loaded.isShimonPenaltyActive());
        assertEquals(142.75f, loaded.getChakra(), 0.001f);
        assertEquals(91.5f, loaded.getStamina(), 0.001f);
        assertEquals(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uzumaki"), loaded.getClan());
        assertTrue(loaded.isClanLocked());
        assertEquals("JONIN", loaded.getRank());
        assertEquals(64.25f, loaded.getChakraExp(), 0.001f);
        assertEquals(18.75f, loaded.getStaminaExp(), 0.001f);
        assertEquals(88, loaded.getEnemiesDefeated());
        assertEquals(14, loaded.getRogueNinjasDefeated());
        assertEquals(4, loaded.getAkatsukiNinjasDefeated());
        assertEquals(250, loaded.getJutsusCastCount());
        assertEquals("shinobi:rasengan,shinobi:shadow_clone", loaded.getUnlockedJutsusString());
        assertEquals("shinobi:rasengan;;shinobi:shadow_clone;;;;;", loaded.getEquippedJutsusString());
        assertEquals(2, loaded.getSelectedJutsuSlot());
        assertEquals(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_clone"), loaded.getSelectedJutsuId());
        assertEquals("rasengan", loaded.getActiveHandJutsu());
        assertEquals(35, loaded.getActiveHandJutsuTicks());
        assertTrue(loaded.isSharinganActive());
        assertTrue(loaded.isWaterWalkActive());
        assertFalse(loaded.isByakuganActive());
        assertEquals(12, loaded.getChakraRegenCooldown());
        assertEquals("jonin_bounty", loaded.getActiveMissionId());
        assertEquals(3, loaded.getMissionProgress());
        assertEquals(11, loaded.getCompletedMissionsCount());
        assertEquals("IN_PROGRESS", loaded.getMissionStatus());
        assertEquals("toad", loaded.getSummoningContract());
        assertEquals(6, loaded.getBossesDefeated());
        assertEquals(2, loaded.getSRankMissionsCompleted());
        assertEquals(275, loaded.getMastery(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan")));
        assertEquals(90, loaded.getMastery(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_clone")));

        CompoundTag reSaved = new CompoundTag();
        loaded.saveNBTData(reSaved);

        assertEquals(NinjaDataSerializer.CURRENT_DATA_VERSION,
                reSaved.getIntOr(NinjaDataSerializer.DATA_VERSION_TAG, -1));
        java.util.Set<String> expectedKeys = new java.util.HashSet<>(legacyNbt.keySet());
        expectedKeys.add(NinjaDataSerializer.DATA_VERSION_TAG);
        expectedKeys.add("onboardingHintShown");
        assertEquals(expectedKeys, reSaved.keySet());
        assertEquals(legacyNbt.getBooleanOr("shimonPenaltyActive", false), reSaved.getBooleanOr("shimonPenaltyActive", false));
        assertEquals(legacyNbt.getFloatOr("chakra", 0f), reSaved.getFloatOr("chakra", 0f), 0.001f);
        assertEquals(legacyNbt.getFloatOr("stamina", 0f), reSaved.getFloatOr("stamina", 0f), 0.001f);
        assertEquals(legacyNbt.getFloatOr("maxChakra", 0f), reSaved.getFloatOr("maxChakra", 0f), 0.001f);
        assertEquals(legacyNbt.getFloatOr("maxStamina", 0f), reSaved.getFloatOr("maxStamina", 0f), 0.001f);
        assertEquals(legacyNbt.getStringOr("clan", ""), reSaved.getStringOr("clan", ""));
        assertEquals(legacyNbt.getBooleanOr("clanLocked", false), reSaved.getBooleanOr("clanLocked", false));
        assertEquals(legacyNbt.getStringOr("rank", ""), reSaved.getStringOr("rank", ""));
        assertEquals(legacyNbt.getFloatOr("chakraExp", 0f), reSaved.getFloatOr("chakraExp", 0f), 0.001f);
        assertEquals(legacyNbt.getFloatOr("staminaExp", 0f), reSaved.getFloatOr("staminaExp", 0f), 0.001f);
        assertEquals(legacyNbt.getIntOr("enemiesDefeated", 0), reSaved.getIntOr("enemiesDefeated", 0));
        assertEquals(legacyNbt.getIntOr("rogueNinjasDefeated", 0), reSaved.getIntOr("rogueNinjasDefeated", 0));
        assertEquals(legacyNbt.getIntOr("akatsukiNinjasDefeated", 0), reSaved.getIntOr("akatsukiNinjasDefeated", 0));
        assertEquals(legacyNbt.getIntOr("jutsusCast", 0), reSaved.getIntOr("jutsusCast", 0));
        assertEquals(legacyNbt.getStringOr("unlockedJutsus", ""), reSaved.getStringOr("unlockedJutsus", ""));
        assertEquals(legacyNbt.getStringOr("equippedJutsus", ""), reSaved.getStringOr("equippedJutsus", ""));
        assertEquals(legacyNbt.getIntOr("selectedJutsuSlot", 0), reSaved.getIntOr("selectedJutsuSlot", 0));
        assertEquals(legacyNbt.getStringOr("activeHandJutsu", ""), reSaved.getStringOr("activeHandJutsu", ""));
        assertEquals(legacyNbt.getIntOr("activeHandJutsuTicks", 0), reSaved.getIntOr("activeHandJutsuTicks", 0));
        assertEquals(legacyNbt.getIntOr("activeJutsusFlag", 0), reSaved.getIntOr("activeJutsusFlag", 0));
        assertEquals(legacyNbt.getIntOr("chakraRegenCooldown", 0), reSaved.getIntOr("chakraRegenCooldown", 0));
        assertEquals(legacyNbt.getStringOr("activeMissionId", ""), reSaved.getStringOr("activeMissionId", ""));
        assertEquals(legacyNbt.getIntOr("missionProgress", 0), reSaved.getIntOr("missionProgress", 0));
        assertEquals(legacyNbt.getIntOr("completedMissionsCount", 0), reSaved.getIntOr("completedMissionsCount", 0));
        assertEquals(legacyNbt.getStringOr("missionStatus", ""), reSaved.getStringOr("missionStatus", ""));
        assertEquals(legacyNbt.getStringOr("summoningContract", ""), reSaved.getStringOr("summoningContract", ""));
        assertEquals(legacyNbt.getIntOr("bossesDefeated", 0), reSaved.getIntOr("bossesDefeated", 0));
        assertEquals(legacyNbt.getIntOr("sRankMissionsCompleted", 0), reSaved.getIntOr("sRankMissionsCompleted", 0));

        CompoundTag reSavedMastery = reSaved.getCompound("jutsuMastery").orElseThrow();
        assertEquals(275, reSavedMastery.getIntOr("shinobi:rasengan", 0));
        assertEquals(90, reSavedMastery.getIntOr("shinobi:shadow_clone", 0));
    }

    @Test
    @DisplayName("NinjaData encapsulates all instance fields privately and covers all 33 sync bits")
    void testEncapsulatedFieldsAndBitmaskCoverage() {
        List<Field> publicInstanceFields = Arrays.stream(NinjaData.class.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()) && Modifier.isPublic(f.getModifiers()))
                .toList();

        assertTrue(publicInstanceFields.isEmpty(),
                "Expected zero public instance fields on NinjaData so mutations cannot bypass dirty bitmask");
        assertEquals(33, NinjaSyncFields.SELF_FIELD_COUNT);
        assertEquals((1L << 33) - 1L, NinjaSyncFields.ALL_SELF_MASK);
    }
}
