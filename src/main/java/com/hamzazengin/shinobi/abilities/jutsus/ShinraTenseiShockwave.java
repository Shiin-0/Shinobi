package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages tick-sliced radial crater destruction and flying block debris for Shinra Tensei.
 * Performs zero work per server tick when no shockwaves are active and enforces
 * {@link WorldProtectionHelper#canModifyBlock(Level, BlockPos, Entity)} on every block.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShinraTenseiShockwave {

    public static final int WAVE_TICKS = 32;
    public static final int MAX_DEBRIS_PER_CAST = 28;
    public static final int MAX_BLOCKS_BROKEN_PER_TICK = 512;
    private static final int MAX_ACTIVE_WAVES = 32;
    private static final Identifier SHINRA_RING_EFFECT_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra_tensei_ring");

    static final class ShockwaveTask {
        final ResourceKey<Level> dimension;
        final Vec3 center;
        @Nullable
        final UUID casterId;
        final double maxRadius;
        int tickIndex = 0;
        int debrisSpawned = 0;

        ShockwaveTask(ResourceKey<Level> dimension, Vec3 center, @Nullable UUID casterId, double maxRadius) {
            this.dimension = dimension;
            this.center = center;
            this.casterId = casterId;
            this.maxRadius = maxRadius;
        }
    }

    private static final List<ShockwaveTask> ACTIVE_WAVES = new ArrayList<>();

    public static double computeDestructionRadius(int mastery) {
        return 8.0D + 22.0D * Ability.getMasteryProgress(mastery);
    }

    public static double computePushRadius(int mastery) {
        return 12.0D + 24.0D * Ability.getMasteryProgress(mastery);
    }

    public static float computeVisualScale(int mastery) {
        return (float) (computeDestructionRadius(mastery) / 8.0D);
    }

    public static float computeScaledDamage(float baseDamage, int mastery) {
        return (float) (baseDamage * (1.0F + 1.65F * Ability.getMasteryProgress(mastery)));
    }

    public static boolean isInsideCraterBowl(double dx, double dy, double dz, double radius) {
        if (radius <= 0.0D) {
            return false;
        }
        double horizSq = dx * dx + dz * dz;
        double rSq = radius * radius;
        if (horizSq > rSq) {
            return false;
        }
        double horizRatio = Math.sqrt(horizSq) / radius;
        double bottomY = -0.55D * radius * (1.0D - horizRatio * horizRatio);
        if (dy < bottomY || dy > radius * 0.75D) {
            return false;
        }
        return (horizSq + dy * dy) <= rSq;
    }

    public static boolean isBreakableBlock(@Nullable BlockState state, @Nullable BlockGetter level, @Nullable BlockPos pos) {
        if (state == null || state.isAir()) {
            return false;
        }
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        BlockGetter safeLevel = level != null ? level : EmptyBlockGetter.INSTANCE;
        BlockPos safePos = pos != null ? pos : BlockPos.ZERO;
        if (state.getDestroySpeed(safeLevel, safePos) < 0.0F) {
            return false;
        }
        return state.getBlock().getExplosionResistance() < 1200.0F;
    }

    public static void enqueue(@Nullable ServerLevel serverLevel, @Nullable Vec3 center,
                               @Nullable UUID casterId, double maxRadius) {
        if (serverLevel == null || serverLevel.isClientSide() || center == null || maxRadius <= 0.0D) {
            return;
        }
        synchronized (ACTIVE_WAVES) {
            if (ACTIVE_WAVES.size() >= MAX_ACTIVE_WAVES) {
                ACTIVE_WAVES.remove(0);
            }
            ACTIVE_WAVES.add(new ShockwaveTask(serverLevel.dimension(), center, casterId, maxRadius));
        }
    }

    public static int getActiveWaveCount() {
        synchronized (ACTIVE_WAVES) {
            return ACTIVE_WAVES.size();
        }
    }

    public static void clearActiveWavesForTest() {
        synchronized (ACTIVE_WAVES) {
            ACTIVE_WAVES.clear();
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        List<ShockwaveTask> snapshot;
        synchronized (ACTIVE_WAVES) {
            if (ACTIVE_WAVES.isEmpty()) {
                return;
            }
            snapshot = new ArrayList<>(ACTIVE_WAVES);
        }
        if (event == null) {
            return;
        }

        MinecraftServer server = event.getServer();
        List<ShockwaveTask> completed = new ArrayList<>();

        for (ShockwaveTask task : snapshot) {
            ServerLevel serverLevel = server.getLevel(task.dimension);
            if (serverLevel == null || task.tickIndex >= WAVE_TICKS) {
                completed.add(task);
                continue;
            }
            if (!processWaveTick(serverLevel, task)) {
                completed.add(task);
                continue;
            }
            task.tickIndex++;
            if (task.tickIndex >= WAVE_TICKS) {
                completed.add(task);
            }
        }

        if (!completed.isEmpty()) {
            synchronized (ACTIVE_WAVES) {
                ACTIVE_WAVES.removeAll(completed);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (ACTIVE_WAVES) {
            ACTIVE_WAVES.clear();
        }
    }

    private static boolean processWaveTick(ServerLevel serverLevel, ShockwaveTask task) {
        Entity caster = task.casterId != null ? serverLevel.getEntity(task.casterId) : null;
        if (task.casterId != null && caster == null) {
            // Abort wave if caster logged out, died/despawned, or changed dimension to prevent null-source protection bypass.
            return false;
        }

        double maxRadius = task.maxRadius;
        int tickIndex = task.tickIndex;
        double rPrev = maxRadius * ((double) tickIndex / WAVE_TICKS);
        double rCurr = maxRadius * ((double) (tickIndex + 1) / WAVE_TICKS);
        double rPrevSq = tickIndex == 0 ? -1.0D : (rPrev * rPrev);
        double rCurrSq = rCurr * rCurr;

        Vec3 center = task.center;

        int minX = (int) Math.floor(center.x - rCurr);
        int maxX = (int) Math.ceil(center.x + rCurr);
        int minZ = (int) Math.floor(center.z - rCurr);
        int maxZ = (int) Math.ceil(center.z + rCurr);
        int minY = Math.max(serverLevel.getMinY(), (int) Math.floor(center.y - Math.min(rCurr, 0.55D * maxRadius)));
        int maxY = Math.min(serverLevel.getMaxY() - 1, (int) Math.ceil(center.y + Math.min(rCurr, 0.75D * maxRadius)));

        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos abovePos = new BlockPos.MutableBlockPos();
        int debrisThisTick = 0;
        int brokenThisTick = 0;

        outer:
        for (int x = minX; x <= maxX; x++) {
            double dx = (x + 0.5D) - center.x;
            double dxSq = dx * dx;
            if (dxSq > rCurrSq) {
                continue;
            }
            for (int z = minZ; z <= maxZ; z++) {
                double dz = (z + 0.5D) - center.z;
                double horizSq = dxSq + dz * dz;
                if (horizSq > rCurrSq) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    double dy = (y + 0.5D) - center.y;
                    double distSq = horizSq + dy * dy;
                    if (distSq <= rPrevSq || distSq > rCurrSq) {
                        continue;
                    }
                    if (!isInsideCraterBowl(dx, dy, dz, maxRadius)) {
                        continue;
                    }

                    mutablePos.set(x, y, z);
                    if (!serverLevel.isLoaded(mutablePos)) {
                        continue;
                    }
                    BlockState state = serverLevel.getBlockState(mutablePos);
                    if (!isBreakableBlock(state, serverLevel, mutablePos)) {
                        continue;
                    }
                    BlockPos immutablePos = mutablePos.immutable();
                    if (!WorldProtectionHelper.canModifyBlock(serverLevel, immutablePos, caster)) {
                        continue;
                    }

                    abovePos.set(x, y + 1, z);
                    boolean canSpawnDebris = task.debrisSpawned < MAX_DEBRIS_PER_CAST
                            && debrisThisTick < 2
                            && !state.hasBlockEntity()
                            && (dy >= -0.5D || (serverLevel.isLoaded(abovePos) && serverLevel.getBlockState(abovePos).isAir()))
                            && serverLevel.getRandom().nextFloat() < 0.12F;

                    if (canSpawnDebris) {
                        FallingBlockEntity debris = FallingBlockEntity.fall(serverLevel, immutablePos, state);
                        debris.dropItem = false;
                        Vec3 outward = new Vec3(dx, 0.0D, dz);
                        Vec3 horizDir;
                        if (outward.lengthSqr() > 1.0E-4D) {
                            horizDir = outward.normalize();
                        } else {
                            double angle = serverLevel.getRandom().nextDouble() * Math.PI * 2.0D;
                            horizDir = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
                        }
                        double horizSpeed = 0.45D + serverLevel.getRandom().nextDouble() * 0.45D;
                        double upSpeed = 0.45D + serverLevel.getRandom().nextDouble() * 0.40D;
                        debris.setDeltaMovement(horizDir.x * horizSpeed, upSpeed, horizDir.z * horizSpeed);
                        debris.needsSync = true;
                        task.debrisSpawned++;
                        debrisThisTick++;
                    } else {
                        boolean isOuterShell = rCurr - Math.sqrt(distSq) <= 1.25D;
                        int flags = isOuterShell
                                ? (Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS)
                                : (Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        serverLevel.setBlock(immutablePos, Blocks.AIR.defaultBlockState(), flags);
                    }

                    brokenThisTick++;
                    if (brokenThisTick >= MAX_BLOCKS_BROKEN_PER_TICK) {
                        break outer;
                    }
                }
            }
        }

        emitWaveRingParticles(serverLevel, center, rCurr, tickIndex);
        return true;
    }

    private static void emitWaveRingParticles(ServerLevel serverLevel, Vec3 center, double radius, int tickIndex) {
        PacketDistributor.sendToPlayersNear(
                serverLevel,
                null,
                center.x,
                center.y,
                center.z,
                96.0D,
                new ClientJutsuEffectPacket(SHINRA_RING_EFFECT_ID, center, Vec3.ZERO, (float) radius, tickIndex)
        );
    }
}
