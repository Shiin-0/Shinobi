package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.utility.DodgeHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.network.s2c.ClientPlayerVelocityPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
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
 * Sent from client when double-tapping A, S, or D to execute a stamina-based shinobi sidestep/backstep.
 */
public class ServerDodgePacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerDodgePacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_dodge"));

    public static final StreamCodec<FriendlyByteBuf, ServerDodgePacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerDodgePacket::encode, ServerDodgePacket::decode);

    private final byte directionOrdinal;

    public ServerDodgePacket(int directionOrdinal) {
        this.directionOrdinal = (byte) directionOrdinal;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerDodgePacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeByte(msg.directionOrdinal);
    }

    public static ServerDodgePacket decode(FriendlyByteBuf inBuffer) {
        return new ServerDodgePacket(inBuffer.readByte());
    }

    public static void handle(final ServerDodgePacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerDodgePacket")) {
                return;
            }
            DodgeHelper.DodgeDirection[] values = DodgeHelper.DodgeDirection.values();
            if (msg.directionOrdinal < 0 || msg.directionOrdinal >= values.length) {
                return;
            }
            DodgeHelper.DodgeDirection dir = values[msg.directionOrdinal];

            if (!com.hamzazengin.shinobi.config.ShinobiConfig.dodgeEnabled) {
                return;
            }
            if (!(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            long gameTime = serverLevel.getGameTime();
            boolean onSurface = player.onGround() || WaterWalkAbility.isStandingOnWaterSurface(player);
            NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            float staminaCost = com.hamzazengin.shinobi.config.ShinobiConfig.dodgeStaminaCost;
            int cooldownTicks = com.hamzazengin.shinobi.config.ShinobiConfig.dodgeCooldownTicks;
            int iframeTicks = com.hamzazengin.shinobi.config.ShinobiConfig.dodgeIframeTicks;
            float effectiveStamina = player.isCreative() ? staminaCost : data.getStamina();
            long lastDodgeTick = DodgeHelper.getLastDodgeTick(player.getUUID());

            if (!DodgeHelper.canDodge(onSurface, player.isInWater(), player.isSpectator(),
                    player.getAbilities().flying, effectiveStamina, staminaCost, gameTime, lastDodgeTick, cooldownTicks)) {
                if (onSurface && !player.isInWater() && !player.isCreative()
                        && data.getStamina() < staminaCost
                        && (lastDodgeTick == Long.MIN_VALUE || (gameTime - lastDodgeTick) >= cooldownTicks)) {
                    com.hamzazengin.shinobi.network.ShinobiWarningSender.send(player,
                            Component.translatable("jutsu.fail.notenoughstamina",
                                    Component.translatable("shinobi.ability.dodge")));
                }
                return;
            }

            if (!player.isCreative() && staminaCost > 0.0F) {
                data.useStamina(staminaCost, 20);
            }
            DodgeHelper.recordDodge(player.getUUID(), gameTime, iframeTicks);

            Vec3 vel = DodgeHelper.computeDodgeVelocity(player.getYRot(), dir,
                    com.hamzazengin.shinobi.config.ShinobiConfig.dodgeHorizontalSpeed,
                    com.hamzazengin.shinobi.config.ShinobiConfig.dodgeVerticalBoost);
            player.setDeltaMovement(vel);
            player.needsSync = true;
            PacketHandler.sendToPlayer(new ClientPlayerVelocityPacket(vel.x, vel.y, vel.z, true), player);

            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.65F, 1.45F);
            PacketHandler.sendToTrackingAndSelf(
                    new ClientJutsuEffectPacket(
                            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "dodge_dash"),
                            player.position().add(0.0D, 0.25D, 0.0D),
                            vel,
                            1.0F,
                            0xDDEEFF
                    ),
                    player
            );
        });
    }
}
