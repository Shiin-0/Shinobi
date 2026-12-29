package com.hamzazengin.shinobi.capabilities;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link NinjaMission} lifecycle and persistence on {@link NinjaData}.
 */
public class NinjaMissionLogicTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify NinjaMission lifecycle: accept, progress, complete, claim reward, abandon, and NBT")
    public void testMissionLifecycleAndNBT() {
        assertEquals("", ninjaData.getActiveMissionId());
        assertEquals("NONE", ninjaData.getMissionStatus());
        assertEquals(0, ninjaData.getCompletedMissionsCount());

        assertTrue(ninjaData.acceptMission(NinjaMission.D_RANK_PATROL));
        assertEquals("d_rank_patrol", ninjaData.getActiveMissionId());
        assertEquals("IN_PROGRESS", ninjaData.getMissionStatus());
        assertEquals(0, ninjaData.getMissionProgress());

        assertFalse(ninjaData.incrementMissionProgress(9));
        assertEquals(9, ninjaData.getMissionProgress());
        assertFalse(NinjaMission.D_RANK_PATROL.isCompleted(ninjaData));

        assertTrue(ninjaData.incrementMissionProgress(1));
        assertEquals(10, ninjaData.getMissionProgress());
        assertEquals("COMPLETED", ninjaData.getMissionStatus());
        assertTrue(NinjaMission.D_RANK_PATROL.isCompleted(ninjaData));

        CompoundTag tag = new CompoundTag();
        ninjaData.saveNBTData(tag);
        NinjaData restored = new NinjaData(false);
        restored.loadNBTData(tag);
        assertEquals("d_rank_patrol", restored.getActiveMissionId());
        assertEquals(10, restored.getMissionProgress());
        assertEquals("COMPLETED", restored.getMissionStatus());

        restored.setBaseMaxChakra(200.0f);
        restored.setBaseMaxStamina(200.0f);
        assertTrue(restored.claimMissionReward());
        assertEquals("", restored.getActiveMissionId());
        assertEquals("NONE", restored.getMissionStatus());
        assertEquals(1, restored.getCompletedMissionsCount());
        assertTrue(restored.getChakraExp() > 0.0f);
        assertTrue(restored.getStaminaExp() > 0.0f);

        assertTrue(restored.acceptMission(NinjaMission.D_RANK_PATROL));
        restored.incrementMissionProgress(3);
        restored.abandonMission();
        assertEquals("", restored.getActiveMissionId());
        assertEquals(0, restored.getMissionProgress());
        assertEquals("NONE", restored.getMissionStatus());
    }
}
