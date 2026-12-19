package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.events.PvpDuelManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SquadFriendlyFireTest {

    @AfterEach
    void tearDown() {
        SquadManager.resetForTesting(new SquadSavedData());
        PvpDuelManager.clearForTesting();
    }

    @Test
    void blocksFriendlyFireByDefaultAndAllowsWhenEnabled() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID outsider = UUID.randomUUID();

        SquadSavedData data = new SquadSavedData();
        Squad squad = new Squad(UUID.randomUUID(), "TeamA", a, false);
        squad.addMember(b, 4);
        data.putSquad(squad);
        SquadManager.resetForTesting(data);

        assertTrue(SquadFriendlyFireHandler.shouldCancelDamage(a, b));
        assertTrue(SquadFriendlyFireHandler.shouldCancelDamage(b, a));
        assertFalse(SquadFriendlyFireHandler.shouldCancelDamage(a, a));
        assertFalse(SquadFriendlyFireHandler.shouldCancelDamage(a, outsider));

        squad.setFriendlyFire(true);
        assertFalse(SquadFriendlyFireHandler.shouldCancelDamage(a, b));
    }
}
