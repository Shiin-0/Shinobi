package com.hamzazengin.shinobi.entity.mob;

/**
 * Pure, deterministic combat and arena rules for {@link AkatsukiLeaderBossEntity}.
 * Shared between runtime logic and JUnit 5 unit tests.
 */
public final class AkatsukiLeaderBossRules {

    public static final double BASE_MAX_HEALTH = 1000.0D;
    public static final double HEALTH_PER_EXTRA_PLAYER_RATIO = 0.25D;
    public static final int MAX_SCALING_PLAYERS = 4;

    public static final double ARMOR = 12.0D;
    public static final double ARMOR_TOUGHNESS = 6.0D;
    public static final double KNOCKBACK_RESISTANCE = 0.85D;

    public static final float SINGLE_HIT_SOFT_CAP = 135.0F;
    public static final float PHASE2_HP_RATIO = 0.66F;
    public static final float PHASE3_HP_RATIO = 0.33F;
    public static final int PHASE_SHIELD_TICKS = 40;

    public static final int SHINRA_WINDUP_TICKS = 14;
    public static final double SHINRA_RADIUS = 8.5D;
    public static final float SHINRA_DAMAGE = 14.0F;

    public static final int BANSHO_WINDUP_TICKS = 16;
    public static final double BANSHO_RADIUS = 16.0D;
    public static final float BANSHO_FOLLOWUP_DAMAGE = 12.0F;

    public static final int CHIBAKU_CHANNEL_TICKS = 100;
    public static final int CHIBAKU_PULSE_INTERVAL_TICKS = 20;
    public static final double CHIBAKU_PULL_RADIUS = 16.0D;
    public static final float CHIBAKU_PULSE_DAMAGE = 4.0F;
    public static final float CHIBAKU_COLLAPSE_DAMAGE = 26.0F;
    public static final float CHIBAKU_INTERRUPT_DAMAGE = 90.0F;
    public static final int CHIBAKU_STAGGER_TICKS = 40;
    public static final int CHIBAKU_COOLDOWN_TICKS = 360;

    public static final int MAX_ACTIVE_PATH_ECHOES = 2;
    public static final double PATH_ECHO_MAX_HEALTH = 90.0D;

    public static final double LEASH_RADIUS = 52.0D;
    public static final double DESPAWN_PLAYER_RADIUS = 96.0D;
    public static final int EMPTY_ARENA_RESET_TICKS = 400;
    public static final double BOSS_BAR_RANGE = 80.0D;

    private AkatsukiLeaderBossRules() {
    }

    public record PhaseDamageResult(float resultingHp, int nextPhase, boolean triggeredTransition) {
    }

    /**
     * Scales max health from 1000.0 (1 player) up to 1750.0 (4+ players, +25% per extra player).
     */
    public static double calculateScaledMaxHealth(int nearbyPlayerCount) {
        int extra = Math.max(0, Math.min(MAX_SCALING_PLAYERS, nearbyPlayerCount) - 1);
        return BASE_MAX_HEALTH * (1.0D + HEALTH_PER_EXTRA_PLAYER_RATIO * extra);
    }

    /**
     * Clamps any single hit to {@link #SINGLE_HIT_SOFT_CAP} (135.0 HP).
     */
    public static float clampSingleHitDamage(float rawDamage) {
        if (rawDamage <= 0.0F || Float.isNaN(rawDamage)) {
            return 0.0F;
        }
        return Math.min(rawDamage, SINGLE_HIT_SOFT_CAP);
    }

    /**
     * Applies single-hit soft cap and enforces hard phase locks at 66% (1->2) and 33% (2->3).
     * Never allows a single hit to skip a phase or kill directly from Phase 1/2.
     */
    public static PhaseDamageResult evaluateDamageAndPhase(float currentHp, float maxHp,
                                                           int currentPhase, float rawIncomingDamage) {
        float clamped = clampSingleHitDamage(rawIncomingDamage);
        float candidateHp = Math.max(0.0F, currentHp - clamped);

        if (currentPhase <= 1) {
            float threshold = maxHp * PHASE2_HP_RATIO;
            if (candidateHp <= threshold) {
                return new PhaseDamageResult(threshold, 2, true);
            }
            return new PhaseDamageResult(candidateHp, 1, false);
        }
        if (currentPhase == 2) {
            float threshold = maxHp * PHASE3_HP_RATIO;
            if (candidateHp <= threshold) {
                return new PhaseDamageResult(threshold, 3, true);
            }
            return new PhaseDamageResult(candidateHp, 2, false);
        }
        return new PhaseDamageResult(candidateHp, 3, false);
    }

    public static boolean isChibakuInterrupted(float accumulatedDamage) {
        return accumulatedDamage >= CHIBAKU_INTERRUPT_DAMAGE;
    }

    public static boolean isEmptyArenaExpired(int emptyTicks) {
        return emptyTicks >= EMPTY_ARENA_RESET_TICKS;
    }

    public static final float MIN_REWARD_DAMAGE_CONTRIBUTION = 50.0F;
    public static final double REWARD_RADIUS = 64.0D;
    public static final int HEROIC_REPUTATION_REWARD = 100;
    public static final int BONUS_VICTORY_XP = 350;

    public static boolean meetsRewardContribution(float damageDealt, boolean isKiller) {
        return isKiller || damageDealt >= MIN_REWARD_DAMAGE_CONTRIBUTION;
    }

    /**
     * Deterministic TTK estimate (seconds) given effective DPS after armor mitigation,
     * factoring in the two mandatory 40-tick (2.0s) phase shields and single-hit cap.
     */
    public static double simulateTtkSeconds(int playerCount, double perPlayerDps, double averageHitDamage) {
        double hp = calculateScaledMaxHealth(playerCount);
        double effectiveHit = Math.max(1.0D, clampSingleHitDamage((float) averageHitDamage));
        double totalDps = Math.max(1.0D, perPlayerDps * Math.max(1, playerCount));
        double hitCapRatio = averageHitDamage > 0.0D ? Math.min(1.0D, effectiveHit / averageHitDamage) : 1.0D;
        double effectiveTotalDps = Math.max(1.0D, totalDps * hitCapRatio);
        double shieldTimeSeconds = (PHASE_SHIELD_TICKS * 2.0D) / 20.0D;
        return (hp / effectiveTotalDps) + shieldTimeSeconds;
    }

    public static boolean canSpawnMoreEchoes(int aliveEchoCount) {
        return aliveEchoCount < MAX_ACTIVE_PATH_ECHOES;
    }

    public static final int STUCK_CHECK_TICKS = 18;
    public static final double STUCK_MIN_DIST_SQ = 0.35D * 0.35D;
    public static final int STUCK_RECOVERY_COOLDOWN_TICKS = 40;

    /**
     * Pure deterministic check for anti-spin/stuck recovery while chasing a target.
     */
    public static boolean shouldTriggerStuckRecovery(int ticksWithoutProgress, double horizontalDistSqMoved,
                                                     int cooldownRemaining, boolean hasLiveTarget) {
        if (!hasLiveTarget || cooldownRemaining > 0) {
            return false;
        }
        return ticksWithoutProgress >= STUCK_CHECK_TICKS && horizontalDistSqMoved < STUCK_MIN_DIST_SQ;
    }
}
