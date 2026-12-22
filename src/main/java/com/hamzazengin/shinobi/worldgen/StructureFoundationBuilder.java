package com.hamzazengin.shinobi.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds proportional 2x2 corner-first symmetric support pillars, fills foundation columns,
 * seals water-edge floor lips, and selects theme-matched foundation blocks for
 * {@link AnchoredJigsawStructure}.
 */
public final class StructureFoundationBuilder {

    static final int PILLAR_SIZE = 2;
    static final int TIER2_MIN_EMBED_DEPTH = 3;
    static final int TIER2_MAX_EMBED_DEPTH = 4;
    static final int MIN_COLUMN_CLEAR_GAP = 5;
    static final int OVERHANG_SUPPORT_RADIUS = 4;
    static final int SHALLOW_BLEND_MAX_GAP = 3;
    static final int PERIMETER_BLEND_RADIUS = 7;
    static final int PERIMETER_BLEND_MAX_DROP = 12;
    static final int PERIMETER_MAX_RADIUS = 10;
    static final int MIN_SOLID_GROUND_THICKNESS = 4;
    static final int TRENCH_BRIDGE_RADIUS = 5;
    static final int TRENCH_MAX_DEPTH = 12;

    private static final Map<Block, Boolean> ROCKY_SHELL_CACHE = new ConcurrentHashMap<>();

    public static void clearCache() {
        ROCKY_SHELL_CACHE.clear();
    }

    private StructureFoundationBuilder() {
    }

    static void applyPieceFoundations(WorldGenLevel level,
                                      BlockPos.MutableBlockPos cursor,
                                      BoundingBox pieceBox,
                                      int x0,
                                      int x1,
                                      int z0,
                                      int z1,
                                      int worldMinY,
                                      int maxFoundationDepth,
                                      int[][] baseYs,
                                      int[][] gapDepths,
                                      BlockState[][] baseStates) {
        boolean[][] pillarMask = planPiecePillars(pieceBox, x0, x1, z0, z1, baseYs, gapDepths);

        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                int baseY = baseYs[xi][zi];
                BlockState baseState = baseStates[xi][zi];
                if (baseY < 0 || baseState == null) {
                    continue;
                }

                int gap = gapDepths[xi][zi];
                if (gap <= 0) {
                    continue;
                }

                if (gap <= SHALLOW_BLEND_MAX_GAP) {
                    int stopY = Math.max(worldMinY, baseY - gap);
                    int naturalY = stopY - 1;
                    BlockState groundBelow = naturalY >= worldMinY
                            ? level.getBlockState(cursor.set(x, naturalY, z))
                            : Blocks.STONE.defaultBlockState();
                    for (int y = baseY - 1; y >= stopY; y--) {
                        int depth = (baseY - 1) - y;
                        BlockState fillState = pickNaturalBlendSurfaceBlock(
                                baseState, groundBelow, x, y, z, depth);
                        level.setBlock(cursor.set(x, y, z), fillState, 2);
                    }
                } else {
                    // Phase 3C-1: continuous solid retaining foundation across the entire footprint
                    // so hillside/mountain structures (especially Kumo) never float on thin stilts.
                    int embedDepth = computeTier2EmbedDepth(x, z);
                    int stopY = Math.max(worldMinY, baseY - Math.min(maxFoundationDepth, gap + embedDepth));
                    fillFoundationColumn(level, cursor, baseState, x, z, baseY, stopY);
                }
            }
        }
    }

    private record EdgeColumnInfo(int baseY, BlockState baseState) {
    }

    private static boolean isChunkLoadedSafely(WorldGenLevel level, int x, int z) {
        try {
            return level.hasChunk(x >> 4, z >> 4);
        } catch (UnsupportedOperationException e) {
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static EdgeColumnInfo sampleEdgeColumn(WorldGenLevel level,
                                                   BlockPos.MutableBlockPos cursor,
                                                   BoundingBox pieceBox,
                                                   int x0,
                                                   int z0,
                                                   int worldMinY,
                                                   int[][] baseYs,
                                                   BlockState[][] baseStates,
                                                   int edgeX,
                                                   int edgeZ) {
        if (baseYs != null && baseStates != null) {
            int edgeXi = edgeX - x0;
            int edgeZi = edgeZ - z0;
            if (edgeXi >= 0 && edgeXi < baseYs.length
                    && edgeZi >= 0 && edgeZi < baseYs[edgeXi].length) {
                int baseY = baseYs[edgeXi][edgeZi];
                BlockState baseState = baseStates[edgeXi][edgeZi];
                return baseY >= 0 && baseState != null ? new EdgeColumnInfo(baseY, baseState) : null;
            }
        }
        if (!isChunkLoadedSafely(level, edgeX, edgeZ)) {
            return null;
        }
        int scanLow = Math.max(worldMinY, pieceBox.minY());
        int scanHigh = pieceBox.maxY();
        for (int y = scanLow; y <= scanHigh; y++) {
            BlockState candidate;
            try {
                candidate = level.getBlockState(cursor.set(edgeX, y, edgeZ));
            } catch (RuntimeException e) {
                return null;
            }
            if (isStructuralBase(candidate)) {
                return new EdgeColumnInfo(y, candidate);
            }
        }
        return null;
    }

    static double computeOrganicNoise(int x, int z) {
        double coarse = valueNoise2D(x * 0.125D, z * 0.125D, 1337);
        double fine = valueNoise2D(x * 0.35D, z * 0.35D, 7919);
        return (coarse * 0.7D + fine * 0.3D) * 2.0D - 1.0D;
    }

    private static double valueNoise2D(double x, double z, int seed) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double u = fx * fx * (3.0D - 2.0D * fx);
        double v = fz * fz * (3.0D - 2.0D * fz);

        double n00 = hash2D(x0, z0, seed);
        double n10 = hash2D(x0 + 1, z0, seed);
        double n01 = hash2D(x0, z0 + 1, seed);
        double n11 = hash2D(x0 + 1, z0 + 1, seed);

        double nx0 = n00 + (n10 - n00) * u;
        double nx1 = n01 + (n11 - n01) * u;
        return nx0 + (nx1 - nx0) * v;
    }

    private static double hash2D(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
    }

    static int computeRockyTalusRadius(int rockyHeight) {
        return Math.max(5, Math.min(PERIMETER_MAX_RADIUS, 4 + rockyHeight / 3));
    }

    static int computeRockyTalusTopY(int rockyTopY,
                                     int naturalGroundY,
                                     double euclidDist,
                                     int talusRadius,
                                     int x,
                                     int z) {
        double t = Math.max(0.0D, Math.min(1.0D, euclidDist / (talusRadius + 0.5D)));
        double smooth = 1.0D - t * t * (3.0D - 2.0D * t);
        double organicOffset = euclidDist >= 1.5D ? computeOrganicNoise(x, z) * 1.5D : 0.0D;
        return naturalGroundY + (int) Math.round((rockyTopY - naturalGroundY) * smooth + organicOffset);
    }

    static boolean isSnowyBlock(BlockState state) {
        return state != null && (state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.ICE)
                || state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE));
    }

    static boolean isSnowySurface(WorldGenLevel level, BlockPos.MutableBlockPos probe, int x, int y, int z) {
        if (isSnowyBlock(level.getBlockState(probe.set(x, y, z)))) {
            return true;
        }
        return isSnowyBlock(level.getBlockState(probe.set(x, y + 1, z)));
    }

    static void blendPerimeterTerrain(WorldGenLevel level,
                                      BlockPos.MutableBlockPos cursor,
                                      net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer pieces,
                                      net.minecraft.world.level.levelgen.structure.StructurePiece currentPiece,
                                      BoundingBox chunkBox,
                                      BoundingBox pieceBox,
                                      int x0,
                                      int x1,
                                      int z0,
                                      int z1,
                                      int worldMinY,
                                      int[][] baseYs,
                                      BlockState[][] baseStates) {
        int bx0 = Math.max(chunkBox.minX(), pieceBox.minX() - PERIMETER_BLEND_RADIUS);
        int bx1 = Math.min(chunkBox.maxX(), pieceBox.maxX() + PERIMETER_BLEND_RADIUS);
        int bz0 = Math.max(chunkBox.minZ(), pieceBox.minZ() - PERIMETER_BLEND_RADIUS);
        int bz1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ() + PERIMETER_BLEND_RADIUS);
        java.util.List<BoundingBox> nearbyBoxes = AnchoredJigsawStructure.collectNearbyOtherBoxes(
                pieces, currentPiece, new BoundingBox(bx0, worldMinY, bz0, bx1, pieceBox.maxY() + 2, bz1));
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int x = bx0; x <= bx1; x++) {
            int dxOutside = x < pieceBox.minX() ? pieceBox.minX() - x : (x > pieceBox.maxX() ? x - pieceBox.maxX() : 0);
            int edgeX = Math.max(pieceBox.minX(), Math.min(pieceBox.maxX(), x));

            for (int z = bz0; z <= bz1; z++) {
                int dzOutside = z < pieceBox.minZ() ? pieceBox.minZ() - z : (z > pieceBox.maxZ() ? z - pieceBox.maxZ() : 0);
                int dist = Math.max(dxOutside, dzOutside);
                if (dist == 0) {
                    continue;
                }
                double euclidDist = Math.hypot(dxOutside, dzOutside);
                if (euclidDist > PERIMETER_BLEND_RADIUS + 0.5D) {
                    continue;
                }

                int edgeZ = Math.max(pieceBox.minZ(), Math.min(pieceBox.maxZ(), z));
                EdgeColumnInfo edgeInfo = sampleEdgeColumn(
                        level, cursor, pieceBox, x0, z0, worldMinY, baseYs, baseStates, edgeX, edgeZ);
                if (edgeInfo == null) {
                    continue;
                }
                int edgeBaseY = edgeInfo.baseY();
                BlockState edgeBaseState = edgeInfo.baseState();

                if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, edgeBaseY, z)) {
                    continue;
                }

                int scanMinY = Math.max(worldMinY, edgeBaseY - PERIMETER_BLEND_MAX_DROP);
                int naturalGroundY = Integer.MIN_VALUE;
                boolean hitFluid = false;
                for (int y = edgeBaseY; y >= scanMinY; y--) {
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!existing.getFluidState().isEmpty()) {
                        hitFluid = true;
                        break;
                    }
                    if (!isFoundationReplaceable(existing)) {
                        naturalGroundY = y;
                        break;
                    }
                }

                if (hitFluid || naturalGroundY == Integer.MIN_VALUE) {
                    continue;
                }

                int edgeDrop = edgeBaseY - naturalGroundY;
                if (edgeDrop < 0 && dist <= 5) {
                    // Gently terrace narrow natural sand/sandstone spikes right beside gates/streets
                    BlockState topExisting = level.getBlockState(cursor.set(x, naturalGroundY, z));
                    if (topExisting.is(Blocks.SAND) || topExisting.is(Blocks.SANDSTONE)
                            || topExisting.is(Blocks.RED_SAND) || topExisting.is(Blocks.RED_SANDSTONE)) {
                        int maxTerraceY = edgeBaseY + Math.max(0, dist - 2);
                        for (int y = naturalGroundY; y > maxTerraceY; y--) {
                            if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, y, z)) {
                                continue;
                            }
                            BlockState cur = level.getBlockState(cursor.set(x, y, z));
                            if (cur.is(Blocks.SAND) || cur.is(Blocks.SANDSTONE)
                                    || cur.is(Blocks.RED_SAND) || cur.is(Blocks.RED_SANDSTONE)) {
                                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                            }
                        }
                        if (maxTerraceY >= worldMinY) {
                            BlockState cap = topExisting.is(Blocks.RED_SAND) || topExisting.is(Blocks.RED_SANDSTONE)
                                    ? Blocks.RED_SAND.defaultBlockState()
                                    : Blocks.SAND.defaultBlockState();
                            level.setBlock(cursor.set(x, maxTerraceY, z), cap, 2);
                        }
                    }
                    continue;
                }
                if (edgeDrop < 1 || edgeDrop > PERIMETER_BLEND_MAX_DROP) {
                    continue;
                }

                int noise = (dist >= 2 && !(dist <= 2 && edgeDrop <= 2)) ? computeSlopeNoise(x, z) : 0;
                int slopeTopY = (dist <= 2 && edgeDrop <= 2)
                        ? edgeBaseY
                        : edgeBaseY - (int) Math.round(euclidDist * 1.15D) + noise;
                if (slopeTopY <= naturalGroundY) {
                    continue;
                }

                boolean snowy = isSnowySurface(level, probe, x, naturalGroundY, z);
                BlockState topState = snowy
                        ? Blocks.SNOW_BLOCK.defaultBlockState()
                        : pickNaturalTerrainBlock(level, cursor.set(x, naturalGroundY, z), edgeBaseState, x, z, true);
                BlockState subState = pickNaturalTerrainBlock(
                        level, cursor.set(x, naturalGroundY, z), edgeBaseState, x, z, false);

                for (int y = slopeTopY; y > naturalGroundY; y--) {
                    if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, y, z)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!isFoundationReplaceable(existing) || !existing.getFluidState().isEmpty()) {
                        continue;
                    }
                    level.setBlock(cursor, y == slopeTopY ? topState : subState, 2);
                }

                if (snowy
                        && (nearbyBoxes.isEmpty() || !AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, slopeTopY + 1, z))
                        && level.getBlockState(probe.set(x, slopeTopY + 1, z)).isAir()) {
                    level.setBlock(probe, Blocks.SNOW.defaultBlockState(), 2);
                }
            }
        }

        softenRockyShellPerimeter(level, cursor, pieces, currentPiece, chunkBox, pieceBox,
                x0, x1, z0, z1, worldMinY, baseYs, baseStates);
    }

    static int computeSlopeNoise(int x, int z) {
        int gx = Math.floorDiv(x, 2);
        int gz = Math.floorDiv(z, 2);
        int h = (gx * 92821) ^ (gz * 68917);
        h ^= (h >>> 15);
        return Math.floorMod(h, 3) - 1;
    }

    static void softenRockyShellPerimeter(WorldGenLevel level,
                                          BlockPos.MutableBlockPos cursor,
                                          net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer pieces,
                                          net.minecraft.world.level.levelgen.structure.StructurePiece currentPiece,
                                          BoundingBox chunkBox,
                                          BoundingBox pieceBox,
                                          int x0,
                                          int x1,
                                          int z0,
                                          int z1,
                                          int worldMinY,
                                          int[][] baseYs,
                                          BlockState[][] baseStates) {
        int bx0 = Math.max(chunkBox.minX(), pieceBox.minX() - PERIMETER_MAX_RADIUS);
        int bx1 = Math.min(chunkBox.maxX(), pieceBox.maxX() + PERIMETER_MAX_RADIUS);
        int bz0 = Math.max(chunkBox.minZ(), pieceBox.minZ() - PERIMETER_MAX_RADIUS);
        int bz1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ() + PERIMETER_MAX_RADIUS);
        java.util.List<BoundingBox> nearbyBoxes = AnchoredJigsawStructure.collectNearbyOtherBoxes(
                pieces, currentPiece, new BoundingBox(bx0, worldMinY, bz0, bx1, pieceBox.maxY() + 2, bz1));
        record RockyEdgeColumn(int baseY, BlockState baseState, int rockyHeight, int rockyTopY) {}
        java.util.Map<Long, RockyEdgeColumn> edgeColumnCache = new java.util.HashMap<>();
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int x = bx0; x <= bx1; x++) {
            int dxOutside = x < pieceBox.minX() ? pieceBox.minX() - x : (x > pieceBox.maxX() ? x - pieceBox.maxX() : 0);
            int edgeX = Math.max(pieceBox.minX(), Math.min(pieceBox.maxX(), x));

            for (int z = bz0; z <= bz1; z++) {
                int dzOutside = z < pieceBox.minZ() ? pieceBox.minZ() - z : (z > pieceBox.maxZ() ? z - pieceBox.maxZ() : 0);
                int dist = Math.max(dxOutside, dzOutside);
                if (dist == 0) {
                    continue;
                }
                double euclidDist = Math.hypot(dxOutside, dzOutside);
                if (euclidDist > PERIMETER_MAX_RADIUS + 0.5D) {
                    continue;
                }

                int edgeZ = Math.max(pieceBox.minZ(), Math.min(pieceBox.maxZ(), z));
                long edgeKey = (((long) edgeX) << 32) ^ (edgeZ & 0xFFFFFFFFL);
                RockyEdgeColumn rockyEdge = edgeColumnCache.get(edgeKey);
                if (rockyEdge == null && !edgeColumnCache.containsKey(edgeKey)) {
                    EdgeColumnInfo edgeInfo = sampleEdgeColumn(
                            level, cursor, pieceBox, x0, z0, worldMinY, baseYs, baseStates, edgeX, edgeZ);
                    if (edgeInfo != null) {
                        int eBaseY = edgeInfo.baseY();
                        int rHeight = 0;
                        int rTopY = eBaseY;
                        for (int wy = eBaseY; wy <= pieceBox.maxY(); wy++) {
                            BlockState wallState;
                            try {
                                wallState = level.getBlockState(cursor.set(edgeX, wy, edgeZ));
                            } catch (RuntimeException e) {
                                break;
                            }
                            if (isRockyShellBlock(wallState)) {
                                rHeight++;
                                rTopY = wy;
                            }
                        }
                        rockyEdge = new RockyEdgeColumn(eBaseY, edgeInfo.baseState(), rHeight, rTopY);
                    }
                    edgeColumnCache.put(edgeKey, rockyEdge);
                }
                if (rockyEdge == null || rockyEdge.rockyHeight() < 4) {
                    continue;
                }
                int edgeBaseY = rockyEdge.baseY();
                BlockState edgeBaseState = rockyEdge.baseState();
                int rockyHeight = rockyEdge.rockyHeight();
                int rockyTopY = rockyEdge.rockyTopY();

                int talusRadius = computeRockyTalusRadius(rockyHeight);
                if (euclidDist > talusRadius + 0.5D) {
                    continue;
                }

                int scanStartY = Math.min(pieceBox.maxY(), rockyTopY);
                int scanMinY = Math.max(worldMinY, edgeBaseY - PERIMETER_BLEND_MAX_DROP);
                int naturalGroundY = Integer.MIN_VALUE;
                boolean hitFluid = false;
                for (int y = scanStartY; y >= scanMinY; y--) {
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!existing.getFluidState().isEmpty()) {
                        hitFluid = true;
                        break;
                    }
                    if (!isFoundationReplaceable(existing)) {
                        naturalGroundY = y;
                        break;
                    }
                }
                if (hitFluid || naturalGroundY == Integer.MIN_VALUE) {
                    continue;
                }

                int skirtTopY = computeRockyTalusTopY(rockyTopY, naturalGroundY, euclidDist, talusRadius, x, z);
                boolean snowy = isSnowySurface(level, probe, x, naturalGroundY, z);
                BlockState biomeTop = pickNaturalTerrainBlock(
                        level, cursor.set(x, naturalGroundY, z), edgeBaseState, x, z, true);
                boolean isDesert = biomeTop.is(Blocks.SAND) || biomeTop.is(Blocks.RED_SAND);
                if (isDesert) {
                    // Never pile artificial sandstone pyramids above the piece floor level
                    skirtTopY = Math.min(skirtTopY, edgeBaseY);
                }
                if (skirtTopY <= naturalGroundY) {
                    continue;
                }
                boolean isGrassy = biomeTop.is(Blocks.GRASS_BLOCK);

                for (int y = skirtTopY; y > naturalGroundY; y--) {
                    if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, y, z)) {
                        continue;
                    }
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!isFoundationReplaceable(existing) || !existing.getFluidState().isEmpty()) {
                        continue;
                    }
                    BlockState talusState;
                    if (y == skirtTopY) {
                        if (snowy) {
                            talusState = Blocks.SNOW_BLOCK.defaultBlockState();
                        } else if (isDesert) {
                            talusState = biomeTop;
                        } else if (isGrassy && euclidDist >= 2.0D) {
                            talusState = ((x * 7 + z * 13) & 1) == 0
                                    ? Blocks.GRASS_BLOCK.defaultBlockState()
                                    : Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                        } else {
                            talusState = pickTalusRubbleBlock(x, y, z, edgeBaseState);
                        }
                    } else if (isDesert && y >= skirtTopY - 2) {
                        talusState = biomeTop.is(Blocks.RED_SAND)
                                ? Blocks.RED_SANDSTONE.defaultBlockState()
                                : Blocks.SANDSTONE.defaultBlockState();
                    } else {
                        talusState = pickTalusRubbleBlock(x, y, z, edgeBaseState);
                    }
                    level.setBlock(cursor, talusState, 2);
                }

                if (snowy
                        && (nearbyBoxes.isEmpty() || !AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, x, skirtTopY + 1, z))
                        && level.getBlockState(probe.set(x, skirtTopY + 1, z)).isAir()) {
                    level.setBlock(probe, Blocks.SNOW.defaultBlockState(), 2);
                }
            }
        }
    }

    static boolean isRockyShellBlock(BlockState state) {
        if (state == null || state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        return ROCKY_SHELL_CACHE.computeIfAbsent(state.getBlock(), block -> {
            BlockState def = block.defaultBlockState();
            if (def.is(BlockTags.BASE_STONE_OVERWORLD) || def.is(BlockTags.STONE_BRICKS)) {
                return true;
            }
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
            return path.contains("stone")
                    || path.contains("deepslate")
                    || path.contains("blackstone")
                    || path.contains("cobbled")
                    || path.contains("brick")
                    || path.contains("andesite")
                    || path.contains("tuff");
        });
    }

    static BlockState pickTalusRubbleBlock(int x, int y, int z, BlockState edgeBaseState) {
        int hash = Math.floorMod(x * 31 + y * 17 + z * 13, 5);
        if (edgeBaseState != null && (edgeBaseState.is(Blocks.DEEPSLATE)
                || edgeBaseState.is(Blocks.COBBLED_DEEPSLATE)
                || edgeBaseState.is(Blocks.DEEPSLATE_BRICKS)
                || edgeBaseState.is(Blocks.BLACKSTONE)
                || edgeBaseState.is(Blocks.POLISHED_BLACKSTONE))) {
            return switch (hash) {
                case 0, 1 -> Blocks.DEEPSLATE.defaultBlockState();
                case 2, 3 -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
                default -> Blocks.TUFF.defaultBlockState();
            };
        }
        return switch (hash) {
            case 0 -> Blocks.DEEPSLATE.defaultBlockState();
            case 1 -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            case 2 -> Blocks.COBBLESTONE.defaultBlockState();
            case 3 -> Blocks.ANDESITE.defaultBlockState();
            default -> Blocks.TUFF.defaultBlockState();
        };
    }

    static boolean[][] planPiecePillars(BoundingBox pieceBox,
                                        int x0,
                                        int x1,
                                        int z0,
                                        int z1,
                                        int[][] baseYs,
                                        int[][] gapDepths) {
        int width = (x1 - x0) + 1;
        int depthSpan = (z1 - z0) + 1;
        boolean[][] pillarMask = new boolean[width][depthSpan];

        int[] xStarts = computeAxisPillarStarts(pieceBox.minX(), pieceBox.maxX(), PILLAR_SIZE, MIN_COLUMN_CLEAR_GAP);
        int[] zStarts = computeAxisPillarStarts(pieceBox.minZ(), pieceBox.maxZ(), PILLAR_SIZE, MIN_COLUMN_CLEAR_GAP);
        if (xStarts.length == 0 || zStarts.length == 0) {
            return pillarMask;
        }

        // Priority 1: Canonical pieceBox corner 2x2 pillars
        int[] cornerXIndices = xStarts.length == 1 ? new int[]{0} : new int[]{0, xStarts.length - 1};
        int[] cornerZIndices = zStarts.length == 1 ? new int[]{0} : new int[]{0, zStarts.length - 1};
        for (int xiIdx : cornerXIndices) {
            int px0 = xStarts[xiIdx];
            int px1 = Math.min(pieceBox.maxX(), px0 + PILLAR_SIZE - 1);
            for (int ziIdx : cornerZIndices) {
                int pz0 = zStarts[ziIdx];
                int pz1 = Math.min(pieceBox.maxZ(), pz0 + PILLAR_SIZE - 1);
                markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, px0, px1, pz0, pz1);
            }
        }

        // Priority 2: Convex footprint corners on L-shaped / curved overhanging pieces
        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] < 0 || gapDepths[xi][zi] <= SHALLOW_BLEND_MAX_GAP) {
                    continue;
                }
                boolean noNegX = (x == pieceBox.minX()) || (xi > 0 && baseYs[xi - 1][zi] < 0);
                boolean noPosX = (x == pieceBox.maxX()) || (xi < width - 1 && baseYs[xi + 1][zi] < 0);
                boolean noNegZ = (z == pieceBox.minZ()) || (zi > 0 && baseYs[xi][zi - 1] < 0);
                boolean noPosZ = (z == pieceBox.maxZ()) || (zi < depthSpan - 1 && baseYs[xi][zi + 1] < 0);
                if (!isConvexFootprintCorner(true, noNegX, noPosX, noNegZ, noPosZ)) {
                    continue;
                }

                int cx0 = (noPosX && !noNegX) ? Math.max(pieceBox.minX(), x - (PILLAR_SIZE - 1)) : x;
                int cx1 = (noNegX && noPosX) ? x : Math.min(pieceBox.maxX(), cx0 + (PILLAR_SIZE - 1));
                int cz0 = (noPosZ && !noNegZ) ? Math.max(pieceBox.minZ(), z - (PILLAR_SIZE - 1)) : z;
                int cz1 = (noNegZ && noPosZ) ? z : Math.min(pieceBox.maxZ(), cz0 + (PILLAR_SIZE - 1));
                // Allow convex wing corners as long as >= 4 clear blocks separate them from existing pillars
                if (!hasNearbyOtherPillar(pillarMask, x0, z0, cx0, cx1, cz0, cz1, 4)) {
                    markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, cx0, cx1, cz0, cz1);
                }
            }
        }

        // Priority 3: Remaining symmetric edge & interior 2x2 grid pillars
        for (int xs : xStarts) {
            int gx0 = xs;
            int gx1 = Math.min(pieceBox.maxX(), xs + PILLAR_SIZE - 1);
            for (int zs : zStarts) {
                int gz0 = zs;
                int gz1 = Math.min(pieceBox.maxZ(), zs + PILLAR_SIZE - 1);
                if (!hasNearbyOtherPillar(pillarMask, x0, z0, gx0, gx1, gz0, gz1, MIN_COLUMN_CLEAR_GAP)) {
                    markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, gx0, gx1, gz0, gz1);
                }
            }
        }

        // Priority 4: Guaranteed overhang support for any overhanging cell without a nearby pillar
        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] < 0 || gapDepths[xi][zi] <= SHALLOW_BLEND_MAX_GAP) {
                    continue;
                }
                if (hasMarkedPillarWithinRadius(pillarMask, xi, zi, OVERHANG_SUPPORT_RADIUS)) {
                    continue;
                }
                placeOverhangSupportPillar(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, x, z);
            }
        }

        return pillarMask;
    }

    private static boolean hasMarkedPillarWithinRadius(boolean[][] pillarMask, int xi, int zi, int radius) {
        int width = pillarMask.length;
        int depthSpan = pillarMask[0].length;
        int minX = Math.max(0, xi - radius);
        int maxX = Math.min(width - 1, xi + radius);
        int minZ = Math.max(0, zi - radius);
        int maxZ = Math.min(depthSpan - 1, zi + radius);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                if (pillarMask[cx][cz]) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void placeOverhangSupportPillar(boolean[][] pillarMask,
                                                   int[][] baseYs,
                                                   int[][] gapDepths,
                                                   int x0,
                                                   int x1,
                                                   int z0,
                                                   int z1,
                                                   int targetX,
                                                   int targetZ) {
        int[] sepThresholds = {4, 3, 1, 0};
        for (int minSep : sepThresholds) {
            int bestScore = -1;
            int bestPx0 = targetX;
            int bestPx1 = targetX;
            int bestPz0 = targetZ;
            int bestPz1 = targetZ;

            for (int dx = 0; dx >= -1; dx--) {
                int px0 = Math.max(x0, targetX + dx);
                int px1 = Math.min(x1, targetX + dx + PILLAR_SIZE - 1);
                for (int dz = 0; dz >= -1; dz--) {
                    int pz0 = Math.max(z0, targetZ + dz);
                    int pz1 = Math.min(z1, targetZ + dz + PILLAR_SIZE - 1);

                    if (minSep > 0 && hasNearbyOtherPillar(pillarMask, x0, z0, px0, px1, pz0, pz1, minSep)) {
                        continue;
                    }

                    int overhangCells = 0;
                    for (int x = px0; x <= px1; x++) {
                        int xi = x - x0;
                        for (int z = pz0; z <= pz1; z++) {
                            int zi = z - z0;
                            if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > SHALLOW_BLEND_MAX_GAP) {
                                overhangCells++;
                            }
                        }
                    }
                    if (overhangCells == 0) {
                        continue;
                    }

                    int footprintArea = (px1 - px0 + 1) * (pz1 - pz0 + 1);
                    int score = overhangCells * 16 + footprintArea;
                    if (score > bestScore) {
                        bestScore = score;
                        bestPx0 = px0;
                        bestPx1 = px1;
                        bestPz0 = pz0;
                        bestPz1 = pz1;
                    }
                }
            }

            if (bestScore > 0) {
                markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, bestPx0, bestPx1, bestPz0, bestPz1);
                return;
            }
        }
    }

    static void markPillarFootprint(boolean[][] pillarMask,
                                    int[][] baseYs,
                                    int[][] gapDepths,
                                    int x0,
                                    int x1,
                                    int z0,
                                    int z1,
                                    int px0,
                                    int px1,
                                    int pz0,
                                    int pz1) {
        int ix0 = Math.max(x0, px0);
        int ix1 = Math.min(x1, px1);
        int iz0 = Math.max(z0, pz0);
        int iz1 = Math.min(z1, pz1);
        if (ix0 > ix1 || iz0 > iz1) {
            return;
        }
        boolean hasOverhangColumn = false;
        for (int x = ix0; x <= ix1 && !hasOverhangColumn; x++) {
            int xi = x - x0;
            for (int z = iz0; z <= iz1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > SHALLOW_BLEND_MAX_GAP) {
                    hasOverhangColumn = true;
                    break;
                }
            }
        }
        if (!hasOverhangColumn) {
            return;
        }
        for (int x = ix0; x <= ix1; x++) {
            int xi = x - x0;
            for (int z = iz0; z <= iz1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > SHALLOW_BLEND_MAX_GAP) {
                    pillarMask[xi][zi] = true;
                }
            }
        }
    }

    static boolean hasNearbyOtherPillar(boolean[][] pillarMask,
                                        int x0,
                                        int z0,
                                        int px0,
                                        int px1,
                                        int pz0,
                                        int pz1,
                                        int minClearGap) {
        int width = pillarMask.length;
        int depthSpan = pillarMask[0].length;
        int checkMinXi = Math.max(0, (px0 - minClearGap) - x0);
        int checkMaxXi = Math.min(width - 1, (px1 + minClearGap) - x0);
        int checkMinZi = Math.max(0, (pz0 - minClearGap) - z0);
        int checkMaxZi = Math.min(depthSpan - 1, (pz1 + minClearGap) - z0);
        for (int xi = checkMinXi; xi <= checkMaxXi; xi++) {
            int wx = x0 + xi;
            for (int zi = checkMinZi; zi <= checkMaxZi; zi++) {
                int wz = z0 + zi;
                boolean insideSelf = wx >= px0 && wx <= px1 && wz >= pz0 && wz <= pz1;
                if (!insideSelf && pillarMask[xi][zi]) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Measures the downward gap from {@code baseY - 1} until {@link #MIN_SOLID_GROUND_THICKNESS}
     * consecutive non-replaceable solid ground blocks are found (or {@code worldMinY} is reached).
     * This prevents thin 1-3 block {@code beard_box}/{@code beard_thin} dirt crusts from terminating
     * foundation scans prematurely over deep drops.
     */
    static int measureFoundationGap(WorldGenLevel level,
                                    BlockPos.MutableBlockPos cursor,
                                    int x,
                                    int baseY,
                                    int z,
                                    int worldMinY,
                                    int maxFoundationDepth) {
        int maxMeasureY = Math.max(worldMinY, baseY - maxFoundationDepth);
        int consecutiveSolid = 0;
        int lastSolidStartGap = -1;
        int steps = 0;
        for (int y = baseY - 1; y >= maxMeasureY; y--) {
            BlockState existing = level.getBlockState(cursor.set(x, y, z));
            if (!isFoundationReplaceable(existing)) {
                if (consecutiveSolid == 0) {
                    lastSolidStartGap = steps;
                }
                consecutiveSolid++;
                if (consecutiveSolid >= MIN_SOLID_GROUND_THICKNESS || y == worldMinY) {
                    return lastSolidStartGap;
                }
            } else {
                consecutiveSolid = 0;
                lastSolidStartGap = -1;
            }
            steps++;
        }
        return lastSolidStartGap >= 0 && maxMeasureY == worldMinY ? lastSolidStartGap : steps;
    }

    /**
     * Bridges narrow inter-piece trenches (gaps <= {@link #TRENCH_BRIDGE_RADIUS} blocks between
     * two or more distinct structure pieces inside or near {@code chunkBox}) up to their interpolated
     * base floor Y with biome-matched terrain layers. Skips fluid columns (such as Kiri canals) and
     * never overwrites existing structure piece interiors.
     */
    static void bridgeInterPieceTrenches(WorldGenLevel level,
                                         BlockPos.MutableBlockPos cursor,
                                         net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer pieces,
                                         BoundingBox chunkBox,
                                         int worldMinY,
                                         int worldMaxY) {
        java.util.List<BoundingBox> nearbyBoxes = new java.util.ArrayList<>();
        for (net.minecraft.world.level.levelgen.structure.StructurePiece piece : pieces.pieces()) {
            if (piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece poolPiece
                    && AnchoredJigsawStructure.isSkyBridgeElement(poolPiece.getElement())) {
                continue;
            }
            BoundingBox b = piece.getBoundingBox();
            if (b.maxX() + TRENCH_BRIDGE_RADIUS >= chunkBox.minX()
                    && b.minX() - TRENCH_BRIDGE_RADIUS <= chunkBox.maxX()
                    && b.maxZ() + TRENCH_BRIDGE_RADIUS >= chunkBox.minZ()
                    && b.minZ() - TRENCH_BRIDGE_RADIUS <= chunkBox.maxZ()) {
                nearbyBoxes.add(b);
            }
        }
        if (nearbyBoxes.size() < 2) {
            return;
        }

        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int x = chunkBox.minX(); x <= chunkBox.maxX(); x++) {
            for (int z = chunkBox.minZ(); z <= chunkBox.maxZ(); z++) {
                boolean insideAny = false;
                double bestDist1 = Double.MAX_VALUE;
                double bestDist2 = Double.MAX_VALUE;
                int floorY1 = 0;
                int floorY2 = 0;

                for (BoundingBox b : nearbyBoxes) {
                    int dx = x < b.minX() ? b.minX() - x : (x > b.maxX() ? x - b.maxX() : 0);
                    int dz = z < b.minZ() ? b.minZ() - z : (z > b.maxZ() ? z - b.maxZ() : 0);
                    if (dx == 0 && dz == 0) {
                        insideAny = true;
                        break;
                    }
                    double dist = Math.hypot(dx, dz);
                    if (dist > TRENCH_BRIDGE_RADIUS + 0.5D) {
                        continue;
                    }
                    if (dist < bestDist1) {
                        bestDist2 = bestDist1;
                        floorY2 = floorY1;
                        bestDist1 = dist;
                        floorY1 = b.minY();
                    } else if (dist < bestDist2) {
                        bestDist2 = dist;
                        floorY2 = b.minY();
                    }
                }

                if (insideAny || bestDist2 > TRENCH_BRIDGE_RADIUS + 0.5D) {
                    continue;
                }

                double w1 = 1.0D / Math.max(0.5D, bestDist1);
                double w2 = 1.0D / Math.max(0.5D, bestDist2);
                int targetFloorY = (int) Math.round((floorY1 * w1 + floorY2 * w2) / (w1 + w2));
                int maxFillY = Math.min(worldMaxY - 1, targetFloorY);
                int scanMinY = Math.max(worldMinY, maxFillY - TRENCH_MAX_DEPTH);

                int groundY = Integer.MIN_VALUE;
                boolean hitFluid = false;
                for (int y = maxFillY; y >= scanMinY; y--) {
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!existing.getFluidState().isEmpty()) {
                        hitFluid = true;
                        break;
                    }
                    if (!isFoundationReplaceable(existing)) {
                        groundY = y;
                        break;
                    }
                }
                if (hitFluid || groundY == Integer.MIN_VALUE || groundY >= maxFillY) {
                    continue;
                }

                boolean snowy = isSnowySurface(level, probe, x, groundY, z);
                BlockState groundRef = level.getBlockState(cursor.set(x, groundY, z));
                BlockState topState = snowy
                        ? Blocks.SNOW_BLOCK.defaultBlockState()
                        : pickNaturalTerrainBlock(level, cursor.set(x, groundY, z), groundRef, x, z, true);
                BlockState subState = pickNaturalTerrainBlock(level, cursor.set(x, groundY, z), groundRef, x, z, false);

                for (int y = maxFillY; y > groundY; y--) {
                    BlockState existing = level.getBlockState(cursor.set(x, y, z));
                    if (!isFoundationReplaceable(existing) || !existing.getFluidState().isEmpty()) {
                        continue;
                    }
                    BlockState fill = (y == maxFillY)
                            ? topState
                            : (y >= maxFillY - 2 ? subState : Blocks.STONE.defaultBlockState());
                    level.setBlock(cursor, fill, 2);
                }

                // Clear protruding natural grass/dirt directly above the bridged walkway
                for (int y = maxFillY + 1; y <= Math.min(worldMaxY - 1, maxFillY + 2); y++) {
                    BlockState above = level.getBlockState(probe.set(x, y, z));
                    if (AnchoredJigsawStructure.isNaturalOverhangBlock(above)) {
                        level.setBlock(probe, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    static void fillFoundationColumn(WorldGenLevel level,
                                     BlockPos.MutableBlockPos cursor,
                                     BlockState baseState,
                                     int x,
                                     int z,
                                     int baseY,
                                     int stopY) {
        int consecutiveSolid = 0;
        for (int y = baseY - 1; y >= stopY; y--) {
            BlockState existing = level.getBlockState(cursor.set(x, y, z));
            if (isFoundationReplaceable(existing)) {
                if (consecutiveSolid >= MIN_SOLID_GROUND_THICKNESS) {
                    // Do not punch across caves below confirmed solid ground
                    break;
                }
                consecutiveSolid = 0;
                int depth = (baseY - 1) - y;
                BlockState fillState = pickFoundationBlock(baseState, x, y, z, depth);
                level.setBlock(cursor, fillState, 2);
            } else {
                consecutiveSolid++;
                // Embed 3-4 blocks into natural solid ground
                int depth = (baseY - 1) - y;
                BlockState fillState = pickFoundationBlock(baseState, x, y, z, depth);
                level.setBlock(cursor, fillState, 2);
            }
        }
    }

    static int selectPillarSize(int gapDepth, int pieceWidth) {
        return PILLAR_SIZE;
    }

    static int computePillarStride(int pillarSize) {
        int clampedSize = Math.max(PILLAR_SIZE, pillarSize);
        // Ensures clear gap between adjacent pillars is always >= 6 blocks (>= MIN_COLUMN_CLEAR_GAP = 5)
        return clampedSize + 6;
    }

    static int[] computeAxisPillarStarts(int min, int max, int pillarSize, int minClearGap) {
        if (pillarSize <= 0 || min > max) {
            return new int[0];
        }
        int span = (max - min) + 1;
        if (span <= pillarSize) {
            return new int[]{min};
        }
        int firstStart = min;
        int lastStart = max - pillarSize + 1;
        int interiorSpan = lastStart - (firstStart + pillarSize);
        if (interiorSpan < minClearGap) {
            if (lastStart > firstStart + pillarSize) {
                return new int[]{firstStart, lastStart};
            }
            return new int[]{firstStart};
        }
        int safeGap = Math.max(1, minClearGap);
        int interiorCount = 0;
        if (interiorSpan >= safeGap + pillarSize + safeGap) {
            interiorCount = (interiorSpan - safeGap) / (pillarSize + safeGap);
        }
        int[] starts = new int[interiorCount + 2];
        starts[0] = firstStart;
        if (interiorCount > 0) {
            int totalGap = interiorSpan - interiorCount * pillarSize;
            int gaps = interiorCount + 1;
            int baseGap = totalGap / gaps;
            int remainder = totalGap % gaps;
            int pos = firstStart + pillarSize;
            for (int i = 0; i < interiorCount; i++) {
                int gapBefore = baseGap + (i < remainder ? 1 : 0);
                pos += gapBefore;
                starts[i + 1] = pos;
                pos += pillarSize;
            }
        }
        starts[starts.length - 1] = lastStart;
        return starts;
    }

    static boolean isAxisPillarCoord(int coord, int[] starts, int pillarSize) {
        if (pillarSize <= 0 || starts == null) {
            return false;
        }
        for (int start : starts) {
            if (coord >= start && coord < start + pillarSize) {
                return true;
            }
        }
        return false;
    }

    static boolean isOnPiecePillarGrid(int x, int z, int[] xStarts, int[] zStarts, int pillarSize) {
        return isAxisPillarCoord(x, xStarts, pillarSize) && isAxisPillarCoord(z, zStarts, pillarSize);
    }

    static boolean isOnGlobalPillarGrid(int x, int z, int pillarSize, int stride) {
        if (stride <= 0 || pillarSize <= 0) {
            return false;
        }
        return Math.floorMod(x, stride) < pillarSize && Math.floorMod(z, stride) < pillarSize;
    }

    static boolean isCornerPillarPoint(int x, int z, int minX, int maxX, int minZ, int maxZ, int pillarSize) {
        if (pillarSize <= 0 || minX > maxX || minZ > maxZ) {
            return false;
        }
        boolean nearMinX = x >= minX && x < minX + pillarSize;
        boolean nearMaxX = x <= maxX && x > maxX - pillarSize;
        boolean nearMinZ = z >= minZ && z < minZ + pillarSize;
        boolean nearMaxZ = z <= maxZ && z > maxZ - pillarSize;
        return (nearMinX || nearMaxX) && (nearMinZ || nearMaxZ);
    }

    static boolean isConvexFootprintCorner(boolean hasBase,
                                           boolean noNegX,
                                           boolean noPosX,
                                           boolean noNegZ,
                                           boolean noPosZ) {
        return hasBase && (noNegX || noPosX) && (noNegZ || noPosZ);
    }

    static int computeTier2EmbedDepth(int x, int z) {
        return ((x + z) & 1) == 0 ? TIER2_MIN_EMBED_DEPTH : TIER2_MAX_EMBED_DEPTH;
    }

    static boolean isStructuralBase(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES)) {
            return false;
        }
        return state.isSolidRender() || !state.canBeReplaced();
    }

    static boolean isFoundationReplaceable(BlockState state) {
        return state.isAir()
                || !state.getFluidState().isEmpty()
                || state.canBeReplaced()
                || state.is(BlockTags.LEAVES);
    }

    static BlockState pickFoundationBlock(BlockState baseState, int x, int y, int z, int depth) {
        if (baseState.is(Blocks.SANDSTONE) || baseState.is(Blocks.CUT_SANDSTONE)
                || baseState.is(Blocks.SMOOTH_SANDSTONE) || baseState.is(Blocks.CHISELED_SANDSTONE)
                || baseState.is(Blocks.SAND)) {
            return depth == 0 && baseState.is(Blocks.SAND)
                    ? Blocks.SANDSTONE.defaultBlockState()
                    : Blocks.SANDSTONE.defaultBlockState();
        }
        if (baseState.is(Blocks.DEEPSLATE) || baseState.is(Blocks.DEEPSLATE_BRICKS)
                || baseState.is(Blocks.DEEPSLATE_TILES) || baseState.is(Blocks.POLISHED_BLACKSTONE)
                || baseState.is(Blocks.POLISHED_BLACKSTONE_BRICKS) || baseState.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)) {
            return depth < 2 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
        }
        if (baseState.is(Blocks.DARK_PRISMARINE) || baseState.is(Blocks.PRISMARINE_BRICKS)) {
            return depth < 2 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        if (baseState.is(Blocks.DIRT) || baseState.is(Blocks.GRASS_BLOCK) || baseState.is(Blocks.MOSS_BLOCK)) {
            return depth < 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        if (depth < 2) {
            if (baseState.is(Blocks.MOSSY_STONE_BRICKS) || ((x + z) & 3) == 0) {
                return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            }
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (y < 16) {
            return Blocks.DEEPSLATE.defaultBlockState();
        }
        return ((x * 3 + y + z * 5) & 7) == 0
                ? Blocks.COBBLESTONE.defaultBlockState()
                : Blocks.STONE.defaultBlockState();
    }

    static BlockState pickNaturalBlendSurfaceBlock(BlockState baseState,
                                                   BlockState groundBelow,
                                                   int x,
                                                   int y,
                                                   int z,
                                                   int depth) {
        if (baseState.is(Blocks.GRASS_BLOCK) || baseState.is(Blocks.DIRT)
                || baseState.is(Blocks.COARSE_DIRT) || baseState.is(Blocks.PODZOL)
                || baseState.is(Blocks.MOSS_BLOCK)) {
            return Blocks.DIRT.defaultBlockState();
        }
        if (groundBelow.is(Blocks.SAND) || groundBelow.is(Blocks.SANDSTONE)
                || groundBelow.is(Blocks.CUT_SANDSTONE) || groundBelow.is(Blocks.SMOOTH_SANDSTONE)) {
            return Blocks.SANDSTONE.defaultBlockState();
        }
        if (groundBelow.is(Blocks.RED_SAND) || groundBelow.is(Blocks.RED_SANDSTONE)
                || groundBelow.is(Blocks.TERRACOTTA) || groundBelow.is(BlockTags.TERRACOTTA)) {
            return Blocks.TERRACOTTA.defaultBlockState();
        }
        if (depth == 0) {
            return pickFoundationBlock(baseState, x, y, z, depth);
        }
        if (groundBelow.is(Blocks.GRASS_BLOCK) || groundBelow.is(Blocks.DIRT)
                || groundBelow.is(Blocks.COARSE_DIRT) || groundBelow.is(Blocks.PODZOL)
                || groundBelow.is(Blocks.MYCELIUM) || groundBelow.is(Blocks.MOSS_BLOCK)
                || groundBelow.is(Blocks.MUD)) {
            return Blocks.DIRT.defaultBlockState();
        }
        return pickFoundationBlock(baseState, x, y, z, depth);
    }

    static BlockState pickNaturalTerrainBlock(WorldGenLevel level,
                                              BlockPos.MutableBlockPos cursor,
                                              BlockState baseState,
                                              int x,
                                              int z,
                                              boolean isTop) {
        BlockState groundState = level.getBlockState(cursor);
        BlockState matched = matchNaturalTerrainBlock(groundState, isTop);
        if (matched != null) {
            return matched;
        }

        int refY = cursor.getY();
        if (cursor.getX() == x && cursor.getZ() == z && !groundState.isAir()) {
            BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
            int minY = level.getMinY();
            int maxY = level.getMaxY() - 1;
            int[][] cardinalOffsets = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (int dy = 1; dy >= -1; dy--) {
                int py = refY + dy;
                if (py < minY || py > maxY) {
                    continue;
                }
                for (int[] off : cardinalOffsets) {
                    BlockState neighbor = level.getBlockState(probe.set(x + off[0], py, z + off[1]));
                    BlockState neighborMatch = matchNaturalTerrainBlock(neighbor, isTop);
                    if (neighborMatch != null) {
                        return neighborMatch;
                    }
                }
            }
        }

        BlockState baseMatch = matchNaturalTerrainBlock(baseState, isTop);
        if (baseMatch != null) {
            return baseMatch;
        }

        if (groundState.is(Blocks.STONE) || groundState.is(Blocks.DEEPSLATE)
                || groundState.is(Blocks.ANDESITE) || groundState.is(Blocks.GRANITE)
                || groundState.is(Blocks.DIORITE) || groundState.is(Blocks.TUFF)
                || groundState.is(Blocks.GRAVEL)) {
            return Blocks.STONE.defaultBlockState();
        }

        return isTop ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
    }

    private static BlockState matchNaturalTerrainBlock(BlockState state, boolean isTop) {
        if (state == null || state.isAir()) {
            return null;
        }
        if (state.is(Blocks.SAND) || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.CUT_SANDSTONE) || state.is(Blocks.SMOOTH_SANDSTONE)
                || state.is(Blocks.CHISELED_SANDSTONE)) {
            return isTop ? Blocks.SAND.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState();
        }
        if (state.is(Blocks.RED_SAND) || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.TERRACOTTA) || state.is(BlockTags.TERRACOTTA)) {
            return isTop ? Blocks.RED_SAND.defaultBlockState() : Blocks.TERRACOTTA.defaultBlockState();
        }
        if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.ICE)
                || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE)) {
            return isTop ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MUD)) {
            return isTop ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
        }
        return null;
    }
}
