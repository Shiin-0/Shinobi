package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.network.c2s.ServerSelectClanPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * GameTests covering server-side security validation, rate limiting, mission lifecycle, and packet codecs.
 */
final class SecurityAndNetworkGameTests {

    private SecurityAndNetworkGameTests() {
    }

    @SuppressWarnings("removal")
    static void testSecurityAndRateLimit(GameTestHelper helper) {
        ServerSecurityValidator.resetRateLimits();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);

        helper.assertTrue(ServerSecurityValidator.validatePlayerState(player), "Live mock player must pass player state check");

        for (int i = 0; i < ServerSecurityValidator.MAX_PACKETS_PER_WINDOW; i++) {
            helper.assertTrue(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                    "Packet within rate limit window should be allowed");
        }
        helper.assertFalse(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                "Packet exceeding MAX_PACKETS_PER_WINDOW must be rejected");

        ServerSecurityValidator.clearPlayer(player.getUUID());
        helper.assertTrue(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                "Cleared player should be allowed again");

        Identifier defaultClan = ShinobiGameTestSupport.modId("shinobi");
        Identifier uchihaClan = ShinobiGameTestSupport.modId("uchiha");
        helper.assertFalse(ServerSecurityValidator.validateClanSelection(player, ninjaData, defaultClan),
                "Default shinobi clan cannot be manually selected");
        helper.assertTrue(ServerSecurityValidator.validateClanSelection(player, ninjaData, uchihaClan),
                "Valid clan should be selectable when unlocked");

        ninjaData.setClan(uchihaClan);
        ninjaData.setClanLocked(true);
        helper.assertFalse(ServerSecurityValidator.validateClanSelection(player, ninjaData, uchihaClan),
                "Locked clan must reject subsequent clan selection");

        ServerSecurityValidator.resetRateLimits();
        helper.succeed();
    }

    @SuppressWarnings("removal")
    static void testMissionAndPacketCodecs(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);

        // Mission lifecycle on ServerPlayer capability
        ninjaData.acceptMission(NinjaMission.D_RANK_PATROL);
        helper.assertValueEqual(ninjaData.getActiveMissionId(), NinjaMission.D_RANK_PATROL.getId(), "active mission id");

        for (int i = 0; i < NinjaMission.D_RANK_PATROL.getTargetCount(); i++) {
            ninjaData.incrementMissionProgress(1);
        }
        helper.assertTrue(ninjaData.claimMissionReward(), "Completed mission reward should be claimable");
        helper.assertValueEqual(ninjaData.getCompletedMissionsCount(), 1, "completed missions count");
        helper.assertValueEqual(ninjaData.getRank(), NinjaRank.ACADEMY_STUDENT.name(), "initial rank");

        // Packet codec round-trips
        Identifier expectedAbilityId = ShinobiAbilities.FIREBALL.getId();
        FriendlyByteBuf abilityBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerAbilityActivatePacket.encode(new ServerAbilityActivatePacket(expectedAbilityId), abilityBuf);
            ServerAbilityActivatePacket decodedAbility = ServerAbilityActivatePacket.decode(abilityBuf);
            helper.assertTrue(decodedAbility.type().equals(ServerAbilityActivatePacket.TYPE), "ability packet type");
            helper.assertTrue(expectedAbilityId.equals(decodedAbility.getAbilityId()), "ability packet abilityId");
        } finally {
            abilityBuf.release();
        }

        Identifier expectedClanId = ShinobiGameTestSupport.modId("uchiha");
        FriendlyByteBuf clanBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerSelectClanPacket.encode(new ServerSelectClanPacket(expectedClanId), clanBuf);
            ServerSelectClanPacket decodedClan = ServerSelectClanPacket.decode(clanBuf);
            helper.assertTrue(decodedClan.type().equals(ServerSelectClanPacket.TYPE), "clan packet type");
            helper.assertTrue(expectedClanId.equals(decodedClan.getClanId()), "clan packet clanId");
        } finally {
            clanBuf.release();
        }

        FriendlyByteBuf missionBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerMissionActionPacket.encode(
                    new ServerMissionActionPacket(ServerMissionActionPacket.Action.ACCEPT_MISSION, NinjaMission.D_RANK_PATROL.getId()),
                    missionBuf);
            ServerMissionActionPacket decodedMission = ServerMissionActionPacket.decode(missionBuf);
            helper.assertTrue(decodedMission.type().equals(ServerMissionActionPacket.TYPE), "mission packet type");
            helper.assertValueEqual(decodedMission.action(), ServerMissionActionPacket.Action.ACCEPT_MISSION, "mission packet action");
            helper.assertValueEqual(decodedMission.missionId(), NinjaMission.D_RANK_PATROL.getId(), "mission packet missionId");
        } finally {
            missionBuf.release();
        }

        FriendlyByteBuf rankBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerRankUpPacket.encode(new ServerRankUpPacket(), rankBuf);
            ServerRankUpPacket decodedRank = ServerRankUpPacket.decode(rankBuf);
            helper.assertTrue(decodedRank.type().equals(ServerRankUpPacket.TYPE), "rank packet type");
        } finally {
            rankBuf.release();
        }

        helper.succeed();
    }
}
