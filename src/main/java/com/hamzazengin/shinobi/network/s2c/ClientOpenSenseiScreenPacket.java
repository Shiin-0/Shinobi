package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.village.SenseiTradeOffer;
import com.hamzazengin.shinobi.village.SenseiTrainingHelper;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Self-only S2C payload opening or live-refreshing the dark minimalist {@code SenseiScreen}.
 */
public record ClientOpenSenseiScreenPacket(
        int senseiEntityId,
        String villageId,
        int reputationScore,
        int sessionsUsedToday,
        int maxSessionsPerDay,
        long ticksUntilDailyReset,
        List<SenseiTradeOffer> offers,
        String feedbackKey,
        boolean feedbackError
) implements CustomPacketPayload {

    public static final int MAX_OFFERS = 16;
    public static final int MAX_KEY_LENGTH = 96;

    public static final CustomPacketPayload.Type<ClientOpenSenseiScreenPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_open_sensei_screen"));

    public static final StreamCodec<FriendlyByteBuf, ClientOpenSenseiScreenPacket> STREAM_CODEC =
            StreamCodec.of(ClientOpenSenseiScreenPacket::encode, ClientOpenSenseiScreenPacket::decode);

    public ClientOpenSenseiScreenPacket {
        villageId = villageId != null ? villageId : "konoha";
        if (villageId.length() > 32) {
            villageId = villageId.substring(0, 32);
        }
        reputationScore = VillageReputationTier.clampScore(reputationScore);
        maxSessionsPerDay = Math.max(1, Math.min(16, maxSessionsPerDay));
        sessionsUsedToday = Math.max(0, Math.min(maxSessionsPerDay, sessionsUsedToday));
        ticksUntilDailyReset = Math.max(0L, Math.min(SenseiTrainingHelper.DAY_LENGTH_TICKS, ticksUntilDailyReset));
        if (offers == null) {
            offers = List.of();
        } else if (offers.size() > MAX_OFFERS) {
            offers = List.copyOf(offers.subList(0, MAX_OFFERS));
        } else {
            offers = List.copyOf(offers);
        }
        feedbackKey = feedbackKey != null ? feedbackKey : "";
        if (feedbackKey.length() > MAX_KEY_LENGTH) {
            feedbackKey = feedbackKey.substring(0, MAX_KEY_LENGTH);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(FriendlyByteBuf buf, ClientOpenSenseiScreenPacket pkt) {
        buf.writeVarInt(pkt.senseiEntityId);
        buf.writeUtf(pkt.villageId, 32);
        buf.writeVarInt(pkt.reputationScore);
        buf.writeVarInt(pkt.sessionsUsedToday);
        buf.writeVarInt(pkt.maxSessionsPerDay);
        buf.writeVarLong(pkt.ticksUntilDailyReset);
        int count = Math.min(MAX_OFFERS, pkt.offers.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            pkt.offers.get(i).encode(buf);
        }
        buf.writeUtf(pkt.feedbackKey, MAX_KEY_LENGTH);
        buf.writeBoolean(pkt.feedbackError);
    }

    public static ClientOpenSenseiScreenPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String villageId = buf.readUtf(32);
        int rep = VillageReputationTier.clampScore(buf.readVarInt());
        int used = buf.readVarInt();
        int max = buf.readVarInt();
        long resetTicks = buf.readVarLong();
        int count = Math.max(0, Math.min(MAX_OFFERS, buf.readVarInt()));
        List<SenseiTradeOffer> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(SenseiTradeOffer.decode(buf));
        }
        String feedback = buf.readUtf(MAX_KEY_LENGTH);
        boolean isError = buf.readBoolean();
        return new ClientOpenSenseiScreenPacket(entityId, villageId, rep, used, max, resetTicks, list, feedback, isError);
    }
}
