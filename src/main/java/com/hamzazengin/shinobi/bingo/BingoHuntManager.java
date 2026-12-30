package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageDefenseManager;
import com.hamzazengin.shinobi.village.VillageRegionHelper;
import com.hamzazengin.shinobi.village.VillageReputationService;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Thin server-authoritative facade for Active Bingo Hunts.
 * Delegates state management to {@link BingoHuntState}, compass/anchor math to
 * {@link BingoCompassHelper}, and encounter/reward/defense-intel logic to {@link BingoEncounterHelper}.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class BingoHuntManager {

    public static final String BINGO_TARGET_TAG = "shinobi_bingo_target";
    public static final String BINGO_OWNER_TAG = "shinobi_bingo_owner";

    public static final long CONTRACT_TIMEOUT_TICKS = 24000L; // 20 minutes
    public static final long INTEL_BONUS_TICKS = 6000L;       // +5 minutes
    public static final long COMPASS_COOLDOWN_TICKS = 40L;    // 2 seconds

    public static final int MIN_ANCHOR_DISTANCE = 180;
    public static final int MAX_ANCHOR_DISTANCE = 320;
    public static final int MIN_VILLAGE_SAFE_DISTANCE = 96;

    public static final double LAZY_SPAWN_RADIUS = 64.0D;
    public static final double GLOW_PROXIMITY_RADIUS = 40.0D;
    public static final double REWARD_SHARE_RADIUS = 64.0D;
    public static final float MIN_DAMAGE_CONTRIBUTION = 20.0F;

    private static final int TICK_INTERVAL = 10;

    private static int tickCounter = 0;
    private static boolean defenseHooksRegistered = false;

    private BingoHuntManager() {
    }

    public static void ensureDefenseHooksRegistered() {
        if (defenseHooksRegistered) {
            return;
        }
        defenseHooksRegistered = true;
        VillageDefenseManager.registerLeaderSpawnListener(BingoEncounterHelper::onDefenseLeaderSpawned);
        VillageDefenseManager.registerLeaderDefeatedListener(BingoEncounterHelper::onDefenseLeaderDefeated);
    }

    public enum CompassDirection {
        N("shinobi.bingo.dir.n"),
        NE("shinobi.bingo.dir.ne"),
        E("shinobi.bingo.dir.e"),
        SE("shinobi.bingo.dir.se"),
        S("shinobi.bingo.dir.s"),
        SW("shinobi.bingo.dir.sw"),
        W("shinobi.bingo.dir.w"),
        NW("shinobi.bingo.dir.nw");

        private final String translationKey;

        CompassDirection(String translationKey) {
            this.translationKey = translationKey;
        }

        public String getTranslationKey() {
            return this.translationKey;
        }
    }

    public enum DistanceBand {
        VERY_FAR("shinobi.bingo.dist.very_far"),
        FAR("shinobi.bingo.dist.far"),
        MEDIUM("shinobi.bingo.dist.medium"),
        CLOSE("shinobi.bingo.dist.close");

        private final String translationKey;

        DistanceBand(String translationKey) {
            this.translationKey = translationKey;
        }

        public String getTranslationKey() {
            return this.translationKey;
        }
    }

    public enum StartRejectReason {
        NONE,
        RANK_TOO_LOW,
        ALREADY_ACTIVE,
        NO_ELIGIBLE_TARGETS,
        TARGET_NOT_FOUND
    }

    public static final class ActiveHunt {
        public final UUID ownerId;
        public final BingoTargetDefinition target;
        public final ResourceKey<Level> dimension;
        public final BlockPos anchorPos;
        @Nullable
        public final ShinobiVillage sourceVillage;
        public final long startedAtTick;
        public long expiresAtTick;
        @Nullable
        public UUID spawnedEntityId;
        public final Map<UUID, Float> damageByPlayer = new HashMap<>();
        public long lastGlowTick = -1L;

        ActiveHunt(UUID ownerId, BingoTargetDefinition target, ResourceKey<Level> dimension,
                   BlockPos anchorPos, @Nullable ShinobiVillage sourceVillage, long startedAtTick) {
            this.ownerId = ownerId;
            this.target = target;
            this.dimension = dimension;
            this.anchorPos = anchorPos.immutable();
            this.sourceVillage = sourceVillage;
            this.startedAtTick = startedAtTick;
            this.expiresAtTick = startedAtTick + CONTRACT_TIMEOUT_TICKS;
        }

        public long getRemainingTicks(long currentGameTime) {
            return Math.max(0L, this.expiresAtTick - currentGameTime);
        }
    }

    // --- Pure Testable Rules (delegated) ---

    public static CompassDirection computeCompassDirection(double dx, double dz) {
        return BingoCompassHelper.computeCompassDirection(dx, dz);
    }

    public static DistanceBand computeDistanceBand(double distanceMeters) {
        return BingoCompassHelper.computeDistanceBand(distanceMeters);
    }

    public static boolean isAnchorDistanceValid(double horizontalDistance) {
        return BingoCompassHelper.isAnchorDistanceValid(horizontalDistance);
    }

    public static boolean isOutsideVillageSafeZones(double distanceToNearestVillage) {
        return BingoCompassHelper.isOutsideVillageSafeZones(distanceToNearestVillage);
    }

    public static boolean meetsContributionThreshold(float damageDealt, boolean isKiller) {
        return isKiller || damageDealt >= MIN_DAMAGE_CONTRIBUTION;
    }

    public static boolean isContractExpired(long expiresAtTick, long currentGameTime) {
        return currentGameTime >= expiresAtTick;
    }

    public static StartRejectReason checkStartEligibility(@Nullable NinjaRank rank,
                                                          boolean hasActiveContract,
                                                          int eligibleTargetCount) {
        if (rank == null || rank.getLevel() < NinjaRank.JONIN.getLevel()) {
            return StartRejectReason.RANK_TOO_LOW;
        }
        if (hasActiveContract) {
            return StartRejectReason.ALREADY_ACTIVE;
        }
        if (eligibleTargetCount <= 0) {
            return StartRejectReason.NO_ELIGIBLE_TARGETS;
        }
        return StartRejectReason.NONE;
    }

    public static boolean isCompassOnCooldown(long lastPulseTick, long currentGameTime) {
        return BingoCompassHelper.isCompassOnCooldown(lastPulseTick, currentGameTime);
    }

    public static boolean claimDefenseIntelForSession(String sessionKey) {
        return BingoHuntState.claimDefenseIntel(sessionKey);
    }

    public static boolean isBingoTarget(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        return BingoHuntState.containsTargetEntity(entity.getUUID())
                || entity.getPersistentData().getBooleanOr(BINGO_TARGET_TAG, false);
    }

    public static boolean hasActiveContract(@Nullable UUID playerId) {
        return BingoHuntState.hasActiveHunt(playerId);
    }

    @Nullable
    public static ActiveHunt getActiveHunt(@Nullable UUID playerId) {
        return BingoHuntState.getActiveHunt(playerId);
    }

    // --- Contract Lifecycle ---

    public static StartRejectReason tryStartContract(ServerPlayer player,
                                                     @Nullable ShinobiVillage sourceVillage,
                                                     @Nullable String forcedTargetId) {
        ensureDefenseHooksRegistered();
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        boolean alreadyActive = BingoHuntState.hasActiveHunt(player.getUUID());
        List<BingoTargetDefinition> eligible = BingoTargetDataManager.getEligibleTargets(rank);

        BingoTargetDefinition chosen;
        if (forcedTargetId != null && !forcedTargetId.isBlank()) {
            chosen = BingoTargetDataManager.get(forcedTargetId);
            if (chosen == null) {
                player.sendSystemMessage(Component.translatable("shinobi.bingo.error.target_not_found", forcedTargetId)
                        .withStyle(ChatFormatting.RED));
                return StartRejectReason.TARGET_NOT_FOUND;
            }
            if (alreadyActive) {
                player.sendSystemMessage(Component.translatable("shinobi.bingo.error.already_active")
                        .withStyle(ChatFormatting.YELLOW));
                return StartRejectReason.ALREADY_ACTIVE;
            }
        } else {
            StartRejectReason reject = checkStartEligibility(rank, alreadyActive, eligible.size());
            if (reject != StartRejectReason.NONE) {
                sendRejectMessage(player, reject);
                return reject;
            }
            RandomSource rng = player.getRandom();
            chosen = eligible.get(rng.nextInt(eligible.size()));
        }

        ServerLevel overworld = player.level().getServer() != null
                ? player.level().getServer().overworld()
                : player.level();
        BlockPos origin = player.level().dimension().equals(overworld.dimension())
                ? player.blockPosition()
                : overworld.getRespawnData().pos();
        BlockPos anchor = BingoCompassHelper.pickHuntAnchor(overworld, origin, player.getRandom());

        ShinobiVillage linkedVillage = resolveLinkedVillage(player, sourceVillage);
        ActiveHunt hunt = new ActiveHunt(
                player.getUUID(), chosen, overworld.dimension(), anchor, linkedVillage, overworld.getGameTime());
        BingoHuntState.putHunt(player.getUUID(), hunt);

        double dist = Math.hypot(anchor.getX() - origin.getX(), anchor.getZ() - origin.getZ());
        CompassDirection dir = computeCompassDirection(anchor.getX() - origin.getX(), anchor.getZ() - origin.getZ());
        DistanceBand band = computeDistanceBand(dist);

        player.sendSystemMessage(Component.translatable(
                "shinobi.bingo.contract_started",
                chosen.getDisplayNameComponent(),
                Component.translatable(dir.getTranslationKey()),
                Component.translatable(band.getTranslationKey())
        ).withStyle(ChatFormatting.GOLD));
        overworld.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 1.0F, 0.85F);
        return StartRejectReason.NONE;
    }

    @Nullable
    private static ShinobiVillage resolveLinkedVillage(ServerPlayer player, @Nullable ShinobiVillage explicitVillage) {
        ShinobiVillage candidate = explicitVillage;
        if (candidate == null) {
            candidate = VillageRegionHelper.findVillageAt(player.level(), player.blockPosition());
        }
        if (candidate == null) {
            return null;
        }
        VillageReputationTier tier = VillageReputationService.getTier(player, candidate);
        return tier.ordinal() >= VillageReputationTier.ALLY.ordinal() ? candidate : null;
    }

    private static void sendRejectMessage(ServerPlayer player, StartRejectReason reason) {
        switch (reason) {
            case RANK_TOO_LOW -> player.sendSystemMessage(
                    Component.translatable("shinobi.bingo.error.rank_too_low").withStyle(ChatFormatting.RED));
            case ALREADY_ACTIVE -> player.sendSystemMessage(
                    Component.translatable("shinobi.bingo.error.already_active").withStyle(ChatFormatting.YELLOW));
            case NO_ELIGIBLE_TARGETS -> player.sendSystemMessage(
                    Component.translatable("shinobi.bingo.error.no_targets").withStyle(ChatFormatting.RED));
            case TARGET_NOT_FOUND -> player.sendSystemMessage(
                    Component.translatable("shinobi.bingo.error.target_not_found", "?").withStyle(ChatFormatting.RED));
            case NONE -> { }
        }
    }

    // --- Compass & Status ---

    public static boolean triggerCompassPulse(ServerPlayer player) {
        return BingoCompassHelper.triggerCompassPulse(player);
    }

    public static void sendStatusMessage(ServerPlayer viewer, ActiveHunt hunt, long gameTime) {
        BingoCompassHelper.sendStatusMessage(viewer, hunt, gameTime);
    }

    // --- Combat Tracking & Victory ---

    public static void recordDamage(LivingEntity victim, UUID contributorPlayerId, float damageAmount) {
        BingoEncounterHelper.recordDamage(victim, contributorPlayerId, damageAmount);
    }

    public static void recordKill(LivingEntity victim, @Nullable UUID killerPlayerId) {
        BingoEncounterHelper.recordKill(victim, killerPlayerId);
    }

    // --- Periodic Tick ---

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (BingoHuntState.isEmpty() || ++tickCounter < TICK_INTERVAL) {
            return;
        }
        tickCounter = 0;
        BingoEncounterHelper.tickActiveHunts(event.getServer());
    }

    // --- Admin & Test Helpers ---

    public static boolean clearContract(@Nullable MinecraftServer server, UUID playerId) {
        ActiveHunt removed = BingoHuntState.clearPlayer(playerId);
        if (removed == null) {
            return false;
        }
        ServerLevel level = server != null ? server.getLevel(removed.dimension) : null;
        BingoEncounterHelper.discardSpawnedTarget(level, removed);
        return true;
    }

    public static boolean forceCompleteContract(ServerPlayer targetPlayer) {
        ActiveHunt hunt = BingoHuntState.removeHunt(targetPlayer.getUUID());
        if (hunt == null) {
            return false;
        }
        ServerLevel level = targetPlayer.level();
        MinecraftServer server = level.getServer();
        ServerLevel huntLevel = server != null ? server.getLevel(hunt.dimension) : level;
        BingoEncounterHelper.discardSpawnedTarget(huntLevel, hunt);
        BingoEncounterHelper.giveHuntReward(level, targetPlayer, hunt);
        return true;
    }

    // --- Logout & Server Stop Cleanup ---

    public static void onPlayerLoggedOut(ServerPlayer player) {
        if (player == null) {
            return;
        }
        clearContract(player.level().getServer(), player.getUUID());
    }

    public static void onServerStopping(@Nullable MinecraftServer server) {
        if (!BingoHuntState.isEmpty()) {
            for (ActiveHunt hunt : new ArrayList<>(BingoHuntState.activeHunts())) {
                ServerLevel level = server != null ? server.getLevel(hunt.dimension) : null;
                BingoEncounterHelper.discardSpawnedTarget(level, hunt);
            }
        }
        clearAll();
    }

    public static void clearAll() {
        BingoHuntState.clearAll();
        tickCounter = 0;
    }
}
