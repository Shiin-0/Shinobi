package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Lightweight S2C payload notifying the triggering player's {@code ElementalComboHud}
 * about an elemental synergy combo and whether anti-farm protected XP/mastery was awarded.
 */
public record ClientElementalComboPacket(
        String comboTypeId,
        boolean bonusXpAwarded,
        int masteryGain
) implements CustomPacketPayload {

    public static final int MAX_ID_LENGTH = 64;
    public static final int MAX_MASTERY_GAIN = 100;

    public static final CustomPacketPayload.Type<ClientElementalComboPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_elemental_combo"));

    public static final StreamCodec<FriendlyByteBuf, ClientElementalComboPacket> STREAM_CODEC =
            StreamCodec.of(ClientElementalComboPacket::encode, ClientElementalComboPacket::decode);

    public ClientElementalComboPacket {
        comboTypeId = comboTypeId != null ? comboTypeId : "";
        if (comboTypeId.length() > MAX_ID_LENGTH) {
            comboTypeId = comboTypeId.substring(0, MAX_ID_LENGTH);
        }
        masteryGain = Math.max(0, Math.min(MAX_MASTERY_GAIN, masteryGain));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(FriendlyByteBuf buf, ClientElementalComboPacket pkt) {
        buf.writeUtf(pkt.comboTypeId, MAX_ID_LENGTH);
        buf.writeBoolean(pkt.bonusXpAwarded);
        buf.writeVarInt(pkt.masteryGain);
    }

    public static ClientElementalComboPacket decode(FriendlyByteBuf buf) {
        String id = buf.readUtf(MAX_ID_LENGTH);
        boolean awarded = buf.readBoolean();
        int mastery = Math.max(0, Math.min(MAX_MASTERY_GAIN, buf.readVarInt()));
        return new ClientElementalComboPacket(id, awarded, mastery);
    }
}
