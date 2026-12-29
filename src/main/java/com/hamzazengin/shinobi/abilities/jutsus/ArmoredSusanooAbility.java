package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Armored Susanoo (Kanseitai Susanoo: Yoroi)
 * Kage Ultimate Uchiha Toggle Technique: Manifests the towering samurai Susanoo armor
 * with Resistance II, Absorption I, hostile knockback aura, periodic chakra light pulses,
 * and an initial devastating forward Susanoo energy slash wave on activation.
 */
public class ArmoredSusanooAbility extends Ability implements Ability.Toggled, Ability.HandleEnded, Ability.Cooldown {

    public static final int TYPE_SUSANOO_SLASH = 20;
    public static final Identifier SUSANOO_RIBCAGE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage");

    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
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
        return List.of(SUSANOO_RIBCAGE_ID);
    }

    @Override
    public int getRequiredMastery() {
        return 150;
    }

    @Override
    public float getDefaultChakraCost() {
        return 140.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 25 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 42.0f;
    }

    public float getInitialChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(25.0f, getChakraCost() * getChakraCostMultiplier(mastery));
    }

    public float getSustainedChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float baseDrain = getExtraParam("drain_per_tick", 1.35f);
        return Math.max(0.45f, baseDrain * getChakraCostMultiplier(mastery));
    }

    @Override
    public float getActivationChakraRequirement(@Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) return false;
        if (ninjaData == null) return false;
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("uchiha"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Uchiha").withStyle(ChatFormatting.RED)));
            }
            return false;
        }
        if (!SharinganAbility.hasMangekyou(ninjaData)) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.susanoo.requires_mangekyou")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
            return false;
        }
        return true;
    }

    private static void deactivateConflictingSusanoo(Player player, INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getToggleAbilityData() == null) {
            return;
        }
        var toggleData = ninjaData.getToggleAbilityData();
        if (!toggleData.hasToggleAbility(SUSANOO_RIBCAGE_ID)) {
            return;
        }
        Ability conflictAbility = null;
        try {
            conflictAbility = com.hamzazengin.shinobi.abilities.ShinobiAbilities.getAbility(SUSANOO_RIBCAGE_ID);
        } catch (Throwable ignored) {
            // Non-bootstrapped unit test environment
        }
        if (conflictAbility != null) {
            toggleData.removeAbilityEnded(player, ninjaData, conflictAbility);
        } else {
            toggleData.removeAbility(SUSANOO_RIBCAGE_ID);
        }
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (!canActivate(player, ninjaData)) {
            return false;
        }
        boolean isInitial = ninjaData == null
                || ninjaData.getToggleAbilityData() == null
                || ninjaData.getToggleAbilityData().getActiveTicks(this.getRegistryName()) == 0
                || !ninjaData.getToggleAbilityData().hasToggleAbility(this.getRegistryName());
        if (isInitial) {
            if (!tryConsume(player, ninjaData, getInitialChakraCost(ninjaData), 0.0f, 30)) {
                return false;
            }
            deactivateConflictingSusanoo(player, ninjaData);
            return true;
        } else {
            float drain = getSustainedChakraCost(ninjaData);
            if (ninjaData.getChakra() < drain) {
                return false;
            }
            ninjaData.useChakra(drain, 30);
            return true;
        }
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        deactivateConflictingSusanoo(player, ninjaData);

        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;

        // Sustained Armored Susanoo defense: Resistance III (60% DR) + Absorption II + Fire Resistance
        ensureSustainedEffect(player, MobEffects.RESISTANCE, 40, 2, true);
        ensureSustainedEffect(player, MobEffects.FIRE_RESISTANCE, 40, 0, false);
        MobEffectInstance existingAbs = player.getEffect(MobEffects.ABSORPTION);
        if (ticksActive == 1 || existingAbs == null || existingAbs.getAmplifier() < 1 || ticksActive % 100 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, false, true));
        }

        // Initial activation burst: register cooldown, play armor SFX, shake camera, and fire slash shockwave
        if (ticksActive == 1) {
            if (ninjaData != null) {
                this.registerCooldown(ninjaData, this.getTranslationKey());
                Identifier reg = this.getRegistryName();
                if (reg != null) {
                    ninjaData.incrementJutsuMastery(reg, false);
                }
            }
            serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.SUSANOO_ARMOR.get(),
                    SoundSource.PLAYERS, 1.6f, 0.85f);
            PacketHandler.sendToTrackingAndSelf(new ClientCameraShakePacket(0.95f, 16), player);
            JutsuLightManager.updateLight(serverLevel, player, player.blockPosition().above(),
                    JutsuLightManager.LIGHT_CHAKRA, 45);
            executeSlashShockwave(player, serverLevel, mastery, this.getDamage(ninjaData));
        }

        // Subtle repulsion aura pushing nearby hostiles back
        if (ticksActive % 10 == 0) {
            AABB auraBox = player.getBoundingBox().inflate(3.2D);
            List<LivingEntity> nearbyHostiles = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
            for (LivingEntity target : nearbyHostiles) {
                Vec3 delta = target.position().subtract(player.position());
                Vec3 horiz = new Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    Vec3 push = horiz.normalize().scale(0.55D);
                    target.push(push.x, 0.18D, push.z);
                    target.needsSync = true;
                }
            }
        }

        // Minor periodic chakra aura + dynamic light pulse every 40 ticks
        if (ticksActive % 40 == 0) {
            emitAuraPulse(serverLevel, player);
        }

        // Anti-AFK periodic mastery training
        if (ninjaData != null && player.tickCount % 200 == 0) {
            boolean isMoving = player.getDeltaMovement().horizontalDistanceSqr() > 0.001D;
            boolean inCombat = player.getLastHurtByMob() != null
                    && (player.tickCount - player.getLastHurtByMobTimestamp() < 100);
            if (isMoving || inCombat) {
                Identifier reg = this.getRegistryName();
                if (reg != null) {
                    ninjaData.addMastery(reg, 1);
                }
            }
        }
    }

    public static void onSusanooAttack(Player player, @Nullable LivingEntity target) {
        if (player != null && player.level() instanceof ServerLevel serverLevel) {
            emitAuraPulse(serverLevel, player);
            if (target != null && target.isAlive()) {
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        2, 0.4D, 0.3D, 0.4D, 0.0D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        }
    }

    private static void emitAuraPulse(ServerLevel serverLevel, Player player) {
        JutsuLightManager.updateLight(serverLevel, player, player.blockPosition().above(),
                JutsuLightManager.LIGHT_CHAKRA, 45);
        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                player.getX(), player.getY() + 1.1D, player.getZ(),
                8, 0.95D, 0.85D, 0.95D, 0.02D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(ParticleTypes.ENCHANT,
                player.getX(), player.getY() + 1.3D, player.getZ(),
                6, 0.85D, 0.75D, 0.85D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    private static void executeSlashShockwave(Player player, ServerLevel serverLevel, int mastery, float damage) {
        float powerMult = getPowerMultiplier(mastery);
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        JutsuVisualEffectEntity slashEffect = JutsuVisualEffectEntity.create(
                serverLevel,
                player.getX() + look.x * 1.6D,
                player.getY() + 0.6D,
                player.getZ() + look.z * 1.6D,
                TYPE_SUSANOO_SLASH,
                24,
                player.getYRot());
        slashEffect.setCasterUUID(player.getUUID());
        slashEffect.setEffectDamage(damage);
        slashEffect.setDeltaMovement(look.scale(1.15D));
        serverLevel.addFreshEntity(slashEffect);

        Set<Integer> hitIds = new HashSet<>();
        int maxDist = 20 + (int) Math.round(6.0D * Ability.getMasteryProgress(mastery));

        for (int i = 2; i <= maxDist; i += 2) {
            Vec3 pos = eyePos.add(look.scale(i));
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 14, 1.4, 1.2, 1.4, 0.05,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 2, 1.0, 0.5, 1.0, 0.0,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            AABB slashBox = new AABB(pos.x - 2.8D, pos.y - 2.2D, pos.z - 2.8D,
                    pos.x + 2.8D, pos.y + 2.2D, pos.z + 2.8D);
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, slashBox,
                    e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
            for (LivingEntity target : targets) {
                if (hitIds.add(target.getId())) {
                    target.hurtServer(serverLevel, player.damageSources().playerAttack(player),
                            com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(damage, target));
                    target.setDeltaMovement(look.scale(2.4D * powerMult).add(0.0D, 0.65D, 0.0D));
                    target.needsSync = true;
                }
            }
        }
    }

    private static void ensureSustainedEffect(Player player, Holder<MobEffect> effect, int duration, int amplifier, boolean showIcon) {
        MobEffectInstance existing = player.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getDuration() <= 20 || player.tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, showIcon));
        }
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
    }

    @Override
    public void handleAbilityEnded(Player player, INinjaData ninjaData, int ticksActive) {
        if (player == null) {
            return;
        }
        if (!player.level().isClientSide()) {
            player.removeEffect(MobEffects.RESISTANCE);
            player.removeEffect(MobEffects.FIRE_RESISTANCE);
            player.removeEffect(MobEffects.ABSORPTION);
            if (player.level() instanceof ServerLevel serverLevel) {
                JutsuLightManager.removeLight(serverLevel, player.getUUID());
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BREAK.value(),
                    SoundSource.PLAYERS, 1.2f, 0.8f);
        }
    }
}
