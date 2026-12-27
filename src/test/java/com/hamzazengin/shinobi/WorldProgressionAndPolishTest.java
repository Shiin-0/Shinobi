package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.utility.DodgeHelper;
import com.hamzazengin.shinobi.block.MissionBoardBlock;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator;
import com.hamzazengin.shinobi.events.DynamicAmbushHandler;
import com.hamzazengin.shinobi.events.RankExamDuelManager;
import com.hamzazengin.shinobi.item.IchirakuRamenItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class WorldProgressionAndPolishTest {

    @Test
    @DisplayName("Phase 1: Dodge default window is 160ms and ShinobiConfig exposes dodge/ambush settings")
    void testDodgeConfigAndWindow() {
        assertEquals(160L, DodgeHelper.DOUBLE_TAP_WINDOW_MS);
        assertEquals(160, ShinobiConfig.dodgeDoubleTapWindowMs);
        assertTrue(ShinobiConfig.dodgeEnabled);
        assertEquals(20.0F, ShinobiConfig.dodgeStaminaCost, 1.0E-4F);
        assertEquals(30, ShinobiConfig.dodgeCooldownTicks);
        assertEquals(2, ShinobiConfig.dodgeIframeTicks);
        assertEquals(0.95D, ShinobiConfig.dodgeHorizontalSpeed, 1.0E-4D);
        assertEquals(0.14D, ShinobiConfig.dodgeVerticalBoost, 1.0E-4D);
        assertTrue(ShinobiConfig.dodgeFovPulseEnabled);
        assertTrue(ShinobiConfig.ambushEnabled);
        assertEquals(6000, ShinobiConfig.ambushCheckIntervalTicks);
        assertEquals(36000, ShinobiConfig.ambushPlayerCooldownTicks);
    }

    @Test
    @DisplayName("Phase 2: CloneComboCoordinator limits synchronized combos to 5 jutsus, 2 clones, 12 blocks, 50% damage")
    void testCloneComboCoordinatorRules() {
        assertEquals(12.0D, CloneComboCoordinator.SYNC_RADIUS, 1.0E-4D);
        assertEquals(2, CloneComboCoordinator.MAX_SYNC_CLONES);
        assertEquals(0.50F, CloneComboCoordinator.SYNC_DAMAGE_MULTIPLIER, 1.0E-4F);
        assertEquals(40, CloneComboCoordinator.CLONE_COMBO_COOLDOWN_TICKS);

        assertTrue(CloneComboCoordinator.isEligibleJutsu("fireball"));
        assertTrue(CloneComboCoordinator.isEligibleJutsu("water_bullet"));
        assertTrue(CloneComboCoordinator.isEligibleJutsu("wind_breaker"));
        assertTrue(CloneComboCoordinator.isEligibleJutsu("rasengan"));
        assertTrue(CloneComboCoordinator.isEligibleJutsu("chidori"));
        assertFalse(CloneComboCoordinator.isEligibleJutsu("shadow_clone"));
        assertFalse(CloneComboCoordinator.isEligibleJutsu(null));
    }

    @Test
    @DisplayName("Phase 3: DynamicAmbushHandler scales ambush probability and squad size by NinjaRank")
    void testDynamicAmbushScaling() {
        assertFalse(DynamicAmbushHandler.rollAmbush(NinjaRank.ACADEMY_STUDENT, 0.0D, 0.5D, 1.0D).triggered());

        var geninHit = DynamicAmbushHandler.rollAmbush(NinjaRank.GENIN, 0.04D, 0.5D, 1.0D);
        assertTrue(geninHit.triggered());
        assertFalse(geninHit.akatsuki());
        assertEquals(1, geninHit.count());
        assertFalse(DynamicAmbushHandler.rollAmbush(NinjaRank.GENIN, 0.06D, 0.5D, 1.0D).triggered());

        var chuninHit = DynamicAmbushHandler.rollAmbush(NinjaRank.CHUNIN, 0.09D, 0.99D, 1.0D);
        assertTrue(chuninHit.triggered());
        assertFalse(chuninHit.akatsuki());
        assertEquals(3, chuninHit.count());

        var joninAkatsuki = DynamicAmbushHandler.rollAmbush(NinjaRank.JONIN, 0.04D, 0.0D, 1.0D);
        assertTrue(joninAkatsuki.triggered());
        assertTrue(joninAkatsuki.akatsuki());
        assertEquals(1, joninAkatsuki.count());

        var joninRogue = DynamicAmbushHandler.rollAmbush(NinjaRank.JONIN, 0.15D, 0.99D, 1.0D);
        assertTrue(joninRogue.triggered());
        assertFalse(joninRogue.akatsuki());
        assertEquals(5, joninRogue.count());

        var kageAkatsuki = DynamicAmbushHandler.rollAmbush(NinjaRank.KAGE, 0.05D, 0.99D, 1.0D);
        assertTrue(kageAkatsuki.triggered());
        assertTrue(kageAkatsuki.akatsuki());
        assertEquals(2, kageAkatsuki.count());

        var kageRogue = DynamicAmbushHandler.rollAmbush(NinjaRank.KAGE, 0.30D, 0.99D, 1.0D);
        assertTrue(kageRogue.triggered());
        assertFalse(kageRogue.akatsuki());
        assertEquals(10, kageRogue.count());
    }

    @Test
    @DisplayName("Phase 4: RankExamDuelManager skips Academy->Genin and scales waves for Chunin, Jonin, and Kage")
    void testRankExamDuelWaves() {
        assertFalse(RankExamDuelManager.requiresExamDuel(NinjaRank.ACADEMY_STUDENT));
        assertTrue(RankExamDuelManager.requiresExamDuel(NinjaRank.GENIN));
        assertTrue(RankExamDuelManager.requiresExamDuel(NinjaRank.CHUNIN));
        assertTrue(RankExamDuelManager.requiresExamDuel(NinjaRank.JONIN));
        assertFalse(RankExamDuelManager.requiresExamDuel(NinjaRank.KAGE));

        assertEquals(new RankExamDuelManager.ExamWave(1, 0, 0),
                RankExamDuelManager.getExamWaveForCurrentRank(NinjaRank.GENIN));
        assertEquals(new RankExamDuelManager.ExamWave(1, 2, 0),
                RankExamDuelManager.getExamWaveForCurrentRank(NinjaRank.CHUNIN));
        assertEquals(new RankExamDuelManager.ExamWave(0, 0, 2),
                RankExamDuelManager.getExamWaveForCurrentRank(NinjaRank.JONIN));
    }

    @Test
    @DisplayName("Phase 5 & 6: Ichiraku Ramen warmth buff, MissionBoard daily ration, and guide docs exist")
    void testVillageInteractionsAndGuideDocs() throws IOException {
        assertEquals(3600, IchirakuRamenItem.WARMTH_BUFF_DURATION_TICKS);
        assertEquals(24000L, MissionBoardBlock.DAILY_RATION_COOLDOWN_TICKS);

        UUID id = UUID.randomUUID();
        assertTrue(MissionBoardBlock.canClaimDailyRation(id, 1000L));

        for (String locale : new String[]{"tr_tr", "en_us", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"}) {
            assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/shinobi/guide/" + locale + "/index.json")),
                    "Missing guide index for " + locale);
        }

        String enMovement = Files.readString(Path.of("src/main/resources/assets/shinobi/guide/en_us/02-movement-and-clones.md"));
        assertTrue(enMovement.contains("Wall Jump") && enMovement.contains("Kage Bunshin"));

        String trStart = Files.readString(Path.of("src/main/resources/assets/shinobi/guide/tr_tr/01-getting-started.md"));
        assertTrue(trStart.contains("Görev Panosu") && trStart.contains("Ustalık"));

        String trBlocks = Files.readString(Path.of("src/main/resources/assets/shinobi/guide/tr_tr/06-building-and-decoration.md"));
        assertTrue(trBlocks.contains("Zabuton Minderi") && trBlocks.contains("Noren Perdesi"));
    }
}
