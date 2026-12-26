package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.squad.SharedMissionHelper;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S payload for Squad actions triggered from NinjaMenuScreen's SquadTab or MissionsTab.
 */
public record ServerSquadActionPacket(Action action, String argument) implements CustomPacketPayload {

    public static final int MAX_ARG_LENGTH = 64;

    public enum Action {
        CREATE,
        INVITE,
        ACCEPT,
        DECLINE,
        LEAVE,
        KICK,
        DISBAND,
        TOGGLE_FF,
        SHARE_MISSION
    }

    public static final CustomPacketPayload.Type<ServerSquadActionPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_squad_action"));

    public static final StreamCodec<FriendlyByteBuf, ServerSquadActionPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerSquadActionPacket::encode, ServerSquadActionPacket::decode);

    public ServerSquadActionPacket {
        action = action == null ? Action.LEAVE : action;
        argument = argument == null ? "" : argument.trim();
        if (argument.length() > MAX_ARG_LENGTH) {
            argument = argument.substring(0, MAX_ARG_LENGTH);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerSquadActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.argument, MAX_ARG_LENGTH);
    }

    public static ServerSquadActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        String arg = buf.readUtf(MAX_ARG_LENGTH);
        return new ServerSquadActionPacket(action, arg);
    }

    public static void handle(final ServerSquadActionPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "squad_action")) {
                return;
            }
            switch (msg.action) {
                case CREATE -> SquadManager.createSquad(player, msg.argument.isEmpty() ? player.getScoreboardName() : msg.argument);
                case INVITE -> {
                    ServerPlayer target = player.level().getServer().getPlayerList().getPlayerByName(msg.argument);
                    if (target != null) {
                        SquadManager.invitePlayer(player, target);
                    }
                }
                case ACCEPT -> SquadManager.acceptInvite(player);
                case DECLINE -> SquadManager.declineInvite(player);
                case LEAVE -> SquadManager.leaveSquad(player);
                case KICK -> {
                    ServerPlayer target = player.level().getServer().getPlayerList().getPlayerByName(msg.argument);
                    if (target != null) {
                        SquadManager.kickMember(player, target);
                    }
                }
                case DISBAND -> SquadManager.disbandSquad(player);
                case TOGGLE_FF -> {
                    Squad squad = SquadManager.getSquadForPlayer(player.getUUID());
                    if (squad != null) {
                        SquadManager.setFriendlyFire(player, !squad.isFriendlyFire());
                    }
                }
                case SHARE_MISSION -> SharedMissionHelper.shareMissionWithSquad(player, msg.argument);
            }
        });
    }
}
