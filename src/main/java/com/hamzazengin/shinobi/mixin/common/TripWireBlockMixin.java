package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.block.weapons.PaperBombBlock;
import com.hamzazengin.shinobi.block.weapons.PaperBombOwnerSavedData;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Allows vanilla tripwires to visually/physically connect to {@link PaperBombBlock}
 * and detonate paired paper bombs positioned at both ends of a triggered wire line.
 */
@Mixin(TripWireBlock.class)
public abstract class TripWireBlockMixin {

    @Unique
    private static final int shinobi$MAX_WIRE_SCAN_LENGTH = 41;

    @Inject(method = "shouldConnectTo", at = @At("HEAD"), cancellable = true)
    private void shinobi$connectToPaperBomb(BlockState state, Direction direction,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (state != null && state.is(ShinobiBlocks.PAPER_BOMB.get())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "updateSource", at = @At(value = "RETURN"))
    private void shinobi$triggerPairedPaperBombs(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level == null || level.isClientSide() || state == null || !state.getValue(TripWireBlock.POWERED)) {
            return;
        }
        shinobi$checkAndTriggerAxis(level, pos, Direction.SOUTH, Direction.NORTH);
        shinobi$checkAndTriggerAxis(level, pos, Direction.WEST, Direction.EAST);
    }

    @Unique
    private static void shinobi$checkAndTriggerAxis(Level level, BlockPos origin,
                                                      Direction positiveDir, Direction negativeDir) {
        BlockPos positiveBomb = shinobi$scanForTerminalPaperBomb(level, origin, positiveDir);
        if (positiveBomb == null) {
            return;
        }
        BlockPos negativeBomb = shinobi$scanForTerminalPaperBomb(level, origin, negativeDir);
        if (negativeBomb == null) {
            return;
        }
        shinobi$detonatePaperBombBlock(level, positiveBomb);
        shinobi$detonatePaperBombBlock(level, negativeBomb);
    }

    @Unique
    @Nullable
    private static BlockPos shinobi$scanForTerminalPaperBomb(Level level, BlockPos start, Direction dir) {
        for (int step = 1; step <= shinobi$MAX_WIRE_SCAN_LENGTH; step++) {
            BlockPos cursor = start.relative(dir, step);
            if (!level.isLoaded(cursor)) {
                return null;
            }
            BlockState cursorState = level.getBlockState(cursor);
            if (cursorState.is(ShinobiBlocks.PAPER_BOMB.get())) {
                return cursor;
            }
            if (!cursorState.is(Blocks.TRIPWIRE)) {
                return null;
            }
        }
        return null;
    }

    @Unique
    private static void shinobi$detonatePaperBombBlock(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel) || !serverLevel.isLoaded(pos)) {
            return;
        }
        UUID ownerUuid = PaperBombOwnerSavedData.getOwner(serverLevel, pos);
        ServerPlayer ownerPlayer = ownerUuid != null && serverLevel.getServer() != null
                ? serverLevel.getServer().getPlayerList().getPlayer(ownerUuid)
                : null;
        boolean hasOwner = ownerUuid != null;
        boolean ownerOnline = ownerPlayer != null;
        boolean ownerCanModify = ownerOnline && WorldProtectionHelper.canModifyBlock(serverLevel, pos, ownerPlayer);
        if (!PaperBombOwnerSavedData.shouldAllowTripwireDetonation(hasOwner, ownerOnline, ownerCanModify)) {
            return;
        }
        BlockState bombState = serverLevel.getBlockState(pos);
        if (bombState.getBlock() instanceof PaperBombBlock paperBomb) {
            // When owner is unknown or offline, PaperBombEntity#explode() enforces ExplosionInteraction.NONE
            // while still preserving entity trap damage.
            paperBomb.spawnPaperbomb(bombState, serverLevel, pos, ownerPlayer, true, ownerUuid);
        }
    }
}
