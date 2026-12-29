package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Package-private placement helpers for {@link AnchoredJigsawStructure}:
 * bounding-box queries, overhead terrain/flora clearing, natural overhang classification,
 * and sky-bridge element caching.
 */
final class AnchoredJigsawPlacementHelper {

    static final int OVERHEAD_CLEAR_HEIGHT = 36;
    static final int OVERHEAD_BLEND_RADIUS = 6;

    private static final ConcurrentHashMap<StructurePoolElement, Boolean> SKY_BRIDGE_CACHE = new ConcurrentHashMap<>();

    private AnchoredJigsawPlacementHelper() {
    }

    static boolean intersectsExpandedHorizontal(BoundingBox pieceBox, BoundingBox chunkBox, int horizontalPadding) {
        return pieceBox.maxX() + horizontalPadding >= chunkBox.minX()
                && pieceBox.minX() - horizontalPadding <= chunkBox.maxX()
                && pieceBox.maxZ() + horizontalPadding >= chunkBox.minZ()
                && pieceBox.minZ() - horizontalPadding <= chunkBox.maxZ()
                && pieceBox.maxY() >= chunkBox.minY()
                && pieceBox.minY() <= chunkBox.maxY();
    }

    static void clearInteriorNaturalFlora(WorldGenLevel level,
                                          BlockPos.MutableBlockPos cursor,
                                          int x0, int x1, int z0, int z1,
                                          int scanLow, int scanHigh,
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
                int highestSolidY = -1;
                for (int y = scanHigh; y >= startY + 2; y--) {
                    if (StructureFoundationBuilder.isStructuralBase(level.getBlockState(cursor.set(x, y, z)))) {
                        highestSolidY = y;
                        break;
                    }
                }
                if (highestSolidY < 0) {
                    continue;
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
                                            int x0, int x1, int z0, int z1,
                                            int scanHigh, int worldMaxY,
                                            int[][] baseYs) {
        if (pieceBox.maxY() >= worldMaxY - 1 || scanHigh < pieceBox.maxY()) {
            return;
        }
        int maxClearY = Math.min(worldMaxY - 1, pieceBox.maxY() + OVERHEAD_CLEAR_HEIGHT);

        if (baseYs != null && x0 <= x1 && z0 <= z1) {
            List<BoundingBox> overheadBoxes = new ArrayList<>();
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
        List<BoundingBox> blendNearbyBoxes = collectNearbyOtherBoxes(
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

    static List<BoundingBox> collectNearbyOtherBoxes(PiecesContainer pieces,
                                                     StructurePiece currentPiece,
                                                     BoundingBox queryBox) {
        return pieces == null ? List.of() : collectNearbyOtherBoxes(pieces.pieces(), currentPiece, queryBox);
    }

    static List<BoundingBox> collectNearbyOtherBoxes(List<StructurePiece> pieces,
                                                     StructurePiece currentPiece,
                                                     BoundingBox queryBox) {
        if (pieces == null || pieces.isEmpty() || queryBox == null) {
            return List.of();
        }
        List<BoundingBox> result = new ArrayList<>();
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

    static boolean isInsideAnyBox(List<BoundingBox> boxes, int x, int y, int z) {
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

    static boolean isInsideOtherPiece(PiecesContainer pieces, StructurePiece currentPiece, int x, int y, int z) {
        return isInsideOtherPiece(pieces.pieces(), currentPiece, x, y, z);
    }

    static boolean isInsideOtherPiece(List<StructurePiece> pieces, StructurePiece currentPiece, int x, int y, int z) {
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

    static boolean isNaturalOverhangBlock(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (ShinobiMod.MOD_ID.equals(blockId.getNamespace())) {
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
                && (blockPath.endsWith("_log") || blockPath.endsWith("_wood") || blockPath.endsWith("_leaves"))) {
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

    static void clearSkyBridgeCache() {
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
}
