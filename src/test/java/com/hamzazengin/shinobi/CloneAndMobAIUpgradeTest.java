package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ai.NinjaTacticalAIHelper;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CloneAndMobAIUpgradeTest {

    @Test
    @DisplayName("Phase 1: ShinobiConfig exposes AI and Clone config defaults")
    void testAiAndCloneConfigDefaults() {
        assertTrue(ShinobiConfig.aiLeadAimEnabled);
        assertEquals(0.35F, ShinobiConfig.aiLeadFactorBasicMob, 1.0E-4F);
        assertEquals(0.45F, ShinobiConfig.aiLeadFactorClone, 1.0E-4F);
        assertEquals(0.65F, ShinobiConfig.aiLeadFactorEliteBoss, 1.0E-4F);
        assertTrue(ShinobiConfig.aiWindupStrafeEnabled);
        assertEquals(0.45F, ShinobiConfig.aiWindupStrafeSpeed, 1.0E-4F);
        assertTrue(ShinobiConfig.aiAllyLineOfFireCheck);
        assertEquals(3.5D, ShinobiConfig.aiAllyLineOfFireRange, 1.0E-4D);

        assertEquals(2.8D, ShinobiConfig.cloneFormationRadius, 1.0E-4D);
        assertEquals(8.0D, ShinobiConfig.cloneHoldMaxDistance, 1.0E-4D);
        assertEquals(5.0D, ShinobiConfig.clonePatrolMinRadius, 1.0E-4D);
        assertEquals(12.0D, ShinobiConfig.clonePatrolMaxRadius, 1.0E-4D);
        assertTrue(ShinobiConfig.cloneSyncComboEnabled);
        assertEquals(12.0D, ShinobiConfig.cloneSyncComboRadius, 1.0E-4D);
        assertEquals(2, ShinobiConfig.cloneSyncComboMaxClones);
        assertEquals(0.50F, ShinobiConfig.cloneSyncComboDamageMultiplier, 1.0E-4F);
        assertEquals(40, ShinobiConfig.cloneSyncComboCooldownTicks);
    }

    @Test
    @DisplayName("Phase 2: NinjaTacticalAIHelper.computeLeadAimDirection predicts lateral movement")
    void testComputeLeadAimDirection() {
        Vec3 shooter = new Vec3(0.0D, 1.6D, 0.0D);
        Vec3 target = new Vec3(0.0D, 1.6D, 10.0D);
        Vec3 lateralVel = new Vec3(0.5D, 0.0D, 0.0D);

        Vec3 direct = NinjaTacticalAIHelper.computeLeadAimDirection(shooter, target, Vec3.ZERO, 1.5D, 0.65F);
        assertEquals(0.0D, direct.x, 1.0E-4D);
        assertEquals(0.0D, direct.y, 1.0E-4D);
        assertEquals(1.0D, direct.z, 1.0E-4D);

        Vec3 led = NinjaTacticalAIHelper.computeLeadAimDirection(shooter, target, lateralVel, 1.5D, 0.65F);
        assertTrue(led.x > 0.05D, "Lead aim should shift toward positive X velocity");
        assertEquals(1.0D, led.length(), 1.0E-4D);

        boolean prev = ShinobiConfig.aiLeadAimEnabled;
        try {
            ShinobiConfig.aiLeadAimEnabled = false;
            Vec3 disabled = NinjaTacticalAIHelper.computeLeadAimDirection(shooter, target, lateralVel, 1.5D, 0.65F);
            assertEquals(0.0D, disabled.x, 1.0E-4D);
            assertEquals(1.0D, disabled.z, 1.0E-4D);
        } finally {
            ShinobiConfig.aiLeadAimEnabled = prev;
        }
    }

    @Test
    @DisplayName("Phase 2: NinjaTacticalAIHelper.computeFormationOffset distributes clones around owner")
    void testComputeFormationOffset() {
        UUID id1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID id2 = UUID.fromString("12345678-0000-0000-0000-000000000002");

        Vec3 offset1 = NinjaTacticalAIHelper.computeFormationOffset(id1, 2.8D);
        Vec3 offset2 = NinjaTacticalAIHelper.computeFormationOffset(id2, 2.8D);

        assertEquals(0.0D, offset1.y, 1.0E-4D);
        assertEquals(0.0D, offset2.y, 1.0E-4D);
        assertEquals(2.8D, offset1.horizontalDistance(), 1.0E-4D);
        assertEquals(2.8D, offset2.horizontalDistance(), 1.0E-4D);
        assertNotEquals(offset1, offset2, "Formation offsets should spread clones apart");
    }

    @Test
    @DisplayName("Phase 3-5: Clone goals, NinjaJutsuAttackGoal, and Mob AI upgrades are wired")
    void testSourceWiring() throws IOException {
        String cloneGoals = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/ai/ShadowCloneGoals.java"));
        assertTrue(cloneGoals.contains("target.needsSync = true"));
        assertTrue(cloneGoals.contains("ClonePatrolAroundOwnerGoal"));
        assertTrue(cloneGoals.contains("CloneHoldPositionGoal"));
        assertTrue(cloneGoals.contains("computeFormationOffset"));
        assertTrue(cloneGoals.contains("computeLeadAimDirection"));
        assertTrue(cloneGoals.contains("isAllyInLineOfFire"));

        String jutsuGoal = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/ai/NinjaJutsuAttackGoal.java"));
        assertTrue(jutsuGoal.contains("strafeDirection"));
        assertTrue(jutsuGoal.contains("aiWindupStrafeEnabled"));
        assertTrue(jutsuGoal.contains("computeLeadAimDirection"));
        assertTrue(jutsuGoal.contains("isAllyInLineOfFire"));

        String rogue = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/RogueNinjaEntity.java"));
        assertTrue(rogue.contains("new MeleeAttackGoal(this, 1.2D, true)"));
        assertTrue(rogue.contains("isHostileTarget"));

        String akatsuki = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/AkatsukiNinjaEntity.java"));
        assertTrue(akatsuki.contains("new MeleeAttackGoal(this, 1.25D, true)"));
        assertTrue(akatsuki.contains("isHostileTarget"));

        String uchiha = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/UchihaGuardianBossEntity.java"));
        assertTrue(uchiha.contains("new MeleeAttackGoal(this, 1.32D, true)"));
    }
}
