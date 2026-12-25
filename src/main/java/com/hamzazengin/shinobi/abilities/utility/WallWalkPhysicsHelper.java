package com.hamzazengin.shinobi.abilities.utility;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Pure geometry and physics helper for 360-degree wall walking ({@code Ki Nobori}),
 * including climbable block filtering, intentional attach/detach, ledge vaulting,
 * wall jumping, and server-authoritative anti-kick forgiveness checks.
 */
final class WallWalkPhysicsHelper {

    /** Mod furniture/decoration block paths that must never trigger wall walking. */
    private static final Set<String> NON_CLIMBABLE_DECOR_PATHS = Set.of(
            "chabudai_table",
            "scroll_shelf",
            "zabuton_cushion",
            "bonsai_tree",
            "weapon_rack",
            "noren_curtain",
            "paper_lantern",
            "shoji_door",
            "mission_board",
            "training_dummy"
    );

    private WallWalkPhysicsHelper() {
    }

    static boolean applyWallWalkPhysics(Player player, INinjaData ninjaData, Ability ability, boolean isClientSide) {
        Vec3 motion = player.getDeltaMovement();
        double vx = motion.x;
        double vy = motion.y;
        double vz = motion.z;

        if (canWallWalk(player)) {
            Vec3 wallNormal = findWallNormal(player);
            boolean detachedThisTick = false;
            if (isClientSide && shouldDetachFromWall(wallNormal, player.getLookAngle(), player.zza)) {
                WaterWalkStateTracker.recordWallDetach(player.getUUID(), player.level().getGameTime(), true);
                detachedThisTick = true;
            }
            if (!detachedThisTick) {
                boolean alreadyClinging = WaterWalkStateTracker.isActivelyClingingToWall(player.getUUID(), isClientSide);
                boolean shouldAttach = alreadyClinging;
                if (!alreadyClinging) {
                    if (!WaterWalkStateTracker.isOnWallDetachCooldown(player.getUUID(), player.level().getGameTime(), isClientSide)
                            && isStandingAgainstTwoBlockWall(player)) {
                        int contactTicks = WaterWalkStateTracker.incrementWallContactTicks(player.getUUID(), isClientSide);
                        boolean movingTowardWall = isMovingIntoWall(wallNormal, player.getLookAngle(), player.zza, player.xxa);
                        shouldAttach = isIntentionalWallAttach(player.onGround(), movingTowardWall, contactTicks);
                    } else {
                        WaterWalkStateTracker.resetWallContactTicks(player.getUUID(), isClientSide);
                    }
                }
                if (shouldAttach) {
                    WaterWalkStateTracker.setActivelyClingingToWall(player.getUUID(), isClientSide);
                    if (isClientSide) {
                        double powerMult = Ability.getPowerMultiplier(ninjaData.getAbilityMastery(ability));
                        double moveSpeed = WaterWalkAbility.WALL_WALK_SPEED * (1.0D + (powerMult - 1.0D) * 0.2D);
                        Vec3 wallVel = computeWallWalkVelocity(
                                wallNormal,
                                player.getLookAngle(),
                                player.zza,
                                player.xxa,
                                player.getXRot(),
                                moveSpeed
                        );
                        vx = wallVel.x;
                        vy = wallVel.y;
                        vz = wallVel.z;
                        if (shouldLedgeVault(hasSolidWallAtFeet(player), hasSolidWallAtUpperBody(player), vy, player.zza)
                                && vy > 0.05D) {
                            vy = Math.max(vy, 0.34D);
                            Vec3 look = player.getLookAngle();
                            Vec3 horizLook = new Vec3(look.x, 0.0D, look.z);
                            if (horizLook.lengthSqr() > 1.0E-4D) {
                                Vec3 nudge = horizLook.normalize().scale(0.18D);
                                vx += nudge.x;
                                vz += nudge.z;
                            }
                        }
                    } else {
                        // Server avoids injecting artificial upward climb and only clamps steep falls while clinging.
                        vy = Math.max(vy, -0.35D);
                    }
                    player.resetFallDistance();
                    player.setDeltaMovement(vx, vy, vz);
                    return true;
                }
            }
        } else {
            if (player.isShiftKeyDown() && WaterWalkStateTracker.isActivelyClingingToWall(player.getUUID(), isClientSide)) {
                WaterWalkStateTracker.recordWallDetach(player.getUUID(), player.level().getGameTime(), isClientSide);
            } else {
                WaterWalkStateTracker.clearActivelyClingingToWall(player.getUUID(), isClientSide);
                WaterWalkStateTracker.resetWallContactTicks(player.getUUID(), isClientSide);
            }
        }
        return false;
    }

    static boolean isEligibleForWallJump(boolean onGround, boolean onWaterSurface,
                                         boolean clingingToWall, boolean aboveSurface) {
        return !onGround && !onWaterSurface && clingingToWall && aboveSurface;
    }

    static boolean isAboveSupportingSurface(@Nullable Player player) {
        if (player == null || player.onGround()) {
            return false;
        }
        Double surfaceY = WaterSurfacePhysicsHelper.findWaterSurfaceY(
                player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY != null && (player.getY() - surfaceY) <= WaterWalkAbility.WALL_JUMP_MIN_CLEARANCE) {
            return false;
        }
        AABB box = player.getBoundingBox();
        AABB belowProbe = new AABB(
                box.minX + 0.05D, box.minY - WaterWalkAbility.WALL_JUMP_MIN_CLEARANCE, box.minZ + 0.05D,
                box.maxX - 0.05D, box.minY, box.maxZ - 0.05D);
        for (VoxelShape shape : player.level().getBlockCollisions(player, belowProbe)) {
            if (!shape.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    static boolean isWallWalkActive(boolean waterWalkActive, boolean crouching,
                                    boolean inWater, boolean horizontalCollisionOrWall) {
        return waterWalkActive && !crouching && !inWater && horizontalCollisionOrWall;
    }

    static boolean isAllowedWallBlock(@Nullable Block block, @Nullable String registryPath) {
        if (block == null) {
            return false;
        }
        if (block instanceof StairBlock
                || block instanceof SlabBlock
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock
                || block instanceof WallBlock
                || block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof CrossCollisionBlock) {
            return false;
        }
        return registryPath == null || !NON_CLIMBABLE_DECOR_PATHS.contains(registryPath);
    }

    static boolean isClimbableWallBlock(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        Identifier key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = key != null ? key.getPath() : null;
        return isAllowedWallBlock(state.getBlock(), path);
    }

    static boolean isIntentionalWallAttach(boolean onGround, boolean movingTowardWall, int contactTicks) {
        if (!onGround) {
            return true;
        }
        return movingTowardWall && contactTicks >= WaterWalkAbility.WALL_INTENTIONAL_CONTACT_TICKS;
    }

    static boolean isMovingIntoWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput, float strafeInput) {
        if (wallNormal == null || lookAngle == null) {
            return false;
        }
        if (Math.abs(forwardInput) < 0.1F && Math.abs(strafeInput) < 0.1F) {
            return false;
        }
        Vec3 normal = new Vec3(wallNormal.x, 0.0D, wallNormal.z);
        Vec3 horizLook = new Vec3(lookAngle.x, 0.0D, lookAngle.z);
        if (normal.lengthSqr() < 1.0E-5D || horizLook.lengthSqr() < 1.0E-5D) {
            return false;
        }
        normal = normal.normalize();
        horizLook = horizLook.normalize();
        Vec3 right = new Vec3(-horizLook.z, 0.0D, horizLook.x);
        Vec3 move = horizLook.scale(forwardInput).add(right.scale(-strafeInput));
        if (move.lengthSqr() < 1.0E-5D) {
            return false;
        }
        return move.normalize().dot(normal) <= WaterWalkAbility.WALL_INTENTIONAL_DOT_THRESHOLD;
    }

    static boolean isStandingAgainstTwoBlockWall(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        Level level = player.level();
        AABB base = player.getBoundingBox();
        Direction[] horizontals = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : horizontals) {
            double checkX = player.getX() + dir.getStepX() * (base.getXsize() * 0.5D + 0.14D);
            double checkZ = player.getZ() + dir.getStepZ() * (base.getZsize() * 0.5D + 0.14D);
            BlockPos lower = BlockPos.containing(checkX, base.minY + 0.25D, checkZ);
            if (isClimbableWallBlock(level, lower) && isClimbableWallBlock(level, lower.above())) {
                return true;
            }
        }
        return false;
    }

    static boolean isTouchingClimbableWall(@Nullable Player player) {
        if (player == null || player.isSpectator() || player.isShiftKeyDown()
                || (player.isInWater() && !WaterSurfacePhysicsHelper.isOnWaterSurfaceRaw(player))
                || player.getAbilities().flying) {
            return false;
        }
        Level level = player.level();
        AABB base = player.getBoundingBox();
        Direction[] horizontals = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : horizontals) {
            double checkX = player.getX() + dir.getStepX() * (base.getXsize() * 0.5D + 0.14D);
            double checkZ = player.getZ() + dir.getStepZ() * (base.getZsize() * 0.5D + 0.14D);
            BlockPos feetPos = BlockPos.containing(checkX, base.minY + 0.20D, checkZ);
            BlockPos chestPos = BlockPos.containing(checkX, base.minY + 1.10D, checkZ);
            if (isClimbableWallBlock(level, feetPos) || isClimbableWallBlock(level, chestPos)) {
                return true;
            }
        }
        return false;
    }

    static boolean canWallWalk(@Nullable Player player) {
        if (player == null || player.isSpectator() || player.getAbilities().flying) {
            return false;
        }
        boolean submerged = player.isInWater() && !WaterSurfacePhysicsHelper.isOnWaterSurfaceRaw(player);
        return isWallWalkActive(
                WaterSurfacePhysicsHelper.hasActiveWaterWalk(player),
                player.isShiftKeyDown(),
                submerged,
                isTouchingClimbableWall(player)
        );
    }

    static boolean shouldClimbWall(float zza, boolean horizontalCollision, double horizontalSpeedSqr) {
        return zza > 0.05F || horizontalCollision || horizontalSpeedSqr > 1.0E-4D;
    }

    static double computeWallWalkYSpeed(boolean isClientSide, double currentYSpeed, float zza,
                                        boolean horizontalCollision, double horizontalSpeedSqr) {
        if (isClientSide) {
            if (shouldClimbWall(zza, horizontalCollision, horizontalSpeedSqr)) {
                return Math.max(currentYSpeed, 0.28D);
            }
            return Math.max(0.0D, currentYSpeed);
        }
        return Math.max(0.0D, currentYSpeed);
    }

    static boolean shouldDetachFromWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput) {
        if (wallNormal == null || lookAngle == null || forwardInput <= 0.05F) {
            return false;
        }
        Vec3 horizNormal = new Vec3(wallNormal.x, 0.0D, wallNormal.z);
        if (horizNormal.lengthSqr() < 1.0E-5D || lookAngle.lengthSqr() < 1.0E-5D) {
            return false;
        }
        return lookAngle.normalize().dot(horizNormal.normalize()) > 0.55D;
    }

    static Vec3 computeWallWalkVelocity(Vec3 wallNormal, Vec3 lookAngle,
                                        float forwardInput, float strafeInput,
                                        float pitchDeg, double moveSpeed) {
        if (wallNormal == null || lookAngle == null || moveSpeed <= 0.0D) {
            return Vec3.ZERO;
        }
        if (Math.abs(forwardInput) < 0.05F && Math.abs(strafeInput) < 0.05F) {
            return Vec3.ZERO;
        }
        Vec3 normal = new Vec3(wallNormal.x, 0.0D, wallNormal.z);
        if (normal.lengthSqr() < 1.0E-5D) {
            return Vec3.ZERO;
        }
        normal = normal.normalize();

        Vec3 upAxis = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 rightAxis = upAxis.cross(normal);
        if (rightAxis.lengthSqr() < 1.0E-5D) {
            rightAxis = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            rightAxis = rightAxis.normalize();
        }

        Vec3 camForward = lookAngle.lengthSqr() > 1.0E-6D ? lookAngle.normalize() : normal.scale(-1.0D);
        Vec3 camLeft = upAxis.cross(camForward);
        if (camLeft.lengthSqr() < 1.0E-5D) {
            // Steep vertical pitch fallback: align horizontal strafing to the wall tangent axis.
            camLeft = rightAxis.scale(-1.0D);
        } else {
            camLeft = camLeft.normalize();
        }

        // Project forward component onto wall plane; fall back to vertical climb/descent when facing nearly head-on.
        Vec3 fwdDesired = camForward.scale(forwardInput);
        Vec3 fwdPlanar = fwdDesired.subtract(normal.scale(fwdDesired.dot(normal)));
        if (Math.abs(forwardInput) >= 0.05F && fwdPlanar.lengthSqr() < 0.04D * forwardInput * forwardInput) {
            double pitchDir = pitchDeg > 25.0F ? -1.0D : 1.0D;
            fwdPlanar = upAxis.scale(forwardInput * pitchDir);
        }

        Vec3 strafeDesired = camLeft.scale(strafeInput);
        Vec3 strafePlanar = strafeDesired.subtract(normal.scale(strafeDesired.dot(normal)));

        Vec3 planar = fwdPlanar.add(strafePlanar);
        if (planar.lengthSqr() < 1.0E-5D) {
            return Vec3.ZERO;
        }
        Vec3 velocity = planar.normalize().scale(moveSpeed);
        // Apply gentle stickiness into the wall surface so lateral/diagonal motion stays attached.
        return velocity.subtract(normal.scale(WaterWalkAbility.WALL_STICKINESS));
    }

    static boolean shouldLedgeVault(boolean solidAtFeet, boolean solidAtUpperBody, double vy, float zza) {
        return solidAtFeet && !solidAtUpperBody && vy >= 0.0D && zza > 0.05F;
    }

    private static boolean hasSolidWallAtFeet(Player player) {
        AABB box = player.getBoundingBox();
        AABB feetProbe = new AABB(box.minX - 0.14D, box.minY, box.minZ - 0.14D,
                box.maxX + 0.14D, box.minY + 0.55D, box.maxZ + 0.14D);
        for (VoxelShape shape : player.level().getBlockCollisions(player, feetProbe)) {
            if (!shape.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSolidWallAtUpperBody(Player player) {
        AABB box = player.getBoundingBox();
        AABB upperProbe = new AABB(box.minX - 0.14D, box.minY + 0.95D, box.minZ - 0.14D,
                box.maxX + 0.14D, box.maxY, box.maxZ + 0.14D);
        for (VoxelShape shape : player.level().getBlockCollisions(player, upperProbe)) {
            if (!shape.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static Vec3 computeWallJumpVelocity(Vec3 wallNormal, Vec3 lookDirection) {
        Vec3 horizNormal = wallNormal != null ? new Vec3(wallNormal.x, 0.0D, wallNormal.z) : Vec3.ZERO;
        if (horizNormal.lengthSqr() > 1.0E-4D) {
            horizNormal = horizNormal.normalize();
        }
        Vec3 horizLook = lookDirection != null ? new Vec3(lookDirection.x, 0.0D, lookDirection.z) : Vec3.ZERO;
        if (horizLook.lengthSqr() > 1.0E-4D) {
            horizLook = horizLook.normalize();
        }
        Vec3 push = horizNormal.scale(WaterWalkAbility.WALL_JUMP_HORIZONTAL_SPEED).add(horizLook.scale(0.20D));
        return new Vec3(push.x, WaterWalkAbility.WALL_JUMP_VERTICAL_SPEED, push.z);
    }

    static Vec3 findWallNormal(@Nullable Player player) {
        if (player == null) {
            return Vec3.ZERO;
        }
        Level level = player.level();
        AABB base = player.getBoundingBox();
        Direction[] horizontals = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : horizontals) {
            double checkX = player.getX() + dir.getStepX() * (base.getXsize() * 0.5D + 0.16D);
            double checkZ = player.getZ() + dir.getStepZ() * (base.getZsize() * 0.5D + 0.16D);
            BlockPos feetPos = BlockPos.containing(checkX, base.minY + 0.25D, checkZ);
            BlockPos chestPos = BlockPos.containing(checkX, base.minY + 1.10D, checkZ);
            if (isClimbableWallBlock(level, feetPos) || isClimbableWallBlock(level, chestPos)) {
                return new Vec3(-dir.getStepX(), 0.0D, -dir.getStepZ());
            }
        }
        Vec3 look = player.getLookAngle();
        Vec3 fallback = new Vec3(-look.x, 0.0D, -look.z);
        return fallback.lengthSqr() > 1.0E-4D ? fallback.normalize() : new Vec3(0.0D, 0.0D, -1.0D);
    }

    static boolean shouldForgiveWallWalkFloating(boolean waterWalkToggleActive,
                                                 boolean touchingClimbableWall,
                                                 boolean activelyClingingOnServer,
                                                 boolean creativeMode,
                                                 boolean recentChakraConsumed) {
        return waterWalkToggleActive
                && touchingClimbableWall
                && activelyClingingOnServer
                && (creativeMode || recentChakraConsumed);
    }

    static boolean hasServerAuthoritativeWallWalkForgiveness(@Nullable Player player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        boolean toggleActive = WaterSurfacePhysicsHelper.hasActiveWaterWalk(player);
        boolean wallContact = canWallWalk(player);
        boolean clinging = WaterWalkStateTracker.isActivelyClingingToWall(player.getUUID(), false);
        boolean recentChakra = WaterWalkStateTracker.hasRecentWallChakraConsumption(
                player.getUUID(), player.level().getGameTime());
        return shouldForgiveWallWalkFloating(toggleActive, wallContact, clinging, player.isCreative(), recentChakra);
    }
}
