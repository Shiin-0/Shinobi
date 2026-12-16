package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionDefinition.RewardItem;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Synchronizes DataPack-loaded {@link MissionDefinition} entries from server to client on login and /reload.
 */
public record ClientMissionsSyncPacket(List<MissionDefinition> missions) implements CustomPacketPayload {

    private static final int MAX_MISSIONS = 256;
    private static final int MAX_REWARD_ITEMS = 32;
    private static final int MAX_ID_LENGTH = 64;
    private static final int MAX_RANK_LABEL_LENGTH = 32;
    private static final int MAX_TARGET_COUNT = 1_000_000;
    private static final int MAX_REWARD_XP = 1_000_000;
    private static final int MAX_ITEM_COUNT = 6400;

    public static final CustomPacketPayload.Type<ClientMissionsSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_missions_sync"));

    public static final StreamCodec<FriendlyByteBuf, ClientMissionsSyncPacket> STREAM_CODEC =
            StreamCodec.ofMember(ClientMissionsSyncPacket::encode, ClientMissionsSyncPacket::decode);

    public ClientMissionsSyncPacket {
        missions = missions == null ? List.of() : List.copyOf(missions);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ClientMissionsSyncPacket msg, FriendlyByteBuf buf) {
        int missionCount = Math.min(msg.missions.size(), MAX_MISSIONS);
        buf.writeVarInt(missionCount);
        for (int i = 0; i < missionCount; i++) {
            MissionDefinition m = msg.missions.get(i);
            String id = m.id().length() > MAX_ID_LENGTH ? m.id().substring(0, MAX_ID_LENGTH) : m.id();
            String rankLabel = m.rankLabel().length() > MAX_RANK_LABEL_LENGTH
                    ? m.rankLabel().substring(0, MAX_RANK_LABEL_LENGTH) : m.rankLabel();
            buf.writeUtf(id, MAX_ID_LENGTH);
            buf.writeUtf(rankLabel, MAX_RANK_LABEL_LENGTH);
            buf.writeEnum(m.requiredRank());
            buf.writeEnum(m.targetType());
            buf.writeVarInt(Math.max(1, Math.min(m.targetCount(), MAX_TARGET_COUNT)));
            buf.writeVarInt(Math.max(0, Math.min(m.rewardXp(), MAX_REWARD_XP)));
            List<RewardItem> items = m.rewardItems();
            int itemCount = Math.min(items.size(), MAX_REWARD_ITEMS);
            buf.writeVarInt(itemCount);
            for (int j = 0; j < itemCount; j++) {
                RewardItem reward = items.get(j);
                buf.writeIdentifier(reward.itemId());
                buf.writeVarInt(Math.max(1, Math.min(reward.count(), MAX_ITEM_COUNT)));
            }
        }
    }

    public static ClientMissionsSyncPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_MISSIONS) {
            throw new DecoderException("Invalid mission count: " + count);
        }
        List<MissionDefinition> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf(MAX_ID_LENGTH);
            String rankLabel = buf.readUtf(MAX_RANK_LABEL_LENGTH);
            NinjaRank requiredRank = buf.readEnum(NinjaRank.class);
            NinjaMission.TargetType targetType = buf.readEnum(NinjaMission.TargetType.class);
            int targetCount = buf.readVarInt();
            if (targetCount < 1 || targetCount > MAX_TARGET_COUNT) {
                throw new DecoderException("Invalid mission targetCount: " + targetCount);
            }
            int rewardXp = buf.readVarInt();
            if (rewardXp < 0 || rewardXp > MAX_REWARD_XP) {
                throw new DecoderException("Invalid mission rewardXp: " + rewardXp);
            }
            int itemCount = buf.readVarInt();
            if (itemCount < 0 || itemCount > MAX_REWARD_ITEMS) {
                throw new DecoderException("Invalid mission reward item count: " + itemCount);
            }
            List<RewardItem> rewards = new ArrayList<>(itemCount);
            for (int j = 0; j < itemCount; j++) {
                Identifier itemId = buf.readIdentifier();
                int stackCount = buf.readVarInt();
                if (stackCount < 1 || stackCount > MAX_ITEM_COUNT) {
                    throw new DecoderException("Invalid reward item stack count: " + stackCount);
                }
                rewards.add(new RewardItem(itemId, stackCount));
            }
            list.add(new MissionDefinition(id, rankLabel, requiredRank, targetType, targetCount, rewardXp, rewards));
        }
        return new ClientMissionsSyncPacket(list);
    }
}
