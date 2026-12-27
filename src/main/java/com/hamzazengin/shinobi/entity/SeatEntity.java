package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.block.ShinobiBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Lightweight invisible seat entity used by {@code shinobi:zabuton_cushion}.
 * Never saved to chunk NBT and immediately discards itself when unoccupied
 * or when its underlying cushion block is removed.
 */
public class SeatEntity extends Entity {

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static SeatEntity create(Level level, BlockPos pos) {
        SeatEntity seat = new SeatEntity(ShinobiEntities.SEAT.get(), level);
        // Cushion top surface is 2.5/16 = 0.15625 blocks above the block bottom.
        seat.setPos(pos.getX() + 0.5D, pos.getY() + (2.5D / 16.0D), pos.getZ() + 0.5D);
        return seat;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // No synched data needed for a static seat.
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        // Never persisted to disk.
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        // Never persisted to disk.
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (!this.isVehicle() || !this.level().getBlockState(this.blockPosition()).is(ShinobiBlocks.ZABUTON_CUSHION.get())) {
                this.discard();
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide() && this.getPassengers().isEmpty()) {
            this.discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dimensions, float scale) {
        // SeatEntity already sits at the cushion top (y + 2.5/16); align player's hips cleanly on top.
        return new Vec3(0.0D, 0.0D, 0.0D);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos pos = this.blockPosition();
        // Prefer directly above the cushion if free.
        Vec3 above = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), pos, false);
        if (above != null) {
            return above;
        }
        // Otherwise check each horizontal neighbor around the cushion.
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            Vec3 side = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), pos.relative(dir), false);
            if (side != null) {
                return side;
            }
        }
        return new Vec3(pos.getX() + 0.5D, pos.getY() + 0.3D, pos.getZ() + 0.5D);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
