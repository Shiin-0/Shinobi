package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Uzumaki Clan Kage Secret Technique: Four Violet Flames Formation (Shishienjin).
 * Erects a persistent 10-second (200t) 16x16 (±8.0m) bidirectional violet seal barrier
 * anchored by four ornate corner pillars:
 * <ul>
 *   <li>Stage 1 ({@code t=0}): Ignition shock (12.0 base damage)</li>
 *   <li>Stage 2 ({@code t=1..199}): Bidirectional enemy wall bounce (4.0 burn, 15t cooldown),
 *       7 periodic seal burns every 25t (7 x 4.0 = 28.0 + PvP -8 CP),
 *       and ally sanctuary (x1.60 passive chakra regen, Resistance I, +0.5 HP/40t)</li>
 *   <li>Stage 3 ({@code t=200}): Collapse finale (16.0 base damage; total 56.0)</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class FourVioletFlamesAbility extends Ability implements Ability.Cooldown {

    public static final Identifier ADAMANTINE_CHAINS_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "adamantine_chains");
    public static final Identifier CHAKRA_TRANSFER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chakra_transfer");

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 140.0F;
    public static final float STAMINA_COST = 15.0F;
    public static final int COOLDOWN_TICKS = 520;
    public static final float BASE_DAMAGE = 56.0F; // 12.0 + 7*4.0 + 16.0

    public static final float OPENING_BASE_DAMAGE = 12.0F;
    public static final float PULSE_BASE_DAMAGE = 4.0F;
    public static final float FINALE_BASE_DAMAGE = 16.0F;
    public static final float WALL_BURN_DAMAGE = 4.0F;
    public static final float PULSE_CHAKRA_DRAIN_PVP = 8.0F;

    public static final double HALF_EXTENT = 8.0D;
    public static final double WALL_INNER = 7.15D;
    public static final double WALL_OUTER = 8.85D;
    public static final double BARRIER_MIN_Y_OFFSET = -1.5D;
    public static final double BARRIER_MAX_Y_OFFSET = 8.5D;

    public static final int DURATION_TICKS = 200;
    public static final int VISUAL_LIFE_TICKS = 204;
    public static final int PULSE_INTERVAL_TICKS = 25;
    public static final int PULSE_COUNT = 7;
    public static final int ALLY_HEAL_INTERVAL_TICKS = 40;
    public static final int WALL_BOUNCE_COOLDOWN_TICKS = 15;
    public static final float ALLY_CHAKRA_REGEN_MULTIPLIER = 1.60F;

    private static final DustParticleOptions VIOLET_FLAME = new DustParticleOptions(0xFFC77DFF, 1.50F);
    private static final DustParticleOptions DEEP_AMETHYST = new DustParticleOptions(0xFF9D4EDD, 1.35F);

    private static final Map<UUID, ActiveCage> ACTIVE_CAGES = new ConcurrentHashMap<>();

    private static final class ActiveCage {
        final UUID ownerUuid;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final float totalScaledDamage;
        final Map<UUID, Integer> wallBounceCooldowns = new ConcurrentHashMap<>();
        int ticksElapsed;

        ActiveCage(UUID ownerUuid, ResourceKey<Level> dimension, Vec3 center, float totalScaledDamage) {
            this.ownerUuid = ownerUuid;
            this.dimension = dimension;
            this.center = center;
            this.totalScaledDamage = totalScaledDamage;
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
        return "uzumaki";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(ADAMANTINE_CHAINS_ID, CHAKRA_TRANSFER_ID);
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
     * Pure helper: computes total base damage across opening (12), 7 pulses (28), and finale (16).
     */
    public static float computeTotalBaseDamage() {
        return OPENING_BASE_DAMAGE + (PULSE_COUNT * PULSE_BASE_DAMAGE) + FINALE_BASE_DAMAGE;
    }

    /**
     * Pure helper: checks whether {@code pos} lies strictly inside the square barrier footprint.
     */
    public static boolean isInsideCage(Vec3 center, Vec3 pos) {
        return Math.abs(pos.x - center.x) <= HALF_EXTENT
                && Math.abs(pos.z - center.z) <= HALF_EXTENT
                && pos.y >= center.y + BARRIER_MIN_Y_OFFSET
                && pos.y <= center.y + BARRIER_MAX_Y_OFFSET;
    }

    /**
     * Pure helper: checks whether {@code pos} is touching the bidirectional violet wall band.
     */
    public static boolean isTouchingWallBand(Vec3 center, Vec3 pos) {
        if (pos.y < center.y + BARRIER_MIN_Y_OFFSET || pos.y > center.y + BARRIER_MAX_Y_OFFSET) {
            return false;
        }
        double dx = Math.abs(pos.x - center.x);
        double dz = Math.abs(pos.z - center.z);
        double maxChebyshev = Math.max(dx, dz);
        return maxChebyshev >= WALL_INNER && maxChebyshev <= WALL_OUTER;
    }

    /**
     * Pure helper: returns the horizontal knockback vector pushing an enemy away from the wall
     * (inward if inside the wall midpoint, outward if approaching from outside).
     */
    public static Vec3 computeWallBounceVelocity(Vec3 center, Vec3 pos) {
        double dx = pos.x - center.x;
        double dz = pos.z - center.z;
        double maxChebyshev = Math.max(Math.abs(dx), Math.abs(dz));
        double nx = Math.abs(dx) >= Math.abs(dz) ? Math.signum(dx == 0.0D ? 1.0D : dx) : 0.0D;
        double nz = Math.abs(dz) > Math.abs(dx) ? Math.signum(dz == 0.0D ? 1.0D : dz) : 0.0D;
        double sign = maxChebyshev <= HALF_EXTENT ? -1.0D : 1.0D;
        return new Vec3(nx * sign * 0.72D, 0.22D, nz * sign * 0.72D);
    }

    public static int computeDurationTicks(int mastery) {
        return Ability.getScaledDurationTicks(DURATION_TICKS, mastery, 0.40D);
    }

    /**
     * Hook called by {@code ChakraStaminaLogic}: returns {@value #ALLY_CHAKRA_REGEN_MULTIPLIER}
     * if {@code player} is currently inside an allied Four Violet Flames sanctuary.
     */
    public static float getAllyChakraRegenMultiplier(@Nullable Player player) {
        if (player == null || ACTIVE_CAGES.isEmpty()) {
            return 1.0F;
        }
        ResourceKey<Level> dim = player.level().dimension();
        Vec3 pos = player.position();
        for (ActiveCage cage : ACTIVE_CAGES.values()) {
            if (cage.dimension != dim || !isInsideCage(cage.center, pos)) {
                continue;
            }
            if (cage.ownerUuid.equals(player.getUUID())) {
                return ALLY_CHAKRA_REGEN_MULTIPLIER;
            }
            if (player.level() instanceof ServerLevel serverLevel) {
                Player owner = serverLevel.getServer().getPlayerList().getPlayer(cage.ownerUuid);
                if (owner != null && ShadowCloneEntity.areAllies(owner, player)) {
                    return ALLY_CHAKRA_REGEN_MULTIPLIER;
                }
            }
        }
        return 1.0F;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("uzumaki"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Uzumaki").withStyle(ChatFormatting.LIGHT_PURPLE)));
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

        // At most one active cage per caster.
        ACTIVE_CAGES.remove(player.getUUID());

        Vec3 center = player.position();
        float totalScaledDamage = this.getDamage(ninjaData);
        float openingDamage = totalScaledDamage * (OPENING_BASE_DAMAGE / BASE_DAMAGE);

        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.FOUR_VIOLET_FLAMES.get(), SoundSource.PLAYERS, 1.55F, 1.0F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.65F, 12, center.add(0.0D, 1.0D, 0.0D), 22.0F), player);

        JutsuVisualEffectEntity cageVis = JutsuVisualEffectEntity.create(
                serverLevel, center.x, center.y, center.z,
                JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES, VISUAL_LIFE_TICKS, 0.0F);
        cageVis.setCasterUUID(player.getUUID());
        cageVis.setVisualScale(1.0F);
        serverLevel.addFreshEntity(cageVis);
        JutsuLightManager.updateLight(serverLevel, cageVis, player.blockPosition().above(),
                JutsuLightManager.LIGHT_CHAKRA, VISUAL_LIFE_TICKS);

        // Stage 1: Ignition shock on enemies inside the footprint
        for (LivingEntity target : getEnemiesInBox(serverLevel, player, center, HALF_EXTENT)) {
            JutsuCombatHelper.resetInvulnerableTime(target);
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(openingDamage, target));
            serverLevel.sendParticles(VIOLET_FLAME,
                    target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(),
                    14, 0.35D, 0.45D, 0.35D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        ACTIVE_CAGES.put(player.getUUID(), new ActiveCage(
                player.getUUID(), serverLevel.dimension(), center, totalScaledDamage));
    }

    private static List<LivingEntity> getEnemiesInBox(ServerLevel serverLevel, Player owner, Vec3 center, double extent) {
        AABB box = new AABB(
                center.x - extent, center.y + BARRIER_MIN_Y_OFFSET, center.z - extent,
                center.x + extent, center.y + BARRIER_MAX_Y_OFFSET, center.z + extent);
        return JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, box);
    }

    private static void tickCage(ServerLevel serverLevel, Player owner, ActiveCage cage) {
        Vec3 center = cage.center;
        int t = cage.ticksElapsed;

        // Bidirectional wall enforcement (every tick, 15t per-target cooldown)
        for (LivingEntity enemy : getEnemiesInBox(serverLevel, owner, center, WALL_OUTER)) {
            if (!isTouchingWallBand(center, enemy.position())) {
                continue;
            }
            Integer lastBounce = cage.wallBounceCooldowns.get(enemy.getUUID());
            if (lastBounce != null && (t - lastBounce) < WALL_BOUNCE_COOLDOWN_TICKS) {
                continue;
            }
            cage.wallBounceCooldowns.put(enemy.getUUID(), t);
            JutsuCombatHelper.applyVelocity(enemy, computeWallBounceVelocity(center, enemy.position()), true);
            JutsuCombatHelper.resetInvulnerableTime(enemy);
            float wallDmg = cage.totalScaledDamage * (WALL_BURN_DAMAGE / BASE_DAMAGE);
            enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(wallDmg, enemy));
            serverLevel.sendParticles(VIOLET_FLAME,
                    enemy.getX(), enemy.getY() + 0.9D, enemy.getZ(),
                    10, 0.25D, 0.45D, 0.25D, 0.05D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        // Periodic seal burn (7 pulses at t = 25, 50, 75, 100, 125, 150, 175)
        if (t > 0 && t < DURATION_TICKS && t % PULSE_INTERVAL_TICKS == 0) {
            float pulseDmg = cage.totalScaledDamage * (PULSE_BASE_DAMAGE / BASE_DAMAGE);
            for (LivingEntity enemy : getEnemiesInBox(serverLevel, owner, center, HALF_EXTENT)) {
                JutsuCombatHelper.resetInvulnerableTime(enemy);
                enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                        JutsuCombatHelper.scalePvpDamage(pulseDmg, enemy));
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 35, 0, false, true));
                enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 0, false, true));
                if (enemy instanceof Player targetPlayer) {
                    INinjaData tData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
                    if (tData != null) {
                        tData.setChakra(Math.max(0.0F, tData.getChakra() - PULSE_CHAKRA_DRAIN_PVP));
                    }
                }
                serverLevel.sendParticles(DEEP_AMETHYST,
                        enemy.getX(), enemy.getY() + enemy.getBbHeight() * 0.5D, enemy.getZ(),
                        8, 0.30D, 0.40D, 0.30D, 0.03D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        }

        // Ally sanctuary support inside the barrier
        if (t % 20 == 0) {
            AABB innerBox = new AABB(
                    center.x - HALF_EXTENT, center.y + BARRIER_MIN_Y_OFFSET, center.z - HALF_EXTENT,
                    center.x + HALF_EXTENT, center.y + BARRIER_MAX_Y_OFFSET, center.z + HALF_EXTENT);
            List<LivingEntity> allies = serverLevel.getEntitiesOfClass(LivingEntity.class, innerBox,
                    e -> e.isAlive() && (e == owner || ShadowCloneEntity.areAllies(owner, e)));
            for (LivingEntity ally : allies) {
                ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 35, 0, false, false, true));
                if (t % ALLY_HEAL_INTERVAL_TICKS == 0 && ally.getHealth() < ally.getMaxHealth()) {
                    ally.heal(0.5F);
                }
            }
        }
    }

    private static void executeCollapseFinale(ServerLevel serverLevel, Player owner, ActiveCage cage) {
        Vec3 center = cage.center;
        float finaleDmg = cage.totalScaledDamage * (FINALE_BASE_DAMAGE / BASE_DAMAGE);
        serverLevel.playSound(null, owner.blockPosition(),
                ShinobiSounds.FOUR_VIOLET_FLAMES.get(), SoundSource.PLAYERS, 1.45F, 0.68F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.90F, 14, center.add(0.0D, 1.0D, 0.0D), 24.0F), owner);

        for (LivingEntity enemy : getEnemiesInBox(serverLevel, owner, center, HALF_EXTENT + 0.5D)) {
            JutsuCombatHelper.resetInvulnerableTime(enemy);
            enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(finaleDmg, enemy));
            Vec3 toCenter = center.subtract(enemy.position());
            Vec3 horiz = new Vec3(toCenter.x, 0.0D, toCenter.z);
            Vec3 pull = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize().scale(0.55D) : Vec3.ZERO;
            JutsuCombatHelper.applyVelocity(enemy, new Vec3(pull.x, 0.42D, pull.z), true);
        }

        serverLevel.sendParticles(VIOLET_FLAME,
                center.x, center.y + 1.2D, center.z,
                54, HALF_EXTENT * 0.65D, 0.9D, HALF_EXTENT * 0.65D, 0.14D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_CAGES.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<ActiveCage> it = ACTIVE_CAGES.values().iterator();
        while (it.hasNext()) {
            ActiveCage cage = it.next();
            cage.ticksElapsed++;
            Player owner = server.getPlayerList().getPlayer(cage.ownerUuid);
            if (owner == null || !owner.isAlive()
                    || owner.level().dimension() != cage.dimension
                    || !(owner.level() instanceof ServerLevel serverLevel)) {
                it.remove();
                continue;
            }
            if (cage.ticksElapsed >= DURATION_TICKS) {
                executeCollapseFinale(serverLevel, owner, cage);
                it.remove();
            } else {
                tickCage(serverLevel, owner, cage);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE_CAGES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_CAGES.clear();
    }
}
