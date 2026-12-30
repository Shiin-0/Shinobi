package com.hamzazengin.shinobi.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Codec-backed data model for {@code data/shinobi/villager_trades/*.json}.
 * Keeps regular villagers strictly separated from Sensei/boss progression items.
 */
public record VillagerTradeDefinition(
        String role,
        String village,
        List<TradeEntry> trades
) {

    public static final Set<String> FORBIDDEN_EXACT_ITEMS = Set.of(
            "samehada",
            "gunbai_uchiwa",
            "kusanagi_sword",
            "kubikiribocho",
            "akatsuki_cloak",
            "akatsuki_leader_cloak",
            "chakra_receiver_rod",
            "sage_cloak",
            "blank_jutsu_scroll",
            "clan_rebirth_scroll",
            "summoning_contract_scroll",
            "jonin_vest",
            "sand_jonin_vest",
            "mist_jonin_vest",
            "cloud_jonin_vest",
            "rock_jonin_vest",
            "hokage_hat",
            "kazekage_hat",
            "mizukage_hat",
            "raikage_hat",
            "tsuchikage_hat"
    );

    public record TradeEntry(
            String costItem,
            int costCount,
            String resultItem,
            int resultCount,
            int maxUses,
            int xp
    ) {
        public static final Codec<TradeEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("cost_item").forGetter(TradeEntry::costItem),
                Codec.INT.optionalFieldOf("cost_count", 1).forGetter(TradeEntry::costCount),
                Codec.STRING.fieldOf("result_item").forGetter(TradeEntry::resultItem),
                Codec.INT.optionalFieldOf("result_count", 1).forGetter(TradeEntry::resultCount),
                Codec.INT.optionalFieldOf("max_uses", 12).forGetter(TradeEntry::maxUses),
                Codec.INT.optionalFieldOf("xp", 2).forGetter(TradeEntry::xp)
        ).apply(inst, TradeEntry::new));
    }

    public static final Codec<VillagerTradeDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.optionalFieldOf("role", "supplier").forGetter(VillagerTradeDefinition::role),
            Codec.STRING.optionalFieldOf("village", "all").forGetter(VillagerTradeDefinition::village),
            TradeEntry.CODEC.listOf().fieldOf("trades").forGetter(VillagerTradeDefinition::trades)
    ).apply(inst, VillagerTradeDefinition::new));

    /**
     * Checks whether an item ID is forbidden from regular villager trades (reserved for Sensei/boss progression).
     */
    public static boolean isForbiddenVillagerItem(String rawItemId) {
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
        if ("scroll_shelf".equals(path)) {
            return false;
        }
        return path.startsWith("scroll_")
                || path.startsWith("warring_states_")
                || path.endsWith("_kage_hat")
                || path.endsWith("_jonin_vest");
    }

    /**
     * Applies the Phase 1 reputation discount multiplier to emerald costs (minimum 1 emerald).
     */
    public static int applyReputationDiscount(int baseEmeraldCost, VillageReputationTier tier) {
        int safeBase = Math.max(1, baseEmeraldCost);
        if (tier == null || tier.getDiscountPercent() <= 0) {
            return safeBase;
        }
        int discounted = (int) Math.floor(safeBase * tier.getPriceMultiplier());
        return Math.max(1, discounted);
    }

    public static Identifier parseItemId(String rawId) {
        String normalized = rawId == null ? "" : rawId.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains(":")) {
            return Identifier.parse(normalized);
        }
        return Identifier.fromNamespaceAndPath("minecraft", normalized);
    }
}
