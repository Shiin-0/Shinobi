package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.entity.ai.NinjaJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.BossTelegraphHelper;
import com.hamzazengin.shinobi.entity.mob.BossTelegraphHelper.TelegraphType;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 4 Boss Attack Telegraphing ({@link BossTelegraphHelper} and the 4 boss entities).
 */
public class P2BossTelegraphTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("TelegraphType enum defines all 7 expected states and 10-16 tick windup durations")
    void testTelegraphTypeDurations() {
        assertEquals(7, TelegraphType.values().length);
        assertEquals(0, BossTelegraphHelper.getDefaultWindupTicks(TelegraphType.NONE));
        assertEquals(0, BossTelegraphHelper.getDefaultWindupTicks(null));

        assertEquals(14, TelegraphType.AMATERASU_BURST.getDefaultWindupTicks());
        assertEquals(16, TelegraphType.SUSANOO_SLASH.getDefaultWindupTicks());
        assertEquals(15, TelegraphType.SUSANOO_SHOCKWAVE.getDefaultWindupTicks());
        assertEquals(10, TelegraphType.CHAKRA_DASH.getDefaultWindupTicks());
        assertEquals(16, TelegraphType.NATURE_SHOCKWAVE.getDefaultWindupTicks());
        assertEquals(14, TelegraphType.CHUNIN_SHOCKWAVE.getDefaultWindupTicks());

        for (TelegraphType type : TelegraphType.values()) {
            if (type != TelegraphType.NONE) {
                int ticks = type.getDefaultWindupTicks();
                assertTrue(ticks >= BossTelegraphHelper.MIN_WINDUP_TICKS
                                && ticks <= BossTelegraphHelper.MAX_WINDUP_TICKS,
                        type + " windup ticks must be within [10, 16], got " + ticks);
            }
        }
    }

    @Test
    @DisplayName("tickWindup and isReadyToExecute enforce exact countdown transitions and edge cases")
    void testCountdownAndReadyToExecuteEdgeCases() {
        assertEquals(0, BossTelegraphHelper.tickWindup(0));
        assertEquals(0, BossTelegraphHelper.tickWindup(-5));
        assertEquals(0, BossTelegraphHelper.tickWindup(1));
        assertEquals(9, BossTelegraphHelper.tickWindup(10));

        // Ready only on exact 1 -> 0 transition
        assertTrue(BossTelegraphHelper.isReadyToExecute(1, 0));
        assertFalse(BossTelegraphHelper.isReadyToExecute(0, 0), "Idle 0 -> 0 must not trigger execution");
        assertFalse(BossTelegraphHelper.isReadyToExecute(2, 1), "Active 2 -> 1 must wait for 0");
        assertFalse(BossTelegraphHelper.isReadyToExecute(14, 13));
        assertFalse(BossTelegraphHelper.isReadyToExecute(-1, 0));
        assertFalse(BossTelegraphHelper.isReadyToExecute(1, -1));

        // Full windup loop fires exactly once on the final tick for every active TelegraphType
        for (TelegraphType type : TelegraphType.values()) {
            if (type == TelegraphType.NONE) {
                continue;
            }
            int remaining = type.getDefaultWindupTicks();
            int executions = 0;
            for (int tick = 0; tick < 30; tick++) {
                int before = remaining;
                remaining = BossTelegraphHelper.tickWindup(before);
                if (BossTelegraphHelper.isReadyToExecute(before, remaining)) {
                    executions++;
                    assertEquals(0, remaining);
                    assertEquals(type.getDefaultWindupTicks() - 1, tick,
                            type + " should execute on the final tick of its windup");
                }
            }
            assertEquals(1, executions, type + " must execute exactly once across full countdown");
        }
    }

    @Test
    @DisplayName("isWindingUp, progress, direction locking, slowdown, and audio cues behave deterministically")
    void testPureStateAndVectorHelpers() {
        assertFalse(BossTelegraphHelper.isWindingUp(null, 10));
        assertFalse(BossTelegraphHelper.isWindingUp(TelegraphType.NONE, 10));
        assertFalse(BossTelegraphHelper.isWindingUp(TelegraphType.CHAKRA_DASH, 0));
        assertFalse(BossTelegraphHelper.isWindingUp(TelegraphType.CHAKRA_DASH, -2));
        assertTrue(BossTelegraphHelper.isWindingUp(TelegraphType.CHAKRA_DASH, 1));
        assertTrue(BossTelegraphHelper.isWindingUp(TelegraphType.AMATERASU_BURST, 14));

        assertEquals(0.0F, BossTelegraphHelper.getWindupProgress(16, 16), 1.0E-5F);
        assertEquals(0.5F, BossTelegraphHelper.getWindupProgress(8, 16), 1.0E-5F);
        assertEquals(1.0F, BossTelegraphHelper.getWindupProgress(0, 16), 1.0E-5F);
        assertEquals(1.0F, BossTelegraphHelper.getWindupProgress(0, 0), 1.0E-5F);

        Vec3 dir = BossTelegraphHelper.computeLockedDirection(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(3.0D, 68.0D, 0.0D),
                new Vec3(0.0D, 0.0D, 1.0D));
        assertEquals(0.6D, dir.x, 1.0E-5D);
        assertEquals(0.8D, dir.y, 1.0E-5D);
        assertEquals(0.0D, dir.z, 1.0E-5D);

        // Zero-length delta falls back cleanly to fallbackLook
        Vec3 fallback = BossTelegraphHelper.computeLockedDirection(
                new Vec3(1.0D, 64.0D, 1.0D),
                new Vec3(1.0D, 64.0D, 1.0D),
                new Vec3(0.0D, 0.0D, -2.0D));
        assertEquals(0.0D, fallback.x, 1.0E-5D);
        assertEquals(0.0D, fallback.y, 1.0E-5D);
        assertEquals(-1.0D, fallback.z, 1.0E-5D);

        // Horizontal direction strips Y component
        Vec3 horiz = BossTelegraphHelper.computeHorizontalDirection(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(0.0D, 90.0D, 5.0D),
                new Vec3(1.0D, 0.0D, 0.0D));
        assertEquals(0.0D, horiz.x, 1.0E-5D);
        assertEquals(0.0D, horiz.y, 1.0E-5D);
        assertEquals(1.0D, horiz.z, 1.0E-5D);

        // Windup slowdown scales X/Z while preserving vertical Y velocity
        Vec3 slowed = BossTelegraphHelper.applyWindupSlowdown(new Vec3(1.0D, -0.4D, -2.0D), 0.45D);
        assertEquals(0.45D, slowed.x, 1.0E-5D);
        assertEquals(-0.4D, slowed.y, 1.0E-5D);
        assertEquals(-0.90D, slowed.z, 1.0E-5D);

        // Audio cue mapping
        assertNull(BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.NONE));
        assertEquals(ShinobiSounds.SHARINGAN_ACTIVATE, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.AMATERASU_BURST));
        assertEquals(ShinobiSounds.SUSANOO_ARMOR, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.SUSANOO_SLASH));
        assertEquals(ShinobiSounds.SUSANOO_ARMOR, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.SUSANOO_SHOCKWAVE));
        assertEquals(ShinobiSounds.SAGE_BOSS_ROAR, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.NATURE_SHOCKWAVE));
        assertEquals(ShinobiSounds.SEAL_A, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.CHAKRA_DASH));
        assertEquals(ShinobiSounds.SEAL_A, BossTelegraphHelper.getTelegraphSoundHolder(TelegraphType.CHUNIN_SHOCKWAVE));
        assertTrue(BossTelegraphHelper.getTelegraphSoundPitch(TelegraphType.NATURE_SHOCKWAVE) < 0.85F,
                "Sage Nature Shockwave warning roar must be low-pitched");

        // Null-safety checks
        assertDoesNotThrow(() -> BossTelegraphHelper.applyWindupMovementControl(null, null));
        assertDoesNotThrow(() -> BossTelegraphHelper.emitTelegraphSound(null, null, TelegraphType.CHAKRA_DASH));
        assertDoesNotThrow(() -> BossTelegraphHelper.emitTelegraphParticles(null, null, TelegraphType.SUSANOO_SLASH, null, null, 8, 16));
        assertDoesNotThrow(() -> BossTelegraphHelper.emitTelegraphParticles(null, null, TelegraphType.SUSANOO_SHOCKWAVE, null, null, 8, 15, 5.5D));
    }

    @Test
    @DisplayName("resolveTelegraphDirection preserves horizontal lockedDir, shockwave rings match AoE radii, and execution validation checks alive/range")
    void testTelegraphDirectionShockwaveRadiusAndExecutionGuards() throws IOException {
        // Explicit horizontal lockedDir must NOT be overridden by 3D lockedTargetPos
        Vec3 resolvedHoriz = BossTelegraphHelper.resolveTelegraphDirection(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(0.0D, 120.0D, 5.0D),
                new Vec3(3.0D, 0.0D, 0.0D),
                new Vec3(0.0D, 0.0D, 1.0D));
        assertEquals(1.0D, resolvedHoriz.x, 1.0E-5D);
        assertEquals(0.0D, resolvedHoriz.y, 1.0E-5D);
        assertEquals(0.0D, resolvedHoriz.z, 1.0E-5D);

        // When lockedDir is null/zero, resolveTelegraphDirection falls back to computeLockedDirection
        Vec3 resolvedFallback = BossTelegraphHelper.resolveTelegraphDirection(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(3.0D, 68.0D, 0.0D),
                Vec3.ZERO,
                new Vec3(0.0D, 0.0D, 1.0D));
        assertEquals(0.6D, resolvedFallback.x, 1.0E-5D);
        assertEquals(0.8D, resolvedFallback.y, 1.0E-5D);
        assertEquals(0.0D, resolvedFallback.z, 1.0E-5D);

        // Default shockwave warning ring radii align with Phase 2 AoE radii
        assertEquals(5.5D, BossTelegraphHelper.getDefaultShockwaveRadius(TelegraphType.SUSANOO_SHOCKWAVE), 1.0E-5D);
        assertEquals(5.5D, BossTelegraphHelper.getDefaultShockwaveRadius(TelegraphType.NATURE_SHOCKWAVE), 1.0E-5D);
        assertEquals(4.5D, BossTelegraphHelper.getDefaultShockwaveRadius(TelegraphType.CHUNIN_SHOCKWAVE), 1.0E-5D);

        // Execution range and alive validation helpers
        assertFalse(BossTelegraphHelper.canExecuteWindup(null, null, 144.0D));
        assertFalse(BossTelegraphHelper.hasValidTargetInRadius(null, null, 5.5D, e -> true));
        assertTrue(BossTelegraphHelper.canExecuteWindupState(true, true, 100.0D, 144.0D));
        assertTrue(BossTelegraphHelper.canExecuteWindupState(true, true, 144.0D, 144.0D));
        assertFalse(BossTelegraphHelper.canExecuteWindupState(false, true, 100.0D, 144.0D));
        assertFalse(BossTelegraphHelper.canExecuteWindupState(true, false, 100.0D, 144.0D));
        assertFalse(BossTelegraphHelper.canExecuteWindupState(true, true, 145.0D, 144.0D));

        String helperSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/entity/mob/BossTelegraphHelper.java"));
        assertTrue(helperSrc.contains("resolveTelegraphDirection("));
        assertTrue(helperSrc.contains("mob.getNavigation().stop()"));
        assertTrue(helperSrc.contains("double outerRadius = shockwaveRadius > 0.0D ? shockwaveRadius : 5.5D;"));
    }

    @Test
    @DisplayName("NinjaJutsuAttackGoal blocks concurrent casting when isBossTelegraphWindingUp() is true")
    void testNinjaJutsuGoalBlockedDuringBossWindup() throws IOException {
        NinjaJutsuUser defaultUser = () -> new NinjaJutsuCooldowns(30);
        assertFalse(defaultUser.isBossTelegraphWindingUp(), "Default NinjaJutsuUser must not report boss windup");
        assertFalse(NinjaJutsuAttackGoal.isBlockedByBossWindup(defaultUser));
        assertFalse(NinjaJutsuAttackGoal.isBlockedByBossWindup(null));

        NinjaJutsuUser windingUpBoss = new NinjaJutsuUser() {
            private final NinjaJutsuCooldowns cds = new NinjaJutsuCooldowns(30);

            @Override
            public NinjaJutsuCooldowns getJutsuCooldowns() {
                return this.cds;
            }

            @Override
            public boolean isBossTelegraphWindingUp() {
                return true;
            }
        };
        assertTrue(NinjaJutsuAttackGoal.isBlockedByBossWindup(windingUpBoss),
                "NinjaJutsuAttackGoal must treat active boss telegraph windup as blocked");

        String goalSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/entity/ai/NinjaJutsuAttackGoal.java"));
        assertTrue(goalSrc.contains("this.mob.isBossTelegraphWindingUp()"),
                "NinjaJutsuAttackGoal must check isBossTelegraphWindingUp() in canUse/canContinueToUse/tick");
        assertTrue(goalSrc.contains("this.resetState()"));
    }

    @Test
    @DisplayName("All 4 boss classes expose expected windup contracts, death/alive cleanup, Phase 2 deferral, and range guards")
    void testBossClassIntegrationContracts() throws NoSuchMethodException, IOException {
        // Constant contracts across all 4 bosses
        assertEquals(14, UchihaGuardianBossEntity.AMATERASU_WINDUP_TICKS);
        assertEquals(16, UchihaGuardianBossEntity.SUSANOO_SLASH_WINDUP_TICKS);
        assertEquals(15, UchihaGuardianBossEntity.SUSANOO_SHOCKWAVE_WINDUP_TICKS);
        assertEquals(10, UchihaGuardianBossEntity.CHAKRA_DASH_WINDUP_TICKS);

        assertEquals(16, SageTrialBossEntity.NATURE_SHOCKWAVE_WINDUP_TICKS);
        assertEquals(10, SageTrialBossEntity.CHAKRA_DASH_WINDUP_TICKS);

        assertEquals(10, AkatsukiNinjaEntity.CHAKRA_DASH_WINDUP_TICKS);

        assertEquals(10, ChuninChampionEntity.CHAKRA_DASH_WINDUP_TICKS);
        assertEquals(14, ChuninChampionEntity.CHUNIN_SHOCKWAVE_WINDUP_TICKS);

        // All 4 bosses expose telegraph introspection, windup gating, melee guard, and die() override
        for (Class<?> bossClass : List.of(
                UchihaGuardianBossEntity.class,
                SageTrialBossEntity.class,
                AkatsukiNinjaEntity.class,
                ChuninChampionEntity.class)) {
            assertEquals(TelegraphType.class,
                    bossClass.getMethod("getActiveTelegraph").getReturnType(),
                    bossClass.getSimpleName() + " must expose getActiveTelegraph()");
            assertEquals(int.class,
                    bossClass.getMethod("getTelegraphTicksRemaining").getReturnType(),
                    bossClass.getSimpleName() + " must expose getTelegraphTicksRemaining()");
            assertEquals(boolean.class,
                    bossClass.getMethod("isBossTelegraphWindingUp").getReturnType(),
                    bossClass.getSimpleName() + " must override isBossTelegraphWindingUp()");
            assertEquals(boolean.class,
                    bossClass.getDeclaredMethod("doHurtTarget", ServerLevel.class, Entity.class).getReturnType(),
                    bossClass.getSimpleName() + " must guard doHurtTarget during windup");
            assertEquals(void.class,
                    bossClass.getDeclaredMethod("die", DamageSource.class).getReturnType(),
                    bossClass.getSimpleName() + " must override die(DamageSource) to clear telegraph");
        }

        // Source-level verification that each boss routes special attacks through BossTelegraphHelper
        Path mobDir = Paths.get("src/main/java/com/hamzazengin/shinobi/entity/mob");

        String uchihaSrc = Files.readString(mobDir.resolve("UchihaGuardianBossEntity.java"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.isWindingUp"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.tickWindup"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.isReadyToExecute"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.applyWindupMovementControl"));
        assertTrue(uchihaSrc.contains("TelegraphType.AMATERASU_BURST"));
        assertTrue(uchihaSrc.contains("TelegraphType.SUSANOO_SLASH"));
        assertTrue(uchihaSrc.contains("TelegraphType.SUSANOO_SHOCKWAVE"));
        assertTrue(uchihaSrc.contains("TelegraphType.CHAKRA_DASH"));
        assertTrue(uchihaSrc.contains("this.pendingPhase2Shockwave"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.canExecuteWindup"));
        assertTrue(uchihaSrc.contains("BossTelegraphHelper.hasValidTargetInRadius"));
        assertTrue(uchihaSrc.contains("!this.isAlive() || this.isDeadOrDying()"));
        assertTrue(uchihaSrc.contains("this.clearTelegraph()"));

        String sageSrc = Files.readString(mobDir.resolve("SageTrialBossEntity.java"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.isWindingUp"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.tickWindup"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.isReadyToExecute"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.applyWindupMovementControl"));
        assertTrue(sageSrc.contains("TelegraphType.NATURE_SHOCKWAVE"));
        assertTrue(sageSrc.contains("TelegraphType.CHAKRA_DASH"));
        assertTrue(sageSrc.contains("beginNatureDashTelegraph"));
        assertTrue(sageSrc.contains("this.pendingPhase2Shockwave"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.canExecuteWindup"));
        assertTrue(sageSrc.contains("BossTelegraphHelper.hasValidTargetInRadius"));
        assertTrue(sageSrc.contains("!this.isAlive() || this.isDeadOrDying()"));

        String akatsukiSrc = Files.readString(mobDir.resolve("AkatsukiNinjaEntity.java"));
        assertTrue(akatsukiSrc.contains("BossTelegraphHelper.isWindingUp"));
        assertTrue(akatsukiSrc.contains("BossTelegraphHelper.tickWindup"));
        assertTrue(akatsukiSrc.contains("BossTelegraphHelper.isReadyToExecute"));
        assertTrue(akatsukiSrc.contains("BossTelegraphHelper.applyWindupMovementControl"));
        assertTrue(akatsukiSrc.contains("TelegraphType.CHAKRA_DASH"));
        assertTrue(akatsukiSrc.contains("ParticleTypes.CRIMSON_SPORE"));
        assertTrue(akatsukiSrc.contains("BossTelegraphHelper.canExecuteWindup"));
        assertTrue(akatsukiSrc.contains("!this.isAlive() || this.isDeadOrDying()"));

        String chuninSrc = Files.readString(mobDir.resolve("ChuninChampionEntity.java"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.isWindingUp"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.tickWindup"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.isReadyToExecute"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.applyWindupMovementControl"));
        assertTrue(chuninSrc.contains("TelegraphType.CHAKRA_DASH"));
        assertTrue(chuninSrc.contains("TelegraphType.CHUNIN_SHOCKWAVE"));
        assertTrue(chuninSrc.contains("this.pendingPhase2Shockwave"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.canExecuteWindup"));
        assertTrue(chuninSrc.contains("BossTelegraphHelper.hasValidTargetInRadius"));
        assertTrue(chuninSrc.contains("!this.isAlive() || this.isDeadOrDying()"));
    }
}
