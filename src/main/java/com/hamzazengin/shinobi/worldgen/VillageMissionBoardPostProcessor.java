package com.hamzazengin.shinobi.worldgen;

import com.hamzazengin.shinobi.block.MissionBoardBlock;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Post-processor for village centerpiece pieces placed by {@link AnchoredJigsawStructure}:
 * deterministically places an interactive 3x3 {@link MissionBoardBlock} in the outdoor plaza
 * of each of the 5 great shinobi villages (Konoha, Suna, Kiri, Kumo, Iwa).
 */
public final class VillageMissionBoardPostProcessor {

    public record BoardPlacement(String templatePath, int localX, int localY, int localZ, Direction localFacing) {
    }

    /**
     * Verified outdoor plaza anchor coordinates (BOTTOM_CENTER part) for each village centerpiece NBT.
     * Each slot has a 3x3 open air footprint on solid ground with unobstructed front standing space.
     */
    public static final List<BoardPlacement> VILLAGE_PLACEMENTS = List.of(
            new BoardPlacement("konoha_plaza", 18, 2, 5, Direction.NORTH),
            new BoardPlacement("suna_dome", 18, 2, 5, Direction.NORTH),
            new BoardPlacement("kiri_tower", 17, 2, 5, Direction.NORTH),
            new BoardPlacement("kumo_peak_tower", 17, 2, 5, Direction.NORTH),
            new BoardPlacement("iwa_keep", 18, 2, 4, Direction.NORTH)
    );

    private VillageMissionBoardPostProcessor() {
    }

    @Nullable
    public static BoardPlacement findPlacement(@Nullable PoolElementStructurePiece poolPiece) {
        if (poolPiece == null) {
            return null;
        }
        return findPlacement(poolPiece.getElement());
    }

    @Nullable
    static BoardPlacement findPlacement(@Nullable StructurePoolElement element) {
        if (element == null) {
            return null;
        }
        String path = null;
        if (element instanceof SinglePoolElement single) {
            try {
                Identifier templateLocation = single.getTemplateLocation();
                if (templateLocation != null) {
                    path = templateLocation.getPath();
                }
            } catch (RuntimeException ignored) {
                // Fall back to toString() if the element wraps an inline StructureTemplate
            }
        }
        String fallback = path != null ? path : element.toString();
        for (BoardPlacement placement : VILLAGE_PLACEMENTS) {
            if (fallback.contains(placement.templatePath())) {
                return placement;
            }
        }
        return null;
    }

    public static boolean isVillageCenterPiece(@Nullable PoolElementStructurePiece poolPiece) {
        return findPlacement(poolPiece) != null;
    }

    /**
     * Transforms a template-local position into world coordinates inside the rotated {@code pieceBox}.
     * Avoids relying on {@code PoolElementStructurePiece#getPosition()} offset quirks across rotations.
     */
    public static BlockPos transformLocalPos(BoundingBox pieceBox, Rotation rotation, int localX, int localY, int localZ) {
        int y = pieceBox.minY() + localY;
        return switch (rotation) {
            case CLOCKWISE_90 -> new BlockPos(pieceBox.maxX() - localZ, y, pieceBox.minZ() + localX);
            case CLOCKWISE_180 -> new BlockPos(pieceBox.maxX() - localX, y, pieceBox.maxZ() - localZ);
            case COUNTERCLOCKWISE_90 -> new BlockPos(pieceBox.minX() + localZ, y, pieceBox.maxZ() - localX);
            default -> new BlockPos(pieceBox.minX() + localX, y, pieceBox.minZ() + localZ);
        };
    }

    /**
     * Places whichever parts of the 3x3 {@link MissionBoardBlock} fall inside {@code chunkBox}.
     * Uses {@link Block#UPDATE_CLIENTS} so adjacent parts placed in neighboring chunks do not trigger
     * premature {@code updateShape} teardown before all 9 parts exist.
     */
    public static void maybePlaceMissionBoard(
            WorldGenLevel level,
            PoolElementStructurePiece poolPiece,
            BoundingBox pieceBox,
            BoundingBox chunkBox) {
        BoardPlacement placement = findPlacement(poolPiece);
        if (placement == null) {
            return;
        }
        Rotation rotation = poolPiece.getRotation();
        BlockPos worldAnchor = transformLocalPos(
                pieceBox, rotation, placement.localX(), placement.localY(), placement.localZ());
        Direction worldFacing = rotation.rotate(placement.localFacing());
        BlockState baseState = ShinobiBlocks.MISSION_BOARD.get().defaultBlockState()
                .setValue(MissionBoardBlock.FACING, worldFacing);

        for (MissionBoardBlock.BoardPart part : MissionBoardBlock.BoardPart.values()) {
            BlockPos partPos = MissionBoardBlock.getPartPos(worldAnchor, worldFacing, part);
            if (!chunkBox.isInside(partPos)) {
                continue;
            }
            if (partPos.getY() < level.getMinY() || partPos.getY() >= level.getMaxY()) {
                continue;
            }
            level.setBlock(partPos, baseState.setValue(MissionBoardBlock.PART, part), Block.UPDATE_CLIENTS);
        }

        if (chunkBox.isInside(worldAnchor) && worldAnchor.getY() >= level.getMinY() && worldAnchor.getY() < level.getMaxY()) {
            com.hamzazengin.shinobi.village.ShinobiVillage village = resolveVillageForTemplate(placement.templatePath());
            if (village != null) {
                BlockPos senseiPos = worldAnchor.relative(worldFacing, 2);
                if (chunkBox.isInside(senseiPos) && senseiPos.getY() >= level.getMinY() && senseiPos.getY() < level.getMaxY()) {
                    var existing = level.getEntitiesOfClass(
                            com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity.class,
                            new BoundingBox(senseiPos).inflatedBy(24).getCenter() != null
                                    ? new net.minecraft.world.phys.AABB(senseiPos).inflate(24.0D)
                                    : new net.minecraft.world.phys.AABB(worldAnchor).inflate(24.0D),
                            e -> e.isAlive() && e.getVillage() == village);
                    if (existing.isEmpty()) {
                        var sensei = com.hamzazengin.shinobi.entity.ShinobiEntities.VILLAGE_SENSEI.get()
                                .create(level.getLevel(), net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
                        if (sensei != null) {
                            sensei.setPos(senseiPos.getX() + 0.5D, senseiPos.getY(), senseiPos.getZ() + 0.5D);
                            sensei.setVillage(village);
                            sensei.setHomePos(worldAnchor);
                            sensei.setHomeRadius(com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity.DEFAULT_HOME_RADIUS);
                            sensei.finalizeSpawn(level, level.getCurrentDifficultyAt(senseiPos),
                                    net.minecraft.world.entity.EntitySpawnReason.STRUCTURE, null);
                            level.addFreshEntityWithPassengers(sensei);
                        }
                    }
                }
            }
        }
    }

    @Nullable
    public static com.hamzazengin.shinobi.village.ShinobiVillage resolveVillageForTemplate(String templatePath) {
        if (templatePath == null) {
            return null;
        }
        return switch (templatePath) {
            case "konoha_plaza" -> com.hamzazengin.shinobi.village.ShinobiVillage.KONOHA;
            case "suna_dome" -> com.hamzazengin.shinobi.village.ShinobiVillage.SUNA;
            case "kiri_tower" -> com.hamzazengin.shinobi.village.ShinobiVillage.KIRI;
            case "kumo_peak_tower" -> com.hamzazengin.shinobi.village.ShinobiVillage.KUMO;
            case "iwa_keep" -> com.hamzazengin.shinobi.village.ShinobiVillage.IWA;
            default -> null;
        };
    }
}
