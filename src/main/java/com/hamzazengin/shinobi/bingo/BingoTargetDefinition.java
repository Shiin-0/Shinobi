package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Data-driven S-Rank Bingo target definition loaded from {@code data/shinobi/bingo_targets/*.json}.
 */
public record BingoTargetDefinition(
        String id,
        NinjaRank minRank,
        EntityArchetype entityArchetype,
        BingoBookProfile.ElementTheme element,
        double maxHealth,
        double armor,
        int xpReward,
        int reputationReward,
        int emeraldReward,
        List<String> preferredBiomes,
        int sealFragmentCount
) {

    public enum EntityArchetype {
        ROGUE_CAPTAIN,
        AKATSUKI_VANGUARD;

        public static EntityArchetype fromString(@Nullable String raw) {
            if (raw != null && raw.trim().equalsIgnoreCase("AKATSUKI_VANGUARD")) {
                return AKATSUKI_VANGUARD;
            }
            return ROGUE_CAPTAIN;
        }
    }

    public static final Codec<BingoTargetDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("id").forGetter(BingoTargetDefinition::id),
            Codec.STRING.optionalFieldOf("minRank", "JONIN")
                    .xmap(BingoTargetDefinition::parseMinRank, NinjaRank::name)
                    .forGetter(BingoTargetDefinition::minRank),
            Codec.STRING.optionalFieldOf("entityArchetype", "ROGUE_CAPTAIN")
                    .xmap(EntityArchetype::fromString, EntityArchetype::name)
                    .forGetter(BingoTargetDefinition::entityArchetype),
            Codec.STRING.optionalFieldOf("element", "FIRE")
                    .xmap(raw -> BingoBookProfile.ElementTheme.fromNameOrSeed(raw, 0L), Enum::name)
                    .forGetter(BingoTargetDefinition::element),
            Codec.DOUBLE.optionalFieldOf("maxHealth", 180.0D).forGetter(BingoTargetDefinition::maxHealth),
            Codec.DOUBLE.optionalFieldOf("armor", 6.0D).forGetter(BingoTargetDefinition::armor),
            Codec.INT.optionalFieldOf("xpReward", 120).forGetter(BingoTargetDefinition::xpReward),
            Codec.INT.optionalFieldOf("reputationReward", 50).forGetter(BingoTargetDefinition::reputationReward),
            Codec.INT.optionalFieldOf("emeraldReward", 5).forGetter(BingoTargetDefinition::emeraldReward),
            Codec.STRING.listOf().optionalFieldOf("preferredBiomes", List.of()).forGetter(BingoTargetDefinition::preferredBiomes),
            Codec.INT.optionalFieldOf("sealFragmentCount", 1).forGetter(BingoTargetDefinition::sealFragmentCount)
    ).apply(inst, BingoTargetDefinition::new));

    public BingoTargetDefinition {
        id = id != null ? id.trim().toLowerCase(Locale.ROOT) : "";
        minRank = minRank != null ? minRank : NinjaRank.JONIN;
        entityArchetype = entityArchetype != null ? entityArchetype : EntityArchetype.ROGUE_CAPTAIN;
        element = element != null ? element : BingoBookProfile.ElementTheme.FIRE;
        maxHealth = Math.max(40.0D, Math.min(1000.0D, maxHealth));
        armor = Math.max(0.0D, Math.min(30.0D, armor));
        xpReward = Math.max(0, xpReward);
        reputationReward = Math.max(0, reputationReward);
        emeraldReward = Math.max(0, emeraldReward);
        preferredBiomes = preferredBiomes != null ? List.copyOf(preferredBiomes) : List.of();
        sealFragmentCount = Math.max(1, Math.min(8, sealFragmentCount));
    }

    public static NinjaRank parseMinRank(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return NinjaRank.JONIN;
        }
        NinjaRank parsed = NinjaRank.fromString(raw.trim().toUpperCase(Locale.ROOT));
        if (parsed.getLevel() < NinjaRank.JONIN.getLevel()) {
            return NinjaRank.JONIN;
        }
        return parsed;
    }

    public boolean canAccept(@Nullable NinjaRank rank) {
        return rank != null && rank.getLevel() >= this.minRank.getLevel();
    }

    public String getNameTranslationKey() {
        return "bingo.shinobi.target." + this.id + ".name";
    }

    public String getTitleTranslationKey() {
        return "bingo.shinobi.target." + this.id + ".title";
    }

    public Component getDisplayNameComponent() {
        return Component.translatable(getNameTranslationKey());
    }

    public Component getTitleComponent() {
        return Component.translatable(getTitleTranslationKey());
    }
}
