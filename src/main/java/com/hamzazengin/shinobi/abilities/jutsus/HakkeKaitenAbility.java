package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ShinobiWarningSender;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Hyuga Clan Gentle Fist: Eight Trigrams Palms Revolving Heaven (Hakke Kaiten)
 * Releases chakra from all tenketsu while spinning rapidly to form a 360-degree
 * defensive dome that deflects projectiles and knocks back surrounding foes.
 */
public class HakkeKaitenAbility extends Ability implements Ability.Cooldown {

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
        return "hyuga";
    }

    @Override
    public float getDefaultChakraCost() {
        return 30.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 10 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 12.0f;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) return false;
        if (ninjaData == null) return false;
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("hyuga"))) {
            if (player != null) {
                ShinobiWarningSender.sendRoutine(player, Component.translatable("jutsu.fail.notclan",
                        Component.literal("Hyuga").withStyle(ChatFormatting.AQUA)));
            }
            return false;
        }
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float powerMult = getPowerMultiplier(mastery);
        float damage = this.getDamage(ninjaData);
        if (ninjaData != null) {
            damage = com.hamzazengin.shinobi.events.PlayerEvents.applyHyugaGentleFistJutsuBonus(damage, ninjaData.getClan());
        }
        boolean byakuganOn = ninjaData != null && ninjaData.getToggleAbilityData() != null
                && ninjaData.getToggleAbilityData().hasToggleAbility(ShinobiAbilities.BYAKUGAN.getId());
        if (byakuganOn) {
            damage *= 1.25f;
        }

        double radius = 5.0D + 2.0D * Ability.getMasteryProgress(mastery);
        Vec3 center = player.position().add(0.0D, 1.0D, 0.0D);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.KAITEN_SPIN.get(), SoundSource.PLAYERS, 1.3f, 1.05f);
        PacketHandler.sendToTrackingAndSelf(new ClientCameraShakePacket(0.65f, 12, center, 16.0f), player);

        JutsuVisualEffectEntity kaitenVis = JutsuVisualEffectEntity.create(
                serverLevel, player.getX(), player.getY(), player.getZ(),
                JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN, 28, player.getYRot());
        kaitenVis.setTargetId(player.getId());
        kaitenVis.setCasterUUID(player.getUUID());
        serverLevel.addFreshEntity(kaitenVis);
        JutsuLightManager.updateLight(serverLevel, kaitenVis, player.blockPosition().above(),
                JutsuLightManager.LIGHT_CHAKRA, 28);

        // Brief Resistance II while spinning
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 1, false, true, true));

        // 360-degree spinning chakra dome particles (consolidated on client)
        com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "hakke_kaiten_dome"),
                        center, new Vec3(0.0D, 1.0D, 0.0D), (float) radius, 0),
                player);

        AABB domeBox = player.getBoundingBox().inflate(radius);

        // Deflect / destroy nearby hostile projectiles
        List<Projectile> projectiles = serverLevel.getEntitiesOfClass(Projectile.class, domeBox,
                p -> p.isAlive() && p.getOwner() != player);
        for (Projectile proj : projectiles) {
            Vec3 away = proj.position().subtract(center);
            if (away.lengthSqr() < 1.0E-4D) {
                away = new Vec3(0.0D, 0.5D, 1.0D);
            }
            proj.setDeltaMovement(away.normalize().scale(1.6D));
            proj.needsSync = true;
            proj.discard();
        }

        // AOE damage + strong radial knockback
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, domeBox,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
        for (LivingEntity target : targets) {
            Vec3 away = target.position().subtract(player.position());
            Vec3 pushDir = away.lengthSqr() > 1.0E-4D ? away.normalize() : player.getLookAngle();
            target.hurtServer(serverLevel, player.damageSources().playerAttack(player), damage);
            target.setDeltaMovement(pushDir.scale(1.85D * powerMult).add(0.0D, 0.55D, 0.0D));
            target.needsSync = true;
        }
    }
}
