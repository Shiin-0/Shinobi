package com.hamzazengin.shinobi.util;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ShinobiSummonEntity;
import com.hamzazengin.shinobi.entity.item.PaperBombEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuProjectile;
import com.hamzazengin.shinobi.entity.projectile.ExplosiveKunaiEntity;
import com.hamzazengin.shinobi.gamerules.ShinobiGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Centralized world protection helper for all block-breaking, burning, placement, or block-transforming
 * mechanics in the mod.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class WorldProtectionHelper {

    private WorldProtectionHelper() {
    }

    /**
     * Checks whether a block at {@code pos} in {@code level} may be modified (broken/replaced) by {@code source}.
     *
     * <ol>
     *     <li>Ensures server-side execution and valid, loaded world bounds.</li>
     *     <li>Checks the {@code shinobi:naruto_jutsu_griefing} GameRule and {@link ShinobiConfig#jutsuWorldDamage}.</li>
     *     <li>Resolves indirect player/mob ownership for projectiles, clones, summons, and paper bombs.</li>
     *     <li>Checks {@link EventHooks#canEntityGrief} for non-player controllers, and tests
     *     {@link ServerLevel#mayInteract} plus {@link BreakBlockEvent} when controlled by a player.</li>
     * </ol>
     *
     * @param level  Target level
     * @param pos    Target block position
     * @param source Entity causing the modification (nullable for environmental effects)
     * @return {@code true} if the block modification is permitted
     */
    public static boolean canModifyBlock(Level level, BlockPos pos, @Nullable Entity source) {
        if (!(level instanceof ServerLevel serverLevel)
                || pos == null
                || !serverLevel.isInWorldBounds(pos)
                || !serverLevel.isLoaded(pos)) {
            return false;
        }

        if (!isJutsuGriefingRuleEnabled(serverLevel) || !ShinobiConfig.jutsuWorldDamage) {
            return false;
        }
        if (com.hamzazengin.shinobi.endgame.ValleyArenaManager.isProtectedArenaPos(serverLevel, pos)) {
            return false;
        }

        Entity controller = resolveControllingEntity(serverLevel, source);
        if (source != null && controller == null) {
            // Owned entity whose owner is offline/in another dimension must not bypass claim protection.
            return false;
        }

        if (controller instanceof com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity
                || controller instanceof com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity
                || com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseRaider(controller)
                || com.hamzazengin.shinobi.bingo.BingoHuntManager.isBingoTarget(controller)) {
            return false;
        }

        if (controller != null && !(controller instanceof ServerPlayer) && !EventHooks.canEntityGrief(serverLevel, controller)) {
            return false;
        }

        if (controller instanceof ServerPlayer serverPlayer) {
            if (!serverLevel.mayInteract(serverPlayer, pos)) {
                return false;
            }
            BlockState currentState = serverLevel.getBlockState(pos);
            BreakBlockEvent event = new BreakBlockEvent(serverLevel, pos, currentState, serverPlayer);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks whether {@code placedState} may be placed at {@code pos} in {@code level} by {@code source}.
     *
     * <ol>
     *     <li>Ensures server-side execution, non-null arguments, and valid loaded world bounds.</li>
     *     <li>Checks the {@code shinobi:naruto_jutsu_griefing} GameRule and {@link ShinobiConfig#jutsuWorldDamage}.</li>
     *     <li>Resolves indirect player/mob ownership and checks {@link EventHooks#canEntityGrief} for non-player entities.</li>
     *     <li>Tests {@link ServerLevel#mayInteract} and posts {@link BlockEvent.EntityPlaceEvent} exposing {@code placedState}
     *     via {@link BlockEvent.EntityPlaceEvent#getPlacedBlock()} and {@link BlockEvent#getState()} for player-owned actions.</li>
     * </ol>
     *
     * @param level       Target level
     * @param pos         Target placement position
     * @param placedState BlockState intended to be placed
     * @param source      Entity causing the placement (nullable for environmental effects)
     * @return {@code true} if the block placement is permitted
     */
    public static boolean canPlaceBlock(Level level, BlockPos pos, BlockState placedState, @Nullable Entity source) {
        if (!(level instanceof ServerLevel serverLevel)
                || pos == null
                || placedState == null
                || !serverLevel.isInWorldBounds(pos)
                || !serverLevel.isLoaded(pos)) {
            return false;
        }

        if (!isJutsuGriefingRuleEnabled(serverLevel) || !ShinobiConfig.jutsuWorldDamage) {
            return false;
        }
        if (com.hamzazengin.shinobi.endgame.ValleyArenaManager.isProtectedArenaPos(serverLevel, pos)) {
            return false;
        }

        Entity controller = resolveControllingEntity(serverLevel, source);
        if (source != null && controller == null) {
            return false;
        }

        if (controller instanceof com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity
                || controller instanceof com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity
                || com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseRaider(controller)
                || com.hamzazengin.shinobi.bingo.BingoHuntManager.isBingoTarget(controller)) {
            return false;
        }

        if (controller != null && !(controller instanceof ServerPlayer) && !EventHooks.canEntityGrief(serverLevel, controller)) {
            return false;
        }

        if (controller instanceof ServerPlayer serverPlayer) {
            if (!serverLevel.mayInteract(serverPlayer, pos)) {
                return false;
            }
            BlockSnapshot snapshot = BlockSnapshot.create(serverLevel.dimension(), serverLevel, pos);
            BlockPos belowPos = pos.below();
            BlockState placedAgainst = (serverLevel.isInWorldBounds(belowPos) && serverLevel.isLoaded(belowPos))
                    ? serverLevel.getBlockState(belowPos)
                    : Blocks.AIR.defaultBlockState();
            BlockEvent.EntityPlaceEvent event = new PrePlaceBlockEvent(snapshot, placedAgainst, serverPlayer, placedState);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Pre-placement {@link BlockEvent.EntityPlaceEvent} specialization that exposes the intended
     * {@code placedState} via {@link #getPlacedBlock()} and {@link #getState()} before mutating the world,
     * while preserving the pre-placement {@link BlockSnapshot} of the replaced block.
     */
    private static final class PrePlaceBlockEvent extends BlockEvent.EntityPlaceEvent {
        private final BlockState intendedPlacedState;

        private PrePlaceBlockEvent(BlockSnapshot blockSnapshot, BlockState placedAgainst,
                                   @Nullable Entity entity, BlockState intendedPlacedState) {
            super(blockSnapshot, placedAgainst, entity);
            this.intendedPlacedState = intendedPlacedState;
        }

        @Override
        public BlockState getPlacedBlock() {
            return this.intendedPlacedState;
        }

        @Override
        public BlockState getState() {
            return this.intendedPlacedState;
        }
    }

    /**
     * Resolves the {@link Level.ExplosionInteraction} for an explosion at {@code pos},
     * honoring both {@code configEnabled} and {@link #canModifyBlock(Level, BlockPos, Entity)}.
     */
    public static Level.ExplosionInteraction getExplosionInteraction(Level level, BlockPos pos, @Nullable Entity source, boolean configEnabled) {
        if (!configEnabled) {
            return Level.ExplosionInteraction.NONE;
        }
        return canModifyBlock(level, pos, source) ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE;
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        Explosion explosion = event.getExplosion();
        Entity direct = explosion.getDirectSourceEntity();
        if (!(direct instanceof PaperBombEntity)
                && !(direct instanceof ExplosiveKunaiEntity)
                && !(direct instanceof JutsuProjectile)) {
            return;
        }
        Entity source = explosion.getIndirectSourceEntity();
        if (source == null) {
            source = direct;
        }
        final Entity finalSource = source;
        event.getAffectedBlocks().removeIf(pos -> !canModifyBlock(serverLevel, pos, finalSource));
    }

    @Nullable
    public static Entity resolveControllingEntity(ServerLevel serverLevel, @Nullable Entity source) {
        Entity current = source;
        for (int depth = 0; depth < 4 && current != null; depth++) {
            if (current instanceof ServerPlayer) {
                return current;
            }
            if (current instanceof ShadowCloneEntity clone) {
                UUID rootUuid = ShadowCloneEntity.resolveRootOwnerUUID(clone);
                if (rootUuid == null) {
                    return current;
                }
                ServerPlayer ownerPlayer = serverLevel.getServer().getPlayerList().getPlayer(rootUuid);
                return ownerPlayer != null ? ownerPlayer : serverLevel.getEntity(rootUuid);
            }
            if (current instanceof ShinobiSummonEntity summon) {
                UUID ownerUuid = summon.getOwnerUUID();
                if (ownerUuid == null) {
                    return current;
                }
                ServerPlayer ownerPlayer = serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
                return ownerPlayer != null ? ownerPlayer : serverLevel.getEntity(ownerUuid);
            }
            if (current instanceof TraceableEntity traceable) {
                Entity owner = traceable.getOwner();
                if (owner == null) {
                    if (current instanceof PaperBombEntity bomb && bomb.getOwnerUuid() != null) {
                        return serverLevel.getServer().getPlayerList().getPlayer(bomb.getOwnerUuid());
                    }
                    return null;
                }
                current = owner;
                continue;
            }
            return current;
        }
        return current;
    }

    private static boolean isJutsuGriefingRuleEnabled(ServerLevel serverLevel) {
        return serverLevel.getGameRules().get(ShinobiGameRules.NARUTO_JUTSU_GRIEFING.get());
    }
}
