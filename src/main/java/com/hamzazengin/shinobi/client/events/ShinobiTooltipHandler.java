package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Map;

/**
 * Adds short, consistent 1-line tooltip hints for interactive blocks and special items,
 * and folds verbose (3+ description line) Shinobi item tooltips behind Shift.
 * Strictly client-only so dedicated servers never load tooltip/UI event handlers.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public final class ShinobiTooltipHandler {

    public static final int SUMMARY_DESCRIPTION_LINES = 2;
    public static final String HOLD_SHIFT_KEY = "tooltip.shinobi.hold_shift";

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

    /**
     * Pure tooltip folding helper suitable for unit testing.
     * Index 0 is the item name and is always preserved. When there are 3 or more description lines
     * and Shift is not held, keeps the first 2 summary lines followed by {@code shiftHint}.
     * Tooltips with 2 or fewer description lines are left completely untouched.
     */
    public static void foldTooltipLines(List<Component> tooltip, boolean shiftDown, Component shiftHint) {
        if (tooltip == null || shiftDown) {
            return;
        }
        int descriptionLines = tooltip.size() - 1;
        if (descriptionLines <= SUMMARY_DESCRIPTION_LINES) {
            return;
        }
        int keepCount = 1 + SUMMARY_DESCRIPTION_LINES;
        tooltip.subList(keepCount, tooltip.size()).clear();
        tooltip.add(shiftHint);
    }

    private static boolean isShiftDown() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null) {
            return false;
        }
        Window window = mc.getWindow();
        return InputConstants.isKeyDown(window, InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(window, InputConstants.KEY_RSHIFT);
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event == null || event.getItemStack().isEmpty()) {
            return;
        }
        Item item = event.getItemStack().getItem();
        String key = getTooltipKeys().get(item);
        if (key != null) {
            event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
        if (ShinobiMod.MOD_ID.equals(itemId.getNamespace())) {
            foldTooltipLines(
                    event.getToolTip(),
                    isShiftDown(),
                    Component.translatable(HOLD_SHIFT_KEY).withStyle(ChatFormatting.DARK_GRAY)
            );
        }
    }
}
