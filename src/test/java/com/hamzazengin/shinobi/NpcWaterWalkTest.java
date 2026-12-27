package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNodeEvaluator;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the shared NPC water-walk contract across all chakra-using combat NPCs and clones,
 * while confirming civilian villagers remain excluded.
 */
public class NpcWaterWalkTest {

    @Test
    void testCombatNpcsImplementChakraWaterWalkerAndOverrideNavigation() throws Exception {
        List<Class<?>> walkers = List.of(
                ShadowCloneEntity.class,
                VillageNinjaEntity.class,
                RogueNinjaEntity.class,
                AkatsukiNinjaEntity.class,
                ChuninChampionEntity.class,
                UchihaGuardianBossEntity.class,
                SageTrialBossEntity.class
        );
        for (Class<?> cls : walkers) {
            assertTrue(ChakraWaterWalker.class.isAssignableFrom(cls),
                    cls.getSimpleName() + " must implement ChakraWaterWalker");
            boolean overridesNavigation = false;
            for (Class<?> cur = cls; cur != null && cur != net.minecraft.world.entity.Mob.class; cur = cur.getSuperclass()) {
                try {
                    cur.getDeclaredMethod("createNavigation", Level.class);
                    overridesNavigation = true;
                    break;
                } catch (NoSuchMethodException ignored) {
                    // continue walking up to shared Shinobi base class
                }
            }
            assertTrue(overridesNavigation,
                    cls.getSimpleName() + " must override createNavigation(Level)");
        }
        assertFalse(ChakraWaterWalker.class.isAssignableFrom(ShinobiVillagerEntity.class),
                "Civilian ShinobiVillagerEntity must remain excluded from ChakraWaterWalker");
        assertTrue(WalkNodeEvaluator.class.isAssignableFrom(ShinobiWaterWalkNodeEvaluator.class));
        assertNotNull(ShinobiWaterWalkNavigation.class.getConstructor(net.minecraft.world.entity.Mob.class, Level.class));
    }

    @Test
    void testUnderwaterSurfacingVelocityAndSurfaceMargin() {
        double fastLift = com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper
                .computeVerticalVelocity(-0.1D, true, true, true, true);
        assertTrue(fastLift > 0.15D && fastLift <= com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.FAST_ASCENT_CAP,
                "Submerged NPC must receive positive upward lift");

        double normalLift = com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper
                .computeVerticalVelocity(-0.05D, true, false, true, true);
        assertTrue(normalLift > 0.05D && normalLift <= com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.NORMAL_ASCENT_CAP,
                "Partially submerged NPC must rise smoothly");

        double steadySurface = com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper
                .computeVerticalVelocity(-0.08D, false, false, false, true);
        assertEquals(0.0D, steadySurface, 1.0E-6,
                "Surface walker descending onto water must stabilize at Y=0");

        assertEquals(0.85D, com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.SURFACE_COLLISION_MARGIN, 1.0E-6);
    }
}
