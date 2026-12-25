package com.hamzazengin.shinobi.abilities.utility;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.NarutoAbilities;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.NarutoConfig;
import com.hamzazengin.shinobi.events.PlayerEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Toggleable utility technique enabling both water surface walking ({@code Suimen Hoko})
 * and vertical wall/tree climbing ({@code Ki Nobori}).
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

    public static final int WALL_CHAKRA_CONSUME_MAX_STALE_TICKS = 2;

    private static final DustParticleOptions WALL_CHAKRA_DUST = new DustParticleOptions(0xFF7DD3FC, 0.45F);
    private static final Map<UUID, Long> LAST_WALL_JUMP_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_WALL_CHAKRA_CONSUME_TICK = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> SERVER_WALL_DETACH_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_WALL_CONTACT_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SERVER_SHIFT_HOLD_TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> SERVER_ACTIVELY_CLINGING_WALL = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, Long> CLIENT_WALL_DETACH_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_WALL_CONTACT_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_SHIFT_HOLD_TICKS = new ConcurrentHashMap<>();
    private static final Set<UUID> CLIENT_ACTIVELY_CLINGING_WALL = ConcurrentHashMap.newKeySet();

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
                    player.getItemBySlot(EquipmentSlot.HEAD).getItem());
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
                SERVER_ACTIVELY_CLINGING_WALL.remove(player.getUUID());
                LAST_WALL_CHAKRA_CONSUME_TICK.remove(player.getUUID());
            }
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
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
        if (player == null || player.isSpectator() || isPlayerIntentionallyDiving(player)) {
            return new WaterChecks(false, false, false);
        }
        Level level = player.level();
        BlockPos feetPos = BlockPos.containing(player.getX(), player.getY() - 0.1D, player.getZ());
        BlockPos waistPos = BlockPos.containing(player.getX(), player.getY() + 0.4D, player.getZ());
        BlockPos chestPos = BlockPos.containing(player.getX(), player.getY() + 0.9D, player.getZ());

        boolean pushFast = triggerWaterWalk(level, chestPos);
        boolean pushNormal = !pushFast && triggerWaterWalk(level, waistPos);
        boolean steady = !pushFast && !pushNormal && triggerWaterWalk(level, feetPos);
        return new WaterChecks(steady, pushFast, pushNormal);
    }

    public boolean triggerWaterWalk(@Nullable Level level, @Nullable BlockPos blockPos) {
        if (level == null || blockPos == null) {
            return false;
        }
        return isWalkableWaterFluid(level.getFluidState(blockPos));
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
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            } else if (!moving && ticksActive % 14 == 0) {
                serverLevel.sendParticles(WALL_CHAKRA_DUST,
                        player.getX(), player.getY() + 0.06D, player.getZ(),
                        1, 0.10D, 0.02D, 0.10D, 0.001D,
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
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
        Vec3 motion = player.getDeltaMovement();
        double vx = motion.x;
        double vy = motion.y;
        double vz = motion.z;

        // Priority 1: Wall Walking takes precedence over Water Walking so players can climb shore walls directly from water.
        if (canWallWalk(player)) {
            Vec3 wallNormal = findWallNormal(player);
            boolean detachedThisTick = false;
            if (isClientSide && shouldDetachFromWall(wallNormal, player.getLookAngle(), player.zza)) {
                recordWallDetach(player.getUUID(), player.level().getGameTime(), true);
                detachedThisTick = true;
            }
            if (!detachedThisTick) {
                boolean alreadyClinging = isActivelyClingingToWall(player.getUUID(), isClientSide);
                boolean shouldAttach = alreadyClinging;
                if (!alreadyClinging) {
                    if (!isOnWallDetachCooldown(player.getUUID(), player.level().getGameTime(), isClientSide)
                            && isStandingAgainstTwoBlockWall(player)) {
                        int contactTicks = incrementWallContactTicks(player.getUUID(), isClientSide);
                        boolean movingTowardWall = isMovingIntoWall(wallNormal, player.getLookAngle(), player.zza, player.xxa);
                        shouldAttach = isIntentionalWallAttach(player.onGround(), movingTowardWall, contactTicks);
                    } else {
                        resetWallContactTicks(player.getUUID(), isClientSide);
                    }
                }
                if (shouldAttach) {
                    clingingWallSet(isClientSide).add(player.getUUID());
                    if (isClientSide) {
                        double powerMult = Ability.getPowerMultiplier(ninjaData.getAbilityMastery(this));
                        double moveSpeed = WALL_WALK_SPEED * (1.0D + (powerMult - 1.0D) * 0.2D);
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
            if (player.isShiftKeyDown() && isActivelyClingingToWall(player.getUUID(), isClientSide)) {
                recordWallDetach(player.getUUID(), player.level().getGameTime(), isClientSide);
            } else {
                clingingWallSet(isClientSide).remove(player.getUUID());
                resetWallContactTicks(player.getUUID(), isClientSide);
            }
        }

        // Priority 2: Water Walking (only reached when not actively clinging to a wall).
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
                    return false;
                }
            }
        }

        if (checks.pushUpFast()) {
            vy = Math.min(0.6D, vy + 0.2D);
            player.resetFallDistance();
            player.setDeltaMovement(vx, vy, vz);
            return false;
        }
        if (checks.pushUpNormal()) {
            vy = Math.min(0.2D, vy + 0.1D);
            player.resetFallDistance();
            player.setDeltaMovement(vx, vy, vz);
            return false;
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
            double powerMult = Ability.getPowerMultiplier(ninjaData.getAbilityMastery(this));
            double masterySpeedBonus = 1.0D + (powerMult - 1.0D) * 0.25D;
            double speedScale = Math.max(0.25D, NarutoConfig.waterWalkSpeed) * masterySpeedBonus;
            if (isClientSide && speedScale > 1.0D) {
                double horizSqr = vx * vx + vz * vz;
                if (horizSqr > 1.0E-6D && horizSqr < 0.25D) {
                    double boost = Math.min(1.06D, 1.0D + (speedScale - 1.0D) * 0.15D);
                    vx *= boost;
                    vz *= boost;
                }
            }
            player.setDeltaMovement(vx, vy, vz);
            return false;
        }

        return false;
    }

    public static boolean isIntentionalWaterDive(boolean shiftDown, int shiftHoldTicks) {
        return shiftDown && shiftHoldTicks >= DIVE_SHIFT_HOLD_TICKS;
    }

    public static double computeSurfaceSnapY(double playerY, double waterSurfaceY) {
        double depth = waterSurfaceY - playerY;
        if (depth > 0.0D && depth <= SURFACE_SNAP_MAX_DEPTH) {
            return waterSurfaceY;
        }
        return playerY;
    }

    /**
     * Updates side-isolated Shift hold ticks for water-dive detection so integrated-server
     * client and server threads never double-increment the same player entry.
     */
    public static int updateShiftHoldTicks(@Nullable UUID playerId, boolean shiftDown, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        Map<UUID, Integer> map = shiftHoldMap(isClientSide);
        if (shiftDown) {
            return map.merge(playerId, 1, (cur, add) -> Math.min(40, cur + add));
        }
        map.remove(playerId);
        return 0;
    }

    public static int getShiftHoldTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        return shiftHoldMap(isClientSide).getOrDefault(playerId, 0);
    }

    public static boolean isPlayerIntentionallyDiving(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        boolean isClientSide = player.level().isClientSide();
        if (!player.isShiftKeyDown()) {
            shiftHoldMap(isClientSide).remove(player.getUUID());
            return false;
        }
        return isIntentionalWaterDive(true, getShiftHoldTicks(player.getUUID(), isClientSide));
    }

    public static boolean hasActiveWaterWalk(@Nullable Player player) {
        if (player == null || player.isSpectator() || isPlayerIntentionallyDiving(player)) {
            return false;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        return data.isWaterWalkActive()
                || data.getToggleAbilityData().hasToggleAbility(NarutoAbilities.WATER_WALK.getId());
    }

    /**
     * Finds the actual top Y coordinate of the water surface at the player's XZ column
     * within [-1.0, +1.0] vertical blocks of {@code y}. Returns {@code null} if not over water.
     */
    @Nullable
    public static Double findWaterSurfaceY(@Nullable Level level, double x, double y, double z) {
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
            if (isWalkableWaterFluid(fluid)) {
                FluidState above = level.getFluidState(cursor.above());
                if (!isWalkableWaterFluid(above)) {
                    return by + (double) fluid.getHeight(level, cursor);
                }
            }
        }
        return null;
    }

    /**
     * Checks raw proximity to the water surface without considering wall-cling state.
     * Used internally by wall detection so standing on water (y ~ 0.875-0.95) never blocks shore wall attachment.
     */
    public static boolean isOnWaterSurfaceRaw(@Nullable Player player) {
        if (!hasActiveWaterWalk(player)) {
            return false;
        }
        Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY == null) {
            return false;
        }
        double delta = player.getY() - surfaceY;
        return delta >= -SURFACE_SNAP_MAX_DEPTH && delta <= 0.35D;
    }

    /**
     * Single source of truth for whether the player is actively supported on the water surface
     * (used by physics, 3D water chakra ring renderer, and mini water status icon).
     * Always returns {@code null} while actively clinging to a wall so water ring/icon yield immediately.
     */
    @Nullable
    public static Double getActiveWaterSurfaceY(@Nullable Player player) {
        if (!hasActiveWaterWalk(player) || isActivelyClingingToWall(player)) {
            return null;
        }
        Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY == null) {
            return null;
        }
        double delta = player.getY() - surfaceY;
        if (delta >= -SURFACE_SNAP_MAX_DEPTH && delta <= 0.35D) {
            return surfaceY;
        }
        return null;
    }

    public static boolean isWaterWalkSurfaceActive(@Nullable Player player) {
        return getActiveWaterSurfaceY(player) != null;
    }

    public static boolean isStandingOnWaterSurface(@Nullable Player player) {
        return isWaterWalkSurfaceActive(player);
    }

    public static boolean isEligibleForWallJump(boolean onGround, boolean onWaterSurface,
                                                boolean clingingToWall, boolean aboveSurface) {
        return !onGround && !onWaterSurface && clingingToWall && aboveSurface;
    }

    /**
     * Returns true when the player is at least {@link #WALL_JUMP_MIN_CLEARANCE} blocks above
     * any solid ground or water surface beneath them.
     */
    public static boolean isAboveSupportingSurface(@Nullable Player player) {
        if (player == null || player.onGround()) {
            return false;
        }
        Double surfaceY = findWaterSurfaceY(player.level(), player.getX(), player.getY(), player.getZ());
        if (surfaceY != null && (player.getY() - surfaceY) <= WALL_JUMP_MIN_CLEARANCE) {
            return false;
        }
        AABB box = player.getBoundingBox();
        AABB belowProbe = new AABB(box.minX + 0.05D, box.minY - WALL_JUMP_MIN_CLEARANCE, box.minZ + 0.05D,
                box.maxX - 0.05D, box.minY, box.maxZ - 0.05D);
        for (VoxelShape shape : player.level().getBlockCollisions(player, belowProbe)) {
            if (!shape.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static boolean isWallWalkActive(boolean waterWalkActive, boolean crouching,
                                           boolean inWater, boolean horizontalCollisionOrWall) {
        return waterWalkActive && !crouching && !inWater && horizontalCollisionOrWall;
    }

    /**
     * Pure block-type filter rejecting stairs, slabs, fences, walls, doors, trapdoors,
     * cross-collision panes/bars, and mod furniture/decoration blocks.
     */
    public static boolean isAllowedWallBlock(@Nullable Block block, @Nullable String registryPath) {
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

    public static boolean isClimbableWallBlock(@Nullable Level level, @Nullable BlockPos pos) {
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

    public static boolean isIntentionalWallAttach(boolean onGround, boolean movingTowardWall, int contactTicks) {
        if (!onGround) {
            return true;
        }
        return movingTowardWall && contactTicks >= WALL_INTENTIONAL_CONTACT_TICKS;
    }

    public static boolean isMovingIntoWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput, float strafeInput) {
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
        return move.normalize().dot(normal) <= WALL_INTENTIONAL_DOT_THRESHOLD;
    }

    public static boolean isStandingAgainstTwoBlockWall(@Nullable Player player) {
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

    public static boolean isTouchingClimbableWall(@Nullable Player player) {
        if (player == null || player.isSpectator() || player.isShiftKeyDown()
                || (player.isInWater() && !isOnWaterSurfaceRaw(player)) || player.getAbilities().flying) {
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

    public static boolean canWallWalk(@Nullable Player player) {
        if (player == null || player.isSpectator() || player.getAbilities().flying) {
            return false;
        }
        boolean submerged = player.isInWater() && !isOnWaterSurfaceRaw(player);
        return isWallWalkActive(
                hasActiveWaterWalk(player),
                player.isShiftKeyDown(),
                submerged,
                isTouchingClimbableWall(player)
        );
    }

    public static boolean shouldClimbWall(float zza, boolean horizontalCollision, double horizontalSpeedSqr) {
        return zza > 0.05F || horizontalCollision || horizontalSpeedSqr > 1.0E-4D;
    }

    public static double computeWallWalkYSpeed(boolean isClientSide, double currentYSpeed, float zza,
                                               boolean horizontalCollision, double horizontalSpeedSqr) {
        if (isClientSide) {
            if (shouldClimbWall(zza, horizontalCollision, horizontalSpeedSqr)) {
                return Math.max(currentYSpeed, 0.28D);
            }
            return Math.max(0.0D, currentYSpeed);
        }
        return Math.max(0.0D, currentYSpeed);
    }

    /**
     * Returns true when the player looks away from the wall and presses forward to walk off cleanly.
     */
    public static boolean shouldDetachFromWall(Vec3 wallNormal, Vec3 lookAngle, float forwardInput) {
        if (wallNormal == null || lookAngle == null || forwardInput <= 0.05F) {
            return false;
        }
        Vec3 horizNormal = new Vec3(wallNormal.x, 0.0D, wallNormal.z);
        if (horizNormal.lengthSqr() < 1.0E-5D || lookAngle.lengthSqr() < 1.0E-5D) {
            return false;
        }
        return lookAngle.normalize().dot(horizNormal.normalize()) > 0.55D;
    }

    /**
     * Projects player movement input ({@code forwardInput}/{@code strafeInput}) and camera look direction
     * onto the vertical wall tangent plane so the player can move freely up, down, left, right, and diagonally.
     * Returns {@link Vec3#ZERO} when no movement keys are pressed so the player clings firmly without sliding.
     */
    public static Vec3 computeWallWalkVelocity(Vec3 wallNormal, Vec3 lookAngle,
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
        return velocity.subtract(normal.scale(WALL_STICKINESS));
    }

    public static boolean shouldLedgeVault(boolean solidAtFeet, boolean solidAtUpperBody, double vy, float zza) {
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

    public static Vec3 computeWallJumpVelocity(Vec3 wallNormal, Vec3 lookDirection) {
        Vec3 horizNormal = wallNormal != null ? new Vec3(wallNormal.x, 0.0D, wallNormal.z) : Vec3.ZERO;
        if (horizNormal.lengthSqr() > 1.0E-4D) {
            horizNormal = horizNormal.normalize();
        }
        Vec3 horizLook = lookDirection != null ? new Vec3(lookDirection.x, 0.0D, lookDirection.z) : Vec3.ZERO;
        if (horizLook.lengthSqr() > 1.0E-4D) {
            horizLook = horizLook.normalize();
        }
        Vec3 push = horizNormal.scale(WALL_JUMP_HORIZONTAL_SPEED).add(horizLook.scale(0.20D));
        return new Vec3(push.x, WALL_JUMP_VERTICAL_SPEED, push.z);
    }

    public static Vec3 findWallNormal(@Nullable Player player) {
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

    private static Set<UUID> clingingWallSet(boolean isClientSide) {
        return isClientSide ? CLIENT_ACTIVELY_CLINGING_WALL : SERVER_ACTIVELY_CLINGING_WALL;
    }

    private static Map<UUID, Long> wallDetachMap(boolean isClientSide) {
        return isClientSide ? CLIENT_WALL_DETACH_UNTIL_TICK : SERVER_WALL_DETACH_UNTIL_TICK;
    }

    private static Map<UUID, Integer> wallContactMap(boolean isClientSide) {
        return isClientSide ? CLIENT_WALL_CONTACT_TICKS : SERVER_WALL_CONTACT_TICKS;
    }

    private static Map<UUID, Integer> shiftHoldMap(boolean isClientSide) {
        return isClientSide ? CLIENT_SHIFT_HOLD_TICKS : SERVER_SHIFT_HOLD_TICKS;
    }

    public static boolean isActivelyClingingToWall(@Nullable Player player) {
        return player != null && isActivelyClingingToWall(player.getUUID(), player.level().isClientSide());
    }

    public static boolean isActivelyClingingToWall(@Nullable UUID playerId, boolean isClientSide) {
        return playerId != null && clingingWallSet(isClientSide).contains(playerId);
    }

    public static boolean isActivelyClingingToWall(@Nullable UUID playerId) {
        return isActivelyClingingToWall(playerId, false);
    }

    public static boolean isOnWallDetachCooldown(@Nullable UUID playerId, long currentTick) {
        return isOnWallDetachCooldown(playerId, currentTick, false);
    }

    public static boolean isOnWallDetachCooldown(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        if (playerId == null) {
            return false;
        }
        Map<UUID, Long> map = wallDetachMap(isClientSide);
        Long until = map.get(playerId);
        if (until == null) {
            return false;
        }
        if (currentTick >= until) {
            map.remove(playerId);
            return false;
        }
        return true;
    }

    public static void recordWallDetach(@Nullable UUID playerId, long currentTick) {
        recordWallDetach(playerId, currentTick, false);
    }

    public static void recordWallDetach(@Nullable UUID playerId, long currentTick, boolean isClientSide) {
        if (playerId == null) {
            return;
        }
        clingingWallSet(isClientSide).remove(playerId);
        wallContactMap(isClientSide).remove(playerId);
        wallDetachMap(isClientSide).put(playerId, currentTick + WALL_DETACH_COOLDOWN_TICKS);
        if (!isClientSide) {
            LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
        }
    }

    private static int incrementWallContactTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId == null) {
            return 0;
        }
        return wallContactMap(isClientSide).merge(playerId, 1, Integer::sum);
    }

    private static void resetWallContactTicks(@Nullable UUID playerId, boolean isClientSide) {
        if (playerId != null) {
            wallContactMap(isClientSide).remove(playerId);
        }
    }

    public static void recordWallChakraConsumption(@Nullable UUID playerId, long gameTime) {
        if (playerId != null) {
            LAST_WALL_CHAKRA_CONSUME_TICK.put(playerId, gameTime);
        }
    }

    public static boolean hasRecentWallChakraConsumption(@Nullable UUID playerId, long currentTick) {
        if (playerId == null) {
            return false;
        }
        Long lastTick = LAST_WALL_CHAKRA_CONSUME_TICK.get(playerId);
        if (lastTick == null) {
            return false;
        }
        long age = currentTick - lastTick;
        if (age < 0L || age > WALL_CHAKRA_CONSUME_MAX_STALE_TICKS) {
            if (age > WALL_CHAKRA_CONSUME_MAX_STALE_TICKS) {
                LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
            }
            return false;
        }
        return true;
    }

    /**
     * Pure server-authoritative predicate for wall-walk anti-kick forgiveness.
     * Requires active toggle, valid full-block wall contact, active server-side cling,
     * and either creative mode or ongoing server-side chakra consumption.
     */
    public static boolean shouldForgiveWallWalkFloating(boolean waterWalkToggleActive,
                                                        boolean touchingClimbableWall,
                                                        boolean activelyClingingOnServer,
                                                        boolean creativeMode,
                                                        boolean recentChakraConsumed) {
        return waterWalkToggleActive
                && touchingClimbableWall
                && activelyClingingOnServer
                && (creativeMode || recentChakraConsumed);
    }

    /**
     * Server-authoritative check used by {@code ServerGamePacketListenerImplMixin} to forgive
     * vanilla floating kicks only while the player is genuinely wall-walking with active chakra drain.
     */
    public static boolean hasServerAuthoritativeWallWalkForgiveness(@Nullable Player player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        boolean toggleActive = hasActiveWaterWalk(player);
        boolean wallContact = canWallWalk(player);
        boolean clinging = isActivelyClingingToWall(player.getUUID(), false);
        boolean recentChakra = hasRecentWallChakraConsumption(player.getUUID(), player.level().getGameTime());
        return shouldForgiveWallWalkFloating(toggleActive, wallContact, clinging, player.isCreative(), recentChakra);
    }

    /**
     * Server-authoritative check used by {@code ServerGamePacketListenerImplMixin} to forgive
     * vanilla floating / standing-on-air checks only while actively supported on a water surface.
     */
    public static boolean hasServerAuthoritativeWaterWalkForgiveness(@Nullable Player player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }
        return hasActiveWaterWalk(player) && isStandingOnWaterSurface(player);
    }

    public static boolean canWallJump(UUID playerId, long currentTick, float stamina) {
        if (playerId == null || stamina < WALL_JUMP_STAMINA_COST) {
            return false;
        }
        long last = LAST_WALL_JUMP_TICK.getOrDefault(playerId, Long.MIN_VALUE);
        return last == Long.MIN_VALUE || (currentTick - last) >= WALL_JUMP_COOLDOWN_TICKS;
    }

    public static void recordWallJump(UUID playerId, long currentTick) {
        if (playerId != null) {
            LAST_WALL_JUMP_TICK.put(playerId, currentTick);
        }
    }

    public static void clearWallJumpState(UUID playerId) {
        if (playerId != null) {
            LAST_WALL_JUMP_TICK.remove(playerId);
            LAST_WALL_CHAKRA_CONSUME_TICK.remove(playerId);
            SERVER_WALL_DETACH_UNTIL_TICK.remove(playerId);
            SERVER_WALL_CONTACT_TICKS.remove(playerId);
            SERVER_SHIFT_HOLD_TICKS.remove(playerId);
            SERVER_ACTIVELY_CLINGING_WALL.remove(playerId);
            CLIENT_WALL_DETACH_UNTIL_TICK.remove(playerId);
            CLIENT_WALL_CONTACT_TICKS.remove(playerId);
            CLIENT_SHIFT_HOLD_TICKS.remove(playerId);
            CLIENT_ACTIVELY_CLINGING_WALL.remove(playerId);
        }
    }

    public static void clearAllClientState() {
        CLIENT_WALL_DETACH_UNTIL_TICK.clear();
        CLIENT_WALL_CONTACT_TICKS.clear();
        CLIENT_SHIFT_HOLD_TICKS.clear();
        CLIENT_ACTIVELY_CLINGING_WALL.clear();
    }

    public static void clearAllState() {
        LAST_WALL_JUMP_TICK.clear();
        LAST_WALL_CHAKRA_CONSUME_TICK.clear();
        SERVER_WALL_DETACH_UNTIL_TICK.clear();
        SERVER_WALL_CONTACT_TICKS.clear();
        SERVER_SHIFT_HOLD_TICKS.clear();
        SERVER_ACTIVELY_CLINGING_WALL.clear();
        clearAllClientState();
    }
}
