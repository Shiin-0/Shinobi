package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.projectile.HiraishinKunaiEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wandering Shinobi Kage Secret Technique: Flying Thunder God — Guiding Thunder (Hiraishin: Dorai).
 * Opens a 4.5-second (90t) oriented 6.5m x 5.0m space-time seal barrier 3.0m ahead of the caster:
 * <ul>
 *   <li>Stage 1 ({@code t=0}): Dimensional tear shock across forward 8.0m (18.0 base damage + knockback)</li>
 *   <li>Stage 2 ({@code t=1..89}): Absorbs up to 8 hostile projectiles and redirects them as 3.5m blasts
 *       (x1.30 damage, min 16.0, capped at 36.0) prioritizing Hiraishin marker (64m) &rarr; nearby enemy (24m)
 *       &rarr; forward normal. Anti-loop tag prevents infinite ping-pong between two barriers.
 *       Direct enemy contact takes 6.0 slash damage (20t cooldown).</li>
 *   <li>Stage 3 ({@code t=90}): Collapse discharge forward 9.5m (or at active Hiraishin marker within 32m):
 *       24.0 + min(18.0, absorbed x 6.0) base damage (42.0 base / 60.0 at 3+ absorbed).</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class GuidingThunderAbility extends Ability implements Ability.Cooldown {

    public static final Identifier HIRAISHIN_LEVEL_TWO_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hiraishin_level_two");

    public static final String REDIRECTED_TAG = "shinobi_guiding_thunder_redirected";

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 125.0F;
    public static final float STAMINA_COST = 15.0F;
    public static final int COOLDOWN_TICKS = 400;
    public static final float BASE_DAMAGE = 42.0F; // 18.0 + 24.0 (0 absorbed); up to 60.0 at 3+ absorbed

    public static final float OPENING_BASE_DAMAGE = 18.0F;
    public static final float FINALE_BASE_DAMAGE = 24.0F;
    public static final float ABSORBED_BONUS_PER_PROJECTILE = 6.0F;
    public static final float MAX_ABSORBED_FINALE_BONUS = 18.0F;
    public static final float REDIRECT_MULTIPLIER = 1.30F;
    public static final float REDIRECT_MIN_DAMAGE = 16.0F;
    public static final float REDIRECT_MAX_DAMAGE = 36.0F;
    public static final float CONTACT_SLASH_DAMAGE = 6.0F;

    public static final int MAX_ABSORBED_PROJECTILES = 8;
    public static final int CONTACT_COOLDOWN_TICKS = 20;
    public static final int DURATION_TICKS = 90;
    public static final int VISUAL_LIFE_TICKS = 94;

    public static final double PLACE_OFFSET_FORWARD = 3.0D;
    public static final double BARRIER_HALF_WIDTH = 3.4D;
    public static final double BARRIER_HEIGHT = 5.2D;
    public static final double BARRIER_HALF_DEPTH = 1.1D;
    public static final double OPENING_RANGE = 8.0D;
    public static final double FINALE_RANGE = 9.5D;
    public static final double REDIRECT_BLAST_RADIUS = 3.5D;
    public static final double REDIRECT_MARKER_RANGE = 64.0D;
    public static final double FINALE_MARKER_RANGE = 32.0D;
    public static final double REDIRECT_ENEMY_RANGE = 24.0D;

    private static final DustParticleOptions GOLD_SEAL = new DustParticleOptions(0xFFFFD166, 1.35F);
    private static final DustParticleOptions CYAN_RIFT = new DustParticleOptions(0xFF38BDF8, 1.50F);

    private static final Map<UUID, ActiveBarrier> ACTIVE_BARRIERS = new ConcurrentHashMap<>();

    private static final class ActiveBarrier {
        final UUID ownerUuid;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final Vec3 forward;
        final Vec3 right;
        final float yaw;
        final float totalScaledDamage;
        final Map<UUID, Integer> contactCooldowns = new ConcurrentHashMap<>();
        int absorbedCount;
        int ticksElapsed;

        ActiveBarrier(UUID ownerUuid, ResourceKey<Level> dimension, Vec3 center, Vec3 forward,
                      Vec3 right, float yaw, float totalScaledDamage) {
            this.ownerUuid = ownerUuid;
            this.dimension = dimension;
            this.center = center;
            this.forward = forward;
            this.right = right;
            this.yaw = yaw;
            this.totalScaledDamage = totalScaledDamage;
            this.absorbedCount = 0;
            this.ticksElapsed = 0;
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
        return "shinobi";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(HIRAISHIN_LEVEL_TWO_ID);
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
     * Pure helper: computes finale base damage including absorbed projectile bonus (capped at +18.0).
     */
    public static float computeFinaleBaseDamage(int absorbedCount) {
        int clamped = Math.max(0, Math.min(MAX_ABSORBED_PROJECTILES, absorbedCount));
        float bonus = Math.min(MAX_ABSORBED_FINALE_BONUS, clamped * ABSORBED_BONUS_PER_PROJECTILE);
        return FINALE_BASE_DAMAGE + bonus;
    }

    /**
     * Pure helper: computes total base damage (opening 18.0 + finale).
     */
    public static float computeTotalBaseDamage(int absorbedCount) {
        return OPENING_BASE_DAMAGE + computeFinaleBaseDamage(absorbedCount);
    }

    /**
     * Pure helper: computes redirected blast damage (x1.30 source damage, min 16.0, max 36.0).
     */
    public static float computeRedirectDamage(float sourceDamage) {
        float scaled = Math.max(0.0F, sourceDamage) * REDIRECT_MULTIPLIER;
        return Math.max(REDIRECT_MIN_DAMAGE, Math.min(REDIRECT_MAX_DAMAGE, scaled));
    }

    /**
     * Pure helper: checks whether {@code pos} lies inside the oriented barrier plane volume.
     */
    public static boolean isInsideBarrierPlane(Vec3 center, Vec3 forward, Vec3 right, Vec3 pos) {
        if (pos.y < center.y - 0.5D || pos.y > center.y + BARRIER_HEIGHT) {
            return false;
        }
        Vec3 rel = pos.subtract(center);
        double alongRight = Math.abs(rel.x * right.x + rel.z * right.z);
        double alongForward = Math.abs(rel.x * forward.x + rel.z * forward.z);
        return alongRight <= BARRIER_HALF_WIDTH && alongForward <= BARRIER_HALF_DEPTH;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null
                || !ninjaData.getClan().getPath().equalsIgnoreCase("shinobi"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Wandering Shinobi").withStyle(ChatFormatting.GOLD)));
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

        // At most one active barrier per caster.
        ACTIVE_BARRIERS.remove(player.getUUID());

        float yaw = player.getYRot();
        double rad = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad)).normalize();
        Vec3 right = new Vec3(Math.cos(rad), 0.0D, Math.sin(rad)).normalize();
        Vec3 center = player.position().add(forward.scale(PLACE_OFFSET_FORWARD));
        float totalScaledDamage = this.getDamage(ninjaData);
        float openingDmg = totalScaledDamage * (OPENING_BASE_DAMAGE / BASE_DAMAGE);

        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.GUIDING_THUNDER.get(), SoundSource.PLAYERS, 1.55F, 1.0F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.68F, 10, center.add(0.0D, 2.0D, 0.0D), 22.0F), player);

        JutsuVisualEffectEntity barrierVis = JutsuVisualEffectEntity.create(
                serverLevel, center.x, center.y, center.z,
                JutsuVisualEffectEntity.TYPE_GUIDING_THUNDER, VISUAL_LIFE_TICKS, yaw);
        barrierVis.setCasterUUID(player.getUUID());
        barrierVis.setVisualScale(1.0F);
        serverLevel.addFreshEntity(barrierVis);
        JutsuLightManager.updateLight(serverLevel, barrierVis,
                net.minecraft.core.BlockPos.containing(center.x, center.y + 2.0D, center.z),
                JutsuLightManager.LIGHT_CHAKRA, VISUAL_LIFE_TICKS);

        // Stage 1: Forward dimensional tear shock
        AABB openBox = new AABB(
                center.x - OPENING_RANGE, center.y - 1.5D, center.z - OPENING_RANGE,
                center.x + OPENING_RANGE, center.y + 5.5D, center.z + OPENING_RANGE);
        for (LivingEntity target : JutsuCombatHelper.findHostileTargetsInBox(serverLevel, player, openBox)) {
            Vec3 toTarget = target.position().subtract(player.position());
            double dist = toTarget.horizontalDistance();
            if (dist > OPENING_RANGE) {
                continue;
            }
            if (dist > 1.5D) {
                Vec3 dir = new Vec3(toTarget.x, 0.0D, toTarget.z).normalize();
                if (dir.dot(forward) < 0.15D) {
                    continue;
                }
            }
            JutsuCombatHelper.resetInvulnerableTime(target);
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(openingDmg, target));
            JutsuCombatHelper.applyVelocity(target, new Vec3(forward.x * 0.90D, 0.28D, forward.z * 0.90D), true);
            serverLevel.sendParticles(CYAN_RIFT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                    12, 0.30D, 0.45D, 0.30D, 0.06D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        ACTIVE_BARRIERS.put(player.getUUID(), new ActiveBarrier(
                player.getUUID(), serverLevel.dimension(), center, forward, right, yaw, totalScaledDamage));
    }

    private static void tickBarrier(ServerLevel serverLevel, Player owner, ActiveBarrier barrier) {
        Vec3 center = barrier.center;
        int t = barrier.ticksElapsed;

        AABB sweepBox = new AABB(
                center.x - 4.5D, center.y - 0.5D, center.z - 4.5D,
                center.x + 4.5D, center.y + BARRIER_HEIGHT + 0.5D, center.z + 4.5D);

        // Absorb hostile projectiles (capped at MAX_ABSORBED_PROJECTILES, anti-loop guarded)
        if (barrier.absorbedCount < MAX_ABSORBED_PROJECTILES) {
            List<Projectile> projectiles = serverLevel.getEntitiesOfClass(Projectile.class, sweepBox,
                    p -> p.isAlive() && !p.isRemoved() && !p.getPersistentData().getBooleanOr(REDIRECTED_TAG, false));
            for (Projectile proj : projectiles) {
                if (barrier.absorbedCount >= MAX_ABSORBED_PROJECTILES) {
                    break;
                }
                if (!isInsideBarrierPlane(center, barrier.forward, barrier.right, proj.position())) {
                    continue;
                }
                Entity projOwner = proj.getOwner();
                if (projOwner == owner || (projOwner != null && ShadowCloneEntity.areAllies(owner, projOwner))) {
                    continue;
                }

                float srcDmg = extractProjectileDamage(proj);
                proj.getPersistentData().putBoolean(REDIRECTED_TAG, true);
                proj.discard();
                barrier.absorbedCount++;

                Vec3 blastPos = resolveRedirectDestination(serverLevel, owner, barrier, projOwner);
                float redirectDmg = computeRedirectDamage(srcDmg) * (barrier.totalScaledDamage / BASE_DAMAGE);
                triggerSpaceTimeBlast(serverLevel, owner, blastPos, redirectDmg);
            }
        }

        // Melee contact slash on enemies stepping through the barrier plane
        for (LivingEntity enemy : JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, sweepBox)) {
            if (!isInsideBarrierPlane(center, barrier.forward, barrier.right, enemy.position().add(0.0D, 0.8D, 0.0D))) {
                continue;
            }
            Integer lastHit = barrier.contactCooldowns.get(enemy.getUUID());
            if (lastHit != null && (t - lastHit) < CONTACT_COOLDOWN_TICKS) {
                continue;
            }
            barrier.contactCooldowns.put(enemy.getUUID(), t);
            float slashDmg = barrier.totalScaledDamage * (CONTACT_SLASH_DAMAGE / BASE_DAMAGE);
            JutsuCombatHelper.resetInvulnerableTime(enemy);
            enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(slashDmg, enemy));
            JutsuCombatHelper.applyVelocity(enemy, new Vec3(-barrier.forward.x * 0.55D, 0.22D, -barrier.forward.z * 0.55D), true);
            serverLevel.sendParticles(GOLD_SEAL,
                    enemy.getX(), enemy.getY() + 1.0D, enemy.getZ(),
                    10, 0.25D, 0.35D, 0.25D, 0.05D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    private static float extractProjectileDamage(Projectile proj) {
        if (proj instanceof AbstractArrow) {
            return (float) Math.max(4.0D, 6.0D * Math.max(1.0D, proj.getDeltaMovement().length()));
        }
        return 12.0F;
    }

    private static Vec3 resolveRedirectDestination(ServerLevel serverLevel, Player owner,
                                                   ActiveBarrier barrier, @Nullable Entity projOwner) {
        // Priority 1: Active Hiraishin marker within 64.0m
        if (owner instanceof ServerPlayer sp) {
            HiraishinKunaiEntity marker = HiraishinMarkerTracker.resolveActiveMarker(
                    sp, serverLevel.getGameTime(), REDIRECT_MARKER_RANGE);
            if (marker != null) {
                return marker.position().add(0.0D, 0.8D, 0.0D);
            }
        }
        // Priority 2: Nearest hostile within 24.0m (or projectile owner if alive and within range)
        AABB searchBox = new AABB(
                barrier.center.x - REDIRECT_ENEMY_RANGE, barrier.center.y - 6.0D, barrier.center.z - REDIRECT_ENEMY_RANGE,
                barrier.center.x + REDIRECT_ENEMY_RANGE, barrier.center.y + 10.0D, barrier.center.z + REDIRECT_ENEMY_RANGE);
        List<LivingEntity> candidates = JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, searchBox);
        if (!candidates.isEmpty()) {
            LivingEntity nearest = candidates.stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(barrier.center)))
                    .orElse(null);
            if (nearest != null) {
                return nearest.position().add(0.0D, nearest.getBbHeight() * 0.55D, 0.0D);
            }
        }
        if (projOwner instanceof LivingEntity shooter && shooter.isAlive()
                && shooter.distanceToSqr(barrier.center) <= REDIRECT_ENEMY_RANGE * REDIRECT_ENEMY_RANGE) {
            return shooter.position().add(0.0D, shooter.getBbHeight() * 0.55D, 0.0D);
        }
        // Priority 3: Forward normal
        return barrier.center.add(barrier.forward.scale(12.0D)).add(0.0D, 1.2D, 0.0D);
    }

    private static void triggerSpaceTimeBlast(ServerLevel serverLevel, Player owner, Vec3 blastPos, float damage) {
        serverLevel.playSound(null, blastPos.x, blastPos.y, blastPos.z,
                ShinobiSounds.GUIDING_THUNDER.get(), SoundSource.PLAYERS, 1.25F, 1.38F);
        AABB blastBox = new AABB(
                blastPos.x - REDIRECT_BLAST_RADIUS, blastPos.y - REDIRECT_BLAST_RADIUS, blastPos.z - REDIRECT_BLAST_RADIUS,
                blastPos.x + REDIRECT_BLAST_RADIUS, blastPos.y + REDIRECT_BLAST_RADIUS, blastPos.z + REDIRECT_BLAST_RADIUS);
        for (LivingEntity target : JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, blastBox)) {
            JutsuCombatHelper.resetInvulnerableTime(target);
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(damage, target));
        }
        serverLevel.sendParticles(CYAN_RIFT,
                blastPos.x, blastPos.y, blastPos.z,
                22, 0.9D, 0.9D, 0.9D, 0.14D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(GOLD_SEAL,
                blastPos.x, blastPos.y, blastPos.z,
                14, 0.7D, 0.7D, 0.7D, 0.10D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    private static void executeCollapseDischarge(ServerLevel serverLevel, Player owner, ActiveBarrier barrier) {
        Vec3 dischargeCenter = barrier.center.add(barrier.forward.scale(4.5D));
        if (owner instanceof ServerPlayer sp) {
            HiraishinKunaiEntity marker = HiraishinMarkerTracker.resolveActiveMarker(
                    sp, serverLevel.getGameTime(), FINALE_MARKER_RANGE);
            if (marker != null) {
                dischargeCenter = marker.position().add(0.0D, 0.5D, 0.0D);
            }
        }
        float finaleBase = computeFinaleBaseDamage(barrier.absorbedCount);
        float finaleDmg = barrier.totalScaledDamage * (finaleBase / BASE_DAMAGE);

        serverLevel.playSound(null, dischargeCenter.x, dischargeCenter.y, dischargeCenter.z,
                ShinobiSounds.GUIDING_THUNDER.get(), SoundSource.PLAYERS, 1.50F, 0.74F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.88F, 12, dischargeCenter, 24.0F), owner);

        AABB blastBox = new AABB(
                dischargeCenter.x - FINALE_RANGE, dischargeCenter.y - 2.0D, dischargeCenter.z - FINALE_RANGE,
                dischargeCenter.x + FINALE_RANGE, dischargeCenter.y + 6.0D, dischargeCenter.z + FINALE_RANGE);
        for (LivingEntity enemy : JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, blastBox)) {
            if (enemy.position().distanceToSqr(dischargeCenter) > FINALE_RANGE * FINALE_RANGE) {
                continue;
            }
            JutsuCombatHelper.resetInvulnerableTime(enemy);
            enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(finaleDmg, enemy));
            Vec3 away = enemy.position().subtract(dischargeCenter);
            Vec3 horiz = new Vec3(away.x, 0.0D, away.z);
            Vec3 dir = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize() : barrier.forward;
            JutsuCombatHelper.applyVelocity(enemy, new Vec3(dir.x * 0.85D, 0.34D, dir.z * 0.85D), true);
        }

        serverLevel.sendParticles(CYAN_RIFT,
                dischargeCenter.x, dischargeCenter.y + 1.0D, dischargeCenter.z,
                48, FINALE_RANGE * 0.55D, 0.9D, FINALE_RANGE * 0.55D, 0.16D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(GOLD_SEAL,
                dischargeCenter.x, dischargeCenter.y + 1.0D, dischargeCenter.z,
                32, FINALE_RANGE * 0.45D, 0.8D, FINALE_RANGE * 0.45D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_BARRIERS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<ActiveBarrier> it = ACTIVE_BARRIERS.values().iterator();
        while (it.hasNext()) {
            ActiveBarrier barrier = it.next();
            barrier.ticksElapsed++;
            Player owner = server.getPlayerList().getPlayer(barrier.ownerUuid);
            if (owner == null || !owner.isAlive()
                    || owner.level().dimension() != barrier.dimension
                    || !(owner.level() instanceof ServerLevel serverLevel)) {
                it.remove();
                continue;
            }
            if (barrier.ticksElapsed >= DURATION_TICKS) {
                executeCollapseDischarge(serverLevel, owner, barrier);
                it.remove();
            } else {
                tickBarrier(serverLevel, owner, barrier);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE_BARRIERS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_BARRIERS.clear();
    }
}
