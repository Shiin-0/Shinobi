package com.hamzazengin.shinobi.abilities.utility;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Physics and probing helper for water-surface walking ({@code Suimen Hoko}),
 * including surface snap-back, intentional Shift-hold diving, and server-authoritative
 * water-walk anti-kick forgiveness checks.
 */
final class WaterSurfacePhysicsHelper {

    private WaterSurfacePhysicsHelper() {
    }

    static WaterWalkAbility.WaterChecks checkSteadyNormalFastPush(@Nullable Player player) {
        if (player == null || player.isSpectator() || isPlayerIntentionallyDiving(player)) {
            return new WaterWalkAbility.WaterChecks(false, false, false);
        }
        Level level = player.level();
        BlockPos feetPos = BlockPos.containing(player.getX(), player.getY() - 0.1D, player.getZ());
        BlockPos waistPos = BlockPos.containing(player.getX(), player.getY() + 0.4D, player.getZ());
        BlockPos chestPos = BlockPos.containing(player.getX(), player.getY() + 0.9D, player.getZ());

        boolean pushFast = triggerWaterWalk(level, chestPos);
        boolean pushNormal = !pushFast && triggerWaterWalk(level, waistPos);
        boolean steady = !pushFast && !pushNormal && triggerWaterWalk(level, feetPos);
        return new WaterWalkAbility.WaterChecks(steady, pushFast, pushNormal);
    }

    static boolean triggerWaterWalk(@Nullable Level level, @Nullable BlockPos blockPos) {
        if (level == null || blockPos == null) {
            return false;
        }
        return WaterWalkAbility.isWalkableWaterFluid(level.getFluidState(blockPos));
    }

    static void applyWaterSurfacePhysics(Player player, INinjaData ninjaData, Ability ability,
                                         WaterWalkAbility.WaterChecks checks, boolean isClientSide) {
        Vec3 motion = player.getDeltaMovement();
        double vx = motion.x;
        double vy = motion.y;
        double vz = motion.z;

        // Smooth surface snap-back when Shift is released slightly below waterSurfaceY (<= 0.85 blocks)
        if (!isPlayerIntentionallyDiving(player)) {
            Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
            if (surfaceY != null) {
                double snapY = computeSurfaceSnapY(player.getY(), surfaceY);
                if (snapY > player.getY() + 0.005D) {
                    player.setPos(player.getX(), snapY, player.getZ());
                    if (vy < 0.0D) {
                        vy = 0.0D;
                    }
                    player.resetFallDistance();
                    player.setOnGround(true);
                    player.verticalCollision = true;
                    player.setDeltaMovement(vx, vy, vz);
                    return;
                }
            }
        }

        if (checks.pushUpFast()) {
            vy = Math.min(0.6D, vy + 0.2D);
            player.resetFallDistance();
            player.setDeltaMovement(vx, vy, vz);
            return;
        }
        if (checks.pushUpNormal()) {
            vy = Math.min(0.2D, vy + 0.1D);
            player.resetFallDistance();
            player.setDeltaMovement(vx, vy, vz);
            return;
        }
        if (checks.steadyCheck()) {
            if (vy < 0.0D) {
                vy = 0.0D;
            }
            player.resetFallDistance();
            player.setOnGround(true);
            player.verticalCollision = true;
            if (player.isFallFlying()) {
                player.stopFallFlying();
            }
            double powerMult = Ability.getPowerMultiplier(ninjaData.getAbilityMastery(ability));
            double masterySpeedBonus = 1.0D + (powerMult - 1.0D) * 0.25D;
            double speedScale = Math.max(0.25D, ShinobiConfig.waterWalkSpeed) * masterySpeedBonus;
            if (isClientSide && speedScale > 1.0D) {
                double horizSqr = vx * vx + vz * vz;
                if (horizSqr > 1.0E-6D && horizSqr < 0.25D) {
                    double boost = Math.min(1.06D, 1.0D + (speedScale - 1.0D) * 0.15D);
                    vx *= boost;
                    vz *= boost;
                }
            }
            player.setDeltaMovement(vx, vy, vz);
        }
    }

    static boolean isIntentionalWaterDive(boolean shiftDown, int shiftHoldTicks) {
        return shiftDown && shiftHoldTicks >= WaterWalkAbility.DIVE_SHIFT_HOLD_TICKS;
    }

    static double computeSurfaceSnapY(double playerY, double waterSurfaceY) {
        double depth = waterSurfaceY - playerY;
        if (depth > 0.0D && depth <= WaterWalkAbility.SURFACE_SNAP_MAX_DEPTH) {
            return waterSurfaceY;
        }
        return playerY;
    }

    static boolean isPlayerIntentionallyDiving(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        boolean isClientSide = player.level().isClientSide();
        if (!player.isShiftKeyDown()) {
            WaterWalkStateTracker.clearShiftHoldTicks(player.getUUID(), isClientSide);
            return false;
        }
        return isIntentionalWaterDive(true, WaterWalkStateTracker.getShiftHoldTicks(player.getUUID(), isClientSide));
    }

    static boolean hasActiveWaterWalk(@Nullable Player player) {
        if (player == null || player.isSpectator() || isPlayerIntentionallyDiving(player)) {
            return false;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        return data.isWaterWalkActive()
                || data.getToggleAbilityData().hasToggleAbility(ShinobiAbilities.WATER_WALK.getId());
    }

    @Nullable
    static Double findWaterSurfaceY(@Nullable Level level, double x, double y, double z) {
        if (level == null) {
            return null;
        }
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(y + 1.0D);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int by = startY; by >= startY - 2; by--) {
            cursor.set(bx, by, bz);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            FluidState fluid = level.getFluidState(cursor);
            if (WaterWalkAbility.isWalkableWaterFluid(fluid)) {
                FluidState above = level.getFluidState(cursor.above());
                if (!WaterWalkAbility.isWalkableWaterFluid(above)) {
                    return by + (double) fluid.getHeight(level, cursor);
                }
            }
        }
        return null;
    }

    static boolean isOnWaterSurfaceRaw(@Nullable Player player) {
        if (!hasActiveWaterWalk(player)) {
            return false;
        }
        Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY == null) {
            return false;
        }
        double delta = player.getY() - surfaceY;
        return delta >= -WaterWalkAbility.SURFACE_SNAP_MAX_DEPTH && delta <= 0.35D;
    }

    @Nullable
    static Double getActiveWaterSurfaceY(@Nullable Player player) {
        if (!hasActiveWaterWalk(player) || WaterWalkStateTracker.isActivelyClingingToWall(
                player.getUUID(), player.level().isClientSide())) {
            return null;
        }
        Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY == null) {
            return null;
        }
        double delta = player.getY() - surfaceY;
        if (delta >= -WaterWalkAbility.SURFACE_SNAP_MAX_DEPTH && delta <= 0.35D) {
            return surfaceY;
        }
        return null;
    }

    static boolean isWaterWalkSurfaceActive(@Nullable Player player) {
        return getActiveWaterSurfaceY(player) != null;
    }

    static boolean isStandingOnWaterSurface(@Nullable Player player) {
        return isWaterWalkSurfaceActive(player);
    }

    static boolean hasServerAuthoritativeWaterWalkForgiveness(@Nullable Player player) {
        if (player == null || player.level().isClientSide() || player.isSpectator() || player.getAbilities().flying) {
            return false;
        }
        return hasActiveWaterWalk(player) && isStandingOnWaterSurface(player);
    }
}
