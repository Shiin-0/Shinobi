package com.hamzazengin.shinobi.village;

import javax.annotation.Nullable;

/**
 * Five-tier village standing scale shared by village reputation, NPC reactions, and future trade/Sensei phases.
 */
public enum VillageReputationTier {
    HOSTILE("hostile", -100, -1, 0xEF4444, 0, false, false),
    OUTSIDER("outsider", 0, 99, 0x94A3B8, 0, true, false),
    ALLY("ally", 100, 299, 0x38BDF8, 0, true, true),
    HONORED("honored", 300, 599, 0xA855F7, 10, true, true),
    HERO("hero", 600, 1000, 0xF59E0B, 20, true, true);

    public static final int MIN_SCORE = -100;
    public static final int MAX_SCORE = 1000;

    private final String id;
    private final int minScore;
    private final int maxScore;
    private final int colorRgb;
    private final int discountPercent;
    private final boolean canTradeWithVillagers;
    private final boolean canAccessSenseiTrades;
    private final String translationKey;

    VillageReputationTier(String id, int minScore, int maxScore, int colorRgb,
                          int discountPercent, boolean canTradeWithVillagers, boolean canAccessSenseiTrades) {
        this.id = id;
        this.minScore = minScore;
        this.maxScore = maxScore;
        this.colorRgb = colorRgb & 0x00FFFFFF;
        this.discountPercent = discountPercent;
        this.canTradeWithVillagers = canTradeWithVillagers;
        this.canAccessSenseiTrades = canAccessSenseiTrades;
        this.translationKey = "shinobi.reputation.tier." + id;
    }

    public static int clampScore(int score) {
        return Math.max(MIN_SCORE, Math.min(MAX_SCORE, score));
    }

    public static VillageReputationTier fromScore(int rawScore) {
        int score = clampScore(rawScore);
        if (score < 0) {
            return HOSTILE;
        }
        if (score < 100) {
            return OUTSIDER;
        }
        if (score < 300) {
            return ALLY;
        }
        if (score < 600) {
            return HONORED;
        }
        return HERO;
    }

    public String getId() {
        return this.id;
    }

    public int getMinScore() {
        return this.minScore;
    }

    public int getMaxScore() {
        return this.maxScore;
    }

    public int getColor() {
        return this.colorRgb;
    }

    public int getColorArgb() {
        return 0xFF000000 | this.colorRgb;
    }

    public int getDiscountPercent() {
        return this.discountPercent;
    }

    public float getPriceMultiplier() {
        return 1.0F - (this.discountPercent / 100.0F);
    }

    public boolean isHostile() {
        return this == HOSTILE;
    }

    public boolean canTradeWithVillagers() {
        return this.canTradeWithVillagers;
    }

    public boolean canAccessSenseiTrades() {
        return this.canAccessSenseiTrades;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }

    @Nullable
    public VillageReputationTier nextTier() {
        int nextOrdinal = this.ordinal() + 1;
        VillageReputationTier[] all = values();
        return nextOrdinal < all.length ? all[nextOrdinal] : null;
    }

    public int pointsToNextTier(int rawScore) {
        VillageReputationTier next = nextTier();
        if (next == null) {
            return 0;
        }
        return Math.max(0, next.minScore - clampScore(rawScore));
    }

    public float progressWithinTier(int rawScore) {
        int score = clampScore(rawScore);
        VillageReputationTier tier = fromScore(score);
        int span = tier.maxScore - tier.minScore + 1;
        if (span <= 0) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, (score - tier.minScore) / (float) span));
    }
}
