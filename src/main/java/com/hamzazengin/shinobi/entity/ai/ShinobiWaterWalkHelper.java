package com.hamzazengin.shinobi.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Shared water-walk tick helper for all {@link ChakraWaterWalker} NPCs and clones.
 * Smoothly lifts submerged entities back to the water surface and keeps surface
 * walkers buoyant without pinning them underneath a solid water collision box.
 */
public final class ShinobiWaterWalkHelper {

    public static final double SURFACE_COLLISION_MARGIN = 0.85D;
    public static final double FAST_ASCENT_STEP = 0.22D;
    public static final double FAST_ASCENT_CAP = 0.55D;
    public static final double NORMAL_ASCENT_STEP = 0.12D;
    public static final double NORMAL_ASCENT_CAP = 0.24D;

    private ShinobiWaterWalkHelper() {
    }

    /**
     * Computes the target vertical velocity for a water-walking mob.
     * Pure helper so unit tests can verify surfacing and buoyancy behavior directly.
     */
    public static double computeVerticalVelocity(double currentYSpeed, boolean submerged,
                                                 boolean pushUpFast, boolean pushUpNormal,
                                                 boolean steadyCheck) {
        if (submerged && pushUpFast) {
            return Math.min(FAST_ASCENT_CAP, Math.max(currentYSpeed, 0.0D) + FAST_ASCENT_STEP);
        }
        if (submerged && pushUpNormal) {
            return Math.min(NORMAL_ASCENT_CAP, Math.max(currentYSpeed, 0.0D) + NORMAL_ASCENT_STEP);
        }
        if (steadyCheck && currentYSpeed < 0.0D) {
            return 0.0D;
        }
        return currentYSpeed;
    }

    public static boolean isWaterAt(Level level, BlockPos pos) {
        return com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.isWalkableWaterFluid(level.getFluidState(pos));
    }

    /**
     * Runs once per tick on every {@link ChakraWaterWalker} mob to keep it surfacing
     * when underwater, standing cleanly on water surfaces, and emitting light ripples.
     */
    public static void tickWaterWalk(Mob mob) {
        if (mob == null || !(mob instanceof ChakraWaterWalker walker) || !walker.canWalkOnWater()) {
            return;
        }
        Level level = mob.level();
        int blockX = (int) Math.floor(mob.getX());
        int blockZ = (int) Math.floor(mob.getZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        boolean waterAtFeet = isWaterAt(level, pos.set(blockX, (int) Math.floor(mob.getY() + 0.05D), blockZ));
        boolean waterAtBody = isWaterAt(level, pos.set(blockX, (int) Math.round(mob.getY()), blockZ));
        boolean waterAtEyes = isWaterAt(level, pos.set(blockX, (int) Math.floor(mob.getEyeY()), blockZ));
        boolean pushUpFast = waterAtBody || waterAtEyes || mob.isUnderWater();
        boolean pushUpNormal = waterAtFeet || isWaterAt(level, pos.set(blockX, (int) Math.round(mob.getY() - 0.47F), blockZ));
        boolean steadyCheck = isWaterAt(level, pos.set(blockX, (int) Math.round(mob.getY() - 0.56F), blockZ));

        boolean submerged = mob.isInWater() || waterAtFeet || waterAtBody || waterAtEyes;

        if (submerged || steadyCheck) {
            Vec3 vec = mob.getDeltaMovement();
            double newY = computeVerticalVelocity(vec.y, submerged, pushUpFast, pushUpNormal, steadyCheck);
            if (!submerged && steadyCheck && vec.y < 0.0D) {
                mob.resetFallDistance();
                mob.setOnGround(true);
            } else if (submerged) {
                mob.resetFallDistance();
                // Snap cleanly onto the surface once near the top of a water column
                BlockPos feetPos = pos.set(blockX, (int) Math.floor(mob.getY()), blockZ);
                if (isWaterAt(level, feetPos) && !isWaterAt(level, feetPos.above())) {
                    double surfaceY = feetPos.getY() + 1.0D;
                    if (mob.getY() >= surfaceY - 0.25D && mob.getY() < surfaceY && newY >= 0.0D) {
                        mob.setPos(mob.getX(), surfaceY, mob.getZ());
                        newY = 0.0D;
                        mob.setOnGround(true);
                    }
                }
            }
            if (newY != vec.y) {
                mob.setDeltaMovement(vec.x, newY, vec.z);
            }
        }

        ChakraWaterWalker.spawnWaterWalkRipples(mob);
    }
}
