package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * Facade delegating {@code /shinobi} subcommand execution to category-specific
 * package-private handlers ({@link ResourceProgressCommandHandlers},
 * {@link JutsuCommandHandlers}, and {@link MissionCommandHandlers}).
 */
public final class ShinobiCommandHandlers {

    private ShinobiCommandHandlers() {}

    // === ID HELPERS ===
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
        return clanLoc != null && ShinobiClans.getClan(clanLoc) != null;
    }

    public static boolean isValidJutsu(Identifier jutsuLoc) {
        return jutsuLoc != null && ShinobiAbilities.getAbility(jutsuLoc) != null;
    }

    // === CHAKRA & STAMINA ===
    static int getChakra(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.getChakra(source, players);
    }

    static int setChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.setChakra(source, players, amount);
    }

    static int addChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.addChakra(source, players, amount);
    }

    static int setMaxChakra(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.setMaxChakra(source, players, amount);
    }

    static int getStamina(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.getStamina(source, players);
    }

    static int setStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.setStamina(source, players, amount);
    }

    static int addStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.addStamina(source, players, amount);
    }

    static int setMaxStamina(CommandSourceStack source, Collection<ServerPlayer> players, float amount) {
        return ResourceProgressCommandHandlers.setMaxStamina(source, players, amount);
    }

    // === CLAN & RANK ===
    static int getClan(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.getClan(source, players);
    }

    static int setClan(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawClanId) {
        Identifier clanLoc = resolveJutsuId(rawClanId);
        return ResourceProgressCommandHandlers.setClanById(source, players, clanLoc, rawClanId != null ? rawClanId.toString() : "null");
    }

    static int setClan(CommandSourceStack source, Collection<ServerPlayer> players, String clanName) {
        Identifier clanLoc = resolveJutsuId(clanName);
        return ResourceProgressCommandHandlers.setClanById(source, players, clanLoc, String.valueOf(clanName));
    }

    static int unlockClanSelection(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.unlockClanSelection(source, players);
    }

    static int listClans(CommandSourceStack source) {
        return ResourceProgressCommandHandlers.listClans(source);
    }

    static int getRank(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.getRank(source, players);
    }

    static int setRank(CommandSourceStack source, Collection<ServerPlayer> players, String rankName) {
        return ResourceProgressCommandHandlers.setRank(source, players, rankName);
    }

    static int listRanks(CommandSourceStack source) {
        return ResourceProgressCommandHandlers.listRanks(source);
    }

    // === JUTSU & MASTERY ===
    static int castJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return JutsuCommandHandlers.castJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int castJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        Identifier loc = resolveJutsuId(jutsuId);
        return JutsuCommandHandlers.castJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    static int listJutsus(CommandSourceStack source) {
        return JutsuCommandHandlers.listJutsus(source);
    }

    static int unlockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return JutsuCommandHandlers.unlockJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int unlockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        if (jutsuId != null && jutsuId.equalsIgnoreCase("all")) {
            return JutsuCommandHandlers.unlockAllJutsus(source, players);
        }
        Identifier loc = resolveJutsuId(jutsuId);
        return JutsuCommandHandlers.unlockJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    static int lockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        Identifier loc = resolveJutsuId(rawJutsuId);
        return JutsuCommandHandlers.lockJutsuById(source, players, loc, rawJutsuId != null ? rawJutsuId.toString() : "null");
    }

    static int lockJutsu(CommandSourceStack source, Collection<ServerPlayer> players, String jutsuId) {
        if (jutsuId != null && jutsuId.equalsIgnoreCase("all")) {
            return JutsuCommandHandlers.lockAllJutsus(source, players);
        }
        Identifier loc = resolveJutsuId(jutsuId);
        return JutsuCommandHandlers.lockJutsuById(source, players, loc, String.valueOf(jutsuId));
    }

    static int setJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        return JutsuCommandHandlers.setJutsuMastery(source, players, rawJutsuId, amount);
    }

    static int addJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId, int amount) {
        return JutsuCommandHandlers.addJutsuMastery(source, players, rawJutsuId, amount);
    }

    static int getJutsuMastery(CommandSourceStack source, Collection<ServerPlayer> players, Identifier rawJutsuId) {
        return JutsuCommandHandlers.getJutsuMastery(source, players, rawJutsuId);
    }

    // === FULL STATS & RESET ===
    static int getFullStats(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.getFullStats(source, players);
    }

    static int resetData(CommandSourceStack source, Collection<ServerPlayer> players) {
        return ResourceProgressCommandHandlers.resetData(source, players);
    }

    // === MISSIONS ===
    static int assignMission(CommandSourceStack source, ServerPlayer player, String missionId) {
        return MissionCommandHandlers.assignMission(source, player, missionId);
    }

    static int completeMission(CommandSourceStack source, ServerPlayer player) {
        return MissionCommandHandlers.completeMission(source, player);
    }

    static int resetMission(CommandSourceStack source, ServerPlayer player) {
        return MissionCommandHandlers.resetMission(source, player);
    }

    // === EXP HELPERS ===
    public static float computeChakraExpNeeded(float baseChakra) {
        return ResourceProgressCommandHandlers.computeChakraExpNeeded(baseChakra);
    }

    public static float computeStaminaExpNeeded(float baseStamina) {
        return ResourceProgressCommandHandlers.computeStaminaExpNeeded(baseStamina);
    }
}
