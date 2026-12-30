package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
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
 * Shinra (Non-destructive Tactical Repulsion & Projectile Deflection).
 * Unlocked natively for Uchiha ANBU+ shinobi or for any ANBU+ player who defeats
 * {@code AkatsukiLeaderBossEntity}. Zero block griefing. Triggers 5s (100t) shared
 * lockout on {@code bansho_tenin}.
 */
public class ShinraAbility extends Ability implements Ability.Cooldown {

    public static final Identifier SHINRA_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra");

    public static final float CHAKRA_COST = 45.0F;
    public static final float STAMINA_COST = 5.0F;
    public static final int COOLDOWN_TICKS = 140;
    public static final float BASE_DAMAGE = 10.0F;
    public static final double BASE_RADIUS = 7.5D;
    public static final double MAX_RADIUS = 9.5D;
    public static final int VISUAL_LIFE_TICKS = 14;

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ANBU;
    }

    @Override
    public String getRequiredClanPath() {
        return "uchiha";
    }

    @Override
    public float getDefaultChakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public float getDefaultStaminaCost() {
        return STAMINA_COST;
    }

    @Override
    public int getDefaultCooldown() {
        return COOLDOWN_TICKS;
    }

    @Override
    public float getDefaultDamage() {
        return BASE_DAMAGE;
    }

    public static double computeRadius(int mastery) {
        return BASE_RADIUS + (MAX_RADIUS - BASE_RADIUS) * Ability.getMasteryProgress(mastery);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double radius = computeRadius(mastery);
        float damage = this.getDamage() * getPowerMultiplier(mastery);
        Vec3 center = player.position().add(0.0D, 1.0D, 0.0D);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.SHINRA_TENSEI.get(),
                SoundSource.PLAYERS, 1.15F, 1.35F);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, player.getX(), player.getY() + 0.1D, player.getZ(),
                JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE, VISUAL_LIFE_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        fx.setVisualScale((float) radius);
        serverLevel.addFreshEntity(fx);

        AABB area = player.getBoundingBox().inflate(radius);

        // Reflect enemy projectiles outward at x1.25 speed with anti-loop flag
        List<Projectile> projectiles = serverLevel.getEntitiesOfClass(Projectile.class, area,
                p -> p.isAlive()
                        && p.getOwner() != player
                        && !p.getPersistentData().getBooleanOr(DevaPathLockoutHelper.REFLECTED_TAG, false)
                        && !(p.getOwner() instanceof LivingEntity owner && ShadowCloneEntity.areAllies(player, owner)));
        for (Projectile proj : projectiles) {
            Vec3 away = proj.position().subtract(center);
            double[] vel = DevaPathLockoutHelper.computeReflectedVelocity(
                    away.x, Math.max(0.15D, away.y), away.z, proj.getDeltaMovement().length());
            proj.setOwner(player);
            proj.getPersistentData().putBoolean(DevaPathLockoutHelper.REFLECTED_TAG, true);
            proj.setDeltaMovement(vel[0], vel[1], vel[2]);
            proj.needsSync = true;
        }

        // Push back and damage non-ally enemies (zero block damage)
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
        for (LivingEntity target : targets) {
            Vec3 away = target.position().subtract(player.position());
            Vec3 h = new Vec3(away.x, 0.0D, away.z);
            Vec3 dir = h.lengthSqr() > 1.0E-4D ? h.normalize() : player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize();
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(damage, target));
            target.setDeltaMovement(dir.x * 1.35D, 0.38D, dir.z * 1.35D);
            target.needsSync = true;
        }

        DevaPathLockoutHelper.applySiblingLockout(ninjaData, this.getTranslationKey());
    }
}
