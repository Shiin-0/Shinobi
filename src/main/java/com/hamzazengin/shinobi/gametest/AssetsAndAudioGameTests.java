package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.block.PaperLanternBlock;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.entity.SeatEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;

/**
 * GameTests covering Phase 3A building/decoration blocks, seat entity lifecycle, and Phase 4A sound registrations.
 */
final class AssetsAndAudioGameTests {

    private AssetsAndAudioGameTests() {
    }

    @SuppressWarnings("removal")
    static void testPhase3ABuildingMaterials(GameTestHelper helper) {
        List<DeferredBlock<Block>> phase3aBlocks = List.of(
                ShinobiBlocks.KAWARA_TILES,
                ShinobiBlocks.KAWARA_STAIRS,
                ShinobiBlocks.KAWARA_SLAB,
                ShinobiBlocks.SHIKKUI_PLASTER,
                ShinobiBlocks.SHIKKUI_TIMBER_WALL,
                ShinobiBlocks.SHOJI_DOOR,
                ShinobiBlocks.PAPER_LANTERN,
                ShinobiBlocks.CHABUDAI_TABLE,
                ShinobiBlocks.ZABUTON_CUSHION,
                ShinobiBlocks.SCROLL_SHELF,
                ShinobiBlocks.NOREN_CURTAIN
        );
        for (var ref : phase3aBlocks) {
            helper.assertTrue(ref.get() != null, "Phase 3A block must be registered: " + ref.getId());
        }

        BlockPos origin = new BlockPos(1, 2, 1);

        // Shoji door opens and closes properly
        BlockPos doorPos = origin;
        DoorBlock shojiDoor = (DoorBlock) ShinobiBlocks.SHOJI_DOOR.get();
        BlockState doorLower = shojiDoor.defaultBlockState()
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.OPEN, false);
        BlockState doorUpper = doorLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        helper.setBlock(doorPos, doorLower);
        helper.setBlock(doorPos.above(), doorUpper);
        shojiDoor.setOpen(null, helper.getLevel(), helper.getBlockState(doorPos), helper.absolutePos(doorPos), true);
        helper.assertTrue(helper.getBlockState(doorPos).getValue(DoorBlock.OPEN),
                "Shoji door must open when setOpen(..., true) is called");
        shojiDoor.setOpen(null, helper.getLevel(), helper.getBlockState(doorPos), helper.absolutePos(doorPos), false);
        helper.assertFalse(helper.getBlockState(doorPos).getValue(DoorBlock.OPEN),
                "Shoji door must close when setOpen(..., false) is called");

        // Paper lantern emits light >= 14 across ceiling, wall, and floor attachments
        BlockPos lanternPos = origin.east(2);
        for (AttachFace face : AttachFace.values()) {
            BlockState lanternState = ShinobiBlocks.PAPER_LANTERN.get().defaultBlockState()
                    .setValue(PaperLanternBlock.FACE, face);
            helper.setBlock(lanternPos, lanternState);
            int light = helper.getBlockState(lanternPos).getLightEmission(helper.getLevel(), helper.absolutePos(lanternPos));
            helper.assertTrue(light >= 14,
                    "Paper lantern light level must be >= 14 for face=" + face + ", got " + light);
        }

        // Noren curtain has an empty collision shape so entities walk straight through
        BlockPos norenPos = origin.east(4);
        helper.setBlock(norenPos, ShinobiBlocks.NOREN_CURTAIN.get().defaultBlockState());
        helper.assertTrue(
                helper.getBlockState(norenPos).getCollisionShape(helper.getLevel(), helper.absolutePos(norenPos)).isEmpty(),
                "Noren curtain must have an empty collision shape");

        // Chabudai table and zabuton cushion have low non-empty shapes
        BlockPos tablePos = origin.south(2);
        helper.setBlock(tablePos, ShinobiBlocks.CHABUDAI_TABLE.get().defaultBlockState());
        var tableShape = helper.getBlockState(tablePos).getShape(helper.getLevel(), helper.absolutePos(tablePos));
        helper.assertFalse(tableShape.isEmpty(), "Chabudai table shape must not be empty");
        helper.assertTrue(tableShape.max(Direction.Axis.Y) < 0.6D,
                "Chabudai table must be a low table (< 0.6 blocks tall)");

        BlockPos cushionPos = origin.south(2).east(2);
        helper.setBlock(cushionPos, ShinobiBlocks.ZABUTON_CUSHION.get().defaultBlockState());
        var cushionShape = helper.getBlockState(cushionPos).getShape(helper.getLevel(), helper.absolutePos(cushionPos));
        helper.assertFalse(cushionShape.isEmpty(), "Zabuton cushion shape must not be empty");
        helper.assertTrue(cushionShape.max(Direction.Axis.Y) <= 0.2D,
                "Zabuton cushion must be a low floor cushion (<= 0.2 blocks tall)");

        // Shikkui timber wall supports X, Y, Z pillar axes
        BlockPos pillarPos = origin.south(2).east(4);
        Block timberBlock = ShinobiBlocks.SHIKKUI_TIMBER_WALL.get();
        helper.assertTrue(timberBlock instanceof RotatedPillarBlock,
                "shikkui_timber_wall must be a RotatedPillarBlock");
        for (Direction.Axis axis : Direction.Axis.values()) {
            helper.setBlock(pillarPos, timberBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            helper.assertValueEqual(
                    helper.getBlockState(pillarPos).getValue(RotatedPillarBlock.AXIS),
                    axis,
                    "shikkui_timber_wall axis");
        }

        // Zabuton cushion sitting mechanic + zero-leak SeatEntity cleanup
        helper.setBlock(cushionPos.above(), Blocks.AIR.defaultBlockState());
        BlockPos absCushionPos = helper.absolutePos(cushionPos);
        AABB seatBox = new AABB(absCushionPos);
        ServerPlayer sitter = helper.makeMockServerPlayerInLevel();
        sitter.setPos(absCushionPos.getX() + 0.5D, absCushionPos.getY() + 0.2D, absCushionPos.getZ() + 0.5D);
        sitter.setShiftKeyDown(false);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absCushionPos), Direction.UP, absCushionPos, false);
        InteractionResult sitRes = helper.getBlockState(cushionPos).useWithoutItem(helper.getLevel(), sitter, hit);
        helper.assertTrue(sitRes.consumesAction(), "Right-clicking zabuton cushion must consume interaction");
        helper.assertTrue(sitter.isPassenger(), "Player must be riding SeatEntity after right-clicking cushion");
        var seatsAfterSit = helper.getLevel().getEntitiesOfClass(SeatEntity.class, seatBox);
        helper.assertValueEqual(seatsAfterSit.size(), 1, "Exactly one SeatEntity should exist on cushion");
        helper.assertFalse(seatsAfterSit.getFirst().shouldBeSaved(), "SeatEntity must not be saved to chunk NBT");

        // Dismounting discards the SeatEntity immediately
        sitter.stopRiding();
        helper.assertFalse(sitter.isPassenger(), "Player must dismount cleanly");
        var seatsAfterDismount = helper.getLevel().getEntitiesOfClass(SeatEntity.class, seatBox);
        helper.assertTrue(seatsAfterDismount.isEmpty(), "SeatEntity must be discarded immediately on dismount");

        // Breaking the cushion while occupied ejects passenger and discards SeatEntity
        helper.getBlockState(cushionPos).useWithoutItem(helper.getLevel(), sitter, hit);
        helper.assertTrue(sitter.isPassenger(), "Player must sit again before break test");
        helper.setBlock(cushionPos, Blocks.AIR.defaultBlockState());
        helper.assertFalse(sitter.isPassenger(), "Breaking cushion must eject seated passenger");
        var seatsAfterBreak = helper.getLevel().getEntitiesOfClass(SeatEntity.class, seatBox);
        helper.assertTrue(seatsAfterBreak.isEmpty(), "Breaking cushion must discard SeatEntity immediately");

        helper.succeed();
    }

    static void phase4aSoundEventsRegistered(GameTestHelper helper) {
        var registry = BuiltInRegistries.SOUND_EVENT;
        var expected = List.of(
                ShinobiSounds.WATER_BULLET_CAST,
                ShinobiSounds.WATER_BULLET_IMPACT,
                ShinobiSounds.TWIN_TANTO_DRAW,
                ShinobiSounds.TWIN_TANTO_SHEATHE,
                ShinobiSounds.FLASH_BOMB_DETONATE
        );
        for (var holder : expected) {
            helper.assertTrue(holder.isBound(), "SoundEvent holder must be bound: " + holder.getId());
            helper.assertTrue(registry.containsKey(holder.getId()),
                    "BuiltInRegistries.SOUND_EVENT must contain: " + holder.getId());
        }
        helper.succeed();
    }
}
