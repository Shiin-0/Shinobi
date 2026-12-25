package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.entity.mob.BossTelegraphHelper;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering Stage 4B boss architecture refactoring across
 * {@link UchihaGuardianBossEntity}, {@link SageTrialBossEntity}, and {@link BossTelegraphHelper}.
 */
class Stage4BossRefactorTest {

    @Test
    @DisplayName("UchihaGuardianBossEntity preserves phase thresholds, Susanoo DR, mastery bonus, and target filters")
    void testUchihaBossFacadeAndPhaseContracts() {
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(196.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_NONE));
        assertTrue(UchihaGuardianBossEntity.shouldTriggerRibcage(195.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_NONE));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(100.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE));

        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(105.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE));
        assertTrue(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(104.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(50.0F, 260.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED));

        assertEquals(0.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(-4.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED), 1.0E-5F);
        assertEquals(100.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_NONE), 1.0E-5F);
        assertEquals(75.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE), 1.0E-5F);
        assertEquals(60.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED), 1.0E-5F);

        Identifier uchihaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        Identifier hyugaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
        assertEquals(UchihaGuardianBossEntity.SHARINGAN_MASTERY_BONUS,
                UchihaGuardianBossEntity.computeSharinganMasteryBonus(uchihaClan, false));
        assertEquals(UchihaGuardianBossEntity.SHARINGAN_MASTERY_BONUS,
                UchihaGuardianBossEntity.computeSharinganMasteryBonus(hyugaClan, true));
        assertEquals(0, UchihaGuardianBossEntity.computeSharinganMasteryBonus(hyugaClan, false));

        assertFalse(UchihaGuardianBossEntity.canAttackTargetClass(Player.class, false));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(Player.class, true));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(Zombie.class, false));
        assertFalse(UchihaGuardianBossEntity.canAttackTargetClass(SageTrialBossEntity.class, true));
    }

    @Test
    @DisplayName("SageTrialBossEntity preserves Phase 2 threshold, participation radius, and target filters")
    void testSageTrialBossFacadeAndPhaseContracts() {
        assertEquals(32.0D, SageTrialBossEntity.BOSS_PARTICIPATION_RADIUS, 1.0E-6D);
        assertFalse(SageTrialBossEntity.shouldTriggerPhaseTwo(91.0F, 180.0F, false));
        assertTrue(SageTrialBossEntity.shouldTriggerPhaseTwo(90.0F, 180.0F, false));
        assertFalse(SageTrialBossEntity.shouldTriggerPhaseTwo(50.0F, 180.0F, true));
        assertFalse(SageTrialBossEntity.shouldTriggerPhaseTwo(0.0F, 0.0F, false));

        assertFalse(SageTrialBossEntity.canAttackTargetClass(Player.class, false));
        assertTrue(SageTrialBossEntity.canAttackTargetClass(Player.class, true));
        assertTrue(SageTrialBossEntity.canAttackTargetClass(Zombie.class, false));
        assertFalse(SageTrialBossEntity.canAttackTargetClass(SageTrialBossEntity.class, true));
    }

    @Test
    @DisplayName("Boss telegraph windup transitions and constants remain exact")
    void testBossTelegraphTimingAndReadinessContracts() {
        assertEquals(14, UchihaGuardianBossEntity.AMATERASU_WINDUP_TICKS);
        assertEquals(16, UchihaGuardianBossEntity.SUSANOO_SLASH_WINDUP_TICKS);
        assertEquals(15, UchihaGuardianBossEntity.SUSANOO_SHOCKWAVE_WINDUP_TICKS);
        assertEquals(10, UchihaGuardianBossEntity.CHAKRA_DASH_WINDUP_TICKS);
        assertEquals(16, SageTrialBossEntity.NATURE_SHOCKWAVE_WINDUP_TICKS);
        assertEquals(10, SageTrialBossEntity.CHAKRA_DASH_WINDUP_TICKS);

        assertFalse(BossTelegraphHelper.isReadyToExecute(0, 0));
        assertFalse(BossTelegraphHelper.isReadyToExecute(2, 1));
        assertTrue(BossTelegraphHelper.isReadyToExecute(1, 0));
        assertEquals(0, BossTelegraphHelper.tickWindup(0));
        assertEquals(9, BossTelegraphHelper.tickWindup(10));
    }
}
