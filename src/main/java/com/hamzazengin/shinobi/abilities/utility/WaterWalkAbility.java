package com.hamzazengin.shinobi.abilities.utility;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.events.PlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Toggleable utility technique enabling both water surface walking ({@code Suimen Hoko})
 * and vertical wall/tree climbing ({@code Ki Nobori}). Coordinates chakra billing and exposes
 * a stable public facade over {@link WaterWalkStateTracker}, {@link WallWalkPhysicsHelper},
 * and {@link WaterSurfacePhysicsHelper}.
 */
public class WaterWalkAbility extends Ability implements Ability.Toggled {

    public static final float WALL_JUMP_STAMINA_COST = 6.0F;
    public static final int WALL_JUMP_COOLDOWN_TICKS = 10;
    public static final int WALL_DETACH_COOLDOWN_TICKS = 7;
    public static final int WALL_INTENTIONAL_CONTACT_TICKS = 3;
    public static final double WALL_INTENTIONAL_DOT_THRESHOLD = -0.55D;
    public static final double WALL_JUMP_MIN_CLEARANCE = 0.35D;
    public static final int DIVE_SHIFT_HOLD_TICKS = 5;
    public static final double SURFACE_SNAP_MAX_DEPTH = 0.85D;
    public static final double WALL_JUMP_HORIZONTAL_SPEED = 0.62D;
    public static final double WALL_JUMP_VERTICAL_SPEED = 0.56D;
    public static final double WALL_WALK_SPEED = 0.24D;
    public static final double WALL_STICKINESS = 0.05D;
    public static final int WALL_CHAKRA_CONSUME_MAX_STALE_TICKS = 2;

    private static final DustParticleOptions WALL_CHAKRA_DUST = new DustParticleOptions(0xFF7DD3FC, 0.45F);

    public record WaterChecks(boolean steadyCheck, boolean pushUpFast, boolean pushUpNormal) {
    }

    /**
     * Single source of truth for whether a fluid counts as walkable water across both
     * water-walking mixins ({@code LiquidBlockWalkMixin}, {@code LivingEntityWaterWalkMixin}),
     * player water-walk physics, and NPC water-walk helpers.
     */
    public static boolean isWalkableWaterFluid(@Nullable FluidState fluidState) {
        return fluidState != null
                && (fluidState.is(net.minecraft.tags.FluidTags.WATER)
                || fluidState.is(Fluids.WATER)
                || fluidState.is(Fluids.FLOWING_WATER));
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
    }

    @Override
    public ChakraElement getChakraElement() {
        return ChakraElement.NONE;
    }

    @Override
    public float getDefaultChakraCost() {
        return 2.0F;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ACADEMY_STUDENT;
    }

    @Override
    public boolean isUtilityAbility() {
        return true;
    }

    @Override
    @Nullable
    public SoundEvent castingSound() {
        return null;
    }

    public float computeSustainedChakraCost(@Nullable Player player, @Nullable INinjaData ninjaData, float baseCost) {
        if (baseCost <= 0.0F) {
            return 0.0F;
        }
        float cost = baseCost;
        if (ninjaData != null) {
            cost *= Ability.getChakraCostMultiplier(ninjaData.getAbilityMastery(this));
            Identifier clan = ninjaData.getClan();
            if (clan != null && ("shinobi".equalsIgnoreCase(clan.getPath()) || "hyuga".equalsIgnoreCase(clan.getPath()))) {
                cost *= 0.90F;
            }
            if (matchesNatureAffinity(ninjaData)) {
                cost *= ChakraNatureLogic.NATURE_COST_MULTIPLIER;
            }
            if (Ability.isRinneganActive(ninjaData)) {
                cost *= ChakraNatureLogic.NATURE_COST_MULTIPLIER;
            }
        }
        if (player != null) {
            ChakraElement hatAffinity = PlayerEvents.getKageHatElement(
                    com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge.resolvePrimaryKageHat(player));
            cost = Ability.applyElementalHatDiscount(hatAffinity, getChakraElement(), cost);
        }
        return Math.max(0.01F, cost);
    }

    @Override
    public boolean handleCost(@Nullable Player player, INinjaData ninjaData, int chargeAmount) {
        if (ninjaData == null) {
            return false;
        }
        boolean wallActive = canWallWalk(player);
        if ((player != null && player.isCreative()) || ninjaData.isCreativeMode()) {
            if (wallActive && player != null && !player.level().isClientSide()) {
                recordWallChakraConsumption(player.getUUID(), player.level().getGameTime());
            }
            return true;
        }

        Identifier reg = getRegistryName();
        int activeTicks = (reg != null && ninjaData.getToggleAbilityData() != null)
                ? ninjaData.getToggleAbilityData().getActiveTicks(reg)
                : 0;

        if (activeTicks == 0) {
            float initialCost = getFinalChakraCost(player, ninjaData);
            if (initialCost > 0.0F) {
                return tryConsume(player, ninjaData, initialCost, 0.0F, 15);
            }
        }

        WaterChecks checks = checkSteadyNormalFastPush(player);
        float baseTickCost = 0.0F;
        if (checks.pushUpFast() || checks.pushUpNormal()) {
            baseTickCost = getExtraParam("push_cost", 1.0F);
        } else if (checks.steadyCheck()) {
            baseTickCost = getExtraParam("steady_cost", 0.12F);
        } else if (wallActive) {
            baseTickCost = getExtraParam("wall_cost", 0.14F);
        }

        if (baseTickCost <= 0.0F) {
            return true;
        }
        float sustained = computeSustainedChakraCost(player, ninjaData, baseTickCost);
        if (ninjaData.getChakra() < sustained) {
            if (player != null && !player.level().isClientSide()) {
                WaterWalkStateTracker.clearActivelyClingingToWall(player.getUUID(), false);
                WaterWalkStateTracker.clearWallChakraConsumption(player.getUUID());
            }
            if (player instanceof ServerPlayer sp) {
                com.hamzazengin.shinobi.network.ShinobiWarningSender.send(sp,
                        Component.translatable("jutsu.fail.notenoughchakra",
                                Component.translatable(this.getTranslationKey())));
            }
            return false;
        }
        ninjaData.useChakra(sustained, 15);
        if (wallActive && player != null && !player.level().isClientSide()) {
            recordWallChakraConsumption(player.getUUID(), player.level().getGameTime());
        }
        return true;
    }

    public WaterChecks checkSteadyNormalFastPush(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.checkSteadyNormalFastPush(player);
    }

    public boolean triggerWaterWalk(@Nullable Level level, @Nullable BlockPos blockPos) {
        return WaterSurfacePhysicsHelper.triggerWaterWalk(level, blockPos);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (player == null || ninjaData == null || player.level().isClientSide()) {
            return;
        }
        boolean wallActive = applyMovementPhysics(player, ninjaData, false);

        if (wallActive && player.level() instanceof ServerLevel serverLevel) {
            boolean moving = player.getDeltaMovement().lengthSqr() > 1.0E-4D;
            if (moving && ticksActive % 5 == 0) {
                serverLevel.sendParticles(WALL_CHAKRA_DUST,
                        player.getX(), player.getY() + 0.06D, player.getZ(),
                        2, 0.18D, 0.03D, 0.18D, 0.003D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            } else if (!moving && ticksActive % 14 == 0) {
                serverLevel.sendParticles(WALL_CHAKRA_DUST,
                        player.getX(), player.getY() + 0.06D, player.getZ(),
                        1, 0.10D, 0.02D, 0.10D, 0.001D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
            if (moving && ticksActive % 18 == 0) {
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 0.24F, 1.55F);
            }
        }

        if (ticksActive > 0 && ticksActive % 180 == 0) {
            Vec3 vel = player.getDeltaMovement();
            boolean movingOnWater = isStandingOnWaterSurface(player) && (vel.x * vel.x + vel.z * vel.z) > 1.0E-4D;
            boolean climbingWall = wallActive && Math.abs(vel.y) > 1.0E-3D;
            if (movingOnWater || climbingWall) {
                Identifier reg = getRegistryName();
                if (reg != null) {
                    ninjaData.incrementJutsuMastery(reg, true);
                }
            }
        }
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
        if (player == null || ninjaData == null || !player.level().isClientSide()) {
            return;
        }
        applyMovementPhysics(player, ninjaData, true);
    }

    private boolean applyMovementPhysics(Player player, INinjaData ninjaData, boolean isClientSide) {
        if (player.isSpectator() || player.getAbilities().flying) {
            return false;
        }
        updateShiftHoldTicks(player.getUUID(), player.isShiftKeyDown(), isClientSide);
        WaterChecks checks = checkSteadyNormalFastPush(player);

        // Priority 1: Wall Walking takes precedence over Water Walking so players can climb shore walls directly from water.
        if (WallWalkPhysicsHelper.applyWallWalkPhysics(player, ninjaData, this, isClientSide)) {
            return true;
        }

        // Priority 2: Water Walking (only reached when not actively clinging to a wall).
        WaterSurfacePhysicsHelper.applyWaterSurfacePhysics(player, ninjaData, this, checks, isClientSide);
        return false;
    }

    // --- Public Delegating API (Water Surface & Diving) ---

    public static boolean isIntentionalWaterDive(boolean shiftDown, int shiftHoldTicks) {
        return WaterSurfacePhysicsHelper.isIntentionalWaterDive(shiftDown, shiftHoldTicks);
    }

    public static double computeSurfaceSnapY(double playerY, double waterSurfaceY) {
        return WaterSurfacePhysicsHelper.computeSurfaceSnapY(playerY, waterSurfaceY);
    }

    public static int updateShiftHoldTicks(@Nullable UUID playerId, boolean shiftDown, boolean isClientSide) {
        return WaterWalkStateTracker.updateShiftHoldTicks(playerId, shiftDown, isClientSide);
    }

    public static int getShiftHoldTicks(@Nullable UUID playerId, boolean isClientSide) {
        return WaterWalkStateTracker.getShiftHoldTicks(playerId, isClientSide);
    }

    public static boolean isPlayerIntentionallyDiving(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.isPlayerIntentionallyDiving(player);
    }

    public static boolean hasActiveWaterWalk(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.hasActiveWaterWalk(player);
    }

    @Nullable
    public static Double findWaterSurfaceY(@Nullable Level level, double x, double y, double z) {
        return WaterSurfacePhysicsHelper.findWaterSurfaceY(level, x, y, z);
    }

    public static boolean isOnWaterSurfaceRaw(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.isOnWaterSurfaceRaw(player);
    }

    @Nullable
    public static Double getActiveWaterSurfaceY(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.getActiveWaterSurfaceY(player);
    }

    public static boolean isWaterWalkSurfaceActive(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.isWaterWalkSurfaceActive(player);
    }

    public static boolean isStandingOnWaterSurface(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.isStandingOnWaterSurface(player);
    }

    // --- Public Delegating API (Wall Walking & Wall Jumping) ---

    public static boolean isEligibleForWallJump(boolean onGround, boolean onWaterSurface,
                                                boolean clingingToWall, boolean aboveSurface) {
        return WallWalkPhysicsHelper.isEligibleForWallJump(onGround, onWaterSurface, clingingToWall, aboveSurface);
    }

    public static boolean isAboveSupportingSurface(@Nullable Player player) {
        return WallWalkPhysicsHelper.isAboveSupportingSurface(player);
    }

    public static boolean isWallWalkActive(boolean waterWalkActive, boolean crouching,
                                           boolean inWater, boolean horizontalCollisionOrWall) {
        return WallWalkPhysicsHelper.isWallWalkActive(waterWalkActive, crouching, inWater, horizontalCollisionOrWall);
    }

    public static boolean isAllowedWallBlock(@Nullable Block block, @Nullable String registryPath) {
        return WallWalkPhysicsHelper.isAllowedWallBlock(block, registryPath);
    }

    public static boolean isClimbableWallBlock(@Nullable Level level, @Nullable BlockPos pos) {
        return WallWalkPhysicsHelper.isClimbableWallBlock(level, pos);
    }

    public static boolean isIntentionalWallAttach(boolean onGround, boolean movingTowardWall, int contactTicks) {
        return WallWalkPhysicsHelper.isIntentionalWallAttach(onGround, movingTowardWall, contactTicks);
    }

    public static boolean isMovingIntoWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput, float strafeInput) {
        return WallWalkPhysicsHelper.isMovingIntoWall(wallNormal, lookAngle, forwardInput, strafeInput);
    }

    public static boolean isStandingAgainstTwoBlockWall(@Nullable Player player) {
        return WallWalkPhysicsHelper.isStandingAgainstTwoBlockWall(player);
    }

    public static boolean isTouchingClimbableWall(@Nullable Player player) {
        return WallWalkPhysicsHelper.isTouchingClimbableWall(player);
    }

    public static boolean canWallWalk(@Nullable Player player) {
        return WallWalkPhysicsHelper.canWallWalk(player);
    }

    public static boolean shouldClimbWall(float zza, boolean horizontalCollision, double horizontalSpeedSqr) {
        return WallWalkPhysicsHelper.shouldClimbWall(zza, horizontalCollision, horizontalSpeedSqr);
    }

    public static double computeWallWalkYSpeed(boolean isClientSide, double currentYSpeed, float zza,
                                               boolean horizontalCollision, double horizontalSpeedSqr) {
        return WallWalkPhysicsHelper.computeWallWalkYSpeed(
                isClientSide, currentYSpeed, zza, horizontalCollision, horizontalSpeedSqr);
    }

    public static boolean shouldDetachFromWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput) {
        return WallWalkPhysicsHelper.shouldDetachFromWall(wallNormal, lookAngle, forwardInput);
    }

    public static Vec3 computeWallWalkVelocity(Vec3 wallNormal, Vec3 lookAngle,
                                               float forwardInput, float strafeInput,
                                               float pitchDeg, double moveSpeed) {
        return WallWalkPhysicsHelper.computeWallWalkVelocity(
                wallNormal, lookAngle, forwardInput, strafeInput, pitchDeg, moveSpeed);
    }

    public static boolean shouldLedgeVault(boolean solidAtFeet, boolean solidAtUpperBody, double vy, float zza) {
        return WallWalkPhysicsHelper.shouldLedgeVault(solidAtFeet, solidAtUpperBody, vy, zza);
    }

    public static Vec3 computeWallJumpVelocity(Vec3 wallNormal, Vec3 lookDirection) {
        return WallWalkPhysicsHelper.computeWallJumpVelocity(wallNormal, lookDirection);
    }

    public static Vec3 findWallNormal(@Nullable Player player) {
        return WallWalkPhysicsHelper.findWallNormal(player);
    }

    // --- Public Delegating API (State & Server-Authoritative Anti-Kick) ---

    public static boolean isActivelyClingingToWall(@Nullable Player player) {
        return player != null && WaterWalkStateTracker.isActivelyClingingToWall(
                player.getUUID(), player.level().isClientSide());
    }

    public static boolean isActivelyClingingToWall(@Nullable UUID playerId, boolean isClientSide) {
        return WaterWalkStateTracker.isActivelyClingingToWall(playerId, isClientSide);
    }

    public static boolean isActivelyClingingToWall(@Nullable UUID playerId) {
        return WaterWalkStateTracker.isActivelyClingingToWall(playerId, false);
    }

    public static boolean isOnWallDetachCooldown(@Nullable UUID playerId, long currentTick) {
        return WaterWalkStateTracker.isOnWallDetachCooldown(playerId, currentTick, false);
    }

    public static boolean isOnWallDetachCooldown(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        return WaterWalkStateTracker.isOnWallDetachCooldown(playerId, currentTick, isClientSide);
    }

    public static void recordWallDetach(@Nullable UUID playerId, long currentTick) {
        WaterWalkStateTracker.recordWallDetach(playerId, currentTick, false);
    }

    public static void recordWallDetach(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        WaterWalkStateTracker.recordWallDetach(playerId, currentTick, isClientSide);
    }

    public static void recordWallChakraConsumption(@Nullable UUID playerId, long gameTime) {
        WaterWalkStateTracker.recordWallChakraConsumption(playerId, gameTime);
    }

    public static boolean hasRecentWallChakraConsumption(@Nullable UUID playerId, long currentTick) {
        return WaterWalkStateTracker.hasRecentWallChakraConsumption(playerId, currentTick);
    }

    public static boolean shouldForgiveWallWalkFloating(boolean waterWalkToggleActive,
                                                        boolean touchingClimbableWall,
                                                        boolean activelyClingingOnServer,
                                                        boolean creativeMode,
                                                        boolean recentChakraConsumed) {
        return WallWalkPhysicsHelper.shouldForgiveWallWalkFloating(
                waterWalkToggleActive, touchingClimbableWall, activelyClingingOnServer, creativeMode, recentChakraConsumed);
    }

    public static boolean isEligibleForAntiKickGuard(boolean flying,
                                                     boolean spectator,
                                                     boolean passenger,
                                                     boolean alive,
                                                     boolean deadOrDying,
                                                     boolean sleeping) {
        return !flying && !spectator && !passenger && alive && !deadOrDying && !sleeping;
    }

    public static boolean hasServerAuthoritativeWallWalkForgiveness(@Nullable Player player) {
        return WallWalkPhysicsHelper.hasServerAuthoritativeWallWalkForgiveness(player);
    }

    public static boolean hasServerAuthoritativeWaterWalkForgiveness(@Nullable Player player) {
        return WaterSurfacePhysicsHelper.hasServerAuthoritativeWaterWalkForgiveness(player);
    }

    public static boolean canWallJump(UUID playerId, long currentTick, float stamina) {
        return WaterWalkStateTracker.canWallJump(playerId, currentTick, stamina);
    }

    public static void recordWallJump(UUID playerId, long currentTick) {
        WaterWalkStateTracker.recordWallJump(playerId, currentTick);
    }

    public static void clearWallJumpState(UUID playerId) {
        WaterWalkStateTracker.clearPlayerState(playerId);
    }

    public static void clearAllClientState() {
        WaterWalkStateTracker.clearAllClientState();
    }

    public static void clearAllState() {
        WaterWalkStateTracker.clearAllState();
    }
}
