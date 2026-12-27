package com.hamzazengin.shinobi.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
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
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wrapper around {@link JigsawStructure} that prevents large mod structures from floating
 * on small hilltop spikes or steep cliffs:
 * <ol>
 *   <li>Samples terrain height across a 17-point radial grid around the candidate chunk center
 *       and rejects locations with lava pools, excessive elevation spread, or water exceeding limits.</li>
 *   <li>Anchors the jigsaw start elevation toward the surrounding terrain median/lower-quartile
 *       instead of an isolated peak spike.</li>
 *   <li>During {@link #afterPlace}, scans the full piece height, delegates proportional 2x2 corner-first
 *       symmetric foundation building to {@link StructureFoundationBuilder}, delegates water framing and
 *       lava clearing to {@link StructureLiquidHandler}, and removes floating natural terrain overhangs
 *       above placed pieces.</li>
 * </ol>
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
    static final int OVERHEAD_CLEAR_HEIGHT = 36;
    static final int OVERHEAD_BLEND_RADIUS = 6;
    static final int PERIMETER_MAX_RADIUS = StructureFoundationBuilder.PERIMETER_MAX_RADIUS;

    private static final int[][] DIRECTIONS = {
            {1, 0}, {1, 1}, {0, 1}, {-1, 1},
            {-1, 0}, {-1, -1}, {0, -1}, {1, -1}
    };
    private static final ConcurrentHashMap<StructurePoolElement, Boolean> SKY_BRIDGE_CACHE = new ConcurrentHashMap<>();

    private final JigsawStructure delegate;
    private final int maxHeightVariance;
    private final int sampleRadius;
    private final int maxFoundationDepth;
    private final boolean allowShallowWater;
    private final int minSurfaceY;
    private final int maxSurfaceY;

    public AnchoredJigsawStructure(JigsawStructure delegate,
                                   int maxHeightVariance,
                                   int sampleRadius,
                                   int maxFoundationDepth,
                                   boolean allowShallowWater) {
        this(delegate, maxHeightVariance, sampleRadius, maxFoundationDepth, allowShallowWater,
                Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public AnchoredJigsawStructure(JigsawStructure delegate,
                                   int maxHeightVariance,
                                   int sampleRadius,
                                   int maxFoundationDepth,
                                   boolean allowShallowWater,
                                   int minSurfaceY,
                                   int maxSurfaceY) {
        super(new StructureSettings(
                delegate.biomes(),
                delegate.spawnOverrides(),
                delegate.step(),
                delegate.terrainAdaptation()
        ));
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
                int stepX = dir[0] != 0 && dir[1] != 0 ? dir[0] * diag : dir[0] * r;
                int stepZ = dir[0] != 0 && dir[1] != 0 ? dir[1] * diag : dir[1] * r;
                int sx = cx + stepX;
                int sz = cz + stepZ;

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
        int minY = sorted[0];
        int maxY = sorted[sorted.length - 1];
        if ((maxY - minY) > maxHeightVariance) {
            return Optional.empty();
        }

        int p25Y = sorted[4];
        int medianY = sorted[8];
        int targetSurfaceY = (p25Y + medianY) / 2;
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
    public void afterPlace(WorldGenLevel level,
                           StructureManager structureManager,
                           ChunkGenerator chunkGenerator,
                           RandomSource random,
                           BoundingBox chunkBox,
                           ChunkPos chunkPos,
                           PiecesContainer pieces) {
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
            boolean intersectsPerimeter = intersectsPiece
                    || intersectsExpandedHorizontal(pieceBox, chunkBox, PERIMETER_MAX_RADIUS);
            if (!intersectsPerimeter) {
                continue;
            }
            if (piece instanceof PoolElementStructurePiece poolPiece
                    && isSkyBridgeElement(poolPiece.getElement())) {
                continue;
            }

            int scanLow = Math.max(worldMinY, pieceBox.minY());
            int scanHigh = Math.min(worldMaxY - 1, pieceBox.maxY());
            if (scanLow > scanHigh) {
                continue;
            }

            if (!intersectsPiece) {
                clearOverheadNaturalTerrain(
                        level, cursor, chunkBox, pieces, piece, pieceBox, 1, 0, 1, 0, scanHigh, worldMaxY, null);
                StructureFoundationBuilder.blendPerimeterTerrain(
                        level, cursor, pieces, piece, chunkBox, pieceBox, 1, 0, 1, 0, worldMinY,
                        null, null);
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

            BlockState dominantBaseState = null;
            int minBaseY = Integer.MAX_VALUE;
            int maxBaseY = Integer.MIN_VALUE;

            int width = (x1 - x0) + 1;
            int depthSpan = (z1 - z0) + 1;
            int[][] baseYs = new int[width][depthSpan];
            int[][] gapDepths = new int[width][depthSpan];
            BlockState[][] baseStates = new BlockState[width][depthSpan];

            for (int x = x0; x <= x1; x++) {
                int xi = x - x0;
                for (int z = z0; z <= z1; z++) {
                    int zi = z - z0;
                    int baseY = -1;
                    BlockState baseState = null;
                    for (int y = scanLow; y <= scanHigh; y++) {
                        BlockState candidate = level.getBlockState(cursor.set(x, y, z));
                        if (StructureFoundationBuilder.isStructuralBase(candidate)) {
                            if (baseY < 0) {
                                baseY = y;
                                baseState = candidate;
                                break;
                            }
                        }
                    }
                    baseYs[xi][zi] = baseY;
                    baseStates[xi][zi] = baseState;
                    if (baseY < 0) {
                        continue;
                    }

                    if (dominantBaseState == null) {
                        dominantBaseState = baseState;
                    }
                    if (baseY < minBaseY) {
                        minBaseY = baseY;
                    }
                    if (baseY > maxBaseY) {
                        maxBaseY = baseY;
                    }

                    int gap = StructureFoundationBuilder.measureFoundationGap(
                            level, cursor, x, baseY, z, worldMinY, maxFoundationDepth);
                    gapDepths[xi][zi] = gap;
                }
            }

            if (dominantBaseState == null) {
                dominantBaseState = Blocks.COBBLESTONE.defaultBlockState();
            }
            if (minBaseY == Integer.MAX_VALUE) {
                minBaseY = scanLow;
                maxBaseY = scanHigh;
            }

            StructureLiquidHandler.clearLavaAroundPiece(
                    level, cursor, chunkBox, pieceBox, minBaseY, maxBaseY, worldMinY, worldMaxY, dominantBaseState);
            StructureFoundationBuilder.applyPieceFoundations(
                    level, cursor, pieceBox, x0, x1, z0, z1, worldMinY, maxFoundationDepth,
                    baseYs, gapDepths, baseStates);
            StructureLiquidHandler.frameStructureWater(
                    level, chunkBox, pieceBox, x0, x1, z0, z1, scanLow, scanHigh, worldMinY, worldMaxY,
                    maxFoundationDepth, dominantBaseState);
            clearOverheadNaturalTerrain(
                    level, cursor, chunkBox, pieces, piece, pieceBox, x0, x1, z0, z1, scanHigh, worldMaxY, baseYs);
            StructureEntranceClearer.clearBlockedEntrances(
                    level, cursor, pieces, piece, chunkBox, pieceBox, x0, x1, z0, z1, worldMinY, worldMaxY, baseYs);
            clearInteriorNaturalFlora(level, cursor, x0, x1, z0, z1, scanLow, scanHigh, baseYs);
            StructureFoundationBuilder.blendPerimeterTerrain(
                    level, cursor, pieces, piece, chunkBox, pieceBox, x0, x1, z0, z1, worldMinY,
                    baseYs, baseStates);
            if (piece instanceof PoolElementStructurePiece poolPiece
                    && MyobokuzanSanctuaryPostProcessor.isSanctuaryPiece(poolPiece)) {
                MyobokuzanSanctuaryPostProcessor.maybeSpawnMyobokuzanBoss(level, pieceBox, chunkBox);
            }
            if (piece instanceof PoolElementStructurePiece poolPiece
                    && UchihaShrinePostProcessor.isShrinePiece(poolPiece)) {
                UchihaShrinePostProcessor.maybeSpawnUchihaBoss(level, pieceBox, chunkBox);
            }
            if (piece instanceof PoolElementStructurePiece poolPiece
                    && VillageMissionBoardPostProcessor.isVillageCenterPiece(poolPiece)) {
                VillageMissionBoardPostProcessor.maybePlaceMissionBoard(level, poolPiece, pieceBox, chunkBox);
            }
        }

        StructureFoundationBuilder.bridgeInterPieceTrenches(level, cursor, pieces, chunkBox, worldMinY, worldMaxY);
    }

    static boolean intersectsExpandedHorizontal(BoundingBox pieceBox, BoundingBox chunkBox, int horizontalPadding) {
        return pieceBox.maxX() + horizontalPadding >= chunkBox.minX()
                && pieceBox.minX() - horizontalPadding <= chunkBox.maxX()
                && pieceBox.maxZ() + horizontalPadding >= chunkBox.minZ()
                && pieceBox.minZ() - horizontalPadding <= chunkBox.maxZ()
                && pieceBox.maxY() >= chunkBox.minY()
                && pieceBox.minY() <= chunkBox.maxY();
    }

    /**
     * Removes natural ground clutter (dead bushes, grasses, ferns, snow layers) that
     * may leak onto enclosed interior floors during worldgen without touching outdoor
     * gardens or mod decorative blocks such as bonsai trees.
     */
    static void clearInteriorNaturalFlora(WorldGenLevel level,
                                          BlockPos.MutableBlockPos cursor,
                                          int x0,
                                          int x1,
                                          int z0,
                                          int z1,
                                          int scanLow,
                                          int scanHigh,
                                          int[][] baseYs) {
        if (baseYs == null || x0 > x1 || z0 > z1) {
            return;
        }
        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                int baseY = baseYs[xi][zi];
                if (baseY < 0 || baseY >= scanHigh) {
                    continue;
                }
                int startY = Math.max(scanLow, baseY + 1);
                // Track highest solid roof block in this column inside the piece
                int highestSolidY = -1;
                for (int y = scanHigh; y >= startY + 2; y--) {
                    if (StructureFoundationBuilder.isStructuralBase(level.getBlockState(cursor.set(x, y, z)))) {
                        highestSolidY = y;
                        break;
                    }
                }
                if (highestSolidY < 0) {
                    continue; // Open-air column (courtyard/garden) — leave natural flora alone
                }
                for (int y = startY; y < highestSolidY; y++) {
                    BlockState state = level.getBlockState(cursor.set(x, y, z));
                    if (isLeakedNaturalFlora(state)) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    static boolean isLeakedNaturalFlora(BlockState state) {
        return state != null && (state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.SNOW));
    }

    static void clearOverheadNaturalTerrain(WorldGenLevel level,
                                            BlockPos.MutableBlockPos cursor,
                                            BoundingBox chunkBox,
                                            PiecesContainer pieces,
                                            StructurePiece currentPiece,
                                            BoundingBox pieceBox,
                                            int x0,
                                            int x1,
                                            int z0,
                                            int z1,
                                            int scanHigh,
                                            int worldMaxY,
                                            int[][] baseYs) {
        if (pieceBox.maxY() >= worldMaxY - 1 || scanHigh < pieceBox.maxY()) {
            return;
        }
        int maxClearY = Math.min(worldMaxY - 1, pieceBox.maxY() + OVERHEAD_CLEAR_HEIGHT);

        if (baseYs != null && x0 <= x1 && z0 <= z1) {
            java.util.List<BoundingBox> overheadBoxes = new java.util.ArrayList<>();
            for (StructurePiece other : pieces.pieces()) {
                if (other == currentPiece) {
                    continue;
                }
                BoundingBox b = other.getBoundingBox();
                if (b.maxX() >= x0 && b.minX() <= x1
                        && b.maxZ() >= z0 && b.minZ() <= z1
                        && b.maxY() >= pieceBox.maxY() + 1 && b.minY() <= maxClearY) {
                    overheadBoxes.add(b);
                }
            }
            for (int x = x0; x <= x1; x++) {
                int xi = x - x0;
                for (int z = z0; z <= z1; z++) {
                    int zi = z - z0;
                    if (baseYs[xi][zi] < 0) {
                        continue;
                    }
                    for (int y = pieceBox.maxY() + 1; y <= maxClearY; y++) {
                        if (!overheadBoxes.isEmpty() && isInsideAnyBox(overheadBoxes, x, y, z)) {
                            continue;
                        }
                        BlockState state = level.getBlockState(cursor.set(x, y, z));
                        if (isNaturalOverhangBlock(state) || !state.getFluidState().isEmpty()) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        int bx0 = Math.max(chunkBox.minX(), pieceBox.minX() - OVERHEAD_BLEND_RADIUS);
        int bx1 = Math.min(chunkBox.maxX(), pieceBox.maxX() + OVERHEAD_BLEND_RADIUS);
        int bz0 = Math.max(chunkBox.minZ(), pieceBox.minZ() - OVERHEAD_BLEND_RADIUS);
        int bz1 = Math.min(chunkBox.maxZ(), pieceBox.maxZ() + OVERHEAD_BLEND_RADIUS);
        java.util.List<BoundingBox> blendNearbyBoxes = collectNearbyOtherBoxes(
                pieces, currentPiece, new BoundingBox(bx0, pieceBox.minY(), bz0, bx1, maxClearY, bz1));
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int x = bx0; x <= bx1; x++) {
            int dxOutside = x < pieceBox.minX() ? pieceBox.minX() - x : (x > pieceBox.maxX() ? x - pieceBox.maxX() : 0);
            for (int z = bz0; z <= bz1; z++) {
                int dzOutside = z < pieceBox.minZ() ? pieceBox.minZ() - z : (z > pieceBox.maxZ() ? z - pieceBox.maxZ() : 0);
                double euclidDist = Math.hypot(dxOutside, dzOutside);
                if (euclidDist == 0.0D || euclidDist > OVERHEAD_BLEND_RADIUS + 0.5D) {
                    continue;
                }
                int organicNoise = euclidDist >= 2.0D
                        ? (int) Math.round(StructureFoundationBuilder.computeOrganicNoise(x, z))
                        : 0;
                int startTerraceY = pieceBox.minY() + 3 + (int) Math.round(euclidDist * 1.65D) + organicNoise;
                int lowestClearedY = Integer.MAX_VALUE;
                boolean clearedSnowy = false;
                for (int y = startTerraceY; y <= maxClearY; y++) {
                    if (isInsideAnyBox(blendNearbyBoxes, x, y, z)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor.set(x, y, z));
                    if (isNaturalOverhangBlock(state)) {
                        if (StructureFoundationBuilder.isSnowyBlock(state)) {
                            clearedSnowy = true;
                        }
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                        if (y < lowestClearedY) {
                            lowestClearedY = y;
                        }
                    }
                }
                if (lowestClearedY != Integer.MAX_VALUE) {
                    int belowY = lowestClearedY - 1;
                    BlockState belowState = level.getBlockState(cursor.set(x, belowY, z));
                    if (level.getBlockState(probe.set(x, lowestClearedY, z)).isAir()) {
                        boolean snowyNearby = clearedSnowy
                                || StructureFoundationBuilder.isSnowySurface(level, probe, x, belowY, z);
                        if (snowyNearby && !belowState.isAir() && belowState.getFluidState().isEmpty()) {
                            if (belowState.is(Blocks.DIRT) || belowState.is(Blocks.GRASS_BLOCK)) {
                                level.setBlock(cursor.set(x, belowY, z), Blocks.SNOW_BLOCK.defaultBlockState(), 2);
                            }
                            level.setBlock(probe.set(x, lowestClearedY, z), Blocks.SNOW.defaultBlockState(), 2);
                        } else if (belowState.is(Blocks.DIRT)) {
                            BlockState grassState = StructureFoundationBuilder.pickNaturalTerrainBlock(
                                    level, cursor.set(x, belowY, z), Blocks.DIRT.defaultBlockState(), x, z, true);
                            level.setBlock(cursor.set(x, belowY, z), grassState, 2);
                        }
                    }
                }
            }
        }
    }

    static int computeTerraceJitter(int x, int z) {
        int gx = Math.floorDiv(x, 2);
        int gz = Math.floorDiv(z, 2);
        int h = (gx * 73856093) ^ (gz * 19349663);
        h ^= (h >>> 13);
        return Math.floorMod(h, 3) - 1;
    }

    static java.util.List<BoundingBox> collectNearbyOtherBoxes(PiecesContainer pieces,
                                                                 StructurePiece currentPiece,
                                                                 BoundingBox queryBox) {
        if (pieces == null) {
            return java.util.List.of();
        }
        return collectNearbyOtherBoxes(pieces.pieces(), currentPiece, queryBox);
    }

    static java.util.List<BoundingBox> collectNearbyOtherBoxes(java.util.List<StructurePiece> pieces,
                                                                 StructurePiece currentPiece,
                                                                 BoundingBox queryBox) {
        if (pieces == null || pieces.isEmpty() || queryBox == null) {
            return java.util.List.of();
        }
        java.util.List<BoundingBox> result = new java.util.ArrayList<>();
        for (StructurePiece other : pieces) {
            if (other == currentPiece) {
                continue;
            }
            BoundingBox box = other.getBoundingBox();
            if (box.intersects(queryBox)) {
                result.add(box);
            }
        }
        return result;
    }

    static boolean isInsideAnyBox(java.util.List<BoundingBox> boxes, int x, int y, int z) {
        for (int i = 0, size = boxes.size(); i < size; i++) {
            BoundingBox box = boxes.get(i);
            if (x >= box.minX() && x <= box.maxX()
                    && y >= box.minY() && y <= box.maxY()
                    && z >= box.minZ() && z <= box.maxZ()) {
                return true;
            }
        }
        return false;
    }

    static boolean isInsideOtherPiece(PiecesContainer pieces,
                                      StructurePiece currentPiece,
                                      int x,
                                      int y,
                                      int z) {
        return isInsideOtherPiece(pieces.pieces(), currentPiece, x, y, z);
    }

    static boolean isInsideOtherPiece(java.util.List<StructurePiece> pieces,
                                      StructurePiece currentPiece,
                                      int x,
                                      int y,
                                      int z) {
        for (StructurePiece other : pieces) {
            if (other == currentPiece) {
                continue;
            }
            BoundingBox box = other.getBoundingBox();
            if (x >= box.minX() && x <= box.maxX()
                    && y >= box.minY() && y <= box.maxY()
                    && z >= box.minZ() && z <= box.maxZ()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isNaturalOverhangBlock(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        net.minecraft.resources.Identifier blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (com.hamzazengin.shinobi.ShinobiMod.MOD_ID.equals(blockId.getNamespace())) {
            return false;
        }
        if (state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.LEAVES)) {
            return true;
        }
        String blockPath = blockId.getPath();
        if (blockPath.endsWith("_terracotta")) {
            return true;
        }
        if ("minecraft".equals(blockId.getNamespace())
                && (blockPath.endsWith("_log")
                || blockPath.endsWith("_wood")
                || blockPath.endsWith("_leaves"))) {
            return true;
        }
        return state.is(Blocks.STONE)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.DRIPSTONE_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MUD)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.TERRACOTTA)
                || state.is(Blocks.COAL_ORE)
                || state.is(Blocks.DEEPSLATE_COAL_ORE)
                || state.is(Blocks.IRON_ORE)
                || state.is(Blocks.DEEPSLATE_IRON_ORE)
                || state.is(Blocks.COPPER_ORE)
                || state.is(Blocks.DEEPSLATE_COPPER_ORE)
                || state.is(Blocks.GOLD_ORE)
                || state.is(Blocks.DEEPSLATE_GOLD_ORE)
                || state.is(Blocks.REDSTONE_ORE)
                || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.EMERALD_ORE)
                || state.is(Blocks.DEEPSLATE_EMERALD_ORE)
                || state.is(Blocks.LAPIS_ORE)
                || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE)
                || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.ICE)
                || state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || state.is(Blocks.VINE)
                || state.is(Blocks.COCOA)
                || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.BAMBOO);
    }

    public static void clearSkyBridgeCache() {
        SKY_BRIDGE_CACHE.clear();
    }

    static boolean isSkyBridgeElement(StructurePoolElement element) {
        Boolean cached = SKY_BRIDGE_CACHE.get(element);
        if (cached != null) {
            return cached;
        }
        if (SKY_BRIDGE_CACHE.size() > 2048) {
            SKY_BRIDGE_CACHE.clear();
        }
        boolean isSkyBridge = element.toString().contains("sky_bridge");
        SKY_BRIDGE_CACHE.putIfAbsent(element, isSkyBridge);
        return isSkyBridge;
    }

    static boolean[][] planPiecePillars(BoundingBox pieceBox,
                                        int x0,
                                        int x1,
                                        int z0,
                                        int z1,
                                        int[][] baseYs,
                                        int[][] gapDepths) {
        return StructureFoundationBuilder.planPiecePillars(pieceBox, x0, x1, z0, z1, baseYs, gapDepths);
    }

    static boolean isLavaBlock(BlockState state) {
        return StructureLiquidHandler.isLavaBlock(state);
    }

    static boolean shouldRejectCenterWater(boolean allowShallowWater, int centerSurfaceY, int centerFloorY) {
        return StructureLiquidHandler.shouldRejectCenterWater(allowShallowWater, centerSurfaceY, centerFloorY);
    }

    static boolean shouldRejectWaterSample(int surfaceY, int floorY, int deepWaterLimit) {
        return StructureLiquidHandler.shouldRejectWaterSample(surfaceY, floorY, deepWaterLimit);
    }

    static int selectPillarSize(int gapDepth, int pieceWidth) {
        return StructureFoundationBuilder.selectPillarSize(gapDepth, pieceWidth);
    }

    static int computePillarStride(int pillarSize) {
        return StructureFoundationBuilder.computePillarStride(pillarSize);
    }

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

    static boolean isConvexFootprintCorner(boolean hasBase,
                                           boolean noNegX,
                                           boolean noPosX,
                                           boolean noNegZ,
                                           boolean noPosZ) {
        return StructureFoundationBuilder.isConvexFootprintCorner(hasBase, noNegX, noPosX, noNegZ, noPosZ);
    }

    static boolean isWaterEdgeToFrame(BlockState sourceState,
                                        BlockState neighborState,
                                        BlockState aboveSourceState,
                                        BlockState belowSourceState,
                                        BlockState belowNeighborState,
                                        int y,
                                        int pieceMinY) {
        return StructureLiquidHandler.isWaterEdgeToFrame(
                sourceState, neighborState, aboveSourceState, belowSourceState, belowNeighborState, y, pieceMinY);
    }

    static int computeTier2EmbedDepth(int x, int z) {
        return StructureFoundationBuilder.computeTier2EmbedDepth(x, z);
    }

    static boolean isStructuralBase(BlockState state) {
        return StructureFoundationBuilder.isStructuralBase(state);
    }

    static boolean isFoundationReplaceable(BlockState state) {
        return StructureFoundationBuilder.isFoundationReplaceable(state);
    }

    static BlockState pickFoundationBlock(BlockState baseState, int x, int y, int z, int depth) {
        return StructureFoundationBuilder.pickFoundationBlock(baseState, x, y, z, depth);
    }

    @Override
    public StructureType<?> type() {
        return ShinobiStructures.ANCHORED_JIGSAW.get();
    }
}
