package com.hamzazengin.shinobi.block.weapons;

import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight per-dimension persistent attachment tracking placer UUIDs for
 * {@link PaperBombBlock} instances without introducing a {@code BlockEntity}.
 * Ensures linked tripwire detonations preserve world-protection ownership checks
 * while remaining fully backward-compatible with older worlds.
 */
public class PaperBombOwnerSavedData implements ValueIOSerializable {

    public static final int MAX_TRACKED_BOMBS = 8192;
    private static final String ENTRIES_KEY = "entries";

    private final Map<Long, UUID> owners = new ConcurrentHashMap<>();

    public void setOwner(@Nullable BlockPos pos, @Nullable UUID ownerId) {
        if (pos == null) {
            return;
        }
        long key = pos.asLong();
        if (ownerId == null) {
            owners.remove(key);
            return;
        }
        if (!owners.containsKey(key) && owners.size() >= MAX_TRACKED_BOMBS) {
            Iterator<Long> it = owners.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        owners.put(key, ownerId);
    }

    @Nullable
    public UUID getOwner(@Nullable BlockPos pos) {
        if (pos == null) {
            return null;
        }
        return owners.get(pos.asLong());
    }

    public void removeOwner(@Nullable BlockPos pos) {
        if (pos != null) {
            owners.remove(pos.asLong());
        }
    }

    public int size() {
        return owners.size();
    }

    public boolean isEmpty() {
        return owners.isEmpty();
    }

    public void clear() {
        owners.clear();
    }

    @Override
    public void serialize(ValueOutput output) {
        if (owners.isEmpty()) {
            output.putString(ENTRIES_KEY, "");
            return;
        }
        StringBuilder sb = new StringBuilder(owners.size() * 58);
        for (Map.Entry<Long, UUID> entry : owners.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(',');
            }
            sb.append(entry.getKey()).append(':').append(entry.getValue());
        }
        output.putString(ENTRIES_KEY, sb.toString());
    }

    @Override
    public void deserialize(ValueInput input) {
        owners.clear();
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
                UUID ownerId = UUID.fromString(part.substring(sep + 1));
                if (owners.size() < MAX_TRACKED_BOMBS) {
                    owners.put(posLong, ownerId);
                }
            } catch (IllegalArgumentException ignored) {
                // Skip malformed entry gracefully
            }
        }
    }

    public static void recordOwner(@Nullable ServerLevel level, @Nullable BlockPos pos, @Nullable UUID ownerId) {
        if (level == null || pos == null || ownerId == null) {
            return;
        }
        PaperBombOwnerSavedData data = level.getData(NinjaCapabilityHandler.PAPER_BOMB_OWNERS);
        data.setOwner(pos, ownerId);
    }

    @Nullable
    public static UUID getOwner(@Nullable ServerLevel level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        return level.getData(NinjaCapabilityHandler.PAPER_BOMB_OWNERS).getOwner(pos);
    }

    public static void removeOwner(@Nullable ServerLevel level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return;
        }
        level.getData(NinjaCapabilityHandler.PAPER_BOMB_OWNERS).removeOwner(pos);
    }

    /**
     * Pure ownership decision helper for tripwire detonations:
     * block damage is only allowed when an owner UUID is known, online, and permitted by world protection.
     */
    public static boolean shouldAllowTripwireDetonation(boolean hasOwner, boolean ownerOnline, boolean ownerCanModify) {
        if (!hasOwner || !ownerOnline) {
            // Allow trap entity damage; PaperBombEntity explosion enforces ExplosionInteraction.NONE.
            return true;
        }
        return ownerCanModify;
    }

    /**
     * Pure decision helper for whether a detonating bomb may damage blocks.
     */
    public static boolean canBombDamageBlocks(boolean hasOwner, boolean ownerOnline, boolean ownerCanModify) {
        return hasOwner && ownerOnline && ownerCanModify;
    }
}
