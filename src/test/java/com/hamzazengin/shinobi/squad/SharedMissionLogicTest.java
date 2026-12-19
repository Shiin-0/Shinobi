package com.hamzazengin.shinobi.squad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SharedMissionLogicTest {

    @Test
    void checksSameDimensionAndRangeBoundaries() {
        assertTrue(SharedMissionHelper.isWithinShareRange(true, 0.0D, 64.0D));
        assertTrue(SharedMissionHelper.isWithinShareRange(true, 64.0D * 64.0D, 64.0D));
        assertFalse(SharedMissionHelper.isWithinShareRange(true, 64.01D * 64.01D, 64.0D));
        assertFalse(SharedMissionHelper.isWithinShareRange(false, 1.0D, 64.0D));
        assertFalse(SharedMissionHelper.isWithinShareRange(true, 1.0D, 0.0D));
    }
}
