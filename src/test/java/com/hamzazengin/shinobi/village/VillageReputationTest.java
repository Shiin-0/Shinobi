package com.hamzazengin.shinobi.village;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.ClientVillageReputationState;
import com.hamzazengin.shinobi.client.gui.VillageEntryBannerHud;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.network.s2c.ClientVillageEntryPacket;
import com.hamzazengin.shinobi.network.s2c.ClientVillageReputationSyncPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VillageReputationTest {

    @AfterEach
    void cleanup() {
        VillageReputationService.clearAll();
        VillageEntryBannerHud.clear();
        ClientVillageReputationState.clear();
    }

    @Test
    void villageEnumMapsOneToOneWithVillageTypeAndStructureIds() {
        assertEquals(5, ShinobiVillage.COUNT);
        for (ShinobiVillage village : ShinobiVillage.values()) {
            VillageNinjaEntity.VillageType vt = village.toVillageType();
            assertEquals(village, ShinobiVillage.fromVillageType(vt));
            assertEquals(village, ShinobiVillage.byId(village.getId()));
            assertEquals(village, ShinobiVillage.fromStructureId(village.getStructureId()));
            assertEquals(village, ShinobiVillage.byId(village.getStructureId().toString()));
            assertNotNull(village.getElement());
            assertTrue(village.getAccentColor() > 0);
        }
        assertNull(ShinobiVillage.fromStructureId(Identifier.fromNamespaceAndPath("shinobi", "unknown_village")));
        assertNull(ShinobiVillage.byId("not_a_village"));
    }

    @Test
    void reputationTierBoundariesDiscountsAndHostility() {
        assertEquals(VillageReputationTier.HOSTILE, VillageReputationTier.fromScore(-500));
        assertEquals(VillageReputationTier.HOSTILE, VillageReputationTier.fromScore(-100));
        assertEquals(VillageReputationTier.HOSTILE, VillageReputationTier.fromScore(-1));
        assertEquals(VillageReputationTier.OUTSIDER, VillageReputationTier.fromScore(0));
        assertEquals(VillageReputationTier.OUTSIDER, VillageReputationTier.fromScore(99));
        assertEquals(VillageReputationTier.ALLY, VillageReputationTier.fromScore(100));
        assertEquals(VillageReputationTier.ALLY, VillageReputationTier.fromScore(299));
        assertEquals(VillageReputationTier.HONORED, VillageReputationTier.fromScore(300));
        assertEquals(VillageReputationTier.HONORED, VillageReputationTier.fromScore(599));
        assertEquals(VillageReputationTier.HERO, VillageReputationTier.fromScore(600));
        assertEquals(VillageReputationTier.HERO, VillageReputationTier.fromScore(1000));
        assertEquals(VillageReputationTier.HERO, VillageReputationTier.fromScore(5000));

        assertTrue(VillageReputationTier.HOSTILE.isHostile());
        assertFalse(VillageReputationTier.HOSTILE.canTradeWithVillagers());
        assertFalse(VillageReputationTier.HOSTILE.canAccessSenseiTrades());

        assertFalse(VillageReputationTier.OUTSIDER.isHostile());
        assertTrue(VillageReputationTier.OUTSIDER.canTradeWithVillagers());
        assertFalse(VillageReputationTier.OUTSIDER.canAccessSenseiTrades());

        assertTrue(VillageReputationTier.ALLY.canAccessSenseiTrades());
        assertEquals(0, VillageReputationTier.ALLY.getDiscountPercent());
        assertEquals(1.0F, VillageReputationTier.ALLY.getPriceMultiplier(), 0.001F);

        assertEquals(10, VillageReputationTier.HONORED.getDiscountPercent());
        assertEquals(0.90F, VillageReputationTier.HONORED.getPriceMultiplier(), 0.001F);

        assertEquals(20, VillageReputationTier.HERO.getDiscountPercent());
        assertEquals(0.80F, VillageReputationTier.HERO.getPriceMultiplier(), 0.001F);

        assertEquals(100, VillageReputationTier.OUTSIDER.pointsToNextTier(0));
        assertEquals(1, VillageReputationTier.OUTSIDER.pointsToNextTier(99));
        assertEquals(0, VillageReputationTier.HERO.pointsToNextTier(700));
        assertNull(VillageReputationTier.HERO.nextTier());

        assertTrue(VillageReputationTier.ALLY.progressWithinTier(100) >= 0.0F);
        assertTrue(VillageReputationTier.ALLY.progressWithinTier(200) > 0.4F);
        assertTrue(VillageReputationTier.ALLY.progressWithinTier(299) <= 1.0F);
    }

    @Test
    void villageReputationDataClampsAndRoundTripsViaValueIO() {
        VillageReputationData data = new VillageReputationData();
        var setRes = data.setScore(ShinobiVillage.KONOHA, 9999);
        assertEquals(1000, setRes.newScore());
        assertEquals(VillageReputationTier.HERO, setRes.newTier());

        var lowRes = data.addScore(ShinobiVillage.KIRI, -500);
        assertEquals(-100, lowRes.newScore());
        assertEquals(VillageReputationTier.HOSTILE, lowRes.newTier());

        data.setScore(ShinobiVillage.SUNA, 150);
        data.setActiveMissionSourceVillage(ShinobiVillage.SUNA);

        Map<String, Object> bag = new HashMap<>();
        ValueOutput out = (ValueOutput) Proxy.newProxyInstance(
                ValueOutput.class.getClassLoader(),
                new Class<?>[]{ValueOutput.class},
                (proxy, method, args) -> {
                    if ("putInt".equals(method.getName()) || "putString".equals(method.getName())) {
                        bag.put((String) args[0], args[1]);
                        return null;
                    }
                    return null;
                }
        );
        data.serialize(out);

        ValueInput in = (ValueInput) Proxy.newProxyInstance(
                ValueInput.class.getClassLoader(),
                new Class<?>[]{ValueInput.class},
                (proxy, method, args) -> {
                    if ("getIntOr".equals(method.getName())) {
                        return bag.getOrDefault(args[0], args[1]);
                    }
                    if ("getStringOr".equals(method.getName())) {
                        return bag.getOrDefault(args[0], args[1]);
                    }
                    return null;
                }
        );

        VillageReputationData restored = new VillageReputationData();
        restored.deserialize(in);
        assertEquals(1000, restored.getScore(ShinobiVillage.KONOHA));
        assertEquals(-100, restored.getScore(ShinobiVillage.KIRI));
        assertEquals(150, restored.getScore(ShinobiVillage.SUNA));
        assertEquals(0, restored.getScore(ShinobiVillage.KUMO));
        assertEquals(0, restored.getScore(ShinobiVillage.IWA));
        assertEquals(ShinobiVillage.SUNA, restored.getActiveMissionSourceVillage());

        // Legacy/empty save falls back cleanly to 0 for all villages
        Map<String, Object> emptyBag = new HashMap<>();
        ValueInput emptyIn = (ValueInput) Proxy.newProxyInstance(
                ValueInput.class.getClassLoader(),
                new Class<?>[]{ValueInput.class},
                (proxy, method, args) -> emptyBag.getOrDefault(args[0], args[1])
        );
        VillageReputationData legacy = new VillageReputationData();
        legacy.deserialize(emptyIn);
        for (ShinobiVillage village : ShinobiVillage.values()) {
            assertEquals(0, legacy.getScore(village));
        }
        assertNull(legacy.getActiveMissionSourceVillage());
    }

    @Test
    void trackerEnforcesDefenseCapDebounceRedemptionAndEntryCooldown() {
        VillageReputationTracker tracker = new VillageReputationTracker();
        UUID player = UUID.randomUUID();

        // Defense kill cap: +60 per 6000t window
        assertEquals(25, tracker.consumeDefenseKillGain(player, ShinobiVillage.KONOHA, 25, 100L));
        assertEquals(25, tracker.consumeDefenseKillGain(player, ShinobiVillage.KONOHA, 25, 200L));
        assertEquals(10, tracker.consumeDefenseKillGain(player, ShinobiVillage.KONOHA, 25, 300L));
        assertEquals(0, tracker.consumeDefenseKillGain(player, ShinobiVillage.KONOHA, 10, 400L));

        // Different village has its own cap
        assertEquals(25, tracker.consumeDefenseKillGain(player, ShinobiVillage.SUNA, 25, 400L));

        // Window expiry resets cap (allows redemption from -100 -> 0 across two windows)
        assertEquals(25, tracker.consumeDefenseKillGain(player, ShinobiVillage.KONOHA, 25, 6100L));

        VillageReputationData data = new VillageReputationData();
        data.setScore(ShinobiVillage.KONOHA, -100);
        data.addScore(ShinobiVillage.KONOHA, 60);
        assertEquals(-40, data.getScore(ShinobiVillage.KONOHA));
        data.addScore(ShinobiVillage.KONOHA, 40);
        assertEquals(0, data.getScore(ShinobiVillage.KONOHA));
        assertFalse(data.getTier(ShinobiVillage.KONOHA).isHostile());

        // Attack debounce: 40t per (player, target)
        assertTrue(tracker.tryConsumeAttackPenaltyDebounce(player, 42, 100L));
        assertFalse(tracker.tryConsumeAttackPenaltyDebounce(player, 42, 120L));
        assertTrue(tracker.tryConsumeAttackPenaltyDebounce(player, 42, 140L));
        assertTrue(tracker.tryConsumeAttackPenaltyDebounce(player, 99, 120L));

        // Entry banner cooldown: 6000t per (player, village), only on entry transition
        assertTrue(tracker.checkAndRecordVillageEntry(player, ShinobiVillage.KIRI, 100L));
        assertFalse(tracker.checkAndRecordVillageEntry(player, ShinobiVillage.KIRI, 120L)); // still inside
        assertFalse(tracker.checkAndRecordVillageEntry(player, null, 140L)); // leave
        assertFalse(tracker.checkAndRecordVillageEntry(player, ShinobiVillage.KIRI, 160L)); // cooldown active
        assertFalse(tracker.checkAndRecordVillageEntry(player, null, 6100L)); // leave after cooldown
        assertTrue(tracker.checkAndRecordVillageEntry(player, ShinobiVillage.KIRI, 6120L)); // cooldown expired

        tracker.clearPlayer(player);
        assertEquals(0, tracker.trackedEntryCount());
        tracker.consumeDefenseKillGain(player, ShinobiVillage.IWA, 10, 100L);
        tracker.clearAll();
        assertEquals(0, tracker.trackedEntryCount());
    }

    @Test
    void packetCodecsRoundTripAndSanitize() {
        FriendlyByteBuf syncBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientVillageReputationSyncPacket pkt = new ClientVillageReputationSyncPacket(
                    new int[]{-999, 0, 150, 420, 9999}, "kumo", 45);
            ClientVillageReputationSyncPacket.encode(syncBuf, pkt);
            ClientVillageReputationSyncPacket decoded = ClientVillageReputationSyncPacket.decode(syncBuf);
            assertEquals(ClientVillageReputationSyncPacket.TYPE, decoded.type());
            assertArrayEquals(new int[]{-100, 0, 150, 420, 1000}, decoded.copyScores());
            assertEquals("kumo", decoded.lastChangedVillageId());
            assertEquals(45, decoded.lastDelta());
        } finally {
            syncBuf.release();
        }

        FriendlyByteBuf entryBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientVillageEntryPacket pkt = new ClientVillageEntryPacket("iwa", 2500);
            ClientVillageEntryPacket.encode(entryBuf, pkt);
            ClientVillageEntryPacket decoded = ClientVillageEntryPacket.decode(entryBuf);
            assertEquals(ClientVillageEntryPacket.TYPE, decoded.type());
            assertEquals("iwa", decoded.villageId());
            assertEquals(1000, decoded.score());
        } finally {
            entryBuf.release();
        }
    }

    @Test
    void bannerHudFadeCurveStackingAndClientCache() {
        VillageEntryBannerHud.showRaw(ShinobiVillage.KONOHA, 320, 1000L);
        assertEquals(ShinobiVillage.KONOHA, VillageEntryBannerHud.getCurrentVillage());
        assertEquals(320, VillageEntryBannerHud.getCurrentScore());
        assertEquals(0.0F, VillageEntryBannerHud.computeAlpha(1000L), 0.001F);
        assertEquals(0.5F, VillageEntryBannerHud.computeAlpha(1100L), 0.001F);
        assertEquals(1.0F, VillageEntryBannerHud.computeAlpha(1500L), 0.001F);
        assertEquals(0.5F, VillageEntryBannerHud.computeAlpha(3200L), 0.001F);
        assertEquals(0.0F, VillageEntryBannerHud.computeAlpha(3400L), 0.001F);

        assertEquals(18, VillageEntryBannerHud.computeBannerY(false, false));
        assertEquals(40, VillageEntryBannerHud.computeBannerY(false, true));
        assertEquals(50, VillageEntryBannerHud.computeBannerY(true, false));
        assertEquals(72, VillageEntryBannerHud.computeBannerY(true, true));

        VillageEntryBannerHud.clear();
        assertNull(VillageEntryBannerHud.getCurrentVillage());

        ClientVillageReputationState.applySync(new int[]{10, 20, 30, 40, 50});
        assertEquals(10, ClientVillageReputationState.getScore(ShinobiVillage.KONOHA));
        assertEquals(50, ClientVillageReputationState.getScore(ShinobiVillage.IWA));
        ClientVillageReputationState.clear();
        assertEquals(0, ClientVillageReputationState.getScore(ShinobiVillage.KONOHA));
    }

    @Test
    void missionReputationRewardScalesByRank() {
        assertEquals(25, VillageReputationService.getMissionReputationReward("D-Rank"));
        assertEquals(35, VillageReputationService.getMissionReputationReward("C-Rank"));
        assertEquals(45, VillageReputationService.getMissionReputationReward("B-Rank"));
        assertEquals(60, VillageReputationService.getMissionReputationReward("A-Rank"));
        assertEquals(80, VillageReputationService.getMissionReputationReward("S-Rank"));
        assertEquals(80, VillageReputationService.getMissionReputationReward("ANBU"));
        assertEquals(80, VillageReputationService.getMissionReputationReward("KAGE"));
    }

    @Test
    void allNewKeysExistInAllEightLocales() throws IOException {
        List<String> locales = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        List<String> requiredKeys = List.of(
                "village.shinobi.konoha", "village.shinobi.konoha.short",
                "village.shinobi.suna", "village.shinobi.suna.short",
                "village.shinobi.kiri", "village.shinobi.kiri.short",
                "village.shinobi.kumo", "village.shinobi.kumo.short",
                "village.shinobi.iwa", "village.shinobi.iwa.short",
                "shinobi.reputation.tier.hostile", "shinobi.reputation.tier.outsider",
                "shinobi.reputation.tier.ally", "shinobi.reputation.tier.honored",
                "shinobi.reputation.tier.hero",
                "shinobi.reputation.tier_up", "shinobi.reputation.tier_down",
                "shinobi.reputation.next_tier", "shinobi.reputation.discount",
                "shinobi.gui.menu.profile.village_standing",
                "shinobi.command.reputation.get", "shinobi.command.reputation.set",
                "shinobi.command.reputation.add", "shinobi.command.reputation.unknown_village",
                "shinobi.configuration.showVillageEntryBanner",
                "shinobi.configuration.showVillageEntryBanner.tooltip"
        );
        Path langDir = Path.of("src/main/resources/assets/shinobi/lang");
        for (String locale : locales) {
            Path file = langDir.resolve(locale + ".json");
            String content = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            for (String key : requiredKeys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing or blank key '" + key + "' in " + locale + ".json");
            }
        }
    }
}
