package com.hamzazengin.shinobi.client.gui;

import net.minecraft.client.Minecraft;

/**
 * Client-only bridge for opening screens from common block/item interaction hooks
 * without referencing client classes during dedicated-server class loading.
 */
public final class ClientScreenBridge {

    private ClientScreenBridge() {
    }

    public static void openMissionsScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(new NinjaMenuScreen(3));
        }
    }

    public static void openOrUpdateSenseiScreen(com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || packet == null) {
            return;
        }
        if (mc.gui.screen() instanceof SenseiScreen existing && existing.getSenseiEntityId() == packet.senseiEntityId()) {
            existing.applyUpdate(packet);
        } else {
            mc.gui.setScreen(new SenseiScreen(packet));
        }
    }
}
