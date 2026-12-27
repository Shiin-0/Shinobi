package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.block.AmaterasuFireBlock;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AmaterasuFireBlock, ShinobiConfig duration/permission settings,
 * ShinobiBlocks registration, and AmaterasuAbility integration.
 */
public class AmaterasuFireBlockTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("AmaterasuFireBlock extends BaseFireBlock and NOT FireBlock so it never spreads")
    public void testAmaterasuFireBlockHierarchy() {
        assertTrue(BaseFireBlock.class.isAssignableFrom(AmaterasuFireBlock.class),
                "AmaterasuFireBlock must extend BaseFireBlock");
        assertFalse(FireBlock.class.isAssignableFrom(AmaterasuFireBlock.class),
                "AmaterasuFireBlock must NOT extend FireBlock to avoid uncontrolled fire spread");
    }

    @Test
    @DisplayName("ShinobiConfig defines amaterasuDurationTicks (200) and block placement permissions")
    public void testNarutoConfigDefaults() {
        assertEquals(200, ShinobiConfig.amaterasuDurationTicks,
                "Default Amaterasu duration should be 200 ticks (10 seconds)");
        assertTrue(ShinobiConfig.jutsuWorldDamage,
                "jutsuWorldDamage should default to true");
        assertTrue(ShinobiConfig.amaterasuPlaceFire,
                "amaterasuPlaceFire should default to true");
    }

    @Test
    @DisplayName("ShinobiBlocks registers AMATERASU_FIRE, AmaterasuAbility respects config flags, and AmaterasuFireBlock self-extinguishes without spreading")
    public void testRegistrationAndAbilityIntegration() throws Exception {
        assertNotNull(ShinobiBlocks.AMATERASU_FIRE, "ShinobiBlocks must declare AMATERASU_FIRE");
        assertEquals("amaterasu_fire", ShinobiBlocks.AMATERASU_FIRE.getId().getPath());
        assertEquals(ShinobiMod.MOD_ID, ShinobiBlocks.AMATERASU_FIRE.getId().getNamespace());

        boolean origWorldDamage = ShinobiConfig.jutsuWorldDamage;
        boolean origAmaterasuFire = ShinobiConfig.amaterasuPlaceFire;
        try {
            ShinobiConfig.jutsuWorldDamage = true;
            ShinobiConfig.amaterasuPlaceFire = true;
            assertTrue(AmaterasuAbility.canPlaceAmaterasuFire(null, null));

            ShinobiConfig.amaterasuPlaceFire = false;
            assertFalse(AmaterasuAbility.canPlaceAmaterasuFire(null, null),
                    "AmaterasuAbility must deny fire placement when amaterasuPlaceFire is false");

            ShinobiConfig.amaterasuPlaceFire = true;
            ShinobiConfig.jutsuWorldDamage = false;
            assertFalse(AmaterasuAbility.canPlaceAmaterasuFire(null, null),
                    "AmaterasuAbility must deny fire placement when jutsuWorldDamage is false");
        } finally {
            ShinobiConfig.jutsuWorldDamage = origWorldDamage;
            ShinobiConfig.amaterasuPlaceFire = origAmaterasuFire;
        }

        // Verify AmaterasuFireBlock structural contracts: never burns neighbors, schedules self-extinguish tick
        Method canBurn = AmaterasuFireBlock.class.getDeclaredMethod("canBurn", BlockState.class);
        Method onPlace = AmaterasuFireBlock.class.getDeclaredMethod("onPlace",
                BlockState.class, Level.class, BlockPos.class, BlockState.class, boolean.class);
        Method tick = AmaterasuFireBlock.class.getDeclaredMethod("tick",
                BlockState.class, ServerLevel.class, BlockPos.class, RandomSource.class);
        assertEquals(AmaterasuFireBlock.class, canBurn.getDeclaringClass());
        assertEquals(AmaterasuFireBlock.class, onPlace.getDeclaringClass());
        assertEquals(AmaterasuFireBlock.class, tick.getDeclaringClass());

        int origDuration = ShinobiConfig.amaterasuDurationTicks;
        try {
            ShinobiConfig.amaterasuDurationTicks = 200;
            assertEquals(200, AmaterasuFireBlock.getSelfExtinguishTicks());
            ShinobiConfig.amaterasuDurationTicks = 0;
            assertEquals(1, AmaterasuFireBlock.getSelfExtinguishTicks(),
                    "Self-extinguish delay must clamp to at least 1 tick");
        } finally {
            ShinobiConfig.amaterasuDurationTicks = origDuration;
        }
    }
}
