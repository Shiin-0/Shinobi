package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.data.TrackedMasteryMap;
import com.hamzazengin.shinobi.network.sync.NinjaSyncFields;
import net.minecraft.resources.Identifier;

/**
 * Package-private holder for {@link NinjaData} dirty-bitmask tracking,
 * sync throttling snapshots, and derived public visual stages.
 */
final class NinjaSyncState {

    private static final Identifier SHARINGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

    // --- Derived Public Visual Stages (privacy-preserving sync for remote observers) ---
    private byte syncedSharinganStage = 0;
    private byte syncedSageStage = 1;

    // --- Dirty-Bitmask & Sync Throttling State ---
    private long dirtySelfMask;
    private byte dirtyPublicMask;
    private boolean applyingSync;

    private float lastSyncedChakra;
    private float lastSyncedStamina;
    private int lastSyncedHandTicks;
    private long lastChakraSyncTick = Long.MIN_VALUE;
    private long lastStaminaSyncTick = Long.MIN_VALUE;
    private long lastTicksChanneledSyncTick = Long.MIN_VALUE;
    private long lastChakraExpSyncTick = Long.MIN_VALUE;
    private long lastStaminaExpSyncTick = Long.MIN_VALUE;
    private long lastHandTicksSyncTick = Long.MIN_VALUE;

    void markSelfDirty(long bit) {
        if (!this.applyingSync) {
            this.dirtySelfMask |= (bit & NinjaSyncFields.ALL_SELF_MASK);
        }
    }

    void markPublicDirty(byte bit) {
        if (!this.applyingSync) {
            this.dirtyPublicMask = (byte) ((this.dirtyPublicMask | bit) & NinjaSyncFields.ALL_PUBLIC_MASK);
        }
    }

    long getDirtySelfMask() {
        return this.dirtySelfMask;
    }

    byte getDirtyPublicMask() {
        return this.dirtyPublicMask;
    }

    void clearSelfDirtyBits(long mask) {
        this.dirtySelfMask &= ~mask;
    }

    void clearPublicDirtyBits(byte mask) {
        this.dirtyPublicMask = (byte) (this.dirtyPublicMask & ~mask);
    }

    void clearAllDirty() {
        this.dirtySelfMask = 0L;
        this.dirtyPublicMask = 0;
    }

    void runSyncApply(Runnable action) {
        if (action == null) {
            return;
        }
        boolean previous = this.applyingSync;
        this.applyingSync = true;
        try {
            action.run();
        } finally {
            this.applyingSync = previous;
        }
    }

    void recomputeDerivedVisualStages(TrackedMasteryMap jutsuMastery, boolean markDirtyIfChanged) {
        int sharinganMastery = jutsuMastery.getOrDefault(SHARINGAN_ID, 0);
        byte nextSharingan = (byte) SharinganAbility.getStage(sharinganMastery).ordinal();
        if (this.syncedSharinganStage != nextSharingan) {
            this.syncedSharinganStage = nextSharingan;
            if (markDirtyIfChanged) {
                markPublicDirty(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
            }
        }

        int sageMastery = jutsuMastery.getOrDefault(SageModeHelper.SAGE_MODE_ID, 0);
        byte nextSage = (byte) SageModeHelper.clampStage(SageModeHelper.getSageStage(sageMastery));
        if (this.syncedSageStage != nextSage) {
            this.syncedSageStage = nextSage;
            if (markDirtyIfChanged) {
                markPublicDirty(NinjaSyncFields.PUBLIC_SAGE_STAGE);
            }
        }
    }

    SharinganStage getSyncedSharinganStage() {
        SharinganStage[] stages = SharinganStage.values();
        int idx = this.syncedSharinganStage;
        if (idx < 0 || idx >= stages.length) {
            return SharinganStage.ONE_TOMOE;
        }
        return stages[idx];
    }

    byte getSyncedSharinganStageOrdinal() {
        return this.syncedSharinganStage;
    }

    void setRawSyncedSharinganStage(byte ordinal) {
        SharinganStage[] stages = SharinganStage.values();
        byte clamped = (ordinal >= 0 && ordinal < stages.length) ? ordinal : 0;
        if (this.syncedSharinganStage != clamped) {
            this.syncedSharinganStage = clamped;
            markPublicDirty(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
        }
    }

    int getSyncedSageStage() {
        return SageModeHelper.clampStage(this.syncedSageStage);
    }

    byte getSyncedSageStageByte() {
        return (byte) SageModeHelper.clampStage(this.syncedSageStage);
    }

    void setRawSyncedSageStage(byte stage) {
        byte clamped = (byte) SageModeHelper.clampStage(stage);
        if (this.syncedSageStage != clamped) {
            this.syncedSageStage = clamped;
            markPublicDirty(NinjaSyncFields.PUBLIC_SAGE_STAGE);
        }
    }

    float getLastSyncedChakra() {
        return this.lastSyncedChakra;
    }

    float getLastSyncedStamina() {
        return this.lastSyncedStamina;
    }

    int getLastSyncedHandTicks() {
        return this.lastSyncedHandTicks;
    }

    long getLastChakraSyncTick() {
        return this.lastChakraSyncTick;
    }

    long getLastStaminaSyncTick() {
        return this.lastStaminaSyncTick;
    }

    long getLastTicksChanneledSyncTick() {
        return this.lastTicksChanneledSyncTick;
    }

    long getLastChakraExpSyncTick() {
        return this.lastChakraExpSyncTick;
    }

    long getLastStaminaExpSyncTick() {
        return this.lastStaminaExpSyncTick;
    }

    long getLastHandTicksSyncTick() {
        return this.lastHandTicksSyncTick;
    }

    void recordSelfSyncSent(long sentMask, long currentTick,
                            float chakra, float stamina, int activeHandJutsuTicks) {
        if ((sentMask & NinjaSyncFields.SELF_CHAKRA) != 0L) {
            this.lastSyncedChakra = chakra;
            this.lastChakraSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_STAMINA) != 0L) {
            this.lastSyncedStamina = stamina;
            this.lastStaminaSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_TICKS_CHANNELED) != 0L) {
            this.lastTicksChanneledSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_CHAKRA_EXP) != 0L) {
            this.lastChakraExpSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_STAMINA_EXP) != 0L) {
            this.lastStaminaExpSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_ACTIVE_HAND_TICKS) != 0L) {
            this.lastSyncedHandTicks = activeHandJutsuTicks;
            this.lastHandTicksSyncTick = currentTick;
        }
    }
}
