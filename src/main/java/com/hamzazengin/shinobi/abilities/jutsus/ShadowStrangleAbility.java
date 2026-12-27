package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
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
 * Kage Kubishibari no Jutsu (Shadow Strangle Technique)
 * Nara Clan Secret Technique: Constricts nearby foes with tendrils of shadow,
 * inflicting Wither, Slowness, and heavy damage (50% bonus against slowed targets).
 */
public class ShadowStrangleAbility extends Ability implements Ability.Cooldown {

    private static final DustParticleOptions SHADOW_INK = new DustParticleOptions(0xFF0F0A1A, 1.4F);

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.CHUNIN;
    }

    @Override
    public String getRequiredClanPath() {
        return "nara";
    }

    @Override
    public float getDefaultChakraCost() {
        return 32.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 12 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 10.0f;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) return false;
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("nara"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Nara").withStyle(ChatFormatting.DARK_GRAY)));
            }
            return false;
        }
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double range = com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                8.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.CONTROL_SPREAD);
        float baseDamage = this.getDamage(ninjaData);
        int effectDuration = Ability.getScaledDurationTicks(80, mastery, 0.50D);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.SHADOW_STRANGLE.get(), SoundSource.PLAYERS, 1.35f, 0.95f);

        AABB searchBox = player.getBoundingBox().inflate(range);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));

        Vec3 pPos = player.position();
        int visualCount = 0;
        for (LivingEntity target : targets) {
            boolean alreadySlowed = target.hasEffect(MobEffects.SLOWNESS) || target.getDeltaMovement().horizontalDistanceSqr() < 0.002D;
            float finalDamage = alreadySlowed ? baseDamage * 1.5f : baseDamage;

            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player), finalDamage);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, effectDuration, 1, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, effectDuration, 3, false, true));

            if (visualCount < 3) {
                JutsuVisualEffectEntity strangleVis = JutsuVisualEffectEntity.create(
                        serverLevel, target.getX(), target.getY(), target.getZ(),
                        JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE, 32, player.getYRot());
                strangleVis.setTargetId(target.getId());
                strangleVis.setCasterUUID(player.getUUID());
                serverLevel.addFreshEntity(strangleVis);
                visualCount++;
            }

            Vec3 tPos = target.position();
            for (int i = 1; i <= 10; i++) {
                double f = i / 10.0D;
                double lx = pPos.x + (tPos.x - pPos.x) * f;
                double ly = pPos.y + (tPos.y - pPos.y) * f + 0.2D;
                double lz = pPos.z + (tPos.z - pPos.z) * f;
                serverLevel.sendParticles(SHADOW_INK, lx, ly, lz, 2, 0.08, 0.05, 0.08, 0.0,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
            serverLevel.sendParticles(SHADOW_INK, tPos.x, tPos.y + target.getBbHeight() * 0.65D, tPos.z,
                    16, 0.35, 0.45, 0.35, 0.02,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (visualCount == 0) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0.0D, look.z);
            horiz = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
            Vec3 spot = pPos.add(horiz.scale(3.5D));
            JutsuVisualEffectEntity strangleVis = JutsuVisualEffectEntity.create(
                    serverLevel, spot.x, pPos.y, spot.z,
                    JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE, 28, player.getYRot());
            strangleVis.setCasterUUID(player.getUUID());
            serverLevel.addFreshEntity(strangleVis);
        }
    }
}
