package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 3-wave village defense event manager ({@code DEFEND_VILLAGE}).
 * Coordinates rank- and squad-scaled raider waves, {@link ServerBossEvent} progress,
 * anti-AFK contribution tracking, per-village cooldowns, Sensei/guard priority,
 * anti-grief tagging, clean server shutdown, and a lightweight v1.5 leader-spawn hook.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class VillageDefenseManager {

    public static final int TOTAL_WAVES = 3;
    public static final int MAX_CONCURRENT_DEFENSES = 4;
    public static final long COOLDOWN_TICKS = 18000L; // 15 minutes
    public static final long WAVE_TIMEOUT_TICKS = 6000L; // 5 minutes
    public static final long INTER_WAVE_TICKS = 100L; // 5 seconds
    public static final long OUT_OF_RANGE_TIMEOUT_TICKS = 300L; // 15 seconds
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
    private static final int GLOW_THRESHOLD = 2;
    private static final int GLOW_INTERVAL_TICKS = 40;
    private static final int GLOW_DURATION_TICKS = 60;

    private static final Map<ShinobiVillage, DefenseSession> ACTIVE_SESSIONS = new EnumMap<>(ShinobiVillage.class);
    private static final Map<ShinobiVillage, Long> VILLAGE_COOLDOWNS = new EnumMap<>(ShinobiVillage.class);
    private static final Map<UUID, ShinobiVillage> RAIDER_TO_VILLAGE = new HashMap<>();
    private static final List<DefenseLeaderSpawnListener> LEADER_SPAWN_LISTENERS = new CopyOnWriteArrayList<>();

    private static int tickCounter = 0;

    private VillageDefenseManager() {
    }

    /**
     * Lightweight v1.5 Bingo Hunt extension point invoked when a Wave 3 defense leader spawns.
     */
    @FunctionalInterface
    public interface DefenseLeaderSpawnListener {
        void onLeaderSpawned(ServerLevel level, ShinobiVillage village, LivingEntity leader, boolean elite);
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

    private static final class Contribution {
        int kills;
        float damage;
    }

    private static final class DefenseSession {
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

    // --- Pure Testable Rules ---

    public static WavePlan computeWavePlan(int wave, int participantCount, @Nullable NinjaRank highestRank) {
        int clampedWave = Math.max(1, Math.min(TOTAL_WAVES, wave));
        int extra = Math.max(0, Math.min(4, participantCount) - 1);
        NinjaRank resolvedRank = highestRank != null ? highestRank : NinjaRank.GENIN;
        boolean elite = resolvedRank.getLevel() >= NinjaRank.JONIN.getLevel();
        return switch (clampedWave) {
            case 1 -> new WavePlan(1, Math.min(6, 3 + extra), false, false);
            case 2 -> new WavePlan(2, Math.min(7, 4 + extra), false, false);
            default -> new WavePlan(3, Math.min(3, 2 + (extra > 0 ? 1 : 0)), true, elite);
        };
    }

    public static boolean meetsContributionThreshold(int kills, float damageDealt) {
        return kills >= MIN_KILLS_CONTRIBUTION || damageDealt >= MIN_DAMAGE_CONTRIBUTION;
    }

    public static int computeVictoryReputation(boolean eliteWave) {
        return eliteWave ? ELITE_VICTORY_REP : NORMAL_VICTORY_REP;
    }

    public static StartRejectReason checkStartEligibility(@Nullable ShinobiVillage village,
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
        if (activeDefenseCount >= MAX_CONCURRENT_DEFENSES) {
            return StartRejectReason.SERVER_CAP_REACHED;
        }
        return StartRejectReason.NONE;
    }

    public static boolean isOutOfRangeExpired(long outOfRangeStartTick, long currentGameTime) {
        return outOfRangeStartTick >= 0L && (currentGameTime - outOfRangeStartTick) >= OUT_OF_RANGE_TIMEOUT_TICKS;
    }

    public static boolean isWaveTimedOut(long waveStartTick, long currentGameTime) {
        return (currentGameTime - waveStartTick) >= WAVE_TIMEOUT_TICKS;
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
            if (session.dimension.equals(level.dimension())
                    && session.anchorPos.distSqr(pos) <= maxDistSqr) {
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
            sendRejectMessage(initiator, reason, village, gameTime);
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
        startNextWave(level, session, gameTime);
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
            if (!member.level().dimension().equals(initiator.level().dimension())) {
                continue;
            }
            if (member.blockPosition().distSqr(anchor) <= rangeSqr) {
                list.add(member);
            }
        }
        return list;
    }

    private static void sendRejectMessage(ServerPlayer player, StartRejectReason reason,
                                          @Nullable ShinobiVillage village, long gameTime) {
        switch (reason) {
            case NO_VILLAGE -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.no_village").withStyle(ChatFormatting.RED));
            case RANK_TOO_LOW -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.rank_too_low").withStyle(ChatFormatting.RED));
            case REPUTATION_TOO_LOW -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.reputation_too_low").withStyle(ChatFormatting.RED));
            case ALREADY_ACTIVE -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.already_active").withStyle(ChatFormatting.YELLOW));
            case ON_COOLDOWN -> {
                long sec = village != null ? getRemainingCooldownSeconds(village, gameTime) : 0L;
                player.sendSystemMessage(
                        Component.translatable("shinobi.village_defense.fail.cooldown", sec).withStyle(ChatFormatting.YELLOW));
            }
            case SERVER_CAP_REACHED -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.server_cap").withStyle(ChatFormatting.YELLOW));
            case NONE -> {
            }
        }
    }

    private static void startNextWave(ServerLevel level, DefenseSession session, long gameTime) {
        session.currentWave++;
        session.waitingNextWave = false;
        session.waveStartTick = gameTime;
        session.lastGlowTick = gameTime;
        session.activeRaiders.clear();

        WavePlan plan = computeWavePlan(session.currentWave, session.participants.size(), session.highestRank);
        RandomSource rng = level.getRandom();
        int spawned = 0;

        for (int i = 0; i < plan.rogueCount(); i++) {
            BlockPos pos = findSafeRaiderSpawn(level, session.anchorPos, rng);
            RogueNinjaEntity rogue = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
            if (rogue != null) {
                rogue.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                rogue.setPersistenceRequired();
                tagRaider(rogue, session.village);
                level.addFreshEntity(rogue);
                session.activeRaiders.add(rogue.getUUID());
                RAIDER_TO_VILLAGE.put(rogue.getUUID(), session.village);
                spawned++;
            }
        }

        if (plan.spawnLeader()) {
            BlockPos pos = findSafeRaiderSpawn(level, session.anchorPos, rng);
            LivingEntity leader = spawnLeader(level, session, pos, plan.eliteAkatsukiLeader());
            if (leader != null) {
                session.activeRaiders.add(leader.getUUID());
                RAIDER_TO_VILLAGE.put(leader.getUUID(), session.village);
                spawned++;
                for (DefenseLeaderSpawnListener listener : LEADER_SPAWN_LISTENERS) {
                    listener.onLeaderSpawned(level, session.village, leader, plan.eliteAkatsukiLeader());
                }
            }
        }

        session.waveInitialCount = Math.max(1, spawned);
        updateBossBar(session, spawned, gameTime);

        level.playSound(null, session.anchorPos, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.0F);
        Component waveMsg = Component.translatable("shinobi.village_defense.wave_started",
                Component.translatable(session.village.getTranslationKey()),
                session.currentWave, TOTAL_WAVES).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        notifyNearbyParticipants(level, session, waveMsg);
    }

    @Nullable
    private static LivingEntity spawnLeader(ServerLevel level, DefenseSession session, BlockPos pos, boolean elite) {
        if (elite) {
            AkatsukiNinjaEntity akatsuki = ShinobiEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.EVENT);
            if (akatsuki != null) {
                akatsuki.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                akatsuki.setPersistenceRequired();
                tagRaider(akatsuki, session.village);
                level.addFreshEntity(akatsuki);
                return akatsuki;
            }
        }
        RogueNinjaEntity captain = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
        if (captain != null) {
            captain.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            captain.setPersistenceRequired();
            var maxHp = captain.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(maxHp.getBaseValue() * 1.5D);
                captain.setHealth(captain.getMaxHealth());
            }
            var armor = captain.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                armor.setBaseValue(armor.getBaseValue() + 4.0D);
            }
            captain.setCustomName(Component.translatable("shinobi.village_defense.rogue_captain"));
            captain.setCustomNameVisible(true);
            tagRaider(captain, session.village);
            level.addFreshEntity(captain);
            return captain;
        }
        return null;
    }

    private static void tagRaider(Mob mob, ShinobiVillage village) {
        mob.getPersistentData().putBoolean(RAIDER_TAG, true);
        mob.getPersistentData().putString(DEFENSE_VILLAGE_TAG, village.getId());
    }

    private static BlockPos findSafeRaiderSpawn(ServerLevel level, BlockPos anchor, RandomSource rng) {
        // Primary ring: 24..36 blocks around anchor
        BlockPos found = trySampleRing(level, anchor, 24, 36, 16, rng);
        if (found != null) {
            return found;
        }
        // Fallback secondary ring closer to village plaza
        found = trySampleRing(level, anchor, 12, 22, 12, rng);
        return found != null ? found : anchor;
    }

    @Nullable
    private static BlockPos trySampleRing(ServerLevel level, BlockPos anchor, int minR, int maxR, int attempts, RandomSource rng) {
        for (int i = 0; i < attempts; i++) {
            double angle = rng.nextDouble() * Math.PI * 2.0D;
            int radius = minR + rng.nextInt(Math.max(1, maxR - minR + 1));
            int x = anchor.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = anchor.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos probe = new BlockPos(x, anchor.getY(), z);
            if (!level.isLoaded(probe)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            BlockPos below = candidate.below();
            if (level.getFluidState(below).isEmpty()
                    && level.getBlockState(candidate).isAir()
                    && level.getBlockState(candidate.above()).isAir()
                    && level.getBlockState(below).isSolidRender()) {
                return candidate;
            }
        }
        return null;
    }

    // --- Combat Contribution Tracking ---

    public static void recordDamage(LivingEntity victim, UUID contributorPlayerId, float damageAmount) {
        if (damageAmount <= 0.0F || victim == null) {
            return;
        }
        ShinobiVillage village = RAIDER_TO_VILLAGE.get(victim.getUUID());
        if (village == null) {
            return;
        }
        DefenseSession session = ACTIVE_SESSIONS.get(village);
        if (session == null) {
            return;
        }
        session.participants.add(contributorPlayerId);
        Contribution c = session.contributions.computeIfAbsent(contributorPlayerId, k -> new Contribution());
        c.damage += damageAmount;
    }

    public static void recordKill(LivingEntity victim, @Nullable UUID killerPlayerId) {
        if (victim == null) {
            return;
        }
        ShinobiVillage village = RAIDER_TO_VILLAGE.remove(victim.getUUID());
        if (village == null) {
            return;
        }
        DefenseSession session = ACTIVE_SESSIONS.get(village);
        if (session == null) {
            return;
        }
        session.activeRaiders.remove(victim.getUUID());
        if (killerPlayerId != null) {
            session.participants.add(killerPlayerId);
            Contribution c = session.contributions.computeIfAbsent(killerPlayerId, k -> new Contribution());
            c.kills++;
        }
    }

    // --- Server Tick & Lifecycle ---

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_SESSIONS.isEmpty()) {
            return;
        }
        tickCounter++;
        if (tickCounter < TICK_INTERVAL) {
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
            syncBossBarPlayers(level, session);

            if (areAllParticipantsOutOfRange(level, session)) {
                if (session.outOfRangeStartTick < 0L) {
                    session.outOfRangeStartTick = gameTime;
                    notifyNearbyParticipants(level, session,
                            Component.translatable("shinobi.village_defense.warning.out_of_range", 15)
                                    .withStyle(ChatFormatting.RED));
                } else if (isOutOfRangeExpired(session.outOfRangeStartTick, gameTime)) {
                    failSession(level, session, "shinobi.village_defense.failed.abandoned", gameTime);
                    toRemove.add(session.village);
                    continue;
                }
            } else {
                session.outOfRangeStartTick = -1L;
            }

            if (session.waitingNextWave) {
                updateBossBar(session, 0, gameTime);
                if (gameTime >= session.interWaveEndsTick) {
                    startNextWave(level, session, gameTime);
                }
                continue;
            }

            if (isWaveTimedOut(session.waveStartTick, gameTime)) {
                failSession(level, session, "shinobi.village_defense.failed.timeout", gameTime);
                toRemove.add(session.village);
                continue;
            }

            int alive = pruneAndGuideRaiders(level, session, gameTime);
            updateBossBar(session, alive, gameTime);

            if (alive <= 0) {
                if (session.currentWave >= TOTAL_WAVES) {
                    completeSessionVictory(level, session, gameTime);
                    toRemove.add(session.village);
                } else {
                    session.waitingNextWave = true;
                    session.interWaveEndsTick = gameTime + INTER_WAVE_TICKS;
                    notifyNearbyParticipants(level, session,
                            Component.translatable("shinobi.village_defense.wave_cleared", session.currentWave, TOTAL_WAVES)
                                    .withStyle(ChatFormatting.GREEN));
                }
            }
        }

        for (ShinobiVillage village : toRemove) {
            ACTIVE_SESSIONS.remove(village);
        }
    }

    private static int pruneAndGuideRaiders(ServerLevel level, DefenseSession session, long gameTime) {
        Iterator<UUID> it = session.activeRaiders.iterator();
        List<LivingEntity> aliveList = new ArrayList<>();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                RAIDER_TO_VILLAGE.remove(id);
                continue;
            }
            aliveList.add(living);
            if (living instanceof Mob mob && mob.getTarget() == null
                    && mob.blockPosition().distSqr(session.anchorPos) > 16.0D * 16.0D) {
                mob.getNavigation().moveTo(
                        session.anchorPos.getX() + 0.5D,
                        session.anchorPos.getY(),
                        session.anchorPos.getZ() + 0.5D,
                        1.05D);
            }
        }

        if (aliveList.size() <= GLOW_THRESHOLD && aliveList.size() > 0
                && (gameTime - session.lastGlowTick) >= GLOW_INTERVAL_TICKS) {
            session.lastGlowTick = gameTime;
            for (LivingEntity living : aliveList) {
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_DURATION_TICKS, 0, false, false));
            }
        }
        return aliveList.size();
    }

    private static boolean areAllParticipantsOutOfRange(ServerLevel level, DefenseSession session) {
        double maxDistSqr = OUT_OF_RANGE_DISTANCE * OUT_OF_RANGE_DISTANCE;
        for (UUID uuid : session.participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player != null && player.isAlive()
                    && player.level().dimension().equals(session.dimension)
                    && player.blockPosition().distSqr(session.anchorPos) <= maxDistSqr) {
                return false;
            }
        }
        return true;
    }

    private static void syncBossBarPlayers(ServerLevel level, DefenseSession session) {
        AABB box = new AABB(session.anchorPos).inflate(BOSS_BAR_RANGE);
        Set<ServerPlayer> desired = new HashSet<>(level.getEntitiesOfClass(ServerPlayer.class, box));
        for (ServerPlayer p : new ArrayList<>(session.bossBar.getPlayers())) {
            if (!desired.contains(p)) {
                session.bossBar.removePlayer(p);
            }
        }
        for (ServerPlayer p : desired) {
            if (!session.bossBar.getPlayers().contains(p)) {
                session.bossBar.addPlayer(p);
            }
        }
    }

    private static void updateBossBar(DefenseSession session, int alive, long gameTime) {
        Component villageName = Component.translatable(session.village.getTranslationKey());
        if (session.waitingNextWave) {
            long remTicks = Math.max(0L, session.interWaveEndsTick - gameTime);
            int remSec = (int) Math.ceil(remTicks / 20.0D);
            session.bossBar.setName(Component.translatable("shinobi.village_defense.bossbar.next_wave",
                    villageName, session.currentWave + 1, TOTAL_WAVES, remSec));
            session.bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, (float) remTicks / INTER_WAVE_TICKS)));
            session.bossBar.setColor(BossEvent.BossBarColor.YELLOW);
        } else {
            session.bossBar.setName(Component.translatable("shinobi.village_defense.bossbar.wave",
                    villageName, session.currentWave, TOTAL_WAVES, alive));
            session.bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, (float) alive / Math.max(1, session.waveInitialCount))));
            session.bossBar.setColor(BossEvent.BossBarColor.RED);
        }
    }

    private static void completeSessionVictory(ServerLevel level, DefenseSession session, long gameTime) {
        cleanupSessionEntitiesAndBar(level, session);
        VILLAGE_COOLDOWNS.put(session.village, gameTime + COOLDOWN_TICKS);

        int repReward = computeVictoryReputation(session.eliteWave);
        double rangeSqr = OUT_OF_RANGE_DISTANCE * OUT_OF_RANGE_DISTANCE;
        level.playSound(null, session.anchorPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);

        for (UUID uuid : session.participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player == null || !player.isAlive()
                    || !player.level().dimension().equals(session.dimension)
                    || player.blockPosition().distSqr(session.anchorPos) > rangeSqr) {
                continue;
            }
            Contribution c = session.contributions.get(uuid);
            if (c == null || !meetsContributionThreshold(c.kills, c.damage)) {
                player.sendSystemMessage(Component.translatable("shinobi.village_defense.no_contribution")
                        .withStyle(ChatFormatting.YELLOW));
                continue;
            }

            VillageReputationService.modifyReputation(player, session.village, repReward, true);
            advanceDefenseMission(player);
            player.sendSystemMessage(Component.translatable("shinobi.village_defense.victory",
                    Component.translatable(session.village.getTranslationKey()), repReward)
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        }
    }

    private static void advanceDefenseMission(ServerPlayer player) {
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
        if (active != null && active.targetType() == NinjaMission.TargetType.DEFEND_VILLAGE) {
            if (MissionLogic.incrementMissionProgress(data, 1)) {
                player.sendSystemMessage(Component.translatable("naruto.mission.completed", active.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
            NinjaDataSyncManager.flushDirty(player, data);
        }
    }

    private static void failSession(ServerLevel level, DefenseSession session, String messageKey, long gameTime) {
        cleanupSessionEntitiesAndBar(level, session);
        VILLAGE_COOLDOWNS.put(session.village, gameTime + (COOLDOWN_TICKS / 3L));
        notifyNearbyParticipants(level, session,
                Component.translatable(messageKey, Component.translatable(session.village.getTranslationKey()))
                        .withStyle(ChatFormatting.RED));
    }

    private static void cleanupSessionEntitiesAndBar(@Nullable ServerLevel level, DefenseSession session) {
        for (UUID raiderId : session.activeRaiders) {
            RAIDER_TO_VILLAGE.remove(raiderId);
            if (level != null) {
                Entity entity = level.getEntity(raiderId);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
        session.activeRaiders.clear();
        session.bossBar.removeAllPlayers();
    }

    private static void notifyNearbyParticipants(ServerLevel level, DefenseSession session, Component message) {
        for (UUID uuid : session.participants) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.sendSystemMessage(message);
            }
        }
    }

    public static void onPlayerLoggedOut(ServerPlayer player) {
        UUID id = player.getUUID();
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            session.bossBar.removePlayer(player);
        }
        RAIDER_TO_VILLAGE.remove(id);
    }

    public static void onServerStopping(@Nullable MinecraftServer server) {
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
            cleanupSessionEntitiesAndBar(level, session);
        }
        clearAll();
    }

    public record ActiveDefenseSummary(ShinobiVillage village, int wave, int aliveRaiders, int participantCount) {
    }

    public static List<ActiveDefenseSummary> getActiveDefenseSummaries() {
        List<ActiveDefenseSummary> list = new ArrayList<>();
        for (DefenseSession session : ACTIVE_SESSIONS.values()) {
            list.add(new ActiveDefenseSummary(
                    session.village,
                    session.currentWave,
                    session.activeRaiders.size(),
                    session.participants.size()
            ));
        }
        return list;
    }

    public static int stopDefense(@Nullable MinecraftServer server, @Nullable ShinobiVillage village) {
        int stopped = 0;
        if (village != null) {
            DefenseSession session = ACTIVE_SESSIONS.remove(village);
            if (session != null) {
                ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
                cleanupSessionEntitiesAndBar(level, session);
                stopped++;
            }
            return stopped;
        }
        for (DefenseSession session : new ArrayList<>(ACTIVE_SESSIONS.values())) {
            ACTIVE_SESSIONS.remove(session.village);
            ServerLevel level = server != null ? server.getLevel(session.dimension) : null;
            cleanupSessionEntitiesAndBar(level, session);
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
