package com.hamzazengin.shinobi.abilities.jutsus;

import net.minecraft.util.Mth;

/**
 * Pure deterministic rules for the unified 3-stage Chibaku Tensei system
 * shared between the player Kage jutsu ({@code chibaku_tensei}) and
 * {@code AkatsukiLeaderBossEntity} Phase 3.
 *
 * <ul>
 *   <li>Stage 1 (0..20t): Black core launches forward (8-10 blocks for player) and rises (+10-12 blocks).</li>
 *   <li>Stage 2 (20..90t): Smooth sphere grows from 0.6m to 3.2m while pulling enemies and biome spiral debris.</li>
 *   <li>Stage 3 (90..110t): Gravity snaps downward for a meteor slam and shockwave shatter (Option A).</li>
 * </ul>
 */
public final class ChibakuTenseiRules {

    public static final int STAGE1_END_TICK = 20;
    public static final int STAGE2_END_TICK = 90;
    public static final int TOTAL_LIFE_TICKS = 110;
    public static final int PULSE_INTERVAL_TICKS = 20;

    public static final float CORE_START_RADIUS = 0.6F;
    public static final float CORE_MAX_RADIUS = 3.2F;
    public static final float METEOR_MIN_RADIUS = 2.8F;
    public static final float METEOR_MAX_RADIUS = 4.6F;

    public static final double PLAYER_LAUNCH_DISTANCE = 9.0D;
    public static final double CORE_RISE_HEIGHT = 11.0D;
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
    public static final double MIN_CRATER_RADIUS = 4.5D;
    public static final double MAX_CRATER_RADIUS = 7.5D;
    public static final float MAX_BREAKABLE_HARDNESS = 5.0F;

    private ChibakuTenseiRules() {
    }

    public static double computePullRadius(int mastery) {
        double p = Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return PLAYER_BASE_PULL_RADIUS + (PLAYER_MAX_PULL_RADIUS - PLAYER_BASE_PULL_RADIUS) * p;
    }

    public static float computeMeteorRadius(int mastery) {
        float p = (float) Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
        return Mth.lerp(p, METEOR_MIN_RADIUS, METEOR_MAX_RADIUS);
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
     * Vertical Y offset relative to the elevated apex:
     * - Stage 1 (0..20t): rises from -CORE_RISE_HEIGHT to 0
     * - Stage 2 (20..90t): hovers at apex (0)
     * - Stage 3 (90..103t, progress 0.82..0.94): accelerates downward intact into the ground (-CORE_RISE_HEIGHT)
     * - Impact shatter (progress 0.94..1.00): remains at ground (-CORE_RISE_HEIGHT)
     */
    public static float computeVerticalOffset(float progress) {
        float clamped = Mth.clamp(progress, 0.0F, 1.0F);
        float t = clamped * TOTAL_LIFE_TICKS;
        if (t < STAGE1_END_TICK) {
            float u = t / (float) STAGE1_END_TICK;
            float eased = 1.0F - (1.0F - u) * (1.0F - u);
            return (float) (-CORE_RISE_HEIGHT * (1.0F - eased));
        }
        if (t <= STAGE2_END_TICK) {
            return 0.0F;
        }
        float impactEnd = TOTAL_LIFE_TICKS * 0.94F;
        float fallT = Mth.clamp((t - STAGE2_END_TICK) / (impactEnd - STAGE2_END_TICK), 0.0F, 1.0F);
        float accel = fallT * fallT;
        return (float) (-CORE_RISE_HEIGHT * accel);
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
