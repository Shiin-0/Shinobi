package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.gametest.ShinobiModGameTests;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link MyobokuzanSanctuaryPostProcessor} and {@link ShinobiModGameTests#isGameTestEnabled(boolean, String)}.
 */
public class MyobokuzanSanctuaryPostProcessorTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("isSanctuaryPiece identifies SinglePoolElement template locations cleanly")
    public void testIsSanctuaryPieceWithSinglePoolElement() {
        assertFalse(MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(null));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isSanctuaryElement(null));

        StructurePoolElement sanctuaryElement = StructurePoolElement
                .single("shinobi:myobokuzan_sanctuary")
                .apply(StructureTemplatePool.Projection.RIGID);
        StructurePoolElement otherElement = StructurePoolElement
                .single("shinobi:shinobi_watchtower")
                .apply(StructureTemplatePool.Projection.RIGID);
        StructurePoolElement emptyElement = StructurePoolElement
                .empty()
                .apply(StructureTemplatePool.Projection.RIGID);

        assertTrue(MyobokuzanSanctuaryPostProcessor.isSanctuaryElement(sanctuaryElement));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isSanctuaryElement(otherElement));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isSanctuaryElement(emptyElement));

        BoundingBox box = new BoundingBox(0, 64, 0, 16, 80, 16);
        PoolElementStructurePiece sanctuaryPiece = new PoolElementStructurePiece(
                null, sanctuaryElement, BlockPos.ZERO, 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING);
        PoolElementStructurePiece otherPiece = new PoolElementStructurePiece(
                null, otherElement, BlockPos.ZERO, 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING);

        assertTrue(MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(sanctuaryPiece));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(otherPiece));
    }

    @Test
    @DisplayName("maybeSpawnMyobokuzanBoss aborts spawn when a SageTrialBossEntity already exists in range")
    public void testMaybeSpawnMyobokuzanBossIdempotencyGuard() {
        AtomicReference<AABB> capturedBox = new AtomicReference<>();
        AtomicBoolean getLevelCalled = new AtomicBoolean(false);
        AtomicBoolean bossPresent = new AtomicBoolean(true);

        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getMinY" -> {
                            return -64;
                        }
                        case "getMaxY" -> {
                            return 320;
                        }
                        case "getBlockState" -> {
                            BlockPos p = (BlockPos) args[0];
                            // Provide solid floor at y <= 65 and air at y >= 66 for spawnY scan
                            return p.getY() <= 65 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        }
                        case "setBlock" -> {
                            return true;
                        }
                        case "getEntitiesOfClass" -> {
                            capturedBox.set((AABB) args[1]);
                            return bossPresent.get() ? List.<Object>of(new Object()) : Collections.emptyList();
                        }
                        case "getLevel" -> {
                            getLevelCalled.set(true);
                            throw new AssertionError("getLevel() should not be called when an existing boss is present");
                        }
                        default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                    }
                });

        assertTrue(MyobokuzanSanctuaryPostProcessor.hasExistingBoss(level, 8, 66, 8));
        assertNotNull(capturedBox.get());
        assertEquals(8 - 14.0D, capturedBox.get().minX, 0.001D);
        assertEquals(8 + 1 + 14.0D, capturedBox.get().maxX, 0.001D);

        BoundingBox pieceBox = new BoundingBox(0, 64, 0, 16, 80, 16);
        BoundingBox chunkBox = new BoundingBox(0, 60, 0, 15, 90, 15);
        MyobokuzanSanctuaryPostProcessor.maybeSpawnMyobokuzanBoss(level, pieceBox, chunkBox);
        assertFalse(getLevelCalled.get(),
                "maybeSpawnMyobokuzanBoss must exit before calling getLevel() when a boss already exists nearby");

        bossPresent.set(false);
        assertFalse(MyobokuzanSanctuaryPostProcessor.hasExistingBoss(level, 8, 66, 8));
    }

    @Test
    @DisplayName("pickArenaStoneBlock returns valid stone variants for dais and inner pad")
    public void testPickArenaStoneBlock() {
        for (int hash = -10; hash < 20; hash++) {
            BlockState outer = MyobokuzanSanctuaryPostProcessor.pickArenaStoneBlock(hash, false);
            assertTrue(
                    outer.is(Blocks.MOSSY_STONE_BRICKS)
                            || outer.is(Blocks.CRACKED_STONE_BRICKS)
                            || outer.is(Blocks.MOSSY_COBBLESTONE)
                            || outer.is(Blocks.STONE_BRICKS),
                    "Unexpected outer dais block: " + outer);

            BlockState inner = MyobokuzanSanctuaryPostProcessor.pickArenaStoneBlock(hash, true);
            assertTrue(
                    inner.is(Blocks.MOSSY_STONE_BRICKS)
                            || inner.is(Blocks.CRACKED_STONE_BRICKS)
                            || inner.is(Blocks.STONE_BRICKS),
                    "Unexpected inner pad block: " + inner);
        }
    }

    @Test
    @DisplayName("isProtectedSanctuaryBlock and isProtectedSanctuaryColumn preserve shrine hall blocks")
    public void testProtectedSanctuaryBlocksAndColumns() {
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.TERRACOTTA.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.RED_NETHER_BRICK_STAIRS.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.DARK_OAK_PLANKS.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.CHEST.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.GOLD_BLOCK.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                        net.minecraft.resources.Identifier.withDefaultNamespace("lightning_rod")).defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.OAK_LOG.defaultBlockState()));
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.LANTERN.defaultBlockState()));

        assertFalse(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.AIR.defaultBlockState()));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.STONE.defaultBlockState()));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.DIRT.defaultBlockState()));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryBlock(Blocks.WATER.defaultBlockState()));

        Map<BlockPos, BlockState> blocks = new HashMap<>();
        blocks.put(new BlockPos(5, 70, 5), Blocks.CHEST.defaultBlockState());
        blocks.put(new BlockPos(6, 70, 6), Blocks.STONE.defaultBlockState());

        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> {
                    if ("getBlockState".equals(method.getName())) {
                        return blocks.getOrDefault(((BlockPos) args[0]).immutable(), Blocks.AIR.defaultBlockState());
                    }
                    throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                });

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        assertTrue(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryColumn(level, cursor, 5, 5, 68, 75));
        assertFalse(MyobokuzanSanctuaryPostProcessor.isProtectedSanctuaryColumn(level, cursor, 6, 6, 68, 75));
    }

    @Test
    @DisplayName("ShinobiModGameTests.isGameTestEnabled only matches shinobi in comma-separated namespaces")
    public void testGameTestNamespaceMatching() {
        assertTrue(ShinobiModGameTests.isGameTestEnabled(true, ""));
        assertTrue(ShinobiModGameTests.isGameTestEnabled(false, "shinobi"));
        assertTrue(ShinobiModGameTests.isGameTestEnabled(false, "othermod, shinobi, thirdmod"));

        assertFalse(ShinobiModGameTests.isGameTestEnabled(false, ""));
        assertFalse(ShinobiModGameTests.isGameTestEnabled(false, "   "));
        assertFalse(ShinobiModGameTests.isGameTestEnabled(false, null));
        assertFalse(ShinobiModGameTests.isGameTestEnabled(false, "othermod"));
        assertFalse(ShinobiModGameTests.isGameTestEnabled(false, "shinobi_extra,minecraft"));
    }
}
