package com.hamzazengin.shinobi.entity.ai;

import java.util.EnumMap;

/**
 * Tracks both a shared global jutsu cooldown and per-ability cooldowns on an entity
 * to prevent infinite same-tick jutsu spamming.
 */
public class NinjaJutsuCooldowns {

    public static final int DEFAULT_DISRUPTION_COOLDOWN_ADD = 30;
    public static final int MAX_DISRUPTED_GLOBAL_COOLDOWN = 120;
    public static final int DEFAULT_DISRUPTION_WEAKEN_TICKS = 80;
    public static final int DISRUPTION_RESIST_TICKS = 20;
    public static final float DISRUPTION_DAMAGE_MULTIPLIER = 0.82F;

    private int globalJutsuCooldown;
    private int disruptionWeakenTicks;
    private int disruptionResistTicks;
    private final EnumMap<NinjaJutsuType, Integer> abilityCooldowns = new EnumMap<>(NinjaJutsuType.class);

    public NinjaJutsuCooldowns() {
        this(0);
    }

    public NinjaJutsuCooldowns(int initialGlobalCooldown) {
        this.globalJutsuCooldown = Math.max(0, initialGlobalCooldown);
        for (NinjaJutsuType type : NinjaJutsuType.values()) {
            this.abilityCooldowns.put(type, 0);
        }
    }

    /**
     * Decrements global, per-ability, and chakra-disruption counters once per server tick.
     */
    public void tick() {
        if (this.globalJutsuCooldown > 0) {
            this.globalJutsuCooldown--;
        }
        if (this.disruptionWeakenTicks > 0) {
            this.disruptionWeakenTicks--;
        }
        if (this.disruptionResistTicks > 0) {
            this.disruptionResistTicks--;
        }
        for (NinjaJutsuType type : NinjaJutsuType.values()) {
            int current = this.abilityCooldowns.getOrDefault(type, 0);
            if (current > 0) {
                this.abilityCooldowns.put(type, current - 1);
            }
        }
    }

    /**
     * Applies a bounded chakra disruption impulse (e.g. from Hyuga Gentle Fist or Samehada).
     * Returns {@code true} if the disruption took effect, or {@code false} if resisted.
     */
    public boolean applyChakraDisruption(int addedCooldownTicks, int weakenDurationTicks) {
        if (this.disruptionResistTicks > 0) {
            return false;
        }
        int safeAdd = Math.max(0, addedCooldownTicks);
        int nextGlobal = Math.min(MAX_DISRUPTED_GLOBAL_COOLDOWN, this.globalJutsuCooldown + safeAdd);
        if (nextGlobal > this.globalJutsuCooldown) {
            this.globalJutsuCooldown = nextGlobal;
        }
        this.disruptionWeakenTicks = Math.max(this.disruptionWeakenTicks, Math.max(0, weakenDurationTicks));
        this.disruptionResistTicks = DISRUPTION_RESIST_TICKS;
        return true;
    }

    public int getDisruptionWeakenTicks() {
        return this.disruptionWeakenTicks;
    }

    public int getDisruptionResistTicks() {
        return this.disruptionResistTicks;
    }

    public float getDisruptedDamageMultiplier() {
        return this.disruptionWeakenTicks > 0 ? DISRUPTION_DAMAGE_MULTIPLIER : 1.0F;
    }

    public float consumeDisruptedDamageMultiplier() {
        if (this.disruptionWeakenTicks > 0) {
            this.disruptionWeakenTicks = 0;
            return DISRUPTION_DAMAGE_MULTIPLIER;
        }
        return 1.0F;
    }

    public int getGlobalJutsuCooldown() {
        return this.globalJutsuCooldown;
    }

    public void setGlobalJutsuCooldown(int ticks) {
        this.globalJutsuCooldown = Math.max(0, ticks);
    }

    public int getAbilityCooldown(NinjaJutsuType type) {
        return this.abilityCooldowns.getOrDefault(type, 0);
    }

    public void setAbilityCooldown(NinjaJutsuType type, int ticks) {
        this.abilityCooldowns.put(type, Math.max(0, ticks));
    }

    public boolean isReady(NinjaJutsuType type) {
        return this.globalJutsuCooldown <= 0 && this.getAbilityCooldown(type) <= 0;
    }

    /**
     * Locks both the shared global cooldown and the specific ability cooldown atomically.
     */
    public void trigger(NinjaJutsuType type, int abilityCooldownTicks, int globalCooldownTicks) {
        this.setAbilityCooldown(type, abilityCooldownTicks);
        this.setGlobalJutsuCooldown(Math.max(this.globalJutsuCooldown, globalCooldownTicks));
    }
}
