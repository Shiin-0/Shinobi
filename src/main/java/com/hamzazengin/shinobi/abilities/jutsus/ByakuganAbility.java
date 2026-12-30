package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Byakugan (All Seeing White Eye)
 * Hyūga Clan Dōjutsu:
 * - 360-degree vision, grants glowing detection to all entities through walls within 30 blocks.
 * - Jūken (Gentle Fist) Passive: Melee attacks while Byakugan is active strike the opponent's Tenketsu,
 *   locking their chakra regeneration for 5 seconds (100 ticks), while inflicting weakness and slow.
 */
public class ByakuganAbility extends Ability implements Ability.Toggled, Ability.HandleEnded {

    public static final int CHAKRA_LOCK_TICKS = 100; // 5 seconds (20 ticks/sec * 5)

    public static int computeChakraLockTicks(int mastery) {
        return Ability.getScaledDurationTicks(CHAKRA_LOCK_TICKS, mastery, 0.60D);
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
    }

    @Override
    public boolean isDojutsu() {
        return true;
    }

    @Override
    public com.hamzazengin.shinobi.capabilities.NinjaRank getDefaultRequiredRank() {
        return com.hamzazengin.shinobi.capabilities.NinjaRank.GENIN;
    }

    @Override
    public String getRequiredClanPath() {
        return "hyuga";
    }

    @Override
    public float getDefaultChakraCost() {
        return 8.0F;
    }

    @Override
    public int getDefaultCooldown() {
        return 40;
    }

    public float getInitialChakraCost(INinjaData ninjaData) {
        float base = getChakraCost();
        if (base <= 0.0f) {
            return getTickChakraCost(ninjaData);
        }
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(1.0f, base * getChakraCostMultiplier(mastery));
    }

    public float getTickChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return getExtraParam("drain_per_tick", 0.25f) * getChakraCostMultiplier(mastery);
    }

    @Override
    public float getActivationChakraRequirement(@javax.annotation.Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    private static void deactivateConflictingDojutsu(Player player, INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getToggleAbilityData() == null) {
            return;
        }
        deactivateDojutsu(player, ninjaData, RinneganAbility.SHARINGAN_ID);
        deactivateDojutsu(player, ninjaData, RinneganAbility.RINNEGAN_ID);
    }

    private static void deactivateDojutsu(Player player, INinjaData ninjaData, Identifier dojutsuId) {
        var toggleData = ninjaData.getToggleAbilityData();
        if (toggleData == null || !toggleData.hasToggleAbility(dojutsuId)) {
            return;
        }
        Ability conflictAbility = null;
        try {
            conflictAbility = com.hamzazengin.shinobi.abilities.ShinobiAbilities.getAbility(dojutsuId);
        } catch (Throwable ignored) {
            // Non-bootstrapped unit test environment
        }
        if (conflictAbility != null) {
            toggleData.removeAbilityEnded(player, ninjaData, conflictAbility);
        } else {
            toggleData.removeAbility(dojutsuId);
        }
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (ninjaData == null) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("hyuga"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Hyūga").withStyle(ChatFormatting.AQUA)));
            }
            return false;
        }

        boolean isInitial = ninjaData.getToggleAbilityData() == null
                || ninjaData.getToggleAbilityData().getActiveTicks(this.getRegistryName()) == 0
                || !ninjaData.getToggleAbilityData().hasToggleAbility(this.getRegistryName());
        if (isInitial) {
            if (!tryConsume(player, ninjaData, getInitialChakraCost(ninjaData), 0.0f, 20)) {
                return false;
            }
            deactivateConflictingDojutsu(player, ninjaData);
            return true;
        }

        float drain = getTickChakraCost(ninjaData);

        if (ninjaData.getChakra() < drain) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notenoughchakra",
                        Component.translatable(this.getTranslationKey()).withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }

        ninjaData.useChakra(drain, 20);
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (ticksActive == 1) {
            deactivateConflictingDojutsu(player, ninjaData);
            if (player != null && !player.level().isClientSide()) {
                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                                Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "chakra_activation"),
                                player.position(), net.minecraft.world.phys.Vec3.ZERO, 1.0F, 0xE6E6FA),
                        player);
                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket(0.25F, 5, player.position(), 6.0F),
                        player);
            }
        }
        // Passive battle experience / training while active (preserving ticksActive > 0)
        if (ticksActive > 0 && ninjaData != null) {
            Identifier reg = this.getRegistryName();
            if (reg != null) {
                int mastery = ninjaData.getMastery(reg);
                int interval;
                int gain;
                if (mastery < 100) {
                    interval = 40;
                    gain = 3;
                } else if (mastery < 500) {
                    interval = 50;
                    gain = 2;
                } else {
                    interval = 60;
                    gain = 1;
                }
                if (ticksActive % interval == 0) {
                    ninjaData.addMastery(reg, gain);
                }
            }
        }

        // Ping all non-ally entities in mastery-scaled radius (30 - 48 blocks) with GLOWING effect every second
        if (ticksActive % 20 == 0 && player.level() instanceof ServerLevel serverLevel) {
            int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
            double range = 30.0 * getPowerMultiplier(mastery);
            AABB field = player.getBoundingBox().inflate(range);
            List<LivingEntity> entities = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                    e -> e != player && e.isAlive() && !com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(player, e));
            for (LivingEntity entity : entities) {
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false, false));
            }
        }
    }

    /**
     * Applies Gentle Fist (Jūken) Tenketsu chakra-blocking strike to the target.
     * Disrupts enemy chakra network, blocking chakra regen for 5 seconds (100 ticks).
     */
    public static void applyChakraLockStrike(Player attacker, LivingEntity target) {
        if (attacker == null || target == null || target.level().isClientSide()) return;

        // Visual and auditory impact of Jūken internal strike
        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9f, 1.4f);
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8f, 1.8f);

            // Subtle ethereal chakra injection burst at target heart/center
            serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.2, 0.2, 0.2, 0.1, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    6, 0.2, 0.2, 0.2, 0.05, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        // Apply Gentle Fist tenketsu disruption: Weakness & Slowness
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, false, false));

        // If target is a Player, seal their chakra regeneration for 5 seconds (100 ticks)
        if (target instanceof Player targetPlayer) {
            var targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
            targetData.lockChakraRegen(CHAKRA_LOCK_TICKS);
            targetPlayer.sendOverlayMessage(
                    Component.translatable("jutsu.byakugan.chakra_locked").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }

        // Grant combat mastery to the attacker
        attacker.getData(NinjaCapabilityHandler.NINJA_DATA)
                .addMastery(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan"), 1);
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
    }

    @Override
    public void handleAbilityEnded(Player player, INinjaData ninjaData, int ticksActive) {
    }
}
