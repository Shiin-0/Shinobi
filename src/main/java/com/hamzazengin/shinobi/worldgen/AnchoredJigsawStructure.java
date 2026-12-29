package com.hamzazengin.shinobi.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Wrapper around {@link JigsawStructure} that anchors elevation to surrounding terrain,
 * rejects unsuitable water/lava sites, and delegates post-placement work to
 * {@link StructureFoundationBuilder}, {@link StructureLiquidHandler}, and {@link AnchoredJigsawPlacementHelper}.
 */
public class AnchoredJigsawStructure extends Structure {

    public static final MapCodec<AnchoredJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            JigsawStructure.CODEC.forGetter(s -> s.delegate),
            Codec.INT.optionalFieldOf("max_height_variance", 16).forGetter(s -> s.maxHeightVariance),
            Codec.INT.optionalFieldOf("sample_radius", 24).forGetter(s -> s.sampleRadius),
            Codec.INT.optionalFieldOf("max_foundation_depth", 36).forGetter(s -> s.maxFoundationDepth),
            Codec.BOOL.optionalFieldOf("allow_shallow_water", false).forGetter(s -> s.allowShallowWater),
            Codec.INT.optionalFieldOf("min_surface_y", Integer.MIN_VALUE).forGetter(s -> s.minSurfaceY),
            Codec.INT.optionalFieldOf("max_surface_y", Integer.MAX_VALUE).forGetter(s -> s.maxSurfaceY)
    ).apply(instance, AnchoredJigsawStructure::new));

    static final int PILLAR_SIZE = StructureFoundationBuilder.PILLAR_SIZE;
    static final int TIER2_MIN_EMBED_DEPTH = StructureFoundationBuilder.TIER2_MIN_EMBED_DEPTH;
    static final int TIER2_MAX_EMBED_DEPTH = StructureFoundationBuilder.TIER2_MAX_EMBED_DEPTH;
    static final int MIN_COLUMN_CLEAR_GAP = StructureFoundationBuilder.MIN_COLUMN_CLEAR_GAP;
    static final int SHALLOW_BLEND_MAX_GAP = StructureFoundationBuilder.SHALLOW_BLEND_MAX_GAP;
    static final int LAVA_SCAN_PADDING = StructureLiquidHandler.LAVA_SCAN_PADDING;
    static final int OVERHEAD_CLEAR_HEIGHT = AnchoredJigsawPlacementHelper.OVERHEAD_CLEAR_HEIGHT;
    static final int OVERHEAD_BLEND_RADIUS = AnchoredJigsawPlacementHelper.OVERHEAD_BLEND_RADIUS;
    static final int PERIMETER_MAX_RADIUS = StructureFoundationBuilder.PERIMETER_MAX_RADIUS;

    private static final int[][] DIRECTIONS = {
            {1, 0}, {1, 1}, {0, 1}, {-1, 1},
            {-1, 0}, {-1, -1}, {0, -1}, {1, -1}
    };

    private final JigsawStructure delegate;
    private final int maxHeightVariance;
    private final int sampleRadius;
    private final int maxFoundationDepth;
    private final boolean allowShallowWater;
    private final int minSurfaceY;
    private final int maxSurfaceY;

    public AnchoredJigsawStructure(JigsawStructure delegate, int maxHeightVariance, int sampleRadius,
                                   int maxFoundationDepth, boolean allowShallowWater) {
        this(delegate, maxHeightVariance, sampleRadius, maxFoundationDepth, allowShallowWater,
                Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public AnchoredJigsawStructure(JigsawStructure delegate, int maxHeightVariance, int sampleRadius,
                                   int maxFoundationDepth, boolean allowShallowWater,
                                   int minSurfaceY, int maxSurfaceY) {
        super(new StructureSettings(
                delegate.biomes(), delegate.spawnOverrides(), delegate.step(), delegate.terrainAdaptation()));
        this.delegate = delegate;
        this.maxHeightVariance = Math.max(4, maxHeightVariance);
        this.sampleRadius = Math.max(8, sampleRadius);
        this.maxFoundationDepth = Math.max(4, maxFoundationDepth);
        this.allowShallowWater = allowShallowWater;
        this.minSurfaceY = minSurfaceY;
        this.maxSurfaceY = maxSurfaceY;
    }

    public static boolean isSurfaceWithinBounds(int surfaceY, int minSurfaceY, int maxSurfaceY) {
        return surfaceY >= minSurfaceY && surfaceY <= maxSurfaceY;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkGenerator generator = context.chunkGenerator();
        if (generator instanceof FlatLevelSource) {
            return delegate.findValidGenerationPoint(context);
        }

        LevelHeightAccessor heightAccessor = context.heightAccessor();
        RandomState randomState = context.randomState();
        int cx = context.chunkPos().getMiddleBlockX();
        int cz = context.chunkPos().getMiddleBlockZ();

        int[] surfaceSamples = new int[17];
        int deepWaterLimit = allowShallowWater ? 6 : 1;
        int maxWaterSamples = allowShallowWater ? 8 : 1;
        int deepWaterSamples = 0;

        int centerSurfaceY = generator.getFirstOccupiedHeight(
                cx, cz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState);
        int centerFloorY = generator.getFirstOccupiedHeight(
                cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState);
        if (StructureLiquidHandler.shouldRejectCenterWater(allowShallowWater, centerSurfaceY, centerFloorY)) {
            return Optional.empty();
        }
        if (StructureLiquidHandler.hasLavaInSampleColumn(
                generator, cx, cz, centerSurfaceY, centerFloorY, heightAccessor, randomState)) {
            return Optional.empty();
        }
        surfaceSamples[0] = centerSurfaceY;

        int idx = 1;
        int innerR = Math.max(4, sampleRadius / 2);
        for (int ring = 0; ring < 2; ring++) {
            int r = ring == 0 ? innerR : sampleRadius;
            int diag = Math.max(3, (int) Math.round(r * 0.7071D));
            for (int[] dir : DIRECTIONS) {
                int sx = cx + (dir[0] != 0 && dir[1] != 0 ? dir[0] * diag : dir[0] * r);
                int sz = cz + (dir[0] != 0 && dir[1] != 0 ? dir[1] * diag : dir[1] * r);

                int sY = generator.getFirstOccupiedHeight(
                        sx, sz, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState);
                int fY = generator.getFirstOccupiedHeight(
                        sx, sz, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState);
                if (StructureLiquidHandler.hasLavaInSampleColumn(
                        generator, sx, sz, sY, fY, heightAccessor, randomState)) {
                    return Optional.empty();
                }
                if (StructureLiquidHandler.shouldRejectWaterSample(sY, fY, deepWaterLimit)) {
                    deepWaterSamples++;
                }
                surfaceSamples[idx++] = sY;
            }
        }

        if (deepWaterSamples > maxWaterSamples) {
            return Optional.empty();
        }

        int[] sorted = Arrays.copyOf(surfaceSamples, surfaceSamples.length);
        Arrays.sort(sorted);
        if ((sorted[sorted.length - 1] - sorted[0]) > maxHeightVariance) {
            return Optional.empty();
        }

        int targetSurfaceY = (sorted[4] + sorted[8]) / 2;
        if (!isSurfaceWithinBounds(targetSurfaceY, minSurfaceY, maxSurfaceY)) {
            return Optional.empty();
        }
        int rawDy = targetSurfaceY - centerSurfaceY;

        Optional<GenerationStub> delegateStubOpt = delegate.findValidGenerationPoint(context);
        if (delegateStubOpt.isEmpty()) {
            return delegateStubOpt;
        }

        GenerationStub delegateStub = delegateStubOpt.get();
        int delegateY = delegateStub.position().getY();
        boolean preserveSunkenOffset = delegateY <= centerSurfaceY - 3;
        int safeDy = computeSafeVerticalShift(rawDy, delegateY, generator.getSeaLevel(), preserveSunkenOffset);
        if (delegateY + safeDy < heightAccessor.getMinY() + 8) {
            safeDy = (heightAccessor.getMinY() + 8) - delegateY;
        }
        if (safeDy == 0) {
            return delegateStubOpt;
        }

        final int verticalShift = safeDy;
        BlockPos shiftedPos = delegateStub.position().offset(0, verticalShift, 0);
        return Optional.of(new GenerationStub(shiftedPos, builder -> {
            StructurePiecesBuilder inner = delegateStub.getPiecesBuilder();
            inner.offsetPiecesVertically(verticalShift);
            for (StructurePiece piece : inner.build().pieces()) {
                builder.addPiece(piece);
            }
        }));
    }

    static int computeSafeVerticalShift(int rawDy, int delegateY, int seaLevel, boolean preserveSunkenOffset) {
        int clampedDy = Math.max(0, Math.min(4, rawDy));
        if (!preserveSunkenOffset) {
            int minSafeStartY = seaLevel + 1;
            if (delegateY + clampedDy < minSafeStartY) {
                clampedDy = minSafeStartY - delegateY;
            }
        }
        return clampedDy;
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structureManager, ChunkGenerator chunkGenerator,
                           RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
        super.afterPlace(level, structureManager, chunkGenerator, random, chunkBox, chunkPos, pieces);
        if (maxFoundationDepth <= 0) {
            return;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int worldMinY = level.getMinY() + 1;
        int worldMaxY = level.getMaxY();

        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox pieceBox = piece.getBoundingBox();
            boolean intersectsPiece = pieceBox.intersects(chunkBox);
            if (!intersectsPiece && !intersectsExpandedHorizontal(pieceBox, chunkBox, PERIMETER_MAX_RADIUS)) {
                continue;
            }
            if (piece instanceof PoolElementStructurePiece poolPiece && isSkyBridgeElement(poolPiece.getElement())) {
                continue;
            }
            int scanLow = Math.max(worldMinY, pieceBox.minY());
            int scanHigh = Math.min(worldMaxY - 1, pieceBox.maxY());
            if (scanLow > scanHigh) {
                continue;
            }

            if (!intersectsPiece) {
                clearOverheadNaturalTerrain(level, cursor, chunkBox, pieces, piece, pieceBox, 1, 0, 1, 0, scanHigh, worldMaxY, null);
                StructureFoundationBuilder.blendPerimeterTerrain(
                        level, cursor, pieces, piece, chunkBox, pieceBox, 1, 0, 1, 0, worldMinY, null, null);
                if (piece instanceof PoolElementStructurePiece poolPiece
                        && MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(poolPiece)
                        && intersectsExpandedHorizontal(pieceBox, chunkBox, MyobokuzanSanctuaryPostProcessor.ARENA_OUTER_RADIUS)) {
                    MyobokuzanSanctuaryPostProcessor.maybeSpawnMyobokuzanBoss(level, pieceBox, chunkBox);
                }
                continue;
            }

            int x0 = Math.max(chunkBox.minX(), pieceBox.minX());
            int x1 = Math.min(chunkBox.maxX(), pieceBox.maxX());
            int z0 = Math.max(chunkBox.minZ(), pieceBox.minZ());
            int z1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ());
            int width = (x1 - x0) + 1;
            int depthSpan = (z1 - z0) + 1;
            int[][] baseYs = new int[width][depthSpan];
            int[][] gapDepths = new int[width][depthSpan];
            BlockState[][] baseStates = new BlockState[width][depthSpan];

            BlockState dominantBaseState = null;
            int minBaseY = Integer.MAX_VALUE;
            int maxBaseY = Integer.MIN_VALUE;

            for (int x = x0; x <= x1; x++) {
                int xi = x - x0;
                for (int z = z0; z <= z1; z++) {
                    int zi = z - z0;
                    int baseY = -1;
                    BlockState baseState = null;
                    for (int y = scanLow; y <= scanHigh; y++) {
                        BlockState candidate = level.getBlockState(cursor.set(x, y, z));
                        if (StructureFoundationBuilder.isStructuralBase(candidate)) {
                            baseY = y;
                            baseState = candidate;
                            break;
                        }
                    }
                    baseYs[xi][zi] = baseY;
                    baseStates[xi][zi] = baseState;
                    if (baseY < 0) {
                        continue;
                    }
                    if (dominantBaseState == null) dominantBaseState = baseState;
                    if (baseY < minBaseY) minBaseY = baseY;
                    if (baseY > maxBaseY) maxBaseY = baseY;
                    gapDepths[xi][zi] = StructureFoundationBuilder.measureFoundationGap(
                            level, cursor, x, baseY, z, worldMinY, maxFoundationDepth);
                }
            }

            if (dominantBaseState == null) dominantBaseState = Blocks.COBBLESTONE.defaultBlockState();
            if (minBaseY == Integer.MAX_VALUE) {
                minBaseY = scanLow;
                maxBaseY = scanHigh;
            }

            StructureLiquidHandler.clearLavaAroundPiece(
                    level, cursor, chunkBox, pieceBox, minBaseY, maxBaseY, worldMinY, worldMaxY, dominantBaseState);
            StructureFoundationBuilder.applyPieceFoundations(
                    level, cursor, pieceBox, x0, x1, z0, z1, worldMinY, maxFoundationDepth, baseYs, gapDepths, baseStates);
            StructureLiquidHandler.frameStructureWater(
                    level, chunkBox, pieceBox, x0, x1, z0, z1, scanLow, scanHigh, worldMinY, worldMaxY,
                    maxFoundationDepth, dominantBaseState);
            clearOverheadNaturalTerrain(level, cursor, chunkBox, pieces, piece, pieceBox, x0, x1, z0, z1, scanHigh, worldMaxY, baseYs);
            StructureEntranceClearer.clearBlockedEntrances(
                    level, cursor, pieces, piece, chunkBox, pieceBox, x0, x1, z0, z1, worldMinY, worldMaxY, baseYs);
            clearInteriorNaturalFlora(level, cursor, x0, x1, z0, z1, scanLow, scanHigh, baseYs);
            StructureFoundationBuilder.blendPerimeterTerrain(
                    level, cursor, pieces, piece, chunkBox, pieceBox, x0, x1, z0, z1, worldMinY, baseYs, baseStates);
            if (piece instanceof PoolElementStructurePiece poolPiece) {
                if (MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(poolPiece)) {
                    MyobokuzanSanctuaryPostProcessor.maybeSpawnMyobokuzanBoss(level, pieceBox, chunkBox);
                }
                if (UchihaShrinePostProcessor.isShrinePiece(poolPiece)) {
                    UchihaShrinePostProcessor.maybeSpawnUchihaBoss(level, pieceBox, chunkBox);
                }
                if (VillageMissionBoardPostProcessor.isVillageCenterPiece(poolPiece)) {
                    VillageMissionBoardPostProcessor.maybePlaceMissionBoard(level, poolPiece, pieceBox, chunkBox);
                }
            }
        }

        StructureFoundationBuilder.bridgeInterPieceTrenches(level, cursor, pieces, chunkBox, worldMinY, worldMaxY);
    }

    // --- Delegated Helpers (preserved API) ---
    public static boolean isNaturalOverhangBlock(BlockState state) { return AnchoredJigsawPlacementHelper.isNaturalOverhangBlock(state); }
    public static void clearSkyBridgeCache() { AnchoredJigsawPlacementHelper.clearSkyBridgeCache(); }
    static boolean intersectsExpandedHorizontal(BoundingBox pieceBox, BoundingBox chunkBox, int horizontalPadding) {
        return AnchoredJigsawPlacementHelper.intersectsExpandedHorizontal(pieceBox, chunkBox, horizontalPadding);
    }
    static void clearInteriorNaturalFlora(WorldGenLevel level, BlockPos.MutableBlockPos cursor, int x0, int x1, int z0, int z1,
                                          int scanLow, int scanHigh, int[][] baseYs) {
        AnchoredJigsawPlacementHelper.clearInteriorNaturalFlora(level, cursor, x0, x1, z0, z1, scanLow, scanHigh, baseYs);
    }
    static boolean isLeakedNaturalFlora(BlockState state) { return AnchoredJigsawPlacementHelper.isLeakedNaturalFlora(state); }
    static void clearOverheadNaturalTerrain(WorldGenLevel level, BlockPos.MutableBlockPos cursor, BoundingBox chunkBox,
                                            PiecesContainer pieces, StructurePiece currentPiece, BoundingBox pieceBox,
                                            int x0, int x1, int z0, int z1, int scanHigh, int worldMaxY, int[][] baseYs) {
        AnchoredJigsawPlacementHelper.clearOverheadNaturalTerrain(
                level, cursor, chunkBox, pieces, currentPiece, pieceBox, x0, x1, z0, z1, scanHigh, worldMaxY, baseYs);
    }
    static int computeTerraceJitter(int x, int z) { return AnchoredJigsawPlacementHelper.computeTerraceJitter(x, z); }
    static List<BoundingBox> collectNearbyOtherBoxes(PiecesContainer pieces, StructurePiece currentPiece, BoundingBox queryBox) {
        return AnchoredJigsawPlacementHelper.collectNearbyOtherBoxes(pieces, currentPiece, queryBox);
    }
    static List<BoundingBox> collectNearbyOtherBoxes(List<StructurePiece> pieces, StructurePiece currentPiece, BoundingBox queryBox) {
        return AnchoredJigsawPlacementHelper.collectNearbyOtherBoxes(pieces, currentPiece, queryBox);
    }
    static boolean isInsideAnyBox(List<BoundingBox> boxes, int x, int y, int z) {
        return AnchoredJigsawPlacementHelper.isInsideAnyBox(boxes, x, y, z);
    }
    static boolean isInsideOtherPiece(PiecesContainer pieces, StructurePiece currentPiece, int x, int y, int z) {
        return AnchoredJigsawPlacementHelper.isInsideOtherPiece(pieces, currentPiece, x, y, z);
    }
    static boolean isInsideOtherPiece(List<StructurePiece> pieces, StructurePiece currentPiece, int x, int y, int z) {
        return AnchoredJigsawPlacementHelper.isInsideOtherPiece(pieces, currentPiece, x, y, z);
    }
    static boolean isSkyBridgeElement(StructurePoolElement element) { return AnchoredJigsawPlacementHelper.isSkyBridgeElement(element); }
    static boolean[][] planPiecePillars(BoundingBox pieceBox, int x0, int x1, int z0, int z1, int[][] baseYs, int[][] gapDepths) {
        return StructureFoundationBuilder.planPiecePillars(pieceBox, x0, x1, z0, z1, baseYs, gapDepths);
    }
    static boolean isLavaBlock(BlockState state) { return StructureLiquidHandler.isLavaBlock(state); }
    static boolean shouldRejectCenterWater(boolean allowShallowWater, int centerSurfaceY, int centerFloorY) {
        return StructureLiquidHandler.shouldRejectCenterWater(allowShallowWater, centerSurfaceY, centerFloorY);
    }
    static boolean shouldRejectWaterSample(int surfaceY, int floorY, int deepWaterLimit) {
        return StructureLiquidHandler.shouldRejectWaterSample(surfaceY, floorY, deepWaterLimit);
    }
    static int selectPillarSize(int gapDepth, int pieceWidth) { return StructureFoundationBuilder.selectPillarSize(gapDepth, pieceWidth); }
    static int computePillarStride(int pillarSize) { return StructureFoundationBuilder.computePillarStride(pillarSize); }
    static int[] computeAxisPillarStarts(int min, int max, int pillarSize, int minClearGap) {
        return StructureFoundationBuilder.computeAxisPillarStarts(min, max, pillarSize, minClearGap);
    }
    static boolean isAxisPillarCoord(int coord, int[] starts, int pillarSize) {
        return StructureFoundationBuilder.isAxisPillarCoord(coord, starts, pillarSize);
    }
    static boolean isOnPiecePillarGrid(int x, int z, int[] xStarts, int[] zStarts, int pillarSize) {
        return StructureFoundationBuilder.isOnPiecePillarGrid(x, z, xStarts, zStarts, pillarSize);
    }
    static boolean isOnGlobalPillarGrid(int x, int z, int pillarSize, int stride) {
        return StructureFoundationBuilder.isOnGlobalPillarGrid(x, z, pillarSize, stride);
    }
    static boolean isCornerPillarPoint(int x, int z, int minX, int maxX, int minZ, int maxZ, int pillarSize) {
        return StructureFoundationBuilder.isCornerPillarPoint(x, z, minX, maxX, minZ, maxZ, pillarSize);
    }
    static boolean isConvexFootprintCorner(boolean hasBase, boolean noNegX, boolean noPosX, boolean noNegZ, boolean noPosZ) {
        return StructureFoundationBuilder.isConvexFootprintCorner(hasBase, noNegX, noPosX, noNegZ, noPosZ);
    }
    static boolean isWaterEdgeToFrame(BlockState sourceState, BlockState neighborState, BlockState aboveSourceState,
                                        BlockState belowSourceState, BlockState belowNeighborState, int y, int pieceMinY) {
        return StructureLiquidHandler.isWaterEdgeToFrame(
                sourceState, neighborState, aboveSourceState, belowSourceState, belowNeighborState, y, pieceMinY);
    }
    static int computeTier2EmbedDepth(int x, int z) { return StructureFoundationBuilder.computeTier2EmbedDepth(x, z); }
    static boolean isStructuralBase(BlockState state) { return StructureFoundationBuilder.isStructuralBase(state); }
    static boolean isFoundationReplaceable(BlockState state) { return StructureFoundationBuilder.isFoundationReplaceable(state); }
    static BlockState pickFoundationBlock(BlockState baseState, int x, int y, int z, int depth) {
        return StructureFoundationBuilder.pickFoundationBlock(baseState, x, y, z, depth);
    }

    @Override
    public StructureType<?> type() {
        return ShinobiStructures.ANCHORED_JIGSAW.get();
    }
}
