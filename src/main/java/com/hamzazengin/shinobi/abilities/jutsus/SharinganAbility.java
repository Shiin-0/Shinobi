package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Sharingan (Mirror Wheel Eye)
 * Uchiha Clan Dōjutsu: Evolves through battle experience:
 * - 1 Tomoe (0 - 199 Mastery): Basic perception, Night Vision, Speed I, 6m Slowness I aura.
 * - 2 Tomoe (200 - 449 Mastery): Enhanced reflex, Speed I, 8m Slowness I + Weakness I aura.
 * - 3 Tomoe (450 - 699 Mastery): Superior prediction, Speed II, Strength I, 10m Slowness II + Weakness I aura.
 * - Mangekyō (700+ Mastery): Transcendent awakening, Speed II, Strength I, Resistance I, 12m Slowness II + Weakness I aura.
 */
public class SharinganAbility extends Ability implements Ability.Toggled, Ability.HandleEnded {

    public enum SharinganStage {
        ONE_TOMOE("1_tomoe", 0, 199, "1 Tomoe", Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/sharingan_1_tomoe.png")),
        TWO_TOMOE("2_tomoe", 200, 449, "2 Tomoe", Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/sharingan_2_tomoe.png")),
        THREE_TOMOE("3_tomoe", 450, 699, "3 Tomoe", Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/sharingan_3_tomoe.png")),
        MANGEKYOU("mangekyou", 700, Integer.MAX_VALUE, "Mangeky\u014d Sharingan", Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/sharingan_mangekyo.png"));

        private final String id;
        private final int minMastery;
        private final int maxMastery;
        private final String displayName;
        private final Identifier texture;

        SharinganStage(String id, int minMastery, int maxMastery, String displayName, Identifier texture) {
            this.id = id;
            this.minMastery = minMastery;
            this.maxMastery = maxMastery;
            this.displayName = displayName;
            this.texture = texture;
        }

        public String getId() {
            return id;
        }

        public int getMinMastery() {
            return minMastery;
        }

        public int getMaxMastery() {
            return maxMastery;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Identifier getTexture() {
            return texture;
        }

        public String getTranslationKey() {
            return "jutsu.sharingan.stage." + id;
        }
    }

    public static final int SHARINGAN_DODGE_COOLDOWN_TICKS = 30;
    public static final int SHARINGAN_GENJUTSU_COOLDOWN_TICKS = 60;

    public static float getDodgeChanceForStage(@javax.annotation.Nullable SharinganStage stage) {
        if (stage == null) {
            return 0.0F;
        }
        return switch (stage) {
            case ONE_TOMOE -> 0.12F;
            case TWO_TOMOE -> 0.20F;
            case THREE_TOMOE -> 0.28F;
            case MANGEKYOU -> 0.35F;
        };
    }

    public static boolean supportsGenjutsuCounter(@javax.annotation.Nullable SharinganStage stage) {
        return stage == SharinganStage.THREE_TOMOE || stage == SharinganStage.MANGEKYOU;
    }

    private static void deactivateConflictingDojutsu(Player player, INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getToggleAbilityData() == null) {
            return;
        }
        deactivateDojutsu(player, ninjaData, RinneganAbility.RINNEGAN_ID);
        deactivateDojutsu(player, ninjaData, RinneganAbility.BYAKUGAN_ID);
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

    public static SharinganStage getStage(int mastery) {
        if (mastery >= SharinganStage.MANGEKYOU.getMinMastery()) {
            return SharinganStage.MANGEKYOU;
        } else if (mastery >= SharinganStage.THREE_TOMOE.getMinMastery()) {
            return SharinganStage.THREE_TOMOE;
        } else if (mastery >= SharinganStage.TWO_TOMOE.getMinMastery()) {
            return SharinganStage.TWO_TOMOE;
        } else {
            return SharinganStage.ONE_TOMOE;
        }
    }

    public static SharinganStage getStage(INinjaData ninjaData) {
        if (ninjaData == null) return SharinganStage.ONE_TOMOE;
        int mastery = ninjaData.getMastery(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan"));
        return getStage(mastery);
    }

    public static boolean hasMangekyou(INinjaData ninjaData) {
        return getStage(ninjaData) == SharinganStage.MANGEKYOU;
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
        return "uchiha";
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
        float reduction = Math.min(0.40f, (mastery / 1000.0f) * 0.40f);
        float baseDrain = getExtraParam("drain_per_tick", 0.25f);
        return Math.max(0.05f, baseDrain * (1.0f - reduction));
    }

    @Override
    public float getActivationChakraRequirement(@javax.annotation.Nullable Player player, INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (ninjaData == null) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("uchiha"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Uchiha").withStyle(ChatFormatting.RED)));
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

        if ((player != null && player.isCreative()) || ninjaData.isCreativeMode()) {
            return true;
        }

        float baseCost = getTickChakraCost(ninjaData);

        if (ninjaData.getChakra() < baseCost) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notenoughchakra",
                        Component.translatable(this.getTranslationKey()).withStyle(ChatFormatting.YELLOW)));
            }
            return false;
        }

        ninjaData.useChakra(baseCost, 20);
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (ticksActive == 1) {
            deactivateConflictingDojutsu(player, ninjaData);
        }
        SharinganStage stage = getStage(ninjaData);

        // Passive battle experience / training while active & moving/in combat (0..700+ scale)
        Identifier reg = this.getRegistryName();
        if (reg != null && ninjaData != null) {
            int mastery = ninjaData.getMastery(reg);
            int interval;
            int gain;
            if (mastery < 200) {
                interval = 40;
                gain = 3;
            } else if (mastery < 450) {
                interval = 50;
                gain = 2;
            } else {
                interval = 60;
                gain = 1;
            }
            if (player.tickCount % interval == 0) {
                boolean isMoving = player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
                boolean inCombat = player.getLastHurtByMob() != null && (player.tickCount - player.getLastHurtByMobTimestamp() < 100);
                if (isMoving || inCombat) {
                    ninjaData.addMastery(reg, gain);
                }
            }
        }

        // 1. Self Buffs scaling with Sharingan evolution
        ensureSustainedEffect(player, MobEffects.NIGHT_VISION, 220, 0, 205);

        int speedAmp = (stage == SharinganStage.THREE_TOMOE || stage == SharinganStage.MANGEKYOU) ? 1 : 0;
        ensureSustainedEffect(player, MobEffects.SPEED, 40, speedAmp, 20);

        if (stage == SharinganStage.THREE_TOMOE || stage == SharinganStage.MANGEKYOU) {
            ensureSustainedEffect(player, MobEffects.STRENGTH, 40, 0, 20);
        }

        if (stage == SharinganStage.MANGEKYOU) {
            ensureSustainedEffect(player, MobEffects.RESISTANCE, 40, 0, 20);
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            // On initial activation: play crisp, mystical ocular awakening sound
            if (ticksActive == 1) {
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ShinobiSounds.SHARINGAN_ACTIVATE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.0f);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.7f);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.3f);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1.8f);

                if (stage == SharinganStage.MANGEKYOU) {
                    serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENDERMAN_SCREAM, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.6f);
                }

                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket(
                                Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "chakra_activation"),
                                player.position(), net.minecraft.world.phys.Vec3.ZERO, 1.0F, 0xCC1122),
                        player);
                com.hamzazengin.shinobi.network.PacketHandler.sendToTrackingAndSelf(
                        new com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket(0.25F, 5, player.position(), 6.0F),
                        player);

                double eyeY = player.getEyeY();
                int count = (stage == SharinganStage.MANGEKYOU) ? 4 : 2;
                for (int i = 0; i < count; i++) {
                    double angle = (2 * Math.PI / count) * i;
                    double vx = Math.cos(angle) * 0.03;
                    double vz = Math.sin(angle) * 0.03;
                    serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                            player.getX() + Math.cos(angle) * 0.25,
                            eyeY,
                            player.getZ() + Math.sin(angle) * 0.25,
                            1, vx, 0.01, vz, 0.01,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    if (stage == SharinganStage.MANGEKYOU) {
                        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                                player.getX() + Math.cos(angle) * 0.35,
                                eyeY,
                                player.getZ() + Math.sin(angle) * 0.35,
                                1, vx * 0.5, 0.005, vz * 0.5, 0.005,
                                net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    }
                }
            }

            // Minimalist subtle eye trail drifting backward from temples (once every 4 seconds)
            if (player.tickCount % 80 == 0) {
                Vec3 look = player.getLookAngle();
                Vec3 up = new Vec3(0, 1, 0);
                Vec3 right = look.cross(up).normalize().scale(0.24);
                double eyeY = player.getEyeY() - 0.05;
                Vec3 leftEyePos = player.position().add(0, eyeY - player.getY(), 0).subtract(right).subtract(look.scale(0.1));
                Vec3 rightEyePos = player.position().add(0, eyeY - player.getY(), 0).add(right).subtract(look.scale(0.1));

                serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                        leftEyePos.x, leftEyePos.y, leftEyePos.z,
                        1, -look.x * 0.01, 0.003, -look.z * 0.01, 0.003,
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                        rightEyePos.x, rightEyePos.y, rightEyePos.z,
                        1, -look.x * 0.01, 0.003, -look.z * 0.01, 0.003,
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

                if (stage == SharinganStage.MANGEKYOU) {
                    serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                            leftEyePos.x, leftEyePos.y, leftEyePos.z,
                            1, -look.x * 0.005, 0.002, -look.z * 0.005, 0.002,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }

            // 2. Reflex perception field: Enemies within evolving radius are slowed / weakened
            if (ticksActive % 20 == 0) {
                double radius = switch (stage) {
                    case ONE_TOMOE -> 6.0;
                    case TWO_TOMOE -> 8.0;
                    case THREE_TOMOE -> 10.0;
                    case MANGEKYOU -> 12.0;
                };

                int slowAmp = (stage == SharinganStage.THREE_TOMOE || stage == SharinganStage.MANGEKYOU) ? 1 : 0;
                boolean applyWeakness = (stage != SharinganStage.ONE_TOMOE);

                AABB field = player.getBoundingBox().inflate(radius);
                List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                        e -> e != player && e.isAlive() && !com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(player, e));
                for (LivingEntity enemy : enemies) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, slowAmp, false, false));
                    if (applyWeakness) {
                        enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
                    }
                }
            }
        }
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
    }

    private static void ensureSustainedEffect(Player player, Holder<MobEffect> effect, int duration, int amplifier, int minRefreshDuration) {
        MobEffectInstance existing = player.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getDuration() <= minRefreshDuration || player.tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, false));
        }
    }

    @Override
    public void handleAbilityEnded(Player player, INinjaData ninjaData, int ticksActive) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        var toggleData = ninjaData != null ? ninjaData.getToggleAbilityData() : null;
        boolean hasRinnegan = toggleData != null && toggleData.hasToggleAbility(RinneganAbility.RINNEGAN_ID);
        boolean hasArmoredSusanoo = toggleData != null && toggleData.hasToggleAbility(RinneganAbility.ARMORED_SUSANOO_ID);
        boolean hasSusanooRibcage = toggleData != null && toggleData.hasToggleAbility(RinneganAbility.SUSANOO_RIBCAGE_ID);
        boolean hasByakugoSeal = toggleData != null && toggleData.hasToggleAbility(RinneganAbility.BYAKUGO_SEAL_ID);
        boolean hasEightGates = (ninjaData != null && (ninjaData.isEightGatesActive() || ninjaData.isEighthGateActive()))
                || (toggleData != null && (toggleData.hasToggleAbility(RinneganAbility.EIGHT_GATES_ID)
                || toggleData.hasToggleAbility(RinneganAbility.EIGHT_GATES_DEATH_ID)));
        boolean hasSageMode = (ninjaData != null && ninjaData.isSageModeActive())
                || com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(player)
                || (toggleData != null && toggleData.hasToggleAbility(RinneganAbility.SAGE_MODE_ID));

        if (!hasRinnegan) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
        if (!hasRinnegan && !hasEightGates && !hasSageMode) {
            player.removeEffect(MobEffects.SPEED);
        }
        if (!hasArmoredSusanoo && !hasByakugoSeal && !hasEightGates) {
            player.removeEffect(MobEffects.STRENGTH);
        }
        if (!hasRinnegan && !hasArmoredSusanoo && !hasSusanooRibcage && !hasByakugoSeal && !hasEightGates && !hasSageMode) {
            player.removeEffect(MobEffects.RESISTANCE);
        }
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = ShinobiMod.MOD_ID)
    public static class SharinganCombatEvents {
        private static final String LAST_COMBAT_MASTERY_TICK = "shinobi_sharingan_last_hit_tick";
        private static final int COMBAT_MASTERY_COOLDOWN_TICKS = 20;
        private static final int COMBAT_MASTERY_GAIN = 2;

        @net.neoforged.bus.api.SubscribeEvent
        public static void onLivingHurt(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            if (!(event.getSource().getEntity() instanceof Player attacker)) return;
            if (!event.getSource().isDirect()) return; // Melee only
            if (com.hamzazengin.shinobi.entity.ShadowCloneEntity.areAllies(attacker, event.getEntity())) return;

            var ninjaData = attacker.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA);
            if (ninjaData != null && ninjaData.isSharinganActive()) {
                JutsuCombatHelper.awardMeleeCombatMastery(
                        ninjaData,
                        attacker.getPersistentData(),
                        LAST_COMBAT_MASTERY_TICK,
                        Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan"),
                        attacker.tickCount,
                        COMBAT_MASTERY_COOLDOWN_TICKS,
                        COMBAT_MASTERY_GAIN);
            }
        }
    }
}
