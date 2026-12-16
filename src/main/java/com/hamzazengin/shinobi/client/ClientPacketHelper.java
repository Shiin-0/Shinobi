package com.hamzazengin.shinobi.client;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import javax.annotation.Nullable;

/**
 * Client-only packet dispatch helper so common networking code never references
 * {@link ClientPacketDistributor} on dedicated servers.
 */
public final class ClientPacketHelper {

    private ClientPacketHelper() {
    }

    public static void sendToServer(@Nullable CustomPacketPayload payload) {
        if (payload != null) {
            ClientPacketDistributor.sendToServer(payload);
        }
    }
}
