package com.hamzazengin.shinobi.mixin.common;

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

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @Shadow
    private int lastSupportedBlocksSend;

    @Shadow
    private int tickCount;

    @Shadow
    private boolean clientIsFloating;

    @Shadow
    private int aboveGroundTickCount;

    @Inject(method = "forceSendPlayerSupportBlocks", at = @At("HEAD"), cancellable = true)
    private void shinobi$preventFalseStandingOnAir(CallbackInfo ci) {
        if (this.player == null) {
            return;
        }
        // 1. Player is standing on water or wall-walking with active Suimen Hoko / Ki Nobori
        boolean hasWaterWalk = WaterWalkAbility.hasActiveWaterWalk(this.player);
        if (hasWaterWalk && (WaterWalkAbility.isStandingOnWaterSurface(this.player)
                || WaterWalkAbility.canWallWalk(this.player))) {
            this.lastSupportedBlocksSend = this.tickCount;
            ci.cancel();
            return;
        }

        // 2. Player actually has solid support blocks directly underneath (e.g. immediately after Kawarimi teleport)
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
                    this.lastSupportedBlocksSend = this.tickCount;
                    ci.cancel();
                    return;
                }
            }
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void shinobi$resetFloatingBeforeTick(CallbackInfo ci) {
        shinobi$resetWallWalkFloatingState();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void shinobi$resetFloatingAfterMove(CallbackInfo ci) {
        shinobi$resetWallWalkFloatingState();
    }

    @Unique
    private void shinobi$resetWallWalkFloatingState() {
        if (this.player == null) {
            return;
        }
        boolean wallWalking = WaterWalkAbility.hasActiveWaterWalk(this.player)
                && WaterWalkAbility.canWallWalk(this.player);
        boolean doubleJumpGrace = com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper
                .hasAntiKickGrace(this.player.getUUID(), this.player.level().getGameTime());
        if (wallWalking || doubleJumpGrace) {
            this.clientIsFloating = false;
            this.aboveGroundTickCount = 0;
        }
    }
}
