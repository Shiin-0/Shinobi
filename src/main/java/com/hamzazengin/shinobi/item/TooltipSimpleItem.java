package com.hamzazengin.shinobi.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Simple item that displays 1 or 2 localized description tooltip lines.
 */
public class TooltipSimpleItem extends Item {

    private final String tooltipKey;
    private final String hintKey;

    public TooltipSimpleItem(Properties properties, String tooltipKey) {
        this(properties, tooltipKey, null);
    }

    public TooltipSimpleItem(Properties properties, String tooltipKey, String hintKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
        this.hintKey = hintKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        if (this.tooltipKey != null && !this.tooltipKey.isBlank()) {
            tooltipAdder.accept(Component.translatable(this.tooltipKey).withStyle(ChatFormatting.GRAY));
        }
        if (this.hintKey != null && !this.hintKey.isBlank()) {
            tooltipAdder.accept(Component.translatable(this.hintKey).withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
