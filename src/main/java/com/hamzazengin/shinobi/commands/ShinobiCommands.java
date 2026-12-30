package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Registers the {@code /shinobi} administrative Brigadier command tree,
 * delegating all business logic to {@link ShinobiCommandHandlers}.
 */
public class ShinobiCommands {

    private static final SuggestionProvider<CommandSourceStack> JUTSU_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (Identifier id : ShinobiAbilities.getAllAbilityIds()) {
            suggestions.add(id.getPath());
            suggestions.add(id.toString());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> CLAN_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (Identifier id : ShinobiClans.getAllClanIds()) {
            suggestions.add(id.getPath());
            suggestions.add(id.toString());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> BINGO_TARGET_SUGGESTIONS = (ctx, builder) -> {
        for (String id : com.hamzazengin.shinobi.bingo.BingoTargetDataManager.getIds()) {
            builder.suggest(id);
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> VILLAGE_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (com.hamzazengin.shinobi.village.ShinobiVillage village : com.hamzazengin.shinobi.village.ShinobiVillage.values()) {
            suggestions.add(village.getId());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> RANK_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (com.hamzazengin.shinobi.capabilities.NinjaRank rank : com.hamzazengin.shinobi.capabilities.NinjaRank.values()) {
            suggestions.add(rank.name().toLowerCase(java.util.Locale.ROOT));
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> MISSION_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (var mission : com.hamzazengin.shinobi.capabilities.MissionDataManager.getAll()) {
            suggestions.add(mission.id());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> NATURE_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(AdminUtilityCommandHandlers.NATURE_OPTIONS, builder);

    private static final SuggestionProvider<CommandSourceStack> CONTRACT_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(AdminUtilityCommandHandlers.CONTRACT_OPTIONS, builder);

    private static final SuggestionProvider<CommandSourceStack> COOLDOWN_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(AdminUtilityCommandHandlers.COOLDOWN_SCOPES, builder);

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("shinobi")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));

        // /shinobi chakra
        root.then(Commands.literal("chakra")
                .then(Commands.literal("get")
                        .executes(ctx -> ShinobiCommandHandlers.getChakra(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.getChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                .executes(ctx -> ShinobiCommandHandlers.setChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> ShinobiCommandHandlers.setChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                .executes(ctx -> ShinobiCommandHandlers.addChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                        .executes(ctx -> ShinobiCommandHandlers.addChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("max")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                .executes(ctx -> ShinobiCommandHandlers.setMaxChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                        .executes(ctx -> ShinobiCommandHandlers.setMaxChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount")))))));

        // /shinobi stamina
        root.then(Commands.literal("stamina")
                .then(Commands.literal("get")
                        .executes(ctx -> ShinobiCommandHandlers.getStamina(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.getStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                .executes(ctx -> ShinobiCommandHandlers.setStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> ShinobiCommandHandlers.setStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                .executes(ctx -> ShinobiCommandHandlers.addStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                        .executes(ctx -> ShinobiCommandHandlers.addStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("max")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                .executes(ctx -> ShinobiCommandHandlers.setMaxStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                        .executes(ctx -> ShinobiCommandHandlers.setMaxStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount")))))));

        // /shinobi clan
        root.then(Commands.literal("clan")
                .then(Commands.literal("list")
                        .executes(ctx -> ShinobiCommandHandlers.listClans(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> ShinobiCommandHandlers.getClan(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.getClan(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("unlock")
                        .executes(ctx -> ShinobiCommandHandlers.unlockClanSelection(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.unlockClanSelection(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("clan", IdentifierArgument.id()).suggests(CLAN_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.setClan(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "clan"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("clan", IdentifierArgument.id()).suggests(CLAN_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.setClan(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "clan")))))));

        // /shinobi rank
        root.then(Commands.literal("rank")
                .then(Commands.literal("list")
                        .executes(ctx -> ShinobiCommandHandlers.listRanks(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> ShinobiCommandHandlers.getRank(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.getRank(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("rank", StringArgumentType.word()).suggests(RANK_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.setRank(ctx.getSource(), singleSelf(ctx.getSource()), StringArgumentType.getString(ctx, "rank"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("rank", StringArgumentType.word()).suggests(RANK_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.setRank(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), StringArgumentType.getString(ctx, "rank")))))));

        // /shinobi jutsu
        root.then(Commands.literal("jutsu")
                .then(Commands.literal("list")
                        .executes(ctx -> ShinobiCommandHandlers.listJutsus(ctx.getSource())))
                .then(Commands.literal("cast")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.castJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.castJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("unlock")
                        .then(Commands.literal("all")
                                .executes(ctx -> ShinobiCommandHandlers.unlockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), "all")))
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.unlockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("all")
                                        .executes(ctx -> ShinobiCommandHandlers.unlockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "all")))
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.unlockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("lock")
                        .then(Commands.literal("all")
                                .executes(ctx -> ShinobiCommandHandlers.lockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), "all")))
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.lockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("all")
                                        .executes(ctx -> ShinobiCommandHandlers.lockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "all")))
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.lockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu")))))));

        // /shinobi mastery
        root.then(Commands.literal("mastery")
                .then(Commands.literal("get")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.getJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.getJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("set")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, NinjaMasteryHelper.MAX_MASTERY))
                                        .executes(ctx -> ShinobiCommandHandlers.setJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, NinjaMasteryHelper.MAX_MASTERY))
                                                .executes(ctx -> ShinobiCommandHandlers.setJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(-NinjaMasteryHelper.MAX_MASTERY, NinjaMasteryHelper.MAX_MASTERY))
                                        .executes(ctx -> ShinobiCommandHandlers.addJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(-NinjaMasteryHelper.MAX_MASTERY, NinjaMasteryHelper.MAX_MASTERY))
                                                .executes(ctx -> ShinobiCommandHandlers.addJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount"))))))));

        // /shinobi stats
        root.then(Commands.literal("stats")
                .executes(ctx -> ShinobiCommandHandlers.getFullStats(ctx.getSource(), singleSelf(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> ShinobiCommandHandlers.getFullStats(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> ShinobiCommandHandlers.getFullStats(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> ShinobiCommandHandlers.getFullStats(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))));

        // /shinobi reset
        root.then(Commands.literal("reset")
                .executes(ctx -> ShinobiCommandHandlers.resetData(ctx.getSource(), singleSelf(ctx.getSource())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> ShinobiCommandHandlers.resetData(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))));

        // /shinobi mission
        root.then(Commands.literal("mission")
                .then(Commands.literal("assign")
                        .then(Commands.argument("missionId", StringArgumentType.word()).suggests(MISSION_SUGGESTIONS)
                                .executes(ctx -> ShinobiCommandHandlers.assignMission(ctx.getSource(), ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "missionId"))))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("missionId", StringArgumentType.word()).suggests(MISSION_SUGGESTIONS)
                                        .executes(ctx -> ShinobiCommandHandlers.assignMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), StringArgumentType.getString(ctx, "missionId"))))))
                .then(Commands.literal("complete")
                        .executes(ctx -> ShinobiCommandHandlers.completeMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> ShinobiCommandHandlers.completeMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("reset")
                        .executes(ctx -> ShinobiCommandHandlers.resetMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> ShinobiCommandHandlers.resetMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("abandon")
                        .executes(ctx -> ShinobiCommandHandlers.resetMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> ShinobiCommandHandlers.resetMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))));

        // /shinobi reputation <player> <village> <get|set|add> [amount]
        root.then(Commands.literal("reputation")
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("village", StringArgumentType.word()).suggests(VILLAGE_SUGGESTIONS)
                                .then(Commands.literal("get")
                                        .executes(ctx -> ReputationCommandHandlers.getReputation(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "village"))))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(-100, 1000))
                                                .executes(ctx -> ReputationCommandHandlers.setReputation(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        StringArgumentType.getString(ctx, "village"),
                                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("delta", IntegerArgumentType.integer(-1100, 1100))
                                                .executes(ctx -> ReputationCommandHandlers.addReputation(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        StringArgumentType.getString(ctx, "village"),
                                                        IntegerArgumentType.getInteger(ctx, "delta"))))))));

        // /shinobi nature <player> <get|set|reset> [element]
        root.then(Commands.literal("nature")
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.literal("get")
                                .executes(ctx -> AdminUtilityCommandHandlers.getNature(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("element", StringArgumentType.word()).suggests(NATURE_SUGGESTIONS)
                                        .executes(ctx -> AdminUtilityCommandHandlers.setNature(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "element")))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> AdminUtilityCommandHandlers.resetNature(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))));

        // /shinobi contract <player> <get|set|reset> [ninken|toad|snake|slug]
        root.then(Commands.literal("contract")
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.literal("get")
                                .executes(ctx -> AdminUtilityCommandHandlers.getContract(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("contract", StringArgumentType.word()).suggests(CONTRACT_SUGGESTIONS)
                                        .executes(ctx -> AdminUtilityCommandHandlers.setContract(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "contract")))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> AdminUtilityCommandHandlers.resetContract(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))));

        // /shinobi cooldown clear <player> [all|jutsu|mission|ambush|training]
        root.then(Commands.literal("cooldown")
                .then(Commands.literal("clear")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> AdminUtilityCommandHandlers.clearCooldowns(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), "all"))
                                .then(Commands.argument("scope", StringArgumentType.word()).suggests(COOLDOWN_SUGGESTIONS)
                                        .executes(ctx -> AdminUtilityCommandHandlers.clearCooldowns(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "scope")))))));

        // /shinobi defense <status|stop|clearcooldown> [village]
        root.then(Commands.literal("defense")
                .then(Commands.literal("status")
                        .executes(ctx -> AdminUtilityCommandHandlers.defenseStatus(ctx.getSource())))
                .then(Commands.literal("stop")
                        .executes(ctx -> AdminUtilityCommandHandlers.defenseStop(ctx.getSource(), null))
                        .then(Commands.argument("village", StringArgumentType.word()).suggests(VILLAGE_SUGGESTIONS)
                                .executes(ctx -> AdminUtilityCommandHandlers.defenseStop(
                                        ctx.getSource(), StringArgumentType.getString(ctx, "village")))))
                .then(Commands.literal("clearcooldown")
                        .executes(ctx -> AdminUtilityCommandHandlers.defenseClearCooldown(ctx.getSource(), null))
                        .then(Commands.argument("village", StringArgumentType.word()).suggests(VILLAGE_SUGGESTIONS)
                                .executes(ctx -> AdminUtilityCommandHandlers.defenseClearCooldown(
                                        ctx.getSource(), StringArgumentType.getString(ctx, "village"))))));

        // /shinobi bingo <status|assign|clear|complete> <player> [targetId]
        root.then(Commands.literal("bingo")
                .then(Commands.literal("status")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> AdminUtilityCommandHandlers.bingoStatus(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("assign")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> AdminUtilityCommandHandlers.bingoAssign(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), null))
                                .then(Commands.argument("targetId", StringArgumentType.word()).suggests(BINGO_TARGET_SUGGESTIONS)
                                        .executes(ctx -> AdminUtilityCommandHandlers.bingoAssign(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "targetId"))))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> AdminUtilityCommandHandlers.bingoClear(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("complete")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> AdminUtilityCommandHandlers.bingoComplete(
                                        ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))));

        // /shinobi arena <status|reset>
        root.then(Commands.literal("arena")
                .then(Commands.literal("status")
                        .executes(ctx -> AdminUtilityCommandHandlers.arenaStatus(ctx.getSource())))
                .then(Commands.literal("reset")
                        .executes(ctx -> AdminUtilityCommandHandlers.arenaReset(ctx.getSource()))));

        event.getDispatcher().register(root);

        // Player-accessible /shinobi squad and /shinobi duel commands (no GM permission required)
        LiteralArgumentBuilder<CommandSourceStack> playerRoot = Commands.literal("shinobi");

        playerRoot.then(Commands.literal("squad")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.createSquad(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "name")) ? 1 : 0)))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.invitePlayer(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player")) ? 1 : 0)))
                .then(Commands.literal("accept")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.acceptInvite(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("decline")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.declineInvite(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("leave")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.leaveSquad(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.kickMember(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player")) ? 1 : 0)))
                .then(Commands.literal("disband")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.disbandSquad(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("friendlyfire")
                        .then(Commands.literal("on")
                                .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.setFriendlyFire(
                                        ctx.getSource().getPlayerOrException(), true) ? 1 : 0))
                        .then(Commands.literal("off")
                                .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.setFriendlyFire(
                                        ctx.getSource().getPlayerOrException(), false) ? 1 : 0)))
                .then(Commands.literal("info")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SquadManager.showInfo(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("share")
                        .executes(ctx -> com.hamzazengin.shinobi.squad.SharedMissionHelper.shareMissionWithSquad(
                                ctx.getSource().getPlayerOrException(), "") ? 1 : 0)));

        playerRoot.then(Commands.literal("duel")
                .then(Commands.literal("challenge")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> com.hamzazengin.shinobi.events.PvpDuelManager.sendChallenge(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        com.hamzazengin.shinobi.events.PvpDuelManager.DuelType.SPARRING_1V1) ? 1 : 0)))
                .then(Commands.literal("exam")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> com.hamzazengin.shinobi.events.PvpDuelManager.sendChallenge(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        com.hamzazengin.shinobi.events.PvpDuelManager.DuelType.CHUNIN_EXAM_PVP) ? 1 : 0)))
                .then(Commands.literal("accept")
                        .executes(ctx -> com.hamzazengin.shinobi.events.PvpDuelManager.acceptChallenge(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("decline")
                        .executes(ctx -> com.hamzazengin.shinobi.events.PvpDuelManager.declineChallenge(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("forfeit")
                        .executes(ctx -> com.hamzazengin.shinobi.events.PvpDuelManager.forfeit(
                                ctx.getSource().getPlayerOrException()) ? 1 : 0)));

        event.getDispatcher().register(playerRoot);
    }

    private static Collection<ServerPlayer> singleSelf(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return Collections.singleton(source.getPlayerOrException());
    }
}
