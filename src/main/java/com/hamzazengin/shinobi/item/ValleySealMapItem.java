package com.hamzazengin.shinobi.item;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.function.Consumer;

/**
 * Explorer map item that locates the nearest {@code #shinobi:valley_of_the_end} monument
 * in the Overworld and converts into a marked vanilla filled map.
 */
public class ValleySealMapItem extends Item {

    public static final int SEARCH_RADIUS_CHUNKS = 100;
    public static final int USE_COOLDOWN_TICKS = 40;
    public static final TagKey<Structure> VALLEY_STRUCTURE_TAG = TagKey.create(
            Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "valley_of_the_end")
    );

    public ValleySealMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
            serverPlayer.sendOverlayMessage(Component.translatable("item.shinobi.valley_seal_map.wrong_dimension")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        serverPlayer.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);

        BlockPos found = serverLevel.findNearestMapStructure(
                VALLEY_STRUCTURE_TAG, serverPlayer.blockPosition(), SEARCH_RADIUS_CHUNKS, false);
        if (found == null) {
            serverPlayer.sendOverlayMessage(Component.translatable("item.shinobi.valley_seal_map.not_found")
                    .withStyle(ChatFormatting.YELLOW));
            return InteractionResult.FAIL;
        }

        ItemStack mapStack = MapItem.create(serverLevel, found.getX(), found.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(serverLevel, mapStack);
        MapItemSavedData.addTargetDecoration(mapStack, found, "+", MapDecorationTypes.RED_X);
        mapStack.set(DataComponents.CUSTOM_NAME,
                Component.translatable("item.shinobi.valley_seal_map.filled").withStyle(ChatFormatting.GOLD));

        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                serverPlayer.setItemInHand(hand, mapStack);
            } else if (!serverPlayer.getInventory().add(mapStack)) {
                serverPlayer.spawnAtLocation(serverLevel, mapStack);
            }
        } else if (!serverPlayer.getInventory().add(mapStack)) {
            serverPlayer.spawnAtLocation(serverLevel, mapStack);
        }

        serverPlayer.sendOverlayMessage(Component.translatable("item.shinobi.valley_seal_map.found")
                .withStyle(ChatFormatting.GREEN));
        serverLevel.playSound(null, serverPlayer.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                SoundSource.PLAYERS, 0.9F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("item.shinobi.valley_seal_map.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("item.shinobi.valley_seal_map.hint")
                .withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
