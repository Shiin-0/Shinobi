package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.mob.ChakraWolfEntity;
import com.hamzazengin.shinobi.events.PvpDuelManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Blocks friendly-fire damage and summon/clone targeting between squad mates
 * unless friendly fire is enabled on the squad or the players are in an active PvP duel.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class SquadFriendlyFireHandler {

    private SquadFriendlyFireHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event == null || event.isCanceled() || event.getEntity().level().isClientSide()) {
            return;
        }
        UUID victimOwner = resolveOwnerPlayerUuid(event.getEntity());
        if (victimOwner == null) {
            return;
        }
        UUID attackerOwner = resolveOwnerPlayerUuid(event.getSource().getEntity());
        if (attackerOwner == null) {
            attackerOwner = resolveOwnerPlayerUuid(event.getSource().getDirectEntity());
        }
        if (shouldCancelDamage(attackerOwner, victimOwner)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event == null || event.getNewAboutToBeSetTarget() == null || event.getEntity().level().isClientSide()) {
            return;
        }
        UUID attackerOwner = resolveOwnerPlayerUuid(event.getEntity());
        UUID targetOwner = resolveOwnerPlayerUuid(event.getNewAboutToBeSetTarget());
        if (shouldCancelDamage(attackerOwner, targetOwner)) {
            event.setCanceled(true);
        }
    }

    /**
     * Pure decision helper for friendly-fire cancellation.
     */
    public static boolean shouldCancelDamage(@Nullable UUID attackerOwnerId, @Nullable UUID victimOwnerId) {
        if (attackerOwnerId == null || victimOwnerId == null || attackerOwnerId.equals(victimOwnerId)) {
            return false;
        }
        if (PvpDuelManager.areInActiveDuel(attackerOwnerId, victimOwnerId)) {
            return false;
        }
        return SquadManager.isFriendlyFireBlocked(attackerOwnerId, victimOwnerId);
    }

    @Nullable
    public static UUID resolveOwnerPlayerUuid(@Nullable Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof Player player) {
            return player.getUUID();
        }
        if (entity instanceof Projectile projectile) {
            return resolveOwnerPlayerUuid(projectile.getOwner());
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
            return ownable.getOwnerReference().getUUID();
        }
        return com.hamzazengin.shinobi.entity.ShadowCloneEntity.resolveRootOwnerUUID(entity);
    }
}
