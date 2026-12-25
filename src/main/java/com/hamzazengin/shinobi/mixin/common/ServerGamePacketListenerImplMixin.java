package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minimal, server-authoritative anti-kick guard for Shinobi movement abilities
 * (Suimen Hoko water walking, Ki Nobori wall walking, Double Jump, and Kawarimi teleport).
 * Relies solely on vanilla public members ({@link ServerGamePacketListenerImpl#player} and
 * {@link ServerGamePacketListenerImpl#resetFlyingTicks()}) with zero private vanilla field shadows.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    /** Public vanilla player reference bound to this packet listener. */
    @Shadow
    public ServerPlayer player;

    /** Public vanilla API that resets above-ground floating tick counters safely. */
    @Shadow
    public abstract void resetFlyingTicks();

    /**
     * Protects Suimen Hoko (water surface walking), Ki Nobori (wall climbing), and post-Kawarimi
     * safe-surface landings from triggering false "standing on air" block-resync warnings.
     */
    @Inject(method = "forceSendPlayerSupportBlocks", at = @At("HEAD"), cancellable = true)
    private void shinobi$preventFalseStandingOnAir(CallbackInfo ci) {
        if (this.player == null) {
            return;
        }
        // 1. Server-authoritative water surface or wall walking forgiveness
        if (WaterWalkAbility.hasServerAuthoritativeWaterWalkForgiveness(this.player)
                || WaterWalkAbility.hasServerAuthoritativeWallWalkForgiveness(this.player)) {
            ci.cancel();
            return;
        }

        // 2. Post-Kawarimi teleport grace: only when player actually has solid support directly underneath
        long gameTime = this.player.level().getGameTime();
        if (!KawarimiJutsuAbility.hasAntiKickGrace(this.player.getUUID(), gameTime)) {
            return;
        }
        Level level = this.player.level();
        AABB box = this.player.getBoundingBox();
        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);
        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);
        int checkY = (int) Math.floor(box.minY - 0.05D);
        if (!level.isInWorldBounds(new BlockPos(minX, checkY, minZ))) {
            return;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                pos.set(x, checkY, z);
                if (!level.isLoaded(pos)) {
                    continue;
                }
                var shape = level.getBlockState(pos).getCollisionShape(level, pos);
                if (!shape.isEmpty() && (checkY + shape.max(net.minecraft.core.Direction.Axis.Y)) >= box.minY - 0.06D) {
                    ci.cancel();
                    return;
                }
            }
        }
    }

    /**
     * Protects active wall-walking, water-walking, Double Jump grace, and Kawarimi grace from
     * incrementing vanilla's floating kick counter during server tick evaluation.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void shinobi$resetFloatingBeforeTick(CallbackInfo ci) {
        shinobi$resetAuthorizedFloatingTicks();
    }

    /**
     * Protects active movement abilities immediately after processing client movement packets.
     */
    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void shinobi$resetFloatingAfterMove(CallbackInfo ci) {
        shinobi$resetAuthorizedFloatingTicks();
    }

    @Unique
    private void shinobi$resetAuthorizedFloatingTicks() {
        if (this.player == null) {
            return;
        }
        long gameTime = this.player.level().getGameTime();
        boolean authorizedWallWalk = WaterWalkAbility.hasServerAuthoritativeWallWalkForgiveness(this.player);
        boolean authorizedWaterWalk = WaterWalkAbility.hasServerAuthoritativeWaterWalkForgiveness(this.player);
        boolean doubleJumpGrace = DoubleJumpHelper.hasAntiKickGrace(this.player.getUUID(), gameTime);
        boolean kawarimiGrace = KawarimiJutsuAbility.hasAntiKickGrace(this.player.getUUID(), gameTime);
        if (authorizedWallWalk || authorizedWaterWalk || doubleJumpGrace || kawarimiGrace) {
            this.resetFlyingTicks();
        }
    }
}
