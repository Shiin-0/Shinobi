package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Predicate;

/**
 * Kawarimi (Substitution Technique)
 * Silently swaps the caster with a short-lived decoy clone and teleports to a guaranteed
 * safe open space without particles, sounds, or wooden logs.
 */
public class KawarimiJutsuAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.capabilities.NinjaRank getDefaultRequiredRank() {
        return com.hamzazengin.shinobi.capabilities.NinjaRank.ACADEMY_STUDENT;
    }

    @Override
    public float getDefaultChakraCost() {
        return 15.0f;
    }

    @Override
    public float getDefaultStaminaCost() {
        return 5.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 100;
    }

    public static double getScaledTeleportDistance(int mastery) {
        double t = Mth.clamp(mastery / 100.0, 0.0, 1.0);
        return Mth.lerp(t, ShinobiConfig.kawarimiMaxDistance, ShinobiConfig.kawarimiMinDistance);
    }

    public static int getScaledCooldownTicks(int mastery) {
        float t = Mth.clamp(mastery / 100.0f, 0.0f, 1.0f);
        return Math.round(Mth.lerp(t, ShinobiConfig.kawarimiMaxCooldownTicks, ShinobiConfig.kawarimiMinCooldownTicks));
    }

    @Override
    public int getScaledCooldown(int baseCooldown, int mastery) {
        if (baseCooldown <= 0) {
            return 0;
        }
        // The config range acts as a mastery curve: the base cooldown (JSON) is scaled by
        // kawarimiMin/MaxCooldownTicks, so config edits stay functional.
        int cfgMax = Math.max(1, ShinobiConfig.kawarimiMaxCooldownTicks);
        float ratio = getScaledCooldownTicks(mastery) / (float) cfgMax;
        return Math.max(5, Math.round(baseCooldown * ratio));
    }

    @Override
    public int getScaledActivationDelay(int mastery) {
        float t = Mth.clamp(mastery / 100.0f, 0.0f, 1.0f);
        return Math.max(0, Math.round(Mth.lerp(t, ShinobiConfig.kawarimiMaxCastTicks, ShinobiConfig.kawarimiMinCastTicks)));
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), getStaminaCost(), 20);
    }

    /**
     * Verifies all 4 safety conditions for a candidate teleport position:
     * 1. Feet and head blocks have empty collision shapes and entity AABB has no collision.
     * 2. No fluid (water/lava) at feet or head.
     * 3. Solid ground exists within 1..3 blocks below.
     * 4. Zero wall suffocation risk.
     */
    public static boolean isSafeOpenSpace(Level level, Entity entity, BlockPos pos) {
        if (level == null || entity == null || pos == null) return false;
        BlockPos headPos = pos.above();
        BlockState feetState = level.getBlockState(pos);
        BlockState headState = level.getBlockState(headPos);

        if (!feetState.getCollisionShape(level, pos).isEmpty()
                || !headState.getCollisionShape(level, headPos).isEmpty()) {
            return false;
        }
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(headPos).isEmpty()) {
            return false;
        }

        // Verify solid floor within 1..3 blocks below
        boolean hasFloor = false;
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos below = pos.below(dy);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                hasFloor = true;
                break;
            }
        }
        if (!hasFloor) {
            return false;
        }

        // Check entity AABB collision at target center
        double cx = pos.getX() + 0.5;
        double cy = pos.getY();
        double cz = pos.getZ() + 0.5;
        float halfW = entity.getBbWidth() * 0.5f;
        AABB targetBox = new AABB(
                cx - halfW, cy, cz - halfW,
                cx + halfW, cy + entity.getBbHeight(), cz + halfW
        );
        return level.noCollision(entity, targetBox);
    }

    /**
     * Searches in an expanding horizontal & vertical spiral around targetCenter for a safe open space.
     * Returns null if no safe open space is found within maxRadius.
     */
    @Nullable
    public static Vec3 findSafeOpenPosition(Level level, Entity entity, Vec3 targetCenter, int maxRadius) {
        BlockPos anchor = BlockPos.containing(targetCenter.x, targetCenter.y, targetCenter.z);
        BlockPos found = findSafeOpenBlockPos(
                pos -> isSafeOpenSpace(level, entity, pos),
                anchor,
                maxRadius
        );
        if (found == null) return null;

        // Align directly onto the solid surface collision top below found
        double surfaceY = found.getY();
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos below = found.below(dy);
            var shape = level.getBlockState(below).getCollisionShape(level, below);
            if (!shape.isEmpty()) {
                surfaceY = below.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                break;
            }
        }
        return new Vec3(found.getX() + 0.5, surfaceY, found.getZ() + 0.5);
    }

    /**
     * Pure-coordinate spiral search helper (also unit-tested directly without requiring a live Level).
     */
    @Nullable
    public static BlockPos findSafeOpenBlockPos(Predicate<BlockPos> safetyCheck, BlockPos anchor, int maxRadius) {
        if (safetyCheck.test(anchor)) {
            return anchor;
        }
        int[] dyOrder = {0, 1, -1, 2, -2};
        for (int r = 1; r <= maxRadius; r++) {
            for (int dy : dyOrder) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                        BlockPos candidate = anchor.offset(dx, dy, dz);
                        if (safetyCheck.test(candidate)) {
                            return candidate;
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (player.level().isClientSide() || !(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        double distance = getScaledTeleportDistance(mastery);

        Vec3 oldPos = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 horizLook = new Vec3(look.x, 0, look.z);
        if (horizLook.lengthSqr() < 1e-4) {
            horizLook = new Vec3(0, 0, 1);
        } else {
            horizLook = horizLook.normalize();
        }

        // Escape backwards along horizontal facing
        Vec3 candidateCenter = oldPos.subtract(horizLook.scale(distance));
        Vec3 safePos = findSafeOpenPosition(serverLevel, player, candidateCenter, 6);

        if (safePos == null) {
            // Cancel teleport and refund exact deducted chakra so player is NEVER placed inside a wall
            this.refundActualChakraCost(player, ninjaData);
            com.hamzazengin.shinobi.network.ShinobiWarningSender.sendRoutine(player,
                    Component.translatable("jutsu.fail.notonground",
                            Component.translatable(this.getTranslationKey())).withStyle(ChatFormatting.GRAY));
            return;
        }

        // Spawn silent decoy ShadowCloneEntity at oldPos before teleporting
        ShadowCloneEntity decoy = ShinobiEntities.SHADOW_CLONE.get().create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if (decoy != null) {
            decoy.snapTo(oldPos.x, oldPos.y, oldPos.z, player.getYRot(), player.getXRot());
            decoy.yHeadRot = player.yHeadRot;
            decoy.yBodyRot = player.yBodyRot;
            decoy.setOwner(player);
            decoy.setMaxLifespan(40); // 2 seconds decoy
            decoy.setDecoyMode(true);
            decoy.copyActiveAbilitiesFrom(player, ninjaData);
            serverLevel.addFreshEntity(decoy);

            // Redirect nearby hostile mobs targeting the player onto the decoy
            AABB aggroBox = player.getBoundingBox().inflate(20.0D);
            List<Mob> nearbyMobs = serverLevel.getEntitiesOfClass(Mob.class, aggroBox,
                    m -> m.isAlive() && m.getTarget() == player);
            for (Mob mob : nearbyMobs) {
                mob.setTarget(decoy);
            }
        }

        // Silent server-authoritative teleport with synchronized velocity & ground collision state
        markTeleportGrace(player.getUUID(), serverLevel.getGameTime(), safePos.y);
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(safePos.x, safePos.y, safePos.z);
        player.setOnGround(true);
        player.verticalCollision = true;
        player.verticalCollisionBelow = true;
        player.resetFallDistance();
    }

    public static final int ANTI_KICK_GRACE_TICKS = 15;
    public static final double MAX_VERTICAL_RISE_BLOCKS = 3.0D;

    private record GraceWindow(long untilTick, double originY) {
    }

    private static final java.util.Map<java.util.UUID, GraceWindow> TELEPORT_GRACE_WINDOWS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void markTeleportGrace(@Nullable java.util.UUID playerId, long gameTime) {
        markTeleportGrace(playerId, gameTime, Double.NaN);
    }

    public static void markTeleportGrace(@Nullable java.util.UUID playerId, long gameTime, double targetY) {
        if (playerId != null) {
            TELEPORT_GRACE_WINDOWS.put(playerId, new GraceWindow(gameTime + ANTI_KICK_GRACE_TICKS, targetY));
        }
    }

    public static boolean hasAntiKickGrace(@Nullable java.util.UUID playerId, long gameTime) {
        return hasAntiKickGrace(playerId, gameTime, Double.NaN, false);
    }

    public static boolean hasAntiKickGrace(@Nullable java.util.UUID playerId, long gameTime,
                                           double currentY, boolean onGround) {
        if (playerId == null) {
            return false;
        }
        GraceWindow window = TELEPORT_GRACE_WINDOWS.get(playerId);
        if (window == null) {
            return false;
        }
        if (gameTime > window.untilTick() || onGround) {
            TELEPORT_GRACE_WINDOWS.remove(playerId);
            return false;
        }
        if (!Double.isNaN(window.originY()) && !Double.isNaN(currentY)
                && currentY > window.originY() + MAX_VERTICAL_RISE_BLOCKS) {
            return false;
        }
        return true;
    }

    public static void clearTeleportGrace(@Nullable java.util.UUID playerId) {
        if (playerId != null) {
            TELEPORT_GRACE_WINDOWS.remove(playerId);
        }
    }

    public static void clearAllGrace() {
        TELEPORT_GRACE_WINDOWS.clear();
    }
}
