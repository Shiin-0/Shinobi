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
import net.minecraft.world.level.levelgen.Heightmap;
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
 * - Prerequisite: {@code shinra_tensei} (post-Rinnegan ladder).
 * - Stage 1 (0..20t): Launch black singularity 9 blocks forward and rise +11 blocks.
 * - Stage 2 (20..90t): Continuous EVERY-TICK pull keeping enemies trapped around the growing
 *   real-block meteor (3x 8.0f crush pulses). Optional mastery-scaled 140..260 block surface pull.
 * - Stage 3 (90..110t): Intact meteor slams to the ground for 54.0f base damage (total 78.0f base)
 *   + optional mastery-scaled 4.5..7.5m crater.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ChibakuTenseiAbility extends Ability implements Ability.Cooldown {

    public static final Identifier CHIBAKU_TENSEI_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chibaku_tensei");

    public static final float CHAKRA_COST = 160.0F;
    public static final float STAMINA_COST = 25.0F;
    public static final int COOLDOWN_TICKS = 580;
    public static final float BASE_DAMAGE = 78.0F;

    private static final List<ActivePlayerChibaku> ACTIVE_CASTS = new ArrayList<>();

    private static final class ActivePlayerChibaku {
        final ServerLevel level;
        final UUID casterUuid;
        final Vec3 groundCenter;
        final Vec3 apexCenter;
        final double pullRadius;
        final double slamRadius;
        final double craterRadius;
        final int blockBudget;
        final float powerMult;
        int elapsedTicks = 0;
        int brokenBlocks = 0;

        ActivePlayerChibaku(ServerLevel level, UUID casterUuid, Vec3 groundCenter,
                            Vec3 apexCenter, double pullRadius, double slamRadius,
                            double craterRadius, int blockBudget, float powerMult) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.groundCenter = groundCenter;
            this.apexCenter = apexCenter;
            this.pullRadius = pullRadius;
            this.slamRadius = slamRadius;
            this.craterRadius = craterRadius;
            this.blockBudget = blockBudget;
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
    public List<Identifier> getPrerequisites() {
        return List.of(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra_tensei"));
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
        return ChibakuTenseiRules.computePullRadius(mastery);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        double pullRadius = ChibakuTenseiRules.computePullRadius(mastery);
        double slamRadius = ChibakuTenseiRules.computeSlamRadius(mastery);
        double craterRadius = ChibakuTenseiRules.computeCraterRadius(mastery);
        int blockBudget = ChibakuTenseiRules.computeBlockBreakBudget(mastery);
        float meteorRadius = ChibakuTenseiRules.computeMeteorRadius(mastery);
        float powerMult = getPowerMultiplier(mastery);

        Vec3 lookFlat = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        Vec3 dir = lookFlat.lengthSqr() > 1.0E-4D ? lookFlat.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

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

        BlockPos surfacePos = BlockPos.containing(ground.x, ground.y - 1.0D, ground.z);
        String blockName = serverLevel.getBlockState(surfacePos).getBlock().toString();
        ChibakuTenseiRules.BiomePalette palette = ChibakuTenseiRules.samplePaletteFromBlockName(blockName);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, apex.x, apex.y, apex.z,
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE,
                ChibakuTenseiRules.TOTAL_LIFE_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        fx.setVisualScale(meteorRadius);
        fx.setOriginPos(palette.r, palette.g, palette.b);
        serverLevel.addFreshEntity(fx);

        serverLevel.playSound(null, BlockPos.containing(apex), ShinobiSounds.AKATSUKI_LEADER_CHIBAKU.get(),
                SoundSource.PLAYERS, 1.4F, 0.95F);

        ACTIVE_CASTS.add(new ActivePlayerChibaku(
                serverLevel, player.getUUID(), ground, apex, pullRadius, slamRadius, craterRadius, blockBudget, powerMult));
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
                boolean doDamage = (stageTick % ChibakuTenseiRules.PULSE_INTERVAL_TICKS == 0);
                applyContinuousPull(cast, caster, doDamage);
                if (ShinobiConfig.chibakuBreakBlocks) {
                    int pulled = 0;
                    for (int attempt = 0; attempt < 12 && pulled < 5; attempt++) {
                        if (tryPullOneSurfaceBlock(cast, caster)) {
                            pulled++;
                        }
                    }
                }
            } else if (cast.elapsedTicks >= ChibakuTenseiRules.TOTAL_LIFE_TICKS) {
                executeMeteorSlam(cast, caster);
                ACTIVE_CASTS.remove(i);
            }
        }
    }

    private static void applyContinuousPull(ActivePlayerChibaku cast, Player caster, boolean doDamage) {
        AABB box = new AABB(BlockPos.containing(cast.groundCenter)).inflate(cast.pullRadius);
        List<LivingEntity> targets = cast.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != caster && !ShadowCloneEntity.areAllies(caster, e));
        float dmg = ChibakuTenseiRules.PLAYER_PULSE_DAMAGE * cast.powerMult;
        for (LivingEntity target : targets) {
            if (doDamage) {
                target.hurtServer(cast.level, cast.level.damageSources().indirectMagic(caster, caster),
                        JutsuCombatHelper.scalePvpDamage(dmg, target));
            }
            // Pull every tick toward apex core with zero fall-damage buildup
            Vec3 toCore = cast.apexCenter.subtract(target.position());
            double dist = toCore.length();
            if (dist > 0.6D) {
                Vec3 dir = toCore.scale(1.0D / dist);
                double pullSpeed = Math.min(0.85D, Math.max(0.26D, dist * 0.14D));
                target.setDeltaMovement(dir.x * pullSpeed, Math.max(0.18D, dir.y * pullSpeed + 0.12D), dir.z * pullSpeed);
                target.fallDistance = 0.0F;
                target.needsSync = true;
            }
        }
    }

    private static boolean tryPullOneSurfaceBlock(ActivePlayerChibaku cast, Player caster) {
        if (cast.brokenBlocks >= cast.blockBudget) {
            return false;
        }
        int r = Math.max(8, (int) Math.round(cast.pullRadius * 0.65D));
        BlockPos base = BlockPos.containing(cast.groundCenter);
        var rand = cast.level.getRandom();
        int tx = base.getX() + rand.nextInt(r * 2 + 1) - r;
        int tz = base.getZ() + rand.nextInt(r * 2 + 1) - r;
        int topY = cast.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz) - 1;
        BlockPos candidate = new BlockPos(tx, topY, tz);
        BlockState state = cast.level.getBlockState(candidate);
        if (state.isAir()) {
            return false;
        }
        boolean isProtected = !WorldProtectionHelper.canModifyBlock(cast.level, candidate, caster)
                || ValleyArenaManager.isProtectedArenaPos(cast.level, candidate);
        boolean hasBe = cast.level.getBlockEntity(candidate) != null;
        boolean isLiquid = !state.getFluidState().isEmpty();
        float speed = state.getDestroySpeed(cast.level, candidate);

        if (ChibakuTenseiRules.canBreakBlock(
                ShinobiConfig.chibakuBreakBlocks, false, isProtected, hasBe, isLiquid, speed,
                cast.brokenBlocks, cast.blockBudget)) {
            cast.level.destroyBlock(candidate, false);
            cast.brokenBlocks++;
            return true;
        }
        return false;
    }

    private static void executeMeteorSlam(ActivePlayerChibaku cast, Player caster) {
        if (ShinobiConfig.chibakuBreakBlocks) {
            BlockPos center = BlockPos.containing(cast.groundCenter);
            int cr = (int) Math.ceil(cast.craterRadius);
            double crSq = cast.craterRadius * cast.craterRadius;
            int craterBroken = 0;
            int craterBudget = Math.max(96, cast.blockBudget);
            for (int dx = -cr; dx <= cr; dx++) {
                for (int dz = -cr; dz <= cr; dz++) {
                    double horizSq = dx * dx + dz * dz;
                    if (horizSq > crSq) continue;
                    int depth = (int) Math.round(2.5D * (1.0D - (horizSq / crSq)));
                    int topY = cast.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            center.getX() + dx, center.getZ() + dz) - 1;
                    for (int dy = 0; dy <= Math.max(1, depth); dy++) {
                        if (craterBroken >= craterBudget) break;
                        BlockPos bp = new BlockPos(center.getX() + dx, topY - dy, center.getZ() + dz);
                        BlockState st = cast.level.getBlockState(bp);
                        if (st.isAir()) continue;
                        boolean isProt = !WorldProtectionHelper.canModifyBlock(cast.level, bp, caster)
                                || ValleyArenaManager.isProtectedArenaPos(cast.level, bp);
                        if (ChibakuTenseiRules.canBreakBlock(true, false, isProt,
                                cast.level.getBlockEntity(bp) != null, !st.getFluidState().isEmpty(),
                                st.getDestroySpeed(cast.level, bp), craterBroken, craterBudget)) {
                            cast.level.destroyBlock(bp, false);
                            craterBroken++;
                        }
                    }
                }
            }
        }

        AABB box = new AABB(BlockPos.containing(cast.groundCenter)).inflate(cast.slamRadius);
        List<LivingEntity> targets = cast.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != caster && !ShadowCloneEntity.areAllies(caster, e));
        float dmg = ChibakuTenseiRules.PLAYER_SLAM_DAMAGE * cast.powerMult;
        for (LivingEntity target : targets) {
            target.hurtServer(cast.level, cast.level.damageSources().indirectMagic(caster, caster),
                    JutsuCombatHelper.scalePvpDamage(dmg, target));
            Vec3 push = ShinraAbility.computePushVelocity(cast.groundCenter, target.position(), new Vec3(1, 0, 0));
            target.setDeltaMovement(push);
            target.fallDistance = 0.0F;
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
