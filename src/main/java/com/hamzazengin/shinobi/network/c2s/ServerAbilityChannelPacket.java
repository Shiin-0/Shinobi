package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.INinjaData;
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
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nullable;

/**
 * C2S payload managing {@link Ability.ActivationType#CHANNELED} start, stop,
 * and below-minimum-charge release transitions with anti-spam validation.
 */
public class ServerAbilityChannelPacket implements CustomPacketPayload {

    public enum ChannelStatus {
        START,
        STOP,
        MIN_ACTIVATE
    }

    public static final CustomPacketPayload.Type<ServerAbilityChannelPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_ability_channel"));

    public static final StreamCodec<FriendlyByteBuf, ServerAbilityChannelPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerAbilityChannelPacket::encode, ServerAbilityChannelPacket::decode);

    private final Identifier abilityId;
    @Nullable
    private final ChannelStatus status;

    public ServerAbilityChannelPacket(Identifier ability, @Nullable ChannelStatus status) {
        this.abilityId = ability;
        this.status = status;
    }

    public Identifier getAbilityId() {
        return this.abilityId;
    }

    @Nullable
    public ChannelStatus getStatus() {
        return this.status;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerAbilityChannelPacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeUtf(msg.abilityId != null ? msg.abilityId.toString() : "", 256);
        outBuffer.writeInt(msg.status != null ? msg.status.ordinal() : -1);
    }

    public static ServerAbilityChannelPacket decode(FriendlyByteBuf inBuffer) {
        Identifier id = Identifier.tryParse(inBuffer.readUtf(256));
        int ordinal = inBuffer.readInt();
        ChannelStatus[] values = ChannelStatus.values();
        ChannelStatus status = (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : null;
        return new ServerAbilityChannelPacket(id, status);
    }

    public static void handle(ServerAbilityChannelPacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (msg == null || msg.abilityId == null || msg.status == null) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerAbilityChannelPacket")) {
                return;
            }
            Ability ability = ShinobiAbilities.getAbility(msg.abilityId);
            if (ability == null || ability.activationType() != Ability.ActivationType.CHANNELED) {
                return;
            }
            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            dispatchChannelAction(player, ninjaData, ability, msg.status);
        });
    }

    static boolean dispatchChannelAction(@Nullable ServerPlayer player, NinjaData ninjaData,
                                         Ability ability, @Nullable ChannelStatus status) {
        if (ninjaData == null || ability == null || status == null) {
            return false;
        }
        if (ability.activationType() != Ability.ActivationType.CHANNELED) {
            return false;
        }
        return switch (status) {
            case START -> handleStart(player, ninjaData, ability);
            case STOP -> processStopChannel(player, ninjaData, ability);
            case MIN_ACTIVATE -> handleMinActivate(player, ninjaData, ability);
        };
    }

    private static boolean handleStart(@Nullable ServerPlayer player, NinjaData ninjaData, Ability ability) {
        if (player != null) {
            if (!ServerSecurityValidator.validateAbilityActivation(player, ninjaData, ability, true)) {
                return false;
            }
            if (!ability.canActivate(player, ninjaData)) {
                return false;
            }
        }
        ninjaData.setCurrentlyChanneledAbility(player, ability);
        if (player != null) {
            Identifier id = ability.getRegistryName();
            if (id != null) {
                ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(player, NinjaProgressTrigger.Action.USE_JUTSU, id.getPath());
            }
            if (ability.playsHandSealSounds()) {
                ServerAbilityActivatePacket.playQuickHandSealSequence(player, ninjaData);
            }
        }
        return true;
    }

    private static boolean handleMinActivate(@Nullable ServerPlayer player, NinjaData ninjaData, Ability ability) {
        if (!isCurrentlyChanneling(ninjaData, ability)) {
            return false;
        }
        boolean canActivateBelow = ability instanceof Ability.Channeled channeled
                && channeled.canActivateBelowMinCharge();
        if (!canActivateBelow) {
            if (player != null) {
                com.hamzazengin.shinobi.network.ShinobiWarningSender.sendRoutine(player,
                        Component.translatable("jutsu.channel.needed",
                                Component.translatable(ability.getTranslationKey())).withStyle(ChatFormatting.YELLOW));
            }
            ninjaData.setCurrentlyChanneledAbility(player, null);
            return false;
        }
        if (player != null && !ServerSecurityValidator.validateAbilityActivation(player, ninjaData, ability, true)) {
            ninjaData.setCurrentlyChanneledAbility(player, null);
            return false;
        }
        return executeMinActivateBelowMinCharge(player, ninjaData, ability);
    }

    public static boolean executeMinActivateBelowMinCharge(@Nullable Player player, INinjaData ninjaData, Ability ability) {
        if (!isCurrentlyChanneling(ninjaData, ability)) {
            return false;
        }
        if (!(ability instanceof Ability.Channeled channeled) || !channeled.canActivateBelowMinCharge()) {
            return false;
        }
        int channeledTicks = ninjaData.getCurrentlyChanneledTicks();
        if (!ability.handleCost(player, ninjaData, 0)) {
            return false;
        }
        ability.performServer(player, ninjaData, channeledTicks);
        ninjaData.setCurrentlyChanneledAbility(player, null);
        return true;
    }

    public static boolean isCurrentlyChanneling(@Nullable INinjaData ninjaData, @Nullable Ability ability) {
        if (ninjaData == null || ability == null) {
            return false;
        }
        Identifier activeId = ninjaData.getCurrentlyChanneledAbility();
        Identifier targetId = ability.getRegistryName();
        return activeId != null && activeId.equals(targetId);
    }

    public static boolean processStopChannel(@Nullable Player player, INinjaData ninjaData, Ability ability) {
        if (!isCurrentlyChanneling(ninjaData, ability)) {
            return false;
        }
        int channeledTicks = ninjaData.getCurrentlyChanneledTicks();
        if (channeledTicks <= 0) {
            ninjaData.setCurrentlyChanneledAbility(player, null);
            return false;
        }

        ability.performServer(player, ninjaData, channeledTicks);

        int minTicks = 1;
        boolean shouldReward = true;
        if (ability instanceof Ability.Channeled channeled) {
            minTicks = Math.max(1, channeled.getMinChannelTicks());
            shouldReward = channeled.shouldRewardChannelStop(player, ninjaData, channeledTicks);
        }

        boolean rewarded = false;
        if (channeledTicks >= minTicks && shouldReward) {
            Identifier id = ability.getRegistryName();
            boolean masteryTierIncreased = false;
            if (id != null) {
                int beforeMastery = ninjaData.getMastery(id);
                ninjaData.incrementJutsuMastery(id, false);
                int afterMastery = ninjaData.getMastery(id);
                masteryTierIncreased = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMasteryTier(afterMastery)
                        > com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMasteryTier(beforeMastery);
            }
            ninjaData.addJutsuCast();
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && ninjaData instanceof com.hamzazengin.shinobi.capabilities.NinjaData nd) {
                if (masteryTierIncreased) {
                    com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateActiveMissionIfType(
                            sp, nd, com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.MASTER_JUTSU);
                }
                com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateActiveMissionIfType(
                        sp, nd, com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.CAST_JUTSU);
            }
            if (ability instanceof Ability.Cooldown cooldownAbility) {
                cooldownAbility.registerCooldown(ninjaData, ability.getTranslationKey());
            }
            rewarded = true;
        }

        ninjaData.setCurrentlyChanneledAbility(player, null);
        return rewarded;
    }
}
