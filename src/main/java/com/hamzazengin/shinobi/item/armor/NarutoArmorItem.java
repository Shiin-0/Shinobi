package com.hamzazengin.shinobi.item.armor;

import com.hamzazengin.shinobi.item.interfaces.IShouldHideNameplate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Custom shinobi armor item supporting 3D model/texture binding, nameplate hiding,
 * gold passive tooltips, and declarative equipment slot passive bonus aggregation.
 */
public class NarutoArmorItem extends Item implements IShouldHideNameplate {

    public static final float ANBU_BOOTS_BACKSTAB_SYNERGY_BONUS = 0.15F;

    private static final float MAX_SINGLE_REDUCTION = 0.95F;
    private static final float MAX_TOTAL_FALL_REDUCTION = 0.90F;
    private static final float MAX_TOTAL_KNOCKBACK_RESISTANCE = 0.85F;
    private static final float MAX_TOTAL_JUTSU_REDUCTION = 0.60F;
    private static final float MAX_TOTAL_MOVEMENT_SPEED_BONUS = 0.50F;
    private static final float MAX_TOTAL_STEALTH_SPEED_BONUS = 0.50F;

    /**
     * Vanilla non-chestplate armor slots (headbands/masks/hats, leggings/belts, sandals/boots)
     * that contribute to {@link #getAccessoryStaminaRegenBonus} and {@link #getAccessoryChakraRegenBonus}.
     * External Curios/Accessories support is intentionally tag-only with zero compile-time dependency.
     */
    private static final EquipmentSlot[] ACCESSORY_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final EquipmentSlot[] ALL_ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    @Nullable
    private Object armorModel;
    @Nullable
    private String armorTexture;
    private boolean hideNameplate;
    @Nullable
    private String tooltipKey;

    private float staminaRegenBonus;
    private float chakraRegenBonus;
    private float fallDamageReduction;
    private float knockbackResistanceBonus;
    private float jutsuDamageReduction;
    private float movementSpeedBonus;
    private float stealthSpeedBonus;
    private boolean anbuStealthSynergy;

    public NarutoArmorItem(ArmorMaterial material, ArmorType type, Properties properties) {
        super(properties.humanoidArmor(material, type));
    }

    @Nullable
    public Object getArmorModel() {
        return this.armorModel;
    }

    public NarutoArmorItem setArmorModel(@Nullable Object armorModel) {
        this.armorModel = armorModel;
        return this;
    }

    @Nullable
    public String getArmorTexture() {
        return this.armorTexture;
    }

    public NarutoArmorItem setArmorTexture(@Nullable String armorTexture) {
        this.armorTexture = armorTexture;
        return this;
    }

    public NarutoArmorItem setShouldHideNameplate(boolean hideNameplate) {
        this.hideNameplate = hideNameplate;
        return this;
    }

    @Override
    public boolean shouldHideNameplate(Entity entity) {
        return this.hideNameplate;
    }

    public NarutoArmorItem setTooltipKey(@Nullable String tooltipKey) {
        this.tooltipKey = tooltipKey;
        return this;
    }

    @Nullable
    public String getTooltipKey() {
        return this.tooltipKey;
    }

    public NarutoArmorItem setStaminaRegenBonus(float bonus) {
        this.staminaRegenBonus = sanitizeNonNegative(bonus);
        return this;
    }

    public float getStaminaRegenBonus() {
        return this.staminaRegenBonus;
    }

    public NarutoArmorItem setChakraRegenBonus(float bonus) {
        this.chakraRegenBonus = sanitizeNonNegative(bonus);
        return this;
    }

    public float getChakraRegenBonus() {
        return this.chakraRegenBonus;
    }

    public NarutoArmorItem setFallDamageReduction(float reduction) {
        this.fallDamageReduction = sanitizeReduction(reduction);
        return this;
    }

    public float getFallDamageReduction() {
        return this.fallDamageReduction;
    }

    public NarutoArmorItem setKnockbackResistanceBonus(float bonus) {
        this.knockbackResistanceBonus = sanitizeReduction(bonus);
        return this;
    }

    public float getKnockbackResistanceBonus() {
        return this.knockbackResistanceBonus;
    }

    public NarutoArmorItem setJutsuDamageReduction(float reduction) {
        this.jutsuDamageReduction = sanitizeReduction(reduction);
        return this;
    }

    public float getJutsuDamageReduction() {
        return this.jutsuDamageReduction;
    }

    public NarutoArmorItem setMovementSpeedBonus(float bonus) {
        this.movementSpeedBonus = sanitizeNonNegative(bonus);
        return this;
    }

    public float getMovementSpeedBonus() {
        return this.movementSpeedBonus;
    }

    public NarutoArmorItem setStealthSpeedBonus(float bonus) {
        this.stealthSpeedBonus = sanitizeNonNegative(bonus);
        return this;
    }

    public float getStealthSpeedBonus() {
        return this.stealthSpeedBonus;
    }

    public NarutoArmorItem setAnbuStealthSynergy(boolean enabled) {
        this.anbuStealthSynergy = enabled;
        return this;
    }

    public boolean hasAnbuStealthSynergy() {
        return this.anbuStealthSynergy;
    }

    public static float getAccessoryStaminaRegenBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ACCESSORY_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getStaminaRegenBonus();
            }
        }
        return total;
    }

    public static float getAccessoryChakraRegenBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ACCESSORY_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getChakraRegenBonus();
            }
        }
        return total;
    }

    public static float getTotalFallDamageReduction(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getFallDamageReduction();
            }
        }
        return Math.min(total, MAX_TOTAL_FALL_REDUCTION);
    }

    public static float getTotalKnockbackResistance(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getKnockbackResistanceBonus();
            }
        }
        return Math.min(total, MAX_TOTAL_KNOCKBACK_RESISTANCE);
    }

    public static float getTotalJutsuDamageReduction(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getJutsuDamageReduction();
            }
        }
        return Math.min(total, MAX_TOTAL_JUTSU_REDUCTION);
    }

    public static float getTotalMovementSpeedBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getMovementSpeedBonus();
            }
        }
        return Math.min(total, MAX_TOTAL_MOVEMENT_SPEED_BONUS);
    }

    public static float getTotalStealthSpeedBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor) {
                total += armor.getStealthSpeedBonus();
            }
        }
        return Math.min(total, MAX_TOTAL_STEALTH_SPEED_BONUS);
    }

    public static boolean hasAnbuStealthSynergy(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof NarutoArmorItem armor && armor.hasAnbuStealthSynergy()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        if (this.tooltipKey != null && !this.tooltipKey.isBlank()) {
            tooltip.accept(Component.translatable(this.tooltipKey).withStyle(ChatFormatting.GOLD));
        }
    }

    private static float sanitizeNonNegative(float value) {
        if (!Float.isFinite(value) || value < 0.0F) {
            return 0.0F;
        }
        return value;
    }

    private static float sanitizeReduction(float value) {
        return Math.min(sanitizeNonNegative(value), MAX_SINGLE_REDUCTION);
    }
}
