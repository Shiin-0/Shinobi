package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.EarthBulletEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.MudWallEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Event-driven elemental synergy handler using ChakraElement rules without per-tick area scanning:
 * <ul>
 *   <li><b>WATER + LIGHTNING (Conductivity):</b> Wet targets or targets near WaterBullet take
 *       {@code ×1.25} lightning damage (config {@code waterLightningDamageMultiplier}) and Slowness II.</li>
 *   <li><b>WIND + FIRE (Fanning):</b> FireballJutsuEntity boosted by Wind Shockwave gains
 *       {@code ×1.35} speed and {@code ×1.35} explosion radius (config {@code windFire*Multiplier}).</li>
 *   <li><b>EARTH + LIGHTNING (Grounding):</b> Targets shielded behind MudWallEntity take
 *       {@code ×0.85} lightning damage (-15%, config {@code earthLightningDamageMultiplier}).</li>
 *   <li><b>FIRE + EARTH (Molten):</b> EarthBullet passing near Fireball gains {@code ×1.35} damage (+35%).</li>
 *   <li><b>FIRE + WATER (Steam Clash):</b> Mid-air Fireball vs WaterBullet clash creates a 4s steam cloud.</li>
 *   <li><b>WIND + WATER (Mist Wave):</b> WaterBullet boosted by Wind Shockwave pushes and slows nearby enemies.</li>
 *   <li><b>EARTH + WATER (Mud Trap):</b> EarthBullet hitting wet targets/water creates a 3s mud slowness trap.</li>
 *   <li><b>FIRE + ASH CLOUD (Detonation):</b> Fireball hitting a {@code TYPE_ASH_CLOUD} effect detonates it.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ElementalInteractionHandler {

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING)) {
            return;
        }

        float amount = event.getAmount();

        // 1. WATER + LIGHTNING (Conductivity)
        if (isWetOrNearWaterBullet(serverLevel, target)) {
            amount *= ShinobiConfig.waterLightningDamageMultiplier;
            if (ShinobiConfig.waterLightningSlownessTicks > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ShinobiConfig.waterLightningSlownessTicks, 1));
            }
            ServerPlayer attacker = event.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;
            if (attacker != null) {
                ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(attacker, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "water_lightning");
                advanceElementalComboMission(attacker);
            }
            notifyComboFeedback(serverLevel, attacker, target.position(),
                    "shinobi.combo.water_lightning", ChatFormatting.AQUA, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.8F);
        }

        // 2. EARTH + LIGHTNING (Grounding via MudWallEntity)
        Vec3 sourcePos = event.getSource().getSourcePosition();
        if (sourcePos != null && isShieldedByMudWall(serverLevel, sourcePos, target)) {
            amount *= ShinobiConfig.earthLightningDamageMultiplier;
            ServerPlayer defender = target instanceof ServerPlayer sp ? sp : null;
            if (defender != null) {
                ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(defender, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "earth_lightning");
                advanceElementalComboMission(defender);
            }
            notifyComboFeedback(serverLevel, defender, target.position(),
                    "shinobi.combo.earth_lightning", ChatFormatting.GOLD, SoundEvents.ANVIL_LAND, 1.4F);
        }

        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide()
                || !(event.getProjectile().level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (event.getProjectile() instanceof WaterBulletEntity waterBullet) {
            AABB checkBox = waterBullet.getBoundingBox().inflate(3.0D);
            List<JutsuVisualEffectEntity> windEffects = serverLevel.getEntitiesOfClass(
                    JutsuVisualEffectEntity.class,
                    checkBox,
                    e -> e.isAlive() && e.getVisualType() == JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE
            );
            if (!windEffects.isEmpty()) {
                triggerWindWaterMistWave(serverLevel, waterBullet);
            }
            return;
        }

        if (event.getProjectile() instanceof EarthBulletEntity earthBullet) {
            triggerEarthWaterMudTrap(serverLevel, earthBullet);
            return;
        }

        if (!(event.getProjectile() instanceof FireballJutsuEntity fireball)) {
            return;
        }
        AABB checkBox = fireball.getBoundingBox().inflate(2.5D);
        List<JutsuVisualEffectEntity> ashClouds = serverLevel.getEntitiesOfClass(
                JutsuVisualEffectEntity.class,
                checkBox.inflate(1.5D),
                e -> e.isAlive() && e.getVisualType() == JutsuVisualEffectEntity.TYPE_ASH_CLOUD
        );
        for (JutsuVisualEffectEntity ash : ashClouds) {
            ash.detonateAshCloud(serverLevel);
        }
        if (fireball.isWindBoosted()) {
            return;
        }
        List<JutsuVisualEffectEntity> windEffects = serverLevel.getEntitiesOfClass(
                JutsuVisualEffectEntity.class,
                checkBox,
                e -> e.isAlive() && e.getVisualType() == JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE
        );
        if (!windEffects.isEmpty()) {
            boostFireballWithWind(fireball);
        }
    }

    /**
     * Applies Wind + Fire synergy (ChakraElement.WIND fanning ChakraElement.FIRE) to a FireballJutsuEntity once.
     */
    public static void boostFireballWithWind(FireballJutsuEntity fireball) {
        if (fireball == null || fireball.isWindBoosted() || fireball.getElement() != ChakraElement.FIRE) {
            return;
        }
        fireball.markWindBoosted();
        fireball.setDeltaMovement(fireball.getDeltaMovement().scale(ShinobiConfig.windFireSpeedMultiplier));
        fireball.explosionPower *= ShinobiConfig.windFireRadiusMultiplier;
        fireball.needsSync = true;
        ServerPlayer owner = fireball.getOwner() instanceof ServerPlayer sp ? sp : null;
        if (owner != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(owner, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "wind_fire");
            advanceElementalComboMission(owner);
        }
        if (fireball.level() instanceof ServerLevel serverLevel) {
            triggerComboShockwave(serverLevel, fireball.position(), 0xFF6622);
            notifyComboFeedback(serverLevel, owner, fireball.position(),
                    "shinobi.combo.wind_fire", ChatFormatting.GOLD, SoundEvents.FIRECHARGE_USE, 1.15F);
        }
    }

    /**
     * Applies Fire + Earth Molten synergy to an EarthBulletEntity passing near a FireballJutsuEntity.
     */
    public static void igniteEarthWithFire(EarthBulletEntity earthBullet, FireballJutsuEntity fireball) {
        if (earthBullet == null || fireball == null || earthBullet.isMolten()) {
            return;
        }
        earthBullet.setMolten(true);
        earthBullet.setDamage(earthBullet.getDamage() * 1.35F);
        ServerPlayer owner = earthBullet.getOwner() instanceof ServerPlayer sp ? sp : null;
        if (owner != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(owner, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "fire_earth");
            advanceElementalComboMission(owner);
        }
        if (earthBullet.level() instanceof ServerLevel serverLevel) {
            triggerComboShockwave(serverLevel, earthBullet.position(), 0xFF4500);
            notifyComboFeedback(serverLevel, owner, earthBullet.position(),
                    "shinobi.combo.fire_earth", ChatFormatting.RED, SoundEvents.BLAZE_SHOOT, 0.9F);
        }
    }

    /**
     * Resolves mid-air Fireball + WaterBullet collision (Projectile Clash) into a 4s blinding steam cloud.
     */
    public static boolean tryFireWaterClash(ServerLevel level, FireballJutsuEntity fireball, WaterBulletEntity waterBullet) {
        if (level == null || fireball == null || waterBullet == null
                || !fireball.isAlive() || !waterBullet.isAlive() || fireball.isImpacted()) {
            return false;
        }
        Vec3 mid = fireball.position().add(waterBullet.position()).scale(0.5D);
        ServerPlayer fireOwner = fireball.getOwner() instanceof ServerPlayer sp ? sp : null;
        ServerPlayer waterOwner = waterBullet.getOwner() instanceof ServerPlayer sp ? sp : null;

        fireball.discard();
        waterBullet.discard();

        ClientJutsuEffectPacket steamPacket = new ClientJutsuEffectPacket(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "steam_clash"),
                mid, new Vec3(0.0, 1.0, 0.0), 1.5F, 0xDDDDDD);
        ClientCameraShakePacket shakePacket = new ClientCameraShakePacket(0.55F, 8, mid, 16.0F);
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(mid) <= 256.0D) {
                PacketDistributor.sendToPlayer(player, steamPacket);
                PacketDistributor.sendToPlayer(player, shakePacket);
            }
        }

        AABB cloudBox = new AABB(mid, mid).inflate(4.5D);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, cloudBox, LivingEntity::isAlive)) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, true));
        }

        if (fireOwner != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(fireOwner, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "fire_water_clash");
            advanceElementalComboMission(fireOwner);
            fireOwner.sendOverlayMessage(Component.translatable("shinobi.combo.fire_water_clash")
                    .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        }
        if (waterOwner != null && waterOwner != fireOwner) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(waterOwner, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "fire_water_clash");
            advanceElementalComboMission(waterOwner);
            waterOwner.sendOverlayMessage(Component.translatable("shinobi.combo.fire_water_clash")
                    .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        }
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.9F);
        return true;
    }

    private static void triggerWindWaterMistWave(ServerLevel level, WaterBulletEntity waterBullet) {
        Vec3 center = waterBullet.position();
        var owner = waterBullet.getOwner();
        AABB waveBox = new AABB(center, center).inflate(5.0D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, waveBox, LivingEntity::isAlive)) {
            if (target == owner || (owner != null && ShadowCloneEntity.areAllies(owner, target))) {
                continue;
            }
            Vec3 push = target.position().subtract(center);
            Vec3 horiz = new Vec3(push.x, 0.0D, push.z);
            if (horiz.lengthSqr() > 1.0E-4D) {
                Vec3 scaled = horiz.normalize().scale(0.75D);
                target.push(scaled.x, 0.25D, scaled.z);
                target.needsSync = true;
            }
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0));
        }
        ServerPlayer sp = owner instanceof ServerPlayer player ? player : null;
        if (sp != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(sp, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "wind_water");
            advanceElementalComboMission(sp);
        }
        triggerComboShockwave(level, center, 0x33AAFF);
        notifyComboFeedback(level, sp, center,
                "shinobi.combo.wind_water", ChatFormatting.AQUA, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.1F);
    }

    private static void triggerEarthWaterMudTrap(ServerLevel level, EarthBulletEntity earthBullet) {
        Vec3 center = earthBullet.position();
        BlockPos pos = BlockPos.containing(center);
        boolean nearWaterBlock = level.getFluidState(pos).is(FluidTags.WATER)
                || level.getFluidState(pos.below()).is(FluidTags.WATER);
        AABB box = new AABB(center, center).inflate(3.5D);
        var owner = earthBullet.getOwner();
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);
        boolean hasWetTarget = nearWaterBlock;
        if (!hasWetTarget) {
            for (LivingEntity e : candidates) {
                if (isWetOrNearWaterBullet(level, e)) {
                    hasWetTarget = true;
                    break;
                }
            }
        }
        if (!hasWetTarget) {
            return;
        }
        for (LivingEntity target : candidates) {
            if (target == owner || (owner != null && ShadowCloneEntity.areAllies(owner, target))) {
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()),
                center.x, center.y + 0.3D, center.z, 24, 1.1D, 0.35D, 1.1D, 0.08D,
                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        ServerPlayer sp = owner instanceof ServerPlayer player ? player : null;
        if (sp != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(sp, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, "earth_water");
            advanceElementalComboMission(sp);
        }
        notifyComboFeedback(level, sp, center,
                "shinobi.combo.earth_water", ChatFormatting.DARK_GREEN, SoundEvents.MUD_BREAK, 0.85F);
    }

    private static void notifyComboFeedback(ServerLevel level, @Nullable ServerPlayer player, Vec3 pos,
                                            String langKey, ChatFormatting color, SoundEvent sound, float pitch) {
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(langKey).withStyle(color, ChatFormatting.BOLD));
        }
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, 0.9F, pitch);
    }

    private static void advanceElementalComboMission(ServerPlayer player) {
        if (player == null) {
            return;
        }
        var data = player.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA);
        var active = com.hamzazengin.shinobi.capabilities.MissionDataManager.get(data.getActiveMissionId());
        if (active != null
                && active.targetType() == com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.ELEMENTAL_COMBO
                && com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.fromString(data.getMissionStatus())
                        == com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.IN_PROGRESS) {
            if (data.incrementMissionProgress(1)) {
                player.sendSystemMessage(Component.translatable(
                        "naruto.mission.completed", active.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateMissionProgress(player, active.id(), 1);
        }
    }

    private static void triggerComboShockwave(ServerLevel level, Vec3 pos, int colorHex) {
        final float maxRadius = 16.0f;
        final double maxRadiusSq = maxRadius * maxRadius;
        ClientCameraShakePacket shakePacket = new ClientCameraShakePacket(0.75f, 10, pos, maxRadius);
        ClientJutsuEffectPacket burstPacket = new ClientJutsuEffectPacket(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "elemental_burst"),
                pos,
                new Vec3(0.0, 1.0, 0.0),
                1.5f,
                colorHex
        );
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(pos) <= maxRadiusSq) {
                PacketDistributor.sendToPlayer(player, shakePacket);
                PacketDistributor.sendToPlayer(player, burstPacket);
            }
        }
    }

    private static boolean isWetOrNearWaterBullet(ServerLevel level, LivingEntity target) {
        if (target.isInWaterOrRain()) {
            return true;
        }
        AABB checkBox = target.getBoundingBox().inflate(2.5D);
        if (!level.getEntitiesOfClass(WaterBulletEntity.class, checkBox, WaterBulletEntity::isAlive).isEmpty()) {
            return true;
        }
        return !level.getEntitiesOfClass(JutsuVisualEffectEntity.class, checkBox.inflate(1.0D),
                e -> e.isAlive() && (e.getVisualType() == JutsuVisualEffectEntity.TYPE_WATER_WALL
                        || e.getVisualType() == JutsuVisualEffectEntity.TYPE_WATER_VORTEX)).isEmpty();
    }

    private static boolean isShieldedByMudWall(ServerLevel level, Vec3 sourcePos, LivingEntity target) {
        Vec3 targetPos = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        AABB sweepBox = new AABB(sourcePos, targetPos).inflate(1.5D);
        List<MudWallEntity> walls = level.getEntitiesOfClass(MudWallEntity.class, sweepBox, MudWallEntity::isAlive);
        for (MudWallEntity wall : walls) {
            if (wall.getPhysicalBarrierBox().inflate(0.5D).clip(sourcePos, targetPos).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
