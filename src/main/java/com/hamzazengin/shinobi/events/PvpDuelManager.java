package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.squad.SquadFriendlyFireHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages non-lethal 1v1 PvP Arena Duels and multiplayer Genin -> Chunin Exam Duels.
 * Active duels temporarily override squad friendly fire.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class PvpDuelManager {

    private static final long CHALLENGE_TIMEOUT_TICKS = 1200L; // 60s
    private static final int CONSOLATION_XP = 40;
    public static final int ARENA_RING_INTERVAL_TICKS = 10;
    public static final int ARENA_RING_POINTS = 32;
    public static final double ARENA_WARN_MARGIN = 4.0D;

    public enum DuelType {
        SPARRING_1V1,
        CHUNIN_EXAM_PVP
    }

    public record PendingChallenge(UUID challengerId, UUID targetId, DuelType type, long expiresAtTick) {
        public boolean isExpired(long currentTick) {
            return currentTick >= expiresAtTick;
        }
    }

    public static final class ActiveDuel {
        public final UUID duelId;
        public final UUID playerA;
        public final UUID playerB;
        public final DuelType type;
        public final Vec3 centerPos;
        public final ResourceKey<Level> dimension;
        public final long fightStartsAtTick;
        public final long expiresAtTick;
        public int outOfBoundsTicksA = 0;
        public int outOfBoundsTicksB = 0;
        public int lastCountdownSecond = -1;

        public ActiveDuel(UUID duelId, UUID playerA, UUID playerB, DuelType type,
                          Vec3 centerPos, ResourceKey<Level> dimension,
                          long fightStartsAtTick, long expiresAtTick) {
            this.duelId = duelId;
            this.playerA = playerA;
            this.playerB = playerB;
            this.type = type;
            this.centerPos = centerPos;
            this.dimension = dimension;
            this.fightStartsAtTick = fightStartsAtTick;
            this.expiresAtTick = expiresAtTick;
        }

        public boolean contains(UUID id) {
            return playerA.equals(id) || playerB.equals(id);
        }

        public UUID opponentOf(UUID id) {
            return playerA.equals(id) ? playerB : playerA;
        }

        public boolean isInCountdown(long gameTime) {
            return gameTime < fightStartsAtTick;
        }
    }

    private static final Map<UUID, PendingChallenge> PENDING_BY_TARGET = new ConcurrentHashMap<>();
    private static final Map<UUID, ActiveDuel> ACTIVE_BY_ID = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> PLAYER_TO_DUEL = new ConcurrentHashMap<>();

    private PvpDuelManager() {
    }

    public static boolean isInDuel(@Nullable UUID playerId) {
        return playerId != null && PLAYER_TO_DUEL.containsKey(playerId);
    }

    public static boolean areInActiveDuel(@Nullable UUID a, @Nullable UUID b) {
        if (a == null || b == null || a.equals(b)) {
            return false;
        }
        UUID duelA = PLAYER_TO_DUEL.get(a);
        return duelA != null && duelA.equals(PLAYER_TO_DUEL.get(b));
    }

    public static boolean shouldEndNonLethal(float currentHealth, float incomingDamage) {
        return currentHealth - incomingDamage <= 1.0F;
    }

    public static boolean isOutsideArena(Vec3 playerPos, Vec3 centerPos, double radius) {
        double dx = playerPos.x - centerPos.x;
        double dz = playerPos.z - centerPos.z;
        return (dx * dx + dz * dz) > (radius * radius);
    }

    public static boolean isNearOrOutsideArena(Vec3 playerPos, Vec3 centerPos, double radius, double warnMargin) {
        double effectiveRadius = Math.max(0.0D, radius - Math.max(0.0D, warnMargin));
        double dx = playerPos.x - centerPos.x;
        double dz = playerPos.z - centerPos.z;
        return (dx * dx + dz * dz) >= (effectiveRadius * effectiveRadius);
    }

    public static double[][] computeArenaRingPoints(double centerX, double centerZ, double radius, int count) {
        int safeCount = Math.max(1, count);
        double[][] points = new double[safeCount][2];
        double step = (Math.PI * 2.0D) / safeCount;
        for (int i = 0; i < safeCount; i++) {
            double angle = i * step;
            points[i][0] = centerX + Math.cos(angle) * radius;
            points[i][1] = centerZ + Math.sin(angle) * radius;
        }
        return points;
    }

    public static boolean sendChallenge(ServerPlayer challenger, ServerPlayer target, DuelType type) {
        if (challenger == null || target == null) {
            return false;
        }
        if (!challenger.isAlive() || challenger.isSpectator() || !target.isAlive() || target.isSpectator()) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.invalid_state")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (challenger.getUUID().equals(target.getUUID())) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.cannot_self")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (isInDuel(challenger.getUUID()) || isInDuel(target.getUUID())) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.already_active")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseActiveAt(challenger.level(), challenger.blockPosition())
                || com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseActiveAt(target.level(), target.blockPosition())) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.blocked_defense")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!challenger.level().dimension().equals(target.level().dimension())) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.wrong_dimension")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (type == DuelType.CHUNIN_EXAM_PVP && !RankExamDuelManager.isEligibleForPvpChuninExam(challenger, target)) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.exam_not_eligible")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        long now = challenger.level().getGameTime();
        PENDING_BY_TARGET.put(target.getUUID(), new PendingChallenge(challenger.getUUID(), target.getUUID(), type, now + CHALLENGE_TIMEOUT_TICKS));

        String keyPrefix = type == DuelType.CHUNIN_EXAM_PVP ? "shinobi.duel.exam_challenge" : "shinobi.duel.challenge";
        challenger.sendSystemMessage(Component.translatable(keyPrefix + "_sent", target.getName())
                .withStyle(ChatFormatting.GREEN));
        target.sendSystemMessage(Component.translatable(keyPrefix + "_received", challenger.getName())
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static boolean acceptChallenge(ServerPlayer target) {
        if (target == null) {
            return false;
        }
        if (!target.isAlive() || target.isSpectator()) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.invalid_state")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        PendingChallenge challenge = PENDING_BY_TARGET.remove(target.getUUID());
        if (challenge == null || challenge.isExpired(target.level().getGameTime())) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.no_challenge")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        MinecraftServer server = target.level().getServer();
        ServerPlayer challenger = server.getPlayerList().getPlayer(challenge.challengerId());
        if (challenger == null || !challenger.isAlive() || challenger.isSpectator()
                || isInDuel(challenger.getUUID()) || isInDuel(target.getUUID())) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.no_challenge")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseActiveAt(challenger.level(), challenger.blockPosition())
                || com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseActiveAt(target.level(), target.blockPosition())) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.blocked_defense")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!challenger.level().dimension().equals(target.level().dimension())) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.wrong_dimension")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (challenge.type() == DuelType.CHUNIN_EXAM_PVP
                && !RankExamDuelManager.isEligibleForPvpChuninExam(challenger, target)) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.exam_not_eligible")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        long now = target.level().getGameTime();
        long fightStart = now + (ShinobiConfig.duelCountdownSeconds * 20L);
        long expires = fightStart + (ShinobiConfig.duelMaxDurationSeconds * 20L);
        Vec3 center = new Vec3(
                (challenger.getX() + target.getX()) * 0.5D,
                (challenger.getY() + target.getY()) * 0.5D,
                (challenger.getZ() + target.getZ()) * 0.5D
        );
        UUID duelId = UUID.randomUUID();
        ActiveDuel duel = new ActiveDuel(duelId, challenger.getUUID(), target.getUUID(),
                challenge.type(), center, target.level().dimension(), fightStart, expires);
        ACTIVE_BY_ID.put(duelId, duel);
        PLAYER_TO_DUEL.put(challenger.getUUID(), duelId);
        PLAYER_TO_DUEL.put(target.getUUID(), duelId);

        Component startMsg = Component.translatable("shinobi.duel.accepted", ShinobiConfig.duelCountdownSeconds)
                .withStyle(ChatFormatting.GOLD);
        challenger.sendSystemMessage(startMsg);
        target.sendSystemMessage(startMsg);
        return true;
    }

    public static boolean declineChallenge(ServerPlayer target) {
        if (target == null) {
            return false;
        }
        PendingChallenge removed = PENDING_BY_TARGET.remove(target.getUUID());
        if (removed == null) {
            target.sendSystemMessage(Component.translatable("shinobi.duel.no_challenge")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ServerPlayer challenger = target.level().getServer().getPlayerList().getPlayer(removed.challengerId());
        if (challenger != null) {
            challenger.sendSystemMessage(Component.translatable("shinobi.duel.declined", target.getName())
                    .withStyle(ChatFormatting.YELLOW));
        }
        return true;
    }

    public static boolean forfeit(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        UUID duelId = PLAYER_TO_DUEL.get(player.getUUID());
        if (duelId == null) {
            player.sendSystemMessage(Component.translatable("shinobi.duel.not_in_duel")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ActiveDuel duel = ACTIVE_BY_ID.get(duelId);
        if (duel != null) {
            endDuel(player.level().getServer(), duel, duel.opponentOf(player.getUUID()), player.getUUID(), false);
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event == null || event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer victim)) {
            return;
        }
        UUID duelId = PLAYER_TO_DUEL.get(victim.getUUID());
        if (duelId == null) {
            return;
        }
        ActiveDuel duel = ACTIVE_BY_ID.get(duelId);
        if (duel == null) {
            return;
        }
        UUID attackerOwner = SquadFriendlyFireHandler.resolveOwnerPlayerUuid(event.getSource().getEntity());
        if (attackerOwner == null) {
            attackerOwner = SquadFriendlyFireHandler.resolveOwnerPlayerUuid(event.getSource().getDirectEntity());
        }
        if (!duel.contains(attackerOwner)) {
            return;
        }
        long gameTime = victim.level().getGameTime();
        if (duel.isInCountdown(gameTime)) {
            event.setCanceled(true);
            return;
        }
        if (shouldEndNonLethal(victim.getHealth(), event.getAmount())) {
            event.setCanceled(true);
            UUID winnerId = duel.opponentOf(victim.getUUID());
            endDuel(victim.level().getServer(), duel, winnerId, victim.getUUID(), false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PENDING_BY_TARGET.remove(player.getUUID());
        UUID duelId = PLAYER_TO_DUEL.get(player.getUUID());
        if (duelId != null) {
            ActiveDuel duel = ACTIVE_BY_ID.get(duelId);
            if (duel != null) {
                endDuel(player.level().getServer(), duel, duel.opponentOf(player.getUUID()), player.getUUID(), false);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_BY_ID.isEmpty() && PENDING_BY_TARGET.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long gameTime = server.overworld().getGameTime();

        PENDING_BY_TARGET.entrySet().removeIf(e -> e.getValue().isExpired(gameTime));

        double arenaRadius = ShinobiConfig.duelArenaRadius;
        int graceLimitTicks = ShinobiConfig.duelOutOfBoundsGraceSeconds * 20;

        Iterator<ActiveDuel> it = ACTIVE_BY_ID.values().iterator();
        while (it.hasNext()) {
            ActiveDuel duel = it.next();
            ServerPlayer a = server.getPlayerList().getPlayer(duel.playerA);
            ServerPlayer b = server.getPlayerList().getPlayer(duel.playerB);
            if (a == null || b == null) {
                UUID winner = a != null ? duel.playerA : duel.playerB;
                UUID loser = a != null ? duel.playerB : duel.playerA;
                endDuel(server, duel, winner, loser, false);
                continue;
            }
            long levelTime = a.level().getGameTime();
            if (duel.isInCountdown(levelTime)) {
                int secLeft = (int) Math.ceil((duel.fightStartsAtTick - levelTime) / 20.0D);
                if (secLeft != duel.lastCountdownSecond && secLeft > 0) {
                    duel.lastCountdownSecond = secLeft;
                    Component cd = Component.translatable("shinobi.duel.countdown", secLeft).withStyle(ChatFormatting.YELLOW);
                    a.sendOverlayMessage(cd);
                    b.sendOverlayMessage(cd);
                    a.level().playSound(null, a.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1.0F);
                    b.level().playSound(null, b.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1.0F);
                }
                continue;
            }
            if (duel.lastCountdownSecond != 0) {
                duel.lastCountdownSecond = 0;
                Component go = Component.translatable("shinobi.duel.fight").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                a.sendOverlayMessage(go);
                b.sendOverlayMessage(go);
                a.level().playSound(null, a.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0F, 1.8F);
                b.level().playSound(null, b.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0F, 1.8F);
            }

            if (levelTime >= duel.expiresAtTick) {
                float pctA = a.getHealth() / Math.max(1.0F, a.getMaxHealth());
                float pctB = b.getHealth() / Math.max(1.0F, b.getMaxHealth());
                if (Math.abs(pctA - pctB) < 0.001F) {
                    endDuel(server, duel, duel.playerA, duel.playerB, true);
                } else if (pctA > pctB) {
                    endDuel(server, duel, duel.playerA, duel.playerB, false);
                } else {
                    endDuel(server, duel, duel.playerB, duel.playerA, false);
                }
                continue;
            }

            if (!a.level().dimension().equals(duel.dimension) || isOutsideArena(a.position(), duel.centerPos, arenaRadius)) {
                duel.outOfBoundsTicksA++;
                if (duel.outOfBoundsTicksA % 20 == 0) {
                    a.sendOverlayMessage(Component.translatable("shinobi.duel.out_of_bounds").withStyle(ChatFormatting.RED));
                }
                if (duel.outOfBoundsTicksA >= graceLimitTicks) {
                    endDuel(server, duel, duel.playerB, duel.playerA, false);
                    continue;
                }
            } else {
                duel.outOfBoundsTicksA = 0;
            }

            if (!b.level().dimension().equals(duel.dimension) || isOutsideArena(b.position(), duel.centerPos, arenaRadius)) {
                duel.outOfBoundsTicksB++;
                if (duel.outOfBoundsTicksB % 20 == 0) {
                    b.sendOverlayMessage(Component.translatable("shinobi.duel.out_of_bounds").withStyle(ChatFormatting.RED));
                }
                if (duel.outOfBoundsTicksB >= graceLimitTicks) {
                    endDuel(server, duel, duel.playerA, duel.playerB, false);
                }
            } else {
                duel.outOfBoundsTicksB = 0;
            }

            if (levelTime % ARENA_RING_INTERVAL_TICKS == 0) {
                spawnArenaRingForPlayer(a, duel, arenaRadius);
                spawnArenaRingForPlayer(b, duel, arenaRadius);
            }
        }
    }

    private static void spawnArenaRingForPlayer(ServerPlayer viewer, ActiveDuel duel, double radius) {
        if (viewer == null || viewer.connection == null) {
            return;
        }
        boolean warn = !viewer.level().dimension().equals(duel.dimension)
                || isNearOrOutsideArena(viewer.position(), duel.centerPos, radius, ARENA_WARN_MARGIN);
        DustParticleOptions particle = warn
                ? new DustParticleOptions(0xEF4444, 1.3F)
                : new DustParticleOptions(0xFACC15, 1.1F);
        double[][] points = computeArenaRingPoints(duel.centerPos.x, duel.centerPos.z, radius, ARENA_RING_POINTS);
        double py = viewer.getY() + 0.35D;
        for (double[] pt : points) {
            viewer.connection.send(new ClientboundLevelParticlesPacket(
                    particle, false, false, pt[0], py, pt[1], 0.0F, 0.05F, 0.0F, 0.0F, 1));
        }
    }

    private static void endDuel(MinecraftServer server, ActiveDuel duel, UUID winnerId, UUID loserId, boolean draw) {
        if (ACTIVE_BY_ID.remove(duel.duelId) == null) {
            return;
        }
        PLAYER_TO_DUEL.remove(duel.playerA, duel.duelId);
        PLAYER_TO_DUEL.remove(duel.playerB, duel.duelId);

        ServerPlayer winner = server.getPlayerList().getPlayer(winnerId);
        ServerPlayer loser = server.getPlayerList().getPlayer(loserId);

        restoreAfterDuel(winner);
        restoreAfterDuel(loser);

        if (draw) {
            Component drawMsg = Component.translatable("shinobi.duel.draw").withStyle(ChatFormatting.YELLOW);
            if (winner != null) winner.sendSystemMessage(drawMsg);
            if (loser != null) loser.sendSystemMessage(drawMsg);
            return;
        }

        if (winner != null && loser != null) {
            Component msg = Component.translatable("shinobi.duel.winner", winner.getName(), loser.getName())
                    .withStyle(ChatFormatting.GOLD);
            winner.sendSystemMessage(msg);
            loser.sendSystemMessage(msg);
        }

        if (duel.type == DuelType.CHUNIN_EXAM_PVP) {
            if (winner != null) {
                NinjaData winnerData = winner.getData(NinjaCapabilityHandler.NINJA_DATA);
                if (NinjaRank.fromString(winnerData.getRank()) == NinjaRank.GENIN) {
                    ServerRankUpPacket.promotePlayer(winner, winnerData);
                }
                if (winner.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, winner.getX(), winner.getY() + 1.0, winner.getZ(), 24, 0.5, 0.8, 0.5, 0.15);
                }
            }
            if (loser != null) {
                NinjaData loserData = loser.getData(NinjaCapabilityHandler.NINJA_DATA);
                loserData.addChakraExp(CONSOLATION_XP);
                loserData.addStaminaExp(CONSOLATION_XP);
            }
        }
    }

    private static void restoreAfterDuel(@Nullable ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.setHealth(Math.max(player.getHealth(), player.getMaxHealth() * 0.5F));
        player.removeAllEffects();
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.setChakra(data.getMaxChakra());
        data.setStamina(data.getMaxStamina());
    }

    /**
     * Safely ends all active duels and clears pending challenges before the world is saved on shutdown.
     * Restores online participants' health (min 50%), chakra, stamina, and removes temporary duel effects.
     */
    public static void onServerStopping(@Nullable MinecraftServer server) {
        PENDING_BY_TARGET.clear();
        java.util.List<ActiveDuel> snapshot = new java.util.ArrayList<>(ACTIVE_BY_ID.values());
        ACTIVE_BY_ID.clear();
        PLAYER_TO_DUEL.clear();
        if (server == null || server.getPlayerList() == null) {
            return;
        }
        for (ActiveDuel duel : snapshot) {
            restoreAfterDuel(server.getPlayerList().getPlayer(duel.playerA));
            restoreAfterDuel(server.getPlayerList().getPlayer(duel.playerB));
        }
    }

    public static int getActiveDuelCount() {
        return ACTIVE_BY_ID.size();
    }

    public static int getPendingChallengeCount() {
        return PENDING_BY_TARGET.size();
    }

    public static void clearForTesting() {
        PENDING_BY_TARGET.clear();
        ACTIVE_BY_ID.clear();
        PLAYER_TO_DUEL.clear();
    }
}
