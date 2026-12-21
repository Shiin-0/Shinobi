package com.hamzazengin.shinobi.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Shared contract for chakra-using mobs and clones capable of walking on water surfaces
 * ({@code Suimen Hoko}). Always active while the entity is alive and conscious — even
 * when spawned or knocked underwater, {@link ShinobiWaterWalkHelper#tickWaterWalk(Mob)}
 * smoothly lifts it back to the water surface without pinning it below.
 */
public interface ChakraWaterWalker {

    default boolean canWalkOnWater() {
        if (this instanceof Mob mob) {
            return mob.isAlive()
                    && !mob.isSpectator()
                    && !mob.isNoAi();
        }
        return false;
    }

    /**
     * Emits lightweight, rate-limited ripple particles (every 5 ticks) when moving on a water surface.
     */
    static void spawnWaterWalkRipples(Mob mob) {
        if (mob == null || mob.tickCount % 5 != 0 || !(mob.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(mob instanceof ChakraWaterWalker walker) || !walker.canWalkOnWater() || mob.isInWater()) {
            return;
        }
        Vec3 motion = mob.getDeltaMovement();
        if (motion.x * motion.x + motion.z * motion.z < 1.0E-4D) {
            return;
        }
        BlockPos below = BlockPos.containing(mob.getX(), mob.getY() - 0.15D, mob.getZ());
        if (serverLevel.getFluidState(below).is(FluidTags.WATER)) {
            serverLevel.sendParticles(
                    ParticleTypes.SPLASH,
                    mob.getX(), mob.getY() + 0.05D, mob.getZ(),
                    2, 0.22D, 0.02D, 0.22D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT
            );
        }
    }
}
