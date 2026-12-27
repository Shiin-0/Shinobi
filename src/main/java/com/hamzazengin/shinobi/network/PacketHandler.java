package com.hamzazengin.shinobi.network;

import com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityChannelPacket;
import com.hamzazengin.shinobi.network.c2s.ServerDodgePacket;
import com.hamzazengin.shinobi.network.c2s.ServerDoubleJumpPacket;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.network.c2s.ServerSelectClanPacket;
import com.hamzazengin.shinobi.network.c2s.ServerSquadActionPacket;
import com.hamzazengin.shinobi.network.c2s.ServerTriggerHandJutsuPacket;
import com.hamzazengin.shinobi.network.c2s.ServerUpdateJutsuLoadoutPacket;
import com.hamzazengin.shinobi.network.c2s.ServerWallJumpPacket;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.network.s2c.ClientElementalComboPacket;
import com.hamzazengin.shinobi.network.s2c.ClientFlashEffectPacket;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuStatsSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientMissionsSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientNinjaDataSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientNinjaPublicSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientOpenBingoBookPacket;
import com.hamzazengin.shinobi.network.s2c.ClientPlayerVelocityPacket;
import com.hamzazengin.shinobi.network.s2c.ClientSquadSyncPacket;
import com.hamzazengin.shinobi.network.s2c.ClientWarningPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all C2S and S2C {@link CustomPacketPayload} definitions under protocol version 3
 * and provides safe server packet dispatch helpers.
 */
public class PacketHandler {

    public static final String PROTOCOL_VERSION = "3";

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // --- C2S Payloads ---
        registrar.playToServer(ServerAbilityActivatePacket.TYPE, ServerAbilityActivatePacket.STREAM_CODEC,
                ServerAbilityActivatePacket::handle);
        registrar.playToServer(ServerAbilityChannelPacket.TYPE, ServerAbilityChannelPacket.STREAM_CODEC,
                ServerAbilityChannelPacket::handle);
        registrar.playToServer(ServerSelectClanPacket.TYPE, ServerSelectClanPacket.STREAM_CODEC,
                ServerSelectClanPacket::handle);
        registrar.playToServer(ServerRankUpPacket.TYPE, ServerRankUpPacket.STREAM_CODEC,
                ServerRankUpPacket::handle);
        registrar.playToServer(ServerUpdateJutsuLoadoutPacket.TYPE, ServerUpdateJutsuLoadoutPacket.STREAM_CODEC,
                ServerUpdateJutsuLoadoutPacket::handle);
        registrar.playToServer(ServerMissionActionPacket.TYPE, ServerMissionActionPacket.STREAM_CODEC,
                ServerMissionActionPacket::handle);
        registrar.playToServer(ServerTriggerHandJutsuPacket.TYPE, ServerTriggerHandJutsuPacket.STREAM_CODEC,
                ServerTriggerHandJutsuPacket::handle);
        registrar.playToServer(ServerDodgePacket.TYPE, ServerDodgePacket.STREAM_CODEC,
                ServerDodgePacket::handle);
        registrar.playToServer(ServerWallJumpPacket.TYPE, ServerWallJumpPacket.STREAM_CODEC,
                ServerWallJumpPacket::handle);
        registrar.playToServer(ServerDoubleJumpPacket.TYPE, ServerDoubleJumpPacket.STREAM_CODEC,
                ServerDoubleJumpPacket::handle);
        registrar.playToServer(ServerSquadActionPacket.TYPE, ServerSquadActionPacket.STREAM_CODEC,
                ServerSquadActionPacket::handle);
        registrar.playToServer(com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket.TYPE,
                com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket.STREAM_CODEC,
                com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket::handle);

        // --- S2C Payloads (client handlers bound in ClientPayloadHandler via RegisterClientPayloadHandlersEvent) ---
        registrar.playToClient(ClientJutsuEffectPacket.TYPE, ClientJutsuEffectPacket.STREAM_CODEC);
        registrar.playToClient(ClientCameraShakePacket.TYPE, ClientCameraShakePacket.STREAM_CODEC);
        registrar.playToClient(ClientFlashEffectPacket.TYPE, ClientFlashEffectPacket.STREAM_CODEC);
        registrar.playToClient(ClientJutsuStatsSyncPacket.TYPE, ClientJutsuStatsSyncPacket.STREAM_CODEC);
        registrar.playToClient(ClientMissionsSyncPacket.TYPE, ClientMissionsSyncPacket.STREAM_CODEC);
        registrar.playToClient(ClientOpenBingoBookPacket.TYPE, ClientOpenBingoBookPacket.STREAM_CODEC);
        registrar.playToClient(ClientNinjaDataSyncPacket.TYPE, ClientNinjaDataSyncPacket.STREAM_CODEC);
        registrar.playToClient(ClientNinjaPublicSyncPacket.TYPE, ClientNinjaPublicSyncPacket.STREAM_CODEC);
        registrar.playToClient(ClientPlayerVelocityPacket.TYPE, ClientPlayerVelocityPacket.STREAM_CODEC);
        registrar.playToClient(ClientSquadSyncPacket.TYPE, ClientSquadSyncPacket.STREAM_CODEC);
        registrar.playToClient(ClientWarningPacket.TYPE, ClientWarningPacket.STREAM_CODEC);
        registrar.playToClient(ClientElementalComboPacket.TYPE, ClientElementalComboPacket.STREAM_CODEC);
        registrar.playToClient(com.hamzazengin.shinobi.network.s2c.ClientVillageReputationSyncPacket.TYPE,
                com.hamzazengin.shinobi.network.s2c.ClientVillageReputationSyncPacket.STREAM_CODEC);
        registrar.playToClient(com.hamzazengin.shinobi.network.s2c.ClientVillageEntryPacket.TYPE,
                com.hamzazengin.shinobi.network.s2c.ClientVillageEntryPacket.STREAM_CODEC);
        registrar.playToClient(com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket.TYPE,
                com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket.STREAM_CODEC);
    }

    public static void sendToPlayer(CustomPacketPayload obj, ServerPlayer player) {
        if (obj == null || player == null || player.connection == null) {
            return;
        }
        if (!player.connection.hasChannel(obj)) {
            return;
        }
        PacketDistributor.sendToPlayer(player, obj);
    }

    public static void sendToTrackingAndSelf(CustomPacketPayload obj, Entity entity) {
        if (obj == null || entity == null || entity.level().isClientSide()) {
            return;
        }
        if (hasAnyPlayerWithoutChannel(obj, entity)) {
            if (entity instanceof ServerPlayer self) {
                sendToPlayer(obj, self);
            }
            sendToNearbyPlayersWithChannel(obj, entity);
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, obj);
    }

    public static void sentToTrackingAndSelf(CustomPacketPayload obj, Entity entity) {
        sendToTrackingAndSelf(obj, entity);
    }

    public static void sentToTracking(CustomPacketPayload obj, Entity entity) {
        if (obj == null || entity == null || entity.level().isClientSide()) {
            return;
        }
        if (hasAnyPlayerWithoutChannel(obj, entity)) {
            sendToNearbyPlayersWithChannel(obj, entity);
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntity(entity, obj);
    }

    private static boolean hasAnyPlayerWithoutChannel(CustomPacketPayload obj, Entity entity) {
        if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (player.connection == null || !player.connection.hasChannel(obj)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void sendToNearbyPlayersWithChannel(CustomPacketPayload obj, Entity entity) {
        if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                if (player != entity && player.distanceToSqr(entity) <= 4096.0D) {
                    sendToPlayer(obj, player);
                }
            }
        }
    }
}
