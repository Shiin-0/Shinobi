package com.hamzazengin.shinobi.entity.projectile;

import com.hamzazengin.shinobi.entity.NarutoEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.network.s2c.ClientFlashEffectPacket;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Flash Bomb Entity (Hikaridama)
 * Detonates on impact in a blinding flash that illuminates the area and disorients/stuns targets within 12.0 blocks.
 */
public class FlashBombEntity extends ThrowableItemProjectile {

    public static final double FLASH_RADIUS = 12.0D;
    public static final double CLOSE_FLASH_RADIUS = 3.0D;
    public static final double SELF_FLASH_RADIUS = 3.0D;
    public static final int MAX_FLASH_DURATION_TICKS = 40;
    public static final int FLASH_LIGHT_DURATION_TICKS = TemporaryLightManager.DEFAULT_DURATION_TICKS;

    public record PlayerFlashParams(boolean strongFlash, float intensity, int durationTicks) {
    }

    public FlashBombEntity(EntityType<? extends FlashBombEntity> type, Level level) {
        super(type, level);
    }

    public FlashBombEntity(Level level, LivingEntity shooter) {
        super(NarutoEntities.FLASH_BOMB.get(), shooter, level, new ItemStack(NarutoItems.FLASH_BOMB.get()));
    }

    public FlashBombEntity(Level level, LivingEntity shooter, ItemStack stack) {
        super(NarutoEntities.FLASH_BOMB.get(), shooter, level, stack);
    }

    public FlashBombEntity(Level level, double x, double y, double z) {
        super(NarutoEntities.FLASH_BOMB.get(), x, y, z, level, new ItemStack(NarutoItems.FLASH_BOMB.get()));
    }

    @Override
    protected Item getDefaultItem() {
        return NarutoItems.FLASH_BOMB.get();
    }

    public static Vec3 computeFlashOrigin(Vec3 fallbackPos, HitResult result) {
        if (result instanceof BlockHitResult blockHit) {
            return blockHit.getLocation().add(Vec3.atLowerCornerOf(blockHit.getDirection().getUnitVec3i()).scale(0.25D));
        }
        return fallbackPos.add(0.0D, 0.25D, 0.0D);
    }

    public static PlayerFlashParams computePlayerFlash(Vec3 eyePos, Vec3 lookAngle, Vec3 explosionCenter, double bodyDist) {
        Vec3 toExplosion = explosionCenter.subtract(eyePos);
        double eyeDistSq = toExplosion.lengthSqr();
        double dot3D = 1.0D;
        double dotHoriz = 1.0D;
        if (eyeDistSq > 1.0E-6D && lookAngle != null && lookAngle.lengthSqr() > 1.0E-6D) {
            Vec3 toFlash = toExplosion.scale(1.0D / Math.sqrt(eyeDistSq));
            Vec3 look = lookAngle.normalize();
            dot3D = look.dot(toFlash);

            Vec3 toFlashHoriz = new Vec3(toExplosion.x, 0.0D, toExplosion.z);
            Vec3 lookHoriz = new Vec3(lookAngle.x, 0.0D, lookAngle.z);
            if (toFlashHoriz.lengthSqr() > 1.0E-6D && lookHoriz.lengthSqr() > 1.0E-6D) {
                dotHoriz = lookHoriz.normalize().dot(toFlashHoriz.normalize());
            } else {
                dotHoriz = 1.0D;
            }
        }
        float falloff = (float) Mth.clamp(1.0D - (bodyDist / FLASH_RADIUS), 0.0D, 1.0D);
        boolean closeAndInFront = bodyDist <= CLOSE_FLASH_RADIUS && (dot3D > -0.1D || dotHoriz > 0.2D);
        boolean strong = dot3D >= 0.25D || closeAndInFront;
        if (strong) {
            float intensity = Mth.clamp(0.85F + 0.15F * falloff, 0.85F, 1.0F);
            int durationTicks = Mth.clamp(Math.round(28.0F + 12.0F * falloff), 24, MAX_FLASH_DURATION_TICKS);
            return new PlayerFlashParams(true, intensity, durationTicks);
        }
        float facingFactor = Mth.clamp((float) ((dot3D + 1.0D) * 0.5D), 0.0F, 1.0F);
        float blend = 0.6F * falloff + 0.4F * facingFactor;
        float intensity = Mth.clamp(0.15F + 0.10F * blend, 0.15F, 0.25F);
        int durationTicks = Mth.clamp(Math.round(6.0F + 6.0F * blend), 6, 12);
        return new PlayerFlashParams(false, intensity, durationTicks);
    }

    private boolean hasLineOfSight(ServerLevel serverLevel, Vec3 flashOrigin, ServerPlayer player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 delta = eyePos.subtract(flashOrigin);
        double dist = delta.length();
        if (dist <= 0.35D) {
            return true;
        }
        HitResult hit = serverLevel.clip(new ClipContext(
                flashOrigin,
                eyePos,
                ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE,
                this
        ));
        if (hit.getType() == HitResult.Type.MISS) {
            return true;
        }
        // Ignore the impact surface block itself if the clip hits within 0.35 blocks of flashOrigin.
        if (hit.getLocation().distanceTo(flashOrigin) < 0.35D && dist > 0.36D) {
            Vec3 nudgedStart = flashOrigin.add(delta.scale(0.35D / dist));
            HitResult retry = serverLevel.clip(new ClipContext(
                    nudgedStart,
                    eyePos,
                    ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE,
                    this
            ));
            return retry.getType() == HitResult.Type.MISS;
        }
        return false;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            Vec3 flashOrigin = computeFlashOrigin(this.position(), result);
            double x = flashOrigin.x;
            double y = flashOrigin.y;
            double z = flashOrigin.z;

            // Place a real temporary level-15 light block at impact
            BlockPos impactPos = BlockPos.containing(flashOrigin);
            if (!TemporaryLightManager.placeTemporaryLight(serverLevel, impactPos, FLASH_LIGHT_DURATION_TICKS)) {
                BlockPos fallbackPos = this.blockPosition();
                if (!fallbackPos.equals(impactPos)) {
                    TemporaryLightManager.placeTemporaryLight(serverLevel, fallbackPos, FLASH_LIGHT_DURATION_TICKS);
                }
            }

            // Sharp flashbang pop & high-pitched ringing burst
            serverLevel.playSound(null, impactPos, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2.0F, 1.45F);
            serverLevel.playSound(null, impactPos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.6F, 1.7F);
            serverLevel.playSound(null, impactPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8F, 1.85F);

            // Radiant flash + spark burst particles
            serverLevel.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF),
                    x, y + 0.25D, z, 3, 0.25D, 0.25D, 0.25D, 0.0D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    x, y + 0.15D, z, 44, 1.25D, 0.9D, 1.25D, 0.24D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.FIREWORK,
                    x, y + 0.15D, z, 40, 1.0D, 0.8D, 1.0D, 0.30D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            Entity owner = this.getOwner();
            double maxDistSq = FLASH_RADIUS * FLASH_RADIUS;
            AABB area = new AABB(
                    x - FLASH_RADIUS, y - FLASH_RADIUS, z - FLASH_RADIUS,
                    x + FLASH_RADIUS, y + FLASH_RADIUS, z + FLASH_RADIUS);
            List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                    target -> target.isAlive()
                            && target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).distanceToSqr(x, y, z) <= maxDistSq);

            for (LivingEntity target : candidates) {
                if (target instanceof ServerPlayer serverPlayer) {
                    // Only spectators are immune to the visual flash overlay; creative players and the thrower are affected.
                    if (serverPlayer.isSpectator()) {
                        continue;
                    }
                    if (!hasLineOfSight(serverLevel, flashOrigin, serverPlayer)) {
                        continue;
                    }
                    double dist = serverPlayer.getEyePosition().distanceTo(flashOrigin);
                    PlayerFlashParams flash = computePlayerFlash(
                            serverPlayer.getEyePosition(), serverPlayer.getLookAngle(), flashOrigin, dist);
                    sendFlashPacket(serverPlayer, flash.intensity(), Math.min(flash.durationTicks(), MAX_FLASH_DURATION_TICKS));

                    // Apply mild movement/attack debuffs only to non-creative, non-owner targets; never apply vanilla Blindness to players.
                    boolean isThrower = owner != null && target == owner;
                    if (!isThrower && !serverPlayer.isCreative()) {
                        if (flash.strongFlash()) {
                            serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 35, 1));
                            serverPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MAX_FLASH_DURATION_TICKS, 0));
                        } else {
                            serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12, 0));
                        }
                    }
                    continue;
                }

                if (isProtectedFromFlash(target)) {
                    continue;
                }

                if (target instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.setLastHurtByMob(null);
                    mob.getNavigation().stop();
                    mob.setDeltaMovement(0.0D, Math.min(0.0D, mob.getDeltaMovement().y), 0.0D);
                    mob.needsSync = true;
                    mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 6));
                    mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0));
                }
            }

            this.discard();
        }
    }

    private static void sendFlashPacket(ServerPlayer serverPlayer, float intensity, int durationTicks) {
        ClientFlashEffectPacket packet = new ClientFlashEffectPacket(intensity, durationTicks);
        if (serverPlayer.connection != null && serverPlayer.connection.hasChannel(packet)) {
            PacketDistributor.sendToPlayer(serverPlayer, packet);
        }
    }

    private boolean isProtectedFromFlash(LivingEntity target) {
        if (target instanceof Player player) {
            return player.isSpectator();
        }
        Entity owner = this.getOwner();
        if (owner != null && target != owner && ShadowCloneEntity.areAllies(owner, target)) {
            return true;
        }
        return target instanceof VillageNinjaEntity
                || target instanceof ShinobiVillagerEntity
                || target instanceof AbstractVillager;
    }
}
