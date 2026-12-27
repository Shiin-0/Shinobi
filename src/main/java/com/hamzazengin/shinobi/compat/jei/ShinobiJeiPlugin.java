package com.hamzazengin.shinobi.compat.jei;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.item.ShinobiItems;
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
                        new ItemStack(ShinobiItems.BLANK_JUTSU_SCROLL.get()),
                        new ItemStack(ShinobiItems.SCROLL_RASENGAN.get()),
                        new ItemStack(ShinobiItems.SCROLL_CHIDORI.get()),
                        new ItemStack(ShinobiItems.SCROLL_SHADOW_CLONE.get()),
                        new ItemStack(ShinobiItems.SCROLL_KIRIN.get()),
                        new ItemStack(ShinobiItems.SCROLL_EIGHT_GATES.get()),
                        new ItemStack(ShinobiItems.SCROLL_RASENSHURIKEN.get()),
                        new ItemStack(ShinobiItems.SCROLL_STONE_SPIKES.get()),
                        new ItemStack(ShinobiItems.SCROLL_WATER_DRAGON.get()),
                        new ItemStack(ShinobiItems.SCROLL_CHIDORI_STREAM.get())
                ),
                Component.translatable("jei.shinobi.info.jutsu_scrolls")
        );

        registration.addItemStackInfo(
                new ItemStack(ShinobiItems.CHAKRA_PAPER.get()),
                Component.translatable("jei.shinobi.info.chakra_paper")
        );

        registration.addItemStackInfo(
                new ItemStack(ShinobiItems.SUMMONING_CONTRACT_SCROLL.get()),
                Component.translatable("jei.shinobi.info.summoning_contract_scroll")
        );

        registration.addItemStackInfo(
                new ItemStack(ShinobiItems.CLAN_REBIRTH_SCROLL.get()),
                Component.translatable("jei.shinobi.info.clan_rebirth_scroll")
        );

        registration.addItemStackInfo(
                new ItemStack(ShinobiItems.TWIN_TANTO.get()),
                Component.translatable("jei.shinobi.info.twin_tanto")
        );

        registration.addItemStackInfo(
                new ItemStack(ShinobiItems.SEALED_AMMO_SCROLL.get()),
                Component.translatable("jei.shinobi.info.sealed_ammo_scroll")
        );

        registration.addItemStackInfo(
                List.of(
                        new ItemStack(ShinobiItems.KAGE_HAT.get()),
                        new ItemStack(ShinobiItems.KAZEKAGE_HAT.get()),
                        new ItemStack(ShinobiItems.MIZUKAGE_HAT.get()),
                        new ItemStack(ShinobiItems.RAIKAGE_HAT.get()),
                        new ItemStack(ShinobiItems.TSUCHIKAGE_HAT.get())
                ),
                Component.translatable("jei.shinobi.info.kage_hats")
        );

        registration.addItemStackInfo(
                List.of(
                        new ItemStack(ShinobiItems.GUNBAI_UCHIWA.get()),
                        new ItemStack(ShinobiItems.SAGE_CLOAK.get())
                ),
                Component.translatable("jei.shinobi.info.boss_drops")
        );
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(
                VanillaTypes.ITEM_STACK,
                List.of(new ItemStack(ShinobiItems.TWIN_TANTO_OFFHAND.get()))
        );
    }
}
