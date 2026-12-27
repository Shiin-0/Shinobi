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
        builder.push(ShinobiConfig.CATEGORY_PLAYER);
        builder.push(ShinobiConfig.CATEGORY_ENERGY_BARS);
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

        builder.push(ShinobiConfig.CATEGORY_DODGE);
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

        builder.push(ShinobiConfig.CATEGORY_DOUBLE_JUMP);
        doubleJumpEnabled = builder.comment("Enable stamina-based mid-air double jump")
                .define("doubleJumpEnabled", true);
        doubleJumpStaminaCost = builder.comment("Stamina consumed per mid-air double jump")
                .defineInRange("doubleJumpStaminaCost", 16.0D, 0.0D, 200.0D);
        builder.pop();
        builder.pop();
    }

    void loadIntoCache() {
        ShinobiConfig.startingChakra = startingChakra.get().floatValue();
        ShinobiConfig.startingStamina = startingStamina.get().floatValue();
        ShinobiConfig.maxChakra = maxChakra.get().floatValue();
        ShinobiConfig.maxStamina = maxStamina.get().floatValue();
        ShinobiConfig.chakraRegenRate = chakraRegenRate.get().floatValue();
        ShinobiConfig.staminaRegenRate = staminaRegenRate.get().floatValue();
        ShinobiConfig.chakraRegenMultiplier = chakraRegenMultiplier.get().floatValue();
        ShinobiConfig.staminaRegenMultiplier = staminaRegenMultiplier.get().floatValue();
        ShinobiConfig.waterWalkSpeed = waterWalkSpeed.get();

        ShinobiConfig.dodgeEnabled = dodgeEnabled.get();
        ShinobiConfig.dodgeStaminaCost = dodgeStaminaCost.get().floatValue();
        ShinobiConfig.dodgeCooldownTicks = dodgeCooldownTicks.get();
        ShinobiConfig.dodgeIframeTicks = dodgeIframeTicks.get();
        ShinobiConfig.dodgeHorizontalSpeed = dodgeHorizontalSpeed.get();
        ShinobiConfig.dodgeVerticalBoost = dodgeVerticalBoost.get();

        ShinobiConfig.doubleJumpEnabled = doubleJumpEnabled.get();
        ShinobiConfig.doubleJumpStaminaCost = doubleJumpStaminaCost.get().floatValue();
    }

    static void resetDefaults() {
        ShinobiConfig.startingChakra = 100.0F;
        ShinobiConfig.startingStamina = 100.0F;
        ShinobiConfig.maxChakra = 1000.0F;
        ShinobiConfig.maxStamina = 800.0F;
        ShinobiConfig.chakraRegenRate = 0.05F;
        ShinobiConfig.staminaRegenRate = 0.4F;
        ShinobiConfig.chakraRegenMultiplier = 1.0F;
        ShinobiConfig.staminaRegenMultiplier = 1.0F;
        ShinobiConfig.waterWalkSpeed = 1.0D;

        ShinobiConfig.dodgeEnabled = true;
        ShinobiConfig.dodgeStaminaCost = 20.0F;
        ShinobiConfig.dodgeCooldownTicks = 30;
        ShinobiConfig.dodgeIframeTicks = 2;
        ShinobiConfig.dodgeHorizontalSpeed = 0.95D;
        ShinobiConfig.dodgeVerticalBoost = 0.14D;

        ShinobiConfig.doubleJumpEnabled = true;
        ShinobiConfig.doubleJumpStaminaCost = 16.0F;
    }
}
