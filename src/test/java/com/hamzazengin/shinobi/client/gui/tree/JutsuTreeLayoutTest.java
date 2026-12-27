package com.hamzazengin.shinobi.client.gui.tree;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterBulletAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterDragonAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless JUnit 5 tests for {@link JutsuTreeModel}, {@link JutsuTreeLayout}, and {@link NodeVisualState}.
 */
public class JutsuTreeLayoutTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, path);
    }

    private static Map<Identifier, Ability> instantiateAllRegisteredAbilities() {
        Map<Identifier, Ability> map = new HashMap<>();
        for (var entry : ShinobiAbilities.ABILITY.getEntries()) {
            Identifier key = entry.getId();
            Ability ability = entry.isBound() ? entry.get() : null;
            if (ability != null) {
                ability.setRegistryName(key);
                map.put(key, ability);
            }
        }
        return map;
    }

    private static JutsuTreeModel buildFullModel() {
        Map<Identifier, Ability> registered = instantiateAllRegisteredAbilities();
        if (!registered.isEmpty()) {
            return JutsuTreeModel.build(registered);
        }
        // Fallback for standalone unit test runs where DeferredRegister entries are not yet bound
        Map<Identifier, Ability> fallback = new HashMap<>();
        fallback.put(id("fireball"), new FireballJutsuAbility().setRegistryName(id("fireball")));
        fallback.put(id("water_bullet"), new WaterBulletAbility().setRegistryName(id("water_bullet")));
        fallback.put(id("water_dragon"), new WaterDragonAbility().setRegistryName(id("water_dragon")));
        fallback.put(id("rasengan"), new RasenganAbility().setRegistryName(id("rasengan")));
        fallback.put(id("rasenshuriken"), new RasenshurikenAbility().setRegistryName(id("rasenshuriken")));
        fallback.put(id("sharingan"), new SharinganAbility().setRegistryName(id("sharingan")));
        return JutsuTreeModel.build(fallback);
    }

    @Test
    @DisplayName("Tree model covers 100% of registered abilities exactly once across the 3 categories")
    void testFullAbilityCoverageAndSingleCategory() {
        Map<Identifier, Ability> registered = instantiateAllRegisteredAbilities();
        JutsuTreeModel model = buildFullModel();

        int expectedCount = registered.isEmpty() ? 6 : registered.size();
        assertEquals(expectedCount, model.totalNodeCount());

        int sumByCategory = 0;
        Set<Identifier> seen = new HashSet<>();
        for (JutsuTreeCategory category : JutsuTreeCategory.values()) {
            JutsuTreeLayout layout = model.layout(category, "uchiha", false);
            sumByCategory += layout.nodes().size();
            for (JutsuTreeNode node : layout.nodes()) {
                assertTrue(seen.add(node.id()), "Duplicate node in tree: " + node.id());
            }
        }
        assertEquals(model.totalNodeCount(), sumByCategory);
        assertEquals(model.allNodeIds(), seen);
    }

    @Test
    @DisplayName("Prerequisite graph is acyclic (DAG) and keeps chains inside the same category")
    void testAcyclicAndPrerequisiteEdgeIntegrity() {
        JutsuTreeModel model = buildFullModel();
        assertTrue(model.isAcyclic(), "Prerequisite graph must be a DAG");

        for (JutsuTreeEdge edge : model.allEdges()) {
            assertTrue(model.allNodeIds().contains(edge.sourceId()), "Missing prerequisite source: " + edge.sourceId());
            assertTrue(model.allNodeIds().contains(edge.targetId()), "Missing prerequisite target: " + edge.targetId());
            assertEquals(model.categoryOf(edge.sourceId()), model.categoryOf(edge.targetId()),
                    "Prerequisite chain split across categories: " + edge.sourceId() + " -> " + edge.targetId());
        }

        // Verify rasengan -> rasenshuriken stays together in CORE_AND_SPECIAL
        assertEquals(JutsuTreeCategory.CORE_AND_SPECIAL, model.categoryOf(id("rasengan")));
        assertEquals(JutsuTreeCategory.CORE_AND_SPECIAL, model.categoryOf(id("rasenshuriken")));
    }

    @Test
    @DisplayName("Layout produces zero overlapping node bounding boxes in every category and filter mode")
    void testNoOverlappingNodes() {
        JutsuTreeModel model = buildFullModel();
        for (JutsuTreeCategory category : JutsuTreeCategory.values()) {
            assertNoOverlap(model.layout(category, "uchiha", false));
            assertNoOverlap(model.layout(category, "hyuga", true));
        }
    }

    private static void assertNoOverlap(JutsuTreeLayout layout) {
        List<JutsuTreeNode> nodes = layout.nodes();
        for (int i = 0; i < nodes.size(); i++) {
            JutsuTreeNode a = nodes.get(i);
            for (int j = i + 1; j < nodes.size(); j++) {
                JutsuTreeNode b = nodes.get(j);
                assertFalse(a.intersects(b),
                        "Nodes overlap in " + layout.category() + ": " + a.id() + " vs " + b.id());
            }
        }
        // Every visible edge flows strictly left-to-right
        for (JutsuTreeEdge edge : layout.edges()) {
            JutsuTreeNode src = layout.getNode(edge.sourceId());
            JutsuTreeNode dst = layout.getNode(edge.targetId());
            if (src != null && dst != null) {
                assertTrue(dst.column() > src.column(),
                        "Edge must flow left-to-right: " + edge.sourceId() + " -> " + edge.targetId());
            }
        }
    }

    @Test
    @DisplayName("Player clan lane is ordered first in CLAN tab and myClanOnly filters to that clan")
    void testClanOrderingAndFilter() {
        Map<Identifier, Ability> sample = new HashMap<>();
        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(id("sharingan"));
        sample.put(id("sharingan"), sharingan);

        Ability mockHyuga = new Ability() {
            @Override
            public ActivationType activationType() {
                return ActivationType.INSTANT;
            }

            @Override
            public String getRequiredClanPath() {
                return "hyuga";
            }

            @Override
            public void performServer(net.minecraft.world.entity.player.Player player, com.hamzazengin.shinobi.capabilities.INinjaData ninjaData, int ticksActive) {
            }
        }.setRegistryName(id("byakugan"));
        sample.put(id("byakugan"), mockHyuga);

        JutsuTreeModel model = JutsuTreeModel.build(sample);
        JutsuTreeLayout allClans = model.layout(JutsuTreeCategory.CLAN, "hyuga", false);
        assertEquals(2, allClans.laneHeaders().size());
        assertEquals("hyuga", allClans.laneHeaders().getFirst().laneKey());

        JutsuTreeLayout myClan = model.layout(JutsuTreeCategory.CLAN, "hyuga", true);
        assertEquals(1, myClan.nodes().size());
        assertEquals(id("byakugan"), myClan.nodes().getFirst().id());
    }

    @Test
    @DisplayName("NodeVisualState resolves LOCKED, AVAILABLE, UNLOCKED, and EQUIPPED accurately")
    void testNodeVisualStateResolution() {
        Ability scrollJutsu = new RasenganAbility().setRegistryName(id("rasengan"));
        NinjaData data = new NinjaData();
        data.setRank(NinjaRank.ACADEMY_STUDENT.name());
        assertEquals(NodeVisualState.LOCKED, NodeVisualState.resolve(scrollJutsu, id("rasengan"), data));

        data.setRank(scrollJutsu.getRequiredRank().name());
        assertEquals(NodeVisualState.AVAILABLE, NodeVisualState.resolve(scrollJutsu, id("rasengan"), data));

        data.unlockAbility(id("rasengan"));
        assertEquals(NodeVisualState.UNLOCKED, NodeVisualState.resolve(scrollJutsu, id("rasengan"), data));

        data.setEquippedJutsu(2, id("rasengan"));
        assertEquals(NodeVisualState.EQUIPPED, NodeVisualState.resolve(scrollJutsu, id("rasengan"), data));
        assertEquals(2, NodeVisualState.resolveEquippedSlot(id("rasengan"), data));
    }

    @Test
    @DisplayName("Viewport hitbox respects pan offsets and strictly rejects out-of-viewport clicks")
    void testViewportHitboxAndPanClamping() {
        Ability fireball = new FireballJutsuAbility().setRegistryName(id("fireball"));
        Ability water = new WaterBulletAbility().setRegistryName(id("water_bullet"));
        assertNotEquals(ChakraElement.NONE, fireball.getChakraElement());

        JutsuTreeModel model = JutsuTreeModel.build(List.of(fireball, water));
        JutsuTreeLayout layout = model.layout(JutsuTreeCategory.ELEMENTAL, null, false);
        JutsuTreeNode node = layout.getNode(id("fireball"));
        assertNotNull(node);

        int vpX = 20;
        int vpY = 30;
        int vpW = 100;
        int vpH = 80;
        double panX = 5.0;
        double panY = 2.0;

        double screenX = vpX + node.centerX() - panX;
        double screenY = vpY + node.centerY() - panY;
        JutsuTreeNode hit = layout.findNodeAt(screenX, screenY, vpX, vpY, vpW, vpH, panX, panY);
        assertNotNull(hit);
        assertEquals(id("fireball"), hit.id());

        // Outside viewport must always return null
        assertNull(layout.findNodeAt(vpX - 1, screenY, vpX, vpY, vpW, vpH, panX, panY));
        assertNull(layout.findNodeAt(screenX, vpY - 1, vpX, vpY, vpW, vpH, panX, panY));
        assertNull(layout.findNodeAt(vpX + vpW, screenY, vpX, vpY, vpW, vpH, panX, panY));
        assertNull(layout.findNodeAt(screenX, vpY + vpH, vpX, vpY, vpW, vpH, panX, panY));

        assertEquals(0.0, layout.clampPanX(-50.0, vpW));
        assertEquals(0.0, layout.clampPanY(-50.0, vpH));
    }
}
