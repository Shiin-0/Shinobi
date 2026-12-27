package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Linked offhand blade spawned solely while {@link TwinTantoItem} is in dual-wield mode.
 * Never shown in creative tabs, never craftable, never drops, and forwards durability
 * damage directly to its paired mainhand Twin Tantō without prematurely closing it
 * during Better Combat offhand strikes or normal melee hits.
 */
public class TwinTantoOffhandItem extends Item {

    public TwinTantoOffhandItem(Properties properties) {
        super(properties.sword(ToolMaterial.DIAMOND, 2.5F, -1.7F).rarity(Rarity.RARE));
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player) {
            String pairId = TwinTantoItem.getPairId(stack);
            ItemStack main = TwinTantoItem.findPairedMainHand(player, pairId);
            if (!main.isEmpty()) {
                EquipmentSlot slot = (main == player.getOffhandItem()) ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
                main.hurtAndBreak(1, player, slot);
                if (main.isEmpty() || !main.is(ShinobiItems.TWIN_TANTO.get())) {
                    // Main blade actually broke: remove linked offhand immediately
                    stack.setCount(0);
                    return;
                }
                TwinTantoItem.syncOffhandFromMain(main, stack);
                return;
            }
        }
        // Only remove if no paired main blade exists anywhere on the player
        if (attacker instanceof Player player && TwinTantoItem.getPairId(stack) != null) {
            // Leave inventory invariant cleanup to handle genuine unlinked states safely
            return;
        }
        stack.setCount(0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.shinobi.twin_tanto.state.drawn")
                .withStyle(ChatFormatting.AQUA));
    }
}
