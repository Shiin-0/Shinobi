package com.hamzazengin.shinobi.datagen;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.item.ShinobiItems;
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

public class ShinobiItemModelProvider extends ModelProvider {

    public ShinobiItemModelProvider(PackOutput output) {
        super(output, ShinobiMod.MOD_ID);
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // --- Jutsu Scrolls ---
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_RASENGAN.get(), "item/scrolls/scroll_rasengan");
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_CHIDORI.get(), "item/scrolls/scroll_chidori");
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_SHADOW_CLONE.get(), "item/scrolls/scroll_shadow_clone");
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_KIRIN.get(), "item/scrolls/scroll_kirin");
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_EIGHT_GATES.get(), "item/scrolls/scroll_eight_gates");
        simpleItemWithTexture(itemModels, ShinobiItems.SCROLL_RASENSHURIKEN.get(), "item/scrolls/scroll_rasenshuriken");

        // --- Basic Items & Weapons (2D items) ---
        // CHAKRA_METAL, TWIN_TANTO and TWIN_TANTO_OFFHAND use hybrid 2D GUI / 3D JSON definitions
        // in assets/shinobi/items/*.json and are intentionally omitted here so datagen never overwrites them.
        simpleItemWithTexture(itemModels, ShinobiItems.RAW_CHAKRA_METAL.get(), "item/weapons/raw_chakra_metal");
        simpleItemWithTexture(itemModels, ShinobiItems.ICHIRAKU_RAMEN.get(), "item/weapons/ichiraku_ramen");
        simpleItemWithTexture(itemModels, ShinobiItems.MILITARY_RATIONS_PILL.get(), "item/weapons/military_rations_pill");
        simpleItemWithTexture(itemModels, ShinobiItems.MEDICAL_POUCH.get(), "item/weapons/medical_pouch");
        simpleItemWithTexture(itemModels, ShinobiItems.SMOKE_BOMB.get(), "item/weapons/smoke_bomb");
        simpleItemWithTexture(itemModels, ShinobiBlocks.ITEM_PAPER_BOMB.get(), "item/weapons/paperbomb");

        // --- Armor & Masks ---
        simpleItemWithTexture(itemModels, ShinobiItems.CHUNIN_VEST.get(), "item/armor/chunin_vest");
        simpleItemWithTexture(itemModels, ShinobiItems.ANBU_ARMOR.get(), "item/armor/anbu_armor");
        simpleItemWithTexture(itemModels, ShinobiItems.AKATSUKI_CLOAK.get(), "item/armor/akatsuki_cloak");
        simpleItemWithTexture(itemModels, ShinobiItems.SHINOBI_LEGGINGS.get(), "item/armor/shinobi_leggings");
        simpleItemWithTexture(itemModels, ShinobiItems.SHINOBI_SANDALS.get(), "item/armor/shinobi_sandals");
        simpleItemWithTexture(itemModels, ShinobiItems.ANBU_LEGGINGS.get(), "item/armor/anbu_leggings");
        simpleItemWithTexture(itemModels, ShinobiItems.ANBU_BOOTS.get(), "item/armor/anbu_boots");
        simpleItemWithTexture(itemModels, ShinobiItems.WARRING_STATES_LEGGINGS.get(), "item/armor/warring_states_leggings");
        simpleItemWithTexture(itemModels, ShinobiItems.WARRING_STATES_BOOTS.get(), "item/armor/warring_states_boots");
        simpleItemWithTexture(itemModels, ShinobiItems.RED_ANBU_MASK.get(), "item/armor/red_anbu_mask");
        simpleItemWithTexture(itemModels, ShinobiItems.YELLOW_ANBU_MASK.get(), "item/armor/yellow_anbu_mask");
        simpleItemWithTexture(itemModels, ShinobiItems.GREEN_ANBU_MASK.get(), "item/armor/green_anbu_mask");
        simpleItemWithTexture(itemModels, ShinobiItems.BLUE_ANBU_MASK.get(), "item/armor/blue_anbu_mask");
        simpleItemWithTexture(itemModels, ShinobiItems.MIST_ANBU_MASK.get(), "item/armor/mist_anbu_mask");

        // --- Spawn Eggs ---
        Identifier spawnEggTemplate = Identifier.withDefaultNamespace("item/egg");
        itemModels.itemModelOutput.accept(ShinobiItems.ROGUE_NINJA_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        itemModels.itemModelOutput.accept(ShinobiItems.AKATSUKI_NINJA_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        itemModels.itemModelOutput.accept(ShinobiItems.CHAKRA_WOLF_SPAWN_EGG.get(), ItemModelUtils.plainModel(spawnEggTemplate));
        simpleItemWithTexture(itemModels, ShinobiItems.UCHIHA_BOSS_SPAWN_EGG.get(), "item/uchiha_boss_spawn_egg");

        // --- Block Items ---
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_BONSAI_TREE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/bonsai_tree")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_TRAINING_DUMMY.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/training_dummy")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_CHAKRA_METAL_ORE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/chakra_metal_ore")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_DEEPSLATE_CHAKRA_METAL_ORE.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/deepslate_chakra_metal_ore")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_CHAKRA_METAL_BLOCK.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/chakra_metal_block")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_MAKIBISHI.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/makibishi_4")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_WIRE_TRAP.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/wire_trap")));
        itemModels.itemModelOutput.accept(ShinobiBlocks.ITEM_WEAPON_RACK.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "block/weapon_rack")));

        // --- Headbands (Blank / Custom) ---
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_BLACK.get(), "item/armor/headbands/headband_black_blank");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_BLUE.get(), "item/armor/headbands/headband_blue_blank");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_RED.get(), "item/armor/headbands/headband_red_blank");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_LAVA.get(), "item/armor/headbands/headband_lava");

        // --- Headbands (Villages) ---
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_LEAF.get(), "item/armor/headbands/headband_leaf");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_LEAF_BLACK.get(), "item/armor/headbands/headband_leaf_black");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_ROCK.get(), "item/armor/headbands/headband_rock");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_SOUND.get(), "item/armor/headbands/headband_sound");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_SAND.get(), "item/armor/headbands/headband_sand");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_CLOUD.get(), "item/armor/headbands/headband_cloud");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_GRASS.get(), "item/armor/headbands/headband_grass");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_MIST.get(), "item/armor/headbands/headband_mist");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_RAIN.get(), "item/armor/headbands/headband_rain");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_WATERFALL.get(), "item/armor/headbands/headband_waterfall");

        // --- Headbands (Scratched Variants) ---
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_LEAF_SCRATCHED.get(), "item/armor/headbands/headband_leaf_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_LEAF_BLACK_SCRATCHED.get(), "item/armor/headbands/headband_leaf_black_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_ROCK_SCRATCHED.get(), "item/armor/headbands/headband_rock_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_SAND_SCRATCHED.get(), "item/armor/headbands/headband_sand_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_SOUND_SCRATCHED.get(), "item/armor/headbands/headband_sound_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_MIST_SCRATCHED.get(), "item/armor/headbands/headband_mist_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_WATERFALL_SCRATCHED.get(), "item/armor/headbands/headband_waterfall_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_CLOUD_SCRATCHED.get(), "item/armor/headbands/headband_cloud_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_RAIN_SCRATCHED.get(), "item/armor/headbands/headband_rain_scratched");
        simpleItemWithTexture(itemModels, ShinobiItems.HEADBAND_GRASS_SCRATCHED.get(), "item/armor/headbands/headband_grass_scratched");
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
