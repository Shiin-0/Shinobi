package com.hamzazengin.shinobi.client.squad;

import com.hamzazengin.shinobi.squad.SquadMemberView;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Client-side cache of the local player's current squad state.
 */
public final class ClientSquadState {

    private static boolean inSquad = false;
    @Nullable
    private static UUID squadId = null;
    private static String squadName = "";
    @Nullable
    private static UUID leaderId = null;
    private static boolean friendlyFire = false;
    private static String sharedMissionId = "";
    private static List<SquadMemberView> members = Collections.emptyList();

    private ClientSquadState() {
    }

    public static void update(boolean inSquad,
                              @Nullable UUID squadId,
                              String squadName,
                              @Nullable UUID leaderId,
                              boolean friendlyFire,
                              String sharedMissionId,
                              List<SquadMemberView> members) {
        ClientSquadState.inSquad = inSquad;
        ClientSquadState.squadId = inSquad ? squadId : null;
        ClientSquadState.squadName = inSquad && squadName != null ? squadName : "";
        ClientSquadState.leaderId = inSquad ? leaderId : null;
        ClientSquadState.friendlyFire = inSquad && friendlyFire;
        ClientSquadState.sharedMissionId = inSquad && sharedMissionId != null ? sharedMissionId : "";
        ClientSquadState.members = inSquad && members != null
                ? Collections.unmodifiableList(new ArrayList<>(members))
                : Collections.emptyList();
    }

    public static void clear() {
        update(false, null, "", null, false, "", Collections.emptyList());
    }

    public static boolean isInSquad() {
        return inSquad;
    }

    @Nullable
    public static UUID getSquadId() {
        return squadId;
    }

    public static String getSquadName() {
        return squadName;
    }

    @Nullable
    public static UUID getLeaderId() {
        return leaderId;
    }

    public static boolean isLeader(@Nullable UUID playerId) {
        return inSquad && leaderId != null && leaderId.equals(playerId);
    }

    public static boolean isFriendlyFire() {
        return friendlyFire;
    }

    public static String getSharedMissionId() {
        return sharedMissionId;
    }

    public static List<SquadMemberView> getMembers() {
        return members;
    }

    @Nullable
    public static SquadMemberView findMember(@Nullable UUID playerId) {
        if (!inSquad || playerId == null) {
            return null;
        }
        for (SquadMemberView view : members) {
            if (SquadMemberView.matchesId(view, playerId)) {
                return view;
            }
        }
        return null;
    }

    public static boolean isSquadMate(@Nullable UUID playerId) {
        return findMember(playerId) != null;
    }
}
