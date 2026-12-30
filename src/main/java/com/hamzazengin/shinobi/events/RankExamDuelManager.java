package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages promotion exam duels:
 * <ul>
 *   <li>Genin &rarr; Ch&#363;nin: 1 Ch&#363;nin Champion</li>
 *   <li>Ch&#363;nin &rarr; J&#333;nin: 1 Ch&#363;nin Champion + 2 Rogue Ninjas</li>
 *   <li>J&#333;nin &rarr; ANBU: 2 Akatsuki Ninjas</li>
 *   <li>ANBU &rarr; Kage: 2 Akatsuki Ninjas</li>
 * </ul>
 * Academy &rarr; Genin remains an instant promotion without an exam duel.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class RankExamDuelManager {

    public static final int EXAM_TIME_LIMIT_TICKS = 6000; // 5 minutes

    public record ExamWave(int chuninChampions, int rogueNinjas, int akatsukiNinjas) {
        public int totalCount() {
            return chuninChampions + rogueNinjas + akatsukiNinjas;
        }
    }

    private static final class ActiveDuel {
        final UUID playerId;
        final NinjaRank targetRank;
        final long expiresAtTick;
        final Set<UUID> remainingOpponents = ConcurrentHashMap.newKeySet();

        ActiveDuel(UUID playerId, NinjaRank targetRank, long expiresAtTick) {
            this.playerId = playerId;
            this.targetRank = targetRank;
            this.expiresAtTick = expiresAtTick;
        }
    }

    private static final Map<UUID, ActiveDuel> ACTIVE_DUELS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> OPPONENT_TO_PLAYER = new ConcurrentHashMap<>();

    public static boolean requiresExamDuel(NinjaRank currentRank) {
        return currentRank == NinjaRank.GENIN
                || currentRank == NinjaRank.CHUNIN
                || currentRank == NinjaRank.JONIN
                || currentRank == NinjaRank.ANBU;
    }

    /**
     * Checks whether two players are both eligible Genin candidates for a multiplayer Chunin exam duel.
     */
    public static boolean isEligibleForPvpChuninExam(ServerPlayer a, ServerPlayer b) {
        if (a == null || b == null || a.getUUID().equals(b.getUUID())) {
            return false;
        }
        NinjaData dataA = a.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaData dataB = b.getData(NinjaCapabilityHandler.NINJA_DATA);
        return NinjaRank.fromString(dataA.getRank()) == NinjaRank.GENIN
                && NinjaRank.fromString(dataB.getRank()) == NinjaRank.GENIN
                && !ACTIVE_DUELS.containsKey(a.getUUID())
                && !ACTIVE_DUELS.containsKey(b.getUUID());
    }

    public static ExamWave getExamWaveForCurrentRank(NinjaRank currentRank) {
        if (currentRank == null) {
            return new ExamWave(0, 0, 0);
        }
        return switch (currentRank) {
            case GENIN -> new ExamWave(1, 0, 0);
            case CHUNIN -> new ExamWave(1, 2, 0);
            case JONIN, ANBU -> new ExamWave(0, 0, 2);
            default -> new ExamWave(0, 0, 0);
        };
    }

    public static void startExamDuel(ServerPlayer player, NinjaData ninjaData, NinjaRank currentRank) {
        if (player == null || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (ACTIVE_DUELS.containsKey(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("shinobi.exam.already_active")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }

        ExamWave wave = getExamWaveForCurrentRank(currentRank);
        if (wave.totalCount() <= 0) {
            ServerRankUpPacket.promotePlayer(player, ninjaData);
            return;
        }

        NinjaRank[] ranks = NinjaRank.values();
        NinjaRank targetRank = ranks[Math.min(currentRank.ordinal() + 1, ranks.length - 1)];
        ActiveDuel duel = new ActiveDuel(player.getUUID(), targetRank,
                serverLevel.getGameTime() + EXAM_TIME_LIMIT_TICKS);

        int total = wave.totalCount();
        int idx = 0;
        for (int i = 0; i < wave.chuninChampions(); i++, idx++) {
            spawnExamOpponent(serverLevel, player, duel,
                    new ChuninChampionEntity(ShinobiEntities.CHUNIN_CHAMPION.get(), serverLevel), idx, total);
        }
        for (int i = 0; i < wave.rogueNinjas(); i++, idx++) {
            spawnExamOpponent(serverLevel, player, duel,
                    new RogueNinjaEntity(ShinobiEntities.ROGUE_NINJA.get(), serverLevel), idx, total);
        }
        for (int i = 0; i < wave.akatsukiNinjas(); i++, idx++) {
            spawnExamOpponent(serverLevel, player, duel,
                    new AkatsukiNinjaEntity(ShinobiEntities.AKATSUKI_NINJA.get(), serverLevel), idx, total);
        }

        if (duel.remainingOpponents.isEmpty()) {
            ServerRankUpPacket.promotePlayer(player, ninjaData);
            return;
        }

        ACTIVE_DUELS.put(player.getUUID(), duel);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.85F, 1.0F);
        player.sendSystemMessage(Component.translatable("shinobi.exam.started",
                        Component.translatable(targetRank.getTranslationKey()))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    private static void spawnExamOpponent(ServerLevel level, ServerPlayer player, ActiveDuel duel,
                                          Mob mob, int index, int total) {
        double angle = (2.0D * Math.PI * index) / Math.max(1, total);
        double dist = 7.5D;
        int x = (int) Math.round(player.getX() + Math.cos(angle) * dist);
        int z = (int) Math.round(player.getZ() + Math.sin(angle) * dist);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        mob.snapTo(x + 0.5D, y, z + 0.5D, (float) Math.toDegrees(angle + Math.PI), 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
        mob.setTarget(player);
        mob.setPersistenceRequired();
        if (level.addFreshEntity(mob)) {
            duel.remainingOpponents.add(mob.getUUID());
            OPPONENT_TO_PLAYER.put(mob.getUUID(), player.getUUID());
            level.sendParticles(ParticleTypes.POOF, x + 0.5D, y + 1.0D, z + 0.5D,
                    16, 0.35D, 0.5D, 0.35D, 0.05D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() == null || event.getEntity().level().isClientSide()) {
            return;
        }
        UUID entityId = event.getEntity().getUUID();
        UUID ownerId = OPPONENT_TO_PLAYER.remove(entityId);
        if (ownerId == null) {
            return;
        }
        ActiveDuel duel = ACTIVE_DUELS.get(ownerId);
        if (duel == null) {
            return;
        }
        duel.remainingOpponents.remove(entityId);
        if (duel.remainingOpponents.isEmpty()) {
            ACTIVE_DUELS.remove(ownerId);
            if (event.getEntity().level() instanceof ServerLevel sl) {
                ServerPlayer player = sl.getServer().getPlayerList().getPlayer(ownerId);
                if (player != null && player.isAlive()) {
                    NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
                    ServerRankUpPacket.promotePlayer(player, data);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_DUELS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        Iterator<Map.Entry<UUID, ActiveDuel>> it = ACTIVE_DUELS.entrySet().iterator();
        while (it.hasNext()) {
            ActiveDuel duel = it.next().getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(duel.playerId);
            if (player == null || !player.isAlive()) {
                cleanupDuel(server, duel, false);
                it.remove();
                continue;
            }
            if (player.level() instanceof ServerLevel sl && sl.getGameTime() >= duel.expiresAtTick) {
                cleanupDuel(server, duel, true);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ActiveDuel duel = ACTIVE_DUELS.remove(sp.getUUID());
            if (duel != null) {
                cleanupDuel(sp.level().getServer(), duel, false);
            }
        }
    }

    private static void cleanupDuel(MinecraftServer server, ActiveDuel duel, boolean notifyTimeout) {
        Set<UUID> toRemove = new HashSet<>(duel.remainingOpponents);
        duel.remainingOpponents.clear();
        for (UUID mobId : toRemove) {
            OPPONENT_TO_PLAYER.remove(mobId);
            if (server != null) {
                for (ServerLevel lvl : server.getAllLevels()) {
                    Entity entity = lvl.getEntity(mobId);
                    if (entity != null) {
                        entity.discard();
                        break;
                    }
                }
            }
        }
        if (notifyTimeout && server != null) {
            ServerPlayer player = server.getPlayerList().getPlayer(duel.playerId);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("shinobi.exam.failed")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
    }

    public static void clearAll() {
        ACTIVE_DUELS.clear();
        OPPONENT_TO_PLAYER.clear();
    }
}
