package com.hamzazengin.shinobi.abilities.utility;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.PlayerUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * High-speed directional shinobi leap from solid ground, scaled by mastery.
 */
public class LeapAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ACADEMY_STUDENT;
    }

    @Override
    public float getDefaultStaminaCost() {
        return 10.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 0;
    }

    @Override
    public boolean isUtilityAbility() {
        return true;
    }

    @Override
    public boolean logInChat() {
        return false;
    }

    @Override
    @Nullable
    public SoundEvent castingSound() {
        return null;
    }

    @Override
    public boolean handleCost(@Nullable Player player, INinjaData ninjaData, int chargeAmount) {
        if (ninjaData == null) {
            return false;
        }
        if (player != null && !player.onGround()) {
            com.hamzazengin.shinobi.network.ShinobiWarningSender.send(player,
                    Component.translatable("jutsu.fail.notonground",
                            Component.translatable(this.getTranslationKey())));
            return false;
        }
        int mastery = ninjaData.getAbilityMastery(this);
        float baseStamina = getStaminaCost();
        float scaledStamina = baseStamina > 0.0F
                ? Math.max(1.0F, baseStamina * Ability.getChakraCostMultiplier(mastery))
                : 0.0F;
        float chakraCost = getFinalChakraCost(player, ninjaData);
        return tryConsume(player, ninjaData, chakraCost, scaledStamina, 40);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        double powerMult = Ability.getPowerMultiplier(mastery);
        double boostMult = 1.0D + (powerMult - 1.0D) * 0.58D;
        double verticalScale = 1.0D + (boostMult - 1.0D) * 0.5D;

        Vec3 look = player.getLookAngle();
        double vx = look.x * 2.41D * boostMult;
        double vy = (look.y + 0.8D) * verticalScale;
        double vz = look.z * 2.41D * boostMult;

        PlayerUtil.setVelocity(player, vx, vy, vz, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ShinobiSounds.LEAP.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
    }
}
