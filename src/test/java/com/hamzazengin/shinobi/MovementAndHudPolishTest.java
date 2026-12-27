package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.client.gui.ShinobiTargetInfoFormatter;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the 1.0.x movement, wall-walking ergonomics, compact Mob Health HUD,
 * and client config polish patch.
 */
class MovementAndHudPolishTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("Double Jump enforces eligibility, stamina cost, single air use, reset, and anti-kick grace")
    void testDoubleJumpRulesAndState() {
        assertTrue(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(false, false, false, false,
                false, false, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, true, false, false,
                false, false, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, true,
                false, false, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                true, false, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, true, false, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, true, false, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, true, false, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, false, true, false, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, false, false, true, false, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, false, false, false, true, 20.0F, 16.0F));
        assertFalse(DoubleJumpHelper.canDoubleJump(true, false, false, false,
                false, false, false, false, false, false, false, 15.9F, 16.0F));

        UUID id = UUID.randomUUID();
        assertFalse(DoubleJumpHelper.hasUsedAirJump(id));
        DoubleJumpHelper.markAirJumpUsed(id, 100L);
        assertTrue(DoubleJumpHelper.hasUsedAirJump(id));
        assertTrue(DoubleJumpHelper.hasAntiKickGrace(id, 120L));
        assertFalse(DoubleJumpHelper.hasAntiKickGrace(id, 131L));
        DoubleJumpHelper.resetAirJump(id);
        assertFalse(DoubleJumpHelper.hasUsedAirJump(id));
        DoubleJumpHelper.clearPlayerState(id);

        Vec3 vel = DoubleJumpHelper.computeDoubleJumpVelocity(Vec3.ZERO, 0.0F, 1.0F, 0.0F);
        assertEquals(DoubleJumpHelper.VERTICAL_VELOCITY, vel.y, 1.0E-6D);
        assertTrue(vel.z > 0.2D);
    }

    @Test
    @DisplayName("Wall Walk block filter accepts full solid blocks and rejects stairs/slabs/fences/doors/furniture")
    void testWallWalkSurfaceFilterAndIntent() {
        assertTrue(WaterWalkAbility.isAllowedWallBlock(Blocks.STONE, "stone"));
        assertTrue(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_LOG, "oak_log"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_STAIRS, "oak_stairs"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_SLAB, "oak_slab"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_FENCE, "oak_fence"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.COBBLESTONE_WALL, "cobblestone_wall"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_DOOR, "oak_door"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_TRAPDOOR, "oak_trapdoor"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.GLASS_PANE, "glass_pane"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.IRON_BARS, "iron_bars"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_PLANKS, "chabudai_table"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_PLANKS, "zabuton_cushion"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_PLANKS, "noren_curtain"));
        assertFalse(WaterWalkAbility.isAllowedWallBlock(Blocks.OAK_PLANKS, "scroll_shelf"));

        // Intentional attach: grounded requires moving into wall + 3 ticks; airborne attaches immediately
        assertFalse(WaterWalkAbility.isIntentionalWallAttach(true, true, 2));
        assertTrue(WaterWalkAbility.isIntentionalWallAttach(true, true, 3));
        assertFalse(WaterWalkAbility.isIntentionalWallAttach(true, false, 10));
        assertTrue(WaterWalkAbility.isIntentionalWallAttach(false, false, 1));

        // Parallel wall brushing must not trigger intentional attach
        Vec3 wallNormalSouth = new Vec3(0.0D, 0.0D, 1.0D);
        assertFalse(WaterWalkAbility.isMovingIntoWall(wallNormalSouth, new Vec3(1.0D, 0.0D, 0.0D), 1.0F, 0.0F));
        assertTrue(WaterWalkAbility.isMovingIntoWall(wallNormalSouth, new Vec3(0.0D, 0.0D, -1.0D), 1.0F, 0.0F));

        // Detach cooldown lasts 7 ticks
        UUID id = UUID.randomUUID();
        WaterWalkAbility.recordWallDetach(id, 50L);
        assertTrue(WaterWalkAbility.isOnWallDetachCooldown(id, 56L));
        assertFalse(WaterWalkAbility.isOnWallDetachCooldown(id, 57L));
        WaterWalkAbility.clearWallJumpState(id);
    }

    @Test
    @DisplayName("Client config defaults and compact Mob Health HUD layout/colors are valid")
    void testClientConfigDefaultsAndHudLayout() {
        assertTrue(ShinobiConfig.mobHealthHudEnabled);
        assertEquals(ShinobiConfig.MobHudPosition.TOP_LEFT, ShinobiConfig.mobHealthHudPosition);
        assertTrue(ShinobiConfig.movementStatusIconsEnabled);
        assertEquals(16.0D, ShinobiConfig.targetInfoMaxDistance, 1.0E-6D);
        assertTrue(ShinobiConfig.doubleJumpEnabled);
        assertEquals(16.0F, ShinobiConfig.doubleJumpStaminaCost, 1.0E-4F);

        assertEquals(8, ShinobiTargetInfoFormatter.computeHudX(ShinobiConfig.MobHudPosition.TOP_LEFT, 480, 98));
        assertEquals(8, ShinobiTargetInfoFormatter.computeHudY(ShinobiConfig.MobHudPosition.TOP_LEFT, 2));
        assertEquals(191, ShinobiTargetInfoFormatter.computeHudX(ShinobiConfig.MobHudPosition.TOP_CENTER, 480, 98));
        assertEquals(8 + 2 * 19, ShinobiTargetInfoFormatter.computeHudY(ShinobiConfig.MobHudPosition.TOP_CENTER, 2));
        assertEquals(98, ShinobiTargetInfoFormatter.COMPACT_WIDTH);
        assertEquals(20, ShinobiTargetInfoFormatter.COMPACT_HEIGHT);

        assertEquals("14/20", ShinobiTargetInfoFormatter.formatCompactHealthText(14.2F, 20.0F));
        assertEquals(0xFF22C55E, ShinobiTargetInfoFormatter.resolveHealthGradientColor(100));
        assertEquals(0xFFEAB308, ShinobiTargetInfoFormatter.resolveHealthGradientColor(60));
        assertEquals(0xFFEF4444, ShinobiTargetInfoFormatter.resolveHealthGradientColor(0));
    }

    @Test
    @DisplayName("Water Walk requires 5-tick Shift hold to dive and snaps back within 0.85 blocks; Warning HUD debounces spam")
    void testWaterWalkDiveAndWarningSpamProtection() {
        assertFalse(WaterWalkAbility.isIntentionalWaterDive(false, 10));
        assertFalse(WaterWalkAbility.isIntentionalWaterDive(true, 4));
        assertTrue(WaterWalkAbility.isIntentionalWaterDive(true, 5));

        assertEquals(63.0D, WaterWalkAbility.computeSurfaceSnapY(62.4D, 63.0D), 1.0E-6D);
        assertEquals(61.5D, WaterWalkAbility.computeSurfaceSnapY(61.5D, 63.0D), 1.0E-6D);
        assertEquals(63.2D, WaterWalkAbility.computeSurfaceSnapY(63.2D, 63.0D), 1.0E-6D);

        var hudClass = com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.class;
        assertNotNull(hudClass);
        com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.clear();
        com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.showRaw("Double Jump: Not enough stamina", 0xFFF87171, 1000L);
        assertEquals("Double Jump: Not enough stamina", com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.getCurrentText());
        assertEquals(1.0F, com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.computeAlpha(1500L), 1.0E-4F);
        // Same message refreshes timer cleanly
        com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.showRaw("Double Jump: Not enough stamina", 0xFFF87171, 2000L);
        assertEquals(1.0F, com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.computeAlpha(2500L), 1.0E-4F);
        // Different message immediately replaces the single slot
        com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.showRaw("Choyaku: Not enough stamina", 0xFFF87171, 2600L);
        assertEquals("Choyaku: Not enough stamina", com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.getCurrentText());
        assertTrue(com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.computeAlpha(3900L) < 1.0F);
        assertEquals(0.0F, com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.computeAlpha(4100L), 1.0E-4F);
        com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.clear();
    }
}
