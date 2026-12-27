package com.hamzazengin.shinobi.datagen;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.recipes.RecipeProvider;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.Set;

/**
 * Registers server and client data generation providers for NeoForge {@code runData}.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShinobiDataGenerators {

    @SubscribeEvent
    public static void gatherServerData(GatherDataEvent.Server event) {
        event.addProvider(DatapackBuiltinEntriesProvider.forReloadableLayer(
                event.getGenerator().getPackOutput(),
                "ShinobiMod Recipes",
                event.getWorldLookupProvider(),
                event.getReloadableLookupProvider(),
                new RegistrySetBuilder().add(RecipeProvider.asBootstrap(RecipeGen::new)),
                Set.of(ShinobiMod.MOD_ID)
        ));
        event.createProvider(ShinobiGlobalLootModifierProvider::new);
    }

    @SubscribeEvent
    public static void gatherClientData(GatherDataEvent.Client event) {
        event.createProvider(ShinobiItemModelProvider::new);
        event.createProvider(ShinobiBlockStateProvider::new);
    }
}
