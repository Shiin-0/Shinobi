package com.hamzazengin.shinobi.util;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Manages temporary server-side {@link Blocks#LIGHT} blocks (level 15) placed by flash effects
 * and restores the exact original block state ({@link Blocks#AIR} or still {@link Blocks#WATER})
 * after expiration or on server shutdown.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class TemporaryLightManager {

    public static final int DEFAULT_DURATION_TICKS = 200;
    public static final int FLASH_LIGHT_LEVEL = 15;
    public static final int MAX_PENDING_RESTORES = 2048;

    private record PendingRestoreKey(ResourceKey<Level> dimension, ChunkPos chunkPos) {
    }

    /**
     * Minimal world abstraction so placement, refresh, tick expiry, and shutdown cleanup
     * can be verified directly in JUnit tests without a running dedicated server.
     */
    public interface LightWorldAdapter {
        ResourceKey<Level> dimension();

        long getGameTime();

        boolean isInWorldBounds(BlockPos pos);

        default boolean isLoaded(BlockPos pos) {
            return true;
        }

        BlockState getBlockState(BlockPos pos);

        @Nullable
        BlockEntity getBlockEntity(BlockPos pos);

        boolean setBlock(BlockPos pos, BlockState state);

        default void onLightTracked(BlockPos pos, boolean wasWater) {}

        default void onLightUntracked(BlockPos pos) {}
    }

    public record LightKey(ResourceKey<Level> dimension, BlockPos pos) {
        public LightKey {
            pos = pos.immutable();
        }
    }

    public static final class LightEntry {
        private final BlockState originalState;
        private long expireGameTime;

        public LightEntry(BlockState originalState, long expireGameTime) {
            this.originalState = originalState;
            this.expireGameTime = expireGameTime;
        }

        public BlockState getOriginalState() {
            return this.originalState;
        }

        public long getExpireGameTime() {
            return this.expireGameTime;
        }
    }

    private static final Map<LightKey, LightEntry> ACTIVE_LIGHTS = new ConcurrentHashMap<>();
    private static final Map<PendingRestoreKey, Map<BlockPos, BlockState>> PENDING_RESTORES = new ConcurrentHashMap<>();

    private TemporaryLightManager() {
    }

    /**
     * Places a temporary level-15 light block using the default 200-tick (10-second) duration.
     */
    public static boolean placeTemporaryLight(@Nullable ServerLevel level, @Nullable BlockPos origin) {
        return placeTemporaryLight(level, origin, DEFAULT_DURATION_TICKS);
    }

    /**
     * Places a temporary level-15 light block at {@code origin} or the nearest valid air/still-water
     * neighbor, or refreshes an existing managed temporary light without losing its original state.
     */
    public static boolean placeTemporaryLight(@Nullable ServerLevel level, @Nullable BlockPos origin, int durationTicks) {
        if (level == null || level.isClientSide() || origin == null || durationTicks <= 0) {
            return false;
        }
        return placeTemporaryLight(adaptServerLevel(level), origin, durationTicks);
    }

    public static boolean placeTemporaryLight(@Nullable LightWorldAdapter world, @Nullable BlockPos origin, int durationTicks) {
        if (world == null || origin == null || durationTicks <= 0) {
            return false;
        }

        ResourceKey<Level> dimension = world.dimension();
        long newExpireGameTime = world.getGameTime() + durationTicks;

        for (BlockPos candidate : getCandidatePositions(origin)) {
            if (!world.isInWorldBounds(candidate) || !world.isLoaded(candidate)) {
                continue;
            }

            BlockState currentState = world.getBlockState(candidate);
            LightKey key = new LightKey(dimension, candidate);
            LightEntry existing = ACTIVE_LIGHTS.get(key);

            if (existing != null) {
                if (currentState.is(Blocks.LIGHT)) {
                    existing.expireGameTime = Math.max(existing.expireGameTime, newExpireGameTime);
                    cancelPendingRestore(dimension, candidate);
                    world.onLightTracked(candidate, existing.originalState.is(Blocks.WATER));
                    if (currentState.getValue(LightBlock.LEVEL) != FLASH_LIGHT_LEVEL) {
                        world.setBlock(candidate, currentState.setValue(LightBlock.LEVEL, FLASH_LIGHT_LEVEL));
                    }
                    return true;
                }
                // External block change overwrote the temporary light; drop stale tracking.
                ACTIVE_LIGHTS.remove(key, existing);
                world.onLightUntracked(candidate);
            }

            if (!isReplaceableForLight(currentState) || world.getBlockEntity(candidate) != null) {
                continue;
            }

            BlockState lightState = createLightState(currentState, FLASH_LIGHT_LEVEL);
            if (world.setBlock(candidate, lightState)) {
                cancelPendingRestore(dimension, candidate);
                ACTIVE_LIGHTS.put(key, new LightEntry(currentState, newExpireGameTime));
                world.onLightTracked(candidate, currentState.is(Blocks.WATER));
                return true;
            }
        }

        return false;
    }

    /**
     * Returns candidate positions ordered as: origin, origin.above(), 6 cardinal neighbors,
     * and the remaining 3x3x3 neighborhood around origin.
     */
    public static List<BlockPos> getCandidatePositions(BlockPos origin) {
        BlockPos base = origin.immutable();
        List<BlockPos> candidates = new ArrayList<>(27);
        Set<BlockPos> seen = new HashSet<>(32);

        addCandidate(candidates, seen, base);
        addCandidate(candidates, seen, base.above());
        for (Direction dir : Direction.values()) {
            addCandidate(candidates, seen, base.relative(dir));
        }
        for (int dy : new int[]{1, 0, -1}) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    addCandidate(candidates, seen, base.offset(dx, dy, dz));
                }
            }
        }
        return candidates;
    }

    private static void addCandidate(List<BlockPos> candidates, Set<BlockPos> seen, BlockPos pos) {
        BlockPos immutable = pos.immutable();
        if (seen.add(immutable)) {
            candidates.add(immutable);
        }
    }

    /**
     * Only pure air or full still water source blocks without block entities may be replaced.
     * Prevents overwriting slabs, torches, chests, rails, doors, flowing water, or lava.
     */
    public static boolean isReplaceableForLight(@Nullable BlockState state) {
        if (state == null || state.hasBlockEntity()) {
            return false;
        }
        if (state.isAir()) {
            return true;
        }
        return state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    /**
     * Builds a {@link Blocks#LIGHT} state at the requested level while preserving waterlogging
     * if the original block was still water.
     */
    public static BlockState createLightState(@Nullable BlockState originalState, int lightLevel) {
        int clampedLevel = Math.max(1, Math.min(15, lightLevel));
        boolean waterlogged = originalState != null && originalState.is(Blocks.WATER);
        return Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, clampedLevel)
                .setValue(LightBlock.WATERLOGGED, waterlogged);
    }

    public static boolean isExpired(long currentGameTime, long expireGameTime) {
        return currentGameTime >= expireGameTime;
    }

    public static void tickLevel(@Nullable ServerLevel level) {
        if (level == null || level.isClientSide() || ACTIVE_LIGHTS.isEmpty()) {
            return;
        }
        tickLevel(adaptServerLevel(level));
    }

    public static void tickLevel(@Nullable LightWorldAdapter world) {
        if (world == null || ACTIVE_LIGHTS.isEmpty()) {
            return;
        }

        long currentGameTime = world.getGameTime();
        ResourceKey<Level> dimension = world.dimension();

        Iterator<Map.Entry<LightKey, LightEntry>> it = ACTIVE_LIGHTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LightKey, LightEntry> mapEntry = it.next();
            LightKey key = mapEntry.getKey();
            if (!key.dimension().equals(dimension)) {
                continue;
            }
            LightEntry entry = mapEntry.getValue();
            if (isExpired(currentGameTime, entry.expireGameTime)) {
                if (!restoreIfStillLight(world, key.pos(), entry.originalState)
                        && world.isInWorldBounds(key.pos()) && !world.isLoaded(key.pos())) {
                    queuePendingRestore(dimension, key.pos(), entry.originalState);
                }
                it.remove();
            }
        }
    }

    public static void clearAll(@Nullable MinecraftServer server) {
        clearAll(dimension -> {
            if (server == null) {
                return null;
            }
            ServerLevel level = server.getLevel(dimension);
            return level != null ? adaptServerLevel(level) : null;
        });
    }

    public static void clearAll(@Nullable Function<ResourceKey<Level>, LightWorldAdapter> levelResolver) {
        if (!ACTIVE_LIGHTS.isEmpty()) {
            Iterator<Map.Entry<LightKey, LightEntry>> it = ACTIVE_LIGHTS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<LightKey, LightEntry> mapEntry = it.next();
                LightKey key = mapEntry.getKey();
                LightEntry entry = mapEntry.getValue();
                if (levelResolver != null) {
                    LightWorldAdapter world = levelResolver.apply(key.dimension());
                    if (world != null) {
                        restoreIfStillLight(world, key.pos(), entry.originalState);
                    }
                }
                it.remove();
            }
        }
        if (!PENDING_RESTORES.isEmpty()) {
            if (levelResolver != null) {
                for (Map.Entry<PendingRestoreKey, Map<BlockPos, BlockState>> chunkEntry : PENDING_RESTORES.entrySet()) {
                    LightWorldAdapter world = levelResolver.apply(chunkEntry.getKey().dimension());
                    if (world != null) {
                        for (Map.Entry<BlockPos, BlockState> blockEntry : chunkEntry.getValue().entrySet()) {
                            restoreIfStillLight(world, blockEntry.getKey(), blockEntry.getValue());
                        }
                    }
                }
            }
            PENDING_RESTORES.clear();
        }
    }

    public static void clearAll() {
        ACTIVE_LIGHTS.clear();
        PENDING_RESTORES.clear();
    }

    public static int getActiveLightCount() {
        return ACTIVE_LIGHTS.size();
    }

    public static int getPendingRestoreCount() {
        int total = 0;
        for (Map<BlockPos, BlockState> chunkMap : PENDING_RESTORES.values()) {
            total += chunkMap.size();
        }
        return total;
    }

    @Nullable
    public static LightEntry getActiveLight(ResourceKey<Level> dimension, BlockPos pos) {
        if (dimension == null || pos == null) {
            return null;
        }
        return ACTIVE_LIGHTS.get(new LightKey(dimension, pos));
    }

    private static void queuePendingRestore(ResourceKey<Level> dimension, BlockPos pos, BlockState originalState) {
        if (dimension == null || pos == null || originalState == null) {
            return;
        }
        if (getPendingRestoreCount() >= MAX_PENDING_RESTORES) {
            return;
        }
        BlockPos immutablePos = pos.immutable();
        PendingRestoreKey chunkKey = new PendingRestoreKey(dimension, ChunkPos.containing(immutablePos));
        PENDING_RESTORES.computeIfAbsent(chunkKey, k -> new ConcurrentHashMap<>())
                .putIfAbsent(immutablePos, originalState);
    }

    private static void cancelPendingRestore(ResourceKey<Level> dimension, BlockPos pos) {
        if (PENDING_RESTORES.isEmpty() || dimension == null || pos == null) {
            return;
        }
        PendingRestoreKey chunkKey = new PendingRestoreKey(dimension, ChunkPos.containing(pos));
        PENDING_RESTORES.computeIfPresent(chunkKey, (k, chunkMap) -> {
            chunkMap.remove(pos);
            return chunkMap.isEmpty() ? null : chunkMap;
        });
    }

    public static void flushPendingRestoresForChunk(@Nullable LightWorldAdapter world, @Nullable ChunkPos chunkPos) {
        if (world == null || chunkPos == null || PENDING_RESTORES.isEmpty()) {
            return;
        }
        PendingRestoreKey chunkKey = new PendingRestoreKey(world.dimension(), chunkPos);
        Map<BlockPos, BlockState> pending = PENDING_RESTORES.remove(chunkKey);
        if (pending == null || pending.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, BlockState> entry : pending.entrySet()) {
            BlockPos pos = entry.getKey();
            if (!restoreIfStillLight(world, pos, entry.getValue())
                    && world.isInWorldBounds(pos) && !world.isLoaded(pos)) {
                queuePendingRestore(world.dimension(), pos, entry.getValue());
            }
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event == null || PENDING_RESTORES.isEmpty()) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel serverLevel && !serverLevel.isClientSide()) {
            flushPendingRestoresForChunk(adaptServerLevel(serverLevel), event.getChunk().getPos());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event == null || ACTIVE_LIGHTS.isEmpty()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel) || serverLevel.isClientSide()) {
            return;
        }
        ChunkPos chunkPos = event.getChunk().getPos();
        ResourceKey<Level> dim = serverLevel.dimension();
        Iterator<Map.Entry<LightKey, LightEntry>> it = ACTIVE_LIGHTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LightKey, LightEntry> mapEntry = it.next();
            LightKey key = mapEntry.getKey();
            if (dim.equals(key.dimension()) && ChunkPos.containing(key.pos()).equals(chunkPos)) {
                LightEntry entry = mapEntry.getValue();
                if (!restoreIfStillLight(serverLevel, key.pos(), entry.originalState)
                        && serverLevel.isInWorldBounds(key.pos()) && !serverLevel.isLoaded(key.pos())) {
                    queuePendingRestore(dim, key.pos(), entry.originalState);
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event == null || ACTIVE_LIGHTS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }

        ResourceKey<Level> cachedDim = null;
        ServerLevel cachedLevel = null;
        Iterator<Map.Entry<LightKey, LightEntry>> it = ACTIVE_LIGHTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LightKey, LightEntry> mapEntry = it.next();
            LightKey key = mapEntry.getKey();
            ResourceKey<Level> dim = key.dimension();
            ServerLevel level;
            if (dim.equals(cachedDim)) {
                level = cachedLevel;
            } else {
                level = server.getLevel(dim);
                cachedDim = dim;
                cachedLevel = level;
            }
            if (level == null) {
                it.remove();
                continue;
            }
            LightEntry entry = mapEntry.getValue();
            if (isExpired(level.getGameTime(), entry.expireGameTime)) {
                if (!restoreIfStillLight(level, key.pos(), entry.originalState)
                        && level.isInWorldBounds(key.pos()) && !level.isLoaded(key.pos())) {
                    queuePendingRestore(dim, key.pos(), entry.originalState);
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event == null || !(event.getLevel() instanceof ServerLevel serverLevel) || serverLevel.isClientSide()) {
            return;
        }
        PersistentLightData data = serverLevel.getData(NinjaCapabilityHandler.PERSISTENT_LIGHTS);
        if (data.isEmpty()) {
            return;
        }
        Map<BlockPos, BlockState> orphaned = data.drainTrackedEntries();
        ResourceKey<Level> dim = serverLevel.dimension();
        for (Map.Entry<BlockPos, BlockState> entry : orphaned.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState restoreState = entry.getValue();
            if (serverLevel.isInWorldBounds(pos)) {
                if (serverLevel.isLoaded(pos)) {
                    restoreIfStillLight(serverLevel, pos, restoreState);
                } else {
                    queuePendingRestore(dim, pos, restoreState);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (event == null || (ACTIVE_LIGHTS.isEmpty() && PENDING_RESTORES.isEmpty())) {
            return;
        }
        clearAll(event.getServer());
    }

    private static boolean restoreIfStillLight(ServerLevel level, BlockPos pos, BlockState originalState) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        if (!level.getBlockState(pos).is(Blocks.LIGHT)) {
            level.getData(NinjaCapabilityHandler.PERSISTENT_LIGHTS).untrack(pos);
            return false;
        }
        boolean restored = level.setBlock(pos, originalState, Block.UPDATE_CLIENTS);
        if (restored) {
            level.getData(NinjaCapabilityHandler.PERSISTENT_LIGHTS).untrack(pos);
        }
        return restored;
    }

    private static boolean restoreIfStillLight(LightWorldAdapter world, BlockPos pos, BlockState originalState) {
        if (!world.isInWorldBounds(pos) || !world.isLoaded(pos)) {
            return false;
        }
        if (!world.getBlockState(pos).is(Blocks.LIGHT)) {
            world.onLightUntracked(pos);
            return false;
        }
        boolean restored = world.setBlock(pos, originalState);
        if (restored) {
            world.onLightUntracked(pos);
        }
        return restored;
    }

    private static LightWorldAdapter adaptServerLevel(ServerLevel level) {
        return new LightWorldAdapter() {
            @Override
            public ResourceKey<Level> dimension() {
                return level.dimension();
            }

            @Override
            public long getGameTime() {
                return level.getGameTime();
            }

            @Override
            public boolean isInWorldBounds(BlockPos pos) {
                return level.isInWorldBounds(pos);
            }

            @Override
            public boolean isLoaded(BlockPos pos) {
                return level.isLoaded(pos);
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                return level.getBlockState(pos);
            }

            @Override
            @Nullable
            public BlockEntity getBlockEntity(BlockPos pos) {
                return level.getBlockEntity(pos);
            }

            @Override
            public boolean setBlock(BlockPos pos, BlockState state) {
                return level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            }

            @Override
            public void onLightTracked(BlockPos pos, boolean wasWater) {
                level.getData(NinjaCapabilityHandler.PERSISTENT_LIGHTS).track(pos, wasWater);
            }

            @Override
            public void onLightUntracked(BlockPos pos) {
                level.getData(NinjaCapabilityHandler.PERSISTENT_LIGHTS).untrack(pos);
            }
        };
    }
}
