package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.network.s2c.ClientPlayerVelocityPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client when pressing Jump while clinging to a wall with Ki Nobori (Wall Walk) active.
 */
public class ServerWallJumpPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerWallJumpPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_wall_jump"));

    public static final StreamCodec<FriendlyByteBuf, ServerWallJumpPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerWallJumpPacket::encode, ServerWallJumpPacket::decode);

    public ServerWallJumpPacket() {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerWallJumpPacket msg, FriendlyByteBuf outBuffer) {
        // Empty payload; all state is validated server-side.
    }

    public static ServerWallJumpPacket decode(FriendlyByteBuf inBuffer) {
        return new ServerWallJumpPacket();
    }

    public static void handle(final ServerWallJumpPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerWallJumpPacket")) {
                return;
            }
            if (!WaterWalkAbility.canWallWalk(player) || !(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            boolean clinging = WaterWalkAbility.isActivelyClingingToWall(player.getUUID());
            boolean onWater = WaterWalkAbility.isOnWaterSurfaceRaw(player);
            if (!WaterWalkAbility.isEligibleForWallJump(
                    player.onGround(),
                    onWater,
                    clinging,
                    WaterWalkAbility.isAboveSupportingSurface(player))) {
                return;
            }

            long gameTime = serverLevel.getGameTime();
            NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            float effectiveStamina = player.isCreative() ? WaterWalkAbility.WALL_JUMP_STAMINA_COST : data.getStamina();
            if (!WaterWalkAbility.canWallJump(player.getUUID(), gameTime, effectiveStamina)) {
                return;
            }

            if (!player.isCreative()) {
                data.useStamina(WaterWalkAbility.WALL_JUMP_STAMINA_COST, 15);
            }
            WaterWalkAbility.recordWallJump(player.getUUID(), gameTime);
            WaterWalkAbility.recordWallDetach(player.getUUID(), gameTime);

            Vec3 normal = WaterWalkAbility.findWallNormal(player);
            Vec3 vel = WaterWalkAbility.computeWallJumpVelocity(normal, player.getLookAngle());
            player.setDeltaMovement(vel);
            player.needsSync = true;
            player.resetFallDistance();
            PacketHandler.sendToPlayer(new ClientPlayerVelocityPacket(vel.x, vel.y, vel.z, true), player);

            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.WIND_CHARGE_BURST, SoundSource.PLAYERS, 0.45F, 1.6F);
            PacketHandler.sendToTrackingAndSelf(
                    new ClientJutsuEffectPacket(
                            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "dodge_dash"),
                            player.position().add(0.0D, 0.15D, 0.0D),
                            vel,
                            0.85F,
                            0x33AAFF
                    ),
                    player
            );
        });
    }
}
