package com.hamzazengin.shinobi.clans;

import com.hamzazengin.shinobi.capabilities.NinjaRank;

import javax.annotation.Nullable;

/**
 * Centralized ANBU/Kage late-game passive bridge scaling for non-Uchiha clans
 * (without adding new v1.2 Kage jutsus). Lower ranks retain exact base values.
 */
public final class ClanLateGameScaling {

    private ClanLateGameScaling() {
    }

    public static float getNaraCooldownMultiplier(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 0.82F;
        }
        if (rank == NinjaRank.ANBU) {
            return 0.86F;
        }
        return 0.90F;
    }

    public static float getShinobiChakraCostMultiplier(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 0.84F;
        }
        if (rank == NinjaRank.ANBU) {
            return 0.87F;
        }
        return 0.90F;
    }

    public static float getKaguyaIncomingDamageMultiplier(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 0.80F;
        }
        if (rank == NinjaRank.ANBU) {
            return 0.82F;
        }
        return 0.85F;
    }

    public static float getHyugaUnarmedMultiplier(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 1.30F;
        }
        if (rank == NinjaRank.ANBU) {
            return 1.15F;
        }
        return 1.00F;
    }

    public static float getUzumakiMaxChakraBonusRatio(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 0.16F;
        }
        if (rank == NinjaRank.ANBU) {
            return 0.08F;
        }
        return 0.00F;
    }

    public static float getSenjuStaminaAndVitalityMultiplier(@Nullable NinjaRank rank) {
        if (rank == NinjaRank.KAGE) {
            return 1.16F;
        }
        if (rank == NinjaRank.ANBU) {
            return 1.08F;
        }
        return 1.00F;
    }
}
