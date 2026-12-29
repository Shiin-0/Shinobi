package com.hamzazengin.shinobi.worldgen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Package-private 2x2 corner-first symmetric support pillar planning and grid math
 * for {@link StructureFoundationBuilder}.
 */
final class FoundationPillarPlacer {

    private FoundationPillarPlacer() {
    }

    static boolean[][] planPiecePillars(BoundingBox pieceBox,
                                        int x0,
                                        int x1,
                                        int z0,
                                        int z1,
                                        int[][] baseYs,
                                        int[][] gapDepths) {
        int pillarSize = StructureFoundationBuilder.PILLAR_SIZE;
        int minClearGap = StructureFoundationBuilder.MIN_COLUMN_CLEAR_GAP;
        int shallowMaxGap = StructureFoundationBuilder.SHALLOW_BLEND_MAX_GAP;
        int overhangRadius = StructureFoundationBuilder.OVERHANG_SUPPORT_RADIUS;

        int width = (x1 - x0) + 1;
        int depthSpan = (z1 - z0) + 1;
        boolean[][] pillarMask = new boolean[width][depthSpan];

        int[] xStarts = computeAxisPillarStarts(pieceBox.minX(), pieceBox.maxX(), pillarSize, minClearGap);
        int[] zStarts = computeAxisPillarStarts(pieceBox.minZ(), pieceBox.maxZ(), pillarSize, minClearGap);
        if (xStarts.length == 0 || zStarts.length == 0) {
            return pillarMask;
        }

        // Priority 1: Canonical pieceBox corner 2x2 pillars
        int[] cornerXIndices = xStarts.length == 1 ? new int[]{0} : new int[]{0, xStarts.length - 1};
        int[] cornerZIndices = zStarts.length == 1 ? new int[]{0} : new int[]{0, zStarts.length - 1};
        for (int xiIdx : cornerXIndices) {
            int px0 = xStarts[xiIdx];
            int px1 = Math.min(pieceBox.maxX(), px0 + pillarSize - 1);
            for (int ziIdx : cornerZIndices) {
                int pz0 = zStarts[ziIdx];
                int pz1 = Math.min(pieceBox.maxZ(), pz0 + pillarSize - 1);
                markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, px0, px1, pz0, pz1);
            }
        }

        // Priority 2: Convex footprint corners on L-shaped / curved overhanging pieces
        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] < 0 || gapDepths[xi][zi] <= shallowMaxGap) {
                    continue;
                }
                boolean noNegX = (x == pieceBox.minX()) || (xi > 0 && baseYs[xi - 1][zi] < 0);
                boolean noPosX = (x == pieceBox.maxX()) || (xi < width - 1 && baseYs[xi + 1][zi] < 0);
                boolean noNegZ = (z == pieceBox.minZ()) || (zi > 0 && baseYs[xi][zi - 1] < 0);
                boolean noPosZ = (z == pieceBox.maxZ()) || (zi < depthSpan - 1 && baseYs[xi][zi + 1] < 0);
                if (!isConvexFootprintCorner(true, noNegX, noPosX, noNegZ, noPosZ)) {
                    continue;
                }

                int cx0 = (noPosX && !noNegX) ? Math.max(pieceBox.minX(), x - (pillarSize - 1)) : x;
                int cx1 = (noNegX && noPosX) ? x : Math.min(pieceBox.maxX(), cx0 + (pillarSize - 1));
                int cz0 = (noPosZ && !noNegZ) ? Math.max(pieceBox.minZ(), z - (pillarSize - 1)) : z;
                int cz1 = (noNegZ && noPosZ) ? z : Math.min(pieceBox.maxZ(), cz0 + (pillarSize - 1));
                if (!hasNearbyOtherPillar(pillarMask, x0, z0, cx0, cx1, cz0, cz1, 4)) {
                    markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, cx0, cx1, cz0, cz1);
                }
            }
        }

        // Priority 3: Remaining symmetric edge & interior 2x2 grid pillars
        for (int xs : xStarts) {
            int gx0 = xs;
            int gx1 = Math.min(pieceBox.maxX(), xs + pillarSize - 1);
            for (int zs : zStarts) {
                int gz0 = zs;
                int gz1 = Math.min(pieceBox.maxZ(), zs + pillarSize - 1);
                if (!hasNearbyOtherPillar(pillarMask, x0, z0, gx0, gx1, gz0, gz1, minClearGap)) {
                    markPillarFootprint(pillarMask, baseYs, gapDepths, x0, x1, z0, z1, gx0, gx1, gz0, gz1);
                }
            }
        }

        // Priority 4: Guaranteed overhang support for any overhanging cell without a nearby pillar
        for (int x = x0; x <= x1; x++) {
            int xi = x - x0;
            for (int z = z0; z <= z1; z++) {
                int zi = z - z0;
                if (baseYs[xi][zi] < 0 || gapDepths[xi][zi] <= shallowMaxGap) {
                    continue;
                }
                if (hasMarkedPillarWithinRadius(pillarMask, xi, zi, overhangRadius)) {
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
        int pillarSize = StructureFoundationBuilder.PILLAR_SIZE;
        int shallowMaxGap = StructureFoundationBuilder.SHALLOW_BLEND_MAX_GAP;
        int[] sepThresholds = {4, 3, 1, 0};
        for (int minSep : sepThresholds) {
            int bestScore = -1;
            int bestPx0 = targetX;
            int bestPx1 = targetX;
            int bestPz0 = targetZ;
            int bestPz1 = targetZ;

            for (int dx = 0; dx >= -1; dx--) {
                int px0 = Math.max(x0, targetX + dx);
                int px1 = Math.min(x1, targetX + dx + pillarSize - 1);
                for (int dz = 0; dz >= -1; dz--) {
                    int pz0 = Math.max(z0, targetZ + dz);
                    int pz1 = Math.min(z1, targetZ + dz + pillarSize - 1);

                    if (minSep > 0 && hasNearbyOtherPillar(pillarMask, x0, z0, px0, px1, pz0, pz1, minSep)) {
                        continue;
                    }

                    int overhangCells = 0;
                    for (int x = px0; x <= px1; x++) {
                        int xi = x - x0;
                        for (int z = pz0; z <= pz1; z++) {
                            int zi = z - z0;
                            if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > shallowMaxGap) {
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
        int shallowMaxGap = StructureFoundationBuilder.SHALLOW_BLEND_MAX_GAP;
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
                if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > shallowMaxGap) {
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
                if (baseYs[xi][zi] >= 0 && gapDepths[xi][zi] > shallowMaxGap) {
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

    static int selectPillarSize(int gapDepth, int pieceWidth) {
        return StructureFoundationBuilder.PILLAR_SIZE;
    }

    static int computePillarStride(int pillarSize) {
        int clampedSize = Math.max(StructureFoundationBuilder.PILLAR_SIZE, pillarSize);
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
        return ((x + z) & 1) == 0
                ? StructureFoundationBuilder.TIER2_MIN_EMBED_DEPTH
                : StructureFoundationBuilder.TIER2_MAX_EMBED_DEPTH;
    }
}
