package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.data.TrackedMasteryMap;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.mob.AbstractShinobiBossEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.squad.Squad;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Behavioral preservation and hygiene tests for v1.1.1 Phase 5 refactors and doc sync.
 */
class V111Phase5RefactorAndDocsTest {

    @Test
    void configDefaultsRemainBackwardCompatibleAfterModularization() {
        ShinobiConfig.resetServerVariablesToDefaults();
        assertEquals(100.0F, ShinobiConfig.startingChakra, 1e-4F);
        assertEquals(100.0F, ShinobiConfig.startingStamina, 1e-4F);
        assertEquals(64, ShinobiConfig.maxGlobalActiveClones);
        assertEquals(8, ShinobiConfig.maxActiveClonesPerPlayer);
        assertEquals(4, ShinobiConfig.squadMaxSize);
        assertEquals(64.0D, ShinobiConfig.squadMissionShareRange, 1e-4D);
        assertEquals(32.0D, ShinobiConfig.duelArenaRadius, 1e-4D);
        assertFalse(ShinobiConfig.autoHideHud);
        assertEquals(100, ShinobiConfig.hudFadeDelayTicks);
    }

    @Test
    void bothBossEntitiesShareAbstractShinobiBossEntity() {
        assertTrue(AbstractShinobiBossEntity.class.isAssignableFrom(UchihaGuardianBossEntity.class));
        assertTrue(AbstractShinobiBossEntity.class.isAssignableFrom(SageTrialBossEntity.class));
        assertEquals(32.0D, AbstractShinobiBossEntity.BOSS_PARTICIPATION_RADIUS, 1e-4D);
    }

    @Test
    void trackedMasteryMapTriggersMutationOnlyOnActualChange() {
        AtomicInteger mutations = new AtomicInteger();
        TrackedMasteryMap map = new TrackedMasteryMap(mutations::incrementAndGet);
        Identifier fire = Identifier.fromNamespaceAndPath("shinobi", "fireball");

        map.put(fire, 10);
        assertEquals(1, mutations.get());

        // Same value should not spuriously notify
        map.put(fire, 10);
        assertEquals(1, mutations.get());

        // replaceSilently must not notify
        map.replaceSilently(Map.of(fire, 25));
        assertEquals(1, mutations.get());
        assertEquals(25, map.get(fire));

        map.remove(fire);
        assertEquals(2, mutations.get());
    }

    @Test
    void squadFromNbtSkipsMalformedMemberUuidAndRejectsMalformedHeader() {
        UUID squadId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID validMember = UUID.randomUUID();

        CompoundTag tag = new CompoundTag();
        tag.putString("id", squadId.toString());
        tag.putString("leader", leaderId.toString());
        tag.putString("name", "Team7");
        tag.putBoolean("friendlyFire", false);

        ListTag members = new ListTag();
        members.add(StringTag.valueOf(leaderId.toString()));
        members.add(StringTag.valueOf("not-a-valid-uuid"));
        members.add(StringTag.valueOf(validMember.toString()));
        tag.put("members", members);

        Squad parsed = Squad.fromNbt(tag);
        assertNotNull(parsed);
        assertEquals(2, parsed.size());
        assertTrue(parsed.hasMember(leaderId));
        assertTrue(parsed.hasMember(validMember));

        CompoundTag badHeader = new CompoundTag();
        badHeader.putString("id", "corrupted-id");
        badHeader.putString("leader", leaderId.toString());
        assertNull(Squad.fromNbt(badHeader));
    }

    @Test
    void docsAndSquadHygieneChecksPass() throws IOException {
        String squadSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/squad/Squad.java"));
        assertTrue(squadSrc.contains("LOGGER.warn("), "Squad.fromNbt must log invalid UUIDs");
        assertFalse(squadSrc.contains("catch (IllegalArgumentException ignored)"), "No silent ignored catch blocks allowed");

        String docSrc = Files.readString(Path.of("docs/guide/06-komutlar-ayarlar-ve-sss.md"));
        assertTrue(docSrc.contains("abandon"), "Guide doc must include mission abandon command");
        assertTrue(docSrc.contains("autoHideHud = false"), "Guide doc must reflect autoHideHud default false");
        assertTrue(docSrc.contains("hudFadeDelayTicks = 100"), "Guide doc must reflect hudFadeDelayTicks default 100");
        assertTrue(docSrc.contains("maxGlobalActiveClones"), "Guide doc must mention maxGlobalActiveClones");
    }
}
