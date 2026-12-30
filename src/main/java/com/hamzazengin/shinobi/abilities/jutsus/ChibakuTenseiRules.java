package com.hamzazengin.shinobi.abilities.jutsus;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure deterministic rules for the unified 3-stage Chibaku Tensei system
 * shared between the player Kage jutsu ({@code chibaku_tensei}) and
 * {@code AkatsukiLeaderBossEntity} Phase 3.
 *
 * <ul>
 *   <li>Stage 1 (0..20t): Black singularity core launches forward and rises (+12..16 blocks).</li>
 *   <li>Stage 2 (20..90t): Hybrid solid + real-block meteor grows to 3.0m..7.5m radius (6m..15m diameter).</li>
 *   <li>Stage 3 Drop (90..110t): Meteor descends intact to touch the ground exactly at t=110 (impact tick).</li>
 *   <li>Impact Burst (110..140t): Shockwave ring + scattered real blocks fade out smoothly over 1.5s.</li>
 * </ul>
 */
public final class ChibakuTenseiRules {

    public static final int STAGE1_END_TICK = 20;
    public static final int STAGE2_END_TICK = 90;
    public static final int TOTAL_LIFE_TICKS = 110;
    public static final int IMPACT_FADE_TICKS = 28;
    public static final int VISUAL_TOTAL_TICKS = TOTAL_LIFE_TICKS + IMPACT_FADE_TICKS;
    public static final int PULSE_INTERVAL_TICKS = 20;
    public static final int CRATER_SHELL_TICKS = 5;

    public static final float CORE_START_RADIUS = 0.6F;
    public static final float CORE_MAX_RADIUS = 3.2F;
    public static final float METEOR_MIN_RADIUS = 3.0F;
    public static final float METEOR_MAX_RADIUS = 7.5F;

    public static final double PLAYER_LAUNCH_DISTANCE = 9.0D;
    public static final double CORE_RISE_HEIGHT = 12.0D;
    public static final double MIN_RISE_HEIGHT = 12.0D;
    public static final double MAX_RISE_HEIGHT = 16.0D;
    public static final double PLAYER_BASE_PULL_RADIUS = 14.0D;
    public static final double PLAYER_MAX_PULL_RADIUS = 22.0D;
    public static final double PLAYER_BASE_SLAM_RADIUS = 10.0D;
    public static final double PLAYER_MAX_SLAM_RADIUS = 16.0D;

    public static final float PLAYER_PULSE_DAMAGE = 8.0F;
    public static final float PLAYER_SLAM_DAMAGE = 54.0F;
    public static final float PLAYER_TOTAL_BASE_DAMAGE = 78.0F; // 3 * 8.0 + 54.0

    public static final int MAX_BROKEN_BLOCKS_BUDGET = 180;
    public static final int MIN_BROKEN_BLOCKS_BUDGET = 140;
    public static final int TOP_BROKEN_BLOCKS_BUDGET = 260;
    public static final double MIN_CRATER_RADIUS = 6.0D;
    public static final double MAX_CRATER_RADIUS = 14.0D;
    public static final int MIN_CRATER_DEPTH = 4;
    public static final int MAX_CRATER_DEPTH = 9;
    public static final float MAX_BREAKABLE_HARDNESS = 5.0F;

    public static final double DEBRIS_CULL_DIST = 2.0D;
    public static final double DEBRIS_FADE_START_DIST = 3.0D;

    private ChibakuTenseiRules() {
    }

    /**
     * Pure selector determining whether a block above a carved crater column should be cleared
     * silently (flag 18, zero drops) to prevent floating grass, flowers, ferns, or thin snow layers.
     */
    public static boolean shouldClearFloatingFoliage(boolean isSolid, boolean isReplaceableOrFoliage,
                                                     boolean hasBlockEntity, boolean isProtected) {
        return !isSolid && isReplaceableOrFoliage && !hasBlockEntity && !isProtected;
    }

    /**
     * Non-purple natural daylight rock/basalt/biome RGB tint for the solid hybrid meteor inner sphere.
     */
    public static float[] computeMeteorCoreColor(BiomePalette palette) {
        return switch (palette == null ? BiomePalette.STONE : palette) {
            case GRASS -> new float[]{0.54F, 0.48F, 0.39F};  // mid-light stone-earth
            case SAND -> new float[]{0.76F, 0.65F, 0.48F};   // light sandstone
            case SNOW -> new float[]{0.68F, 0.74F, 0.80F};   // light frosted stone
            case NETHER -> new float[]{0.46F, 0.34F, 0.32F}; // mid-dark volcanic basalt
            default -> new float[]{0.52F, 0.50F, 0.48F};     // natural daylight stone
        };
    }

    public static double computePullRadius(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return PLAYER_BASE_PULL_RADIUS + (PLAYER_MAX_PULL_RADIUS - PLAYER_BASE_PULL_RADIUS) * p;
    }

    public static float computeMeteorRadius(int mastery) {
        float p = (float) Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return Mth.lerp(p, METEOR_MIN_RADIUS, METEOR_MAX_RADIUS);
    }

    public static double computeRiseHeight(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return MIN_RISE_HEIGHT + (MAX_RISE_HEIGHT - MIN_RISE_HEIGHT) * p;
    }

    public static double computeSlamRadius(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return PLAYER_BASE_SLAM_RADIUS + (PLAYER_MAX_SLAM_RADIUS - PLAYER_BASE_SLAM_RADIUS) * p;
    }

    public static int computeBlockBreakBudget(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return (int) Math.round(MIN_BROKEN_BLOCKS_BUDGET + (TOP_BROKEN_BLOCKS_BUDGET - MIN_BROKEN_BLOCKS_BUDGET) * p);
    }

    public static double computeCraterRadius(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return MIN_CRATER_RADIUS + (MAX_CRATER_RADIUS - MIN_CRATER_RADIUS) * p;
    }

    public static int computeCraterDepth(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return (int) Math.round(MIN_CRATER_DEPTH + (MAX_CRATER_DEPTH - MIN_CRATER_DEPTH) * p);
    }

    /**
     * Near-camera debris fade/cull to prevent flying blocks from clipping into the player's camera:
     * 0.0 at &lt; 1.1m, smooth linear ramp 1.1m..1.8m, 1.0 at &gt;= 1.8m.
     */
    public static float computeDebrisCameraAlpha(double distanceToCamera) {
        if (distanceToCamera <= DEBRIS_CULL_DIST) {
            return 0.0F;
        }
        if (distanceToCamera >= DEBRIS_FADE_START_DIST) {
            return 1.0F;
        }
        return (float) ((distanceToCamera - DEBRIS_CULL_DIST) / (DEBRIS_FADE_START_DIST - DEBRIS_CULL_DIST));
    }

    /**
     * Builds a 360-degree 4-quadrant symmetric list of crater column offsets {@code (dx, dz)},
     * sorted radially from center outward and partitioned evenly into {@code shells} concentric ticks.
     * Prevents half-circle linear-loop cutoffs and checkerboard holes.
     */
    public static List<List<int[]>> computeCraterColumnsByShell(double radius, int shells) {
        int safeShells = Math.max(1, shells);
        int maxR = (int) Math.ceil(radius);
        double rSq = radius * radius;
        List<int[]> allCols = new ArrayList<>();
        for (int dx = -maxR; dx <= maxR; dx++) {
            for (int dz = -maxR; dz <= maxR; dz++) {
                double dSq = dx * dx + dz * dz;
                if (dSq <= rSq) {
                    allCols.add(new int[]{dx, dz, (int) Math.round(dSq * 100.0D)});
                }
            }
        }
        allCols.sort(Comparator.comparingInt(a -> a[2]));

        List<List<int[]>> result = new ArrayList<>(safeShells);
        for (int i = 0; i < safeShells; i++) {
            result.add(new ArrayList<>());
        }
        double rSafe = Math.max(0.001D, radius);
        for (int[] col : allCols) {
            double dist = Math.sqrt(col[0] * col[0] + col[1] * col[1]);
            int shellIdx = Math.min(safeShells - 1, (int) Math.floor((dist / rSafe) * safeShells));
            result.get(shellIdx).add(new int[]{col[0], col[1]});
        }
        return result;
    }

    public enum Stage {
        LAUNCH_AND_RISE,
        GROW_AND_PULL,
        METEOR_SLAM
    }

    /**
     * Visual debris palette sampled from the surface blocks under Chibaku Tensei (zero block breaking required).
     */
    public enum BiomePalette {
        GRASS(0.36F, 0.56F, 0.28F),
        STONE(0.42F, 0.41F, 0.45F),
        SAND(0.84F, 0.76F, 0.52F),
        SNOW(0.88F, 0.92F, 0.98F),
        NETHER(0.42F, 0.22F, 0.24F);

        public final float r;
        public final float g;
        public final float b;

        BiomePalette(float r, float g, float b) {
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    public static Stage resolveStage(int elapsedTicks) {
        if (elapsedTicks < STAGE1_END_TICK) {
            return Stage.LAUNCH_AND_RISE;
        }
        if (elapsedTicks < STAGE2_END_TICK) {
            return Stage.GROW_AND_PULL;
        }
        return Stage.METEOR_SLAM;
    }

    /**
     * Smooth sphere radius growth from 0.6m to 3.2m across Stage 2 (progress 0..1 over TOTAL_LIFE_TICKS).
     */
    public static float computeSphereRadius(float progress) {
        float clamped = Mth.clamp(progress, 0.0F, 1.0F);
        float t = clamped * TOTAL_LIFE_TICKS;
        if (t <= STAGE1_END_TICK) {
            return CORE_START_RADIUS;
        }
        if (t <= STAGE2_END_TICK) {
            float growT = (t - STAGE1_END_TICK) / (float) (STAGE2_END_TICK - STAGE1_END_TICK);
            float eased = 1.0F - (1.0F - growT) * (1.0F - growT);
            return Mth.lerp(eased, CORE_START_RADIUS, CORE_MAX_RADIUS);
        }
        return CORE_MAX_RADIUS;
    }

    /**
     * Growth factor (0..1) relative to max radius for legacy callers and tests.
     */
    public static float computeGrowthFactor(float progress) {
        return Mth.clamp(computeSphereRadius(progress) / CORE_MAX_RADIUS, 0.0F, 1.0F);
    }

    /**
     * Exact tick-synced vertical offset relative to the apex:
     * - 0..20t: rises from -riseHeight to 0
     * - 20..90t: hovers at apex (0)
     * - 90..110t: accelerates downward intact, touching ground (-riseHeight) at EXACTLY t=110
     * - 110..140t: rests at ground (-riseHeight) while burst/shockwave fades
     */
    public static float computeSyncedVerticalOffset(float elapsedTick, double riseHeight) {
        if (elapsedTick < STAGE1_END_TICK) {
            float u = Mth.clamp(elapsedTick / (float) STAGE1_END_TICK, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - u) * (1.0F - u);
            return (float) (-riseHeight * (1.0F - eased));
        }
        if (elapsedTick <= STAGE2_END_TICK) {
            return 0.0F;
        }
        if (elapsedTick <= TOTAL_LIFE_TICKS) {
            float fallT = Mth.clamp((elapsedTick - STAGE2_END_TICK) / (float) (TOTAL_LIFE_TICKS - STAGE2_END_TICK), 0.0F, 1.0F);
            return (float) (-riseHeight * (fallT * fallT));
        }
        return (float) -riseHeight;
    }

    /**
     * Legacy normalized vertical offset helper (progress 0..1 over TOTAL_LIFE_TICKS).
     */
    public static float computeVerticalOffset(float progress) {
        float clamped = Mth.clamp(progress, 0.0F, 1.0F);
        return computeSyncedVerticalOffset(clamped * TOTAL_LIFE_TICKS, CORE_RISE_HEIGHT);
    }

    /**
     * Opacity fade curve (stays solid until ground impact at 0.94, fades during 0.94..1.00).
     */
    public static float computeFadeAlpha(float progress) {
        float clamped = Mth.clamp(progress, 0.0F, 1.0F);
        if (clamped <= 0.94F) {
            return 1.0F;
        }
        return Mth.clamp((1.0F - clamped) / 0.06F, 0.0F, 1.0F);
    }

    /**
     * Pure safety predicate for optional player Chibaku Tensei block pulling when {@code chibakuBreakBlocks == true}.
     * Boss mode ALWAYS returns false regardless of config.
     */
    public static boolean canBreakBlock(boolean configEnabled, boolean isBossMode, boolean isProtected,
                                        boolean hasBlockEntity, boolean isLiquid, float destroySpeed,
                                        int brokenSoFar) {
        return canBreakBlock(configEnabled, isBossMode, isProtected, hasBlockEntity, isLiquid,
                destroySpeed, brokenSoFar, MAX_BROKEN_BLOCKS_BUDGET);
    }

    public static boolean canBreakBlock(boolean configEnabled, boolean isBossMode, boolean isProtected,
                                        boolean hasBlockEntity, boolean isLiquid, float destroySpeed,
                                        int brokenSoFar, int maxBudget) {
        if (!configEnabled || isBossMode || isProtected || hasBlockEntity || isLiquid) {
            return false;
        }
        if (brokenSoFar >= maxBudget) {
            return false;
        }
        return destroySpeed >= 0.0F && destroySpeed <= MAX_BREAKABLE_HARDNESS;
    }

    public static BiomePalette samplePaletteFromBlockName(String blockName) {
        if (blockName == null) {
            return BiomePalette.STONE;
        }
        String lower = blockName.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("sand") || lower.contains("terracotta")) {
            return BiomePalette.SAND;
        }
        if (lower.contains("snow") || lower.contains("ice") || lower.contains("powder_snow")) {
            return BiomePalette.SNOW;
        }
        if (lower.contains("netherrack") || lower.contains("basalt") || lower.contains("blackstone") || lower.contains("magma")) {
            return BiomePalette.NETHER;
        }
        if (lower.contains("grass") || lower.contains("dirt") || lower.contains("moss") || lower.contains("podzol") || lower.contains("mycelium")) {
            return BiomePalette.GRASS;
        }
        return BiomePalette.STONE;
    }

    public static BiomePalette resolvePaletteFromRgb(float r, float g, float b) {
        BiomePalette best = BiomePalette.STONE;
        float bestDistSq = Float.MAX_VALUE;
        for (BiomePalette pal : BiomePalette.values()) {
            float dr = r - pal.r;
            float dg = g - pal.g;
            float db = b - pal.b;
            float d = dr * dr + dg * dg + db * db;
            if (d < bestDistSq) {
                bestDistSq = d;
                best = pal;
            }
        }
        return best;
    }
}
