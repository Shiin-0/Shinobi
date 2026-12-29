package com.hamzazengin.shinobi.capabilities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.id;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NinjaData} rank progression, clan locking, rank-up prerequisites,
 * and death penalty calculations.
 */
public class NinjaProgressionLogicTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify ninja rank progression")
    public void testRankProgression() {
        assertEquals("ACADEMY_STUDENT", ninjaData.getRank());

        ninjaData.setRank("GENIN");
        assertEquals("GENIN", ninjaData.getRank());
        assertEquals(NinjaRank.GENIN, NinjaRank.fromString(ninjaData.getRank()));

        ninjaData.setRank("CHUNIN");
        assertEquals("CHUNIN", ninjaData.getRank());
        assertEquals(NinjaRank.CHUNIN, NinjaRank.fromString(ninjaData.getRank()));

        ninjaData.setRank("JONIN");
        assertEquals("JONIN", ninjaData.getRank());
        assertEquals(NinjaRank.JONIN, NinjaRank.fromString(ninjaData.getRank()));
    }

    @Test
    @DisplayName("Verify clan lock state changes")
    public void testClanLocking() {
        assertFalse(ninjaData.isClanLocked());
        ninjaData.setClanLocked(true);
        assertTrue(ninjaData.isClanLocked());
    }

    @Test
    @DisplayName("Verify Alt Asama 3.3 rank mission prerequisites: Genin->Chunin and Chunin->Jonin")
    public void testRankUpMissionPrerequisites() {
        Identifier fireball = id("fireball");
        Identifier waterBullet = id("water_bullet");
        Identifier bodyFlicker = id("body_flicker");
        Identifier rasengan = id("rasengan");

        assertEquals("ACADEMY_STUDENT", ninjaData.getRank());
        assertFalse(ninjaData.canRankUp(), "Cannot graduate without chakra >= 120 and jutsus cast >= 8");

        ninjaData.setBaseMaxChakra(120.0f);
        ninjaData.setJutsusCastCount(8);
        assertTrue(ninjaData.canRankUp());
        assertTrue(ninjaData.rankUp());
        assertEquals("GENIN", ninjaData.getRank());

        assertFalse(ninjaData.canRankUp(), "Genin cannot rank up initially");

        ninjaData.setBaseMaxChakra(160.0f);
        ninjaData.setBaseMaxStamina(130.0f);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up without rogue kills and jutsu masteries");

        ninjaData.setRogueNinjasDefeated(9);
        ninjaData.addMastery(fireball, 50);
        ninjaData.addMastery(waterBullet, 50);
        ninjaData.addMastery(bodyFlicker, 50);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up with only 9 rogue kills");
        assertEquals(1, NinjaRank.GENIN.getMissingRequirements(ninjaData).size());

        ninjaData.addRogueNinjaDefeated();
        assertEquals(10, ninjaData.getRogueNinjasDefeated());
        assertTrue(ninjaData.canRankUp(), "Should be ready for Chunin rank up once all 4 requirements are met");
        assertTrue(NinjaRank.GENIN.getMissingRequirements(ninjaData).isEmpty());

        ninjaData.getJutsuMasteryMap().put(bodyFlicker, 49);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up if only 2 jutsus have 50+ mastery");
        ninjaData.getJutsuMasteryMap().put(bodyFlicker, 50);
        assertTrue(ninjaData.canRankUp());

        assertTrue(ninjaData.rankUp());
        assertEquals("CHUNIN", ninjaData.getRank());

        assertFalse(ninjaData.canRankUp(), "Chunin cannot rank up without advanced jutsu and akatsuki kill");

        ninjaData.setBaseMaxChakra(260.0f);
        ninjaData.setBaseMaxStamina(180.0f);
        assertFalse(ninjaData.canRankUp());

        assertEquals(3, NinjaRank.countMasteredJutsus(ninjaData, 50));
        assertFalse(NinjaRank.hasMasteredAdvancedJutsu(ninjaData, 50));
        assertFalse(ninjaData.canRankUp());

        ninjaData.addAkatsukiNinjaDefeated();
        assertEquals(1, ninjaData.getAkatsukiNinjasDefeated());
        assertFalse(ninjaData.canRankUp(), "Still requires an advanced jutsu (e.g. Rasengan) with 50+ mastery");

        ninjaData.addMastery(rasengan, 50);
        assertTrue(NinjaRank.hasMasteredAdvancedJutsu(ninjaData, 50));
        assertTrue(ninjaData.canRankUp(), "All Chunin -> Jonin requirements now satisfied!");
        assertTrue(NinjaRank.CHUNIN.getMissingRequirements(ninjaData).isEmpty());

        assertTrue(ninjaData.rankUp());
        assertEquals("JONIN", ninjaData.getRank());

        CompoundTag tag = new CompoundTag();
        ninjaData.saveNBTData(tag);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(tag);
        assertEquals(10, restored.getRogueNinjasDefeated());
        assertEquals(1, restored.getAkatsukiNinjasDefeated());

        ninjaData.resetData();
        assertEquals(0, ninjaData.getRogueNinjasDefeated());
        assertEquals(0, ninjaData.getAkatsukiNinjasDefeated());
    }

    @Test
    @DisplayName("Verify normal death applies exact 5% penalty without increasing chakra/stamina")
    public void testNormalDeathPenalty5Percent() {
        Identifier fireball = id("fireball");
        ninjaData.setBaseMaxChakra(1000.0f);
        ninjaData.setBaseMaxStamina(800.0f);
        ninjaData.setMastery(fireball, 100);
        ninjaData.setChakraExp(40.0f);
        ninjaData.setStaminaExp(20.0f);
        ninjaData.setShimonPenaltyActive(false);

        NinjaData respawned = new NinjaData(true);
        CompoundTag deathNbt = new CompoundTag();
        ninjaData.saveNBTData(deathNbt);
        respawned.loadNBTData(deathNbt);
        NinjaData.applyDeathPenalty(ninjaData, respawned, false);

        assertEquals(950.0f, respawned.getBaseMaxChakra(), 0.01f);
        assertEquals(760.0f, respawned.getBaseMaxStamina(), 0.01f);
        assertEquals(95, respawned.getMastery(fireball));
        assertEquals(38.0f, respawned.getChakraExp(), 0.01f);
        assertEquals(19.0f, respawned.getStaminaExp(), 0.01f);
        assertFalse(respawned.isShimonPenaltyActive());
    }

    @Test
    @DisplayName("Verify Hachimon: Shimon death applies exact 25% penalty")
    public void testEighthGateDeathPenalty25Percent() {
        Identifier chidori = id("chidori");
        ninjaData.setBaseMaxChakra(1000.0f);
        ninjaData.setBaseMaxStamina(800.0f);
        ninjaData.setMastery(chidori, 200);
        ninjaData.setChakraExp(40.0f);
        ninjaData.setStaminaExp(20.0f);
        ninjaData.setShimonPenaltyActive(true);

        NinjaData respawned = new NinjaData(true);
        CompoundTag deathNbt = new CompoundTag();
        ninjaData.saveNBTData(deathNbt);
        respawned.loadNBTData(deathNbt);
        NinjaData.applyDeathPenalty(ninjaData, respawned, false);

        assertEquals(750.0f, respawned.getBaseMaxChakra(), 0.01f);
        assertEquals(600.0f, respawned.getBaseMaxStamina(), 0.01f);
        assertEquals(150, respawned.getMastery(chidori));
        assertEquals(30.0f, respawned.getChakraExp(), 0.01f);
        assertEquals(15.0f, respawned.getStaminaExp(), 0.01f);
        assertFalse(respawned.isShimonPenaltyActive());
    }
}
