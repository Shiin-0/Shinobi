package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Package-private handlers for mission subcommands.
 */
final class MissionCommandHandlers {

    private MissionCommandHandlers() {}

    static int assignMission(CommandSourceStack source, ServerPlayer player, String missionId) {
        var mission = MissionDataManager.get(missionId);
        if (mission == null) {
            source.sendFailure(Component.translatable("shinobi.command.mission.invalid", missionId)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        MissionLogic.acceptMission(data, mission);
        com.hamzazengin.shinobi.village.VillageReputationService.onMissionAccepted(player);
        source.sendSuccess(() -> Component.translatable("shinobi.command.mission.assign",
                player.getScoreboardName(), mission.id()).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    static int completeMission(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        var active = MissionDataManager.get(data.getActiveMissionId());
        if (active == null) {
            source.sendFailure(Component.translatable("shinobi.command.mission.none_active",
                    player.getScoreboardName()).withStyle(ChatFormatting.RED));
            return 0;
        }
        data.setMissionProgress(active.targetCount());
        source.sendSuccess(() -> Component.translatable("shinobi.command.mission.complete",
                player.getScoreboardName(), active.id()).withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    static int resetMission(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.abandonMission();
        com.hamzazengin.shinobi.village.VillageReputationService.onMissionAbandoned(player);
        source.sendSuccess(() -> Component.translatable("shinobi.command.mission.reset",
                player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }
}
