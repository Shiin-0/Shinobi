package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationData;
import com.hamzazengin.shinobi.village.VillageReputationService;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * OP-level Brigadier command handlers for {@code /shinobi reputation <player> <village> <get|set|add> [amount]}.
 */
final class ReputationCommandHandlers {

    private ReputationCommandHandlers() {
    }

    static int getReputation(CommandSourceStack source, ServerPlayer target, String villageId) {
        ShinobiVillage village = resolveVillage(source, villageId);
        if (village == null) {
            return 0;
        }
        int score = VillageReputationService.getScore(target, village);
        VillageReputationTier tier = VillageReputationTier.fromScore(score);
        source.sendSuccess(() -> Component.translatable(
                "shinobi.command.reputation.get",
                target.getName(),
                Component.translatable(village.getTranslationKey()),
                Component.translatable(tier.getTranslationKey()),
                score
        ).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    static int setReputation(CommandSourceStack source, ServerPlayer target, String villageId, int amount) {
        ShinobiVillage village = resolveVillage(source, villageId);
        if (village == null) {
            return 0;
        }
        VillageReputationData.MutationResult result = VillageReputationService.setReputation(target, village, amount, true);
        source.sendSuccess(() -> Component.translatable(
                "shinobi.command.reputation.set",
                target.getName(),
                Component.translatable(village.getTranslationKey()),
                Component.translatable(result.newTier().getTranslationKey()),
                result.newScore()
        ).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    static int addReputation(CommandSourceStack source, ServerPlayer target, String villageId, int delta) {
        ShinobiVillage village = resolveVillage(source, villageId);
        if (village == null) {
            return 0;
        }
        VillageReputationData.MutationResult result = VillageReputationService.modifyReputation(target, village, delta, true);
        source.sendSuccess(() -> Component.translatable(
                "shinobi.command.reputation.add",
                target.getName(),
                Component.translatable(village.getTranslationKey()),
                delta >= 0 ? "+" + delta : String.valueOf(delta),
                Component.translatable(result.newTier().getTranslationKey()),
                result.newScore()
        ).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static ShinobiVillage resolveVillage(CommandSourceStack source, String villageId) {
        ShinobiVillage village = ShinobiVillage.byId(villageId);
        if (village == null) {
            source.sendFailure(Component.translatable("shinobi.command.reputation.unknown_village", villageId));
        }
        return village;
    }
}
