package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * S-Rank signature weapon dropped by the Akatsuki Leader boss.
 * Inflicts Chakra Disruption on a 40-tick per-target internal cooldown:
 * drains 14.0 CP + Slowness I in PvP, and Weakness I + Slowness I + jutsu delay in PvE.
 */
public class ChakraReceiverRodItem extends Item {

    public static final long DISRUPT_COOLDOWN_TICKS = 40L;
    public static final float PVP_CHAKRA_DRAIN = 14.0F;
    public static final int SLOWNESS_DURATION_TICKS = 40;
    public static final int PVE_WEAKNESS_DURATION_TICKS = 60;
    public static final int MAX_DURABILITY = 2200;

    private static final Map<UUID, Long> TARGET_COOLDOWNS = new ConcurrentHashMap<>();

    public static final net.minecraft.tags.TagKey<Item> CHAKRA_METAL_REPAIR_TAG =
            net.minecraft.tags.ItemTags.create(net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "chakra_metal_repair"));

    public ChakraReceiverRodItem(Properties properties) {
        super(properties
                .sword(ToolMaterial.NETHERITE, 4.0F, -2.2F)
                .durability(MAX_DURABILITY)
                .rarity(Rarity.EPIC)
                .repairable(CHAKRA_METAL_REPAIR_TAG));
    }

    public static boolean isDisruptOnCooldown(long lastTick, long nowTick) {
        return lastTick >= 0L && (nowTick - lastTick) < DISRUPT_COOLDOWN_TICKS;
    }

    public static float computeDrainedChakra(float currentChakra) {
        if (currentChakra <= 0.0F || Float.isNaN(currentChakra)) {
            return 0.0F;
        }
        return Math.min(currentChakra, PVP_CHAKRA_DRAIN);
    }

    public static void clearPlayerCooldown(@javax.annotation.Nullable UUID targetId) {
        if (targetId != null) {
            TARGET_COOLDOWNS.remove(targetId);
        }
    }

    public static void clearCooldowns() {
        TARGET_COOLDOWNS.clear();
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (attacker.level().isClientSide() || !(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (target == attacker || target instanceof ArmorStand || ShadowCloneEntity.areAllies(target, attacker)) {
            return;
        }

        long now = serverLevel.getGameTime();
        long last = TARGET_COOLDOWNS.getOrDefault(target.getUUID(), -DISRUPT_COOLDOWN_TICKS);
        if (isDisruptOnCooldown(last, now)) {
            return;
        }
        TARGET_COOLDOWNS.put(target.getUUID(), now);

        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_DURATION_TICKS, 0));

        if (target instanceof Player targetPlayer) {
            var targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
            float drain = computeDrainedChakra(targetData.getChakra());
            if (drain > 0.0F) {
                targetData.useChakra(drain, 25);
            }
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, PVE_WEAKNESS_DURATION_TICKS, 0));
            if (target instanceof NinjaJutsuUser jutsuUser) {
                jutsuUser.getJutsuCooldowns().setGlobalJutsuCooldown(30);
            }
        }

        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                10, 0.25D, 0.3D, 0.25D, 0.03D);
        serverLevel.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.45F, 1.55F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("item.shinobi.chakra_receiver_rod.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("item.shinobi.chakra_receiver_rod.hint")
                .withStyle(ChatFormatting.DARK_PURPLE));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
