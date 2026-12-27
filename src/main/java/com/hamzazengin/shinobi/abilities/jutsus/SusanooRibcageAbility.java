package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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

import java.util.List;

/**
 * Susanoo Ribcage (Susanoo: Abara)
 * Skeletal ribcage of chakra enveloping the user, conferring immense damage resistance and knockback aura.
 */
public class SusanooRibcageAbility extends Ability implements Ability.Toggled, Ability.HandleEnded {

    public static final net.minecraft.resources.Identifier ARMORED_SUSANOO_ID =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "armored_susanoo");

    @Override
    public int getDefaultCooldown() {
        return 100;
    }

    @Override
    public float getDefaultChakraCost() {
        return 60.0F;
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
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
    public String getRequiredClanPath() {
        return "uchiha";
    }

    @Override
    public List<net.minecraft.resources.Identifier> getPrerequisites() {
        return List.of(net.minecraft.resources.Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "sharingan"));
    }

    @Override
    public int getRequiredMastery() {
        return SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery(); // 700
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

    public float getInitialChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float configured = getChakraCost();
        float baseCost = configured > 0.0f ? configured : 40.0f;
        return Math.max(10.0f, baseCost * getChakraCostMultiplier(mastery));
    }

    public float getSustainedChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float baseDrain = getExtraParam("drain_per_tick", 0.35f);
        return Math.max(0.15f, baseDrain * getChakraCostMultiplier(mastery));
    }

    @Override
    public float getActivationChakraRequirement(@javax.annotation.Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    private static void deactivateConflictingSusanoo(Player player, INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getToggleAbilityData() == null) {
            return;
        }
        var toggleData = ninjaData.getToggleAbilityData();
        if (!toggleData.hasToggleAbility(ARMORED_SUSANOO_ID)) {
            return;
        }
        Ability conflictAbility = null;
        try {
            conflictAbility = com.hamzazengin.shinobi.abilities.ShinobiAbilities.getAbility(ARMORED_SUSANOO_ID);
        } catch (Throwable ignored) {
            // Non-bootstrapped unit test environment
        }
        if (conflictAbility != null) {
            toggleData.removeAbilityEnded(player, ninjaData, conflictAbility);
        } else {
            toggleData.removeAbility(ARMORED_SUSANOO_ID);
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
            float initCost = getInitialChakraCost(ninjaData);
            if (!tryConsume(player, ninjaData, initCost, 0, 30)) {
                return false;
            }
            deactivateConflictingSusanoo(player, ninjaData);
            return true;
        } else {
            // Sustained ethereal skeleton drain: scales down with mastery
            float sustainedCost = getSustainedChakraCost(ninjaData);
            if (ninjaData.getChakra() < sustainedCost) {
                return false;
            }
            ninjaData.useChakra(sustainedCost, 30);
            return true;
        }
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        deactivateConflictingSusanoo(player, ninjaData);

        // Skeletal Ribcage Defense: Resistance II (40% damage reduction) + Fire immunity
        ensureSustainedEffect(player, MobEffects.RESISTANCE, 40, 1, true);
        ensureSustainedEffect(player, MobEffects.FIRE_RESISTANCE, 40, 0, false);

        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;

        // Anti-AFK periodic mastery training
        if (ninjaData != null && player.tickCount % 200 == 0) {
            boolean isMoving = player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
            boolean inCombat = player.getLastHurtByMob() != null && (player.tickCount - player.getLastHurtByMobTimestamp() < 100);
            if (isMoving || inCombat) {
                net.minecraft.resources.Identifier reg = this.getRegistryName();
                if (reg != null) {
                    ninjaData.addMastery(reg, 1);
                }
            }
        }

        // Activation sound on first tick
        if (ticksActive == 1 && player.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 0.85f, 0.75f);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 0.85f);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6f, 0.6f);
        }

        if (ticksActive % 20 == 0 && player.level() instanceof ServerLevel serverLevel) {
            // Minimal, elegant ethereal chakra ember at base (halved particle presence)
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 1.5,
                    player.getY() + 0.15,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 1.5,
                    1, 0, 0.02, 0, 0.01,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            // Repulsion shockwave aura: violently push back foes and deal scaled damage
            AABB auraBox = player.getBoundingBox().inflate(3.0);
            List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e != player && e.isAlive() && !com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(player, e));
            float damage = getAuraDamage(ninjaData);
            for (LivingEntity enemy : enemies) {
                Vec3 push = enemy.position().subtract(player.position()).normalize().scale(1.2);
                enemy.push(push.x, 0.45, push.z);
                enemy.hurtServer(serverLevel, serverLevel.damageSources().playerAttack(player), damage);
            }
        }
    }

    public float getAuraDamage(@javax.annotation.Nullable INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float configuredDamage = this.getDamage();
        float baseDamage = configuredDamage > 0.0f ? configuredDamage : 6.0f;
        float damage = baseDamage * getPowerMultiplier(mastery);
        if (RinneganAbility.isRinneganActive(ninjaData)) {
            damage *= com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;
        }
        return damage;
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
            player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 1.2f, 0.8f);

            // Mangekyo ocular exhaustion if drained to empty
            if (ninjaData != null && ninjaData.getChakra() <= 2.0f) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                player.sendOverlayMessage(Component.translatable("jutsu.susanoo.exhaustion").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
        }
    }
}
