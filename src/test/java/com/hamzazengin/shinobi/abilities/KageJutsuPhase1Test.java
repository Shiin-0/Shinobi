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
 * Unit tests for Shinobi v1.4.0 Phase 1 Kage jutsus (Polished):
 * Hyūga {@code eight_trigrams_64_palms} and Nara {@code shadow_sewing}.
 */
class KageJutsuPhase1Test {

    private static final Identifier HYUGA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
    private static final Identifier NARA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "nara");
    private static final Identifier UCHIHA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
    private static final Identifier SIXTY_FOUR_PALMS_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_trigrams_64_palms");
    private static final Identifier SHADOW_SEWING_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_sewing");

    @Test
    void eightTrigrams64PalmsWaveScheduleDamageBurnAndPitch() {
        assertArrayEquals(new int[]{8, 18, 27, 35, 42, 54}, EightTrigrams64PalmsAbility.WAVE_TICKS);
        assertEquals(8.0D, EightTrigrams64PalmsAbility.FIELD_RADIUS, 0.001D);
        assertEquals(58, EightTrigrams64PalmsAbility.SEQUENCE_DURATION_TICKS);
        assertEquals(64, EightTrigrams64PalmsAbility.VISUAL_LIFE_TICKS);
        assertEquals(130.0F, EightTrigrams64PalmsAbility.CHAKRA_COST, 0.001F);
        assertEquals(440, EightTrigrams64PalmsAbility.COOLDOWN_TICKS);

        // 12-tick tension pause before the 64th Palm climax (54 - 42 = 12)
        assertEquals(12, EightTrigrams64PalmsAbility.WAVE_TICKS[5] - EightTrigrams64PalmsAbility.WAVE_TICKS[4]);

        float totalDamage = 0.0F;
        float totalBurn = 0.0F;
        for (int i = 0; i < 6; i++) {
            totalDamage += EightTrigrams64PalmsAbility.computeWaveDamage(EightTrigrams64PalmsAbility.BASE_DAMAGE, i);
            totalBurn += EightTrigrams64PalmsAbility.computeWaveChakraBurn(i);
            if (i > 0) {
                assertTrue(EightTrigrams64PalmsAbility.WAVE_TICKS[i] > EightTrigrams64PalmsAbility.WAVE_TICKS[i - 1],
                        "Wave ticks must be strictly increasing");
                assertTrue(EightTrigrams64PalmsAbility.computeWavePitch(i) > EightTrigrams64PalmsAbility.computeWavePitch(i - 1),
                        "Wave pitch must escalate toward the climax");
            }
        }
        assertEquals(52.0F, totalDamage, 0.001F);
        assertEquals(85.0F, totalBurn, 0.001F);
    }

    @Test
    void eightTrigrams64PalmsSuppressesKnockbackUntilClimaxWave() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        Vec3 target = new Vec3(4.0D, 64.0D, 0.0D);

        for (int wave = 0; wave < 5; wave++) {
            assertEquals(Vec3.ZERO, EightTrigrams64PalmsAbility.computeWaveKnockback(center, target, wave),
                    "Waves 1-5 must suppress knockback to keep targets inside the Bagua seal");
        }

        Vec3 finisherPush = EightTrigrams64PalmsAbility.computeWaveKnockback(center, target, 5);
        assertEquals(1.35D, finisherPush.x, 0.001D, "Wave 6 must apply 1.35 radial push");
        assertEquals(0.38D, finisherPush.y, 0.001D, "Wave 6 must apply 0.38 vertical lift");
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

        data.setMastery(EightTrigrams64PalmsAbility.BYAKUGAN_ID, 349);
        data.setMastery(EightTrigrams64PalmsAbility.HAKKE_KAITEN_ID, 150);
        assertFalse(ability.meetsPrerequisites(data));

        data.setMastery(EightTrigrams64PalmsAbility.BYAKUGAN_ID, 350);
        data.setMastery(EightTrigrams64PalmsAbility.HAKKE_KAITEN_ID, 150);
        assertTrue(ability.meetsPrerequisites(data));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SIXTY_FOUR_PALMS_ID));

        data.setClan(UCHIHA_CLAN);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(data, ability, SIXTY_FOUR_PALMS_ID));
    }

    @Test
    void shadowSewingTwoStageExecutionSnapshotComboAndSelection() {
        assertEquals(120.0F, ShadowSewingAbility.CHAKRA_COST, 0.001F);
        assertEquals(400, ShadowSewingAbility.COOLDOWN_TICKS);
        assertEquals(20.0D, ShadowSewingAbility.RANGE, 0.001D);
        assertEquals(8, ShadowSewingAbility.MAX_TARGETS);
        assertEquals(24, ShadowSewingAbility.STAGE2_DELAY_TICKS);
        assertEquals(54, ShadowSewingAbility.VISUAL_LIFE_TICKS);
        assertEquals(3.5D, ShadowSewingAbility.EXECUTION_BURST_RADIUS, 0.001D);

        // Non-combo target: Stage 1 (28.0) + Stage 2 (22.0) = 50.0 (Stage 1 Slowness must NOT trigger combo on Stage 2)
        float normalStage1 = ShadowSewingAbility.computeStage1Damage(ShadowSewingAbility.BASE_DAMAGE, false);
        float normalStage2 = ShadowSewingAbility.computeStage2Damage(ShadowSewingAbility.BASE_DAMAGE, false);
        assertEquals(28.0F, normalStage1, 0.001F);
        assertEquals(22.0F, normalStage2, 0.001F);
        assertEquals(50.0F, normalStage1 + normalStage2, 0.001F);

        // Pre-existing Slowness / Shadow Possession snapshot: 36.4 + 28.6 = 65.0
        float comboStage1 = ShadowSewingAbility.computeStage1Damage(ShadowSewingAbility.BASE_DAMAGE, true);
        float comboStage2 = ShadowSewingAbility.computeStage2Damage(ShadowSewingAbility.BASE_DAMAGE, true);
        assertEquals(36.4F, comboStage1, 0.001F);
        assertEquals(28.6F, comboStage2, 0.001F);
        assertEquals(65.0F, comboStage1 + comboStage2, 0.001F);

        // Pin duration: 60t normal, 30t boss/elite
        assertEquals(60, ShadowSewingAbility.computePinDuration(false));
        assertEquals(30, ShadowSewingAbility.computePinDuration(true));

        Vec3 origin = Vec3.ZERO;
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
        List<Vec3> candidates = List.of(
                new Vec3(0.0D, 0.0D, 5.0D),
                new Vec3(1.0D, 0.0D, 7.0D),
                new Vec3(-1.0D, 0.0D, 9.0D),
                new Vec3(0.5D, 0.0D, 11.0D),
                new Vec3(0.0D, 0.0D, 13.0D),
                new Vec3(0.2D, 0.0D, 15.0D),
                new Vec3(-0.3D, 0.0D, 17.0D),
                new Vec3(0.0D, 0.0D, 19.5D),
                new Vec3(0.0D, 0.0D, 22.0D), // out of 20m range
                new Vec3(0.0D, 0.0D, -4.0D)  // behind caster
        );
        List<Vec3> selected = ShadowSewingAbility.selectTargetPositions(origin, look, candidates);
        assertEquals(8, selected.size(), "Must cap selection at MAX_TARGETS = 8");
        assertTrue(selected.stream().allMatch(p -> p.distanceTo(origin) <= ShadowSewingAbility.RANGE));
        assertEquals(5.0D, selected.getFirst().z, 0.001D, "Closest forward target should be first");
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
    void animationCurvesAndClimaxPulsesAreSmoothAndBounded() {
        // Bagua wave pulse peaks at 1.0 right on wave ticks and decays to 0
        assertEquals(1.0F, EightTrigrams64PalmsModel.computeWavePulse(8.0F), 0.001F);
        assertEquals(1.0F, EightTrigrams64PalmsModel.computeWavePulse(54.0F), 0.001F);
        assertEquals(0.0F, EightTrigrams64PalmsModel.computeWavePulse(70.0F), 0.001F);

        // Bagua climax burst peaks strictly at t=54
        assertEquals(0.0F, EightTrigrams64PalmsModel.computeClimaxBurst(50.0F), 0.001F);
        assertEquals(1.0F, EightTrigrams64PalmsModel.computeClimaxBurst(54.0F), 0.001F);
        assertEquals(0.0F, EightTrigrams64PalmsModel.computeClimaxBurst(68.0F), 0.001F);

        // Shadow sewing spear curve + shatter pulse at t=24
        float lunge = ShadowSewingModel.computeSpearExtension(0.11F);
        float pinned = ShadowSewingModel.computeSpearExtension(0.50F);
        float retract = ShadowSewingModel.computeSpearExtension(1.0F);
        assertTrue(lunge > 1.0F, "Lunge phase should overshoot past 1.0");
        assertTrue(pinned >= 0.95F && pinned <= 1.05F, "Pinned phase should hold near 1.0");
        assertEquals(0.0F, retract, 0.001F, "End of retract phase should return to 0.0");

        assertEquals(1.0F, ShadowSewingModel.computeShatterPulse(24.0F), 0.001F);
        assertEquals(0.0F, ShadowSewingModel.computeShatterPulse(10.0F), 0.001F);
        assertEquals(0.0F, ShadowSewingModel.computeShatterPulse(40.0F), 0.001F);
    }
}
