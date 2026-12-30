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
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Nara Clan Kage Secret Technique: Shadow Sewing Technique (Kage Nui).
 * Extends branched 3D shadow spears from the caster's feet to up to 8 enemies
 * within 20.0m in a devastating two-stage execution:
 * <ul>
 *   <li>Stage 1 ({@code t=0}, Impalement): 28.0 piercing shadow damage + 60t pin (boss: 30t Slowness II) + Weakness I</li>
 *   <li>Stage 2 ({@code t=24}, Shadow Shatter): 22.0 additional piercing damage to surviving pinned targets</li>
 * </ul>
 * Pre-existing {@code Slowness} / {@code shadow_possession} before Stage 1 grants a snapshotted
 * {@code x1.30} finisher bonus on both stages (total 65.0 base damage). Kills trigger a 3.5m shadow shock burst.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShadowSewingAbility extends Ability implements Ability.Cooldown {

    public static final Identifier SHADOW_POSSESSION_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_possession");
    public static final Identifier SHADOW_STRANGLE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_strangle");

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 120.0F;
    public static final float STAMINA_COST = 0.0F;
    public static final int COOLDOWN_TICKS = 400;
    public static final float STAGE1_BASE_DAMAGE = 28.0F;
    public static final float STAGE2_BASE_DAMAGE = 22.0F;
    public static final float BASE_DAMAGE = 50.0F;
    public static final int STAGE2_DELAY_TICKS = 24;
    public static final double RANGE = 20.0D;
    public static final int MAX_TARGETS = 8;
    public static final float COMBO_MULTIPLIER = 1.30F;
    public static final int PIN_TICKS = 60;
    public static final int BOSS_PIN_TICKS = 30;
    public static final int VISUAL_LIFE_TICKS = 54;
    public static final float BOSS_HEALTH_THRESHOLD = 100.0F;
    public static final double EXECUTION_BURST_RADIUS = 3.5D;

    private static final DustParticleOptions SHADOW_INK = new DustParticleOptions(0xFF09090F, 1.55F);
    private static final DustParticleOptions SHADOW_INDIGO = new DustParticleOptions(0xFF7C4DFF, 1.45F);

    private static final List<PendingShatter> PENDING_SHATTERS = new ArrayList<>();
    private static final java.lang.reflect.Field INVULNERABLE_TIME_FIELD = resolveInvulnerableTimeField();

    @Nullable
    private static java.lang.reflect.Field resolveInvulnerableTimeField() {
        try {
            java.lang.reflect.Field field = net.minecraft.world.entity.Entity.class.getDeclaredField("invulnerableTime");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            ShinobiMod.LOGGER.warn("Could not access Entity.invulnerableTime for Shadow Sewing Stage 2 reset", e);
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

    private record TargetSnapshot(UUID targetUuid, Vec3 lastPos, boolean hadComboCondition) {
    }

    private static final class PendingShatter {
        final UUID casterUuid;
        final ResourceKey<Level> dimension;
        final Vec3 origin;
        final float stage2BaseDamage;
        final List<TargetSnapshot> targets;
        int ticksRemaining;

        PendingShatter(UUID casterUuid, ResourceKey<Level> dimension, Vec3 origin,
                       float stage2BaseDamage, List<TargetSnapshot> targets, int delayTicks) {
            this.casterUuid = casterUuid;
            this.dimension = dimension;
            this.origin = origin;
            this.stage2BaseDamage = stage2BaseDamage;
            this.targets = targets;
            this.ticksRemaining = delayTicks;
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
     * Pure helper: computes Stage 1 piercing damage with snapshotted Nara combo bonus.
     */
    public static float computeStage1Damage(float totalBaseDamage, boolean hadComboBeforeStage1) {
        float ratio = STAGE1_BASE_DAMAGE / BASE_DAMAGE;
        float stage1 = totalBaseDamage * ratio;
        return hadComboBeforeStage1 ? stage1 * COMBO_MULTIPLIER : stage1;
    }

    /**
     * Pure helper: computes Stage 2 shadow shatter damage using the Stage 1 combo snapshot.
     */
    public static float computeStage2Damage(float totalBaseDamage, boolean hadComboBeforeStage1) {
        float ratio = STAGE2_BASE_DAMAGE / BASE_DAMAGE;
        float stage2 = totalBaseDamage * ratio;
        return hadComboBeforeStage1 ? stage2 * COMBO_MULTIPLIER : stage2;
    }

    /**
     * Pure helper: computes total piercing shadow damage across both stages with Nara combo bonus.
     */
    public static float computeDamage(float baseDamage, boolean isSlowedOrBound) {
        return isSlowedOrBound ? baseDamage * COMBO_MULTIPLIER : baseDamage;
    }

    /**
     * Pure helper: returns pin duration in ticks (30t for boss/elite, 60t for normal targets).
     */
    public static int computePinDuration(boolean isBossOrElite) {
        return isBossOrElite ? BOSS_PIN_TICKS : PIN_TICKS;
    }

    public static double computeRange(int mastery) {
        return RANGE * (1.0D + 0.40D * Ability.getMasteryProgress(mastery));
    }

    public static int computePinDuration(int mastery, boolean isBossOrElite) {
        return Ability.getScaledDurationTicks(computePinDuration(isBossOrElite), mastery, 0.50D);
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
                serverLevel, player, origin, RANGE, 6.0D);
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
            if (ninjaData != null) {
                this.refundActualChakraCost(player, ninjaData);
                ninjaData.getCooldownEvents().remove(this.getTranslationKey());
            }
            return;
        }

        int count = Math.min(MAX_TARGETS, candidates.size());
        float totalBaseDamage = this.getDamage(ninjaData);
        boolean anyCombo = false;
        List<TargetSnapshot> stage2Targets = new ArrayList<>(count);

        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.SHADOW_SEWING.get(), SoundSource.PLAYERS, 1.50F, 0.96F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.55F, 10, origin.add(0.0D, 1.0D, 0.0D), 22.0F), player);

        for (int i = 0; i < count; i++) {
            LivingEntity target = candidates.get(i);
            Vec3 targetPos = target.position();
            // Snapshot combo eligibility BEFORE applying Stage 1 Slowness V so Stage 2 never self-triggers.
            boolean hadComboBeforeStage1 = target.hasEffect(MobEffects.SLOWNESS);
            boolean isBossOrElite = target.getMaxHealth() >= BOSS_HEALTH_THRESHOLD
                    || !target.canUsePortal(false);
            int pinDuration = computePinDuration(isBossOrElite);
            float stage1Damage = computeStage1Damage(totalBaseDamage, hadComboBeforeStage1);

            if (hadComboBeforeStage1) {
                anyCombo = true;
            }

            // Spawn fixed-coordinate 3D shadow sewing spear visual with caster root origin.
            JutsuVisualEffectEntity vis = JutsuVisualEffectEntity.create(
                    serverLevel, targetPos.x, targetPos.y, targetPos.z,
                    JutsuVisualEffectEntity.TYPE_SHADOW_SEWING, VISUAL_LIFE_TICKS, player.getYRot());
            vis.setCasterUUID(player.getUUID());
            vis.setOriginPos((float) origin.x, (float) origin.y, (float) origin.z);
            serverLevel.addFreshEntity(vis);

            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(stage1Damage, target));

            if (!target.isAlive()) {
                triggerExecutionBurst(serverLevel, player, targetPos);
                continue;
            }

            if (isBossOrElite) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, pinDuration, 1, false, true));
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, pinDuration, 4, false, true));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true));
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

            serverLevel.sendParticles(hadComboBeforeStage1 ? SHADOW_INDIGO : SHADOW_INK,
                    targetPos.x, targetPos.y + target.getBbHeight() * 0.55D, targetPos.z,
                    hadComboBeforeStage1 ? 22 : 12, 0.32D, 0.48D, 0.32D, 0.03D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            stage2Targets.add(new TargetSnapshot(target.getUUID(), targetPos, hadComboBeforeStage1));
        }

        if (!stage2Targets.isEmpty()) {
            PENDING_SHATTERS.add(new PendingShatter(
                    player.getUUID(), serverLevel.dimension(), origin, totalBaseDamage, stage2Targets, STAGE2_DELAY_TICKS));
        }

        if (anyCombo) {
            serverLevel.playSound(null, player.blockPosition(),
                    ShinobiSounds.NEEDLE_HIT.get(), SoundSource.PLAYERS, 1.25F, 1.32F);
            player.sendOverlayMessage(Component.translatable("jutsu.shadow_sewing.combo")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    private static void executeStage2Shatter(ServerLevel serverLevel, Player caster, PendingShatter shatter) {
        serverLevel.playSound(null, caster.blockPosition(),
                ShinobiSounds.SHADOW_STRANGLE.get(), SoundSource.PLAYERS, 1.45F, 0.72F);
        serverLevel.playSound(null, caster.blockPosition(),
                ShinobiSounds.NEEDLE_HIT.get(), SoundSource.PLAYERS, 1.15F, 0.85F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.75F, 10, shatter.origin.add(0.0D, 1.0D, 0.0D), 22.0F), caster);

        for (TargetSnapshot snap : shatter.targets) {
            if (!(serverLevel.getEntity(snap.targetUuid()) instanceof LivingEntity target) || !target.isAlive()) {
                continue;
            }
            resetInvulnerableTime(target);
            float stage2Damage = computeStage2Damage(shatter.stage2BaseDamage, snap.hadComboCondition());
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(caster, caster),
                    JutsuCombatHelper.scalePvpDamage(stage2Damage, target));

            Vec3 tPos = target.position();
            if (!target.isAlive()) {
                triggerExecutionBurst(serverLevel, caster, tPos);
            } else {
                // Slight inward/downward shadow yank on shatter
                Vec3 toCaster = shatter.origin.subtract(tPos);
                Vec3 horiz = new Vec3(toCaster.x, 0.0D, toCaster.z);
                Vec3 pull = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize().scale(0.28D) : Vec3.ZERO;
                JutsuCombatHelper.applyVelocity(target, new Vec3(pull.x, -0.22D, pull.z), false);
            }

            serverLevel.sendParticles(SHADOW_INDIGO,
                    tPos.x, tPos.y + target.getBbHeight() * 0.6D, tPos.z,
                    24, 0.42D, 0.55D, 0.42D, 0.08D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(SHADOW_INK,
                    tPos.x, tPos.y + target.getBbHeight() * 0.4D, tPos.z,
                    18, 0.45D, 0.35D, 0.45D, 0.06D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    private static void triggerExecutionBurst(ServerLevel serverLevel, Player caster, Vec3 pos) {
        serverLevel.sendParticles(SHADOW_INDIGO,
                pos.x, pos.y + 0.8D, pos.z,
                32, 0.9D, 0.65D, 0.9D, 0.14D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(SHADOW_INK,
                pos.x, pos.y + 0.5D, pos.z,
                26, 1.0D, 0.45D, 1.0D, 0.10D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        List<LivingEntity> nearby = JutsuCombatHelper.findHostileTargetsInRadius(
                serverLevel, caster, pos, EXECUTION_BURST_RADIUS, 2.5D);
        for (LivingEntity bystander : nearby) {
            bystander.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_SHATTERS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<PendingShatter> it = PENDING_SHATTERS.iterator();
        while (it.hasNext()) {
            PendingShatter shatter = it.next();
            shatter.ticksRemaining--;
            if (shatter.ticksRemaining > 0) {
                continue;
            }
            Player caster = server.getPlayerList().getPlayer(shatter.casterUuid);
            if (caster != null && caster.isAlive()
                    && caster.level().dimension() == shatter.dimension
                    && caster.level() instanceof ServerLevel serverLevel) {
                executeStage2Shatter(serverLevel, caster, shatter);
            }
            it.remove();
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        PENDING_SHATTERS.removeIf(s -> s.casterUuid.equals(uuid));
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING_SHATTERS.clear();
    }
}
