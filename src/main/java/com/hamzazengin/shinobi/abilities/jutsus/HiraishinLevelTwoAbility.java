package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/**
 * Hiraishin: Ni no Dan (Flying Raijin: Second Step)
 * ANBU Space-Time Technique: Teleports instantaneously above/behind the looked-at target
 * (or active Hiraishin marker) and delivers a devastating critical strike + shockwave.
 */
public class HiraishinLevelTwoAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ANBU;
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hiraishin"));
    }

    @Override
    public int getRequiredMastery() {
        return 100;
    }

    @Override
    public float getDefaultChakraCost() {
        return 80.0F;
    }

    @Override
    public float getDefaultStaminaCost() {
        return 10.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 220;
    }

    @Override
    public float getDefaultDamage() {
        return 44.0f;
    }

    public static Vec3 resolveSafeDestination(net.minecraft.world.level.Level level, Vec3 candidate, Vec3 fallback) {
        Vec3 safe = HiraishinMarkerTracker.findSafeTeleportPos(level, candidate);
        return safe != null ? safe : fallback;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        ServerLevel serverLevel = serverPlayer.level();

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double maxRange = 28.0D + 12.0D * Ability.getMasteryProgress(mastery);
        float damage = this.getDamage(ninjaData);

        LivingEntity target = findLookTarget(serverPlayer, serverLevel, maxRange);
        Vec3 destPos = null;

        if (target != null) {
            Vec3 behind = target.getLookAngle().scale(-1.5D);
            Vec3 rawDest = target.position().add(behind.x, 1.2D, behind.z);
            destPos = HiraishinMarkerTracker.findSafeTeleportPos(serverLevel, rawDest);
            if (destPos == null) {
                destPos = HiraishinMarkerTracker.findSafeTeleportPos(serverLevel, target.position());
            }
        } else {
            var res = HiraishinMarkerTracker.resolveMarkerStatus(serverPlayer, serverLevel.getGameTime(), maxRange * 2.0D);
            if (res.isUsable()) {
                destPos = HiraishinMarkerTracker.findSafeTeleportPos(serverLevel, res.kunai().position());
            }
        }

        if (destPos == null) {
            Vec3 look = serverPlayer.getLookAngle().normalize();
            Vec3 rawForward = serverPlayer.position().add(look.scale(10.0D));
            destPos = resolveSafeDestination(serverLevel, rawForward, serverPlayer.position());
        }

        Vec3 origin = serverPlayer.position();
        spawnFlash(serverLevel, origin);
        serverLevel.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.4f);

        serverPlayer.setDeltaMovement(Vec3.ZERO);
        serverPlayer.teleportTo(serverLevel, destPos.x, destPos.y, destPos.z,
                Set.of(), serverPlayer.getYRot(), serverPlayer.getXRot(), false);
        serverPlayer.resetFallDistance();

        spawnFlash(serverLevel, destPos);
        serverLevel.playSound(null, destPos.x, destPos.y, destPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 1.5f);
        serverLevel.playSound(null, destPos.x, destPos.y, destPos.z, ShinobiSounds.LEAP.get(), SoundSource.PLAYERS, 0.9f, 1.25f);
        PacketHandler.sendToTrackingAndSelf(new ClientCameraShakePacket(0.80f, 12, destPos, 18.0f), serverPlayer);

        Vec3 slashPos = (target != null && target.isAlive()) ? target.position() : destPos;
        JutsuVisualEffectEntity slashVis = JutsuVisualEffectEntity.create(
                serverLevel, slashPos.x, slashPos.y, slashPos.z,
                JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH, 22, serverPlayer.getYRot());
        if (target != null && target.isAlive()) {
            slashVis.setTargetId(target.getId());
        }
        slashVis.setCasterUUID(serverPlayer.getUUID());
        serverLevel.addFreshEntity(slashVis);
        JutsuLightManager.updateLight(serverLevel, slashVis, BlockPos.containing(slashPos).above(),
                JutsuLightManager.LIGHT_FIRE_LIGHTNING, 22);

        // Critical strike on primary target + shockwave around landing
        if (target != null && target.isAlive()) {
            target.hurtServer(serverLevel, serverPlayer.damageSources().playerAttack(serverPlayer),
                    com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(damage, target));
            target.setDeltaMovement(0.0D, -0.8D, 0.0D);
            target.needsSync = true;
        }

        AABB shockBox = new AABB(destPos.x - 4.0D, destPos.y - 2.5D, destPos.z - 4.0D,
                destPos.x + 4.0D, destPos.y + 2.5D, destPos.z + 4.0D);
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, shockBox,
                e -> e.isAlive() && e != serverPlayer && e != target && !ShadowCloneEntity.areAllies(serverPlayer, e));
        for (LivingEntity foe : nearby) {
            foe.hurtServer(serverLevel, serverPlayer.damageSources().playerAttack(serverPlayer),
                    com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(damage * 0.55f, foe));
            Vec3 push = foe.position().subtract(destPos);
            if (push.lengthSqr() > 1.0E-4D) {
                foe.push(push.normalize().x * 1.1D, 0.4D, push.normalize().z * 1.1D);
            }
        }
    }

    private static LivingEntity findLookTarget(Player caster, ServerLevel level, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB box = new AABB(eye, end).inflate(2.5D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != caster && !ShadowCloneEntity.areAllies(caster, e));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            Vec3 to = candidate.getEyePosition().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 1.0E-4D) continue;
            double dot = look.dot(to.scale(1.0D / dist));
            if (dot < 0.85D) continue;
            double score = dist * (1.5D - dot);
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private static void spawnFlash(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0D, pos.z, 24, 0.45, 0.65, 0.45, 0.2,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.0D, pos.z, 12, 0.35, 0.5, 0.35, 0.08,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }
}
