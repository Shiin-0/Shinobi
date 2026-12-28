package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.EightTrigrams64PalmsAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowSewingAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinobi v1.4.0 Phase 1 Kage jutsus:
 * Hyūga {@code eight_trigrams_64_palms} and Nara {@code shadow_sewing}.
 */
class KageJutsuPhase1Test {

    private static final Identifier HYUGA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
    private static final Identifier NARA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "nara");
    private static final Identifier UCHIHA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
    private static final Identifier SIXTY_FOUR_PALMS_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_trigrams_64_palms");
    private static final Identifier SHADOW_SEWING_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_sewing");

    @Test
    void eightTrigrams64PalmsWaveDamageAndChakraBurnTotals() {
        assertEquals(6, EightTrigrams64PalmsAbility.WAVE_TICKS.length);
        assertEquals(6, EightTrigrams64PalmsAbility.WAVE_BASE_DAMAGES.length);
        assertEquals(6, EightTrigrams64PalmsAbility.WAVE_CHAKRA_BURN.length);

        float totalDamage = 0.0F;
        float totalBurn = 0.0F;
        for (int i = 0; i < 6; i++) {
            totalDamage += EightTrigrams64PalmsAbility.computeWaveDamage(EightTrigrams64PalmsAbility.BASE_DAMAGE, i);
            totalBurn += EightTrigrams64PalmsAbility.computeWaveChakraBurn(i);
            if (i > 0) {
                assertTrue(EightTrigrams64PalmsAbility.WAVE_TICKS[i] > EightTrigrams64PalmsAbility.WAVE_TICKS[i - 1],
                        "Wave ticks must be strictly increasing");
            }
        }
        assertEquals(36.0F, totalDamage, 0.001F);
        assertEquals(65.0F, totalBurn, 0.001F);
    }

    @Test
    void eightTrigrams64PalmsSuppressesKnockbackUntilFinisherWave() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        Vec3 target = new Vec3(3.0D, 64.0D, 0.0D);

        for (int wave = 0; wave < 5; wave++) {
            assertEquals(Vec3.ZERO, EightTrigrams64PalmsAbility.computeWaveKnockback(center, target, wave),
                    "Waves 1-5 must suppress knockback to keep targets inside the Bagua seal");
        }

        Vec3 finisherPush = EightTrigrams64PalmsAbility.computeWaveKnockback(center, target, 5);
        assertTrue(finisherPush.x > 0.5D, "Wave 6 must push target radially outward");
        assertTrue(finisherPush.y > 0.0D, "Wave 6 must provide slight upward pop");
    }

    @Test
    void eightTrigrams64PalmsUnlockPrerequisites() {
        EightTrigrams64PalmsAbility ability = new EightTrigrams64PalmsAbility();
        ability.setRegistryName(SIXTY_FOUR_PALMS_ID);

        assertEquals(NinjaRank.KAGE, ability.getDefaultRequiredRank());
        assertEquals("hyuga", ability.getRequiredClanPath());
        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(SIXTY_FOUR_PALMS_ID));
        assertEquals("hyuga", JutsuUnlockRules.getEffectiveRequiredClanPath(ability, SIXTY_FOUR_PALMS_ID));

        NinjaData data = new NinjaData();
        data.setClan(HYUGA_CLAN);
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(ability.meetsPrerequisites(data));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SIXTY_FOUR_PALMS_ID));

        // Insufficient Byakugan mastery (needs 350)
        data.setMastery(EightTrigrams64PalmsAbility.BYAKUGAN_ID, 349);
        data.setMastery(EightTrigrams64PalmsAbility.HAKKE_KAITEN_ID, 150);
        assertFalse(ability.meetsPrerequisites(data));

        // Exact thresholds met
        data.setMastery(EightTrigrams64PalmsAbility.BYAKUGAN_ID, 350);
        data.setMastery(EightTrigrams64PalmsAbility.HAKKE_KAITEN_ID, 150);
        assertTrue(ability.meetsPrerequisites(data));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SIXTY_FOUR_PALMS_ID));

        // Wrong clan denied
        data.setClan(UCHIHA_CLAN);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SIXTY_FOUR_PALMS_ID));
    }

    @Test
    void shadowSewingDamageComboBossPinAndTargetSelection() {
        assertEquals(32.0F, ShadowSewingAbility.computeDamage(ShadowSewingAbility.BASE_DAMAGE, false), 0.001F);
        assertEquals(41.6F, ShadowSewingAbility.computeDamage(ShadowSewingAbility.BASE_DAMAGE, true), 0.001F);

        assertEquals(50, ShadowSewingAbility.computePinDuration(false));
        assertEquals(25, ShadowSewingAbility.computePinDuration(true));

        Vec3 origin = Vec3.ZERO;
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
        List<Vec3> candidates = List.of(
                new Vec3(0.0D, 0.0D, 6.0D),
                new Vec3(1.0D, 0.0D, 9.0D),
                new Vec3(-1.0D, 0.0D, 12.0D),
                new Vec3(0.5D, 0.0D, 15.0D),
                new Vec3(0.0D, 0.0D, 15.5D),
                new Vec3(0.0D, 0.0D, 18.0D), // out of 16m range
                new Vec3(0.0D, 0.0D, -4.0D)  // behind caster
        );
        List<Vec3> selected = ShadowSewingAbility.selectTargetPositions(origin, look, candidates);
        assertEquals(5, selected.size(), "Must cap selection at MAX_TARGETS = 5");
        assertTrue(selected.stream().allMatch(p -> p.distanceTo(origin) <= ShadowSewingAbility.RANGE));
        assertEquals(6.0D, selected.getFirst().z, 0.001D, "Closest forward target should be first");
    }

    @Test
    void shadowSewingUnlockPrerequisites() {
        ShadowSewingAbility ability = new ShadowSewingAbility();
        ability.setRegistryName(SHADOW_SEWING_ID);

        assertEquals(NinjaRank.KAGE, ability.getDefaultRequiredRank());
        assertEquals("nara", ability.getRequiredClanPath());
        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(SHADOW_SEWING_ID));
        assertEquals("nara", JutsuUnlockRules.getEffectiveRequiredClanPath(ability, SHADOW_SEWING_ID));

        NinjaData data = new NinjaData();
        data.setClan(NARA_CLAN);
        data.setRank(NinjaRank.KAGE.name());
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(ShadowSewingAbility.SHADOW_POSSESSION_ID, 150);
        data.setMastery(ShadowSewingAbility.SHADOW_STRANGLE_ID, 149);
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(ShadowSewingAbility.SHADOW_STRANGLE_ID, 150);
        assertTrue(ability.meetsPrerequisites(data));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SHADOW_SEWING_ID));

        data.setClan(HYUGA_CLAN);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SHADOW_SEWING_ID));
    }

    @Test
    void handSealRhythmsAreThreeBeatKageTier() {
        var palmsSpec = HandSealRhythmProfile.resolve(
                "eight_trigrams_64_palms", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);
        var sewingSpec = HandSealRhythmProfile.resolve(
                "shadow_sewing", Ability.ActivationType.INSTANT, NinjaRank.KAGE, ChakraElement.NONE, false, false);

        assertEquals(3, palmsSpec.beatCount());
        assertEquals(3, sewingSpec.beatCount());
    }

    @Test
    void animationCurvesAreSmoothAndBounded() {
        // Bagua wave pulse peaks at 1.0 right on wave ticks and decays to 0
        assertEquals(1.0F, EightTrigrams64PalmsModel.computeWavePulse(0.0F), 0.001F);
        assertEquals(1.0F, EightTrigrams64PalmsModel.computeWavePulse(28.0F), 0.001F);
        assertEquals(0.0F, EightTrigrams64PalmsModel.computeWavePulse(40.0F), 0.001F);

        // Shadow sewing spear curve: rapid lunge overshoot -> stable pin -> clean retract
        float lunge = ShadowSewingModel.computeSpearExtension(0.11F);
        float pinned = ShadowSewingModel.computeSpearExtension(0.50F);
        float retract = ShadowSewingModel.computeSpearExtension(1.0F);
        assertTrue(lunge > 1.0F, "Lunge phase should overshoot past 1.0");
        assertTrue(pinned >= 0.95F && pinned <= 1.05F, "Pinned phase should hold near 1.0");
        assertEquals(0.0F, retract, 0.001F, "End of retract phase should return to 0.0");
    }
}
