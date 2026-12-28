package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.client.gui.ElementalComboHud;
import com.hamzazengin.shinobi.client.gui.VillageEntryBannerHud;
import com.hamzazengin.shinobi.client.guide.GuideBlock;
import com.hamzazengin.shinobi.client.guide.GuideMarkdownParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LivingVillagesPolishAndGuideTest {

    private static final List<String> LOCALES = List.of(
            "de_de", "en_us", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru", "tr_tr"
    );

    @Test
    void all8LocaleGuidesUpdatedParseCleanlyWithNoOrphans() throws Exception {
        Path guideRoot = Path.of("src/main/resources/assets/shinobi/guide");
        for (String locale : LOCALES) {
            Path localeDir = guideRoot.resolve(locale);
            assertTrue(Files.isDirectory(localeDir), "Missing guide locale dir: " + locale);

            long mdCount;
            try (Stream<Path> s = Files.list(localeDir)) {
                mdCount = s.filter(p -> p.toString().endsWith(".md")).count();
            }
            assertEquals(7L, mdCount, "Expected exactly 7 markdown chapters in " + locale);

            for (String chapter : List.of("05-world-villages-bosses.md", "07-tips-and-audio.md")) {
                Path file = localeDir.resolve(chapter);
                String md = Files.readString(file);
                assertTrue(md.contains("(v1.3)"), "Missing v1.3 section in " + locale + "/" + chapter);
                List<GuideBlock> blocks = GuideMarkdownParser.parseBlocks(md);
                assertFalse(blocks.isEmpty(), "Parsed blocks must not be empty for " + locale + "/" + chapter);
            }
        }
    }

    @Test
    void hudVerticalStackingNeverOverlapsAcrossBossBars() {
        for (int bars = 0; bars <= 3; bars++) {
            for (boolean mobTop : new boolean[]{false, true}) {
                int comboY = ElementalComboHud.computeComboY(bars, mobTop);
                int bannerAloneY = VillageEntryBannerHud.computeBannerY(bars, mobTop, false);
                int bannerStackedY = VillageEntryBannerHud.computeBannerY(bars, mobTop, true);

                assertEquals(comboY, bannerAloneY);
                assertTrue(bannerStackedY >= comboY + 16,
                        "VillageEntryBannerHud must clear ElementalComboHud card height (16px) for bars=" + bars);
                if (bars > 0) {
                    int prevComboY = ElementalComboHud.computeComboY(bars - 1, mobTop);
                    assertEquals(prevComboY + ElementalComboHud.BOSS_BAR_STEP_Y, comboY);
                }
            }
        }
        assertEquals(ElementalComboHud.computeComboY(3, false),
                ElementalComboHud.computeComboY(10, false),
                "Boss bar stacking must clamp at MAX_STACKED_BOSS_BARS");
    }

    @Test
    void repoDocsIncludeReputationCommandAndBannerConfig() throws Exception {
        String doc05 = Files.readString(Path.of("docs/guide/05-dunya-yapilar-ve-bosslar.md"));
        assertTrue(doc05.contains("DEFEND_VILLAGE"));
        assertTrue(doc05.contains("SenseiScreen"));

        String doc06 = Files.readString(Path.of("docs/guide/06-komutlar-ayarlar-ve-sss.md"));
        assertTrue(doc06.contains("/shinobi reputation"));
        assertTrue(doc06.contains("showVillageEntryBanner"));
    }
}
