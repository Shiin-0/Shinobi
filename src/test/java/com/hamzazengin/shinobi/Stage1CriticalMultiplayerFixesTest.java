package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneTracker;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression and behavioral tests for Stage 1 — Critical Technical & Multiplayer Risks (Phases 1–5):
 * 1. Global per-player Shadow Clone cap + FIFO eviction + tracker cleanup
 * 2. ModConfig.Type.SYNCED registration + client disconnect reset + 8-locale config keys
 * 3. WorldProtectionHelper.canPlaceBlock BlockEvent.EntityPlaceEvent dispatch with intended placedState
 * 4. Unified WaterWalkAbility.isWalkableWaterFluid check + side-isolated dive Shift hold ticks
 * 5. Hardened ServerGamePacketListenerImplMixin (zero private vanilla shadows) + server-authoritative anti-kick forgiveness
 */
public class Stage1CriticalMultiplayerFixesTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    // --- Phase 1: Global Shadow Clone Cap ---

    @Test
    @DisplayName("Phase 1: ShinobiConfig defines maxActiveClonesPerPlayer (default 8, range 1..32) and FIFO eviction math holds")
    void testShadowCloneCapConfigAndFifoEvictionMath() {
        Object specObj = ShinobiConfig.SERVER_CONFIG.getSpec()
                .get(List.of(ShinobiConfig.SERVER, ShinobiConfig.CATEGORY_CLONES, "maxActiveClonesPerPlayer"));
        assertInstanceOf(ModConfigSpec.ValueSpec.class, specObj,
                "maxActiveClonesPerPlayer ValueSpec must be registered under server.clones");
        ModConfigSpec.ValueSpec valueSpec = (ModConfigSpec.ValueSpec) specObj;

        assertEquals(8, valueSpec.getDefault());
        assertTrue(valueSpec.test(1));
        assertTrue(valueSpec.test(8));
        assertTrue(valueSpec.test(32));
        assertFalse(valueSpec.test(0));
        assertFalse(valueSpec.test(33));

        // FIFO eviction math: active + incoming <= max
        assertEquals(0, ShadowCloneTracker.computeEvictionCount(0, 4, 8));
        assertEquals(0, ShadowCloneTracker.computeEvictionCount(4, 4, 8));
        assertEquals(4, ShadowCloneTracker.computeEvictionCount(8, 4, 8));
        assertEquals(8, ShadowCloneTracker.computeEvictionCount(8, 8, 8));
        assertEquals(2, ShadowCloneTracker.computeEvictionCount(6, 4, 8));
        // Incoming larger than max clamps incoming to max and evicts all existing
        assertEquals(4, ShadowCloneTracker.computeEvictionCount(4, 10, 4));

        // Null / empty tracker safety
        UUID owner = UUID.randomUUID();
        assertEquals(0, ShadowCloneTracker.getActiveCount(owner));
        assertEquals(0, ShadowCloneTracker.enforceLimitForNewSpawn(owner, 4, 8));
        assertEquals(0, ShadowCloneTracker.clearOwnerClones(owner, true));
        ShadowCloneTracker.clearAll();
    }

    // --- Phase 2: ModConfig.Type.SYNCED & Disconnect Reset ---

    @Test
    @DisplayName("Phase 2: SERVER_CONFIG uses ModConfig.Type.SYNCED, resets on disconnect, and has 8-locale keys")
    void testSyncedConfigRegistrationResetAndLocalization() throws IOException {
        String shinobiModSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/ShinobiMod.java"), StandardCharsets.UTF_8);
        assertTrue(shinobiModSrc.contains("registerConfig(ModConfig.Type.SYNCED, ShinobiConfig.SERVER_CONFIG)"),
                "ShinobiMod must register SERVER_CONFIG as ModConfig.Type.SYNCED");
        assertFalse(shinobiModSrc.contains("ModConfig.Type.LOCAL"),
                "ShinobiMod must no longer register SERVER_CONFIG as ModConfig.Type.LOCAL");

        String clientModSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/client/ShinobiClientMod.java"), StandardCharsets.UTF_8);
        assertTrue(clientModSrc.contains("resetServerVariablesToDefaults()"),
                "ShinobiClientMod.onClientLoggingOut must reset synced server config variables");

        // Mutate server config fields and verify resetServerVariablesToDefaults restores all defaults
        float origMaxChakra = ShinobiConfig.maxChakra;
        double origWaterSpeed = ShinobiConfig.waterWalkSpeed;
        int origMaxClones = ShinobiConfig.maxActiveClonesPerPlayer;
        try {
            ShinobiConfig.maxChakra = 9999.0F;
            ShinobiConfig.waterWalkSpeed = 2.5D;
            ShinobiConfig.maxActiveClonesPerPlayer = 24;

            ShinobiConfig.resetServerVariablesToDefaults();

            assertEquals(1000.0F, ShinobiConfig.maxChakra, 1.0E-4F);
            assertEquals(1.0D, ShinobiConfig.waterWalkSpeed, 1.0E-4D);
            assertEquals(8, ShinobiConfig.maxActiveClonesPerPlayer);
        } finally {
            ShinobiConfig.maxChakra = origMaxChakra;
            ShinobiConfig.waterWalkSpeed = origWaterSpeed;
            ShinobiConfig.maxActiveClonesPerPlayer = origMaxClones;
        }

        // Verify all 8 locales have synced section + maxActiveClonesPerPlayer keys
        String[] locales = {"en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"};
        String[] keys = {
                "shinobi.configuration.section.shinobi.synced.toml",
                "shinobi.configuration.section.shinobi.synced.toml.title",
                "shinobi.configuration.section.shinobi.synced.toml.tooltip",
                "shinobi.configuration.maxActiveClonesPerPlayer"
        };
        for (String locale : locales) {
            Path p = Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json");
            JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing or blank key " + key + " in " + locale + ".json");
            }
        }
    }

    // --- Phase 3: WorldProtectionHelper.canPlaceBlock ---

    @Test
    @DisplayName("Phase 3: WorldProtectionHelper.canPlaceBlock uses EntityPlaceEvent exposing intended placedState and honors cancellation")
    void testWorldProtectionCanPlaceBlockEventContract() throws Exception {
        // Null safety checks
        assertFalse(WorldProtectionHelper.canPlaceBlock(null, BlockPos.ZERO, Blocks.OAK_LOG.defaultBlockState(), null));
        assertFalse(WorldProtectionHelper.canPlaceBlock(null, null, Blocks.OAK_LOG.defaultBlockState(), null));
        assertFalse(WorldProtectionHelper.canPlaceBlock(null, BlockPos.ZERO, null, null));

        // Verify canPlaceBlock no longer fires BreakBlockEvent
        String helperSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/util/WorldProtectionHelper.java"), StandardCharsets.UTF_8);
        int canPlaceIdx = helperSrc.indexOf("public static boolean canPlaceBlock(");
        int nextMethodIdx = helperSrc.indexOf("public static Level.ExplosionInteraction getExplosionInteraction(");
        assertTrue(canPlaceIdx > 0 && nextMethodIdx > canPlaceIdx);
        String canPlaceBody = helperSrc.substring(canPlaceIdx, nextMethodIdx);
        assertFalse(canPlaceBody.contains("new BreakBlockEvent"),
                "canPlaceBlock must not fire BreakBlockEvent");
        assertTrue(canPlaceBody.contains("EntityPlaceEvent"),
                "canPlaceBlock must fire BlockEvent.EntityPlaceEvent");

        // Verify PrePlaceBlockEvent dispatches to BlockEvent.EntityPlaceEvent listeners on NeoForge.EVENT_BUS
        // and exposes intendedPlacedState via both getPlacedBlock() and getState().
        Class<?> prePlaceClass = Class.forName(
                "com.hamzazengin.shinobi.util.WorldProtectionHelper$PrePlaceBlockEvent");
        Constructor<?> ctor = prePlaceClass.getDeclaredConstructor(
                BlockSnapshot.class, BlockState.class, net.minecraft.world.entity.Entity.class, BlockState.class);
        ctor.setAccessible(true);

        // Create a minimal BlockSnapshot backed by a stub LevelAccessor (no world mutation needed)
        net.minecraft.world.level.LevelAccessor stubLevel = (net.minecraft.world.level.LevelAccessor)
                java.lang.reflect.Proxy.newProxyInstance(
                        net.minecraft.world.level.LevelAccessor.class.getClassLoader(),
                        new Class<?>[]{net.minecraft.world.level.LevelAccessor.class},
                        (proxy, method, args) -> {
                            if ("getBlockState".equals(method.getName())) {
                                return Blocks.AIR.defaultBlockState();
                            }
                            if ("getBlockEntity".equals(method.getName())) {
                                return null;
                            }
                            return null;
                        }
                );
        BlockSnapshot snapshot = BlockSnapshot.create(
                net.minecraft.world.level.Level.OVERWORLD, stubLevel, BlockPos.ZERO);
        BlockState intended = Blocks.OAK_LOG.defaultBlockState();

        AtomicBoolean listenerCalled = new AtomicBoolean(false);
        AtomicReference<BlockState> seenPlaced = new AtomicReference<>();
        AtomicReference<BlockState> seenState = new AtomicReference<>();
        AtomicBoolean shouldCancel = new AtomicBoolean(true);

        Consumer<BlockEvent.EntityPlaceEvent> listener = event -> {
            if (event.getPos().equals(BlockPos.ZERO)) {
                listenerCalled.set(true);
                seenPlaced.set(event.getPlacedBlock());
                seenState.set(event.getState());
                if (shouldCancel.get()) {
                    event.setCanceled(true);
                }
            }
        };

        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, listener);
        try {
            // Case 1: Canceled by protection listener -> isCanceled() == true
            BlockEvent.EntityPlaceEvent canceledEvent = (BlockEvent.EntityPlaceEvent)
                    ctor.newInstance(snapshot, Blocks.STONE.defaultBlockState(), null, intended);
            NeoForge.EVENT_BUS.post(canceledEvent);
            assertTrue(listenerCalled.get(), "BlockEvent.EntityPlaceEvent listener must receive PrePlaceBlockEvent");
            assertEquals(intended, seenPlaced.get(), "getPlacedBlock() must expose intended placedState, not AIR");
            assertEquals(intended, seenState.get(), "getState() must expose intended placedState, not AIR");
            assertTrue(canceledEvent.isCanceled(), "Canceled EntityPlaceEvent must report isCanceled() == true");

            // Case 2: Permitted by protection listener -> isCanceled() == false
            listenerCalled.set(false);
            shouldCancel.set(false);
            BlockEvent.EntityPlaceEvent allowedEvent = (BlockEvent.EntityPlaceEvent)
                    ctor.newInstance(snapshot, Blocks.STONE.defaultBlockState(), null, intended);
            NeoForge.EVENT_BUS.post(allowedEvent);
            assertTrue(listenerCalled.get());
            assertFalse(allowedEvent.isCanceled(), "Uncanceled EntityPlaceEvent must report isCanceled() == false");
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
    }

    // --- Phase 4: Water Walk Fluid Consistency & Side-Isolated Dive Sync ---

    @Test
    @DisplayName("Phase 4: Unified FluidTags.WATER helper and side-isolated SHIFT_HOLD_TICKS prevent SP double-ticking")
    void testWaterWalkFluidConsistencyAndDiveIsolation() throws IOException {
        assertFalse(WaterWalkAbility.isWalkableWaterFluid(null));
        assertFalse(WaterWalkAbility.isWalkableWaterFluid(Fluids.EMPTY.defaultFluidState()));
        assertFalse(WaterWalkAbility.isWalkableWaterFluid(Fluids.LAVA.defaultFluidState()));
        assertTrue(WaterWalkAbility.isWalkableWaterFluid(Fluids.WATER.defaultFluidState()));
        assertTrue(WaterWalkAbility.isWalkableWaterFluid(Fluids.FLOWING_WATER.defaultFluidState()));

        String liquidMixin = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/LiquidBlockWalkMixin.java"),
                StandardCharsets.UTF_8);
        String livingMixin = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/LivingEntityWaterWalkMixin.java"),
                StandardCharsets.UTF_8);
        assertTrue(liquidMixin.contains("WaterWalkAbility.isWalkableWaterFluid("));
        assertTrue(livingMixin.contains("WaterWalkAbility.isWalkableWaterFluid("));
        assertFalse(livingMixin.contains("Fluids.WATER"),
                "LivingEntityWaterWalkMixin must not hardcode Fluids.WATER directly");

        // Side-isolated SHIFT_HOLD_TICKS: client and server must NOT double-increment the same player in integrated server
        UUID playerId = UUID.randomUUID();
        try {
            for (int tick = 1; tick <= WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS; tick++) {
                int clientTicks = WaterWalkAbility.updateShiftHoldTicks(playerId, true, true);
                int serverTicks = WaterWalkAbility.updateShiftHoldTicks(playerId, true, false);
                assertEquals(tick, clientTicks, "Client shift hold ticks must advance 1 per tick");
                assertEquals(tick, serverTicks, "Server shift hold ticks must advance 1 per tick independently");
            }
            assertTrue(WaterWalkAbility.isIntentionalWaterDive(true,
                    WaterWalkAbility.getShiftHoldTicks(playerId, true)));
            assertTrue(WaterWalkAbility.isIntentionalWaterDive(true,
                    WaterWalkAbility.getShiftHoldTicks(playerId, false)));

            // Releasing shift on client resets client only; server resets when server sees release
            assertEquals(0, WaterWalkAbility.updateShiftHoldTicks(playerId, false, true));
            assertEquals(WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS,
                    WaterWalkAbility.getShiftHoldTicks(playerId, false));
            assertEquals(0, WaterWalkAbility.updateShiftHoldTicks(playerId, false, false));
            assertEquals(0, WaterWalkAbility.getShiftHoldTicks(playerId, false));
        } finally {
            WaterWalkAbility.clearWallJumpState(playerId);
        }
    }

    // --- Phase 5: Anti-Kick Hardening & Forgiveness Bounds ---

    @Test
    @DisplayName("Phase 5: ServerGamePacketListenerImplMixin shadows zero private vanilla fields and forgiveness is strictly bounded")
    void testAntiKickMixinHardeningAndForgivenessPredicates() throws IOException {
        String mixinSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/ServerGamePacketListenerImplMixin.java"),
                StandardCharsets.UTF_8);
        assertFalse(mixinSrc.contains("lastSupportedBlocksSend"),
                "Mixin must not shadow private lastSupportedBlocksSend");
        assertFalse(mixinSrc.contains("clientIsFloating"),
                "Mixin must not shadow private clientIsFloating");
        assertFalse(mixinSrc.contains("aboveGroundTickCount"),
                "Mixin must not shadow private aboveGroundTickCount");
        assertFalse(mixinSrc.contains("private int tickCount"),
                "Mixin must not shadow private tickCount");
        assertTrue(mixinSrc.contains("resetFlyingTicks()"),
                "Mixin must use public ServerGamePacketListenerImpl.resetFlyingTicks()");

        // Wall walk forgiveness requires toggle + wall contact + server cling + (creative or recent chakra drain)
        assertFalse(WaterWalkAbility.shouldForgiveWallWalkFloating(false, true, true, false, true));
        assertFalse(WaterWalkAbility.shouldForgiveWallWalkFloating(true, false, true, false, true));
        assertFalse(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, false, false, true));
        assertFalse(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, true, false, false),
                "Survival player without active chakra drain must NOT receive floating forgiveness");
        assertTrue(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, true, false, true));
        assertTrue(WaterWalkAbility.shouldForgiveWallWalkFloating(true, true, true, true, false));

        UUID playerId = UUID.randomUUID();
        try {
            // Wall chakra consumption freshness expires after WALL_CHAKRA_CONSUME_MAX_STALE_TICKS
            WaterWalkAbility.recordWallChakraConsumption(playerId, 100L);
            assertTrue(WaterWalkAbility.hasRecentWallChakraConsumption(playerId, 100L));
            assertTrue(WaterWalkAbility.hasRecentWallChakraConsumption(playerId, 102L));
            assertFalse(WaterWalkAbility.hasRecentWallChakraConsumption(playerId, 103L));

            // DoubleJump grace expires after window AND resets immediately on landing (resetAirJump)
            DoubleJumpHelper.markAirJumpUsed(playerId, 200L);
            assertTrue(DoubleJumpHelper.hasAntiKickGrace(playerId, 200L + DoubleJumpHelper.ANTI_KICK_GRACE_TICKS));
            assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 201L + DoubleJumpHelper.ANTI_KICK_GRACE_TICKS));

            DoubleJumpHelper.markAirJumpUsed(playerId, 300L);
            assertTrue(DoubleJumpHelper.hasAntiKickGrace(playerId, 305L));
            DoubleJumpHelper.resetAirJump(playerId);
            assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 305L),
                    "DoubleJump anti-kick grace must clear immediately on landing");

            // Kawarimi grace expires after window AND resets immediately on landing (clearTeleportGrace)
            KawarimiJutsuAbility.markTeleportGrace(playerId, 400L);
            assertTrue(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 400L + KawarimiJutsuAbility.ANTI_KICK_GRACE_TICKS));
            assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 401L + KawarimiJutsuAbility.ANTI_KICK_GRACE_TICKS));

            KawarimiJutsuAbility.markTeleportGrace(playerId, 500L);
            assertTrue(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 505L));
            KawarimiJutsuAbility.clearTeleportGrace(playerId);
            assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 505L),
                    "Kawarimi anti-kick grace must clear immediately on landing");
        } finally {
            WaterWalkAbility.clearWallJumpState(playerId);
            DoubleJumpHelper.clearPlayerState(playerId);
            KawarimiJutsuAbility.clearTeleportGrace(playerId);
        }
    }
}
