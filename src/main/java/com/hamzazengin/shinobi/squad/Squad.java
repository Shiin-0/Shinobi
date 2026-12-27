package com.hamzazengin.shinobi.squad;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent server-side model representing a ninja squad (team).
 */
public final class Squad {

    private static final Logger LOGGER = LoggerFactory.getLogger(Squad.class);
    public static final int MAX_NAME_LENGTH = 24;

    private final UUID squadId;
    private String name;
    private UUID leaderId;
    private final LinkedHashSet<UUID> memberIds = new LinkedHashSet<>();
    private boolean friendlyFire;
    private String sharedMissionId;

    public Squad(UUID squadId, String name, UUID leaderId, boolean friendlyFire) {
        this.squadId = squadId;
        this.name = sanitizeName(name);
        this.leaderId = leaderId;
        this.memberIds.add(leaderId);
        this.friendlyFire = friendlyFire;
        this.sharedMissionId = "";
    }

    public static String sanitizeName(@Nullable String raw) {
        if (raw == null) {
            return "Squad";
        }
        String trimmed = raw.trim().replaceAll("[\\p{Cntrl}§]", "");
        if (trimmed.isEmpty()) {
            return "Squad";
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            return trimmed.substring(0, MAX_NAME_LENGTH);
        }
        return trimmed;
    }

    public UUID getSquadId() {
        return this.squadId;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = sanitizeName(name);
    }

    public UUID getLeaderId() {
        return this.leaderId;
    }

    public void setLeaderId(UUID leaderId) {
        if (leaderId != null && this.memberIds.contains(leaderId)) {
            this.leaderId = leaderId;
        }
    }

    public boolean isLeader(UUID playerId) {
        return this.leaderId != null && this.leaderId.equals(playerId);
    }

    public Set<UUID> getMemberIds() {
        return Collections.unmodifiableSet(this.memberIds);
    }

    public int size() {
        return this.memberIds.size();
    }

    public boolean hasMember(UUID playerId) {
        return playerId != null && this.memberIds.contains(playerId);
    }

    public boolean addMember(UUID playerId, int maxSize) {
        if (playerId == null || this.memberIds.contains(playerId)) {
            return false;
        }
        if (this.memberIds.size() >= Math.max(1, maxSize)) {
            return false;
        }
        return this.memberIds.add(playerId);
    }

    /**
     * Removes a member from the squad. If the leader left and members remain,
     * leadership is transferred to the oldest remaining member.
     */
    public boolean removeMember(UUID playerId) {
        if (playerId == null || !this.memberIds.remove(playerId)) {
            return false;
        }
        if (playerId.equals(this.leaderId) && !this.memberIds.isEmpty()) {
            this.leaderId = this.memberIds.iterator().next();
        }
        return true;
    }

    public boolean isEmpty() {
        return this.memberIds.isEmpty();
    }

    public boolean isFriendlyFire() {
        return this.friendlyFire;
    }

    public void setFriendlyFire(boolean friendlyFire) {
        this.friendlyFire = friendlyFire;
    }

    public String getSharedMissionId() {
        return this.sharedMissionId;
    }

    public void setSharedMissionId(@Nullable String sharedMissionId) {
        this.sharedMissionId = sharedMissionId == null ? "" : sharedMissionId.trim();
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", this.squadId.toString());
        tag.putString("name", this.name);
        tag.putString("leader", this.leaderId.toString());
        tag.putBoolean("friendlyFire", this.friendlyFire);
        tag.putString("sharedMissionId", this.sharedMissionId);
        ListTag membersTag = new ListTag();
        for (UUID memberId : this.memberIds) {
            membersTag.add(StringTag.valueOf(memberId.toString()));
        }
        tag.put("members", membersTag);
        return tag;
    }

    @Nullable
    public static Squad fromNbt(CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        try {
            UUID squadId = UUID.fromString(tag.getStringOr("id", ""));
            UUID leaderId = UUID.fromString(tag.getStringOr("leader", ""));
            String name = tag.getStringOr("name", "Squad");
            boolean friendlyFire = tag.getBooleanOr("friendlyFire", false);
            Squad squad = new Squad(squadId, name, leaderId, friendlyFire);
            squad.setSharedMissionId(tag.getStringOr("sharedMissionId", ""));

            List<UUID> parsedMembers = new ArrayList<>();
            ListTag membersTag = tag.getListOrEmpty("members");
            for (Tag element : membersTag) {
                String raw = element.asString().orElse("");
                if (!raw.isEmpty()) {
                    try {
                        parsedMembers.add(UUID.fromString(raw));
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn("Skipping invalid squad member UUID '{}' in squad '{}'", raw, squadId, e);
                    }
                }
            }
            if (!parsedMembers.isEmpty()) {
                squad.memberIds.clear();
                squad.memberIds.addAll(parsedMembers);
                if (!squad.memberIds.contains(leaderId)) {
                    squad.leaderId = squad.memberIds.iterator().next();
                }
            }
            return squad;
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Failed to deserialize squad from NBT due to invalid UUID: id='{}', leader='{}'",
                    tag.getStringOr("id", ""), tag.getStringOr("leader", ""), e);
            return null;
        }
    }
}
