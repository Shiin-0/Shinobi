package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.bingo.BingoHuntManager;
import com.hamzazengin.shinobi.bingo.BingoTargetDataManager;
import com.hamzazengin.shinobi.endgame.ValleyArenaManager;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossRules;
import com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/**
 * Behavioral, deterministic GameTests for Bingo Hunt lifecycle, Valley of the End arena
 * and boss rules, village defense Bingo intel deduplication, and endgame ability/reward bounds.
 */
final class EndgameAndBingoGameTests {

    private EndgameAndBingoGameTests() {
    }

    static void testBingoHuntLifecycle(GameTestHelper helper) {
        try {
            int loadedTargets = BingoTargetDataManager.size();
            if (loadedTargets != 6) {
                helper.fail("Expected 6 Bingo targets loaded, got " + loadedTargets);
                return;
            }
            var fragment = BuiltInRegistries.ITEM.getOptional(ShinobiGameTestSupport.modId("crimson_seal_fragment")).orElse(null);
            var seal = BuiltInRegistries.ITEM.getOptional(ShinobiGameTestSupport.modId("crimson_summoning_seal")).orElse(null);
            if (fragment == null || seal == null) {
                helper.fail("Missing crimson_seal_fragment or crimson_summoning_seal item registration");
                return;
            }
            var server = helper.getLevel().getServer();
            if (server == null) {
                helper.fail("Server is null during Bingo lifecycle test");
                return;
            }
            var dispatcher = server.getCommands().getDispatcher();
            for (String sub : List.of("status", "assign", "clear", "complete")) {
                if (dispatcher.findNode(List.of("shinobi", "bingo", sub)) == null) {
                    helper.fail("Missing /shinobi bingo " + sub + " command node");
                    return;
                }
            }

            // Verify pure compass, anchor, and contribution lifecycle rules in live server context
            if (BingoHuntManager.computeCompassDirection(0.0D, -100.0D) != BingoHuntManager.CompassDirection.N) {
                helper.fail("Expected North compass direction for (0, -100)");
                return;
            }
            if (BingoHuntManager.computeDistanceBand(25.0D) != BingoHuntManager.DistanceBand.CLOSE
                    || BingoHuntManager.computeDistanceBand(350.0D) != BingoHuntManager.DistanceBand.VERY_FAR) {
                helper.fail("Unexpected Bingo distance band classification");
                return;
            }
            if (!BingoHuntManager.meetsContributionThreshold(BingoHuntManager.MIN_DAMAGE_CONTRIBUTION, false)
                    || BingoHuntManager.meetsContributionThreshold(BingoHuntManager.MIN_DAMAGE_CONTRIBUTION - 1.0F, false)) {
                helper.fail("Bingo contribution threshold rule mismatch");
                return;
            }

            // Verify state cleanup guarantees zero residual entries
            UUID fakeOwner = UUID.randomUUID();
            BingoHuntManager.clearContract(server, fakeOwner);
            if (BingoHuntManager.hasActiveContract(fakeOwner)) {
                helper.fail("clearContract left residual active contract");
                return;
            }
            helper.succeed();
        } finally {
            BingoHuntManager.clearAll();
        }
    }

    static void testValleyArenaAndBossRules(GameTestHelper helper) {
        try {
            var altarBlock = BuiltInRegistries.BLOCK.getOptional(ShinobiGameTestSupport.modId("valley_altar")).orElse(null);
            var sealMapItem = BuiltInRegistries.ITEM.getOptional(ShinobiGameTestSupport.modId("valley_seal_map")).orElse(null);
            var bossType = BuiltInRegistries.ENTITY_TYPE.getOptional(ShinobiGameTestSupport.modId("akatsuki_leader_boss")).orElse(null);
            if (altarBlock == null || sealMapItem == null || bossType == null) {
                helper.fail("Missing valley_altar, valley_seal_map, or akatsuki_leader_boss registration");
                return;
            }
            var server = helper.getLevel().getServer();
            if (server == null) {
                helper.fail("Server is null during Valley Arena & boss rules test");
                return;
            }
            var dispatcher = server.getCommands().getDispatcher();
            for (String sub : List.of("status", "reset")) {
                if (dispatcher.findNode(List.of("shinobi", "arena", sub)) == null) {
                    helper.fail("Missing /shinobi arena " + sub + " command node");
                    return;
                }
            }
            if (!ValleyArenaManager.hasSummonHandler()) {
                helper.fail("ValleyArenaManager summon handler not registered");
                return;
            }
            for (String soundId : List.of(
                    "boss.akatsuki_leader.summon",
                    "boss.akatsuki_leader.gravity_pull",
                    "boss.akatsuki_leader.chibaku")) {
                if (BuiltInRegistries.SOUND_EVENT.getOptional(ShinobiGameTestSupport.modId(soundId)).isEmpty()) {
                    helper.fail("Missing sound event: " + soundId);
                    return;
                }
            }

            // Exercise ValleyArenaManager active lock, protection bounds, cooldown, and clearAll()
            BlockPos altar = new BlockPos(100, 64, 100);
            ValleyArenaManager.markArenaActiveForTesting(Level.OVERWORLD, altar, 10L);
            ValleyArenaManager.markCooldownForTesting(Level.OVERWORLD, altar, 6010L);
            if (!ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar)) {
                helper.fail("Expected test arena to be marked active");
                return;
            }
            if (!ValleyArenaManager.isWithinArenaBounds(altar, altar.offset(ValleyArenaManager.ARENA_PROTECT_RADIUS_XZ, 0, 0))
                    || ValleyArenaManager.isWithinArenaBounds(altar, altar.offset(ValleyArenaManager.ARENA_PROTECT_RADIUS_XZ + 1, 0, 0))) {
                helper.fail("Valley arena protection boundary mismatch");
                return;
            }

            // Exercise AkatsukiLeaderBossRules scaling & soft-cap bounds
            double soloHp = AkatsukiLeaderBossRules.calculateScaledMaxHealth(1);
            double quadHp = AkatsukiLeaderBossRules.calculateScaledMaxHealth(4);
            if (soloHp != AkatsukiLeaderBossRules.BASE_MAX_HEALTH || quadHp <= soloHp) {
                helper.fail("Boss health scaling bounds invalid: solo=" + soloHp + ", quad=" + quadHp);
                return;
            }
            if (AkatsukiLeaderBossRules.clampSingleHitDamage(999.0F) > AkatsukiLeaderBossRules.SINGLE_HIT_SOFT_CAP) {
                helper.fail("Boss single-hit soft cap failed to clamp excessive damage");
                return;
            }

            ValleyArenaManager.clearAll();
            if (ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar)
                    || !ValleyArenaManager.getActiveArenaKeys().isEmpty()
                    || !ValleyArenaManager.getArenaCooldownsSnapshot().isEmpty()) {
                helper.fail("ValleyArenaManager.clearAll() did not fully reset arena state");
                return;
            }
            helper.succeed();
        } finally {
            ValleyArenaManager.clearAll();
        }
    }

    static void testVillageDefenseBingoIntel(GameTestHelper helper) {
        try {
            BingoHuntManager.clearAll();
            BingoHuntManager.ensureDefenseHooksRegistered();

            String sessionKey = "konoha:" + UUID.randomUUID();
            if (!BingoHuntManager.claimDefenseIntelForSession(sessionKey)) {
                helper.fail("First intel claim for a unique defense session must succeed");
                return;
            }
            if (BingoHuntManager.claimDefenseIntelForSession(sessionKey)) {
                helper.fail("Duplicate intel claim for the same defense session must be rejected");
                return;
            }
            if (BingoHuntManager.claimDefenseIntelForSession("") || BingoHuntManager.claimDefenseIntelForSession(null)) {
                helper.fail("Blank or null session key must not claim defense intel");
                return;
            }
            BingoHuntManager.clearAll();
            if (!BingoHuntManager.claimDefenseIntelForSession(sessionKey)) {
                helper.fail("BingoHuntManager.clearAll() must reset claimed defense intel sessions");
                return;
            }
            helper.succeed();
        } finally {
            BingoHuntManager.clearAll();
        }
    }

    static void testEndgameAbilitiesAndRewards(GameTestHelper helper) {
        var rod = BuiltInRegistries.ITEM.getOptional(ShinobiGameTestSupport.modId("chakra_receiver_rod")).orElse(null);
        var cloak = BuiltInRegistries.ITEM.getOptional(ShinobiGameTestSupport.modId("akatsuki_leader_cloak")).orElse(null);
        if (rod == null || cloak == null) {
            helper.fail("Missing chakra_receiver_rod or akatsuki_leader_cloak item registration");
            return;
        }

        // Verify Chibaku Tensei progression bounds stay within configured ceilings
        double basePull = ChibakuTenseiRules.computePullRadius(0);
        double maxPull = ChibakuTenseiRules.computePullRadius(10_000);
        if (basePull < ChibakuTenseiRules.PLAYER_BASE_PULL_RADIUS || maxPull > ChibakuTenseiRules.PLAYER_MAX_PULL_RADIUS) {
            helper.fail("Chibaku pull radius out of bounds: base=" + basePull + ", max=" + maxPull);
            return;
        }
        float minMeteor = ChibakuTenseiRules.computeMeteorRadius(0);
        float maxMeteor = ChibakuTenseiRules.computeMeteorRadius(10_000);
        if (minMeteor < ChibakuTenseiRules.METEOR_MIN_RADIUS || maxMeteor > ChibakuTenseiRules.METEOR_MAX_RADIUS) {
            helper.fail("Chibaku meteor radius out of bounds: min=" + minMeteor + ", max=" + maxMeteor);
            return;
        }

        // Verify ChakraReceiverRodItem drain and cooldown helpers
        if (ChakraReceiverRodItem.computeDrainedChakra(0.0F) != 0.0F
                || ChakraReceiverRodItem.computeDrainedChakra(Float.NaN) != 0.0F
                || ChakraReceiverRodItem.computeDrainedChakra(500.0F) != ChakraReceiverRodItem.PVP_CHAKRA_DRAIN) {
            helper.fail("ChakraReceiverRodItem.computeDrainedChakra bounds mismatch");
            return;
        }
        if (!ChakraReceiverRodItem.isDisruptOnCooldown(100L, 101L)) {
            helper.fail("ChakraReceiverRodItem cooldown check failed for immediate follow-up hit");
            return;
        }
        ChakraReceiverRodItem.clearCooldowns();
        helper.succeed();
    }
}
