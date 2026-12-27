package com.hamzazengin.shinobi.compat;

import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import com.hamzazengin.shinobi.item.interfaces.IShouldHideNameplate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Central equipment resolver uniting vanilla armor slots with optional Curios and Accessories
 * slots behind strict category-based anti-stacking rules and fast-path early returns.
 */
public final class ShinobiEquipmentBridge {

    private ShinobiEquipmentBridge() {
    }

    /**
     * Collects all non-empty extra accessory stacks from Curios and Accessories if loaded.
     */
    public static List<ItemStack> getExtraAccessoryStacks(@Nullable LivingEntity entity) {
        if (entity == null || (!ShinobiCompat.isCuriosLoaded() && !ShinobiCompat.isAccessoriesLoaded())) {
            return Collections.emptyList();
        }
        List<ItemStack> curios = CuriosSlotBridge.getEquippedStacks(entity);
        List<ItemStack> accessories = AccessoriesSlotBridge.getEquippedStacks(entity);
        if (curios.isEmpty() && accessories.isEmpty()) {
            return Collections.emptyList();
        }
        if (accessories.isEmpty()) {
            return curios;
        }
        if (curios.isEmpty()) {
            return accessories;
        }
        List<ItemStack> combined = new ArrayList<>(curios.size() + accessories.size());
        combined.addAll(curios);
        combined.addAll(accessories);
        return combined;
    }

    /**
     * Resolves the single active Kage Hat item (anti-stacking: at most one Kage Hat applies).
     * Fast-path: returns immediately if the vanilla {@code HEAD} slot already holds a Kage Hat.
     */
    public static Item resolvePrimaryKageHat(@Nullable Player player) {
        if (player == null) {
            return Items.AIR;
        }
        Item vanillaHead = player.getItemBySlot(EquipmentSlot.HEAD).getItem();
        if (PlayerEvents.isKageHat(vanillaHead)) {
            return vanillaHead;
        }
        List<ItemStack> extras = getExtraAccessoryStacks(player);
        if (extras.isEmpty()) {
            return Items.AIR;
        }
        for (ItemStack stack : extras) {
            if (!stack.isEmpty() && PlayerEvents.isKageHat(stack.getItem())) {
                return stack.getItem();
            }
        }
        return Items.AIR;
    }

    public static boolean hasKageHat(@Nullable Player player) {
        return resolvePrimaryKageHat(player) != Items.AIR;
    }

    /**
     * Pure helper for unit testing Kage Hat anti-stacking priority (vanilla head first, then extras).
     */
    public static Item selectPrimaryKageHat(@Nullable Item vanillaHead, @Nullable List<Item> extraItems) {
        if (vanillaHead != null && PlayerEvents.isKageHat(vanillaHead)) {
            return vanillaHead;
        }
        if (extraItems != null) {
            for (Item item : extraItems) {
                if (item != null && PlayerEvents.isKageHat(item)) {
                    return item;
                }
            }
        }
        return Items.AIR;
    }

    /**
     * Pure anti-stacking helper taking the single highest bonus across vanilla head and extra accessory slots.
     */
    public static float computeCappedHeadBonus(float vanillaHeadBonus, @Nullable List<Float> extraHeadBonuses) {
        float maxBonus = Math.max(0.0F, vanillaHeadBonus);
        if (extraHeadBonuses != null) {
            for (Float bonus : extraHeadBonuses) {
                if (bonus != null && bonus > maxBonus) {
                    maxBonus = bonus;
                }
            }
        }
        return maxBonus;
    }

    /**
     * Computes total accessory stamina regen bonus with category-level anti-stacking:
     * highest single bonus across head/extra accessory slots + vanilla legs + vanilla feet.
     */
    public static float computeAccessoryStaminaRegenBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float headBonus = extractStaminaBonus(player.getItemBySlot(EquipmentSlot.HEAD));
        for (ItemStack stack : getExtraAccessoryStacks(player)) {
            float extra = extractStaminaBonus(stack);
            if (extra > headBonus) {
                headBonus = extra;
            }
        }
        return headBonus
                + extractStaminaBonus(player.getItemBySlot(EquipmentSlot.LEGS))
                + extractStaminaBonus(player.getItemBySlot(EquipmentSlot.FEET));
    }

    /**
     * Computes total accessory chakra regen bonus with category-level anti-stacking:
     * highest single bonus across head/extra accessory slots + vanilla legs + vanilla feet.
     */
    public static float computeAccessoryChakraRegenBonus(@Nullable Player player) {
        if (player == null) {
            return 0.0F;
        }
        float headBonus = extractChakraBonus(player.getItemBySlot(EquipmentSlot.HEAD));
        for (ItemStack stack : getExtraAccessoryStacks(player)) {
            float extra = extractChakraBonus(stack);
            if (extra > headBonus) {
                headBonus = extra;
            }
        }
        return headBonus
                + extractChakraBonus(player.getItemBySlot(EquipmentSlot.LEGS))
                + extractChakraBonus(player.getItemBySlot(EquipmentSlot.FEET));
    }

    /**
     * Returns true if the entity's vanilla {@code HEAD} slot or any equipped Curios/Accessories slot
     * implements {@link IShouldHideNameplate} and requests nameplate hiding.
     * Fast-path: returns immediately when vanilla {@code HEAD} already hides the nameplate.
     */
    public static boolean shouldHideNameplate(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        ItemStack vanillaHead = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (!vanillaHead.isEmpty()
                && vanillaHead.getItem() instanceof IShouldHideNameplate hideNameplate
                && hideNameplate.shouldHideNameplate(entity)) {
            return true;
        }
        List<ItemStack> extras = getExtraAccessoryStacks(entity);
        if (extras.isEmpty()) {
            return false;
        }
        for (ItemStack stack : extras) {
            if (!stack.isEmpty()
                    && stack.getItem() instanceof IShouldHideNameplate hideNameplate
                    && hideNameplate.shouldHideNameplate(entity)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Pure helper for unit testing nameplate-hiding checks across vanilla head and extra slots.
     */
    public static boolean anyHidesNameplate(@Nullable Item vanillaHead,
                                            @Nullable List<Item> extraItems,
                                            Predicate<Item> predicate) {
        if (predicate == null) {
            return false;
        }
        if (vanillaHead != null && predicate.test(vanillaHead)) {
            return true;
        }
        if (extraItems != null) {
            for (Item item : extraItems) {
                if (item != null && predicate.test(item)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static float extractStaminaBonus(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof ShinobiArmorItem armor) {
            return Math.max(0.0F, armor.getStaminaRegenBonus());
        }
        return 0.0F;
    }

    private static float extractChakraBonus(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof ShinobiArmorItem armor) {
            return Math.max(0.0F, armor.getChakraRegenBonus());
        }
        return 0.0F;
    }
}
