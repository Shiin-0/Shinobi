package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadManager;
import com.hamzazengin.shinobi.village.DefenseSessionState.Contribution;
import com.hamzazengin.shinobi.village.DefenseSessionState.DefenseSession;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 3-wave village defense event manager ({@code DEFEND_VILLAGE}).
 * Delegates session rules to {@link DefenseSessionState}, spawning to {@link DefenseWaveSpawner},
 * and HUD/rewards/cleanup to {@link DefenseHudAndRewards}.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class VillageDefenseManager {

    public static final int TOTAL_WAVES = 3;
    public static final int MAX_CONCURRENT_DEFENSES = 4;
    public static final long COOLDOWN_TICKS = 18000L;
    public static final long WAVE_TIMEOUT_TICKS = 6000L;
    public static final long INTER_WAVE_TICKS = 100L;
    public static final long OUT_OF_RANGE_TIMEOUT_TICKS = 300L;
    public static final double OUT_OF_RANGE_DISTANCE = 80.0D;
    public static final double BOSS_BAR_RANGE = 72.0D;
    public static final double GUARD_ASSIST_RANGE = 56.0D;
    public static final double VILLAGE_ACTIVE_CHECK_RANGE = 72.0D;

    public static final int MIN_KILLS_CONTRIBUTION = 1;
    public static final float MIN_DAMAGE_CONTRIBUTION = 20.0F;
    public static final int NORMAL_VICTORY_REP = 65;
    public static final int ELITE_VICTORY_REP = 90;

    public static final String RAIDER_TAG = "shinobi_village_defense_raider";
    public static final String DEFENSE_VILLAGE_TAG = "shinobi_village_defense_village";

    private static final int TICK_INTERVAL = 10;

    private static final Map<ShinobiVillage, DefenseSession> ACTIVE_SESSIONS = new EnumMap<>(ShinobiVillage.class);
    private static final Map<ShinobiVillage, Long> VILLAGE_COOLDOWNS = new EnumMap<>(ShinobiVillage.class);
    private static final Map<UUID, ShinobiVillage> RAIDER_TO_VILLAGE = new HashMap<>();
    private static final List<DefenseLeaderSpawnListener> LEADER_SPAWN_LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<DefenseLeaderDefeatedListener> LEADER_DEFEATED_LISTENERS = new CopyOnWriteArrayList<>();

    private static int tickCounter = 0;

    private VillageDefenseManager() {
    }

    @FunctionalInterface
    public interface DefenseLeaderSpawnListener {
        void onLeaderSpawned(ServerLevel level, ShinobiVillage village, LivingEntity leader, boolean elite);
    }

    @FunctionalInterface
    public interface DefenseLeaderDefeatedListener {
        void onLeaderDefeated(ServerLevel level, ShinobiVillage village, LivingEntity leader,
                              boolean elite, Map<UUID, Float> damageByPlayer, @Nullable UUID killerPlayerId);
    }

    public enum StartRejectReason {
        NONE,
        NO_VILLAGE,
        RANK_TOO_LOW,
        REPUTATION_TOO_LOW,
        ALREADY_ACTIVE,
        ON_COOLDOWN,
        SERVER_CAP_REACHED
    }

    public record WavePlan(int wave, int rogueCount, boolean spawnLeader, boolean eliteAkatsukiLeader) {
        public int totalEntities() {
            return this.rogueCount + (this.spawnLeader ? 1 : 0);
        }
    }

    public record ActiveDefenseSummary(ShinobiVillage village, int wave, int aliveRaiders, int participantCount) {
    }

    // --- Pure Testable Rules (delegated) ---
    public static WavePlan computeWavePlan(int wave, int participantCount, @Nullable NinjaRank highestRank) {
        return DefenseSessionState.computeWavePlan(wave, participantCount, highestRank);
    }

    public static boolean meetsContributionThreshold(int kills, float damageDealt) {
        return DefenseSessionState.meetsContributionThreshold(kills, damageDealt);
    }

    public static int computeVictoryReputation(boolean eliteWave) {
        return DefenseSessionState.computeVictoryReputation(eliteWave);
    }

    public static StartRejectReason checkStartEligibility(@Nullable ShinobiVillage village,
                                                          @Nullable NinjaRank rank,
                                                          @Nullable VillageReputationTier tier,
                                                          boolean villageAlreadyActive,
                                                          long gameTime,
                                                          long cooldownEndsAt,
                                                          int activeDefenseCount) {
        return DefenseSessionState.checkStartEligibility(
                village, rank, tier, villageAlreadyActive, gameTime, cooldownEndsAt, activeDefenseCount);
    }

    public static boolean isOutOfRangeExpired(long outOfRangeStartTick, long currentGameTime) {
        return DefenseSessionState.isOutOfRangeExpired(outOfRangeStartTick, currentGameTime);
    }

    public static boolean isWaveTimedOut(long waveStartTick, long currentGameTime) {
        return DefenseSessionState.isWaveTimedOut(waveStartTick, currentGameTime);
    }

    // --- Hook Registration ---
    public static void registerLeaderSpawnListener(DefenseLeaderSpawnListener listener) {
        if (listener != null) {
            LEADER_SPAWN_LISTENERS.add(listener);
        }
    }

    public static void clearLeaderSpawnListeners() {
        LEADER_SPAWN_LISTENERS.clear();
    }

    public static void registerLeaderDefeatedListener(DefenseLeaderDefeatedListener listener) {
        if (listener != null && !LEADER_DEFEATED_LISTENERS.contains(listener)) {
            LEADER_DEFEATED_LISTENERS.add(listener);
        }
    }

    public static void clearLeaderDefeatedListeners() {
        LEADER_DEFEATED_LISTENERS.clear();
    }

    // --- Public Runtime Queries ---
    public static boolean isDefenseActive(@Nullable ShinobiVillage village) {
        return village != null && ACTIVE_SESSIONS.containsKey(village);
    }

    public static boolean isDefenseActiveAt(@Nullable ServerLevel level, @Nullable BlockPos pos) {
        if (level == null || pos == null || ACTIVE_SESSIONS.isEmpty()) {
            return false;
        }
        double maxDistSqr = VILLAGE_ACTIVE_CHECK_RANGE * VILLAGE_ACTIVE_CHECK_RANGE;
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            if (session.dimension.equals(level.dimension()) && session.anchorPos.distSqr(pos) <= maxDistSqr) {
                return true;
            }
        }
        return false;
    }

    public static boolean isDefenseRaider(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        return RAIDER_TO_VILLAGE.containsKey(entity.getUUID())
                || entity.getPersistentData().getBooleanOr(RAIDER_TAG, false);
    }

    public static long getRemainingCooldownSeconds(ShinobiVillage village, long gameTime) {
        long endsAt = VILLAGE_COOLDOWNS.getOrDefault(village, 0L);
        long rem = endsAt - gameTime;
        return rem > 0L ? (rem + 19L) / 20L : 0L;
    }

    @Nullable
    public static LivingEntity findNearestActiveRaider(ServerLevel level, BlockPos origin, double maxRange) {
        if (ACTIVE_SESSIONS.isEmpty()) {
            return null;
        }
        double bestDistSqr = maxRange * maxRange;
        LivingEntity best = null;
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            if (!session.dimension.equals(level.dimension())) {
                continue;
            }
            for (UUID raiderId : session.activeRaiders) {
                Entity entity = level.getEntity(raiderId);
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    double d = living.blockPosition().distSqr(origin);
                    if (d <= bestDistSqr) {
                        bestDistSqr = d;
                        best = living;
                    }
                }
            }
        }
        return best;
    }

    // --- Event Entry Points ---
    public static StartRejectReason tryStartDefense(ServerPlayer initiator, @Nullable ShinobiVillage village) {
        ServerLevel level = initiator.level();
        long gameTime = level.getGameTime();
        NinjaData data = initiator.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        VillageReputationTier tier = village != null ? VillageReputationService.getTier(initiator, village) : null;
        long cooldownEnds = village != null ? VILLAGE_COOLDOWNS.getOrDefault(village, 0L) : 0L;

        StartRejectReason reason = checkStartEligibility(
                village, rank, tier,
                village != null && ACTIVE_SESSIONS.containsKey(village),
                gameTime, cooldownEnds, ACTIVE_SESSIONS.size()
        );
        if (reason != StartRejectReason.NONE) {
            DefenseHudAndRewards.sendRejectMessage(initiator, reason, village, gameTime);
            return reason;
        }

        BlockPos anchor = initiator.blockPosition();
        List<ServerPlayer> participants = collectInitialParticipants(initiator, anchor);
        NinjaRank highestRank = rank;
        for (ServerPlayer member : participants) {
            NinjaRank mr = NinjaRank.fromString(member.getData(NinjaCapabilityHandler.NINJA_DATA).getRank());
            if (mr.getLevel() > highestRank.getLevel()) {
                highestRank = mr;
            }
        }

        Component barTitle = Component.translatable("shinobi.village_defense.bossbar.wave",
                Component.translatable(village.getTranslationKey()), 1, TOTAL_WAVES, 0);
        ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), barTitle, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        bossBar.setProgress(1.0F);

        DefenseSession session = new DefenseSession(village, level.dimension(), anchor, highestRank, bossBar);
        for (ServerPlayer member : participants) {
            session.participants.add(member.getUUID());
            session.contributions.putIfAbsent(member.getUUID(), new Contribution());
            bossBar.addPlayer(member);
        }

        ACTIVE_SESSIONS.put(village, session);
        DefenseWaveSpawner.startNextWave(level, session, gameTime, RAIDER_TO_VILLAGE, LEADER_SPAWN_LISTENERS);
        return StartRejectReason.NONE;
    }

    private static List<ServerPlayer> collectInitialParticipants(ServerPlayer initiator, BlockPos anchor) {
        List<ServerPlayer> list = new ArrayList<>();
        list.add(initiator);
        Squad squad = SquadManager.getSquadForPlayer(initiator.getUUID());
        if (squad == null) {
            return list;
        }
        double rangeSqr = ShinobiConfig.squadMissionShareRange * ShinobiConfig.squadMissionShareRange;
        MinecraftServer server = initiator.level().getServer();
        for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
            if (member.getUUID().equals(initiator.getUUID()) || !member.isAlive()) {
                continue;
            }
            if (member.level().dimension().equals(initiator.level().dimension())
                    && member.blockPosition().distSqr(anchor) <= rangeSqr) {
                list.add(member);
            }
        }
        return list;
    }

    public static void recordDamage(LivingEntity victim, UUID contributorPlayerId, float damageAmount) {
        if (damageAmount <= 0.0F || victim == null) {
            return;
        }
        ShinobiVillage village = RAIDER_TO_VILLAGE.get(victim.getUUID());
        DefenseSession session = village != null ? ACTIVE_SESSIONS.get(village) : null;
        if (session == null) {
            return;
        }
        session.participants.add(contributorPlayerId);
        session.contributions.computeIfAbsent(contributorPlayerId, k -> new Contribution()).damage += damageAmount;
    }

    public static void recordKill(LivingEntity victim, @Nullable UUID killerPlayerId) {
        if (victim == null) {
            return;
        }
        ShinobiVillage village = RAIDER_TO_VILLAGE.remove(victim.getUUID());
        DefenseSession session = village != null ? ACTIVE_SESSIONS.get(village) : null;
        if (session == null) {
            return;
        }
        session.activeRaiders.remove(victim.getUUID());
        if (killerPlayerId != null) {
            session.participants.add(killerPlayerId);
            session.contributions.computeIfAbsent(killerPlayerId, k -> new Contribution()).kills++;
        }
        if (session.wave3LeaderUuid != null
                && session.wave3LeaderUuid.equals(victim.getUUID())
                && !session.bingoIntelAwarded
                && victim.level() instanceof ServerLevel serverLevel
                && !LEADER_DEFEATED_LISTENERS.isEmpty()) {
            session.bingoIntelAwarded = true;
            Map<UUID, Float> damageSnapshot = new HashMap<>();
            for (Map.Entry<UUID, Contribution> entry : session.contributions.entrySet()) {
                damageSnapshot.put(entry.getKey(), entry.getValue().damage);
            }
            for (DefenseLeaderDefeatedListener listener : LEADER_DEFEATED_LISTENERS) {
                listener.onLeaderDefeated(serverLevel, session.village, victim,
                        session.eliteWave, damageSnapshot, killerPlayerId);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_SESSIONS.isEmpty() || ++tickCounter < TICK_INTERVAL) {
            return;
        }
        tickCounter = 0;

        MinecraftServer server = event.getServer();
        List<ShinobiVillage> toRemove = new ArrayList<>();

        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            ServerLevel level = server.getLevel(session.dimension);
            if (level == null) {
                toRemove.add(session.village);
                continue;
            }
            long gameTime = level.getGameTime();
            DefenseHudAndRewards.syncBossBarPlayers(level, session);

            if (DefenseHudAndRewards.areAllParticipantsOutOfRange(level, session)) {
                if (session.outOfRangeStartTick < 0L) {
                    session.outOfRangeStartTick = gameTime;
                    DefenseHudAndRewards.notifyNearbyParticipants(level, session,
                            Component.translatable("shinobi.village_defense.warning.out_of_range", 15)
                                    .withStyle(ChatFormatting.RED));
                } else if (isOutOfRangeExpired(session.outOfRangeStartTick, gameTime)) {
                    DefenseHudAndRewards.failSession(level, session, "shinobi.village_defense.failed.abandoned",
                            gameTime, RAIDER_TO_VILLAGE, VILLAGE_COOLDOWNS);
                    toRemove.add(session.village);
                    continue;
                }
            } else {
                session.outOfRangeStartTick = -1L;
            }

            if (session.waitingNextWave) {
                DefenseHudAndRewards.updateBossBar(session, 0, gameTime);
                if (gameTime >= session.interWaveEndsTick) {
                    DefenseWaveSpawner.startNextWave(level, session, gameTime, RAIDER_TO_VILLAGE, LEADER_SPAWN_LISTENERS);
                }
                continue;
            }

            if (isWaveTimedOut(session.waveStartTick, gameTime)) {
                DefenseHudAndRewards.failSession(level, session, "shinobi.village_defense.failed.timeout",
                        gameTime, RAIDER_TO_VILLAGE, VILLAGE_COOLDOWNS);
                toRemove.add(session.village);
                continue;
            }

            int alive = DefenseWaveSpawner.pruneAndGuideRaiders(level, session, gameTime, RAIDER_TO_VILLAGE);
            DefenseHudAndRewards.updateBossBar(session, alive, gameTime);

            if (alive <= 0) {
                if (session.currentWave >= TOTAL_WAVES) {
                    DefenseHudAndRewards.completeSessionVictory(level, session, gameTime, RAIDER_TO_VILLAGE, VILLAGE_COOLDOWNS);
                    toRemove.add(session.village);
                } else {
                    session.waitingNextWave = true;
                    session.interWaveEndsTick = gameTime + INTER_WAVE_TICKS;
                    DefenseHudAndRewards.notifyNearbyParticipants(level, session,
                            Component.translatable("shinobi.village_defense.wave_cleared", session.currentWave, TOTAL_WAVES)
                                    .withStyle(ChatFormatting.GREEN));
                }
            }
        }

        for (ShinobiVillage village : toRemove) {
            ACTIVE_SESSIONS.remove(village);
        }
    }

    public static void onPlayerLoggedOut(ServerPlayer player) {
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            session.bossBar.removePlayer(player);
        }
        RAIDER_TO_VILLAGE.remove(player.getUUID());
    }

    public static void onServerStopping(@Nullable MinecraftServer server) {
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
            DefenseHudAndRewards.cleanupSessionEntitiesAndBar(level, session, RAIDER_TO_VILLAGE);
        }
        clearAll();
    }

    public static List<ActiveDefenseSummary> getActiveDefenseSummaries() {
        List<ActiveDefenseSummary> list = new ArrayList<>();
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            list.add(new ActiveDefenseSummary(
                    session.village, session.currentWave, session.activeRaiders.size(), session.participants.size()));
        }
        return list;
    }

    public static int stopDefense(@Nullable MinecraftServer server, @Nullable ShinobiVillage village) {
        int stopped = 0;
        if (village != null) {
            DefenseSession session = ACTIVE_SESSIONS.remove(village);
            if (session != null) {
                ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
                DefenseHudAndRewards.cleanupSessionEntitiesAndBar(level, session, RAIDER_TO_VILLAGE);
                stopped++;
            }
            return stopped;
        }
        for (DefenseSession session : new ArrayList<>(ACTIVE_SESSIONS.values())) {
            ACTIVE_SESSIONS.remove(session.village);
            ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
            DefenseHudAndRewards.cleanupSessionEntitiesAndBar(level, session, RAIDER_TO_VILLAGE);
            stopped++;
        }
        return stopped;
    }

    public static int clearCooldown(@Nullable ShinobiVillage village) {
        if (village != null) {
            return VILLAGE_COOLDOWNS.remove(village) != null ? 1 : 0;
        }
        int cleared = VILLAGE_COOLDOWNS.size();
        VILLAGE_COOLDOWNS.clear();
        return cleared;
    }

    public static void clearAll() {
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            session.bossBar.removeAllPlayers();
        }
        ACTIVE_SESSIONS.clear();
        VILLAGE_COOLDOWNS.clear();
        RAIDER_TO_VILLAGE.clear();
        tickCounter = 0;
    }
}
