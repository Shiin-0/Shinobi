package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadMemberView;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Synchronizes the local player's squad state to the client.
 */
public record ClientSquadSyncPacket(
        boolean inSquad,
        @Nullable UUID squadId,
        String squadName,
        @Nullable UUID leaderId,
        boolean friendlyFire,
        String sharedMissionId,
        List<SquadMemberView> members
) implements CustomPacketPayload {

    private static final int MAX_MEMBERS = 16;
    private static final int MAX_NAME_LEN = 32;
    private static final int MAX_MISSION_ID_LEN = 64;

    public static final CustomPacketPayload.Type<ClientSquadSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_squad_sync"));

    public static final StreamCodec<FriendlyByteBuf, ClientSquadSyncPacket> STREAM_CODEC =
            StreamCodec.ofMember(ClientSquadSyncPacket::encode, ClientSquadSyncPacket::decode);

    public ClientSquadSyncPacket {
        squadName = squadName == null ? "" : Squad.sanitizeName(squadName);
        sharedMissionId = sharedMissionId == null ? "" : sharedMissionId;
        members = members == null ? List.of() : List.copyOf(members);
    }

    public static ClientSquadSyncPacket empty() {
        return new ClientSquadSyncPacket(false, null, "", null, false, "", List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ClientSquadSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inSquad);
        if (!msg.inSquad) {
            return;
        }
        buf.writeUUID(msg.squadId != null ? msg.squadId : new UUID(0L, 0L));
        buf.writeUtf(msg.squadName.length() > MAX_NAME_LEN ? msg.squadName.substring(0, MAX_NAME_LEN) : msg.squadName, MAX_NAME_LEN);
        buf.writeUUID(msg.leaderId != null ? msg.leaderId : new UUID(0L, 0L));
        buf.writeBoolean(msg.friendlyFire);
        buf.writeUtf(msg.sharedMissionId.length() > MAX_MISSION_ID_LEN ? msg.sharedMissionId.substring(0, MAX_MISSION_ID_LEN) : msg.sharedMissionId, MAX_MISSION_ID_LEN);
        int count = Math.min(msg.members.size(), MAX_MEMBERS);
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            SquadMemberView m = msg.members.get(i);
            buf.writeUUID(m.playerId());
            buf.writeUtf(m.name().length() > MAX_NAME_LEN ? m.name().substring(0, MAX_NAME_LEN) : m.name(), MAX_NAME_LEN);
            buf.writeBoolean(m.online());
            buf.writeBoolean(m.leader());
            buf.writeByte(SquadMemberView.clampPercent(m.healthPercent()));
            buf.writeByte(SquadMemberView.clampPercent(m.chakraPercent()));
        }
    }

    public static ClientSquadSyncPacket decode(FriendlyByteBuf buf) {
        boolean inSquad = buf.readBoolean();
        if (!inSquad) {
            return empty();
        }
        UUID squadId = buf.readUUID();
        String squadName = buf.readUtf(MAX_NAME_LEN);
        UUID leaderId = buf.readUUID();
        boolean friendlyFire = buf.readBoolean();
        String sharedMissionId = buf.readUtf(MAX_MISSION_ID_LEN);
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_MEMBERS) {
            throw new DecoderException("Invalid squad member count: " + count);
        }
        List<SquadMemberView> members = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID playerId = buf.readUUID();
            String name = buf.readUtf(MAX_NAME_LEN);
            boolean online = buf.readBoolean();
            boolean leader = buf.readBoolean();
            int hpPct = buf.readUnsignedByte();
            int cpPct = buf.readUnsignedByte();
            members.add(new SquadMemberView(playerId, name, online, leader, hpPct, cpPct));
        }
        return new ClientSquadSyncPacket(true, squadId, squadName, leaderId, friendlyFire, sharedMissionId, members);
    }
}
