package com.hamzazengin.shinobi.config;

import com.hamzazengin.shinobi.client.gui.BarDesigns;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common NeoForge {@link ModConfigSpec} configuration and cached runtime values
 * for chakra/stamina limits, jutsu balance, weapons, and HUD presentation.
 * {@link #SERVER_CONFIG} is registered as {@link net.neoforged.fml.config.ModConfig.Type#SYNCED}
 * so dedicated servers automatically synchronize gameplay/physics values to connected clients
 * on login and config reload, and reset them on disconnect.
 *
 * <p>Spec definitions and cache sync are modularized into package-private section classes
 * ({@link ServerPlayerConfigSection}, {@link ServerCombatWorldConfigSection},
 * {@link ServerSocialConfigSection}, and {@link ClientConfigSection}) while preserving all
 * public static fields, TOML paths, keys, and defaults.</p>
 */
public class ShinobiConfig {

    public static final String SERVER = "server";
    public static final String CLIENT = "client";
    public static final String CATEGORY_PLAYER = "player";
    public static final String CATEGORY_ENERGY_BARS = "energy_bars";
    public static final String CATEGORY_JUTSU = "jutsu";
    public static final String CATEGORY_WEAPONS = "weapons";
    public static final String CATEGORY_UI = "ui";
    public static final String CATEGORY_DODGE = "dodge";
    public static final String CATEGORY_DOUBLE_JUMP = "double_jump";
    public static final String CATEGORY_AMBUSH = "ambush";
    public static final String CATEGORY_AI = "ai";
    public static final String CATEGORY_CLONES = "clones";
    public static final String CATEGORY_SQUAD = "squad";
    public static final String CATEGORY_DUEL = "duel";

    public enum MobHudPosition {
        TOP_LEFT,
        TOP_CENTER
    }

    public enum MessageVerbosity {
        NORMAL,
        MINIMAL
    }

    private static final ModConfigSpec.Builder SERVER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    private static final ServerPlayerConfigSection SERVER_PLAYER_SECTION;
    private static final ServerCombatWorldConfigSection SERVER_COMBAT_WORLD_SECTION;
    private static final ServerSocialConfigSection SERVER_SOCIAL_SECTION;
    private static final ClientConfigSection CLIENT_SECTION;

    public static final ModConfigSpec SERVER_CONFIG;
    public static final ModConfigSpec CLIENT_CONFIG;

    // --- Cached Runtime Variables ---
    public static float startingChakra = 100.0F;
    public static float startingStamina = 100.0F;
    public static float maxChakra = 1000.0F;
    public static float maxStamina = 800.0F;
    public static float chakraRegenRate = 0.05F;
    public static float staminaRegenRate = 0.4F;
    public static float chakraRegenMultiplier = 1.0F;
    public static float staminaRegenMultiplier = 1.0F;
    public static double waterWalkSpeed = 1.0D;

    public static boolean dodgeEnabled = true;
    public static float dodgeStaminaCost = 20.0F;
    public static int dodgeCooldownTicks = 30;
    public static int dodgeIframeTicks = 2;
    public static double dodgeHorizontalSpeed = 0.95D;
    public static double dodgeVerticalBoost = 0.14D;

    public static boolean doubleJumpEnabled = true;
    public static float doubleJumpStaminaCost = 16.0F;

    public static boolean ambushEnabled = true;
    public static int ambushCheckIntervalTicks = 6000;
    public static int ambushPlayerCooldownTicks = 36000;
    public static double ambushChanceMultiplier = 1.0D;

    public static boolean aiLeadAimEnabled = true;
    public static float aiLeadFactorBasicMob = 0.35F;
    public static float aiLeadFactorClone = 0.45F;
    public static float aiLeadFactorEliteBoss = 0.65F;
    public static boolean aiWindupStrafeEnabled = true;
    public static float aiWindupStrafeSpeed = 0.45F;
    public static boolean aiAllyLineOfFireCheck = true;
    public static double aiAllyLineOfFireRange = 3.5D;

    public static int maxActiveClonesPerPlayer = 8;
    public static int maxGlobalActiveClones = 64;
    public static double cloneFormationRadius = 2.8D;
    public static double cloneHoldMaxDistance = 8.0D;
    public static double clonePatrolMinRadius = 5.0D;
    public static double clonePatrolMaxRadius = 12.0D;
    public static boolean cloneSyncComboEnabled = true;
    public static double cloneSyncComboRadius = 12.0D;
    public static int cloneSyncComboMaxClones = 2;
    public static float cloneSyncComboDamageMultiplier = 0.50F;
    public static int cloneSyncComboCooldownTicks = 40;

    public static boolean jutsuWorldDamage = true;
    public static float jutsuDamageMultiplier = 1.0F;
    public static boolean amaterasuPlaceFire = true;
    public static boolean chibakuBreakBlocks = false;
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

    public static int squadMaxSize = 4;
    public static int squadInviteTimeoutSeconds = 60;
    public static boolean squadDefaultFriendlyFire = false;
    public static double squadMissionShareRange = 64.0D;

    public static int duelCountdownSeconds = 5;
    public static int duelMaxDurationSeconds = 180;
    public static double duelArenaRadius = 32.0D;
    public static int duelOutOfBoundsGraceSeconds = 5;

    public static boolean showTargetInfoHud = true;
    public static boolean hideTargetHudIfExternalLoaded = true;
    public static double targetInfoMaxDistance = 16.0D;
    public static boolean mobHealthHudEnabled = true;
    public static MobHudPosition mobHealthHudPosition = MobHudPosition.TOP_LEFT;
    public static boolean movementStatusIconsEnabled = true;
    public static boolean showElementalComboHud = true;
    public static boolean showVillageEntryBanner = true;
    public static boolean enableHandSealRhythm = true;
    public static volatile MessageVerbosity messageVerbosity = MessageVerbosity.NORMAL;

    static {
        SERVER_BUILDER.push(SERVER);
        SERVER_PLAYER_SECTION = new ServerPlayerConfigSection(SERVER_BUILDER);
        SERVER_COMBAT_WORLD_SECTION = new ServerCombatWorldConfigSection(SERVER_BUILDER);
        SERVER_SOCIAL_SECTION = new ServerSocialConfigSection(SERVER_BUILDER);
        SERVER_BUILDER.pop(); // server

        CLIENT_BUILDER.push(CLIENT);
        CLIENT_SECTION = new ClientConfigSection(CLIENT_BUILDER);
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
        SERVER_PLAYER_SECTION.loadIntoCache();
        SERVER_COMBAT_WORLD_SECTION.loadIntoCache();
        SERVER_SOCIAL_SECTION.loadIntoCache();
    }

    public static void loadClientVariables() {
        CLIENT_SECTION.loadIntoCache();
    }

    public static void resetServerVariablesToDefaults() {
        ServerPlayerConfigSection.resetDefaults();
        ServerCombatWorldConfigSection.resetDefaults();
        ServerSocialConfigSection.resetDefaults();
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
        var config = configEvent.getConfig();
        if (config.getSpec() == SERVER_CONFIG
                && config.getType() == net.neoforged.fml.config.ModConfig.Type.SYNCED) {
            loadServerVariables();
        } else if (config.getSpec() == CLIENT_CONFIG
                && config.getType() == net.neoforged.fml.config.ModConfig.Type.CLIENT) {
            loadClientVariables();
        }
    }

    public static void onReload(ModConfigEvent.Reloading configEvent) {
        if (configEvent == null) {
            return;
        }
        var config = configEvent.getConfig();
        if (config.getSpec() == SERVER_CONFIG
                && config.getType() == net.neoforged.fml.config.ModConfig.Type.SYNCED) {
            loadServerVariables();
        } else if (config.getSpec() == CLIENT_CONFIG
                && config.getType() == net.neoforged.fml.config.ModConfig.Type.CLIENT) {
            loadClientVariables();
        }
    }

    public static void onUnload(ModConfigEvent.Unloading configEvent) {
        if (configEvent != null
                && configEvent.getConfig().getSpec() == SERVER_CONFIG
                && configEvent.getConfig().getType() == net.neoforged.fml.config.ModConfig.Type.SYNCED) {
            resetServerVariablesToDefaults();
        }
    }
}
