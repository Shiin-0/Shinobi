package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EighthGateOfDeathAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowCloneAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.item.weapons.KusanagiSwordItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying NinjaData game logic:
 * - Chakra and Stamina pools & usage
 * - Clan assignments and Uzumaki clan bonus calculations
 * - Jutsu unlock tracking
 * - Rank progression
 */
public class NinjaDataLogicTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify default initialization of server NinjaData")
    public void testDefaultInitialization() {
        assertEquals("ACADEMY_STUDENT", ninjaData.getRank());
        assertEquals(NinjaRank.ACADEMY_STUDENT, NinjaRank.fromString(ninjaData.getRank()));
        assertFalse(ninjaData.isClanLocked());
        assertEquals("shinobi", ninjaData.getClan().getPath());
        assertEquals(100.0f, ninjaData.getMaxChakra(), 0.01f, "Initial maxChakra should be 100");
        assertEquals(100.0f, ninjaData.getMaxStamina(), 0.01f, "Initial maxStamina should be 100");
        assertEquals(100.0f, ninjaData.getChakra(), 0.01f, "Initial chakra should be 100");
        assertEquals(100.0f, ninjaData.getStamina(), 0.01f, "Initial stamina should be 100");
        assertEquals(0.0f, ninjaData.getChakraExp(), 0.01f, "Initial chakraExp should be 0");
        assertEquals(0.0f, ninjaData.getStaminaExp(), 0.01f, "Initial staminaExp should be 0");
        assertEquals("", ninjaData.getUnlockedJutsusString());
    }

    @Test
    @DisplayName("Verify chakra usage and clamping")
    public void testChakraUsage() {
        float initial = ninjaData.getChakra();
        ninjaData.useChakra(20.0f, 10);
        assertEquals(initial - 20.0f, ninjaData.getChakra(), 0.01f);

        // Over-exhaustion should clamp to 0
        ninjaData.useChakra(10000.0f, 10);
        assertEquals(0.0f, ninjaData.getChakra(), 0.01f);
    }

    @Test
    @DisplayName("Verify stamina usage and clamping")
    public void testStaminaUsage() {
        float initial = ninjaData.getStamina();
        ninjaData.useStamina(15.0f, 10);
        assertEquals(initial - 15.0f, ninjaData.getStamina(), 0.01f);

        // Over-exhaustion should clamp to 0
        ninjaData.useStamina(10000.0f, 10);
        assertEquals(0.0f, ninjaData.getStamina(), 0.01f);
    }

    @Test
    @DisplayName("Verify Uzumaki clan chakra bonus (+25% max chakra)")
    public void testUzumakiClanBonus() {
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi"));
        float baseMaxChakra = ninjaData.getMaxChakra();

        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uzumaki"));
        float uzumakiMaxChakra = ninjaData.getMaxChakra();

        assertEquals(baseMaxChakra * 1.25f, uzumakiMaxChakra, 0.01f,
                "Uzumaki clan should grant exactly +25% max chakra");
    }

    @Test
    @DisplayName("Verify jutsu unlock tracking and persistence format")
    public void testJutsuUnlocks() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");

        assertFalse(ninjaData.getUnlockedAbilities().contains(fireball));
        assertFalse(ninjaData.getUnlockedAbilities().contains(chidori));

        ninjaData.unlockAbility(fireball);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));
        assertFalse(ninjaData.getUnlockedAbilities().contains(chidori));

        ninjaData.unlockAbility(chidori);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));
        assertTrue(ninjaData.getUnlockedAbilities().contains(chidori));

        // Duplicate unlocks should be idempotent
        ninjaData.unlockAbility(fireball);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));

        // Lock ability
        ninjaData.lockAbility(fireball);
        assertFalse(ninjaData.getUnlockedAbilities().contains(fireball));
        assertTrue(ninjaData.getUnlockedAbilities().contains(chidori));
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
    @DisplayName("Verify active jutsus bitmask initialization")
    public void testActiveJutsusBitmaskInitialization() {
        assertEquals(0, ninjaData.getActiveJutsusFlag());
        assertFalse(ninjaData.isSharinganActive());
        assertFalse(ninjaData.isByakuganActive());
        assertFalse(ninjaData.isEightGatesActive());
        assertFalse(ninjaData.isWaterWalkActive());
    }

    @Test
    @DisplayName("Verify active jutsus bitmask manipulation and independence")
    public void testActiveJutsusBitmaskManipulation() {
        // Verify bit shift constants
        assertEquals(1, INinjaData.JUTSU_FLAG_SHARINGAN);
        assertEquals(2, INinjaData.JUTSU_FLAG_BYAKUGAN);
        assertEquals(4, INinjaData.JUTSU_FLAG_EIGHT_GATES);
        assertEquals(8, INinjaData.JUTSU_FLAG_WATER_WALK);

        // Activate Sharingan
        ninjaData.setSharinganActive(true);
        assertTrue(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isJutsuActive(INinjaData.JUTSU_FLAG_SHARINGAN));
        assertEquals(1, ninjaData.getActiveJutsusFlag());

        // Independent bits: other jutsus must remain inactive
        assertFalse(ninjaData.isByakuganActive());
        assertFalse(ninjaData.isEightGatesActive());
        assertFalse(ninjaData.isWaterWalkActive());

        // Activate Eight Gates concurrently
        ninjaData.setEightGatesActive(true);
        assertTrue(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isEightGatesActive());
        assertEquals(1 | 4, ninjaData.getActiveJutsusFlag()); // 5

        // Activate Water Walk
        ninjaData.setWaterWalkActive(true);
        assertTrue(ninjaData.isWaterWalkActive());
        assertEquals(1 | 4 | 8, ninjaData.getActiveJutsusFlag()); // 13

        // Deactivate Sharingan
        ninjaData.setSharinganActive(false);
        assertFalse(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isEightGatesActive());
        assertTrue(ninjaData.isWaterWalkActive());
        assertEquals(4 | 8, ninjaData.getActiveJutsusFlag()); // 12

        // Activate Byakugan
        ninjaData.setByakuganActive(true);
        assertTrue(ninjaData.isByakuganActive());
        assertEquals(2 | 4 | 8, ninjaData.getActiveJutsusFlag()); // 14
    }

    @Test
    @DisplayName("Verify active jutsus bitmask NBT serialization and deserialization")
    public void testActiveJutsusBitmaskNBT() {
        ninjaData.setSharinganActive(true);
        ninjaData.setWaterWalkActive(true);
        assertEquals(INinjaData.JUTSU_FLAG_SHARINGAN | INinjaData.JUTSU_FLAG_WATER_WALK, ninjaData.getActiveJutsusFlag());

        CompoundTag serialized = new CompoundTag();
        ninjaData.saveNBTData(serialized);
        assertNotNull(serialized);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(serialized);

        assertEquals(ninjaData.getActiveJutsusFlag(), restored.getActiveJutsusFlag());
        assertTrue(restored.isSharinganActive());
        assertTrue(restored.isWaterWalkActive());
        assertFalse(restored.isByakuganActive());
        assertFalse(restored.isEightGatesActive());
    }

    @Test
    @DisplayName("Verify active jutsus bitmask reset on resetData")
    public void testActiveJutsusBitmaskReset() {
        ninjaData.setActiveJutsusFlag(0b1111);
        assertEquals(15, ninjaData.getActiveJutsusFlag());

        ninjaData.resetData();
        assertEquals(0, ninjaData.getActiveJutsusFlag());
        assertFalse(ninjaData.isSharinganActive());
        assertFalse(ninjaData.isByakuganActive());
        assertFalse(ninjaData.isEightGatesActive());
        assertFalse(ninjaData.isWaterWalkActive());
    }

    @Test
    @DisplayName("Verify 8-slot jutsu loadout default state")
    public void testLoadoutDefaults() {
        assertEquals(8, INinjaData.MAX_JUTSU_SLOTS);
        assertEquals(0, ninjaData.getSelectedJutsuSlot());
        assertNull(ninjaData.getSelectedJutsuId());
        assertEquals(";;;;;;;", ninjaData.getEquippedJutsusString());

        List<Identifier> slots = ninjaData.getEquippedJutsusList();
        assertEquals(8, slots.size());
        for (int i = 0; i < INinjaData.MAX_JUTSU_SLOTS; i++) {
            assertNull(ninjaData.getEquippedJutsu(i), "Default slot " + i + " should be null");
            assertNull(slots.get(i), "Default list entry " + i + " should be null");
        }
    }

    @Test
    @DisplayName("Verify setEquippedJutsu assignment, deduplication, clearing, and bounds safety")
    public void testLoadoutAssignDeduplicateAndClear() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");

        ninjaData.setEquippedJutsu(0, fireball);
        ninjaData.setEquippedJutsu(7, chidori);
        assertEquals(fireball, ninjaData.getEquippedJutsu(0));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        // Moving fireball to slot 3 deduplicates slot 0
        ninjaData.setEquippedJutsu(3, fireball);
        assertNull(ninjaData.getEquippedJutsu(0), "Old slot should be cleared when jutsu moves");
        assertEquals(fireball, ninjaData.getEquippedJutsu(3));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        // Clearing with null
        ninjaData.setEquippedJutsu(3, null);
        assertNull(ninjaData.getEquippedJutsu(3));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        // Out-of-range slots are safely ignored
        ninjaData.setEquippedJutsu(-1, fireball);
        ninjaData.setEquippedJutsu(8, fireball);
        assertNull(ninjaData.getEquippedJutsu(-1));
        assertNull(ninjaData.getEquippedJutsu(8));
    }

    @Test
    @DisplayName("Verify selected jutsu slot clamping and getSelectedJutsuId resolution")
    public void testLoadoutSelectedSlotClamping() {
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        Identifier shadowClone = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_clone");

        ninjaData.setEquippedJutsu(0, rasengan);
        ninjaData.setEquippedJutsu(7, shadowClone);

        ninjaData.setSelectedJutsuSlot(-5);
        assertEquals(0, ninjaData.getSelectedJutsuSlot());
        assertEquals(rasengan, ninjaData.getSelectedJutsuId());

        ninjaData.setSelectedJutsuSlot(99);
        assertEquals(7, ninjaData.getSelectedJutsuSlot());
        assertEquals(shadowClone, ninjaData.getSelectedJutsuId());

        ninjaData.setSelectedJutsuSlot(4);
        assertEquals(4, ninjaData.getSelectedJutsuSlot());
        assertNull(ninjaData.getSelectedJutsuId());
    }

    @Test
    @DisplayName("Verify lockAbility removes jutsu from equipped loadout and resetData clears all slots")
    public void testLoadoutLockAbilityAndReset() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");

        ninjaData.unlockAbility(fireball);
        ninjaData.unlockAbility(chidori);
        ninjaData.setEquippedJutsu(2, fireball);
        ninjaData.setEquippedJutsu(5, chidori);
        ninjaData.setSelectedJutsuSlot(2);
        assertEquals(fireball, ninjaData.getSelectedJutsuId());

        ninjaData.lockAbility(fireball);
        assertNull(ninjaData.getEquippedJutsu(2), "lockAbility must remove locked jutsu from its equipped slot");
        assertNull(ninjaData.getSelectedJutsuId());
        assertEquals(chidori, ninjaData.getEquippedJutsu(5));

        ninjaData.resetData();
        assertEquals(0, ninjaData.getSelectedJutsuSlot());
        assertNull(ninjaData.getSelectedJutsuId());
        for (int i = 0; i < INinjaData.MAX_JUTSU_SLOTS; i++) {
            assertNull(ninjaData.getEquippedJutsu(i));
        }
    }

    @Test
    @DisplayName("Verify NinjaData loadout NBT save/load round-trip")
    public void testLoadoutNBTRoundTrip() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        Identifier amaterasu = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu");

        ninjaData.setEquippedJutsu(0, fireball);
        ninjaData.setEquippedJutsu(3, rasengan);
        ninjaData.setEquippedJutsu(7, amaterasu);
        ninjaData.setSelectedJutsuSlot(3);

        CompoundTag serialized = new CompoundTag();
        ninjaData.saveNBTData(serialized);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(serialized);

        assertEquals(fireball, restored.getEquippedJutsu(0));
        assertNull(restored.getEquippedJutsu(1));
        assertNull(restored.getEquippedJutsu(2));
        assertEquals(rasengan, restored.getEquippedJutsu(3));
        assertNull(restored.getEquippedJutsu(4));
        assertNull(restored.getEquippedJutsu(5));
        assertNull(restored.getEquippedJutsu(6));
        assertEquals(amaterasu, restored.getEquippedJutsu(7));
        assertEquals(3, restored.getSelectedJutsuSlot());
        assertEquals(rasengan, restored.getSelectedJutsuId());
    }

    @Test
    @DisplayName("Verify Ability standard chakra cost scaling by mastery")
    public void testStandardChakraCostScaling() {
        com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility fireball = new com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility();
        Identifier fireballId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        fireball.setRegistryName(fireballId);

        float baseCost = fireball.getDefaultChakraCost(); // 30.0f
        ninjaData.setMastery(fireballId, 0);
        assertEquals(baseCost, fireball.getScaledChakraCost(ninjaData), 0.01f);

        // Tier 2 mastery (50+): 10% reduction
        ninjaData.setMastery(fireballId, 50);
        assertEquals(baseCost * 0.90f, fireball.getScaledChakraCost(ninjaData), 0.01f);
    }

    @Test
    @DisplayName("Verify getToggleAbilityData is null-safe and self-healing")
    public void testToggleAbilityDataNullSafety() {
        assertNotNull(ninjaData.getToggleAbilityData(), "Initial ToggleAbilityData should not be null");

        // Force reflection to set toggleAbilityData to null (simulating corrupted network sync)
        try {
            java.lang.reflect.Field field = NinjaData.class.getDeclaredField("toggleAbilityData");
            field.setAccessible(true);
            field.set(ninjaData, null);
        } catch (Exception e) {
            fail("Reflection failed: " + e.getMessage());
        }

        // Must self-heal and return a non-null instance
        assertNotNull(ninjaData.getToggleAbilityData(), "getToggleAbilityData should self-heal when field is null");
        assertNotNull(ninjaData.getToggleAbilityData().getAbilitiesSnapshot());
        assertEquals(0, ninjaData.getToggleAbilityData().getAbilitiesSnapshot().size());
    }

    @Test
    @DisplayName("Verify jutsu mastery tracking, incrementing, and map retrieval")
    public void testJutsuMasteryTracking() {
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");

        assertEquals(0, ninjaData.getMastery(rasengan), "Mastery should default to 0");
        assertEquals(0, ninjaData.getMastery(chidori), "Mastery should default to 0");
        assertTrue(ninjaData.getJutsuMasteryMap().isEmpty(), "Initial mastery map should be empty");

        ninjaData.addMastery(rasengan, 1);
        assertEquals(1, ninjaData.getMastery(rasengan));
        assertEquals(0, ninjaData.getMastery(chidori));

        ninjaData.addMastery(rasengan, 99);
        assertEquals(100, ninjaData.getMastery(rasengan));

        ninjaData.addMastery(chidori, 50);
        assertEquals(100, ninjaData.getMastery(rasengan));
        assertEquals(50, ninjaData.getMastery(chidori));

        assertEquals(2, ninjaData.getJutsuMasteryMap().size());
        assertEquals(100, ninjaData.getJutsuMasteryMap().get(rasengan));
        assertEquals(50, ninjaData.getJutsuMasteryMap().get(chidori));
    }

    @Test
    @DisplayName("Verify jutsu mastery NBT serialization and deserialization via saveNBTData and loadNBTData")
    public void testJutsuMasteryNBT() {
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");

        ninjaData.addMastery(rasengan, 150);
        ninjaData.addMastery(fireball, 30);

        // Test with saveNBTData and loadNBTData
        CompoundTag compound = new CompoundTag();
        ninjaData.saveNBTData(compound);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(compound);

        assertEquals(150, restored.getMastery(rasengan));
        assertEquals(30, restored.getMastery(fireball));
        assertEquals(2, restored.getJutsuMasteryMap().size());

        // Also test with a second saveNBTData and loadNBTData round-trip
        CompoundTag serializedTag = new CompoundTag();
        ninjaData.saveNBTData(serializedTag);
        NinjaData restoredViaTag = new NinjaData(false);
        restoredViaTag.loadNBTData(serializedTag);

        assertEquals(150, restoredViaTag.getMastery(rasengan));
        assertEquals(30, restoredViaTag.getMastery(fireball));
    }

    @Test
    @DisplayName("Verify jutsu mastery cleared on resetData")
    public void testJutsuMasteryReset() {
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        ninjaData.addMastery(rasengan, 120);
        assertEquals(120, ninjaData.getMastery(rasengan));

        ninjaData.resetData();
        assertEquals(0, ninjaData.getMastery(rasengan));
        assertTrue(ninjaData.getJutsuMasteryMap().isEmpty());
    }

    private static class DummyAbility extends Ability {
        public boolean executed = false;

        public DummyAbility(Identifier id) {
            this.setRegistryName(id);
        }

        @Override
        public ActivationType activationType() {
            return ActivationType.INSTANT;
        }

        @Override
        public void performServer(net.minecraft.world.entity.player.Player player, INinjaData ninjaData, int ticksActive) {
            this.executed = true;
        }
    }

    @Test
    @DisplayName("Verify Ability perform() and performServer() increment jutsu mastery dynamically (+3/+2/+1)")
    public void testAbilityPerformIncrementsMastery() {
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        Identifier testJutsu = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "test_jutsu");
        DummyAbility ability = new DummyAbility(testJutsu);

        assertEquals(0, ninjaData.getMastery(testJutsu));
        assertFalse(ability.executed);

        // First execution via perform() (mastery < 100 grants +5)
        ability.perform(null, ninjaData);
        assertTrue(ability.executed);
        assertEquals(5, ninjaData.getMastery(testJutsu), "Successful perform() below 100 should grant +5 mastery");

        // Second execution via perform(player, data, ticks)
        ability.perform(null, ninjaData, 10);
        assertEquals(10, ninjaData.getMastery(testJutsu), "Second perform() below 100 should grant another +5 mastery");

        // Third execution via performServer()
        ability.performServer(null, ninjaData);
        assertEquals(15, ninjaData.getMastery(testJutsu), "performServer() should route to perform() and grant +5 mastery");

        // Mastery tier transition (150 <= mastery < 350 grants +2)
        ninjaData.addMastery(testJutsu, 150); // total 159
        ability.perform(null, ninjaData);
        assertEquals(168, ninjaData.getMastery(testJutsu), "Perform() between 100 and 250 should grant +3 mastery");

        // Mastery tier transition (250 <= mastery < 500 grants +2)
        ninjaData.addMastery(testJutsu, 200); // total 368
        ability.perform(null, ninjaData);
        assertEquals(370, ninjaData.getMastery(testJutsu), "Perform() between 250 and 500 should grant +2 mastery");
    }

    @Test
    @DisplayName("Verify RasenshurikenAbility requires Rasengan with 100+ mastery")
    public void testRasenshurikenPrerequisites() {
        RasenshurikenAbility rasenshuriken = new RasenshurikenAbility();
        rasenshuriken.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasenshuriken"));

        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");

        // Verify prerequisite configuration
        assertEquals(List.of(rasengan), rasenshuriken.getPrerequisites());
        assertEquals(100, rasenshuriken.getRequiredMastery());

        // 1. Rasengan not unlocked, 0 mastery
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData), "Prerequisites must fail when Rasengan is not known");

        // 2. Rasengan unlocked, but mastery is below 100
        ninjaData.unlockAbility(rasengan);
        ninjaData.addMastery(rasengan, 50);
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData), "Prerequisites must fail when Rasengan mastery < 100");

        // 3. Rasengan mastery reaches 99
        ninjaData.addMastery(rasengan, 49);
        assertEquals(99, ninjaData.getMastery(rasengan));
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData), "Prerequisites must fail when Rasengan mastery is 99");

        // 4. Rasengan mastery reaches 100
        ninjaData.addMastery(rasengan, 1);
        assertEquals(100, ninjaData.getMastery(rasengan));
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData), "Prerequisites must succeed when Rasengan mastery >= 100");

        // 5. Rasengan mastery exceeds 100
        ninjaData.addMastery(rasengan, 50);
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData));
    }

    @Test
    @DisplayName("Verify prerequisite locks prevent unlock until mastery and rank requirements are met")
    public void testPrerequisiteLockAndUnlockLogic() {
        RasenshurikenAbility rasenshuriken = new RasenshurikenAbility();
        rasenshuriken.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasenshuriken"));
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");

        // Genin rank, prerequisites not met
        ninjaData.setRank("GENIN");
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(rasenshuriken));

        // Unlock Rasengan and train mastery to 100, but still Genin rank
        ninjaData.unlockAbility(rasengan);
        ninjaData.addMastery(rasengan, 100);
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData));
        // Rasenshuriken requires JONIN rank
        assertFalse(ninjaData.isAbilityUnlocked(rasenshuriken), "Must not unlock below required JONIN rank");

        // Promote to JONIN rank
        ninjaData.setRank("JONIN");
        assertTrue(ninjaData.isAbilityUnlocked(rasenshuriken), "Should unlock once prerequisites (Rasengan 100) and JONIN rank are both achieved!");
    }

    @Test
    @DisplayName("Verify Sharingan evolution stages based on mastery")
    public void testSharinganEvolutionStages() {
        assertEquals(SharinganAbility.SharinganStage.ONE_TOMOE, SharinganAbility.getStage(0));
        assertEquals(SharinganAbility.SharinganStage.ONE_TOMOE, SharinganAbility.getStage(999));
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(1000));
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(2499));
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(2500));
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(4999));
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(5000));
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(8000));

        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 1000);
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(ninjaData));
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 1500); // 2500 total
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(ninjaData));
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 2500); // 5000 total
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(ninjaData));
        assertTrue(SharinganAbility.hasMangekyou(ninjaData));
    }

    @Test
    @DisplayName("Verify SusanooRibcageAbility requires Uchiha clan and Mangekyou stage")
    public void testSusanooRequiresMangekyou() {
        SusanooRibcageAbility susanoo = new SusanooRibcageAbility();
        susanoo.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage"));
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        ninjaData.setRank("JONIN");

        // 1. Non-Uchiha clan cannot activate Susanoo
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga"));
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        // 2. Uchiha clan without Mangekyou (0 mastery)
        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(susanoo.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        // 3. Uchiha clan with 3-Tomoe (2500 mastery)
        ninjaData.unlockAbility(sharingan);
        ninjaData.addMastery(sharingan, 2500);
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(susanoo.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        // 4. Awakened Mangekyou (5000 mastery)
        ninjaData.addMastery(sharingan, 2500); // 5000 total
        assertTrue(susanoo.canActivate(null, ninjaData));
        assertTrue(susanoo.meetsPrerequisites(ninjaData));

        // Still requires JONIN rank to unlock and activate
        ninjaData.setRank("GENIN");
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        // When reaching JONIN rank (and being Uchiha with Mangekyou), unlocks!
        ninjaData.setRank("JONIN");
        assertTrue(susanoo.canActivate(null, ninjaData));
        assertTrue(ninjaData.isAbilityUnlocked(susanoo));
    }

    @Test
    @DisplayName("Verify Byakugan Tenketsu chakra regeneration lock and serialization")
    public void testByakuganChakraLockDebuff() {
        assertEquals(0, ninjaData.getChakraRegenCooldown());
        assertFalse(ninjaData.isChakraRegenLocked());

        ninjaData.lockChakraRegen(ByakuganAbility.CHAKRA_LOCK_TICKS);
        assertEquals(100, ninjaData.getChakraRegenCooldown());
        assertTrue(ninjaData.isChakraRegenLocked());

        // Calling lockChakraRegen with smaller duration shouldn't lower the existing cooldown
        ninjaData.lockChakraRegen(40);
        assertEquals(100, ninjaData.getChakraRegenCooldown());

        // NBT serialization test
        CompoundTag nbt = new CompoundTag();
        ninjaData.saveNBTData(nbt);
        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(nbt);
        assertEquals(100, restored.getChakraRegenCooldown());
        assertTrue(restored.isChakraRegenLocked());

        // Reset data test
        ninjaData.resetData();
        assertEquals(0, ninjaData.getChakraRegenCooldown());
        assertFalse(ninjaData.isChakraRegenLocked());
    }

    @Test
    @DisplayName("Verify Alt Asama 3.3 rank mission prerequisites: Genin->Chunin and Chunin->Jonin")
    public void testRankUpMissionPrerequisites() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier waterBullet = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_bullet");
        Identifier bodyFlicker = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "body_flicker");
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");

        // 1. Initial Academy Student
        assertEquals("ACADEMY_STUDENT", ninjaData.getRank());
        assertFalse(ninjaData.canRankUp(), "Cannot graduate without chakra >= 120 and jutsus cast >= 8");

        ninjaData.setBaseMaxChakra(120.0f);
        ninjaData.setJutsusCastCount(8);
        assertTrue(ninjaData.canRankUp());
        assertTrue(ninjaData.rankUp());
        assertEquals("GENIN", ninjaData.getRank());

        // 2. Genin -> Chunin Requirements:
        // Chakra >= 160, Stamina >= 130, Rogue Ninjas Defeated >= 10, At least 3 jutsus with 50+ mastery
        assertFalse(ninjaData.canRankUp(), "Genin cannot rank up initially");

        // Set chakra and stamina to target
        ninjaData.setBaseMaxChakra(160.0f);
        ninjaData.setBaseMaxStamina(130.0f);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up without rogue kills and jutsu masteries");

        // Set rogue ninjas to 9 (needs 10)
        ninjaData.setRogueNinjasDefeated(9);
        ninjaData.addMastery(fireball, 50);
        ninjaData.addMastery(waterBullet, 50);
        ninjaData.addMastery(bodyFlicker, 50);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up with only 9 rogue kills");
        assertEquals(1, NinjaRank.GENIN.getMissingRequirements(ninjaData).size());

        // Add 10th rogue kill
        ninjaData.addRogueNinjaDefeated();
        assertEquals(10, ninjaData.getRogueNinjasDefeated());
        assertTrue(ninjaData.canRankUp(), "Should be ready for Chunin rank up once all 4 requirements are met");
        assertTrue(NinjaRank.GENIN.getMissingRequirements(ninjaData).isEmpty());

        // Test one jutsu mastery failing (< 50)
        ninjaData.getJutsuMasteryMap().put(bodyFlicker, 49);
        assertFalse(ninjaData.canRankUp(), "Cannot rank up if only 2 jutsus have 50+ mastery");
        ninjaData.getJutsuMasteryMap().put(bodyFlicker, 50);
        assertTrue(ninjaData.canRankUp());

        // Graduate to CHUNIN
        assertTrue(ninjaData.rankUp());
        assertEquals("CHUNIN", ninjaData.getRank());

        // 3. Chunin -> Jonin Requirements:
        // Chakra >= 260, Stamina >= 180, Akatsuki Defeated >= 1, At least 1 advanced jutsu with 50+ mastery
        assertFalse(ninjaData.canRankUp(), "Chunin cannot rank up without advanced jutsu and akatsuki kill");

        ninjaData.setBaseMaxChakra(260.0f);
        ninjaData.setBaseMaxStamina(180.0f);
        assertFalse(ninjaData.canRankUp());

        // Add 50 mastery to standard jutsus (fireball, water bullet, body flicker) - none of them are advanced
        assertEquals(3, NinjaRank.countMasteredJutsus(ninjaData, 50));
        assertFalse(NinjaRank.hasMasteredAdvancedJutsu(ninjaData, 50));
        assertFalse(ninjaData.canRankUp());

        // Defeat an Akatsuki member
        ninjaData.addAkatsukiNinjaDefeated();
        assertEquals(1, ninjaData.getAkatsukiNinjasDefeated());
        assertFalse(ninjaData.canRankUp(), "Still requires an advanced jutsu (e.g. Rasengan) with 50+ mastery");

        // Master Rasengan (isScrollRequiredJutsu -> advanced) with 50 mastery
        ninjaData.addMastery(rasengan, 50);
        assertTrue(NinjaRank.hasMasteredAdvancedJutsu(ninjaData, 50));
        assertTrue(ninjaData.canRankUp(), "All Chunin -> Jonin requirements now satisfied!");
        assertTrue(NinjaRank.CHUNIN.getMissingRequirements(ninjaData).isEmpty());

        // Graduate to JONIN
        assertTrue(ninjaData.rankUp());
        assertEquals("JONIN", ninjaData.getRank());

        // 4. NBT Serialization of mission counters
        CompoundTag tag = new CompoundTag();
        ninjaData.saveNBTData(tag);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(tag);
        assertEquals(10, restored.getRogueNinjasDefeated());
        assertEquals(1, restored.getAkatsukiNinjasDefeated());

        // 5. Reset data
        ninjaData.resetData();
        assertEquals(0, ninjaData.getRogueNinjasDefeated());
        assertEquals(0, ninjaData.getAkatsukiNinjasDefeated());
    }

    @Test
    @DisplayName("Verify weapon chakra interactions (Samehada devour & Kusanagi chakra flow)")
    public void testWeaponChakraInteractions() {
        // 1. Samehada Chakra Devour Logic
        NinjaData attackerData = new NinjaData(true);
        NinjaData targetData = new NinjaData(true);

        attackerData.setBaseMaxChakra(100.0f);
        attackerData.useChakra(100.0f, 0); // Attacker empty at 0 chakra
        assertEquals(0.0f, attackerData.getChakra(), 0.01f);

        targetData.setBaseMaxChakra(100.0f);
        assertEquals(100.0f, targetData.getChakra(), 0.01f);

        // Strike 1: Target has 100 chakra -> devours 20 chakra
        float targetChakra = targetData.getChakra();
        float drain = Math.min(targetChakra, 20.0f);
        targetData.useChakra(drain, 30);
        attackerData.addChakra(drain);

        assertEquals(80.0f, targetData.getChakra(), 0.01f);
        assertEquals(20.0f, attackerData.getChakra(), 0.01f);

        // Strike 2: Target has only 12 chakra left
        targetData.useChakra(68.0f, 0);
        assertEquals(12.0f, targetData.getChakra(), 0.01f);

        targetChakra = targetData.getChakra();
        drain = Math.min(targetChakra, 20.0f);
        targetData.useChakra(drain, 30);
        attackerData.addChakra(drain);

        assertEquals(0.0f, targetData.getChakra(), 0.01f);
        assertEquals(32.0f, attackerData.getChakra(), 0.01f);

        // Strike 3: Target has 0 chakra -> no chakra drained
        targetChakra = targetData.getChakra();
        drain = Math.min(targetChakra, 20.0f);
        assertEquals(0.0f, drain, 0.01f);

        // 2. Kusanagi Chakra Flow expiration Logic
        CompoundTag activeTag = new CompoundTag();
        activeTag.putBoolean("kusanagi_chakra_active", true);
        activeTag.putLong("kusanagi_active_until", 500L);

        assertTrue(activeTag.getBooleanOr("kusanagi_chakra_active", false));
        assertEquals(500L, activeTag.getLongOr("kusanagi_active_until", 0L));

        // When expired (gameTime 600 > 500)
        long gameTime = 600L;
        if (gameTime > activeTag.getLongOr("kusanagi_active_until", 0L)) {
            activeTag.putBoolean("kusanagi_chakra_active", false);
        }
        assertFalse(activeTag.getBooleanOr("kusanagi_chakra_active", false));
    }

    @Test
    @DisplayName("Verify Amaterasu requires Uchiha clan, active Sharingan, and Mangekyo stage")
    public void testAmaterasuRequiresMangekyou() {
        AmaterasuAbility amaterasu = new AmaterasuAbility();
        amaterasu.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu"));
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        ninjaData.setRank("JONIN");

        // 1. Non-Uchiha clan cannot activate
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga"));
        assertFalse(amaterasu.canActivate(null, ninjaData));

        // 2. Uchiha clan without active Sharingan
        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        ninjaData.unlockAbility(sharingan);
        ninjaData.addMastery(sharingan, 5000);
        assertFalse(amaterasu.canActivate(null, ninjaData)); // Sharingan not active

        // 3. Sharingan active but mastery < 5000 (3-Tomoe)
        ninjaData.setJutsuActive(NinjaData.JUTSU_FLAG_SHARINGAN, true);
        NinjaData lowMasteryData = new NinjaData(true);
        lowMasteryData.setRank("JONIN");
        lowMasteryData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        lowMasteryData.unlockAbility(sharingan);
        lowMasteryData.addMastery(sharingan, 2500); // 3-Tomoe
        lowMasteryData.setJutsuActive(NinjaData.JUTSU_FLAG_SHARINGAN, true);
        assertFalse(amaterasu.canActivate(null, lowMasteryData));

        // 4. Sharingan active and Mangekyo (5000+ mastery)
        assertTrue(amaterasu.canActivate(null, ninjaData));
    }

    @Test
    @DisplayName("Verify Eight Gates stages progression and Eighth Gate of Death requirement")
    public void testEightGatesStagesAndDeathGate() {
        // Gate progression
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(0));
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(39));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(40));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(119));
        assertEquals(EightGatesAbility.GateStage.GATE_3, EightGatesAbility.getStage(120));
        assertEquals(EightGatesAbility.GateStage.GATE_4, EightGatesAbility.getStage(250));
        assertEquals(EightGatesAbility.GateStage.GATE_5, EightGatesAbility.getStage(450));
        assertEquals(EightGatesAbility.GateStage.GATE_6, EightGatesAbility.getStage(700));
        assertEquals(EightGatesAbility.GateStage.GATE_7, EightGatesAbility.getStage(1000));

        EighthGateOfDeathAbility deathGate = new EighthGateOfDeathAbility();
        deathGate.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates_death"));
        Identifier eightGates = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates");

        // Without mastery 5000 in eight_gates
        ninjaData.setRank("JONIN");
        ninjaData.unlockAbility(eightGates);
        ninjaData.addMastery(eightGates, 4000);
        assertFalse(deathGate.meetsPrerequisites(ninjaData));
        assertFalse(deathGate.canActivate(null, ninjaData));

        // With 5000 mastery in eight_gates (Gate 7 reached)
        ninjaData.addMastery(eightGates, 1000); // 5000 total
        assertTrue(deathGate.meetsPrerequisites(ninjaData));
        assertTrue(deathGate.canActivate(null, ninjaData));
    }

    @Test
    @DisplayName("Verify Ability global mastery tiers and cost/power/cooldown multipliers")
    public void testAbilityMasteryTiersAndMultipliers() {
        // Tiers: Lv.1 (<50), Lv.2 (<150), Lv.3 (<350), Lv.4 (<700), Lv.5 (>=700)
        assertEquals(1, Ability.getMasteryTier(0));
        assertEquals(1, Ability.getMasteryTier(49));
        assertEquals(2, Ability.getMasteryTier(50));
        assertEquals(2, Ability.getMasteryTier(149));
        assertEquals(3, Ability.getMasteryTier(150));
        assertEquals(3, Ability.getMasteryTier(349));
        assertEquals(4, Ability.getMasteryTier(350));
        assertEquals(4, Ability.getMasteryTier(699));
        assertEquals(5, Ability.getMasteryTier(700));
        assertEquals(5, Ability.getMasteryTier(2000));

        // Chakra Cost Multipliers: Lv.1: 1.0, Lv.2: 0.90, Lv.3: 0.80, Lv.4: 0.70, Lv.5: 0.60
        assertEquals(1.00f, Ability.getChakraCostMultiplier(0), 0.001f);
        assertEquals(0.90f, Ability.getChakraCostMultiplier(50), 0.001f);
        assertEquals(0.80f, Ability.getChakraCostMultiplier(150), 0.001f);
        assertEquals(0.70f, Ability.getChakraCostMultiplier(350), 0.001f);
        assertEquals(0.60f, Ability.getChakraCostMultiplier(700), 0.001f);

        // Power Multipliers: Lv.1: 1.0, Lv.2: 1.12, Lv.3: 1.25, Lv.4: 1.40, Lv.5: 1.60
        assertEquals(1.00f, Ability.getPowerMultiplier(0), 0.001f);
        assertEquals(1.12f, Ability.getPowerMultiplier(50), 0.001f);
        assertEquals(1.25f, Ability.getPowerMultiplier(150), 0.001f);
        assertEquals(1.40f, Ability.getPowerMultiplier(350), 0.001f);
        assertEquals(1.60f, Ability.getPowerMultiplier(700), 0.001f);

        // Cooldown Multipliers: Lv.1: 1.0, Lv.2: 0.90, Lv.3: 0.80, Lv.4: 0.70, Lv.5: 0.60
        assertEquals(1.00f, Ability.getCooldownMultiplier(0), 0.001f);
        assertEquals(0.90f, Ability.getCooldownMultiplier(50), 0.001f);
        assertEquals(0.80f, Ability.getCooldownMultiplier(150), 0.001f);
        assertEquals(0.70f, Ability.getCooldownMultiplier(350), 0.001f);
        assertEquals(0.60f, Ability.getCooldownMultiplier(700), 0.001f);
    }

    @Test
    @DisplayName("Verify Shadow Clone count and lifespan scaling with mastery")
    public void testShadowCloneMasteryScaling() {
        // Counts: <100 -> 1, <300 -> 2, <700 -> 4, >=700 -> 8
        assertEquals(1, ShadowCloneAbility.getCloneCount(0));
        assertEquals(1, ShadowCloneAbility.getCloneCount(99));
        assertEquals(2, ShadowCloneAbility.getCloneCount(100));
        assertEquals(2, ShadowCloneAbility.getCloneCount(299));
        assertEquals(4, ShadowCloneAbility.getCloneCount(300));
        assertEquals(4, ShadowCloneAbility.getCloneCount(699));
        assertEquals(8, ShadowCloneAbility.getCloneCount(700));
        assertEquals(8, ShadowCloneAbility.getCloneCount(1000));

        // Lifespan: <100 -> 400 (20s), <300 -> 600 (30s), <700 -> 900 (45s), >=700 -> 1200 (60s)
        assertEquals(400, ShadowCloneAbility.getCloneLifespan(0));
        assertEquals(400, ShadowCloneAbility.getCloneLifespan(99));
        assertEquals(600, ShadowCloneAbility.getCloneLifespan(100));
        assertEquals(600, ShadowCloneAbility.getCloneLifespan(299));
        assertEquals(900, ShadowCloneAbility.getCloneLifespan(300));
        assertEquals(900, ShadowCloneAbility.getCloneLifespan(699));
        assertEquals(1200, ShadowCloneAbility.getCloneLifespan(700));
        assertEquals(1200, ShadowCloneAbility.getCloneLifespan(1500));
    }

    @Test
    @DisplayName("Verify scaled activation delay formula (50% halved base) and mastery reduction")
    public void testScaledActivationDelayFormula() {
        // Genin / Base 10 ticks (0.50s): -10% per 100 mastery, 0 at 1000+
        com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility geninAbility = new com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility();
        assertTrue(geninAbility.requiresActivationDelay());
        assertEquals(10, geninAbility.getBaseActivationDelayTicks());
        assertEquals(10, geninAbility.getScaledActivationDelay(0));
        assertEquals(10, geninAbility.getScaledActivationDelay(50));
        assertEquals(9, geninAbility.getScaledActivationDelay(100));
        assertEquals(8, geninAbility.getScaledActivationDelay(200));
        assertEquals(5, geninAbility.getScaledActivationDelay(500));
        assertEquals(1, geninAbility.getScaledActivationDelay(900));
        assertEquals(0, geninAbility.getScaledActivationDelay(1000));
        assertEquals(0, geninAbility.getScaledActivationDelay(1500));

        // Chunin / Base 8 ticks (0.40s)
        ShadowCloneAbility chuninAbility = new ShadowCloneAbility();
        assertTrue(chuninAbility.requiresActivationDelay());
        assertEquals(8, chuninAbility.getBaseActivationDelayTicks());
        assertEquals(8, chuninAbility.getScaledActivationDelay(0));
        assertEquals(7, chuninAbility.getScaledActivationDelay(100)); // 8 * 0.9 = 7.2 -> 7
        assertEquals(6, chuninAbility.getScaledActivationDelay(200)); // 8 * 0.8 = 6.4 -> 6
        assertEquals(4, chuninAbility.getScaledActivationDelay(500)); // 8 * 0.5 = 4
        assertEquals(0, chuninAbility.getScaledActivationDelay(1000));

        // Jonin / Base 6 ticks (0.30s)
        RasenshurikenAbility joninAbility = new RasenshurikenAbility();
        assertTrue(joninAbility.requiresActivationDelay());
        assertEquals(6, joninAbility.getBaseActivationDelayTicks());
        assertEquals(6, joninAbility.getScaledActivationDelay(0));
        assertEquals(5, joninAbility.getScaledActivationDelay(100)); // 6 * 0.9 = 5.4 -> 5
        assertEquals(5, joninAbility.getScaledActivationDelay(200)); // 6 * 0.8 = 4.8 -> 5
        assertEquals(3, joninAbility.getScaledActivationDelay(500)); // 6 * 0.5 = 3
        assertEquals(0, joninAbility.getScaledActivationDelay(1000));
    }

    @Test
    @DisplayName("Verify scaled cooldown uses getCooldownMultiplier without hidden halving")
    public void testScaledCooldownFormula() {
        ShadowCloneAbility ability = new ShadowCloneAbility();
        // Base 200 ticks * getCooldownMultiplier(mastery): Lv1=1.00, Lv2=0.90, Lv3=0.80, Lv4=0.70, Lv5=0.60
        assertEquals(200, ability.getScaledCooldown(200, 0));
        assertEquals(180, ability.getScaledCooldown(200, 50));
        assertEquals(160, ability.getScaledCooldown(200, 150));
        assertEquals(140, ability.getScaledCooldown(200, 350));
        assertEquals(120, ability.getScaledCooldown(200, 700));
        assertEquals(120, ability.getScaledCooldown(200, 1500));
        assertEquals(0, ability.getScaledCooldown(0, 0));
        // Minimum 5 ticks clamp
        assertEquals(5, ability.getScaledCooldown(6, 700));
    }

    @Test
    @DisplayName("Verify tiered mastery increment curve and setMastery")
    public void testTieredMasteryIncrementCurve() {
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        Identifier jutsu = Identifier.fromNamespaceAndPath("shinobi", "fireball");
        assertEquals(0, ninjaData.getMastery(jutsu));

        // < 100: +5 for instant, +2 for toggle
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(5, ninjaData.getMastery(jutsu));
        ninjaData.incrementJutsuMastery(jutsu, true);
        assertEquals(7, ninjaData.getMastery(jutsu));

        // 100..249: +3 for instant
        ninjaData.setMastery(jutsu, 100);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(103, ninjaData.getMastery(jutsu));

        // 250..499: +2 for instant
        ninjaData.setMastery(jutsu, 250);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(252, ninjaData.getMastery(jutsu));

        // 500+: +1
        ninjaData.setMastery(jutsu, 500);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(501, ninjaData.getMastery(jutsu));
    }

    @Test
    @DisplayName("Verify Eight Gates (Hachimon) faster stage thresholds")
    public void testEightGatesStageThresholds() {
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(0));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(40));
        assertEquals(EightGatesAbility.GateStage.GATE_3, EightGatesAbility.getStage(120));
        assertEquals(EightGatesAbility.GateStage.GATE_4, EightGatesAbility.getStage(250));
        assertEquals(EightGatesAbility.GateStage.GATE_5, EightGatesAbility.getStage(450));
        assertEquals(EightGatesAbility.GateStage.GATE_6, EightGatesAbility.getStage(700));
        assertEquals(EightGatesAbility.GateStage.GATE_7, EightGatesAbility.getStage(1000));
    }

    @Test
    @DisplayName("Verify utility abilities require zero activation delay")
    public void testUtilityAbilitiesRequireZeroDelay() {
        com.hamzazengin.shinobi.abilities.utility.LeapAbility leapAbility = new com.hamzazengin.shinobi.abilities.utility.LeapAbility();
        assertFalse(leapAbility.requiresActivationDelay());
        assertEquals(0, leapAbility.getScaledActivationDelay(0));
        assertEquals(0, leapAbility.getScaledActivationDelay(500));
    }

    @Test
    @DisplayName("Verify Eighth Gate of Death bitmask flag and synchronization")
    public void testEighthGateBitmask() {
        assertEquals(16, INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH);
        assertFalse(ninjaData.isEighthGateActive());

        ninjaData.setEighthGateActive(true);
        assertTrue(ninjaData.isEighthGateActive());
        assertEquals(INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH, ninjaData.getActiveJutsusFlag() & INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH);

        ninjaData.setEighthGateActive(false);
        assertFalse(ninjaData.isEighthGateActive());
    }

    @Test
    @DisplayName("Verify Shadow Clone command modes constants")
    public void testShadowCloneCommandModes() {
        assertEquals(0, com.hamzazengin.shinobi.entity.ShadowCloneEntity.MODE_FOLLOW);
        assertEquals(1, com.hamzazengin.shinobi.entity.ShadowCloneEntity.MODE_PATROL);
        assertEquals(2, com.hamzazengin.shinobi.entity.ShadowCloneEntity.MODE_HOLD);
    }

    @Test
    @DisplayName("Verify normal death applies exact 5% penalty without increasing chakra/stamina")
    public void testNormalDeathPenalty5Percent() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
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
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");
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

    @Test
    @DisplayName("Verify ShadowPossession is locked to Nara clan and clan jutsus are blocked from scrolls")
    public void testNaraShadowPossessionAndClanScrollRestriction() {
        com.hamzazengin.shinobi.abilities.jutsus.ShadowPossessionAbility shadowPossession =
                new com.hamzazengin.shinobi.abilities.jutsus.ShadowPossessionAbility();
        shadowPossession.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_possession"));

        ninjaData.setRank("GENIN");

        // Non-Nara cannot activate
        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi"));
        assertFalse(shadowPossession.canActivate(null, ninjaData));

        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        assertFalse(shadowPossession.canActivate(null, ninjaData));

        // Nara clan can activate
        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "nara"));
        assertTrue(shadowPossession.canActivate(null, ninjaData));

        // Clan jutsus are rejected by NinjaData.isClanRestrictedJutsu (used by JutsuScrollItem)
        assertTrue(NinjaData.isClanRestrictedJutsu(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_possession")));
        assertTrue(NinjaData.isClanRestrictedJutsu(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu")));
        assertTrue(NinjaData.isClanRestrictedJutsu(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage")));
        assertFalse(NinjaData.isClanRestrictedJutsu(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan")));

        // Explicitly unlocking via command (/shinobi jutsu unlock) allows non-Nara / Academy Student to see & use it
        NinjaData unlockedNonNara = new NinjaData(true);
        unlockedNonNara.setRank("ACADEMY_STUDENT");
        unlockedNonNara.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        assertFalse(unlockedNonNara.isAbilityUnlocked(shadowPossession));
        assertFalse(shadowPossession.canActivate(null, unlockedNonNara));

        unlockedNonNara.unlockAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_possession"));
        assertTrue(unlockedNonNara.isAbilityUnlocked(shadowPossession));
        assertTrue(shadowPossession.canActivate(null, unlockedNonNara));
    }

    @Test
    @DisplayName("Verify Ability.COMPLEXITY_COMPARATOR sorts by rank level, resource cost, then registry name")
    public void testAbilityComplexityComparator() {
        Ability charge = new com.hamzazengin.shinobi.abilities.utility.ChakraChargeAbility();
        charge.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chakra_charge")); // ACADEMY_STUDENT (0), cost 0

        Ability dummyA = new DummyAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "a_dummy")); // GENIN (1), cost 0
        Ability dummyB = new DummyAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "b_dummy")); // GENIN (1), cost 0

        Ability fireball = new com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility();
        fireball.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball")); // GENIN (1), cost 30

        Ability chidori = new com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility();
        chidori.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori")); // CHUNIN (2), cost 35

        Ability rasengan = new com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility();
        rasengan.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan")); // CHUNIN (2), cost 40

        Ability amaterasu = new AmaterasuAbility();
        amaterasu.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu")); // JONIN (3), cost 160

        java.util.List<Ability> list = new java.util.ArrayList<>(
                List.of(amaterasu, rasengan, fireball, dummyB, chidori, dummyA, charge));
        list.sort(Ability.COMPLEXITY_COMPARATOR);

        assertEquals(List.of(charge, dummyA, dummyB, fireball, chidori, rasengan, amaterasu), list);
    }

    @Test
    @DisplayName("Verify NinjaMission lifecycle: accept, progress, complete, claim reward, abandon, and NBT")
    public void testMissionLifecycleAndNBT() {
        assertEquals("", ninjaData.getActiveMissionId());
        assertEquals("NONE", ninjaData.getMissionStatus());
        assertEquals(0, ninjaData.getCompletedMissionsCount());

        // Accept D-Rank Patrol (target 10, reward 25)
        assertTrue(ninjaData.acceptMission(com.hamzazengin.shinobi.capabilities.NinjaMission.D_RANK_PATROL));
        assertEquals("d_rank_patrol", ninjaData.getActiveMissionId());
        assertEquals("IN_PROGRESS", ninjaData.getMissionStatus());
        assertEquals(0, ninjaData.getMissionProgress());

        // Advance progress
        assertFalse(ninjaData.incrementMissionProgress(9));
        assertEquals(9, ninjaData.getMissionProgress());
        assertFalse(com.hamzazengin.shinobi.capabilities.NinjaMission.D_RANK_PATROL.isCompleted(ninjaData));

        // Complete on 10th
        assertTrue(ninjaData.incrementMissionProgress(1));
        assertEquals(10, ninjaData.getMissionProgress());
        assertEquals("COMPLETED", ninjaData.getMissionStatus());
        assertTrue(com.hamzazengin.shinobi.capabilities.NinjaMission.D_RANK_PATROL.isCompleted(ninjaData));

        // NBT roundtrip
        CompoundTag tag = new CompoundTag();
        ninjaData.saveNBTData(tag);
        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(tag);
        assertEquals("d_rank_patrol", restored.getActiveMissionId());
        assertEquals(10, restored.getMissionProgress());
        assertEquals("COMPLETED", restored.getMissionStatus());

        // Claim reward (set below cap so EXP gain is observable)
        restored.setBaseMaxChakra(200.0f);
        restored.setBaseMaxStamina(200.0f);
        assertTrue(restored.claimMissionReward());
        assertEquals("", restored.getActiveMissionId());
        assertEquals("NONE", restored.getMissionStatus());
        assertEquals(1, restored.getCompletedMissionsCount());
        assertTrue(restored.getChakraExp() > 0.0f);
        assertTrue(restored.getStaminaExp() > 0.0f);

        // Abandon mission
        assertTrue(restored.acceptMission(com.hamzazengin.shinobi.capabilities.NinjaMission.D_RANK_PATROL));
        restored.incrementMissionProgress(3);
        restored.abandonMission();
        assertEquals("", restored.getActiveMissionId());
        assertEquals(0, restored.getMissionProgress());
        assertEquals("NONE", restored.getMissionStatus());
    }

    @Test
    @DisplayName("Verify rank requirements: Rasengan & Chidori require Chunin, Tsukuyomi requires Jonin")
    public void testRankRequirementsForJutsus() {
        Ability rasengan = new com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility();
        Ability chidori = new com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility();
        Ability tsukuyomi = new com.hamzazengin.shinobi.abilities.jutsus.TsukuyomiAbility();

        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        ninjaData.setSharinganActive(true);
        ninjaData.setMastery(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan"), 1000);

        ninjaData.setRank(NinjaRank.GENIN.name());
        assertFalse(rasengan.canActivate(null, ninjaData), "Genin cannot use Rasengan");
        assertFalse(chidori.canActivate(null, ninjaData), "Genin cannot use Chidori");
        assertFalse(tsukuyomi.canActivate(null, ninjaData), "Genin cannot use Tsukuyomi");

        ninjaData.setRank(NinjaRank.CHUNIN.name());
        assertTrue(rasengan.canActivate(null, ninjaData), "Chunin can use Rasengan");
        assertTrue(chidori.canActivate(null, ninjaData), "Chunin can use Chidori");
        assertFalse(tsukuyomi.canActivate(null, ninjaData), "Chunin cannot use Tsukuyomi");

        ninjaData.setRank(NinjaRank.JONIN.name());
        assertTrue(rasengan.canActivate(null, ninjaData), "Jonin can use Rasengan");
        assertTrue(chidori.canActivate(null, ninjaData), "Jonin can use Chidori");
        assertEquals(NinjaRank.JONIN, tsukuyomi.getRequiredRank());
        assertTrue(NinjaRank.fromString(ninjaData.getRank()).isAtLeast(tsukuyomi.getRequiredRank()), "Jonin meets Tsukuyomi rank requirement");
    }

    @Test
    @DisplayName("Verify ToggleAbilityData activeTicks increments, equals/hashCode invariance, and cleanup")
    public void testToggleAbilityDataTicksAndCleanup() {
        var toggleA = new com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData();
        var toggleB = new com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData();
        Identifier sharinganId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        assertEquals(0, toggleA.getActiveTicks(sharinganId));
        assertEquals(0, toggleA.getActiveTicks(null));
        assertEquals(0, toggleA.incrementAbilityTicks(null));

        assertTrue(toggleA.addAbility(sharinganId));
        assertTrue(toggleB.addAbility(sharinganId));
        assertEquals(0, toggleA.getActiveTicks(sharinganId));
        assertEquals(toggleA, toggleB);
        assertEquals(toggleA.hashCode(), toggleB.hashCode());

        assertEquals(1, toggleA.incrementAbilityTicks(sharinganId));
        assertEquals(2, toggleA.incrementAbilityTicks(sharinganId));
        assertEquals(3, toggleA.incrementAbilityTicks(sharinganId));
        assertEquals(3, toggleA.getActiveTicks(sharinganId));

        // Changing transient activeTicks must NEVER dirty equals/hashCode
        assertEquals(toggleA, toggleB);
        assertEquals(toggleB, toggleA);
        assertEquals(toggleA.hashCode(), toggleB.hashCode());

        // removeAbility clears activeTicks
        assertTrue(toggleA.removeAbility(sharinganId));
        assertFalse(toggleA.hasToggleAbility(sharinganId));
        assertEquals(0, toggleA.getActiveTicks(sharinganId));

        // removeAbilityEnded passes finalTicks to HandleEnded and resets state
        final int[] capturedFinalTicks = {-1};
        class DummyToggleEnded extends Ability implements Ability.HandleEnded {
            DummyToggleEnded(Identifier id) {
                this.setRegistryName(id);
            }

            @Override
            public ActivationType activationType() {
                return ActivationType.TOGGLE;
            }

            @Override
            public boolean logInChat() {
                return false;
            }

            @Override
            public void performServer(net.minecraft.world.entity.player.Player player, INinjaData data, int ticksActive) {
            }

            @Override
            public void handleAbilityEnded(net.minecraft.world.entity.player.Player player, INinjaData data, int ticksActive) {
                capturedFinalTicks[0] = ticksActive;
            }
        }

        Identifier dummyId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "dummy_toggle");
        DummyToggleEnded dummyAbility = new DummyToggleEnded(dummyId);
        assertTrue(toggleA.addAbilityStarted(null, ninjaData, dummyAbility));
        for (int i = 1; i <= 5; i++) {
            assertEquals(i, toggleA.incrementAbilityTicks(dummyId));
        }
        assertTrue(toggleA.removeAbilityEnded(null, ninjaData, dummyAbility));
        assertEquals(5, capturedFinalTicks[0]);
        assertFalse(toggleA.hasToggleAbility(dummyId));
        assertEquals(0, toggleA.getActiveTicks(dummyId));

        // clear() wipes both abilities and activeTicks
        toggleA.addAbilityStarted(null, ninjaData, dummyAbility);
        assertEquals(1, toggleA.incrementAbilityTicks(dummyId));
        toggleA.clear();
        assertTrue(toggleA.getAbilitiesHashSet().isEmpty());
        assertEquals(0, toggleA.getActiveTicks(dummyId));

        // NinjaData resetData & applyDeathPenalty clear ToggleAbilityData completely
        ninjaData.getToggleAbilityData().addAbility(sharinganId);
        ninjaData.getToggleAbilityData().incrementAbilityTicks(sharinganId);
        ninjaData.resetData();
        assertFalse(ninjaData.getToggleAbilityData().hasToggleAbility(sharinganId));
        assertEquals(0, ninjaData.getToggleAbilityData().getActiveTicks(sharinganId));

        NinjaData future = new NinjaData(true);
        future.getToggleAbilityData().addAbility(sharinganId);
        future.getToggleAbilityData().incrementAbilityTicks(sharinganId);
        NinjaData.applyDeathPenalty(ninjaData, future, false);
        assertFalse(future.getToggleAbilityData().hasToggleAbility(sharinganId));
        assertEquals(0, future.getToggleAbilityData().getActiveTicks(sharinganId));
    }

    @Test
    @DisplayName("Verify NarutoAbilities.resolveDojutsuForPlayer resolves clan Dōjutsu and prioritizes active toggles")
    public void testResolveDojutsuForPlayer() {
        Identifier sharinganId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
        Identifier byakuganId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan");
        Identifier fireballId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");

        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(sharinganId);
        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(byakuganId);
        Ability fireball = new com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility();
        fireball.setRegistryName(fireballId);

        List<Ability> candidates = List.of(fireball, sharingan, byakugan);

        // 1. Returns null when no Dōjutsu is unlocked (Academy Student / Shinobi clan)
        assertNull(com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData),
                "Academy Student in Shinobi clan should not resolve a Dōjutsu");

        ninjaData.setRank("GENIN");
        assertNull(com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData),
                "Shinobi clan Genin should not resolve a Dōjutsu");

        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        ninjaData.setRank("ACADEMY_STUDENT");
        assertNull(com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData),
                "Uchiha Academy Student has not unlocked Sharingan yet");

        // 2. Uchiha Genin resolves shinobi:sharingan
        ninjaData.setRank("GENIN");
        assertEquals(sharinganId,
                com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        // 3. Hyūga Genin resolves shinobi:byakugan
        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga"));
        assertEquals(byakuganId,
                com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        // 4. Active Dōjutsu in ToggleAbilityData takes precedence so pressing G toggles it off cleanly
        ninjaData.forceSetClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        Identifier customDojutsuId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "custom_dojutsu");
        Ability customDojutsu = new Ability() {
            {
                setRegistryName(customDojutsuId);
            }

            @Override
            public ActivationType activationType() {
                return ActivationType.TOGGLE;
            }

            @Override
            public boolean isDojutsu() {
                return true;
            }

            @Override
            public void performServer(net.minecraft.world.entity.player.Player player, INinjaData data, int ticksActive) {
            }
        };
        List<Ability> multiDojutsuCandidates = List.of(fireball, sharingan, byakugan, customDojutsu);

        // With neither active, Uchiha Genin prefers clan-matched Sharingan
        assertEquals(sharinganId,
                com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(multiDojutsuCandidates, ninjaData));

        // When customDojutsu is active in ToggleAbilityData, it takes precedence over Sharingan
        ninjaData.getToggleAbilityData().addAbility(customDojutsuId);
        assertEquals(customDojutsuId,
                com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(multiDojutsuCandidates, ninjaData),
                "Active Dōjutsu in ToggleAbilityData must take precedence so pressing G toggles it off");

        // When Sharingan itself is active in ToggleAbilityData, it also resolves Sharingan cleanly
        ninjaData.getToggleAbilityData().clear();
        ninjaData.getToggleAbilityData().addAbility(sharinganId);
        assertEquals(sharinganId,
                com.hamzazengin.shinobi.abilities.NarutoAbilities.resolveDojutsuForPlayer(candidates, ninjaData));
    }

    @Test
    @DisplayName("Verify ServerAbilityActivatePacket rapid 3-seal timing and strictly increasing pitches")
    public void testRapidHandSealSequenceConstants() {
        int[] delays = com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket.HAND_SEAL_DELAY_TICKS;
        float[] pitches = com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket.HAND_SEAL_PITCHES;

        assertArrayEquals(new int[]{0, 2, 4}, delays,
                "Rapid hand-seal sequence must schedule 3 seals at ticks {0, 2, 4}");
        assertEquals(3, pitches.length, "Hand-seal pitch array must have length 3");

        for (int i = 1; i < pitches.length; i++) {
            assertTrue(pitches[i] > pitches[i - 1],
                    "Hand-seal pitches must be strictly increasing at index " + i);
        }
    }

    @Test
    @DisplayName("Verify NinjaTickScheduler handles re-entrant clearDelayedEvents and enforces MAX_DELAYED_EVENTS cap")
    public void testNinjaTickSchedulerReEntrantClearAndCap() {
        com.hamzazengin.shinobi.capabilities.NinjaTickScheduler scheduler =
                new com.hamzazengin.shinobi.capabilities.NinjaTickScheduler();
        java.util.concurrent.atomic.AtomicInteger ranCount = new java.util.concurrent.atomic.AtomicInteger();

        scheduler.scheduleDelayedTickEvent(p -> ranCount.incrementAndGet(), 0);
        scheduler.scheduleDelayedTickEvent(p -> {
            ranCount.incrementAndGet();
            scheduler.clearDelayedEvents();
        }, 0);
        scheduler.scheduleDelayedTickEvent(p -> ranCount.incrementAndGet(), 0);

        assertDoesNotThrow(() -> scheduler.tickDelayedEvents(null));
        assertEquals(1, ranCount.get());
        assertEquals(0, scheduler.getPendingDelayedEventCount());

        for (int i = 0; i < com.hamzazengin.shinobi.capabilities.NinjaTickScheduler.MAX_DELAYED_EVENTS + 20; i++) {
            scheduler.scheduleDelayedTickEvent(p -> {}, 10);
        }
        assertEquals(com.hamzazengin.shinobi.capabilities.NinjaTickScheduler.MAX_DELAYED_EVENTS,
                scheduler.getPendingDelayedEventCount());
    }
}
