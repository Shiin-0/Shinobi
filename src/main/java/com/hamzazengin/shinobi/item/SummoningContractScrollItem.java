package com.hamzazengin.shinobi.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

/**
 * Summoning Contract Scroll (Kuchiyose Keiyaku no Makimono).
 * Shift+Right-Click cycles the summoning contract animal (ninken, toad, snake, slug);
 * Right-Click signs the contract in blood and binds it to the player.
 */
public class SummoningContractScrollItem extends Item {

    public static final String PERSISTENT_CONTRACT_KEY = "shinobi_summoning_contract";
    private static final String TAG_CONTRACT = "summoning_contract";

    public static final List<String> CONTRACTS = List.of(
            "ninken",
            "toad",
            "snake",
            "slug"
    );

    public SummoningContractScrollItem(Properties properties) {
        super(properties);
    }

    public static String getSelectedContract(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            String contract = customData.copyTag().getStringOr(TAG_CONTRACT, "");
            if (CONTRACTS.contains(contract)) {
                return contract;
            }
        }
        return CONTRACTS.get(0);
    }

    public static void setSelectedContract(ItemStack stack, String contract) {
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putString(TAG_CONTRACT, contract);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            String currentContract = getSelectedContract(stack);

            if (player.isShiftKeyDown()) {
                int nextIdx = (CONTRACTS.indexOf(currentContract) + 1) % CONTRACTS.size();
                String nextContract = CONTRACTS.get(nextIdx);
                setSelectedContract(stack, nextContract);

                serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.7F, 1.2F);
                player.sendOverlayMessage(Component.translatable(
                        "item.shinobi.summoning_contract_scroll.selected",
                        Component.translatable("naruto.summoning." + nextContract)
                ).withStyle(ChatFormatting.GOLD));
                return InteractionResult.SUCCESS;
            }

            player.getPersistentData().putString(PERSISTENT_CONTRACT_KEY, currentContract);
            player.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA)
                    .setSummoningContract(currentContract);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            serverLevel.playSound(null, player.blockPosition(), com.hamzazengin.shinobi.sounds.ShinobiSounds.SUMMON_CONTRACT.get(),
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            player.sendOverlayMessage(Component.translatable(
                    "item.shinobi.summoning_contract_scroll.signed",
                    Component.translatable("naruto.summoning." + currentContract)
            ).withStyle(ChatFormatting.GREEN));
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        String contract = getSelectedContract(stack);
        tooltipAdder.accept(Component.translatable(
                "item.shinobi.summoning_contract_scroll.current",
                Component.translatable("naruto.summoning." + contract)
        ).withStyle(ChatFormatting.GOLD));
        tooltipAdder.accept(Component.translatable("item.shinobi.summoning_contract_scroll.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable(
                com.hamzazengin.shinobi.entity.SummoningContract.fromId(contract).getSynergyTranslationKey()
        ).withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
