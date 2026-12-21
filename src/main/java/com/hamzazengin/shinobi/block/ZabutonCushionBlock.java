package com.hamzazengin.shinobi.block;

import com.hamzazengin.shinobi.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Low Japanese floor cushion (zabuton) that players can sit on by right-clicking.
 * Spawns a transient {@link SeatEntity} which cleans itself up on dismount or block removal.
 */
public class ZabutonCushionBlock extends RotatableDecorativeBlock {

    public ZabutonCushionBlock(BlockBehaviour.Properties properties, VoxelShape shape) {
        super(properties, shape);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult
    ) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        // Prevent sitting if the block directly above would suffocate the player.
        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        if (aboveState.isSuffocating(level, abovePos) || aboveState.isCollisionShapeFullBlock(level, abovePos)) {
            return InteractionResult.PASS;
        }
        // Prevent multiple players stacking on the same cushion.
        List<SeatEntity> existing = level.getEntitiesOfClass(SeatEntity.class, new AABB(pos));
        for (SeatEntity seat : existing) {
            if (seat.isVehicle()) {
                return InteractionResult.PASS;
            }
        }
        if (!level.isClientSide()) {
            SeatEntity seat = SeatEntity.create(level, pos);
            if (!level.addFreshEntity(seat)) {
                return InteractionResult.PASS;
            }
            if (!player.startRiding(seat)) {
                seat.discard();
                return InteractionResult.PASS;
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        for (SeatEntity seat : level.getEntitiesOfClass(SeatEntity.class, new AABB(pos))) {
            seat.ejectPassengers();
            seat.discard();
        }
    }
}
