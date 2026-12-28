package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Hyūga Clan Kage Secret Technique: Eight Trigrams Sixty-Four Palms (Hakke Rokujūyon Shō).
 * Projects a fixed 6.5m ground Bagua seal while unleashing 6 accelerating Gentle Fist
 * palm waves (2 -> 4 -> 8 -> 16 -> 32 -> 64 rhythm) over 32 ticks (1.6s).
 * Waves 1-5 clear i-frames and suppress knockback to keep foes inside the seal;
 * Wave 6 delivers a finishing radial burst.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class EightTrigrams64PalmsAbility extends Ability implements Ability.Cooldown {

    public static final Identifier BYAKUGAN_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan");
    public static final Identifier HAKKE_KAITEN_ID = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hakke_kaiten");

    public static final int REQUIRED_BYAKUGAN_MASTERY = 350;
    public static final int REQUIRED_KAITEN_MASTERY = 150;

    public static final float CHAKRA_COST = 125.0F;
    public static final float STAMINA_COST = 20.0F;
    public static final int COOLDOWN_TICKS = 420;
    public static final float BASE_DAMAGE = 36.0F;
    public static final double FIELD_RADIUS = 6.5D;
    public static final int SEQUENCE_DURATION_TICKS = 32;
    public static final int VISUAL_LIFE_TICKS = 36;
    public static final double FINISHER_PUSH_STRENGTH = 0.75D;

    /** Accelerating 2 -> 4 -> 8 -> 16 -> 32 -> 64 palm wave schedule in ticks. */
    public static final int[] WAVE_TICKS = {0, 7, 13, 18, 23, 28};

    /** Base damage fractions across the 6 waves (5 + 5 + 5 + 5 + 5 + 11 = 36.0). */
    public static final float[] WAVE_BASE_DAMAGES = {5.0F, 5.0F, 5.0F, 5.0F, 5.0F, 11.0F};

    /** Total PvP chakra burn across all 6 waves (10 + 10 + 10 + 10 + 10 + 15 = 65.0). */
    public static final float[] WAVE_CHAKRA_BURN = {10.0F, 10.0F, 10.0F, 10.0F, 10.0F, 15.0F};

    private static final DustParticleOptions BAGUA_CYAN = new DustParticleOptions(0xFF5EE7FF, 1.35F);
    private static final DustParticleOptions BAGUA_WHITE = new DustParticleOptions(0xFFE8FFFF, 1.15F);

    private static final List<ActivePalmsSequence> ACTIVE_SEQUENCES = new ArrayList<>();
    private static final java.lang.reflect.Field INVULNERABLE_TIME_FIELD = resolveInvulnerableTimeField();

    @Nullable
    private static java.lang.reflect.Field resolveInvulnerableTimeField() {
        try {
            java.lang.reflect.Field field = net.minecraft.world.entity.Entity.class.getDeclaredField("invulnerableTime");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            ShinobiMod.LOGGER.warn("Could not access Entity.invulnerableTime for 64 Palms multi-hit reset", e);
            return null;
        }
    }

    private static void resetInvulnerableTime(LivingEntity target) {
        if (INVULNERABLE_TIME_FIELD == null) {
            return;
        }
        try {
            INVULNERABLE_TIME_FIELD.setInt(target, 0);
        } catch (IllegalAccessException e) {
            ShinobiMod.LOGGER.debug("Failed to reset invulnerableTime on {}", target.getName().getString(), e);
        }
    }

    private static final class ActivePalmsSequence {
        final UUID casterUuid;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final float totalDamage;
        final int mastery;
        int ticksElapsed;
        int nextWaveIndex;

        ActivePalmsSequence(UUID casterUuid, ResourceKey<Level> dimension, Vec3 center,
                            float totalDamage, int mastery) {
            this.casterUuid = casterUuid;
            this.dimension = dimension;
            this.center = center;
            this.totalDamage = totalDamage;
            this.mastery = mastery;
            this.ticksElapsed = 0;
            this.nextWaveIndex = 0;
        }
    }

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.KAGE;
    }

    @Override
    public String getRequiredClanPath() {
        return "hyuga";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(BYAKUGAN_ID, HAKKE_KAITEN_ID);
    }

    @Override
    public int getRequiredMastery() {
        return REQUIRED_KAITEN_MASTERY;
    }

    @Override
    public boolean meetsPrerequisites(@Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return false;
        }
        return ninjaData.getMastery(BYAKUGAN_ID) >= REQUIRED_BYAKUGAN_MASTERY
                && ninjaData.getMastery(HAKKE_KAITEN_ID) >= REQUIRED_KAITEN_MASTERY;
    }

    @Override
    public float getDefaultChakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public float getDefaultStaminaCost() {
        return STAMINA_COST;
    }

    @Override
    public int getDefaultCooldown() {
        return COOLDOWN_TICKS;
    }

    @Override
    public float getDefaultDamage() {
        return BASE_DAMAGE;
    }

    /**
     * Pure helper: computes scaled damage for a given 0-based wave index (0..5).
     */
    public static float computeWaveDamage(float totalScaledDamage, int waveIndex) {
        if (waveIndex < 0 || waveIndex >= WAVE_BASE_DAMAGES.length) {
            return 0.0F;
        }
        return totalScaledDamage * (WAVE_BASE_DAMAGES[waveIndex] / BASE_DAMAGE);
    }

    /**
     * Pure helper: computes PvP chakra burn for a given 0-based wave index (0..5).
     */
    public static float computeWaveChakraBurn(int waveIndex) {
        if (waveIndex < 0 || waveIndex >= WAVE_CHAKRA_BURN.length) {
            return 0.0F;
        }
        return WAVE_CHAKRA_BURN[waveIndex];
    }

    /**
     * Pure helper: computes radial push vector for wave index (zero for waves 1-5, outward push for wave 6).
     */
    public static Vec3 computeWaveKnockback(Vec3 center, Vec3 targetPos, int waveIndex) {
        if (waveIndex < WAVE_TICKS.length - 1) {
            return Vec3.ZERO;
        }
        Vec3 diff = new Vec3(targetPos.x - center.x, 0.0D, targetPos.z - center.z);
        Vec3 dir = diff.lengthSqr() > 1.0E-4D ? diff.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        return new Vec3(dir.x * FINISHER_PUSH_STRENGTH, 0.32D, dir.z * FINISHER_PUSH_STRENGTH);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (ninjaData == null) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("hyuga"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Hyuga").withStyle(ChatFormatting.AQUA)));
            }
            return false;
        }
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float totalDamage = this.getDamage(ninjaData);
        if (ninjaData != null) {
            totalDamage = PlayerEvents.applyHyugaGentleFistJutsuBonus(totalDamage, ninjaData.getClan());
        }
        boolean byakuganOn = ninjaData != null && ninjaData.getToggleAbilityData() != null
                && ninjaData.getToggleAbilityData().hasToggleAbility(ShinobiAbilities.BYAKUGAN.getId());
        if (byakuganOn) {
            totalDamage *= 1.15F;
        }

        Vec3 center = player.position();
        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.EIGHT_TRIGRAMS_64_PALMS.get(), SoundSource.PLAYERS, 1.45F, 1.0F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.55F, 10, center.add(0.0D, 1.0D, 0.0D), 16.0F), player);

        JutsuVisualEffectEntity baguaVis = JutsuVisualEffectEntity.create(
                serverLevel, center.x, center.y, center.z,
                JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS, VISUAL_LIFE_TICKS, player.getYRot());
        baguaVis.setCasterUUID(player.getUUID());
        baguaVis.setVisualScale(1.0F);
        serverLevel.addFreshEntity(baguaVis);
        JutsuLightManager.updateLight(serverLevel, baguaVis, player.blockPosition().above(),
                JutsuLightManager.LIGHT_CHAKRA, VISUAL_LIFE_TICKS);

        ActivePalmsSequence sequence = new ActivePalmsSequence(
                player.getUUID(), serverLevel.dimension(), center, totalDamage, mastery);
        executeWave(serverLevel, player, sequence, 0);
        sequence.nextWaveIndex = 1;
        ACTIVE_SEQUENCES.add(sequence);
    }

    private static void executeWave(ServerLevel serverLevel, Player caster, ActivePalmsSequence seq, int waveIndex) {
        boolean isFinisher = waveIndex == WAVE_TICKS.length - 1;
        float waveDamage = computeWaveDamage(seq.totalDamage, waveIndex);
        float chakraBurn = computeWaveChakraBurn(waveIndex);

        List<LivingEntity> targets = JutsuCombatHelper.findHostileTargetsInRadius(
                serverLevel, caster, seq.center, FIELD_RADIUS, 3.0D);

        for (LivingEntity target : targets) {
            // Clear i-frames between waves so no Gentle Fist strike is swallowed.
            resetInvulnerableTime(target);

            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(caster, caster), waveDamage);

            if (isFinisher) {
                Vec3 push = computeWaveKnockback(seq.center, target.position(), waveIndex);
                JutsuCombatHelper.applyVelocity(target, push, true);
            } else {
                target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
                target.needsSync = true;
            }

            if (target instanceof Player targetPlayer) {
                INinjaData targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
                if (targetData != null) {
                    targetData.setChakra(Math.max(0.0F, targetData.getChakra() - chakraBurn));
                    if (isFinisher) {
                        targetPlayer.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true));
                        targetPlayer.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, true));
                    }
                }
            } else {
                if (isFinisher) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, true));
                } else {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 16, 1, false, false));
                }
            }

            serverLevel.sendParticles(isFinisher ? BAGUA_WHITE : BAGUA_CYAN,
                    target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                    isFinisher ? 18 : 6, 0.25D, 0.35D, 0.25D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (isFinisher) {
            PacketHandler.sendToTrackingAndSelf(
                    new ClientCameraShakePacket(0.75F, 12, seq.center.add(0.0D, 1.0D, 0.0D), 18.0F), caster);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_SEQUENCES.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<ActivePalmsSequence> it = ACTIVE_SEQUENCES.iterator();
        while (it.hasNext()) {
            ActivePalmsSequence seq = it.next();
            seq.ticksElapsed++;
            Player caster = server.getPlayerList().getPlayer(seq.casterUuid);
            if (caster == null || !caster.isAlive() || caster.level().dimension() != seq.dimension) {
                it.remove();
                continue;
            }
            if (!(caster.level() instanceof ServerLevel serverLevel)) {
                it.remove();
                continue;
            }
            while (seq.nextWaveIndex < WAVE_TICKS.length && seq.ticksElapsed >= WAVE_TICKS[seq.nextWaveIndex]) {
                executeWave(serverLevel, caster, seq, seq.nextWaveIndex);
                seq.nextWaveIndex++;
            }
            if (seq.nextWaveIndex >= WAVE_TICKS.length || seq.ticksElapsed >= SEQUENCE_DURATION_TICKS) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        ACTIVE_SEQUENCES.removeIf(seq -> seq.casterUuid.equals(uuid));
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_SEQUENCES.clear();
    }
}
