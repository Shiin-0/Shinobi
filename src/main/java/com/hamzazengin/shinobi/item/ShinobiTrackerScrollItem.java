package com.hamzazengin.shinobi.item;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;
import java.util.function.Consumer;

/**
 * Shinobi Tracker Scroll (Tsuiseki no Makimono).
 * Shift+Right-Click cycles the target shinobi structure tag; Right-Click locates the nearest
 * matching structure and creates an Explorer Map marked with a red X.
 */
public class ShinobiTrackerScrollItem extends Item {

    public static final int SEARCH_COOLDOWN_TICKS = 100;
    private static final int SEARCH_RADIUS_CHUNKS = 64;
    private static final String TAG_TARGET = "tracker_target";

    public static final List<String> TARGET_STRUCTURES = List.of(
            "myobokuzan_shrine",
            "chunin_arena",
            "akatsuki_hideout",
            "uchiha_shrine",
            "valley_of_the_end",
            "shinobi_villages"
    );

    public ShinobiTrackerScrollItem(Properties properties) {
        super(properties);
    }

    public static String getSelectedTarget(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            String target = customData.copyTag().getStringOr(TAG_TARGET, "");
            if (TARGET_STRUCTURES.contains(target)) {
                return target;
            }
        }
        return TARGET_STRUCTURES.get(0);
    }

    public static void setSelectedTarget(ItemStack stack, String target) {
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putString(TAG_TARGET, target);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            String currentTarget = getSelectedTarget(stack);

            if (player.isShiftKeyDown()) {
                int nextIdx = (TARGET_STRUCTURES.indexOf(currentTarget) + 1) % TARGET_STRUCTURES.size();
                String nextTarget = TARGET_STRUCTURES.get(nextIdx);
                setSelectedTarget(stack, nextTarget);

                serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.7F, 1.2F);
                player.sendOverlayMessage(Component.translatable(
                        "item.shinobi.shinobi_tracker_scroll.target_selected",
                        Component.translatable("structure.shinobi." + nextTarget)
                ).withStyle(ChatFormatting.AQUA));
                return InteractionResult.SUCCESS;
            }

            if (player.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.PASS;
            }

            if (serverLevel.dimension() != Level.OVERWORLD) {
                player.getCooldowns().addCooldown(stack, 20);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO,
                        SoundSource.PLAYERS, 0.8F, 1.0F);
                player.sendOverlayMessage(Component.translatable(
                        "item.shinobi.shinobi_tracker_scroll.not_found",
                        Component.translatable("structure.shinobi." + currentTarget)
                ).withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }

            player.getCooldowns().addCooldown(stack, SEARCH_COOLDOWN_TICKS);

            TagKey<Structure> tagKey = TagKey.create(
                    Registries.STRUCTURE,
                    Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, currentTarget)
            );

            BlockPos foundPos = serverLevel.findNearestMapStructure(tagKey, player.blockPosition(), SEARCH_RADIUS_CHUNKS, false);
            if (foundPos == null) {
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO,
                        SoundSource.PLAYERS, 0.8F, 1.0F);
                player.sendOverlayMessage(Component.translatable(
                        "item.shinobi.shinobi_tracker_scroll.not_found",
                        Component.translatable("structure.shinobi." + currentTarget)
                ).withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }

            ItemStack mapStack = MapItem.create(serverLevel, foundPos.getX(), foundPos.getZ(), (byte) 2, true, true);
            MapItem.renderBiomePreviewMap(serverLevel, mapStack);
            MapItemSavedData.addTargetDecoration(mapStack, foundPos, "+", MapDecorationTypes.RED_X);
            mapStack.set(DataComponents.CUSTOM_NAME, Component.translatable(
                    "item.shinobi.shinobi_tracker_scroll.map_name",
                    Component.translatable("structure.shinobi." + currentTarget)
            ));

            if (!player.getInventory().add(mapStack)) {
                player.spawnAtLocation(serverLevel, mapStack);
            }

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            int distance = (int) Math.round(Math.hypot(
                    foundPos.getX() - player.getX(),
                    foundPos.getZ() - player.getZ()
            ));

            serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            player.sendOverlayMessage(Component.translatable(
                    "item.shinobi.shinobi_tracker_scroll.found",
                    Component.translatable("structure.shinobi." + currentTarget),
                    foundPos.getX(),
                    foundPos.getZ(),
                    distance
            ).withStyle(ChatFormatting.GREEN));
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        String target = getSelectedTarget(stack);
        tooltipAdder.accept(Component.translatable(
                "item.shinobi.shinobi_tracker_scroll.current_target",
                Component.translatable("structure.shinobi." + target)
        ).withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.translatable("item.shinobi.shinobi_tracker_scroll.desc")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
