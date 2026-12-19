package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.NarutoAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.clans.NarutoClans;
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
 * delegating all business logic to {@link NarutoCommandHandlers}.
 */
public class NarutoCommands {

    private static final SuggestionProvider<CommandSourceStack> JUTSU_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (Identifier id : NarutoAbilities.getAllAbilityIds()) {
            suggestions.add(id.getPath());
            suggestions.add(id.toString());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> CLAN_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (Identifier id : NarutoClans.getAllClanIds()) {
            suggestions.add(id.getPath());
            suggestions.add(id.toString());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("shinobi")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));

        // /shinobi chakra
        root.then(Commands.literal("chakra")
                .then(Commands.literal("get")
                        .executes(ctx -> NarutoCommandHandlers.getChakra(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.getChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                .executes(ctx -> NarutoCommandHandlers.setChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> NarutoCommandHandlers.setChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                .executes(ctx -> NarutoCommandHandlers.addChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                        .executes(ctx -> NarutoCommandHandlers.addChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("max")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                .executes(ctx -> NarutoCommandHandlers.setMaxChakra(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                        .executes(ctx -> NarutoCommandHandlers.setMaxChakra(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount")))))));

        // /shinobi stamina
        root.then(Commands.literal("stamina")
                .then(Commands.literal("get")
                        .executes(ctx -> NarutoCommandHandlers.getStamina(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.getStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                .executes(ctx -> NarutoCommandHandlers.setStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> NarutoCommandHandlers.setStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                .executes(ctx -> NarutoCommandHandlers.addStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                                        .executes(ctx -> NarutoCommandHandlers.addStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount"))))))
                .then(Commands.literal("max")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                .executes(ctx -> NarutoCommandHandlers.setMaxStamina(ctx.getSource(), singleSelf(ctx.getSource()), FloatArgumentType.getFloat(ctx, "amount"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(1.0F))
                                        .executes(ctx -> NarutoCommandHandlers.setMaxStamina(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), FloatArgumentType.getFloat(ctx, "amount")))))));

        // /shinobi clan
        root.then(Commands.literal("clan")
                .then(Commands.literal("list")
                        .executes(ctx -> NarutoCommandHandlers.listClans(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> NarutoCommandHandlers.getClan(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.getClan(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("unlock")
                        .executes(ctx -> NarutoCommandHandlers.unlockClanSelection(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.unlockClanSelection(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("clan", IdentifierArgument.id()).suggests(CLAN_SUGGESTIONS)
                                .executes(ctx -> NarutoCommandHandlers.setClan(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "clan"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("clan", IdentifierArgument.id()).suggests(CLAN_SUGGESTIONS)
                                        .executes(ctx -> NarutoCommandHandlers.setClan(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "clan")))))));

        // /shinobi rank
        root.then(Commands.literal("rank")
                .then(Commands.literal("list")
                        .executes(ctx -> NarutoCommandHandlers.listRanks(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> NarutoCommandHandlers.getRank(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.getRank(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("set")
                        .then(Commands.argument("rank", StringArgumentType.word())
                                .executes(ctx -> NarutoCommandHandlers.setRank(ctx.getSource(), singleSelf(ctx.getSource()), StringArgumentType.getString(ctx, "rank"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .executes(ctx -> NarutoCommandHandlers.setRank(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), StringArgumentType.getString(ctx, "rank")))))));

        // /shinobi jutsu
        root.then(Commands.literal("jutsu")
                .then(Commands.literal("list")
                        .executes(ctx -> NarutoCommandHandlers.listJutsus(ctx.getSource())))
                .then(Commands.literal("cast")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> NarutoCommandHandlers.castJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> NarutoCommandHandlers.castJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("unlock")
                        .then(Commands.literal("all")
                                .executes(ctx -> NarutoCommandHandlers.unlockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), "all")))
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> NarutoCommandHandlers.unlockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("all")
                                        .executes(ctx -> NarutoCommandHandlers.unlockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "all")))
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> NarutoCommandHandlers.unlockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("lock")
                        .then(Commands.literal("all")
                                .executes(ctx -> NarutoCommandHandlers.lockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), "all")))
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> NarutoCommandHandlers.lockJutsu(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("all")
                                        .executes(ctx -> NarutoCommandHandlers.lockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), "all")))
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> NarutoCommandHandlers.lockJutsu(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu")))))));

        // /shinobi mastery
        root.then(Commands.literal("mastery")
                .then(Commands.literal("get")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .executes(ctx -> NarutoCommandHandlers.getJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .executes(ctx -> NarutoCommandHandlers.getJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"))))))
                .then(Commands.literal("set")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, NinjaMasteryHelper.MAX_MASTERY))
                                        .executes(ctx -> NarutoCommandHandlers.setJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, NinjaMasteryHelper.MAX_MASTERY))
                                                .executes(ctx -> NarutoCommandHandlers.setJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))))
                .then(Commands.literal("add")
                        .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(-NinjaMasteryHelper.MAX_MASTERY, NinjaMasteryHelper.MAX_MASTERY))
                                        .executes(ctx -> NarutoCommandHandlers.addJutsuMastery(ctx.getSource(), singleSelf(ctx.getSource()), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("jutsu", IdentifierArgument.id()).suggests(JUTSU_SUGGESTIONS)
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(-NinjaMasteryHelper.MAX_MASTERY, NinjaMasteryHelper.MAX_MASTERY))
                                                .executes(ctx -> NarutoCommandHandlers.addJutsuMastery(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), IdentifierArgument.getId(ctx, "jutsu"), IntegerArgumentType.getInteger(ctx, "amount"))))))));

        // /shinobi stats
        root.then(Commands.literal("stats")
                .executes(ctx -> NarutoCommandHandlers.getFullStats(ctx.getSource(), singleSelf(ctx.getSource())))
                .then(Commands.literal("get")
                        .executes(ctx -> NarutoCommandHandlers.getFullStats(ctx.getSource(), singleSelf(ctx.getSource())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> NarutoCommandHandlers.getFullStats(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> NarutoCommandHandlers.getFullStats(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))));

        // /shinobi reset
        root.then(Commands.literal("reset")
                .executes(ctx -> NarutoCommandHandlers.resetData(ctx.getSource(), singleSelf(ctx.getSource())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> NarutoCommandHandlers.resetData(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))));

        // /shinobi mission
        root.then(Commands.literal("mission")
                .then(Commands.literal("assign")
                        .then(Commands.argument("missionId", StringArgumentType.word())
                                .executes(ctx -> NarutoCommandHandlers.assignMission(ctx.getSource(), ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "missionId"))))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("missionId", StringArgumentType.word())
                                        .executes(ctx -> NarutoCommandHandlers.assignMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), StringArgumentType.getString(ctx, "missionId"))))))
                .then(Commands.literal("complete")
                        .executes(ctx -> NarutoCommandHandlers.completeMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> NarutoCommandHandlers.completeMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("reset")
                        .executes(ctx -> NarutoCommandHandlers.resetMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> NarutoCommandHandlers.resetMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("abandon")
                        .executes(ctx -> NarutoCommandHandlers.resetMission(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> NarutoCommandHandlers.resetMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))));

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
