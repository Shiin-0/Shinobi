package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S packet to lock in a player's permanent clan choice.
 * STRICT ENFORCEMENT: If player is already locked, request is completely rejected!
 */
public class ServerSelectClanPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerSelectClanPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_select_clan"));

    public static final StreamCodec<FriendlyByteBuf, ServerSelectClanPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerSelectClanPacket::encode, ServerSelectClanPacket::decode);

    private final Identifier clanId;

    public ServerSelectClanPacket(Identifier clanId) {
        this.clanId = clanId;
    }

    public Identifier getClanId() {
        return this.clanId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerSelectClanPacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeUtf(msg.clanId != null ? msg.clanId.toString() : "", 256);
    }

    public static ServerSelectClanPacket decode(FriendlyByteBuf inBuffer) {
        Identifier clanId = Identifier.tryParse(inBuffer.readUtf(256));
        return new ServerSelectClanPacket(clanId);
    }

    public static void handle(final ServerSelectClanPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerSelectClanPacket")) {
                return;
            }

            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (!ServerSecurityValidator.validateClanSelection(player, ninjaData, msg.clanId)) {
                return;
            }

            ninjaData.setClan(msg.clanId);
            ninjaData.setClanLocked(true);
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(player, NinjaProgressTrigger.Action.SELECT_CLAN, msg.clanId.getPath());

            player.sendSystemMessage(Component.translatable("clan.shinobi.chosen",
                    Component.translatable("clan." + msg.clanId.getNamespace() + "." + msg.clanId.getPath())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            ).withStyle(ChatFormatting.GREEN));

            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
        });
    }
}
