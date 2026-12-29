package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.FourVioletFlamesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinobi v1.4.0 Phase 2 Kage jutsus:
 * Senju {@code wood_golem} and Uzumaki {@code four_violet_flames}.
 */
class KageJutsuPhase2Test {

    private static final Identifier SENJU_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju");
    private static final Identifier UZUMAKI_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uzumaki");
    private static final Identifier UCHIHA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
    private static final Identifier WOOD_GOLEM_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wood_golem");
    private static final Identifier FOUR_VIOLET_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "four_violet_flames");

    @Test
    void woodGolemStatsTankinessSustainCooldownAndMutualExclusion() {
        WoodGolemAbility ability = new WoodGolemAbility();
        ability.setRegistryName(WOOD_GOLEM_ID);

        assertEquals(Ability.ActivationType.TOGGLE, ability.activationType());
        assertEquals(NinjaRank.KAGE, ability.getDefaultRequiredRank());
        assertEquals("senju", ability.getRequiredClanPath());
        assertEquals(135.0F, ability.getDefaultChakraCost(), 0.001F);
        assertEquals(15.0F, ability.getDefaultStaminaCost(), 0.001F);
        assertEquals(1.35F, ability.getSustainedChakraCost(null), 0.001F);
        assertEquals(480, ability.getDefaultCooldown());
        assertEquals(14.0F, ability.getDefaultDamage(), 0.001F);

        // +20% Kage mitigation & +6.5 direct melee bonus
        assertEquals(40.0F, WoodGolemAbility.applyIncomingDamageMitigation(50.0F, true), 0.001F);
        assertEquals(50.0F, WoodGolemAbility.applyIncomingDamageMitigation(50.0F, false), 0.001F);
        assertEquals(16.5F, WoodGolemAbility.applyMeleeBonus(10.0F, true, true), 0.001F);
        assertEquals(10.0F, WoodGolemAbility.applyMeleeBonus(10.0F, true, false), 0.001F);

        // 25-tick melee sustain heal cooldown prevents autoclicker spam
        assertTrue(WoodGolemAbility.canTriggerMeleeHeal(null, 100L));
        assertFalse(WoodGolemAbility.canTriggerMeleeHeal(100L, 124L));
        assertTrue(WoodGolemAbility.canTriggerMeleeHeal(100L, 125L));

        // Mutual exclusion with Susanoo shell toggles
        assertTrue(WoodGolemAbility.isConflictingShellToggle(WoodGolemAbility.ARMORED_SUSANOO_ID));
        assertTrue(WoodGolemAbility.isConflictingShellToggle(WoodGolemAbility.SUSANOO_RIBCAGE_ID));
        assertFalse(WoodGolemAbility.isConflictingShellToggle(FOUR_VIOLET_ID));
    }

    @Test
    void woodGolemUnlockPrerequisites() {
        WoodGolemAbility ability = new WoodGolemAbility();
        ability.setRegistryName(WOOD_GOLEM_ID);

        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(WOOD_GOLEM_ID));
        assertEquals("senju", JutsuUnlockRules.getEffectiveRequiredClanPath(ability, WOOD_GOLEM_ID));

        NinjaData data = new NinjaData();
        data.setClan(SENJU_CLAN);
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(WoodGolemAbility.DEEP_FOREST_ID, 150);
        data.setMastery(WoodGolemAbility.WOOD_PRISON_ID, 149);
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(WoodGolemAbility.WOOD_PRISON_ID, 150);
        assertTrue(ability.meetsPrerequisites(data));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, WOOD_GOLEM_ID));

        data.setClan(UCHIHA_CLAN);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, WOOD_GOLEM_ID));
    }

    @Test
    void fourVioletFlamesThreeStageDamageAndBidirectionalBarrier() {
        assertEquals(56.0F, FourVioletFlamesAbility.computeTotalBaseDamage(), 0.001F);
        assertEquals(56.0F, FourVioletFlamesAbility.BASE_DAMAGE, 0.001F);
        assertEquals(140.0F, FourVioletFlamesAbility.CHAKRA_COST, 0.001F);
        assertEquals(520, FourVioletFlamesAbility.COOLDOWN_TICKS);
        assertEquals(200, FourVioletFlamesAbility.DURATION_TICKS);
        assertEquals(1.60F, FourVioletFlamesAbility.ALLY_CHAKRA_REGEN_MULTIPLIER, 0.001F);

        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        assertTrue(FourVioletFlamesAbility.isInsideCage(center, new Vec3(0.0D, 65.0D, 0.0D)));
        assertFalse(FourVioletFlamesAbility.isInsideCage(center, new Vec3(10.0D, 65.0D, 0.0D)));

        // Wall band checks & bidirectional bounce direction
        Vec3 insideWall = new Vec3(7.5D, 65.0D, 0.0D);
        Vec3 outsideWall = new Vec3(8.5D, 65.0D, 0.0D);
        assertTrue(FourVioletFlamesAbility.isTouchingWallBand(center, insideWall));
        assertTrue(FourVioletFlamesAbility.isTouchingWallBand(center, outsideWall));
        assertTrue(FourVioletFlamesAbility.computeWallBounceVelocity(center, insideWall).x < 0.0D,
                "Enemy pushing out from inside must bounce inward");
        assertTrue(FourVioletFlamesAbility.computeWallBounceVelocity(center, outsideWall).x > 0.0D,
                "Enemy pushing in from outside must bounce outward");
    }

    @Test
    void fourVioletFlamesUnlockPrerequisites() {
        FourVioletFlamesAbility ability = new FourVioletFlamesAbility();
        ability.setRegistryName(FOUR_VIOLET_ID);

        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(FOUR_VIOLET_ID));
        assertEquals("uzumaki", JutsuUnlockRules.getEffectiveRequiredClanPath(ability, FOUR_VIOLET_ID));

        NinjaData data = new NinjaData();
        data.setClan(UZUMAKI_CLAN);
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(FourVioletFlamesAbility.ADAMANTINE_CHAINS_ID, 150);
        data.setMastery(FourVioletFlamesAbility.CHAKRA_TRANSFER_ID, 149);
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(FourVioletFlamesAbility.CHAKRA_TRANSFER_ID, 150);
        assertTrue(ability.meetsPrerequisites(data));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, FOUR_VIOLET_ID));

        data.setClan(SENJU_CLAN);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, FOUR_VIOLET_ID));
    }

    @Test
    void handSealRhythmsAndAnimationCurvesAreValid() {
        var golemSpec = HandSealRhythmProfile.resolve(
                "wood_golem", Ability.ActivationType.TOGGLE, NinjaRank.KAGE, ChakraElement.NONE, false, false);
        var cageSpec = HandSealRhythmProfile.resolve(
                "four_violet_flames", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);

        assertEquals(3, golemSpec.beatCount());
        assertEquals(3, cageSpec.beatCount());

        // 3-phase barrier animation curve
        assertEquals(0.0F, FourVioletFlamesModel.computeDeployFactor(0.0F), 0.001F);
        assertEquals(1.0F, FourVioletFlamesModel.computeDeployFactor(0.50F), 0.001F);
        assertEquals(0.0F, FourVioletFlamesModel.computeDeployFactor(1.0F), 0.001F);
        assertEquals(0.0F, FourVioletFlamesModel.computeFinaleGlow(0.50F), 0.001F);
        assertEquals(1.0F, FourVioletFlamesModel.computeFinaleGlow(1.0F), 0.001F);
    }
}
