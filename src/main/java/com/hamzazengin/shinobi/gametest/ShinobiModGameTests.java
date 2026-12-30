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
 * {@link ItemAndBlockGameTests}, {@link WorldAndEntityGameTests}, and {@link AssetsAndAudioGameTests}.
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
    private static final ResourceKey<Consumer<GameTestHelper>> FN_V15_PHASE1_BINGO_SMOKE =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("v15_phase1_bingo_smoke"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_V15_PHASE2_VALLEY_ARENA_SMOKE =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("v15_phase2_valley_arena_smoke"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_V15_PHASE3_BOSS_SMOKE =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("v15_phase3_boss_smoke"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_V15_PHASE4_REWARDS_SMOKE =
            ResourceKey.create(Registries.TEST_FUNCTION, ShinobiGameTestSupport.modId("v15_phase4_rewards_smoke"));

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
            helper.register(FN_V15_PHASE1_BINGO_SMOKE, ShinobiModGameTests::testV15Phase1BingoSmoke);
            helper.register(FN_V15_PHASE2_VALLEY_ARENA_SMOKE, ShinobiModGameTests::testV15Phase2ValleyArenaSmoke);
            helper.register(FN_V15_PHASE3_BOSS_SMOKE, ShinobiModGameTests::testV15Phase3BossSmoke);
            helper.register(FN_V15_PHASE4_REWARDS_SMOKE, ShinobiModGameTests::testV15Phase4RewardsSmoke);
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
                ShinobiGameTestSupport.modId("v15_phase1_bingo_smoke"),
                new FunctionGameTestInstance(FN_V15_PHASE1_BINGO_SMOKE, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("v15_phase2_valley_arena_smoke"),
                new FunctionGameTestInstance(FN_V15_PHASE2_VALLEY_ARENA_SMOKE, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("v15_phase3_boss_smoke"),
                new FunctionGameTestInstance(FN_V15_PHASE3_BOSS_SMOKE, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                ShinobiGameTestSupport.modId("v15_phase4_rewards_smoke"),
                new FunctionGameTestInstance(FN_V15_PHASE4_REWARDS_SMOKE, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
    }

    private static void testV15Phase1BingoSmoke(GameTestHelper helper) {
        int loadedTargets = com.hamzazengin.shinobi.bingo.BingoTargetDataManager.size();
        if (loadedTargets != 6) {
            helper.fail("Expected 6 Bingo targets loaded, got " + loadedTargets);
            return;
        }
        var fragment = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ShinobiGameTestSupport.modId("crimson_seal_fragment")).orElse(null);
        var seal = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ShinobiGameTestSupport.modId("crimson_summoning_seal")).orElse(null);
        if (fragment == null || seal == null) {
            helper.fail("Missing crimson_seal_fragment or crimson_summoning_seal item registration");
            return;
        }
        var server = helper.getLevel().getServer();
        if (server == null) {
            helper.fail("Server is null during Bingo smoke test");
            return;
        }
        var dispatcher = server.getCommands().getDispatcher();
        for (String sub : java.util.List.of("status", "assign", "clear", "complete")) {
            if (dispatcher.findNode(java.util.List.of("shinobi", "bingo", sub)) == null) {
                helper.fail("Missing /shinobi bingo " + sub + " command node");
                return;
            }
        }
        helper.succeed();
    }

    private static void testV15Phase2ValleyArenaSmoke(GameTestHelper helper) {
        var altarBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getOptional(ShinobiGameTestSupport.modId("valley_altar")).orElse(null);
        var sealMapItem = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ShinobiGameTestSupport.modId("valley_seal_map")).orElse(null);
        if (altarBlock == null || sealMapItem == null) {
            helper.fail("Missing valley_altar block or valley_seal_map item registration");
            return;
        }
        var server = helper.getLevel().getServer();
        if (server == null) {
            helper.fail("Server is null during Valley Arena smoke test");
            return;
        }
        var dispatcher = server.getCommands().getDispatcher();
        for (String sub : java.util.List.of("status", "reset")) {
            if (dispatcher.findNode(java.util.List.of("shinobi", "arena", sub)) == null) {
                helper.fail("Missing /shinobi arena " + sub + " command node");
                return;
            }
        }
        helper.succeed();
    }

    private static void testV15Phase3BossSmoke(GameTestHelper helper) {
        var bossType = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getOptional(ShinobiGameTestSupport.modId("akatsuki_leader_boss")).orElse(null);
        var echoType = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getOptional(ShinobiGameTestSupport.modId("path_echo")).orElse(null);
        if (bossType == null || echoType == null) {
            helper.fail("Missing akatsuki_leader_boss or path_echo entity registration");
            return;
        }
        if (!com.hamzazengin.shinobi.endgame.ValleyArenaManager.hasSummonHandler()) {
            helper.fail("ValleyArenaManager summon handler not registered");
            return;
        }
        for (String soundId : java.util.List.of(
                "boss.akatsuki_leader.summon",
                "boss.akatsuki_leader.gravity_pull",
                "boss.akatsuki_leader.chibaku")) {
            if (net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT
                    .getOptional(ShinobiGameTestSupport.modId(soundId)).isEmpty()) {
                helper.fail("Missing sound event: " + soundId);
                return;
            }
        }
        helper.succeed();
    }

    private static void testV15Phase4RewardsSmoke(GameTestHelper helper) {
        var rod = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ShinobiGameTestSupport.modId("chakra_receiver_rod")).orElse(null);
        var cloak = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ShinobiGameTestSupport.modId("akatsuki_leader_cloak")).orElse(null);
        if (rod == null || cloak == null) {
            helper.fail("Missing chakra_receiver_rod or akatsuki_leader_cloak item registration");
            return;
        }
        helper.succeed();
    }
}
