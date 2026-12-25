package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.RasenshurikenEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fūton: Rasenshuriken (Wind Style: Rasenshuriken)
 * S-Rank Forbidden/Master Wind Technique: Manifests a 4-bladed spinning wind-chakra shuriken
 * and hurls it forward, creating a cellular wind vortex dome on impact.
 */
public class RasenshurikenAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.abilities.ChakraElement getChakraElement() {
        return com.hamzazengin.shinobi.abilities.ChakraElement.WIND;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.JONIN;
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan"));
    }

    @Override
    public int getRequiredMastery() {
        return 100;
    }

    @Override
    public float getDefaultChakraCost() {
        return 100.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 20 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 5.5f;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        int castCooldown = Math.round(getExtraParam("cast_cooldown_ticks", 60.0f));
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), getStaminaCost(), castCooldown);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        Vec3 look = player.getLookAngle();
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 1.7f);
        serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX() + look.x, player.getEyeY(), player.getZ() + look.z,
                12, 0.3, 0.2, 0.3, 0.05,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double speedMult = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getSpeedMultiplier(
                mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.ULTIMATE_JUTSU);
        Vec3 shootVel = look.scale(speedMult);

        RasenshurikenEntity projectile = new RasenshurikenEntity(player, shootVel.x, shootVel.y, shootVel.z);
        projectile.lifeSpan = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.computeProjectileLifeTicks(
                64.0D, RasenshurikenEntity.BASE_SPEED * speedMult, mastery,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.ULTIMATE_JUTSU,
                1.0D);
        serverLevel.addFreshEntity(projectile);
    }
}
