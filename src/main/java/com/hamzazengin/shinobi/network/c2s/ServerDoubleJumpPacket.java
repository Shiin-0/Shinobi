package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientPlayerVelocityPacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client when pressing Jump a second time in mid-air to perform a stamina-costing Double Jump.
 */
public class ServerDoubleJumpPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerDoubleJumpPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_double_jump"));

    public static final StreamCodec<FriendlyByteBuf, ServerDoubleJumpPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerDoubleJumpPacket::encode, ServerDoubleJumpPacket::decode);

    private final float forwardInput;
    private final float strafeInput;

    public ServerDoubleJumpPacket(float forwardInput, float strafeInput) {
        this.forwardInput = clampInput(forwardInput);
        this.strafeInput = clampInput(strafeInput);
    }

    private static float clampInput(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(-1.0F, Math.min(1.0F, value));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerDoubleJumpPacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeFloat(msg.forwardInput);
        outBuffer.writeFloat(msg.strafeInput);
    }

    public static ServerDoubleJumpPacket decode(FriendlyByteBuf inBuffer) {
        return new ServerDoubleJumpPacket(inBuffer.readFloat(), inBuffer.readFloat());
    }

    public static void handle(final ServerDoubleJumpPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerDoubleJumpPacket")) {
                return;
            }
            if (!(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }

            NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            float requiredStamina = player.isCreative() ? 0.0F : Math.max(0.0F, ShinobiConfig.doubleJumpStaminaCost);
            boolean onWater = WaterWalkAbility.isStandingOnWaterSurface(player);
            boolean onWall = WaterWalkAbility.canWallWalk(player);
            boolean inFluid = player.isInWater() || player.isInLava();
            boolean creativeFlying = player.getAbilities().mayfly && player.getAbilities().flying;
            boolean alreadyUsed = DoubleJumpHelper.hasUsedAirJump(player.getUUID());

            if (!DoubleJumpHelper.canDoubleJump(
                    ShinobiConfig.doubleJumpEnabled,
                    player.onGround(),
                    onWater,
                    onWall,
                    creativeFlying,
                    player.isSpectator(),
                    player.isFallFlying(),
                    inFluid,
                    player.onClimbable(),
                    player.isPassenger(),
                    alreadyUsed,
                    data.getStamina(),
                    requiredStamina)) {
                return;
            }

            if (!player.isCreative() && requiredStamina > 0.0F) {
                data.useStamina(requiredStamina, DoubleJumpHelper.STAMINA_REGEN_LOCK_TICKS);
            }
            DoubleJumpHelper.markAirJumpUsed(player.getUUID(), serverLevel.getGameTime(), player.getY());

            Vec3 vel = DoubleJumpHelper.computeDoubleJumpVelocity(
                    player.getDeltaMovement(),
                    player.getYRot(),
                    msg.forwardInput,
                    msg.strafeInput
            );
            player.setDeltaMovement(vel);
            player.resetFallDistance();
            player.needsSync = true;
            PacketHandler.sendToPlayer(new ClientPlayerVelocityPacket(vel.x, vel.y, vel.z, true), player);

            // Subtle cloud ring under feet + balanced leap air sound
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.08D, player.getZ(),
                    10, 0.34D, 0.04D, 0.34D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ShinobiSounds.LEAP.get(), SoundSource.PLAYERS, 0.42F, 1.28F);
        });
    }
}
