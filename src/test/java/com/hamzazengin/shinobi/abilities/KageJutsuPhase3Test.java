package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinobi v1.4.0 Phase 3 Kaguya {@code bracken_dance} Kage jutsu,
 * including skyward orientation height checks for the 3-stage tapered bone spires.
 */
class KageJutsuPhase3Test {

    private static final Identifier BRACKEN_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bracken_dance");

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
    void brackenDanceSpireHeightsPointSkywardAndMatchKageScale() {
        float scaleY = BrackenDanceModel.DEFAULT_SCALE_Y;
        float centerH = BrackenDanceModel.computeWorldHeight(BrackenDanceModel.CENTER_SPIRE_TIP_MODEL_Y, scaleY);
        float innerMinH = BrackenDanceModel.computeWorldHeight(BrackenDanceModel.INNER_BLADE_MIN_MODEL_Y, scaleY);
        float innerMaxH = BrackenDanceModel.computeWorldHeight(BrackenDanceModel.INNER_BLADE_MAX_MODEL_Y, scaleY);
        float outerMinH = BrackenDanceModel.computeWorldHeight(BrackenDanceModel.OUTER_SPEAR_MIN_MODEL_Y, scaleY);
        float outerMaxH = BrackenDanceModel.computeWorldHeight(BrackenDanceModel.OUTER_SPEAR_MAX_MODEL_Y, scaleY);

        assertTrue(centerH >= 6.0F && centerH <= 7.5F, "Center spire should rise 6-7.5 blocks skyward: " + centerH);
        assertTrue(innerMinH >= 4.0F && innerMaxH <= 5.6F, "Inner blades should rise 4-5.6 blocks skyward");
        assertTrue(outerMinH >= 3.0F && outerMaxH <= 4.6F, "Outer spears should rise 3-4.6 blocks skyward");
        assertTrue(centerH > innerMaxH && innerMaxH > outerMaxH, "Spire tiers must taper down from center to outer ring");
    }

    @Test
    void brackenDanceHandSealRhythmAndAnimationCurvesAreValid() {
        var brackenSpec = HandSealRhythmProfile.resolve(
                "bracken_dance", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);
        assertEquals(3, brackenSpec.beatCount());

        assertEquals(0.0F, BrackenDanceModel.computeEruptionFactor(0.0F), 0.001F);
        assertEquals(1.0F, BrackenDanceModel.computeEruptionFactor(0.5F), 0.001F);
        assertEquals(0.0F, BrackenDanceModel.computeEruptionFactor(1.0F), 0.001F);
        assertEquals(0.0F, BrackenDanceModel.computeShatterGlow(0.5F), 0.001F);
        assertEquals(1.0F, BrackenDanceModel.computeShatterGlow(1.0F), 0.001F);
    }
}
