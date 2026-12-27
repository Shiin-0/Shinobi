package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Package-private phase transition, duel activation, and ambient particle helper
 * for {@link SageTrialBossEntity}.
 */
final class SageTrialBossPhaseHelper {

    private SageTrialBossPhaseHelper() {
    }

    static boolean shouldTriggerPhaseTwo(float health, float maxHealth, boolean phaseTwoTriggered) {
        return !phaseTwoTriggered && maxHealth > 0.0F && health <= maxHealth * 0.5F;
    }

    static void playDuelActivationEffects(SageTrialBossEntity boss, @Nullable Player challenger,
                                          Set<ServerPlayer> trackingPlayers) {
        if (boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.SAGE_BOSS_ROAR.get(),
                    SoundSource.HOSTILE, 1.35F, 0.98F);
            serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.JUTSU_CAST.get(),
                    SoundSource.HOSTILE, 1.1F, 0.90F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                    20, 0.55D, 0.6D, 0.55D, 0.05D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 1.1D, boss.getZ(),
                    14, 0.45D, 0.5D, 0.45D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        Component msg = Component.translatable("entity.shinobi.sage_trial_boss.challenge")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
        for (ServerPlayer sp : trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
        if (challenger instanceof ServerPlayer sp && !trackingPlayers.contains(sp)) {
            sp.sendSystemMessage(msg);
        }
    }

    static void triggerPhaseTwo(SageTrialBossEntity boss, ServerLevel serverLevel) {
        boss.markPhaseTwoTriggered();

        boss.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
        boss.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0));

        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 0.9F, 1.05F);
        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.JUTSU_CAST.get(), SoundSource.HOSTILE, 1.2F, 0.9F);
        serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                30, 0.8D, 0.7D, 0.8D, 0.18D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                28, 1.0D, 0.8D, 1.0D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                24, 0.9D, 0.7D, 0.9D, 0.10D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        Component msg = Component.translatable("entity.shinobi.sage_trial_boss.phase2")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer sp : boss.getTrackingPlayers()) {
            sp.sendSystemMessage(msg);
        }
    }

    static void spawnClientAmbientParticles(SageTrialBossEntity boss) {
        // Subtle kiseru pipe smoke wisps drifting up from the side-mounted brass bowl tip
        if (boss.tickCount % 9 == 0) {
            boolean phaseTwo = boss.isPhaseTwo();
            float effectiveYaw = boss.yBodyRot
                    + Mth.clamp(Mth.wrapDegrees(boss.yHeadRot - boss.yBodyRot), -45.0F, 45.0F) * 0.65F;
            float yawRad = effectiveYaw * Mth.DEG_TO_RAD;
            double forwardX = -Mth.sin(yawRad);
            double forwardZ = Mth.cos(yawRad);
            double leftX = Mth.cos(yawRad);
            double leftZ = Mth.sin(yawRad);

            double forwardOffset = phaseTwo ? 1.15D : 1.05D;
            double leftOffset = phaseTwo ? 1.17D : 1.12D;
            double heightOffset = phaseTwo ? 1.37D : 1.56D;

            double pipeX = boss.getX() + forwardX * forwardOffset + leftX * leftOffset;
            double pipeY = boss.getY() + heightOffset;
            double pipeZ = boss.getZ() + forwardZ * forwardOffset + leftZ * leftOffset;

            boss.level().addParticle(ParticleTypes.SMOKE,
                    pipeX, pipeY, pipeZ,
                    (boss.getRandom().nextDouble() - 0.5D) * 0.008D,
                    0.022D + boss.getRandom().nextDouble() * 0.010D,
                    (boss.getRandom().nextDouble() - 0.5D) * 0.008D);
        }

        // Phase 2 Senjutsu aura particles swirling around the boss
        if (boss.isPhaseTwo() && boss.tickCount % 4 == 0) {
            double angle = boss.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = 0.75D + boss.getRandom().nextDouble() * 0.65D;
            double px = boss.getX() + Math.cos(angle) * radius;
            double py = boss.getY() + 0.35D + boss.getRandom().nextDouble() * 1.45D;
            double pz = boss.getZ() + Math.sin(angle) * radius;
            boss.level().addParticle(
                    boss.getRandom().nextBoolean() ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.END_ROD,
                    px, py, pz, 0.0D, 0.04D, 0.0D);
        }
    }
}
