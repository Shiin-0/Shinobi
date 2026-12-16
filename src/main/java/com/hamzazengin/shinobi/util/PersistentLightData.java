package com.hamzazengin.shinobi.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-dimension persistent attachment that tracks active temporary {@link Blocks#LIGHT}
 * positions so any lights left behind by an unclean server crash are automatically restored
 * to air or still water on the next world or chunk load.
 */
public class PersistentLightData implements ValueIOSerializable {

    public static final int MAX_TRACKED_LIGHTS = 4096;
    private static final String ENTRIES_KEY = "entries";

    private final Map<Long, Boolean> trackedLights = new ConcurrentHashMap<>();

    public void track(@Nullable BlockPos pos, boolean wasWater) {
        if (pos == null) {
            return;
        }
        long key = pos.asLong();
        if (!trackedLights.containsKey(key) && trackedLights.size() >= MAX_TRACKED_LIGHTS) {
            Iterator<Long> it = trackedLights.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        trackedLights.put(key, wasWater);
    }

    public void untrack(@Nullable BlockPos pos) {
        if (pos == null) {
            return;
        }
        trackedLights.remove(pos.asLong());
    }

    public boolean isTracked(@Nullable BlockPos pos) {
        return pos != null && trackedLights.containsKey(pos.asLong());
    }

    public boolean isEmpty() {
        return trackedLights.isEmpty();
    }

    public int size() {
        return trackedLights.size();
    }

    public void clear() {
        trackedLights.clear();
    }

    /**
     * Atomically snapshots and clears all tracked light entries from the attachment
     * (used on {@code LevelEvent.Load} to hand off crash-orphaned lights to restoration).
     */
    public Map<BlockPos, BlockState> drainTrackedEntries() {
        if (trackedLights.isEmpty()) {
            return Map.of();
        }
        Map<BlockPos, BlockState> drained = new HashMap<>(trackedLights.size());
        Iterator<Map.Entry<Long, Boolean>> it = trackedLights.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Boolean> entry = it.next();
            BlockPos pos = BlockPos.of(entry.getKey());
            BlockState restoreState = Boolean.TRUE.equals(entry.getValue())
                    ? Blocks.WATER.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
            drained.put(pos, restoreState);
            it.remove();
        }
        return drained;
    }

    @Override
    public void serialize(ValueOutput output) {
        if (trackedLights.isEmpty()) {
            output.putString(ENTRIES_KEY, "");
            return;
        }
        StringBuilder sb = new StringBuilder(trackedLights.size() * 22);
        for (Map.Entry<Long, Boolean> entry : trackedLights.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(',');
            }
            sb.append(entry.getKey()).append(':').append(Boolean.TRUE.equals(entry.getValue()) ? '1' : '0');
        }
        output.putString(ENTRIES_KEY, sb.toString());
    }

    @Override
    public void deserialize(ValueInput input) {
        trackedLights.clear();
        String raw = input.getStringOr(ENTRIES_KEY, "");
        if (raw.isEmpty()) {
            return;
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            int sep = part.indexOf(':');
            if (sep <= 0 || sep >= part.length() - 1) {
                continue;
            }
            try {
                long posLong = Long.parseLong(part.substring(0, sep));
                boolean wasWater = part.charAt(sep + 1) == '1';
                if (trackedLights.size() < MAX_TRACKED_LIGHTS) {
                    trackedLights.put(posLong, wasWater);
                }
            } catch (NumberFormatException ignored) {
                // Skip malformed entry gracefully
            }
        }
    }
}
