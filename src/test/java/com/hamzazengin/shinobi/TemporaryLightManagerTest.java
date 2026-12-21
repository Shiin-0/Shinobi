package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.entity.projectile.FlashBombEntity;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link TemporaryLightManager} and {@link FlashBombEntity} contracts.
 */
public class TemporaryLightManagerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void resetLights() {
        TemporaryLightManager.clearAll();
    }

    private static final class FakeLightWorld implements TemporaryLightManager.LightWorldAdapter {
        private final ResourceKey<Level> dimension;
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();
        private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
        private long gameTime = 0L;
        private boolean loaded = true;

        FakeLightWorld(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }

        void setGameTime(long gameTime) {
            this.gameTime = gameTime;
        }

        void setLoaded(boolean loaded) {
            this.loaded = loaded;
        }

        void putBlock(BlockPos pos, BlockState state) {
            this.blocks.put(pos.immutable(), state);
        }

        @Override
        public ResourceKey<Level> dimension() {
            return this.dimension;
        }

        @Override
        public long getGameTime() {
            return this.gameTime;
        }

        @Override
        public boolean isInWorldBounds(BlockPos pos) {
            return pos.getY() >= -64 && pos.getY() < 320;
        }

        @Override
        public boolean isLoaded(BlockPos pos) {
            return this.loaded;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        @Nullable
        public BlockEntity getBlockEntity(BlockPos pos) {
            return this.blockEntities.get(pos.immutable());
        }

        @Override
        public boolean setBlock(BlockPos pos, BlockState state) {
            this.blocks.put(pos.immutable(), state);
            return true;
        }
    }

    @Test
    @DisplayName("FlashBombEntity exposes updated radius/duration constants, class contracts, and facing-aware flash calculation")
    void testFlashBombConstantsAndPlayerFlashCalculation() {
        assertEquals(ThrowableItemProjectile.class, FlashBombEntity.class.getSuperclass());
        assertEquals(12.0D, FlashBombEntity.FLASH_RADIUS, 1.0E-6D);
        assertEquals(3.0D, FlashBombEntity.CLOSE_FLASH_RADIUS, 1.0E-6D);
        assertEquals(40, FlashBombEntity.MAX_FLASH_DURATION_TICKS);
        assertEquals(200, FlashBombEntity.FLASH_LIGHT_DURATION_TICKS);

        Vec3 explosion = new Vec3(10.0D, 64.0D, 10.0D);
        Vec3 eyeLookingAtFlash = new Vec3(4.0D, 64.0D, 10.0D);
        Vec3 lookForward = new Vec3(1.0D, 0.0D, 0.0D);
        FlashBombEntity.PlayerFlashParams directFlash = FlashBombEntity.computePlayerFlash(
                eyeLookingAtFlash, lookForward, explosion, 6.0D);
        assertTrue(directFlash.strongFlash());
        assertTrue(directFlash.durationTicks() >= 24 && directFlash.durationTicks() <= 40);
        assertTrue(directFlash.intensity() >= 0.85F && directFlash.intensity() <= 1.0F);

        Vec3 eyeCloseDirect = new Vec3(9.5D, 64.0D, 10.0D);
        FlashBombEntity.PlayerFlashParams closeDirectFlash = FlashBombEntity.computePlayerFlash(
                eyeCloseDirect, lookForward, explosion, 0.5D);
        assertTrue(closeDirectFlash.strongFlash());
        assertTrue(closeDirectFlash.durationTicks() <= 40);
        assertTrue(closeDirectFlash.durationTicks() >= 38);
        assertTrue(closeDirectFlash.intensity() >= 0.98F && closeDirectFlash.intensity() <= 1.0F);

        // Close flash at player's feet while looking straight ahead (horizontal dot > 0.2)
        Vec3 eyeAboveFeet = new Vec3(8.5D, 65.62D, 10.0D);
        FlashBombEntity.PlayerFlashParams closeFeetFlash = FlashBombEntity.computePlayerFlash(
                eyeAboveFeet, lookForward, explosion, 2.2D);
        assertTrue(closeFeetFlash.strongFlash(), "Close flash in front hemisphere at feet must trigger full blind");
        assertTrue(closeFeetFlash.intensity() >= 0.85F && closeFeetFlash.intensity() <= 1.0F);
        assertTrue(closeFeetFlash.durationTicks() <= 40);

        // Far flash behind player -> mild short glint (<= 0.25 alpha, <= 12 ticks)
        Vec3 lookAway = new Vec3(-1.0D, 0.0D, 0.0D);
        FlashBombEntity.PlayerFlashParams awayFarFlash = FlashBombEntity.computePlayerFlash(
                eyeLookingAtFlash, lookAway, explosion, 6.0D);
        assertFalse(awayFarFlash.strongFlash());
        assertTrue(awayFarFlash.durationTicks() >= 6 && awayFarFlash.durationTicks() <= 12);
        assertTrue(awayFarFlash.intensity() >= 0.15F && awayFarFlash.intensity() <= 0.25F);

        // Close flash completely behind player -> NOT strong, mild glint only
        Vec3 eyeCloseFacingAway = new Vec3(8.0D, 64.0D, 10.0D);
        FlashBombEntity.PlayerFlashParams awayCloseFlash = FlashBombEntity.computePlayerFlash(
                eyeCloseFacingAway, lookAway, explosion, 2.0D);
        assertFalse(awayCloseFlash.strongFlash(), "Behind-the-back flash must only give a mild glint");
        assertTrue(awayCloseFlash.intensity() <= 0.25F);
        assertTrue(awayCloseFlash.durationTicks() <= 12);

        // Two-phase hold + smooth ease-out curve checks on FlashOverlayManager (ms timer, max 2000ms)
        com.hamzazengin.shinobi.client.gui.FlashOverlayManager.clear();
        assertEquals(1.0F, com.hamzazengin.shinobi.client.gui.FlashOverlayManager.computeOverlayAlphaMs(1.0F, 0L, 2000L), 1.0E-5F);
        assertEquals(1.0F, com.hamzazengin.shinobi.client.gui.FlashOverlayManager.computeOverlayAlphaMs(1.0F, 650L, 2000L), 1.0E-5F);
        float midFade = com.hamzazengin.shinobi.client.gui.FlashOverlayManager.computeOverlayAlphaMs(1.0F, 1350L, 2000L);
        assertTrue(midFade > 0.0F && midFade < 1.0F, "Fade phase must smoothly decay between 0 and 1");
        assertEquals(0.0F, com.hamzazengin.shinobi.client.gui.FlashOverlayManager.computeOverlayAlphaMs(1.0F, 2000L, 2000L), 1.0E-5F);

        // Stacking uses max (never sums past 2000ms / 40 ticks)
        com.hamzazengin.shinobi.client.gui.FlashOverlayManager.triggerFlash(0.9F, 30);
        com.hamzazengin.shinobi.client.gui.FlashOverlayManager.triggerFlash(1.0F, 999);
        assertEquals(2000L, com.hamzazengin.shinobi.client.gui.FlashOverlayManager.getDurationMs());
        assertEquals(40, com.hamzazengin.shinobi.client.gui.FlashOverlayManager.getTotalDurationTicks());
        com.hamzazengin.shinobi.client.gui.FlashOverlayManager.clear();
        assertFalse(com.hamzazengin.shinobi.client.gui.FlashOverlayManager.isActive());
    }

    @Test
    @DisplayName("Only pure air and full still water source blocks are replaceable for temporary light")
    void testReplaceabilityAndLightStateCreation() {
        assertTrue(TemporaryLightManager.isReplaceableForLight(Blocks.AIR.defaultBlockState()));
        assertTrue(TemporaryLightManager.isReplaceableForLight(Blocks.CAVE_AIR.defaultBlockState()));
        assertTrue(TemporaryLightManager.isReplaceableForLight(Blocks.WATER.defaultBlockState()));

        BlockState flowingWater = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
        assertFalse(TemporaryLightManager.isReplaceableForLight(flowingWater));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.LAVA.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.STONE.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.OAK_SLAB.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.TORCH.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.CHEST.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.RAIL.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.OAK_DOOR.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(Blocks.LIGHT.defaultBlockState()));
        assertFalse(TemporaryLightManager.isReplaceableForLight(null));

        BlockState airLight = TemporaryLightManager.createLightState(Blocks.AIR.defaultBlockState(), 15);
        assertTrue(airLight.is(Blocks.LIGHT));
        assertEquals(15, airLight.getValue(LightBlock.LEVEL));
        assertFalse(airLight.getValue(LightBlock.WATERLOGGED));

        BlockState waterLight = TemporaryLightManager.createLightState(Blocks.WATER.defaultBlockState(), 15);
        assertTrue(waterLight.is(Blocks.LIGHT));
        assertEquals(15, waterLight.getValue(LightBlock.LEVEL));
        assertTrue(waterLight.getValue(LightBlock.WATERLOGGED));
    }

    @Test
    @DisplayName("TemporaryLightManager places waterlogged light in still water, refreshes without losing originalState, and restores water on expiry")
    void testWaterPlacementRefreshAndRestore() {
        FakeLightWorld world = new FakeLightWorld(Level.OVERWORLD);
        BlockPos impactGround = new BlockPos(5, 64, 5);
        BlockPos waterPos = impactGround.above();

        world.putBlock(impactGround, Blocks.STONE.defaultBlockState());
        world.putBlock(waterPos, Blocks.WATER.defaultBlockState());
        world.setGameTime(100L);

        // Origin is solid stone, so it should fall back to origin.above() (water source)
        assertTrue(TemporaryLightManager.placeTemporaryLight(world, impactGround, 200));
        assertEquals(1, TemporaryLightManager.getActiveLightCount());

        BlockState placed = world.getBlockState(waterPos);
        assertTrue(placed.is(Blocks.LIGHT));
        assertEquals(15, placed.getValue(LightBlock.LEVEL));
        assertTrue(placed.getValue(LightBlock.WATERLOGGED));

        TemporaryLightManager.LightEntry entry = TemporaryLightManager.getActiveLight(Level.OVERWORLD, waterPos);
        assertNotNull(entry);
        assertEquals(Blocks.WATER.defaultBlockState(), entry.getOriginalState());
        assertEquals(300L, entry.getExpireGameTime());

        // Second flash at same stone block at t=200 must refresh timer without overwriting original water state
        world.setGameTime(200L);
        assertTrue(TemporaryLightManager.placeTemporaryLight(world, impactGround, 200));
        assertEquals(1, TemporaryLightManager.getActiveLightCount());
        assertEquals(Blocks.WATER.defaultBlockState(), entry.getOriginalState());
        assertEquals(400L, entry.getExpireGameTime());

        // Still active at t=399
        world.setGameTime(399L);
        TemporaryLightManager.tickLevel(world);
        assertEquals(1, TemporaryLightManager.getActiveLightCount());
        assertTrue(world.getBlockState(waterPos).is(Blocks.LIGHT));

        // Expires at t=400 and restores still water
        world.setGameTime(400L);
        TemporaryLightManager.tickLevel(world);
        assertEquals(0, TemporaryLightManager.getActiveLightCount());
        assertEquals(Blocks.WATER.defaultBlockState(), world.getBlockState(waterPos));
    }

    @Test
    @DisplayName("Expiration and shutdown cleanup never overwrite blocks placed by players")
    void testNonDestructiveRestorationWhenBlockReplacedByPlayer() {
        FakeLightWorld world = new FakeLightWorld(Level.OVERWORLD);
        BlockPos airPos = new BlockPos(12, 70, -4);
        BlockPos secondAirPos = new BlockPos(15, 70, -4);

        world.putBlock(airPos, Blocks.AIR.defaultBlockState());
        world.putBlock(secondAirPos, Blocks.AIR.defaultBlockState());
        world.setGameTime(10L);

        assertTrue(TemporaryLightManager.placeTemporaryLight(world, airPos, 200));
        assertTrue(TemporaryLightManager.placeTemporaryLight(world, secondAirPos, 200));
        assertEquals(2, TemporaryLightManager.getActiveLightCount());

        // Player replaces the first light block with cobblestone before expiration
        world.putBlock(airPos, Blocks.COBBLESTONE.defaultBlockState());

        // Expiry at t=210 preserves player's cobblestone and restores second light back to air
        world.setGameTime(210L);
        TemporaryLightManager.tickLevel(world);
        assertEquals(0, TemporaryLightManager.getActiveLightCount());
        assertEquals(Blocks.COBBLESTONE.defaultBlockState(), world.getBlockState(airPos));
        assertEquals(Blocks.AIR.defaultBlockState(), world.getBlockState(secondAirPos));
    }

    @Test
    @DisplayName("clearAll restores active temporary lights across dimensions and null safety holds")
    void testClearAllAcrossDimensionsAndNullSafety() {
        FakeLightWorld overworld = new FakeLightWorld(Level.OVERWORLD);
        FakeLightWorld nether = new FakeLightWorld(Level.NETHER);
        BlockPos owPos = new BlockPos(0, 65, 0);
        BlockPos netherPos = new BlockPos(3, 50, 3);

        overworld.putBlock(owPos, Blocks.AIR.defaultBlockState());
        nether.putBlock(netherPos, Blocks.AIR.defaultBlockState());

        assertTrue(TemporaryLightManager.placeTemporaryLight(overworld, owPos, 200));
        assertTrue(TemporaryLightManager.placeTemporaryLight(nether, netherPos, 200));
        assertEquals(2, TemporaryLightManager.getActiveLightCount());

        TemporaryLightManager.clearAll(dim -> {
            if (Level.OVERWORLD.equals(dim)) return overworld;
            if (Level.NETHER.equals(dim)) return nether;
            return null;
        });

        assertEquals(0, TemporaryLightManager.getActiveLightCount());
        assertEquals(Blocks.AIR.defaultBlockState(), overworld.getBlockState(owPos));
        assertEquals(Blocks.AIR.defaultBlockState(), nether.getBlockState(netherPos));

        // Null-safety checks
        assertFalse(TemporaryLightManager.placeTemporaryLight((ServerLevel) null, BlockPos.ZERO, 200));
        assertFalse(TemporaryLightManager.placeTemporaryLight(overworld, owPos, 0));
        assertDoesNotThrow(() -> TemporaryLightManager.tickLevel((ServerLevel) null));
        assertDoesNotThrow(() -> TemporaryLightManager.onServerTick(null));
        assertDoesNotThrow(() -> TemporaryLightManager.onServerStopping(null));
        assertDoesNotThrow(() -> TemporaryLightManager.clearAll((MinecraftServer) null));
    }

    @Test
    @DisplayName("Expired temporary lights in unloaded chunks are queued in PENDING_RESTORES and restored on chunk reload")
    void testDeferredRestoreOnChunkUnloadAndFlushOnReload() {
        FakeLightWorld world = new FakeLightWorld(Level.OVERWORLD);
        BlockPos pos = new BlockPos(20, 72, -15);
        world.putBlock(pos, Blocks.AIR.defaultBlockState());
        world.setGameTime(10L);

        assertTrue(TemporaryLightManager.placeTemporaryLight(world, pos, 100));
        assertEquals(1, TemporaryLightManager.getActiveLightCount());
        assertEquals(0, TemporaryLightManager.getPendingRestoreCount());
        assertTrue(world.getBlockState(pos).is(Blocks.LIGHT));

        // Simulate chunk unload before expiry
        world.setLoaded(false);
        world.setGameTime(110L);
        TemporaryLightManager.tickLevel(world);

        assertEquals(0, TemporaryLightManager.getActiveLightCount());
        assertEquals(1, TemporaryLightManager.getPendingRestoreCount());
        assertTrue(world.getBlockState(pos).is(Blocks.LIGHT));

        // Simulate chunk reload
        world.setLoaded(true);
        TemporaryLightManager.flushPendingRestoresForChunk(world, ChunkPos.containing(pos));

        assertEquals(0, TemporaryLightManager.getPendingRestoreCount());
        assertEquals(Blocks.AIR.defaultBlockState(), world.getBlockState(pos));
    }
}
