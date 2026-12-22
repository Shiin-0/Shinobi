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
 * Unit tests for {@link AnchoredJigsawStructure} foundation classification, proportional 2x2 corner-first
 * pillar grid, convex overhang corner detection, overhang clearing classification, water edge framing,
 * water/lava filtering, material selection, and structure JSON terrain adaptation.
 */
public class AnchoredJigsawStructureTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void testFoundationReplaceableAndStructuralBase() {
        Assertions.assertFalse(AnchoredJigsawStructure.isStructuralBase(Blocks.AIR.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isStructuralBase(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isStructuralBase(Blocks.LAVA.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isStructuralBase(Blocks.STONE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isStructuralBase(Blocks.SANDSTONE.defaultBlockState()));

        Assertions.assertTrue(AnchoredJigsawStructure.isFoundationReplaceable(Blocks.AIR.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isFoundationReplaceable(Blocks.WATER.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isFoundationReplaceable(Blocks.LAVA.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isFoundationReplaceable(Blocks.STONE.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isFoundationReplaceable(Blocks.DEEPSLATE.defaultBlockState()));
    }

    @Test
    public void testPickFoundationBlockMatchesTheme() {
        BlockState sand = AnchoredJigsawStructure.pickFoundationBlock(Blocks.SANDSTONE.defaultBlockState(), 0, 60, 0, 0);
        Assertions.assertEquals(Blocks.SANDSTONE, sand.getBlock());

        BlockState darkShallow = AnchoredJigsawStructure.pickFoundationBlock(Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 0, 40, 0, 0);
        Assertions.assertEquals(Blocks.COBBLED_DEEPSLATE, darkShallow.getBlock());

        BlockState darkDeep = AnchoredJigsawStructure.pickFoundationBlock(Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 0, 40, 0, 5);
        Assertions.assertEquals(Blocks.DEEPSLATE, darkDeep.getBlock());

        BlockState dirtShallow = AnchoredJigsawStructure.pickFoundationBlock(Blocks.GRASS_BLOCK.defaultBlockState(), 0, 64, 0, 0);
        Assertions.assertEquals(Blocks.DIRT, dirtShallow.getBlock());

        BlockState dirtDeep = AnchoredJigsawStructure.pickFoundationBlock(Blocks.GRASS_BLOCK.defaultBlockState(), 0, 64, 0, 4);
        Assertions.assertEquals(Blocks.STONE, dirtDeep.getBlock());
    }

    @Test
    public void testProportionalTwoByTwoPillarSizeAndAxisGridSpacing() {
        // Always proportional 2x2 regardless of gap depth or piece width
        Assertions.assertEquals(2, AnchoredJigsawStructure.selectPillarSize(1, 13));
        Assertions.assertEquals(2, AnchoredJigsawStructure.selectPillarSize(21, 20));
        Assertions.assertEquals(2, AnchoredJigsawStructure.selectPillarSize(34, 48));

        int stride = AnchoredJigsawStructure.computePillarStride(AnchoredJigsawStructure.PILLAR_SIZE);
        Assertions.assertEquals(8, stride);
        Assertions.assertTrue(stride - AnchoredJigsawStructure.PILLAR_SIZE >= AnchoredJigsawStructure.MIN_COLUMN_CLEAR_GAP);

        // Verify computeAxisPillarStarts across typical and negative ranges
        int[][] ranges = {
                {0, 12},     // 13 wide
                {0, 14},     // 15 wide
                {0, 15},     // 16 wide
                {0, 18},     // 19 wide
                {-100, -42}, // 59 wide negative coordinates
                {-15, 20}    // 36 wide spanning zero
        };
        for (int[] range : ranges) {
            int min = range[0];
            int max = range[1];
            int[] starts = AnchoredJigsawStructure.computeAxisPillarStarts(
                    min, max, AnchoredJigsawStructure.PILLAR_SIZE, AnchoredJigsawStructure.MIN_COLUMN_CLEAR_GAP);
            Assertions.assertTrue(starts.length >= 2, "Expected corner starts for [" + min + ".." + max + "]");
            Assertions.assertEquals(min, starts[0]);
            Assertions.assertEquals(max - AnchoredJigsawStructure.PILLAR_SIZE + 1, starts[starts.length - 1]);

            for (int i = 1; i < starts.length; i++) {
                int clearGap = starts[i] - (starts[i - 1] + AnchoredJigsawStructure.PILLAR_SIZE);
                Assertions.assertTrue(clearGap >= AnchoredJigsawStructure.MIN_COLUMN_CLEAR_GAP,
                        "Expected >= 5 blocks clear gap in [" + min + ".." + max + "], got " + clearGap);
            }
        }

        // Exact check for 19-wide piece: corners at 0..1 and 17..18, center at 9..10
        int[] starts19 = AnchoredJigsawStructure.computeAxisPillarStarts(0, 18, 2, 5);
        Assertions.assertArrayEquals(new int[]{0, 9, 17}, starts19);
        Assertions.assertTrue(AnchoredJigsawStructure.isOnPiecePillarGrid(0, 17, starts19, starts19, 2));
        Assertions.assertTrue(AnchoredJigsawStructure.isOnPiecePillarGrid(9, 10, starts19, starts19, 2));
        Assertions.assertFalse(AnchoredJigsawStructure.isOnPiecePillarGrid(4, 0, starts19, starts19, 2));
    }

    @Test
    public void testPlanPiecePillarsCornerFirstAndNoDoubleThickPillars() {
        BoundingBox pieceBox = new BoundingBox(0, 60, 0, 18, 72, 18);
        int width = 19;
        int depth = 19;
        int[][] baseYs = new int[width][depth];
        int[][] gapDepths = new int[width][depth];
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                baseYs[x][z] = 60;
                gapDepths[x][z] = 6;
            }
        }

        boolean[][] mask = AnchoredJigsawStructure.planPiecePillars(pieceBox, 0, 18, 0, 18, baseYs, gapDepths);

        // All 4 2x2 corners + center must be marked, and every run of true cells along X or Z is exactly 2
        Assertions.assertTrue(mask[0][0] && mask[1][1]);
        Assertions.assertTrue(mask[17][0] && mask[18][1]);
        Assertions.assertTrue(mask[0][17] && mask[1][18]);
        Assertions.assertTrue(mask[17][17] && mask[18][18]);
        Assertions.assertTrue(mask[9][9] && mask[10][10]);

        for (int x = 0; x < width; x++) {
            int run = 0;
            for (int z = 0; z < depth; z++) {
                if (mask[x][z]) {
                    run++;
                    Assertions.assertTrue(run <= 2, "Pillar thickness exceeded 2 at x=" + x + ", z=" + z);
                } else {
                    run = 0;
                }
            }
        }
    }

    @Test
    public void testConvexOverhangCornerDetection() {
        Assertions.assertTrue(AnchoredJigsawStructure.isConvexFootprintCorner(true, true, false, true, false));
        Assertions.assertTrue(AnchoredJigsawStructure.isConvexFootprintCorner(true, false, true, false, true));
        Assertions.assertFalse(AnchoredJigsawStructure.isConvexFootprintCorner(false, true, false, true, false));
        Assertions.assertFalse(AnchoredJigsawStructure.isConvexFootprintCorner(true, true, false, false, false));
        Assertions.assertFalse(AnchoredJigsawStructure.isConvexFootprintCorner(true, false, false, false, false));

        // L-shaped footprint: [0..14, 0..14] with [0..6, 0..6] cut out so (7, 0) and (0, 7) are convex corners
        BoundingBox pieceBox = new BoundingBox(0, 60, 0, 14, 70, 14);
        int[][] baseYs = new int[15][15];
        int[][] gapDepths = new int[15][15];
        for (int x = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) {
                boolean occupied = !(x <= 6 && z <= 6);
                baseYs[x][z] = occupied ? 60 : -1;
                gapDepths[x][z] = occupied ? 5 : 0;
            }
        }

        boolean[][] mask = AnchoredJigsawStructure.planPiecePillars(pieceBox, 0, 14, 0, 14, baseYs, gapDepths);
        // Cutout convex overhang corners (7, 0) and (0, 7) must receive 2x2 support pillars
        Assertions.assertTrue(mask[7][0] && mask[8][1], "Expected 2x2 pillar at convex corner (7, 0)");
        Assertions.assertTrue(mask[0][7] && mask[1][8], "Expected 2x2 pillar at convex corner (0, 7)");
        // Outer corners (13..14, 0..1), (0..1, 13..14), (13..14, 13..14) must also be supported
        Assertions.assertTrue(mask[13][0] && mask[14][1]);
        Assertions.assertTrue(mask[0][13] && mask[1][14]);
        Assertions.assertTrue(mask[13][13] && mask[14][14]);
    }

    @Test
    public void testPriority4SupportsInteriorRavineAndChunkClippedOverhangs() {
        // Case 1: 19x19 piece where only an interior patch [3..7, 3..7] overhangs a ravine
        // (none of xStarts/zStarts = {0..1, 9..10, 17..18} intersect [3..7, 3..7], and perimeter is grounded)
        BoundingBox fullBox = new BoundingBox(0, 60, 0, 18, 72, 18);
        int[][] baseYs = new int[19][19];
        int[][] gapDepths = new int[19][19];
        for (int x = 0; x < 19; x++) {
            for (int z = 0; z < 19; z++) {
                baseYs[x][z] = 60;
                gapDepths[x][z] = (x >= 3 && x <= 7 && z >= 3 && z <= 7) ? 6 : 0;
            }
        }
        boolean[][] ravineMask = AnchoredJigsawStructure.planPiecePillars(fullBox, 0, 18, 0, 18, baseYs, gapDepths);
        assertEveryOverhangHasNearbyPillar(ravineMask, baseYs, gapDepths, StructureFoundationBuilder.OVERHANG_SUPPORT_RADIUS);
        assertMaxPillarRunAtMostTwo(ravineMask);

        // Case 2: Chunk-clipped wing [12..15, 2..7] inside chunk [0..15, 0..15] of pieceBox [0..20, 60..70, 0..20]
        // where [0..11, 0..15] is grounded and x=12..15 outside z=2..7 is empty
        BoundingBox chunkClippedPiece = new BoundingBox(0, 60, 0, 20, 70, 20);
        int[][] wingBaseYs = new int[16][16];
        int[][] wingGaps = new int[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (x <= 11) {
                    wingBaseYs[x][z] = 60;
                    wingGaps[x][z] = 0;
                } else if (z >= 2 && z <= 7) {
                    wingBaseYs[x][z] = 60;
                    wingGaps[x][z] = 7;
                } else {
                    wingBaseYs[x][z] = -1;
                    wingGaps[x][z] = 0;
                }
            }
        }
        boolean[][] wingMask = AnchoredJigsawStructure.planPiecePillars(
                chunkClippedPiece, 0, 15, 0, 15, wingBaseYs, wingGaps);
        assertEveryOverhangHasNearbyPillar(wingMask, wingBaseYs, wingGaps, StructureFoundationBuilder.OVERHANG_SUPPORT_RADIUS);
        assertMaxPillarRunAtMostTwo(wingMask);
    }

    @Test
    public void testPriority4SupportsCantileveredEdgeWithoutMerging() {
        // Straight cantilevered ledge at z=11..12 across x=0..18 where z=0..10 is grounded and z=13..18 is empty
        BoundingBox pieceBox = new BoundingBox(0, 60, 0, 18, 72, 18);
        int[][] baseYs = new int[19][19];
        int[][] gapDepths = new int[19][19];
        for (int x = 0; x < 19; x++) {
            for (int z = 0; z < 19; z++) {
                if (z <= 10) {
                    baseYs[x][z] = 60;
                    gapDepths[x][z] = 0;
                } else if (z <= 12) {
                    baseYs[x][z] = 60;
                    gapDepths[x][z] = 5;
                } else {
                    baseYs[x][z] = -1;
                    gapDepths[x][z] = 0;
                }
            }
        }
        boolean[][] mask = AnchoredJigsawStructure.planPiecePillars(pieceBox, 0, 18, 0, 18, baseYs, gapDepths);
        assertEveryOverhangHasNearbyPillar(mask, baseYs, gapDepths, StructureFoundationBuilder.OVERHANG_SUPPORT_RADIUS);
        assertMaxPillarRunAtMostTwo(mask);
    }

    private static void assertEveryOverhangHasNearbyPillar(boolean[][] mask,
                                                           int[][] baseYs,
                                                           int[][] gapDepths,
                                                           int maxChebyshevDist) {
        int width = mask.length;
        int depth = mask[0].length;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (baseYs[x][z] < 0 || gapDepths[x][z] <= 0) {
                    continue;
                }
                boolean supported = false;
                for (int px = Math.max(0, x - maxChebyshevDist); px <= Math.min(width - 1, x + maxChebyshevDist) && !supported; px++) {
                    for (int pz = Math.max(0, z - maxChebyshevDist); pz <= Math.min(depth - 1, z + maxChebyshevDist); pz++) {
                        if (mask[px][pz]) {
                            supported = true;
                            break;
                        }
                    }
                }
                Assertions.assertTrue(supported,
                        "Overhanging cell (" + x + ", " + z + ") has no pillar within " + maxChebyshevDist + " blocks");
            }
        }
    }

    private static void assertMaxPillarRunAtMostTwo(boolean[][] mask) {
        int width = mask.length;
        int depth = mask[0].length;
        for (int x = 0; x < width; x++) {
            int run = 0;
            for (int z = 0; z < depth; z++) {
                run = mask[x][z] ? run + 1 : 0;
                Assertions.assertTrue(run <= 2, "Pillar Z-run exceeded 2 at x=" + x + ", z=" + z);
            }
        }
        for (int z = 0; z < depth; z++) {
            int run = 0;
            for (int x = 0; x < width; x++) {
                run = mask[x][z] ? run + 1 : 0;
                Assertions.assertTrue(run <= 2, "Pillar X-run exceeded 2 at x=" + x + ", z=" + z);
            }
        }
    }

    @Test
    public void testNaturalOverhangBlockClassification() {
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STONE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.TERRACOTTA.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                        net.minecraft.resources.Identifier.withDefaultNamespace("orange_terracotta")).defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.RED_SAND.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.SANDSTONE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DIRT.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.GRASS_BLOCK.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.ANDESITE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DEEPSLATE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.IRON_ORE.defaultBlockState()));

        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.AIR.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STONE_BRICKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_FENCE.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.LANTERN.defaultBlockState()));
    }

    @Test
    public void testWaterEdgeFramingHelper() {
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();

        // Basin water adjacent to air should be framed
        Assertions.assertTrue(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, air, stone, stone, 65, 60));
        // Bottom layer of a 2-deep pool (y <= minY + 6, water above) should still be framed
        Assertions.assertTrue(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, water, stone, stone, 65, 60));

        // Adjacent water-to-water (jigsaw river connection) must stay open
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, water, air, stone, stone, 65, 60));
        // Already framed by solid block
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, stone, air, stone, stone, 65, 60));
        // Non-water source block
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(stone, air, air, stone, stone, 65, 60));
        // Waterfall cascade (y > minY + 6 with water above/below) must not be bricked up
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, water, water, stone, 80, 60));
        // Water directly below neighbor air (waterfall splash) must not be sealed
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, air, stone, water, 65, 60));
    }

    @Test
    public void testCornerPillarPointAndDirectPillarEmbedDepth() {
        int minX = 100;
        int maxX = 116;
        int minZ = 200;
        int maxZ = 216;
        int pillarSize = AnchoredJigsawStructure.selectPillarSize(1, 16);
        Assertions.assertEquals(2, pillarSize);

        // All four 2x2 outer footprint corners must be corner pillars
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(100, 200, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(101, 201, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(115, 200, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(116, 201, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(100, 215, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(101, 216, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(115, 215, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertTrue(AnchoredJigsawStructure.isCornerPillarPoint(116, 216, minX, maxX, minZ, maxZ, pillarSize));

        // Mid-edge, interior, out-of-bounds, and invalid pillarSize are not corner pillars
        Assertions.assertFalse(AnchoredJigsawStructure.isCornerPillarPoint(108, 200, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertFalse(AnchoredJigsawStructure.isCornerPillarPoint(100, 208, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertFalse(AnchoredJigsawStructure.isCornerPillarPoint(104, 204, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertFalse(AnchoredJigsawStructure.isCornerPillarPoint(99, 200, minX, maxX, minZ, maxZ, pillarSize));
        Assertions.assertFalse(AnchoredJigsawStructure.isCornerPillarPoint(100, 200, minX, maxX, minZ, maxZ, 0));

        // Direct pillar embed depth (3-4 blocks) applies to all pillars (including gap >= 1)
        int embedEven = AnchoredJigsawStructure.computeTier2EmbedDepth(10, 20);
        int embedOdd = AnchoredJigsawStructure.computeTier2EmbedDepth(10, 21);
        Assertions.assertTrue(embedEven >= 3 && embedEven <= 4);
        Assertions.assertTrue(embedOdd >= 3 && embedOdd <= 4);
    }

    @Test
    public void testAllStructureJsonsUseExpectedTerrainAdaptation() throws IOException {
        Path structureDir = Path.of("src/main/resources/data/shinobi/worldgen/structure");
        Assertions.assertTrue(Files.isDirectory(structureDir), "Expected structure directory at " + structureDir);

        List<Path> jsonFiles;
        try (Stream<Path> paths = Files.list(structureDir)) {
            jsonFiles = paths.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }

        List<String> noneAdaptationFiles = List.of(
                "kiri_village.json",
                "valley_of_the_end.json"
        );
        Assertions.assertEquals(10, jsonFiles.size(), "Expected 10 structure JSON files");
        for (Path jsonFile : jsonFiles) {
            String content = Files.readString(jsonFile);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            Assertions.assertTrue(obj.has("terrain_adaptation"), "Missing terrain_adaptation in " + jsonFile.getFileName());
            String fileName = jsonFile.getFileName().toString();
            String expected = "kumo_village.json".equals(fileName)
                    ? "beard_box"
                    : (noneAdaptationFiles.contains(fileName) ? "none" : "beard_thin");
            Assertions.assertEquals(expected, obj.get("terrain_adaptation").getAsString(),
                    "Expected terrain_adaptation=" + expected + " in " + fileName);
        }
    }

    @Test
    public void testWaterAndLavaDetectionHelpers() {
        Assertions.assertTrue(AnchoredJigsawStructure.isLavaBlock(Blocks.LAVA.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isLavaBlock(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isLavaBlock(Blocks.STONE.defaultBlockState()));

        // Strict center water check when allowShallowWater == false (depth must be 0)
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectCenterWater(false, 64, 64));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectCenterWater(false, 65, 64));

        // Shallow water allowed up to 6 blocks when allowShallowWater == true
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectCenterWater(true, 68, 62));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectCenterWater(true, 69, 62));

        // Perimeter sample rejection threshold (deepWaterLimit = 1 when allowShallowWater == false)
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectWaterSample(64, 64, 1));
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectWaterSample(65, 64, 1));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectWaterSample(66, 64, 1));
    }

    @Test
    public void testComputeSafeVerticalShift() {
        int seaLevel = 62;

        // Never shift downward negatively when already above seaLevel + 1
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-10, 75, seaLevel, false));
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-1, 63, seaLevel, false));

        // Clamp positive upward shifts to [0, 4]
        Assertions.assertEquals(2, AnchoredJigsawStructure.computeSafeVerticalShift(2, 70, seaLevel, false));
        Assertions.assertEquals(4, AnchoredJigsawStructure.computeSafeVerticalShift(8, 70, seaLevel, false));

        // Lift structures at or below seaLevel up to seaLevel + 1 (63)
        Assertions.assertEquals(1, AnchoredJigsawStructure.computeSafeVerticalShift(0, 62, seaLevel, false));
        Assertions.assertEquals(4, AnchoredJigsawStructure.computeSafeVerticalShift(-5, 59, seaLevel, false));
        Assertions.assertEquals(3, AnchoredJigsawStructure.computeSafeVerticalShift(1, 60, seaLevel, false));

        // Preserve valley_of_the_end sunken offset (no sea-level lift, still no downward burial)
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-5, 58, seaLevel, true));
        Assertions.assertEquals(2, AnchoredJigsawStructure.computeSafeVerticalShift(2, 58, seaLevel, true));
    }

    @Test
    public void testClearOverheadNaturalTerrainWithoutAirGapAndTerracedBorder() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> blocks.getOrDefault(((BlockPos) args[0]).immutable(), Blocks.AIR.defaultBlockState());
                    case "setBlock" -> {
                        blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                        yield true;
                    }
                    default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                });

        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 15, 255, 15);
        BoundingBox pieceBox = new BoundingBox(5, 60, 5, 8, 65, 8);

        // Place structure roof at y = 65 (no air gap between roof and natural overhang)
        blocks.put(new BlockPos(6, 65, 6), Blocks.OAK_PLANKS.defaultBlockState());
        // Terracotta and stone sitting directly on pieceBox.maxY() + 1 = 66 with NO air gap
        blocks.put(new BlockPos(6, 66, 6), Blocks.TERRACOTTA.defaultBlockState());
        blocks.put(new BlockPos(6, 67, 6), Blocks.STONE.defaultBlockState());
        // Floating water above pieceBox.maxY()
        blocks.put(new BlockPos(6, 68, 6), Blocks.WATER.defaultBlockState());

        // Organic Euclidean border at dist = 1 (x = 4, z = 6): clears from minY + 3 + round(1.0 * 1.65) = 65 upward
        blocks.put(new BlockPos(4, 64, 6), Blocks.DIRT.defaultBlockState());
        blocks.put(new BlockPos(4, 65, 6), Blocks.TERRACOTTA.defaultBlockState());
        blocks.put(new BlockPos(4, 66, 6), Blocks.STONE.defaultBlockState());

        // Organic Euclidean border at dist = 2 (x = 3, z = 6): clears from minY + 3 + round(2.0 * 1.65) + organicNoise upward
        blocks.put(new BlockPos(3, 64, 6), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(3, 65, 6), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(3, 66, 6), Blocks.STONE.defaultBlockState());

        int[][] baseYs = new int[4][4];
        for (int xi = 0; xi < 4; xi++) {
            for (int zi = 0; zi < 4; zi++) {
                baseYs[xi][zi] = 60;
            }
        }

        AnchoredJigsawStructure.clearOverheadNaturalTerrain(
                level,
                new BlockPos.MutableBlockPos(),
                chunkBox,
                new PiecesContainer(List.of()),
                null,
                pieceBox,
                5, 8, 5, 8,
                65,
                256,
                baseYs
        );

        // Roof preserved, direct-contact overhang and water cleared despite zero air gap
        Assertions.assertEquals(Blocks.OAK_PLANKS, blocks.get(new BlockPos(6, 65, 6)).getBlock());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 66, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 67, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 68, 6)).isAir());

        // Gentler Euclidean border checks (exposed dirt converts to grass; dist >= 2 applies organic noise)
        Assertions.assertEquals(Blocks.GRASS_BLOCK, blocks.get(new BlockPos(4, 64, 6)).getBlock());
        Assertions.assertTrue(blocks.get(new BlockPos(4, 65, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(4, 66, 6)).isAir());
        int expectedStartDist2 = 60 + 3 + (int) Math.round(2.0D * 1.65D)
                + (int) Math.round(StructureFoundationBuilder.computeOrganicNoise(3, 6));
        Assertions.assertEquals(Blocks.STONE, blocks.get(new BlockPos(3, 64, 6)).getBlock());
        if (expectedStartDist2 <= 66) {
            Assertions.assertTrue(blocks.get(new BlockPos(3, 66, 6)).isAir());
        } else {
            Assertions.assertEquals(Blocks.STONE, blocks.get(new BlockPos(3, 66, 6)).getBlock());
        }
    }

    @Test
    public void testSurfaceWithinBounds() {
        Assertions.assertFalse(AnchoredJigsawStructure.isSurfaceWithinBounds(84, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(85, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(120, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(200, 85, 200));
        Assertions.assertFalse(AnchoredJigsawStructure.isSurfaceWithinBounds(201, 85, 200));

        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(64, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    public void testMyobokuzanShrineJsonHeightAndBiomes() throws IOException {
        Path shrineJson = Path.of("src/main/resources/data/shinobi/worldgen/structure/myobokuzan_shrine.json");
        Assertions.assertTrue(Files.exists(shrineJson), "Expected myobokuzan_shrine.json at " + shrineJson);

        JsonObject obj = JsonParser.parseString(Files.readString(shrineJson)).getAsJsonObject();
        Assertions.assertEquals(70, obj.get("min_surface_y").getAsInt());
        Assertions.assertEquals(22, obj.get("max_height_variance").getAsInt());
        Assertions.assertEquals(24, obj.get("sample_radius").getAsInt());
        Assertions.assertEquals("beard_thin", obj.get("terrain_adaptation").getAsString());

        Assertions.assertEquals("#shinobi:has_structure/myobokuzan_shrine", obj.get("biomes").getAsString());

        Path uchihaJsonPath = Path.of("src/main/resources/data/shinobi/worldgen/structure/uchiha_shrine.json");
        Assertions.assertTrue(Files.exists(uchihaJsonPath), "Expected uchiha_shrine.json at " + uchihaJsonPath);
        JsonObject uchihaObj = JsonParser.parseString(Files.readString(uchihaJsonPath)).getAsJsonObject();
        Assertions.assertEquals(112, uchihaObj.get("max_distance_from_center").getAsInt());
        Assertions.assertEquals(24, uchihaObj.get("sample_radius").getAsInt());
        Assertions.assertEquals(14, uchihaObj.get("max_height_variance").getAsInt());
        Assertions.assertEquals(40, uchihaObj.get("max_foundation_depth").getAsInt());
        Assertions.assertEquals("beard_thin", uchihaObj.get("terrain_adaptation").getAsString());
    }

    @Test
    public void testSplitCrossExcludedStructureSetsDecodeCleanly() throws IOException {
        Path setDir = Path.of("src/main/resources/data/shinobi/worldgen/structure_set");
        Assertions.assertFalse(Files.exists(setDir.resolve("shinobi_structures.json")),
                "Legacy shinobi_structures.json must be removed");

        Path villagesPath = setDir.resolve("shinobi_villages.json");
        Path landmarksPath = setDir.resolve("shinobi_landmarks.json");
        Assertions.assertTrue(Files.isRegularFile(villagesPath), "Expected shinobi_villages.json at " + villagesPath);
        Assertions.assertTrue(Files.isRegularFile(landmarksPath), "Expected shinobi_landmarks.json at " + landmarksPath);

        HolderGetter<Structure> structureGetter = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Structure>> get(ResourceKey<Structure> key) {
                return Optional.of(Holder.Reference.createStandAlone(this, key));
            }

            @Override
            public Optional<HolderSet.Named<Structure>> get(TagKey<Structure> tagKey) {
                return Optional.of(HolderSet.emptyNamed(this, tagKey));
            }
        };
        HolderGetter<StructureSet> structureSetGetter = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<StructureSet>> get(ResourceKey<StructureSet> key) {
                return Optional.of(Holder.Reference.createStandAlone(this, key));
            }

            @Override
            public Optional<HolderSet.Named<StructureSet>> get(TagKey<StructureSet> tagKey) {
                return Optional.of(HolderSet.emptyNamed(this, tagKey));
            }
        };
        RegistryOps<JsonElement> registryOps = RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @SuppressWarnings("unchecked")
            @Override
            public <T> Optional<HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> registryKey) {
                if (Registries.STRUCTURE.equals(registryKey)) {
                    return Optional.of((HolderGetter<T>) structureGetter);
                }
                if (Registries.STRUCTURE_SET.equals(registryKey)) {
                    return Optional.of((HolderGetter<T>) structureSetGetter);
                }
                return Optional.empty();
            }
        });

        JsonElement villagesJson = JsonParser.parseString(Files.readString(villagesPath));
        DataResult<StructureSet> villagesResult = StructureSet.DIRECT_CODEC.parse(registryOps, villagesJson);
        Assertions.assertTrue(villagesResult.result().isPresent(),
                "Failed to decode shinobi_villages.json via StructureSet.DIRECT_CODEC: "
                        + villagesResult.error().map(DataResult.Error::message).orElse(""));
        StructureSet villages = villagesResult.result().get();
        Assertions.assertEquals(5, villages.structures().size());
        Assertions.assertInstanceOf(RandomSpreadStructurePlacement.class, villages.placement());
        RandomSpreadStructurePlacement villagePlacement = (RandomSpreadStructurePlacement) villages.placement();
        Assertions.assertEquals(40, villagePlacement.spacing());
        Assertions.assertEquals(20, villagePlacement.separation());
        JsonObject villageExclusion = villagesJson.getAsJsonObject().getAsJsonObject("placement").getAsJsonObject("exclusion_zone");
        Assertions.assertEquals(10, villageExclusion.get("chunk_count").getAsInt());
        Assertions.assertEquals("minecraft:villages", villageExclusion.get("other_set").getAsString());

        JsonElement landmarksJson = JsonParser.parseString(Files.readString(landmarksPath));
        DataResult<StructureSet> landmarksResult = StructureSet.DIRECT_CODEC.parse(registryOps, landmarksJson);
        Assertions.assertTrue(landmarksResult.result().isPresent(),
                "Failed to decode shinobi_landmarks.json via StructureSet.DIRECT_CODEC: "
                        + landmarksResult.error().map(DataResult.Error::message).orElse(""));
        StructureSet landmarks = landmarksResult.result().get();
        Assertions.assertEquals(5, landmarks.structures().size());
        Assertions.assertInstanceOf(RandomSpreadStructurePlacement.class, landmarks.placement());
        RandomSpreadStructurePlacement landmarkPlacement = (RandomSpreadStructurePlacement) landmarks.placement();
        Assertions.assertEquals(36, landmarkPlacement.spacing());
        Assertions.assertEquals(18, landmarkPlacement.separation());
        JsonObject landmarkExclusion = landmarksJson.getAsJsonObject().getAsJsonObject("placement").getAsJsonObject("exclusion_zone");
        Assertions.assertEquals(12, landmarkExclusion.get("chunk_count").getAsInt());
        Assertions.assertEquals("shinobi:shinobi_villages", landmarkExclusion.get("other_set").getAsString());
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
        WorldGenLevel shallowLevel = createBlockMapLevel(shallowBlocks);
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
        WorldGenLevel deepLevel = createBlockMapLevel(deepBlocks);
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
        WorldGenLevel level = createBlockMapLevel(blocks);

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
        WorldGenLevel level = createBlockMapLevel(blocks);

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
        WorldGenLevel level = createBlockMapLevel(blocks);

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
    public void testExpandedChunkBoundaryIntersectionHelper() {
        BoundingBox pieceBox = new BoundingBox(16, 60, 16, 31, 90, 31);
        BoundingBox adjacentChunk = new BoundingBox(0, 0, 16, 15, 255, 31);
        BoundingBox farChunk = new BoundingBox(-16, 0, 16, -1, 255, 31);
        BoundingBox verticalDisjointChunk = new BoundingBox(0, 100, 16, 15, 255, 31);

        // Piece does not intersect adjacentChunk directly, but does when expanded by PERIMETER_MAX_RADIUS (10)
        Assertions.assertFalse(pieceBox.intersects(adjacentChunk));
        Assertions.assertTrue(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, adjacentChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));

        // Chunk 17 blocks away is outside PERIMETER_MAX_RADIUS
        Assertions.assertFalse(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, farChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));

        // Vertically disjoint chunk must not intersect
        Assertions.assertFalse(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, verticalDisjointChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));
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
        WorldGenLevel level = createBlockMapLevel(blocks);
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
        WorldGenLevel level = createBlockMapLevel(blocks);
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

    @Test
    public void testIwaVillageBiomeTagExcludesMeadow() throws IOException {
        Path tagPath = Path.of("src/main/resources/data/shinobi/tags/worldgen/biome/has_structure/iwa_village.json");
        Assertions.assertTrue(Files.exists(tagPath), "Expected iwa_village biome tag at " + tagPath);

        JsonObject obj = JsonParser.parseString(Files.readString(tagPath)).getAsJsonObject();
        List<String> values = obj.getAsJsonArray("values").asList().stream()
                .map(JsonElement::getAsString)
                .toList();
        Assertions.assertFalse(values.contains("minecraft:meadow"), "iwa_village must not spawn in minecraft:meadow");
        Assertions.assertTrue(values.contains("minecraft:stony_peaks"));
        Assertions.assertTrue(values.contains("minecraft:windswept_hills"));
        Assertions.assertTrue(values.contains("minecraft:windswept_gravelly_hills"));
        Assertions.assertTrue(values.contains("minecraft:badlands"));
        Assertions.assertTrue(values.contains("minecraft:eroded_badlands"));
        Assertions.assertTrue(values.contains("minecraft:wooded_badlands"));
    }

    private static WorldGenLevel createBlockMapLevel(Map<BlockPos, BlockState> blocks) {
        return (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> blocks.getOrDefault(((BlockPos) args[0]).immutable(), Blocks.AIR.defaultBlockState());
                    case "setBlock" -> {
                        blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                        yield true;
                    }
                    default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                });
    }
}
