package com.hamzazengin.shinobi.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Package-private terrain sampling, noise, surface classification, and block-matching helpers
 * for {@link StructureFoundationBuilder}.
 */
final class FoundationTerrainSampler {

    private static final Map<Block, Boolean> ROCKY_SHELL_CACHE = new ConcurrentHashMap<>();

    record EdgeColumnInfo(int baseY, BlockState baseState) {
    }

    private FoundationTerrainSampler() {
    }

    static void clearCache() {
        ROCKY_SHELL_CACHE.clear();
    }

    static boolean isChunkLoadedSafely(WorldGenLevel level, int x, int z) {
        try {
            return level.hasChunk(x >> 4, z >> 4);
        } catch (UnsupportedOperationException e) {
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    static EdgeColumnInfo sampleEdgeColumn(WorldGenLevel level,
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

    static int computeSlopeNoise(int x, int z) {
        int gx = Math.floorDiv(x, 2);
        int gz = Math.floorDiv(z, 2);
        int h = (gx * 92821) ^ (gz * 68917);
        h ^= (h >>> 15);
        return Math.floorMod(h, 3) - 1;
    }

    static int computeRockyTalusRadius(int rockyHeight) {
        return Math.max(5, Math.min(StructureFoundationBuilder.PERIMETER_MAX_RADIUS, 4 + rockyHeight / 3));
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

    static boolean isRockyShellBlock(BlockState state) {
        if (state == null || state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        return ROCKY_SHELL_CACHE.computeIfAbsent(state.getBlock(), block -> {
            BlockState def = block.defaultBlockState();
            if (def.is(BlockTags.BASE_STONE_OVERWORLD) || def.is(BlockTags.STONE_BRICKS)) {
                return true;
            }
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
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
            return Blocks.SANDSTONE.defaultBlockState();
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
