package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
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

import java.util.List;

/**
 * C2S packet to request shinobi rank graduation (Academy -> Genin -> Chunin -> Jonin).
 */
public class ServerRankUpPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerRankUpPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_rank_up"));

    public static final StreamCodec<FriendlyByteBuf, ServerRankUpPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerRankUpPacket::encode, ServerRankUpPacket::decode);

    public ServerRankUpPacket() {
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerRankUpPacket msg, FriendlyByteBuf outBuffer) {
    }

    public static ServerRankUpPacket decode(FriendlyByteBuf inBuffer) {
        return new ServerRankUpPacket();
    }

    public static void handle(final ServerRankUpPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerRankUpPacket")) {
                return;
            }

            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank currentRank = NinjaRank.fromString(ninjaData.getRank());
            if (ServerSecurityValidator.validateRankUp(player, ninjaData)) {
                if (com.hamzazengin.shinobi.events.RankExamDuelManager.requiresExamDuel(currentRank)) {
                    com.hamzazengin.shinobi.events.RankExamDuelManager.startExamDuel(player, ninjaData, currentRank);
                } else {
                    promotePlayer(player, ninjaData);
                }
            } else {
                player.sendSystemMessage(Component.translatable("naruto.rank.not_ready").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                List<Component> missing = currentRank.getMissingRequirements(ninjaData);
                for (Component req : missing) {
                    player.sendSystemMessage(Component.literal(" - ").withStyle(ChatFormatting.GRAY)
                            .append(req.copy().withStyle(ChatFormatting.YELLOW)));
                }
            }
        });
    }

    public static void promotePlayer(ServerPlayer player, NinjaData ninjaData) {
        if (player == null || ninjaData == null) {
            return;
        }
        if (ninjaData.rankUp()) {
            NinjaRank newRank = NinjaRank.fromString(ninjaData.getRank());
            if (newRank == NinjaRank.KAGE) {
                net.minecraft.world.item.ItemStack kageHat = new net.minecraft.world.item.ItemStack(
                        com.hamzazengin.shinobi.item.ShinobiItems.KAGE_HAT.get());
                if (!player.getInventory().add(kageHat)
                        && player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    player.spawnAtLocation(serverLevel, kageHat);
                }
            }
            if (shouldGrantWanderingClanAdvancement(newRank, ninjaData.getClan())) {
                com.hamzazengin.shinobi.registries.ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(player, com.hamzazengin.shinobi.advancements.NinjaProgressTrigger.Action.SELECT_CLAN, "shinobi");
            }
            com.hamzazengin.shinobi.registries.ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(player, com.hamzazengin.shinobi.advancements.NinjaProgressTrigger.Action.RANK_UP, newRank.name());
            player.sendSystemMessage(Component.translatable("naruto.rank.promoted",
                    Component.translatable(newRank.getTranslationKey())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            ).withStyle(ChatFormatting.GREEN));

            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.2f, 1.0f);
        }
    }

    public static boolean shouldGrantWanderingClanAdvancement(NinjaRank newRank, Identifier clanId) {
        return newRank != null
                && newRank.getLevel() >= NinjaRank.GENIN.getLevel()
                && clanId != null
                && "shinobi".equalsIgnoreCase(clanId.getPath());
    }
}
