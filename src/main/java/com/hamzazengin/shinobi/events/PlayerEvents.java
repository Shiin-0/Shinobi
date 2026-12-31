package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

/**
 * Central server-side player event router delegating equipment passives, world-tick tasks,
 * and combat mechanics to {@link PlayerEquipmentBonusHandler}, {@link PlayerWorldTickHandler},
 * and {@link PlayerCombatEventHandler}. Preserves all public static helpers and lifecycle hooks.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class PlayerEvents {

    public static final float SAGE_CLOAK_DAMAGE_MULTIPLIER = 1.12F;

    public static final Identifier ARMOR_AGILITY_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armor_movement_agility");
    public static final Identifier ARMOR_STEALTH_AGILITY_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armor_stealth_agility");
    public static final Identifier RANK_MOVEMENT_SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_movement_speed");
    public static final Identifier RANK_JUMP_STRENGTH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_jump_strength");
    public static final Identifier RANK_SAFE_FALL_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_safe_fall_distance");

    public static final Identifier HYUGA_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
    public static final float HYUGA_UNARMED_DAMAGE_BONUS = 2.0F;
    public static final float HYUGA_GENTLE_FIST_JUTSU_MULTIPLIER = 1.10F;
    public static final float HYUGA_CHAKRA_DRAIN_AMOUNT = 6.0F;
    public static final int HYUGA_CHAKRA_DRAIN_COOLDOWN_TICKS = 40;

    public static final int MAX_COOLDOWN_ENTRIES = 2048;

    // --- Public Delegating Helpers ---

    public static void recordDojutsuCooldown(Map<UUID, Long> map, UUID playerId, long currentTick) {
        PlayerCombatEventHandler.recordDojutsuCooldown(map, playerId, currentTick);
    }

    public static boolean isDojutsuCooldownReady(Map<UUID, Long> map, UUID playerId, long currentTick, int cooldownTicks) {
        return PlayerCombatEventHandler.isDojutsuCooldownReady(map, playerId, currentTick, cooldownTicks);
    }

    public static boolean isKageHat(@Nullable Item item) {
        return PlayerEquipmentBonusHandler.isKageHat(item);
    }

    public static boolean isJoninVest(@Nullable Item item) {
        return PlayerEquipmentBonusHandler.isJoninVest(item);
    }

    public static ChakraElement getKageHatElement(@Nullable Item item) {
        return PlayerEquipmentBonusHandler.getKageHatElement(item);
    }

    public static float applySageCloakDamageMultiplier(float amount, boolean wearingSageCloak) {
        return PlayerCombatEventHandler.applySageCloakDamageMultiplier(amount, wearingSageCloak);
    }

    public static float applyWarringStatesReduction(float amount, boolean wearingWarringStatesArmor,
                                                    boolean isJutsuOrExplosion) {
        return PlayerCombatEventHandler.applyWarringStatesReduction(amount, wearingWarringStatesArmor, isJutsuOrExplosion);
    }

    public static float applyDeclarativeJutsuDamageReduction(float amount, float reduction) {
        return PlayerCombatEventHandler.applyDeclarativeJutsuDamageReduction(amount, reduction);
    }

    public static float applyAnbuStealthSynergyDamage(float amount, boolean hasSynergy) {
        return PlayerCombatEventHandler.applyAnbuStealthSynergyDamage(amount, hasSynergy);
    }

    public static float applyKnockbackResistance(float strength, float bonus) {
        return PlayerEquipmentBonusHandler.applyKnockbackResistance(strength, bonus);
    }

    public static double applyArmorFallReduction(double distance, float reduction) {
        return PlayerEquipmentBonusHandler.applyArmorFallReduction(distance, reduction);
    }

    public static double computeArmorMovementAttributeDelta(float movementSpeedBonus, float stealthSpeedBonus,
                                                            boolean isCrouching) {
        return PlayerEquipmentBonusHandler.computeArmorMovementAttributeDelta(
                movementSpeedBonus, stealthSpeedBonus, isCrouching);
    }

    public static boolean isCompletelyUnarmored(@Nullable Player player) {
        return PlayerEquipmentBonusHandler.isCompletelyUnarmored(player);
    }

    public static float applyRankUnarmedDamageBonus(float baseDamage, @Nullable NinjaRank rank,
                                                    boolean isMainHandEmpty, boolean isDirectMelee) {
        return PlayerCombatEventHandler.applyRankUnarmedDamageBonus(baseDamage, rank, isMainHandEmpty, isDirectMelee);
    }

    public static float applyRankUnarmoredDamageReduction(float amount, @Nullable NinjaRank rank,
                                                          boolean completelyUnarmored,
                                                          boolean bypassesInvulnerability) {
        return PlayerCombatEventHandler.applyRankUnarmoredDamageReduction(
                amount, rank, completelyUnarmored, bypassesInvulnerability);
    }

    public static double applyRankFallDistanceReduction(double distance, @Nullable NinjaRank rank) {
        return PlayerEquipmentBonusHandler.applyRankFallDistanceReduction(distance, rank);
    }

    public static float applyVillageArmorDamageReduction(float amount, @Nullable ChakraElement hatAffinity,
                                                         boolean isSandVest, boolean isCloudVest, boolean isRockVest,
                                                         boolean isFire, boolean isLightning,
                                                         boolean isExplosion, boolean isProjectile) {
        return PlayerCombatEventHandler.applyVillageArmorDamageReduction(
                amount, hatAffinity, isSandVest, isCloudVest, isRockVest,
                isFire, isLightning, isExplosion, isProjectile);
    }

    public static boolean isWarringStatesReducedDamage(@Nullable DamageSource source) {
        return PlayerCombatEventHandler.isWarringStatesReducedDamage(source);
    }

    public static boolean isKaguyaDamageBoosted(@Nullable Identifier clan, boolean isDirectMelee,
                                                @Nullable String activeJutsuId) {
        return PlayerCombatEventHandler.isKaguyaDamageBoosted(clan, isDirectMelee, activeJutsuId);
    }

    public static float applyHyugaGentleFistJutsuBonus(float baseDamage, @Nullable Identifier clan) {
        return PlayerCombatEventHandler.applyHyugaGentleFistJutsuBonus(baseDamage, clan);
    }

    public static float applyHyugaUnarmedDamageBonus(float baseDamage, @Nullable Identifier clan,
                                                     boolean isMainHandEmpty, boolean isDirectMelee) {
        return PlayerCombatEventHandler.applyHyugaUnarmedDamageBonus(
                baseDamage, clan, isMainHandEmpty, isDirectMelee);
    }

    /**
     * Attempts a cooldown-gated Gentle Fist chakra drain on a non-ally, non-creative/spectator target.
     * Returns the amount of chakra actually drained (always {@code >= 0}).
     */
    public static float tryApplyHyugaChakraDrain(@Nullable UUID attackerId,
                                                 @Nullable INinjaData victimData,
                                                 boolean victimCreativeOrSpectator,
                                                 long currentTick) {
        return PlayerCombatEventHandler.tryApplyHyugaChakraDrain(
                attackerId, victimData, victimCreativeOrSpectator, currentTick);
    }

    @Nullable
    public static String markStructureVisited(@Nullable String existingVisited, @Nullable ChunkPos chunkPos) {
        return PlayerWorldTickHandler.markStructureVisited(existingVisited, chunkPos);
    }

    @Nullable
    public static String markStructureVisited(@Nullable String existingVisited, long chunkKey) {
        return PlayerWorldTickHandler.markStructureVisited(existingVisited, chunkKey);
    }

    static float applyAttackerSageModeBonus(Player attacker, float amount) {
        if (com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(attacker)) {
            return com.hamzazengin.shinobi.capabilities.SageModeHelper.applySageModeDamageMultiplier(amount, attacker);
        }
        return amount;
    }

    // --- Event Subscribers ---

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer) || player.level().isClientSide()) {
            return;
        }
        ServerLevel serverLevel = serverPlayer.level();
        NinjaData data = serverPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
        long gameTime = serverLevel.getGameTime();

        PlayerEquipmentBonusHandler.syncMovementAttributes(serverPlayer, data, gameTime);
        PlayerWorldTickHandler.syncHandJutsuLight(serverLevel, serverPlayer, data);
        if (serverPlayer.onGround()) {
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(serverPlayer.getUUID());
        }
        if (serverPlayer.onGround()
                || com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.isStandingOnWaterSurface(serverPlayer)
                || com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.canWallWalk(serverPlayer)) {
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.resetAirJump(serverPlayer.getUUID());
        }

        long staggeredTime = gameTime + Math.abs(serverPlayer.getId());
        if (staggeredTime % 100L == 0L) {
            PlayerWorldTickHandler.checkStructureVisitMission(serverLevel, serverPlayer, data);
        }
        if (staggeredTime % 600L == 0L) {
            PlayerWorldTickHandler.trySpawnNighttimeShinobiEncounter(serverLevel, serverPlayer, data);
        }

        com.hamzazengin.shinobi.capabilities.SageModeHelper.tickServer(serverPlayer);

        if (staggeredTime % 20L == 0L) {
            PlayerEquipmentBonusHandler.applyVillageAndKageAuras(serverLevel, serverPlayer);
            com.hamzazengin.shinobi.village.VillageReputationService.tickVillageEntry(serverPlayer);
        }
        if (staggeredTime % 2400L == 0L) {
            com.hamzazengin.shinobi.village.VillagePopulationManager.tickMaintenance(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        PlayerCombatEventHandler.handleLivingHurt(event);
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        PlayerEquipmentBonusHandler.handleLivingKnockBack(event);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        PlayerCombatEventHandler.handleLivingDeath(event);
    }

    @SubscribeEvent
    public static void livingFall(LivingFallEvent event) {
        PlayerEquipmentBonusHandler.handleLivingFall(event);
    }

    @SubscribeEvent
    public static void onLeftClickBlockServer(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player == null || event.getLevel().isClientSide()) {
            return;
        }
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (data != null && data.getActiveHandJutsuTicks() > 0
                && data.getActiveHandJutsu() != null && !data.getActiveHandJutsu().isEmpty()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        PlayerCombatEventHandler.handleAttackEntity(event);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        PlayerEquipmentBonusHandler.clearPlayerMovementCache(id);
        PlayerCombatEventHandler.clearPlayerCooldowns(id);
        ElementalComboRewards.clearPlayer(id);
        com.hamzazengin.shinobi.village.VillageReputationService.clearPlayer(id);
        com.hamzazengin.shinobi.entity.SummonSynergyHelper.clearPlayer(id);
        HiraishinMarkerTracker.clearMarker(id);
        com.hamzazengin.shinobi.abilities.utility.DodgeHelper.clearPlayerState(id);
        com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(id);
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(id);
        com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(id);
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearOwnerClones(id, true);
        com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem.clearPlayerCooldown(id);
        com.hamzazengin.shinobi.network.NotificationThrottle.clearPlayer(id);
        if (player instanceof ServerPlayer serverPlayer) {
            com.hamzazengin.shinobi.village.VillageDefenseManager.onPlayerLoggedOut(serverPlayer);
            com.hamzazengin.shinobi.bingo.BingoHuntManager.onPlayerLoggedOut(serverPlayer);
        }
        if (player.level() instanceof ServerLevel sl) {
            JutsuLightManager.removeLight(sl, id);
        }
    }

    public static void clearAllPlayerCaches() {
        PlayerEquipmentBonusHandler.clearAllMovementCaches();
        PlayerCombatEventHandler.clearAllCooldowns();
        ElementalComboRewards.clearAll();
        com.hamzazengin.shinobi.village.VillageReputationService.clearAll();
        com.hamzazengin.shinobi.village.VillageDefenseManager.clearAll();
        com.hamzazengin.shinobi.bingo.BingoHuntManager.clearAll();
        com.hamzazengin.shinobi.endgame.ValleyArenaManager.clearAll();
        RankExamDuelManager.clearAll();
        com.hamzazengin.shinobi.entity.SummonSynergyHelper.clearAll();
        com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearAllState();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllState();
        com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearAllGrace();
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearAll();
        com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler.clearAll();
        com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem.clearCooldowns();
        com.hamzazengin.shinobi.network.NotificationThrottle.clearAll();
    }
}
