package com.hamzazengin.shinobi.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Server-side resolver determining whether a position lies inside one of the five
 * Shinobi village structures (or within their outer defense buffer).
 */
public final class VillageRegionHelper {

    public static final int DEFAULT_DEFENSE_BUFFER_BLOCKS = 32;

    private VillageRegionHelper() {
    }

    @Nullable
    public static ShinobiVillage findVillageAt(@Nullable ServerLevel level, @Nullable BlockPos pos) {
        return findVillageAtOrWithinBuffer(level, pos, 0);
    }

    @Nullable
    public static ShinobiVillage findVillageAtOrWithinBuffer(@Nullable ServerLevel level,
                                                             @Nullable BlockPos pos,
                                                             int bufferBlocks) {
        if (level == null || pos == null) {
            return null;
        }
        if (!Level.OVERWORLD.equals(level.dimension())) {
            return null;
        }
        if (!level.isLoaded(pos)) {
            return null;
        }

        Registry<Structure> structureRegistry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        StructureManager structureManager = level.structureManager();
        int clampedBuffer = Math.max(0, bufferBlocks);

        for (ShinobiVillage village : ShinobiVillage.values()) {
            Identifier structureId = village.getStructureId();
            Optional<Holder.Reference<Structure>> holderOpt = structureRegistry.get(structureId);
            if (holderOpt.isEmpty()) {
                continue;
            }
            Holder.Reference<Structure> holder = holderOpt.get();
            Structure structure = holder.value();
            if (clampedBuffer == 0) {
                StructureStart start = structureManager.getStructureWithPieceAt(
                        pos, net.minecraft.core.HolderSet.direct(holder));
                if (start != null && start.isValid()) {
                    return village;
                }
            } else {
                StructureStart start = structureManager.getStructureAt(pos, structure);
                if (start != null && start.isValid()) {
                    BoundingBox box = start.getBoundingBox();
                    if (isInsideExpandedBox(box, pos, clampedBuffer)) {
                        return village;
                    }
                } else {
                    BlockPos[] probes = {
                            pos.offset(clampedBuffer, 0, 0),
                            pos.offset(-clampedBuffer, 0, 0),
                            pos.offset(0, 0, clampedBuffer),
                            pos.offset(0, 0, -clampedBuffer)
                    };
                    for (BlockPos probe : probes) {
                        if (!level.isLoaded(probe)) {
                            continue;
                        }
                        StructureStart nearby = structureManager.getStructureAt(probe, structure);
                        if (nearby != null && nearby.isValid() && isInsideExpandedBox(nearby.getBoundingBox(), pos, clampedBuffer)) {
                            return village;
                        }
                    }
                }
            }
        }
        return null;
    }

    static boolean isInsideExpandedBox(BoundingBox box, BlockPos pos, int buffer) {
        return pos.getX() >= box.minX() - buffer && pos.getX() <= box.maxX() + buffer
                && pos.getY() >= box.minY() - buffer && pos.getY() <= box.maxY() + buffer
                && pos.getZ() >= box.minZ() - buffer && pos.getZ() <= box.maxZ() + buffer;
    }
}
