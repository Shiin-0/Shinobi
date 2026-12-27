package com.hamzazengin.shinobi.client;

import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationTier;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Client-side cache of the local player's standing with all five Great Shinobi Villages.
 * Populated by {@code ClientVillageReputationSyncPacket} and cleared on disconnect/clone.
 */
public final class ClientVillageReputationState {

    private static final int[] SCORES = new int[ShinobiVillage.COUNT];

    private ClientVillageReputationState() {
    }

    public static void applySync(@Nullable int[] incomingScores) {
        if (incomingScores == null) {
            clear();
            return;
        }
        for (int i = 0; i < SCORES.length; i++) {
            SCORES[i] = i < incomingScores.length ? VillageReputationTier.clampScore(incomingScores[i]) : 0;
        }
    }

    public static int getScore(@Nullable ShinobiVillage village) {
        if (village == null) {
            return 0;
        }
        return SCORES[village.ordinal()];
    }

    public static VillageReputationTier getTier(@Nullable ShinobiVillage village) {
        return VillageReputationTier.fromScore(getScore(village));
    }

    public static void clear() {
        Arrays.fill(SCORES, 0);
    }
}
