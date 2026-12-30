package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.bingo.BingoHuntManager.CompassDirection;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.DistanceBand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BingoCompassHelperTest {

    @Test
    @DisplayName("All 8 compass directions and zero offset resolve accurately")
    void allCompassDirectionsResolve() {
        assertEquals(CompassDirection.N, BingoCompassHelper.computeCompassDirection(0.0D, 0.0D));
        assertEquals(CompassDirection.N, BingoCompassHelper.computeCompassDirection(0.0D, -100.0D));
        assertEquals(CompassDirection.NE, BingoCompassHelper.computeCompassDirection(100.0D, -100.0D));
        assertEquals(CompassDirection.E, BingoCompassHelper.computeCompassDirection(100.0D, 0.0D));
        assertEquals(CompassDirection.SE, BingoCompassHelper.computeCompassDirection(100.0D, 100.0D));
        assertEquals(CompassDirection.S, BingoCompassHelper.computeCompassDirection(0.0D, 100.0D));
        assertEquals(CompassDirection.SW, BingoCompassHelper.computeCompassDirection(-100.0D, 100.0D));
        assertEquals(CompassDirection.W, BingoCompassHelper.computeCompassDirection(-100.0D, 0.0D));
        assertEquals(CompassDirection.NW, BingoCompassHelper.computeCompassDirection(-100.0D, -100.0D));
    }

    @Test
    @DisplayName("Distance bands respect exact boundary thresholds")
    void distanceBandBoundaries() {
        assertEquals(DistanceBand.CLOSE, BingoCompassHelper.computeDistanceBand(0.0D));
        assertEquals(DistanceBand.CLOSE, BingoCompassHelper.computeDistanceBand(47.99D));
        assertEquals(DistanceBand.MEDIUM, BingoCompassHelper.computeDistanceBand(48.0D));
        assertEquals(DistanceBand.MEDIUM, BingoCompassHelper.computeDistanceBand(149.99D));
        assertEquals(DistanceBand.FAR, BingoCompassHelper.computeDistanceBand(150.0D));
        assertEquals(DistanceBand.FAR, BingoCompassHelper.computeDistanceBand(300.0D));
        assertEquals(DistanceBand.VERY_FAR, BingoCompassHelper.computeDistanceBand(300.01D));
    }

    @Test
    @DisplayName("Anchor distance, village safe-zone, cooldown, and time formatting rules hold")
    void anchorSafeZoneCooldownAndFormat() {
        assertFalse(BingoCompassHelper.isAnchorDistanceValid(BingoHuntManager.MIN_ANCHOR_DISTANCE - 1));
        assertTrue(BingoCompassHelper.isAnchorDistanceValid(BingoHuntManager.MIN_ANCHOR_DISTANCE));
        assertTrue(BingoCompassHelper.isAnchorDistanceValid(BingoHuntManager.MAX_ANCHOR_DISTANCE));
        assertFalse(BingoCompassHelper.isAnchorDistanceValid(BingoHuntManager.MAX_ANCHOR_DISTANCE + 1));

        assertFalse(BingoCompassHelper.isOutsideVillageSafeZones(BingoHuntManager.MIN_VILLAGE_SAFE_DISTANCE - 0.1D));
        assertTrue(BingoCompassHelper.isOutsideVillageSafeZones(BingoHuntManager.MIN_VILLAGE_SAFE_DISTANCE));

        assertFalse(BingoCompassHelper.isCompassOnCooldown(-1L, 0L));
        assertTrue(BingoCompassHelper.isCompassOnCooldown(100L, 100L + BingoHuntManager.COMPASS_COOLDOWN_TICKS - 1));
        assertFalse(BingoCompassHelper.isCompassOnCooldown(100L, 100L + BingoHuntManager.COMPASS_COOLDOWN_TICKS));

        assertEquals("0:00", BingoCompassHelper.formatRemainingTime(0L));
        assertEquals("0:01", BingoCompassHelper.formatRemainingTime(1L));
        assertEquals("1:00", BingoCompassHelper.formatRemainingTime(1200L));
        assertEquals("0:00", BingoCompassHelper.formatRemainingTime(-50L));
    }
}
