package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.ShadowCloneTracker;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Shadow Clone Jutsu (Kage Bunshin no Jutsu).
 * Spawns physical clones that attack enemies and vanish when defeated,
 * bounded by {@link ShinobiConfig#maxActiveClonesPerPlayer} via FIFO eviction.
 */
public class ShadowCloneAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.capabilities.NinjaRank getDefaultRequiredRank() {
        return com.hamzazengin.shinobi.capabilities.NinjaRank.CHUNIN;
    }

    @Override
    public boolean requiresScroll() {
        return true;
    }

    @Override
    public float getDefaultChakraCost() {
        return 30.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 12 * 20;
    }

    public static int getCloneCount(int mastery) {
        if (mastery < 100) return 1;
        if (mastery < 300) return 2;
        if (mastery < 700) return 4;
        return 8;
    }

    public static int getCloneLifespan(int mastery) {
        if (mastery < 100) return 20 * 20; // 20s (400 ticks)
        if (mastery < 300) return 30 * 20; // 30s (600 ticks)
        if (mastery < 700) return 45 * 20; // 45s (900 ticks)
        return 60 * 20; // 60s (1200 ticks)
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        int maxActiveClones = Math.max(1, ShinobiConfig.maxActiveClonesPerPlayer);
        int count = Math.min(getCloneCount(mastery), maxActiveClones);
        int lifespan = getCloneLifespan(mastery);

        // FIFO eviction: clear oldest active clones so total active clones for this player and server never exceed limits.
        ShadowCloneTracker.enforceLimitForNewSpawn(player.getUUID(), count, maxActiveClones);
        ShadowCloneTracker.enforceGlobalLimitForNewSpawn(count, Math.max(1, ShinobiConfig.maxGlobalActiveClones));

        float yaw = player.getYRot();
        double radius = count > 1 ? 3.2D : 2.2D;
        double angleStep = (2 * Math.PI) / count;

        java.util.List<net.minecraft.resources.Identifier> cloneJutsus = new java.util.ArrayList<>();
        if (ninjaData != null && mastery >= 300) {
            String[] basicPool = {"fireball", "water_bullet", "wind_breaker", "rasengan", "chidori"};
            for (String jutsuName : basicPool) {
                net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, jutsuName);
                if (ninjaData.getMastery(id) >= 250) {
                    cloneJutsus.add(id);
                }
            }
        }

        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(yaw) + (i * angleStep) + (Math.PI / 2);
            double spawnX = player.getX() - Math.sin(angle) * radius;
            double spawnY = player.getY();
            double spawnZ = player.getZ() + Math.cos(angle) * radius;

            ShadowCloneEntity clone = new ShadowCloneEntity(ShinobiEntities.SHADOW_CLONE.get(), serverLevel);
            clone.snapTo(spawnX, spawnY, spawnZ, yaw, player.getXRot());
            clone.setOwner(player);
            clone.setMaxLifespan(lifespan);
            clone.setUnlockedCloneJutsus(cloneJutsus);
            clone.setFastJutsuCooldown(mastery >= 600);
            double cloneMaxHealth = 4.0D + ((mastery / 500) * 1.0D);
            if (clone.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) != null) {
                clone.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(cloneMaxHealth);
            }
            clone.setHealth((float) cloneMaxHealth);
            clone.copyActiveAbilitiesFrom(player, ninjaData);

            if (serverLevel.addFreshEntity(clone)) {
                ShadowCloneTracker.registerClone(player.getUUID(), clone);
            }

            serverLevel.sendParticles(ParticleTypes.POOF, spawnX, spawnY + 0.8, spawnZ,
                    25, 0.4, 0.6, 0.4, 0.05,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.CLONE_POOF.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
