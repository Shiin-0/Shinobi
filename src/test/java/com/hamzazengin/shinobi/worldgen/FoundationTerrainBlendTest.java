package com.hamzazengin.shinobi.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Unit tests for shallow vs deep foundations, perimeter terrain blending, entrance clearing, rocky talus, and gap measurement.
 */
public class FoundationTerrainBlendTest {

    @BeforeAll
    static void bootstrapRegistries() {
        AnchoredJigsawTestFixture.bootstrapRegistries();
    }

    @Test
    public void testShallowGapFlushFillVsDeepOverhangPillars() {
        // 1. Gaps in 1..3 produce zero 2x2 stilt pillars in planPiecePillars
        BoundingBox shallowBox = new BoundingBox(0, 64, 0, 8, 72, 8);
        int[][] shallowBaseYs = new int[9][9];
        int[][] shallowGaps = new int[9][9];
        BlockState[][] shallowStates = new BlockState[9][9];
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                shallowBaseYs[x][z] = 64;
                shallowGaps[x][z] = 2;
                shallowStates[x][z] = Blocks.STONE_BRICKS.defaultBlockState();
            }
        }
        boolean[][] shallowMask = StructureFoundationBuilder.planPiecePillars(
                shallowBox, 0, 8, 0, 8, shallowBaseYs, shallowGaps);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                Assertions.assertFalse(shallowMask[x][z], "Shallow gap <= 3 should not spawn stilt pillars");
            }
        }

        // 2. applyPieceFoundations fills shallow gap (gap = 2) solidly down to natural ground without deep embedding
        Map<BlockPos, BlockState> shallowBlocks = new HashMap<>();
        WorldGenLevel shallowLevel = AnchoredJigsawTestFixture.createBlockMapLevel(shallowBlocks);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                shallowBlocks.put(new BlockPos(x, 64, z), Blocks.STONE_BRICKS.defaultBlockState());
                shallowBlocks.put(new BlockPos(x, 61, z), Blocks.GRASS_BLOCK.defaultBlockState());
                shallowBlocks.put(new BlockPos(x, 60, z), Blocks.DIRT.defaultBlockState());
            }
        }
        StructureFoundationBuilder.applyPieceFoundations(
                shallowLevel, new BlockPos.MutableBlockPos(), shallowBox,
                0, 8, 0, 8, 0, 36, shallowBaseYs, shallowGaps, shallowStates);

        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                Assertions.assertFalse(shallowBlocks.getOrDefault(new BlockPos(x, 63, z), Blocks.AIR.defaultBlockState()).isAir(),
                        "Shallow gap y=63 must be flush-filled");
                Assertions.assertFalse(shallowBlocks.getOrDefault(new BlockPos(x, 62, z), Blocks.AIR.defaultBlockState()).isAir(),
                        "Shallow gap y=62 must be flush-filled");
                Assertions.assertEquals(Blocks.GRASS_BLOCK, shallowBlocks.get(new BlockPos(x, 61, z)).getBlock(),
                        "Shallow flush-fill must not embed stilts into natural ground");
            }
        }

        // 3. Deep overhang (gap = 5) builds only 2x2 pillars embedded 3-4 blocks; non-pillar underside stays air
        BoundingBox deepBox = new BoundingBox(0, 64, 0, 18, 74, 18);
        int[][] deepBaseYs = new int[19][19];
        int[][] deepGaps = new int[19][19];
        BlockState[][] deepStates = new BlockState[19][19];
        Map<BlockPos, BlockState> deepBlocks = new HashMap<>();
        WorldGenLevel deepLevel = AnchoredJigsawTestFixture.createBlockMapLevel(deepBlocks);
        for (int x = 0; x < 19; x++) {
            for (int z = 0; z < 19; z++) {
                deepBaseYs[x][z] = 64;
                deepGaps[x][z] = 5;
                deepStates[x][z] = Blocks.STONE_BRICKS.defaultBlockState();
                deepBlocks.put(new BlockPos(x, 64, z), Blocks.STONE_BRICKS.defaultBlockState());
                for (int y = 58; y >= 50; y--) {
                    deepBlocks.put(new BlockPos(x, y, z), Blocks.ANDESITE.defaultBlockState());
                }
            }
        }
        StructureFoundationBuilder.applyPieceFoundations(
                deepLevel, new BlockPos.MutableBlockPos(), deepBox,
                0, 18, 0, 18, 0, 36, deepBaseYs, deepGaps, deepStates);

        // Corner 2x2 pillar at (0, 0) descends through 63..59 and embeds into andesite ground (58..56)
        for (int y = 63; y >= 56; y--) {
            BlockState placed = deepBlocks.getOrDefault(new BlockPos(0, y, 0), Blocks.AIR.defaultBlockState());
            Assertions.assertFalse(placed.isAir(), "Expected 2x2 corner pillar block at (0," + y + ",0)");
            Assertions.assertNotEquals(Blocks.ANDESITE, placed.getBlock(),
                    "Expected 2x2 pillar to embed through y=" + y);
        }
        // Phase 3C-1: continuous solid retaining foundation fills the entire footprint on deep slopes
        for (int y = 63; y >= 56; y--) {
            BlockState placed = deepBlocks.getOrDefault(new BlockPos(4, y, 4), Blocks.AIR.defaultBlockState());
            Assertions.assertFalse(placed.isAir(), "Expected solid retaining foundation at (4," + y + ",4)");
            BlockState placedFar = deepBlocks.getOrDefault(new BlockPos(13, y, 13), Blocks.AIR.defaultBlockState());
            Assertions.assertFalse(placedFar.isAir(), "Expected solid retaining foundation at (13," + y + ",13)");
        }
    }

    @Test
    public void testBlendPerimeterTerrainSlopesShallowEdgesAndPreservesCliffs() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = AnchoredJigsawTestFixture.createBlockMapLevel(blocks);

        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 25, 255, 25);
        BoundingBox pieceBox = new BoundingBox(10, 70, 10, 14, 78, 14);
        int width = 5;
        int[][] baseYs = new int[width][width];
        BlockState[][] baseStates = new BlockState[width][width];
        for (int xi = 0; xi < width; xi++) {
            for (int zi = 0; zi < width; zi++) {
                baseYs[xi][zi] = 70;
                baseStates[xi][zi] = Blocks.OAK_PLANKS.defaultBlockState();
            }
        }

        // West side (x = 7..9, z = 12): shallow grass edge (naturalGroundY = 66, edgeDrop = 4)
        for (int x = 7; x <= 9; x++) {
            blocks.put(new BlockPos(x, 66, 12), Blocks.GRASS_BLOCK.defaultBlockState());
        }

        // East side (x = 15..17, z = 12): steep cliff (naturalGroundY = 56, edgeDrop = 14 > 12)
        for (int x = 15; x <= 17; x++) {
            blocks.put(new BlockPos(x, 56, 12), Blocks.STONE.defaultBlockState());
        }

        // North side (x = 12, z = 7..9): water next to edge at y = 68
        for (int z = 7; z <= 9; z++) {
            blocks.put(new BlockPos(12, 68, z), Blocks.WATER.defaultBlockState());
            blocks.put(new BlockPos(12, 67, z), Blocks.SAND.defaultBlockState());
        }

        // South side (x = 12, z = 15..17): shallow desert edge (naturalGroundY = 67, edgeDrop = 3)
        // Protected by another StructurePiece at (12, 68..72, 16)
        for (int z = 15; z <= 17; z++) {
            blocks.put(new BlockPos(12, 67, z), Blocks.SAND.defaultBlockState());
        }
        StructurePiece adjacentPiece = new StructurePiece(
                net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.MINE_SHAFT_ROOM,
                0,
                new BoundingBox(12, 68, 16, 12, 72, 16)) {
            @Override
            protected void addAdditionalSaveData(
                    net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext ctx,
                    net.minecraft.nbt.CompoundTag tag) {
            }

            @Override
            public void postProcess(WorldGenLevel lvl,
                                    net.minecraft.world.level.StructureManager sm,
                                    net.minecraft.world.level.chunk.ChunkGenerator cg,
                                    net.minecraft.util.RandomSource rnd,
                                    BoundingBox box,
                                    net.minecraft.world.level.ChunkPos cp,
                                    BlockPos pos) {
            }
        };

        StructureFoundationBuilder.blendPerimeterTerrain(
                level, new BlockPos.MutableBlockPos(),
                new PiecesContainer(List.of(adjacentPiece)), null,
                chunkBox, pieceBox,
                10, 14, 10, 14, 0,
                baseYs, baseStates);

        // Shallow west side slopes: dist=1 (x=9) -> top 69 GRASS_BLOCK, 68 & 67 DIRT
        Assertions.assertEquals(Blocks.GRASS_BLOCK, blocks.get(new BlockPos(9, 69, 12)).getBlock());
        Assertions.assertEquals(Blocks.DIRT, blocks.get(new BlockPos(9, 68, 12)).getBlock());
        Assertions.assertEquals(Blocks.DIRT, blocks.get(new BlockPos(9, 67, 12)).getBlock());
        // dist=2 (x=8) -> top 70 - round(2*1.15) + noise
        int top8 = 70 - (int) Math.round(2.0D * 1.15D) + StructureFoundationBuilder.computeSlopeNoise(8, 12);
        if (top8 > 66) {
            Assertions.assertEquals(Blocks.GRASS_BLOCK, blocks.get(new BlockPos(8, top8, 12)).getBlock());
        }
        // dist=3 (x=7) -> top 70 - round(3*1.15) + noise
        int top7 = 70 - (int) Math.round(3.0D * 1.15D) + StructureFoundationBuilder.computeSlopeNoise(7, 12);
        if (top7 > 66) {
            Assertions.assertEquals(Blocks.GRASS_BLOCK, blocks.get(new BlockPos(7, top7, 12)).getBlock());
        }

        // Steep east cliff (edgeDrop=14 > 12) must stay completely open air (pillars not buried)
        for (int x = 15; x <= 17; x++) {
            for (int y = 57; y <= 69; y++) {
                Assertions.assertTrue(blocks.getOrDefault(new BlockPos(x, y, 12), Blocks.AIR.defaultBlockState()).isAir(),
                        "Steep cliff at (" + x + "," + y + ",12) must remain open");
            }
        }

        // Water north edge must not be filled with dirt
        Assertions.assertEquals(Blocks.WATER, blocks.get(new BlockPos(12, 68, 9)).getBlock());
        Assertions.assertTrue(blocks.getOrDefault(new BlockPos(12, 69, 9), Blocks.AIR.defaultBlockState()).isAir());

        // South desert side: z=15 blends (SAND top at 69, SANDSTONE at 68), while z=16 inside adjacentPiece is skipped
        Assertions.assertEquals(Blocks.SAND, blocks.get(new BlockPos(12, 69, 15)).getBlock());
        Assertions.assertEquals(Blocks.SANDSTONE, blocks.get(new BlockPos(12, 68, 15)).getBlock());
        Assertions.assertTrue(blocks.getOrDefault(new BlockPos(12, 68, 16), Blocks.AIR.defaultBlockState()).isAir(),
                "Must not overwrite inside adjacent StructurePiece bounding box");

        // Verify pickNaturalTerrainBlock biome matching for Badlands & Snowy ground
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        blocks.put(new BlockPos(2, 65, 2), Blocks.RED_SAND.defaultBlockState());
        Assertions.assertEquals(Blocks.RED_SAND,
                StructureFoundationBuilder.pickNaturalTerrainBlock(level, probe.set(2, 65, 2), Blocks.STONE.defaultBlockState(), 2, 2, true).getBlock());
        Assertions.assertEquals(Blocks.TERRACOTTA,
                StructureFoundationBuilder.pickNaturalTerrainBlock(level, probe.set(2, 65, 2), Blocks.STONE.defaultBlockState(), 2, 2, false).getBlock());

        blocks.put(new BlockPos(3, 90, 3), Blocks.SNOW_BLOCK.defaultBlockState());
        Assertions.assertEquals(Blocks.SNOW_BLOCK,
                StructureFoundationBuilder.pickNaturalTerrainBlock(level, probe.set(3, 90, 3), Blocks.STONE.defaultBlockState(), 3, 3, true).getBlock());
        Assertions.assertEquals(Blocks.STONE,
                StructureFoundationBuilder.pickNaturalTerrainBlock(level, probe.set(3, 90, 3), Blocks.STONE.defaultBlockState(), 3, 3, false).getBlock());
    }

    @Test
    public void testStructureEntranceClearerHelpers() {
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.OAK_STAIRS.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.STONE_BRICK_SLAB.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.POLISHED_DEEPSLATE.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.STONE_BRICKS.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.OAK_PLANKS.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.DIRT_PATH.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.DEEPSLATE_BRICKS.defaultBlockState()));
        Assertions.assertTrue(StructureEntranceClearer.isWalkableFloorBlock(Blocks.SANDSTONE.defaultBlockState()));

        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.AIR.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.OAK_LEAVES.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.OAK_FENCE.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.COBBLESTONE_WALL.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.GLASS.defaultBlockState()));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableFloorBlock(Blocks.IRON_BARS.defaultBlockState()));

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        Assertions.assertTrue(StructureEntranceClearer.isWalkableEntranceColumn(
                Blocks.STONE_BRICKS.defaultBlockState(), air, air));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableEntranceColumn(
                Blocks.STONE_BRICKS.defaultBlockState(), stone, air));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableEntranceColumn(
                Blocks.STONE_BRICKS.defaultBlockState(), air, water));
        Assertions.assertFalse(StructureEntranceClearer.isWalkableEntranceColumn(
                Blocks.OAK_FENCE.defaultBlockState(), air, air));
    }

    @Test
    public void testEntranceClearerCarvesBlockedFunnelCorridor() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = AnchoredJigsawTestFixture.createBlockMapLevel(blocks);

        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 25, 255, 25);
        BoundingBox pieceBox = new BoundingBox(5, 60, 5, 8, 68, 8);
        int[][] baseYs = new int[4][4];
        for (int xi = 0; xi < 4; xi++) {
            for (int zi = 0; zi < 4; zi++) {
                baseYs[xi][zi] = 60;
            }
        }

        // Entrance on east edge (x = 8, y = 62, z = 6) with air above
        blocks.put(new BlockPos(8, 62, 6), Blocks.STONE_BRICKS.defaultBlockState());

        // Natural hillside blocking outward steps x = 9..14
        for (int x = 9; x <= 14; x++) {
            for (int z = 4; z <= 8; z++) {
                blocks.put(new BlockPos(x, 62, z), Blocks.DIRT.defaultBlockState());
                blocks.put(new BlockPos(x, 63, z), Blocks.STONE.defaultBlockState());
                blocks.put(new BlockPos(x, 64, z), Blocks.DIRT.defaultBlockState());
            }
        }

        StructureEntranceClearer.clearBlockedEntrances(
                level, new BlockPos.MutableBlockPos(),
                new PiecesContainer(List.of()), null,
                chunkBox, pieceBox,
                5, 8, 5, 8, 0, 256, baseYs);

        // Funnel corridor must clear headroom at step 1 (x=9, z=6) and widen at step 3 (x=11, z=5..7)
        Assertions.assertTrue(blocks.get(new BlockPos(9, 63, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(9, 64, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(11, 63, 5)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(11, 63, 7)).isAir());
    }

    @Test
    public void testTerraceJitterAndExtendedBlendConstants() {
        Assertions.assertEquals(7, StructureFoundationBuilder.PERIMETER_BLEND_RADIUS);
        Assertions.assertEquals(12, StructureFoundationBuilder.PERIMETER_BLEND_MAX_DROP);

        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                int jitter = AnchoredJigsawStructure.computeTerraceJitter(x, z);
                Assertions.assertTrue(jitter >= -1 && jitter <= 1, "Terrace jitter out of [-1, 1]: " + jitter);
                Assertions.assertEquals(jitter, AnchoredJigsawStructure.computeTerraceJitter(x, z));

                int noise = StructureFoundationBuilder.computeSlopeNoise(x, z);
                Assertions.assertTrue(noise >= -1 && noise <= 1, "Slope noise out of [-1, 1]: " + noise);
                Assertions.assertEquals(noise, StructureFoundationBuilder.computeSlopeNoise(x, z));
            }
        }
    }

    @Test
    public void testRockyShellTalusSkirt() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = AnchoredJigsawTestFixture.createBlockMapLevel(blocks);

        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 20, 255, 20);
        BoundingBox pieceBox = new BoundingBox(8, 64, 8, 12, 74, 12);
        int[][] baseYs = new int[5][5];
        BlockState[][] baseStates = new BlockState[5][5];
        for (int xi = 0; xi < 5; xi++) {
            for (int zi = 0; zi < 5; zi++) {
                baseYs[xi][zi] = 64;
                baseStates[xi][zi] = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            }
        }
        // Build a 6-block tall rocky shell wall at x = 8, z = 10
        for (int y = 64; y <= 69; y++) {
            blocks.put(new BlockPos(8, y, 10), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        // Natural ground outside at y = 63
        for (int x = 4; x <= 7; x++) {
            blocks.put(new BlockPos(x, 63, 10), Blocks.GRASS_BLOCK.defaultBlockState());
        }

        StructureFoundationBuilder.softenRockyShellPerimeter(
                level, new BlockPos.MutableBlockPos(),
                new PiecesContainer(List.of()), null,
                chunkBox, pieceBox,
                8, 12, 8, 12, 0, baseYs, baseStates);

        // Talus skirt placed directly against rocky wall at x = 7, y = 64..66
        Assertions.assertFalse(blocks.getOrDefault(new BlockPos(7, 64, 10), Blocks.AIR.defaultBlockState()).isAir());
        Assertions.assertFalse(blocks.getOrDefault(new BlockPos(7, 65, 10), Blocks.AIR.defaultBlockState()).isAir());
    }

    @Test
    public void testDynamicRockyTalusRadiusAndSmoothstepSlope() {
        Assertions.assertEquals(10, StructureFoundationBuilder.PERIMETER_MAX_RADIUS);
        Assertions.assertEquals(5, StructureFoundationBuilder.computeRockyTalusRadius(4));
        Assertions.assertEquals(7, StructureFoundationBuilder.computeRockyTalusRadius(9));
        Assertions.assertEquals(10, StructureFoundationBuilder.computeRockyTalusRadius(18));
        Assertions.assertEquals(10, StructureFoundationBuilder.computeRockyTalusRadius(25));

        int rockyTopY = 82; // e.g., 18-block tall Akatsuki Hideout rocky shell above y=64
        int naturalGroundY = 64;
        int talusRadius = StructureFoundationBuilder.computeRockyTalusRadius(18);
        int nearWallY = StructureFoundationBuilder.computeRockyTalusTopY(rockyTopY, naturalGroundY, 1.0D, talusRadius, 10, 10);
        int midSlopeY = StructureFoundationBuilder.computeRockyTalusTopY(rockyTopY, naturalGroundY, 5.0D, talusRadius, 10, 10);
        int farEdgeY = StructureFoundationBuilder.computeRockyTalusTopY(rockyTopY, naturalGroundY, 9.5D, talusRadius, 10, 10);

        Assertions.assertTrue(nearWallY >= 78 && nearWallY <= 82, "Near-wall talus should reach near full rocky wall height, got " + nearWallY);
        Assertions.assertTrue(midSlopeY > naturalGroundY + 4 && midSlopeY < nearWallY,
                "Mid-slope talus should smoothly taper between nearWallY and naturalGroundY, got " + midSlopeY);
        Assertions.assertTrue(farEdgeY <= naturalGroundY + 3,
                "Far-edge talus should feather down near naturalGroundY, got " + farEdgeY);
    }

    @Test
    public void testSnowySurfaceDetectionAndTalusCapping() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = AnchoredJigsawTestFixture.createBlockMapLevel(blocks);
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        blocks.put(new BlockPos(2, 70, 2), Blocks.SNOW_BLOCK.defaultBlockState());
        Assertions.assertTrue(StructureFoundationBuilder.isSnowySurface(level, probe, 2, 70, 2));

        blocks.put(new BlockPos(4, 70, 4), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(4, 71, 4), Blocks.SNOW.defaultBlockState());
        Assertions.assertTrue(StructureFoundationBuilder.isSnowySurface(level, probe, 4, 70, 4));

        blocks.put(new BlockPos(6, 70, 6), Blocks.GRASS_BLOCK.defaultBlockState());
        Assertions.assertFalse(StructureFoundationBuilder.isSnowySurface(level, probe, 6, 70, 6));

        // Cross-chunk snowy talus: piece is in x=16..20, chunkBox is x=0..15 (baseYs == null)
        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 15, 255, 25);
        BoundingBox pieceBox = new BoundingBox(16, 64, 8, 20, 82, 12);
        for (int y = 64; y <= 76; y++) {
            blocks.put(new BlockPos(16, y, 10), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
        for (int x = 8; x <= 15; x++) {
            blocks.put(new BlockPos(x, 63, 10), Blocks.SNOW_BLOCK.defaultBlockState());
        }

        StructureFoundationBuilder.softenRockyShellPerimeter(
                level, new BlockPos.MutableBlockPos(),
                new PiecesContainer(List.of()), null,
                chunkBox, pieceBox,
                1, 0, 1, 0, 0, null, null);

        // Adjacent chunk at x=15, z=10 must receive a talus slope capped with SNOW_BLOCK and a SNOW layer above
        int talusRadius = StructureFoundationBuilder.computeRockyTalusRadius(13);
        int expectedTopY = StructureFoundationBuilder.computeRockyTalusTopY(76, 63, 1.0D, talusRadius, 15, 10);
        Assertions.assertEquals(Blocks.SNOW_BLOCK, blocks.get(new BlockPos(15, expectedTopY, 10)).getBlock());
        Assertions.assertEquals(Blocks.SNOW, blocks.get(new BlockPos(15, expectedTopY + 1, 10)).getBlock());
    }

    @Test
    public void testMeasureFoundationGapPiercesThinCrust() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = AnchoredJigsawTestFixture.createBlockMapLevel(blocks);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // Thin 2-block dirt crust directly beneath baseY=70 (y=69, 68), then air gap (67..61),
        // then real solid stone ground at y=60..55 (6 consecutive solid blocks)
        blocks.put(new BlockPos(5, 69, 5), Blocks.DIRT.defaultBlockState());
        blocks.put(new BlockPos(5, 68, 5), Blocks.DIRT.defaultBlockState());
        for (int y = 60; y >= 55; y--) {
            blocks.put(new BlockPos(5, y, 5), Blocks.STONE.defaultBlockState());
        }

        int gap = StructureFoundationBuilder.measureFoundationGap(level, cursor, 5, 70, 5, 0, 36);
        Assertions.assertEquals(9, gap, "Expected scan to pierce 2-block thin crust and stop at real stone top (y=60)");

        // Solid ground right below baseY (4+ consecutive solid blocks at y=69..66) -> gap == 0
        for (int y = 69; y >= 66; y--) {
            blocks.put(new BlockPos(8, y, 8), Blocks.STONE.defaultBlockState());
        }
        int solidGap = StructureFoundationBuilder.measureFoundationGap(level, cursor, 8, 70, 8, 0, 36);
        Assertions.assertEquals(0, solidGap, "Expected 4 consecutive solid blocks immediately below baseY to report gap=0");
    }

}
