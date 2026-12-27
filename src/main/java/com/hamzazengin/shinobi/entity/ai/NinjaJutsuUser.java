package com.hamzazengin.shinobi.entity.ai;

/**
 * Capability-like contract implemented by Ninja mobs that use {@link NinjaJutsuAttackGoal}
 * so the goal can manage shared and per-ability cooldowns cleanly on the entity.
 */
public interface NinjaJutsuUser {

    NinjaJutsuCooldowns getJutsuCooldowns();

    default int getGlobalJutsuCooldown() {
        return this.getJutsuCooldowns().getGlobalJutsuCooldown();
    }

    default void setGlobalJutsuCooldown(int ticks) {
        this.getJutsuCooldowns().setGlobalJutsuCooldown(ticks);
    }

    default int getJutsuCooldown(NinjaJutsuType type) {
        return this.getJutsuCooldowns().getAbilityCooldown(type);
    }

    default void setJutsuCooldown(NinjaJutsuType type, int ticks) {
        this.getJutsuCooldowns().setAbilityCooldown(type, ticks);
    }

    default boolean isBossTelegraphWindingUp() {
        return false;
    }

    default boolean applyChakraDisruption(int addedCooldownTicks, int weakenDurationTicks) {
        return this.getJutsuCooldowns().applyChakraDisruption(addedCooldownTicks, weakenDurationTicks);
    }

    default float getDisruptedDamageMultiplier() {
        return this.getJutsuCooldowns().getDisruptedDamageMultiplier();
    }
}
