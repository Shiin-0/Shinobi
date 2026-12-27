package com.hamzazengin.shinobi.entity.item;

import com.hamzazengin.shinobi.block.ShinobiBlockStates;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.block.weapons.PaperBombBlock;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiDataSerialisers;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Primed explosive paper bomb entity. Stays anchored without gravity while its supporting
 * block remains present, falls under gravity if unanchored, emits flame sparks on client,
 * and detonates on the server honoring world protection rules.
 */
public class PaperBombEntity extends Entity implements TraceableEntity {

    public static final int DEFAULT_FUSE = 80;
    private static final double GRAVITY_ACCEL = -0.04D;
    private static final double DRAG_FACTOR = 0.98D;
    private static final float PARTICLE_SPAWN_CHANCE = 0.30F;

    private static final EntityDataAccessor<Integer> DATA_FUSE_ID =
            SynchedEntityData.defineId(PaperBombEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Direction> ROTATION =
            SynchedEntityData.defineId(PaperBombEntity.class, ShinobiDataSerialisers.BLOCK_DIRECTION);
    private static final EntityDataAccessor<AttachFace> VERT_ROT =
            SynchedEntityData.defineId(PaperBombEntity.class, ShinobiDataSerialisers.ATTACH_FACE);
    private static final EntityDataAccessor<BlockPos> ORIGIN =
            SynchedEntityData.defineId(PaperBombEntity.class, EntityDataSerializers.BLOCK_POS);

    @Nullable
    public LivingEntity owner;
    @Nullable
    private UUID ownerUuid;
    public BlockState renderBlockState;

    private int life = DEFAULT_FUSE;
    private boolean anchored = true;
    @Nullable
    private BlockPos anchorLoc;
    private Vec3 anchoredPosition = Vec3.ZERO;

    public PaperBombEntity(EntityType<? extends PaperBombEntity> type, Level worldIn) {
        super(type, worldIn);
        this.blocksBuilding = true;
        this.renderBlockState = buildRenderState(Direction.NORTH, AttachFace.FLOOR);
    }

    public PaperBombEntity(
            Level worldIn,
            double x,
            double y,
            double z,
            @Nullable LivingEntity igniter,
            Direction direction,
            AttachFace face,
            @Nullable BlockPos anchorTo
    ) {
        this(ShinobiEntities.PAPER_BOMB.get(), worldIn);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.owner = igniter;
        this.ownerUuid = igniter != null ? igniter.getUUID() : null;
        this.setOrigin(BlockPos.containing(x, y, z));
        this.setRotation(direction != null ? direction : Direction.NORTH);
        this.setVertRotation(face != null ? face : AttachFace.FLOOR);
        this.anchorLoc = anchorTo;
        this.anchoredPosition = new Vec3(x, y, z);
        this.anchored = anchorTo != null && !worldIn.getBlockState(anchorTo).isAir();
        this.setNoGravity(this.anchored);
        this.setFuse(DEFAULT_FUSE);
        this.refreshRenderBlockState();
    }

    public PaperBombEntity(Level worldIn, double x, double y, double z, @Nullable LivingEntity owner) {
        this(worldIn, x, y, z, owner, Direction.NORTH, AttachFace.FLOOR, BlockPos.containing(x, y, z).below());
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid != null ? this.ownerUuid : (this.owner != null ? this.owner.getUUID() : null);
    }

    public void setOwnerUuid(@Nullable UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    @Override
    @Nullable
    public Entity getOwner() {
        if (this.owner != null && this.owner.isAlive()) {
            return this.owner;
        }
        if (this.ownerUuid != null && this.level() instanceof ServerLevel serverLevel) {
            Entity resolved = serverLevel.getEntity(this.ownerUuid);
            if (resolved instanceof LivingEntity living) {
                this.owner = living;
            }
            return resolved;
        }
        return this.owner;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FUSE_ID, DEFAULT_FUSE);
        builder.define(ROTATION, Direction.NORTH);
        builder.define(VERT_ROT, AttachFace.FLOOR);
        builder.define(ORIGIN, BlockPos.ZERO);
    }

    public void setOrigin(BlockPos pos) {
        this.entityData.set(ORIGIN, pos != null ? pos : BlockPos.ZERO);
    }

    public BlockPos getOrigin() {
        return this.entityData.get(ORIGIN);
    }

    public Direction getRotation() {
        return this.entityData.get(ROTATION);
    }

    public void setRotation(Direction direction) {
        Direction safe = (direction != null && direction.getAxis().isHorizontal()) ? direction : Direction.NORTH;
        this.entityData.set(ROTATION, safe);
        this.refreshRenderBlockState();
    }

    public AttachFace getVertRotation() {
        return this.entityData.get(VERT_ROT);
    }

    public void setVertRotation(AttachFace face) {
        AttachFace safe = face != null ? face : AttachFace.FLOOR;
        this.entityData.set(VERT_ROT, safe);
        this.refreshRenderBlockState();
    }

    public void setFuse(int fuse) {
        int clamped = Math.max(0, fuse);
        this.entityData.set(DATA_FUSE_ID, clamped);
        this.life = clamped;
    }

    public int getFuse() {
        return this.entityData.get(DATA_FUSE_ID);
    }

    public int getLife() {
        return this.life;
    }

    public boolean isAnchoredBlockAir() {
        return this.anchorLoc == null || this.level().getBlockState(this.anchorLoc).isAir();
    }

    public void setAnchored(boolean anchored) {
        this.anchored = anchored;
        this.setNoGravity(anchored);
        if (!anchored) {
            this.setVertRotation(AttachFace.FLOOR);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_FUSE_ID.equals(key)) {
            this.life = this.getFuse();
        } else if (ROTATION.equals(key) || VERT_ROT.equals(key)) {
            this.refreshRenderBlockState();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.anchored) {
            boolean displaced = this.position().distanceToSqr(this.anchoredPosition) > 0.01D
                    || this.getDeltaMovement().lengthSqr() > 0.0025D;
            if (this.isAnchoredBlockAir() || displaced) {
                this.setAnchored(false);
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }
        }

        if (!this.anchored) {
            if (!this.isNoGravity()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, GRAVITY_ACCEL, 0.0D));
            }
            this.move(MoverType.SELF, this.getDeltaMovement());
            Vec3 vel = this.getDeltaMovement().scale(DRAG_FACTOR);
            if (this.onGround()) {
                vel = vel.multiply(0.7D, -0.5D, 0.7D);
            }
            this.setDeltaMovement(vel);
        }

        this.life = Math.max(0, this.life - 1);

        if (this.life <= 0) {
            this.discard();
            if (!this.level().isClientSide()) {
                this.explode();
            }
        } else {
            this.updateFluidInteraction();
            if (this.level().isClientSide() && this.random.nextFloat() < PARTICLE_SPAWN_CHANCE) {
                this.level().addParticle(
                        ParticleTypes.FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5D) * 0.25D,
                        this.getY() + 0.15D + this.random.nextDouble() * 0.15D,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * 0.25D,
                        0.0D, 0.02D, 0.0D
                );
            }
        }
    }

    protected void explode() {
        if (this.level().isClientSide()) {
            return;
        }
        Entity resolvedOwner = this.getOwner();
        Entity protectionSource = resolvedOwner != null ? resolvedOwner : this;
        Level.ExplosionInteraction interaction = WorldProtectionHelper.getExplosionInteraction(
                this.level(),
                this.blockPosition(),
                protectionSource,
                ShinobiConfig.paperbombBlockDamage
        );
        this.level().explode(
                this,
                this.getX(),
                this.getY(0.0625D),
                this.getZ(),
                ShinobiConfig.paperbombExplosionRadius,
                interaction
        );
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putShort("Fuse", (short) this.life);
        if (this.ownerUuid != null) {
            output.putString("OwnerUuid", this.ownerUuid.toString());
        }
        output.putString("Rotation", this.getRotation().getName());
        output.putString("VertRot", this.getVertRotation().getSerializedName());
        BlockPos origin = this.getOrigin();
        output.putInt("OriginX", origin.getX());
        output.putInt("OriginY", origin.getY());
        output.putInt("OriginZ", origin.getZ());
        output.putBoolean("Anchored", this.anchored);
        if (this.anchorLoc != null) {
            output.putInt("AnchorX", this.anchorLoc.getX());
            output.putInt("AnchorY", this.anchorLoc.getY());
            output.putInt("AnchorZ", this.anchorLoc.getZ());
        }
        output.putDouble("AnchoredX", this.anchoredPosition.x);
        output.putDouble("AnchoredY", this.anchoredPosition.y);
        output.putDouble("AnchoredZ", this.anchoredPosition.z);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setFuse(input.getShortOr("Fuse", (short) DEFAULT_FUSE));
        String ownerStr = input.getStringOr("OwnerUuid", "");
        if (!ownerStr.isEmpty()) {
            try {
                this.ownerUuid = UUID.fromString(ownerStr);
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        }
        Direction dir = Direction.byName(input.getStringOr("Rotation", Direction.NORTH.getName()));
        this.setRotation(dir != null ? dir : Direction.NORTH);
        String faceStr = input.getStringOr("VertRot", AttachFace.FLOOR.getSerializedName());
        AttachFace face = AttachFace.FLOOR;
        for (AttachFace candidate : AttachFace.values()) {
            if (candidate.getSerializedName().equals(faceStr)) {
                face = candidate;
                break;
            }
        }
        this.setVertRotation(face);
        this.setOrigin(new BlockPos(
                input.getIntOr("OriginX", 0),
                input.getIntOr("OriginY", 0),
                input.getIntOr("OriginZ", 0)
        ));
        this.anchored = input.getBooleanOr("Anchored", true);
        this.setNoGravity(this.anchored);
        if (input.getIntOr("AnchorY", Integer.MIN_VALUE) != Integer.MIN_VALUE) {
            this.anchorLoc = new BlockPos(
                    input.getIntOr("AnchorX", 0),
                    input.getIntOr("AnchorY", 0),
                    input.getIntOr("AnchorZ", 0)
            );
        }
        this.anchoredPosition = new Vec3(
                input.getDoubleOr("AnchoredX", this.getX()),
                input.getDoubleOr("AnchoredY", this.getY()),
                input.getDoubleOr("AnchoredZ", this.getZ())
        );
        this.refreshRenderBlockState();
    }

    private void refreshRenderBlockState() {
        this.renderBlockState = buildRenderState(this.getRotation(), this.getVertRotation());
    }

    private static BlockState buildRenderState(Direction direction, AttachFace face) {
        return ShinobiBlocks.PAPER_BOMB.get().defaultBlockState()
                .setValue(PaperBombBlock.FACING, direction)
                .setValue(PaperBombBlock.FACE, face)
                .setValue(ShinobiBlockStates.HIDDEN, false);
    }
}
