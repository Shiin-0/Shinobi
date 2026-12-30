package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import com.hamzazengin.shinobi.village.SenseiTradeDataManager;
import com.hamzazengin.shinobi.village.SenseiTradeOffer;
import com.hamzazengin.shinobi.village.SenseiTrainingHelper;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationService;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Server-authoritative C2S payload for Sensei supply purchases and daily-capped elemental mastery training.
 */
public record ServerSenseiActionPacket(
        Action action,
        int senseiEntityId,
        String targetId
) implements CustomPacketPayload {

    public static final double MAX_INTERACT_DISTANCE_SQR = 36.0D; // 6.0 blocks
    public static final int MAX_ID_LENGTH = 96;

    public enum Action {
        BUY_TRADE,
        TRAIN_JUTSU,
        START_DEFENSE,
        START_BINGO_HUNT
    }

    public static final CustomPacketPayload.Type<ServerSenseiActionPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_sensei_action"));

    public static final StreamCodec<FriendlyByteBuf, ServerSenseiActionPacket> STREAM_CODEC =
            StreamCodec.of(ServerSenseiActionPacket::encode, ServerSenseiActionPacket::decode);

    public ServerSenseiActionPacket {
        action = action != null ? action : Action.BUY_TRADE;
        targetId = targetId != null ? targetId.trim() : "";
        if (targetId.length() > MAX_ID_LENGTH) {
            targetId = targetId.substring(0, MAX_ID_LENGTH);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(FriendlyByteBuf buf, ServerSenseiActionPacket pkt) {
        buf.writeEnum(pkt.action);
        buf.writeVarInt(pkt.senseiEntityId);
        buf.writeUtf(pkt.targetId, MAX_ID_LENGTH);
    }

    public static ServerSenseiActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        int entityId = buf.readVarInt();
        String targetId = buf.readUtf(MAX_ID_LENGTH);
        return new ServerSenseiActionPacket(action, entityId, targetId);
    }

    public static void handle(final ServerSenseiActionPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerSenseiActionPacket")) {
                return;
            }
            ServerLevel level = player.level();
            Entity entity = level.getEntity(msg.senseiEntityId);
            if (!(entity instanceof VillageSenseiEntity sensei) || !sensei.isAlive()) {
                return;
            }
            if (player.distanceToSqr(sensei) > MAX_INTERACT_DISTANCE_SQR) {
                return;
            }
            ShinobiVillage village = sensei.getVillage();
            int repScore = VillageReputationService.getScore(player, village);
            VillageReputationTier tier = VillageReputationTier.fromScore(repScore);
            if (tier.isHostile()) {
                return;
            }

            switch (msg.action) {
                case BUY_TRADE -> handleBuyTrade(player, sensei, village, repScore, tier, msg.targetId);
                case TRAIN_JUTSU -> handleTrainJutsu(player, sensei, village, repScore, tier, msg.targetId);
                case START_DEFENSE -> {
                    var result = com.hamzazengin.shinobi.village.VillageDefenseManager.tryStartDefense(player, village);
                    if (result == com.hamzazengin.shinobi.village.VillageDefenseManager.StartRejectReason.NONE) {
                        player.closeContainer();
                    }
                }
                case START_BINGO_HUNT -> {
                    if (tier.ordinal() < VillageReputationTier.ALLY.ordinal()) {
                        sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.locked", true);
                        return;
                    }
                    var result = com.hamzazengin.shinobi.bingo.BingoHuntManager.tryStartContract(player, village, null);
                    if (result == com.hamzazengin.shinobi.bingo.BingoHuntManager.StartRejectReason.NONE) {
                        player.closeContainer();
                    }
                }
            }
        });
    }

    private static void handleBuyTrade(ServerPlayer player, VillageSenseiEntity sensei,
                                       ShinobiVillage village, int repScore,
                                       VillageReputationTier tier, String offerId) {
        SenseiTradeOffer offer = SenseiTradeDataManager.findOffer(village, offerId);
        if (offer == null || SenseiTradeOffer.isForbiddenSenseiItem(offer.resultItem())) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.unavailable", true);
            return;
        }
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        if (!offer.meetsTier(tier) || !offer.meetsRank(rank)) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.locked", true);
            return;
        }
        Item resultItem = BuiltInRegistries.ITEM.getOptional(offer.resultItemId()).orElse(null);
        if (resultItem == null) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.unavailable", true);
            return;
        }
        int emeraldCost = offer.effectiveEmeraldCost(tier);
        Item secondaryItem = null;
        int secondaryCost = 0;
        if (offer.hasSecondaryCost()) {
            secondaryItem = BuiltInRegistries.ITEM.getOptional(offer.secondaryItemId()).orElse(null);
            secondaryCost = offer.secondaryCount();
            if (secondaryItem == null) {
                sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.unavailable", true);
                return;
            }
        }

        Inventory inv = player.getInventory();
        if (countItem(inv, Items.EMERALD) < emeraldCost
                || (secondaryItem != null && countItem(inv, secondaryItem) < secondaryCost)) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.insufficient_items", true);
            return;
        }

        consumeItem(inv, Items.EMERALD, emeraldCost);
        if (secondaryItem != null) {
            consumeItem(inv, secondaryItem, secondaryCost);
        }

        ItemStack reward = new ItemStack(resultItem, offer.resultCount());
        if (!inv.add(reward)) {
            player.spawnAtLocation(player.level(), reward);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.7F, 1.15F);
        sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.bought", false);
    }

    private static void handleTrainJutsu(ServerPlayer player, VillageSenseiEntity sensei,
                                         ShinobiVillage village, int repScore,
                                         VillageReputationTier tier, String abilityIdStr) {
        if (tier.ordinal() < VillageReputationTier.ALLY.ordinal()) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.requires_ally", true);
            return;
        }
        long gameTime = player.level().getGameTime();
        int used = SenseiTrainingHelper.getSessionsUsedToday(player.getPersistentData(), gameTime);
        if (used >= SenseiTrainingHelper.MAX_SESSIONS_PER_DAY) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.daily_limit", true);
            return;
        }
        Identifier abilityId = Identifier.tryParse(abilityIdStr);
        if (abilityId == null) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.invalid_jutsu", true);
            return;
        }
        Ability ability = ShinobiAbilities.getAbility(abilityId);
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (ability == null || !JutsuUnlockRules.checkAbilityUnlocked(data, ability, abilityId)) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.invalid_jutsu", true);
            return;
        }
        int currentMastery = data.getMastery(abilityId);
        if (!SenseiTrainingHelper.isTrainableAbility(ability, currentMastery)) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.not_trainable", true);
            return;
        }
        int emeraldCost = SenseiTrainingHelper.computeEmeraldCost(currentMastery, tier);
        Inventory inv = player.getInventory();
        if (countItem(inv, Items.EMERALD) < emeraldCost) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.insufficient_items", true);
            return;
        }
        if (data.getChakra() < SenseiTrainingHelper.CHAKRA_COST
                || data.getStamina() < SenseiTrainingHelper.STAMINA_COST) {
            sendRefresh(player, sensei, village, repScore, "shinobi.sensei.feedback.insufficient_resources", true);
            return;
        }

        boolean synergy = SenseiTrainingHelper.hasVillageSynergy(ability.getChakraElement(), village);
        int gain = SenseiTrainingHelper.computeMasteryGain(currentMastery, synergy);

        consumeItem(inv, Items.EMERALD, emeraldCost);
        data.useChakra(SenseiTrainingHelper.CHAKRA_COST, 20);
        data.useStamina(SenseiTrainingHelper.STAMINA_COST, 20);
        data.setMastery(abilityId, Math.min(NinjaMasteryHelper.MAX_MASTERY, currentMastery + gain));
        SenseiTrainingHelper.recordSessionUsed(player.getPersistentData(), gameTime);
        NinjaDataSyncManager.flushDirty(player, data);

        ServerLevel sl = player.level();
        var particle = synergy ? switch (village) {
            case KONOHA -> ParticleTypes.FLAME;
            case SUNA -> ParticleTypes.CLOUD;
            case KIRI -> ParticleTypes.SPLASH;
            case KUMO -> ParticleTypes.ELECTRIC_SPARK;
            case IWA -> ParticleTypes.CRIT;
        } : ParticleTypes.ENCHANT;
        sl.sendParticles(particle, player.getX(), player.getY() + 1.0D, player.getZ(),
                synergy ? 12 : 10, 0.45D, 0.45D, 0.45D, 0.06D,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        if (synergy) {
            sl.playSound(null, player.blockPosition(),
                    com.hamzazengin.shinobi.sounds.ShinobiSounds.SEAL_A.get(),
                    SoundSource.PLAYERS, 0.65F, 1.15F);
        }
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 0.6F, synergy ? 1.35F : 1.15F);

        sendRefresh(player, sensei, village, repScore,
                synergy ? "shinobi.sensei.feedback.trained_synergy" : "shinobi.sensei.feedback.trained", false);
    }

    public static void sendRefresh(ServerPlayer player, VillageSenseiEntity sensei,
                                   ShinobiVillage village, int repScore,
                                   String feedbackKey, boolean feedbackError) {
        long gameTime = player.level().getGameTime();
        int used = SenseiTrainingHelper.getSessionsUsedToday(player.getPersistentData(), gameTime);
        long resetTicks = SenseiTrainingHelper.ticksUntilDailyReset(gameTime);
        List<SenseiTradeOffer> offers = SenseiTradeDataManager.getOffersFor(village);
        PacketHandler.sendToPlayer(new ClientOpenSenseiScreenPacket(
                sensei.getId(),
                village.getId(),
                repScore,
                used,
                SenseiTrainingHelper.MAX_SESSIONS_PER_DAY,
                resetTicks,
                offers,
                feedbackKey,
                feedbackError
        ), player);
    }

    private static int countItem(Inventory inv, Item target) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(target)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeItem(Inventory inv, Item target, int amount) {
        int remaining = amount;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(target)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }
}
