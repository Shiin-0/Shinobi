package com.hamzazengin.shinobi.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Endgame summoning key crafted from 3 Crimson Seal Fragments.
 * In v1.5 Phase 1 right-clicking gives a localized hint pointing to the Valley of the End Altar
 * without consuming the item.
 */
public class CrimsonSummoningSealItem extends Item {

    public CrimsonSummoningSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("item.shinobi.crimson_summoning_seal.use_hint")
                    .withStyle(ChatFormatting.DARK_RED));
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                    SoundSource.PLAYERS, 0.65F, 0.75F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("item.shinobi.crimson_summoning_seal.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("item.shinobi.crimson_summoning_seal.hint")
                .withStyle(ChatFormatting.DARK_RED));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
