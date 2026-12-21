package com.hamzazengin.shinobi.datagen;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.NarutoBlocks;
import com.hamzazengin.shinobi.item.NarutoItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.stream.Stream;

public class NarutoItemModelProvider extends ModelProvider {

    public NarutoItemModelProvider(PackOutput output) {
        super(output, ShinobiMod.MOD_ID);
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // --- Jutsu Scrolls ---
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_RASENGAN.get(), "item/scrolls/scroll_rasengan");
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_CHIDORI.get(), "item/scrolls/scroll_chidori");
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_SHADOW_CLONE.get(), "item/scrolls/scroll_shadow_clone");
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_KIRIN.get(), "item/scrolls/scroll_kirin");
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_EIGHT_GATES.get(), "item/scrolls/scroll_eight_gates");
        simpleItemWithTexture(itemModels, NarutoItems.SCROLL_RASENSHURIKEN.get(), "item/scrolls/scroll_rasenshuriken");

        // --- Basic Items & Weapons (2D items) ---
        // CHAKRA_METAL, TWIN_TANTO and TWIN_TANTO_OFFHAND use hybrid 2D GUI / 3D JSON definitions
        // in assets/shinobi/items/*.json and are intentionally omitted here so datagen never overwrites them.
        simpleItemWithTexture(itemModels, NarutoItems.RAW_CHAKRA_METAL.get(), "item/weapons/raw_chakra_metal");
        simpleItemWithTexture(itemModels, NarutoItems.ICHIRAKU_RAMEN.get(), "item/weapons/ichiraku_ramen");
        simpleItemWithTexture(itemModels, NarutoItems.MILITARY_RATIONS_PILL.get(), "item/weapons/military_rations_pill");
        simpleItemWithTexture(itemModels, NarutoItems.MEDICAL_POUCH.get(), "item/weapons/medical_pouch");
        simpleItemWithTexture(itemModels, NarutoItems.SMOKE_BOMB.get(), "item/weapons/smoke_bomb");
        simpleItemWithTexture(itemModels, NarutoBlocks.ITEM_PAPER_BOMB.get(), "item/weapons/paperbomb");

        // --- Armor & Masks ---
        simpleItemWithTexture(itemModels, NarutoItems.CHUNIN_VEST.get(), "item/armor/chunin_vest");
        simpleItemWithTexture(itemModels, NarutoItems.ANBU_ARMOR.get(), "item/armor/anbu_armor");
        simpleItemWithTexture(itemModels, NarutoItems.AKATSUKI_CLOAK.get(), "item/armor/akatsuki_cloak");
        simpleItemWithTexture(itemModels, NarutoItems.SHINOBI_LEGGINGS.get(), "item/armor/shinobi_leggings");
        simpleItemWithTexture(itemModels, NarutoItems.SHINOBI_SANDALS.get(), "item/armor/shinobi_sandals");
        simpleItemWithTexture(itemModels, NarutoItems.ANBU_LEGGINGS.get(), "item/armor/anbu_leggings");
        simpleItemWithTexture(itemModels, NarutoItems.ANBU_BOOTS.get(), "item/armor/anbu_boots");
        simpleItemWithTexture(itemModels, NarutoItems.WARRING_STATES_LEGGINGS.get(), "item/armor/warring_states_leggings");
        simpleItemWithTexture(itemModels, NarutoItems.WARRING_STATES_BOOTS.get(), "item/armor/warring_states_boots");
        simpleItemWithTexture(itemModels, NarutoItems.RED_ANBU_MASK.get(), "item/armor/red_anbu_mask");
        simpleItemWithTexture(itemModels, NarutoItems.YELLOW_ANBU_MASK.get(), "item/armor/yellow_anbu_mask");
        simpleItemWithTexture(itemModels, NarutoItems.GREEN_ANBU_MASK.get(), "item/armor/green_anbu_mask");
        simpleItemWithTexture(itemModels, NarutoItems.BLUE_ANBU_MASK.get(), "item/armor/blue_anbu_mask");
        simpleItemWithTexture(itemModels, NarutoItems.MIST_ANBU_MASK.get(), "item/armor/mist_anbu_mask");

        // --- Spawn Eggs ---
        Identifier spawnEggTemplate = Identifier.withDefaultNamespace("item/egg");
        itemModels.itemModelOutput.accept(NarutoItems.ROGUE_NINJA_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        itemModels.itemModelOutput.accept(NarutoItems.AKATSUKI_NINJA_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        itemModels.itemModelOutput.accept(NarutoItems.CHAKRA_WOLF_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        simpleItemWithTexture(itemModels, NarutoItems.UCHIHA_BOSS_SPAWN_EGG.get(), "item/uchiha_boss_spawn_egg");

        // --- Block Items ---
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_BONSAI_TREE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/bonsai_tree")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_TRAINING_DUMMY.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/training_dummy")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_CHAKRA_METAL_ORE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/chakra_metal_ore")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_DEEPSLATE_CHAKRA_METAL_ORE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/deepslate_chakra_metal_ore")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_CHAKRA_METAL_BLOCK.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/chakra_metal_block")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_MAKIBISHI.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/makibishi_4")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_WIRE_TRAP.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/wire_trap")));
        itemModels.itemModelOutput.accept(NarutoBlocks.ITEM_WEAPON_RACK.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/weapon_rack")));

        // --- Headbands (Blank / Custom) ---
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_BLACK.get(), "item/armor/headbands/headband_black_blank");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_BLUE.get(), "item/armor/headbands/headband_blue_blank");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_RED.get(), "item/armor/headbands/headband_red_blank");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_LAVA.get(), "item/armor/headbands/headband_lava");

        // --- Headbands (Villages) ---
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_LEAF.get(), "item/armor/headbands/headband_leaf");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_LEAF_BLACK.get(), "item/armor/headbands/headband_leaf_black");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_ROCK.get(), "item/armor/headbands/headband_rock");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_SOUND.get(), "item/armor/headbands/headband_sound");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_SAND.get(), "item/armor/headbands/headband_sand");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_CLOUD.get(), "item/armor/headbands/headband_cloud");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_GRASS.get(), "item/armor/headbands/headband_grass");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_MIST.get(), "item/armor/headbands/headband_mist");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_RAIN.get(), "item/armor/headbands/headband_rain");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_WATERFALL.get(), "item/armor/headbands/headband_waterfall");

        // --- Headbands (Scratched Variants) ---
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_LEAF_SCRATCHED.get(), "item/armor/headbands/headband_leaf_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_LEAF_BLACK_SCRATCHED.get(), "item/armor/headbands/headband_leaf_black_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_ROCK_SCRATCHED.get(), "item/armor/headbands/headband_rock_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_SAND_SCRATCHED.get(), "item/armor/headbands/headband_sand_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_SOUND_SCRATCHED.get(), "item/armor/headbands/headband_sound_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_MIST_SCRATCHED.get(), "item/armor/headbands/headband_mist_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_WATERFALL_SCRATCHED.get(), "item/armor/headbands/headband_waterfall_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_CLOUD_SCRATCHED.get(), "item/armor/headbands/headband_cloud_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_RAIN_SCRATCHED.get(), "item/armor/headbands/headband_rain_scratched");
        simpleItemWithTexture(itemModels, NarutoItems.HEADBAND_GRASS_SCRATCHED.get(), "item/armor/headbands/headband_grass_scratched");
    }

    private void simpleItemWithTexture(ItemModelGenerators itemModels, Item item, String texturePath) {
        Identifier modelId = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(item),
                TextureMapping.layer0(new Material(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, texturePath))),
                itemModels.modelOutput
        );
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(modelId));
    }
}
