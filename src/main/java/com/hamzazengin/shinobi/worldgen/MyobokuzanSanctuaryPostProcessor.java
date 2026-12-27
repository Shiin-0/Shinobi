package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * Post-processor for Myōbokuzan Sanctuary pieces placed by {@link AnchoredJigsawStructure}:
 * carves the circular mossy combat arena &amp; tranquil water ring while protecting the
 * sanctuary shrine hall columns, erects four stone-lantern corner pillars, and spawns
 * the {@link SageTrialBossEntity}.
 */
public final class MyobokuzanSanctuaryPostProcessor {

    public static final int ARENA_OUTER_RADIUS = 18;
    public static final int ARENA_DAIS_RADIUS_SQ = 144;
    public static final int ARENA_WATER_RING_RADIUS_SQ = 289;
    public static final int ARENA_HEADROOM_HEIGHT = 12;

    private MyobokuzanSanctuaryPostProcessor() {
    }

    public static boolean isSanctuaryPiece(@Nullable PoolElementStructurePiece poolPiece) {
        if (poolPiece == null) {
            return false;
        }
        return isSanctuaryElement(poolPiece.getElement());
    }

    static boolean isSanctuaryElement(@Nullable StructurePoolElement element) {
        if (element == null) {
            return false;
        }
        if (element instanceof SinglePoolElement single) {
            try {
                Identifier templateLocation = single.getTemplateLocation();
                if (templateLocation != null) {
                    return templateLocation.getPath().contains("myobokuzan_sanctuary");
                }
            } catch (RuntimeException ignored) {
                // Fall back to toString() if the element wraps an inline StructureTemplate
            }
        }
        return element.toString().contains("myobokuzan_sanctuary");
    }

    static boolean hasExistingBoss(WorldGenLevel level, int cx, int spawnY, int cz) {
        AABB bossCheckBox = new AABB(cx, spawnY, cz, cx + 1, spawnY + 1, cz + 1).inflate(14.0D);
        return !level.getEntitiesOfClass(SageTrialBossEntity.class, bossCheckBox).isEmpty();
    }

    public static void maybeSpawnMyobokuzanBoss(WorldGenLevel level, BoundingBox pieceBox, BoundingBox chunkBox) {
        int cx = (pieceBox.minX() + pieceBox.maxX()) / 2;
        int cz = (pieceBox.minZ() + pieceBox.maxZ()) / 2;
        int worldMinY = level.getMinY();
        int worldMaxY = level.getMaxY() - 1;
        int arenaFloorY = Math.max(worldMinY + 3, Math.min(worldMaxY - 4, pieceBox.minY() + 1));
        int outerRadius = ARENA_OUTER_RADIUS;

        int minX = Math.max(chunkBox.minX(), cx - outerRadius);
        int maxX = Math.min(chunkBox.maxX(), cx + outerRadius);
        int minZ = Math.max(chunkBox.minZ(), cz - outerRadius);
        int maxZ = Math.min(chunkBox.maxZ(), cz + outerRadius);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int maxClearY = Math.min(worldMaxY, arenaFloorY + ARENA_HEADROOM_HEIGHT);

        for (int x = minX; x <= maxX; x++) {
            int dx = x - cx;
            for (int z = minZ; z <= maxZ; z++) {
                int dz = z - cz;
                int distSq = dx * dx + dz * dz;
                if (distSq > outerRadius * outerRadius) {
                    continue;
                }

                // Preserve the Sanctuary Shrine Hall walls, roof, chest, and toad statue
                boolean protectedColumn = isProtectedSanctuaryColumn(level, pos, x, z, arenaFloorY, maxClearY);
                int hash = (x * 73428767) ^ (z * 912931);

                // Clear headroom above the combat arena (Y+1..Y+12) so boss & players never clip
                if (!protectedColumn) {
                    for (int y = arenaFloorY + 1; y <= maxClearY; y++) {
                        BlockState existing = level.getBlockState(pos.set(x, y, z));
                        if (!existing.isAir() && !isProtectedSanctuaryBlock(existing)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }

                if (distSq <= ARENA_DAIS_RADIUS_SQ) {
                    // Circular mossy stone-brick & cracked/cobbled combat dais (radius 12)
                    if (!protectedColumn) {
                        level.setBlock(pos.set(x, arenaFloorY - 1, z), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
                        BlockState daisBlock = pickArenaStoneBlock(hash, false);
                        level.setBlock(pos.set(x, arenaFloorY, z), daisBlock, 2);

                        // Center raised 1-block stone shrine pad (radius ~3)
                        if (distSq <= 10) {
                            BlockState padBlock = (dx == 0 && dz == 0)
                                    ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                                    : pickArenaStoneBlock(hash, true);
                            level.setBlock(pos.set(x, arenaFloorY + 1, z), padBlock, 2);
                        }
                    }
                } else if (distSq <= ARENA_WATER_RING_RADIUS_SQ && !protectedColumn) {
                    // Surrounding shallow tranquil water ring (radius 12..17, 1-2 blocks deep)
                    boolean shallowRim = distSq >= 250 || (hash & 7) == 0;
                    level.setBlock(pos.set(x, arenaFloorY - 3, z), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);

                    if ((hash & 15) == 3 && !shallowRim) {
                        level.setBlock(pos.set(x, arenaFloorY - 2, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
                    } else {
                        level.setBlock(pos.set(x, arenaFloorY - 2, z), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
                    }

                    if (shallowRim) {
                        level.setBlock(pos.set(x, arenaFloorY - 1, z), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
                    } else {
                        level.setBlock(pos.set(x, arenaFloorY - 1, z), Blocks.WATER.defaultBlockState(), 2);
                    }
                    level.setBlock(pos.set(x, arenaFloorY, z), Blocks.WATER.defaultBlockState(), 2);

                    // Dotted lily pads floating on the water ring
                    if ((hash & 7) == 1 && distSq >= 165) {
                        level.setBlock(pos.set(x, arenaFloorY + 1, z), Blocks.LILY_PAD.defaultBlockState(), 2);
                    }
                } else if (!protectedColumn) {
                    // Retaining mossy rim around the water ring so water never spills
                    for (int y = arenaFloorY - 2; y <= arenaFloorY; y++) {
                        BlockState existing = level.getBlockState(pos.set(x, y, z));
                        if (existing.isAir() || !existing.getFluidState().isEmpty()) {
                            level.setBlock(pos, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // 4 corner stone pillars topped with ShinobiBlocks.STONE_LANTERN (scaled to 18-radius arena)
        int[][] corners = {{-12, -12}, {12, -12}, {-12, 12}, {12, 12}};
        for (int[] corner : corners) {
            int px = cx + corner[0];
            int pz = cz + corner[1];
            if (!chunkBox.isInside(px, arenaFloorY, pz)) {
                continue;
            }
            if (isProtectedSanctuaryColumn(level, pos, px, pz, arenaFloorY, maxClearY)) {
                continue;
            }
            level.setBlock(pos.set(px, arenaFloorY - 2, pz), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY - 1, pz), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY, pz), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY + 1, pz), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY + 2, pz), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY + 3, pz), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState(), 2);
            level.setBlock(pos.set(px, arenaFloorY + 4, pz), ShinobiBlocks.STONE_LANTERN.get().defaultBlockState(), 2);
        }

        if (!chunkBox.isInside(cx, pieceBox.minY(), cz)) {
            return;
        }

        int spawnY = arenaFloorY + 2;
        for (int scanY = Math.min(level.getMaxY() - 3, arenaFloorY + 5); scanY >= arenaFloorY; scanY--) {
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

        SageTrialBossEntity boss = ShinobiEntities.SAGE_TRIAL_BOSS.get()
                .create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (boss != null) {
            boss.snapTo(cx + 0.5D, spawnY, cz + 0.5D, 0.0F, 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos.set(cx, spawnY, cz)),
                    EntitySpawnReason.STRUCTURE, null);
            boss.setHealth(boss.getMaxHealth());
            boss.setPersistenceRequired();
            level.addFreshEntityWithPassengers(boss);
        }
    }

    public static BlockState pickArenaStoneBlock(int hash, boolean innerPad) {
        int m = Math.floorMod(hash, 10);
        if (innerPad) {
            if (m < 5) {
                return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            }
            if (m < 8) {
                return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            }
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (m < 4) {
            return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        }
        if (m < 7) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (m < 9) {
            return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        return Blocks.STONE_BRICKS.defaultBlockState();
    }

    public static boolean isProtectedSanctuaryColumn(WorldGenLevel level, BlockPos.MutableBlockPos pos,
                                                     int x, int z, int minY, int maxY) {
        for (int y = minY; y <= maxY; y++) {
            if (isProtectedSanctuaryBlock(level.getBlockState(pos.set(x, y, z)))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isProtectedSanctuaryBlock(BlockState state) {
        return state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.TERRACOTTA)
                || state.is(Blocks.RED_NETHER_BRICK_STAIRS)
                || state.is(Blocks.RED_NETHER_BRICK_SLAB)
                || state.is(Blocks.DARK_OAK_PLANKS)
                || state.is(Blocks.CHEST)
                || state.is(Blocks.GOLD_BLOCK)
                || state.getBlock() instanceof LightningRodBlock
                || state.is(Blocks.OAK_LOG)
                || state.is(Blocks.LANTERN);
    }
}
