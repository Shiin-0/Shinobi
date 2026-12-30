package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.endgame.ValleyArenaManager;
import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.events.RankExamDuelManager;
import com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class Phase1StabilityLifecycleTest {

    @BeforeEach
    void setUp() {
        ValleyArenaManager.clearAll();
        ServerSecurityValidator.resetRateLimits();
        PlayerEvents.clearAllPlayerCaches();
    }

    @Test
    @DisplayName("ValleyArenaManager.clearAll resets active arenas and cooldowns")
    void valleyArenaClearAllResetsState() {
        BlockPos altar = new BlockPos(10, 64, -20);
        ValleyArenaManager.markArenaActiveForTesting(Level.OVERWORLD, altar, 100L);
        ValleyArenaManager.markCooldownForTesting(Level.OVERWORLD, altar, 6100L);

        assertTrue(ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar));
        assertTrue(ValleyArenaManager.getRemainingCooldownTicks(Level.OVERWORLD, altar, 100L) > 0L);

        ValleyArenaManager.clearAll();

        assertFalse(ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar));
        assertEquals(0L, ValleyArenaManager.getRemainingCooldownTicks(Level.OVERWORLD, altar, 100L));
        assertTrue(ValleyArenaManager.getActiveArenaKeys().isEmpty());
        assertTrue(ValleyArenaManager.getArenaCooldownsSnapshot().isEmpty());
    }

    @Test
    @DisplayName("PlayerEvents.clearAllPlayerCaches clears ValleyArenaManager and delegates cleanly")
    void playerEventsClearAllClearsValleyArenaAndManagers() {
        BlockPos altar = new BlockPos(4, 70, 8);
        ValleyArenaManager.markArenaActiveForTesting(Level.OVERWORLD, altar, 50L);
        ValleyArenaManager.markCooldownForTesting(Level.OVERWORLD, altar, 6050L);

        PlayerEvents.clearAllPlayerCaches();

        assertFalse(ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar));
        assertEquals(0L, ValleyArenaManager.getRemainingCooldownTicks(Level.OVERWORLD, altar, 50L));
        assertDoesNotThrow(RankExamDuelManager::clearAll);
        assertDoesNotThrow(TwinTantoLifecycleHandler::clearAll);
        assertDoesNotThrow(() -> ChakraReceiverRodItem.clearPlayerCooldown(UUID.randomUUID()));
        assertDoesNotThrow(ChakraReceiverRodItem::clearCooldowns);
    }

    @Test
    @DisplayName("Anti-kick mixin guard rejects flying, spectator, passenger, dead, dying, and sleeping players")
    void antiKickEligibilityGuardCoversAllEdgeCases() {
        // Normal / non-flying creative player is eligible
        assertTrue(WaterWalkAbility.isEligibleForAntiKickGuard(false, false, false, true, false, false));

        // Each disqualifying state blocks anti-kick reset/cancellation
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(true, false, false, true, false, false));
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(false, true, false, true, false, false));
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(false, false, true, true, false, false));
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(false, false, false, false, false, false));
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(false, false, false, true, true, false));
        assertFalse(WaterWalkAbility.isEligibleForAntiKickGuard(false, false, false, true, false, true));
    }

    @Test
    @DisplayName("ServerSecurityValidator toggle cast timestamps clear on player logout and global reset")
    void serverSecurityValidatorClearsToggleCastTimestamps() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();
        Identifier abilityId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, abilityId, 100L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, abilityId, 120L));
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerB, abilityId, 100L));
        assertEquals(2, ServerSecurityValidator.getTrackedTogglePlayerCount());

        ServerSecurityValidator.clearPlayer(playerA);
        assertEquals(1, ServerSecurityValidator.getTrackedTogglePlayerCount());
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, abilityId, 121L));

        ServerSecurityValidator.resetRateLimits();
        assertEquals(0, ServerSecurityValidator.getTrackedTogglePlayerCount());
    }
}
