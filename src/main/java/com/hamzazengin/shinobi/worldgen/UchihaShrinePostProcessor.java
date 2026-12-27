package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * Post-processor for Grand Uchiha Shrine pieces placed by {@link AnchoredJigsawStructure}:
 * spawns the persistent {@link UchihaGuardianBossEntity} cleanly on the central shrine hall floor.
 */
public final class UchihaShrinePostProcessor {

    public static final double BOSS_DEDUP_RADIUS = 24.0D;

    private UchihaShrinePostProcessor() {
    }

    public static boolean isShrinePiece(@Nullable PoolElementStructurePiece poolPiece) {
        if (poolPiece == null) {
            return false;
        }
        return isShrineElement(poolPiece.getElement());
    }

    static boolean isShrineElement(@Nullable StructurePoolElement element) {
        if (element == null) {
            return false;
        }
        if (element instanceof SinglePoolElement single) {
            try {
                Identifier templateLocation = single.getTemplateLocation();
                if (templateLocation != null) {
                    return templateLocation.getPath().contains("uchiha_shrine");
                }
            } catch (RuntimeException ignored) {
                // Fall back to toString() if the element wraps an inline StructureTemplate
            }
        }
        return element.toString().contains("uchiha_shrine");
    }

    static boolean hasExistingBoss(WorldGenLevel level, int cx, int spawnY, int cz) {
        double safeRadius = Math.min(BOSS_DEDUP_RADIUS, 14.0D);
        AABB bossCheckBox = new AABB(cx, spawnY, cz, cx + 1, spawnY + 1, cz + 1).inflate(safeRadius);
        return !level.getEntitiesOfClass(UchihaGuardianBossEntity.class, bossCheckBox).isEmpty();
    }

    public static void maybeSpawnUchihaBoss(WorldGenLevel level, BoundingBox pieceBox, BoundingBox chunkBox) {
        int cx = (pieceBox.minX() + pieceBox.maxX()) / 2;
        int cz = (pieceBox.minZ() + pieceBox.maxZ()) / 2;
        if (!chunkBox.isInside(cx, pieceBox.minY(), cz)) {
            return;
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int defaultSpawnY = pieceBox.minY() + 6;
        int spawnY = defaultSpawnY;
        int minScanY = Math.max(pieceBox.minY() + 5, level.getMinY() + 1);
        int maxScanY = Math.min(level.getMaxY() - 3, pieceBox.minY() + 10);

        for (int scanY = maxScanY; scanY >= minScanY; scanY--) {
            BlockState below = level.getBlockState(pos.set(cx, scanY - 1, cz));
            BlockState at = level.getBlockState(pos.set(cx, scanY, cz));
            BlockState above = level.getBlockState(pos.set(cx, scanY + 1, cz));
            if (!below.isAir() && below.getFluidState().isEmpty() && at.isAir() && above.isAir()) {
                spawnY = scanY;
                break;
            }
        }

        if (hasExistingBoss(level, cx, spawnY, cz)) {
            return;
        }

        UchihaGuardianBossEntity boss = ShinobiEntities.UCHIHA_BOSS.get()
                .create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (boss != null) {
            boss.snapTo(cx + 0.5D, spawnY, cz + 0.5D, 180.0F, 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos.set(cx, spawnY, cz)),
                    EntitySpawnReason.STRUCTURE, null);
            boss.setHealth(boss.getMaxHealth());
            boss.setPersistenceRequired();
            level.addFreshEntityWithPassengers(boss);
        }
    }
}
