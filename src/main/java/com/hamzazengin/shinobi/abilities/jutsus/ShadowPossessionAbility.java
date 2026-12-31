package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.ShinobiWarningSender;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Kage Mane no Jutsu (Shadow Possession Jutsu)
 * Nara Clan Secret Technique: Extends a dark shadow tendril across the ground.
 * Captured targets are paralyzed and forced to mirror the caster's movements and gaze.
 */
public class ShadowPossessionAbility extends Ability implements Ability.Cooldown {

    private static final DustParticleOptions SHADOW_INK = new DustParticleOptions(0xFF0F0A1A, 1.35F);

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.GENIN;
    }

    @Override
    public String getRequiredClanPath() {
        return "nara";
    }

    @Override
    public int getDefaultCooldown() {
        return 12 * 20;
    }

    @Override
    public float getDefaultChakraCost() {
        return 32.0F;
    }

    @Override
    public float getDefaultDamage() {
        return 2.0f;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) return false;
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("nara"))) {
            if (player != null) {
                ShinobiWarningSender.sendRoutine(player, Component.translatable("jutsu.fail.notclan",
                        Component.literal("Nara").withStyle(ChatFormatting.DARK_GRAY)));
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (!canActivate(player, ninjaData)) {
            return false;
        }
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), getStaminaCost(), 40);
    }

    public static int getScaledHoldDuration(int mastery) {
        return Ability.getScaledDurationTicks(30, mastery, 1.00D);
    }

    public static double getScaledRange(int mastery) {
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                20.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.CONTROL_SPREAD);
    }

    public static float getScaledDamage(int mastery) {
        return (float) (4.0 * (1.0 + 0.10 * (Math.max(0, mastery) / 100.0)));
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        int holdTicks = getScaledHoldDuration(mastery);
        double maxReach = getScaledRange(mastery);
        float baseDamage = this.getDamage(ninjaData);

        Vec3 look = player.getLookAngle();
        Vec3 horizDir = new Vec3(look.x, 0, look.z).normalize();
        if (horizDir.lengthSqr() < 0.001) {
            horizDir = new Vec3(0, 0, 1);
        }

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.5f, 0.7f);

        // Extend shadow line up to scaled reach with a single AABB query
        Vec3 rayStart = player.position();
        Vec3 rayEnd = rayStart.add(horizDir.scale(maxReach));
        AABB rayBox = new AABB(rayStart, rayEnd).inflate(1.25D, 2.0D, 1.25D);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, rayBox,
                e -> e.isAlive() && !e.isSpectator() && e != player
                        && !com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(player, e));

        LivingEntity capturedTarget = null;
        double bestProjDist = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            Vec3 toCand = candidate.position().subtract(rayStart);
            double along = toCand.x * horizDir.x + toCand.z * horizDir.z;
            if (along < 0.5D || along > maxReach) {
                continue;
            }
            double perpSq = toCand.horizontalDistanceSqr() - along * along;
            if (perpSq <= 1.35D * 1.35D && along < bestProjDist) {
                bestProjDist = along;
                capturedTarget = candidate;
            }
        }

        double visualLength = capturedTarget != null ? bestProjDist : Math.min(12.0D, maxReach * 0.6D);
        int particleSteps = Math.max(4, (int) Math.ceil(visualLength / 1.5D));
        for (int i = 1; i <= particleSteps; i++) {
            double d = (visualLength * i) / particleSteps;
            Vec3 pos = rayStart.add(horizDir.scale(d));
            serverLevel.sendParticles(SHADOW_INK, pos.x, player.getY() + 0.1, pos.z, 3, 0.12, 0.02, 0.12, 0.0,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (capturedTarget == null) {
            Vec3 endSpot = player.position().add(horizDir.scale(Math.min(12.0D, maxReach * 0.6D)));
            com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity missShadow =
                    com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.create(
                            serverLevel, endSpot.x, player.getY(), endSpot.z,
                            com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_SHADOW_BIND,
                            24, player.getYRot());
            serverLevel.addFreshEntity(missShadow);
            return;
        }

        final LivingEntity boundEntity = capturedTarget;

        // Spawn 3D Shadow Bind Claws & Ribbon locked onto captured target for full holdTicks
        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity shadowBind3D =
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.create(
                        serverLevel, boundEntity.getX(), boundEntity.getY(), boundEntity.getZ(),
                        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_SHADOW_BIND,
                        holdTicks, player.getYRot());
        shadowBind3D.setTargetId(boundEntity.getId());
        serverLevel.addFreshEntity(shadowBind3D);

        serverLevel.playSound(null, boundEntity.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, 1.5f, 0.8f);
        boundEntity.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player), baseDamage);
        boundEntity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, holdTicks, 255, false, false));
        boundEntity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, holdTicks, 2, false, false));

        // Lock target movement & draw shadow tether for full holdTicks
        final double maxTetherDistSq = (maxReach + 8.0D) * (maxReach + 8.0D);
        int steps = Math.max(1, holdTicks / 5);
        for (int step = 0; step < steps; step++) {
            final int s = step;
            ninjaData.scheduleDelayedTickEvent(p -> {
                if (!(p.level() instanceof ServerLevel sLevel)
                        || !boundEntity.isAlive()
                        || boundEntity.level() != sLevel
                        || p.distanceToSqr(boundEntity) > maxTetherDistSq) {
                    return;
                }

                // Draw shadow tether between player and bound entity
                Vec3 pPos = p.position();
                Vec3 tPos = boundEntity.position();
                for (int i = 1; i <= 8; i++) {
                    double f = i / 8.0;
                    double lx = pPos.x + (tPos.x - pPos.x) * f;
                    double ly = pPos.y + (tPos.y - pPos.y) * f + 0.1;
                    double lz = pPos.z + (tPos.z - pPos.z) * f;
                    sLevel.sendParticles(SHADOW_INK, lx, ly, lz, 2, 0.06, 0.02, 0.06, 0.0,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }

                // Full movement lock
                boundEntity.setDeltaMovement(0.0, Math.min(0.0, boundEntity.getDeltaMovement().y), 0.0);
                boundEntity.needsSync = true;

                // Final Shadow Neck Bind (Kage Kubishibari) constriction damage
                if (s == steps - 1) {
                    boundEntity.hurtServer(sLevel, sLevel.damageSources().indirectMagic(p, p), baseDamage * 1.5f);
                    sLevel.sendParticles(SHADOW_INK, boundEntity.getX(), boundEntity.getY() + 1.0, boundEntity.getZ(), 12, 0.3, 0.4, 0.3, 0.02,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }, step * 5);
        }
    }
}
