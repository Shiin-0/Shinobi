package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ShinobiWarningSender;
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
 * Kaguya Clan Kage Secret Technique: Dance of the Seedling Fern (Sawarabi no Mai).
 * Erupts a 6-second (120t) 9.0m radius forest of razor bone spires:
 * <ul>
 *   <li>Stage 1 ({@code t=0}): Outward eruption (22.0 base damage, +0.42 lift, Slowness III, Weakness I)</li>
 *   <li>Stage 2 ({@code t=1..119}): 5 piercing bone pulses every 20t (5 x 4.5 = 22.5 base damage)
 *       + owner Speed II &amp; +5.0 bone-sword / Kaguya melee synergy inside the forest</li>
 *   <li>Stage 3 ({@code t=120}): Violent bone shatter finale (13.5 base damage; total 58.0)</li>
 * </ul>
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class BrackenDanceAbility extends Ability implements Ability.Cooldown {

    public static final Identifier BONE_DANCE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bone_dance");
    public static final Identifier DIGITAL_SHRAPNEL_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "digital_shrapnel");

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 135.0F;
    public static final float STAMINA_COST = 20.0F;
    public static final int COOLDOWN_TICKS = 460;
    public static final float BASE_DAMAGE = 58.0F;

    public static final float OPENING_BASE_DAMAGE = 22.0F;
    public static final float PULSE_BASE_DAMAGE = 4.5F;
    public static final float FINALE_BASE_DAMAGE = 13.5F;
    public static final float BONE_MELEE_SYNERGY_BONUS = 5.0F;

    public static final double RADIUS = 9.0D;
    public static final double MIN_Y_OFFSET = -1.5D;
    public static final double MAX_Y_OFFSET = 7.5D;

    public static final int DURATION_TICKS = 120;
    public static final int VISUAL_LIFE_TICKS = 126;
    public static final int PULSE_INTERVAL_TICKS = 20;
    public static final int PULSE_COUNT = 5;

    private static final DustParticleOptions IVORY_BONE = new DustParticleOptions(0xFFF4F0E6, 1.45F);
    private static final DustParticleOptions CRIMSON_MARROW = new DustParticleOptions(0xFF7A1E2A, 1.25F);

    private static final Map<UUID, ActiveForest> ACTIVE_FORESTS = new ConcurrentHashMap<>();

    private static final class ActiveForest {
        final UUID ownerUuid;
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final float totalScaledDamage;
        int ticksElapsed;

        ActiveForest(UUID ownerUuid, ResourceKey<Level> dimension, Vec3 center, float totalScaledDamage) {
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
        return "kaguya";
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(BONE_DANCE_ID, DIGITAL_SHRAPNEL_ID);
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
     * Pure helper: computes total base damage across opening (22.0), 5 pulses (22.5), and finale (13.5).
     */
    public static float computeTotalBaseDamage() {
        return OPENING_BASE_DAMAGE + (PULSE_COUNT * PULSE_BASE_DAMAGE) + FINALE_BASE_DAMAGE;
    }

    /**
     * Pure helper: checks whether {@code pos} lies within the cylindrical bone forest footprint.
     */
    public static boolean isInsideForest(Vec3 center, Vec3 pos) {
        double dx = pos.x - center.x;
        double dz = pos.z - center.z;
        return (dx * dx + dz * dz) <= (RADIUS * RADIUS)
                && pos.y >= center.y + MIN_Y_OFFSET
                && pos.y <= center.y + MAX_Y_OFFSET;
    }

    /**
     * Pure helper: applies the Kaguya bone-sword / melee synergy bonus when the owner stands in their forest.
     */
    public static float applyBoneMeleeSynergyBonus(float baseDamage, boolean ownerInsideForest,
                                                    boolean holdingBoneSwordOrKaguyaMelee) {
        if (!ownerInsideForest || !holdingBoneSwordOrKaguyaMelee) {
            return baseDamage;
        }
        return baseDamage + BONE_MELEE_SYNERGY_BONUS;
    }

    public static double computeRadius(int mastery) {
        return RADIUS * (1.0D + 0.40D * Ability.getMasteryProgress(mastery));
    }

    public static int computeDurationTicks(int mastery) {
        return Ability.getScaledDurationTicks(DURATION_TICKS, mastery, 0.40D);
    }

    /**
     * Returns true if {@code player} currently stands inside their own active Bracken Dance forest.
     */
    public static boolean isOwnerInsideActiveForest(@Nullable Player player) {
        if (player == null || ACTIVE_FORESTS.isEmpty()) {
            return false;
        }
        ActiveForest forest = ACTIVE_FORESTS.get(player.getUUID());
        if (forest == null || forest.dimension != player.level().dimension()) {
            return false;
        }
        return isInsideForest(forest.center, player.position());
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null
                || !ninjaData.getClan().getPath().equalsIgnoreCase("kaguya"))) {
            if (player != null) {
                ShinobiWarningSender.sendRoutine(player, Component.translatable("jutsu.fail.notclan",
                        Component.literal("Kaguya").withStyle(ChatFormatting.WHITE)));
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

        // At most one active bone forest per caster.
        ACTIVE_FORESTS.remove(player.getUUID());

        Vec3 center = player.position();
        float totalScaledDamage = this.getDamage(ninjaData);
        float openingDamage = totalScaledDamage * (OPENING_BASE_DAMAGE / BASE_DAMAGE);

        serverLevel.playSound(null, player.blockPosition(),
                ShinobiSounds.BRACKEN_DANCE.get(), SoundSource.PLAYERS, 1.55F, 0.96F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.75F, 12, center.add(0.0D, 1.0D, 0.0D), 24.0F), player);

        JutsuVisualEffectEntity forestVis = JutsuVisualEffectEntity.create(
                serverLevel, center.x, center.y, center.z,
                JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE, VISUAL_LIFE_TICKS, player.getYRot());
        forestVis.setCasterUUID(player.getUUID());
        forestVis.setVisualScale(1.0F);
        serverLevel.addFreshEntity(forestVis);
        JutsuLightManager.updateLight(serverLevel, forestVis, player.blockPosition().above(),
                JutsuLightManager.LIGHT_CHAKRA, VISUAL_LIFE_TICKS);

        // Stage 1: Bone forest eruption
        for (LivingEntity target : getEnemiesInForest(serverLevel, player, center)) {
            JutsuCombatHelper.resetInvulnerableTime(target);
            target.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(player, player),
                    JutsuCombatHelper.scalePvpDamage(openingDamage, target));
            JutsuCombatHelper.applyVelocity(target, new Vec3(0.0D, 0.42D, 0.0D), true);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, true));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, true));
            serverLevel.sendParticles(IVORY_BONE,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                    14, 0.35D, 0.55D, 0.35D, 0.08D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 35, 1, false, false, true));
        ACTIVE_FORESTS.put(player.getUUID(), new ActiveForest(
                player.getUUID(), serverLevel.dimension(), center, totalScaledDamage));
    }

    private static List<LivingEntity> getEnemiesInForest(ServerLevel serverLevel, Player owner, Vec3 center) {
        AABB box = new AABB(
                center.x - RADIUS, center.y + MIN_Y_OFFSET, center.z - RADIUS,
                center.x + RADIUS, center.y + MAX_Y_OFFSET, center.z + RADIUS);
        return JutsuCombatHelper.findHostileTargetsInBox(serverLevel, owner, box).stream()
                .filter(e -> isInsideForest(center, e.position()))
                .toList();
    }

    private static void tickForest(ServerLevel serverLevel, Player owner, ActiveForest forest) {
        int t = forest.ticksElapsed;
        Vec3 center = forest.center;

        // Kaguya terrain dominance inside own bone forest
        if (t % 15 == 0 && isInsideForest(center, owner.position())) {
            owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 35, 1, false, false, true));
        }

        // 5 periodic piercing bone pulses at t = 20, 40, 60, 80, 100
        if (t > 0 && t < DURATION_TICKS && t % PULSE_INTERVAL_TICKS == 0) {
            float pulseDmg = forest.totalScaledDamage * (PULSE_BASE_DAMAGE / BASE_DAMAGE);
            for (LivingEntity enemy : getEnemiesInForest(serverLevel, owner, center)) {
                JutsuCombatHelper.resetInvulnerableTime(enemy);
                enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                        JutsuCombatHelper.scalePvpDamage(pulseDmg, enemy));
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, true));
                serverLevel.sendParticles(IVORY_BONE,
                        enemy.getX(), enemy.getY() + enemy.getBbHeight() * 0.45D, enemy.getZ(),
                        8, 0.25D, 0.40D, 0.25D, 0.06D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
            serverLevel.sendParticles(CRIMSON_MARROW,
                    center.x, center.y + 0.35D, center.z,
                    16, RADIUS * 0.55D, 0.25D, RADIUS * 0.55D, 0.04D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    private static void executeShatterFinale(ServerLevel serverLevel, Player owner, ActiveForest forest) {
        Vec3 center = forest.center;
        float finaleDmg = forest.totalScaledDamage * (FINALE_BASE_DAMAGE / BASE_DAMAGE);
        serverLevel.playSound(null, owner.blockPosition(),
                ShinobiSounds.BRACKEN_DANCE.get(), SoundSource.PLAYERS, 1.50F, 0.66F);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.92F, 14, center.add(0.0D, 1.0D, 0.0D), 26.0F), owner);

        for (LivingEntity enemy : getEnemiesInForest(serverLevel, owner, center)) {
            JutsuCombatHelper.resetInvulnerableTime(enemy);
            enemy.hurtServer(serverLevel, serverLevel.damageSources().indirectMagic(owner, owner),
                    JutsuCombatHelper.scalePvpDamage(finaleDmg, enemy));
            Vec3 away = enemy.position().subtract(center);
            Vec3 horiz = new Vec3(away.x, 0.0D, away.z);
            Vec3 dir = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            JutsuCombatHelper.applyVelocity(enemy, new Vec3(dir.x * 0.95D, 0.36D, dir.z * 0.95D), true);
        }

        serverLevel.sendParticles(IVORY_BONE,
                center.x, center.y + 1.4D, center.z,
                60, RADIUS * 0.65D, 1.1D, RADIUS * 0.65D, 0.16D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.sendParticles(CRIMSON_MARROW,
                center.x, center.y + 0.9D, center.z,
                28, RADIUS * 0.55D, 0.6D, RADIUS * 0.55D, 0.12D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_FORESTS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<ActiveForest> it = ACTIVE_FORESTS.values().iterator();
        while (it.hasNext()) {
            ActiveForest forest = it.next();
            forest.ticksElapsed++;
            Player owner = server.getPlayerList().getPlayer(forest.ownerUuid);
            if (owner == null || !owner.isAlive()
                    || owner.level().dimension() != forest.dimension
                    || !(owner.level() instanceof ServerLevel serverLevel)) {
                it.remove();
                continue;
            }
            if (forest.ticksElapsed >= DURATION_TICKS) {
                executeShatterFinale(serverLevel, owner, forest);
                it.remove();
            } else {
                tickForest(serverLevel, owner, forest);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE_FORESTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_FORESTS.clear();
    }
}
