package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Locale;

/**
 * Package-private handlers for chakra, stamina, clan, rank, stats, and reset subcommands.
 */
final class ResourceProgressCommandHandlers {

    private ResourceProgressCommandHandlers() {}

    static int getChakra(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank rank = NinjaRank.fromString(data.getRank());
            float bonus = rank.getChakraBonus();
            if (bonus > 0) {
                source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.get_bonus",
                        player.getScoreboardName(), (int) data.getChakra(), (int) data.getMaxChakra(),
                        (int) data.getBaseMaxChakra(), (int) bonus).withStyle(ChatFormatting.AQUA), false);
            } else {
                source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.get",
                        player.getScoreboardName(), (int) data.getChakra(), (int) data.getMaxChakra())
                        .withStyle(ChatFormatting.AQUA), false);
            }
        }
        return players.size();
    }

    static int setChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setChakra(amount);
            source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.set",
                    player.getScoreboardName(), (int) data.getChakra(), (int) data.getMaxChakra())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int addChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.addChakra(amount);
            source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.add",
                    player.getScoreboardName(), (int) amount, (int) data.getChakra(), (int) data.getMaxChakra())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int setMaxChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setBaseMaxChakra(amount);
            if (data.getChakra() > data.getMaxChakra()) {
                data.setChakra(data.getMaxChakra());
            }
            source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.max",
                    player.getScoreboardName(), (int) data.getBaseMaxChakra(), (int) data.getMaxChakra())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int getStamina(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank rank = NinjaRank.fromString(data.getRank());
            float bonus = rank.getStaminaBonus();
            if (bonus > 0) {
                source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.get_bonus",
                        player.getScoreboardName(), (int) data.getStamina(), (int) data.getMaxStamina(),
                        (int) data.getBaseMaxStamina(), (int) bonus).withStyle(ChatFormatting.YELLOW), false);
            } else {
                source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.get",
                        player.getScoreboardName(), (int) data.getStamina(), (int) data.getMaxStamina())
                        .withStyle(ChatFormatting.YELLOW), false);
            }
        }
        return players.size();
    }

    static int setStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setStamina(amount);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.set",
                    player.getScoreboardName(), (int) data.getStamina(), (int) data.getMaxStamina())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int addStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.addStamina(amount);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.add",
                    player.getScoreboardName(), (int) amount, (int) data.getStamina(), (int) data.getMaxStamina())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int setMaxStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setBaseMaxStamina(amount);
            if (data.getStamina() > data.getMaxStamina()) {
                data.setStamina(data.getMaxStamina());
            }
            source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.max",
                    player.getScoreboardName(), (int) data.getBaseMaxStamina(), (int) data.getMaxStamina())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int getClan(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            String clan = data.getClan() != null ? data.getClan().getPath() : "shinobi";
            Component lockStatus = Component.translatable(data.isClanLocked()
                    ? "shinobi.command.clan.status.locked"
                    : "shinobi.command.clan.status.changeable")
                    .withStyle(data.isClanLocked() ? ChatFormatting.RED : ChatFormatting.GREEN);
            source.sendSuccess(() -> Component.translatable("shinobi.command.clan.get",
                    player.getScoreboardName(), clan, lockStatus).withStyle(ChatFormatting.GOLD), false);
        }
        return players.size();
    }

    static int setClanById(CommandSourceStack source, Collection<ServerPlayer> players,
                           Identifier clanLoc, String rawLabel) {
        if (clanLoc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!ShinobiCommandHandlers.isValidClan(clanLoc)) {
            source.sendFailure(Component.translatable("shinobi.command.clan.invalid", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.forceSetClan(clanLoc);
            data.setClanLocked(!"shinobi".equalsIgnoreCase(clanLoc.getPath()));
            JutsuCommandHandlers.deactivateLockedToggles(player, data);
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(player, NinjaProgressTrigger.Action.SELECT_CLAN, clanLoc.getPath());
            source.sendSuccess(() -> Component.translatable("shinobi.command.clan.set",
                    player.getScoreboardName(), rawLabel).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int unlockClanSelection(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setClanLocked(false);
            source.sendSuccess(() -> Component.translatable("shinobi.command.clan.unlock",
                    player.getScoreboardName()).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int listClans(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("shinobi.command.clan.list.header")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (Identifier clanId : ShinobiClans.getAllClanIds()) {
            String label = ShinobiMod.MOD_ID.equals(clanId.getNamespace()) ? clanId.getPath() : clanId.toString();
            source.sendSuccess(() -> Component.literal(" - " + label).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    static int getRank(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank rank = NinjaRank.fromString(data.getRank());
            source.sendSuccess(() -> Component.translatable("shinobi.command.rank.get",
                    player.getScoreboardName(), Component.translatable(rank.getTranslationKey()), rank.getEnglishName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        return players.size();
    }

    static int setRank(CommandSourceStack source, Collection<ServerPlayer> players, String rankName) {
        NinjaRank parsed = NinjaRank.parseExact(rankName);
        if (parsed == null) {
            source.sendFailure(Component.translatable("shinobi.command.rank.invalid", rankName));
            return 0;
        }

        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setRank(parsed.name());
            data.setJutsusCastCount(0);
            data.setEnemiesDefeated(0);
            data.setChakra(data.getMaxChakra());
            data.setStamina(data.getMaxStamina());
            if (ServerRankUpPacket.shouldGrantWanderingClanAdvancement(parsed, data.getClan())) {
                ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(player, NinjaProgressTrigger.Action.SELECT_CLAN, "shinobi");
            }
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(player, NinjaProgressTrigger.Action.RANK_UP, parsed.name());
            source.sendSuccess(() -> Component.translatable("shinobi.command.rank.set",
                    player.getScoreboardName(), Component.translatable(parsed.getTranslationKey()))
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int listRanks(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("shinobi.command.rank.list.header")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        for (NinjaRank rank : NinjaRank.values()) {
            Component bonusTag = Component.translatable("shinobi.command.rank.list.bonus",
                    (int) rank.getChakraBonus(), (int) rank.getStaminaBonus()).withStyle(ChatFormatting.GRAY);
            source.sendSuccess(() -> Component.translatable("shinobi.command.rank.list.entry",
                    rank.name().toLowerCase(Locale.ROOT), Component.translatable(rank.getTranslationKey()), bonusTag)
                    .withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    static int getFullStats(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank rank = NinjaRank.fromString(data.getRank());
            String clan = data.getClan() != null ? data.getClan().getPath() : "shinobi";
            Component clanLock = Component.translatable(data.isClanLocked()
                    ? "shinobi.command.clan.status.locked"
                    : "shinobi.command.stats.clan_unselected")
                    .withStyle(data.isClanLocked() ? ChatFormatting.RED : ChatFormatting.GREEN);

            float cExpNeeded = computeChakraExpNeeded(data.getBaseMaxChakra());
            float sExpNeeded = computeStaminaExpNeeded(data.getBaseMaxStamina());

            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.header",
                    player.getScoreboardName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

            Component rankValue = Component.translatable("shinobi.command.stats.rank_value",
                    Component.translatable(rank.getTranslationKey()), rank.getEnglishName()).withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.rank", rankValue)
                    .withStyle(ChatFormatting.AQUA), false);

            Component clanValue = Component.literal(clan + " ").withStyle(ChatFormatting.WHITE).append(clanLock);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.clan", clanValue)
                    .withStyle(ChatFormatting.YELLOW), false);

            Component chakraVal = Component.literal((int) data.getChakra() + " / " + (int) data.getMaxChakra())
                    .withStyle(ChatFormatting.WHITE);
            Component chakraBonus = Component.translatable("shinobi.command.stats.bonus_detail",
                    (int) data.getBaseMaxChakra(), (int) rank.getChakraBonus()).withStyle(ChatFormatting.GRAY);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.chakra", chakraVal, chakraBonus)
                    .withStyle(ChatFormatting.BLUE), false);

            Component staminaVal = Component.literal((int) data.getStamina() + " / " + (int) data.getMaxStamina())
                    .withStyle(ChatFormatting.WHITE);
            Component staminaBonus = Component.translatable("shinobi.command.stats.bonus_detail",
                    (int) data.getBaseMaxStamina(), (int) rank.getStaminaBonus()).withStyle(ChatFormatting.GRAY);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.stamina", staminaVal, staminaBonus)
                    .withStyle(ChatFormatting.GREEN), false);

            Component chakraExpVal = Component.translatable("shinobi.command.stats.exp_value",
                    String.format(Locale.ROOT, "%.1f", data.getChakraExp()),
                    String.format(Locale.ROOT, "%.1f", cExpNeeded)).withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.chakra_exp", chakraExpVal)
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);

            Component staminaExpVal = Component.translatable("shinobi.command.stats.exp_value",
                    String.format(Locale.ROOT, "%.1f", data.getStaminaExp()),
                    String.format(Locale.ROOT, "%.1f", sExpNeeded)).withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.stamina_exp", staminaExpVal)
                    .withStyle(ChatFormatting.DARK_GREEN), false);

            Component castsVal = Component.translatable("shinobi.command.stats.jutsus_cast.value",
                    data.getJutsusCastCount()).withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.jutsus_cast", castsVal)
                    .withStyle(ChatFormatting.GRAY), false);

            Component defeatedVal = Component.literal(String.valueOf(data.getEnemiesDefeated()))
                    .withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.enemies_defeated", defeatedVal)
                    .withStyle(ChatFormatting.RED), false);

            Component scrollsVal = Component.translatable("shinobi.command.stats.scrolls_learned.value",
                    data.getUnlockedAbilities().size()).withStyle(ChatFormatting.WHITE);
            source.sendSuccess(() -> Component.translatable("shinobi.command.stats.scrolls_learned", scrollsVal)
                    .withStyle(ChatFormatting.DARK_AQUA), false);
        }
        return players.size();
    }

    static int resetData(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            var toggleData = data.getToggleAbilityData();
            if (toggleData != null) {
                for (Identifier activeId : toggleData.getAbilitiesSnapshot()) {
                    Ability activeAbility = ShinobiAbilities.getAbility(activeId);
                    if (activeAbility != null) {
                        toggleData.removeAbilityEnded(player, data, activeAbility);
                    }
                }
            }
            data.resetData();
            data.clearActiveHandJutsu();
            player.getPersistentData().remove(ServerMissionActionPacket.MISSION_COOLDOWNS_TAG);
            player.getPersistentData().remove("shinobi_sage_ticks");
            player.getPersistentData().remove("shinobi_nature_energy");
            player.getPersistentData().remove(com.hamzazengin.shinobi.village.SenseiTrainingHelper.TRAINING_TAG);
            player.getPersistentData().remove(com.hamzazengin.shinobi.events.DynamicAmbushHandler.LAST_AMBUSH_TICK_TAG);
            var repData = com.hamzazengin.shinobi.village.VillageReputationService.getData(player);
            for (com.hamzazengin.shinobi.village.ShinobiVillage v : com.hamzazengin.shinobi.village.ShinobiVillage.values()) {
                repData.setScore(v, 0);
            }
            repData.setActiveMissionSourceVillage(null);
            com.hamzazengin.shinobi.village.VillageReputationService.syncToPlayer(player);
            com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearOwnerClones(player.getUUID(), true);
            com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker.clearMarker(player.getUUID());
            com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager.sendFullSync(player);
            source.sendSuccess(() -> Component.translatable("shinobi.command.reset",
                    player.getScoreboardName()).withStyle(ChatFormatting.GOLD), true);
        }
        return players.size();
    }

    static float computeChakraExpNeeded(float baseChakra) {
        float raw = baseChakra < 150.0f
                ? 30.0f + (baseChakra - 100.0f) * 0.50f
                : 55.0f + (baseChakra - 150.0f) * 1.10f;
        return Math.max(1.0f, raw);
    }

    static float computeStaminaExpNeeded(float baseStamina) {
        return Math.max(1.0f, 50.0f + (baseStamina - 100.0f) * 1.10f);
    }
}
