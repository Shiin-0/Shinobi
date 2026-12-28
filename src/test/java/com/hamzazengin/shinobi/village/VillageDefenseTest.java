package com.hamzazengin.shinobi.village;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VillageDefenseTest {

    @Test
    void testWaveScalingAndLeaderSelection() {
        VillageDefenseManager.WavePlan w1Solo = VillageDefenseManager.computeWavePlan(1, 1, NinjaRank.GENIN);
        assertEquals(3, w1Solo.rogueCount());
        assertFalse(w1Solo.spawnLeader());

        VillageDefenseManager.WavePlan w1Squad = VillageDefenseManager.computeWavePlan(1, 4, NinjaRank.GENIN);
        assertEquals(6, w1Squad.rogueCount());

        VillageDefenseManager.WavePlan w2Squad = VillageDefenseManager.computeWavePlan(2, 4, NinjaRank.CHUNIN);
        assertEquals(7, w2Squad.rogueCount());

        VillageDefenseManager.WavePlan w3Genin = VillageDefenseManager.computeWavePlan(3, 1, NinjaRank.GENIN);
        assertTrue(w3Genin.spawnLeader());
        assertFalse(w3Genin.eliteAkatsukiLeader());

        VillageDefenseManager.WavePlan w3Chunin = VillageDefenseManager.computeWavePlan(3, 2, NinjaRank.CHUNIN);
        assertTrue(w3Chunin.spawnLeader());
        assertFalse(w3Chunin.eliteAkatsukiLeader());
        assertEquals(3, w3Chunin.rogueCount());

        VillageDefenseManager.WavePlan w3Jonin = VillageDefenseManager.computeWavePlan(3, 2, NinjaRank.JONIN);
        assertTrue(w3Jonin.spawnLeader());
        assertTrue(w3Jonin.eliteAkatsukiLeader());

        VillageDefenseManager.WavePlan w3Kage = VillageDefenseManager.computeWavePlan(3, 4, NinjaRank.KAGE);
        assertTrue(w3Kage.spawnLeader());
        assertTrue(w3Kage.eliteAkatsukiLeader());
    }

    @Test
    void testAntiAfkContributionAndReputationRewards() {
        assertFalse(VillageDefenseManager.meetsContributionThreshold(0, 0.0F));
        assertFalse(VillageDefenseManager.meetsContributionThreshold(0, 19.9F));
        assertTrue(VillageDefenseManager.meetsContributionThreshold(0, 20.0F));
        assertTrue(VillageDefenseManager.meetsContributionThreshold(1, 0.0F));

        assertEquals(65, VillageDefenseManager.computeVictoryReputation(false));
        assertEquals(90, VillageDefenseManager.computeVictoryReputation(true));
    }

    @Test
    void testStartEligibilityGuards() {
        assertEquals(VillageDefenseManager.StartRejectReason.NO_VILLAGE,
                VillageDefenseManager.checkStartEligibility(null, NinjaRank.GENIN, VillageReputationTier.ALLY, false, 1000L, 0L, 0));
        assertEquals(VillageDefenseManager.StartRejectReason.RANK_TOO_LOW,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.ACADEMY_STUDENT, VillageReputationTier.ALLY, false, 1000L, 0L, 0));
        assertEquals(VillageDefenseManager.StartRejectReason.REPUTATION_TOO_LOW,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.OUTSIDER, false, 1000L, 0L, 0));
        assertEquals(VillageDefenseManager.StartRejectReason.REPUTATION_TOO_LOW,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.HOSTILE, false, 1000L, 0L, 0));
        assertEquals(VillageDefenseManager.StartRejectReason.ALREADY_ACTIVE,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.ALLY, true, 1000L, 0L, 1));
        assertEquals(VillageDefenseManager.StartRejectReason.ON_COOLDOWN,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.ALLY, false, 1000L, 19000L, 0));
        assertEquals(VillageDefenseManager.StartRejectReason.SERVER_CAP_REACHED,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.ALLY, false, 1000L, 0L, VillageDefenseManager.MAX_CONCURRENT_DEFENSES));
        assertEquals(VillageDefenseManager.StartRejectReason.NONE,
                VillageDefenseManager.checkStartEligibility(ShinobiVillage.KONOHA, NinjaRank.GENIN, VillageReputationTier.ALLY, false, 20000L, 19000L, 0));
    }

    @Test
    void testTimeoutAndOutOfRangeHelpers() {
        assertFalse(VillageDefenseManager.isWaveTimedOut(1000L, 6999L));
        assertTrue(VillageDefenseManager.isWaveTimedOut(1000L, 7000L));

        assertFalse(VillageDefenseManager.isOutOfRangeExpired(-1L, 5000L));
        assertFalse(VillageDefenseManager.isOutOfRangeExpired(1000L, 1299L));
        assertTrue(VillageDefenseManager.isOutOfRangeExpired(1000L, 1300L));
    }

    @Test
    void testMissionJsonAndPacketCodec() throws Exception {
        assertEquals(NinjaMission.TargetType.DEFEND_VILLAGE, NinjaMission.TargetType.valueOf("DEFEND_VILLAGE"));

        Path jsonPath = Path.of("src/main/resources/data/shinobi/missions/c_rank_village_defense.json");
        assertTrue(Files.exists(jsonPath), "c_rank_village_defense.json must exist");
        JsonObject obj = JsonParser.parseString(Files.readString(jsonPath)).getAsJsonObject();
        assertEquals("c_rank_village_defense", obj.get("id").getAsString());
        assertEquals("DEFEND_VILLAGE", obj.get("target_type").getAsString());
        assertEquals("GENIN", obj.get("required_rank").getAsString());
        assertEquals(150, obj.get("reward_xp").getAsInt());

        ServerSenseiActionPacket pkt = new ServerSenseiActionPacket(
                ServerSenseiActionPacket.Action.START_DEFENSE, 77, "");
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerSenseiActionPacket.encode(buf, pkt);
            ServerSenseiActionPacket decoded = ServerSenseiActionPacket.decode(buf);
            assertEquals(ServerSenseiActionPacket.Action.START_DEFENSE, decoded.action());
            assertEquals(77, decoded.senseiEntityId());
        } finally {
            buf.release();
        }
    }

    @Test
    void testPhase5LangKeysPresentInAll8Locales() throws Exception {
        List<String> langs = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        List<String> required = List.of(
                "mission.shinobi.c_rank_village_defense.title",
                "mission.shinobi.objective.defend_village",
                "shinobi.gui.sensei.btn.defend",
                "shinobi.village_defense.bossbar.wave",
                "shinobi.village_defense.victory",
                "shinobi.village_defense.no_contribution",
                "shinobi.village_defense.rogue_captain"
        );
        for (String lang : langs) {
            Path p = Path.of("src/main/resources/assets/shinobi/lang/" + lang + ".json");
            JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            for (String key : required) {
                assertTrue(obj.has(key), "Missing key " + key + " in " + lang);
            }
        }
    }
}
