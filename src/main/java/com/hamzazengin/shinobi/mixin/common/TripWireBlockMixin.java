package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.block.NarutoBlocks;
import com.hamzazengin.shinobi.block.weapons.PaperBombBlock;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
        if (state != null && state.is(NarutoBlocks.PAPER_BOMB.get())) {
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
            if (cursorState.is(NarutoBlocks.PAPER_BOMB.get())) {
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
        if (!WorldProtectionHelper.canModifyBlock(level, pos, null)) {
            return;
        }
        BlockState bombState = level.getBlockState(pos);
        if (bombState.getBlock() instanceof PaperBombBlock paperBomb) {
            paperBomb.spawnPaperbomb(bombState, level, pos, null, true);
        }
    }
}
