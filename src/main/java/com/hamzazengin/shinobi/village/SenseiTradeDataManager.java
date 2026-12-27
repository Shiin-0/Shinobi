package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.ShinobiMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Datapack-reloadable Sensei supply manager loading {@code data/shinobi/sensei_trades/<village>.json}.
 */
public class SenseiTradeDataManager extends SimpleJsonResourceReloadListener<SenseiTradeDataManager.VillageSenseiTable> {

    public record VillageSenseiTable(String village, List<SenseiTradeOffer> offers) {
        public static final Codec<VillageSenseiTable> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.optionalFieldOf("village", "konoha").forGetter(VillageSenseiTable::village),
                SenseiTradeOffer.CODEC.listOf().fieldOf("offers").forGetter(VillageSenseiTable::offers)
        ).apply(inst, VillageSenseiTable::new));
    }

    private static volatile Map<String, List<SenseiTradeOffer>> LOADED = Map.of();

    public SenseiTradeDataManager() {
        super(VillageSenseiTable.CODEC, FileToIdConverter.json("sensei_trades"));
    }

    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sensei_trades"),
                new SenseiTradeDataManager()
        );
    }

    @Override
    protected void apply(Map<Identifier, VillageSenseiTable> dataMap,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<String, List<SenseiTradeOffer>> next = new HashMap<>();
        for (Map.Entry<Identifier, VillageSenseiTable> entry : dataMap.entrySet()) {
            VillageSenseiTable table = entry.getValue();
            if (table == null || table.offers() == null) {
                continue;
            }
            String villageKey = table.village() != null && !table.village().isBlank()
                    ? table.village().trim().toLowerCase(Locale.ROOT)
                    : entry.getKey().getPath().toLowerCase(Locale.ROOT);
            List<SenseiTradeOffer> clean = new ArrayList<>();
            for (SenseiTradeOffer offer : table.offers()) {
                if (offer == null || offer.id().isEmpty()) {
                    continue;
                }
                if (SenseiTradeOffer.isForbiddenSenseiItem(offer.resultItem())) {
                    continue;
                }
                if (offer.hasSecondaryCost() && SenseiTradeOffer.isForbiddenSenseiItem(offer.secondaryItem())) {
                    continue;
                }
                clean.add(offer);
                if (clean.size() >= 16) {
                    break;
                }
            }
            next.put(villageKey, List.copyOf(clean));
        }
        LOADED = Map.copyOf(next);
    }

    public static List<SenseiTradeOffer> getOffersFor(@Nullable ShinobiVillage village) {
        if (village == null) {
            return List.of();
        }
        return LOADED.getOrDefault(village.getId(), List.of());
    }

    @Nullable
    public static SenseiTradeOffer findOffer(@Nullable ShinobiVillage village, @Nullable String offerId) {
        if (village == null || offerId == null || offerId.isBlank()) {
            return null;
        }
        for (SenseiTradeOffer offer : getOffersFor(village)) {
            if (offer.id().equals(offerId)) {
                return offer;
            }
        }
        return null;
    }
}
