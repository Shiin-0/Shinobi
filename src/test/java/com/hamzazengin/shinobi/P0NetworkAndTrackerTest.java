package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientFlashEffectPacket;
import com.hamzazengin.shinobi.network.s2c.ClientPayloadHandler;
import com.hamzazengin.shinobi.trackers.IdentifierIntMapSyncTracker;
import com.hamzazengin.shinobi.trackers.ToggleAbilityDataSyncTracker;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 2 P0 fixes: sync tracker safety & bounds,
 * ClientFlashEffectPacket codec/clamping & client isolation, and ServerStoppingEvent cleanup.
 */
public class P0NetworkAndTrackerTest {

    private final IdentifierIntMapSyncTracker mapTracker = new IdentifierIntMapSyncTracker();
    private final ToggleAbilityDataSyncTracker toggleTracker = new ToggleAbilityDataSyncTracker();

    @BeforeEach
    void setUp() {
        HiraishinMarkerTracker.clearAll();
        ServerSecurityValidator.resetRateLimits();
    }

    // === IdentifierIntMapSyncTracker ===

    @Test
    @DisplayName("IdentifierIntMapSyncTracker roundtrips valid entries and converts null values to 0")
    void testIdentifierIntMapRoundTrip() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier rasengan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan");
        Identifier chidori = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");

        Map<Identifier, Integer> input = new HashMap<>();
        input.put(fireball, 42);
        input.put(rasengan, 1000);
        input.put(chidori, null);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        mapTracker.encode(input, buf);

        Map<Identifier, Integer> decoded = mapTracker.decode(buf);
        assertEquals(0, buf.readableBytes(), "Buffer should be fully consumed after decode");
        assertEquals(3, decoded.size());
        assertEquals(42, decoded.get(fireball));
        assertEquals(1000, decoded.get(rasengan));
        assertEquals(0, decoded.get(chidori));
    }

    @Test
    @DisplayName("IdentifierIntMapSyncTracker handles null map (-1) and empty map (0) cleanly")
    void testIdentifierIntMapNullAndEmpty() {
        FriendlyByteBuf nullBuf = new FriendlyByteBuf(Unpooled.buffer());
        mapTracker.encode(null, nullBuf);
        assertEquals(-1, nullBuf.getInt(0));
        Map<Identifier, Integer> decodedNull = mapTracker.decode(nullBuf);
        assertTrue(decodedNull.isEmpty());
        assertEquals(0, nullBuf.readableBytes());

        FriendlyByteBuf emptyBuf = new FriendlyByteBuf(Unpooled.buffer());
        mapTracker.encode(new HashMap<>(), emptyBuf);
        assertEquals(0, emptyBuf.getInt(0));
        Map<Identifier, Integer> decodedEmpty = mapTracker.decode(emptyBuf);
        assertTrue(decodedEmpty.isEmpty());
        assertEquals(0, emptyBuf.readableBytes());
    }

    @Test
    @DisplayName("IdentifierIntMapSyncTracker skips null keys without NPE or stream size mismatch")
    void testIdentifierIntMapSkipsNullKeys() {
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
        Identifier waterDragon = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_dragon");

        Map<Identifier, Integer> input = new HashMap<>();
        input.put(null, 999);
        input.put(fireball, 15);
        input.put(waterDragon, 75);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        assertDoesNotThrow(() -> mapTracker.encode(input, buf));
        assertEquals(2, buf.getInt(0), "Encoded size must match number of non-null keys written");

        Map<Identifier, Integer> decoded = mapTracker.decode(buf);
        assertEquals(0, buf.readableBytes(), "Buffer should be fully consumed after decode");
        assertEquals(2, decoded.size());
        assertFalse(decoded.containsKey(null));
        assertEquals(15, decoded.get(fireball));
        assertEquals(75, decoded.get(waterDragon));
    }

    @Test
    @DisplayName("IdentifierIntMapSyncTracker caps encoded entries at MAX_ENTRIES")
    void testIdentifierIntMapCapsAtMaxEntries() {
        Map<Identifier, Integer> oversized = new HashMap<>();
        oversized.put(null, 1);
        for (int i = 0; i < IdentifierIntMapSyncTracker.MAX_ENTRIES + 10; i++) {
            oversized.put(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_" + i), i);
        }

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        mapTracker.encode(oversized, buf);
        assertEquals(IdentifierIntMapSyncTracker.MAX_ENTRIES, buf.getInt(0));

        Map<Identifier, Integer> decoded = mapTracker.decode(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(IdentifierIntMapSyncTracker.MAX_ENTRIES, decoded.size());
    }

    @Test
    @DisplayName("IdentifierIntMapSyncTracker throws DecoderException on invalid sizes (< -1 or > MAX_ENTRIES)")
    void testIdentifierIntMapRejectsInvalidSizes() {
        FriendlyByteBuf tooLow = new FriendlyByteBuf(Unpooled.buffer());
        tooLow.writeInt(-2);
        assertThrows(DecoderException.class, () -> mapTracker.decode(tooLow));

        FriendlyByteBuf minInt = new FriendlyByteBuf(Unpooled.buffer());
        minInt.writeInt(Integer.MIN_VALUE);
        assertThrows(DecoderException.class, () -> mapTracker.decode(minInt));

        FriendlyByteBuf tooHigh = new FriendlyByteBuf(Unpooled.buffer());
        tooHigh.writeInt(IdentifierIntMapSyncTracker.MAX_ENTRIES + 1);
        assertThrows(DecoderException.class, () -> mapTracker.decode(tooHigh));

        FriendlyByteBuf maxInt = new FriendlyByteBuf(Unpooled.buffer());
        maxInt.writeInt(Integer.MAX_VALUE);
        assertThrows(DecoderException.class, () -> mapTracker.decode(maxInt));
    }

    // === ToggleAbilityDataSyncTracker ===

    @Test
    @DisplayName("ToggleAbilityDataSyncTracker roundtrips valid abilities, null data, and empty data")
    void testToggleAbilityDataRoundTrip() {
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
        Identifier byakugan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan");

        ToggleAbilityData input = new ToggleAbilityData();
        input.addAbility(sharingan);
        input.addAbility(byakugan);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        toggleTracker.encode(input, buf);

        ToggleAbilityData decoded = toggleTracker.decode(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(2, decoded.getAbilitiesHashSet().size());
        assertTrue(decoded.hasToggleAbility(sharingan));
        assertTrue(decoded.hasToggleAbility(byakugan));

        FriendlyByteBuf nullBuf = new FriendlyByteBuf(Unpooled.buffer());
        toggleTracker.encode(null, nullBuf);
        ToggleAbilityData decodedNull = toggleTracker.decode(nullBuf);
        assertEquals(0, nullBuf.readableBytes());
        assertTrue(decodedNull.getAbilitiesHashSet().isEmpty());
    }

    @Test
    @DisplayName("ToggleAbilityDataSyncTracker skips null elements without NPE or stream size mismatch")
    void testToggleAbilityDataSkipsNullElements() {
        Identifier waterWalk = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_walk");
        Identifier sageMode = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sage_mode");

        ToggleAbilityData input = new ToggleAbilityData();
        HashSet<Identifier> rawSet = input.getAbilitiesHashSet();
        rawSet.add(null);
        rawSet.add(waterWalk);
        rawSet.add(sageMode);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        assertDoesNotThrow(() -> toggleTracker.encode(input, buf));
        assertEquals(2, buf.getInt(0), "Encoded size must count only non-null elements");

        ToggleAbilityData decoded = toggleTracker.decode(buf);
        assertEquals(0, buf.readableBytes(), "Buffer should be fully consumed after decode");
        assertEquals(2, decoded.getAbilitiesHashSet().size());
        assertFalse(decoded.getAbilitiesHashSet().contains(null));
        assertTrue(decoded.hasToggleAbility(waterWalk));
        assertTrue(decoded.hasToggleAbility(sageMode));
    }

    @Test
    @DisplayName("ToggleAbilityDataSyncTracker caps encoded elements at MAX_ELEMENTS")
    void testToggleAbilityDataCapsAtMaxElements() {
        ToggleAbilityData input = new ToggleAbilityData();
        input.getAbilitiesHashSet().add(null);
        for (int i = 0; i < ToggleAbilityDataSyncTracker.MAX_ELEMENTS + 10; i++) {
            input.addAbility(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "toggle_" + i));
        }

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        toggleTracker.encode(input, buf);
        assertEquals(ToggleAbilityDataSyncTracker.MAX_ELEMENTS, buf.getInt(0));

        ToggleAbilityData decoded = toggleTracker.decode(buf);
        assertEquals(0, buf.readableBytes());
        assertEquals(ToggleAbilityDataSyncTracker.MAX_ELEMENTS, decoded.getAbilitiesHashSet().size());
    }

    @Test
    @DisplayName("ToggleAbilityDataSyncTracker throws DecoderException on invalid sizes (< 0 or > MAX_ELEMENTS)")
    void testToggleAbilityDataRejectsInvalidSizes() {
        FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
        negative.writeInt(-1);
        assertThrows(DecoderException.class, () -> toggleTracker.decode(negative));

        FriendlyByteBuf minInt = new FriendlyByteBuf(Unpooled.buffer());
        minInt.writeInt(Integer.MIN_VALUE);
        assertThrows(DecoderException.class, () -> toggleTracker.decode(minInt));

        FriendlyByteBuf tooLarge = new FriendlyByteBuf(Unpooled.buffer());
        tooLarge.writeInt(ToggleAbilityDataSyncTracker.MAX_ELEMENTS + 1);
        assertThrows(DecoderException.class, () -> toggleTracker.decode(tooLarge));

        FriendlyByteBuf maxInt = new FriendlyByteBuf(Unpooled.buffer());
        maxInt.writeInt(Integer.MAX_VALUE);
        assertThrows(DecoderException.class, () -> toggleTracker.decode(maxInt));
    }

    // === ClientFlashEffectPacket ===

    @Test
    @DisplayName("ClientFlashEffectPacket clamps NaN/Infinity/out-of-bounds intensity and durationTicks on construction and codec decode")
    void testClientFlashEffectPacketCodecAndClamping() {
        ClientFlashEffectPacket nanPacket = new ClientFlashEffectPacket(Float.NaN, 30);
        assertEquals(0.0F, nanPacket.intensity(), 1e-6F);
        assertEquals(30, nanPacket.durationTicks());

        ClientFlashEffectPacket posInfPacket = new ClientFlashEffectPacket(Float.POSITIVE_INFINITY, 1500);
        assertEquals(0.0F, posInfPacket.intensity(), 1e-6F);
        assertEquals(ClientFlashEffectPacket.MAX_DURATION_TICKS, posInfPacket.durationTicks());

        ClientFlashEffectPacket negInfPacket = new ClientFlashEffectPacket(Float.NEGATIVE_INFINITY, -50);
        assertEquals(0.0F, negInfPacket.intensity(), 1e-6F);
        assertEquals(0, negInfPacket.durationTicks());

        ClientFlashEffectPacket highPacket = new ClientFlashEffectPacket(5.0F, 9999);
        assertEquals(1.0F, highPacket.intensity(), 1e-6F);
        assertEquals(ClientFlashEffectPacket.MAX_DURATION_TICKS, highPacket.durationTicks());

        ClientFlashEffectPacket lowPacket = new ClientFlashEffectPacket(-2.0F, -1);
        assertEquals(0.0F, lowPacket.intensity(), 1e-6F);
        assertEquals(0, lowPacket.durationTicks());

        // Normal codec roundtrip
        ClientFlashEffectPacket valid = new ClientFlashEffectPacket(0.75F, 35);
        ByteBuf validBuf = Unpooled.buffer();
        ClientFlashEffectPacket.STREAM_CODEC.encode(validBuf, valid);
        ClientFlashEffectPacket decodedValid = ClientFlashEffectPacket.STREAM_CODEC.decode(validBuf);
        assertEquals(0, validBuf.readableBytes());
        assertEquals(0.75F, decodedValid.intensity(), 1e-6F);
        assertEquals(35, decodedValid.durationTicks());

        // Raw wire decode clamping (malicious/corrupted packet stream)
        ByteBuf rawWireBuf = Unpooled.buffer();
        ByteBufCodecs.FLOAT.encode(rawWireBuf, Float.NaN);
        ByteBufCodecs.VAR_INT.encode(rawWireBuf, 4000);
        ClientFlashEffectPacket decodedWire = ClientFlashEffectPacket.STREAM_CODEC.decode(rawWireBuf);
        assertEquals(0, rawWireBuf.readableBytes());
        assertEquals(0.0F, decodedWire.intensity(), 1e-6F);
        assertEquals(ClientFlashEffectPacket.MAX_DURATION_TICKS, decodedWire.durationTicks());
    }

    // === Invariants for ShinobiMod & ClientFlashEffectPacket ===

    @Test
    @DisplayName("ClientFlashEffectPacket has no client-only handle method; ClientPayloadHandler handles it")
    void testClientFlashEffectPacketIsolationInvariant() throws NoSuchMethodException {
        boolean hasHandle = Arrays.stream(ClientFlashEffectPacket.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().equals("handle"));
        assertFalse(hasHandle, "ClientFlashEffectPacket must not contain a client-only handle method");

        Method handler = ClientPayloadHandler.class.getDeclaredMethod(
                "handleFlashEffect", ClientFlashEffectPacket.class, IPayloadContext.class);
        assertTrue(Modifier.isPublic(handler.getModifiers()));
        assertTrue(Modifier.isStatic(handler.getModifiers()));
    }

    @Test
    @DisplayName("ShinobiMod.onServerStopping clears HiraishinMarkerTracker and ServerSecurityValidator state")
    void testServerStoppingCleanup() throws NoSuchMethodException {
        Method onStop = ShinobiMod.class.getDeclaredMethod("onServerStopping", ServerStoppingEvent.class);
        assertTrue(Modifier.isPublic(onStop.getModifiers()));
        assertTrue(Modifier.isStatic(onStop.getModifiers()));

        UUID playerId = UUID.randomUUID();
        UUID kunaiId = UUID.randomUUID();
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        HiraishinMarkerTracker.registerMarker(playerId, kunaiId, Level.OVERWORLD, 100L);
        assertNotNull(HiraishinMarkerTracker.getMarkerEntry(playerId));

        for (int i = 0; i < ServerSecurityValidator.MAX_PACKETS_PER_WINDOW; i++) {
            assertTrue(ServerSecurityValidator.allowPacket(playerId, 100L, "TestPacket"));
        }
        assertFalse(ServerSecurityValidator.allowPacket(playerId, 100L, "TestPacket"));
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerId, sharingan, 100L));
        assertEquals(1, ServerSecurityValidator.getTrackedTogglePlayerCount());

        assertDoesNotThrow(() -> ShinobiMod.onServerStopping(null));

        assertNull(HiraishinMarkerTracker.getMarkerEntry(playerId),
                "Hiraishin markers must be cleared when server stops");
        assertEquals(0, ServerSecurityValidator.getTrackedTogglePlayerCount(),
                "Toggle cast timestamps must be cleared when server stops");
        assertTrue(ServerSecurityValidator.allowPacket(playerId, 100L, "TestPacket"),
                "Rate limits must be reset when server stops");
    }

    @Test
    @DisplayName("ShinobiMod source invariants: client keybinds guarded, raw Map trackers removed, ServerStoppingEvent registered")
    void testShinobiModSourceInvariants() throws Exception {
        Path shinobiModPath = Paths.get("src/main/java/com/hamzazengin/shinobi/ShinobiMod.java");
        assertTrue(Files.exists(shinobiModPath), "Expected ShinobiMod.java at project path");
        String source = Files.readString(shinobiModPath);

        assertTrue(source.contains("NeoForge.EVENT_BUS.addListener(ShinobiMod::onServerStopping)"),
                "ShinobiMod must register ServerStoppingEvent listener");
        assertFalse(source.contains("event.registerSyncTracker(java.util.Map.class"),
                "Raw java.util.Map.class sync tracker must not be registered");
        assertFalse(source.contains("event.registerSyncTracker(java.util.HashMap.class"),
                "Raw java.util.HashMap.class sync tracker must not be registered");

        assertFalse(source.contains("ShinobiKeyHandler::onRegisterKeyMappings"),
                "ShinobiMod must not reference client-only ShinobiKeyHandler");

        Path keyHandlerPath = Paths.get("src/main/java/com/hamzazengin/shinobi/client/keybinds/ShinobiKeyHandler.java");
        assertTrue(Files.exists(keyHandlerPath), "Expected ShinobiKeyHandler.java at project path");
        String keyHandlerSource = Files.readString(keyHandlerPath);
        assertTrue(keyHandlerSource.contains("@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)"),
                "ShinobiKeyHandler must be annotated with @EventBusSubscriber(..., value = Dist.CLIENT)");
    }
}
