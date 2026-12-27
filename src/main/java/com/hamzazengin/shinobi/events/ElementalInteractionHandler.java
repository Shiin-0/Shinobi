package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.combat.ElementalComboType;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.EarthBulletEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.MudWallEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.network.s2c.ClientElementalComboPacket;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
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

    private static final Identifier CHIDORI_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chidori");
    private static final Identifier MUD_WALL_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "mud_wall");
    private static final Identifier FIREBALL_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");
    private static final Identifier WATER_BULLET_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_bullet");
    private static final Identifier EARTH_BULLET_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "earth_dragon_bullet");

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
            onElementalComboTriggered(serverLevel, attacker, ElementalComboType.ELECTROCUTION,
                    CHIDORI_ID, target.position(), true);
        }

        // 2. EARTH + LIGHTNING (Grounding via MudWallEntity)
        Vec3 sourcePos = event.getSource().getSourcePosition();
        if (sourcePos != null && isShieldedByMudWall(serverLevel, sourcePos, target)) {
            amount *= ShinobiConfig.earthLightningDamageMultiplier;
            ServerPlayer defender = target instanceof ServerPlayer sp ? sp : null;
            onElementalComboTriggered(serverLevel, defender, ElementalComboType.GROUNDING,
                    MUD_WALL_ID, target.position(), defender != null);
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
        ServerPlayer fireballOwner = fireball.getOwner() instanceof ServerPlayer sp ? sp : null;
        for (JutsuVisualEffectEntity ash : ashClouds) {
            Vec3 ashPos = ash.position();
            ash.detonateAshCloud(serverLevel);
            boolean hitLiving = !serverLevel.getEntitiesOfClass(LivingEntity.class,
                    new AABB(ashPos, ashPos).inflate(4.0D),
                    e -> e.isAlive() && e != fireballOwner).isEmpty();
            onElementalComboTriggered(serverLevel, fireballOwner, ElementalComboType.ASH_DETONATION,
                    FIREBALL_ID, ashPos, hitLiving);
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
        if (fireball.level() instanceof ServerLevel serverLevel) {
            triggerComboShockwave(serverLevel, fireball.position(), 0xFF6622);
            onElementalComboTriggered(serverLevel, owner, ElementalComboType.FLAME_TEMPEST,
                    FIREBALL_ID, fireball.position(), false);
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
        if (earthBullet.level() instanceof ServerLevel serverLevel) {
            triggerComboShockwave(serverLevel, earthBullet.position(), 0xFF4500);
            onElementalComboTriggered(serverLevel, owner, ElementalComboType.MOLTEN_IMPACT,
                    EARTH_BULLET_ID, earthBullet.position(), false);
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
        boolean blindedAny = false;
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, cloudBox, LivingEntity::isAlive)) {
            living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, true));
            if (living != fireOwner && living != waterOwner) {
                blindedAny = true;
            }
        }

        if (fireOwner != null) {
            onElementalComboTriggered(level, fireOwner, ElementalComboType.STEAM_BURST,
                    FIREBALL_ID, mid, blindedAny);
        }
        if (waterOwner != null && waterOwner != fireOwner) {
            onElementalComboTriggered(level, waterOwner, ElementalComboType.STEAM_BURST,
                    WATER_BULLET_ID, mid, blindedAny);
        }
        if (fireOwner == null && waterOwner == null) {
            playComboFeedbackEffects(level, ElementalComboType.STEAM_BURST, mid);
        }
        return true;
    }

    private static void triggerWindWaterMistWave(ServerLevel level, WaterBulletEntity waterBullet) {
        Vec3 center = waterBullet.position();
        var owner = waterBullet.getOwner();
        AABB waveBox = new AABB(center, center).inflate(5.0D);
        boolean hitEnemy = false;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, waveBox, LivingEntity::isAlive)) {
            if (target == owner || (owner != null && ShadowCloneEntity.areAllies(owner, target))) {
                continue;
            }
            hitEnemy = true;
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
        triggerComboShockwave(level, center, 0x33AAFF);
        onElementalComboTriggered(level, sp, ElementalComboType.GALE_SURGE,
                WATER_BULLET_ID, center, hitEnemy);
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
        boolean hitEnemy = false;
        for (LivingEntity target : candidates) {
            if (target == owner || (owner != null && ShadowCloneEntity.areAllies(owner, target))) {
                continue;
            }
            hitEnemy = true;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()),
                center.x, center.y + 0.3D, center.z, 24, 1.1D, 0.35D, 1.1D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        ServerPlayer sp = owner instanceof ServerPlayer player ? player : null;
        onElementalComboTriggered(level, sp, ElementalComboType.MUD_QUAGMIRE,
                EARTH_BULLET_ID, center, hitEnemy);
    }

    /**
     * Unified server entry point for all 8 elemental synergy combos:
     * triggers advancement &amp; mission progress, grants anti-farm protected XP/mastery,
     * plays layered combo feedback particles/sounds, and sends {@link ClientElementalComboPacket}.
     */
    private static void onElementalComboTriggered(ServerLevel level,
                                                  @Nullable ServerPlayer actor,
                                                  ElementalComboType type,
                                                  @Nullable Identifier triggeringJutsuId,
                                                  Vec3 effectPos,
                                                  boolean hitHostileOrEnemy) {
        boolean bonusXpAwarded = false;
        int masteryGain = 0;

        if (actor != null) {
            ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                    .trigger(actor, NinjaProgressTrigger.Action.ELEMENTAL_COMBO, type.id());
            advanceElementalComboMission(actor);

            ElementalComboRewards.RewardResult reward = ElementalComboRewards.tryGrantReward(
                    actor.getUUID(), type, level.getGameTime(), hitHostileOrEnemy, triggeringJutsuId);
            if (reward.awarded()) {
                NinjaData data = actor.getData(NinjaCapabilityHandler.NINJA_DATA);
                if (reward.chakraXp() > 0.0F) {
                    data.addChakraExp(reward.chakraXp());
                    bonusXpAwarded = true;
                }
                if (reward.masteryGain() > 0 && triggeringJutsuId != null
                        && data.getUnlockedAbilities().contains(triggeringJutsuId)) {
                    ElementalComboRewards.applyMasteryBonus(data.getJutsuMasteryMap(), triggeringJutsuId, reward.masteryGain());
                    masteryGain = reward.masteryGain();
                }
            }

            PacketHandler.sendToPlayer(new ClientElementalComboPacket(type.id(), bonusXpAwarded, masteryGain), actor);
        }

        playComboFeedbackEffects(level, type, effectPos);
    }

    private static void playComboFeedbackEffects(ServerLevel level, ElementalComboType type, Vec3 pos) {
        ParticleOptions primaryParticle;
        SoundEvent primarySound;
        float primaryPitch;
        SoundEvent accentSound;
        float accentPitch;
        int count = 14;

        switch (type) {
            case ELECTROCUTION -> {
                primaryParticle = ParticleTypes.ELECTRIC_SPARK;
                primarySound = SoundEvents.LIGHTNING_BOLT_THUNDER;
                primaryPitch = 1.8F;
                accentSound = SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
                accentPitch = 1.35F;
            }
            case GROUNDING -> {
                primaryParticle = ParticleTypes.CRIT;
                primarySound = SoundEvents.ANVIL_LAND;
                primaryPitch = 1.4F;
                accentSound = SoundEvents.GRAVEL_BREAK;
                accentPitch = 0.85F;
                count = 10;
            }
            case FLAME_TEMPEST -> {
                primaryParticle = ParticleTypes.FLAME;
                primarySound = SoundEvents.FIRECHARGE_USE;
                primaryPitch = 1.15F;
                accentSound = SoundEvents.ELYTRA_FLYING;
                accentPitch = 1.4F;
                count = 16;
            }
            case MOLTEN_IMPACT -> {
                primaryParticle = ParticleTypes.LAVA;
                primarySound = SoundEvents.BLAZE_SHOOT;
                primaryPitch = 0.9F;
                accentSound = SoundEvents.GENERIC_EXPLODE.value();
                accentPitch = 1.35F;
                count = 12;
            }
            case STEAM_BURST -> {
                primaryParticle = ParticleTypes.CLOUD;
                primarySound = SoundEvents.FIRE_EXTINGUISH;
                primaryPitch = 0.9F;
                accentSound = SoundEvents.BREEZE_IDLE_AIR;
                accentPitch = 1.1F;
                count = 18;
            }
            case GALE_SURGE -> {
                primaryParticle = ParticleTypes.SPLASH;
                primarySound = SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
                primaryPitch = 1.1F;
                accentSound = SoundEvents.BREEZE_SHOOT;
                accentPitch = 1.0F;
                count = 16;
            }
            case MUD_QUAGMIRE -> {
                primaryParticle = ParticleTypes.COMPOSTER;
                primarySound = SoundEvents.MUD_BREAK;
                primaryPitch = 0.85F;
                accentSound = SoundEvents.SLIME_SQUISH;
                accentPitch = 0.75F;
                count = 10;
            }
            case ASH_DETONATION -> {
                primaryParticle = ParticleTypes.LARGE_SMOKE;
                primarySound = SoundEvents.GENERIC_EXPLODE.value();
                primaryPitch = 1.05F;
                accentSound = SoundEvents.FIRECHARGE_USE;
                accentPitch = 0.8F;
                count = 18;
            }
            default -> {
                return;
            }
        }

        level.sendParticles(primaryParticle,
                pos.x, pos.y + 0.5D, pos.z,
                count, 0.75D, 0.45D, 0.75D, 0.06D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        level.playSound(null, pos.x, pos.y, pos.z, primarySound, SoundSource.PLAYERS, 0.85F, primaryPitch);
        level.playSound(null, pos.x, pos.y, pos.z, accentSound, SoundSource.PLAYERS, 0.55F, accentPitch);
    }

    private static void advanceElementalComboMission(ServerPlayer player) {
        if (player == null) {
            return;
        }
        var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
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
