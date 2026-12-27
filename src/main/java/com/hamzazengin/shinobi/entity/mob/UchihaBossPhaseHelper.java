package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Package-private phase transition, Susanoo damage reduction, melee cleave modifier,
 * and ambient effect helper for {@link UchihaGuardianBossEntity}.
 */
final class UchihaBossPhaseHelper {

    private static final Identifier SUSANOO_CLEAVE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha_boss_susanoo_cleave");

    private UchihaBossPhaseHelper() {
    }

    static boolean shouldTriggerRibcage(float health, float maxHealth, int currentStage) {
        return currentStage < UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE
                && maxHealth > 0.0F
                && health <= maxHealth * UchihaGuardianBossEntity.RIBCAGE_HP_THRESHOLD;
    }

    static boolean shouldTriggerArmoredSusanoo(float health, float maxHealth, int currentStage) {
        return currentStage < UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED
                && maxHealth > 0.0F
                && health <= maxHealth * UchihaGuardianBossEntity.ARMORED_HP_THRESHOLD;
    }

    static float applySusanooDamageReduction(float amount, int susanooStage) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        float reduction = switch (susanooStage) {
            case UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE -> UchihaGuardianBossEntity.PHASE_ONE_DAMAGE_REDUCTION;
            case UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED -> UchihaGuardianBossEntity.PHASE_TWO_DAMAGE_REDUCTION;
            default -> 0.0F;
        };
        return amount * (1.0F - reduction);
    }

    static int computeSharinganMasteryBonus(@Nullable Identifier clanId, boolean sharinganUnlocked) {
        boolean isUchiha = clanId != null && "uchiha".equalsIgnoreCase(clanId.getPath());
        return (isUchiha || sharinganUnlocked) ? UchihaGuardianBossEntity.SHARINGAN_MASTERY_BONUS : 0;
    }

    @Nullable
    static AttributeInstance applyArmoredMeleeBonus(UchihaGuardianBossEntity boss, boolean armored) {
        AttributeInstance attackAttr = armored ? boss.getAttribute(Attributes.ATTACK_DAMAGE) : null;
        if (attackAttr != null) {
            attackAttr.addOrReplacePermanentModifier(new AttributeModifier(
                    SUSANOO_CLEAVE_MODIFIER_ID, 3.0D, AttributeModifier.Operation.ADD_VALUE));
        }
        return attackAttr;
    }

    static void removeArmoredMeleeBonus(@Nullable AttributeInstance attackAttr) {
        if (attackAttr != null) {
            attackAttr.removeModifier(SUSANOO_CLEAVE_MODIFIER_ID);
        }
    }

    static void playArmoredMeleeHitEffects(UchihaGuardianBossEntity boss, ServerLevel serverLevel, LivingEntity living) {
        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                living.getX(), living.getY() + living.getBbHeight() * 0.5D, living.getZ(),
                2, 0.35D, 0.25D, 0.35D, 0.0D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, boss.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.HOSTILE, 1.1F, 0.72F);
    }

    static void playDuelActivationEffects(UchihaGuardianBossEntity boss, @Nullable Player challenger,
                                          Set<ServerPlayer> trackingPlayers) {
        if (boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.UCHIHA_BOSS_CHALLENGE.get(),
                    SoundSource.HOSTILE, 1.35F, 1.0F);
            serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.SHARINGAN_ACTIVATE.get(),
                    SoundSource.HOSTILE, 1.15F, 0.95F);
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, boss.getX(), boss.getY() + 1.2D, boss.getZ(),
                    24, 0.55D, 0.65D, 0.55D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                    16, 0.5D, 0.55D, 0.5D, 0.03D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        Component msg = Component.translatable("entity.shinobi.uchiha_boss.challenge")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (ServerPlayer sp : trackingPlayers) {
            sp.sendSystemMessage(msg);
        }
        if (challenger instanceof ServerPlayer sp && !trackingPlayers.contains(sp)) {
            sp.sendSystemMessage(msg);
        }
    }

    static void triggerSusanooRibcage(UchihaGuardianBossEntity boss, ServerLevel serverLevel) {
        boss.setSusanooStage(UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE);

        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.UCHIHA_BOSS_SUSANOO.get(),
                SoundSource.HOSTILE, 1.35F, 1.0F);
        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.SUSANOO_ACTIVATE.get(),
                SoundSource.HOSTILE, 1.15F, 0.95F);
        serverLevel.sendParticles(ParticleTypes.FLAME, boss.getX(), boss.getY() + 1.0D, boss.getZ(),
                24, 0.70D, 0.65D, 0.70D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, boss.getX(), boss.getY() + 1.1D, boss.getZ(),
                28, 0.75D, 0.70D, 0.75D, 0.05D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        Component msg = Component.translatable("entity.shinobi.uchiha_boss.ribcage")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer sp : boss.getTrackingPlayers()) {
            sp.sendSystemMessage(msg);
        }
    }

    static void triggerArmoredSusanoo(UchihaGuardianBossEntity boss, ServerLevel serverLevel) {
        boss.setSusanooStage(UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED);
        boss.applyArmoredTransitionCooldowns();

        boss.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 0));
        boss.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600, 0));

        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.UCHIHA_BOSS_SUSANOO.get(),
                SoundSource.HOSTILE, 1.45F, 0.92F);
        serverLevel.playSound(null, boss.blockPosition(), ShinobiSounds.SUSANOO_ARMOR.get(),
                SoundSource.HOSTILE, 1.3F, 0.9F);

        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 1.1D, boss.getZ(),
                36, 0.95D, 0.85D, 0.95D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, boss.getX(), boss.getY() + 1.1D, boss.getZ(),
                28, 0.85D, 0.75D, 0.85D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        Component msg = Component.translatable("entity.shinobi.uchiha_boss.phase2")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
        for (ServerPlayer sp : boss.getTrackingPlayers()) {
            sp.sendSystemMessage(msg);
        }
    }

    static void spawnClientAmbientParticles(UchihaGuardianBossEntity boss) {
        if (!boss.isDuelActive()) {
            return;
        }
        int stage = boss.getSusanooStage();
        int interval = stage >= UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED
                ? 4 : (stage == UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE ? 6 : 10);
        if (boss.tickCount % interval == 0) {
            double angle = boss.getRandom().nextDouble() * Math.PI * 2.0D;
            double baseRadius = stage >= UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED
                    ? 0.95D : (stage == UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE ? 0.80D : 0.65D);
            double radius = baseRadius + boss.getRandom().nextDouble() * 0.45D;
            double px = boss.getX() + Math.cos(angle) * radius;
            double py = boss.getY() + 0.4D + boss.getRandom().nextDouble() * 1.4D;
            double pz = boss.getZ() + Math.sin(angle) * radius;
            Level level = boss.level();
            level.addParticle(
                    stage >= UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED ? ParticleTypes.SOUL_FIRE_FLAME
                            : (stage == UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE
                                    ? ParticleTypes.FLAME : ParticleTypes.CRIMSON_SPORE),
                    px, py, pz, 0.0D, 0.03D, 0.0D);
        }
    }
}
