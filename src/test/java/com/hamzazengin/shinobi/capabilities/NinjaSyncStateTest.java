package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.data.TrackedMasteryMap;
import com.hamzazengin.shinobi.network.sync.NinjaSyncFields;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.id;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Focused unit tests for {@link NinjaSyncState} dirty-bitmask tracking,
 * sync throttling snapshots, and derived public visual stages.
 */
public class NinjaSyncStateTest {

    @Test
    @DisplayName("Verify dirty bitmask tracking and runSyncApply suppression")
    public void testDirtyMasksAndSyncSuppression() {
        NinjaSyncState state = new NinjaSyncState();
        assertEquals(0L, state.getDirtySelfMask());
        assertEquals(0, state.getDirtyPublicMask());

        state.markSelfDirty(NinjaSyncFields.SELF_CHAKRA);
        state.markPublicDirty(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
        assertTrue((state.getDirtySelfMask() & NinjaSyncFields.SELF_CHAKRA) != 0L);
        assertTrue((state.getDirtyPublicMask() & NinjaSyncFields.PUBLIC_SHARINGAN_STAGE) != 0);

        state.runSyncApply(() -> {
            state.markSelfDirty(NinjaSyncFields.SELF_STAMINA);
            state.markPublicDirty(NinjaSyncFields.PUBLIC_SAGE_STAGE);
        });
        assertEquals(0L, state.getDirtySelfMask() & NinjaSyncFields.SELF_STAMINA);
        assertEquals(0, state.getDirtyPublicMask() & NinjaSyncFields.PUBLIC_SAGE_STAGE);

        state.clearSelfDirtyBits(NinjaSyncFields.SELF_CHAKRA);
        state.clearPublicDirtyBits(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
        assertEquals(0L, state.getDirtySelfMask());
        assertEquals(0, state.getDirtyPublicMask());
    }

    @Test
    @DisplayName("Verify recordSelfSyncSent snapshots values and ticks")
    public void testRecordSelfSyncSent() {
        NinjaSyncState state = new NinjaSyncState();
        state.recordSelfSyncSent(
                NinjaSyncFields.SELF_CHAKRA | NinjaSyncFields.SELF_STAMINA | NinjaSyncFields.SELF_ACTIVE_HAND_TICKS,
                42L, 75.5f, 60.0f, 12);

        assertEquals(75.5f, state.getLastSyncedChakra(), 0.001f);
        assertEquals(60.0f, state.getLastSyncedStamina(), 0.001f);
        assertEquals(12, state.getLastSyncedHandTicks());
        assertEquals(42L, state.getLastChakraSyncTick());
        assertEquals(42L, state.getLastStaminaSyncTick());
        assertEquals(42L, state.getLastHandTicksSyncTick());
        assertEquals(Long.MIN_VALUE, state.getLastChakraExpSyncTick());
    }

    @Test
    @DisplayName("Verify derived Sharingan visual stage recomputation marks public dirty bit")
    public void testDerivedVisualStages() {
        NinjaSyncState state = new NinjaSyncState();
        TrackedMasteryMap mastery = new TrackedMasteryMap(() -> {});
        mastery.put(id("sharingan"), 700);

        state.recomputeDerivedVisualStages(mastery, true);
        assertEquals(SharinganStage.MANGEKYOU, state.getSyncedSharinganStage());
        assertTrue((state.getDirtyPublicMask() & NinjaSyncFields.PUBLIC_SHARINGAN_STAGE) != 0);

        state.setRawSyncedSharinganStage((byte) 99);
        assertEquals(SharinganStage.ONE_TOMOE, state.getSyncedSharinganStage());
    }
}
