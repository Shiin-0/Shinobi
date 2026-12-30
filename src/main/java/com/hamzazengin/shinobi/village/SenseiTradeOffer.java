package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Set;

/**
 * Immutable data model for a single Sensei supply offer loaded from
 * {@code data/shinobi/sensei_trades/<village>.json}.
 * Strictly excludes legendary weapons/armor, Kage hats, boss catalysts,
 * {@code clan_rebirth_scroll}, and S-rank boss scrolls.
 */
public record SenseiTradeOffer(
        String id,
        String resultItem,
        int resultCount,
        int emeraldCost,
        String secondaryItem,
        int secondaryCount,
        String minTier,
        String minRank
) {

    public static final int MAX_ID_LENGTH = 64;

    public static final Set<String> FORBIDDEN_EXACT_ITEMS = Set.of(
            "samehada",
            "gunbai_uchiwa",
            "kusanagi_sword",
            "kubikiribocho",
            "akatsuki_cloak",
            "akatsuki_leader_cloak",
            "chakra_receiver_rod",
            "sage_cloak",
            "clan_rebirth_scroll",
            "scroll_rasenshuriken",
            "scroll_kirin",
            "scroll_eight_gates",
            "kage_hat",
            "hokage_hat",
            "kazekage_hat",
            "mizukage_hat",
            "raikage_hat",
            "tsuchikage_hat"
    );

    public static final Codec<SenseiTradeOffer> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("id").forGetter(SenseiTradeOffer::id),
            Codec.STRING.fieldOf("result_item").forGetter(SenseiTradeOffer::resultItem),
            Codec.INT.optionalFieldOf("result_count", 1).forGetter(SenseiTradeOffer::resultCount),
            Codec.INT.fieldOf("emerald_cost").forGetter(SenseiTradeOffer::emeraldCost),
            Codec.STRING.optionalFieldOf("secondary_item", "").forGetter(SenseiTradeOffer::secondaryItem),
            Codec.INT.optionalFieldOf("secondary_count", 0).forGetter(SenseiTradeOffer::secondaryCount),
            Codec.STRING.optionalFieldOf("min_tier", "OUTSIDER").forGetter(SenseiTradeOffer::minTier),
            Codec.STRING.optionalFieldOf("min_rank", "ACADEMY_STUDENT").forGetter(SenseiTradeOffer::minRank)
    ).apply(inst, SenseiTradeOffer::new));

    public SenseiTradeOffer {
        id = clampStr(id, MAX_ID_LENGTH);
        resultItem = clampStr(resultItem, MAX_ID_LENGTH);
        resultCount = Math.max(1, Math.min(64, resultCount));
        emeraldCost = Math.max(1, Math.min(256, emeraldCost));
        secondaryItem = clampStr(secondaryItem, MAX_ID_LENGTH);
        secondaryCount = secondaryItem.isEmpty() ? 0 : Math.max(0, Math.min(64, secondaryCount));
        minTier = minTier != null && !minTier.isBlank() ? minTier.trim().toUpperCase(Locale.ROOT) : "OUTSIDER";
        minRank = minRank != null && !minRank.isBlank() ? minRank.trim().toUpperCase(Locale.ROOT) : "ACADEMY_STUDENT";
    }

    private static String clampStr(@Nullable String s, int max) {
        if (s == null) {
            return "";
        }
        String trimmed = s.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    public VillageReputationTier resolvedMinTier() {
        for (VillageReputationTier t : VillageReputationTier.values()) {
            if (t.name().equalsIgnoreCase(this.minTier) || t.getId().equalsIgnoreCase(this.minTier)) {
                return t;
            }
        }
        return VillageReputationTier.OUTSIDER;
    }

    public NinjaRank resolvedMinRank() {
        return NinjaRank.fromString(this.minRank);
    }

    /**
     * Applies HONORED (-10%) and HERO (-20%) discounts solely to emerald_cost (minimum 1).
     * Secondary material cost remains fixed.
     */
    public int effectiveEmeraldCost(@Nullable VillageReputationTier tier) {
        if (tier == null || tier.getDiscountPercent() <= 0) {
            return this.emeraldCost;
        }
        return Math.max(1, Math.round(this.emeraldCost * tier.getPriceMultiplier()));
    }

    public boolean meetsTier(@Nullable VillageReputationTier playerTier) {
        if (playerTier == null || playerTier.isHostile()) {
            return false;
        }
        return playerTier.ordinal() >= resolvedMinTier().ordinal();
    }

    public boolean meetsRank(@Nullable NinjaRank playerRank) {
        if (playerRank == null) {
            return false;
        }
        return playerRank.getLevel() >= resolvedMinRank().getLevel();
    }

    public boolean hasSecondaryCost() {
        return !this.secondaryItem.isEmpty() && this.secondaryCount > 0;
    }

    public Identifier resultItemId() {
        return VillagerTradeDefinition.parseItemId(this.resultItem);
    }

    @Nullable
    public Identifier secondaryItemId() {
        return hasSecondaryCost() ? VillagerTradeDefinition.parseItemId(this.secondaryItem) : null;
    }

    public static boolean isForbiddenSenseiItem(@Nullable String rawItemId) {
        if (rawItemId == null || rawItemId.isBlank()) {
            return true;
        }
        String path = rawItemId.trim().toLowerCase(Locale.ROOT);
        int colon = path.indexOf(':');
        if (colon >= 0) {
            path = path.substring(colon + 1);
        }
        if (FORBIDDEN_EXACT_ITEMS.contains(path)) {
            return true;
        }
        return path.startsWith("warring_states_")
                || path.endsWith("_kage_hat")
                || path.contains("catalyst");
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.id, MAX_ID_LENGTH);
        buf.writeUtf(this.resultItem, MAX_ID_LENGTH);
        buf.writeVarInt(this.resultCount);
        buf.writeVarInt(this.emeraldCost);
        buf.writeUtf(this.secondaryItem, MAX_ID_LENGTH);
        buf.writeVarInt(this.secondaryCount);
        buf.writeUtf(this.minTier, 32);
        buf.writeUtf(this.minRank, 32);
    }

    public static SenseiTradeOffer decode(FriendlyByteBuf buf) {
        return new SenseiTradeOffer(
                buf.readUtf(MAX_ID_LENGTH),
                buf.readUtf(MAX_ID_LENGTH),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(MAX_ID_LENGTH),
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readUtf(32)
        );
    }
}
