package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

/**
 * Pure, deterministic hand-seal rhythm resolver (0, 1, 2, or 3 beats) mapped to
 * existing {@code seal_a}, {@code seal_b}, and {@code seal_c} audio cues.
 * Free of Minecraft rendering or sound dependencies so it can be unit-tested headlessly.
 */
public final class HandSealRhythmProfile {

    public record BeatSpec(int sealIndex, int delayTicks, long delayMs, float pitch) {
    }

    public record RhythmSpec(int beatCount, List<BeatSpec> beats, int accentColorRgb, long totalVisualDurationMs) {
        public static final RhythmSpec SILENT = new RhythmSpec(0, List.of(), 0x60A5FA, 0L);
    }

    private static final List<BeatSpec> ONE_BEAT = List.of(
            new BeatSpec(0, 0, 0L, 1.00F)
    );
    private static final List<BeatSpec> TWO_BEATS = List.of(
            new BeatSpec(0, 0, 0L, 0.98F),
            new BeatSpec(1, 2, 85L, 1.08F)
    );
    private static final List<BeatSpec> THREE_BEATS = List.of(
            new BeatSpec(0, 0, 0L, 0.94F),
            new BeatSpec(1, 2, 75L, 1.04F),
            new BeatSpec(2, 3, 150L, 1.16F)
    );

    private static final Set<String> SILENT_PATHS = Set.of(
            "leap", "water_walk"
    );
    private static final Set<String> ONE_BEAT_PATHS = Set.of(
            "kawarimi", "sharingan", "byakugan", "chakra_charge", "mystical_palm", "sage_mode",
            "shinra", "bansho_tenin"
    );
    private static final Set<String> THREE_BEAT_PATHS = Set.of(
            "stone_spikes", "water_dragon", "chidori_stream", "ash_pile_burning",
            "rasenshuriken", "kirin", "amaterasu", "tsukuyomi",
            "susanoo_ribcage", "armored_susanoo", "rinnegan", "shinra_tensei",
            "deep_forest_emergence", "summoning", "hiraishin_level_two",
            "byakugo_seal", "eight_gates_death",
            "eight_trigrams_64_palms", "shadow_sewing",
            "wood_golem", "four_violet_flames", "chibaku_tensei"
    );

    private HandSealRhythmProfile() {
    }

    public static RhythmSpec resolve(@Nullable Identifier id, @Nullable Ability ability) {
        if (ability == null) {
            return RhythmSpec.SILENT;
        }
        String path = id != null ? id.getPath() : (ability.getRegistryName() != null ? ability.getRegistryName().getPath() : "");
        return resolve(path, ability.activationType(), ability.getRequiredRank(), ability.getChakraElement(),
                ability.isUtilityAbility(), ability.isDojutsu());
    }

    public static String normalizePath(@Nullable String pathOrId) {
        if (pathOrId == null) {
            return "";
        }
        String trimmed = pathOrId.trim();
        int colon = trimmed.indexOf(':');
        return colon >= 0 ? trimmed.substring(colon + 1) : trimmed;
    }

    public static boolean hasFirstPersonVisual(@Nullable String pathOrId, @Nullable RhythmSpec spec) {
        if (spec == null || spec.beatCount() <= 0) {
            return false;
        }
        String safePath = normalizePath(pathOrId);
        return !SILENT_PATHS.contains(safePath) && !"kawarimi".equals(safePath);
    }

    public static boolean shouldSpawnHandSealSpark(@Nullable Identifier id, @Nullable Ability ability) {
        if (ability == null) {
            return false;
        }
        String path = id != null ? id.getPath()
                : (ability.getRegistryName() != null ? ability.getRegistryName().getPath() : "");
        RhythmSpec spec = resolve(id, ability);
        return hasFirstPersonVisual(path, spec);
    }

    public static RhythmSpec resolve(@Nullable String path,
                                     @Nullable Ability.ActivationType activationType,
                                     @Nullable NinjaRank requiredRank,
                                     @Nullable ChakraElement element,
                                     boolean utility,
                                     boolean dojutsu) {
        String safePath = normalizePath(path);
        int color = resolveElementAccentColor(element);

        if (SILENT_PATHS.contains(safePath)) {
            return RhythmSpec.SILENT;
        }
        if (ONE_BEAT_PATHS.contains(safePath)) {
            return new RhythmSpec(1, ONE_BEAT, color, 220L);
        }
        if (THREE_BEAT_PATHS.contains(safePath)) {
            return new RhythmSpec(3, THREE_BEATS, color, 320L);
        }

        // Smart fallback for future abilities (e.g. v1.4 Kage/clan jutsus)
        if (utility) {
            return RhythmSpec.SILENT;
        }
        if (dojutsu || activationType == Ability.ActivationType.CHANNELED) {
            return new RhythmSpec(1, ONE_BEAT, color, 220L);
        }
        if (requiredRank != null && requiredRank.getLevel() >= NinjaRank.JONIN.getLevel()) {
            return new RhythmSpec(3, THREE_BEATS, color, 320L);
        }
        return new RhythmSpec(2, TWO_BEATS, color, 270L);
    }

    public static int resolveElementAccentColor(@Nullable ChakraElement element) {
        if (element == null) {
            return 0x60A5FA;
        }
        return switch (element) {
            case FIRE -> 0xFF5522;
            case WIND -> 0x44EE88;
            case LIGHTNING -> 0x44CCFF;
            case EARTH -> 0xCC9944;
            case WATER -> 0x3388FF;
            case NONE -> 0x88CCFF;
        };
    }
}
