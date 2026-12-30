package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight temporary Path Echo summoned during Phase 2 of {@link AkatsukiLeaderBossEntity}.
 * Drops no XP or loot and automatically discards when its owner boss dies, shifts to Phase 3,
 * resets, or the server stops.
 */
public class PathEchoEntity extends PathfinderMob implements ChakraWaterWalker {

    private static final Set<PathEchoEntity> ACTIVE_ECHOES = Collections.newSetFromMap(new ConcurrentHashMap<>());

    @Nullable
    private UUID ownerBossUuid = null;
    private int lifeTicks = 0;
    private static final int MAX_LIFE_TICKS = 900; // 45s safety cap
    private double lastCheckX = 0.0D;
    private double lastCheckZ = 0.0D;
    private int stuckTicks = 0;
    private int stuckRecoveryCooldown = 0;

    public PathEchoEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        if (!level.isClientSide()) {
            ACTIVE_ECHOES.add(this);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AkatsukiLeaderBossRules.PATH_ECHO_MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 7.5D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new ShinobiWaterWalkNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void setOwnerBossUuid(@Nullable UUID ownerBossUuid) {
        this.ownerBossUuid = ownerBossUuid;
    }

    @Nullable
    public UUID getOwnerBossUuid() {
        return this.ownerBossUuid;
    }

    @Override
    public boolean canWalkOnWater() {
        return true;
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        ShinobiWaterWalkHelper.tickWaterWalk(this);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            this.lifeTicks++;
            if (this.lifeTicks > MAX_LIFE_TICKS) {
                this.discard();
                return;
            }
            if (this.ownerBossUuid != null) {
                Entity owner = serverLevel.getEntity(this.ownerBossUuid);
                if (!(owner instanceof AkatsukiLeaderBossEntity boss) || !boss.isAlive()) {
                    this.discard();
                    return;
                }
            }
            tickStuckRecovery();
        }
    }

    private void tickStuckRecovery() {
        if (this.stuckRecoveryCooldown > 0) {
            this.stuckRecoveryCooldown--;
        }
        var target = this.getTarget();
        if (target == null || !target.isAlive() || this.distanceToSqr(target) < 6.25D) {
            this.stuckTicks = 0;
            this.lastCheckX = this.getX();
            this.lastCheckZ = this.getZ();
            return;
        }
        this.stuckTicks++;
        if (this.stuckTicks < AkatsukiLeaderBossRules.STUCK_CHECK_TICKS) {
            return;
        }
        double dx = this.getX() - this.lastCheckX;
        double dz = this.getZ() - this.lastCheckZ;
        double distSq = dx * dx + dz * dz;
        if (AkatsukiLeaderBossRules.shouldTriggerStuckRecovery(this.stuckTicks, distSq, this.stuckRecoveryCooldown, true)) {
            double tx = target.getX() - this.getX();
            double tz = target.getZ() - this.getZ();
            double hLen = Math.sqrt(tx * tx + tz * tz);
            if (hLen > 1.0E-4D) {
                this.setDeltaMovement(tx / hLen * 0.42D, 0.36D, tz / hLen * 0.42D);
                this.needsSync = true;
            }
            this.stuckRecoveryCooldown = AkatsukiLeaderBossRules.STUCK_RECOVERY_COOLDOWN_TICKS;
        }
        this.stuckTicks = 0;
        this.lastCheckX = this.getX();
        this.lastCheckZ = this.getZ();
    }

    @Override
    public void remove(RemovalReason reason) {
        ACTIVE_ECHOES.remove(this);
        super.remove(reason);
    }

    public static void discardEchoesForBoss(UUID bossUuid) {
        for (PathEchoEntity echo : ACTIVE_ECHOES) {
            if (bossUuid.equals(echo.ownerBossUuid)) {
                echo.discard();
            }
        }
    }

    public static int countEchoesForBoss(UUID bossUuid) {
        int count = 0;
        for (PathEchoEntity echo : ACTIVE_ECHOES) {
            if (echo.isAlive() && bossUuid.equals(echo.ownerBossUuid)) {
                count++;
            }
        }
        return count;
    }

    public static void clearAllOnServerStop() {
        for (PathEchoEntity echo : ACTIVE_ECHOES) {
            echo.discard();
        }
        ACTIVE_ECHOES.clear();
    }

    @Override
    public void die(DamageSource source) {
        ACTIVE_ECHOES.remove(this);
        super.die(source);
    }
}
