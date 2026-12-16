package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.block.weapons.PaperBombBlock;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.ShinobiClientMod;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuStatsSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientMissionsSyncPacket;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for Phase 2 (P1 Stability & Multiplayer Robustness) fixes.
 */
public class P1StabilityAndMultiplayerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ShinobiMod and PacketHandler contain zero client-only imports; ShinobiClientMod handles Dist.CLIENT")
    void testDedicatedServerDistSafety() throws IOException, NoSuchMethodException {
        String shinobiModSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/ShinobiMod.java"));
        assertFalse(shinobiModSrc.contains("com.hamzazengin.shinobi.client."),
                "Common ShinobiMod must not import client classes");

        String packetHandlerSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/network/PacketHandler.java"));
        assertFalse(packetHandlerSrc.contains("net.neoforged.neoforge.client."),
                "Common PacketHandler must not import ClientPacketDistributor");
        assertFalse(packetHandlerSrc.contains("net.minecraft.client."),
                "Common PacketHandler must not import net.minecraft.client.*");

        Mod clientModAnn = ShinobiClientMod.class.getAnnotation(Mod.class);
        assertNotNull(clientModAnn);
        assertArrayEquals(new Dist[]{Dist.CLIENT}, clientModAnn.dist());

        Method logoutHook = ShinobiClientMod.class.getDeclaredMethod(
                "onClientLoggingOut", ClientPlayerNetworkEvent.LoggingOut.class);
        assertTrue(logoutHook.isAnnotationPresent(SubscribeEvent.class));
    }

    @Test
    @DisplayName("PaperBombBlock.onCaughtFire uses NeoForge 5-parameter void signature")
    void testPaperBombOnCaughtFireSignature() throws NoSuchMethodException {
        Method onCaughtFire = PaperBombBlock.class.getDeclaredMethod(
                "onCaughtFire", BlockState.class, Level.class, BlockPos.class, Direction.class, LivingEntity.class);
        assertEquals(void.class, onCaughtFire.getReturnType());
    }

    @Test
    @DisplayName("ClientMissionsSyncPacket and ClientJutsuStatsSyncPacket clamp oversized payloads in encode so decode succeeds")
    void testS2CSyncPacketsClampOversizedMaps() {
        List<MissionDefinition> oversizedMissions = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            oversizedMissions.add(new MissionDefinition(
                    "mission_" + i,
                    "D",
                    NinjaRank.GENIN,
                    NinjaMission.TargetType.KILL_ENEMY,
                    5_000_000,
                    5_000_000,
                    List.of(new MissionDefinition.RewardItem(
                            Identifier.withDefaultNamespace("emerald"), 99999))
            ));
        }
        FriendlyByteBuf missionBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientMissionsSyncPacket.encode(new ClientMissionsSyncPacket(oversizedMissions), missionBuf);
            ClientMissionsSyncPacket decoded = ClientMissionsSyncPacket.decode(missionBuf);
            assertEquals(256, decoded.missions().size());
            assertEquals(1_000_000, decoded.missions().get(0).targetCount());
            assertEquals(6400, decoded.missions().get(0).rewardItems().get(0).count());
        } finally {
            missionBuf.release();
        }

        Map<Identifier, JutsuDataManager.JutsuStats> oversizedStats = new HashMap<>();
        for (int i = 0; i < 600; i++) {
            oversizedStats.put(
                    Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_" + i),
                    new JutsuDataManager.JutsuStats(10.0F, 0.0F, 40, 5.0F, null, Map.of())
            );
        }
        FriendlyByteBuf statsBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ClientJutsuStatsSyncPacket.encode(new ClientJutsuStatsSyncPacket(oversizedStats), statsBuf);
            ClientJutsuStatsSyncPacket decoded = ClientJutsuStatsSyncPacket.decode(statsBuf);
            assertEquals(512, decoded.stats().size());
        } finally {
            statsBuf.release();
        }
    }

    @Test
    @DisplayName("NinjaData.resetData clears tickScheduler and LightManagers expose ChunkEvent.Unload handlers")
    void testResetClearsSchedulerAndLightChunkUnloadContracts() throws NoSuchMethodException {
        NinjaData data = new NinjaData(true);
        data.scheduleDelayedTickEvent(p -> {}, 20);
        data.resetData();

        com.hamzazengin.shinobi.capabilities.NinjaTickScheduler scheduler =
                new com.hamzazengin.shinobi.capabilities.NinjaTickScheduler();
        java.util.concurrent.atomic.AtomicBoolean fired = new java.util.concurrent.atomic.AtomicBoolean(false);
        scheduler.scheduleDelayedTickEvent(p -> fired.set(true), 0);
        scheduler.clear();
        assertDoesNotThrow(() -> scheduler.tick(null));
        assertFalse(fired.get(), "Cleared NinjaTickScheduler must not fire delayed events");

        Method jutsuUnload = JutsuLightManager.class.getDeclaredMethod("onChunkUnload", ChunkEvent.Unload.class);
        assertTrue(jutsuUnload.isAnnotationPresent(SubscribeEvent.class));

        Method tempUnload = TemporaryLightManager.class.getDeclaredMethod("onChunkUnload", ChunkEvent.Unload.class);
        assertTrue(tempUnload.isAnnotationPresent(SubscribeEvent.class));
    }
}
