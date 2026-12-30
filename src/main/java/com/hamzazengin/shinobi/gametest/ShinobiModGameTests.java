package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.Consumer;

/**
 * Central NeoForge GameTest registrar for Shinobi.
 * Delegates test implementations to domain-focused package-private classes:
 * {@link SecurityAndNetworkGameTests}, {@link JutsuAndCombatGameTests},
 * {@link ItemAndBlockGameTests}, {@link WorldAndEntityGameTests},
 * {@link AssetsAndAudioGameTests}, and {@link EndgameAndBingoGameTests}.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShinobiModGameTests {

    private static final Identifier EMPTY_STRUCTURE = ShinobiGameTestSupport.modId("empty");

    private static final ResourceKey<Consumer<GameTestHelper>> FN_SECURITY_AND_RATE_LIMIT =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("security_and_rate_limit"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_JUTSU_CHAKRA_AND_COOLDOWN =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("jutsu_chakra_and_cooldown"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_MISSION_AND_PACKET_CODECS =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("mission_and_packet_codecs"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_EXPANSION_INTEGRATION =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("expansion_structures_and_entities"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_PHASE3A_BUILDING_MATERIALS =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("phase3a_building_materials"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_PHASE4A_SOUND_EVENTS =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("phase4a_sound_events"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_BINGO_HUNT_LIFECYCLE =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("bingo_hunt_lifecycle"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_VALLEY_ARENA_AND_BOSS_RULES =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("valley_arena_and_boss_rules"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_VILLAGE_DEFENSE_BINGO_INTEL =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("village_defense_bingo_intel"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_ENDGAME_ABILITIES_AND_REWARDS =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("endgame_abilities_and_rewards"));

    public static boolean isGameTestEnabled() {
        return isGameTestEnabled(
                Boolean.getBoolean("neoforge.enableGameTest"),
                System.getProperty("neoforge.enabledGameTestNamespaces", "")
        );
    }

    public static boolean isGameTestEnabled(boolean enableFlag, String enabledNamespaces) {
        if (enableFlag) {
            return true;
        }
        if (enabledNamespaces == null || enabledNamespaces.isBlank()) {
            return false;
        }
        for (String namespace : enabledNamespaces.split(",")) {
            if (ShinobiMod.MOD_ID.equals(namespace.trim())) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void registerTestFunctions(RegisterEvent event) {
        if (!isGameTestEnabled()) {
            return;
        }
        event.register(Registries.TEST_FUNCTION, helper -> {
            helper.register(FN_SECURITY_AND_RATE_LIMIT, SecurityAndNetworkGameTests::testSecurityAndRateLimit);
            helper.register(FN_JUTSU_CHAKRA_AND_COOLDOWN, JutsuAndCombatGameTests::testJutsuChakraAndCooldown);
            helper.register(FN_MISSION_AND_PACKET_CODECS, SecurityAndNetworkGameTests::testMissionAndPacketCodecs);
            helper.register(FN_EXPANSION_INTEGRATION, WorldAndEntityGameTests::testExpansionStructuresAndEntities);
            helper.register(FN_PHASE3A_BUILDING_MATERIALS, AssetsAndAudioGameTests::testPhase3ABuildingMaterials);
            helper.register(FN_PHASE4A_SOUND_EVENTS, AssetsAndAudioGameTests::phase4aSoundEventsRegistered);
            helper.register(FN_BINGO_HUNT_LIFECYCLE, EndgameAndBingoGameTests::testBingoHuntLifecycle);
            helper.register(FN_VALLEY_ARENA_AND_BOSS_RULES, EndgameAndBingoGameTests::testValleyArenaAndBossRules);
            helper.register(FN_VILLAGE_DEFENSE_BINGO_INTEL, EndgameAndBingoGameTests::testVillageDefenseBingoIntel);
            helper.register(FN_ENDGAME_ABILITIES_AND_REWARDS, EndgameAndBingoGameTests::testEndgameAbilitiesAndRewards);
        });
    }

    @SubscribeEvent
    public static void registerGameTests(RegisterGameTestsEvent event) {
        if (!isGameTestEnabled()) {
            return;
        }
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                ShinobiGameTestSupport.modId("default"),
                new TestEnvironmentDefinition.AllOf()
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("security_and_rate_limit"),
                new FunctionGameTestInstance(FN_SECURITY_AND_RATE_LIMIT, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("jutsu_chakra_and_cooldown"),
                new FunctionGameTestInstance(FN_JUTSU_CHAKRA_AND_COOLDOWN, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("mission_and_packet_codecs"),
                new FunctionGameTestInstance(FN_MISSION_AND_PACKET_CODECS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("expansion_structures_and_entities"),
                new FunctionGameTestInstance(FN_EXPANSION_INTEGRATION, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("phase3a_building_materials"),
                new FunctionGameTestInstance(FN_PHASE3A_BUILDING_MATERIALS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("phase4a_sound_events"),
                new FunctionGameTestInstance(FN_PHASE4A_SOUND_EVENTS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("bingo_hunt_lifecycle"),
                new FunctionGameTestInstance(FN_BINGO_HUNT_LIFECYCLE, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("valley_arena_and_boss_rules"),
                new FunctionGameTestInstance(FN_VALLEY_ARENA_AND_BOSS_RULES, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("village_defense_bingo_intel"),
                new FunctionGameTestInstance(FN_VILLAGE_DEFENSE_BINGO_INTEL, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("endgame_abilities_and_rewards"),
                new FunctionGameTestInstance(FN_ENDGAME_ABILITIES_AND_REWARDS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
    }
}
