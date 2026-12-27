package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Katon: Great Fireball Technique — instant ranged Fire-nature jutsu whose projectile
 * speed, cast delay, and lifespan scale with mastery.
 */
public class FireballJutsuAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public ChakraElement getChakraElement() {
        return ChakraElement.FIRE;
    }

    @Override
    public float getDefaultChakraCost() {
        return 30.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 100;
    }

    @Override
    public float getDefaultDamage() {
        return 20.0F;
    }

    public static final double BASE_RANGE = 44.0D;

    public static int getScaledCastDelayTicks(int mastery) {
        double progress = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMasteryProgress(mastery);
        return Math.max(2, (int) Math.round(10.0D - (8.0D * progress)));
    }

    public static double getScaledSpeedMult(int mastery) {
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getSpeedMultiplier(
                mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE);
    }

    public static int getScaledLifeSpan(int mastery) {
        double scaledSpeed = FireballJutsuEntity.BASE_SPEED * getScaledSpeedMult(mastery);
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.computeProjectileLifeTicks(
                BASE_RANGE, scaledSpeed, mastery,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE,
                1.0D);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        double speedMult = getScaledSpeedMult(mastery);
        int targetLife = getScaledLifeSpan(mastery);

        Vec3 look = player.getLookAngle();
        FireballJutsuEntity fireball = new FireballJutsuEntity(player, look.x, look.y, look.z);
        fireball.setFireballSpeedAndRange((float) speedMult, 0);
        fireball.lifeSpan = targetLife;
        player.level().addFreshEntity(fireball);

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ShinobiSounds.FIREBALL_CAST.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 0.85F, 1.0F);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator.triggerSynchronizedCloneCombo(sp, "fireball", look);
        }
    }
}
