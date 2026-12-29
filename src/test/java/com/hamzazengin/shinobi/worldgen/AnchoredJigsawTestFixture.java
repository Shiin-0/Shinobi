package com.hamzazengin.shinobi.worldgen;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Assertions;

import java.lang.reflect.Proxy;
import java.util.Map;

/**
 * Shared bootstrap, fake WorldGenLevel proxy, and pillar assertion helpers for worldgen tests.
 */
final class AnchoredJigsawTestFixture {

    private AnchoredJigsawTestFixture() {
    }

    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    static void assertEveryOverhangHasNearbyPillar(boolean[][] mask,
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

    static void assertMaxPillarRunAtMostTwo(boolean[][] mask) {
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


    static WorldGenLevel createBlockMapLevel(Map<BlockPos, BlockState> blocks) {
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
