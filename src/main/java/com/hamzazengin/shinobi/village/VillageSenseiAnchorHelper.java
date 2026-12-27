package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ensures every Great Shinobi Village plaza has at most one persistent {@link VillageSenseiEntity}
 * in both newly generated and legacy worlds, with anti-duplicate and post-death recovery guards.
 */
public final class VillageSenseiAnchorHelper {

    public static final double DUPLICATE_CHECK_RADIUS = 24.0D;
    public static final double THREAT_CHECK_RADIUS = 40.0D;
    public static final long DEATH_RECOVERY_COOLDOWN_TICKS = 12000L;

    private static final Map<ShinobiVillage, Long> LAST_DEATH_TICK = new ConcurrentHashMap<>();

    private VillageSenseiAnchorHelper() {
    }

    /**
     * Pure decision helper for headless unit testing.
     * Legacy worlds with no prior recorded death spawn immediately; accidental deaths wait 12000 ticks.
     */
    public static boolean canSpawnSensei(boolean inShinobiVillage,
                                         boolean senseiAlreadyNearby,
                                         boolean threatNearby,
                                         long gameTime,
                                         long lastDeathTick) {
        if (!inShinobiVillage || senseiAlreadyNearby || threatNearby) {
            return false;
        }
        if (lastDeathTick >= 0L && gameTime >= lastDeathTick
                && (gameTime - lastDeathTick) < DEATH_RECOVERY_COOLDOWN_TICKS) {
            return false;
        }
        return true;
    }

    public static void recordSenseiDeath(@Nullable ShinobiVillage village, long gameTime) {
        if (village != null) {
            LAST_DEATH_TICK.put(village, gameTime);
        }
    }

    public static long getLastDeathTick(@Nullable ShinobiVillage village) {
        if (village == null) {
            return -1L;
        }
        return LAST_DEATH_TICK.getOrDefault(village, -1L);
    }

    /**
     * Checks a {@code MissionBoardBlock} position and spawns exactly one village Sensei if it is inside
     * a Shinobi village, no Sensei is already nearby, no threat is active, and any death cooldown expired.
     * Player-placed boards outside the five Shinobi villages never spawn a Sensei.
     */
    @Nullable
    public static VillageSenseiEntity ensureSenseiForVillageBoard(ServerLevel level, BlockPos boardPos) {
        if (level == null || boardPos == null || !level.isLoaded(boardPos)) {
            return null;
        }
        ShinobiVillage village = VillageRegionHelper.findVillageAt(level, boardPos);
        if (village == null) {
            return null;
        }
        AABB dupBox = new AABB(boardPos).inflate(DUPLICATE_CHECK_RADIUS);
        boolean alreadyNearby = !level.getEntitiesOfClass(
                VillageSenseiEntity.class, dupBox,
                e -> e.isAlive() && e.getVillage() == village
        ).isEmpty();
        AABB threatBox = new AABB(boardPos).inflate(THREAT_CHECK_RADIUS);
        boolean threatNearby = !level.getEntitiesOfClass(RogueNinjaEntity.class, threatBox).isEmpty()
                || !level.getEntitiesOfClass(AkatsukiNinjaEntity.class, threatBox).isEmpty();

        long gameTime = level.getGameTime();
        long lastDeath = getLastDeathTick(village);
        if (!canSpawnSensei(true, alreadyNearby, threatNearby, gameTime, lastDeath)) {
            return null;
        }

        BlockPos spawnPos = findSafePlazaSpot(level, boardPos);
        if (spawnPos == null) {
            return null;
        }
        VillageSenseiEntity sensei = ShinobiEntities.VILLAGE_SENSEI.get().create(level, EntitySpawnReason.STRUCTURE);
        if (sensei == null) {
            return null;
        }
        sensei.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        sensei.setVillage(village);
        sensei.setHomePos(boardPos);
        sensei.setHomeRadius(VillageSenseiEntity.DEFAULT_HOME_RADIUS);
        sensei.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.STRUCTURE, null);
        level.addFreshEntity(sensei);
        return sensei;
    }

    @Nullable
    private static BlockPos findSafePlazaSpot(ServerLevel level, BlockPos boardPos) {
        int[][] offsets = {
                {0, -2}, {0, 2}, {2, 0}, {-2, 0},
                {2, -2}, {-2, -2}, {2, 2}, {-2, 2},
                {0, -3}, {3, 0}, {-3, 0}, {0, 3}
        };
        for (int[] off : offsets) {
            BlockPos base = boardPos.offset(off[0], 0, off[1]);
            for (int dy = -2; dy <= 2; dy++) {
                BlockPos candidate = base.offset(0, dy, 0);
                if (!level.isLoaded(candidate) || !level.isInWorldBounds(candidate)) {
                    continue;
                }
                if (level.getBlockState(candidate).isAir()
                        && level.getBlockState(candidate.above()).isAir()
                        && level.getBlockState(candidate.below()).isSolid()) {
                    return candidate;
                }
            }
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, boardPos.getX(), boardPos.getZ() + 2);
        BlockPos fallback = new BlockPos(boardPos.getX(), y, boardPos.getZ() + 2);
        return (level.isInWorldBounds(fallback) && level.isLoaded(fallback)) ? fallback : null;
    }

    public static void clearAll() {
        LAST_DEATH_TICK.clear();
    }
}
