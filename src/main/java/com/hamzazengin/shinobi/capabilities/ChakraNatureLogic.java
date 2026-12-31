package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.UUID;

/**
 * Pure logic and constants for player Chakra Nature assignment, parsing, and affinity bonuses.
 */
public final class ChakraNatureLogic {

    public static final float NATURE_DAMAGE_MULTIPLIER = 1.15F;
    public static final float NATURE_COST_MULTIPLIER = 0.85F;
    public static final float NATURE_MASTERY_MULTIPLIER = 1.25F;

    private static final ChakraElement[] CORE_NATURES = {
            ChakraElement.FIRE,
            ChakraElement.WIND,
            ChakraElement.LIGHTNING,
            ChakraElement.EARTH,
            ChakraElement.WATER
    };

    private ChakraNatureLogic() {}

    /**
     * Randomly assigns a primary Chakra Nature using the supplied {@link RandomSource} while preserving
     * Uchiha (FIRE) and Senju (50% WATER / 50% EARTH) clan lineage. All other players get an equal
     * 20% chance across the 5 core natures.
     */
    public static ChakraElement assignRandomNature(@Nullable RandomSource random, @Nullable Identifier clan) {
        RandomSource rng = random != null ? random : RandomSource.create();
        String clanPath = clan != null ? clan.getPath() : "";
        if ("uchiha".equalsIgnoreCase(clanPath)) {
            return ChakraElement.FIRE;
        }
        if ("senju".equalsIgnoreCase(clanPath)) {
            return rng.nextBoolean() ? ChakraElement.WATER : ChakraElement.EARTH;
        }
        return CORE_NATURES[rng.nextInt(CORE_NATURES.length)];
    }

    /**
     * Deterministically assigns a primary Chakra Nature for a player based on UUID and clan lineage.
     * Retained for backward compatibility; new Chakra Paper discoveries use {@link #assignRandomNature}.
     */
    public static ChakraElement assignNatureForPlayer(@Nullable UUID playerUuid, @Nullable Identifier clan) {
        String clanPath = clan != null ? clan.getPath() : "";
        if ("uchiha".equalsIgnoreCase(clanPath)) {
            return ChakraElement.FIRE;
        }
        if ("senju".equalsIgnoreCase(clanPath)) {
            if (playerUuid == null) {
                return ChakraElement.WATER;
            }
            return (playerUuid.getLeastSignificantBits() % 2L == 0L)
                    ? ChakraElement.WATER
                    : ChakraElement.EARTH;
        }
        if (playerUuid == null) {
            return ChakraElement.FIRE;
        }
        int idx = Math.floorMod(playerUuid.hashCode(), CORE_NATURES.length);
        return CORE_NATURES[idx];
    }

    /**
     * Parses a persisted chakra nature string (case-insensitive) into a {@link ChakraElement},
     * defaulting to {@link ChakraElement#NONE} when blank or unrecognized.
     */
    public static ChakraElement parseNature(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return ChakraElement.NONE;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "FIRE" -> ChakraElement.FIRE;
            case "WIND" -> ChakraElement.WIND;
            case "LIGHTNING" -> ChakraElement.LIGHTNING;
            case "EARTH" -> ChakraElement.EARTH;
            case "WATER" -> ChakraElement.WATER;
            default -> ChakraElement.NONE;
        };
    }

    /**
     * Returns true when the player has discovered their chakra nature and it matches the given non-NONE element.
     */
    public static boolean hasNatureBonus(@Nullable INinjaData data, @Nullable ChakraElement element) {
        if (data == null || !data.isChakraNatureDiscovered() || element == null || element == ChakraElement.NONE) {
            return false;
        }
        return parseNature(data.getChakraNature()) == element;
    }

    /**
     * Single-point affinity check for abilities, supporting dual-nature Kekkei Genkai overrides
     * such as Mokuton ({@code WATER} or {@code EARTH}).
     */
    public static boolean hasNatureBonus(@Nullable INinjaData data, @Nullable com.hamzazengin.shinobi.abilities.Ability ability) {
        if (data == null || ability == null) {
            return false;
        }
        return ability.matchesNatureAffinity(data);
    }

    /**
     * Returns the display color associated with a chakra nature element (server- and client-safe).
     */
    public static ChatFormatting getElementColor(@Nullable ChakraElement element) {
        if (element == null) {
            return ChatFormatting.GRAY;
        }
        return switch (element) {
            case FIRE -> ChatFormatting.RED;
            case WIND -> ChatFormatting.GREEN;
            case LIGHTNING -> ChatFormatting.AQUA;
            case EARTH -> ChatFormatting.GOLD;
            case WATER -> ChatFormatting.BLUE;
            case NONE -> ChatFormatting.GRAY;
        };
    }
}
