package com.hamzazengin.shinobi.item.armor;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shinobi {@link ArmorMaterial} definitions for Shinobi armor tiers, headbands, masks, and Kage regalia.
 */
public final class ShinobiArmorMaterial {

    public static final ArmorMaterial ANBU_MAT = create(
            38,
            defense(3, 7, 8, 3, 8),
            12,
            SoundEvents.ARMOR_EQUIP_IRON,
            2.5F,
            0.05F,
            ItemTags.REPAIRS_IRON_ARMOR,
            "anbu"
    );

    public static final ArmorMaterial HEADBAND = create(
            15,
            defense(2, 4, 5, 2, 4),
            8,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            0.5F,
            0.0F,
            ItemTags.REPAIRS_LEATHER_ARMOR,
            "headband"
    );

    public static final ArmorMaterial CHUNIN_MAT = create(
            22,
            defense(2, 5, 6, 2, 5),
            10,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            1.0F,
            0.0F,
            ItemTags.REPAIRS_LEATHER_ARMOR,
            "chunin"
    );

    public static final ArmorMaterial AKATSUKI_MAT = create(
            42,
            defense(3, 8, 8, 3, 8),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            3.0F,
            0.10F,
            ItemTags.REPAIRS_LEATHER_ARMOR,
            "akatsuki"
    );

    public static final ArmorMaterial JONIN_MAT = create(
            40,
            defense(3, 6, 8, 3, 8),
            14,
            SoundEvents.ARMOR_EQUIP_IRON,
            2.5F,
            0.05F,
            ItemTags.REPAIRS_IRON_ARMOR,
            "jonin"
    );

    public static final ArmorMaterial WARRING_STATES_MAT = create(
            44,
            defense(3, 6, 8, 3, 9),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.5F,
            0.15F,
            ItemTags.REPAIRS_NETHERITE_ARMOR,
            "warring_states"
    );

    public static final ArmorMaterial KAGE_MAT = create(
            40,
            defense(3, 6, 7, 4, 7),
            18,
            SoundEvents.ARMOR_EQUIP_GOLD,
            2.5F,
            0.10F,
            ItemTags.REPAIRS_GOLD_ARMOR,
            "kage"
    );

    public static final ArmorMaterial SAGE_MAT = create(
            42,
            defense(3, 7, 8, 3, 8),
            16,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            3.0F,
            0.05F,
            ItemTags.REPAIRS_LEATHER_ARMOR,
            "sage"
    );

    private ShinobiArmorMaterial() {
    }

    private static Map<ArmorType, Integer> defense(int boots, int leggings, int chestplate, int helmet, int body) {
        EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, boots);
        map.put(ArmorType.LEGGINGS, leggings);
        map.put(ArmorType.CHESTPLATE, chestplate);
        map.put(ArmorType.HELMET, helmet);
        map.put(ArmorType.BODY, body);
        return map;
    }

    private static ArmorMaterial create(
            int durability,
            Map<ArmorType, Integer> defense,
            int enchantmentValue,
            Holder<SoundEvent> equipSound,
            float toughness,
            float knockbackResistance,
            TagKey<Item> repairIngredient,
            String assetName
    ) {
        ResourceKey<EquipmentAsset> assetKey = ResourceKey.create(
                EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, assetName)
        );
        return new ArmorMaterial(
                durability,
                defense,
                enchantmentValue,
                equipSound,
                toughness,
                knockbackResistance,
                repairIngredient,
                assetKey
        );
    }
}
