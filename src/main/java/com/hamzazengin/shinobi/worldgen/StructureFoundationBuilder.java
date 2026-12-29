package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.worldgen.FoundationTerrainSampler.EdgeColumnInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates proportional support foundations, perimeter terrain blending,
 * rocky talus softening, and inter-piece trench bridging for {@link AnchoredJigsawStructure}.
 * Delegates terrain sampling to {@link FoundationTerrainSampler} and pillar planning to {@link FoundationPillarPlacer}.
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

    public static void clearCache() {
        FoundationTerrainSampler.clearCache();
    }

    private StructureFoundationBuilder() {
    }

    static void applyPieceFoundations(WorldGenLevel level,
                                      BlockPos.MutableBlockPos cursor,
                                      BoundingBox pieceBox,
                                      int x0, int x1, int z0, int z1,
                                      int worldMinY,
                                      int maxFoundationDepth,
                                      int[][] baseYs,
                                      int[][] gapDepths,
                                      BlockState[][] baseStates) {
        planPiecePillars(pieceBox, x0, x1, z0, z1, baseYs, gapDepths);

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
                        BlockState fillState = pickNaturalBlendSurfaceBlock(baseState, groundBelow, x, y, z, depth);
                        level.setBlock(cursor.set(x, y, z), fillState, 2);
                    }
                } else {
                    int embedDepth = computeTier2EmbedDepth(x, z);
                    int stopY = Math.max(worldMinY, baseY - Math.min(maxFoundationDepth, gap + embedDepth));
                    fillFoundationColumn(level, cursor, baseState, x, z, baseY, stopY);
                }
            }
        }
    }

    static void blendPerimeterTerrain(WorldGenLevel level,
                                      BlockPos.MutableBlockPos cursor,
                                      PiecesContainer pieces,
                                      StructurePiece currentPiece,
                                      BoundingBox chunkBox,
                                      BoundingBox pieceBox,
                                      int x0, int x1, int z0, int z1,
                                      int worldMinY,
                                      int[][] baseYs,
                                      BlockState[][] baseStates) {
        int bx0 = Math.max(chunkBox.minX(), pieceBox.minX() - PERIMETER_BLEND_RADIUS);
        int bx1 = Math.min(chunkBox.maxX(), pieceBox.maxX() + PERIMETER_BLEND_RADIUS);
        int bz0 = Math.max(chunkBox.minZ(), pieceBox.minZ() - PERIMETER_BLEND_RADIUS);
        int bz1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ() + PERIMETER_BLEND_RADIUS);
        List<BoundingBox> nearbyBoxes = AnchoredJigsawStructure.collectNearbyOtherBoxes(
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
                EdgeColumnInfo edgeInfo = FoundationTerrainSampler.sampleEdgeColumn(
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

    static void softenRockyShellPerimeter(WorldGenLevel level,
                                          BlockPos.MutableBlockPos cursor,
                                          PiecesContainer pieces,
                                          StructurePiece currentPiece,
                                          BoundingBox chunkBox,
                                          BoundingBox pieceBox,
                                          int x0, int x1, int z0, int z1,
                                          int worldMinY,
                                          int[][] baseYs,
                                          BlockState[][] baseStates) {
        int bx0 = Math.max(chunkBox.minX(), pieceBox.minX() - PERIMETER_MAX_RADIUS);
        int bx1 = Math.min(chunkBox.maxX(), pieceBox.maxX() + PERIMETER_MAX_RADIUS);
        int bz0 = Math.max(chunkBox.minZ(), pieceBox.minZ() - PERIMETER_MAX_RADIUS);
        int bz1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ() + PERIMETER_MAX_RADIUS);
        List<BoundingBox> nearbyBoxes = AnchoredJigsawStructure.collectNearbyOtherBoxes(
                pieces, currentPiece, new BoundingBox(bx0, worldMinY, bz0, bx1, pieceBox.maxY() + 2, bz1));
        record RockyEdgeColumn(int baseY, BlockState baseState, int rockyHeight, int rockyTopY) {}
        Map<Long, RockyEdgeColumn> edgeColumnCache = new HashMap<>();
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int x = bx0; x <= bx1; x++) {
            int dxOutside = x < pieceBox.minX() ? pieceBox.minX() - x : (x > pieceBox.maxX() ? x - pieceBox.maxX() : 0);
            int edgeX = Math.max(pieceBox.minX(), Math.min(pieceBox.maxX(), x));
            for (int z = bz0; z <= bz1; z++) {
                int dzOutside = z < pieceBox.minZ() ? pieceBox.minZ() - z : (z > pieceBox.maxZ() ? z - pieceBox.maxZ() : 0);
                if (Math.max(dxOutside, dzOutside) == 0) {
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
                    EdgeColumnInfo edgeInfo = FoundationTerrainSampler.sampleEdgeColumn(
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
                int talusRadius = computeRockyTalusRadius(rockyEdge.rockyHeight());
                if (euclidDist > talusRadius + 0.5D) {
                    continue;
                }
                int scanStartY = Math.min(pieceBox.maxY(), rockyEdge.rockyTopY());
                int scanMinY = Math.max(worldMinY, rockyEdge.baseY() - PERIMETER_BLEND_MAX_DROP);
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
                int skirtTopY = computeRockyTalusTopY(rockyEdge.rockyTopY(), naturalGroundY, euclidDist, talusRadius, x, z);
                boolean snowy = isSnowySurface(level, probe, x, naturalGroundY, z);
                BlockState biomeTop = pickNaturalTerrainBlock(
                        level, cursor.set(x, naturalGroundY, z), rockyEdge.baseState(), x, z, true);
                boolean isDesert = biomeTop.is(Blocks.SAND) || biomeTop.is(Blocks.RED_SAND);
                if (isDesert) {
                    skirtTopY = Math.min(skirtTopY, rockyEdge.baseY());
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
                            talusState = pickTalusRubbleBlock(x, y, z, rockyEdge.baseState());
                        }
                    } else if (isDesert && y >= skirtTopY - 2) {
                        talusState = biomeTop.is(Blocks.RED_SAND)
                                ? Blocks.RED_SANDSTONE.defaultBlockState()
                                : Blocks.SANDSTONE.defaultBlockState();
                    } else {
                        talusState = pickTalusRubbleBlock(x, y, z, rockyEdge.baseState());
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

    static int measureFoundationGap(WorldGenLevel level, BlockPos.MutableBlockPos cursor,
                                    int x, int baseY, int z, int worldMinY, int maxFoundationDepth) {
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

    static void bridgeInterPieceTrenches(WorldGenLevel level, BlockPos.MutableBlockPos cursor,
                                         PiecesContainer pieces, BoundingBox chunkBox,
                                         int worldMinY, int worldMaxY) {
        List<BoundingBox> nearbyBoxes = new ArrayList<>();
        for (StructurePiece piece : pieces.pieces()) {
            if (piece instanceof PoolElementStructurePiece poolPiece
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
                int maxFillY = Math.min(worldMaxY - 1, (int) Math.round((floorY1 * w1 + floorY2 * w2) / (w1 + w2)));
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
                for (int y = maxFillY + 1; y <= Math.min(worldMaxY - 1, maxFillY + 2); y++) {
                    BlockState above = level.getBlockState(probe.set(x, y, z));
                    if (AnchoredJigsawStructure.isNaturalOverhangBlock(above)) {
                        level.setBlock(probe, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    static void fillFoundationColumn(WorldGenLevel level, BlockPos.MutableBlockPos cursor,
                                     BlockState baseState, int x, int z, int baseY, int stopY) {
        int consecutiveSolid = 0;
        for (int y = baseY - 1; y >= stopY; y--) {
            BlockState existing = level.getBlockState(cursor.set(x, y, z));
            if (isFoundationReplaceable(existing)) {
                if (consecutiveSolid >= MIN_SOLID_GROUND_THICKNESS) {
                    break;
                }
                consecutiveSolid = 0;
                level.setBlock(cursor, pickFoundationBlock(baseState, x, y, z, (baseY - 1) - y), 2);
            } else {
                consecutiveSolid++;
                level.setBlock(cursor, pickFoundationBlock(baseState, x, y, z, (baseY - 1) - y), 2);
            }
        }
    }

    // --- Delegated Helpers (preserved package-private API) ---
    static double computeOrganicNoise(int x, int z) { return FoundationTerrainSampler.computeOrganicNoise(x, z); }
    static int computeSlopeNoise(int x, int z) { return FoundationTerrainSampler.computeSlopeNoise(x, z); }
    static int computeRockyTalusRadius(int rockyHeight) { return FoundationTerrainSampler.computeRockyTalusRadius(rockyHeight); }
    static int computeRockyTalusTopY(int rockyTopY, int naturalGroundY, double euclidDist, int talusRadius, int x, int z) {
        return FoundationTerrainSampler.computeRockyTalusTopY(rockyTopY, naturalGroundY, euclidDist, talusRadius, x, z);
    }
    static boolean isSnowyBlock(BlockState state) { return FoundationTerrainSampler.isSnowyBlock(state); }
    static boolean isSnowySurface(WorldGenLevel level, BlockPos.MutableBlockPos probe, int x, int y, int z) {
        return FoundationTerrainSampler.isSnowySurface(level, probe, x, y, z);
    }
    static boolean isRockyShellBlock(BlockState state) { return FoundationTerrainSampler.isRockyShellBlock(state); }
    static BlockState pickTalusRubbleBlock(int x, int y, int z, BlockState edgeBaseState) {
        return FoundationTerrainSampler.pickTalusRubbleBlock(x, y, z, edgeBaseState);
    }
    static boolean isStructuralBase(BlockState state) { return FoundationTerrainSampler.isStructuralBase(state); }
    static boolean isFoundationReplaceable(BlockState state) { return FoundationTerrainSampler.isFoundationReplaceable(state); }
    static BlockState pickFoundationBlock(BlockState baseState, int x, int y, int z, int depth) {
        return FoundationTerrainSampler.pickFoundationBlock(baseState, x, y, z, depth);
    }
    static BlockState pickNaturalBlendSurfaceBlock(BlockState baseState, BlockState groundBelow, int x, int y, int z, int depth) {
        return FoundationTerrainSampler.pickNaturalBlendSurfaceBlock(baseState, groundBelow, x, y, z, depth);
    }
    static BlockState pickNaturalTerrainBlock(WorldGenLevel level, BlockPos.MutableBlockPos cursor, BlockState baseState, int x, int z, boolean isTop) {
        return FoundationTerrainSampler.pickNaturalTerrainBlock(level, cursor, baseState, x, z, isTop);
    }

    static boolean[][] planPiecePillars(BoundingBox pieceBox, int x0, int x1, int z0, int z1, int[][] baseYs, int[][] gapDepths) {
        return FoundationPillarPlacer.planPiecePillars(pieceBox, x0, x1, z0, z1, baseYs, gapDepths);
    }
    static void markPillarFootprint(boolean[][] pillarMask, int[][] baseYs, int[][] gapDepths, int x0, int x1, int z0, int z1, int px0, int px1, int pz0, int pz1) {
        FoundationPillarPlacer.markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, px0, px1, pz0, pz1);
    }
    static boolean hasNearbyOtherPillar(boolean[][] pillarMask, int x0, int z0, int px0, int px1, int pz0, int pz1, int minClearGap) {
        return FoundationPillarPlacer.hasNearbyOtherPillar(pillarMask, x0, z0, px0, px1, pz0, pz1, minClearGap);
    }
    static int selectPillarSize(int gapDepth, int pieceWidth) { return FoundationPillarPlacer.selectPillarSize(gapDepth, pieceWidth); }
    static int computePillarStride(int pillarSize) { return FoundationPillarPlacer.computePillarStride(pillarSize); }
    static int[] computeAxisPillarStarts(int min, int max, int pillarSize, int minClearGap) {
        return FoundationPillarPlacer.computeAxisPillarStarts(min, max, pillarSize, minClearGap);
    }
    static boolean isAxisPillarCoord(int coord, int[] starts, int pillarSize) { return FoundationPillarPlacer.isAxisPillarCoord(coord, starts, pillarSize); }
    static boolean isOnPiecePillarGrid(int x, int z, int[] xStarts, int[] zStarts, int pillarSize) {
        return FoundationPillarPlacer.isOnPiecePillarGrid(x, z, xStarts, zStarts, pillarSize);
    }
    static boolean isOnGlobalPillarGrid(int x, int z, int pillarSize, int stride) {
        return FoundationPillarPlacer.isOnGlobalPillarGrid(x, z, pillarSize, stride);
    }
    static boolean isCornerPillarPoint(int x, int z, int minX, int maxX, int minZ, int maxZ, int pillarSize) {
        return FoundationPillarPlacer.isCornerPillarPoint(x, z, minX, maxX, minZ, maxZ, pillarSize);
    }
    static boolean isConvexFootprintCorner(boolean hasBase, boolean noNegX, boolean noPosX, boolean noNegZ, boolean noPosZ) {
        return FoundationPillarPlacer.isConvexFootprintCorner(hasBase, noNegX, noPosX, noNegZ, noPosZ);
    }
    static int computeTier2EmbedDepth(int x, int z) { return FoundationPillarPlacer.computeTier2EmbedDepth(x, z); }
}
