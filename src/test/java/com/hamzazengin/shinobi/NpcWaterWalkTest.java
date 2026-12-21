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
            assertNotNull(cls.getDeclaredMethod("createNavigation", Level.class),
                    cls.getSimpleName() + " must override createNavigation(Level)");
        }
        assertFalse(ChakraWaterWalker.class.isAssignableFrom(ShinobiVillagerEntity.class),
                "Civilian ShinobiVillagerEntity must remain excluded from ChakraWaterWalker");
        assertTrue(WalkNodeEvaluator.class.isAssignableFrom(ShinobiWaterWalkNodeEvaluator.class));
        assertNotNull(ShinobiWaterWalkNavigation.class.getConstructor(net.minecraft.world.entity.Mob.class, Level.class));
    }
}
