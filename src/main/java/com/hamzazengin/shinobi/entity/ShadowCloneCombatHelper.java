package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Handles melee damage bonuses, post-hit Byakugan/Sage/Susanoo effects, incoming Dojutsu/Susanoo
 * defense, and pure damage multiplier calculations for {@link ShadowCloneEntity}.
 */
final class ShadowCloneCombatHelper {

    static final Identifier CLONE_BONUS_DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "clone_bonus_melee_damage");

    private ShadowCloneCombatHelper() {
    }

    static float computeIncomingCloneDamage(float amount, boolean hasRibcage, boolean hasArmoredSusanoo) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        if (hasArmoredSusanoo) {
            return amount * 0.40F;
        }
        if (hasRibcage) {
            return amount * 0.60F;
        }
        return amount;
    }

    static float computeCloneMeleeDamageMultiplier(int sageStage, boolean hasArmoredSusanoo) {
        float sageMultiplier = sageStage > 0 ? SageModeHelper.getSageDamageMultiplier(sageStage) : 1.0F;
        float susanooMultiplier = hasArmoredSusanoo ? ShadowCloneEntity.ARMORED_SUSANOO_MELEE_MULTIPLIER : 1.0F;
        return sageMultiplier * susanooMultiplier;
    }

    static float computeCloneJutsuDamageMultiplier(int sageStage, boolean hasRinnegan) {
        float sageMultiplier = sageStage > 0 ? SageModeHelper.getSageDamageMultiplier(sageStage) : 1.0F;
        float rinneganMultiplier = hasRinnegan ? ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER : 1.0F;
        return sageMultiplier * rinneganMultiplier;
    }

    @Nullable
    static AttributeModifier applyTransientMeleeBonus(ShadowCloneEntity clone, @Nullable AttributeInstance attackAttr,
                                                      Entity target, int sageStage, boolean hasArmoredSusanoo) {
        boolean applyBonus = target instanceof LivingEntity living && !ShadowCloneEntity.areAllies(clone, living)
                && (sageStage > 0 || hasArmoredSusanoo);
        if (!applyBonus || attackAttr == null) {
            return null;
        }
        attackAttr.removeModifier(CLONE_BONUS_DAMAGE_MODIFIER_ID);
        float baseDamage = (float) attackAttr.getValue();
        float multiplier = computeCloneMeleeDamageMultiplier(sageStage, hasArmoredSusanoo);
        float bonusDamage = Math.max(0.0F, baseDamage * (multiplier - 1.0F));
        if (hasArmoredSusanoo) {
            bonusDamage += ShadowCloneEntity.ARMORED_SUSANOO_CLEAVE_DAMAGE;
        }
        if (bonusDamage <= 0.0F) {
            return null;
        }
        AttributeModifier bonusModifier = new AttributeModifier(
                CLONE_BONUS_DAMAGE_MODIFIER_ID,
                bonusDamage,
                AttributeModifier.Operation.ADD_VALUE
        );
        attackAttr.addTransientModifier(bonusModifier);
        return bonusModifier;
    }

    static void applyMeleePostHitEffects(ShadowCloneEntity clone, ServerLevel serverLevel, LivingEntity livingTarget,
                                         int sageStage, boolean hasArmoredSusanoo) {
        if (clone.hasActiveAbility("byakugan")) {
            serverLevel.playSound(null, livingTarget.getX(), livingTarget.getY(), livingTarget.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9F, 1.4F);
            serverLevel.playSound(null, livingTarget.getX(), livingTarget.getY(), livingTarget.getZ(),
                    SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.8F);
            serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT,
                    livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                    8, 0.2D, 0.2D, 0.2D, 0.1D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                    6, 0.2D, 0.2D, 0.2D, 0.05D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            livingTarget.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
            livingTarget.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, false, false));
            if (livingTarget instanceof Player targetPlayer) {
                targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA)
                        .lockChakraRegen(ByakuganAbility.CHAKRA_LOCK_TICKS);
            }
        }

        if (sageStage > 0 || hasArmoredSusanoo) {
            Vec3 delta = livingTarget.position().subtract(clone.position());
            Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
            Vec3 dir;
            if (horiz.lengthSqr() > 1.0E-4D) {
                dir = horiz.normalize();
            } else {
                Vec3 look = clone.getLookAngle();
                Vec3 lookHoriz = new Vec3(look.x, 0.0D, look.z);
                dir = lookHoriz.lengthSqr() > 1.0E-4D ? lookHoriz.normalize() : Vec3.ZERO;
            }

            if (sageStage > 0 && livingTarget.isAlive()) {
                double kbHoriz = 0.35D + 0.15D * sageStage;
                double kbVert = 0.15D + 0.05D * sageStage;
                livingTarget.push(dir.x * kbHoriz, kbVert, dir.z * kbHoriz);
                livingTarget.needsSync = true;
                serverLevel.sendParticles(ShadowCloneHeritageHelper.SAGE_CLONE_AURA_DUST,
                        livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                        8, 0.35D, 0.35D, 0.35D, 0.03D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }

            if (hasArmoredSusanoo) {
                if (livingTarget.isAlive()) {
                    livingTarget.push(dir.x * 0.90D, 0.32D, dir.z * 0.90D);
                    livingTarget.needsSync = true;
                }
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                        2, 0.4D, 0.3D, 0.4D, 0.0D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.sendParticles(ShadowCloneHeritageHelper.SUSANOO_PURPLE_DUST,
                        livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                        10, 0.45D, 0.45D, 0.45D, 0.03D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        }
    }

    /**
     * Evaluates incoming Preta Path and Sharingan defenses.
     * Returns {@code -1.0F} if the attack was completely dodged/canceled, otherwise the adjusted damage.
     */
    static float resolveDojutsuIncomingDefense(ShadowCloneEntity clone, ServerLevel serverLevel,
                                               DamageSource source, float amount) {
        long gameTime = serverLevel.getGameTime();
        Entity directEntity = source.getDirectEntity();
        boolean isProjectile = directEntity instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE);

        if (clone.hasActiveAbility("rinnegan") && isProjectile && gameTime >= clone.getPretaCooldownUntilTick()) {
            clone.setPretaCooldownUntilTick(gameTime + RinneganAbility.PRETA_COOLDOWN_TICKS);
            amount = RinneganAbility.computePretaReducedDamage(amount);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, clone.getX(), clone.getY() + 1.0D, clone.getZ(),
                    12, 0.4D, 0.5D, 0.4D, 0.05D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, clone.getX(), clone.getY(), clone.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
        } else if (clone.hasActiveAbility("sharingan")) {
            SharinganAbility.SharinganStage[] stages = SharinganAbility.SharinganStage.values();
            int stageIdx = Math.max(0, Math.min(stages.length - 1, clone.getSharinganStage() - 1));
            var stage = stages[stageIdx];
            if (isProjectile
                    && gameTime >= clone.getSharinganDodgeCooldownUntilTick()
                    && clone.getRandom().nextFloat() < SharinganAbility.getDodgeChanceForStage(stage)) {
                clone.setSharinganDodgeCooldownUntilTick(gameTime + SharinganAbility.SHARINGAN_DODGE_COOLDOWN_TICKS);
                return -1.0F;
            }
            if (directEntity instanceof LivingEntity meleeAttacker && meleeAttacker != clone
                    && !ShadowCloneEntity.areAllies(clone, meleeAttacker)
                    && SharinganAbility.supportsGenjutsuCounter(stage)
                    && gameTime >= clone.getSharinganGenjutsuCooldownUntilTick()) {
                clone.setSharinganGenjutsuCooldownUntilTick(
                        gameTime + SharinganAbility.SHARINGAN_GENJUTSU_COOLDOWN_TICKS);
                meleeAttacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
                meleeAttacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
            }
        }
        return amount;
    }

    static void applySusanooRecoil(ShadowCloneEntity clone, DamageSource source, boolean hasArmoredSusanoo) {
        Entity directEntity = source.getDirectEntity();
        if (directEntity instanceof LivingEntity livingAttacker
                && livingAttacker.isAlive()
                && !ShadowCloneEntity.areAllies(clone, livingAttacker)
                && clone.distanceToSqr(livingAttacker) <= 16.0D) {
            Vec3 delta = livingAttacker.position().subtract(clone.position());
            Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
            if (horiz.lengthSqr() > 1.0E-4D) {
                double recoil = hasArmoredSusanoo ? 0.65D : 0.45D;
                Vec3 push = horiz.normalize().scale(recoil);
                livingAttacker.push(push.x, 0.18D, push.z);
                livingAttacker.needsSync = true;
            }
        }
    }
}
