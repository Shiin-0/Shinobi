package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Suiton: Water Dragon (Suiryūdan - 水遁·水龍弾)
 * High-level Water Release jutsu summoning a surging homing water dragon torrent.
 */
public class WaterDragonAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public ChakraElement getChakraElement() {
        return ChakraElement.WATER;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.JONIN;
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_bullet"));
    }

    @Override
    public int getRequiredMastery() {
        return 150;
    }

    @Override
    public boolean requiresScroll() {
        return true;
    }

    @Override
    public float getDefaultChakraCost() {
        return 75.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 220;
    }

    @Override
    public float getDefaultDamage() {
        return 34.0f;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        Vec3 look = player.getLookAngle();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.5D));

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.WATER_BULLET_CAST.get(), SoundSource.PLAYERS, 1.85F, 0.82F);

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float dragonDamage = this.getDamage(ninjaData);
        double speed = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleSpeed(
                1.530D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.ULTIMATE_JUTSU);
        int maxLife = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.computeProjectileLifeTicks(
                48.0D, speed, mastery,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.ULTIMATE_JUTSU,
                0.99D);

        WaterBulletEntity dragon = new WaterBulletEntity(serverLevel, player);
        dragon.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        dragon.setDragon(true);
        dragon.setDamage(dragonDamage);
        dragon.setMaxLife(maxLife);
        dragon.setDeltaMovement(look.scale(speed));
        dragon.alignRotationToMovement();
        serverLevel.addFreshEntity(dragon);

        serverLevel.sendParticles(ParticleTypes.SPLASH, spawnPos.x, spawnPos.y, spawnPos.z,
                35, 0.6D, 0.6D, 0.6D, 0.14D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.BUBBLE, spawnPos.x, spawnPos.y, spawnPos.z,
                20, 0.45D, 0.45D, 0.45D, 0.10D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }
}
