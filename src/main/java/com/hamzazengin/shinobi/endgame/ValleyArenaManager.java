package com.hamzazengin.shinobi.endgame;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.ValleyAltarBlock;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-authoritative manager for Valley of the End boss arenas.
 * Enforces JONIN+ ritual requirements, per-arena active locks, 6000t cooldowns,
 * +-48m X/Z (-16..+64m Y) anti-grief protection during active fights, and the
 * Phase 3 {@link ValleyBossSummonHandler} hook.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class ValleyArenaManager {

    public static final int ARENA_PROTECT_RADIUS_XZ = 48;
    public static final int ARENA_PROTECT_DOWN_Y = 16;
    public static final int ARENA_PROTECT_UP_Y = 64;
    public static final long ARENA_COOLDOWN_TICKS = 6000L; // 5 minutes

    @FunctionalInterface
    public interface ValleyBossSummonHandler {
        boolean trySummon(ServerLevel level, BlockPos altarPos, ServerPlayer summoner);
    }

    public enum ActivationRejectReason {
        NONE,
        WRONG_DIMENSION,
        RANK_TOO_LOW,
        ARENA_ACTIVE,
        ON_COOLDOWN
    }

    public record ArenaKey(ResourceKey<Level> dimension, BlockPos altarPos) {
    }

    private static final Map<ArenaKey, Long> ACTIVE_ARENAS = new HashMap<>();
    private static final Map<ArenaKey, Long> ARENA_COOLDOWNS = new HashMap<>();

    @Nullable
    private static ValleyBossSummonHandler summonHandler = null;

    private ValleyArenaManager() {
    }

    // --- Hook Registration (Phase 3 boss attaches here) ---

    public static void registerSummonHandler(@Nullable ValleyBossSummonHandler handler) {
        summonHandler = handler;
    }

    public static void clearSummonHandler() {
        summonHandler = null;
    }

    public static boolean hasSummonHandler() {
        return summonHandler != null;
    }

    // --- Pure Testable Rules ---

    public static boolean isWithinArenaBounds(BlockPos altarPos, BlockPos targetPos) {
        int dx = Math.abs(targetPos.getX() - altarPos.getX());
        int dz = Math.abs(targetPos.getZ() - altarPos.getZ());
        int dy = targetPos.getY() - altarPos.getY();
        return dx <= ARENA_PROTECT_RADIUS_XZ
                && dz <= ARENA_PROTECT_RADIUS_XZ
                && dy >= -ARENA_PROTECT_DOWN_Y
                && dy <= ARENA_PROTECT_UP_Y;
    }

    public static boolean isCooldownActive(long cooldownEndsAtTick, long currentGameTime) {
        return cooldownEndsAtTick > currentGameTime;
    }

    public static ActivationRejectReason checkActivationEligibility(boolean isOverworld,
                                                                    @Nullable NinjaRank rank,
                                                                    boolean arenaActive,
                                                                    boolean onCooldown) {
        if (!isOverworld) {
            return ActivationRejectReason.WRONG_DIMENSION;
        }
        if (rank == null || rank.getLevel() < NinjaRank.JONIN.getLevel()) {
            return ActivationRejectReason.RANK_TOO_LOW;
        }
        if (arenaActive) {
            return ActivationRejectReason.ARENA_ACTIVE;
        }
        if (onCooldown) {
            return ActivationRejectReason.ON_COOLDOWN;
        }
        return ActivationRejectReason.NONE;
    }

    // --- Runtime Protection Queries ---

    public static boolean isProtectedArenaPos(@Nullable ServerLevel level, @Nullable BlockPos pos) {
        if (level == null || pos == null || ACTIVE_ARENAS.isEmpty()) {
            return false;
        }
        ResourceKey<Level> dim = level.dimension();
        for (ArenaKey key : ACTIVE_ARENAS.keySet()) {
            if (key.dimension().equals(dim) && isWithinArenaBounds(key.altarPos(), pos)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isArenaActive(ResourceKey<Level> dimension, BlockPos altarPos) {
        return ACTIVE_ARENAS.containsKey(new ArenaKey(dimension, altarPos.immutable()));
    }

    public static long getRemainingCooldownTicks(ResourceKey<Level> dimension, BlockPos altarPos, long gameTime) {
        long endsAt = ARENA_COOLDOWNS.getOrDefault(new ArenaKey(dimension, altarPos.immutable()), 0L);
        return Math.max(0L, endsAt - gameTime);
    }

    public static Set<ArenaKey> getActiveArenaKeys() {
        return Set.copyOf(ACTIVE_ARENAS.keySet());
    }

    public static Map<ArenaKey, Long> getArenaCooldownsSnapshot() {
        return Map.copyOf(ARENA_COOLDOWNS);
    }

    // --- Altar Ritual Activation ---

    public static ActivationRejectReason tryActivateAltar(ServerLevel level, BlockPos pos,
                                                          ServerPlayer player, ItemStack sealStack) {
        BlockPos immutablePos = pos.immutable();
        ArenaKey key = new ArenaKey(level.dimension(), immutablePos);
        long now = level.getGameTime();

        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        boolean isOverworld = level.dimension().equals(Level.OVERWORLD);
        boolean active = ACTIVE_ARENAS.containsKey(key);
        boolean onCooldown = isCooldownActive(ARENA_COOLDOWNS.getOrDefault(key, 0L), now);

        ActivationRejectReason reject = checkActivationEligibility(isOverworld, rank, active, onCooldown);
        if (reject != ActivationRejectReason.NONE) {
            sendRejectMessage(player, reject, key, now);
            return reject;
        }

        ValleyBossSummonHandler handler = summonHandler;
        if (handler == null) {
            // Phase 2 preview mode: never consume the player's Crimson Summoning Seal.
            emitResonanceEffect(level, immutablePos);
            player.sendOverlayMessage(Component.translatable("shinobi.valley.altar.preview")
                    .withStyle(ChatFormatting.DARK_RED));
            return ActivationRejectReason.NONE;
        }

        boolean summoned = handler.trySummon(level, immutablePos, player);
        if (!summoned) {
            return ActivationRejectReason.ARENA_ACTIVE;
        }

        if (!player.getAbilities().instabuild) {
            sealStack.shrink(1);
        }
        ACTIVE_ARENAS.put(key, now);
        setAltarActiveState(level, immutablePos, true);
        emitResonanceEffect(level, immutablePos);
        return ActivationRejectReason.NONE;
    }

    public static void sendAltarStatusHint(ServerLevel level, BlockPos pos, ServerPlayer player) {
        ArenaKey key = new ArenaKey(level.dimension(), pos.immutable());
        long now = level.getGameTime();
        if (ACTIVE_ARENAS.containsKey(key)) {
            player.sendOverlayMessage(Component.translatable("shinobi.valley.altar.active")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        long rem = getRemainingCooldownTicks(level.dimension(), pos, now);
        if (rem > 0L) {
            long secs = (rem + 19L) / 20L;
            player.sendOverlayMessage(Component.translatable("shinobi.valley.altar.cooldown", formatTime(secs))
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        player.sendOverlayMessage(Component.translatable("shinobi.valley.altar.need_seal")
                .withStyle(ChatFormatting.GOLD));
    }

    public static void completeArenaEncounter(@Nullable ServerLevel level, BlockPos altarPos, boolean startCooldown) {
        if (level == null) {
            return;
        }
        BlockPos immutablePos = altarPos.immutable();
        ArenaKey key = new ArenaKey(level.dimension(), immutablePos);
        ACTIVE_ARENAS.remove(key);
        if (startCooldown) {
            ARENA_COOLDOWNS.put(key, level.getGameTime() + ARENA_COOLDOWNS_DURATION());
        }
        setAltarActiveState(level, immutablePos, false);
    }

    private static long ARENA_COOLDOWNS_DURATION() {
        return ARENA_COOLDOWN_TICKS;
    }

    /**
     * Marks an arena active/cooling down directly (used by unit tests).
     */
    public static void markArenaActiveForTesting(ResourceKey<Level> dimension, BlockPos altarPos, long startTick) {
        ACTIVE_ARENAS.put(new ArenaKey(dimension, altarPos.immutable()), startTick);
    }

    public static void markCooldownForTesting(ResourceKey<Level> dimension, BlockPos altarPos, long endsAtTick) {
        ARENA_COOLDOWNS.put(new ArenaKey(dimension, altarPos.immutable()), endsAtTick);
    }

    private static void sendRejectMessage(ServerPlayer player, ActivationRejectReason reject,
                                          ArenaKey key, long now) {
        switch (reject) {
            case WRONG_DIMENSION -> player.sendOverlayMessage(
                    Component.translatable("shinobi.valley.altar.wrong_dimension").withStyle(ChatFormatting.RED));
            case RANK_TOO_LOW -> player.sendOverlayMessage(
                    Component.translatable("shinobi.valley.altar.rank_too_low").withStyle(ChatFormatting.RED));
            case ARENA_ACTIVE -> player.sendOverlayMessage(
                    Component.translatable("shinobi.valley.altar.active").withStyle(ChatFormatting.RED));
            case ON_COOLDOWN -> {
                long secs = (Math.max(0L, ARENA_COOLDOWNS.getOrDefault(key, 0L) - now) + 19L) / 20L;
                player.sendOverlayMessage(
                        Component.translatable("shinobi.valley.altar.cooldown", formatTime(secs))
                                .withStyle(ChatFormatting.YELLOW));
            }
            case NONE -> { }
        }
    }

    private static String formatTime(long seconds) {
        return String.format("%d:%02d", seconds / 60L, seconds % 60L);
    }

    private static void setAltarActiveState(ServerLevel level, BlockPos pos, boolean active) {
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ValleyAltarBlock && state.getValue(ValleyAltarBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(ValleyAltarBlock.ACTIVE, active), 3);
        }
    }

    private static void emitResonanceEffect(ServerLevel level, BlockPos pos) {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.15D;
        double cz = pos.getZ() + 0.5D;
        for (int i = 0; i < 16; i++) {
            double angle = (Math.PI * 2.0D * i) / 16.0D;
            double px = cx + Math.cos(angle) * 1.1D;
            double pz = cz + Math.sin(angle) * 1.1D;
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, px, cy, pz, 1, 0.05D, 0.1D, 0.05D, 0.0D);
        }
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.9F, 0.75F);
    }

    // --- Anti-Grief Explosion Protection ---

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (ACTIVE_ARENAS.isEmpty()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        event.getAffectedBlocks().removeIf(blockPos -> isProtectedArenaPos(serverLevel, blockPos));
    }

    // --- Reset & Shutdown Cleanup ---

    public static int resetAll(@Nullable MinecraftServer server) {
        int cleared = ACTIVE_ARENAS.size() + ARENA_COOLDOWNS.size();
        if (server != null) {
            List<ArenaKey> activeCopy = new ArrayList<>(ACTIVE_ARENAS.keySet());
            for (ArenaKey key : activeCopy) {
                ServerLevel level = server.getLevel(key.dimension());
                if (level != null) {
                    setAltarActiveState(level, key.altarPos(), false);
                }
            }
        }
        ACTIVE_ARENAS.clear();
        ARENA_COOLDOWNS.clear();
        return cleared;
    }

    public static void onServerStopping(@Nullable MinecraftServer server) {
        resetAll(server);
    }

    public static void clearAll() {
        ACTIVE_ARENAS.clear();
        ARENA_COOLDOWNS.clear();
    }
}
