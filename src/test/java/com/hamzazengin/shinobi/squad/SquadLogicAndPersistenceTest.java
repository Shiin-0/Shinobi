package com.hamzazengin.shinobi.squad;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SquadLogicAndPersistenceTest {

    @Test
    void squadLifecycleEnforcesMaxSizeAndTransfersLeadership() {
        UUID leader = UUID.randomUUID();
        UUID m2 = UUID.randomUUID();
        UUID m3 = UUID.randomUUID();
        UUID m4 = UUID.randomUUID();
        UUID m5 = UUID.randomUUID();

        Squad squad = new Squad(UUID.randomUUID(), "  Team §7Seven  ", leader, false);
        assertEquals("Team 7Seven", squad.getName());
        assertFalse(squad.isFriendlyFire());
        assertTrue(squad.addMember(m2, 4));
        assertTrue(squad.addMember(m3, 4));
        assertTrue(squad.addMember(m4, 4));
        assertFalse(squad.addMember(m5, 4), "5th member must be rejected when max size is 4");
        assertEquals(4, squad.size());

        assertTrue(squad.removeMember(leader));
        assertEquals(m2, squad.getLeaderId(), "Leadership must transfer to next member");
        assertEquals(3, squad.size());
    }

    @Test
    void squadSavedDataRoundTripsViaNbtAndCompressedFile(@TempDir Path tempDir) {
        SquadSavedData original = new SquadSavedData();
        UUID leader = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        Squad squad = new Squad(UUID.randomUUID(), "Konoha7", leader, true);
        squad.addMember(member, 4);
        squad.setSharedMissionId("d_rank_patrol");
        original.putSquad(squad);

        CompoundTag nbt = original.saveToNbt();
        SquadSavedData fromNbt = new SquadSavedData();
        fromNbt.loadFromNbt(nbt);
        Squad restored = fromNbt.getSquadForPlayer(member);
        assertNotNull(restored);
        assertEquals("Konoha7", restored.getName());
        assertEquals(leader, restored.getLeaderId());
        assertTrue(restored.isFriendlyFire());
        assertEquals("d_rank_patrol", restored.getSharedMissionId());

        Path file = tempDir.resolve("shinobi_squads.dat");
        original.saveToFile(file);
        SquadSavedData fromFile = SquadSavedData.loadFromFile(file);
        assertNotNull(fromFile.getSquadForPlayer(leader));
        assertEquals(2, fromFile.getSquadForPlayer(leader).size());
    }
}
