package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Arrays;

/**
 * Self-only S2C payload synchronizing a player's five village reputation scores
 * and optional delta metadata from the most recent mutation.
 */
public record ClientVillageReputationSyncPacket(
        int[] scores,
        String lastChangedVillageId,
        int lastDelta
) implements CustomPacketPayload {

    public static final int MAX_ID_LENGTH = 32;

    public static final CustomPacketPayload.Type<ClientVillageReputationSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_village_reputation_sync"));

    public static final StreamCodec<FriendlyByteBuf, ClientVillageReputationSyncPacket> STREAM_CODEC =
            StreamCodec.of(ClientVillageReputationSyncPacket::encode, ClientVillageReputationSyncPacket::decode);

    public ClientVillageReputationSyncPacket {
        int[] normalized = new int[ShinobiVillage.COUNT];
        if (scores != null) {
            for (int i = 0; i < ShinobiVillage.COUNT && i < scores.length; i++) {
                normalized[i] = VillageReputationTier.clampScore(scores[i]);
            }
        }
        scores = normalized;
        lastChangedVillageId = lastChangedVillageId != null ? lastChangedVillageId : "";
        if (lastChangedVillageId.length() > MAX_ID_LENGTH) {
            lastChangedVillageId = lastChangedVillageId.substring(0, MAX_ID_LENGTH);
        }
        lastDelta = Math.max(-1100, Math.min(1100, lastDelta));
    }

    public int[] copyScores() {
        return Arrays.copyOf(this.scores, this.scores.length);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(FriendlyByteBuf buf, ClientVillageReputationSyncPacket pkt) {
        for (int i = 0; i < ShinobiVillage.COUNT; i++) {
            buf.writeVarInt(pkt.scores[i]);
        }
        buf.writeUtf(pkt.lastChangedVillageId, MAX_ID_LENGTH);
        buf.writeVarInt(pkt.lastDelta);
    }

    public static ClientVillageReputationSyncPacket decode(FriendlyByteBuf buf) {
        int[] scores = new int[ShinobiVillage.COUNT];
        for (int i = 0; i < ShinobiVillage.COUNT; i++) {
            scores[i] = VillageReputationTier.clampScore(buf.readVarInt());
        }
        String villageId = buf.readUtf(MAX_ID_LENGTH);
        int delta = buf.readVarInt();
        return new ClientVillageReputationSyncPacket(scores, villageId, delta);
    }
}
