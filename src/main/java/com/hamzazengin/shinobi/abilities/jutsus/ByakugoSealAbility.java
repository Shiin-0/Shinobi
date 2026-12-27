package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Ninpō: Sōzō Saisei — Byakugō no Jutsu (Strength of a Hundred Seal)
 * ANBU Medical Toggle: Releases stored chakra from the forehead seal, granting
 * Regeneration III, Strength II, and Resistance I while continuously draining chakra.
 */
public class ByakugoSealAbility extends Ability implements Ability.Toggled, Ability.HandleEnded {
    @Override
    public int getDefaultCooldown() {
        return 100;
    }


    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ANBU;
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "mystical_palm"));
    }

    @Override
    public int getRequiredMastery() {
        return 100;
    }

    @Override
    public float getDefaultChakraCost() {
        return 65.0F;
    }

    public float getInitialChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(12.0f, getChakraCost() * getChakraCostMultiplier(mastery));
    }

    public float getSustainedChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float baseDrain = getExtraParam("drain_per_tick", 0.65f);
        return Math.max(0.25f, baseDrain * getChakraCostMultiplier(mastery));
    }

    @Override
    public float getActivationChakraRequirement(@javax.annotation.Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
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
            return tryConsume(player, ninjaData, getInitialChakraCost(ninjaData), 0.0f, 30);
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
        ensureSustainedEffect(player, MobEffects.REGENERATION, 40, 2, true);
        ensureSustainedEffect(player, MobEffects.STRENGTH, 40, 1, true);
        ensureSustainedEffect(player, MobEffects.RESISTANCE, 40, 0, true);

        if (ticksActive == 1 && player.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.BYAKUGO_ACTIVATE.get(), SoundSource.PLAYERS, 1.15f, 1.05f);
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    player.getX(), player.getY() + 1.2D, player.getZ(),
                    28, 0.5, 0.8, 0.5, 0.15,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (ticksActive % 20 == 0 && player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    4, 0.35, 0.5, 0.35, 0.02,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (ninjaData != null && player.tickCount % 200 == 0) {
            Identifier reg = this.getRegistryName();
            if (reg != null) {
                ninjaData.addMastery(reg, 1);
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
        if (!player.level().isClientSide()) {
            player.removeEffect(MobEffects.REGENERATION);
            player.removeEffect(MobEffects.STRENGTH);
            player.removeEffect(MobEffects.RESISTANCE);
        }
    }
}
