package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bansho Ten'in (Universal Pull).
 * Pre-validates a living non-ally target along the caster's gaze (22m..28m) before
 * charging chakra or triggering cooldown. Pulls primary + up to 2 nearby secondary
 * enemies safely in front of the caster (zero block grief) and applies 5s (100t)
 * shared lockout on {@code shinra}.
 */
public class BanshoTeninAbility extends Ability implements Ability.Cooldown {

    public static final Identifier BANSHO_TENIN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bansho_tenin");

    public static final float CHAKRA_COST = 55.0F;
    public static final float STAMINA_COST = 8.0F;
    public static final int COOLDOWN_TICKS = 160;
    public static final float BASE_DAMAGE = 14.0F;
    public static final double BASE_RANGE = 22.0D;
    public static final double MAX_RANGE = 28.0D;
    public static final double SECONDARY_RADIUS = 3.0D;
    public static final int MAX_SECONDARY_TARGETS = 2;
    public static final int VISUAL_LIFE_TICKS = 18;

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.ANBU;
    }

    @Override
    public String getRequiredClanPath() {
        return "uchiha";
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

    public static double computeRange(int mastery) {
        return BASE_RANGE + (MAX_RANGE - BASE_RANGE) * Ability.getMasteryProgress(mastery);
    }

    @Nullable
    private LivingEntity findPrimaryTarget(Player player, INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double range = computeRange(mastery);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB scan = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5D);
        List<LivingEntity> candidates = player.level().getEntitiesOfClass(LivingEntity.class, scan,
                e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e)
                        && e.distanceToSqr(player) <= range * range);
        return candidates.stream()
                .filter(e -> {
                    Vec3 to = e.getEyePosition().subtract(eye);
                    double len = to.length();
                    if (len < 1.0E-4D) {
                        return false;
                    }
                    double dot = to.normalize().dot(look);
                    return dot >= 0.72D;
                })
                .min(Comparator.comparingDouble(e -> {
                    Vec3 to = e.getEyePosition().subtract(eye).normalize();
                    return (1.0D - to.dot(look)) * 100.0D + e.distanceTo(player) * 0.25D;
                }))
                .orElse(null);
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (player == null || player.level().isClientSide()) {
            return true;
        }
        if (findPrimaryTarget(player, ninjaData) == null) {
            player.sendOverlayMessage(Component.translatable("jutsu.bansho_tenin.no_target")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        LivingEntity primary = findPrimaryTarget(player, ninjaData);
        if (primary == null) {
            player.sendOverlayMessage(Component.translatable("jutsu.bansho_tenin.no_target")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float damage = this.getDamage() * getPowerMultiplier(mastery);

        List<LivingEntity> victims = new ArrayList<>();
        victims.add(primary);
        AABB secondaryBox = primary.getBoundingBox().inflate(SECONDARY_RADIUS);
        serverLevel.getEntitiesOfClass(LivingEntity.class, secondaryBox,
                        e -> e.isAlive() && e != player && e != primary && !ShadowCloneEntity.areAllies(player, e))
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(primary)))
                .limit(MAX_SECONDARY_TARGETS)
                .forEach(victims::add);

        Vec3 lookFlat = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        Vec3 dir = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 destination = resolveSafePullPos(serverLevel, player.position(), dir);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.AKATSUKI_LEADER_GRAVITY_PULL.get(),
                SoundSource.PLAYERS, 1.25F, 1.05F);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, primary.getX(), primary.getY() + 0.9D, primary.getZ(),
                JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL, VISUAL_LIFE_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        Vec3 originPos = player.position().add(dir.scale(1.6D)).add(0.0D, 1.0D, 0.0D);
        fx.setOriginPos((float) originPos.x, (float) originPos.y, (float) originPos.z);
        serverLevel.addFreshEntity(fx);

        for (LivingEntity victim : victims) {
            Vec3 pull = destination.subtract(victim.position());
            Vec3 pullVel = new Vec3(pull.x * 0.34D, Math.max(0.24D, Math.min(0.65D, pull.y * 0.25D + 0.24D)), pull.z * 0.34D);
            victim.setDeltaMovement(pullVel);
            victim.needsSync = true;
            victim.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(damage, victim));
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 0, false, true));
        }

        DevaPathLockoutHelper.applySiblingLockout(ninjaData, this.getTranslationKey());
    }

    private static Vec3 resolveSafePullPos(ServerLevel level, Vec3 casterPos, Vec3 lookDir) {
        Vec3 candidate = casterPos.add(lookDir.scale(2.2D));
        BlockPos bp = BlockPos.containing(candidate);
        if (!level.getBlockState(bp).isSolid() && !level.getBlockState(bp.above()).isSolid()) {
            return candidate;
        }
        return casterPos.add(lookDir.scale(1.2D)).add(0.0D, 0.2D, 0.0D);
    }
}
