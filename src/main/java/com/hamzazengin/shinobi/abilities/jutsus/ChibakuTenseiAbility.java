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
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * - Stage 1 (0..20t): Launch black singularity 9 blocks forward and rise +12..16 blocks.
 * - Stage 2 (20..90t): Continuous every-tick pull around the massive hybrid real-block meteor
 *   (3.0m..7.5m radius = 6m..15m diameter). Optional contiguous radial surface peel when enabled.
 * - Stage 3 Drop (90..110t): Intact meteor slams down, touching ground at exact t=110 with camera shake.
 * - Crater Shells (110..114t): When chibakuBreakBlocks=true, carves a 360-degree symmetric crater
 *   (6m..14m radius, 4..9 depth) across 5 concentric shells (flag 18 inner, UPDATE_ALL outer, zero drops).
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ChibakuTenseiAbility extends Ability implements Ability.Cooldown {

    public static final Identifier CHIBAKU_TENSEI_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chibaku_tensei");

    public static final float CHAKRA_COST = 160.0F;
    public static final float STAMINA_COST = 25.0F;
    public static final int COOLDOWN_TICKS = 580;
    public static final float BASE_DAMAGE = 78.0F;

    private static final int FAST_CARVE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final List<ActivePlayerChibaku> ACTIVE_CASTS = new ArrayList<>();

    private static final class ActivePlayerChibaku {
        final ServerLevel level;
        final UUID casterUuid;
        final Vec3 groundCenter;
        final Vec3 apexCenter;
        final double pullRadius;
        final double slamRadius;
        final double craterRadius;
        final int craterDepth;
        final int mastery;
        final float powerMult;
        final List<int[]> peelColumns;
        final List<List<int[]>> craterShells;
        int peelCursor = 0;
        int elapsedTicks = 0;
        int craterShellIndex = 0;
        boolean slammed = false;

        ActivePlayerChibaku(ServerLevel level, UUID casterUuid, Vec3 groundCenter,
                            Vec3 apexCenter, double pullRadius, double slamRadius,
                            double craterRadius, int craterDepth, int mastery, float powerMult) {
            this.level = level;
            this.casterUuid = casterUuid;
            this.groundCenter = groundCenter;
            this.apexCenter = apexCenter;
            this.pullRadius = pullRadius;
            this.slamRadius = slamRadius;
            this.craterRadius = craterRadius;
            this.craterDepth = craterDepth;
            this.mastery = mastery;
            this.powerMult = powerMult;
            if (ShinobiConfig.chibakuBreakBlocks) {
                List<List<int[]>> peelShells = ChibakuTenseiRules.computeCraterColumnsByShell(craterRadius * 0.72D, 1);
                this.peelColumns = peelShells.isEmpty() ? List.of() : peelShells.get(0);
                this.craterShells = ChibakuTenseiRules.computeCraterColumnsByShell(
                        craterRadius, ChibakuTenseiRules.CRATER_SHELL_TICKS);
            } else {
                this.peelColumns = List.of();
                this.craterShells = List.of();
            }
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
        int craterDepth = ChibakuTenseiRules.computeCraterDepth(mastery);
        double riseHeight = ChibakuTenseiRules.computeRiseHeight(mastery);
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
        Vec3 apex = ground.add(0.0D, riseHeight, 0.0D);

        // Sample surface palette ONCE at cast time (zero per-tick world palette scans)
        BlockPos surfacePos = BlockPos.containing(ground.x, ground.y - 1.0D, ground.z);
        String blockName = serverLevel.getBlockState(surfacePos).getBlock().toString();
        ChibakuTenseiRules.BiomePalette palette = ChibakuTenseiRules.samplePaletteFromBlockName(blockName);

        JutsuVisualEffectEntity fx = JutsuVisualEffectEntity.create(
                serverLevel, apex.x, apex.y, apex.z,
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE,
                ChibakuTenseiRules.VISUAL_TOTAL_TICKS, player.getYRot());
        fx.setCasterUUID(player.getUUID());
        fx.setVisualScale(meteorRadius);
        fx.setOriginPos(palette.r, palette.g, palette.b);
        serverLevel.addFreshEntity(fx);

        serverLevel.playSound(null, BlockPos.containing(apex), ShinobiSounds.AKATSUKI_LEADER_CHIBAKU.get(),
                SoundSource.PLAYERS, 1.5F, 0.92F);

        ACTIVE_CASTS.add(new ActivePlayerChibaku(
                serverLevel, player.getUUID(), ground, apex, pullRadius, slamRadius,
                craterRadius, craterDepth, mastery, powerMult));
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
                if (ShinobiConfig.chibakuBreakBlocks && !cast.peelColumns.isEmpty()) {
                    peelNextContiguousSurfaceBatch(cast, caster);
                }
            } else if (!cast.slammed && cast.elapsedTicks >= ChibakuTenseiRules.TOTAL_LIFE_TICKS) {
                cast.slammed = true;
                executeMeteorSlam(cast, caster);
            }

            if (cast.slammed) {
                if (ShinobiConfig.chibakuBreakBlocks && cast.craterShellIndex < cast.craterShells.size()) {
                    carveCraterShell(cast, caster, cast.craterShellIndex);
                    cast.craterShellIndex++;
                } else {
                    ACTIVE_CASTS.remove(i);
                }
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

    /**
     * Contiguous radial surface peel during Stage 2 (no random checkerboard holes, zero ItemEntity drops).
     */
    private static void peelNextContiguousSurfaceBatch(ActivePlayerChibaku cast, Player caster) {
        int remainingStageTicks = Math.max(1, ChibakuTenseiRules.STAGE2_END_TICK - cast.elapsedTicks);
        int remainingCols = cast.peelColumns.size() - cast.peelCursor;
        if (remainingCols <= 0) {
            return;
        }
        int batch = Math.min(18, Math.max(2, (int) Math.ceil(remainingCols / (double) remainingStageTicks)));
        BlockPos base = BlockPos.containing(cast.groundCenter);
        int end = Math.min(cast.peelColumns.size(), cast.peelCursor + batch);
        for (int idx = cast.peelCursor; idx < end; idx++) {
            int[] offset = cast.peelColumns.get(idx);
            int tx = base.getX() + offset[0];
            int tz = base.getZ() + offset[1];
            int topY = cast.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz) - 1;
            BlockPos pos = new BlockPos(tx, topY, tz);
            carveIfSafe(cast.level, pos, caster, FAST_CARVE_FLAGS);
        }
        cast.peelCursor = end;
    }

    private static void carveCraterShell(ActivePlayerChibaku cast, Player caster, int shellIdx) {
        List<int[]> shell = cast.craterShells.get(shellIdx);
        boolean isOuterShell = (shellIdx == cast.craterShells.size() - 1);
        int flags = isOuterShell ? Block.UPDATE_ALL : FAST_CARVE_FLAGS;
        BlockPos center = BlockPos.containing(cast.groundCenter);
        double rSq = cast.craterRadius * cast.craterRadius;
        for (int[] offset : shell) {
            int dx = offset[0];
            int dz = offset[1];
            double horizSq = dx * dx + dz * dz;
            double ratio = Math.max(0.0D, 1.0D - (horizSq / rSq));
            int depth = Math.max(1, (int) Math.round(cast.craterDepth * ratio));
            int tx = center.getX() + dx;
            int tz = center.getZ() + dz;
            int topY = cast.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz) - 1;
            for (int dy = 0; dy < depth; dy++) {
                carveIfSafe(cast.level, new BlockPos(tx, topY - dy, tz), caster, flags);
            }
        }
    }

    private static void carveIfSafe(ServerLevel level, BlockPos pos, Player caster, int flags) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.BEDROCK) || state.is(Blocks.OBSIDIAN)) {
            return;
        }
        boolean isProtected = !WorldProtectionHelper.canModifyBlock(level, pos, caster)
                || ValleyArenaManager.isProtectedArenaPos(level, pos);
        boolean hasBe = level.getBlockEntity(pos) != null;
        boolean isLiquid = !state.getFluidState().isEmpty();
        float speed = state.getDestroySpeed(level, pos);
        if (ChibakuTenseiRules.canBreakBlock(true, false, isProtected, hasBe, isLiquid, speed, 0, Integer.MAX_VALUE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
            clearFloatingFoliageAbove(level, pos, caster, FAST_CARVE_FLAGS);
        }
    }

    private static void clearFloatingFoliageAbove(ServerLevel level, BlockPos basePos, Player caster, int flags) {
        for (int dy = 1; dy <= 2; dy++) {
            BlockPos above = basePos.above(dy);
            BlockState aboveState = level.getBlockState(above);
            if (aboveState.isAir() || !aboveState.getFluidState().isEmpty()) {
                break;
            }
            boolean isSolid = aboveState.isSolid();
            boolean isReplaceableOrFoliage = aboveState.canBeReplaced()
                    || aboveState.is(Blocks.SHORT_GRASS)
                    || aboveState.is(Blocks.TALL_GRASS)
                    || aboveState.is(Blocks.FERN)
                    || aboveState.is(Blocks.LARGE_FERN)
                    || aboveState.is(Blocks.DEAD_BUSH)
                    || aboveState.is(Blocks.SNOW)
                    || aboveState.is(Blocks.DANDELION)
                    || aboveState.is(Blocks.POPPY);
            boolean hasBe = level.getBlockEntity(above) != null;
            boolean isProt = !WorldProtectionHelper.canModifyBlock(level, above, caster)
                    || ValleyArenaManager.isProtectedArenaPos(level, above);
            if (!ChibakuTenseiRules.shouldClearFloatingFoliage(isSolid, isReplaceableOrFoliage, hasBe, isProt)) {
                break;
            }
            level.setBlock(above, Blocks.AIR.defaultBlockState(), flags);
        }
    }

    private static void executeMeteorSlam(ActivePlayerChibaku cast, Player caster) {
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
        float shakeIntensity = (float) (0.85F + 0.60F * Ability.getMasteryProgress(cast.mastery));
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(shakeIntensity, 14, cast.groundCenter, 32.0F), caster);
        cast.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                cast.groundCenter.x, cast.groundCenter.y + 0.8D, cast.groundCenter.z,
                3, 2.2D, 0.5D, 2.2D, 0.0D);
        cast.level.playSound(null, BlockPos.containing(cast.groundCenter),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.65F, 0.62F);
    }

    public static void clearActiveCasts() {
        ACTIVE_CASTS.clear();
    }
}
