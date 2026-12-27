package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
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
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Rinnegan (Samsara Eye)
 * Uchiha-only endgame Dōjutsu awakened after mastering Mangekyō Sharingan,
 * Armored Susanoo (350+ mastery), 3+ Bosses defeated, and 1+ S-Rank mission at Kage rank.
 * - Grants Night Vision, Speed I, Resistance I, and Preta Path projectile chakra absorption.
 * - Unlocks Shinra Tensei activation while active.
 */
public class RinneganAbility extends Ability implements Ability.Toggled, Ability.HandleEnded {

    public static final Identifier RINNEGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rinnegan");
    public static final Identifier SHARINGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
    public static final Identifier BYAKUGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan");
    public static final Identifier SUSANOO_RIBCAGE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage");
    public static final Identifier ARMORED_SUSANOO_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armored_susanoo");
    public static final Identifier BYAKUGO_SEAL_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugo_seal");
    public static final Identifier EIGHT_GATES_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates");
    public static final Identifier EIGHT_GATES_DEATH_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates_death");
    public static final Identifier SAGE_MODE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sage_mode");
    public static final Identifier RINNEGAN_EYES_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/rinnegan_eyes.png");
    public static final Identifier RINNEGAN_FULL_EYE_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/rinnegan_full_eye.png");

    public static final int REQUIRED_ARMORED_SUSANOO_MASTERY = 350;
    public static final int REQUIRED_BOSSES_DEFEATED = 3;
    public static final int REQUIRED_S_RANK_MISSIONS = 1;

    public static final float PRETA_ABSORB_FRACTION = 0.35F;
    public static final float PRETA_CHAKRA_MULTIPLIER = 3.0F;
    public static final int PRETA_COOLDOWN_TICKS = 40;

    public static boolean canAwakenRinnegan(@Nullable INinjaData data) {
        if (data == null) {
            return false;
        }
        if (data.getClan() == null || !"uchiha".equalsIgnoreCase(data.getClan().getPath())) {
            return false;
        }
        if (NinjaRank.fromString(data.getRank()) != NinjaRank.KAGE) {
            return false;
        }
        if (data.getMastery(SHARINGAN_ID) < SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery()) {
            return false;
        }
        if (data.getMastery(ARMORED_SUSANOO_ID) < REQUIRED_ARMORED_SUSANOO_MASTERY) {
            return false;
        }
        if (data.getBossesDefeated() < REQUIRED_BOSSES_DEFEATED) {
            return false;
        }
        return data.getSRankMissionsCompleted() >= REQUIRED_S_RANK_MISSIONS;
    }

    public static boolean isRinneganActive(@Nullable INinjaData data) {
        if (data == null || data.getToggleAbilityData() == null) {
            return false;
        }
        return data.getToggleAbilityData().hasToggleAbility(RINNEGAN_ID);
    }

    public static float computePretaReducedDamage(float incomingDamage) {
        if (incomingDamage <= 0.0F) {
            return 0.0F;
        }
        return incomingDamage * (1.0F - PRETA_ABSORB_FRACTION);
    }

    public static float computePretaAbsorbedChakra(float incomingDamage) {
        if (incomingDamage <= 0.0F) {
            return 0.0F;
        }
        float absorbed = incomingDamage * PRETA_ABSORB_FRACTION;
        return absorbed * PRETA_CHAKRA_MULTIPLIER;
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
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.KAGE;
    }

    @Override
    public String getRequiredClanPath() {
        return "uchiha";
    }

    @Override
    public boolean requiresScroll() {
        return false;
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(SHARINGAN_ID, ARMORED_SUSANOO_ID);
    }

    @Override
    public int getRequiredMastery() {
        return REQUIRED_ARMORED_SUSANOO_MASTERY;
    }

    @Override
    public float getDefaultChakraCost() {
        return 25.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 0;
    }

    @Override
    public float getDefaultDamage() {
        return 0.0f;
    }

    @Override
    public boolean meetsPrerequisites(INinjaData ninjaData) {
        if (isExplicitlyUnlocked(ninjaData)) {
            return true;
        }
        return super.meetsPrerequisites(ninjaData) && canAwakenRinnegan(ninjaData);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (player != null && player.isCreative()) {
            return true;
        }
        if (isExplicitlyUnlocked(ninjaData)) {
            return true;
        }
        if (!canAwakenRinnegan(ninjaData)) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.rinnegan.requires_awakening")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
            }
            return false;
        }
        return super.canActivate(player, ninjaData);
    }

    public float getInitialChakraCost(INinjaData ninjaData) {
        float base = getChakraCost();
        if (base <= 0.0f) {
            return getTickChakraCost(ninjaData);
        }
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(5.0f, base * getChakraCostMultiplier(mastery));
    }

    public float getTickChakraCost(INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float baseDrain = getExtraParam("drain_per_tick", 0.45f);
        return Math.max(0.10f, baseDrain * getChakraCostMultiplier(mastery));
    }

    @Override
    public float getActivationChakraRequirement(@Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    private static void deactivateConflictingDojutsu(Player player, INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getToggleAbilityData() == null) {
            return;
        }
        deactivateDojutsu(player, ninjaData, SHARINGAN_ID);
        deactivateDojutsu(player, ninjaData, BYAKUGAN_ID);
    }

    private static void deactivateDojutsu(Player player, INinjaData ninjaData, Identifier dojutsuId) {
        var toggleData = ninjaData.getToggleAbilityData();
        if (toggleData == null || !toggleData.hasToggleAbility(dojutsuId)) {
            return;
        }
        Ability conflictAbility = null;
        try {
            conflictAbility = ShinobiAbilities.getAbility(dojutsuId);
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
        if (!canActivate(player, ninjaData)) {
            return false;
        }
        boolean isInitial = ninjaData == null
                || ninjaData.getToggleAbilityData() == null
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
            if (player != null && player.level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.4f);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.1f);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.5f);
                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                                Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "chakra_activation"),
                                player.position(), net.minecraft.world.phys.Vec3.ZERO, 1.0F, 0x9B6BFF),
                        player);
                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket(0.30F, 6, player.position(), 8.0F),
                        player);

                double eyeY = player.getEyeY();
                for (int i = 0; i < 6; i++) {
                    double angle = (2 * Math.PI / 6) * i;
                    serverLevel.sendParticles(ParticleTypes.WITCH,
                            player.getX() + Math.cos(angle) * 0.35,
                            eyeY,
                            player.getZ() + Math.sin(angle) * 0.35,
                            1, Math.cos(angle) * 0.03, 0.01, Math.sin(angle) * 0.03, 0.01,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                            player.getX() + Math.cos(angle) * 0.25,
                            eyeY,
                            player.getZ() + Math.sin(angle) * 0.25,
                            1, 0.0, 0.02, 0.0, 0.02,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }
        }

        if (player == null) {
            return;
        }

        ensureSustainedEffect(player, MobEffects.NIGHT_VISION, 220, 0, 205);
        ensureSustainedEffect(player, MobEffects.SPEED, 40, 0, 20);
        ensureSustainedEffect(player, MobEffects.RESISTANCE, 40, 0, 20);

        if (ninjaData != null && player.tickCount % 100 == 0) {
            Identifier reg = this.getRegistryName();
            if (reg != null) {
                boolean isMoving = player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
                boolean inCombat = player.getLastHurtByMob() != null
                        && (player.tickCount - player.getLastHurtByMobTimestamp() < 100);
                if (isMoving || inCombat) {
                    ninjaData.addMastery(reg, 1);
                }
            }
        }
    }

    private static void ensureSustainedEffect(Player player, Holder<MobEffect> effect, int duration, int amplifier, int minRefreshDuration) {
        MobEffectInstance existing = player.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getDuration() <= minRefreshDuration || player.tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, false));
        }
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
    }

    @Override
    public void handleAbilityEnded(Player player, INinjaData ninjaData, int ticksActive) {
        if (player != null && !player.level().isClientSide()) {
            var toggleData = ninjaData != null ? ninjaData.getToggleAbilityData() : null;
            boolean hasSharingan = toggleData != null && toggleData.hasToggleAbility(SHARINGAN_ID);
            boolean hasArmoredSusanoo = toggleData != null && toggleData.hasToggleAbility(ARMORED_SUSANOO_ID);
            boolean hasSusanooRibcage = toggleData != null && toggleData.hasToggleAbility(SUSANOO_RIBCAGE_ID);
            boolean hasByakugoSeal = toggleData != null && toggleData.hasToggleAbility(BYAKUGO_SEAL_ID);
            boolean hasEightGates = (ninjaData != null && (ninjaData.isEightGatesActive() || ninjaData.isEighthGateActive()))
                    || (toggleData != null && (toggleData.hasToggleAbility(EIGHT_GATES_ID) || toggleData.hasToggleAbility(EIGHT_GATES_DEATH_ID)));
            boolean hasSageMode = (ninjaData != null && ninjaData.isSageModeActive())
                    || com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(player)
                    || (toggleData != null && toggleData.hasToggleAbility(SAGE_MODE_ID));

            if (!hasSharingan) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
            if (!hasSharingan && !hasEightGates && !hasSageMode) {
                player.removeEffect(MobEffects.SPEED);
            }
            if (!hasArmoredSusanoo && !hasSusanooRibcage && !hasByakugoSeal && !hasEightGates && !hasSageMode
                    && !(hasSharingan && SharinganAbility.hasMangekyou(ninjaData))) {
                player.removeEffect(MobEffects.RESISTANCE);
            }
        }
    }
}
