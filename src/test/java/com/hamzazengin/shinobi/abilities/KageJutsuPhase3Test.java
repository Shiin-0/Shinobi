package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.GuidingThunderAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel;
import com.hamzazengin.shinobi.client.model.jutsu.GuidingThunderModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinobi v1.4.0 Phase 3 Kage jutsus:
 * Kaguya {@code bracken_dance} and Wandering Shinobi {@code guiding_thunder}.
 */
class KageJutsuPhase3Test {

    private static final Identifier BRACKEN_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bracken_dance");
    private static final Identifier GUIDING_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "guiding_thunder");

    @Test
    void brackenDanceStatsAndDamageBreakdown() {
        BrackenDanceAbility ability = new BrackenDanceAbility();
        assertEquals(Ability.ActivationType.INSTANT, ability.activationType());
        assertEquals(NinjaRank.KAGE, ability.getDefaultRequiredRank());
        assertEquals("kaguya", ability.getRequiredClanPath());
        assertEquals(135.0F, ability.getDefaultChakraCost(), 0.001F);
        assertEquals(20.0F, ability.getDefaultStaminaCost(), 0.001F);
        assertEquals(460, ability.getDefaultCooldown());
        assertEquals(58.0F, ability.getDefaultDamage(), 0.001F);
        assertEquals(58.0F, BrackenDanceAbility.computeTotalBaseDamage(), 0.001F);
        assertEquals(5, BrackenDanceAbility.PULSE_COUNT);
        assertEquals(22.0F + 5 * 4.5F + 13.5F, BrackenDanceAbility.computeTotalBaseDamage(), 0.001F);
    }

    @Test
    void brackenDanceGeometryAndBoneSynergy() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        assertTrue(BrackenDanceAbility.isInsideForest(center, new Vec3(6.0D, 65.0D, 6.0D)));
        assertFalse(BrackenDanceAbility.isInsideForest(center, new Vec3(9.5D, 65.0D, 0.0D)));
        assertEquals(15.0F, BrackenDanceAbility.applyBoneMeleeSynergyBonus(10.0F, true, true), 0.001F);
        assertEquals(10.0F, BrackenDanceAbility.applyBoneMeleeSynergyBonus(10.0F, false, true), 0.001F);
        assertEquals(10.0F, BrackenDanceAbility.applyBoneMeleeSynergyBonus(10.0F, true, false), 0.001F);
    }

    @Test
    void brackenDanceUnlockRulesRequireKaguyaKageAndPrerequisites() {
        BrackenDanceAbility ability = new BrackenDanceAbility();
        ability.setRegistryName(BRACKEN_ID);

        NinjaData data = new NinjaData();
        data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "kaguya"));
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, BRACKEN_ID));

        data.setMastery(BrackenDanceAbility.BONE_DANCE_ID, 150);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, BRACKEN_ID));

        data.setMastery(BrackenDanceAbility.DIGITAL_SHRAPNEL_ID, 150);
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, BRACKEN_ID));

        data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, BRACKEN_ID));
    }

    @Test
    void guidingThunderStatsAndAbsorbScaling() {
        GuidingThunderAbility ability = new GuidingThunderAbility();
        assertEquals(Ability.ActivationType.INSTANT, ability.activationType());
        assertEquals(NinjaRank.KAGE, ability.getDefaultRequiredRank());
        assertEquals("shinobi", ability.getRequiredClanPath());
        assertEquals(125.0F, ability.getDefaultChakraCost(), 0.001F);
        assertEquals(15.0F, ability.getDefaultStaminaCost(), 0.001F);
        assertEquals(400, ability.getDefaultCooldown());
        assertEquals(42.0F, ability.getDefaultDamage(), 0.001F);

        assertEquals(42.0F, GuidingThunderAbility.computeTotalBaseDamage(0), 0.001F);
        assertEquals(48.0F, GuidingThunderAbility.computeTotalBaseDamage(1), 0.001F);
        assertEquals(54.0F, GuidingThunderAbility.computeTotalBaseDamage(2), 0.001F);
        assertEquals(60.0F, GuidingThunderAbility.computeTotalBaseDamage(3), 0.001F);
        assertEquals(60.0F, GuidingThunderAbility.computeTotalBaseDamage(8), 0.001F);

        assertEquals(16.0F, GuidingThunderAbility.computeRedirectDamage(4.0F), 0.001F);
        assertEquals(26.0F, GuidingThunderAbility.computeRedirectDamage(20.0F), 0.001F);
        assertEquals(36.0F, GuidingThunderAbility.computeRedirectDamage(100.0F), 0.001F);
    }

    @Test
    void guidingThunderBarrierPlaneAndUnlockRules() {
        Vec3 center = new Vec3(0.0D, 64.0D, 3.0D);
        Vec3 forward = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 right = new Vec3(1.0D, 0.0D, 0.0D);
        assertTrue(GuidingThunderAbility.isInsideBarrierPlane(center, forward, right, new Vec3(2.5D, 66.0D, 3.4D)));
        assertFalse(GuidingThunderAbility.isInsideBarrierPlane(center, forward, right, new Vec3(4.2D, 66.0D, 3.0D)));
        assertFalse(GuidingThunderAbility.isInsideBarrierPlane(center, forward, right, new Vec3(0.0D, 66.0D, 5.5D)));

        GuidingThunderAbility ability = new GuidingThunderAbility();
        ability.setRegistryName(GUIDING_ID);

        NinjaData data = new NinjaData();
        data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi"));
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, GUIDING_ID));

        data.setMastery(GuidingThunderAbility.HIRAISHIN_LEVEL_TWO_ID, 150);
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, GUIDING_ID));

        data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga"));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, GUIDING_ID));
    }

    @Test
    void phase3HandSealRhythmsAndAnimationCurvesAreValid() {
        var brackenSpec = HandSealRhythmProfile.resolve(
                "bracken_dance", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);
        var guidingSpec = HandSealRhythmProfile.resolve(
                "guiding_thunder", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);
        assertEquals(3, brackenSpec.beatCount());
        assertEquals(3, guidingSpec.beatCount());

        assertEquals(0.0F, BrackenDanceModel.computeEruptionFactor(0.0F), 0.001F);
        assertEquals(1.0F, BrackenDanceModel.computeEruptionFactor(0.5F), 0.001F);
        assertEquals(0.0F, BrackenDanceModel.computeEruptionFactor(1.0F), 0.001F);
        assertEquals(0.0F, BrackenDanceModel.computeShatterGlow(0.5F), 0.001F);
        assertEquals(1.0F, BrackenDanceModel.computeShatterGlow(1.0F), 0.001F);

        assertEquals(0.0F, GuidingThunderModel.computeIrisScale(0.0F), 0.001F);
        assertEquals(1.0F, GuidingThunderModel.computeIrisScale(0.5F), 0.001F);
        assertEquals(0.12F, GuidingThunderModel.computeIrisScale(1.0F), 0.001F);
        assertEquals(0.0F, GuidingThunderModel.computeCollapseGlow(0.5F), 0.001F);
        assertEquals(1.0F, GuidingThunderModel.computeCollapseGlow(1.0F), 0.001F);
    }
}
