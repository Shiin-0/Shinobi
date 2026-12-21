package com.hamzazengin.shinobi.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Lightweight Japanese paper lantern (chochin) that can hang from ceilings,
 * mount on walls with a short wooden bracket, or rest on floors.
 * Free-standing placement (no fragile support requirement) keeps village templates safe.
 */
public class PaperLanternBlock extends Block implements SimpleWaterloggedBlock {

    public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape CEILING_SHAPE = Shapes.or(
            Block.box(4.5D, 4.0D, 4.5D, 11.5D, 12.0D, 11.5D),
            Block.box(5.5D, 3.0D, 5.5D, 10.5D, 4.0D, 10.5D),
            Block.box(5.5D, 12.0D, 5.5D, 10.5D, 13.0D, 10.5D),
            Block.box(7.5D, 13.0D, 7.5D, 8.5D, 16.0D, 8.5D)
    );

    private static final VoxelShape FLOOR_SHAPE = Shapes.or(
            Block.box(5.5D, 0.0D, 5.5D, 10.5D, 1.0D, 10.5D),
            Block.box(4.5D, 1.0D, 4.5D, 11.5D, 9.0D, 11.5D),
            Block.box(5.5D, 9.0D, 5.5D, 10.5D, 10.0D, 10.5D)
    );

    // WALL shapes correspond to the facing direction the lantern projects toward (back attached to opposite wall).
    private static final VoxelShape WALL_NORTH = Shapes.or(
            Block.box(6.0D, 11.0D, 14.0D, 10.0D, 15.0D, 16.0D),
            Block.box(7.0D, 12.5D, 7.0D, 9.0D, 14.0D, 14.0D),
            Block.box(4.5D, 3.0D, 4.5D, 11.5D, 11.0D, 11.5D),
            Block.box(5.5D, 2.0D, 5.5D, 10.5D, 3.0D, 10.5D),
            Block.box(5.5D, 11.0D, 5.5D, 10.5D, 12.0D, 10.5D)
    );

    private static final VoxelShape WALL_SOUTH = Shapes.or(
            Block.box(6.0D, 11.0D, 0.0D, 10.0D, 15.0D, 2.0D),
            Block.box(7.0D, 12.5D, 2.0D, 9.0D, 14.0D, 9.0D),
            Block.box(4.5D, 3.0D, 4.5D, 11.5D, 11.0D, 11.5D),
            Block.box(5.5D, 2.0D, 5.5D, 10.5D, 3.0D, 10.5D),
            Block.box(5.5D, 11.0D, 5.5D, 10.5D, 12.0D, 10.5D)
    );

    private static final VoxelShape WALL_EAST = Shapes.or(
            Block.box(0.0D, 11.0D, 6.0D, 2.0D, 15.0D, 10.0D),
            Block.box(2.0D, 12.5D, 7.0D, 9.0D, 14.0D, 9.0D),
            Block.box(4.5D, 3.0D, 4.5D, 11.5D, 11.0D, 11.5D),
            Block.box(5.5D, 2.0D, 5.5D, 10.5D, 3.0D, 10.5D),
            Block.box(5.5D, 11.0D, 5.5D, 10.5D, 12.0D, 10.5D)
    );

    private static final VoxelShape WALL_WEST = Shapes.or(
            Block.box(14.0D, 11.0D, 6.0D, 16.0D, 15.0D, 10.0D),
            Block.box(7.0D, 12.5D, 7.0D, 14.0D, 14.0D, 9.0D),
            Block.box(4.5D, 3.0D, 4.5D, 11.5D, 11.0D, 11.5D),
            Block.box(5.5D, 2.0D, 5.5D, 10.5D, 3.0D, 10.5D),
            Block.box(5.5D, 11.0D, 5.5D, 10.5D, 12.0D, 10.5D)
    );

    public PaperLanternBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACE, AttachFace.CEILING)
                .setValue(FACING, Direction.NORTH)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        Direction clickedFace = context.getClickedFace();
        AttachFace face;
        Direction facing;

        if (clickedFace == Direction.DOWN) {
            face = AttachFace.CEILING;
            facing = context.getHorizontalDirection().getOpposite();
        } else if (clickedFace == Direction.UP) {
            face = AttachFace.FLOOR;
            facing = context.getHorizontalDirection().getOpposite();
        } else {
            face = AttachFace.WALL;
            facing = clickedFace;
        }

        return this.defaultBlockState()
                .setValue(FACE, face)
                .setValue(FACING, facing)
                .setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction directionToNeighbour,
            BlockPos neighbourPos,
            BlockState neighbourState,
            RandomSource random
    ) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACE)) {
            case CEILING -> CEILING_SHAPE;
            case FLOOR -> FLOOR_SHAPE;
            case WALL -> switch (state.getValue(FACING)) {
                case SOUTH -> WALL_SOUTH;
                case EAST -> WALL_EAST;
                case WEST -> WALL_WEST;
                default -> WALL_NORTH;
            };
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
