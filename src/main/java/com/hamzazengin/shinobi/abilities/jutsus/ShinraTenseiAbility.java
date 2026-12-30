package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Shinra Tensei (Almighty Push)
 * Kage Ultimate Technique: Unleashes an omnidirectional 360-degree gravitational repulsion
 * wave that reflects all nearby projectiles outward and violently launches surrounding enemies.
 */
public class ShinraTenseiAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.KAGE;
    }

    @Override
    public String getRequiredClanPath() {
        return "uchiha";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(ShinraAbility.SHINRA_ID, BanshoTeninAbility.BANSHO_TENIN_ID);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (ninjaData == null) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("uchiha"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Uchiha").withStyle(ChatFormatting.RED)));
            }
            return false;
        }
        boolean rinneganActive = ninjaData.getToggleAbilityData() != null
                && ninjaData.getToggleAbilityData().hasToggleAbility(RinneganAbility.RINNEGAN_ID);
        if (!rinneganActive) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.shinra_tensei.requires_rinnegan")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
            }
            return false;
        }
        return true;
    }

    @Override
    public float getDefaultChakraCost() {
        return 160.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 540;
    }

    @Override
    public float getDefaultDamage() {
        return 52.0f;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float powerMult = getPowerMultiplier(mastery);
        float natureMult = ChakraNatureLogic.hasNatureBonus(ninjaData, this.getChakraElement())
                ? ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER
                : 1.0F;
        float rinneganMult = RinneganAbility.isRinneganActive(ninjaData)
                ? ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER
                : 1.0F;
        float damage = ShinraTenseiShockwave.computeScaledDamage(this.getDamage(), mastery) * natureMult * rinneganMult;
        double destructionRadius = ShinraTenseiShockwave.computeDestructionRadius(mastery);
        double pushRadius = ShinraTenseiShockwave.computePushRadius(mastery);
        float visualScale = ShinraTenseiShockwave.computeVisualScale(mastery);
        double radius = pushRadius;

        Vec3 center = player.position().add(0.0D, 1.0D, 0.0D);
        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.SHINRA_TENSEI.get(), SoundSource.PLAYERS, 2.0f, 0.9f);
        float shakeIntensity = (float) (1.35f + 0.85f * Ability.getMasteryProgress(mastery));
        PacketHandler.sendToTrackingAndSelf(new ClientCameraShakePacket(shakeIntensity, 28, center, (float) (pushRadius * 2.5D)), player);

        JutsuVisualEffectEntity shinraVis = JutsuVisualEffectEntity.create(
                serverLevel, player.getX(), player.getY() + 0.1D, player.getZ(),
                JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI, 40, player.getYRot());
        shinraVis.setCasterUUID(player.getUUID());
        shinraVis.setVisualScale(visualScale);
        serverLevel.addFreshEntity(shinraVis);
        JutsuLightManager.updateLight(serverLevel, shinraVis, player.blockPosition().above(),
                JutsuLightManager.LIGHT_FIRE_LIGHTNING, 40);

        player.fallDistance = 0.0F;
        ShinraTenseiShockwave.enqueue(serverLevel, player.position(), player.getUUID(), destructionRadius);

        // Expanding shockwave rings
        for (int ring = 1; ring <= 3; ring++) {
            double r = radius * (ring / 3.0D);
            for (int i = 0; i < 28; i++) {
                double angle = (2.0D * Math.PI * i) / 28.0D;
                double px = center.x + Math.cos(angle) * r;
                double pz = center.z + Math.sin(angle) * r;
                serverLevel.sendParticles(ParticleTypes.EXPLOSION, px, center.y, pz, 1, 0.0, 0.0, 0.0, 0.0,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        }
        serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        AABB blastBox = player.getBoundingBox().inflate(radius);

        // Reflect all nearby projectiles outward
        List<Projectile> projectiles = serverLevel.getEntitiesOfClass(Projectile.class, blastBox,
                p -> p.isAlive() && p.getOwner() != player);
        for (Projectile proj : projectiles) {
            Vec3 away = proj.position().subtract(center);
            Vec3 dir = away.lengthSqr() > 1.0E-4D ? away.normalize() : new Vec3(0.0D, 0.5D, 1.0D);
            proj.setOwner(player);
            proj.setDeltaMovement(dir.scale(2.5D));
            proj.needsSync = true;
        }

        // Launch and heavily damage nearby enemies
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, blastBox,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
        for (LivingEntity target : targets) {
            Vec3 away = target.position().subtract(player.position());
            double dist = Math.max(1.0D, away.length());
            Vec3 dir = away.lengthSqr() > 1.0E-4D ? away.normalize() : player.getLookAngle();
            float falloff = (float) Math.max(0.5D, 1.0D - (dist / (radius * 1.4D)));
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(damage * falloff, target));
            target.setDeltaMovement(dir.scale(2.8D * powerMult * falloff).add(0.0D, 0.95D, 0.0D));
            target.needsSync = true;
        }

        DevaPathLockoutHelper.applySiblingLockout(ninjaData, this.getTranslationKey());
    }
}
