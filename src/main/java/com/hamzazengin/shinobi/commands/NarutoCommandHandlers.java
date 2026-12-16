package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.NarutoAbilities;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.clans.Clan;
import com.hamzazengin.shinobi.clans.NarutoClans;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.registries.NarutoRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Collection;
import java.util.Locale;

/**
 * Execution handlers for {@code /shinobi} subcommands, extracted from {@link NarutoCommands}.
 */
public final class NarutoCommandHandlers {

    private NarutoCommandHandlers() {}

    // === CHAKRA HANDLERS ===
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
            source.sendSuccess(() -> Component.translatable("shinobi.command.chakra.max",
                    player.getScoreboardName(), (int) data.getBaseMaxChakra(), (int) data.getMaxChakra())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    // === STAMINA HANDLERS ===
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
            source.sendSuccess(() -> Component.translatable("shinobi.command.stamina.max",
                    player.getScoreboardName(), (int) data.getBaseMaxStamina(), (int) data.getMaxStamina())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    // === CLAN HANDLERS ===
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

    public static Identifier tryParseModId(String raw) {
        if (raw == null || raw.isBlank() || raw.contains("..")) {
            return null;
        }
        return Identifier.tryBuild(ShinobiMod.MOD_ID, raw);
    }

    /**
     * Resolves a jutsu ID from raw command text, defaulting to {@code shinobi:} when no namespace
     * is specified and accepting explicit {@code shinobi:<path>} identifiers.
     */
    public static Identifier resolveJutsuId(String raw) {
        if (raw == null || raw.isBlank() || raw.contains("..")) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.contains(":")) {
            Identifier parsed = Identifier.tryParse(trimmed);
            return resolveJutsuId(parsed);
        }
        return Identifier.tryBuild(ShinobiMod.MOD_ID, trimmed);
    }

    /**
     * Normalizes an {@link Identifier} parsed by Brigadier's {@code IdentifierArgument}:
     * when the namespace was omitted, Minecraft defaults to {@code minecraft:}, which is
     * remapped to {@code shinobi:}.
     */
    public static Identifier resolveJutsuId(Identifier raw) {
        if (raw == null) {
            return null;
        }
        if ("minecraft".equals(raw.getNamespace())) {
            return Identifier.tryBuild(ShinobiMod.MOD_ID, raw.getPath());
        }
        return raw;
    }

    public static boolean isValidClan(Identifier clanLoc) {
        return clanLoc != null && NarutoClans.getClan(clanLoc) != null;
    }

    public static boolean isValidJutsu(Identifier jutsuLoc) {
        return jutsuLoc != null && NarutoAbilities.getAbility(jutsuLoc) != null;
    }

    static int setClan(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawClanId) {
        Identifier clanLoc = resolveJutsuId(rawClanId);
        return setClanById(source, players, clanLoc, rawClanId != null ? rawClanId.toString() : "null");
    }

    static int setClan(CommandSourceStack source, Collection<ServerPlayer> players, String clanName) {
        Identifier clanLoc = resolveJutsuId(clanName);
        return setClanById(source, players, clanLoc, String.valueOf(clanName));
    }

    private static int setClanById(CommandSourceStack source, Collection<ServerPlayer> players,
                                   Identifier clanLoc, String rawLabel) {
        if (clanLoc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!isValidClan(clanLoc)) {
            source.sendFailure(Component.translatable("shinobi.command.clan.invalid", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.forceSetClan(clanLoc);
            deactivateLockedToggles(player, data);
            NarutoRegistries.NINJA_PROGRESS_TRIGGER.get()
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
        for (Identifier clanId : NarutoClans.getAllClanIds()) {
            String label = ShinobiMod.MOD_ID.equals(clanId.getNamespace()) ? clanId.getPath() : clanId.toString();
            source.sendSuccess(() -> Component.literal(" - " + label).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    // === RANK HANDLERS ===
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
                NarutoRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(player, NinjaProgressTrigger.Action.SELECT_CLAN, "shinobi");
            }
            NarutoRegistries.NINJA_PROGRESS_TRIGGER.get()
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

    // === JUTSU HANDLERS ===
    static int castJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return castJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int castJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        Identifier loc = resolveJutsuId(jutsuId);
        return castJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    private static int castJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                                     Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        Ability ability = NarutoAbilities.getAbility(loc);
        if (ability == null) {
            source.sendFailure(Component.translatable("shinobi.command.jutsu.unknown", loc.toString()));
            return 0;
        }
        String displayId = loc.toString();

        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (ability.activationType() == Ability.ActivationType.TOGGLE) {
                ToggleAbilityData tracker = data.getToggleAbilityData();
                if (tracker.hasToggleAbility(ability.getRegistryName())) {
                    tracker.removeAbilityEnded(player, data, ability);
                    source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.deactivated",
                            player.getScoreboardName(), displayId).withStyle(ChatFormatting.YELLOW), true);
                } else {
                    tracker.addAbilityStarted(player, data, ability);
                    data.addJutsuCast();
                    source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.activated",
                            player.getScoreboardName(), displayId).withStyle(ChatFormatting.GREEN), true);
                }
            } else {
                ability.perform(player, data, 0);
                data.addJutsuCast();
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.cast.performed",
                        player.getScoreboardName(), displayId).withStyle(ChatFormatting.GREEN), true);
            }
        }
        return players.size();
    }

    static int listJutsus(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.list.header")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        for (Identifier abilityId : NarutoAbilities.getAllAbilityIds()) {
            Ability a = NarutoAbilities.getAbility(abilityId);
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

    static int unlockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return unlockJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int unlockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        if (jutsuId != null && jutsuId.equalsIgnoreCase("all")) {
            for (ServerPlayer player : players) {
                var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
                for (Identifier abilityId : NarutoAbilities.getAllAbilityIds()) {
                    data.unlockAbility(abilityId);
                }
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.unlock.all",
                        player.getScoreboardName()).withStyle(ChatFormatting.GREEN), true);
            }
            return players.size();
        }
        Identifier loc = resolveJutsuId(jutsuId);
        return unlockJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    private static int unlockJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                                       Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        Ability ability = NarutoAbilities.getAbility(loc);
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

    static int lockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return lockJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int lockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        if (jutsuId != null && jutsuId.equalsIgnoreCase("all")) {
            for (ServerPlayer player : players) {
                var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
                data.setUnlockedJutsusString("");
                deactivateLockedToggles(player, data);
                source.sendSuccess(() -> Component.translatable("shinobi.command.jutsu.lock.all",
                        player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
            }
            return players.size();
        }
        Identifier loc = resolveJutsuId(jutsuId);
        return lockJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    private static int lockJutsuById(CommandSourceStack source, Collection<ServerPlayer> players,
                                     Identifier loc, String rawLabel) {
        if (loc == null) {
            source.sendFailure(Component.translatable("shinobi.command.invalid_identifier", rawLabel)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!isValidJutsu(loc)) {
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

    private static void deactivateLockedToggles(ServerPlayer player, com.hamzazengin.shinobi.capabilities.NinjaData data) {
        var toggleData = data.getToggleAbilityData();
        if (toggleData == null) {
            return;
        }
        for (Identifier activeId : toggleData.getAbilitiesSnapshot()) {
            Ability activeAbility = NarutoAbilities.getAbility(activeId);
            if (activeAbility != null && !data.isAbilityUnlocked(activeAbility)) {
                toggleData.removeAbilityEnded(player, data, activeAbility);
            }
        }
    }

    // === FULL STATS & RESET ===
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
                    Ability activeAbility = NarutoAbilities.getAbility(activeId);
                    if (activeAbility != null) {
                        toggleData.removeAbilityEnded(player, data, activeAbility);
                    }
                }
            }
            data.resetData();
            player.getPersistentData().remove(com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket.MISSION_COOLDOWNS_TAG);
            player.getPersistentData().remove("shinobi_sage_ticks");
            player.getPersistentData().remove("shinobi_nature_energy");
            source.sendSuccess(() -> Component.translatable("shinobi.command.reset",
                    player.getScoreboardName()).withStyle(ChatFormatting.GOLD), true);
        }
        return players.size();
    }

    // === MASTERY HANDLERS ===
    static int setJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        Identifier jutsuId = resolveJutsuId(rawJutsuId);
        if (!isValidJutsu(jutsuId)) {
            source.sendFailure(Component.translatable("shinobi.command.mastery.invalid_jutsu",
                            jutsuId != null ? jutsuId.toString() : String.valueOf(rawJutsuId))
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        int clamped = Math.clamp(amount, 0, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.MAX_MASTERY);
        for (ServerPlayer player : players) {
            var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            data.setMastery(jutsuId, clamped);
            source.sendSuccess(() -> Component.translatable("shinobi.command.mastery.set",
                    player.getScoreboardName(), jutsuId.toString(), clamped).withStyle(ChatFormatting.GREEN), true);
        }
        return players.size();
    }

    static int addJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        Identifier jutsuId = resolveJutsuId(rawJutsuId);
        if (!isValidJutsu(jutsuId)) {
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
        Identifier jutsuId = resolveJutsuId(rawJutsuId);
        if (!isValidJutsu(jutsuId)) {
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

    // === MISSION HANDLERS ===
    static int assignMission(CommandSourceStack source, ServerPlayer player, String missionId) {
        var mission = com.hamzazengin.shinobi.capabilities.MissionDataManager.get(missionId);
        if (mission == null) {
            source.sendFailure(Component.translatable("shinobi.command.mission.invalid", missionId)
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        com.hamzazengin.shinobi.capabilities.MissionLogic.acceptMission(data, mission);
        source.sendSuccess(() -> Component.translatable("shinobi.command.mission.assign",
                player.getScoreboardName(), mission.id()).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    static int completeMission(CommandSourceStack source, ServerPlayer player) {
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        var active = com.hamzazengin.shinobi.capabilities.MissionDataManager.get(data.getActiveMissionId());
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
        source.sendSuccess(() -> Component.translatable("shinobi.command.mission.reset",
                player.getScoreboardName()).withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    public static float computeChakraExpNeeded(float baseChakra) {
        float raw = baseChakra < 150.0f
                ? 30.0f + (baseChakra - 100.0f) * 0.50f
                : 55.0f + (baseChakra - 150.0f) * 1.10f;
        return Math.max(1.0f, raw);
    }

    public static float computeStaminaExpNeeded(float baseStamina) {
        return Math.max(1.0f, 50.0f + (baseStamina - 100.0f) * 1.10f);
    }
}
