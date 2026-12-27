package com.hamzazengin.shinobi.datagen;

import com.hamzazengin.shinobi.block.NarutoBlocks;
import com.hamzazengin.shinobi.item.NarutoItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

/**
 * Generates crafting and smelting recipes for all retained Shinobi weapons,
 * traps, armor pieces, scrolls, and chakra metal materials.
 */
public class RecipeGen extends RecipeProvider {

    protected RecipeGen(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements);
    }

    @Override
    protected void buildRecipes() {
        // --- ANBU Masks ---
        shaped(RecipeCategory.COMBAT, NarutoItems.RED_ANBU_MASK.get())
                .pattern(" C ")
                .pattern("RCR")
                .pattern(" C ")
                .define('C', Items.DYED_TERRACOTTA.white())
                .define('R', Items.DYE.red())
                .unlockedBy("has_terracotta", has(Items.DYED_TERRACOTTA.white()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.BLUE_ANBU_MASK.get())
                .pattern(" C ")
                .pattern("BCB")
                .pattern(" C ")
                .define('C', Items.DYED_TERRACOTTA.white())
                .define('B', Items.DYE.blue())
                .unlockedBy("has_terracotta", has(Items.DYED_TERRACOTTA.white()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.GREEN_ANBU_MASK.get())
                .pattern(" C ")
                .pattern("GCG")
                .pattern(" C ")
                .define('C', Items.DYED_TERRACOTTA.white())
                .define('G', Items.DYE.green())
                .unlockedBy("has_terracotta", has(Items.DYED_TERRACOTTA.white()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.YELLOW_ANBU_MASK.get())
                .pattern(" C ")
                .pattern("YCY")
                .pattern(" C ")
                .define('C', Items.DYED_TERRACOTTA.white())
                .define('Y', Items.DYE.yellow())
                .unlockedBy("has_terracotta", has(Items.DYED_TERRACOTTA.white()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.MIST_ANBU_MASK.get())
                .pattern(" C ")
                .pattern("ICI")
                .pattern(" C ")
                .define('C', Items.DYED_TERRACOTTA.white())
                .define('I', Items.DYE.lightBlue())
                .unlockedBy("has_terracotta", has(Items.DYED_TERRACOTTA.white()))
                .save(this.output);

        // --- Blank Headbands & Base Kage Hat ---
        shaped(RecipeCategory.COMBAT, NarutoItems.HEADBAND_BLUE.get())
                .pattern("WWW")
                .pattern("WIW")
                .define('W', Items.WOOL.blue())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.HEADBAND_BLACK.get())
                .pattern("WWW")
                .pattern("WIW")
                .define('W', Items.WOOL.black())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.HEADBAND_RED.get())
                .pattern("WWW")
                .pattern("WIW")
                .define('W', Items.WOOL.red())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.KAGE_HAT.get())
                .pattern(" R ")
                .pattern("RWR")
                .pattern("GGG")
                .define('R', Items.WOOL.red())
                .define('W', Items.WOOL.white())
                .define('G', Items.GOLD_INGOT)
                .unlockedBy("has_gold", has(Items.GOLD_INGOT))
                .save(this.output);

        // --- Thrown Weapons & Traps ---
        shaped(RecipeCategory.COMBAT, NarutoItems.KUNAI.get(), 4)
                .pattern("  I")
                .pattern(" I ")
                .pattern("S  ")
                .define('I', Items.IRON_INGOT)
                .define('S', Items.STICK)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(this.output);

        shapeless(RecipeCategory.COMBAT, NarutoItems.EXPLOSIVE_KUNAI.get())
                .requires(NarutoItems.KUNAI.get())
                .requires(NarutoBlocks.ITEM_PAPER_BOMB.get())
                .unlockedBy("has_kunai", has(NarutoItems.KUNAI.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.SHURIKEN.get(), 8)
                .pattern(" N ")
                .pattern("NIN")
                .pattern(" N ")
                .define('N', Items.IRON_NUGGET)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_iron", has(Items.IRON_INGOT))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.SENBON.get(), 16)
                .pattern("  N")
                .pattern(" N ")
                .pattern("N  ")
                .define('N', Items.IRON_NUGGET)
                .unlockedBy("has_iron_nugget", has(Items.IRON_NUGGET))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoBlocks.ITEM_PAPER_BOMB.get(), 2)
                .pattern("PPP")
                .pattern("PGP")
                .pattern("PPP")
                .define('P', Items.PAPER)
                .define('G', Items.GUNPOWDER)
                .unlockedBy("has_gunpowder", has(Items.GUNPOWDER))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoBlocks.ITEM_MAKIBISHI.get(), 4)
                .pattern(" N ")
                .pattern("N N")
                .define('N', Items.IRON_NUGGET)
                .unlockedBy("has_iron_nugget", has(Items.IRON_NUGGET))
                .save(this.output);

        shaped(RecipeCategory.REDSTONE, NarutoBlocks.ITEM_WIRE_TRAP.get(), 2)
                .pattern("SIS")
                .define('S', Items.STRING)
                .define('I', Items.IRON_NUGGET)
                .unlockedBy("has_string", has(Items.STRING))
                .save(this.output);

        // --- Weapons, Armor & Utility Blocks ---
        shaped(RecipeCategory.COMBAT, NarutoItems.JONIN_VEST.get())
                .pattern("C C")
                .pattern("GIG")
                .pattern("GGG")
                .define('C', NarutoItems.CHAKRA_METAL.get())
                .define('G', Items.WOOL.green())
                .define('I', Items.IRON_CHESTPLATE)
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.ANBU_TANTO.get())
                .pattern("  C")
                .pattern(" C ")
                .pattern("S  ")
                .define('C', NarutoItems.CHAKRA_METAL.get())
                .define('S', Items.STICK)
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.TWIN_TANTO.get())
                .pattern(" CG")
                .pattern("CDC")
                .pattern("GC ")
                .define('C', NarutoItems.CHAKRA_METAL.get())
                .define('G', Items.GOLD_INGOT)
                .define('D', Items.DARK_OAK_PLANKS)
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.GUNBAI_UCHIWA.get())
                .pattern("NCN")
                .pattern("OKO")
                .pattern(" S ")
                .define('N', Items.NETHERITE_INGOT)
                .define('C', NarutoBlocks.ITEM_CHAKRA_METAL_BLOCK.get())
                .define('K', NarutoItems.CHAKRA_RELIC_CORE.get())
                .define('O', Items.OBSIDIAN)
                .define('S', Items.STICK)
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.TOOLS, NarutoItems.MEDICAL_POUCH.get())
                .pattern(" L ")
                .pattern("LGL")
                .pattern(" L ")
                .define('L', Items.LEATHER)
                .define('G', Items.GLISTERING_MELON_SLICE)
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.SHINOBI_LEGGINGS.get())
                .pattern("LLL")
                .pattern("L L")
                .pattern("W W")
                .define('L', Items.LEATHER)
                .define('W', Items.WOOL.black())
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.SHINOBI_SANDALS.get())
                .pattern("W W")
                .pattern("L L")
                .define('L', Items.LEATHER)
                .define('W', Items.WOOL.blue())
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.ANBU_LEGGINGS.get())
                .pattern("CCC")
                .pattern("L L")
                .pattern("I I")
                .define('C', NarutoItems.CHAKRA_METAL.get())
                .define('L', Items.LEATHER)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.ANBU_BOOTS.get())
                .pattern("C C")
                .pattern("W W")
                .define('C', NarutoItems.CHAKRA_METAL.get())
                .define('W', Items.WOOL.black())
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.WARRING_STATES_LEGGINGS.get())
                .pattern("NKN")
                .pattern("C C")
                .pattern("R R")
                .define('N', Items.NETHERITE_INGOT)
                .define('K', NarutoItems.CHAKRA_RELIC_CORE.get())
                .define('C', NarutoBlocks.ITEM_CHAKRA_METAL_BLOCK.get())
                .define('R', Items.DYE.red())
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.COMBAT, NarutoItems.WARRING_STATES_BOOTS.get())
                .pattern("CKC")
                .pattern("N N")
                .pattern("R R")
                .define('C', NarutoBlocks.ITEM_CHAKRA_METAL_BLOCK.get())
                .define('K', NarutoItems.CHAKRA_RELIC_CORE.get())
                .define('N', Items.NETHERITE_INGOT)
                .define('R', Items.DYE.red())
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_WEAPON_RACK.get())
                .pattern("SSS")
                .pattern("P P")
                .pattern("PPP")
                .define('S', Items.STICK)
                .define('P', Items.OAK_PLANKS)
                .unlockedBy("has_planks", has(Items.OAK_PLANKS))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_TRAINING_DUMMY.get())
                .pattern(" H ")
                .pattern("SHS")
                .pattern(" P ")
                .define('H', Items.HAY_BLOCK)
                .define('S', Items.STICK)
                .define('P', Items.OAK_PLANKS)
                .unlockedBy("has_hay", has(Items.HAY_BLOCK))
                .save(this.output);

        // --- Scrolls & Chakra Metal Materials ---
        shaped(RecipeCategory.MISC, NarutoItems.BLANK_JUTSU_SCROLL.get())
                .pattern("SPP")
                .pattern("PIP")
                .pattern("PPS")
                .define('S', Items.STICK)
                .define('P', Items.PAPER)
                .define('I', Items.INK_SAC)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(this.output);

        shapeless(RecipeCategory.MISC, NarutoItems.CHAKRA_PAPER.get(), 4)
                .requires(Items.PAPER)
                .requires(NarutoItems.CHAKRA_METAL.get())
                .unlockedBy("has_chakra_metal", has(NarutoItems.CHAKRA_METAL.get()))
                .save(this.output);

        shaped(RecipeCategory.TOOLS, NarutoItems.SEALED_AMMO_SCROLL.get())
                .pattern(" S ")
                .pattern("PKP")
                .pattern(" S ")
                .define('S', Items.STICK)
                .define('P', Items.PAPER)
                .define('K', NarutoItems.KUNAI.get())
                .unlockedBy("has_kunai", has(NarutoItems.KUNAI.get()))
                .save(this.output);

        nineBlockStorageRecipes(
                RecipeCategory.MISC,
                NarutoItems.CHAKRA_METAL.get(),
                RecipeCategory.BUILDING_BLOCKS,
                NarutoBlocks.ITEM_CHAKRA_METAL_BLOCK.get()
        );

        oreSmelting(
                List.of(NarutoItems.RAW_CHAKRA_METAL.get(),
                        NarutoBlocks.ITEM_CHAKRA_METAL_ORE.get(),
                        NarutoBlocks.ITEM_DEEPSLATE_CHAKRA_METAL_ORE.get()),
                RecipeCategory.MISC,
                CookingBookCategory.MISC,
                NarutoItems.CHAKRA_METAL.get(),
                0.85F,
                200,
                "chakra_metal"
        );

        oreBlasting(
                List.of(NarutoItems.RAW_CHAKRA_METAL.get(),
                        NarutoBlocks.ITEM_CHAKRA_METAL_ORE.get(),
                        NarutoBlocks.ITEM_DEEPSLATE_CHAKRA_METAL_ORE.get()),
                RecipeCategory.MISC,
                CookingBookCategory.MISC,
                NarutoItems.CHAKRA_METAL.get(),
                0.85F,
                100,
                "chakra_metal"
        );

        // --- Phase 3A Building & Interior Blocks ---
        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_KAWARA_TILES.get(), 8)
                .pattern("BBB")
                .pattern("BCB")
                .pattern("BBB")
                .define('B', Items.STONE_BRICKS)
                .define('C', Items.COAL)
                .unlockedBy("has_stone_bricks", has(Items.STONE_BRICKS))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_KAWARA_STAIRS.get(), 4)
                .pattern("K  ")
                .pattern("KK ")
                .pattern("KKK")
                .define('K', NarutoBlocks.ITEM_KAWARA_TILES.get())
                .unlockedBy("has_kawara_tiles", has(NarutoBlocks.ITEM_KAWARA_TILES.get()))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_KAWARA_SLAB.get(), 6)
                .pattern("KKK")
                .define('K', NarutoBlocks.ITEM_KAWARA_TILES.get())
                .unlockedBy("has_kawara_tiles", has(NarutoBlocks.ITEM_KAWARA_TILES.get()))
                .save(this.output);

        stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_KAWARA_STAIRS.get(), NarutoBlocks.ITEM_KAWARA_TILES.get());
        stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_KAWARA_SLAB.get(), NarutoBlocks.ITEM_KAWARA_TILES.get(), 2);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_SHIKKUI_PLASTER.get(), 8)
                .pattern("CS ")
                .pattern("SB ")
                .define('C', Items.CLAY_BALL)
                .define('S', Items.SAND)
                .define('B', Items.BONE_MEAL)
                .unlockedBy("has_clay_ball", has(Items.CLAY_BALL))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_SHIKKUI_TIMBER_WALL.get(), 4)
                .pattern("PWP")
                .pattern("WSW")
                .pattern("PWP")
                .define('P', NarutoBlocks.ITEM_SHIKKUI_PLASTER.get())
                .define('W', net.minecraft.tags.ItemTags.PLANKS)
                .define('S', Items.STICK)
                .unlockedBy("has_shikkui_plaster", has(NarutoBlocks.ITEM_SHIKKUI_PLASTER.get()))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_SHOJI_DOOR.get(), 2)
                .pattern("SS")
                .pattern("SS")
                .pattern("PP")
                .define('S', NarutoBlocks.ITEM_SHOJI_PANEL.get())
                .define('P', net.minecraft.tags.ItemTags.PLANKS)
                .unlockedBy("has_shoji_panel", has(NarutoBlocks.ITEM_SHOJI_PANEL.get()))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_PAPER_LANTERN.get(), 2)
                .pattern(" S ")
                .pattern("PTP")
                .pattern(" S ")
                .define('S', Items.STICK)
                .define('P', Items.PAPER)
                .define('T', Items.TORCH)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_CHABUDAI_TABLE.get())
                .pattern("WWW")
                .pattern("S S")
                .define('W', net.minecraft.tags.ItemTags.WOODEN_SLABS)
                .define('S', Items.STICK)
                .unlockedBy("has_wooden_slabs", has(net.minecraft.tags.ItemTags.WOODEN_SLABS))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_ZABUTON_CUSHION.get(), 2)
                .pattern("WDW")
                .define('W', net.minecraft.tags.ItemTags.WOOL)
                .define('D', Items.DYE.blue())
                .unlockedBy("has_wool", has(net.minecraft.tags.ItemTags.WOOL))
                .save(this.output);

        shaped(RecipeCategory.BUILDING_BLOCKS, NarutoBlocks.ITEM_SCROLL_SHELF.get())
                .pattern("WWW")
                .pattern("PPP")
                .pattern("WWW")
                .define('W', net.minecraft.tags.ItemTags.PLANKS)
                .define('P', Items.PAPER)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(this.output);

        shaped(RecipeCategory.DECORATIONS, NarutoBlocks.ITEM_NOREN_CURTAIN.get(), 2)
                .pattern("SSS")
                .pattern("WDW")
                .define('S', Items.STICK)
                .define('W', net.minecraft.tags.ItemTags.WOOL)
                .define('D', Items.DYE.blue())
                .unlockedBy("has_wool", has(net.minecraft.tags.ItemTags.WOOL))
                .save(this.output);
    }
}
