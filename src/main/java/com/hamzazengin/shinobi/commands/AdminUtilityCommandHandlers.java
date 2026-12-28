package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.SummoningContract;
import com.hamzazengin.shinobi.events.DynamicAmbushHandler;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import com.hamzazengin.shinobi.village.SenseiTrainingHelper;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageDefenseManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * OP Level 2 handlers for {@code /shinobi nature}, {@code contract}, {@code cooldown}, and {@code defense}.
 */
final class AdminUtilityCommandHandlers {

    private AdminUtilityCommandHandlers() {
    }

    static final List<String> NATURE_OPTIONS = List.of("fire", "water", "earth", "wind", "lightning");
    static final List<String> CONTRACT_OPTIONS = List.of("ninken", "toad", "snake", "slug");
    static final List<String> COOLDOWN_SCOPES = List.of("all", "jutsu", "mission", "ambush", "training");

    @Nullable
    static ChakraElement parseNature(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        if (!NATURE_OPTIONS.contains(norm)) {
            return null;
        }
        return switch (norm) {
            case "fire" -> ChakraElement.FIRE;
            case "water" -> ChakraElement.WATER;
            case "earth" -> ChakraElement.EARTH;
            case "wind" -> ChakraElement.WIND;
            case "lightning" -> ChakraElement.LIGHTNING;
            default -> null;
        };
    }

    @Nullable
    static SummoningContract parseContract(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        if (!CONTRACT_OPTIONS.contains(norm)) {
            return null;
        }
        return SummoningContract.fromId(norm);
    }

    static String normalizeCooldownScope(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return "all";
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return COOLDOWN_SCOPES.contains(norm) ? norm : "";
    }

    // --- /shinobi nature ---

    static int getNature(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        String nature = data.getChakraNature();
        boolean discovered = data.isChakraNatureDiscovered();
        if (nature == null || nature.isBlank()) {
            source.sendSuccess(() -> Component.translatable("shinobi.command.nature.none",
                    player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), false);
        } else {
            source.sendSuccess(() -> Component.translatable("shinobi.command.nature.get",
                    player.getScoreboardName(), nature, String.valueOf(discovered)).withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    static int setNature(CommandSourceStack source, ServerPlayer player, String rawElement) {
        ChakraElement element = parseNature(rawElement);
        if (element == null) {
            source.sendFailure(Component.translatable("shinobi.command.nature.invalid", rawElement)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.setChakraNature(element.getName());
        data.setChakraNatureDiscovered(true);
        NinjaDataSyncManager.flushDirty(player, data);
        source.sendSuccess(() -> Component.translatable("shinobi.command.nature.set",
                player.getScoreboardName(), element.getName()).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    static int resetNature(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.setChakraNature("");
        data.setChakraNatureDiscovered(false);
        NinjaDataSyncManager.flushDirty(player, data);
        source.sendSuccess(() -> Component.translatable("shinobi.command.nature.reset",
                player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    // --- /shinobi contract ---

    static int getContract(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        String contract = data.getSummoningContract();
        source.sendSuccess(() -> Component.translatable("shinobi.command.contract.get",
                player.getScoreboardName(), contract == null || contract.isBlank() ? "ninken" : contract)
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    static int setContract(CommandSourceStack source, ServerPlayer player, String rawContract) {
        SummoningContract contract = parseContract(rawContract);
        if (contract == null) {
            source.sendFailure(Component.translatable("shinobi.command.contract.invalid", rawContract)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.setSummoningContract(contract.getId());
        NinjaDataSyncManager.flushDirty(player, data);
        source.sendSuccess(() -> Component.translatable("shinobi.command.contract.set",
                player.getScoreboardName(), contract.getId()).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    static int resetContract(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        data.setSummoningContract("ninken");
        NinjaDataSyncManager.flushDirty(player, data);
        source.sendSuccess(() -> Component.translatable("shinobi.command.contract.reset",
                player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    // --- /shinobi cooldown clear ---

    static int clearCooldowns(CommandSourceStack source, ServerPlayer player, String rawScope) {
        String scope = normalizeCooldownScope(rawScope);
        if (scope.isEmpty()) {
            source.sendFailure(Component.translatable("shinobi.command.cooldown.invalid", rawScope)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        boolean all = "all".equals(scope);
        if (all || "jutsu".equals(scope)) {
            data.getCooldownEvents().clear();
        }
        if (all || "mission".equals(scope)) {
            player.getPersistentData().remove(ServerMissionActionPacket.MISSION_COOLDOWNS_TAG);
        }
        if (all || "ambush".equals(scope)) {
            player.getPersistentData().remove(DynamicAmbushHandler.LAST_AMBUSH_TICK_TAG);
        }
        if (all || "training".equals(scope)) {
            player.getPersistentData().remove(SenseiTrainingHelper.TRAINING_TAG);
        }
        NinjaDataSyncManager.flushDirty(player, data);
        source.sendSuccess(() -> Component.translatable("shinobi.command.cooldown.cleared",
                player.getScoreboardName(), scope).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    // --- /shinobi defense ---

    static int defenseStatus(CommandSourceStack source) {
        List<VillageDefenseManager.ActiveDefenseSummary> active = VillageDefenseManager.getActiveDefenseSummaries();
        if (active.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("shinobi.command.defense.status_none")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        for (VillageDefenseManager.ActiveDefenseSummary s : active) {
            source.sendSuccess(() -> Component.translatable("shinobi.command.defense.status_entry",
                    Component.translatable(s.village().getTranslationKey()),
                    s.wave(), VillageDefenseManager.TOTAL_WAVES,
                    s.aliveRaiders(), s.participantCount()).withStyle(ChatFormatting.GOLD), false);
        }
        return active.size();
    }

    static int defenseStop(CommandSourceStack source, @Nullable String villageId) {
        ShinobiVillage village = null;
        if (villageId != null && !villageId.isBlank()) {
            village = ShinobiVillage.byId(villageId);
            if (village == null) {
                source.sendFailure(Component.translatable("shinobi.command.reputation.invalid_village", villageId)
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
        }
        int stopped = VillageDefenseManager.stopDefense(source.getServer(), village);
        source.sendSuccess(() -> Component.translatable("shinobi.command.defense.stopped", stopped)
                .withStyle(ChatFormatting.YELLOW), true);
        return Math.max(1, stopped);
    }

    static int defenseClearCooldown(CommandSourceStack source, @Nullable String villageId) {
        ShinobiVillage village = null;
        if (villageId != null && !villageId.isBlank()) {
            village = ShinobiVillage.byId(villageId);
            if (village == null) {
                source.sendFailure(Component.translatable("shinobi.command.reputation.invalid_village", villageId)
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
        }
        int cleared = VillageDefenseManager.clearCooldown(village);
        source.sendSuccess(() -> Component.translatable("shinobi.command.defense.cooldown_cleared", cleared)
                .withStyle(ChatFormatting.GREEN), true);
        return Math.max(1, cleared);
    }
}
