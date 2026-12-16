package com.hamzazengin.shinobi.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/**
 * Detects walkable structure perimeter entrances (doors, gates, stairs, paths, porches)
 * that are blocked by adjacent natural terrain and carves a widening, stepped funnel
 * corridor outward so entrances remain navigable.
 */
final class StructureEntranceClearer {

    static final int FUNNEL_LENGTH = 6;
    static final int CORRIDOR_HEADROOM = 4;
    static final int MAX_ENTRANCE_SCAN_HEIGHT = 14;

    private StructureEntranceClearer() {
    }

    static void clearBlockedEntrances(WorldGenLevel level,
                                      BlockPos.MutableBlockPos cursor,
                                      PiecesContainer pieces,
                                      StructurePiece currentPiece,
                                      BoundingBox chunkBox,
                                      BoundingBox pieceBox,
                                      int x0,
                                      int x1,
                                      int z0,
                                      int z1,
                                      int worldMinY,
                                      int worldMaxY,
                                      int[][] baseYs) {
        int minScanY = Math.max(worldMinY, pieceBox.minY());
        int maxScanY = Math.min(worldMaxY - 3, Math.min(pieceBox.maxY() - 2, pieceBox.minY() + MAX_ENTRANCE_SCAN_HEIGHT));
        if (minScanY > maxScanY) {
            return;
        }

        for (int ex = x0; ex <= x1; ex++) {
            int xi = ex - x0;
            for (int ez = z0; ez <= z1; ez++) {
                int zi = ez - z0;
                if (baseYs[xi][zi] < 0) {
                    continue;
                }

                if (ex == pieceBox.minX()) {
                    scanEdgeColumn(level, cursor, pieces, currentPiece, chunkBox, ex, ez, -1, 0,
                            minScanY, maxScanY, worldMinY, worldMaxY);
                }
                if (ex == pieceBox.maxX()) {
                    scanEdgeColumn(level, cursor, pieces, currentPiece, chunkBox, ex, ez, 1, 0,
                            minScanY, maxScanY, worldMinY, worldMaxY);
                }
                if (ez == pieceBox.minZ()) {
                    scanEdgeColumn(level, cursor, pieces, currentPiece, chunkBox, ex, ez, 0, -1,
                            minScanY, maxScanY, worldMinY, worldMaxY);
                }
                if (ez == pieceBox.maxZ()) {
                    scanEdgeColumn(level, cursor, pieces, currentPiece, chunkBox, ex, ez, 0, 1,
                            minScanY, maxScanY, worldMinY, worldMaxY);
                }
            }
        }
    }

    private static void scanEdgeColumn(WorldGenLevel level,
                                       BlockPos.MutableBlockPos cursor,
                                       PiecesContainer pieces,
                                       StructurePiece currentPiece,
                                       BoundingBox chunkBox,
                                       int ex,
                                       int ez,
                                       int dx,
                                       int dz,
                                       int minScanY,
                                       int maxScanY,
                                       int worldMinY,
                                       int worldMaxY) {
        int nx = ex + dx;
        int nz = ez + dz;
        if (nx < chunkBox.minX() || nx > chunkBox.maxX() || nz < chunkBox.minZ() || nz > chunkBox.maxZ()) {
            return;
        }
        int minFx = Math.min(nx, ex + dx * FUNNEL_LENGTH) - 2;
        int maxFx = Math.max(nx, ex + dx * FUNNEL_LENGTH) + 2;
        int minFz = Math.min(nz, ez + dz * FUNNEL_LENGTH) - 2;
        int maxFz = Math.max(nz, ez + dz * FUNNEL_LENGTH) + 2;
        java.util.List<BoundingBox> nearbyBoxes = AnchoredJigsawStructure.collectNearbyOtherBoxes(
                pieces, currentPiece, new BoundingBox(minFx, worldMinY, minFz, maxFx, Math.min(worldMaxY, maxScanY + CORRIDOR_HEADROOM + 4), maxFz));

        for (int y = minScanY; y <= maxScanY; y++) {
            BlockState floorState = level.getBlockState(cursor.set(ex, y, ez));
            BlockState above1 = level.getBlockState(cursor.set(ex, y + 1, ez));
            BlockState above2 = level.getBlockState(cursor.set(ex, y + 2, ez));
            if (!isWalkableEntranceColumn(floorState, above1, above2)) {
                continue;
            }

            if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, nx, y + 1, nz)) {
                continue;
            }

            BlockState out1 = level.getBlockState(cursor.set(nx, y + 1, nz));
            BlockState out2 = level.getBlockState(cursor.set(nx, y + 2, nz));
            if (!AnchoredJigsawStructure.isNaturalOverhangBlock(out1)
                    && !AnchoredJigsawStructure.isNaturalOverhangBlock(out2)) {
                continue;
            }

            carveFunnelCorridor(level, cursor, nearbyBoxes, chunkBox,
                    ex, ez, y, dx, dz, floorState, worldMinY, worldMaxY);
        }
    }

    private static void carveFunnelCorridor(WorldGenLevel level,
                                            BlockPos.MutableBlockPos cursor,
                                            java.util.List<BoundingBox> nearbyBoxes,
                                            BoundingBox chunkBox,
                                            int ex,
                                            int ez,
                                            int entranceY,
                                            int dx,
                                            int dz,
                                            BlockState floorState,
                                            int worldMinY,
                                            int worldMaxY) {
        int px = dz != 0 ? 1 : 0;
        int pz = dx != 0 ? 1 : 0;
        int prevFloorY = entranceY;

        for (int step = 1; step <= FUNNEL_LENGTH; step++) {
            int cx = ex + dx * step;
            int cz = ez + dz * step;
            if (cx < chunkBox.minX() || cx > chunkBox.maxX() || cz < chunkBox.minZ() || cz > chunkBox.maxZ()) {
                break;
            }

            int natY = findNaturalSurfaceY(level, cursor, cx, cz, entranceY, worldMinY, worldMaxY);
            int corridorFloorY = (step == 1 || (natY > prevFloorY && (natY - entranceY) <= 2))
                    ? prevFloorY
                    : prevFloorY + Integer.compare(natY, prevFloorY);
            prevFloorY = corridorFloorY;

            int lateral = step >= 5 ? 2 : (step >= 3 ? 1 : 0);
            for (int lat = -lateral; lat <= lateral; lat++) {
                int tx = cx + px * lat;
                int tz = cz + pz * lat;
                if (tx < chunkBox.minX() || tx > chunkBox.maxX() || tz < chunkBox.minZ() || tz > chunkBox.maxZ()) {
                    continue;
                }

                int maxCarveY = Math.min(worldMaxY - 1, corridorFloorY + CORRIDOR_HEADROOM);
                for (int carveY = corridorFloorY + 1; carveY <= maxCarveY; carveY++) {
                    if (!nearbyBoxes.isEmpty() && AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, tx, carveY, tz)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor.set(tx, carveY, tz));
                    if (AnchoredJigsawStructure.isNaturalOverhangBlock(state)) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                if (corridorFloorY >= worldMinY
                        && (nearbyBoxes.isEmpty() || !AnchoredJigsawStructure.isInsideAnyBox(nearbyBoxes, tx, corridorFloorY, tz))) {
                    BlockState existingFloor = level.getBlockState(cursor.set(tx, corridorFloorY, tz));
                    if (existingFloor.isAir()
                            || (existingFloor.canBeReplaced() && existingFloor.getFluidState().isEmpty())) {
                        BlockState footing = StructureFoundationBuilder.pickNaturalTerrainBlock(
                                level, cursor.set(tx, corridorFloorY, tz), floorState, tx, tz, true);
                        level.setBlock(cursor.set(tx, corridorFloorY, tz), footing, 2);
                    } else if (existingFloor.is(Blocks.DIRT)
                            && corridorFloorY + 1 < worldMaxY
                            && level.getBlockState(cursor.set(tx, corridorFloorY + 1, tz)).isAir()) {
                        BlockState grassTop = StructureFoundationBuilder.pickNaturalTerrainBlock(
                                level, cursor.set(tx, corridorFloorY, tz), floorState, tx, tz, true);
                        level.setBlock(cursor.set(tx, corridorFloorY, tz), grassTop, 2);
                    }
                }
            }
        }
    }

    private static int findNaturalSurfaceY(WorldGenLevel level,
                                           BlockPos.MutableBlockPos cursor,
                                           int x,
                                           int z,
                                           int refY,
                                           int worldMinY,
                                           int worldMaxY) {
        int scanTop = Math.min(worldMaxY - 2, refY + 10);
        int scanBottom = Math.max(worldMinY, refY - 6);
        for (int y = scanTop; y >= scanBottom; y--) {
            BlockState state = level.getBlockState(cursor.set(x, y, z));
            if (state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES)) {
                continue;
            }
            if (!state.canBeReplaced()) {
                return y;
            }
        }
        return refY;
    }

    static boolean isWalkableEntranceColumn(BlockState floor, BlockState above1, BlockState above2) {
        return isWalkableFloorBlock(floor) && isPassableHeadroom(above1) && isPassableHeadroom(above2);
    }

    static boolean isPassableHeadroom(BlockState state) {
        if (state == null || !state.getFluidState().isEmpty()) {
            return false;
        }
        return state.isAir() || state.canBeReplaced();
    }

    static boolean isWalkableFloorBlock(BlockState state) {
        if (state == null || state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        Block block = state.getBlock();
        if (state.is(BlockTags.LEAVES)
                || block instanceof LeavesBlock
                || state.is(BlockTags.FENCES)
                || block instanceof FenceBlock
                || state.is(BlockTags.WALLS)
                || block instanceof WallBlock
                || state.is(BlockTags.FENCE_GATES)
                || block instanceof FenceGateBlock
                || state.is(BlockTags.DOORS)
                || block instanceof DoorBlock
                || state.is(BlockTags.TRAPDOORS)
                || block instanceof TrapDoorBlock
                || state.is(Blocks.IRON_BARS)
                || state.is(Blocks.GLASS)
                || state.is(Blocks.TINTED_GLASS)) {
            return false;
        }

        Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
        String path = blockId.getPath();
        if (path.contains("glass") || path.contains("pane") || path.contains("bars")
                || path.endsWith("_leaves") || path.endsWith("_fence") || path.endsWith("_wall")) {
            return false;
        }

        if (state.is(BlockTags.STAIRS)
                || block instanceof StairBlock
                || state.is(BlockTags.SLABS)
                || block instanceof SlabBlock
                || state.is(BlockTags.WOOL_CARPETS)
                || block instanceof CarpetBlock
                || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.STONE_BRICKS)
                || state.is(BlockTags.TERRACOTTA)
                || path.endsWith("_stairs")
                || path.endsWith("_slab")
                || path.endsWith("_carpet")
                || path.endsWith("_planks")
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.STONE)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.MOSSY_COBBLESTONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.RED_SANDSTONE)) {
            return true;
        }

        return path.contains("stone")
                || path.contains("brick")
                || path.contains("wood")
                || path.contains("plank")
                || path.contains("path")
                || path.contains("polished")
                || path.contains("cobbled")
                || path.contains("deepslate")
                || path.contains("sandstone")
                || path.contains("blackstone")
                || path.contains("tatami")
                || (state.isSolidRender() && !state.canBeReplaced());
    }
}
