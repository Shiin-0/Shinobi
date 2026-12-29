package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.DummyAbility;
import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.id;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NinjaData} jutsu unlocks, active jutsu bitmask,
 * 8-slot loadout, mastery tracking, toggle data safety, and tick scheduling.
 */
public class NinjaJutsuLogicTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify jutsu unlock tracking and persistence format")
    public void testJutsuUnlocks() {
        Identifier fireball = id("fireball");
        Identifier chidori = id("chidori");

        assertFalse(ninjaData.getUnlockedAbilities().contains(fireball));
        assertFalse(ninjaData.getUnlockedAbilities().contains(chidori));

        ninjaData.unlockAbility(fireball);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));
        assertFalse(ninjaData.getUnlockedAbilities().contains(chidori));

        ninjaData.unlockAbility(chidori);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));
        assertTrue(ninjaData.getUnlockedAbilities().contains(chidori));

        ninjaData.unlockAbility(fireball);
        assertTrue(ninjaData.getUnlockedAbilities().contains(fireball));

        ninjaData.lockAbility(fireball);
        assertFalse(ninjaData.getUnlockedAbilities().contains(fireball));
        assertTrue(ninjaData.getUnlockedAbilities().contains(chidori));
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
        assertEquals(1, INinjaData.JUTSU_FLAG_SHARINGAN);
        assertEquals(2, INinjaData.JUTSU_FLAG_BYAKUGAN);
        assertEquals(4, INinjaData.JUTSU_FLAG_EIGHT_GATES);
        assertEquals(8, INinjaData.JUTSU_FLAG_WATER_WALK);

        ninjaData.setSharinganActive(true);
        assertTrue(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isJutsuActive(INinjaData.JUTSU_FLAG_SHARINGAN));
        assertEquals(1, ninjaData.getActiveJutsusFlag());

        assertFalse(ninjaData.isByakuganActive());
        assertFalse(ninjaData.isEightGatesActive());
        assertFalse(ninjaData.isWaterWalkActive());

        ninjaData.setEightGatesActive(true);
        assertTrue(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isEightGatesActive());
        assertEquals(1 | 4, ninjaData.getActiveJutsusFlag());

        ninjaData.setWaterWalkActive(true);
        assertTrue(ninjaData.isWaterWalkActive());
        assertEquals(1 | 4 | 8, ninjaData.getActiveJutsusFlag());

        ninjaData.setSharinganActive(false);
        assertFalse(ninjaData.isSharinganActive());
        assertTrue(ninjaData.isEightGatesActive());
        assertTrue(ninjaData.isWaterWalkActive());
        assertEquals(4 | 8, ninjaData.getActiveJutsusFlag());

        ninjaData.setByakuganActive(true);
        assertTrue(ninjaData.isByakuganActive());
        assertEquals(2 | 4 | 8, ninjaData.getActiveJutsusFlag());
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
    @DisplayName("Verify Eighth Gate of Death bitmask flag and synchronization")
    public void testEighthGateBitmask() {
        assertEquals(16, INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH);
        assertFalse(ninjaData.isEighthGateActive());

        ninjaData.setEighthGateActive(true);
        assertTrue(ninjaData.isEighthGateActive());
        assertEquals(INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH,
                ninjaData.getActiveJutsusFlag() & INinjaData.JUTSU_FLAG_EIGHT_GATES_DEATH);

        ninjaData.setEighthGateActive(false);
        assertFalse(ninjaData.isEighthGateActive());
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
        Identifier fireball = id("fireball");
        Identifier chidori = id("chidori");

        ninjaData.setEquippedJutsu(0, fireball);
        ninjaData.setEquippedJutsu(7, chidori);
        assertEquals(fireball, ninjaData.getEquippedJutsu(0));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        ninjaData.setEquippedJutsu(3, fireball);
        assertNull(ninjaData.getEquippedJutsu(0), "Old slot should be cleared when jutsu moves");
        assertEquals(fireball, ninjaData.getEquippedJutsu(3));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        ninjaData.setEquippedJutsu(3, null);
        assertNull(ninjaData.getEquippedJutsu(3));
        assertEquals(chidori, ninjaData.getEquippedJutsu(7));

        ninjaData.setEquippedJutsu(-1, fireball);
        ninjaData.setEquippedJutsu(8, fireball);
        assertNull(ninjaData.getEquippedJutsu(-1));
        assertNull(ninjaData.getEquippedJutsu(8));
    }

    @Test
    @DisplayName("Verify selected jutsu slot clamping and getSelectedJutsuId resolution")
    public void testLoadoutSelectedSlotClamping() {
        Identifier rasengan = id("rasengan");
        Identifier shadowClone = id("shadow_clone");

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
        Identifier fireball = id("fireball");
        Identifier chidori = id("chidori");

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
        Identifier fireball = id("fireball");
        Identifier rasengan = id("rasengan");
        Identifier amaterasu = id("amaterasu");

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
    @DisplayName("Verify getToggleAbilityData is null-safe and self-healing")
    public void testToggleAbilityDataNullSafety() {
        assertNotNull(ninjaData.getToggleAbilityData(), "Initial ToggleAbilityData should not be null");

        try {
            Field fieldsRef = NinjaData.class.getDeclaredField("fields");
            fieldsRef.setAccessible(true);
            Object syncedFields = fieldsRef.get(ninjaData);
            Field toggleField = syncedFields.getClass().getDeclaredField("toggleAbilityData");
            toggleField.setAccessible(true);
            toggleField.set(syncedFields, null);
        } catch (Exception e) {
            fail("Reflection failed: " + e.getMessage());
        }

        assertNotNull(ninjaData.getToggleAbilityData(), "getToggleAbilityData should self-heal when field is null");
        assertNotNull(ninjaData.getToggleAbilityData().getAbilitiesSnapshot());
        assertEquals(0, ninjaData.getToggleAbilityData().getAbilitiesSnapshot().size());
    }

    @Test
    @DisplayName("Verify jutsu mastery tracking, incrementing, and map retrieval")
    public void testJutsuMasteryTracking() {
        Identifier rasengan = id("rasengan");
        Identifier chidori = id("chidori");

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
        Identifier rasengan = id("rasengan");
        Identifier fireball = id("fireball");

        ninjaData.addMastery(rasengan, 150);
        ninjaData.addMastery(fireball, 30);

        CompoundTag compound = new CompoundTag();
        ninjaData.saveNBTData(compound);

        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(compound);

        assertEquals(150, restored.getMastery(rasengan));
        assertEquals(30, restored.getMastery(fireball));
        assertEquals(2, restored.getJutsuMasteryMap().size());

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
        Identifier rasengan = id("rasengan");
        ninjaData.addMastery(rasengan, 120);
        assertEquals(120, ninjaData.getMastery(rasengan));

        ninjaData.resetData();
        assertEquals(0, ninjaData.getMastery(rasengan));
        assertTrue(ninjaData.getJutsuMasteryMap().isEmpty());
    }

    @Test
    @DisplayName("Verify Ability perform() and performServer() increment jutsu mastery dynamically (+3/+2/+1)")
    public void testAbilityPerformIncrementsMastery() {
        ninjaData.setClan(id("uchiha"));
        Identifier testJutsu = id("test_jutsu");
        DummyAbility ability = new DummyAbility(testJutsu);

        assertEquals(0, ninjaData.getMastery(testJutsu));
        assertFalse(ability.executed);

        ability.perform(null, ninjaData);
        assertTrue(ability.executed);
        assertEquals(5, ninjaData.getMastery(testJutsu), "Successful perform() below 100 should grant +5 mastery");

        ability.perform(null, ninjaData, 10);
        assertEquals(10, ninjaData.getMastery(testJutsu), "Second perform() below 100 should grant another +5 mastery");

        ability.performServer(null, ninjaData);
        assertEquals(15, ninjaData.getMastery(testJutsu), "performServer() should route to perform() and grant +5 mastery");

        ninjaData.addMastery(testJutsu, 150);
        ability.perform(null, ninjaData);
        assertEquals(168, ninjaData.getMastery(testJutsu), "Perform() between 100 and 250 should grant +3 mastery");

        ninjaData.addMastery(testJutsu, 200);
        ability.perform(null, ninjaData);
        assertEquals(370, ninjaData.getMastery(testJutsu), "Perform() between 250 and 500 should grant +2 mastery");
    }

    @Test
    @DisplayName("Verify ToggleAbilityData activeTicks increments, equals/hashCode invariance, and cleanup")
    public void testToggleAbilityDataTicksAndCleanup() {
        ToggleAbilityData toggleA = new ToggleAbilityData();
        ToggleAbilityData toggleB = new ToggleAbilityData();
        Identifier sharinganId = id("sharingan");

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

        assertEquals(toggleA, toggleB);
        assertEquals(toggleB, toggleA);
        assertEquals(toggleA.hashCode(), toggleB.hashCode());

        assertTrue(toggleA.removeAbility(sharinganId));
        assertFalse(toggleA.hasToggleAbility(sharinganId));
        assertEquals(0, toggleA.getActiveTicks(sharinganId));

        final int[] capturedFinalTicks = {-1};
        class DummyToggleEnded extends Ability implements Ability.HandleEnded {
            DummyToggleEnded(Identifier abilityId) {
                this.setRegistryName(abilityId);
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
            public void performServer(Player player, INinjaData data, int ticksActive) {
            }

            @Override
            public void handleAbilityEnded(Player player, INinjaData data, int ticksActive) {
                capturedFinalTicks[0] = ticksActive;
            }
        }

        Identifier dummyId = id("dummy_toggle");
        DummyToggleEnded dummyAbility = new DummyToggleEnded(dummyId);
        assertTrue(toggleA.addAbilityStarted(null, ninjaData, dummyAbility));
        for (int i = 1; i <= 5; i++) {
            assertEquals(i, toggleA.incrementAbilityTicks(dummyId));
        }
        assertTrue(toggleA.removeAbilityEnded(null, ninjaData, dummyAbility));
        assertEquals(5, capturedFinalTicks[0]);
        assertFalse(toggleA.hasToggleAbility(dummyId));
        assertEquals(0, toggleA.getActiveTicks(dummyId));

        toggleA.addAbilityStarted(null, ninjaData, dummyAbility);
        assertEquals(1, toggleA.incrementAbilityTicks(dummyId));
        toggleA.clear();
        assertTrue(toggleA.getAbilitiesHashSet().isEmpty());
        assertEquals(0, toggleA.getActiveTicks(dummyId));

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
    @DisplayName("Verify NinjaTickScheduler handles re-entrant clearDelayedEvents and enforces MAX_DELAYED_EVENTS cap")
    public void testNinjaTickSchedulerReEntrantClearAndCap() {
        NinjaTickScheduler scheduler = new NinjaTickScheduler();
        AtomicInteger ranCount = new AtomicInteger();

        scheduler.scheduleDelayedTickEvent(p -> ranCount.incrementAndGet(), 0);
        scheduler.scheduleDelayedTickEvent(p -> {
            ranCount.incrementAndGet();
            scheduler.clearDelayedEvents();
        }, 0);
        scheduler.scheduleDelayedTickEvent(p -> ranCount.incrementAndGet(), 0);

        assertDoesNotThrow(() -> scheduler.tickDelayedEvents(null));
        assertEquals(2, ranCount.get());
        assertEquals(0, scheduler.getPendingDelayedEventCount());

        for (int i = 0; i < NinjaTickScheduler.MAX_DELAYED_EVENTS + 20; i++) {
            scheduler.scheduleDelayedTickEvent(p -> {}, 10);
        }
        assertEquals(NinjaTickScheduler.MAX_DELAYED_EVENTS, scheduler.getPendingDelayedEventCount());
    }
}
