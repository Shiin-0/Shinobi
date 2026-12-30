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
 * Unlocked after awakening Rinnegan at KAGE rank (or via boss defeat unlock).
 * Zero block griefing. Applies velocity AFTER damage so hurt() never overwrites knockback.
 */
public class ShinraAbility extends Ability implements Ability.Cooldown {

    public static final Identifier SHINRA_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra");

    public static final float CHAKRA_COST = 45.0F;
    public static final float STAMINA_COST = 5.0F;
    public static final int COOLDOWN_TICKS = 140;
    public static final float BASE_DAMAGE = 10.0F;
    public static final double BASE_RADIUS = 7.5D;
    public static final double MAX_RADIUS = 11.5D;
    public static final double PUSH_HORIZONTAL_SPEED = 1.55D;
    public static final double BASE_PUSH_SPEED = 1.35D;
    public static final double MAX_PUSH_SPEED = 1.85D;
    public static final double PUSH_VERTICAL_SPEED = 0.50D;
    public static final double BASE_REFLECT_MULTIPLIER = 1.25D;
    public static final double MAX_REFLECT_MULTIPLIER = 1.65D;
    public static final int VISUAL_LIFE_TICKS = 14;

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
        return List.of(RinneganAbility.RINNEGAN_ID);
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

    public static double computePushSpeed(int mastery) {
        return BASE_PUSH_SPEED + (MAX_PUSH_SPEED - BASE_PUSH_SPEED) * Ability.getMasteryProgress(mastery);
    }

    public static double computeReflectionMultiplier(int mastery) {
        return BASE_REFLECT_MULTIPLIER + (MAX_REFLECT_MULTIPLIER - BASE_REFLECT_MULTIPLIER) * Ability.getMasteryProgress(mastery);
    }

    /**
     * Applies outward radial velocity with upward lift to break ground friction.
     */
    public static Vec3 computePushVelocity(Vec3 sourcePos, Vec3 targetPos, Vec3 fallbackLook) {
        return computePushVelocity(sourcePos, targetPos, fallbackLook, PUSH_HORIZONTAL_SPEED);
    }

    public static Vec3 computePushVelocity(Vec3 sourcePos, Vec3 targetPos, Vec3 fallbackLook, double horizontalSpeed) {
        Vec3 away = targetPos.subtract(sourcePos);
        Vec3 h = new Vec3(away.x, 0.0D, away.z);
        Vec3 dir;
        if (h.lengthSqr() > 1.0E-4D) {
            dir = h.normalize();
        } else {
            Vec3 lf = new Vec3(fallbackLook.x, 0.0D, fallbackLook.z);
            dir = lf.lengthSqr() > 1.0E-4D ? lf.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        }
        return new Vec3(dir.x * horizontalSpeed, PUSH_VERTICAL_SPEED, dir.z * horizontalSpeed);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double radius = computeRadius(mastery);
        double pushSpeed = computePushSpeed(mastery);
        double reflectScale = computeReflectionMultiplier(mastery) / 1.25D;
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

        // Reflect enemy projectiles outward at mastery-scaled 1.25x..1.65x speed with anti-loop flag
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
            proj.setDeltaMovement(vel[0] * reflectScale, vel[1] * reflectScale, vel[2] * reflectScale);
            proj.needsSync = true;
        }

        // Damage FIRST, then apply outward radial push + upward lift so hurt() never overwrites velocity
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
        for (LivingEntity target : targets) {
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(damage, target));
            Vec3 pushVel = computePushVelocity(player.position(), target.position(), player.getLookAngle(), pushSpeed);
            target.setDeltaMovement(pushVel);
            target.needsSync = true;
        }

        DevaPathLockoutHelper.applySiblingLockout(ninjaData, this.getTranslationKey());
    }
}
