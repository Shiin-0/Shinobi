package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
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
 * Client-to-server packet for accepting, claiming rewards for, or abandoning Shinobi Missions.
 */
public class ServerMissionActionPacket implements CustomPacketPayload {

    public static final String MISSION_COOLDOWNS_TAG = "shinobi_mission_cooldowns";

    public static final CustomPacketPayload.Type<ServerMissionActionPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_mission_action"));

    public static final StreamCodec<FriendlyByteBuf, ServerMissionActionPacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerMissionActionPacket::encode, ServerMissionActionPacket::decode);

    public enum Action {
        ACCEPT_MISSION,
        CLAIM_REWARD,
        ABANDON_MISSION
    }

    private final Action action;
    private final String missionId;

    public ServerMissionActionPacket(Action action, String missionId) {
        this.action = action;
        this.missionId = missionId != null ? missionId : "";
    }

    public Action action() {
        return this.action;
    }

    public String missionId() {
        return this.missionId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerMissionActionPacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeEnum(msg.action);
        outBuffer.writeUtf(msg.missionId, 64);
    }

    public static ServerMissionActionPacket decode(FriendlyByteBuf inBuffer) {
        Action action = inBuffer.readEnum(Action.class);
        String missionId = inBuffer.readUtf(64);
        return new ServerMissionActionPacket(action, missionId);
    }

    public static void handle(final ServerMissionActionPacket msg, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerMissionActionPacket")) {
                return;
            }

            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            switch (msg.action) {
                case ACCEPT_MISSION -> {
                    MissionDefinition mission = MissionDataManager.get(msg.missionId);
                    if (mission == null) return;
                    if (!ninjaData.getActiveMissionId().isEmpty()) {
                        player.sendSystemMessage(Component.translatable("naruto.mission.already_active")
                                .withStyle(ChatFormatting.RED));
                        return;
                    }
                    NinjaRank rank = NinjaRank.fromString(ninjaData.getRank());
                    if (!mission.canAccept(rank)) {
                        player.sendSystemMessage(Component.translatable("naruto.mission.rank_too_low",
                                mission.requiredRank().getEnglishName()).withStyle(ChatFormatting.RED));
                        return;
                    }
                    CompoundTag cooldowns = player.getPersistentData().getCompoundOrEmpty(MISSION_COOLDOWNS_TAG);
                    long currentGameTime = player.level().getGameTime();
                    if (MissionLogic.isMissionOnCooldown(cooldowns, mission.id(), currentGameTime)) {
                        long remainingSeconds = MissionLogic.getRemainingCooldownSeconds(cooldowns, mission.id(), currentGameTime);
                        player.sendSystemMessage(Component.translatable("naruto.mission.on_cooldown", remainingSeconds)
                                .withStyle(ChatFormatting.RED));
                        return;
                    }
                    MissionLogic.acceptMission(ninjaData, mission);
                    com.hamzazengin.shinobi.village.VillageReputationService.onMissionAccepted(player);
                    player.sendSystemMessage(Component.translatable("naruto.mission.accepted",
                            mission.getTitleComponent().copy().withStyle(ChatFormatting.GOLD))
                            .withStyle(ChatFormatting.GREEN));
                    if (mission.targetType() == com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.DEFEND_VILLAGE) {
                        com.hamzazengin.shinobi.village.ShinobiVillage village =
                                com.hamzazengin.shinobi.village.VillageRegionHelper.findVillageAt(
                                        player.level(), player.blockPosition());
                        if (village != null) {
                            com.hamzazengin.shinobi.village.VillageDefenseManager.tryStartDefense(player, village);
                        }
                    }
                }
                case CLAIM_REWARD -> {
                    MissionDefinition active = MissionDataManager.get(ninjaData.getActiveMissionId());
                    if (active != null && MissionLogic.claimMissionReward(ninjaData, player)) {
                        CompoundTag persistentData = player.getPersistentData();
                        CompoundTag cooldowns = persistentData.getCompoundOrEmpty(MISSION_COOLDOWNS_TAG);
                        MissionLogic.recordMissionCooldown(cooldowns, active, player.level().getGameTime());
                        persistentData.put(MISSION_COOLDOWNS_TAG, cooldowns);
                        com.hamzazengin.shinobi.village.VillageReputationService.onMissionCompleted(player, active.rankLabel());
                        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                                SoundSource.PLAYERS, 1.0f, 1.2f);
                        player.sendSystemMessage(Component.translatable("naruto.mission.reward_claimed",
                                active.getTitleComponent().copy().withStyle(ChatFormatting.GOLD),
                                active.rewardXp()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                    }
                }
                case ABANDON_MISSION -> {
                    if (!ninjaData.getActiveMissionId().isEmpty()) {
                        ninjaData.abandonMission();
                        com.hamzazengin.shinobi.village.VillageReputationService.onMissionAbandoned(player);
                        player.sendSystemMessage(Component.translatable("naruto.mission.abandoned")
                                .withStyle(ChatFormatting.YELLOW));
                    }
                }
            }
        });
    }
}
