package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client when the player left-clicks or presses Use Jutsu to strike with an active hand jutsu (Rasengan / Chidori / Chakra Scalpel).
 */
public class ServerTriggerHandJutsuPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerTriggerHandJutsuPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_trigger_hand_jutsu"));

    public static final StreamCodec<FriendlyByteBuf, ServerTriggerHandJutsuPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerTriggerHandJutsuPacket::encode, ServerTriggerHandJutsuPacket::decode);

    private final int targetEntityId;

    public ServerTriggerHandJutsuPacket(int targetEntityId) {
        this.targetEntityId = targetEntityId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerTriggerHandJutsuPacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeInt(msg.targetEntityId);
    }

    public static ServerTriggerHandJutsuPacket decode(FriendlyByteBuf inBuffer) {
        int id = inBuffer.readInt();
        return new ServerTriggerHandJutsuPacket(id);
    }

    public static void handle(final ServerTriggerHandJutsuPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerTriggerHandJutsuPacket")) {
                return;
            }
            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            String activeJutsu = ninjaData.getActiveHandJutsu();
            if (ninjaData.getActiveHandJutsuTicks() <= 0 || activeJutsu.isEmpty()) {
                return;
            }

            Ability struckAbility = "rasengan".equalsIgnoreCase(activeJutsu)
                    ? ShinobiAbilities.RASENGAN.get()
                    : "chidori".equalsIgnoreCase(activeJutsu)
                    ? ShinobiAbilities.CHIDORI.get()
                    : "chakra_scalpel".equalsIgnoreCase(activeJutsu)
                    ? ShinobiAbilities.CHAKRA_SCALPEL.get()
                    : null;
            if (struckAbility == null || !ServerSecurityValidator.isAbilityUnlocked(ninjaData, struckAbility)) {
                return;
            }

            LivingEntity target = null;
            if (msg.targetEntityId >= 0) {
                Entity entity = player.level().getEntity(msg.targetEntityId);
                if (entity instanceof LivingEntity living && isValidHandJutsuTarget(player, living)) {
                    target = living;
                }
            }

            if ("rasengan".equalsIgnoreCase(activeJutsu)) {
                RasenganAbility.executeStrike(player, ninjaData, target);
            } else if ("chidori".equalsIgnoreCase(activeJutsu)) {
                ChidoriAbility.executeStrike(player, ninjaData, target);
            } else if ("chakra_scalpel".equalsIgnoreCase(activeJutsu)) {
                com.hamzazengin.shinobi.abilities.jutsus.ChakraScalpelAbility.executeStrike(player, ninjaData, target);
            }
        });
    }

    public static final double MAX_HAND_JUTSU_REACH_SQR = 36.0D;

    public static boolean isValidHandJutsuTarget(ServerPlayer player, LivingEntity living) {
        // Validate live, non-spectator, attackable target, maximum melee reach (6.0 blocks), and line of sight
        return player != null
                && living != null
                && !living.isSpectator()
                && living.isAttackable()
                && isValidHandJutsuTargetMetrics(living.isAlive(), living == player,
                        player.distanceToSqr(living), player.hasLineOfSight(living));
    }

    static boolean isValidHandJutsuTargetMetrics(boolean targetAlive, boolean isSelf,
                                                 double distanceSqr, boolean hasLineOfSight) {
        return targetAlive
                && !isSelf
                && distanceSqr <= MAX_HAND_JUTSU_REACH_SQR
                && hasLineOfSight;
    }
}
