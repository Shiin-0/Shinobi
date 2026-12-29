package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Kirin (Raiton: Kirin - 雷遁·麒麟)
 * S-Rank Lightning Release technique that summons natural lightning in the shape of a divine dragon.
 */
public class KirinAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public com.hamzazengin.shinobi.abilities.ChakraElement getChakraElement() {
        return com.hamzazengin.shinobi.abilities.ChakraElement.LIGHTNING;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.JONIN;
    }

    @Override
    public boolean requiresScroll() {
        return true;
    }

    @Override
    public int getDefaultCooldown() {
        return 500; // 25 seconds cooldown (500 ticks)
    }

    @Override
    public float getDefaultChakraCost() {
        return 145.0f;
    }

    @Override
    public float getDefaultStaminaCost() {
        return 0.0F;
    }

    @Override
    public float getDefaultDamage() {
        return 64.0f;
    }

    @Override
    public float getActivationChakraRequirement(@javax.annotation.Nullable Player player, INinjaData ninjaData) {
        float baseReq = super.getActivationChakraRequirement(player, ninjaData);
        if (baseReq <= 0.0f) {
            return 0.0f;
        }
        boolean isStormy = player != null && (player.level().isThundering() || player.level().isRaining());
        return isStormy ? Math.max(1.0f, baseReq * 0.65f) : baseReq;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        boolean isStormy = player != null && (player.level().isThundering() || player.level().isRaining());
        float chakraCost = getActivationChakraRequirement(player, ninjaData);
        float staminaCost = getStaminaCost() * (isStormy ? 0.75f : 1.0f);

        return tryConsume(player, ninjaData, chakraCost, staminaCost, 45);
    }

    public static double getScaledRange(int mastery) {
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                36.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.ULTIMATE_JUTSU);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        // Summoning sound at caster position: crackling thunder from the sky
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 2.0f, 0.85f);

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double maxRange = getScaledRange(mastery);
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookDir = player.getViewVector(1.0F);
        Vec3 endPos = eyePos.add(lookDir.scale(maxRange));

        // 1. Raycast blocks
        HitResult blockHit = serverLevel.clip(new ClipContext(eyePos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = (blockHit.getType() != HitResult.Type.MISS) ? eyePos.distanceTo(blockHit.getLocation()) : maxRange;

        // 2. Raycast entities
        AABB searchBox = player.getBoundingBox().expandTowards(lookDir.scale(maxDist)).inflate(1.5D);
        List<LivingEntity> possibleTargets = serverLevel.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isSpectator() && !ShadowCloneEntity.areAllies(player, e));

        LivingEntity directEntity = null;
        double closestDist = maxDist;
        Vec3 targetPos = blockHit.getLocation();

        for (LivingEntity e : possibleTargets) {
            AABB entityBox = e.getBoundingBox().inflate(0.4D);
            Optional<Vec3> optHit = entityBox.clip(eyePos, endPos);
            if (optHit.isPresent()) {
                double dist = eyePos.distanceTo(optHit.get());
                if (dist < closestDist) {
                    closestDist = dist;
                    directEntity = e;
                    targetPos = optHit.get();
                }
            }
        }

        BlockPos targetBlock = BlockPos.containing(targetPos);
        float directDamage = this.getDamage(ninjaData);

        // Spawn Colossal 3D Lightning Dragon descending from the sky
        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity kirinDragon =
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.create(
                        serverLevel, targetPos.x, targetPos.y, targetPos.z,
                        com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON,
                        38, player.getYRot());
        kirinDragon.setCasterUUID(player.getUUID());
        kirinDragon.setEffectDamage(directDamage * 0.64F);
        serverLevel.addFreshEntity(kirinDragon);

        // Lightning strike
        LightningBolt lightningBolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (lightningBolt != null) {
            lightningBolt.snapTo(targetPos);
            lightningBolt.setVisualOnly(false);
            serverLevel.addFreshEntity(lightningBolt);
        }

        // Thunderous boom and electric particles (majestic, fitting, crisp audio)
        serverLevel.playSound(null, targetBlock, ShinobiSounds.KIRIN_STRIKE.get(), SoundSource.WEATHER, 3.5f, 0.85f);
        serverLevel.playSound(null, targetBlock, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 3.5f, 0.75f);
        serverLevel.playSound(null, targetBlock, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.WEATHER, 1.8f, 0.6f);
        serverLevel.playSound(null, targetBlock, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4f, 1.1f);

        com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("shinobi", "kirin_impact"),
                        targetPos, new Vec3(0, 1, 0), 1.6f, 0x66CCFF),
                player);
        com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                new com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket(1.35f, 18),
                player);

        // Consolidated electric dragon beam, impact ring, and sky-charging arc on client
        com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "kirin_storm_bolt"),
                        targetPos, eyePos.subtract(targetPos), 1.0f, 0x88DDFF),
                player);

        DamageSource kirinDamage = JutsuCombatHelper.lightningDamage(serverLevel, kirinDragon, player);

        // Direct damage if mob directly struck: getDamage(ninjaData)
        if (directEntity != null) {
            directEntity.hurtServer(serverLevel, kirinDamage,
                    com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(directDamage, directEntity));
            directEntity.setRemainingFireTicks(140);
            directEntity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3)); // Slowness IV
        }

        // Massive electric shockwave blast: 56% of direct damage in scaled radius
        double blastRadius = 6.5 + (getMasteryTier(mastery) >= 4 ? 2.0 : 0.0);
        final LivingEntity finalDirectTarget = directEntity;
        AABB blastArea = new AABB(targetPos.x - blastRadius, targetPos.y - 3.0, targetPos.z - blastRadius,
                targetPos.x + blastRadius, targetPos.y + 5.0, targetPos.z + blastRadius);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, blastArea,
                e -> e != player && e != finalDirectTarget && e.isAlive() && !ShadowCloneEntity.areAllies(player, e));

        for (LivingEntity victim : victims) {
            victim.hurtServer(serverLevel, kirinDamage,
                    com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(directDamage * 0.56f, victim));
            Vec3 knockback = victim.position().subtract(targetPos).normalize().scale(2.2);
            victim.push(knockback.x, 0.85, knockback.z);
            victim.setRemainingFireTicks(80);
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
        }
    }
}
