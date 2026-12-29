package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import com.hamzazengin.shinobi.village.DefenseSessionState.Contribution;
import com.hamzazengin.shinobi.village.DefenseSessionState.DefenseSession;
import com.hamzazengin.shinobi.village.VillageDefenseManager.StartRejectReason;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Package-private boss bar synchronization, participant notifications, victory/failure resolution,
 * and entity cleanup for {@link VillageDefenseManager}.
 */
final class DefenseHudAndRewards {

    private DefenseHudAndRewards() {
    }

    static void sendRejectMessage(ServerPlayer player, StartRejectReason reason,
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
                long sec = village != null ? VillageDefenseManager.getRemainingCooldownSeconds(village, gameTime) : 0L;
                player.sendSystemMessage(
                        Component.translatable("shinobi.village_defense.fail.cooldown", sec).withStyle(ChatFormatting.YELLOW));
            }
            case SERVER_CAP_REACHED -> player.sendSystemMessage(
                    Component.translatable("shinobi.village_defense.fail.server_cap").withStyle(ChatFormatting.YELLOW));
            case NONE -> {
            }
        }
    }

    static boolean areAllParticipantsOutOfRange(ServerLevel level, DefenseSession session) {
        double maxDistSqr = VillageDefenseManager.OUT_OF_RANGE_DISTANCE * VillageDefenseManager.OUT_OF_RANGE_DISTANCE;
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

    static void syncBossBarPlayers(ServerLevel level, DefenseSession session) {
        AABB box = new AABB(session.anchorPos).inflate(VillageDefenseManager.BOSS_BAR_RANGE);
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

    static void updateBossBar(DefenseSession session, int alive, long gameTime) {
        Component villageName = Component.translatable(session.village.getTranslationKey());
        if (session.waitingNextWave) {
            long remTicks = Math.max(0L, session.interWaveEndsTick - gameTime);
            int remSec = (int) Math.ceil(remTicks / 20.0D);
            session.bossBar.setName(Component.translatable("shinobi.village_defense.bossbar.next_wave",
                    villageName, session.currentWave + 1, VillageDefenseManager.TOTAL_WAVES, remSec));
            session.bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, (float) remTicks / VillageDefenseManager.INTER_WAVE_TICKS)));
            session.bossBar.setColor(BossEvent.BossBarColor.YELLOW);
        } else {
            session.bossBar.setName(Component.translatable("shinobi.village_defense.bossbar.wave",
                    villageName, session.currentWave, VillageDefenseManager.TOTAL_WAVES, alive));
            session.bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, (float) alive / Math.max(1, session.waveInitialCount))));
            session.bossBar.setColor(BossEvent.BossBarColor.RED);
        }
    }

    static void completeSessionVictory(ServerLevel level, DefenseSession session, long gameTime,
                                       Map<UUID, ShinobiVillage> raiderToVillage,
                                       Map<ShinobiVillage, Long> villageCooldowns) {
        cleanupSessionEntitiesAndBar(level, session, raiderToVillage);
        villageCooldowns.put(session.village, gameTime + VillageDefenseManager.COOLDOWN_TICKS);

        int repReward = DefenseSessionState.computeVictoryReputation(session.eliteWave);
        double rangeSqr = VillageDefenseManager.OUT_OF_RANGE_DISTANCE * VillageDefenseManager.OUT_OF_RANGE_DISTANCE;
        level.playSound(null, session.anchorPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);

        for (UUID uuid : session.participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player == null || !player.isAlive()
                    || !player.level().dimension().equals(session.dimension)
                    || player.blockPosition().distSqr(session.anchorPos) > rangeSqr) {
                continue;
            }
            Contribution c = session.contributions.get(uuid);
            if (c == null || !DefenseSessionState.meetsContributionThreshold(c.kills, c.damage)) {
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

    static void failSession(ServerLevel level, DefenseSession session, String messageKey, long gameTime,
                            Map<UUID, ShinobiVillage> raiderToVillage,
                            Map<ShinobiVillage, Long> villageCooldowns) {
        cleanupSessionEntitiesAndBar(level, session, raiderToVillage);
        villageCooldowns.put(session.village, gameTime + (VillageDefenseManager.COOLDOWN_TICKS / 3L));
        notifyNearbyParticipants(level, session,
                Component.translatable(messageKey, Component.translatable(session.village.getTranslationKey()))
                        .withStyle(ChatFormatting.RED));
    }

    static void cleanupSessionEntitiesAndBar(@Nullable ServerLevel level, DefenseSession session,
                                             Map<UUID, ShinobiVillage> raiderToVillage) {
        for (UUID raiderId : session.activeRaiders) {
            raiderToVillage.remove(raiderId);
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

    static void notifyNearbyParticipants(ServerLevel level, DefenseSession session, Component message) {
        for (UUID uuid : session.participants) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(uuid);
            if (p != null) {
                p.sendSystemMessage(message);
            }
        }
    }
}
