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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Bansho Ten'in (Universal Pull).
 * Uses a 10-tick server-guided pull session so targets smoothly and reliably travel
 * to 2.2 blocks in front of the caster (shared helper usable by AkatsukiLeaderBossEntity).
 * Requires Rinnegan at KAGE rank (or explicit boss-defeat unlock).
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class BanshoTeninAbility extends Ability implements Ability.Cooldown {

    public static final Identifier BANSHO_TENIN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bansho_tenin");

    public static final float CHAKRA_COST = 55.0F;
    public static final float STAMINA_COST = 8.0F;
    public static final int COOLDOWN_TICKS = 160;
    public static final float BASE_DAMAGE = 14.0F;
    public static final double BASE_RANGE = 22.0D;
    public static final double MAX_RANGE = 34.0D;
    public static final double SECONDARY_RADIUS = 3.0D;
    public static final double MAX_SECONDARY_RADIUS = 5.0D;
    public static final int MAX_SECONDARY_TARGETS = 2;
    public static final int TOP_SECONDARY_TARGETS = 4;
    public static final int BASE_DEBUFF_TICKS = 30;
    public static final int GUIDED_PULL_TICKS = 10;
    public static final int VISUAL_LIFE_TICKS = 18;

    private static final List<GuidedPullSession> ACTIVE_PULLS = new ArrayList<>();

    private static final class GuidedPullSession {
        final ServerLevel level;
        final UUID casterUuid;
        final UUID victimUuid;
        final Vec3 destinationOffsetDir;
        int ticksRemaining;

        GuidedPullSession(ServerLevel level, UUID casterUuid, UUID victimUuid, Vec3 dir, int ticks) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.victimUuid = victimUuid;
            this.destinationOffsetDir = dir;
            this.ticksRemaining = ticks;
        }
    }

    /**
     * Starts a guided multi-tick pull session toward 2.2 blocks in front of {@code caster}.
     * Shared by player {@link BanshoTeninAbility} and {@code AkatsukiLeaderBossEntity}.
     */
    public static void startGuidedPull(ServerLevel level, LivingEntity caster, LivingEntity victim, int ticks) {
        Vec3 lookFlat = new Vec3(caster.getLookAngle().x, 0.0D, caster.getLookAngle().z);
        Vec3 dir = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        ACTIVE_PULLS.removeIf(s -> s.victimUuid.equals(victim.getUUID()));
        ACTIVE_PULLS.add(new GuidedPullSession(level, caster.getUUID(), victim.getUUID(), dir, Math.max(1, ticks)));
    }

    /**
     * Pure deterministic step velocity guiding a victim toward {@code destination}.
     */
    public static Vec3 computeGuidedPullVelocity(Vec3 victimPos, Vec3 destination) {
        Vec3 delta = destination.subtract(victimPos);
        double horizDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double speed = Math.min(1.45D, Math.max(0.35D, horizDist * 0.42D));
        double vx = horizDist > 1.0E-4D ? (delta.x / horizDist) * speed : 0.0D;
        double vz = horizDist > 1.0E-4D ? (delta.z / horizDist) * speed : 0.0D;
        double vy = Math.max(0.10D, Math.min(0.42D, delta.y * 0.30D + 0.14D));
        return new Vec3(vx, vy, vz);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_PULLS.isEmpty()) {
            return;
        }
        for (int i = ACTIVE_PULLS.size() - 1; i >= 0; i--) {
            GuidedPullSession s = ACTIVE_PULLS.get(i);
            var caster = s.level.getEntity(s.casterUuid);
            var victim = s.level.getEntity(s.victimUuid);
            if (!(caster instanceof LivingEntity c) || !c.isAlive()
                    || !(victim instanceof LivingEntity v) || !v.isAlive()) {
                ACTIVE_PULLS.remove(i);
                continue;
            }
            Vec3 dest = resolveSafePullPos(s.level, c.position(), s.destinationOffsetDir);
            double distSq = v.position().distanceToSqr(dest);
            if (distSq <= 1.2D || s.ticksRemaining <= 1) {
                v.setDeltaMovement(0.0D, 0.08D, 0.0D);
                v.needsSync = true;
                ACTIVE_PULLS.remove(i);
                continue;
            }
            Vec3 vel = computeGuidedPullVelocity(v.position(), dest);
            v.fallDistance = 0.0F;
            v.setDeltaMovement(vel);
            v.needsSync = true;
            s.ticksRemaining--;
        }
    }

    public static void clearActivePulls() {
        ACTIVE_PULLS.clear();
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
        return "uchiha";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(RinneganAbility.RINNEGAN_ID);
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

    public static double computeSecondaryRadius(int mastery) {
        return SECONDARY_RADIUS + (MAX_SECONDARY_RADIUS - SECONDARY_RADIUS) * Ability.getMasteryProgress(mastery);
    }

    public static int computeMaxSecondaryTargets(int mastery) {
        return (int) Math.round(MAX_SECONDARY_TARGETS
                + (TOP_SECONDARY_TARGETS - MAX_SECONDARY_TARGETS) * Ability.getMasteryProgress(mastery));
    }

    public static int computeDebuffTicks(int mastery) {
        return Ability.getScaledDurationTicks(BASE_DEBUFF_TICKS, mastery, 0.60D);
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
                    return to.normalize().dot(look) >= 0.72D;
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
        double secRadius = computeSecondaryRadius(mastery);
        int maxSec = computeMaxSecondaryTargets(mastery);
        int debuffTicks = computeDebuffTicks(mastery);

        List<LivingEntity> victims = new ArrayList<>();
        victims.add(primary);
        AABB secondaryBox = primary.getBoundingBox().inflate(secRadius);
        serverLevel.getEntitiesOfClass(LivingEntity.class, secondaryBox,
                        e -> e.isAlive() && e != player && e != primary && !ShadowCloneEntity.areAllies(player, e))
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(primary)))
                .limit(maxSec)
                .forEach(victims::add);

        Vec3 lookFlat = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        Vec3 dir = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.AKATSUKI_LEADER_GRAVITY_PULL.get(),
                SoundSource.PLAYERS, 1.25F, 1.05F);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, primary.getX(), primary.getY() + 0.9D, primary.getZ(),
                JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL, VISUAL_LIFE_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        Vec3 originPos = player.position().add(dir.scale(1.6D)).add(0.0D, 1.0D, 0.0D);
        fx.setOriginPos((float) originPos.x, (float) originPos.y, (float) originPos.z);
        serverLevel.addFreshEntity(fx);

        // Apply damage + debuffs FIRST, then start 10-tick guided pull session so hurt() never overrides pull
        for (LivingEntity victim : victims) {
            victim.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(damage, victim));
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, debuffTicks, 1, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, debuffTicks, 0, false, true));
            startGuidedPull(serverLevel, player, victim, GUIDED_PULL_TICKS);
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
