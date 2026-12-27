package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * Rank-scaled dynamic night/open-field ninja ambush events.
 * Evaluates every {@link ShinobiConfig#ambushCheckIntervalTicks} ticks (default 5 min) with a persistent per-player cooldown.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class DynamicAmbushHandler {

    public static final String LAST_AMBUSH_TICK_TAG = "shinobi_last_ambush_tick";

    public record AmbushRoll(boolean triggered, boolean akatsuki, int count) {
        public static final AmbushRoll NONE = new AmbushRoll(false, false, 0);
    }

    /**
     * Pure cooldown check resilient to negative or future-stuck timestamps across restarts.
     */
    public static boolean isCooldownActive(long now, long lastTick, long cooldownTicks) {
        if (now < 0L || lastTick < 0L || cooldownTicks <= 0L) {
            return false;
        }
        if (now < lastTick) {
            return false;
        }
        return (now - lastTick) < cooldownTicks;
    }

    public static AmbushRoll rollAmbush(NinjaRank rank, double roll01, double countRoll01, double chanceMultiplier) {
        if (rank == null || chanceMultiplier <= 0.0D || roll01 < 0.0D || roll01 >= 1.0D) {
            return AmbushRoll.NONE;
        }
        double clampedCount = Math.max(0.0D, Math.min(0.9999D, countRoll01));
        return switch (rank) {
            case ACADEMY_STUDENT -> AmbushRoll.NONE;
            case GENIN -> roll01 < (0.05D * chanceMultiplier)
                    ? new AmbushRoll(true, false, 1)
                    : AmbushRoll.NONE;
            case CHUNIN -> roll01 < (0.10D * chanceMultiplier)
                    ? new AmbushRoll(true, false, 2 + (int) (clampedCount * 2.0D)) // 2..3
                    : AmbushRoll.NONE;
            case JONIN, ANBU -> {
                double akatsukiCutoff = 0.05D * chanceMultiplier;
                double rogueCutoff = akatsukiCutoff + (0.15D * chanceMultiplier);
                if (roll01 < akatsukiCutoff) {
                    yield new AmbushRoll(true, true, 1);
                }
                if (roll01 < rogueCutoff) {
                    yield new AmbushRoll(true, false, 3 + (int) (clampedCount * 3.0D)); // 3..5
                }
                yield AmbushRoll.NONE;
            }
            case KAGE -> {
                double akatsukiCutoff = 0.10D * chanceMultiplier;
                double rogueCutoff = akatsukiCutoff + (0.25D * chanceMultiplier);
                if (roll01 < akatsukiCutoff) {
                    yield new AmbushRoll(true, true, 1 + (int) (clampedCount * 2.0D)); // 1..2
                }
                if (roll01 < rogueCutoff) {
                    yield new AmbushRoll(true, false, 5 + (int) (clampedCount * 6.0D)); // 5..10
                }
                yield AmbushRoll.NONE;
            }
        };
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ShinobiConfig.ambushEnabled) {
            return;
        }
        MinecraftServer server = event.getServer();
        int interval = Math.max(200, ShinobiConfig.ambushCheckIntervalTicks);
        if (server.getTickCount() % interval != 0) {
            return;
        }
        long now = server.overworld().getGameTime();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player == null || !player.isAlive() || player.isCreative() || player.isSpectator()) {
                continue;
            }
            if (!(player.level() instanceof ServerLevel serverLevel)) {
                continue;
            }
            if (!serverLevel.isDarkOutside()) {
                continue;
            }
            if (!serverLevel.canSeeSky(player.blockPosition())) {
                continue;
            }
            long last = player.getPersistentData().getLongOr(LAST_AMBUSH_TICK_TAG, -1L);
            if (last > now) {
                player.getPersistentData().remove(LAST_AMBUSH_TICK_TAG);
                last = -1L;
            }
            if (isCooldownActive(now, last, ShinobiConfig.ambushPlayerCooldownTicks)) {
                continue;
            }

            List<ShinobiVillagerEntity> nearbyVillagers = serverLevel.getEntitiesOfClass(
                    ShinobiVillagerEntity.class,
                    player.getBoundingBox().inflate(24.0D),
                    ShinobiVillagerEntity::isAlive
            );
            if (!nearbyVillagers.isEmpty()) {
                continue;
            }

            NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank rank = NinjaRank.fromString(data.getRank());
            RandomSource rand = serverLevel.getRandom();
            AmbushRoll roll = rollAmbush(rank, rand.nextDouble(), rand.nextDouble(), ShinobiConfig.ambushChanceMultiplier);
            if (!roll.triggered() || roll.count() <= 0) {
                continue;
            }

            player.getPersistentData().putLong(LAST_AMBUSH_TICK_TAG, now);
            spawnAmbushSquad(serverLevel, player, roll);
        }
    }

    private static void spawnAmbushSquad(ServerLevel level, ServerPlayer player, AmbushRoll roll) {
        RandomSource rand = level.getRandom();
        int spawned = 0;
        for (int i = 0; i < roll.count(); i++) {
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = 10.0D + rand.nextDouble() * 4.0D;
            int x = (int) Math.round(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.round(player.getZ() + Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spawnPos = new BlockPos(x, y, z);
            if (!level.getBlockState(spawnPos).getCollisionShape(level, spawnPos).isEmpty()) {
                continue;
            }

            Mob ambusher = roll.akatsuki()
                    ? new AkatsukiNinjaEntity(ShinobiEntities.AKATSUKI_NINJA.get(), level)
                    : new RogueNinjaEntity(ShinobiEntities.ROGUE_NINJA.get(), level);
            ambusher.snapTo(x + 0.5D, y, z + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            ambusher.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.EVENT, null);
            ambusher.setTarget(player);
            if (level.addFreshEntity(ambusher)) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        x + 0.5D, y + 1.0D, z + 0.5D,
                        12, 0.35D, 0.5D, 0.35D, 0.04D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                spawned++;
            }
        }
        if (spawned > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.65F, 1.15F);
            player.sendSystemMessage(Component.translatable("shinobi.ambush.warning")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
    }
}
