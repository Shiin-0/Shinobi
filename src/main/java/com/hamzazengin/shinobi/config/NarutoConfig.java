package com.hamzazengin.shinobi.config;

import com.hamzazengin.shinobi.client.gui.BarDesigns;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common NeoForge {@link ModConfigSpec} configuration and cached runtime values
 * for chakra/stamina limits, jutsu balance, weapons, and HUD presentation.
 */
public class NarutoConfig {

    public static final String SERVER = "server";
    public static final String CLIENT = "client";
    public static final String CATEGORY_PLAYER = "player";
    public static final String CATEGORY_ENERGY_BARS = "energy_bars";
    public static final String CATEGORY_JUTSU = "jutsu";
    public static final String CATEGORY_WEAPONS = "weapons";
    public static final String CATEGORY_UI = "ui";
    public static final String CATEGORY_DODGE = "dodge";
    public static final String CATEGORY_AMBUSH = "ambush";

    private static final int BAR_DESIGN_COUNT = BarDesigns.BarInfo.values().length;

    private static final ModConfigSpec.Builder SERVER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    // --- Spec Values ---
    private static final ModConfigSpec.DoubleValue STARTING_CHAKRA_SPEC;
    private static final ModConfigSpec.DoubleValue STARTING_STAMINA_SPEC;
    private static final ModConfigSpec.DoubleValue MAX_CHAKRA_SPEC;
    private static final ModConfigSpec.DoubleValue MAX_STAMINA_SPEC;
    private static final ModConfigSpec.DoubleValue CHAKRA_REGEN_RATE_SPEC;
    private static final ModConfigSpec.DoubleValue STAMINA_REGEN_RATE_SPEC;
    private static final ModConfigSpec.DoubleValue WATER_WALK_SPEED_SPEC;

    private static final ModConfigSpec.BooleanValue DODGE_ENABLED_SPEC;
    private static final ModConfigSpec.DoubleValue DODGE_STAMINA_COST_SPEC;
    private static final ModConfigSpec.IntValue DODGE_COOLDOWN_TICKS_SPEC;
    private static final ModConfigSpec.IntValue DODGE_IFRAME_TICKS_SPEC;
    private static final ModConfigSpec.DoubleValue DODGE_HORIZONTAL_SPEED_SPEC;
    private static final ModConfigSpec.DoubleValue DODGE_VERTICAL_BOOST_SPEC;

    private static final ModConfigSpec.BooleanValue AMBUSH_ENABLED_SPEC;
    private static final ModConfigSpec.IntValue AMBUSH_CHECK_INTERVAL_TICKS_SPEC;
    private static final ModConfigSpec.IntValue AMBUSH_PLAYER_COOLDOWN_TICKS_SPEC;
    private static final ModConfigSpec.DoubleValue AMBUSH_CHANCE_MULTIPLIER_SPEC;

    private static final ModConfigSpec.BooleanValue JUTSU_WORLD_DAMAGE_SPEC;
    private static final ModConfigSpec.BooleanValue AMATERASU_PLACE_FIRE_SPEC;
    private static final ModConfigSpec.IntValue AMATERASU_DURATION_TICKS_SPEC;

    private static final ModConfigSpec.DoubleValue KAWARIMI_MIN_DISTANCE_SPEC;
    private static final ModConfigSpec.DoubleValue KAWARIMI_MAX_DISTANCE_SPEC;
    private static final ModConfigSpec.IntValue KAWARIMI_MIN_COOLDOWN_TICKS_SPEC;
    private static final ModConfigSpec.IntValue KAWARIMI_MAX_COOLDOWN_TICKS_SPEC;
    private static final ModConfigSpec.IntValue KAWARIMI_MIN_CAST_TICKS_SPEC;
    private static final ModConfigSpec.IntValue KAWARIMI_MAX_CAST_TICKS_SPEC;

    private static final ModConfigSpec.DoubleValue WATER_LIGHTNING_DAMAGE_MULT_SPEC;
    private static final ModConfigSpec.IntValue WATER_LIGHTNING_SLOWNESS_TICKS_SPEC;
    private static final ModConfigSpec.DoubleValue EARTH_LIGHTNING_DAMAGE_MULT_SPEC;
    private static final ModConfigSpec.DoubleValue WIND_FIRE_SPEED_MULT_SPEC;
    private static final ModConfigSpec.DoubleValue WIND_FIRE_RADIUS_MULT_SPEC;

    private static final ModConfigSpec.BooleanValue PAPERBOMB_BLOCK_DAMAGE_SPEC;
    private static final ModConfigSpec.DoubleValue PAPERBOMB_EXPLOSION_RADIUS_SPEC;
    private static final ModConfigSpec.BooleanValue KUNAI_BLOCK_DAMAGE_SPEC;
    private static final ModConfigSpec.DoubleValue KUNAI_EXPLOSION_RADIUS_SPEC;

    private static final ModConfigSpec.IntValue CHAKRA_BAR_DESIGN_SPEC;
    private static final ModConfigSpec.BooleanValue AUTO_HIDE_HUD_SPEC;
    private static final ModConfigSpec.IntValue HUD_FADE_DELAY_TICKS_SPEC;
    private static final ModConfigSpec.DoubleValue CAMERA_SHAKE_MULTIPLIER_SPEC;
    private static final ModConfigSpec.BooleanValue SHOW_BAR_TEXT_SPEC;
    private static final ModConfigSpec.BooleanValue ENABLE_FIRST_PERSON_JUTSU_SPEC;
    private static final ModConfigSpec.IntValue DODGE_DOUBLE_TAP_WINDOW_MS_SPEC;
    private static final ModConfigSpec.BooleanValue DODGE_FOV_PULSE_ENABLED_SPEC;
    private static final ModConfigSpec.DoubleValue DODGE_FOV_PULSE_STRENGTH_SPEC;

    public static final ModConfigSpec SERVER_CONFIG;
    public static final ModConfigSpec CLIENT_CONFIG;

    // --- Cached Runtime Variables ---
    public static float startingChakra = 100.0F;
    public static float startingStamina = 100.0F;
    public static float maxChakra = 1000.0F;
    public static float maxStamina = 800.0F;
    public static float chakraRegenRate = 0.05F;
    public static float staminaRegenRate = 0.4F;
    public static double waterWalkSpeed = 1.0D;

    public static boolean dodgeEnabled = true;
    public static float dodgeStaminaCost = 20.0F;
    public static int dodgeCooldownTicks = 30;
    public static int dodgeIframeTicks = 2;
    public static double dodgeHorizontalSpeed = 0.95D;
    public static double dodgeVerticalBoost = 0.14D;

    public static boolean ambushEnabled = true;
    public static int ambushCheckIntervalTicks = 6000;
    public static int ambushPlayerCooldownTicks = 36000;
    public static double ambushChanceMultiplier = 1.0D;

    public static boolean jutsuWorldDamage = true;
    public static boolean amaterasuPlaceFire = true;
    public static int amaterasuDurationTicks = 200;

    public static double kawarimiMinDistance = 4.0D;
    public static double kawarimiMaxDistance = 14.0D;
    public static int kawarimiMinCooldownTicks = 60;
    public static int kawarimiMaxCooldownTicks = 200;
    public static int kawarimiMinCastTicks = 0;
    public static int kawarimiMaxCastTicks = 6;

    public static float waterLightningDamageMultiplier = 1.25F;
    public static int waterLightningSlownessTicks = 60;
    public static float earthLightningDamageMultiplier = 0.85F;
    public static float windFireSpeedMultiplier = 1.35F;
    public static float windFireRadiusMultiplier = 1.35F;

    public static boolean paperbombBlockDamage = true;
    public static float paperbombExplosionRadius = 3.0F;
    public static boolean kunaiBlockDamage = false;
    public static float kunaiExplosionRadius = 2.0F;

    public static int chakraBarDesign = 0;
    public static boolean autoHideHud = false;
    public static int hudFadeDelayTicks = 100;
    public static double cameraShakeMultiplier = 1.0D;
    public static boolean showBarText = true;
    public static boolean enableFirstPersonJutsu = true;
    public static int dodgeDoubleTapWindowMs = 160;
    public static boolean dodgeFovPulseEnabled = true;
    public static float dodgeFovPulseStrength = 0.055F;

    static {
        SERVER_BUILDER.push(SERVER);

        SERVER_BUILDER.push(CATEGORY_PLAYER);
        SERVER_BUILDER.push(CATEGORY_ENERGY_BARS);
        STARTING_CHAKRA_SPEC = SERVER_BUILDER.comment("Initial base maximum chakra for a new shinobi")
                .defineInRange("startingChakra", 100.0D, 10.0D, 10000.0D);
        STARTING_STAMINA_SPEC = SERVER_BUILDER.comment("Initial base maximum stamina for a new shinobi")
                .defineInRange("startingStamina", 100.0D, 10.0D, 10000.0D);
        MAX_CHAKRA_SPEC = SERVER_BUILDER.comment("Maximum trainable base chakra cap")
                .defineInRange("maxChakra", 1000.0D, 100.0D, 100000.0D);
        MAX_STAMINA_SPEC = SERVER_BUILDER.comment("Maximum trainable base stamina cap")
                .defineInRange("maxStamina", 800.0D, 100.0D, 100000.0D);
        CHAKRA_REGEN_RATE_SPEC = SERVER_BUILDER.comment("Passive chakra restored per tick when not locked")
                .defineInRange("chakraRegenRate", 0.05D, 0.001D, 100.0D);
        STAMINA_REGEN_RATE_SPEC = SERVER_BUILDER.comment("Passive stamina restored per tick when not locked")
                .defineInRange("staminaRegenRate", 0.4D, 0.001D, 100.0D);
        SERVER_BUILDER.pop();

        WATER_WALK_SPEED_SPEC = SERVER_BUILDER.comment("Horizontal speed multiplier while walking on water")
                .defineInRange("waterWalkSpeed", 1.0D, 0.25D, 3.0D);

        SERVER_BUILDER.push(CATEGORY_DODGE);
        DODGE_ENABLED_SPEC = SERVER_BUILDER.comment("Enable stamina-based double-tap dodge/sidestep")
                .define("dodgeEnabled", true);
        DODGE_STAMINA_COST_SPEC = SERVER_BUILDER.comment("Stamina consumed per dodge")
                .defineInRange("dodgeStaminaCost", 20.0D, 0.0D, 200.0D);
        DODGE_COOLDOWN_TICKS_SPEC = SERVER_BUILDER.comment("Cooldown in ticks between dodges")
                .defineInRange("dodgeCooldownTicks", 30, 5, 200);
        DODGE_IFRAME_TICKS_SPEC = SERVER_BUILDER.comment("Invulnerability ticks granted on dodge start")
                .defineInRange("dodgeIframeTicks", 2, 0, 20);
        DODGE_HORIZONTAL_SPEED_SPEC = SERVER_BUILDER.comment("Horizontal velocity impulse of dodge")
                .defineInRange("dodgeHorizontalSpeed", 0.95D, 0.3D, 2.5D);
        DODGE_VERTICAL_BOOST_SPEC = SERVER_BUILDER.comment("Vertical hop impulse of dodge")
                .defineInRange("dodgeVerticalBoost", 0.14D, 0.0D, 0.6D);
        SERVER_BUILDER.pop();
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push(CATEGORY_AMBUSH);
        AMBUSH_ENABLED_SPEC = SERVER_BUILDER.comment("Enable rank-scaled dynamic night/open-field ninja ambushes")
                .define("ambushEnabled", true);
        AMBUSH_CHECK_INTERVAL_TICKS_SPEC = SERVER_BUILDER.comment("Interval in ticks between ambush checks (6000 = 5 min)")
                .defineInRange("ambushCheckIntervalTicks", 6000, 1200, 72000);
        AMBUSH_PLAYER_COOLDOWN_TICKS_SPEC = SERVER_BUILDER.comment("Minimum ticks between ambushes per player (36000 = 30 min)")
                .defineInRange("ambushPlayerCooldownTicks", 36000, 6000, 144000);
        AMBUSH_CHANCE_MULTIPLIER_SPEC = SERVER_BUILDER.comment("Multiplier applied to rank-based ambush trigger chances")
                .defineInRange("ambushChanceMultiplier", 1.0D, 0.0D, 3.0D);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push(CATEGORY_JUTSU);
        JUTSU_WORLD_DAMAGE_SPEC = SERVER_BUILDER.comment("Allow destructive jutsu terrain/fire effects")
                .define("jutsuWorldDamage", true);
        AMATERASU_PLACE_FIRE_SPEC = SERVER_BUILDER.comment("Allow Amaterasu to place black fire blocks")
                .define("amaterasuPlaceFire", true);
        AMATERASU_DURATION_TICKS_SPEC = SERVER_BUILDER.comment("Lifetime in ticks of Amaterasu black fire blocks")
                .defineInRange("amaterasuDurationTicks", 200, 1, 24000);

        KAWARIMI_MIN_DISTANCE_SPEC = SERVER_BUILDER.comment("Kawarimi substitution distance at max mastery")
                .defineInRange("kawarimiMinDistance", 4.0D, 1.0D, 32.0D);
        KAWARIMI_MAX_DISTANCE_SPEC = SERVER_BUILDER.comment("Kawarimi substitution distance at base mastery")
                .defineInRange("kawarimiMaxDistance", 14.0D, 1.0D, 64.0D);
        KAWARIMI_MIN_COOLDOWN_TICKS_SPEC = SERVER_BUILDER.comment("Kawarimi cooldown ticks at max mastery")
                .defineInRange("kawarimiMinCooldownTicks", 60, 5, 2400);
        KAWARIMI_MAX_COOLDOWN_TICKS_SPEC = SERVER_BUILDER.comment("Kawarimi cooldown ticks at base mastery")
                .defineInRange("kawarimiMaxCooldownTicks", 200, 5, 2400);
        KAWARIMI_MIN_CAST_TICKS_SPEC = SERVER_BUILDER.comment("Kawarimi cast delay ticks at max mastery")
                .defineInRange("kawarimiMinCastTicks", 0, 0, 40);
        KAWARIMI_MAX_CAST_TICKS_SPEC = SERVER_BUILDER.comment("Kawarimi cast delay ticks at base mastery")
                .defineInRange("kawarimiMaxCastTicks", 6, 0, 40);

        WATER_LIGHTNING_DAMAGE_MULT_SPEC = SERVER_BUILDER.comment("Lightning vs wet/water damage multiplier")
                .defineInRange("waterLightningDamageMultiplier", 1.25D, 1.0D, 5.0D);
        WATER_LIGHTNING_SLOWNESS_TICKS_SPEC = SERVER_BUILDER.comment("Slowness ticks applied by water+lightning conductivity")
                .defineInRange("waterLightningSlownessTicks", 60, 0, 600);
        EARTH_LIGHTNING_DAMAGE_MULT_SPEC = SERVER_BUILDER.comment("Lightning vs earth armor/shield multiplier")
                .defineInRange("earthLightningDamageMultiplier", 0.85D, 0.1D, 2.0D);
        WIND_FIRE_SPEED_MULT_SPEC = SERVER_BUILDER.comment("Fireball speed boost from wind interaction")
                .defineInRange("windFireSpeedMultiplier", 1.35D, 1.0D, 3.0D);
        WIND_FIRE_RADIUS_MULT_SPEC = SERVER_BUILDER.comment("Fireball blast radius boost from wind interaction")
                .defineInRange("windFireRadiusMultiplier", 1.35D, 1.0D, 3.0D);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.push(CATEGORY_WEAPONS);
        PAPERBOMB_BLOCK_DAMAGE_SPEC = SERVER_BUILDER.comment("Allow paper bombs to break blocks")
                .define("paperbombBlockDamage", true);
        PAPERBOMB_EXPLOSION_RADIUS_SPEC = SERVER_BUILDER.comment("Explosion radius of paper bombs")
                .defineInRange("paperbombExplosionRadius", 3.0D, 0.5D, 16.0D);
        KUNAI_BLOCK_DAMAGE_SPEC = SERVER_BUILDER.comment("Allow explosive kunai to break blocks")
                .define("kunaiBlockDamage", false);
        KUNAI_EXPLOSION_RADIUS_SPEC = SERVER_BUILDER.comment("Explosion radius of explosive kunai")
                .defineInRange("kunaiExplosionRadius", 2.0D, 0.5D, 16.0D);
        SERVER_BUILDER.pop();

        SERVER_BUILDER.pop(); // server

        CLIENT_BUILDER.push(CLIENT);
        CLIENT_BUILDER.push(CATEGORY_UI);
        CHAKRA_BAR_DESIGN_SPEC = CLIENT_BUILDER.comment("Index of the chakra/stamina HUD bar design")
                .defineInRange("chakraBarDesign", 0, 0, Math.max(0, BAR_DESIGN_COUNT - 1));
        AUTO_HIDE_HUD_SPEC = CLIENT_BUILDER.comment("Automatically fade chakra/stamina HUD when idle and full")
                .define("autoHideHud", false);
        HUD_FADE_DELAY_TICKS_SPEC = CLIENT_BUILDER.comment("Idle ticks before auto-hide HUD begins fading")
                .defineInRange("hudFadeDelayTicks", 100, 0, 2400);
        CAMERA_SHAKE_MULTIPLIER_SPEC = CLIENT_BUILDER.comment("Intensity multiplier for camera shake effects")
                .defineInRange("cameraShakeMultiplier", 1.0D, 0.0D, 3.0D);
        SHOW_BAR_TEXT_SPEC = CLIENT_BUILDER.comment("Display numeric chakra/stamina text above HUD bars")
                .define("showBarText", true);
        ENABLE_FIRST_PERSON_JUTSU_SPEC = CLIENT_BUILDER.comment("Render first-person jutsu visual effects")
                .define("enableFirstPersonJutsu", true);

        CLIENT_BUILDER.push(CATEGORY_DODGE);
        DODGE_DOUBLE_TAP_WINDOW_MS_SPEC = CLIENT_BUILDER.comment("Double-tap window in milliseconds for A/S/D dodge")
                .defineInRange("dodgeDoubleTapWindowMs", 160, 80, 300);
        DODGE_FOV_PULSE_ENABLED_SPEC = CLIENT_BUILDER.comment("Enable brief FOV pulse when dodging")
                .define("dodgeFovPulseEnabled", true);
        DODGE_FOV_PULSE_STRENGTH_SPEC = CLIENT_BUILDER.comment("FOV pulse multiplier strength on dodge")
                .defineInRange("dodgeFovPulseStrength", 0.055D, 0.0D, 0.20D);
        CLIENT_BUILDER.pop();

        CLIENT_BUILDER.pop();
        CLIENT_BUILDER.pop(); // client

        SERVER_CONFIG = SERVER_BUILDER.build();
        CLIENT_CONFIG = CLIENT_BUILDER.build();
    }

    public static int clampChakraBarDesign(int index) {
        int maxIndex = Math.max(0, BarDesigns.BarInfo.values().length - 1);
        return Math.max(0, Math.min(index, maxIndex));
    }

    public static int getChakraBarDesign() {
        return clampChakraBarDesign(chakraBarDesign);
    }

    public static void loadServerVariables() {
        startingChakra = STARTING_CHAKRA_SPEC.get().floatValue();
        startingStamina = STARTING_STAMINA_SPEC.get().floatValue();
        maxChakra = MAX_CHAKRA_SPEC.get().floatValue();
        maxStamina = MAX_STAMINA_SPEC.get().floatValue();
        chakraRegenRate = CHAKRA_REGEN_RATE_SPEC.get().floatValue();
        staminaRegenRate = STAMINA_REGEN_RATE_SPEC.get().floatValue();
        waterWalkSpeed = WATER_WALK_SPEED_SPEC.get();

        dodgeEnabled = DODGE_ENABLED_SPEC.get();
        dodgeStaminaCost = DODGE_STAMINA_COST_SPEC.get().floatValue();
        dodgeCooldownTicks = DODGE_COOLDOWN_TICKS_SPEC.get();
        dodgeIframeTicks = DODGE_IFRAME_TICKS_SPEC.get();
        dodgeHorizontalSpeed = DODGE_HORIZONTAL_SPEED_SPEC.get();
        dodgeVerticalBoost = DODGE_VERTICAL_BOOST_SPEC.get();

        ambushEnabled = AMBUSH_ENABLED_SPEC.get();
        ambushCheckIntervalTicks = AMBUSH_CHECK_INTERVAL_TICKS_SPEC.get();
        ambushPlayerCooldownTicks = AMBUSH_PLAYER_COOLDOWN_TICKS_SPEC.get();
        ambushChanceMultiplier = AMBUSH_CHANCE_MULTIPLIER_SPEC.get();

        jutsuWorldDamage = JUTSU_WORLD_DAMAGE_SPEC.get();
        amaterasuPlaceFire = AMATERASU_PLACE_FIRE_SPEC.get();
        amaterasuDurationTicks = AMATERASU_DURATION_TICKS_SPEC.get();

        kawarimiMinDistance = KAWARIMI_MIN_DISTANCE_SPEC.get();
        kawarimiMaxDistance = KAWARIMI_MAX_DISTANCE_SPEC.get();
        kawarimiMinCooldownTicks = KAWARIMI_MIN_COOLDOWN_TICKS_SPEC.get();
        kawarimiMaxCooldownTicks = KAWARIMI_MAX_COOLDOWN_TICKS_SPEC.get();
        kawarimiMinCastTicks = KAWARIMI_MIN_CAST_TICKS_SPEC.get();
        kawarimiMaxCastTicks = KAWARIMI_MAX_CAST_TICKS_SPEC.get();

        waterLightningDamageMultiplier = WATER_LIGHTNING_DAMAGE_MULT_SPEC.get().floatValue();
        waterLightningSlownessTicks = WATER_LIGHTNING_SLOWNESS_TICKS_SPEC.get();
        earthLightningDamageMultiplier = EARTH_LIGHTNING_DAMAGE_MULT_SPEC.get().floatValue();
        windFireSpeedMultiplier = WIND_FIRE_SPEED_MULT_SPEC.get().floatValue();
        windFireRadiusMultiplier = WIND_FIRE_RADIUS_MULT_SPEC.get().floatValue();

        paperbombBlockDamage = PAPERBOMB_BLOCK_DAMAGE_SPEC.get();
        paperbombExplosionRadius = PAPERBOMB_EXPLOSION_RADIUS_SPEC.get().floatValue();
        kunaiBlockDamage = KUNAI_BLOCK_DAMAGE_SPEC.get();
        kunaiExplosionRadius = KUNAI_EXPLOSION_RADIUS_SPEC.get().floatValue();
    }

    public static void loadClientVariables() {
        chakraBarDesign = clampChakraBarDesign(CHAKRA_BAR_DESIGN_SPEC.get());
        autoHideHud = AUTO_HIDE_HUD_SPEC.get();
        hudFadeDelayTicks = HUD_FADE_DELAY_TICKS_SPEC.get();
        cameraShakeMultiplier = CAMERA_SHAKE_MULTIPLIER_SPEC.get();
        showBarText = SHOW_BAR_TEXT_SPEC.get();
        enableFirstPersonJutsu = ENABLE_FIRST_PERSON_JUTSU_SPEC.get();
        dodgeDoubleTapWindowMs = DODGE_DOUBLE_TAP_WINDOW_MS_SPEC.get();
        dodgeFovPulseEnabled = DODGE_FOV_PULSE_ENABLED_SPEC.get();
        dodgeFovPulseStrength = DODGE_FOV_PULSE_STRENGTH_SPEC.get().floatValue();
    }

    public static void resetServerVariablesToDefaults() {
        startingChakra = 100.0F;
        startingStamina = 100.0F;
        maxChakra = 1000.0F;
        maxStamina = 800.0F;
        chakraRegenRate = 0.05F;
        staminaRegenRate = 0.4F;
        waterWalkSpeed = 1.0D;

        dodgeEnabled = true;
        dodgeStaminaCost = 20.0F;
        dodgeCooldownTicks = 30;
        dodgeIframeTicks = 2;
        dodgeHorizontalSpeed = 0.95D;
        dodgeVerticalBoost = 0.14D;

        ambushEnabled = true;
        ambushCheckIntervalTicks = 6000;
        ambushPlayerCooldownTicks = 36000;
        ambushChanceMultiplier = 1.0D;

        jutsuWorldDamage = true;
        amaterasuPlaceFire = true;
        amaterasuDurationTicks = 200;

        kawarimiMinDistance = 4.0D;
        kawarimiMaxDistance = 14.0D;
        kawarimiMinCooldownTicks = 60;
        kawarimiMaxCooldownTicks = 200;
        kawarimiMinCastTicks = 0;
        kawarimiMaxCastTicks = 6;

        waterLightningDamageMultiplier = 1.25F;
        waterLightningSlownessTicks = 60;
        earthLightningDamageMultiplier = 0.85F;
        windFireSpeedMultiplier = 1.35F;
        windFireRadiusMultiplier = 1.35F;

        paperbombBlockDamage = true;
        paperbombExplosionRadius = 3.0F;
        kunaiBlockDamage = false;
        kunaiExplosionRadius = 2.0F;
    }

    public static void loadVariables() {
        if (SERVER_CONFIG.isLoaded()) {
            loadServerVariables();
        }
        if (CLIENT_CONFIG.isLoaded()) {
            loadClientVariables();
        }
    }

    public static void onLoad(ModConfigEvent.Loading configEvent) {
        if (configEvent == null) {
            return;
        }
        if (configEvent.getConfig().getSpec() == SERVER_CONFIG) {
            loadServerVariables();
        } else if (configEvent.getConfig().getSpec() == CLIENT_CONFIG) {
            loadClientVariables();
        }
    }

    public static void onReload(ModConfigEvent.Reloading configEvent) {
        if (configEvent == null) {
            return;
        }
        if (configEvent.getConfig().getSpec() == SERVER_CONFIG) {
            loadServerVariables();
        } else if (configEvent.getConfig().getSpec() == CLIENT_CONFIG) {
            loadClientVariables();
        }
    }

    public static void onUnload(ModConfigEvent.Unloading configEvent) {
        if (configEvent != null && configEvent.getConfig().getSpec() == SERVER_CONFIG) {
            resetServerVariablesToDefaults();
        }
    }
}
