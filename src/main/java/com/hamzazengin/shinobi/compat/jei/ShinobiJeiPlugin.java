package com.hamzazengin.shinobi.compat.jei;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.item.NarutoItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Optional JEI plugin for Minecraft 26.3 NeoForge.
 * Discovered automatically by JEI via {@link JeiPlugin}; never imported by core mod classes.
 * Provides acquisition/mechanic info pages for key Shinobi items and hides the internal
 * {@code twin_tanto_offhand} item from the ingredient list.
 */
@JeiPlugin
public final class ShinobiJeiPlugin implements IModPlugin {

    private static final Identifier PLUGIN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(
                List.of(
                        new ItemStack(NarutoItems.BLANK_JUTSU_SCROLL.get()),
                        new ItemStack(NarutoItems.SCROLL_RASENGAN.get()),
                        new ItemStack(NarutoItems.SCROLL_CHIDORI.get()),
                        new ItemStack(NarutoItems.SCROLL_SHADOW_CLONE.get()),
                        new ItemStack(NarutoItems.SCROLL_KIRIN.get()),
                        new ItemStack(NarutoItems.SCROLL_EIGHT_GATES.get()),
                        new ItemStack(NarutoItems.SCROLL_RASENSHURIKEN.get()),
                        new ItemStack(NarutoItems.SCROLL_STONE_SPIKES.get()),
                        new ItemStack(NarutoItems.SCROLL_WATER_DRAGON.get()),
                        new ItemStack(NarutoItems.SCROLL_CHIDORI_STREAM.get())
                ),
                Component.translatable("jei.shinobi.info.jutsu_scrolls")
        );

        registration.addItemStackInfo(
                new ItemStack(NarutoItems.CHAKRA_PAPER.get()),
                Component.translatable("jei.shinobi.info.chakra_paper")
        );

        registration.addItemStackInfo(
                new ItemStack(NarutoItems.SUMMONING_CONTRACT_SCROLL.get()),
                Component.translatable("jei.shinobi.info.summoning_contract_scroll")
        );

        registration.addItemStackInfo(
                new ItemStack(NarutoItems.CLAN_REBIRTH_SCROLL.get()),
                Component.translatable("jei.shinobi.info.clan_rebirth_scroll")
        );

        registration.addItemStackInfo(
                new ItemStack(NarutoItems.TWIN_TANTO.get()),
                Component.translatable("jei.shinobi.info.twin_tanto")
        );

        registration.addItemStackInfo(
                new ItemStack(NarutoItems.SEALED_AMMO_SCROLL.get()),
                Component.translatable("jei.shinobi.info.sealed_ammo_scroll")
        );

        registration.addItemStackInfo(
                List.of(
                        new ItemStack(NarutoItems.KAGE_HAT.get()),
                        new ItemStack(NarutoItems.KAZEKAGE_HAT.get()),
                        new ItemStack(NarutoItems.MIZUKAGE_HAT.get()),
                        new ItemStack(NarutoItems.RAIKAGE_HAT.get()),
                        new ItemStack(NarutoItems.TSUCHIKAGE_HAT.get())
                ),
                Component.translatable("jei.shinobi.info.kage_hats")
        );

        registration.addItemStackInfo(
                List.of(
                        new ItemStack(NarutoItems.GUNBAI_UCHIWA.get()),
                        new ItemStack(NarutoItems.SAGE_CLOAK.get())
                ),
                Component.translatable("jei.shinobi.info.boss_drops")
        );
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(
                VanillaTypes.ITEM_STACK,
                List.of(new ItemStack(NarutoItems.TWIN_TANTO_OFFHAND.get()))
        );
    }
}
