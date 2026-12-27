package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Handles periodic world-interaction player tick tasks: hand-jutsu dynamic lighting,
 * structure visit mission tracking, and nighttime shinobi encounters.
 */
final class PlayerWorldTickHandler {

    private static final String VISITED_STRUCTURES_KEY = "shinobi_visited_structures";
    private static final TagKey<Structure> SHINOBI_VILLAGES_TAG =
            TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi_villages"));
    private static final TagKey<Structure> SHINOBI_LANDMARKS_TAG =
            TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi_landmarks"));

    private PlayerWorldTickHandler() {
    }

    @Nullable
    static String markStructureVisited(@Nullable String existingVisited, @Nullable ChunkPos chunkPos) {
        if (chunkPos == null) {
            return null;
        }
        return markStructureVisited(existingVisited, chunkPos.pack());
    }

    @Nullable
    static String markStructureVisited(@Nullable String existingVisited, long chunkKey) {
        Set<Long> validKeys = new LinkedHashSet<>();
        if (existingVisited != null && !existingVisited.isBlank()) {
            for (String token : existingVisited.split(",")) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    validKeys.add(Long.parseLong(trimmed));
                } catch (NumberFormatException ignored) {
                    // Discard malformed legacy entries cleanly
                }
            }
        }
        if (!validKeys.add(chunkKey)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (Long key : validKeys) {
            if (!sb.isEmpty()) {
                sb.append(',');
            }
            sb.append(key);
        }
        return sb.toString();
    }

    static void syncHandJutsuLight(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (data.getActiveHandJutsuTicks() > 0 && !data.getActiveHandJutsu().isEmpty()) {
            int lightLevel = JutsuLightManager.resolveLightLevelForHandJutsu(data.getActiveHandJutsu());
            if (lightLevel > 0) {
                JutsuLightManager.updateLight(level, player, player.blockPosition(), lightLevel);
                return;
            }
        }
        JutsuLightManager.removeLight(level, player.getUUID());
    }

    static void checkStructureVisitMission(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        MissionDefinition mission = MissionDataManager.get(data.getActiveMissionId());
        if (mission == null || mission.targetType() != NinjaMission.TargetType.VISIT_STRUCTURE) {
            return;
        }
        BlockPos pos = player.blockPosition();
        boolean inStructure = level.structureManager().getStructureWithPieceAt(pos, SHINOBI_VILLAGES_TAG).isValid()
                || level.structureManager().getStructureWithPieceAt(pos, SHINOBI_LANDMARKS_TAG).isValid();
        if (!inStructure) {
            return;
        }
        CompoundTag persisted = player.getPersistentData();
        String existing = persisted.getStringOr(VISITED_STRUCTURES_KEY, "");
        String updated = markStructureVisited(existing, ChunkPos.containing(pos));
        if (updated != null) {
            persisted.putString(VISITED_STRUCTURES_KEY, updated);
            if (data.incrementMissionProgress(1)) {
                player.sendSystemMessage(Component.translatable("naruto.mission.completed", mission.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
            com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateMissionProgress(player, mission.id(), 1);
        }
    }

    static void trySpawnNighttimeShinobiEncounter(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (!Level.OVERWORLD.equals(level.dimension())
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !level.isDarkOutside()) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        RandomSource random = level.getRandom();
        if (random.nextFloat() >= 0.22F) {
            return;
        }
        AABB checkBox = player.getBoundingBox().inflate(48.0D);
        int nearbyHostiles = level.getEntitiesOfClass(RogueNinjaEntity.class, checkBox).size()
                + level.getEntitiesOfClass(AkatsukiNinjaEntity.class, checkBox).size();
        if (nearbyHostiles >= 2) {
            return;
        }

        double angle = random.nextDouble() * Math.PI * 2.0D;
        double dist = 20.0D + random.nextDouble() * 14.0D;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
        int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
        BlockPos columnProbe = new BlockPos(x, player.getBlockY(), z);
        if (!level.isLoaded(columnProbe)) {
            return;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawnPos = new BlockPos(x, y, z);
        BlockPos belowPos = spawnPos.below();
        if (!level.isLoaded(spawnPos) || !level.isInWorldBounds(spawnPos)
                || level.getMaxLocalRawBrightness(spawnPos) > 7
                || !level.getBlockState(spawnPos).isAir()
                || !level.getBlockState(spawnPos.above()).isAir()) {
            return;
        }
        var belowState = level.getBlockState(belowPos);
        if (belowState.getCollisionShape(level, belowPos).isEmpty() || !belowState.getFluidState().isEmpty()) {
            return;
        }

        NinjaRank rank = NinjaRank.fromString(data.getRank());
        boolean spawnAkatsuki = rank.isAtLeast(NinjaRank.CHUNIN) && random.nextFloat() < 0.18F;
        Entity spawned = spawnAkatsuki
                ? ShinobiEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.NATURAL)
                : ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.NATURAL);
        if (spawned != null) {
            spawned.snapTo(x + 0.5D, y, z + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(spawned);
        }
    }
}
