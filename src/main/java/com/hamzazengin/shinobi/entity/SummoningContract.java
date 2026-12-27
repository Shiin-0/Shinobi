package com.hamzazengin.shinobi.entity;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Summoning contracts available for Kuchiyose no Jutsu.
 * Each contract defines a distinct summon identity and combat/support stat profile.
 */
public enum SummoningContract {
    NINKEN("ninken", 1.00D, 1.35D, 1.10D),
    TOAD("toad", 1.35D, 0.95D, 1.25D),
    SNAKE("snake", 0.95D, 1.15D, 1.20D),
    SLUG("slug", 1.25D, 0.85D, 0.55D);

    private final String id;
    private final double healthMultiplier;
    private final double speedMultiplier;
    private final double attackDamageMultiplier;

    SummoningContract(String id, double healthMultiplier, double speedMultiplier, double attackDamageMultiplier) {
        this.id = id;
        this.healthMultiplier = healthMultiplier;
        this.speedMultiplier = speedMultiplier;
        this.attackDamageMultiplier = attackDamageMultiplier;
    }

    public String getId() {
        return this.id;
    }

    public String getTranslationKey() {
        return "summon.shinobi." + this.id;
    }

    public String getSynergyTranslationKey() {
        return "tooltip.shinobi.summon_synergy." + this.id;
    }

    public double getHealthMultiplier() {
        return this.healthMultiplier;
    }

    public double getSpeedMultiplier() {
        return this.speedMultiplier;
    }

    public double getAttackDamageMultiplier() {
        return this.attackDamageMultiplier;
    }

    public SummoningContract next() {
        SummoningContract[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static SummoningContract fromId(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return NINKEN;
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (SummoningContract contract : values()) {
            if (contract.id.equals(normalized)) {
                return contract;
            }
        }
        return NINKEN;
    }
}
