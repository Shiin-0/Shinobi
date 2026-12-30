package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.village.DefenseSessionState.DefenseSession;
import com.hamzazengin.shinobi.village.VillageDefenseManager.DefenseLeaderSpawnListener;
import com.hamzazengin.shinobi.village.VillageDefenseManager.WavePlan;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Package-private wave spawning, safe ring placement, raider tagging, and pathing/glow updates
 * for {@link VillageDefenseManager}.
 */
final class DefenseWaveSpawner {

    private static final int GLOW_THRESHOLD = 2;
    private static final int GLOW_INTERVAL_TICKS = 40;
    private static final int GLOW_DURATION_TICKS = 60;

    private DefenseWaveSpawner() {
    }

    static void startNextWave(ServerLevel level, DefenseSession session, long gameTime,
                              Map<UUID, ShinobiVillage> raiderToVillage,
                              List<DefenseLeaderSpawnListener> listeners) {
        session.currentWave++;
        session.waitingNextWave = false;
        session.waveStartTick = gameTime;
        session.lastGlowTick = gameTime;
        session.activeRaiders.clear();

        WavePlan plan = DefenseSessionState.computeWavePlan(
                session.currentWave, session.participants.size(), session.highestRank);
        RandomSource rng = level.getRandom();
        int spawned = 0;

        for (int i = 0; i < plan.rogueCount(); i++) {
            BlockPos pos = findSafeRaiderSpawn(level, session.anchorPos, rng);
            RogueNinjaEntity rogue = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
            if (rogue != null) {
                rogue.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                rogue.setPersistenceRequired();
                tagRaider(rogue, session.village);
                level.addFreshEntity(rogue);
                session.activeRaiders.add(rogue.getUUID());
                raiderToVillage.put(rogue.getUUID(), session.village);
                spawned++;
            }
        }

        if (plan.spawnLeader()) {
            BlockPos pos = findSafeRaiderSpawn(level, session.anchorPos, rng);
            LivingEntity leader = spawnLeader(level, session, pos, plan.eliteAkatsukiLeader());
            if (leader != null) {
                session.activeRaiders.add(leader.getUUID());
                raiderToVillage.put(leader.getUUID(), session.village);
                if (session.currentWave >= VillageDefenseManager.TOTAL_WAVES) {
                    session.wave3LeaderUuid = leader.getUUID();
                }
                spawned++;
                for (DefenseLeaderSpawnListener listener : listeners) {
                    listener.onLeaderSpawned(level, session.village, leader, plan.eliteAkatsukiLeader());
                }
            }
        }

        session.waveInitialCount = Math.max(1, spawned);
        DefenseHudAndRewards.updateBossBar(session, spawned, gameTime);

        level.playSound(null, session.anchorPos, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.2F, 1.0F);
        Component waveMsg = Component.translatable("shinobi.village_defense.wave_started",
                Component.translatable(session.village.getTranslationKey()),
                session.currentWave, VillageDefenseManager.TOTAL_WAVES).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        DefenseHudAndRewards.notifyNearbyParticipants(level, session, waveMsg);
    }

    @Nullable
    static LivingEntity spawnLeader(ServerLevel level, DefenseSession session, BlockPos pos, boolean elite) {
        if (elite) {
            AkatsukiNinjaEntity akatsuki = ShinobiEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.EVENT);
            if (akatsuki != null) {
                akatsuki.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
                akatsuki.setPersistenceRequired();
                tagRaider(akatsuki, session.village);
                level.addFreshEntity(akatsuki);
                return akatsuki;
            }
        }
        RogueNinjaEntity captain = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
        if (captain != null) {
            captain.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            captain.setPersistenceRequired();
            var maxHp = captain.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(maxHp.getBaseValue() * 1.5D);
                captain.setHealth(captain.getMaxHealth());
            }
            var armor = captain.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                armor.setBaseValue(armor.getBaseValue() + 4.0D);
            }
            captain.setCustomName(Component.translatable("shinobi.village_defense.rogue_captain"));
            captain.setCustomNameVisible(true);
            tagRaider(captain, session.village);
            level.addFreshEntity(captain);
            return captain;
        }
        return null;
    }

    static void tagRaider(Mob mob, ShinobiVillage village) {
        mob.getPersistentData().putBoolean(VillageDefenseManager.RAIDER_TAG, true);
        mob.getPersistentData().putString(VillageDefenseManager.DEFENSE_VILLAGE_TAG, village.getId());
    }

    static BlockPos findSafeRaiderSpawn(ServerLevel level, BlockPos anchor, RandomSource rng) {
        BlockPos found = trySampleRing(level, anchor, 24, 36, 16, rng);
        if (found != null) {
            return found;
        }
        found = trySampleRing(level, anchor, 12, 22, 12, rng);
        return found != null ? found : anchor;
    }

    @Nullable
    private static BlockPos trySampleRing(ServerLevel level, BlockPos anchor, int minR, int maxR, int attempts, RandomSource rng) {
        for (int i = 0; i < attempts; i++) {
            double angle = rng.nextDouble() * Math.PI * 2.0D;
            int radius = minR + rng.nextInt(Math.max(1, maxR - minR + 1));
            int x = anchor.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = anchor.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos probe = new BlockPos(x, anchor.getY(), z);
            if (!level.isLoaded(probe)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos candidate = new BlockPos(x, y, z);
            BlockPos below = candidate.below();
            if (level.getFluidState(below).isEmpty()
                    && level.getBlockState(candidate).isAir()
                    && level.getBlockState(candidate.above()).isAir()
                    && level.getBlockState(below).isSolidRender()) {
                return candidate;
            }
        }
        return null;
    }

    static int pruneAndGuideRaiders(ServerLevel level, DefenseSession session, long gameTime,
                                    Map<UUID, ShinobiVillage> raiderToVillage) {
        Iterator<UUID> it = session.activeRaiders.iterator();
        List<LivingEntity> aliveList = new ArrayList<>();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                raiderToVillage.remove(id);
                continue;
            }
            aliveList.add(living);
            if (living instanceof Mob mob && mob.getTarget() == null
                    && mob.blockPosition().distSqr(session.anchorPos) > 16.0D * 16.0D) {
                mob.getNavigation().moveTo(
                        session.anchorPos.getX() + 0.5D,
                        session.anchorPos.getY(),
                        session.anchorPos.getZ() + 0.5D,
                        1.05D);
            }
        }

        if (aliveList.size() <= GLOW_THRESHOLD && !aliveList.isEmpty()
                && (gameTime - session.lastGlowTick) >= GLOW_INTERVAL_TICKS) {
            session.lastGlowTick = gameTime;
            for (LivingEntity living : aliveList) {
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_DURATION_TICKS, 0, false, false));
            }
        }
        return aliveList.size();
    }
}
