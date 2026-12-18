package com.hamzazengin.shinobi.item;

import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Ichiraku Miso Pork Ramen
 * The legendary meal of Konoha! Restores 2 Hearts (+2 Hearts from Regen), +60 Chakra, +60 Stamina, and grants Regeneration.
 */
public class IchirakuRamenItem extends Item {

    public static final float DIRECT_HEAL_AMOUNT = 4.0F;
    public static final int REGEN_DURATION_TICKS = 200;
    public static final int WARMTH_BUFF_DURATION_TICKS = 3600; // 3 minutes
    public static final float CHAKRA_RESTORE = 60.0f;
    public static final float STAMINA_RESTORE = 60.0f;
    public static final int COOLDOWN_TICKS = 200;

    public static final FoodProperties RAMEN_FOOD = new FoodProperties.Builder()
            .nutrition(10)
            .saturationModifier(0.9F)
            .alwaysEdible()
            .build();

    public IchirakuRamenItem(Properties properties) {
        super(properties.food(RAMEN_FOOD).stacksTo(16).rarity(Rarity.UNCOMMON));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack cooldownStack = stack.copyWithCount(1);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof Player player) {
            player.heal(DIRECT_HEAL_AMOUNT);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_DURATION_TICKS, 0));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, WARMTH_BUFF_DURATION_TICKS, 0));
            player.addEffect(new MobEffectInstance(MobEffects.HASTE, WARMTH_BUFF_DURATION_TICKS, 0));
            var ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            ninjaData.addChakra(CHAKRA_RESTORE);
            ninjaData.addStamina(STAMINA_RESTORE);
            player.getCooldowns().addCooldown(cooldownStack, COOLDOWN_TICKS);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.8f, 1.0f);

            if (!player.getAbilities().instabuild) {
                if (result.isEmpty()) {
                    return new ItemStack(Items.BOWL);
                } else {
                    player.getInventory().add(new ItemStack(Items.BOWL));
                }
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.shinobi.ichiraku_ramen.desc").withStyle(ChatFormatting.GOLD));
    }
}
