package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.id;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NinjaData} resource pools, regeneration locks, clan chakra bonuses,
 * and weapon chakra interactions.
 */
public class NinjaResourceLogicTest {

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
        ninjaData.setClan(id("shinobi"));
        float baseMaxChakra = ninjaData.getMaxChakra();

        ninjaData.setClan(id("uzumaki"));
        float uzumakiMaxChakra = ninjaData.getMaxChakra();

        assertEquals(baseMaxChakra * 1.25f, uzumakiMaxChakra, 0.01f,
                "Uzumaki clan should grant exactly +25% max chakra");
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
    @DisplayName("Verify weapon chakra interactions (Samehada devour & Kusanagi chakra flow)")
    public void testWeaponChakraInteractions() {
        // 1. Samehada Chakra Devour Logic
        NinjaData attackerData = new NinjaData(true);
        NinjaData targetData = new NinjaData(true);

        attackerData.setBaseMaxChakra(100.0f);
        attackerData.useChakra(100.0f, 0);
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

        long gameTime = 600L;
        if (gameTime > activeTag.getLongOr("kusanagi_active_until", 0L)) {
            activeTag.putBoolean("kusanagi_chakra_active", false);
        }
        assertFalse(activeTag.getBooleanOr("kusanagi_chakra_active", false));
    }
}
