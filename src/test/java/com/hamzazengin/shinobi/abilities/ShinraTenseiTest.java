package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiShockwave;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinra Tensei mastery scaling, crater bowl geometry, breakable block rules,
 * shockwave queue lifecycle safety, and JutsuVisualEffectEntity visual scale contracts.
 */
public class ShinraTenseiTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanupShockwaves() {
        ShinraTenseiShockwave.clearActiveWavesForTest();
    }

    @Test
    @DisplayName("computeDestructionRadius scales from 8.0 at mastery 0 to 30.0 at max mastery")
    void testComputeDestructionRadius() {
        assertEquals(8.0D, ShinraTenseiShockwave.computeDestructionRadius(0), 1.0E-6D);
        assertEquals(8.0D, ShinraTenseiShockwave.computeDestructionRadius(-10), 1.0E-6D);
        assertEquals(19.0D, ShinraTenseiShockwave.computeDestructionRadius(350), 1.0E-6D);
        assertEquals(30.0D, ShinraTenseiShockwave.computeDestructionRadius(700), 1.0E-6D);
        assertEquals(30.0D, ShinraTenseiShockwave.computeDestructionRadius(1500), 1.0E-6D);
    }

    @Test
    @DisplayName("computePushRadius scales from 12.0 at mastery 0 to 36.0 at max mastery")
    void testComputePushRadius() {
        assertEquals(12.0D, ShinraTenseiShockwave.computePushRadius(0), 1.0E-6D);
        assertEquals(12.0D, ShinraTenseiShockwave.computePushRadius(-10), 1.0E-6D);
        assertEquals(24.0D, ShinraTenseiShockwave.computePushRadius(350), 1.0E-6D);
        assertEquals(36.0D, ShinraTenseiShockwave.computePushRadius(700), 1.0E-6D);
        assertEquals(36.0D, ShinraTenseiShockwave.computePushRadius(1500), 1.0E-6D);
    }

    @Test
    @DisplayName("computeVisualScale scales from 1.0F at mastery 0 to 3.75F at max mastery")
    void testComputeVisualScale() {
        assertEquals(1.0F, ShinraTenseiShockwave.computeVisualScale(0), 1.0E-5F);
        assertEquals(1.0F, ShinraTenseiShockwave.computeVisualScale(-5), 1.0E-5F);
        assertEquals(2.375F, ShinraTenseiShockwave.computeVisualScale(350), 1.0E-5F);
        assertEquals(3.75F, ShinraTenseiShockwave.computeVisualScale(700), 1.0E-5F);
        assertEquals(3.75F, ShinraTenseiShockwave.computeVisualScale(1500), 1.0E-5F);
    }

    @Test
    @DisplayName("computeScaledDamage scales base 52.0F with standardized 1.00x -> 1.60x mastery curve")
    void testComputeScaledDamageAndChakraCost() {
        assertEquals(52.0F, ShinraTenseiShockwave.computeScaledDamage(52.0F, 0), 1.0E-4F);
        assertEquals(52.0F, ShinraTenseiShockwave.computeScaledDamage(52.0F, -10), 1.0E-4F);
        assertEquals(67.6F, ShinraTenseiShockwave.computeScaledDamage(52.0F, 350), 1.0E-3F);
        float maxDamage = ShinraTenseiShockwave.computeScaledDamage(52.0F, 700);
        assertEquals(83.2F, maxDamage, 1.0E-3F);
        assertEquals(83.2F, ShinraTenseiShockwave.computeScaledDamage(52.0F, 1500), 1.0E-3F);

        ShinraTenseiAbility ability = new ShinraTenseiAbility();
        assertEquals(160.0F, ability.getDefaultChakraCost(), 1.0E-4F);
        assertEquals(52.0F, ability.getDefaultDamage(), 1.0E-4F);
        assertEquals(540, ability.getDefaultCooldown());
    }

    @Test
    @DisplayName("isInsideCraterBowl forms a parabolic crater bowl within horizontal and vertical bounds")
    void testIsInsideCraterBowl() {
        assertTrue(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, 0.0D, 0.0D, 10.0D));
        assertTrue(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, -5.0D, 0.0D, 10.0D));
        assertFalse(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, -8.0D, 0.0D, 10.0D));
        assertFalse(ShinraTenseiShockwave.isInsideCraterBowl(11.0D, 0.0D, 0.0D, 10.0D));

        // Upper height cap (0.75 * radius) and rim profile
        assertTrue(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, 7.0D, 0.0D, 10.0D));
        assertFalse(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, 8.0D, 0.0D, 10.0D));
        assertTrue(ShinraTenseiShockwave.isInsideCraterBowl(10.0D, 0.0D, 0.0D, 10.0D));
        assertFalse(ShinraTenseiShockwave.isInsideCraterBowl(10.0D, -1.0D, 0.0D, 10.0D));
        assertFalse(ShinraTenseiShockwave.isInsideCraterBowl(0.0D, 0.0D, 0.0D, 0.0D));
    }

    @Test
    @DisplayName("isBreakableBlock allows normal terrain blocks and rejects air, fluids, obsidian, and indestructible blocks")
    void testIsBreakableBlock() {
        EmptyBlockGetter level = EmptyBlockGetter.INSTANCE;
        BlockPos pos = BlockPos.ZERO;

        assertTrue(ShinraTenseiShockwave.isBreakableBlock(Blocks.STONE.defaultBlockState(), level, pos));
        assertTrue(ShinraTenseiShockwave.isBreakableBlock(Blocks.DIRT.defaultBlockState(), level, pos));
        assertTrue(ShinraTenseiShockwave.isBreakableBlock(Blocks.GRASS_BLOCK.defaultBlockState(), level, pos));
        assertTrue(ShinraTenseiShockwave.isBreakableBlock(Blocks.OAK_PLANKS.defaultBlockState(), level, pos));

        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.OBSIDIAN.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.CRYING_OBSIDIAN.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.BEDROCK.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.BARRIER.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.END_PORTAL.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.COMMAND_BLOCK.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.AIR.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.CAVE_AIR.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.WATER.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(Blocks.LAVA.defaultBlockState(), level, pos));
        assertFalse(ShinraTenseiShockwave.isBreakableBlock(null, level, pos));
    }

    @Test
    @DisplayName("ShinraTenseiShockwave and JutsuVisualEffectEntity expose expected lifecycle and scale contracts")
    void testContractsAndNullSafety() throws NoSuchMethodException {
        assertEquals(32, ShinraTenseiShockwave.WAVE_TICKS);
        assertEquals(28, ShinraTenseiShockwave.MAX_DEBRIS_PER_CAST);
        assertEquals(512, ShinraTenseiShockwave.MAX_BLOCKS_BROKEN_PER_TICK);

        ShinraTenseiShockwave.enqueue(null, Vec3.ZERO, UUID.randomUUID(), 10.0D);
        assertEquals(0, ShinraTenseiShockwave.getActiveWaveCount());
        assertDoesNotThrow(() -> ShinraTenseiShockwave.onServerTick(null));
        assertDoesNotThrow(() -> ShinraTenseiShockwave.onServerStopping(null));

        Method onTick = ShinraTenseiShockwave.class.getDeclaredMethod("onServerTick", ServerTickEvent.Post.class);
        Method onStop = ShinraTenseiShockwave.class.getDeclaredMethod("onServerStopping", ServerStoppingEvent.class);
        assertTrue(onTick.isAnnotationPresent(SubscribeEvent.class));
        assertTrue(onStop.isAnnotationPresent(SubscribeEvent.class));

        Method getScale = JutsuVisualEffectEntity.class.getDeclaredMethod("getVisualScale");
        Method setScale = JutsuVisualEffectEntity.class.getDeclaredMethod("setVisualScale", float.class);
        assertEquals(float.class, getScale.getReturnType());
        assertEquals(void.class, setScale.getReturnType());
    }
}
