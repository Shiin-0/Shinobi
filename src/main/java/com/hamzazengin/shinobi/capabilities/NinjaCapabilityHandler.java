package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.ChakraScalpelAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.sync.NinjaDataSyncManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Registers the {@code shinobi:ninja_data} NeoForge data attachment and handles
 * player tick, clone/death penalty, sync lifecycle, combat kill/mission progression,
 * and hand-jutsu melee strikes.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class NinjaCapabilityHandler {

    private static final Identifier EIGHT_GATES_DEATH_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates_death");

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ShinobiMod.MOD_ID);

    public static final Supplier<AttachmentType<NinjaData>> NINJA_DATA = ATTACHMENT_TYPES.register(
            "ninja_data",
            () -> AttachmentType.serializable(() -> new NinjaData(true))
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<com.hamzazengin.shinobi.util.PersistentLightData>> PERSISTENT_LIGHTS =
            ATTACHMENT_TYPES.register(
                    "persistent_lights",
                    () -> AttachmentType.serializable(com.hamzazengin.shinobi.util.PersistentLightData::new).build()
            );

    public static final Supplier<AttachmentType<com.hamzazengin.shinobi.block.weapons.PaperBombOwnerSavedData>> PAPER_BOMB_OWNERS =
            ATTACHMENT_TYPES.register(
                    "paper_bomb_owners",
                    () -> AttachmentType.serializable(com.hamzazengin.shinobi.block.weapons.PaperBombOwnerSavedData::new).build()
            );

    public static final Supplier<AttachmentType<com.hamzazengin.shinobi.village.VillageReputationData>> VILLAGE_REPUTATION =
            ATTACHMENT_TYPES.register(
                    "village_reputation",
                    () -> AttachmentType.serializable(com.hamzazengin.shinobi.village.VillageReputationData::new)
                            .copyOnDeath()
                            .build()
            );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }

    @SubscribeEvent
    public static void onPlayerUpdate(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        NinjaData data = player.getData(NINJA_DATA);
        boolean isClient = player.level().isClientSide();
        data.setCreativeMode(player.isCreative());

        if (!isClient) {
            if (player.isSprinting() && player.onGround()) {
                data.addStaminaExp(0.03f);
            }
            data.updateServerData(player);
        } else {
            data.updateClientData();
        }

        ToggleAbilityData toggleData = data.getToggleAbilityData();
        List<Identifier> snapshot = toggleData.getAbilitiesSnapshot();
        for (Identifier abilityId : snapshot) {
            Ability ability = ShinobiAbilities.getAbility(abilityId);
            if (ability == null) {
                continue;
            }
            if (!isClient) {
                if (ability.handleCost(player, data, 0)) {
                    int activeTicks = toggleData.incrementAbilityTicks(abilityId);
                    ability.performServer(player, data, activeTicks);
                } else {
                    toggleData.removeAbilityEnded(player, data, ability);
                }
            } else if (ability instanceof Ability.Toggled toggled) {
                toggled.performToggleClient(player, data);
            }
        }

        if (!isClient && player instanceof ServerPlayer serverPlayer) {
            NinjaDataSyncManager.flushDirty(serverPlayer, data);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void playerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player future = event.getEntity();
        if (original == null || future == null) {
            return;
        }
        NinjaData originalData = original.getData(NINJA_DATA);
        NinjaData futureData = future.getData(NINJA_DATA);

        if (event.isWasDeath()) {
            applyDeathPenalty(originalData, futureData);
            java.util.UUID playerId = future.getUUID();
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(playerId);
            com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(playerId);
        } else {
            futureData.getToggleAbilityData().copyFrom(originalData.getToggleAbilityData());
            futureData.setActiveJutsusFlag(
                    NinjaChannelAndEquipmentHelper.computeActiveJutsusFlag(futureData.getRawToggleAbilityData()));
        }

        net.minecraft.nbt.CompoundTag missionCooldowns = original.getPersistentData()
                .getCompoundOrEmpty(com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket.MISSION_COOLDOWNS_TAG);
        if (!missionCooldowns.isEmpty()) {
            future.getPersistentData().put(
                    com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket.MISSION_COOLDOWNS_TAG,
                    missionCooldowns.copy()
            );
        }
        long lastAmbushTick = original.getPersistentData()
                .getLongOr(com.hamzazengin.shinobi.events.DynamicAmbushHandler.LAST_AMBUSH_TICK_TAG, -1L);
        if (lastAmbushTick >= 0L) {
            future.getPersistentData().putLong(
                    com.hamzazengin.shinobi.events.DynamicAmbushHandler.LAST_AMBUSH_TICK_TAG,
                    lastAmbushTick
            );
        }
        net.minecraft.nbt.CompoundTag senseiTraining = original.getPersistentData()
                .getCompoundOrEmpty(com.hamzazengin.shinobi.village.SenseiTrainingHelper.TRAINING_TAG);
        if (!senseiTraining.isEmpty()) {
            future.getPersistentData().put(
                    com.hamzazengin.shinobi.village.SenseiTrainingHelper.TRAINING_TAG,
                    senseiTraining.copy()
            );
        }
    }

    public static void applyDeathPenalty(INinjaData original, INinjaData future) {
        if (original == null || future == null) {
            return;
        }
        boolean hasEighthGate = original.getToggleAbilityData() != null
                && original.getToggleAbilityData().hasToggleAbility(EIGHT_GATES_DEATH_ID);
        NinjaData.applyDeathPenalty(original, future, hasEighthGate);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            NinjaData data = serverPlayer.getData(NINJA_DATA);
            NinjaDataSyncManager.reconcileTransientStateOnLogin(serverPlayer, data);
            NinjaDataSyncManager.sendFullSync(serverPlayer);
            com.hamzazengin.shinobi.village.VillageReputationService.syncToPlayer(serverPlayer);
            if (!data.isOnboardingHintShown()) {
                data.setOnboardingHintShown(true);
                serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "shinobi.onboarding.first_join",
                        net.minecraft.network.chat.Component.keybind("key.shinobi.ninja_menu"),
                        net.minecraft.network.chat.Component.keybind("key.shinobi.guide")
                ).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            java.util.UUID playerId = serverPlayer.getUUID();
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(playerId);
            com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(playerId);
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(playerId);
            NinjaData data = serverPlayer.getData(NINJA_DATA);
            data.updateServerData(serverPlayer);
            NinjaDataSyncManager.sendFullSync(serverPlayer);
            com.hamzazengin.shinobi.village.VillageReputationService.syncToPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            java.util.UUID playerId = serverPlayer.getUUID();
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(playerId);
            com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(playerId);
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(playerId);
            NinjaDataSyncManager.sendFullSync(serverPlayer);
            com.hamzazengin.shinobi.village.VillageReputationService.syncToPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer targetPlayer
                && event.getEntity() instanceof ServerPlayer observerPlayer) {
            NinjaDataSyncManager.sendPublicSnapshotToObserver(targetPlayer, observerPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player != null) {
            java.util.UUID playerId = player.getUUID();
            ServerSecurityValidator.clearPlayer(playerId);
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(playerId);
            com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(playerId);
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(playerId);
            com.hamzazengin.shinobi.village.VillageReputationService.clearPlayer(playerId);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }

        if (victim instanceof Player deadPlayer) {
            java.util.UUID deadId = deadPlayer.getUUID();
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(deadId);
            com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(deadId);
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(deadId);
            NinjaData deadData = deadPlayer.getData(NINJA_DATA);
            if (deadData.getToggleAbilityData().hasToggleAbility(EIGHT_GATES_DEATH_ID)) {
                deadData.setShimonPenaltyActive(true);
            }
            deadData.setCurrentlyChanneledAbility(deadPlayer, null);
            deadData.getToggleAbilityData().clearActiveTicks();
        }

        Entity killerEntity = event.getSource().getEntity();
        ServerPlayer killerPlayer = resolveKillerPlayer(victim, killerEntity);
        if (killerPlayer == null || killerPlayer == victim) {
            return;
        }

        NinjaData killerData = killerPlayer.getData(NINJA_DATA);
        Class<?> victimClass = victim.getClass();

        if (victim instanceof Enemy) {
            killerData.addEnemyDefeated();
        }
        if (victim instanceof RogueNinjaEntity) {
            killerData.addRogueNinjaDefeated();
        }
        if (victim instanceof AkatsukiNinjaEntity) {
            killerData.addAkatsukiNinjaDefeated();
        }
        if (isBossStatEntityClass(victimClass)) {
            killerData.addBossDefeated();
        }

        updateKillMissionProgress(killerPlayer, killerData, victim, victimClass);
        com.hamzazengin.shinobi.village.VillageReputationService.onEntityKilled(killerPlayer, victim);
    }

    @Nullable
    private static ServerPlayer resolveKillerPlayer(LivingEntity victim, @Nullable Entity killerEntity) {
        if (killerEntity instanceof ServerPlayer directPlayer) {
            return directPlayer;
        }
        UUID rootOwnerUuid = ShadowCloneEntity.resolveRootOwnerUUID(killerEntity);
        if (rootOwnerUuid == null) {
            return null;
        }
        MinecraftServer server = victim.level().getServer();
        if (server == null) {
            return null;
        }
        return server.getPlayerList().getPlayer(rootOwnerUuid);
    }

    private static void updateKillMissionProgress(ServerPlayer player, NinjaData data,
                                                  LivingEntity victim, Class<?> victimClass) {
        if (NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        MissionDefinition mission = MissionDataManager.get(data.getActiveMissionId());
        if (mission == null) {
            return;
        }

        boolean matches = switch (mission.targetType()) {
            case KILL_ENEMY -> victim instanceof Enemy;
            case KILL_ROGUE -> victim instanceof RogueNinjaEntity;
            case KILL_AKATSUKI -> victim instanceof AkatsukiNinjaEntity;
            case KILL_BINGO_TARGET -> victim instanceof RogueNinjaEntity rogue && rogue.isBingoTarget();
            case DEFEAT_BOSS -> grantsDeathEventBossMissionCredit(victimClass);
            case DEFEAT_CHAMPION -> victim instanceof ChuninChampionEntity;
            default -> false;
        };

        if (matches) {
            if (data.incrementMissionProgress(1)) {
                player.sendSystemMessage(Component.translatable("naruto.mission.completed", mission.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
            com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateMissionProgress(player, mission.id(), 1);
        }
    }

    public static boolean isBossStatEntityClass(@Nullable Class<?> entityClass) {
        if (entityClass == null) {
            return false;
        }
        return ChuninChampionEntity.class.isAssignableFrom(entityClass)
                || SageTrialBossEntity.class.isAssignableFrom(entityClass)
                || UchihaGuardianBossEntity.class.isAssignableFrom(entityClass);
    }

    public static boolean grantsDeathEventBossMissionCredit(@Nullable Class<?> entityClass) {
        if (entityClass == null) {
            return false;
        }
        return AkatsukiNinjaEntity.class.isAssignableFrom(entityClass)
                || ChuninChampionEntity.class.isAssignableFrom(entityClass);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        NinjaData data = player.getData(NINJA_DATA);
        if (data.getActiveHandJutsuTicks() <= 0) {
            return;
        }
        String activeHand = data.getActiveHandJutsu();
        switch (activeHand) {
            case "rasengan" -> {
                RasenganAbility.executeStrike(player, data, target);
                event.setCanceled(true);
            }
            case "chidori" -> {
                ChidoriAbility.executeStrike(player, data, target);
                event.setCanceled(true);
            }
            case "chakra_scalpel" -> {
                ChakraScalpelAbility.executeStrike(player, data, target);
                event.setCanceled(true);
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void playerSize(EntityEvent.Size event) {
        // Reserved hook for future entity dimension adjustments.
    }
}
