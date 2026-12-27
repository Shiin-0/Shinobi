package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.gui.BingoBookScreen;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.item.BingoBookItem;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.network.s2c.ClientOpenBingoBookPacket;
import com.hamzazengin.shinobi.network.s2c.ClientOpenBingoBookPacket.NearbyTargetEntry;
import com.hamzazengin.shinobi.network.s2c.ClientPayloadHandler;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Extended P2 Phase 5 & 6:
 * Shinobi villager restock schedule, mission repeat cooldowns, Wandering Shinobi advancement unlock,
 * Bingo Book catalog completeness, compass direction math, and ClientOpenBingoBookPacket bounds.
 */
public class P2EconomyAndBingoBookTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ShinobiVillagerEntity restock schedule respects 12000-tick interval and negative/backwards time guards")
    void testShinobiVillagerRestockTiming() {
        assertEquals(12000L, ShinobiVillagerEntity.RESTOCK_INTERVAL_TICKS);

        assertFalse(ShinobiVillagerEntity.shouldRestock(12000L, -1L), "Uninitialized restock baseline should not trigger immediately");
        assertFalse(ShinobiVillagerEntity.shouldRestock(500L, 1000L), "Backwards gameTime should not trigger restock");
        assertFalse(ShinobiVillagerEntity.shouldRestock(12999L, 1000L), "Before 12000 ticks elapsed should not restock");
        assertTrue(ShinobiVillagerEntity.shouldRestock(13000L, 1000L), "At exact 12000 ticks elapsed should restock");
        assertTrue(ShinobiVillagerEntity.shouldRestock(25000L, 1000L), "Past 12000 ticks elapsed should restock");
    }

    @Test
    @DisplayName("MissionLogic enforces rank-based mission repeat cooldowns")
    void testMissionRepeatCooldowns() {
        MissionDefinition dRank = new MissionDefinition("d_test", "D-Rank", NinjaRank.ACADEMY_STUDENT,
                NinjaMission.TargetType.KILL_ENEMY, 5, 50, List.of());
        MissionDefinition bRank = new MissionDefinition("b_test", "B-Rank", NinjaRank.CHUNIN,
                NinjaMission.TargetType.KILL_ROGUE, 5, 100, List.of());
        MissionDefinition sRank = new MissionDefinition("s_test", "S-Rank", NinjaRank.ANBU,
                NinjaMission.TargetType.DEFEAT_BOSS, 1, 500, List.of());

        assertEquals(MissionLogic.COOLDOWN_DC_RANK_TICKS, MissionLogic.getMissionCooldownTicks(dRank));
        assertEquals(MissionLogic.COOLDOWN_BA_RANK_TICKS, MissionLogic.getMissionCooldownTicks(bRank));
        assertEquals(MissionLogic.COOLDOWN_ELITE_RANK_TICKS, MissionLogic.getMissionCooldownTicks(sRank));

        CompoundTag cooldowns = new CompoundTag();
        long startTick = 1000L;
        MissionLogic.recordMissionCooldown(cooldowns, bRank, startTick);

        assertTrue(MissionLogic.isMissionOnCooldown(cooldowns, "b_test", startTick));
        assertTrue(MissionLogic.isMissionOnCooldown(cooldowns, "b_test", startTick + 5999L));
        assertEquals(300L, MissionLogic.getRemainingCooldownSeconds(cooldowns, "b_test", startTick));
        assertEquals(1L, MissionLogic.getRemainingCooldownSeconds(cooldowns, "b_test", startTick + 5999L));

        assertFalse(MissionLogic.isMissionOnCooldown(cooldowns, "b_test", startTick + 6000L));
        assertEquals(0L, MissionLogic.getRemainingCooldownSeconds(cooldowns, "b_test", startTick + 6000L));
        assertFalse(MissionLogic.isMissionOnCooldown(cooldowns, "d_test", startTick));
    }

    @Test
    @DisplayName("Wandering Shinobi players promoting to Genin+ unlock select_clan advancement")
    void testWanderingShinobiAdvancementUnblock() {
        Identifier shinobi = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi");
        Identifier uchiha = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");

        assertTrue(ServerRankUpPacket.shouldGrantWanderingClanAdvancement(NinjaRank.GENIN, shinobi));
        assertTrue(ServerRankUpPacket.shouldGrantWanderingClanAdvancement(NinjaRank.CHUNIN, shinobi));
        assertFalse(ServerRankUpPacket.shouldGrantWanderingClanAdvancement(NinjaRank.ACADEMY_STUDENT, shinobi));
        assertFalse(ServerRankUpPacket.shouldGrantWanderingClanAdvancement(NinjaRank.GENIN, uchiha));
        assertFalse(ServerRankUpPacket.shouldGrantWanderingClanAdvancement(NinjaRank.GENIN, null));
    }

    @Test
    @DisplayName("BingoBookProfile exposes full A-Rank and S-Rank catalog and BingoBookItem strips rank prefixes")
    void testBingoBookCatalogAndHelpers() {
        List<BingoBookProfile.CatalogEntry> catalog = BingoBookProfile.getCatalogEntries();
        assertEquals(14, catalog.size(), "Expected 8 A-Rank + 6 S-Rank wanted profiles");

        long sRankCount = catalog.stream().filter(e -> e.rankTier() == BingoBookProfile.RankTier.S).count();
        long aRankCount = catalog.stream().filter(e -> e.rankTier() == BingoBookProfile.RankTier.A).count();
        assertEquals(6, sRankCount);
        assertEquals(8, aRankCount);

        for (BingoBookProfile.CatalogEntry entry : catalog) {
            assertFalse(entry.alias().isBlank());
            assertTrue(entry.minHealth() > 0 && entry.maxHealth() >= entry.minHealth());
            assertTrue(BingoBookProfile.findCatalogEntry(entry.alias()).isPresent());
        }

        assertEquals("Zabuza the Silent Mist", BingoBookItem.stripRankPrefix("[S-Rank] Zabuza the Silent Mist"));
        assertEquals("Crimson Fang", BingoBookItem.stripRankPrefix("[A-Rank] Crimson Fang"));

        assertEquals("N", BingoBookScreen.getCardinalDirection(0.0D, -50.0D));
        assertEquals("E", BingoBookScreen.getCardinalDirection(50.0D, 0.0D));
        assertEquals("S", BingoBookScreen.getCardinalDirection(0.0D, 50.0D));
        assertEquals("W", BingoBookScreen.getCardinalDirection(-50.0D, 0.0D));
        assertEquals("NE", BingoBookScreen.getCardinalDirection(40.0D, -40.0D));
    }

    @Test
    @DisplayName("ClientOpenBingoBookPacket enforces bounds and round-trips cleanly")
    void testClientOpenBingoBookPacketCodecAndBounds() {
        List<NearbyTargetEntry> oversized = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            oversized.add(new NearbyTargetEntry("Target " + i, "S-Rank", "LIGHTNING", i * 4, 12.5, -24.0));
        }
        ClientOpenBingoBookPacket packet = new ClientOpenBingoBookPacket(oversized);
        assertEquals(ClientOpenBingoBookPacket.MAX_TARGETS, packet.targets().size());

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientOpenBingoBookPacket.encode(packet, buf);
        ClientOpenBingoBookPacket decoded = ClientOpenBingoBookPacket.decode(buf);
        assertEquals(packet.targets(), decoded.targets());
        assertEquals(0, buf.readableBytes());

        FriendlyByteBuf corruptCount = new FriendlyByteBuf(Unpooled.buffer());
        corruptCount.writeVarInt(ClientOpenBingoBookPacket.MAX_TARGETS + 1);
        assertThrows(DecoderException.class, () -> ClientOpenBingoBookPacket.decode(corruptCount));

        FriendlyByteBuf corruptDist = new FriendlyByteBuf(Unpooled.buffer());
        corruptDist.writeVarInt(1);
        corruptDist.writeUtf("Bad");
        corruptDist.writeUtf("A-Rank");
        corruptDist.writeUtf("FIRE");
        corruptDist.writeVarInt(ClientOpenBingoBookPacket.MAX_DISTANCE_METERS + 10);
        corruptDist.writeDouble(0.0D);
        corruptDist.writeDouble(0.0D);
        assertThrows(DecoderException.class, () -> ClientOpenBingoBookPacket.decode(corruptDist));
    }

    @Test
    @DisplayName("RogueNinjaEntity exposes getBingoElement and BingoBookItem reads it")
    void testRogueNinjaGetBingoElementAndScanUsage() throws Exception {
        Method getter = RogueNinjaEntity.class.getDeclaredMethod("getBingoElement");
        assertTrue(Modifier.isPublic(getter.getModifiers()));
        assertEquals(String.class, getter.getReturnType());

        Path roguePath = Paths.get("src/main/java/com/hamzazengin/shinobi/entity/mob/RogueNinjaEntity.java");
        String rogueSrc = Files.readString(roguePath);
        assertTrue(rogueSrc.contains("this.bingoElement = profile.elementTheme().name()"),
                "promoteToBingoTarget must assign bingoElement");
        assertTrue(rogueSrc.contains("this.bingoElement = element"),
                "readAdditionalSaveData must restore bingoElement");
        assertTrue(rogueSrc.contains("return this.bingoElement != null ? this.bingoElement : \"\""),
                "getBingoElement must safely return saved/promoted bingoElement");

        Path itemPath = Paths.get("src/main/java/com/hamzazengin/shinobi/item/BingoBookItem.java");
        String itemSrc = Files.readString(itemPath);
        assertTrue(itemSrc.contains("rogue.getBingoElement()"),
                "BingoBookItem.scanNearbyBingoTargets must read rogue.getBingoElement()");
    }

    @Test
    @DisplayName("ClientPayloadHandler registers ClientOpenBingoBookPacket and BingoBookScreen localizes elements")
    void testClientPayloadHandlerRegistrationAndElementLocalization() throws Exception {
        Method handler = ClientPayloadHandler.class.getDeclaredMethod(
                "handleOpenBingoBook", ClientOpenBingoBookPacket.class, IPayloadContext.class);
        assertTrue(Modifier.isPublic(handler.getModifiers()));
        assertTrue(Modifier.isStatic(handler.getModifiers()));

        Path payloadHandlerPath = Paths.get("src/main/java/com/hamzazengin/shinobi/network/s2c/ClientPayloadHandler.java");
        String payloadSrc = Files.readString(payloadHandlerPath);
        assertTrue(payloadSrc.contains("ClientOpenBingoBookPacket.TYPE"),
                "ClientPayloadHandler must register ClientOpenBingoBookPacket.TYPE");
        assertTrue(payloadSrc.contains("ClientPayloadHandler::handleOpenBingoBook"),
                "ClientPayloadHandler must wire handleOpenBingoBook");

        assertTranslatableKey("naruto.element.fire", BingoBookScreen.formatElementComponent("FIRE"));
        assertTranslatableKey("naruto.element.lightning", BingoBookScreen.formatElementComponent("lightning"));
        assertTranslatableKey("naruto.element.none", BingoBookScreen.formatElementComponent(""));
        assertTranslatableKey("naruto.element.none", BingoBookScreen.formatElementComponent(null));
    }

    @Test
    @DisplayName("ShinobiCommandHandlers.setRank triggers select_clan advancement for wandering shinobi")
    void testCommandSetRankTriggersWanderingClanAdvancement() throws Exception {
        Path handlersPath = Paths.get("src/main/java/com/hamzazengin/shinobi/commands/ResourceProgressCommandHandlers.java");
        String src = Files.readString(handlersPath);
        int setRankIdx = src.indexOf("static int setRank(");
        assertTrue(setRankIdx > 0, "Expected setRank method in ShinobiCommandHandlers");
        String setRankBody = src.substring(setRankIdx, src.indexOf("static int listRanks(", setRankIdx));
        assertTrue(setRankBody.contains("ServerRankUpPacket.shouldGrantWanderingClanAdvancement("),
                "ShinobiCommandHandlers.setRank must check ServerRankUpPacket.shouldGrantWanderingClanAdvancement");
        assertTrue(setRankBody.contains("NinjaProgressTrigger.Action.SELECT_CLAN, \"shinobi\""),
                "ShinobiCommandHandlers.setRank must trigger SELECT_CLAN shinobi advancement");
    }

    private static void assertTranslatableKey(String expectedKey, Component component) {
        assertInstanceOf(TranslatableContents.class, component.getContents());
        assertEquals(expectedKey, ((TranslatableContents) component.getContents()).getKey());
    }
}
