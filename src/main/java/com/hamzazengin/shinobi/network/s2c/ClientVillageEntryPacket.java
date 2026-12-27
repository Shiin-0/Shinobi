package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Self-only S2C payload triggering the minimalist {@code VillageEntryBannerHud}
 * when the player enters one of the five Great Shinobi Villages.
 */
public record ClientVillageEntryPacket(
        String villageId,
        int score
) implements CustomPacketPayload {

    public static final int MAX_ID_LENGTH = 32;

    public static final CustomPacketPayload.Type<ClientVillageEntryPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_village_entry"));

    public static final StreamCodec<FriendlyByteBuf, ClientVillageEntryPacket> STREAM_CODEC =
            StreamCodec.of(ClientVillageEntryPacket::encode, ClientVillageEntryPacket::decode);

    public ClientVillageEntryPacket {
        villageId = villageId != null ? villageId : "";
        if (villageId.length() > MAX_ID_LENGTH) {
            villageId = villageId.substring(0, MAX_ID_LENGTH);
        }
        score = VillageReputationTier.clampScore(score);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(FriendlyByteBuf buf, ClientVillageEntryPacket pkt) {
        buf.writeUtf(pkt.villageId, MAX_ID_LENGTH);
        buf.writeVarInt(pkt.score);
    }

    public static ClientVillageEntryPacket decode(FriendlyByteBuf buf) {
        String villageId = buf.readUtf(MAX_ID_LENGTH);
        int score = VillageReputationTier.clampScore(buf.readVarInt());
        return new ClientVillageEntryPacket(villageId, score);
    }
}
