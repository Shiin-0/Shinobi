package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.bingo.BingoHuntManager.ActiveHunt;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class BingoHuntStateTest {

    @BeforeEach
    void setUp() {
        BingoHuntState.clearAll();
    }

    private static ActiveHunt newHunt(UUID ownerId, long startTick) {
        BingoTargetDefinition def = new BingoTargetDefinition(
                "test_target",
                NinjaRank.JONIN,
                BingoTargetDefinition.EntityArchetype.ROGUE_CAPTAIN,
                BingoBookProfile.ElementTheme.FIRE,
                120.0D,
                6.0D,
                100,
                50,
                10,
                List.of(),
                1
        );
        return new ActiveHunt(ownerId, def, Level.OVERWORLD, new BlockPos(200, 64, -200), null, startTick);
    }

    @Test
    @DisplayName("Active hunt, target entity reverse map, and compass cooldown lifecycle stay consistent")
    void huntAndTargetEntityLifecycle() {
        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();
        UUID mobA = UUID.randomUUID();
        ActiveHunt huntA = newHunt(ownerA, 100L);
        huntA.spawnedEntityId = mobA;
        ActiveHunt huntB = newHunt(ownerB, 200L);

        BingoHuntState.putHunt(ownerA, huntA);
        BingoHuntState.bindTargetEntity(mobA, ownerA);
        BingoHuntState.setLastCompassPulse(ownerA, 120L);
        BingoHuntState.putHunt(ownerB, huntB);

        assertEquals(2, BingoHuntState.activeHuntCount());
        assertEquals(1, BingoHuntState.targetMappingCount());
        assertEquals(1, BingoHuntState.compassCooldownCount());
        assertTrue(BingoHuntState.hasActiveHunt(ownerA));
        assertEquals(ownerA, BingoHuntState.getOwnerForTargetEntity(mobA));
        assertEquals(120L, BingoHuntState.getLastCompassPulse(ownerA, -1L));

        // Clearing ownerA removes hunt, reverse entity link, and cooldown without affecting ownerB
        assertSame(huntA, BingoHuntState.clearPlayer(ownerA));
        assertFalse(BingoHuntState.hasActiveHunt(ownerA));
        assertNull(BingoHuntState.getOwnerForTargetEntity(mobA));
        assertEquals(-1L, BingoHuntState.getLastCompassPulse(ownerA, -1L));
        assertTrue(BingoHuntState.hasActiveHunt(ownerB));

        // Global clearAll resets everything including intel sessions
        assertTrue(BingoHuntState.claimDefenseIntel("konoha:session-1"));
        BingoHuntState.clearAll();
        assertTrue(BingoHuntState.isEmpty());
        assertEquals(0, BingoHuntState.targetMappingCount());
        assertEquals(0, BingoHuntState.compassCooldownCount());
        assertEquals(0, BingoHuntState.intelSessionCount());
    }

    @Test
    @DisplayName("Defense intel deduplication allows exactly one claim per non-blank session key")
    void defenseIntelDeduplication() {
        assertFalse(BingoHuntState.claimDefenseIntel(null));
        assertFalse(BingoHuntState.claimDefenseIntel(""));
        assertFalse(BingoHuntState.claimDefenseIntel("   "));

        assertTrue(BingoHuntState.claimDefenseIntel("suna:leader-1"));
        assertFalse(BingoHuntState.claimDefenseIntel("suna:leader-1"));
        assertTrue(BingoHuntState.claimDefenseIntel("suna:leader-2"));
        assertEquals(2, BingoHuntState.intelSessionCount());
    }
}
