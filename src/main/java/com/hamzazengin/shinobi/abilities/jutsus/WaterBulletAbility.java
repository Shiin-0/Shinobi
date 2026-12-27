package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Suiton: Water Bullet Jutsu
 * Blasts concentrated torrents of water forward.
 */
public class WaterBulletAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.abilities.ChakraElement getChakraElement() {
        return com.hamzazengin.shinobi.abilities.ChakraElement.WATER;
    }

    @Override
    public float getDefaultChakraCost() {
        return 25.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 5 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 12.0f;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        Vec3 look = player.getLookAngle();
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.WATER_BULLET_CAST.get(), SoundSource.PLAYERS, 1.45f, 1.0f);

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float bulletDamage = this.getDamage(ninjaData);
        double speed = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleSpeed(
                1.40625D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE);
        int maxLife = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.computeProjectileLifeTicks(
                36.0D, speed, mastery,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE,
                0.99D);

        // Spawn physical WaterBulletEntity projectile
        WaterBulletEntity waterBullet = new WaterBulletEntity(serverLevel, player);
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.3));
        waterBullet.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        waterBullet.setDamage(bulletDamage);
        waterBullet.setMaxLife(maxLife);
        waterBullet.setDeltaMovement(look.scale(speed));
        waterBullet.alignRotationToMovement();
        serverLevel.addFreshEntity(waterBullet);

        // Spawn initial splash particles at launch point
        serverLevel.sendParticles(ParticleTypes.SPLASH, spawnPos.x, spawnPos.y, spawnPos.z, 20, 0.4, 0.4, 0.4, 0.1,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.DRIPPING_WATER, spawnPos.x, spawnPos.y, spawnPos.z, 10, 0.3, 0.3, 0.3, 0.05,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator.triggerSynchronizedCloneCombo(sp, "water_bullet", look);
        }
    }
}
