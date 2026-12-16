package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientMissionsSyncPacket;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads Shinobi mission definitions from DataPacks ({@code data/shinobi/missions/*.json}),
 * seeded with legacy {@link NinjaMission} defaults and synchronized to clients.
 */
public class MissionDataManager extends SimpleJsonResourceReloadListener<MissionDefinition> {

    private static final Comparator<MissionDefinition> MISSION_ORDER = Comparator
            .comparingInt((MissionDefinition m) -> rankLabelOrder(m.rankLabel()))
            .thenComparingInt(m -> m.requiredRank().getLevel())
            .thenComparing(MissionDefinition::id, String.CASE_INSENSITIVE_ORDER);

    private static volatile Map<String, MissionDefinition> MISSIONS = Map.copyOf(createDefaultMissionMap());

    public MissionDataManager() {
        super(MissionDefinition.CODEC, FileToIdConverter.json("missions"));
    }

    private static Map<String, MissionDefinition> createDefaultMissionMap() {
        Map<String, MissionDefinition> defaults = new HashMap<>();
        for (NinjaMission legacy : NinjaMission.values()) {
            MissionDefinition def = MissionDefinition.fromLegacy(legacy);
            defaults.put(def.id().toLowerCase(Locale.ROOT), def);
        }
        return defaults;
    }

    @Override
    protected void apply(Map<Identifier, MissionDefinition> dataMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, MissionDefinition> next = createDefaultMissionMap();
        if (dataMap != null) {
            for (Map.Entry<Identifier, MissionDefinition> entry : dataMap.entrySet()) {
                MissionDefinition def = entry.getValue();
                if (def == null) {
                    continue;
                }
                if (def.id().isBlank()) {
                    def = def.withId(entry.getKey().getPath());
                }
                next.put(def.id().toLowerCase(Locale.ROOT), def);
            }
        }
        MISSIONS = Map.copyOf(next);
        SORTED_MISSIONS = buildSortedList(MISSIONS);
        ShinobiMod.LOGGER.info("Loaded {} shinobi mission definitions from data packs.", MISSIONS.size());
    }

    private static volatile List<MissionDefinition> SORTED_MISSIONS = List.of();

    private static List<MissionDefinition> buildSortedList(Map<String, MissionDefinition> map) {
        List<MissionDefinition> list = new ArrayList<>(map.values());
        list.sort(MISSION_ORDER);
        return List.copyOf(list);
    }

    public static MissionDefinition get(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String key = id.trim().toLowerCase(Locale.ROOT);
        MissionDefinition def = MISSIONS.get(key);
        if (def != null) {
            return def;
        }
        NinjaMission legacy = NinjaMission.fromId(id);
        return legacy != null ? MissionDefinition.fromLegacy(legacy) : null;
    }

    public static List<MissionDefinition> getAll() {
        List<MissionDefinition> cached = SORTED_MISSIONS;
        if (cached.isEmpty() && !MISSIONS.isEmpty()) {
            cached = buildSortedList(MISSIONS);
            SORTED_MISSIONS = cached;
        }
        return cached;
    }

    public static void applySynced(List<MissionDefinition> synced) {
        Map<String, MissionDefinition> next;
        if (synced == null || synced.isEmpty()) {
            next = createDefaultMissionMap();
        } else {
            next = new HashMap<>(synced.size());
            for (MissionDefinition def : synced) {
                if (def != null && !def.id().isBlank()) {
                    next.put(def.id().toLowerCase(Locale.ROOT), def);
                }
            }
            if (next.isEmpty()) {
                next = createDefaultMissionMap();
            }
        }
        MISSIONS = Map.copyOf(next);
        SORTED_MISSIONS = buildSortedList(MISSIONS);
        ShinobiMod.LOGGER.info("Synced {} shinobi mission definitions from server.", MISSIONS.size());
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        PacketHandler.sendToPlayer(new ClientMissionsSyncPacket(getAll()), player);
    }

    public static void syncToAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        syncToAll(server.getPlayerList().getPlayers());
    }

    public static void syncToAll(Iterable<ServerPlayer> players) {
        if (players == null) {
            return;
        }
        ClientMissionsSyncPacket packet = new ClientMissionsSyncPacket(getAll());
        for (ServerPlayer player : players) {
            if (player != null) {
                var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
                String activeId = data.getActiveMissionId();
                if (activeId != null && !activeId.isEmpty() && get(activeId) == null) {
                    data.abandonMission();
                }
                PacketHandler.sendToPlayer(packet, player);
            }
        }
    }

    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "missions"), new MissionDataManager());
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        ServerPlayer joiningPlayer = event.getPlayer();
        if (joiningPlayer != null) {
            syncToPlayer(joiningPlayer);
        } else if (event.getPlayerList() != null) {
            syncToAll(event.getPlayerList().getPlayers());
        }
    }

    private static int rankLabelOrder(String rankLabel) {
        if (rankLabel == null || rankLabel.isBlank()) {
            return 99;
        }
        String upper = rankLabel.trim().toUpperCase(Locale.ROOT);
        if (upper.startsWith("D")) return 0;
        if (upper.startsWith("C")) return 1;
        if (upper.startsWith("B")) return 2;
        if (upper.startsWith("A")) return 3;
        if (upper.startsWith("S")) return 4;
        return 99;
    }
}
