package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.EarthBulletEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Doton: Earth Dragon Bullet (Doryūdan - 土遁·土龍弾)
 * Launches a high-mass earth projectile that knocks targets back and inflicts Slowness II + Weakness I.
 */
public class EarthDragonBulletAbility extends Ability implements Ability.Cooldown {

    private static final class Particles {
        static final BlockParticleOption COBBLESTONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState());
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public ChakraElement getChakraElement() {
        return ChakraElement.EARTH;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.CHUNIN;
    }

    @Override
    public float getDefaultChakraCost() {
        return 28.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 110;
    }

    @Override
    public float getDefaultDamage() {
        return 14.0f;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        Vec3 look = player.getLookAngle();
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.MUD_WALL_RISE.get(), SoundSource.PLAYERS, 1.3F, 1.0F);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.4F, 0.8F);

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float damage = this.getDamage(ninjaData);
        double speed = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleSpeed(
                1.59375D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE);
        int maxLife = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.computeProjectileLifeTicks(
                42.0D, speed, mastery,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.HEAVY_PROJECTILE,
                0.99D);

        EarthBulletEntity bullet = new EarthBulletEntity(serverLevel, player);
        Vec3 spawnPos = player.getEyePosition().add(look.scale(1.3D));
        bullet.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        bullet.setYRot(player.getYRot());
        bullet.setXRot(player.getXRot());
        bullet.setDamage(damage);
        bullet.setMaxLife(maxLife);
        bullet.setDeltaMovement(look.scale(speed));
        serverLevel.addFreshEntity(bullet);

        serverLevel.sendParticles(Particles.COBBLESTONE, spawnPos.x, spawnPos.y, spawnPos.z, 18, 0.35D, 0.35D, 0.35D, 0.1D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }
}
