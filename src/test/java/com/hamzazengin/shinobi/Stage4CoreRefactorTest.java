package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.events.PlayerEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering Stage 4A core monolith refactoring across {@link PlayerEvents},
 * {@link WaterWalkAbility}, and {@link ShadowCloneEntity} public facades and extracted helpers.
 */
class Stage4CoreRefactorTest {

    @Test
    @DisplayName("PlayerEvents facade preserves equipment, world-tick, and combat helper behavior")
    void testPlayerEventsDelegatedPureHelpers() {
        assertEquals(0.019D, PlayerEvents.computeArmorMovementAttributeDelta(0.04F, 0.15F, true), 1.0E-6D);
        assertEquals(0.004D, PlayerEvents.computeArmorMovementAttributeDelta(0.04F, 0.15F, false), 1.0E-6D);
        assertEquals(5.0F, PlayerEvents.applyKnockbackResistance(10.0F, 0.5F), 1.0E-5F);
        assertEquals(1.5F, PlayerEvents.applyKnockbackResistance(10.0F, 1.0F), 1.0E-5F);
        assertEquals(1.0D, PlayerEvents.applyArmorFallReduction(10.0D, 1.0F), 1.0E-6D);
        assertEquals(10.0D, PlayerEvents.applyRankFallDistanceReduction(10.0D, NinjaRank.ACADEMY_STUDENT), 1.0E-6D);
        assertEquals(4.5D, PlayerEvents.applyRankFallDistanceReduction(10.0D, NinjaRank.KAGE), 1.0E-6D);

        assertEquals(11.2F, PlayerEvents.applySageCloakDamageMultiplier(10.0F, true), 1.0E-4F);
        assertEquals(17.0F, PlayerEvents.applyWarringStatesReduction(20.0F, true, true), 1.0E-4F);
        assertEquals(8.0F, PlayerEvents.applyDeclarativeJutsuDamageReduction(20.0F, 0.85F), 1.0E-4F);
        assertEquals(17.0F, PlayerEvents.applyVillageArmorDamageReduction(
                20.0F, ChakraElement.WIND, false, false, false, false, false, false, true), 1.0E-4F);

        Identifier kaguya = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "kaguya");
        assertTrue(PlayerEvents.isKaguyaDamageBoosted(kaguya, true, ""));
        assertTrue(PlayerEvents.isKaguyaDamageBoosted(kaguya, false, ShinobiMod.MOD_ID + ":bone_dance"));
        assertFalse(PlayerEvents.isKaguyaDamageBoosted(kaguya, false, "fireball"));

        String first = PlayerEvents.markStructureVisited("", 123L);
        assertEquals("123", first);
        assertNull(PlayerEvents.markStructureVisited(first, 123L));
        assertEquals("123,456", PlayerEvents.markStructureVisited(first, 456L));

        UUID attacker = UUID.randomUUID();
        NinjaData victim = new NinjaData(true);
        victim.setChakra(10.0F);
        try {
            assertEquals(6.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 100L), 1.0E-4F);
            assertEquals(0.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 110L), 1.0E-4F);
            assertEquals(4.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 140L), 1.0E-4F);
        } finally {
            PlayerEvents.clearAllPlayerCaches();
        }
    }

    @Test
    @DisplayName("WaterWalkAbility state tracker maintains strict client/server isolation and cleanup")
    void testWaterWalkStateIsolationAndCleanup() {
        UUID playerId = UUID.randomUUID();
        try {
            assertEquals(1, WaterWalkAbility.updateShiftHoldTicks(playerId, true, true));
            assertEquals(0, WaterWalkAbility.getShiftHoldTicks(playerId, false));
            assertEquals(1, WaterWalkAbility.updateShiftHoldTicks(playerId, true, false));
            assertEquals(2, WaterWalkAbility.updateShiftHoldTicks(playerId, true, true));

            WaterWalkAbility.recordWallDetach(playerId, 50L, true);
            assertTrue(WaterWalkAbility.isOnWallDetachCooldown(playerId, 50L, true));
            assertFalse(WaterWalkAbility.isOnWallDetachCooldown(playerId, 50L, false));
            assertFalse(WaterWalkAbility.isOnWallDetachCooldown(playerId, 50L + WaterWalkAbility.WALL_DETACH_COOLDOWN_TICKS, true));

            WaterWalkAbility.recordWallChakraConsumption(playerId, 100L);
            assertTrue(WaterWalkAbility.hasRecentWallChakraConsumption(playerId, 102L));
            assertFalse(WaterWalkAbility.hasRecentWallChakraConsumption(playerId, 103L));

            WaterWalkAbility.recordWallJump(playerId, 200L);
            assertFalse(WaterWalkAbility.canWallJump(playerId, 205L, WaterWalkAbility.WALL_JUMP_STAMINA_COST));
            assertTrue(WaterWalkAbility.canWallJump(playerId, 210L, WaterWalkAbility.WALL_JUMP_STAMINA_COST));

            WaterWalkAbility.clearAllClientState();
            assertEquals(0, WaterWalkAbility.getShiftHoldTicks(playerId, true));
            assertEquals(1, WaterWalkAbility.getShiftHoldTicks(playerId, false));
        } finally {
            WaterWalkAbility.clearWallJumpState(playerId);
        }
    }

    @Test
    @DisplayName("WaterWalkAbility wall and water surface physics helpers preserve exact contracts")
    void testWaterWalkAndWallPhysicsContracts() {
        assertEquals(64.0D, WaterWalkAbility.computeSurfaceSnapY(63.4D, 64.0D), 1.0E-6D);
        assertEquals(63.0D, WaterWalkAbility.computeSurfaceSnapY(63.0D, 64.0D), 1.0E-6D);
        assertTrue(WaterWalkAbility.isIntentionalWaterDive(true, WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS));
        assertFalse(WaterWalkAbility.isIntentionalWaterDive(true, WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS - 1));

        Vec3 wallNormal = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 lookIntoWall = new Vec3(0.0D, 0.0D, -1.0D);
        assertEquals(Vec3.ZERO, WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 0.0F, 0.0F, 0.0F, 0.24D));
        Vec3 climbUp = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 1.0F, 0.0F, 0.0F, 0.24D);
        assertTrue(climbUp.y > 0.20D && climbUp.z < 0.0D);
        assertTrue(WaterWalkAbility.shouldLedgeVault(true, false, 0.1D, 1.0F));
        assertFalse(WaterWalkAbility.shouldLedgeVault(true, true, 0.1D, 1.0F));
        assertTrue(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, true, false, true));
        assertFalse(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, true, false, false));
    }

    @Test
    @DisplayName("ShadowCloneEntity heritage and combat helpers preserve ability parsing and damage math")
    void testShadowCloneHeritageAndCombatContracts() {
        NinjaData data = new NinjaData(true);
        data.setSharinganActive(true);
        data.setSageModeActive(true);
        Set<String> ids = ShadowCloneEntity.collectActiveAbilityIds(data);
        assertTrue(ids.contains(ShinobiMod.MOD_ID + ":sharingan"));
        assertTrue(ids.contains(ShinobiMod.MOD_ID + ":sage_mode"));

        Set<String> parsed = ShadowCloneEntity.parseActiveAbilities(
                ShinobiMod.MOD_ID + ":sharingan," + ShinobiMod.MOD_ID + ":armored_susanoo");
        assertTrue(parsed.contains("sharingan"));
        assertTrue(parsed.contains(ShinobiMod.MOD_ID + ":sharingan"));
        assertTrue(parsed.contains("armored_susanoo"));
        assertTrue(ShadowCloneEntity.parseActiveAbilities("").isEmpty());

        assertEquals(0.0F, ShadowCloneEntity.computeIncomingCloneDamage(-5.0F, true, true), 1.0E-5F);
        assertEquals(4.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, true, true), 1.0E-5F);
        assertEquals(6.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, true, false), 1.0E-5F);
        assertEquals(10.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, false, false), 1.0E-5F);

        assertEquals(SageModeHelper.STAGE_3_DAMAGE_MULTIPLIER * ShadowCloneEntity.ARMORED_SUSANOO_MELEE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(3, true), 1.0E-5F);
        assertEquals(SageModeHelper.STAGE_2_DAMAGE_MULTIPLIER * ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneJutsuDamageMultiplier(2, true), 1.0E-5F);
    }
}
