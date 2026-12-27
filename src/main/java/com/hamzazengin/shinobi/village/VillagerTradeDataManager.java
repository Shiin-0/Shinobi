package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Datapack-reloadable trade manager loading {@code data/shinobi/villager_trades/*.json}.
 */
public class VillagerTradeDataManager extends SimpleJsonResourceReloadListener<VillagerTradeDefinition> {

    private static volatile Map<String, List<VillagerTradeDefinition.TradeEntry>> LOADED_TABLES = Map.of();

    public VillagerTradeDataManager() {
        super(VillagerTradeDefinition.CODEC, FileToIdConverter.json("villager_trades"));
    }

    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "villager_trades"),
                new VillagerTradeDataManager()
        );
    }

    @Override
    protected void apply(Map<Identifier, VillagerTradeDefinition> dataMap,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<String, List<VillagerTradeDefinition.TradeEntry>> next = new HashMap<>();
        for (VillagerTradeDefinition def : dataMap.values()) {
            if (def == null || def.trades() == null || def.trades().isEmpty()) {
                continue;
            }
            String key = bucketKey(def.role(), def.village());
            List<VillagerTradeDefinition.TradeEntry> bucket = next.computeIfAbsent(key, k -> new ArrayList<>());
            for (VillagerTradeDefinition.TradeEntry entry : def.trades()) {
                if (VillagerTradeDefinition.isForbiddenVillagerItem(entry.resultItem())
                        || VillagerTradeDefinition.isForbiddenVillagerItem(entry.costItem())) {
                    continue;
                }
                bucket.add(entry);
            }
        }
        Map<String, List<VillagerTradeDefinition.TradeEntry>> frozen = new HashMap<>();
        for (Map.Entry<String, List<VillagerTradeDefinition.TradeEntry>> e : next.entrySet()) {
            frozen.put(e.getKey(), List.copyOf(e.getValue()));
        }
        LOADED_TABLES = Map.copyOf(frozen);
    }

    private static String bucketKey(String role, String village) {
        String r = role == null ? "supplier" : role.trim().toLowerCase(Locale.ROOT);
        String v = village == null ? "all" : village.trim().toLowerCase(Locale.ROOT);
        return r + ":" + v;
    }

    public static List<VillagerTradeDefinition.TradeEntry> getEntriesFor(ShinobiVillagerEntity.VillagerRole role,
                                                                         VillageNinjaEntity.VillageType villageType) {
        if (role == ShinobiVillagerEntity.VillagerRole.CIVILIAN) {
            return List.of();
        }
        String roleId = role.getId();
        String villageId = (villageType != null ? villageType : VillageNinjaEntity.VillageType.KONOHA).getId();
        Map<String, List<VillagerTradeDefinition.TradeEntry>> tables = LOADED_TABLES;
        List<VillagerTradeDefinition.TradeEntry> merged = new ArrayList<>();
        merged.addAll(tables.getOrDefault(bucketKey(roleId, "all"), List.of()));
        merged.addAll(tables.getOrDefault(bucketKey(roleId, villageId), List.of()));
        merged.addAll(tables.getOrDefault(bucketKey("all", villageId), List.of()));
        return merged;
    }

    public static MerchantOffers buildOffers(ShinobiVillagerEntity.VillagerRole role,
                                             VillageNinjaEntity.VillageType villageType,
                                             VillageReputationTier tier) {
        MerchantOffers offers = new MerchantOffers();
        List<VillagerTradeDefinition.TradeEntry> entries = getEntriesFor(role, villageType);
        for (VillagerTradeDefinition.TradeEntry entry : entries) {
            if (VillagerTradeDefinition.isForbiddenVillagerItem(entry.resultItem())) {
                continue;
            }
            Item costItem = BuiltInRegistries.ITEM.getOptional(VillagerTradeDefinition.parseItemId(entry.costItem())).orElse(null);
            Item resultItem = BuiltInRegistries.ITEM.getOptional(VillagerTradeDefinition.parseItemId(entry.resultItem())).orElse(null);
            if (costItem == null || resultItem == null) {
                continue;
            }
            int costCount = Math.max(1, entry.costCount());
            if (costItem == Items.EMERALD) {
                costCount = VillagerTradeDefinition.applyReputationDiscount(costCount, tier);
            }
            offers.add(new MerchantOffer(
                    new ItemCost(costItem, costCount),
                    Optional.empty(),
                    new ItemStack(resultItem, Math.max(1, entry.resultCount())),
                    Math.max(1, entry.maxUses()),
                    Math.max(0, entry.xp()),
                    0.05F
            ));
        }
        return offers;
    }
}
