package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.block.weapons.PaperBombOwnerSavedData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneTracker;
import com.hamzazengin.shinobi.events.DynamicAmbushHandler;
import com.hamzazengin.shinobi.events.PvpDuelManager;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Shinobi v1.1.1 Phase 1 (multiplayer security, global clone cap,
 * paper bomb ownership, mixin hardening, ambush cooldown persistence, and duel shutdown cleanup).
 */
class V111Phase1SecurityHardeningTest {

    @AfterEach
    void cleanup() {
        DoubleJumpHelper.clearAllState();
        KawarimiJutsuAbility.clearAllGrace();
        WaterWalkAbility.clearAllState();
        ShadowCloneTracker.clearAll();
        PvpDuelManager.clearForTesting();
    }

    @Test
    void serverSquadActionPacketUsesValidateBasePacket() throws IOException {
        Path path = Path.of("src/main/java/com/hamzazengin/shinobi/network/c2s/ServerSquadActionPacket.java");
        String source = Files.readString(path);
        assertTrue(source.contains("ServerSecurityValidator.validateBasePacket(player, \"squad_action\")"),
                "ServerSquadActionPacket must validate base player state (alive/non-spectator) and rate limit");
        assertFalse(source.contains("validateRateLimit("),
                "ServerSquadActionPacket must not bypass player state validation via validateRateLimit alone");
    }

    @Test
    void shadowCloneTrackerGlobalLimitDefaultsAndFifoEviction() {
        assertEquals(64, ShinobiConfig.maxGlobalActiveClones);
        assertEquals(0, ShadowCloneTracker.getGlobalActiveCount());

        List<String> existing = List.of("p1:a", "p1:b", "p2:c", "p3:d");
        List<String> evicted = ShadowCloneTracker.computeGlobalFifoEvictions(existing, 2, 5);
        assertEquals(List.of("p1:a"), evicted);

        List<String> evictedNone = ShadowCloneTracker.computeGlobalFifoEvictions(existing, 1, 5);
        assertTrue(evictedNone.isEmpty());

        List<String> evictedAll = ShadowCloneTracker.computeGlobalFifoEvictions(existing, 4, 4);
        assertEquals(existing, evictedAll);

        assertEquals(0, ShadowCloneTracker.enforceGlobalLimitForNewSpawn(2, 64));
        ShadowCloneTracker.clearAll();
        assertEquals(0, ShadowCloneTracker.getGlobalActiveCount());
    }

    @Test
    void paperBombOwnerDataTracksAndProtectsClaims() {
        PaperBombOwnerSavedData data = new PaperBombOwnerSavedData();
        BlockPos pos = new BlockPos(10, 64, -20);
        UUID owner = UUID.randomUUID();

        assertNull(data.getOwner(pos));
        data.setOwner(pos, owner);
        assertEquals(owner, data.getOwner(pos));
        assertEquals(1, data.size());

        data.removeOwner(pos);
        assertNull(data.getOwner(pos));
        assertTrue(data.isEmpty());

        // Tripwire detonation policy: allow entity trap damage when unknown/offline, block damage only when online & allowed.
        assertTrue(PaperBombOwnerSavedData.shouldAllowTripwireDetonation(false, false, false));
        assertTrue(PaperBombOwnerSavedData.shouldAllowTripwireDetonation(true, false, false));
        assertFalse(PaperBombOwnerSavedData.shouldAllowTripwireDetonation(true, true, false));
        assertTrue(PaperBombOwnerSavedData.shouldAllowTripwireDetonation(true, true, true));

        assertFalse(PaperBombOwnerSavedData.canBombDamageBlocks(false, false, true));
        assertFalse(PaperBombOwnerSavedData.canBombDamageBlocks(true, false, true));
        assertFalse(PaperBombOwnerSavedData.canBombDamageBlocks(true, true, false));
        assertTrue(PaperBombOwnerSavedData.canBombDamageBlocks(true, true, true));
    }

    @Test
    void doubleJumpGraceEnforcesVerticalRiseAndGroundTermination() {
        UUID playerId = UUID.randomUUID();
        DoubleJumpHelper.markAirJumpUsed(playerId, 100L, 64.0D);

        assertTrue(DoubleJumpHelper.hasAntiKickGrace(playerId, 110L, 66.0D, false));
        assertTrue(DoubleJumpHelper.hasAntiKickGrace(playerId, 110L, 68.5D, false));
        assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 110L, 68.51D, false),
                "Vertical rise beyond +4.5 blocks must not keep anti-kick grace");
        assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 131L, 65.0D, false),
                "Grace must expire after ANTI_KICK_GRACE_TICKS");

        DoubleJumpHelper.markAirJumpUsed(playerId, 200L, 70.0D);
        assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 205L, 70.0D, true),
                "Landing on ground must immediately end double jump grace");
        assertFalse(DoubleJumpHelper.hasAntiKickGrace(playerId, 206L, 71.0D, false),
                "Grace must stay cleared after landing");
    }

    @Test
    void kawarimiGraceEnforcesVerticalRiseAndGroundTermination() {
        UUID playerId = UUID.randomUUID();
        KawarimiJutsuAbility.markTeleportGrace(playerId, 50L, 80.0D);

        assertTrue(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 55L, 81.5D, false));
        assertTrue(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 55L, 83.0D, false));
        assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 55L, 83.01D, false),
                "Vertical rise beyond +3.0 blocks must not keep Kawarimi anti-kick grace");
        assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 66L, 80.0D, false));

        KawarimiJutsuAbility.markTeleportGrace(playerId, 90L, 80.0D);
        assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 92L, 80.0D, true));
        assertFalse(KawarimiJutsuAbility.hasAntiKickGrace(playerId, 93L, 80.5D, false));
    }

    @Test
    void mixinsUseOnlyInjectAnnotations() throws IOException {
        List<Path> mixins = List.of(
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/TripWireBlockMixin.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/ServerGamePacketListenerImplMixin.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/LiquidBlockWalkMixin.java"),
                Path.of("src/main/java/com/hamzazengin/shinobi/mixin/common/LivingEntityWaterWalkMixin.java")
        );
        for (Path mixin : mixins) {
            String src = Files.readString(mixin);
            assertFalse(src.contains("@Redirect"), mixin + " must not use @Redirect");
            assertFalse(src.contains("@Overwrite"), mixin + " must not use @Overwrite");
            assertFalse(src.contains("@ModifyReturnValue"), mixin + " must not use @ModifyReturnValue");
            assertTrue(src.contains("@Inject"), mixin + " must use @Inject");
        }
    }

    @Test
    void waterWalkDiveAndSideStateIsolation() {
        UUID playerId = UUID.randomUUID();
        assertFalse(WaterWalkAbility.isIntentionalWaterDive(true, WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS - 1));
        assertTrue(WaterWalkAbility.isIntentionalWaterDive(true, WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS));
        assertFalse(WaterWalkAbility.isIntentionalWaterDive(false, WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS + 5));

        for (int i = 0; i < WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS; i++) {
            WaterWalkAbility.updateShiftHoldTicks(playerId, true, false);
        }
        assertEquals(WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS, WaterWalkAbility.getShiftHoldTicks(playerId, false));
        assertEquals(0, WaterWalkAbility.getShiftHoldTicks(playerId, true));

        WaterWalkAbility.clearWallJumpState(playerId);
        assertEquals(0, WaterWalkAbility.getShiftHoldTicks(playerId, false));
    }

    @Test
    void ambushCooldownResilientToClockRollbackAndNegativeTimestamps() {
        long cooldown = 36000L;
        assertFalse(DynamicAmbushHandler.isCooldownActive(1000L, -1L, cooldown));
        assertFalse(DynamicAmbushHandler.isCooldownActive(-5L, 0L, cooldown));
        assertFalse(DynamicAmbushHandler.isCooldownActive(1000L, 5000L, cooldown),
                "Future-stuck timestamp must not permanently block ambushes");
        assertTrue(DynamicAmbushHandler.isCooldownActive(10000L, 5000L, cooldown));
        assertTrue(DynamicAmbushHandler.isCooldownActive(40999L, 5000L, cooldown));
        assertFalse(DynamicAmbushHandler.isCooldownActive(41000L, 5000L, cooldown));
        assertFalse(DynamicAmbushHandler.isCooldownActive(50000L, 5000L, 0L));
    }

    @Test
    void pvpDuelManagerServerStoppingClearsStateSafely() {
        PvpDuelManager.onServerStopping(null);
        assertEquals(0, PvpDuelManager.getActiveDuelCount());
        assertEquals(0, PvpDuelManager.getPendingChallengeCount());
    }
}
