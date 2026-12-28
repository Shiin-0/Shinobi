package com.hamzazengin.shinobi.village;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.jutsus.WaterEncampmentWallAbility;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket;
import com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SenseiSystemTest {

    @Test
    void allFiveSenseiTradeJsonFilesAreValidAndRespectForbiddenItems() throws IOException {
        Path dir = Path.of("src/main/resources/data/shinobi/sensei_trades");
        assertTrue(Files.isDirectory(dir), "Missing sensei_trades directory");

        for (ShinobiVillage village : ShinobiVillage.values()) {
            Path file = dir.resolve(village.getId() + ".json");
            assertTrue(Files.isRegularFile(file), "Missing Sensei trade file: " + file);
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(village.getId(), root.get("village").getAsString());
            JsonArray offers = root.getAsJsonArray("offers");
            assertTrue(offers.size() >= 6 && offers.size() <= 16, file.getFileName() + " offer count out of range");

            Set<String> seenIds = new HashSet<>();
            for (JsonElement el : offers) {
                JsonObject obj = el.getAsJsonObject();
                String id = obj.get("id").getAsString();
                assertTrue(seenIds.add(id), "Duplicate offer id '" + id + "' in " + file.getFileName());
                String resultItem = obj.get("result_item").getAsString();
                assertFalse(SenseiTradeOffer.isForbiddenSenseiItem(resultItem),
                        "Forbidden result item '" + resultItem + "' in " + file.getFileName());
                if (obj.has("secondary_item")) {
                    String secondary = obj.get("secondary_item").getAsString();
                    assertFalse(SenseiTradeOffer.isForbiddenSenseiItem(secondary),
                            "Forbidden secondary item '" + secondary + "' in " + file.getFileName());
                }
                assertTrue(obj.get("emerald_cost").getAsInt() >= 1);
            }
        }
    }

    @Test
    void forbiddenItemGuardRejectsAllRedLineItems() {
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:samehada"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:gunbai_uchiwa"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:kusanagi_sword"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:kubikiribocho"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:akatsuki_cloak"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:sage_cloak"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:warring_states_armor"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:hokage_hat"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:kazekage_hat"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:clan_rebirth_scroll"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:scroll_rasenshuriken"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:scroll_kirin"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:scroll_eight_gates"));
        assertTrue(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:boss_catalyst"));

        assertFalse(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:headband_leaf"));
        assertFalse(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:jonin_vest"));
        assertFalse(SenseiTradeOffer.isForbiddenSenseiItem("shinobi:blank_jutsu_scroll"));
    }

    @Test
    void discountsApplyOnlyToEmeraldsAndTierRankLocksWork() {
        SenseiTradeOffer offer = new SenseiTradeOffer(
                "test_vest", "shinobi:jonin_vest", 1, 30, "shinobi:chakra_metal", 4, "HERO", "JONIN");
        assertEquals(30, offer.effectiveEmeraldCost(VillageReputationTier.OUTSIDER));
        assertEquals(30, offer.effectiveEmeraldCost(VillageReputationTier.ALLY));
        assertEquals(27, offer.effectiveEmeraldCost(VillageReputationTier.HONORED));
        assertEquals(24, offer.effectiveEmeraldCost(VillageReputationTier.HERO));
        assertEquals(4, offer.secondaryCount());

        SenseiTradeOffer cheap = new SenseiTradeOffer("cheap", "shinobi:chakra_paper", 1, 1, "", 0, "OUTSIDER", "ACADEMY_STUDENT");
        assertEquals(1, cheap.effectiveEmeraldCost(VillageReputationTier.HERO));

        assertFalse(offer.meetsTier(VillageReputationTier.HOSTILE));
        assertFalse(offer.meetsTier(VillageReputationTier.HONORED));
        assertTrue(offer.meetsTier(VillageReputationTier.HERO));
        assertFalse(offer.meetsRank(NinjaRank.CHUNIN));
        assertTrue(offer.meetsRank(NinjaRank.JONIN));
        assertTrue(offer.meetsRank(NinjaRank.KAGE));
    }

    @Test
    void trainingDiminishingReturnsSynergyUtilityExclusionAndDailyCap() {
        // Diminishing returns T1..T5
        int t1 = SenseiTrainingHelper.computeBaseMasteryGain(0);
        int t2 = SenseiTrainingHelper.computeBaseMasteryGain(100);
        int t3 = SenseiTrainingHelper.computeBaseMasteryGain(250);
        int t4 = SenseiTrainingHelper.computeBaseMasteryGain(500);
        int t5 = SenseiTrainingHelper.computeBaseMasteryGain(900);
        assertTrue(t1 > t2 && t2 > t3 && t3 > t4 && t4 > t5);

        // +25% village element synergy
        assertTrue(SenseiTrainingHelper.hasVillageSynergy(ChakraElement.FIRE, ShinobiVillage.KONOHA));
        assertFalse(SenseiTrainingHelper.hasVillageSynergy(ChakraElement.WATER, ShinobiVillage.KONOHA));
        assertFalse(SenseiTrainingHelper.hasVillageSynergy(ChakraElement.NONE, ShinobiVillage.KONOHA));
        assertEquals(30, SenseiTrainingHelper.computeMasteryGain(0, true));
        assertEquals(24, SenseiTrainingHelper.computeMasteryGain(0, false));

        // Utility exclusion
        assertFalse(SenseiTrainingHelper.isTrainableAbilityId(Identifier.fromNamespaceAndPath("shinobi", "leap")));
        assertFalse(SenseiTrainingHelper.isTrainableAbilityId(Identifier.fromNamespaceAndPath("shinobi", "water_walk")));
        assertFalse(SenseiTrainingHelper.isTrainableAbilityId(Identifier.fromNamespaceAndPath("shinobi", "chakra_charge")));
        assertTrue(SenseiTrainingHelper.isTrainableAbilityId(Identifier.fromNamespaceAndPath("shinobi", "fireball")));

        // Daily 2-session cap & game-day reset
        CompoundTag tag = new CompoundTag();
        assertEquals(0, SenseiTrainingHelper.getSessionsUsedToday(tag, 100L));
        SenseiTrainingHelper.recordSessionUsed(tag, 100L);
        assertEquals(1, SenseiTrainingHelper.getSessionsUsedToday(tag, 500L));
        SenseiTrainingHelper.recordSessionUsed(tag, 12000L);
        assertEquals(2, SenseiTrainingHelper.getSessionsUsedToday(tag, 23999L));
        assertEquals(0, SenseiTrainingHelper.getSessionsUsedToday(tag, 24000L));
        assertEquals(23900L, SenseiTrainingHelper.ticksUntilDailyReset(100L));
    }

    @Test
    void rankUnlockedJutsuIsTrainableWithoutScrollEntry() {
        Identifier waterWallId = Identifier.fromNamespaceAndPath("shinobi", "water_encampment_wall");
        WaterEncampmentWallAbility waterWall = new WaterEncampmentWallAbility();
        waterWall.setRegistryName(waterWallId);

        NinjaData chunin = new NinjaData(true);
        chunin.setRank(NinjaRank.CHUNIN.name());
        assertFalse(chunin.getUnlockedAbilities().contains(waterWallId),
                "Rank-unlocked jutsu should not require a scroll entry in unlockedAbilities");
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(chunin, waterWall, waterWallId));
        assertTrue(SenseiTrainingHelper.isTrainableAbility(waterWall, chunin.getMastery(waterWallId)));
    }

    @Test
    void senseiPacketCodecsRoundTripCleanly() {
        SenseiTradeOffer offer = new SenseiTradeOffer(
                "kiri_tanto", "shinobi:anbu_tanto", 1, 30, "shinobi:chakra_metal", 3, "HERO", "JONIN");
        ClientOpenSenseiScreenPacket open = new ClientOpenSenseiScreenPacket(
                42, "kiri", 610, 1, 2, 18000L, List.of(offer), "shinobi.sensei.feedback.bought", false);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientOpenSenseiScreenPacket.encode(buf, open);
            ClientOpenSenseiScreenPacket decoded = ClientOpenSenseiScreenPacket.decode(buf);
            assertEquals(ClientOpenSenseiScreenPacket.TYPE, decoded.type());
            assertEquals(42, decoded.senseiEntityId());
            assertEquals("kiri", decoded.villageId());
            assertEquals(610, decoded.reputationScore());
            assertEquals(1, decoded.sessionsUsedToday());
            assertEquals(1, decoded.offers().size());
            assertEquals("kiri_tanto", decoded.offers().get(0).id());
            assertEquals("shinobi.sensei.feedback.bought", decoded.feedbackKey());
            assertFalse(decoded.feedbackError());
        } finally {
            buf.release();
        }

        ServerSenseiActionPacket act = new ServerSenseiActionPacket(
                ServerSenseiActionPacket.Action.TRAIN_JUTSU, 42, "shinobi:water_bullet");
        FriendlyByteBuf actBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerSenseiActionPacket.encode(actBuf, act);
            ServerSenseiActionPacket decoded = ServerSenseiActionPacket.decode(actBuf);
            assertEquals(ServerSenseiActionPacket.TYPE, decoded.type());
            assertEquals(ServerSenseiActionPacket.Action.TRAIN_JUTSU, decoded.action());
            assertEquals(42, decoded.senseiEntityId());
            assertEquals("shinobi:water_bullet", decoded.targetId());
        } finally {
            actBuf.release();
        }
    }

    @Test
    void allNewPhase4KeysExistInAllEightLocales() throws IOException {
        List<String> locales = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        List<String> keys = List.of(
                "shinobi.gui.sensei.title",
                "shinobi.gui.sensei.tab.supply",
                "shinobi.gui.sensei.tab.training",
                "shinobi.gui.sensei.synergy_badge",
                "shinobi.gui.sensei.sessions",
                "shinobi.gui.sensei.btn.buy",
                "shinobi.gui.sensei.btn.locked",
                "shinobi.gui.sensei.btn.train",
                "shinobi.gui.sensei.no_offers",
                "shinobi.gui.sensei.training_locked",
                "shinobi.gui.sensei.no_jutsus",
                "shinobi.sensei.feedback.unavailable",
                "shinobi.sensei.feedback.locked",
                "shinobi.sensei.feedback.insufficient_items",
                "shinobi.sensei.feedback.bought",
                "shinobi.sensei.feedback.requires_ally",
                "shinobi.sensei.feedback.daily_limit",
                "shinobi.sensei.feedback.invalid_jutsu",
                "shinobi.sensei.feedback.not_trainable",
                "shinobi.sensei.feedback.insufficient_resources",
                "shinobi.sensei.feedback.trained",
                "shinobi.sensei.feedback.trained_synergy"
        );
        Path langDir = Path.of("src/main/resources/assets/shinobi/lang");
        for (String loc : locales) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(langDir.resolve(loc + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing or blank key '" + key + "' in " + loc + ".json");
            }
        }
    }
}
