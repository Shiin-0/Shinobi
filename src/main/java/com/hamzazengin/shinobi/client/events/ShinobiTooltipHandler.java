package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Map;

/**
 * Adds short, consistent 1-line tooltip hints for interactive blocks and special items.
 * Strictly client-only so dedicated servers never load tooltip/UI event handlers.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public final class ShinobiTooltipHandler {

    private static volatile Map<Item, String> tooltipKeys;

    private ShinobiTooltipHandler() {
    }

    private static Map<Item, String> getTooltipKeys() {
        Map<Item, String> cached = tooltipKeys;
        if (cached != null) {
            return cached;
        }
        cached = Map.of(
                ShinobiBlocks.ITEM_ZABUTON_CUSHION.get(), "tooltip.shinobi.zabuton_cushion",
                ShinobiBlocks.ITEM_SHIKKUI_TIMBER_WALL.get(), "tooltip.shinobi.shikkui_timber_wall",
                ShinobiBlocks.ITEM_NOREN_CURTAIN.get(), "tooltip.shinobi.noren_curtain",
                ShinobiBlocks.ITEM_PAPER_LANTERN.get(), "tooltip.shinobi.paper_lantern",
                ShinobiBlocks.ITEM_MISSION_BOARD.get(), "tooltip.shinobi.mission_board",
                ShinobiBlocks.ITEM_TRAINING_DUMMY.get(), "tooltip.shinobi.training_dummy",
                ShinobiBlocks.ITEM_WEAPON_RACK.get(), "tooltip.shinobi.weapon_rack",
                ShinobiItems.FLASH_BOMB.get(), "tooltip.shinobi.flash_bomb",
                ShinobiItems.CHAKRA_PAPER.get(), "tooltip.shinobi.chakra_paper"
        );
        tooltipKeys = cached;
        return cached;
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event == null || event.getItemStack().isEmpty()) {
            return;
        }
        String key = getTooltipKeys().get(event.getItemStack().getItem());
        if (key != null) {
            event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }
}
