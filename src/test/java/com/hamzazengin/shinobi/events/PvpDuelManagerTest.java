package com.hamzazengin.shinobi.events;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PvpDuelManagerTest {

    @Test
    void nonLethalThresholdTriggersAtOrBelowOneHp() {
        assertTrue(PvpDuelManager.shouldEndNonLethal(10.0F, 9.0F));
        assertTrue(PvpDuelManager.shouldEndNonLethal(5.0F, 12.0F));
        assertFalse(PvpDuelManager.shouldEndNonLethal(10.0F, 8.5F));
    }

    @Test
    void arenaBoundsChecksHorizontalDistance() {
        Vec3 center = new Vec3(0.0, 64.0, 0.0);
        assertFalse(PvpDuelManager.isOutsideArena(new Vec3(32.0, 90.0, 0.0), center, 32.0));
        assertTrue(PvpDuelManager.isOutsideArena(new Vec3(32.1, 64.0, 0.0), center, 32.0));
    }
}
