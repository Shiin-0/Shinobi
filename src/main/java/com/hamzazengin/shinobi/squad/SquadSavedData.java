package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persistent server-scoped storage for all ninja squads.
 * Stored as compressed NBT at {@code <world>/data/shinobi_squads.dat}.
 */
public final class SquadSavedData {

    private static final String FILE_NAME = "shinobi_squads.dat";
    private static final int FORMAT_VERSION = 1;

    private final Map<UUID, Squad> squadsById = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> playerToSquadId = new ConcurrentHashMap<>();
    private boolean dirty = false;

    public static Path resolveStoragePath(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FILE_NAME);
    }

    public static SquadSavedData loadFromFile(Path path) {
        SquadSavedData data = new SquadSavedData();
        if (path == null || !Files.exists(path)) {
            return data;
        }
        try {
            CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
            data.loadFromNbt(root);
        } catch (IOException e) {
            ShinobiMod.LOGGER.error("Failed to load squad data from {}", path, e);
        }
        return data;
    }

    public void saveToFile(Path path) {
        if (path == null) {
            return;
        }
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            NbtIo.writeCompressed(saveToNbt(), path);
            this.dirty = false;
        } catch (IOException e) {
            ShinobiMod.LOGGER.error("Failed to save squad data to {}", path, e);
        }
    }

    public CompoundTag saveToNbt() {
        CompoundTag root = new CompoundTag();
        root.putInt("version", FORMAT_VERSION);
        ListTag list = new ListTag();
        for (Squad squad : this.squadsById.values()) {
            list.add(squad.toNbt());
        }
        root.put("squads", list);
        return root;
    }

    public void loadFromNbt(@Nullable CompoundTag root) {
        this.squadsById.clear();
        this.playerToSquadId.clear();
        if (root == null) {
            return;
        }
        ListTag list = root.getListOrEmpty("squads");
        for (Tag tag : list) {
            if (tag instanceof CompoundTag squadTag) {
                Squad squad = Squad.fromNbt(squadTag);
                if (squad != null && !squad.isEmpty()) {
                    putSquadInternal(squad);
                }
            }
        }
        this.dirty = false;
    }

    private void putSquadInternal(Squad squad) {
        this.squadsById.put(squad.getSquadId(), squad);
        for (UUID memberId : squad.getMemberIds()) {
            this.playerToSquadId.put(memberId, squad.getSquadId());
        }
    }

    public void putSquad(Squad squad) {
        putSquadInternal(squad);
        this.dirty = true;
    }

    public void removeSquad(UUID squadId) {
        Squad removed = this.squadsById.remove(squadId);
        if (removed != null) {
            for (UUID memberId : removed.getMemberIds()) {
                this.playerToSquadId.remove(memberId, squadId);
            }
            this.dirty = true;
        }
    }

    public void indexMember(UUID playerId, UUID squadId) {
        this.playerToSquadId.put(playerId, squadId);
        this.dirty = true;
    }

    public void unindexMember(UUID playerId, UUID squadId) {
        this.playerToSquadId.remove(playerId, squadId);
        this.dirty = true;
    }

    @Nullable
    public Squad getSquadById(@Nullable UUID squadId) {
        return squadId == null ? null : this.squadsById.get(squadId);
    }

    @Nullable
    public Squad getSquadForPlayer(@Nullable UUID playerId) {
        if (playerId == null) {
            return null;
        }
        UUID squadId = this.playerToSquadId.get(playerId);
        if (squadId == null) {
            return null;
        }
        return this.squadsById.get(squadId);
    }

    public Collection<Squad> getAllSquads() {
        return Collections.unmodifiableCollection(this.squadsById.values());
    }

    public boolean isDirty() {
        return this.dirty;
    }

    public void setDirty() {
        this.dirty = true;
    }
}
