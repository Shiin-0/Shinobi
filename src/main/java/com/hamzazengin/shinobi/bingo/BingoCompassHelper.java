package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.bingo.BingoHuntManager.ActiveHunt;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.CompassDirection;
import com.hamzazengin.shinobi.bingo.BingoHuntManager.DistanceBand;
import com.hamzazengin.shinobi.village.VillageRegionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/**
 * Pure compass direction/distance math, anchor selection, and compass pulse dispatch for Bingo hunts.
 */
final class BingoCompassHelper {

    private BingoCompassHelper() {
    }

    static CompassDirection computeCompassDirection(double dx, double dz) {
        if (Math.abs(dx) < 1.0E-6 && Math.abs(dz) < 1.0E-6) {
            return CompassDirection.N;
        }
        // In Minecraft: -Z is North (0°), +X is East (90°), +Z is South (180°), -X is West (270°).
        double angleDeg = Math.toDegrees(Math.atan2(dx, -dz));
        if (angleDeg < 0.0D) {
            angleDeg += 360.0D;
        }
        int sector = (int) Math.floor((angleDeg + 22.5D) / 45.0D) % 8;
        return CompassDirection.values()[sector];
    }

    static DistanceBand computeDistanceBand(double distanceMeters) {
        if (distanceMeters < 48.0D) {
            return DistanceBand.CLOSE;
        }
        if (distanceMeters < 150.0D) {
            return DistanceBand.MEDIUM;
        }
        if (distanceMeters <= 300.0D) {
            return DistanceBand.FAR;
        }
        return DistanceBand.VERY_FAR;
    }

    static boolean isAnchorDistanceValid(double horizontalDistance) {
        return horizontalDistance >= BingoHuntManager.MIN_ANCHOR_DISTANCE
                && horizontalDistance <= BingoHuntManager.MAX_ANCHOR_DISTANCE;
    }

    static boolean isOutsideVillageSafeZones(double distanceToNearestVillage) {
        return distanceToNearestVillage >= BingoHuntManager.MIN_VILLAGE_SAFE_DISTANCE;
    }

    static boolean isCompassOnCooldown(long lastPulseTick, long currentGameTime) {
        return lastPulseTick >= 0L && (currentGameTime - lastPulseTick) < BingoHuntManager.COMPASS_COOLDOWN_TICKS;
    }

    static String formatRemainingTime(long remainingTicks) {
        long remSeconds = (Math.max(0L, remainingTicks) + 19L) / 20L;
        return String.format("%d:%02d", remSeconds / 60L, remSeconds % 60L);
    }

    /**
     * Picks an Overworld (x, z) anchor 180-320 blocks away from origin without force-loading chunks.
     * Avoids known village safe zones (>= 96 blocks buffer).
     */
    static BlockPos pickHuntAnchor(ServerLevel level, BlockPos origin, RandomSource rng) {
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0D;
            int distance = BingoHuntManager.MIN_ANCHOR_DISTANCE
                    + rng.nextInt(BingoHuntManager.MAX_ANCHOR_DISTANCE - BingoHuntManager.MIN_ANCHOR_DISTANCE + 1);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos probe = new BlockPos(x, origin.getY(), z);
            if (VillageRegionHelper.findVillageAtOrWithinBuffer(
                    level, probe, BingoHuntManager.MIN_VILLAGE_SAFE_DISTANCE) == null) {
                return probe;
            }
        }
        double fallbackAngle = rng.nextDouble() * Math.PI * 2.0D;
        int x = origin.getX() + (int) Math.round(Math.cos(fallbackAngle) * BingoHuntManager.MIN_ANCHOR_DISTANCE);
        int z = origin.getZ() + (int) Math.round(Math.sin(fallbackAngle) * BingoHuntManager.MIN_ANCHOR_DISTANCE);
        return new BlockPos(x, origin.getY(), z);
    }

    static boolean triggerCompassPulse(ServerPlayer player) {
        ActiveHunt hunt = BingoHuntState.getActiveHunt(player.getUUID());
        if (hunt == null) {
            return false;
        }
        ServerLevel level = player.level();
        long now = level.getGameTime();
        long last = BingoHuntState.getLastCompassPulse(player.getUUID(), -BingoHuntManager.COMPASS_COOLDOWN_TICKS);
        if (isCompassOnCooldown(last, now)) {
            return true;
        }
        BingoHuntState.setLastCompassPulse(player.getUUID(), now);

        BlockPos targetPos = hunt.anchorPos;
        if (hunt.spawnedEntityId != null) {
            MinecraftServer server = level.getServer();
            ServerLevel huntLevel = server != null ? server.getLevel(hunt.dimension) : level;
            Entity entity = huntLevel != null ? huntLevel.getEntity(hunt.spawnedEntityId) : null;
            if (entity != null && entity.isAlive()) {
                targetPos = entity.blockPosition();
            }
        }

        double dx = targetPos.getX() - player.getX();
        double dz = targetPos.getZ() - player.getZ();
        double dist = Math.hypot(dx, dz);
        CompassDirection dir = computeCompassDirection(dx, dz);
        DistanceBand band = computeDistanceBand(dist);
        String timeStr = formatRemainingTime(hunt.getRemainingTicks(now));

        player.sendOverlayMessage(Component.translatable(
                "shinobi.bingo.compass.pulse",
                hunt.target.getDisplayNameComponent(),
                Component.translatable(dir.getTranslationKey()),
                Component.translatable(band.getTranslationKey()),
                timeStr
        ).withStyle(ChatFormatting.GOLD));

        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.55F, 1.35F);

        if (dist > 1.0D) {
            double nx = dx / dist;
            double nz = dz / dist;
            for (int i = 1; i <= 5; i++) {
                double px = player.getX() + nx * (i * 0.8D);
                double py = player.getY() + 1.15D;
                double pz = player.getZ() + nz * (i * 0.8D);
                level.sendParticles(ParticleTypes.FLAME, px, py, pz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        return true;
    }

    static void sendStatusMessage(ServerPlayer viewer, ActiveHunt hunt, long gameTime) {
        String timeStr = formatRemainingTime(hunt.getRemainingTicks(gameTime));
        String spawnedKey = hunt.spawnedEntityId != null ? "shinobi.bingo.status.spawned" : "shinobi.bingo.status.tracking";
        viewer.sendSystemMessage(Component.translatable(
                "shinobi.bingo.status.summary",
                hunt.target.getDisplayNameComponent(),
                Component.translatable(spawnedKey),
                hunt.anchorPos.getX(),
                hunt.anchorPos.getZ(),
                timeStr
        ).withStyle(ChatFormatting.AQUA));
    }
}
