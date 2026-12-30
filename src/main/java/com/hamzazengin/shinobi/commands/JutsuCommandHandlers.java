package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * Package-private handlers for jutsu and mastery subcommands.
 */
final class JutsuCommandHandlers {

    private JutsuCommandHandlers() {}

    static int castJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                             Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        Ability ability = ShinobiAbilities.getAbility(loc);
        if (ability == null) {
            source.sendFailure(Component.translatable("shinobi.command.jutsu.unknown", loc.toString()));
            return 0;
        }
        Component displayName = Component.translatable(ability.getTranslationKey());

        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (ability.activationType() == Ability.ActivationType.TOGGLE) {
                ToggleAbilityData tracker = data.getToggleAbilityData();
                if (tracker.hasToggleAbility(ability.getRegistryName())) {
                    tracker.removeAbilityEnded(player, data, ability);
                    source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.deactivated",
                            player.getScoreboardName(), displayName).withStyle(ChatFormatting.YELLOW), true);
                } else {
                    tracker.addAbilityStarted(player, data, ability);
                    data.addJutsuCast();
                    source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.activated",
                            player.getScoreboardName(), displayName).withStyle(ChatFormatting.GREEN), true);
                }
            } else {
                ability.perform(player, data, 0);
                data.addJutsuCast();
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.performed",
                        player.getScoreboardName(), displayName).withStyle(ChatFormatting.GREEN), true);
            }
        }
        return players.size();
    }

    static int listJutsus(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.list.header")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        for (Identifier abilityId : ShinobiAbilities.getAllAbilityIds()) {
            Ability a = ShinobiAbilities.getAbility(abilityId);
            if (a == null) {
                continue;
            }
            String path = ShinobiMod.MOD_ID.equals(abilityId.getNamespace()) ? abilityId.getPath() : abilityId.toString();
            boolean isScroll = NinjaData.isScrollRequiredJutsu(abilityId);
            Component requiredTag = Component.translatable("shinobi.command.jutsu.list.required",
                    Component.translatable(a.getRequiredRank().getTranslationKey())).withStyle(ChatFormatting.GRAY);
            if (isScroll) {
                Component scrollTag = Component.translatable("shinobi.command.jutsu.list.scroll_tag")
                        .withStyle(ChatFormatting.YELLOW);
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.list.entry_scroll",
                        path, scrollTag, requiredTag).withStyle(ChatFormatting.WHITE), false);
            } else {
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.list.entry",
                        path, requiredTag).withStyle(ChatFormatting.WHITE), false);
            }
        }
        return 1;
    }

    static int unlockJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                               Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        Ability ability = ShinobiAbilities.getAbility(loc);
        if (ability == null) {
            source.sendFailure(Component.translatable("shinobi.command.jutsu.unknown", loc.toString()));
            return 0;
        }

        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.unlockAbility(loc);
            source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.unlock.single",
                    player.getScoreboardName(), loc.toString()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int unlockAllJutsus(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            for (Identifier abilityId : ShinobiAbilities.getAllAbilityIds()) {
                data.unlockAbility(abilityId);
            }
            source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.unlock.all",
                    player.getScoreboardName()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int lockJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                             Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!ShinobiCommandHandlers.isValidJutsu(loc)) {
            source.sendFailure(Component.translatable("shinobi.command.jutsu.unknown", loc.toString()));
            return 0;
        }
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.lockAbility(loc);
            deactivateLockedToggles(player, data);
            source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.lock.single",
                    player.getScoreboardName(), loc.toString()).withStyle(ChatFormatting.YELLOW), true);
        }
        return players.size();
    }

    static int lockAllJutsus(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setUnlockedJutsusString("");
            deactivateLockedToggles(player, data);
            source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.lock.all",
                    player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
        }
        return players.size();
    }

    static void deactivateLockedToggles(ServerPlayer player, NinjaData data) {
        var toggleData = data.getToggleAbilityData();
        if (toggleData != null) {
            for (Identifier activeId : toggleData.getAbilitiesSnapshot()) {
                Ability activeAbility = ShinobiAbilities.getAbility(activeId);
                if (activeAbility != null && !data.isAbilityUnlocked(activeAbility)) {
                    toggleData.removeAbilityEnded(player, data, activeAbility);
                }
            }
        }
        for (int slot = 0; slot < com.hamzazengin.shinobi.capabilities.INinjaData.MAX_JUTSU_SLOTS; slot++) {
            Identifier equippedId = data.getEquippedJutsu(slot);
            if (equippedId != null) {
                Ability equipped = ShinobiAbilities.getAbility(equippedId);
                if (equipped == null || !data.isAbilityUnlocked(equipped)) {
                    data.setEquippedJutsu(slot, null);
                }
            }
        }
    }

    static int setJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        Identifier jutsuId = ShinobiCommandHandlers.resolveJutsuId(rawJutsuId);
        if (!ShinobiCommandHandlers.isValidJutsu(jutsuId)) {
            source.sendFailure(Component.translatable("shinobi.command.mastery.invalid_jutsu",
                            jutsuId != null ? jutsuId.toString() : String.valueOf(rawJutsuId))
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        int clamped = Math.clamp(amount, 0, NinjaMasteryHelper.MAX_MASTERY);
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setMastery(jutsuId, clamped);
            source.sendSuccess(() -> Component.translatable("shinobi.command.mastery.set",
                    player.getScoreboardName(), jutsuId.toString(), clamped).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int addJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        Identifier jutsuId = ShinobiCommandHandlers.resolveJutsuId(rawJutsuId);
        if (!ShinobiCommandHandlers.isValidJutsu(jutsuId)) {
            source.sendFailure(Component.translatable("shinobi.command.mastery.invalid_jutsu",
                            jutsuId != null ? jutsuId.toString() : String.valueOf(rawJutsuId))
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.addMastery(jutsuId, amount);
            int updated = data.getMastery(jutsuId);
            source.sendSuccess(() -> Component.translatable("shinobi.command.mastery.add",
                    player.getScoreboardName(), jutsuId.toString(), updated).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int getJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier jutsuId = ShinobiCommandHandlers.resolveJutsuId(rawJutsuId);
        if (!ShinobiCommandHandlers.isValidJutsu(jutsuId)) {
            source.sendFailure(Component.translatable("shinobi.command.mastery.invalid_jutsu",
                            jutsuId != null ? jutsuId.toString() : String.valueOf(rawJutsuId))
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            int current = data.getMastery(jutsuId);
            source.sendSuccess(() -> Component.translatable("shinobi.command.mastery.get",
                    player.getScoreboardName(), jutsuId.toString(), current).withStyle(ChatFormatting.AQUA), false);
        }
        return players.size();
    }
}
