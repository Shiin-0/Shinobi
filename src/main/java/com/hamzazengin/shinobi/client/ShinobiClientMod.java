package com.hamzazengin.shinobi.client;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.events.CameraShakeManager;
import com.hamzazengin.shinobi.client.gui.ChakraAndStaminaGUI;
import com.hamzazengin.shinobi.client.gui.FlashOverlayManager;
import com.hamzazengin.shinobi.client.gui.JutsuWheelOverlay;
import com.hamzazengin.shinobi.client.gui.ShinobiInGameGUI;
import com.hamzazengin.shinobi.client.gui.ShinobiTargetHudOverlay;
import com.hamzazengin.shinobi.client.gui.ShinobiWarningHud;
import com.hamzazengin.shinobi.client.keybinds.ShinobiKeyHandler;
import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dedicated client entrypoint for Shinobi.
 * Keeps client-only HUD and lifecycle listeners isolated from dedicated server classloading.
 */
@Mod(value = ShinobiMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class ShinobiClientMod {

    public static final ShinobiInGameGUI IN_GAME_GUI = new ShinobiInGameGUI();
    public static final Identifier FLASH_OVERLAY_LAYER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "flash_overlay");

    public ShinobiClientMod(IEventBus modEventBus, ModContainer container) {
        NeoForge.EVENT_BUS.register(IN_GAME_GUI);
        modEventBus.addListener(ShinobiClientMod::registerGuiLayers);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(FLASH_OVERLAY_LAYER_ID, (guiGraphics, deltaTracker) -> FlashOverlayManager.render(guiGraphics));
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CameraShakeManager.reset();
        com.hamzazengin.shinobi.client.events.HandSealRhythmManager.clear();
        FlashOverlayManager.clear();
        ShinobiWarningHud.clear();
        com.hamzazengin.shinobi.network.NotificationThrottle.clearAll();
        com.hamzazengin.shinobi.client.gui.ElementalComboHud.clear();
        com.hamzazengin.shinobi.client.gui.VillageEntryBannerHud.clear();
        com.hamzazengin.shinobi.client.ClientVillageReputationState.clear();
        ShinobiTargetHudOverlay.clear();
        JutsuWheelOverlay.close();
        ShinobiKeyHandler.resetState();
        ClientSquadState.clear();
        IN_GAME_GUI.resetHud();
        com.hamzazengin.shinobi.config.ShinobiConfig.resetServerVariablesToDefaults();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllClientState();
    }

    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        CameraShakeManager.reset();
        com.hamzazengin.shinobi.client.events.HandSealRhythmManager.clear();
        FlashOverlayManager.clear();
        ShinobiWarningHud.clear();
        com.hamzazengin.shinobi.client.gui.ElementalComboHud.clear();
        com.hamzazengin.shinobi.client.gui.VillageEntryBannerHud.clear();
        ShinobiTargetHudOverlay.clear();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllClientState();
    }
}
