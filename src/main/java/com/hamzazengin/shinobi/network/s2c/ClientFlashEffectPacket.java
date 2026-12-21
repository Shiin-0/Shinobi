package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * S2C packet triggering the client-side white flashbang screen overlay.
 */
public record ClientFlashEffectPacket(float intensity, int durationTicks) implements CustomPacketPayload {

    public static final int MAX_DURATION_TICKS = 40;

    public static final CustomPacketPayload.Type<ClientFlashEffectPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_flash_effect"));

    public static final StreamCodec<ByteBuf, ClientFlashEffectPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            ClientFlashEffectPacket::intensity,
            ByteBufCodecs.VAR_INT,
            ClientFlashEffectPacket::durationTicks,
            ClientFlashEffectPacket::new
    );

    public ClientFlashEffectPacket {
        if (!Float.isFinite(intensity)) {
            intensity = 0.0F;
        }
        intensity = Math.max(0.0F, Math.min(1.0F, intensity));
        durationTicks = Math.max(0, Math.min(MAX_DURATION_TICKS, durationTicks));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
