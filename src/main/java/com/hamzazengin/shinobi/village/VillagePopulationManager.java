package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight, cooldown-gated village population balancer maintaining
 * {@code 8-12} villagers and {@code 4-6} village ninjas (including {@code 1-2} Jonin)
 * without causing entity bloat or spawning during active attacks.
 */
public final class VillagePopulationManager {

    public static final int MIN_TARGET_VILLAGERS = 8;
    public static final int MAX_TARGET_VILLAGERS = 12;
    public static final int CRITICAL_VILLAGER_THRESHOLD = 6;

    public static final int MIN_TARGET_NINJAS = 4;
    public static final int MAX_TARGET_NINJAS = 6;
    public static final int CRITICAL_NINJA_THRESHOLD = 3;
    public static final int MIN_JONIN_COUNT = 1;
    public static final int MAX_JONIN_COUNT = 2;

    public static final long REPLENISH_COOLDOWN_TICKS = 12000L;
    public static final double CHECK_RADIUS = 56.0D;
    public static final double THREAT_RADIUS = 48.0D;
    public static final int MAX_SPAWN_PER_CYCLE = 2;

    private static final Map<ShinobiVillage, Long> LAST_REPLENISH_TICK = new ConcurrentHashMap<>();

    private VillagePopulationManager() {
    }

    public record ReplenishPlan(int villagersToSpawn, int ninjasToSpawn, int joninToSpawn) {
        public boolean isEmpty() {
            return this.villagersToSpawn <= 0 && this.ninjasToSpawn <= 0;
        }
    }

    /**
     * Pure decision helper for headless testing.
     */
    public static ReplenishPlan computeReplenishPlan(int currentVillagers,
                                                     int currentNinjas,
                                                     int currentJonin,
                                                     boolean threatNearby,
                                                     long gameTime,
                                                     long lastReplenishTick) {
        if (threatNearby) {
            return new ReplenishPlan(0, 0, 0);
        }
        if (lastReplenishTick >= 0L && gameTime >= lastReplenishTick
                && (gameTime - lastReplenishTick) < REPLENISH_COOLDOWN_TICKS) {
            return new ReplenishPlan(0, 0, 0);
        }

        int spawnVillagers = 0;
        int spawnNinjas = 0;
        int spawnJonin = 0;
        int budget = MAX_SPAWN_PER_CYCLE;

        if (currentVillagers < CRITICAL_VILLAGER_THRESHOLD && currentVillagers < MAX_TARGET_VILLAGERS && budget > 0) {
            int need = Math.min(MIN_TARGET_VILLAGERS - currentVillagers, MAX_TARGET_VILLAGERS - currentVillagers);
            spawnVillagers = Math.min(budget, Math.max(0, need));
            budget -= spawnVillagers;
        }
        if (currentNinjas < CRITICAL_NINJA_THRESHOLD && currentNinjas < MAX_TARGET_NINJAS && budget > 0) {
            int need = Math.min(MIN_TARGET_NINJAS - currentNinjas, MAX_TARGET_NINJAS - currentNinjas);
            spawnNinjas = Math.min(budget, Math.max(0, need));
            if (currentJonin < MIN_JONIN_COUNT) {
                spawnJonin = Math.min(spawnNinjas, Math.min(MAX_JONIN_COUNT - currentJonin, MIN_JONIN_COUNT));
            }
        }
        return new ReplenishPlan(spawnVillagers, spawnNinjas, spawnJonin);
    }

    public static void tickMaintenance(ServerPlayer player) {
        ServerLevel level = player.level();
        ShinobiVillage village = VillageRegionHelper.findVillageAt(level, player.blockPosition());
        if (village == null || VillageDefenseManager.isDefenseActive(village)) {
            return;
        }
        long gameTime = level.getGameTime();
        long lastTick = LAST_REPLENISH_TICK.getOrDefault(village, -1L);
        BlockPos anchor = player.blockPosition();
        AABB scanBox = new AABB(anchor).inflate(CHECK_RADIUS);

        boolean threatNearby = !level.getEntitiesOfClass(RogueNinjaEntity.class, new AABB(anchor).inflate(THREAT_RADIUS)).isEmpty()
                || !level.getEntitiesOfClass(AkatsukiNinjaEntity.class, new AABB(anchor).inflate(THREAT_RADIUS)).isEmpty();

        List<ShinobiVillagerEntity> villagers = level.getEntitiesOfClass(ShinobiVillagerEntity.class, scanBox,
                e -> e.isAlive() && ShinobiVillage.fromVillageType(e.getVillageType()) == village);
        List<VillageNinjaEntity> ninjas = level.getEntitiesOfClass(VillageNinjaEntity.class, scanBox,
                e -> e.isAlive() && ShinobiVillage.fromVillageType(e.getVillageType()) == village);
        int currentJonin = (int) ninjas.stream().filter(VillageNinjaEntity::isJonin).count();

        ReplenishPlan plan = computeReplenishPlan(
                villagers.size(), ninjas.size(), currentJonin, threatNearby, gameTime, lastTick);
        if (plan.isEmpty()) {
            return;
        }

        boolean spawnedAny = false;
        int suppliers = (int) villagers.stream().filter(v -> v.getRole() == ShinobiVillagerEntity.VillagerRole.SUPPLIER).count();
        int artisans = (int) villagers.stream().filter(v -> v.getRole() == ShinobiVillagerEntity.VillagerRole.ARTISAN).count();

        for (int i = 0; i < plan.villagersToSpawn(); i++) {
            BlockPos spawnPos = findSafeSpawnPos(level, anchor, 12);
            if (spawnPos == null) {
                continue;
            }
            EntityType<ShinobiVillagerEntity> type = resolveVillagerEntityType(village);
            ShinobiVillagerEntity entity = type.create(level, EntitySpawnReason.REINFORCEMENT);
            if (entity == null) {
                continue;
            }
            ShinobiVillagerEntity.VillagerRole nextRole;
            if (suppliers <= artisans && suppliers < 3) {
                nextRole = ShinobiVillagerEntity.VillagerRole.SUPPLIER;
                suppliers++;
            } else if (artisans < 3) {
                nextRole = ShinobiVillagerEntity.VillagerRole.ARTISAN;
                artisans++;
            } else {
                nextRole = ShinobiVillagerEntity.VillagerRole.CIVILIAN;
            }
            entity.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
            entity.setRole(nextRole);
            entity.setHomePos(anchor);
            entity.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.REINFORCEMENT, null);
            level.addFreshEntity(entity);
            spawnedAny = true;
        }

        int joninLeft = plan.joninToSpawn();
        for (int i = 0; i < plan.ninjasToSpawn(); i++) {
            BlockPos spawnPos = findSafeSpawnPos(level, anchor, 14);
            if (spawnPos == null) {
                continue;
            }
            EntityType<VillageNinjaEntity> type = resolveNinjaEntityType(village);
            VillageNinjaEntity entity = type.create(level, EntitySpawnReason.REINFORCEMENT);
            if (entity == null) {
                continue;
            }
            boolean makeJonin = joninLeft > 0;
            if (makeJonin) {
                joninLeft--;
            }
            entity.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
            entity.setRankVariant(makeJonin
                    ? VillageNinjaEntity.NinjaRankVariant.JONIN
                    : VillageNinjaEntity.NinjaRankVariant.CHUNIN);
            entity.setHomePos(anchor);
            entity.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.REINFORCEMENT, null);
            level.addFreshEntity(entity);
            spawnedAny = true;
        }

        if (spawnedAny) {
            LAST_REPLENISH_TICK.put(village, gameTime);
        }
    }

    @Nullable
    private static BlockPos findSafeSpawnPos(ServerLevel level, BlockPos center, int radius) {
        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = level.getRandom().nextInt(radius * 2 + 1) - radius;
            int dz = level.getRandom().nextInt(radius * 2 + 1) - radius;
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            if (!level.isLoaded(new BlockPos(x, center.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (level.isInWorldBounds(pos)
                    && level.getBlockState(pos).isAir()
                    && level.getBlockState(pos.above()).isAir()
                    && level.getBlockState(pos.below()).isSolid()) {
                return pos;
            }
        }
        return null;
    }

    private static EntityType<ShinobiVillagerEntity> resolveVillagerEntityType(ShinobiVillage village) {
        return switch (village) {
            case SUNA -> ShinobiEntities.SUNA_VILLAGER.get();
            case KIRI -> ShinobiEntities.KIRI_VILLAGER.get();
            case KUMO -> ShinobiEntities.KUMO_VILLAGER.get();
            case IWA -> ShinobiEntities.IWA_VILLAGER.get();
            case KONOHA -> ShinobiEntities.KONOHA_VILLAGER.get();
        };
    }

    private static EntityType<VillageNinjaEntity> resolveNinjaEntityType(ShinobiVillage village) {
        return switch (village) {
            case SUNA -> ShinobiEntities.SUNA_NINJA.get();
            case KIRI -> ShinobiEntities.KIRI_NINJA.get();
            case KUMO -> ShinobiEntities.KUMO_NINJA.get();
            case IWA -> ShinobiEntities.IWA_NINJA.get();
            case KONOHA -> ShinobiEntities.KONOHA_NINJA.get();
        };
    }

    public static void clearAll() {
        LAST_REPLENISH_TICK.clear();
    }
}
