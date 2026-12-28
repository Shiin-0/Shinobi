package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Nara Clan Kage Secret Technique: Shadow Sewing Technique (Kage Nui).
 * Extends branched 3D shadow spears from the caster's feet to up to 5 enemies
 * within 16.0m, pinning normal targets for 50 ticks (boss/elite targets for 25 ticks).
 * Deals 1.30x finisher damage to targets already under Slowness / Shadow Possession.
 */
public class ShadowSewingAbility extends Ability implements Ability.Cooldown {

    public static final Identifier SHADOW_POSSESSION_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_possession");
    public static final Identifier SHADOW_STRANGLE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_strangle");

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 115.0F;
    public static final float STAMINA_COST = 0.0F;
    public static final int COOLDOWN_TICKS = 380;
    public static final float BASE_DAMAGE = 32.0F;
    public static final double RANGE = 16.0D;
    public static final int MAX_TARGETS = 5;
    public static final float COMBO_MULTIPLIER = 1.30F;
    public static final int PIN_TICKS = 50;
    public static final int BOSS_PIN_TICKS = 25;
    public static final int VISUAL_LIFE_TICKS = 50;
    public static final float BOSS_HEALTH_THRESHOLD = 100.0F;

    private static final DustParticleOptions SHADOW_INK = new DustParticleOptions(0xFF09090F, 1.35F);
    private static final DustParticleOptions SHADOW_INDIGO = new DustParticleOptions(0xFF7C4DFF, 1.15F);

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
        return "nara";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(SHADOW_POSSESSION_ID, SHADOW_STRANGLE_ID);
    }

    @Override
    public int getRequiredMastery() {
        return REQUIRED_PREREQ_MASTERY;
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
     * Pure helper: computes final piercing shadow damage with Nara combo bonus.
     */
    public static float computeDamage(float baseDamage, boolean isSlowedOrBound) {
        return isSlowedOrBound ? baseDamage * COMBO_MULTIPLIER : baseDamage;
    }

    /**
     * Pure helper: returns pin duration in ticks (25t for boss/elite, 50t for normal targets).
     */
    public static int computePinDuration(boolean isBossOrElite) {
        return isBossOrElite ? BOSS_PIN_TICKS : PIN_TICKS;
    }

    /**
     * Pure helper: selects up to {@value #MAX_TARGETS} targets prioritizing the caster's aim cone,
     * then proximity within {@value #RANGE}.
     */
    public static List<Vec3> selectTargetPositions(Vec3 origin, Vec3 lookDir, List<Vec3> candidates) {
        Vec3 normLook = lookDir.lengthSqr() > 1.0E-6D ? lookDir.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        double maxDistSqr = RANGE * RANGE;
        List<Vec3> inRange = new ArrayList<>();
        for (Vec3 pos : candidates) {
            if (pos != null && pos.distanceToSqr(origin) <= maxDistSqr) {
                inRange.add(pos);
            }
        }
        inRange.sort(Comparator.comparingDouble(pos -> {
            Vec3 to = pos.subtract(origin);
            double dist = to.length();
            double dot = dist > 1.0E-4D ? normLook.dot(to.scale(1.0D / dist)) : 1.0D;
            // Prioritize forward cone (dot >= 0.35), then closest distance.
            double conePenalty = dot >= 0.35D ? 0.0D : 20.0D;
            return conePenalty + dist;
        }));
        if (inRange.size() > MAX_TARGETS) {
            return List.copyOf(inRange.subList(0, MAX_TARGETS));
        }
        return List.copyOf(inRange);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("nara"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Nara").withStyle(ChatFormatting.DARK_GRAY)));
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

        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle();
        Vec3 normLook = look.lengthSqr() > 1.0E-6D ? look.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

        List<LivingEntity> candidates = JutsuCombatHelper.findHostileTargetsInRadius(
                serverLevel, player, origin, RANGE, 5.0D);
        candidates.sort(Comparator.comparingDouble(target -> {
            Vec3 to = target.position().subtract(origin);
            double dist = to.length();
            double dot = dist > 1.0E-4D ? normLook.dot(to.scale(1.0D / dist)) : 1.0D;
            double conePenalty = dot >= 0.35D ? 0.0D : 20.0D;
            return conePenalty + dist;
        }));

        if (candidates.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("jutsu.shadow_sewing.no_targets")
                    .withStyle(ChatFormatting.DARK_GRAY));
            // Refund chakra and reset cooldown when no target is in range.
            if (ninjaData != null && !player.getAbilities().instabuild) {
                ninjaData.addChakra(this.getChakraCost());
                ninjaData.getCooldownEvents().remove(this.getTranslationKey());
            }
            return;
        }

        int count = Math.min(MAX_TARGETS, candidates.size());
        float baseDamage = this.getDamage(ninjaData);
        boolean anyCombo = false;

        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.SHADOW_SEWING.get(), SoundSource.PLAYERS, 1.4F, 0.98F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.45F, 8, origin.add(0.0D, 1.0D, 0.0D), 18.0F), player);

        for (int i = 0; i < count; i++) {
            LivingEntity target = candidates.get(i);
            Vec3 targetPos = target.position();
            boolean isCombo = target.hasEffect(MobEffects.SLOWNESS);
            boolean isBossOrElite = target.getMaxHealth() >= BOSS_HEALTH_THRESHOLD
                    || !target.canUsePortal(false);
            int pinDuration = computePinDuration(isBossOrElite);
            float finalDamage = computeDamage(baseDamage, isCombo);

            if (isCombo) {
                anyCombo = true;
            }

            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player), finalDamage);

            if (isBossOrElite) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, pinDuration, 1, false, true));
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, pinDuration, 3, false, true));
                // Periodically anchor vertical jump motion for normal targets during the 50t pin.
                target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
                target.needsSync = true;
                if (ninjaData != null) {
                    final LivingEntity pinned = target;
                    for (int step = 1; step <= pinDuration / 5; step++) {
                        ninjaData.scheduleDelayedTickEvent(p -> {
                            if (pinned.isAlive()) {
                                pinned.setDeltaMovement(0.0D, Math.min(0.0D, pinned.getDeltaMovement().y), 0.0D);
                                pinned.needsSync = true;
                            }
                        }, step * 5);
                    }
                }
            }

            // Spawn fixed-coordinate 3D shadow sewing spear visual with caster root origin.
            JutsuVisualEffectEntity vis = JutsuVisualEffectEntity.create(
                    serverLevel, targetPos.x, targetPos.y, targetPos.z,
                    JutsuVisualEffectEntity.TYPE_SHADOW_SEWING, VISUAL_LIFE_TICKS, player.getYRot());
            vis.setCasterUUID(player.getUUID());
            vis.setOriginPos((float) origin.x, (float) origin.y, (float) origin.z);
            serverLevel.addFreshEntity(vis);

            serverLevel.sendParticles(isCombo ? SHADOW_INDIGO : SHADOW_INK,
                    targetPos.x, targetPos.y + target.getBbHeight() * 0.55D, targetPos.z,
                    isCombo ? 18 : 10, 0.30D, 0.45D, 0.30D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        if (anyCombo) {
            serverLevel.playSound(null, player.blockPosition(),
                    ShinobiSounds.NEEDLE_HIT.get(), SoundSource.PLAYERS, 1.15F, 1.35F);
            player.sendOverlayMessage(Component.translatable("jutsu.shadow_sewing.combo")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
