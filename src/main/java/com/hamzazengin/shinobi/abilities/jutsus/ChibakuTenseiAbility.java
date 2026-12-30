package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.endgame.ValleyArenaManager;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Chibaku Tensei (Planetary Devastation) — Kage Ultimate (56th registered ability).
 * Runs the unified 3-stage sequence:
 * 1) 0..20t: Launch black core 8-10 blocks forward & rise +11 blocks.
 * 2) 20..90t: Smooth growth 0.6m -> 3.2m, pull enemies upward/inward with 3x 8.0f pulses
 *    and biome-sampled spiral debris (optional 28-block player pull when chibakuBreakBlocks=true).
 * 3) 90..110t: Meteor slam into ground for 38.0f base damage (total 62.0f base).
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ChibakuTenseiAbility extends Ability implements Ability.Cooldown {

    public static final Identifier CHIBAKU_TENSEI_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chibaku_tensei");

    public static final float CHAKRA_COST = 160.0F;
    public static final float STAMINA_COST = 25.0F;
    public static final int COOLDOWN_TICKS = 580;
    public static final float BASE_DAMAGE = 62.0F;

    private static final List<ActivePlayerChibaku> ACTIVE_CASTS = new ArrayList<>();

    private static final class ActivePlayerChibaku {
        final ServerLevel level;
        final UUID casterUuid;
        final Vec3 groundCenter;
        final Vec3 apexCenter;
        final double pullRadius;
        final float powerMult;
        int elapsedTicks = 0;
        int brokenBlocks = 0;

        ActivePlayerChibaku(ServerLevel level, UUID casterUuid, Vec3 groundCenter,
                            Vec3 apexCenter, double pullRadius, float powerMult) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.groundCenter = groundCenter;
            this.apexCenter = apexCenter;
            this.pullRadius = pullRadius;
            this.powerMult = powerMult;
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

    public static double computePullRadius(int mastery) {
        return ChibakuTenseiRules.PLAYER_BASE_PULL_RADIUS
                + (ChibakuTenseiRules.PLAYER_MAX_PULL_RADIUS - ChibakuTenseiRules.PLAYER_BASE_PULL_RADIUS)
                * Ability.getMasteryProgress(mastery);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double pullRadius = computePullRadius(mastery);
        float powerMult = getPowerMultiplier(mastery);

        Vec3 lookFlat = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        Vec3 dir = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

        // Step forward 9 blocks, stopping just before any solid wall
        Vec3 ground = player.position();
        for (int step = 1; step <= (int) ChibakuTenseiRules.PLAYER_LAUNCH_DISTANCE; step++) {
            Vec3 candidate = player.position().add(dir.scale(step));
            BlockPos bp = BlockPos.containing(candidate.x, player.getY() + 1.0D, candidate.z);
            if (serverLevel.getBlockState(bp).isSolid()) {
                break;
            }
            ground = new Vec3(candidate.x, player.getY(), candidate.z);
        }
        Vec3 apex = ground.add(0.0D, ChibakuTenseiRules.CORE_RISE_HEIGHT, 0.0D);

        // Spawn unified 3-stage smooth visual core (originPos stores biome palette RGB packed as floats)
        BlockPos surfacePos = BlockPos.containing(ground.x, ground.y - 1.0D, ground.z);
        String blockName = serverLevel.getBlockState(surfacePos).getBlock().toString();
        ChibakuTenseiRules.BiomePalette palette = ChibakuTenseiRules.samplePaletteFromBlockName(blockName);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, apex.x, apex.y, apex.z,
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE,
                ChibakuTenseiRules.TOTAL_LIFE_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        fx.setVisualScale(1.0F);
        fx.setOriginPos(palette.r, palette.g, palette.b);
        serverLevel.addFreshEntity(fx);

        serverLevel.playSound(null, BlockPos.containing(apex), ShinobiSounds.AKATSUKI_LEADER_CHIBAKU.get(),
                SoundSource.PLAYERS, 1.4F, 0.95F);

        ACTIVE_CASTS.add(new ActivePlayerChibaku(serverLevel, player.getUUID(), ground, apex, pullRadius, powerMult));
        DevaPathLockoutHelper.applySiblingLockout(ninjaData, this.getTranslationKey());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_CASTS.isEmpty()) {
            return;
        }
        for (int i = ACTIVE_CASTS.size() - 1; i >= 0; i--) {
            ActivePlayerChibaku cast = ACTIVE_CASTS.get(i);
            Player caster = cast.level.getPlayerByUUID(cast.casterUuid);
            if (caster == null || !caster.isAlive()) {
                ACTIVE_CASTS.remove(i);
                continue;
            }
            cast.elapsedTicks++;
            ChibakuTenseiRules.Stage stage = ChibakuTenseiRules.resolveStage(cast.elapsedTicks);

            if (stage == ChibakuTenseiRules.Stage.GROW_AND_PULL) {
                int stageTick = cast.elapsedTicks - ChibakuTenseiRules.STAGE1_END_TICK;
                if (stageTick % ChibakuTenseiRules.PULSE_INTERVAL_TICKS == 0) {
                    applyPullPulse(cast, caster);
                }
                if (ShinobiConfig.chibakuBreakBlocks && stageTick % 3 == 0) {
                    tryPullOneSoftBlock(cast, caster);
                }
            } else if (cast.elapsedTicks >= ChibakuTenseiRules.TOTAL_LIFE_TICKS) {
                executeMeteorSlam(cast, caster);
                ACTIVE_CASTS.remove(i);
            }
        }
    }

    private static void applyPullPulse(ActivePlayerChibaku cast, Player caster) {
        AABB box = new AABB(BlockPos.containing(cast.groundCenter)).inflate(cast.pullRadius);
        List<LivingEntity> targets = cast.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != caster && !ShadowCloneEntity.areAllies(caster, e));
        float dmg = ChibakuTenseiRules.PLAYER_PULSE_DAMAGE * cast.powerMult;
        for (LivingEntity target : targets) {
            Vec3 toCore = cast.apexCenter.subtract(target.position());
            if (toCore.lengthSqr() > 1.0E-4D) {
                Vec3 dir = toCore.normalize();
                target.push(dir.x * 0.65D, Math.max(0.28D, dir.y * 0.55D), dir.z * 0.65D);
                target.needsSync = true;
            }
            target.hurtServer(cast.level, cast.level.damageSources().indirectMagic(caster, caster),
                    JutsuCombatHelper.scalePvpDamage(dmg, target));
        }
    }

    private static void tryPullOneSoftBlock(ActivePlayerChibaku cast, Player caster) {
        if (cast.brokenBlocks >= ChibakuTenseiRules.MAX_BROKEN_BLOCKS_BUDGET) {
            return;
        }
        int r = 6;
        BlockPos base = BlockPos.containing(cast.groundCenter);
        var rand = cast.level.getRandom();
        BlockPos candidate = base.offset(
                rand.nextInt(r * 2 + 1) - r,
                rand.nextInt(3) - 1,
                rand.nextInt(r * 2 + 1) - r);
        BlockState state = cast.level.getBlockState(candidate);
        if (state.isAir()) {
            return;
        }
        boolean isProtected = !WorldProtectionHelper.canModifyBlock(cast.level, candidate, caster)
                || ValleyArenaManager.isProtectedArenaPos(cast.level, candidate);
        boolean hasBe = cast.level.getBlockEntity(candidate) != null;
        boolean isLiquid = !state.getFluidState().isEmpty();
        float speed = state.getDestroySpeed(cast.level, candidate);

        if (ChibakuTenseiRules.canBreakBlock(
                ShinobiConfig.chibakuBreakBlocks, false, isProtected, hasBe, isLiquid, speed, cast.brokenBlocks)) {
            cast.level.destroyBlock(candidate, false);
            cast.brokenBlocks++;
        }
    }

    private static void executeMeteorSlam(ActivePlayerChibaku cast, Player caster) {
        AABB box = new AABB(BlockPos.containing(cast.groundCenter)).inflate(cast.pullRadius * 0.92D);
        List<LivingEntity> targets = cast.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != caster && !ShadowCloneEntity.areAllies(caster, e));
        float dmg = ChibakuTenseiRules.PLAYER_SLAM_DAMAGE * cast.powerMult;
        for (LivingEntity target : targets) {
            Vec3 away = target.position().subtract(cast.groundCenter);
            Vec3 h = new Vec3(away.x, 0.0D, away.z);
            Vec3 dir = h.lengthSqr() > 1.0E-4D ? h.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
            target.hurtServer(cast.level, cast.level.damageSources().indirectMagic(caster, caster),
                    JutsuCombatHelper.scalePvpDamage(dmg, target));
            target.push(dir.x * 1.4D, 0.55D, dir.z * 1.4D);
            target.needsSync = true;
        }
        cast.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                cast.groundCenter.x, cast.groundCenter.y + 0.8D, cast.groundCenter.z,
                3, 2.0D, 0.5D, 2.0D, 0.0D);
        cast.level.playSound(null, BlockPos.containing(cast.groundCenter),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.55F, 0.65F);
    }

    public static void clearActiveCasts() {
        ACTIVE_CASTS.clear();
    }
}
