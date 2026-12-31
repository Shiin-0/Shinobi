package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuTargetingHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.network.ShinobiWarningSender;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Kongō Fūsa (Adamantine Sealing Chains - 金剛封鎖)
 * Uzumaki Clan Secret Fūinjutsu: Manifests radiant golden chakra chains from a sealing circle
 * that pin enemies in place, seal chakra regeneration, and constrict targets over time.
 */
public class AdamantineChainsAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public ChakraElement getChakraElement() {
        return ChakraElement.NONE;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.CHUNIN;
    }

    @Override
    public String getRequiredClanPath() {
        return "uzumaki";
    }

    @Override
    public float getDefaultChakraCost() {
        return 70.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 220;
    }

    @Override
    public float getDefaultDamage() {
        return 16.0f;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !"uzumaki".equalsIgnoreCase(ninjaData.getClan().getPath()))) {
            if (player != null) {
                ShinobiWarningSender.sendRoutine(player, Component.translatable("jutsu.fail.notclan",
                        Component.literal("Uzumaki").withStyle(ChatFormatting.RED)));
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (!canActivate(player, ninjaData)) {
            return false;
        }
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), getStaminaCost(), 45);
    }

    public static double getScaledRange(int mastery) {
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                22.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.CONTROL_SPREAD);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        Vec3 targetPos = JutsuTargetingHelper.resolveTargetOrGroundOrigin(serverLevel, player, getScaledRange(mastery), 3.2D);
        float damage = this.getDamage(ninjaData);

        serverLevel.playSound(null, BlockPos.containing(targetPos), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.6F, 0.85F);
        serverLevel.playSound(null, BlockPos.containing(targetPos), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.3F, 1.35F);

        JutsuVisualEffectEntity chains = JutsuVisualEffectEntity.create(
                serverLevel, targetPos.x, targetPos.y, targetPos.z,
                JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS,
                Ability.getScaledDurationTicks(60, mastery, 0.60D), player.getYRot());
        chains.setCasterUUID(player.getUUID());
        chains.setEffectDamage(damage);
        serverLevel.addFreshEntity(chains);
    }
}
