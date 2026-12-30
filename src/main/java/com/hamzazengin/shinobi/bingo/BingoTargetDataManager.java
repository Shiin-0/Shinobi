package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Datapack-reloadable manager for S-Rank Bingo targets loaded from {@code data/shinobi/bingo_targets/*.json}.
 */
public class BingoTargetDataManager extends SimpleJsonResourceReloadListener<BingoTargetDefinition> {

    private static volatile Map<String, BingoTargetDefinition> LOADED = Map.of();

    public BingoTargetDataManager() {
        super(BingoTargetDefinition.CODEC, FileToIdConverter.json("bingo_targets"));
    }

    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bingo_targets"),
                new BingoTargetDataManager()
        );
    }

    @Override
    protected void apply(Map<Identifier, BingoTargetDefinition> dataMap,
                         ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<String, BingoTargetDefinition> sorted = new TreeMap<>();
        for (Map.Entry<Identifier, BingoTargetDefinition> entry : dataMap.entrySet()) {
            BingoTargetDefinition def = entry.getValue();
            if (def == null || def.id().isBlank()) {
                continue;
            }
            sorted.put(def.id(), def);
        }
        LOADED = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }

    @Nullable
    public static BingoTargetDefinition get(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return LOADED.get(id.trim().toLowerCase(Locale.ROOT));
    }

    public static Collection<BingoTargetDefinition> getAll() {
        return LOADED.values();
    }

    public static Set<String> getIds() {
        return LOADED.keySet();
    }

    public static int size() {
        return LOADED.size();
    }

    public static List<BingoTargetDefinition> getEligibleTargets(@Nullable NinjaRank rank) {
        if (rank == null || rank.getLevel() < NinjaRank.JONIN.getLevel()) {
            return List.of();
        }
        List<BingoTargetDefinition> eligible = new ArrayList<>();
        for (BingoTargetDefinition def : LOADED.values()) {
            if (def.canAccept(rank)) {
                eligible.add(def);
            }
        }
        return List.copyOf(eligible);
    }

    /**
     * Replaces the loaded table for deterministic unit tests.
     */
    public static void setDefinitionsForTesting(Collection<BingoTargetDefinition> defs) {
        Map<String, BingoTargetDefinition> sorted = new TreeMap<>();
        if (defs != null) {
            for (BingoTargetDefinition def : defs) {
                if (def != null && !def.id().isBlank()) {
                    sorted.put(def.id(), def);
                }
            }
        }
        LOADED = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }
}
