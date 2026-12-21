package com.hamzazengin.shinobi.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Shared pathfinding node evaluator allowing {@link ChakraWaterWalker} mobs to treat
 * water surfaces as walkable terrain.
 */
public class ShinobiWaterWalkNodeEvaluator extends WalkNodeEvaluator {

    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        PathType type = super.getPathType(context, x, y, z);
        if (type == PathType.WATER) {
            return PathType.WALKABLE;
        }
        if (type == PathType.OPEN) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!context.level().getFluidState(pos).is(FluidTags.WATER)
                    && context.level().getFluidState(pos.below()).is(FluidTags.WATER)) {
                return PathType.WALKABLE;
            }
        }
        return type;
    }

    @Override
    protected double getFloorLevel(BlockPos pos) {
        if (this.currentContext != null
                && !this.currentContext.level().getFluidState(pos).is(FluidTags.WATER)
                && this.currentContext.level().getFluidState(pos.below()).is(FluidTags.WATER)) {
            return (double) pos.getY();
        }
        return super.getFloorLevel(pos);
    }
}
