package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.entity.jutsuprojectile.MudWallEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/**
 * Doton: Mud Wall (Doryūheki - 土遁·土流壁)
 * Raises a solid, sculpted 3D Shinobi Earth Bulwark that physically deflects
 * enemies, attacks, and projectiles without clumsy block placement or visual clipping.
 */
public class MudWallAbility extends Ability implements Ability.Cooldown {

    private static final class Particles {
        static final BlockParticleOption STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.abilities.ChakraElement getChakraElement() {
        return com.hamzazengin.shinobi.abilities.ChakraElement.EARTH;
    }

    @Override
    public float getDefaultChakraCost() {
        return 25.0F;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), 0, 30);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float powerMult = getPowerMultiplier(mastery);
        int maxLife = Ability.getScaledDurationTicks(160, mastery, 0.60D);
        float maxHealth = MudWallEntity.DEFAULT_MAX_HEALTH * powerMult;

        Direction direction = player.getDirection();
        BlockPos basePos = player.blockPosition().relative(direction, 2);

        serverLevel.playSound(null, basePos, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.8f, 0.75f);
        serverLevel.playSound(null, basePos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8f, 0.6f);

        // Ground eruption particles
        for (int i = 0; i < 16; i++) {
            double rx = basePos.getX() + 0.5 + (player.getRandom().nextDouble() - 0.5) * 2.5;
            double rz = basePos.getZ() + 0.5 + (player.getRandom().nextDouble() - 0.5) * 2.5;
            serverLevel.sendParticles(Particles.STONE, rx, basePos.getY() + 0.2, rz, 4, 0.2, 0.3, 0.2, 0.08,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        // Erupt 3D Sculpted Shinobi Earth Bulwark Entity (Physical Solid Barrier)
        MudWallEntity mudWall = MudWallEntity.create(
                serverLevel, basePos.getX() + 0.5, basePos.getY(), basePos.getZ() + 0.5,
                maxLife, direction.toYRot(), player.getUUID());
        mudWall.setHealth(maxHealth);
        serverLevel.addFreshEntity(mudWall);
    }

    @Override
    public int getDefaultCooldown() {
        return 160;
    }
}
