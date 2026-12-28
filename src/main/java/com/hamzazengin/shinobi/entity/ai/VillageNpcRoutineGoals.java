package com.hamzazengin.shinobi.entity.ai;

import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.block.TrainingDummyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Reusable ambient living-village AI goals shared by {@code ShinobiVillagerEntity} and {@code VillageNinjaEntity}:
 * home-anchor return, nighttime indoor shelter, idle {@link TrainingDummyBlock} practice, and lantern night patrol.
 */
public final class VillageNpcRoutineGoals {

    private VillageNpcRoutineGoals() {
    }

    /**
     * Gently steers an NPC back inside its anchored {@code homeRadius} whenever it drifts away.
     */
    public static final class ReturnToHomeGoal extends Goal {
        private final PathfinderMob mob;
        private final Supplier<BlockPos> homePosSupplier;
        private final IntSupplier homeRadiusSupplier;
        private final double speedModifier;
        private int cooldownTicks = 0;

        public ReturnToHomeGoal(PathfinderMob mob,
                                Supplier<BlockPos> homePosSupplier,
                                IntSupplier homeRadiusSupplier,
                                double speedModifier) {
            this.mob = mob;
            this.homePosSupplier = homePosSupplier;
            this.homeRadiusSupplier = homeRadiusSupplier;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.cooldownTicks > 0) {
                this.cooldownTicks--;
                return false;
            }
            BlockPos home = this.homePosSupplier.get();
            if (home == null) {
                return false;
            }
            int radius = Math.max(8, this.homeRadiusSupplier.getAsInt());
            return this.mob.blockPosition().distSqr(home) > (double) (radius * radius);
        }

        @Override
        public boolean canContinueToUse() {
            BlockPos home = this.homePosSupplier.get();
            if (home == null || this.mob.getNavigation().isDone()) {
                return false;
            }
            int inner = Math.max(4, this.homeRadiusSupplier.getAsInt() / 2);
            return this.mob.blockPosition().distSqr(home) > (double) (inner * inner);
        }

        @Override
        public void start() {
            BlockPos home = this.homePosSupplier.get();
            if (home != null) {
                this.mob.getNavigation().moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, this.speedModifier);
            }
            this.cooldownTicks = 60;
        }
    }

    /**
     * At night, guides civilians toward nearby roofed shelter / {@code shoji_door} interiors.
     */
    public static final class VillagerNightShelterGoal extends Goal {
        private final PathfinderMob mob;
        private final Supplier<BlockPos> homePosSupplier;
        private final double speedModifier;
        @Nullable
        private BlockPos targetPos;
        private int recheckCooldown = 0;

        public VillagerNightShelterGoal(PathfinderMob mob, Supplier<BlockPos> homePosSupplier, double speedModifier) {
            this.mob = mob;
            this.homePosSupplier = homePosSupplier;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Level level = this.mob.level();
            boolean defenseActive = level instanceof net.minecraft.server.level.ServerLevel sl
                    && com.hamzazengin.shinobi.village.VillageDefenseManager.isDefenseActiveAt(sl, this.mob.blockPosition());
            if ((level.isBrightOutside() && !defenseActive) || this.mob.getTarget() != null) {
                return false;
            }
            if (this.recheckCooldown > 0) {
                this.recheckCooldown--;
                return false;
            }
            this.recheckCooldown = 100;
            BlockPos current = this.mob.blockPosition();
            if (!level.canSeeSky(current)) {
                return false;
            }
            BlockPos shelter = findNearbyShelter(level, current, 14);
            if (shelter == null) {
                shelter = this.homePosSupplier.get();
            }
            if (shelter == null || shelter.distSqr(current) <= 4.0D) {
                return false;
            }
            this.targetPos = shelter;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !this.mob.level().isBrightOutside()
                    && this.targetPos != null
                    && !this.mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            if (this.targetPos != null) {
                this.mob.getNavigation().moveTo(
                        this.targetPos.getX() + 0.5D,
                        this.targetPos.getY(),
                        this.targetPos.getZ() + 0.5D,
                        this.speedModifier
                );
            }
        }

        @Override
        public void stop() {
            this.targetPos = null;
        }

        @Nullable
        private static BlockPos findNearbyShelter(Level level, BlockPos origin, int radius) {
            Block shojiDoor = ShinobiBlocks.SHOJI_DOOR.get();
            BlockPos fallbackRoof = null;
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -radius; dx <= radius; dx += 2) {
                    for (int dz = -radius; dz <= radius; dz += 2) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if (!level.isLoaded(pos)) {
                            continue;
                        }
                        BlockState state = level.getBlockState(pos);
                        if (state.is(shojiDoor)) {
                            return pos;
                        }
                        if (fallbackRoof == null && state.isAir()
                                && level.getBlockState(pos.below()).isSolid()
                                && !level.canSeeSky(pos)) {
                            fallbackRoof = pos;
                        }
                    }
                }
            }
            return fallbackRoof;
        }
    }

    /**
     * Idle daytime routine letting village guards walk to a nearby {@link TrainingDummyBlock}
     * and perform 2–3 atmospheric training swings (zero block damage, zero player XP).
     */
    public static final class NinjaTrainingDummyGoal extends Goal {
        private final PathfinderMob mob;
        @Nullable
        private BlockPos dummyPos;
        private int cooldownTicks = 200;
        private int swingsRemaining = 0;
        private int swingDelay = 0;

        public NinjaTrainingDummyGoal(PathfinderMob mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Level level = this.mob.level();
            if (!level.isBrightOutside() || this.mob.getTarget() != null) {
                return false;
            }
            if (this.cooldownTicks > 0) {
                this.cooldownTicks--;
                return false;
            }
            this.dummyPos = findNearbyDummy(level, this.mob.blockPosition(), 12);
            if (this.dummyPos == null) {
                this.cooldownTicks = 300;
                return false;
            }
            this.swingsRemaining = 2 + this.mob.getRandom().nextInt(2);
            this.swingDelay = 12;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.level().isBrightOutside()
                    && this.mob.getTarget() == null
                    && this.dummyPos != null
                    && this.swingsRemaining > 0;
        }

        @Override
        public void start() {
            if (this.dummyPos != null) {
                this.mob.getNavigation().moveTo(
                        this.dummyPos.getX() + 0.5D,
                        this.dummyPos.getY(),
                        this.dummyPos.getZ() + 0.5D,
                        1.0D
                );
            }
        }

        @Override
        public void tick() {
            if (this.dummyPos == null) {
                return;
            }
            this.mob.getLookControl().setLookAt(
                    this.dummyPos.getX() + 0.5D,
                    this.dummyPos.getY() + 1.0D,
                    this.dummyPos.getZ() + 0.5D
            );
            if (this.mob.blockPosition().distSqr(this.dummyPos) > 6.25D) {
                return;
            }
            this.mob.getNavigation().stop();
            if (this.swingDelay > 0) {
                this.swingDelay--;
                return;
            }
            this.mob.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            this.mob.level().playSound(null, this.dummyPos, SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.45F, 1.05F);
            this.swingsRemaining--;
            this.swingDelay = 18;
        }

        @Override
        public void stop() {
            this.dummyPos = null;
            this.swingsRemaining = 0;
            this.cooldownTicks = 400 + this.mob.getRandom().nextInt(401);
        }

        @Nullable
        private static BlockPos findNearbyDummy(Level level, BlockPos origin, int radius) {
            Block dummyBlock = ShinobiBlocks.TRAINING_DUMMY.get();
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -radius; dx <= radius; dx += 2) {
                    for (int dz = -radius; dz <= radius; dz += 2) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if (level.isLoaded(pos) && level.getBlockState(pos).is(dummyBlock)) {
                            return TrainingDummyBlock.getBasePos(level.getBlockState(pos), pos);
                        }
                    }
                }
            }
            return null;
        }
    }

    /**
     * Nighttime patrol guiding guards toward nearby {@code paper_lantern} / {@code stone_lantern} posts.
     */
    public static final class NinjaNightPatrolGoal extends Goal {
        private final PathfinderMob mob;
        private final Supplier<BlockPos> homePosSupplier;
        private int cooldownTicks = 80;
        @Nullable
        private BlockPos targetLantern;

        public NinjaNightPatrolGoal(PathfinderMob mob, Supplier<BlockPos> homePosSupplier) {
            this.mob = mob;
            this.homePosSupplier = homePosSupplier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Level level = this.mob.level();
            if (level.isBrightOutside() || this.mob.getTarget() != null) {
                return false;
            }
            if (this.cooldownTicks > 0) {
                this.cooldownTicks--;
                return false;
            }
            BlockPos anchor = this.homePosSupplier.get() != null ? this.homePosSupplier.get() : this.mob.blockPosition();
            this.targetLantern = findNearbyLantern(level, anchor, 16);
            this.cooldownTicks = 160 + this.mob.getRandom().nextInt(120);
            return this.targetLantern != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !this.mob.level().isBrightOutside()
                    && this.mob.getTarget() == null
                    && this.targetLantern != null
                    && !this.mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            if (this.targetLantern != null) {
                this.mob.getNavigation().moveTo(
                        this.targetLantern.getX() + 0.5D,
                        this.targetLantern.getY(),
                        this.targetLantern.getZ() + 0.5D,
                        0.95D
                );
            }
        }

        @Override
        public void stop() {
            this.targetLantern = null;
        }

        @Nullable
        private static BlockPos findNearbyLantern(Level level, BlockPos origin, int radius) {
            Block paper = ShinobiBlocks.PAPER_LANTERN.get();
            Block stone = ShinobiBlocks.STONE_LANTERN.get();
            BlockPos found = null;
            int tries = 10;
            for (int i = 0; i < tries; i++) {
                int dx = level.getRandom().nextInt(radius * 2 + 1) - radius;
                int dz = level.getRandom().nextInt(radius * 2 + 1) - radius;
                for (int dy = -2; dy <= 3; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.is(paper) || state.is(stone)) {
                        found = pos;
                        break;
                    }
                }
                if (found != null) {
                    break;
                }
            }
            return found;
        }
    }
}
