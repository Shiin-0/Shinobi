package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Chidori / Raikiri (One Thousand Birds)
 * Lightning-infused thrust that grants high velocity and piercing lightning damage.
 */
public class ChidoriAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.abilities.ChakraElement getChakraElement() {
        return com.hamzazengin.shinobi.abilities.ChakraElement.LIGHTNING;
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
        return 35.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 6 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 26.0f;
    }

    public static int getScaledHoldDuration(int mastery) {
        return Ability.getScaledDurationTicks(100, mastery, 0.60D);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        int holdTicks = getScaledHoldDuration(mastery);
        int speedAmp = getMasteryTier(mastery) >= 4 ? 3 : 2;

        // Activate hand holding window (scaled with mastery)
        ninjaData.setActiveHandJutsu("chidori", holdTicks);

        // Give high-speed burst effect for the window
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, holdTicks, speedAmp, false, false, true));

        // Electric spark burst on activation
        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0, player.getZ(),
                24, 0.45, 0.45, 0.45, 0.15,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        // Sound effect: initial Chidori activation chirp and continuous lightning surge
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.CHIDORI.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.CHIDORI_LOOP.get(), SoundSource.PLAYERS, 0.9f, 1.1f);
        player.sendOverlayMessage(Component.translatable("jutsu.chidori.ready").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator.triggerSynchronizedCloneCombo(sp, "chidori", player.getLookAngle());
        }
    }

    public static void executeStrike(Player player, INinjaData ninjaData, LivingEntity target) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        Vec3 look = player.getLookAngle();
        // High velocity forward thrust with client-side prediction and ground drag avoidance
        com.hamzazengin.shinobi.util.PlayerUtil.setVelocity(player, look.x * 2.4, 0.22, look.z * 2.4, true);
        player.needsSync = true;

        Vec3 strikePos = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0)
                : player.position().add(look.scale(2.2)).add(0, player.getEyeHeight() * 0.7, 0);

        // Spawn 3D Chidori Burst Entity
        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity chidori3D =
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.create(
                        serverLevel, strikePos.x, player.getY(), strikePos.z,
                        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_CHIDORI_BURST,
                        20, player.getYRot());

        List<LivingEntity> hitEnemies = new java.util.ArrayList<>();
        if (target != null && target.isAlive()) {
            hitEnemies.add(target);
            chidori3D.setTargetId(target.getId());
        } else {
            AABB box = new AABB(strikePos.x - 1.8, strikePos.y - 1.2, strikePos.z - 1.8,
                    strikePos.x + 1.8, strikePos.y + 2.0, strikePos.z + 1.8);
            hitEnemies.addAll(serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive() && !com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(player, e)));
        }
        serverLevel.addFreshEntity(chidori3D);

        float strikeDamage = com.hamzazengin.shinobi.abilities.ShinobiAbilities.CHIDORI.get().getDamage(ninjaData);
        net.minecraft.world.damagesource.DamageSource chidoriDamage =
                com.hamzazengin.shinobi.abilities.JutsuCombatHelper.lightningDamage(serverLevel, chidori3D, player);
        for (LivingEntity enemy : hitEnemies) {
            enemy.hurtServer(serverLevel, chidoriDamage, strikeDamage);
            serverLevel.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.FLASH, 0xFF88DDFF),
                    enemy.getX(), enemy.getY() + 1.0, enemy.getZ(), 1, 0, 0, 0, 0,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        // Minimalist lightning spark discharge
        for (int i = 0; i < 15; i++) {
            double ox = (player.getRandom().nextDouble() - 0.5) * 1.2;
            double oy = player.getRandom().nextDouble() * 1.5;
            double oz = (player.getRandom().nextDouble() - 0.5) * 1.2;
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    strikePos.x + ox, strikePos.y + oy, strikePos.z + oz,
                    1, 0, 0, 0, 0.15,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.CHIDORI.get(), SoundSource.PLAYERS, 1.4f, 1.2f);

        player.removeEffect(MobEffects.SPEED);
        ninjaData.clearActiveHandJutsu();
    }
}
