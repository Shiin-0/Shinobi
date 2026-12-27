package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/**
 * Shared mission coordination for ninja squads.
 * Anti-exploit: each member retains their own rank eligibility check and per-player mission cooldown.
 */
public final class SharedMissionHelper {

    private SharedMissionHelper() {
    }

    /**
     * Pure range/dimension check used for unit testing and runtime progress sharing.
     */
    public static boolean isWithinShareRange(boolean sameDimension, double distanceSqr, double maxRange) {
        if (!sameDimension || maxRange <= 0.0D) {
            return false;
        }
        return distanceSqr <= maxRange * maxRange;
    }

    /**
     * Pure eligibility check ensuring shared missions respect rank requirements,
     * active-mission exclusivity, and per-player cooldowns.
     */
    public static boolean canReceiveSharedMission(@Nullable NinjaRank memberRank,
                                                  @Nullable MissionDefinition def,
                                                  @Nullable NinjaMission.MissionStatus currentStatus,
                                                  boolean onCooldown) {
        if (memberRank == null || def == null || onCooldown) {
            return false;
        }
        if (currentStatus == NinjaMission.MissionStatus.IN_PROGRESS) {
            return false;
        }
        return def.canAccept(memberRank);
    }

    /**
     * Pure eligibility check for whether a squad mate may receive shared progress for {@code missionId}.
     */
    public static boolean canReceiveSharedProgress(boolean sameDimension,
                                                   double distanceSqr,
                                                   double maxRange,
                                                   boolean alive,
                                                   @Nullable String activeMissionId,
                                                   @Nullable String eventMissionId,
                                                   @Nullable NinjaMission.MissionStatus status) {
        if (!alive || eventMissionId == null || eventMissionId.isBlank()) {
            return false;
        }
        if (!isWithinShareRange(sameDimension, distanceSqr, maxRange)) {
            return false;
        }
        if (status != NinjaMission.MissionStatus.IN_PROGRESS) {
            return false;
        }
        return eventMissionId.equals(activeMissionId);
    }

    /**
     * Shares a player's active mission with eligible online squad members in the same dimension.
     */
    public static boolean shareMissionWithSquad(ServerPlayer sharer, @Nullable String missionIdArg) {
        if (sharer == null) {
            return false;
        }
        Squad squad = SquadManager.getSquadForPlayer(sharer.getUUID());
        if (squad == null) {
            sharer.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        NinjaData sharerData = sharer.getData(NinjaCapabilityHandler.NINJA_DATA);
        String missionId = (missionIdArg == null || missionIdArg.isBlank())
                ? sharerData.getActiveMissionId()
                : missionIdArg.trim();
        MissionDefinition def = MissionDataManager.get(missionId);
        if (def == null) {
            sharer.sendSystemMessage(Component.translatable("shinobi.squad.mission_none")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        long now = sharer.level().getGameTime();
        MinecraftServer server = sharer.level().getServer();
        int sharedCount = 0;

        for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
            if (member.getUUID().equals(sharer.getUUID())) {
                continue;
            }
            if (!member.level().dimension().equals(sharer.level().dimension())) {
                continue;
            }
            NinjaData memberData = member.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaMission.MissionStatus currentStatus = NinjaMission.MissionStatus.fromString(memberData.getMissionStatus());
            if (currentStatus == NinjaMission.MissionStatus.IN_PROGRESS) {
                continue;
            }
            NinjaRank memberRank = NinjaRank.fromString(memberData.getRank());
            if (!def.canAccept(memberRank)) {
                member.sendSystemMessage(Component.translatable("shinobi.squad.mission_rank_too_low",
                        def.requiredRank().getDisplayName()).withStyle(ChatFormatting.YELLOW));
                continue;
            }
            net.minecraft.nbt.CompoundTag cooldowns = member.getPersistentData().getCompoundOrEmpty("shinobi_mission_cooldowns");
            boolean onCooldown = MissionLogic.isMissionOnCooldown(cooldowns, def.id(), now);
            if (onCooldown) {
                member.sendSystemMessage(Component.translatable("shinobi.squad.mission_cooldown")
                        .withStyle(ChatFormatting.YELLOW));
                continue;
            }
            if (canReceiveSharedMission(memberRank, def, currentStatus, false)
                    && MissionLogic.acceptMission(memberData, def)) {
                com.hamzazengin.shinobi.village.ShinobiVillage sharedVillage =
                        com.hamzazengin.shinobi.village.VillageReputationService.getData(sharer).getActiveMissionSourceVillage();
                if (sharedVillage == null) {
                    sharedVillage = com.hamzazengin.shinobi.village.VillageRegionHelper.findVillageAt(
                            sharer.level(), sharer.blockPosition());
                }
                com.hamzazengin.shinobi.village.VillageReputationService.getData(member)
                        .setActiveMissionSourceVillage(sharedVillage);
                NinjaDataSyncManager.flushDirty(member, memberData);
                sharedCount++;
                member.sendSystemMessage(Component.translatable("shinobi.squad.mission_received",
                        sharer.getName(), def.id()).withStyle(ChatFormatting.GREEN));
            }
        }

        squad.setSharedMissionId(def.id());
        SquadManager.getData().setDirty();
        SquadManager.saveIfDirty();
        SquadManager.syncSquadMembers(server, squad);

        sharer.sendSystemMessage(Component.translatable("shinobi.squad.mission_shared", sharedCount)
                .withStyle(ChatFormatting.AQUA));
        return sharedCount > 0;
    }

    /**
     * Propagates mission progress from {@code actor} to nearby living squad mates
     * working on the exact same {@code missionId}.
     */
    public static void propagateMissionProgress(ServerPlayer actor, String missionId, int amount) {
        if (actor == null || missionId == null || missionId.isBlank() || amount <= 0) {
            return;
        }
        Squad squad = SquadManager.getSquadForPlayer(actor.getUUID());
        if (squad == null) {
            return;
        }
        double maxRange = ShinobiConfig.squadMissionShareRange;
        MinecraftServer server = actor.level().getServer();
        MissionDefinition def = MissionDataManager.get(missionId);

        for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
            if (member.getUUID().equals(actor.getUUID())) {
                continue;
            }
            boolean sameDim = member.level().dimension().equals(actor.level().dimension());
            double distSqr = sameDim ? member.distanceToSqr(actor) : Double.MAX_VALUE;
            NinjaData memberData = member.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaMission.MissionStatus status = NinjaMission.MissionStatus.fromString(memberData.getMissionStatus());
            if (!canReceiveSharedProgress(sameDim, distSqr, maxRange, member.isAlive(),
                    memberData.getActiveMissionId(), missionId, status)) {
                continue;
            }
            boolean completed = MissionLogic.incrementMissionProgress(memberData, amount);
            NinjaDataSyncManager.flushDirty(member, memberData);
            if (completed && def != null) {
                member.sendSystemMessage(Component.translatable("naruto.mission.completed", def.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /**
     * Propagates progress for {@code actor}'s active mission if it is {@code IN_PROGRESS}
     * and matches {@code expectedType}.
     */
    public static void propagateActiveMissionIfType(@Nullable ServerPlayer actor,
                                                    @Nullable NinjaData data,
                                                    NinjaMission.TargetType expectedType) {
        if (actor == null || data == null || expectedType == null) {
            return;
        }
        MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
        if (active == null || active.targetType() != expectedType) {
            return;
        }
        if (NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        propagateMissionProgress(actor, active.id(), 1);
    }
}
