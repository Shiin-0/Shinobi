package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.block.MissionBoardBlock;
import com.hamzazengin.shinobi.block.ShinobiBlockEntities;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.block.TrainingDummyBlock;
import com.hamzazengin.shinobi.block.WeaponRackBlockEntity;
import com.hamzazengin.shinobi.block.weapons.MakibishiBlock;
import com.hamzazengin.shinobi.block.weapons.WireTrapBlock;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.item.PaperBombEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.entity.projectile.FlashBombEntity;
import com.hamzazengin.shinobi.item.MedicalPouchItem;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.weapons.KubikiribochoItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests covering weapons, items, traps, weapon rack, mission board, dispenser support, and Twin Tanto lifecycle.
 */
final class ItemAndBlockGameTests {

    private ItemAndBlockGameTests() {
    }

    static void checkKubikiribochoBloodRepair(GameTestHelper helper) {
        ItemStack blade = new ItemStack(ShinobiItems.KUBIKIRIBOCHO.get());
        blade.setDamageValue(50);
        KubikiribochoItem.applyBloodRepair(blade, true);
        helper.assertValueEqual(blade.getDamageValue(), 35, "Kubikiribocho kill repair");
    }

    static void checkPhase2BlocksAndTraps(GameTestHelper helper) {
        helper.assertTrue(ShinobiBlocks.CHAKRA_METAL_ORE.get() != null, "Chakra Metal Ore must be registered");
        helper.assertTrue(ShinobiBlocks.DEEPSLATE_CHAKRA_METAL_ORE.get() != null, "Deepslate Chakra Metal Ore must be registered");
        helper.assertTrue(ShinobiBlocks.CHAKRA_METAL_BLOCK.get() != null, "Chakra Metal Block must be registered");
        helper.assertTrue(ShinobiBlocks.MAKIBISHI.get() != null, "Makibishi must be registered");
        helper.assertTrue(ShinobiBlocks.WIRE_TRAP.get() != null, "Wire Trap must be registered");
        helper.assertTrue(ShinobiBlocks.WEAPON_RACK.get() != null, "Weapon Rack must be registered");
        helper.assertTrue(ShinobiItems.RAW_CHAKRA_METAL.get() != null, "Raw Chakra Metal must be registered");
        helper.assertTrue(ShinobiBlockEntities.WEAPON_RACK.get() != null, "Weapon Rack BlockEntity must be registered");

        // Phase 2 live WeaponRackBlock + WeaponRackBlockEntity comparator & slot workflow
        BlockPos rackPos = new BlockPos(2, 1, 2);
        helper.setBlock(rackPos, ShinobiBlocks.WEAPON_RACK.get().defaultBlockState());
        WeaponRackBlockEntity rackEntity = helper.getBlockEntity(rackPos, WeaponRackBlockEntity.class);
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 0, "Empty weapon rack analog signal");

        ItemStack kunaiStack = new ItemStack(ShinobiItems.KUNAI.get(), 2);
        int slot1 = rackEntity.placeItem(WeaponRackBlockEntity.SLOT_UPPER, kunaiStack);
        helper.assertValueEqual(slot1, WeaponRackBlockEntity.SLOT_UPPER, "Weapon rack upper slot placement");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 7, "1-slot weapon rack analog signal");

        ItemStack shurikenStack = new ItemStack(ShinobiItems.SHURIKEN.get(), 1);
        int slot2 = rackEntity.placeItem(WeaponRackBlockEntity.SLOT_LOWER, shurikenStack);
        helper.assertValueEqual(slot2, WeaponRackBlockEntity.SLOT_LOWER, "Weapon rack lower slot placement");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 15, "Full weapon rack analog signal");

        ItemStack extracted = rackEntity.takeItem(WeaponRackBlockEntity.SLOT_UPPER);
        helper.assertTrue(extracted.is(ShinobiItems.KUNAI.get()), "Weapon rack should return Kunai");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 7, "Weapon rack analog signal after 1 extract");
        rackEntity.takeItem(WeaponRackBlockEntity.SLOT_LOWER);
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 0, "Weapon rack analog signal when emptied");

        // Phase 2 live MakibishiBlock state & WireTrapBlock + PaperBombBlock synergy check
        BlockPos trapPos = new BlockPos(3, 1, 2);
        helper.setBlock(trapPos, ShinobiBlocks.MAKIBISHI.get().defaultBlockState());
        helper.assertValueEqual(
                helper.getBlockState(trapPos).getValue(MakibishiBlock.CHARGES),
                MakibishiBlock.MAX_CHARGES,
                "Default Makibishi charge count");
        helper.assertTrue(
                WireTrapBlock.isPaperBombState(ShinobiBlocks.PAPER_BOMB.get().defaultBlockState()),
                "WireTrap must recognize PaperBombBlock state");
    }

    static void checkPhase3AndV020ItemsAndBlocks(GameTestHelper helper, Player caster) {
        helper.assertTrue(ShinobiItems.GUNBAI_UCHIWA.get() != null, "Gunbai Uchiwa must be registered");
        helper.assertTrue(ShinobiItems.MEDICAL_POUCH.get() != null, "Medical Pouch must be registered");

        caster.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        caster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 1));
        int cleansed = MedicalPouchItem.cleanseEffects(caster);
        helper.assertValueEqual(cleansed, 2, "Medical Pouch cleansed debuff count");
        helper.assertFalse(caster.hasEffect(MobEffects.POISON), "Poison must be cleansed");

        ItemStack pouchStack = new ItemStack(ShinobiItems.MEDICAL_POUCH.get());
        helper.assertValueEqual(pouchStack.getMaxDamage(), MedicalPouchItem.MAX_DURABILITY,
                "Medical Pouch max durability");
        ItemStack gunbaiStack = new ItemStack(ShinobiItems.GUNBAI_UCHIWA.get());
        helper.assertFalse(gunbaiStack.isEmpty(), "Gunbai Uchiwa ItemStack must instantiate");

        // v0.2.0 Flash Bomb, Hiraishin Kunai & Mission Board
        helper.assertTrue(ShinobiItems.FLASH_BOMB.get() != null, "Flash Bomb item must be registered");
        helper.assertTrue(ShinobiItems.HIRAISHIN_KUNAI.get() != null, "Hiraishin Kunai item must be registered");
        helper.assertTrue(ShinobiItems.SAGE_TRIAL_BOSS_SPAWN_EGG.get() != null, "Sage Trial Boss spawn egg must be registered");
        helper.assertTrue(ShinobiBlocks.MISSION_BOARD.get() != null, "Mission Board block must be registered");
        helper.assertTrue(ShinobiEntities.FLASH_BOMB.get() != null, "Flash Bomb entity must be registered");
        var directFlash = FlashBombEntity.computePlayerFlash(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(1.0D, 0.0D, 0.0D),
                new Vec3(1.0D, 64.0D, 0.0D),
                1.0D);
        var awayFlash = FlashBombEntity.computePlayerFlash(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(-1.0D, 0.0D, 0.0D),
                new Vec3(6.0D, 64.0D, 0.0D),
                6.0D);
        helper.assertTrue(directFlash.durationTicks() <= 40, "Direct flash duration must not exceed 40 ticks (2.0s)");
        helper.assertTrue(directFlash.strongFlash() && directFlash.intensity() >= 0.90F, "Close direct flash must be high intensity");
        helper.assertTrue(!awayFlash.strongFlash() && awayFlash.durationTicks() < directFlash.durationTicks(),
                "Facing-away far flash must be weaker and shorter than close direct flash");

        BlockPos boardPos = new BlockPos(6, 1, 5);
        BlockState boardState = ShinobiBlocks.MISSION_BOARD.get().defaultBlockState();
        helper.setBlock(boardPos, boardState);
        ShinobiBlocks.MISSION_BOARD.get().setPlacedBy(
                helper.getLevel(), helper.absolutePos(boardPos), boardState, null,
                new ItemStack(ShinobiBlocks.ITEM_MISSION_BOARD.get()));
        helper.assertTrue(helper.getBlockState(boardPos).is(ShinobiBlocks.MISSION_BOARD.get()),
                "Mission Board block must place cleanly");
        helper.assertTrue(helper.getBlockState(boardPos).hasProperty(MissionBoardBlock.PART),
                "Mission Board must define PART property");
        helper.assertValueEqual(helper.getBlockState(boardPos).getValue(MissionBoardBlock.PART),
                MissionBoardBlock.BoardPart.BOTTOM_CENTER,
                "Mission Board anchor part");
        helper.assertValueEqual(helper.getBlockState(boardPos.west()).getValue(MissionBoardBlock.PART),
                MissionBoardBlock.BoardPart.BOTTOM_LEFT,
                "Mission Board bottom_left part");
        helper.assertValueEqual(helper.getBlockState(boardPos.above(2).east()).getValue(MissionBoardBlock.PART),
                MissionBoardBlock.BoardPart.TOP_RIGHT,
                "Mission Board top_right part");
        helper.setBlock(boardPos.above(2).east(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(helper.getBlockState(boardPos).isAir(),
                "Breaking top_right of 3x3 Mission Board must cleanly clear anchor block without orphans");
        helper.assertTrue(ShinobiBlocks.TRAINING_DUMMY.get().defaultBlockState()
                .hasProperty(TrainingDummyBlock.HALF),
                "Training Dummy must define DOUBLE_BLOCK_HALF property");
    }

    static void checkEnchantTagsAndDispenserSupport(GameTestHelper helper, Player caster, BlockPos testOrigin) {
        ItemStack samehadaStack = new ItemStack(ShinobiItems.SAMEHADA.get());
        helper.assertTrue(samehadaStack.is(ItemTags.SWORDS), "Samehada must be in #minecraft:swords");
        helper.assertTrue(samehadaStack.is(ItemTags.create(Identifier.withDefaultNamespace("enchantable/sword"))),
                "Samehada must be in #minecraft:enchantable/sword");
        ItemStack vestStack = new ItemStack(ShinobiItems.JONIN_VEST.get());
        helper.assertTrue(vestStack.is(ItemTags.create(Identifier.withDefaultNamespace("enchantable/chest_armor"))),
                "Jonin Vest must be in #minecraft:enchantable/chest_armor");

        // PaperBombEntity TraceableEntity owner resolution
        PaperBombEntity bomb = new PaperBombEntity(
                helper.getLevel(), testOrigin.getX(), testOrigin.getY() + 1.0D, testOrigin.getZ(), caster);
        helper.assertTrue(bomb.getOwner() == caster, "PaperBombEntity must resolve TraceableEntity owner");

        // Dispenser support for all 8 throwable ninja items (owner == null safety)
        Item[] throwables = {
                ShinobiItems.KUNAI.get(),
                ShinobiItems.EXPLOSIVE_KUNAI.get(),
                ShinobiItems.HIRAISHIN_KUNAI.get(),
                ShinobiItems.SHURIKEN.get(),
                ShinobiItems.FUMA_SHURIKEN.get(),
                ShinobiItems.SENBON.get(),
                ShinobiItems.SMOKE_BOMB.get(),
                ShinobiItems.FLASH_BOMB.get()
        };
        Position dispensePos = Vec3.atCenterOf(testOrigin.above(2));
        for (Item item : throwables) {
            helper.assertTrue(item instanceof ProjectileItem,
                    item + " must implement ProjectileItem for dispenser support");
            ProjectileItem projItem = (ProjectileItem) item;
            Projectile proj = projItem.asProjectile(
                    helper.getLevel(), dispensePos, new ItemStack(item), Direction.NORTH);
            helper.assertTrue(proj != null, item + " asProjectile() must return a non-null projectile");
            helper.assertTrue(proj.getOwner() == null, item + " dispensed projectile must have null owner");
            helper.assertTrue(DispenserBlock.DISPENSER_REGISTRY.containsKey(item),
                    item + " must be registered in DispenserBlock.DISPENSER_REGISTRY");
        }
    }

    static void checkTwinTantoLifecycleAndCombat(GameTestHelper helper, Player caster, VillageNinjaEntity dummyTarget) {
        ItemStack twinMain = new ItemStack(ShinobiItems.TWIN_TANTO.get());
        helper.assertFalse(TwinTantoItem.isDrawn(twinMain), "Fresh Twin Tanto must start sheathed");
        caster.setItemInHand(InteractionHand.MAIN_HAND, twinMain);
        caster.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        boolean drew = TwinTantoItem.tryDraw(caster, caster.getMainHandItem());
        helper.assertTrue(drew, "Twin Tanto must draw cleanly when offhand is empty");
        helper.assertTrue(TwinTantoItem.isDrawn(caster.getMainHandItem()),
                "Twin Tanto must be marked drawn after tryDraw");
        helper.assertTrue(caster.getOffhandItem().is(ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                "Drawing Twin Tanto must place linked offhand blade in offhand slot");
        helper.assertTrue(TwinTantoItem.areLinkedPair(caster.getMainHandItem(), caster.getOffhandItem()),
                "Main and offhand Twin Tanto blades must share pair ID");

        // Simulate hotbar slot switch: swap mainhand to empty slot -> invariant must delete offhand & sheathe main
        ItemStack movedMain = caster.getMainHandItem().copy();
        caster.getInventory().setItem(5, movedMain);
        caster.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
        helper.assertTrue(caster.getOffhandItem().isEmpty(),
                "Offhand Twin Tanto must be removed when switching away from main blade");
        helper.assertFalse(TwinTantoItem.isDrawn(caster.getInventory().getItem(5)),
                "Main Twin Tanto must revert to sheathed when not held");
        // Cleanup test slot
        caster.getInventory().setItem(5, ItemStack.EMPTY);

        // Twin Tanto combat regression: hitting a mob (including Better Combat offhand swap) must keep it drawn
        ItemStack combatMain = new ItemStack(ShinobiItems.TWIN_TANTO.get());
        caster.setItemInHand(InteractionHand.MAIN_HAND, combatMain);
        caster.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.assertTrue(TwinTantoItem.tryDraw(caster, caster.getMainHandItem()),
                "Twin Tanto must draw cleanly for combat regression test");
        if (dummyTarget != null) {
            // Simulate normal mainhand hit
            caster.getMainHandItem().hurtEnemy(dummyTarget, caster);
            TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
            helper.assertTrue(TwinTantoItem.isDrawn(caster.getMainHandItem()),
                    "Twin Tanto must stay drawn after mainhand hit");
            helper.assertTrue(caster.getOffhandItem().is(ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                    "Offhand Twin Tanto must remain present after mainhand hit");

            // Simulate Better Combat temporary hand swap during offhand strike
            ItemStack origMain = caster.getMainHandItem();
            ItemStack origOff = caster.getOffhandItem();
            caster.setItemInHand(InteractionHand.MAIN_HAND, origOff);
            caster.setItemInHand(InteractionHand.OFF_HAND, origMain);
            origOff.hurtEnemy(dummyTarget, caster);
            caster.setItemInHand(InteractionHand.MAIN_HAND, origMain);
            caster.setItemInHand(InteractionHand.OFF_HAND, origOff);
            TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
            helper.assertTrue(TwinTantoItem.isDrawn(caster.getMainHandItem()),
                    "Twin Tanto must stay drawn after Better Combat offhand strike");
            helper.assertTrue(caster.getOffhandItem().is(ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                    "Offhand Twin Tanto must not self-delete on offhand strike");
        }
    }
}
