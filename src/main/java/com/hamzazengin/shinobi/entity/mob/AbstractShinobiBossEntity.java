package com.hamzazengin.shinobi.entity.mob;

import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Shared base class for Shinobi shrine/trial boss entities ({@link UchihaGuardianBossEntity}
 * and {@link SageTrialBossEntity}), consolidating boss bar lifecycle, water-walk navigation,
 * telegraph windup state, {@link NinjaJutsuCooldowns} (including PvE chakra disruption),
 * participant tracking, and common NBT persistence.
 */
public abstract class AbstractShinobiBossEntity extends PathfinderMob implements NinjaJutsuUser, ChakraWaterWalker {

    public static final double BOSS_PARTICIPATION_RADIUS = 32.0D;

    protected final ServerBossEvent bossEvent;
    protected final Set<ServerPlayer> trackingPlayers = new HashSet<>();
    protected final Set<UUID> participantUuids = new HashSet<>();
    protected final NinjaJutsuCooldowns jutsuCooldowns;

    protected boolean duelActive = false;
    protected boolean pendingPhase2Shockwave = false;

    protected BossTelegraphHelper.TelegraphType activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
    protected int telegraphTicksRemaining = 0;
    protected int telegraphTotalTicks = 0;
    @Nullable
    protected Vec3 telegraphLockedTargetPos = null;
    protected Vec3 telegraphLockedDir = Vec3.ZERO;
    protected double pendingShockwaveRadius;
    protected float pendingShockwaveDamage;

    protected AbstractShinobiBossEntity(
            EntityType<? extends PathfinderMob> type,
            Level level,
            Component bossTitle,
            BossEvent.BossBarColor barColor,
            BossEvent.BossBarOverlay barOverlay,
            int xpReward,
            int globalJutsuCooldownTicks,
            double defaultShockwaveRadius,
            float defaultShockwaveDamage) {
        super(type, level);
        this.xpReward = xpReward;
        this.bossEvent = new ServerBossEvent(UUID.randomUUID(), bossTitle, barColor, barOverlay);
        this.bossEvent.setVisible(false);
        this.jutsuCooldowns = new NinjaJutsuCooldowns(globalJutsuCooldownTicks);
        this.pendingShockwaveRadius = defaultShockwaveRadius;
        this.pendingShockwaveDamage = defaultShockwaveDamage;
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new ShinobiWaterWalkNavigation(this, level);
    }

    public BossTelegraphHelper.TelegraphType getActiveTelegraph() {
        return this.activeTelegraph;
    }

    public int getTelegraphTicksRemaining() {
        return this.telegraphTicksRemaining;
    }

    @Override
    public boolean isBossTelegraphWindingUp() {
        return BossTelegraphHelper.isWindingUp(this.activeTelegraph, this.telegraphTicksRemaining);
    }

    @Override
    public NinjaJutsuCooldowns getJutsuCooldowns() {
        return this.jutsuCooldowns;
    }

    public abstract boolean isDuelActive();

    public abstract boolean isPhaseTwo();

    Set<ServerPlayer> getTrackingPlayers() {
        return this.trackingPlayers;
    }

    protected void clearTelegraph() {
        this.activeTelegraph = BossTelegraphHelper.TelegraphType.NONE;
        this.telegraphTicksRemaining = 0;
        this.telegraphTotalTicks = 0;
        this.telegraphLockedTargetPos = null;
        this.telegraphLockedDir = Vec3.ZERO;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.trackingPlayers.add(player);
        if (this.duelActive) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.trackingPlayers.remove(player);
        this.bossEvent.removePlayer(player);
    }

    protected void saveCommonBossData(ValueOutput output) {
        output.putBoolean("DuelActive", this.duelActive);
        output.store("Participants", UUIDUtil.CODEC.listOf(), List.copyOf(this.participantUuids));
    }

    protected void readCommonBossData(ValueInput input) {
        this.duelActive = input.getBooleanOr("DuelActive", false);
        this.bossEvent.setVisible(this.duelActive);
        this.participantUuids.clear();
        input.read("Participants", UUIDUtil.CODEC.listOf()).ifPresent(this.participantUuids::addAll);
    }

    protected Set<ServerPlayer> collectBossWinners(ServerLevel serverLevel, DamageSource source, double radius) {
        Set<ServerPlayer> winners = new HashSet<>();
        if (source.getEntity() instanceof ServerPlayer killer) {
            winners.add(killer);
        }
        double maxDistSq = radius * radius;
        for (ServerPlayer sp : serverLevel.players()) {
            if (sp.distanceToSqr(this) <= maxDistSq
                    && (this.participantUuids.contains(sp.getUUID()) || this.bossEvent.getPlayers().contains(sp))) {
                winners.add(sp);
            }
        }
        return winners;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        this.trackingPlayers.clear();
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }
}
