package com.hamzazengin.shinobi.item;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Chakra Induction Paper (Chakra Kanōshi).
 * Reveals the player's natural Chakra Affinity on first use and consumes one sheet.
 */
public class ChakraPaperItem extends Item {

    public ChakraPaperItem(Properties properties) {
        super(properties);
    }

    public static ChakraElement resolveOrAssignNature(@Nullable INinjaData data, @Nullable RandomSource random) {
        if (data == null) {
            return ChakraElement.NONE;
        }
        ChakraElement element = ChakraNatureLogic.parseNature(data.getChakraNature());
        if (element == ChakraElement.NONE) {
            element = ChakraNatureLogic.assignRandomNature(random, data.getClan());
            data.setChakraNature(element.name());
        }
        return element;
    }

    public static ChakraElement resolveOrAssignNature(@Nullable UUID playerUuid, @Nullable INinjaData data) {
        if (data == null) {
            return ChakraElement.NONE;
        }
        ChakraElement element = ChakraNatureLogic.parseNature(data.getChakraNature());
        if (element == ChakraElement.NONE) {
            element = ChakraNatureLogic.assignNatureForPlayer(playerUuid, data.getClan());
            data.setChakraNature(element.name());
        }
        return element;
    }

    /**
     * Resolves/assigns the player's chakra nature randomly on first discovery and marks it discovered.
     *
     * @return true if newly discovered, false if already known or data is null
     */
    public static boolean discoverNature(@Nullable INinjaData data, @Nullable RandomSource random) {
        if (data == null) {
            return false;
        }
        resolveOrAssignNature(data, random);
        if (!data.isChakraNatureDiscovered()) {
            data.setChakraNatureDiscovered(true);
            return true;
        }
        return false;
    }

    public static boolean discoverNature(@Nullable UUID playerUuid, @Nullable INinjaData data) {
        if (data == null) {
            return false;
        }
        resolveOrAssignNature(playerUuid, data);
        if (!data.isChakraNatureDiscovered()) {
            data.setChakraNatureDiscovered(true);
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            boolean newlyDiscovered = discoverNature(ninjaData, player.getRandom());
            ChakraElement element = ChakraNatureLogic.parseNature(ninjaData.getChakraNature());
            ChatFormatting color = ChakraNatureLogic.getElementColor(element);
            Component elementDisplay = Component.translatable("naruto.element." + element.getName())
                    .withStyle(color, ChatFormatting.BOLD);

            if (newlyDiscovered) {
                ninjaData.updateServerData(player);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                spawnReactionEffects(serverLevel, player, element);

                player.sendSystemMessage(
                        Component.translatable("naruto.chakra_nature.discovered", elementDisplay)
                                .withStyle(ChatFormatting.GOLD));
                player.sendSystemMessage(
                        Component.translatable("naruto.chakra_nature.reaction." + element.getName())
                                .withStyle(color));
            } else {
                player.sendSystemMessage(
                        Component.translatable("naruto.chakra_nature.already_known", elementDisplay)
                                .withStyle(ChatFormatting.YELLOW));
            }
        }

        return InteractionResult.SUCCESS;
    }

    private static void spawnReactionEffects(ServerLevel serverLevel, Player player, ChakraElement element) {
        ParticleOptions primaryParticle = switch (element) {
            case FIRE -> ParticleTypes.FLAME;
            case WIND -> ParticleTypes.CLOUD;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case EARTH -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState());
            case WATER -> ParticleTypes.SPLASH;
            case NONE -> ParticleTypes.END_ROD;
        };
        ParticleOptions secondaryParticle = switch (element) {
            case FIRE -> ParticleTypes.LAVA;
            case WIND -> ParticleTypes.SWEEP_ATTACK;
            case LIGHTNING -> ParticleTypes.END_ROD;
            case EARTH -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case WATER -> ParticleTypes.BUBBLE_POP;
            case NONE -> ParticleTypes.ENCHANT;
        };
        SoundEvent sound = switch (element) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case WIND -> SoundEvents.BREEZE_WHIRL;
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case EARTH -> SoundEvents.GRAVEL_BREAK;
            case WATER -> SoundEvents.PLAYER_SPLASH;
            case NONE -> SoundEvents.ENCHANTMENT_TABLE_USE;
        };
        float volume = element == ChakraElement.LIGHTNING ? 0.55F : 0.9F;
        float pitch = element == ChakraElement.LIGHTNING ? 1.25F : 1.05F;

        double x = player.getX();
        double y = player.getY() + 1.1D;
        double z = player.getZ();
        serverLevel.sendParticles(primaryParticle, x, y, z, 24, 0.45D, 0.5D, 0.45D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(secondaryParticle, x, y + 0.1D, z,
                element == ChakraElement.WIND ? 4 : 10, 0.35D, 0.35D, 0.35D, 0.04D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("item.shinobi.chakra_paper.desc")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
    }
}
