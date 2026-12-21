package com.hamzazengin.shinobi.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;

/**
 * Shared ground path navigation allowing {@link ChakraWaterWalker} mobs to path cleanly
 * across water surfaces while still swimming back up when pushed underwater.
 */
public class ShinobiWaterWalkNavigation extends GroundPathNavigation {

    public ShinobiWaterWalkNavigation(Mob mob, Level level) {
        super(mob, level);
        this.setCanFloat(true);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new ShinobiWaterWalkNodeEvaluator();
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected boolean canUpdatePath() {
        return this.mob.onGround() || this.mob.isInWater() || this.mob.isInLiquid();
    }

    @Override
    public boolean isStableDestination(BlockPos pos) {
        if (!this.level.getFluidState(pos).is(FluidTags.WATER)
                && this.level.getFluidState(pos.below()).is(FluidTags.WATER)) {
            return true;
        }
        return this.level.getFluidState(pos).is(FluidTags.WATER) || super.isStableDestination(pos);
    }
}
