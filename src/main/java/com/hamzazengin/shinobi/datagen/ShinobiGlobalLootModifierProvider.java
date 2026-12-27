package com.hamzazengin.shinobi.datagen;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.loot.AddShinobiLootModifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * NeoForge 26.3 DataGen provider for Global Loot Modifiers.
 * Outputs directly to data/shinobi/loot_modifiers/*.json without a legacy global_loot_modifiers.json index.
 */
public class ShinobiGlobalLootModifierProvider extends GlobalLootModifierProvider {

    private static final List<Identifier> STANDARD_CHEST_TABLES = List.of(
            Identifier.withDefaultNamespace("chests/simple_dungeon"),
            Identifier.withDefaultNamespace("chests/desert_pyramid"),
            Identifier.withDefaultNamespace("chests/jungle_temple"),
            Identifier.withDefaultNamespace("chests/abandoned_mineshaft"),
            Identifier.withDefaultNamespace("chests/village/village_weaponsmith"),
            Identifier.withDefaultNamespace("chests/nether_bridge"),
            Identifier.withDefaultNamespace("chests/stronghold_corridor")
    );

    private static final List<Identifier> HIGH_TIER_CHEST_TABLES = List.of(
            Identifier.withDefaultNamespace("chests/end_city_treasure"),
            Identifier.withDefaultNamespace("chests/ancient_city"),
            Identifier.withDefaultNamespace("chests/bastion_treasure"),
            Identifier.withDefaultNamespace("chests/stronghold_library"),
            Identifier.withDefaultNamespace("chests/stronghold_corridor"),
            Identifier.withDefaultNamespace("chests/nether_bridge")
    );

    public ShinobiGlobalLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ShinobiMod.MOD_ID);
    }

    @Override
    protected void start() {
        // Common & Uncommon Shinobi supplies (early/mid-game vanilla chests)
        addChestLoot("chest_kunai", STANDARD_CHEST_TABLES, ShinobiItems.KUNAI.get(), 0.25F, 4, 12);
        addChestLoot("chest_shuriken", STANDARD_CHEST_TABLES, ShinobiItems.SHURIKEN.get(), 0.25F, 4, 16);
        addChestLoot("chest_smoke_bomb", STANDARD_CHEST_TABLES, ShinobiItems.SMOKE_BOMB.get(), 0.20F, 2, 6);
        addChestLoot("chest_military_rations_pill", STANDARD_CHEST_TABLES, ShinobiItems.MILITARY_RATIONS_PILL.get(), 0.20F, 1, 4);
        addChestLoot("chest_ichiraku_ramen", STANDARD_CHEST_TABLES, ShinobiItems.ICHIRAKU_RAMEN.get(), 0.15F, 1, 3);
        addChestLoot("chest_chakra_metal", STANDARD_CHEST_TABLES, ShinobiItems.CHAKRA_METAL.get(), 0.14F, 1, 4);
        addChestLoot("chest_fuma_shuriken", STANDARD_CHEST_TABLES, ShinobiItems.FUMA_SHURIKEN.get(), 0.10F, 1, 3);
        addChestLoot("chest_blank_jutsu_scroll", STANDARD_CHEST_TABLES, ShinobiItems.BLANK_JUTSU_SCROLL.get(), 0.06F, 1, 1);

        // A-Rank Jutsu Scrolls (rare in standard dungeon/temple chests)
        addChestLoot("chest_scroll_rasengan", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_RASENGAN.get(), 0.035F, 1, 1);
        addChestLoot("chest_scroll_chidori", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_CHIDORI.get(), 0.035F, 1, 1);
        addChestLoot("chest_scroll_shadow_clone", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_SHADOW_CLONE.get(), 0.040F, 1, 1);
        addChestLoot("chest_scroll_stone_spikes", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_STONE_SPIKES.get(), 0.030F, 1, 1);
        addChestLoot("chest_scroll_water_dragon", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_WATER_DRAGON.get(), 0.025F, 1, 1);
        addChestLoot("chest_scroll_chidori_stream", STANDARD_CHEST_TABLES, ShinobiItems.SCROLL_CHIDORI_STREAM.get(), 0.025F, 1, 1);

        // S-Rank & Forbidden Scrolls (ultra-rare, late-game vanilla chests only)
        addChestLoot("chest_scroll_kirin", HIGH_TIER_CHEST_TABLES, ShinobiItems.SCROLL_KIRIN.get(), 0.012F, 1, 1);
        addChestLoot("chest_scroll_eight_gates", HIGH_TIER_CHEST_TABLES, ShinobiItems.SCROLL_EIGHT_GATES.get(), 0.010F, 1, 1);
        addChestLoot("chest_scroll_rasenshuriken", HIGH_TIER_CHEST_TABLES, ShinobiItems.SCROLL_RASENSHURIKEN.get(), 0.010F, 1, 1);
        addChestLoot("chest_legendary_clan_rebirth_scroll", HIGH_TIER_CHEST_TABLES, ShinobiItems.CLAN_REBIRTH_SCROLL.get(), 0.008F, 1, 1);

        // Legendary Weapons (ultra-rare, late-game vanilla chests only)
        addChestLoot("chest_legendary_kusanagi_sword", HIGH_TIER_CHEST_TABLES, ShinobiItems.KUSANAGI_SWORD.get(), 0.008F, 1, 1);
        addChestLoot("chest_legendary_samehada", HIGH_TIER_CHEST_TABLES, ShinobiItems.SAMEHADA.get(), 0.006F, 1, 1);
        addChestLoot("chest_legendary_kubikiribocho", HIGH_TIER_CHEST_TABLES, ShinobiItems.KUBIKIRIBOCHO.get(), 0.007F, 1, 1);
        addChestLoot("chest_legendary_gunbai_uchiwa", HIGH_TIER_CHEST_TABLES, ShinobiItems.GUNBAI_UCHIWA.get(), 0.006F, 1, 1);
        addChestLoot("chest_legendary_hiraishin_kunai", HIGH_TIER_CHEST_TABLES, ShinobiItems.HIRAISHIN_KUNAI.get(), 0.012F, 1, 2);

        // Legendary Armor (ultra-rare, late-game vanilla chests only)
        addChestLoot("chest_legendary_sage_cloak", HIGH_TIER_CHEST_TABLES, ShinobiItems.SAGE_CLOAK.get(), 0.006F, 1, 1);
        addChestLoot("chest_legendary_akatsuki_cloak", HIGH_TIER_CHEST_TABLES, ShinobiItems.AKATSUKI_CLOAK.get(), 0.008F, 1, 1);
        addChestLoot("chest_legendary_warring_states_armor", HIGH_TIER_CHEST_TABLES, ShinobiItems.WARRING_STATES_ARMOR.get(), 0.007F, 1, 1);
        addChestLoot("chest_legendary_warring_states_leggings", HIGH_TIER_CHEST_TABLES, ShinobiItems.WARRING_STATES_LEGGINGS.get(), 0.007F, 1, 1);
        addChestLoot("chest_legendary_warring_states_boots", HIGH_TIER_CHEST_TABLES, ShinobiItems.WARRING_STATES_BOOTS.get(), 0.007F, 1, 1);
    }

    private void addChestLoot(String name, List<Identifier> targetTables, Item item, float chance, int minCount, int maxCount) {
        add(name, new AddShinobiLootModifier(
                Optional.empty(),
                IGlobalLootModifier.DEFAULT_PRIORITY,
                targetTables,
                item,
                chance,
                minCount,
                maxCount
        ));
    }
}
