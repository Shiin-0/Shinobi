package com.hamzazengin.shinobi.client;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.events.CameraShakeManager;
import com.hamzazengin.shinobi.client.gui.ChakraAndStaminaGUI;
import com.hamzazengin.shinobi.client.gui.FlashOverlayManager;
import com.hamzazengin.shinobi.client.gui.JutsuWheelOverlay;
import com.hamzazengin.shinobi.client.gui.NarutoInGameGUI;
import com.hamzazengin.shinobi.client.keybinds.NarutoKeyHandler;
import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dedicated client entrypoint for Shinobi.
 * Keeps client-only HUD and lifecycle listeners isolated from dedicated server classloading.
 */
@Mod(value = ShinobiMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class ShinobiClientMod {

    public static final NarutoInGameGUI IN_GAME_GUI = new NarutoInGameGUI();

    public ShinobiClientMod(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.register(IN_GAME_GUI);
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CameraShakeManager.reset();
        FlashOverlayManager.clear();
        JutsuWheelOverlay.close();
        NarutoKeyHandler.resetState();
        ClientSquadState.clear();
        IN_GAME_GUI.resetHud();
    }

    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        CameraShakeManager.reset();
        FlashOverlayManager.clear();
    }
}
