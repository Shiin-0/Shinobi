package com.hamzazengin.shinobi.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Defines and caches the {@code server.player} configuration section
 * (energy bars, water walk, dodge, and double jump).
 */
final class ServerPlayerConfigSection {

    final ModConfigSpec.DoubleValue startingChakra;
    final ModConfigSpec.DoubleValue startingStamina;
    final ModConfigSpec.DoubleValue maxChakra;
    final ModConfigSpec.DoubleValue maxStamina;
    final ModConfigSpec.DoubleValue chakraRegenRate;
    final ModConfigSpec.DoubleValue staminaRegenRate;
    final ModConfigSpec.DoubleValue chakraRegenMultiplier;
    final ModConfigSpec.DoubleValue staminaRegenMultiplier;
    final ModConfigSpec.DoubleValue waterWalkSpeed;

    final ModConfigSpec.BooleanValue dodgeEnabled;
    final ModConfigSpec.DoubleValue dodgeStaminaCost;
    final ModConfigSpec.IntValue dodgeCooldownTicks;
    final ModConfigSpec.IntValue dodgeIframeTicks;
    final ModConfigSpec.DoubleValue dodgeHorizontalSpeed;
    final ModConfigSpec.DoubleValue dodgeVerticalBoost;

    final ModConfigSpec.BooleanValue doubleJumpEnabled;
    final ModConfigSpec.DoubleValue doubleJumpStaminaCost;

    ServerPlayerConfigSection(ModConfigSpec.Builder builder) {
        builder.push(NarutoConfig.CATEGORY_PLAYER);
        builder.push(NarutoConfig.CATEGORY_ENERGY_BARS);
        startingChakra = builder.comment("Initial base maximum chakra for a new shinobi")
                .defineInRange("startingChakra", 100.0D, 10.0D, 10000.0D);
        startingStamina = builder.comment("Initial base maximum stamina for a new shinobi")
                .defineInRange("startingStamina", 100.0D, 10.0D, 10000.0D);
        maxChakra = builder.comment("Maximum trainable base chakra cap")
                .defineInRange("maxChakra", 1000.0D, 100.0D, 100000.0D);
        maxStamina = builder.comment("Maximum trainable base stamina cap")
                .defineInRange("maxStamina", 800.0D, 100.0D, 100000.0D);
        chakraRegenRate = builder.comment("Passive chakra restored per tick when not locked")
                .defineInRange("chakraRegenRate", 0.05D, 0.001D, 100.0D);
        staminaRegenRate = builder.comment("Passive stamina restored per tick when not locked")
                .defineInRange("staminaRegenRate", 0.4D, 0.001D, 100.0D);
        chakraRegenMultiplier = builder.comment("Global multiplier applied to passive chakra regeneration rate")
                .translation("shinobi.configuration.chakraRegenMultiplier")
                .defineInRange("chakraRegenMultiplier", 1.0D, 0.1D, 5.0D);
        staminaRegenMultiplier = builder.comment("Global multiplier applied to passive stamina regeneration rate")
                .translation("shinobi.configuration.staminaRegenMultiplier")
                .defineInRange("staminaRegenMultiplier", 1.0D, 0.1D, 5.0D);
        builder.pop();

        waterWalkSpeed = builder.comment("Horizontal speed multiplier while walking on water")
                .defineInRange("waterWalkSpeed", 1.0D, 0.25D, 3.0D);

        builder.push(NarutoConfig.CATEGORY_DODGE);
        dodgeEnabled = builder.comment("Enable stamina-based double-tap dodge/sidestep")
                .define("dodgeEnabled", true);
        dodgeStaminaCost = builder.comment("Stamina consumed per dodge")
                .defineInRange("dodgeStaminaCost", 20.0D, 0.0D, 200.0D);
        dodgeCooldownTicks = builder.comment("Cooldown in ticks between dodges")
                .defineInRange("dodgeCooldownTicks", 30, 5, 200);
        dodgeIframeTicks = builder.comment("Invulnerability ticks granted on dodge start")
                .defineInRange("dodgeIframeTicks", 2, 0, 20);
        dodgeHorizontalSpeed = builder.comment("Horizontal velocity impulse of dodge")
                .defineInRange("dodgeHorizontalSpeed", 0.95D, 0.3D, 2.5D);
        dodgeVerticalBoost = builder.comment("Vertical hop impulse of dodge")
                .defineInRange("dodgeVerticalBoost", 0.14D, 0.0D, 0.6D);
        builder.pop();

        builder.push(NarutoConfig.CATEGORY_DOUBLE_JUMP);
        doubleJumpEnabled = builder.comment("Enable stamina-based mid-air double jump")
                .define("doubleJumpEnabled", true);
        doubleJumpStaminaCost = builder.comment("Stamina consumed per mid-air double jump")
                .defineInRange("doubleJumpStaminaCost", 16.0D, 0.0D, 200.0D);
        builder.pop();
        builder.pop();
    }

    void loadIntoCache() {
        NarutoConfig.startingChakra = startingChakra.get().floatValue();
        NarutoConfig.startingStamina = startingStamina.get().floatValue();
        NarutoConfig.maxChakra = maxChakra.get().floatValue();
        NarutoConfig.maxStamina = maxStamina.get().floatValue();
        NarutoConfig.chakraRegenRate = chakraRegenRate.get().floatValue();
        NarutoConfig.staminaRegenRate = staminaRegenRate.get().floatValue();
        NarutoConfig.chakraRegenMultiplier = chakraRegenMultiplier.get().floatValue();
        NarutoConfig.staminaRegenMultiplier = staminaRegenMultiplier.get().floatValue();
        NarutoConfig.waterWalkSpeed = waterWalkSpeed.get();

        NarutoConfig.dodgeEnabled = dodgeEnabled.get();
        NarutoConfig.dodgeStaminaCost = dodgeStaminaCost.get().floatValue();
        NarutoConfig.dodgeCooldownTicks = dodgeCooldownTicks.get();
        NarutoConfig.dodgeIframeTicks = dodgeIframeTicks.get();
        NarutoConfig.dodgeHorizontalSpeed = dodgeHorizontalSpeed.get();
        NarutoConfig.dodgeVerticalBoost = dodgeVerticalBoost.get();

        NarutoConfig.doubleJumpEnabled = doubleJumpEnabled.get();
        NarutoConfig.doubleJumpStaminaCost = doubleJumpStaminaCost.get().floatValue();
    }

    static void resetDefaults() {
        NarutoConfig.startingChakra = 100.0F;
        NarutoConfig.startingStamina = 100.0F;
        NarutoConfig.maxChakra = 1000.0F;
        NarutoConfig.maxStamina = 800.0F;
        NarutoConfig.chakraRegenRate = 0.05F;
        NarutoConfig.staminaRegenRate = 0.4F;
        NarutoConfig.chakraRegenMultiplier = 1.0F;
        NarutoConfig.staminaRegenMultiplier = 1.0F;
        NarutoConfig.waterWalkSpeed = 1.0D;

        NarutoConfig.dodgeEnabled = true;
        NarutoConfig.dodgeStaminaCost = 20.0F;
        NarutoConfig.dodgeCooldownTicks = 30;
        NarutoConfig.dodgeIframeTicks = 2;
        NarutoConfig.dodgeHorizontalSpeed = 0.95D;
        NarutoConfig.dodgeVerticalBoost = 0.14D;

        NarutoConfig.doubleJumpEnabled = true;
        NarutoConfig.doubleJumpStaminaCost = 16.0F;
    }
}
