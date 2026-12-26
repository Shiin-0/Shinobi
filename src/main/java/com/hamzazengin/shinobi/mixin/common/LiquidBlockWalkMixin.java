package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlock.class)
public abstract class LiquidBlockWalkMixin {

    @Unique
    private static final VoxelShape[] shinobi$WATER_LEVEL_SHAPES = shinobi$createWaterLevelShapes();

    @Unique
    private static VoxelShape[] shinobi$createWaterLevelShapes() {
        VoxelShape[] shapes = new VoxelShape[9];
        for (int level = 0; level <= 8; level++) {
            double heightPixels = Math.max(2.0, ((float) level / 9.0F) * 16.0);
            shapes[level] = Block.box(0.0, 0.0, 0.0, 16.0, heightPixels, 16.0);
        }
        return shapes;
    }

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void shinobi$waterWalkFlowingCollision(BlockState state, BlockGetter level, BlockPos pos,
                                                     CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!(context instanceof EntityCollisionContext entityCtx)) {
            return;
        }
        net.minecraft.world.entity.Entity entity = entityCtx.getEntity();
        boolean isNpcWalker = entity instanceof com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
        boolean isWaterWalker = false;
        if (entity instanceof Player player) {
            if (player.isSpectator()
                    || player.getAbilities().flying
                    || WaterWalkAbility.isPlayerIntentionallyDiving(player)
                    || player.getY() < pos.getY() - WaterWalkAbility.SURFACE_SNAP_MAX_DEPTH) {
                return;
            }
            isWaterWalker = WaterWalkAbility.hasActiveWaterWalk(player);
        } else if (isNpcWalker) {
            isWaterWalker = ((com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker) entity).canWalkOnWater();
        }
        if (!isWaterWalker) {
            return;
        }
        FluidState fluid = state.getFluidState();
        if (!WaterWalkAbility.isWalkableWaterFluid(fluid)) {
            return;
        }
        FluidState above = level.getFluidState(pos.above());
        if (!WaterWalkAbility.isWalkableWaterFluid(above)) {
            int amount = fluid.getAmount();
            if (amount <= 0) {
                return;
            }
            VoxelShape shape;
            if (isNpcWalker) {
                shape = net.minecraft.world.phys.shapes.Shapes.block();
            } else if (amount >= 0 && amount < shinobi$WATER_LEVEL_SHAPES.length) {
                shape = shinobi$WATER_LEVEL_SHAPES[amount];
            } else {
                double heightPixels = Math.max(2.0, fluid.getOwnHeight() * 16.0);
                shape = Block.box(0.0, 0.0, 0.0, 16.0, heightPixels, 16.0);
            }
            boolean isAboveSurface = isNpcWalker
                    ? (entity.getY() >= pos.getY() + com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.SURFACE_COLLISION_MARGIN
                            || context.isAbove(shape, pos, true))
                    : context.isAbove(shape, pos, true);
            if (isAboveSurface) {
                cir.setReturnValue(shape);
            }
        }
    }
}
