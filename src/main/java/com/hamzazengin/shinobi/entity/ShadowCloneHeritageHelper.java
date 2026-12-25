package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Handles owner equipment copying (with anti-dupe zero drop chance), cast-time active ability
 * snapshot inheritance, CSV ability parsing, and periodic aura effects for {@link ShadowCloneEntity}.
 */
final class ShadowCloneHeritageHelper {

    static final DustParticleOptions SAGE_CLONE_AURA_DUST = new DustParticleOptions(0xFFFFAA22, 1.15F);
    static final DustParticleOptions SUSANOO_PURPLE_DUST = new DustParticleOptions(0xFFAA44EE, 1.35F);

    private static final Identifier ARMORED_SUSANOO_KB_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "clone_armored_susanoo_kb");

    private ShadowCloneHeritageHelper() {
    }

    static void copyOwnerEquipment(ShadowCloneEntity clone, Player player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                clone.setItemSlot(slot, stack.copy());
                clone.setDropChance(slot, 0.0F); // Prevent duplication
            }
        }
    }

    static Set<String> collectActiveAbilityIds(@Nullable Player owner, @Nullable INinjaData ninjaData) {
        if (ninjaData == null && owner == null) {
            return Collections.emptySet();
        }
        ToggleAbilityData toggleData = ninjaData != null ? ninjaData.getToggleAbilityData() : null;
        HashSet<Identifier> toggleAbilities = toggleData != null ? toggleData.getAbilitiesHashSet() : null;
        boolean hasToggle = toggleAbilities != null && !toggleAbilities.isEmpty();
        boolean sharingan = ninjaData != null && ninjaData.isSharinganActive();
        boolean byakugan = ninjaData != null && ninjaData.isByakuganActive();
        boolean eightGates = ninjaData != null && ninjaData.isEightGatesActive();
        boolean eighthGate = ninjaData != null && ninjaData.isEighthGateActive();
        boolean waterWalk = ninjaData != null && ninjaData.isWaterWalkActive();
        boolean sageMode = (ninjaData != null && ninjaData.isSageModeActive())
                || (owner != null && SageModeHelper.isSageModeActive(owner));

        if (!hasToggle && !sharingan && !byakugan && !eightGates && !eighthGate && !waterWalk && !sageMode) {
            return Collections.emptySet();
        }

        Set<String> activeIds = new LinkedHashSet<>();
        if (hasToggle) {
            for (Identifier id : toggleAbilities) {
                if (id != null) {
                    activeIds.add(id.toString());
                }
            }
        }
        if (sharingan) activeIds.add(ShinobiMod.MOD_ID + ":sharingan");
        if (byakugan) activeIds.add(ShinobiMod.MOD_ID + ":byakugan");
        if (eightGates) activeIds.add(ShinobiMod.MOD_ID + ":eight_gates");
        if (eighthGate) activeIds.add(ShinobiMod.MOD_ID + ":eight_gates_death");
        if (waterWalk) activeIds.add(ShinobiMod.MOD_ID + ":water_walk");
        if (sageMode) activeIds.add(ShinobiMod.MOD_ID + ":sage_mode");
        return activeIds;
    }

    static void copyActiveAbilitiesFrom(ShadowCloneEntity clone, @Nullable Player owner, @Nullable INinjaData ninjaData) {
        if (ninjaData == null && owner == null) {
            return;
        }
        Set<String> activeIds = collectActiveAbilityIds(owner, ninjaData);

        clone.setActiveAbilitiesRaw(activeIds.isEmpty() ? "" : String.join(",", activeIds));

        if (ninjaData != null && ninjaData.getActiveHandJutsuTicks() > 0
                && ninjaData.getActiveHandJutsu() != null && !ninjaData.getActiveHandJutsu().isEmpty()) {
            clone.setActiveHandJutsu(ninjaData.getActiveHandJutsu(), ninjaData.getActiveHandJutsuTicks());
        } else {
            clone.setActiveHandJutsu("", 0);
        }

        int lifespan = Math.max(1200, clone.getMaxLifespan());
        clone.setPathfindingMalus(PathType.WATER, 0.0F);

        if (clone.hasActiveAbility("rinnegan")) {
            addOrUpgradeEffect(clone, MobEffects.SPEED, lifespan, 1);
            addOrUpgradeEffect(clone, MobEffects.RESISTANCE, lifespan, 0);
        }

        if (clone.hasActiveAbility("sharingan")) {
            int stage = ninjaData != null ? SharinganAbility.getStage(ninjaData).ordinal() + 1 : 1;
            clone.setSharinganStageRaw(stage);
            int speedAmp = stage >= 3 ? 1 : 0;
            addOrUpgradeEffect(clone, MobEffects.SPEED, lifespan, speedAmp);
            if (stage >= 3) {
                addOrUpgradeEffect(clone, MobEffects.STRENGTH, lifespan, 0);
            }
            if (stage >= 4) {
                addOrUpgradeEffect(clone, MobEffects.RESISTANCE, lifespan, 0);
            }
        } else {
            clone.setSharinganStageRaw(0);
        }

        if (clone.hasActiveAbility("sage_mode")) {
            int masteryStage = SageModeHelper.getSageStage(ninjaData);
            int activeOwnerStage = owner != null ? SageModeHelper.getActiveSageStage(owner) : 0;
            int sageStage = SageModeHelper.clampStage(Math.max(masteryStage, activeOwnerStage));
            clone.setSageModeStageRaw(sageStage);

            int speedAmp = sageStage >= 2 ? 1 : 0;
            int strengthAmp = sageStage >= 3 ? 1 : 0;
            addOrUpgradeEffect(clone, MobEffects.SPEED, lifespan, speedAmp);
            addOrUpgradeEffect(clone, MobEffects.STRENGTH, lifespan, strengthAmp);
            if (sageStage >= 2) {
                int jumpAmp = sageStage >= 3 ? 1 : 0;
                addOrUpgradeEffect(clone, MobEffects.JUMP_BOOST, lifespan, jumpAmp);
            }
            if (sageStage >= 3) {
                addOrUpgradeEffect(clone, MobEffects.REGENERATION, lifespan, 0);
                addOrUpgradeEffect(clone, MobEffects.RESISTANCE, lifespan, 0);
            }
        } else {
            clone.setSageModeStageRaw(0);
        }

        if (clone.hasActiveAbility("susanoo_ribcage")) {
            addOrUpgradeEffect(clone, MobEffects.RESISTANCE, lifespan, 1);
            addOrUpgradeEffect(clone, MobEffects.FIRE_RESISTANCE, lifespan, 0);
        }

        if (clone.hasActiveAbility("armored_susanoo")) {
            addOrUpgradeEffect(clone, MobEffects.RESISTANCE, lifespan, 2);
            addOrUpgradeEffect(clone, MobEffects.STRENGTH, lifespan, 1);
            addOrUpgradeEffect(clone, MobEffects.FIRE_RESISTANCE, lifespan, 0);
            addOrUpgradeEffect(clone, MobEffects.ABSORPTION, 120, 1);
            applyArmoredSusanooKnockbackResistance(clone);
        }

        if (clone.hasActiveAbility("byakugo_seal")) {
            addOrUpgradeEffect(clone, MobEffects.REGENERATION, lifespan, 1);
        }

        if (clone.hasActiveAbility("eight_gates_death")) {
            clone.setHachimonGateRaw(8);
            addOrUpgradeEffect(clone, MobEffects.STRENGTH, lifespan, 3);
            addOrUpgradeEffect(clone, MobEffects.SPEED, lifespan, 3);
        } else if (clone.hasActiveAbility("eight_gates")) {
            int gate = ninjaData != null ? EightGatesAbility.getStage(ninjaData).ordinal() + 1 : 1;
            clone.setHachimonGateRaw(gate);
            addOrUpgradeEffect(clone, MobEffects.STRENGTH, lifespan, Math.min(2, gate / 3));
            addOrUpgradeEffect(clone, MobEffects.SPEED, lifespan, Math.min(2, gate / 3));
        } else {
            clone.setHachimonGateRaw(0);
        }
    }

    static void addOrUpgradeEffect(ShadowCloneEntity clone, Holder<MobEffect> effect, int duration, int amplifier) {
        MobEffectInstance existing = clone.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier || existing.getDuration() < duration) {
            int finalAmp = existing != null ? Math.max(existing.getAmplifier(), amplifier) : amplifier;
            int finalDur = existing != null ? Math.max(existing.getDuration(), duration) : duration;
            clone.addEffect(new MobEffectInstance(effect, finalDur, finalAmp, false, false));
        }
    }

    static void applyArmoredSusanooKnockbackResistance(ShadowCloneEntity clone) {
        AttributeInstance kbAttr = clone.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null && kbAttr.getModifier(ARMORED_SUSANOO_KB_MODIFIER_ID) == null) {
            kbAttr.addTransientModifier(new AttributeModifier(
                    ARMORED_SUSANOO_KB_MODIFIER_ID,
                    0.8D,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    static Set<String> parseActiveAbilities(@Nullable String data) {
        if (data == null || data.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> parsed = new HashSet<>();
        int start = 0;
        int len = data.length();
        while (start < len) {
            int comma = data.indexOf(',', start);
            int end = (comma >= 0) ? comma : len;
            if (end > start) {
                String token = data.substring(start, end);
                parsed.add(token);
                int colon = token.indexOf(':');
                if (colon >= 0 && colon + 1 < token.length()) {
                    parsed.add(token.substring(colon + 1));
                }
            }
            start = end + 1;
        }
        return parsed;
    }

    static void applyPeriodicAbilityEffects(ShadowCloneEntity clone, ServerLevel serverLevel) {
        if (clone.hasActiveAbility("byakugan")) {
            AABB field = clone.getBoundingBox().inflate(24.0D);
            List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                    e -> e != clone && e.isAlive() && !ShadowCloneEntity.areAllies(clone, e));
            for (LivingEntity entity : nearby) {
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false, false));
            }
        }
        int sharinganStage = clone.getSharinganStage();
        if (clone.hasActiveAbility("sharingan") && sharinganStage > 0) {
            double radius = 6.0D + Math.max(0, sharinganStage - 1) * 2.0D;
            int slowAmp = sharinganStage >= 3 ? 1 : 0;
            boolean applyWeakness = sharinganStage >= 2;
            AABB field = clone.getBoundingBox().inflate(radius);
            List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                    e -> e != clone && e.isAlive() && !ShadowCloneEntity.areAllies(clone, e));
            for (LivingEntity enemy : enemies) {
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, slowAmp, false, false));
                if (applyWeakness) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
                }
            }
        }
        if (clone.hasActiveAbility("sage_mode")) {
            int sageStage = Math.max(1, clone.getSageModeStage());
            double sensingRadius = SageModeHelper.getSageSensoryRadius(sageStage);
            double maxDistSq = sensingRadius * sensingRadius;
            AABB senseBox = clone.getBoundingBox().inflate(sensingRadius);
            List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, senseBox,
                    e -> e != clone && e.isAlive() && !e.isSpectator()
                            && !ShadowCloneEntity.areAllies(clone, e)
                            && clone.distanceToSqr(e) <= maxDistSq);
            for (LivingEntity entity : nearby) {
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false, false));
            }
            serverLevel.sendParticles(SAGE_CLONE_AURA_DUST,
                    clone.getX(), clone.getY() + 0.95D, clone.getZ(),
                    5, 0.35D, 0.45D, 0.35D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        if (clone.hasActiveAbility("armored_susanoo")) {
            MobEffectInstance existingAbs = clone.getEffect(MobEffects.ABSORPTION);
            if (existingAbs == null || existingAbs.getAmplifier() < 1 || clone.tickCount % 100 == 0) {
                clone.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, false, false));
            }
            AABB auraBox = clone.getBoundingBox().inflate(3.2D);
            List<LivingEntity> nearbyHostiles = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e.isAlive() && e != clone && !ShadowCloneEntity.areAllies(clone, e));
            for (LivingEntity target : nearbyHostiles) {
                Vec3 delta = target.position().subtract(clone.position());
                Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    Vec3 push = horiz.normalize().scale(0.55D);
                    target.push(push.x, 0.18D, push.z);
                    target.needsSync = true;
                }
            }
            serverLevel.sendParticles(SUSANOO_PURPLE_DUST,
                    clone.getX(), clone.getY() + 1.05D, clone.getZ(),
                    5, 0.65D, 0.75D, 0.65D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        } else if (clone.hasActiveAbility("susanoo_ribcage")) {
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    clone.getX() + (clone.getRandom().nextDouble() - 0.5) * 1.5,
                    clone.getY() + 0.15,
                    clone.getZ() + (clone.getRandom().nextDouble() - 0.5) * 1.5,
                    1, 0, 0.02, 0, 0.01,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            AABB auraBox = clone.getBoundingBox().inflate(3.0D);
            List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e != clone && e.isAlive() && !ShadowCloneEntity.areAllies(clone, e));
            for (LivingEntity enemy : enemies) {
                Vec3 delta = enemy.position().subtract(clone.position());
                Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    Vec3 push = horiz.normalize().scale(1.2D);
                    enemy.push(push.x, 0.45D, push.z);
                    enemy.needsSync = true;
                }
                enemy.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(clone),
                        ShadowCloneEntity.RIBCAGE_SUSANOO_AURA_DAMAGE);
            }
        }
        if (clone.hasActiveAbility("byakugo_seal") && clone.getHealth() < clone.getMaxHealth()) {
            clone.heal(1.5F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    clone.getX(), clone.getY() + 1.0D, clone.getZ(),
                    4, 0.35D, 0.5D, 0.35D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }
}
