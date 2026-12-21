package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.item.NarutoDataComponents;
import com.hamzazengin.shinobi.item.NarutoItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Classic Japanese shirasaya / aikuchi Twin Tantō.
 * Single item that toggles between a unified sheathed hilt-to-hilt state and
 * dual-wield mode (spawning a linked non-duplicable {@link TwinTantoOffhandItem}
 * in the player's offhand).
 */
public class TwinTantoItem extends Item {

    public static final int TOGGLE_COOLDOWN_TICKS = 6;

    // Sheathed (blunt hilt-to-hilt club): lower damage, slightly slower
    public static final double SHEATHED_ATTACK_DAMAGE_BONUS = 2.0D; // 1.0 base + 2.0 = 3.0
    public static final double SHEATHED_ATTACK_SPEED_BONUS = -2.2D; // 4.0 - 2.2 = 1.8

    // Drawn (dual-wielded sharp tanto): fast 2.3 attacks/sec tempo, 6.5 total damage (ANBU-aligned+)
    public static final double DRAWN_ATTACK_DAMAGE_BONUS = 5.5D; // 1.0 base + 5.5 = 6.5
    public static final double DRAWN_ATTACK_SPEED_BONUS = -1.7D; // 4.0 - 1.7 = 2.3

    public static final float CROSS_SLASH_BONUS_DAMAGE = 2.0F;
    public static final long COMBO_WINDOW_MS = 1200L;

    public TwinTantoItem(Properties properties) {
        super(properties
                .sword(ToolMaterial.DIAMOND, 2.5F, -1.7F)
                .rarity(Rarity.RARE)
                .component(DataComponents.ATTRIBUTE_MODIFIERS, createSheathedModifiers()));
    }

    public static ItemAttributeModifiers createSheathedModifiers() {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, SHEATHED_ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, SHEATHED_ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    public static ItemAttributeModifiers createDrawnModifiers() {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, DRAWN_ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, DRAWN_ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    public static boolean isDrawn(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.is(NarutoItems.TWIN_TANTO.get())
                && Boolean.TRUE.equals(stack.get(NarutoDataComponents.TWIN_TANTO_DRAWN.get()));
    }

    public static String getPairId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        String id = stack.get(NarutoDataComponents.TWIN_TANTO_PAIR_ID.get());
        return (id == null || id.isEmpty()) ? null : id;
    }

    public static boolean areLinkedPair(ItemStack mainStack, ItemStack offhandStack) {
        if (!isDrawn(mainStack) || offhandStack == null || !offhandStack.is(NarutoItems.TWIN_TANTO_OFFHAND.get())) {
            return false;
        }
        String mainId = getPairId(mainStack);
        String offId = getPairId(offhandStack);
        return mainId != null && Objects.equals(mainId, offId);
    }

    /**
     * Locates the drawn mainhand Twin Tantō matching the given {@code pairId} anywhere
     * on the player (mainhand first, then offhand for Better Combat swaps, then inventory).
     */
    public static ItemStack findPairedMainHand(Player player, String pairId) {
        if (player == null || pairId == null || pairId.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack main = player.getMainHandItem();
        if (isDrawn(main) && Objects.equals(pairId, getPairId(main))) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (isDrawn(off) && Objects.equals(pairId, getPairId(off))) {
            return off;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack candidate = inv.getItem(i);
            if (isDrawn(candidate) && Objects.equals(pairId, getPairId(candidate))) {
                return candidate;
            }
        }
        return ItemStack.EMPTY;
    }

    public static void markSheathed(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(NarutoItems.TWIN_TANTO.get())) {
            return;
        }
        stack.remove(NarutoDataComponents.TWIN_TANTO_DRAWN.get());
        stack.remove(NarutoDataComponents.TWIN_TANTO_PAIR_ID.get());
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, createSheathedModifiers());
    }

    public static ItemStack createLinkedOffhand(ItemStack mainStack, String pairId) {
        ItemStack offhand = new ItemStack(NarutoItems.TWIN_TANTO_OFFHAND.get());
        offhand.set(NarutoDataComponents.TWIN_TANTO_PAIR_ID.get(), pairId);
        if (mainStack.isDamageableItem()) {
            offhand.setDamageValue(mainStack.getDamageValue());
        }
        ItemEnchantments enchantments = mainStack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null && !enchantments.isEmpty()) {
            offhand.set(DataComponents.ENCHANTMENTS, enchantments);
        }
        return offhand;
    }

    public static void syncOffhandFromMain(ItemStack mainStack, ItemStack offhandStack) {
        if (mainStack == null || offhandStack == null || mainStack.isEmpty() || offhandStack.isEmpty()) {
            return;
        }
        if (mainStack.isDamageableItem() && offhandStack.getDamageValue() != mainStack.getDamageValue()) {
            offhandStack.setDamageValue(Math.min(offhandStack.getMaxDamage(), mainStack.getDamageValue()));
        }
    }

    /**
     * Attempts to draw the twin blades into dual-wield mode.
     * Moves any existing offhand item to the first free inventory slot.
     * If the inventory is full, aborts without deleting any item.
     */
    public static boolean tryDraw(Player player, ItemStack mainStack) {
        if (player == null || mainStack == null || mainStack.isEmpty() || !mainStack.is(NarutoItems.TWIN_TANTO.get())) {
            return false;
        }
        ItemStack currentOffhand = player.getOffhandItem();
        if (!currentOffhand.isEmpty() && !currentOffhand.is(NarutoItems.TWIN_TANTO_OFFHAND.get())) {
            Inventory inv = player.getInventory();
            int freeSlot = inv.getFreeSlot();
            if (freeSlot == -1) {
                if (!player.level().isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("item.shinobi.twin_tanto.inventory_full")
                            .withStyle(ChatFormatting.RED));
                }
                return false;
            }
            inv.setItem(freeSlot, currentOffhand.copy());
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }

        String pairId = UUID.randomUUID().toString();
        mainStack.set(NarutoDataComponents.TWIN_TANTO_DRAWN.get(), Boolean.TRUE);
        mainStack.set(NarutoDataComponents.TWIN_TANTO_PAIR_ID.get(), pairId);
        mainStack.set(DataComponents.ATTRIBUTE_MODIFIERS, createDrawnModifiers());

        ItemStack offhandStack = createLinkedOffhand(mainStack, pairId);
        player.setItemInHand(InteractionHand.OFF_HAND, offhandStack);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE,
                SoundSource.PLAYERS, 0.55F, 1.85F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.65F, 1.55F);
        return true;
    }

    public static void sheathe(Player player, ItemStack mainStack, boolean playSound) {
        if (player != null) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.is(NarutoItems.TWIN_TANTO_OFFHAND.get())) {
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
            // Also sweep any stray offhand copy
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).is(NarutoItems.TWIN_TANTO_OFFHAND.get())) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
        }
        markSheathed(mainStack);
        if (playSound && player != null) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                    SoundSource.PLAYERS, 0.65F, 1.35F);
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // Direct right-click from mainhand toggles sheathed <-> dual-wield
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (isDrawn(stack)) {
            sheathe(player, stack, true);
            player.getCooldowns().addCooldown(stack, TOGGLE_COOLDOWN_TICKS);
            return InteractionResult.SUCCESS;
        }
        if (tryDraw(player, stack)) {
            player.getCooldowns().addCooldown(stack, TOGGLE_COOLDOWN_TICKS);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && isDrawn(stack)) {
            ItemStack offhand = player.getOffhandItem();
            if (areLinkedPair(stack, offhand)) {
                syncOffhandFromMain(stack, offhand);
            }
        }
        super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        boolean drawn = isDrawn(stack);
        tooltip.accept(Component.translatable(
                drawn ? "item.shinobi.twin_tanto.state.drawn" : "item.shinobi.twin_tanto.state.sheathed")
                .withStyle(drawn ? ChatFormatting.AQUA : ChatFormatting.GOLD));
        tooltip.accept(Component.translatable("item.shinobi.twin_tanto.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
