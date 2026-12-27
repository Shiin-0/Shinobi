package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.gamerules.ShinobiGameRules;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Behavioral and structural tests for {@link ShinobiGameRules} and {@link WorldProtectionHelper}.
 */
public class WorldProtectionHelperTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("WorldProtectionHelper returns false / ExplosionInteraction.NONE safely for null or disabled config")
    public void testNullLevelAndConfigSafety() {
        assertFalse(WorldProtectionHelper.canModifyBlock(null, BlockPos.ZERO, null));
        assertEquals(Level.ExplosionInteraction.NONE,
                WorldProtectionHelper.getExplosionInteraction(null, BlockPos.ZERO, null, false));
        assertEquals(Level.ExplosionInteraction.NONE,
                WorldProtectionHelper.getExplosionInteraction(null, BlockPos.ZERO, null, true));
    }

    @Test
    @DisplayName("ShinobiGameRules registers naruto_jutsu_griefing and WorldProtectionHelper exposes expected protection API")
    public void testProtectionContracts() throws NoSuchMethodException {
        assertNotNull(ShinobiGameRules.NARUTO_JUTSU_GRIEFING);
        assertEquals(ShinobiMod.MOD_ID, ShinobiGameRules.NARUTO_JUTSU_GRIEFING.getId().getNamespace());
        assertEquals("naruto_jutsu_griefing", ShinobiGameRules.NARUTO_JUTSU_GRIEFING.getId().getPath());
        assertTrue(ShinobiGameRules.GAME_RULES.getEntries().contains(ShinobiGameRules.NARUTO_JUTSU_GRIEFING));

        Method canModify = WorldProtectionHelper.class.getDeclaredMethod(
                "canModifyBlock", Level.class, BlockPos.class, Entity.class);
        assertEquals(boolean.class, canModify.getReturnType());

        Method explosionInteraction = WorldProtectionHelper.class.getDeclaredMethod(
                "getExplosionInteraction", Level.class, BlockPos.class, Entity.class, boolean.class);
        assertEquals(Level.ExplosionInteraction.class, explosionInteraction.getReturnType());

        Method canPlace = WorldProtectionHelper.class.getDeclaredMethod(
                "canPlaceBlock", Level.class, BlockPos.class, net.minecraft.world.level.block.state.BlockState.class, Entity.class);
        assertEquals(boolean.class, canPlace.getReturnType());
        assertFalse(WorldProtectionHelper.canPlaceBlock(null, BlockPos.ZERO, null, null));

        Method onDetonate = WorldProtectionHelper.class.getDeclaredMethod(
                "onExplosionDetonate", net.neoforged.neoforge.event.level.ExplosionEvent.Detonate.class);
        assertTrue(onDetonate.isAnnotationPresent(net.neoforged.bus.api.SubscribeEvent.class));

        assertTrue(net.minecraft.world.entity.TraceableEntity.class.isAssignableFrom(
                com.hamzazengin.shinobi.entity.item.PaperBombEntity.class));
    }
}
