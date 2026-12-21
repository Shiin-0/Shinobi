package com.hamzazengin.shinobi.client.squad;

import com.hamzazengin.shinobi.squad.SquadMemberView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClientSquadStateTest {

    @AfterEach
    void tearDown() {
        ClientSquadState.clear();
    }

    @Test
    void updateAndClearResetAllCachedFields() {
        UUID squadId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        SquadMemberView member = new SquadMemberView(leaderId, "Naruto", true, true, 90, 80);

        ClientSquadState.update(true, squadId, "Team 7", leaderId, true, "d_rank_patrol", List.of(member));
        assertTrue(ClientSquadState.isInSquad());
        assertEquals(squadId, ClientSquadState.getSquadId());
        assertEquals("Team 7", ClientSquadState.getSquadName());
        assertTrue(ClientSquadState.isLeader(leaderId));
        assertTrue(ClientSquadState.isFriendlyFire());
        assertEquals("d_rank_patrol", ClientSquadState.getSharedMissionId());
        assertEquals(1, ClientSquadState.getMembers().size());
        assertTrue(ClientSquadState.isSquadMate(leaderId));

        ClientSquadState.clear();
        assertFalse(ClientSquadState.isInSquad());
        assertNull(ClientSquadState.getSquadId());
        assertEquals("", ClientSquadState.getSquadName());
        assertNull(ClientSquadState.getLeaderId());
        assertFalse(ClientSquadState.isLeader(leaderId));
        assertFalse(ClientSquadState.isFriendlyFire());
        assertEquals("", ClientSquadState.getSharedMissionId());
        assertTrue(ClientSquadState.getMembers().isEmpty());
        assertFalse(ClientSquadState.isSquadMate(leaderId));
    }
}
