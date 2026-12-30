package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.abilities.jutsus.EightTrigrams64PalmsAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FourVioletFlamesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowSewingAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Shinobi v1.5 real-block Chibaku Tensei meteor, axis-aligned Bansho Ten'in tunnel,
 * and full T1->T5 mastery scaling across Deva Path and previously fixed-stat abilities.
 */
class V15RealMeteorBanshoAndMasteryTest {

    @Test
    void chibakuMasteryScalesMeteorPullSlamBudgetAndCraterSafely() {
        assertFalse(ShinobiConfig.chibakuBreakBlocks, "chibakuBreakBlocks must remain false by default");
        assertEquals(2.8F, ChibakuTenseiRules.computeMeteorRadius(0), 0.001F);
        assertEquals(4.6F, ChibakuTenseiRules.computeMeteorRadius(700), 0.001F);
        assertEquals(14.0D, ChibakuTenseiRules.computePullRadius(0), 0.001D);
        assertEquals(22.0D, ChibakuTenseiRules.computePullRadius(700), 0.001D);
        assertEquals(10.0D, ChibakuTenseiRules.computeSlamRadius(0), 0.001D);
        assertEquals(16.0D, ChibakuTenseiRules.computeSlamRadius(700), 0.001D);
        assertEquals(140, ChibakuTenseiRules.computeBlockBreakBudget(0));
        assertEquals(260, ChibakuTenseiRules.computeBlockBreakBudget(700));
        assertEquals(4.5D, ChibakuTenseiRules.computeCraterRadius(0), 0.001D);
        assertEquals(7.5D, ChibakuTenseiRules.computeCraterRadius(700), 0.001D);

        assertFalse(ChibakuTenseiRules.canBreakBlock(true, true, false, false, false, 1.0F, 0, 260),
                "Boss must NEVER break blocks even when config is enabled");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, 1.0F, 260, 260));
        assertTrue(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, 1.0F, 259, 260));

        // Intact drop until 0.94, shatter after 0.94
        assertEquals(1.0F, ChibakuTenseiRules.computeFadeAlpha(0.90F), 0.001F);
        assertTrue(ChibakuTenseiRules.computeFadeAlpha(0.97F) < 1.0F);
        assertEquals(-11.0F, ChibakuTenseiRules.computeVerticalOffset(0.94F), 0.01F);

        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE, new Vec3(0, 64, 0), null, new AABB(0, 0, 0, 1, 1, 1));
        assertEquals(36.0D, box.getXsize(), 0.001D);
        assertEquals(28.0D, box.getYsize(), 0.001D);
    }

    @Test
    void banshoPullAxisRotationAlignsRingNormalToTargetToCasterVector() {
        double[][] axes = {
                {1.0D, 0.0D, 0.0D},
                {0.0D, 0.0D, 1.0D},
                {1.0D, 0.6D, -1.0D},
                {-2.0D, -1.5D, 0.5D}
        };
        for (double[] a : axes) {
            Quaternionf q = JutsuVisualEffectRenderer.computePullAxisRotation(a[0], a[1], a[2]);
            Vector3f normal = new Vector3f(0.0F, 1.0F, 0.0F).rotate(q).normalize();
            Vector3f expected = new Vector3f((float) a[0], (float) a[1], (float) a[2]).normalize();
            assertEquals(1.0F, normal.dot(expected), 1.0E-4F,
                    "Ring normal must align strictly with target->caster axis");
        }
    }

    @Test
    void devaPathAndAuditedAbilitiesScaleMonotonicallyFromT1ToT5() {
        // Shinra
        assertEquals(7.5D, ShinraAbility.computeRadius(0), 0.001D);
        assertEquals(11.5D, ShinraAbility.computeRadius(700), 0.001D);
        assertEquals(1.35D, ShinraAbility.computePushSpeed(0), 0.001D);
        assertEquals(1.85D, ShinraAbility.computePushSpeed(700), 0.001D);
        assertEquals(1.25D, ShinraAbility.computeReflectionMultiplier(0), 0.001D);
        assertEquals(1.65D, ShinraAbility.computeReflectionMultiplier(700), 0.001D);

        // Bansho Ten'in
        assertEquals(22.0D, BanshoTeninAbility.computeRange(0), 0.001D);
        assertEquals(34.0D, BanshoTeninAbility.computeRange(700), 0.001D);
        assertEquals(3.0D, BanshoTeninAbility.computeSecondaryRadius(0), 0.001D);
        assertEquals(5.0D, BanshoTeninAbility.computeSecondaryRadius(700), 0.001D);
        assertEquals(2, BanshoTeninAbility.computeMaxSecondaryTargets(0));
        assertEquals(4, BanshoTeninAbility.computeMaxSecondaryTargets(700));
        assertTrue(BanshoTeninAbility.computeDebuffTicks(700) > BanshoTeninAbility.computeDebuffTicks(0));

        // Previously fixed-stat abilities now have monotonic T1 -> T5 scaling
        assertTrue(BrackenDanceAbility.computeRadius(700) > BrackenDanceAbility.computeRadius(0));
        assertTrue(BrackenDanceAbility.computeDurationTicks(700) > BrackenDanceAbility.computeDurationTicks(0));
        assertTrue(FourVioletFlamesAbility.computeDurationTicks(700) > FourVioletFlamesAbility.computeDurationTicks(0));
        assertTrue(ShadowSewingAbility.computeRange(700) > ShadowSewingAbility.computeRange(0));
        assertTrue(ShadowSewingAbility.computePinDuration(700, false) > ShadowSewingAbility.computePinDuration(0, false));
        assertTrue(EightTrigrams64PalmsAbility.computeFieldRadius(700) > EightTrigrams64PalmsAbility.computeFieldRadius(0));
        assertTrue(ByakuganAbility.computeChakraLockTicks(700) > ByakuganAbility.computeChakraLockTicks(0));
        assertTrue(WoodGolemAbility.computePulseRadius(700) > WoodGolemAbility.computePulseRadius(0));
    }
}
