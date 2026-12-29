package com.hamzazengin.shinobi.client.gui.tree;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure, data-driven jutsu tree model and deterministic DAG layout builder.
 * Free of Minecraft UI rendering dependencies so it can be unit-tested headlessly.
 */
public final class JutsuTreeModel {

    public static final int NODE_WIDTH = 74;
    public static final int NODE_HEIGHT = 26;
    public static final int COL_GAP = 16;
    public static final int ROW_GAP = 6;
    public static final int LANE_HEADER_HEIGHT = 12;
    public static final int LANE_GAP = 10;
    public static final int CANVAS_PAD_X = 8;
    public static final int CANVAS_PAD_Y = 8;

    private static final List<String> ELEMENT_LANE_ORDER = List.of(
            "fire", "water", "earth", "wind", "lightning"
    );
    private static final List<String> CANONICAL_CLAN_ORDER = List.of(
            "uchiha", "hyuga", "uzumaki", "nara", "senju", "kaguya"
    );
    private static final List<String> CORE_LANE_ORDER = List.of(
            "utility", "core", "medical", "forbidden"
    );

    private static final Set<String> MEDICAL_PATHS = Set.of(
            "mystical_palm", "chakra_scalpel", "byakugo_seal"
    );
    private static final Set<String> FORBIDDEN_PATHS = Set.of(
            "eight_gates", "eight_gates_death"
    );

    private record Entry(
            Identifier id,
            Ability ability,
            JutsuTreeCategory category,
            String laneKey,
            NinjaRank requiredRank,
            @Nullable String requiredClanPath,
            boolean scrollRequired
    ) {
    }

    private final Map<Identifier, Entry> entriesById;
    private final Map<JutsuTreeCategory, List<Entry>> entriesByCategory;
    private final List<JutsuTreeEdge> allEdges;

    private JutsuTreeModel(Map<Identifier, Entry> entriesById,
                           Map<JutsuTreeCategory, List<Entry>> entriesByCategory,
                           List<JutsuTreeEdge> allEdges) {
        this.entriesById = Collections.unmodifiableMap(entriesById);
        this.entriesByCategory = Collections.unmodifiableMap(entriesByCategory);
        this.allEdges = Collections.unmodifiableList(allEdges);
    }

    public static JutsuTreeModel buildFromRegistry() {
        Map<Identifier, Ability> map = new LinkedHashMap<>();
        for (var entry : ShinobiAbilities.ABILITY.getEntries()) {
            if (entry.isBound()) {
                Identifier id = entry.getId();
                Ability ability = entry.get();
                if (ability.getRegistryName() == null) {
                    ability.setRegistryName(id);
                }
                map.put(id, ability);
            }
        }
        return build(map);
    }

    public static JutsuTreeModel build(Collection<? extends Ability> abilities) {
        Map<Identifier, Ability> map = new LinkedHashMap<>();
        if (abilities != null) {
            for (Ability ability : abilities) {
                if (ability == null) {
                    continue;
                }
                Identifier id = ability.getRegistryName();
                if (id != null) {
                    map.put(id, ability);
                }
            }
        }
        return build(map);
    }

    public static JutsuTreeModel build(Map<Identifier, ? extends Ability> abilitiesById) {
        Map<Identifier, Ability> safeMap = new LinkedHashMap<>();
        if (abilitiesById != null) {
            for (var e : abilitiesById.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    safeMap.put(e.getKey(), e.getValue());
                }
            }
        }

        // First pass: assign preliminary category (ignoring cross-category prerequisites)
        Map<Identifier, JutsuTreeCategory> categoryMap = new HashMap<>();
        Map<Identifier, String> clanPathMap = new HashMap<>();
        for (var e : safeMap.entrySet()) {
            Identifier id = e.getKey();
            Ability ability = e.getValue();
            String clanPath = JutsuUnlockRules.getEffectiveRequiredClanPath(ability, id);
            clanPathMap.put(id, clanPath);
            if (clanPath != null && !clanPath.isBlank() && !"shinobi".equals(clanPath)) {
                categoryMap.put(id, JutsuTreeCategory.CLAN);
            } else if ("shinobi".equals(clanPath)) {
                categoryMap.put(id, JutsuTreeCategory.CORE_AND_SPECIAL);
            } else if (ability.getChakraElement() != null && ability.getChakraElement() != ChakraElement.NONE) {
                categoryMap.put(id, JutsuTreeCategory.ELEMENTAL);
            } else {
                categoryMap.put(id, JutsuTreeCategory.CORE_AND_SPECIAL);
            }
        }

        // Keep non-clan prerequisite chains intact: if an elemental node depends on a core node
        // (e.g. rasengan -> rasenshuriken), place the dependent node in CORE_AND_SPECIAL.
        boolean changed = true;
        int guard = 0;
        while (changed && guard++ <= safeMap.size() + 1) {
            changed = false;
            for (var e : safeMap.entrySet()) {
                Identifier id = e.getKey();
                if (categoryMap.get(id) != JutsuTreeCategory.ELEMENTAL) {
                    continue;
                }
                for (Identifier prereqId : e.getValue().getPrerequisites()) {
                    if (prereqId != null && categoryMap.get(prereqId) == JutsuTreeCategory.CORE_AND_SPECIAL) {
                        categoryMap.put(id, JutsuTreeCategory.CORE_AND_SPECIAL);
                        changed = true;
                        break;
                    }
                }
            }
        }

        Map<Identifier, Entry> entriesById = new LinkedHashMap<>();
        Map<JutsuTreeCategory, List<Entry>> entriesByCategory = new EnumMap<>(JutsuTreeCategory.class);
        for (JutsuTreeCategory cat : JutsuTreeCategory.values()) {
            entriesByCategory.put(cat, new ArrayList<>());
        }

        List<Identifier> sortedIds = new ArrayList<>(safeMap.keySet());
        sortedIds.sort(Comparator.comparing(Identifier::toString));

        for (Identifier id : sortedIds) {
            Ability ability = safeMap.get(id);
            JutsuTreeCategory category = categoryMap.get(id);
            String clanPath = clanPathMap.get(id);
            String laneKey = resolveLaneKey(category, id, ability, clanPath);
            NinjaRank requiredRank = ability.getRequiredRank();
            boolean scrollRequired = JutsuUnlockRules.isEffectivelyScrollRequired(ability, id);
            Entry entry = new Entry(id, ability, category, laneKey, requiredRank, clanPath, scrollRequired);
            entriesById.put(id, entry);
            entriesByCategory.get(category).add(entry);
        }

        List<JutsuTreeEdge> allEdges = new ArrayList<>();
        for (Identifier id : sortedIds) {
            Ability ability = safeMap.get(id);
            int requiredMastery = ability.getRequiredMastery();
            for (Identifier prereqId : ability.getPrerequisites()) {
                if (prereqId != null) {
                    allEdges.add(new JutsuTreeEdge(prereqId, id, requiredMastery));
                }
            }
        }

        return new JutsuTreeModel(entriesById, entriesByCategory, allEdges);
    }

    private static String resolveLaneKey(JutsuTreeCategory category, Identifier id, Ability ability, @Nullable String clanPath) {
        return switch (category) {
            case ELEMENTAL -> {
                ChakraElement el = ability.getChakraElement();
                yield (el != null && el != ChakraElement.NONE) ? el.getName() : "fire";
            }
            case CLAN -> clanPath != null && !clanPath.isBlank() ? clanPath : "other";
            case CORE_AND_SPECIAL -> {
                if (ability.isUtilityAbility()) {
                    yield "utility";
                }
                String path = id.getPath();
                if (MEDICAL_PATHS.contains(path)) {
                    yield "medical";
                }
                if (FORBIDDEN_PATHS.contains(path)) {
                    yield "forbidden";
                }
                yield "core";
            }
        };
    }

    public int totalNodeCount() {
        return this.entriesById.size();
    }

    public Set<Identifier> allNodeIds() {
        return this.entriesById.keySet();
    }

    @Nullable
    public JutsuTreeCategory categoryOf(@Nullable Identifier id) {
        Entry entry = id != null ? this.entriesById.get(id) : null;
        return entry != null ? entry.category() : null;
    }

    public List<JutsuTreeEdge> allEdges() {
        return this.allEdges;
    }

    public int nodeCount(JutsuTreeCategory category) {
        return this.entriesByCategory.getOrDefault(category, List.of()).size();
    }

    /**
     * Checks that the prerequisite graph contains no directed cycles (Kahn's algorithm).
     */
    public boolean isAcyclic() {
        Map<Identifier, Integer> inDegree = new HashMap<>();
        Map<Identifier, List<Identifier>> adjacency = new HashMap<>();
        for (Identifier id : this.entriesById.keySet()) {
            inDegree.put(id, 0);
            adjacency.put(id, new ArrayList<>());
        }
        for (JutsuTreeEdge edge : this.allEdges) {
            if (!this.entriesById.containsKey(edge.sourceId()) || !this.entriesById.containsKey(edge.targetId())) {
                continue;
            }
            adjacency.get(edge.sourceId()).add(edge.targetId());
            inDegree.merge(edge.targetId(), 1, Integer::sum);
        }
        Deque<Identifier> queue = new ArrayDeque<>();
        for (var e : inDegree.entrySet()) {
            if (e.getValue() == 0) {
                queue.add(e.getKey());
            }
        }
        int visited = 0;
        while (!queue.isEmpty()) {
            Identifier current = queue.poll();
            visited++;
            for (Identifier next : adjacency.getOrDefault(current, List.of())) {
                int remaining = inDegree.merge(next, -1, Integer::sum);
                if (remaining == 0) {
                    queue.add(next);
                }
            }
        }
        return visited == this.entriesById.size();
    }

    public JutsuTreeLayout layout(JutsuTreeCategory category, @Nullable String playerClanPath, boolean myClanOnly) {
        List<Entry> categoryEntries = this.entriesByCategory.getOrDefault(category, List.of());

        List<Entry> visibleEntries = new ArrayList<>();
        if (category == JutsuTreeCategory.CLAN && myClanOnly && playerClanPath != null && !playerClanPath.isBlank()) {
            for (Entry entry : categoryEntries) {
                if (playerClanPath.equals(entry.laneKey())) {
                    visibleEntries.add(entry);
                }
            }
        } else {
            visibleEntries.addAll(categoryEntries);
        }

        Set<Identifier> visibleIds = new LinkedHashSet<>();
        for (Entry entry : visibleEntries) {
            visibleIds.add(entry.id());
        }

        // Compute deterministic columns using prerequisite depth and rank level
        Map<Identifier, Integer> columnById = new HashMap<>();
        for (Entry entry : visibleEntries) {
            columnById.put(entry.id(), Math.max(0, entry.requiredRank().getLevel()));
        }
        List<JutsuTreeEdge> visibleEdges = new ArrayList<>();
        for (JutsuTreeEdge edge : this.allEdges) {
            if (visibleIds.contains(edge.sourceId()) && visibleIds.contains(edge.targetId())) {
                visibleEdges.add(edge);
            }
        }
        boolean colChanged = true;
        int iterGuard = 0;
        while (colChanged && iterGuard++ <= visibleEntries.size() + 1) {
            colChanged = false;
            for (JutsuTreeEdge edge : visibleEdges) {
                int parentCol = columnById.getOrDefault(edge.sourceId(), 0);
                int currentCol = columnById.getOrDefault(edge.targetId(), 0);
                if (currentCol <= parentCol) {
                    columnById.put(edge.targetId(), parentCol + 1);
                    colChanged = true;
                }
            }
        }

        // Compress unused empty columns inside this category view for compact display
        TreeSet<Integer> usedCols = new TreeSet<>(columnById.values());
        Map<Integer, Integer> compactColMap = new HashMap<>();
        int compactIdx = 0;
        for (int rawCol : usedCols) {
            compactColMap.put(rawCol, compactIdx++);
        }
        for (Entry entry : visibleEntries) {
            columnById.put(entry.id(), compactColMap.getOrDefault(columnById.get(entry.id()), 0));
        }

        // Group entries by lane
        Map<String, List<Entry>> byLane = new LinkedHashMap<>();
        for (Entry entry : visibleEntries) {
            byLane.computeIfAbsent(entry.laneKey(), k -> new ArrayList<>()).add(entry);
        }

        List<String> orderedLanes = resolveOrderedLanes(category, byLane.keySet(), playerClanPath);

        List<JutsuTreeNode> nodes = new ArrayList<>();
        Map<Identifier, JutsuTreeNode> nodesById = new LinkedHashMap<>();
        List<JutsuTreeLayout.LaneHeader> laneHeaders = new ArrayList<>();

        int currentY = CANVAS_PAD_Y;
        int maxCol = 0;

        for (String laneKey : orderedLanes) {
            List<Entry> laneEntries = byLane.get(laneKey);
            if (laneEntries == null || laneEntries.isEmpty()) {
                continue;
            }

            Map<Integer, List<Entry>> byCol = new LinkedHashMap<>();
            for (Entry entry : laneEntries) {
                int col = columnById.getOrDefault(entry.id(), 0);
                maxCol = Math.max(maxCol, col);
                byCol.computeIfAbsent(col, k -> new ArrayList<>()).add(entry);
            }

            int maxRowsInLane = 1;
            for (List<Entry> colEntries : byCol.values()) {
                colEntries.sort(Comparator
                        .comparingInt((Entry e) -> e.requiredRank().getLevel())
                        .thenComparing(e -> e.id().getPath()));
                maxRowsInLane = Math.max(maxRowsInLane, colEntries.size());
            }

            int headerY = currentY;
            int nodesStartY = headerY + LANE_HEADER_HEIGHT;
            int laneNodesHeight = maxRowsInLane * NODE_HEIGHT + Math.max(0, maxRowsInLane - 1) * ROW_GAP;
            laneHeaders.add(new JutsuTreeLayout.LaneHeader(laneKey, headerY, LANE_HEADER_HEIGHT + laneNodesHeight));

            for (var colEntry : byCol.entrySet()) {
                int col = colEntry.getKey();
                List<Entry> colEntries = colEntry.getValue();
                for (int row = 0; row < colEntries.size(); row++) {
                    Entry e = colEntries.get(row);
                    int x = CANVAS_PAD_X + col * (NODE_WIDTH + COL_GAP);
                    int y = nodesStartY + row * (NODE_HEIGHT + ROW_GAP);
                    JutsuTreeNode node = new JutsuTreeNode(
                            e.id(),
                            e.ability(),
                            e.category(),
                            e.laneKey(),
                            col,
                            row,
                            x,
                            y,
                            NODE_WIDTH,
                            NODE_HEIGHT,
                            e.requiredRank(),
                            e.requiredClanPath(),
                            e.scrollRequired(),
                            e.ability().isWheelEquippable(),
                            e.ability().isDojutsu(),
                            e.ability().isUtilityAbility(),
                            e.ability().getChakraElement()
                    );
                    nodes.add(node);
                    nodesById.put(e.id(), node);
                }
            }

            currentY = nodesStartY + laneNodesHeight + LANE_GAP;
        }

        int contentWidth = visibleEntries.isEmpty()
                ? 0
                : CANVAS_PAD_X * 2 + (maxCol + 1) * NODE_WIDTH + maxCol * COL_GAP;
        int contentHeight = visibleEntries.isEmpty()
                ? 0
                : currentY - LANE_GAP + CANVAS_PAD_Y;

        return new JutsuTreeLayout(category, nodes, nodesById, visibleEdges, laneHeaders, contentWidth, contentHeight);
    }

    private static List<String> resolveOrderedLanes(JutsuTreeCategory category,
                                                    Set<String> presentLanes,
                                                    @Nullable String playerClanPath) {
        List<String> result = new ArrayList<>();
        if (category == JutsuTreeCategory.CLAN) {
            if (playerClanPath != null && presentLanes.contains(playerClanPath)) {
                result.add(playerClanPath);
            }
            for (String clan : CANONICAL_CLAN_ORDER) {
                if (presentLanes.contains(clan) && !result.contains(clan)) {
                    result.add(clan);
                }
            }
        } else if (category == JutsuTreeCategory.ELEMENTAL) {
            for (String elem : ELEMENT_LANE_ORDER) {
                if (presentLanes.contains(elem)) {
                    result.add(elem);
                }
            }
        } else {
            for (String core : CORE_LANE_ORDER) {
                if (presentLanes.contains(core)) {
                    result.add(core);
                }
            }
        }

        TreeSet<String> remaining = new TreeSet<>(presentLanes);
        remaining.removeAll(result);
        result.addAll(remaining);
        return result;
    }
}
