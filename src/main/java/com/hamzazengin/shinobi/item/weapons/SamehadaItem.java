package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Consumer;

/**
 * Samehada (Shark Skin Greatsword)
 * Sentient Seven Ninja Swordsmen blade that shreds and devours enemy chakra on every strike,
 * restoring the wielder's Chakra (+8) and Health (+2).
 */
public class SamehadaItem extends Item {

    public SamehadaItem(Properties properties) {
        super(properties.sword(ToolMaterial.NETHERITE, 7, -2.8F).rarity(Rarity.EPIC));
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (!attacker.level().isClientSide() && attacker instanceof Player player) {
            if (target == attacker || target instanceof ArmorStand || ShadowCloneEntity.areAllies(target, attacker)) {
                return;
            }
            var attackerData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (target instanceof Player targetPlayer) {
                var targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
                float targetChakra = targetData.getChakra();
                if (targetChakra > 0) {
                    float drain = Math.min(targetChakra, 20.0f);
                    targetData.useChakra(drain, 30);
                    attackerData.addChakra(drain);
                } else {
                    player.heal(3.0f);
                }
            } else {
                attackerData.addChakra(8.0f);
                player.heal(2.0f);
                if (target instanceof com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser jutsuUser) {
                    jutsuUser.applyChakraDisruption(
                            com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns.DEFAULT_DISRUPTION_COOLDOWN_ADD,
                            com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns.DEFAULT_DISRUPTION_WEAKEN_TICKS
                    );
                }
            }
            if (attacker.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 1.0, target.getZ(),
                        10, 0.3, 0.4, 0.3, 0.08, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.playSound(null, target.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 0.9f, 0.8f);
            }
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new ClientCameraShakePacket(0.20f, 3));
                Vec3 hitPos = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, new ClientJutsuEffectPacket(
                        Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hand_seal_spark"),
                        hitPos,
                        player.getLookAngle(),
                        1.0f,
                        0x2299FF
                ));
            }
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            var ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            boolean isCreative = player.getAbilities().instabuild;
            if (!isCreative && ninjaData.getChakra() < 12.0f) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notenoughchakra",
                        Component.translatable(this.getDescriptionId()).withStyle(ChatFormatting.BLUE)));
                return InteractionResult.PASS;
            }
            if (!isCreative) {
                ninjaData.useChakra(12.0f, 25);
            }
            player.getCooldowns().addCooldown(stack, 200);
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 1));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
            level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.2f, 0.7f);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.shinobi.samehada.desc").withStyle(ChatFormatting.BLUE));
        tooltip.accept(Component.translatable("item.shinobi.samehada.ability").withStyle(ChatFormatting.GRAY));
    }
}
