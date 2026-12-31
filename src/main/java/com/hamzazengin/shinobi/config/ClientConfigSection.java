package com.hamzazengin.shinobi.config;

import com.hamzazengin.shinobi.client.gui.BarDesigns;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Defines and caches the {@code client.ui} configuration section.
 */
final class ClientConfigSection {

    private static final int BAR_DESIGN_COUNT = BarDesigns.BarInfo.values().length;

    final ModConfigSpec.IntValue chakraBarDesign;
    final ModConfigSpec.BooleanValue autoHideHud;
    final ModConfigSpec.IntValue hudFadeDelayTicks;
    final ModConfigSpec.DoubleValue cameraShakeMultiplier;
    final ModConfigSpec.BooleanValue showBarText;
    final ModConfigSpec.BooleanValue enableFirstPersonJutsu;
    final ModConfigSpec.IntValue dodgeDoubleTapWindowMs;
    final ModConfigSpec.BooleanValue dodgeFovPulseEnabled;
    final ModConfigSpec.DoubleValue dodgeFovPulseStrength;
    final ModConfigSpec.BooleanValue showTargetInfoHud;
    final ModConfigSpec.BooleanValue hideTargetHudIfExternal;
    final ModConfigSpec.DoubleValue targetInfoMaxDistance;
    final ModConfigSpec.BooleanValue mobHealthHudEnabled;
    final ModConfigSpec.EnumValue<ShinobiConfig.MobHudPosition> mobHealthHudPosition;
    final ModConfigSpec.BooleanValue movementStatusIconsEnabled;
    final ModConfigSpec.BooleanValue showElementalComboHud;
    final ModConfigSpec.BooleanValue showVillageEntryBanner;
    final ModConfigSpec.BooleanValue enableHandSealRhythm;
    final ModConfigSpec.EnumValue<ShinobiConfig.MessageVerbosity> messageVerbosity;

    ClientConfigSection(ModConfigSpec.Builder builder) {
        builder.push(ShinobiConfig.CATEGORY_UI);
        chakraBarDesign = builder.comment("Index of the chakra/stamina HUD bar design")
                .defineInRange("chakraBarDesign", 0, 0, Math.max(0, BAR_DESIGN_COUNT - 1));
        autoHideHud = builder.comment("Automatically fade chakra/stamina HUD when idle and full")
                .define("autoHideHud", false);
        hudFadeDelayTicks = builder.comment("Idle ticks before auto-hide HUD begins fading")
                .defineInRange("hudFadeDelayTicks", 100, 0, 2400);
        cameraShakeMultiplier = builder.comment("Intensity multiplier for camera shake effects")
                .defineInRange("cameraShakeMultiplier", 1.0D, 0.0D, 3.0D);
        showBarText = builder.comment("Display numeric chakra/stamina text above HUD bars")
                .define("showBarText", true);
        enableFirstPersonJutsu = builder.comment("Render first-person jutsu visual effects")
                .define("enableFirstPersonJutsu", true);

        builder.push(ShinobiConfig.CATEGORY_DODGE);
        dodgeDoubleTapWindowMs = builder.comment("Double-tap window in milliseconds for A/S/D dodge")
                .defineInRange("dodgeDoubleTapWindowMs", 160, 80, 300);
        dodgeFovPulseEnabled = builder.comment("Enable brief FOV pulse when dodging")
                .define("dodgeFovPulseEnabled", true);
        dodgeFovPulseStrength = builder.comment("FOV pulse multiplier strength on dodge")
                .defineInRange("dodgeFovPulseStrength", 0.055D, 0.0D, 0.20D);
        builder.pop();

        showTargetInfoHud = builder.comment("Legacy alias for mobHealthHudEnabled: show compact target health HUD")
                .define("showTargetInfoHud", true);
        hideTargetHudIfExternal = builder.comment("Hide Shinobi target info HUD automatically when Jade or WTHIT is loaded")
                .define("hideTargetHudIfExternalLoaded", true);
        targetInfoMaxDistance = builder.comment("Maximum distance in blocks for the target health HUD raycast")
                .defineInRange("targetInfoMaxDistance", 16.0D, 4.0D, 32.0D);
        mobHealthHudEnabled = builder.comment("Enable the compact Mob Health HUD (disable when using Jade/WTHIT)")
                .translation("shinobi.configuration.mobHealthHudEnabled")
                .define("mobHealthHudEnabled", true);
        mobHealthHudPosition = builder.comment("Screen position for the compact Mob Health HUD (TOP_LEFT or TOP_CENTER)")
                .translation("shinobi.configuration.mobHealthHudPosition")
                .defineEnum("mobHealthHudPosition", ShinobiConfig.MobHudPosition.TOP_LEFT);
        movementStatusIconsEnabled = builder.comment("Show mini Wall Walk and Water Walk status icons next to the Stamina bar when active")
                .translation("shinobi.configuration.movementStatusIconsEnabled")
                .define("movementStatusIconsEnabled", true);
        showElementalComboHud = builder.comment("Show compact top-center notification when an elemental jutsu combo triggers")
                .translation("shinobi.configuration.showElementalComboHud")
                .define("showElementalComboHud", true);
        showVillageEntryBanner = builder.comment("Show minimalist top-center banner when entering one of the five Great Shinobi Villages")
                .translation("shinobi.configuration.showVillageEntryBanner")
                .define("showVillageEntryBanner", true);
        enableHandSealRhythm = builder.comment("Show responsive first-person chakra pulse synchronized with hand-seal rhythm")
                .translation("shinobi.configuration.enableHandSealRhythm")
                .define("enableHandSealRhythm", true);
        messageVerbosity = builder.comment("Client notification verbosity: NORMAL (critical chat + throttled HUD alerts) or MINIMAL (critical only)")
                .translation("shinobi.configuration.messageVerbosity")
                .defineEnum("messageVerbosity", ShinobiConfig.MessageVerbosity.NORMAL);
        builder.pop();
    }

    void loadIntoCache() {
        ShinobiConfig.chakraBarDesign = ShinobiConfig.clampChakraBarDesign(chakraBarDesign.get());
        ShinobiConfig.autoHideHud = autoHideHud.get();
        ShinobiConfig.hudFadeDelayTicks = hudFadeDelayTicks.get();
        ShinobiConfig.cameraShakeMultiplier = cameraShakeMultiplier.get();
        ShinobiConfig.showBarText = showBarText.get();
        ShinobiConfig.enableFirstPersonJutsu = enableFirstPersonJutsu.get();
        ShinobiConfig.dodgeDoubleTapWindowMs = dodgeDoubleTapWindowMs.get();
        ShinobiConfig.dodgeFovPulseEnabled = dodgeFovPulseEnabled.get();
        ShinobiConfig.dodgeFovPulseStrength = dodgeFovPulseStrength.get().floatValue();
        ShinobiConfig.showTargetInfoHud = showTargetInfoHud.get();
        ShinobiConfig.hideTargetHudIfExternalLoaded = hideTargetHudIfExternal.get();
        ShinobiConfig.targetInfoMaxDistance = targetInfoMaxDistance.get();
        ShinobiConfig.mobHealthHudEnabled = mobHealthHudEnabled.get();
        ShinobiConfig.mobHealthHudPosition = mobHealthHudPosition.get();
        ShinobiConfig.movementStatusIconsEnabled = movementStatusIconsEnabled.get();
        ShinobiConfig.showElementalComboHud = showElementalComboHud.get();
        ShinobiConfig.showVillageEntryBanner = showVillageEntryBanner.get();
        ShinobiConfig.enableHandSealRhythm = enableHandSealRhythm.get();
        ShinobiConfig.messageVerbosity = messageVerbosity.get();
    }
}
