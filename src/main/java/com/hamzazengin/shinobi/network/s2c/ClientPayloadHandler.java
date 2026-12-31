package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.client.events.CameraShakeManager;
import com.hamzazengin.shinobi.client.events.ClientEffectHandler;
import com.hamzazengin.shinobi.client.gui.BingoBookScreen;
import com.hamzazengin.shinobi.client.gui.FlashOverlayManager;
import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class ClientPayloadHandler {

    @SubscribeEvent
    public static void registerClientPayloads(final RegisterClientPayloadHandlersEvent event) {
        event.register(ClientJutsuEffectPacket.TYPE, ClientPayloadHandler::handleJutsuEffect);
        event.register(ClientCameraShakePacket.TYPE, ClientPayloadHandler::handleCameraShake);
        event.register(ClientFlashEffectPacket.TYPE, ClientPayloadHandler::handleFlashEffect);
        event.register(ClientJutsuStatsSyncPacket.TYPE, ClientPayloadHandler::handleJutsuStatsSync);
        event.register(ClientMissionsSyncPacket.TYPE, ClientPayloadHandler::handleMissionsSync);
        event.register(ClientOpenBingoBookPacket.TYPE, ClientPayloadHandler::handleOpenBingoBook);
        event.register(ClientNinjaDataSyncPacket.TYPE, ClientPayloadHandler::handleNinjaDataSync);
        event.register(ClientNinjaPublicSyncPacket.TYPE, ClientPayloadHandler::handleNinjaPublicSync);
        event.register(ClientPlayerVelocityPacket.TYPE, ClientPayloadHandler::handlePlayerVelocity);
        event.register(ClientSquadSyncPacket.TYPE, ClientPayloadHandler::handleSquadSync);
        event.register(ClientWarningPacket.TYPE, ClientPayloadHandler::handleWarning);
        event.register(ClientElementalComboPacket.TYPE, ClientPayloadHandler::handleElementalCombo);
        event.register(ClientVillageReputationSyncPacket.TYPE, ClientPayloadHandler::handleVillageReputationSync);
        event.register(ClientVillageEntryPacket.TYPE, ClientPayloadHandler::handleVillageEntry);
        event.register(ClientOpenSenseiScreenPacket.TYPE, ClientPayloadHandler::handleOpenSenseiScreen);
    }

    public static void handleJutsuEffect(final ClientJutsuEffectPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> ClientEffectHandler.handleJutsuEffect(msg));
    }

    public static void handleCameraShake(final ClientCameraShakePacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (msg.hasOrigin) {
                CameraShakeManager.triggerShakeAt(msg.intensity, msg.durationTicks, msg.origin, msg.maxRadius);
            } else {
                CameraShakeManager.triggerShake(msg.intensity, msg.durationTicks);
            }
        });
    }

    public static void handleFlashEffect(final ClientFlashEffectPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> FlashOverlayManager.triggerFlash(msg.intensity(), msg.durationTicks()));
    }

    public static void handleJutsuStatsSync(final ClientJutsuStatsSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> JutsuDataManager.applySynced(msg.stats()));
    }

    public static void handleMissionsSync(final ClientMissionsSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> MissionDataManager.applySynced(msg.missions()));
    }

    public static void handleOpenBingoBook(final ClientOpenBingoBookPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> Minecraft.getInstance().gui.setScreen(new BingoBookScreen(msg.targets())));
    }

    public static void handleNinjaDataSync(final ClientNinjaDataSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                msg.applyTo(player.getData(NinjaCapabilityHandler.NINJA_DATA));
            }
        });
    }

    public static void handleNinjaPublicSync(final ClientNinjaPublicSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            Entity entity = level.getEntity(msg.entityId());
            if (entity instanceof Player targetPlayer) {
                msg.applyTo(targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA));
            }
        });
    }

    public static void handlePlayerVelocity(final ClientPlayerVelocityPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                msg.applyTo(player);
            }
        });
    }

    public static void handleSquadSync(final ClientSquadSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> ClientSquadState.update(
                msg.inSquad(),
                msg.squadId(),
                msg.squadName(),
                msg.leaderId(),
                msg.friendlyFire(),
                msg.sharedMissionId(),
                msg.members()
        ));
    }

    public static void handleWarning(final ClientWarningPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!com.hamzazengin.shinobi.network.NotificationThrottle.shouldDisplayOnClient(
                    msg.category(), com.hamzazengin.shinobi.config.ShinobiConfig.messageVerbosity)) {
                return;
            }
            com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.show(
                    msg.resolveComponent(), msg.colorArgb());
        });
    }

    public static void handleElementalCombo(final ClientElementalComboPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> com.hamzazengin.shinobi.client.gui.ElementalComboHud.show(
                msg.comboTypeId(), msg.bonusXpAwarded(), msg.masteryGain()));
    }

    public static void handleVillageReputationSync(final ClientVillageReputationSyncPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> com.hamzazengin.shinobi.client.ClientVillageReputationState.applySync(msg.copyScores()));
    }

    public static void handleVillageEntry(final ClientVillageEntryPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> com.hamzazengin.shinobi.client.gui.VillageEntryBannerHud.show(
                msg.villageId(), msg.score()));
    }

    public static void handleOpenSenseiScreen(final ClientOpenSenseiScreenPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> com.hamzazengin.shinobi.client.gui.ClientScreenBridge.openOrUpdateSenseiScreen(msg));
    }
}
