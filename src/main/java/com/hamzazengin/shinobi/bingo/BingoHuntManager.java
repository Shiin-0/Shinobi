package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.squad.SharedMissionHelper;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadManager;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageDefenseManager;
import com.hamzazengin.shinobi.village.VillageRegionHelper;
import com.hamzazengin.shinobi.village.VillageReputationService;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative Active Bingo Hunt manager (v1.5 Phase 1).
 * Handles JONIN+ S-Rank hunt contracts, TPS-friendly lazy proximity spawning,
 * 8-direction compass pulses, anti-AFK + squad reward sharing, Wave 3 village
 * defense intelligence hooks, timeouts, and clean shutdown/logout disposal.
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
    private static final int SPAWN_GLOW_TICKS = 100;
    private static final int PROXIMITY_GLOW_TICKS = 60;

    private static final Map<UUID, ActiveHunt> ACTIVE_HUNTS = new HashMap<>();
    private static final Map<UUID, UUID> TARGET_ENTITY_TO_OWNER = new HashMap<>();
    private static final Map<UUID, Long> COMPASS_COOLDOWNS = new HashMap<>();
    private static final Set<String> INTEL_AWARDED_SESSIONS = new HashSet<>();

    private static int tickCounter = 0;
    private static boolean defenseHooksRegistered = false;

    private BingoHuntManager() {
    }

    public static void ensureDefenseHooksRegistered() {
        if (defenseHooksRegistered) {
            return;
        }
        defenseHooksRegistered = true;
        VillageDefenseManager.registerLeaderSpawnListener(BingoHuntManager::onDefenseLeaderSpawned);
        VillageDefenseManager.registerLeaderDefeatedListener(BingoHuntManager::onDefenseLeaderDefeated);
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

    // --- Pure Testable Rules ---

    /**
     * Maps horizontal offset (dx = east+, dz = south+) to an 8-point compass direction.
     */
    public static CompassDirection computeCompassDirection(double dx, double dz) {
        if (Math.abs(dx) < 1.0E-6 && Math.abs(dz) < 1.0E-6) {
            return CompassDirection.N;
        }
        // In Minecraft: -Z is North (0°), +X is East (90°), +Z is South (180°), -X is West (270°).
        double angleDeg = Math.toDegrees(Math.atan2(dx, -dz));
        if (angleDeg < 0.0D) {
            angleDeg += 360.0D;
        }
        int sector = (int) Math.floor((angleDeg + 22.5D) / 45.0D) % 8;
        return CompassDirection.values()[sector];
    }

    public static DistanceBand computeDistanceBand(double distanceMeters) {
        if (distanceMeters < 48.0D) {
            return DistanceBand.CLOSE;
        }
        if (distanceMeters < 150.0D) {
            return DistanceBand.MEDIUM;
        }
        if (distanceMeters <= 300.0D) {
            return DistanceBand.FAR;
        }
        return DistanceBand.VERY_FAR;
    }

    public static boolean isAnchorDistanceValid(double horizontalDistance) {
        return horizontalDistance >= MIN_ANCHOR_DISTANCE && horizontalDistance <= MAX_ANCHOR_DISTANCE;
    }

    public static boolean isOutsideVillageSafeZones(double distanceToNearestVillage) {
        return distanceToNearestVillage >= MIN_VILLAGE_SAFE_DISTANCE;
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
        return lastPulseTick >= 0L && (currentGameTime - lastPulseTick) < COMPASS_COOLDOWN_TICKS;
    }

    /**
     * Marks a defense session key as having received Bingo intel; returns true only once per session key.
     */
    public static boolean claimDefenseIntelForSession(String sessionKey) {
        if (sessionKey == null || sessionKey.isBlank()) {
            return false;
        }
        return INTEL_AWARDED_SESSIONS.add(sessionKey);
    }

    public static boolean isBingoTarget(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        return TARGET_ENTITY_TO_OWNER.containsKey(entity.getUUID())
                || entity.getPersistentData().getBooleanOr(BINGO_TARGET_TAG, false);
    }

    public static boolean hasActiveContract(@Nullable UUID playerId) {
        return playerId != null && ACTIVE_HUNTS.containsKey(playerId);
    }

    @Nullable
    public static ActiveHunt getActiveHunt(@Nullable UUID playerId) {
        return playerId != null ? ACTIVE_HUNTS.get(playerId) : null;
    }

    // --- Contract Lifecycle ---

    public static StartRejectReason tryStartContract(ServerPlayer player,
                                                     @Nullable ShinobiVillage sourceVillage,
                                                     @Nullable String forcedTargetId) {
        ensureDefenseHooksRegistered();
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        boolean alreadyActive = ACTIVE_HUNTS.containsKey(player.getUUID());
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
        BlockPos anchor = pickHuntAnchor(overworld, origin, player.getRandom());

        ShinobiVillage linkedVillage = resolveLinkedVillage(player, sourceVillage);
        ActiveHunt hunt = new ActiveHunt(
                player.getUUID(), chosen, overworld.dimension(), anchor, linkedVillage, overworld.getGameTime());
        ACTIVE_HUNTS.put(player.getUUID(), hunt);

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

    /**
     * Picks an Overworld (x, z) anchor 180-320 blocks away from origin without force-loading chunks.
     * Avoids known village safe zones (>= 96 blocks buffer).
     */
    private static BlockPos pickHuntAnchor(ServerLevel level, BlockPos origin, RandomSource rng) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0D;
            int distance = MIN_ANCHOR_DISTANCE + rng.nextInt(MAX_ANCHOR_DISTANCE - MIN_ANCHOR_DISTANCE + 1);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos probe = new BlockPos(x, origin.getY(), z);
            if (VillageRegionHelper.findVillageAtOrWithinBuffer(level, probe, MIN_VILLAGE_SAFE_DISTANCE) == null) {
                return probe;
            }
        }
        double fallbackAngle = rng.nextDouble() * Math.PI * 2.0D;
        int x = origin.getX() + (int) Math.round(Math.cos(fallbackAngle) * MIN_ANCHOR_DISTANCE);
        int z = origin.getZ() + (int) Math.round(Math.sin(fallbackAngle) * MIN_ANCHOR_DISTANCE);
        return new BlockPos(x, origin.getY(), z);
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

    // --- Compass Pulse ---

    public static boolean triggerCompassPulse(ServerPlayer player) {
        ActiveHunt hunt = ACTIVE_HUNTS.get(player.getUUID());
        if (hunt == null) {
            return false;
        }
        ServerLevel level = player.level();
        long now = level.getGameTime();
        long last = COMPASS_COOLDOWNS.getOrDefault(player.getUUID(), -COMPASS_COOLDOWN_TICKS);
        if (isCompassOnCooldown(last, now)) {
            return true;
        }
        COMPASS_COOLDOWNS.put(player.getUUID(), now);

        BlockPos targetPos = hunt.anchorPos;
        if (hunt.spawnedEntityId != null) {
            MinecraftServer server = level.getServer();
            ServerLevel huntLevel = server != null ? server.getLevel(hunt.dimension) : level;
            Entity entity = huntLevel != null ? huntLevel.getEntity(hunt.spawnedEntityId) : null;
            if (entity != null && entity.isAlive()) {
                targetPos = entity.blockPosition();
            }
        }

        double dx = targetPos.getX() - player.getX();
        double dz = targetPos.getZ() - player.getZ();
        double dist = Math.hypot(dx, dz);
        CompassDirection dir = computeCompassDirection(dx, dz);
        DistanceBand band = computeDistanceBand(dist);

        long remTicks = hunt.getRemainingTicks(now);
        long remSeconds = (remTicks + 19L) / 20L;
        String timeStr = String.format("%d:%02d", remSeconds / 60L, remSeconds % 60L);

        player.sendOverlayMessage(Component.translatable(
                "shinobi.bingo.compass.pulse",
                hunt.target.getDisplayNameComponent(),
                Component.translatable(dir.getTranslationKey()),
                Component.translatable(band.getTranslationKey()),
                timeStr
        ).withStyle(ChatFormatting.GOLD));

        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.55F, 1.35F);

        if (dist > 1.0D) {
            double nx = dx / dist;
            double nz = dz / dist;
            for (int i = 1; i <= 5; i++) {
                double px = player.getX() + nx * (i * 0.8D);
                double py = player.getY() + 1.15D;
                double pz = player.getZ() + nz * (i * 0.8D);
                level.sendParticles(ParticleTypes.FLAME, px, py, pz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        return true;
    }

    public static void sendStatusMessage(ServerPlayer viewer, ActiveHunt hunt, long gameTime) {
        long remSeconds = (hunt.getRemainingTicks(gameTime) + 19L) / 20L;
        String timeStr = String.format("%d:%02d", remSeconds / 60L, remSeconds % 60L);
        String spawnedKey = hunt.spawnedEntityId != null ? "shinobi.bingo.status.spawned" : "shinobi.bingo.status.tracking";
        viewer.sendSystemMessage(Component.translatable(
                "shinobi.bingo.status.summary",
                hunt.target.getDisplayNameComponent(),
                Component.translatable(spawnedKey),
                hunt.anchorPos.getX(),
                hunt.anchorPos.getZ(),
                timeStr
        ).withStyle(ChatFormatting.AQUA));
    }

    // --- Combat Tracking & Victory ---

    public static void recordDamage(LivingEntity victim, UUID contributorPlayerId, float damageAmount) {
        if (victim == null || contributorPlayerId == null || damageAmount <= 0.0F) {
            return;
        }
        UUID ownerId = TARGET_ENTITY_TO_OWNER.get(victim.getUUID());
        ActiveHunt hunt = ownerId != null ? ACTIVE_HUNTS.get(ownerId) : null;
        if (hunt == null) {
            return;
        }
        hunt.damageByPlayer.merge(contributorPlayerId, damageAmount, Float::sum);
    }

    public static void recordKill(LivingEntity victim, @Nullable UUID killerPlayerId) {
        if (victim == null) {
            return;
        }
        UUID ownerId = TARGET_ENTITY_TO_OWNER.remove(victim.getUUID());
        if (ownerId == null) {
            return;
        }
        ActiveHunt hunt = ACTIVE_HUNTS.remove(ownerId);
        if (hunt == null) {
            return;
        }
        if (victim.level() instanceof ServerLevel level) {
            awardVictory(level, hunt, victim.blockPosition(), killerPlayerId);
        }
    }

    private static void awardVictory(ServerLevel level, ActiveHunt hunt, BlockPos deathPos, @Nullable UUID killerPlayerId) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        List<ServerPlayer> candidates = collectEligibleSquadParticipants(server, hunt.ownerId, level, deathPos);
        int rewardedCount = 0;

        for (ServerPlayer participant : candidates) {
            float dmg = hunt.damageByPlayer.getOrDefault(participant.getUUID(), 0.0F);
            boolean isKiller = participant.getUUID().equals(killerPlayerId);
            if (!meetsContributionThreshold(dmg, isKiller)) {
                continue;
            }
            giveHuntReward(level, participant, hunt);
            rewardedCount++;
        }

        // Guarantee the killer gets rewards if somehow not in owner's squad (e.g., admin complete)
        if (rewardedCount == 0 && killerPlayerId != null) {
            ServerPlayer killer = server.getPlayerList().getPlayer(killerPlayerId);
            if (killer != null && killer.isAlive()) {
                giveHuntReward(level, killer, hunt);
            }
        }
    }

    private static List<ServerPlayer> collectEligibleSquadParticipants(MinecraftServer server,
                                                                       UUID ownerId,
                                                                       ServerLevel level,
                                                                       BlockPos centerPos) {
        List<ServerPlayer> list = new ArrayList<>();
        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
        double maxDistSqr = REWARD_SHARE_RADIUS * REWARD_SHARE_RADIUS;

        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && owner.blockPosition().distSqr(centerPos) <= maxDistSqr) {
            list.add(owner);
        }
        Squad squad = SquadManager.getSquadForPlayer(ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.getUUID().equals(ownerId) || !member.isAlive()) {
                    continue;
                }
                if (SharedMissionHelper.isWithinShareRange(
                        member.level().dimension().equals(level.dimension()),
                        member.blockPosition().distSqr(centerPos),
                        REWARD_SHARE_RADIUS)) {
                    list.add(member);
                }
            }
        }
        return list;
    }

    private static void giveHuntReward(ServerLevel level, ServerPlayer player, ActiveHunt hunt) {
        BingoTargetDefinition def = hunt.target;
        giveItemOrDrop(player, new ItemStack(ShinobiItems.CRIMSON_SEAL_FRAGMENT.get(), def.sealFragmentCount()));
        if (def.emeraldReward() > 0) {
            giveItemOrDrop(player, new ItemStack(Items.EMERALD, def.emeraldReward()));
        }
        if (def.xpReward() > 0) {
            player.giveExperiencePoints(def.xpReward());
        }

        int repAwarded = 0;
        if (hunt.sourceVillage != null && def.reputationReward() > 0) {
            VillageReputationService.modifyReputation(player, hunt.sourceVillage, def.reputationReward(), true);
            repAwarded = def.reputationReward();
        }

        if (repAwarded > 0 && hunt.sourceVillage != null) {
            player.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.victory_village",
                    def.getDisplayNameComponent(),
                    def.sealFragmentCount(),
                    def.xpReward(),
                    repAwarded,
                    Component.translatable(hunt.sourceVillage.getTranslationKey())
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.victory",
                    def.getDisplayNameComponent(),
                    def.sealFragmentCount(),
                    def.xpReward()
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.85F, 1.0F);
    }

    private static void giveItemOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(player.level(), stack);
        }
    }

    // --- Village Defense Wave 3 Hooks ---

    private static void onDefenseLeaderSpawned(ServerLevel level, ShinobiVillage village,
                                               LivingEntity leader, boolean elite) {
        if (ACTIVE_HUNTS.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        for (ActiveHunt hunt : ACTIVE_HUNTS.values()) {
            ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
            if (owner != null && owner.level().dimension().equals(level.dimension())
                    && owner.distanceToSqr(leader) <= REWARD_SHARE_RADIUS * REWARD_SHARE_RADIUS) {
                owner.sendSystemMessage(Component.translatable("shinobi.bingo.defense_leader_hint")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    private static void onDefenseLeaderDefeated(ServerLevel level, ShinobiVillage village,
                                                LivingEntity leader, boolean elite,
                                                Map<UUID, Float> damageByPlayer,
                                                @Nullable UUID killerPlayerId) {
        if (ACTIVE_HUNTS.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        String sessionKey = village.getId() + ":" + leader.getUUID();
        if (!claimDefenseIntelForSession(sessionKey)) {
            return;
        }
        for (Map.Entry<UUID, Float> entry : damageByPlayer.entrySet()) {
            UUID playerId = entry.getKey();
            ActiveHunt hunt = ACTIVE_HUNTS.get(playerId);
            if (hunt == null) {
                continue;
            }
            boolean isKiller = playerId.equals(killerPlayerId);
            if (!meetsContributionThreshold(entry.getValue(), isKiller)) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || !player.isAlive()) {
                continue;
            }
            hunt.expiresAtTick += INTEL_BONUS_TICKS;
            giveItemOrDrop(player, new ItemStack(ShinobiItems.CRIMSON_SEAL_FRAGMENT.get(), 1));
            player.sendSystemMessage(Component.translatable("shinobi.bingo.defense_intel_reward", 5)
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
    }

    // --- Periodic Tick & Lazy Proximity Spawn ---

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_HUNTS.isEmpty() || ++tickCounter < TICK_INTERVAL) {
            return;
        }
        tickCounter = 0;

        MinecraftServer server = event.getServer();
        List<UUID> toRemove = new ArrayList<>();

        for (ActiveHunt hunt : ACTIVE_HUNTS.values()) {
            ServerLevel level = server.getLevel(hunt.dimension);
            if (level == null) {
                toRemove.add(hunt.ownerId);
                continue;
            }
            long now = level.getGameTime();
            if (isContractExpired(hunt.expiresAtTick, now)) {
                discardSpawnedTarget(level, hunt);
                ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
                if (owner != null) {
                    owner.sendSystemMessage(Component.translatable(
                            "shinobi.bingo.timeout", hunt.target.getDisplayNameComponent())
                            .withStyle(ChatFormatting.RED));
                }
                toRemove.add(hunt.ownerId);
                continue;
            }

            if (hunt.spawnedEntityId == null) {
                if (isAnyHunterNearAnchor(server, hunt, level) && level.isLoaded(hunt.anchorPos)) {
                    spawnTargetEntity(level, server, hunt, now);
                }
            } else {
                Entity entity = level.getEntity(hunt.spawnedEntityId);
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    if (now - hunt.lastGlowTick >= PROXIMITY_GLOW_TICKS
                            && isAnyHunterNearEntity(server, hunt, level, living, GLOW_PROXIMITY_RADIUS)) {
                        living.addEffect(new MobEffectInstance(MobEffects.GLOWING, PROXIMITY_GLOW_TICKS, 0, false, false));
                        hunt.lastGlowTick = now;
                    }
                }
            }
        }

        for (UUID ownerId : toRemove) {
            ActiveHunt removed = ACTIVE_HUNTS.remove(ownerId);
            if (removed != null && removed.spawnedEntityId != null) {
                TARGET_ENTITY_TO_OWNER.remove(removed.spawnedEntityId);
            }
        }
    }

    private static boolean isAnyHunterNearAnchor(MinecraftServer server, ActiveHunt hunt, ServerLevel level) {
        double maxSqr = LAZY_SPAWN_RADIUS * LAZY_SPAWN_RADIUS;
        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && horizontalDistSqr(owner.blockPosition(), hunt.anchorPos) <= maxSqr) {
            return true;
        }
        Squad squad = SquadManager.getSquadForPlayer(hunt.ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.isAlive()
                        && member.level().dimension().equals(level.dimension())
                        && horizontalDistSqr(member.blockPosition(), hunt.anchorPos) <= maxSqr) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isAnyHunterNearEntity(MinecraftServer server, ActiveHunt hunt,
                                                   ServerLevel level, LivingEntity entity, double radius) {
        double maxSqr = radius * radius;
        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && owner.distanceToSqr(entity) <= maxSqr) {
            return true;
        }
        Squad squad = SquadManager.getSquadForPlayer(hunt.ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.isAlive()
                        && member.level().dimension().equals(level.dimension())
                        && member.distanceToSqr(entity) <= maxSqr) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double horizontalDistSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static void spawnTargetEntity(ServerLevel level, MinecraftServer server, ActiveHunt hunt, long now) {
        int x = hunt.anchorPos.getX();
        int z = hunt.anchorPos.getZ();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawnPos = new BlockPos(x, Math.max(level.getMinY() + 2, y), z);

        Mob mob;
        if (hunt.target.entityArchetype() == BingoTargetDefinition.EntityArchetype.AKATSUKI_VANGUARD) {
            AkatsukiNinjaEntity akatsuki = ShinobiEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.EVENT);
            mob = akatsuki;
        } else {
            RogueNinjaEntity rogue = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
            mob = rogue;
        }
        if (mob == null) {
            return;
        }

        mob.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        mob.setPersistenceRequired();
        var maxHpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(hunt.target.maxHealth());
            mob.setHealth((float) hunt.target.maxHealth());
        }
        var armorAttr = mob.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(hunt.target.armor());
        }

        Component wantedName = Component.literal("[S-Rank] ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                .append(hunt.target.getDisplayNameComponent().copy().withStyle(ChatFormatting.GOLD));
        mob.setCustomName(wantedName);
        mob.setCustomNameVisible(true);
        mob.getPersistentData().putBoolean(BINGO_TARGET_TAG, true);
        mob.getPersistentData().putString(BINGO_OWNER_TAG, hunt.ownerId.toString());
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPAWN_GLOW_TICKS, 0, false, false));

        if (mob instanceof RogueNinjaEntity rogue) {
            rogue.setBingoProfile(new BingoBookProfile(
                    BingoBookProfile.RankTier.S,
                    hunt.target.id(),
                    hunt.target.element(),
                    hunt.target.maxHealth(),
                    BingoBookProfile.buildJutsuProfile(BingoBookProfile.RankTier.S, hunt.target.element())
            ));
        }

        level.addFreshEntity(mob);
        hunt.spawnedEntityId = mob.getUUID();
        hunt.lastGlowTick = now;
        TARGET_ENTITY_TO_OWNER.put(mob.getUUID(), hunt.ownerId);

        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.target_spotted", hunt.target.getDisplayNameComponent())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            level.playSound(null, owner.blockPosition(), SoundEvents.RAID_HORN.value(),
                    SoundSource.HOSTILE, 0.85F, 1.1F);
        }
    }

    private static void discardSpawnedTarget(@Nullable ServerLevel level, ActiveHunt hunt) {
        if (hunt.spawnedEntityId == null) {
            return;
        }
        UUID entityId = hunt.spawnedEntityId;
        hunt.spawnedEntityId = null;
        TARGET_ENTITY_TO_OWNER.remove(entityId);
        if (level != null) {
            Entity entity = level.getEntity(entityId);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    // --- Admin Helpers ---

    public static boolean clearContract(@Nullable MinecraftServer server, UUID playerId) {
        ActiveHunt removed = ACTIVE_HUNTS.remove(playerId);
        COMPASS_COOLDOWNS.remove(playerId);
        if (removed == null) {
            return false;
        }
        ServerLevel level = server != null ? server.getLevel(removed.dimension) : null;
        discardSpawnedTarget(level, removed);
        return true;
    }

    public static boolean forceCompleteContract(ServerPlayer targetPlayer) {
        ActiveHunt hunt = ACTIVE_HUNTS.remove(targetPlayer.getUUID());
        if (hunt == null) {
            return false;
        }
        ServerLevel level = targetPlayer.level();
        MinecraftServer server = level.getServer();
        ServerLevel huntLevel = server != null ? server.getLevel(hunt.dimension) : level;
        discardSpawnedTarget(huntLevel, hunt);
        giveHuntReward(level, targetPlayer, hunt);
        return true;
    }

    // --- Logout & Server Stop Cleanup ---

    public static void onPlayerLoggedOut(ServerPlayer player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        clearContract(server, player.getUUID());
    }

    public static void onServerStopping(@Nullable MinecraftServer server) {
        for (ActiveHunt hunt : new ArrayList<>(ACTIVE_HUNTS.values())) {
            ServerLevel level = server != null ? server.getLevel(hunt.dimension) : null;
            discardSpawnedTarget(level, hunt);
        }
        clearAll();
    }

    public static void clearAll() {
        ACTIVE_HUNTS.clear();
        TARGET_ENTITY_TO_OWNER.clear();
        COMPASS_COOLDOWNS.clear();
        INTEL_AWARDED_SESSIONS.clear();
        tickCounter = 0;
    }
}
