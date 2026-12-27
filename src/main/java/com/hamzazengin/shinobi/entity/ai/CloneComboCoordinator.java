package com.hamzazengin.shinobi.entity.ai;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Event-driven synchronized Shadow Clone combo coordinator.
 * Runs ONLY when the owner casts one of the 5 supported offensive jutsus (no per-tick world scanning),
 * coordinating up to 2 nearby clones within 12 blocks at 50% damage with a 40-tick per-clone cooldown.
 */
public final class CloneComboCoordinator {

    public static final double SYNC_RADIUS = 12.0D;
    public static final int MAX_SYNC_CLONES = 2;
    public static final float SYNC_DAMAGE_MULTIPLIER = 0.50F;
    public static final int CLONE_COMBO_COOLDOWN_TICKS = 40;
    public static final Set<String> SUPPORTED_JUTSUS =
            Set.of("fireball", "water_bullet", "wind_breaker", "rasengan", "chidori");

    private static final Map<UUID, Long> CLONE_COOLDOWNS = new ConcurrentHashMap<>();

    private CloneComboCoordinator() {}

    public static boolean isEligibleJutsu(@Nullable String jutsuPath) {
        return jutsuPath != null && SUPPORTED_JUTSUS.contains(jutsuPath);
    }

    public static void clearClone(@Nullable UUID cloneId) {
        if (cloneId != null) {
            CLONE_COOLDOWNS.remove(cloneId);
        }
    }

    public static int triggerSynchronizedCloneCombo(@Nullable ServerPlayer owner,
                                                   @Nullable String jutsuPath,
                                                   @Nullable Vec3 aimDirection) {
        if (!com.hamzazengin.shinobi.config.ShinobiConfig.cloneSyncComboEnabled
                || owner == null || !isEligibleJutsu(jutsuPath)
                || !(owner.level() instanceof ServerLevel serverLevel)) {
            return 0;
        }
        Vec3 dir = (aimDirection != null && aimDirection.lengthSqr() > 1.0E-5D)
                ? aimDirection.normalize()
                : owner.getLookAngle().normalize();

        double radius = com.hamzazengin.shinobi.config.ShinobiConfig.cloneSyncComboRadius;
        int maxClones = com.hamzazengin.shinobi.config.ShinobiConfig.cloneSyncComboMaxClones;
        int cooldownTicks = com.hamzazengin.shinobi.config.ShinobiConfig.cloneSyncComboCooldownTicks;

        AABB searchBox = owner.getBoundingBox().inflate(radius);
        List<ShadowCloneEntity> candidates = serverLevel.getEntitiesOfClass(
                ShadowCloneEntity.class,
                searchBox,
                c -> c.isAlive()
                        && owner.getUUID().equals(c.getOwnerUUID())
                        && !c.isDecoyMode()
        );
        if (candidates.isEmpty()) {
            return 0;
        }

        long now = serverLevel.getGameTime();
        int triggered = 0;
        for (ShadowCloneEntity clone : candidates) {
            if (triggered >= maxClones) {
                break;
            }
            Long last = CLONE_COOLDOWNS.get(clone.getUUID());
            if (last != null && (now - last) < cooldownTicks) {
                continue;
            }
            CLONE_COOLDOWNS.put(clone.getUUID(), now);
            executeCloneSupportAttack(serverLevel, clone, jutsuPath, dir);
            triggered++;
        }
        return triggered;
    }

    private static void executeCloneSupportAttack(ServerLevel level, ShadowCloneEntity clone,
                                                  String jutsuPath, Vec3 ownerDir) {
        Vec3 launchDir = resolveCloneAim(clone, ownerDir);
        clone.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        float dmgMult = com.hamzazengin.shinobi.config.ShinobiConfig.cloneSyncComboDamageMultiplier;

        switch (jutsuPath) {
            case "fireball" -> {
                FireballJutsuEntity fireball = new FireballJutsuEntity(clone, launchDir.x, launchDir.y, launchDir.z);
                fireball.setFireballSpeedAndRange(1.0F, 0);
                fireball.explosionPower *= dmgMult;
                fireball.lifeSpan = 50;
                level.addFreshEntity(fireball);
                level.playSound(null, clone.getX(), clone.getY(), clone.getZ(),
                        SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 0.55F, 1.25F);
            }
            case "water_bullet" -> {
                WaterBulletEntity water = new WaterBulletEntity(level, clone);
                Vec3 spawnPos = clone.getEyePosition().add(launchDir.scale(1.1D));
                water.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                water.setDamage(6.0F * dmgMult);
                water.setMaxLife(45);
                water.setDeltaMovement(launchDir.scale(1.25D));
                water.alignRotationToMovement();
                level.addFreshEntity(water);
                level.playSound(null, clone.getX(), clone.getY(), clone.getZ(),
                        com.hamzazengin.shinobi.sounds.ShinobiSounds.WATER_BULLET_CAST.get(), SoundSource.PLAYERS, 0.8F, 1.12F);
            }
            case "wind_breaker" -> {
                AABB hitBox = clone.getBoundingBox().inflate(5.0D);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, hitBox,
                        e -> e != clone && e.isAlive() && !ShadowCloneEntity.areAllies(clone, e))) {
                    target.hurtServer(level, clone.damageSources().mobAttack(clone), 4.0F * dmgMult);
                    Vec3 push = launchDir.scale(1.15D);
                    target.push(push.x, 0.25D, push.z);
                    target.needsSync = true;
                }
                PacketHandler.sendToTrackingAndSelf(
                        new ClientJutsuEffectPacket(
                                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wind_breaker"),
                                clone.getEyePosition(), launchDir, 0.75F, 0xD8F8E8),
                        clone);
            }
            case "rasengan", "chidori" -> {
                clone.setActiveHandJutsu(jutsuPath, 20);
                Vec3 dash = new Vec3(launchDir.x * 0.75D, 0.12D, launchDir.z * 0.75D);
                clone.setDeltaMovement(dash);
                clone.needsSync = true;
            }
            default -> {}
        }
    }

    private static Vec3 resolveCloneAim(ShadowCloneEntity clone, Vec3 fallbackDir) {
        LivingEntity target = clone.getTarget();
        if (target != null && target.isAlive()) {
            Vec3 delta = target.getEyePosition().subtract(clone.getEyePosition());
            if (delta.lengthSqr() > 1.0E-5D) {
                return delta.normalize();
            }
        }
        return fallbackDir;
    }
}
