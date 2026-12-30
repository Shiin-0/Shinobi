package com.hamzazengin.shinobi.item.armor;

import com.hamzazengin.shinobi.item.ShinobiArmorItem;
import com.hamzazengin.shinobi.item.ShinobiArmorMaterial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.function.Consumer;

/**
 * Endgame chestplate cloak dropped by the Akatsuki Leader boss.
 * Uses the existing {@link ShinobiArmorItem} chestplate architecture (no Curios hard dependency).
 * Bounded passives: +12% max chakra bonus, +15% knockback resistance, and -6% jutsu CP cost efficiency.
 */
public class AkatsukiLeaderCloakItem extends ShinobiArmorItem {

    public static final float MAX_CHAKRA_BONUS_RATIO = 0.12F;
    public static final double KNOCKBACK_RESISTANCE_BONUS = 0.15D;
    public static final float CHAKRA_COST_EFFICIENCY = 0.06F;
    public static final float MIN_JUTSU_CHAKRA_COST = 1.0F;

    public AkatsukiLeaderCloakItem(Properties properties) {
        super(ShinobiArmorMaterial.AKATSUKI_MAT, ArmorType.CHESTPLATE,
                properties.rarity(Rarity.EPIC));
    }

    /**
     * Applies the bounded -6% chakra cost efficiency while guaranteeing no free/negative casts.
     */
    public static float applyCostEfficiency(float baseCost) {
        if (baseCost <= 0.0F) {
            return 0.0F;
        }
        float discounted = baseCost * (1.0F - CHAKRA_COST_EFFICIENCY);
        return Math.max(MIN_JUTSU_CHAKRA_COST, discounted);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("item.shinobi.akatsuki_leader_cloak.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("item.shinobi.akatsuki_leader_cloak.hint")
                .withStyle(ChatFormatting.DARK_RED));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
