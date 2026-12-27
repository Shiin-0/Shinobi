package com.hamzazengin.shinobi.block.weapons;

import com.hamzazengin.shinobi.block.ShinobiBlockStates;
import com.hamzazengin.shinobi.entity.item.PaperBombEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;

/**
 * Explosive shinobi paper bomb tag attachable to floors, walls, or ceilings.
 * Turns semi-transparent ({@link #HIDDEN}) 5 seconds after placement and primes
 * a {@link PaperBombEntity} when triggered by redstone, fire, interaction,
 * entity contact, explosions, or linked tripwires.
 */
public class PaperBombBlock extends FaceAttachedHorizontalDirectionalBlock {

    public static final BooleanProperty HIDDEN = ShinobiBlockStates.HIDDEN;
    protected static final int TRANSPARENT_DELAY = 100;

    private static final VoxelShape FLOOR_NS = Block.box(5.0D, 0.0D, 4.0D, 11.0D, 2.0D, 12.0D);
    private static final VoxelShape FLOOR_EW = Block.box(4.0D, 0.0D, 5.0D, 12.0D, 2.0D, 11.0D);
    private static final VoxelShape CEILING_NS = Block.box(5.0D, 14.0D, 4.0D, 11.0D, 16.0D, 12.0D);
    private static final VoxelShape CEILING_EW = Block.box(4.0D, 14.0D, 5.0D, 12.0D, 16.0D, 11.0D);
    private static final VoxelShape WALL_NORTH = Block.box(5.0D, 4.0D, 14.0D, 11.0D, 12.0D, 16.0D);
    private static final VoxelShape WALL_SOUTH = Block.box(5.0D, 4.0D, 0.0D, 11.0D, 12.0D, 2.0D);
    private static final VoxelShape WALL_WEST = Block.box(14.0D, 4.0D, 5.0D, 16.0D, 12.0D, 11.0D);
    private static final VoxelShape WALL_EAST = Block.box(0.0D, 4.0D, 5.0D, 2.0D, 12.0D, 11.0D);

    public PaperBombBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HIDDEN, false)
                .setValue(FACE, AttachFace.FLOOR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HIDDEN, FACE);
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
        return true;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
        return 100;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        AttachFace face = state.getValue(FACE);
        return switch (face) {
            case FLOOR -> facing.getAxis() == Direction.Axis.X ? FLOOR_EW : FLOOR_NS;
            case CEILING -> facing.getAxis() == Direction.Axis.X ? CEILING_EW : CEILING_NS;
            case WALL -> switch (facing) {
                case SOUTH -> WALL_SOUTH;
                case WEST -> WALL_WEST;
                case EAST -> WALL_EAST;
                default -> WALL_NORTH;
            };
        };
    }

    @Override
    protected void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, worldIn, pos, oldState, isMoving);
        if (!worldIn.isClientSide() && !oldState.is(state.getBlock())) {
            worldIn.scheduleTick(pos, this, TRANSPARENT_DELAY);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel && placer != null) {
            PaperBombOwnerSavedData.recordOwner(serverLevel, pos, placer.getUUID());
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean isMoving) {
        PaperBombOwnerSavedData.removeOwner(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
    }

    @Override
    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource rand) {
        if (!state.getValue(HIDDEN)) {
            worldIn.setBlock(pos, state.setValue(HIDDEN, true), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn,
                                   @Nullable Orientation orientation, boolean isMoving) {
        super.neighborChanged(state, worldIn, pos, blockIn, orientation, isMoving);
        if (!worldIn.isClientSide() && worldIn.hasNeighborSignal(pos)) {
            this.spawnPaperbomb(state, worldIn, pos, null);
        }
    }

    public void onCaughtFire(BlockState state, Level worldIn, BlockPos pos,
                             @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (!worldIn.isClientSide()) {
            this.spawnPaperbomb(state, worldIn, pos, igniter);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level worldIn, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!worldIn.isClientSide()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && !worldIn.mayInteract(sp, pos)) {
                return InteractionResult.FAIL;
            }
            this.spawnPaperbomb(state, worldIn, pos, player);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void entityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn,
                                InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (worldIn.isClientSide()
                || !(entityIn instanceof LivingEntity living)
                || !living.isAlive()
                || living.isSpectator()
                || living.isSteppingCarefully()) {
            return;
        }
        if (living instanceof net.minecraft.server.level.ServerPlayer sp
                && !worldIn.mayInteract(sp, pos)) {
            return;
        }
        this.spawnPaperbomb(state, worldIn, pos, living, true);
    }

    @Override
    protected void onExplosionHit(BlockState state, ServerLevel levelIn, BlockPos pos,
                                  Explosion explosionIn, BiConsumer<ItemStack, BlockPos> dropConsumer) {
        if (!levelIn.isClientSide()) {
            LivingEntity igniter = explosionIn != null ? explosionIn.getIndirectSourceEntity() : null;
            this.spawnPaperbomb(state, levelIn, pos, igniter, true);
        }
    }

    @Override
    public void handlePrecipitation(BlockState blockState, Level level, BlockPos pos, Biome.Precipitation precipitation) {
        if (!level.isClientSide()
                && precipitation == Biome.Precipitation.RAIN
                && WorldProtectionHelper.canModifyBlock(level, pos, null)) {
            level.destroyBlock(pos, true);
        }
    }

    public void spawnPaperbomb(@Nullable BlockState state, Level worldIn, BlockPos pos, @Nullable LivingEntity igniter) {
        this.spawnPaperbomb(state, worldIn, pos, igniter, false);
    }

    public void spawnPaperbomb(@Nullable BlockState state, Level worldIn, BlockPos pos,
                               @Nullable LivingEntity igniter, boolean shortFuse) {
        this.spawnPaperbomb(state, worldIn, pos, igniter, shortFuse, igniter != null ? igniter.getUUID() : null);
    }

    public void spawnPaperbomb(@Nullable BlockState state, Level worldIn, BlockPos pos,
                               @Nullable LivingEntity igniter, boolean shortFuse,
                               @Nullable java.util.UUID ownerUuid) {
        if (worldIn == null || worldIn.isClientSide() || pos == null) {
            return;
        }
        BlockState resolved = state != null ? state : worldIn.getBlockState(pos);
        Direction facing = resolved.hasProperty(FACING) ? resolved.getValue(FACING) : Direction.NORTH;
        AttachFace face = resolved.hasProperty(FACE) ? resolved.getValue(FACE) : AttachFace.FLOOR;

        BlockPos anchorBlock = switch (face) {
            case FLOOR -> pos.below();
            case CEILING -> pos.above();
            case WALL -> pos.relative(facing.getOpposite());
        };

        double spawnX = pos.getX() + 0.5D;
        double spawnY = pos.getY() + 0.25D;
        double spawnZ = pos.getZ() + 0.5D;
        switch (face) {
            case FLOOR -> spawnY = pos.getY();
            case CEILING -> spawnY = pos.getY() + 0.5D;
            case WALL -> {
                spawnX -= facing.getStepX() * 0.25D;
                spawnZ -= facing.getStepZ() * 0.25D;
            }
        }

        PaperBombEntity bombEntity = new PaperBombEntity(
                worldIn, spawnX, spawnY, spawnZ, igniter, facing, face, anchorBlock);
        if (ownerUuid != null) {
            bombEntity.setOwnerUuid(ownerUuid);
        }
        if (shortFuse) {
            bombEntity.setFuse(Math.max(1, bombEntity.getFuse() / 32));
        }

        if (worldIn instanceof ServerLevel serverLevel) {
            PaperBombOwnerSavedData.removeOwner(serverLevel, pos);
        }
        worldIn.removeBlock(pos, false);
        worldIn.addFreshEntity(bombEntity);
        worldIn.playSound(null, spawnX, spawnY, spawnZ, ShinobiSounds.SIZZLE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
