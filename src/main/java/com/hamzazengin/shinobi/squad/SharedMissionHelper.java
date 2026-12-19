package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.config.NarutoConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/**
 * Shared mission coordination for ninja squads.
 * Anti-exploit: each member retains their own per-player mission cooldown in {@link NinjaData}.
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
            // Skip members who already have an active mission or are still on personal cooldown
            if (NinjaMission.MissionStatus.fromString(memberData.getMissionStatus()) == NinjaMission.MissionStatus.IN_PROGRESS) {
                continue;
            }
            net.minecraft.nbt.CompoundTag cooldowns = member.getPersistentData().getCompoundOrEmpty("shinobi_mission_cooldowns");
            if (MissionLogic.isMissionOnCooldown(cooldowns, def.id(), now)) {
                member.sendSystemMessage(Component.translatable("shinobi.squad.mission_cooldown")
                        .withStyle(ChatFormatting.YELLOW));
                continue;
            }
            if (MissionLogic.acceptMission(memberData, def)) {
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
     * Propagates mission kill progress from {@code killer} to nearby squad mates
     * working on the exact same {@code missionId}.
     */
    public static void propagateMissionProgress(ServerPlayer killer, String missionId, int amount) {
        if (killer == null || missionId == null || missionId.isBlank() || amount <= 0) {
            return;
        }
        Squad squad = SquadManager.getSquadForPlayer(killer.getUUID());
        if (squad == null) {
            return;
        }
        double maxRange = NarutoConfig.squadMissionShareRange;
        MinecraftServer server = killer.level().getServer();

        for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
            if (member.getUUID().equals(killer.getUUID())) {
                continue;
            }
            boolean sameDim = member.level().dimension().equals(killer.level().dimension());
            double distSqr = sameDim ? member.distanceToSqr(killer) : Double.MAX_VALUE;
            if (!isWithinShareRange(sameDim, distSqr, maxRange)) {
                continue;
            }
            NinjaData memberData = member.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (!missionId.equals(memberData.getActiveMissionId())) {
                continue;
            }
            if (NinjaMission.MissionStatus.fromString(memberData.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
                continue;
            }
            MissionDefinition def = MissionDataManager.get(missionId);
            boolean completed = MissionLogic.incrementMissionProgress(memberData, amount);
            if (completed && def != null) {
                member.sendSystemMessage(Component.translatable("naruto.mission.completed", def.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
