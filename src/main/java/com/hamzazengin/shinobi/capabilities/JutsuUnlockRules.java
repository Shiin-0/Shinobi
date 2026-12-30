package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;

/**
 * Pure rules for evaluating jutsu unlock eligibility and managing the
 * comma-delimited unlocked jutsu list stored on {@link NinjaData}.
 */
public final class JutsuUnlockRules {

    private JutsuUnlockRules() {}

    public static boolean isScrollRequiredJutsu(Identifier id) {
        if (id == null) return false;
        String path = id.getPath();
        return path.equals("rasengan") || path.equals("chidori") || path.equals("shadow_clone")
                || path.equals("kirin") || path.equals("amaterasu") || path.equals("susanoo_ribcage")
                || path.equals("eight_gates") || path.equals("eight_gates_death")
                || path.equals("stone_spikes") || path.equals("water_dragon")
                || path.equals("chidori_stream") || path.equals("sage_mode");
    }

    public static boolean isClanRestrictedJutsu(Identifier id) {
        if (id == null) return false;
        String path = id.getPath();
        return path.equals("amaterasu")
                || path.equals("susanoo_ribcage")
                || path.equals("armored_susanoo")
                || path.equals("sharingan")
                || path.equals("tsukuyomi")
                || path.equals("rinnegan")
                || path.equals("shinra_tensei")
                || path.equals("shinra")
                || path.equals("bansho_tenin")
                || path.equals("chibaku_tensei")
                || path.equals("byakugan")
                || path.equals("hakke_kusho")
                || path.equals("hakke_kaiten")
                || path.equals("eight_trigrams_64_palms")
                || path.equals("bone_dance")
                || path.equals("digital_shrapnel")
                || path.equals("bracken_dance")
                || path.equals("wood_prison")
                || path.equals("deep_forest_emergence")
                || path.equals("wood_golem")
                || path.equals("shadow_possession")
                || path.equals("shadow_strangle")
                || path.equals("shadow_sewing")
                || path.equals("adamantine_chains")
                || path.equals("chakra_transfer")
                || path.equals("four_violet_flames");
    }

    @javax.annotation.Nullable
    private static String legacyRequiredClanPath(Identifier id) {
        if (id == null) return null;
        return switch (id.getPath()) {
            case "amaterasu", "susanoo_ribcage", "armored_susanoo", "sharingan", "tsukuyomi", "rinnegan", "shinra_tensei", "shinra", "bansho_tenin", "chibaku_tensei" -> "uchiha";
            case "byakugan", "hakke_kusho", "hakke_kaiten", "eight_trigrams_64_palms" -> "hyuga";
            case "bone_dance", "digital_shrapnel", "bracken_dance" -> "kaguya";
            case "wood_prison", "deep_forest_emergence", "wood_golem" -> "senju";
            case "shadow_possession", "shadow_strangle", "shadow_sewing" -> "nara";
            case "adamantine_chains", "chakra_transfer", "four_violet_flames" -> "uzumaki";
            default -> null;
        };
    }

    /**
     * Read-only metadata helper returning the effective required clan path for an ability
     * (combining {@link Ability#getRequiredClanPath()} and legacy fallback rules).
     */
    @javax.annotation.Nullable
    public static String getEffectiveRequiredClanPath(@javax.annotation.Nullable Ability ability,
                                                      @javax.annotation.Nullable Identifier abilityId) {
        String requiredClanPath = ability != null ? ability.getRequiredClanPath() : null;
        if (requiredClanPath == null && abilityId != null) {
            requiredClanPath = legacyRequiredClanPath(abilityId);
        }
        return requiredClanPath;
    }

    /**
     * Read-only metadata helper returning whether an ability effectively requires a scroll.
     */
    public static boolean isEffectivelyScrollRequired(@javax.annotation.Nullable Ability ability,
                                                      @javax.annotation.Nullable Identifier abilityId) {
        return (ability != null && ability.requiresScroll()) || isScrollRequiredJutsu(abilityId);
    }

    public static boolean checkAbilityUnlocked(INinjaData data, Ability ability, Identifier abilityId) {
        if (ability == null || data == null) return false;

        boolean requiresScroll = isEffectivelyScrollRequired(ability, abilityId);
        String requiredClanPath = getEffectiveRequiredClanPath(ability, abilityId);

        boolean isHybridScrollOrPrereq = requiresScroll && requiredClanPath == null
                && !ability.getPrerequisites().isEmpty()
                && (abilityId == null || !abilityId.getPath().equals("eight_gates_death"));
        if (isHybridScrollOrPrereq && abilityId != null && data.getUnlockedAbilities().contains(abilityId)) {
            return true;
        }

        if (!ability.getPrerequisites().isEmpty() && !ability.meetsPrerequisites(data)) {
            return false;
        }

        if (ability.getRequiredRank() == NinjaRank.ACADEMY_STUDENT
                && requiredClanPath == null && !requiresScroll) {
            return true;
        }

        Identifier clan = data.getClan();
        String rankStr = data.getRank();
        NinjaRank playerRank = NinjaRank.fromString(rankStr);

        if (requiredClanPath != null) {
            if (!requiresScroll && abilityId != null && data.getUnlockedAbilities().contains(abilityId)) {
                return true;
            }
            if (clan == null || !clan.getPath().equals(requiredClanPath)) {
                return false;
            }
            if (abilityId != null && (abilityId.getPath().equals("sharingan") || abilityId.getPath().equals("byakugan"))) {
                return playerRank.getLevel() >= NinjaRank.GENIN.getLevel();
            }
        }

        if (requiresScroll) {
            if (abilityId != null && abilityId.getPath().equals("eight_gates") && playerRank.getLevel() < NinjaRank.JONIN.getLevel()) {
                return false;
            }
            if (abilityId != null && data.getUnlockedAbilities().contains(abilityId)) {
                return true;
            }
            if (!ability.getPrerequisites().isEmpty() && playerRank.getLevel() >= ability.getRequiredRank().getLevel()) {
                return true;
            }
            return false;
        }

        if (!ability.getPrerequisites().isEmpty()) {
            if (!ability.meetsPrerequisites(data)) {
                return false;
            }
            if (playerRank.getLevel() >= ability.getRequiredRank().getLevel()
                    || (abilityId != null && data.getUnlockedAbilities().contains(abilityId))) {
                return true;
            }
        }

        if (abilityId != null && data.getUnlockedAbilities().contains(abilityId)) {
            return true;
        }

        return playerRank.getLevel() >= ability.getRequiredRank().getLevel();
    }

    public static Set<Identifier> parseUnlockedAbilities(String unlockedJutsus) {
        HashSet<Identifier> set = new HashSet<>();
        if (unlockedJutsus != null && !unlockedJutsus.isEmpty()) {
            for (String s : unlockedJutsus.split(",")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty()) {
                    Identifier parsed = Identifier.tryParse(trimmed);
                    if (parsed != null) {
                        set.add(parsed);
                    }
                }
            }
        }
        return set;
    }

    public static String addUnlockedAbility(String current, Identifier abilityId) {
        if (abilityId == null) return current != null ? current : "";
        Set<Identifier> unlocked = parseUnlockedAbilities(current);
        if (unlocked.contains(abilityId)) {
            return current != null ? current : "";
        }
        if (current == null || current.isEmpty()) {
            return abilityId.toString();
        }
        return current + "," + abilityId;
    }

    public static String removeUnlockedAbility(String current, Identifier abilityId) {
        if (abilityId == null) return current != null ? current : "";
        Set<Identifier> unlocked = parseUnlockedAbilities(current);
        if (!unlocked.remove(abilityId)) {
            return current != null ? current : "";
        }
        StringBuilder sb = new StringBuilder();
        for (Identifier loc : unlocked) {
            if (sb.length() > 0) sb.append(",");
            sb.append(loc.toString());
        }
        return sb.toString();
    }
}
