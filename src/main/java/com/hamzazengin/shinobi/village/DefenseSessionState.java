package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.village.VillageDefenseManager.StartRejectReason;
import com.hamzazengin.shinobi.village.VillageDefenseManager.WavePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Package-private session state and pure eligibility/scaling rules for {@link VillageDefenseManager}.
 */
final class DefenseSessionState {

    private DefenseSessionState() {
    }

    static final class Contribution {
        int kills;
        float damage;
    }

    static final class DefenseSession {
        final ShinobiVillage village;
        final ResourceKey<Level> dimension;
        final BlockPos anchorPos;
        final ServerBossEvent bossBar;
        final Set<UUID> participants = new HashSet<>();
        final Map<UUID, Contribution> contributions = new HashMap<>();
        final Set<UUID> activeRaiders = new HashSet<>();
        final NinjaRank highestRank;
        final boolean eliteWave;

        int currentWave = 0;
        int waveInitialCount = 0;
        long waveStartTick = 0L;
        long interWaveEndsTick = 0L;
        long outOfRangeStartTick = -1L;
        boolean waitingNextWave = false;
        long lastGlowTick = -1L;
        @Nullable
        UUID wave3LeaderUuid = null;
        boolean bingoIntelAwarded = false;

        DefenseSession(ShinobiVillage village, ResourceKey<Level> dimension, BlockPos anchorPos,
                       NinjaRank highestRank, ServerBossEvent bossBar) {
            this.village = village;
            this.dimension = dimension;
            this.anchorPos = anchorPos.immutable();
            this.highestRank = highestRank;
            this.eliteWave = highestRank.getLevel() >= NinjaRank.JONIN.getLevel();
            this.bossBar = bossBar;
        }
    }

    static WavePlan computeWavePlan(int wave, int participantCount, @Nullable NinjaRank highestRank) {
        int clampedWave = Math.max(1, Math.min(VillageDefenseManager.TOTAL_WAVES, wave));
        int extra = Math.max(0, Math.min(4, participantCount) - 1);
        NinjaRank resolvedRank = highestRank != null ? highestRank : NinjaRank.GENIN;
        boolean elite = resolvedRank.getLevel() >= NinjaRank.JONIN.getLevel();
        return switch (clampedWave) {
            case 1 -> new WavePlan(1, Math.min(6, 3 + extra), false, false);
            case 2 -> new WavePlan(2, Math.min(7, 4 + extra), false, false);
            default -> new WavePlan(3, Math.min(3, 2 + (extra > 0 ? 1 : 0)), true, elite);
        };
    }

    static boolean meetsContributionThreshold(int kills, float damageDealt) {
        return kills >= VillageDefenseManager.MIN_KILLS_CONTRIBUTION
                || damageDealt >= VillageDefenseManager.MIN_DAMAGE_CONTRIBUTION;
    }

    static int computeVictoryReputation(boolean eliteWave) {
        return eliteWave ? VillageDefenseManager.ELITE_VICTORY_REP : VillageDefenseManager.NORMAL_VICTORY_REP;
    }

    static StartRejectReason checkStartEligibility(@Nullable ShinobiVillage village,
                                                   @Nullable NinjaRank rank,
                                                   @Nullable VillageReputationTier tier,
                                                   boolean villageAlreadyActive,
                                                   long gameTime,
                                                   long cooldownEndsAt,
                                                   int activeDefenseCount) {
        if (village == null) {
            return StartRejectReason.NO_VILLAGE;
        }
        if (rank == null || rank.getLevel() < NinjaRank.GENIN.getLevel()) {
            return StartRejectReason.RANK_TOO_LOW;
        }
        if (tier == null || tier.isHostile() || tier.ordinal() < VillageReputationTier.ALLY.ordinal()) {
            return StartRejectReason.REPUTATION_TOO_LOW;
        }
        if (villageAlreadyActive) {
            return StartRejectReason.ALREADY_ACTIVE;
        }
        if (cooldownEndsAt > gameTime) {
            return StartRejectReason.ON_COOLDOWN;
        }
        if (activeDefenseCount >= VillageDefenseManager.MAX_CONCURRENT_DEFENSES) {
            return StartRejectReason.SERVER_CAP_REACHED;
        }
        return StartRejectReason.NONE;
    }

    static boolean isOutOfRangeExpired(long outOfRangeStartTick, long currentGameTime) {
        return outOfRangeStartTick >= 0L
                && (currentGameTime - outOfRangeStartTick) >= VillageDefenseManager.OUT_OF_RANGE_TIMEOUT_TICKS;
    }

    static boolean isWaveTimedOut(long waveStartTick, long currentGameTime) {
        return (currentGameTime - waveStartTick) >= VillageDefenseManager.WAVE_TIMEOUT_TICKS;
    }
}
