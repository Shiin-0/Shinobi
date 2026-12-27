package com.hamzazengin.shinobi.registries;

import com.mojang.serialization.MapCodec;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.clans.Clan;
import com.hamzazengin.shinobi.loot.AddShinobiLootModifier;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

import java.util.function.Supplier;

/**
 * Defines custom Shinobi registries ({@code abilities}, {@code clans}) along with
 * global loot modifier codecs and advancement criterion triggers.
 */
public class ShinobiRegistries {

    public static final ResourceKey<Registry<Ability>> ABILITY_KEY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "abilities"));

    public static final ResourceKey<Registry<Clan>> CLANS_KEY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "clans"));

    public static final Registry<Ability> ABILITY =
            new RegistryBuilder<>(ABILITY_KEY).sync(true).create();

    public static final Registry<Clan> CLANS =
            new RegistryBuilder<>(CLANS_KEY).sync(true).create();

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> GLOBAL_LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ShinobiMod.MOD_ID);

    public static final Supplier<MapCodec<AddShinobiLootModifier>> ADD_NARUTO_LOOT =
            GLOBAL_LOOT_MODIFIER_SERIALIZERS.register("add_naruto_loot", () -> AddShinobiLootModifier.CODEC);

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGER_TYPES =
            DeferredRegister.create(Registries.TRIGGER_TYPE, ShinobiMod.MOD_ID);

    public static final Supplier<NinjaProgressTrigger> NINJA_PROGRESS_TRIGGER =
            TRIGGER_TYPES.register("ninja_progress", NinjaProgressTrigger::new);

    public static void init(NewRegistryEvent event) {
        event.register(ABILITY);
        event.register(CLANS);
    }

    public static void register(IEventBus eventBus) {
        GLOBAL_LOOT_MODIFIER_SERIALIZERS.register(eventBus);
        TRIGGER_TYPES.register(eventBus);
    }
}
