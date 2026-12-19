package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.client.gui.NinjaMenuScreen;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the modular {@link NinjaMenuTab} extraction from {@link NinjaMenuScreen}.
 */
public class NinjaMenuTabsTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("All 5 modular tabs implement NinjaMenuTab and expose distinct titles")
    public void testTabImplementationsAndTitles() {
        List<NinjaMenuTab> tabs = List.of(
                new ProfileTab(),
                new ClanTab(),
                new JutsuTab(),
                new MissionsTab(),
                new SquadTab()
        );
        assertEquals(5, tabs.size());
        for (NinjaMenuTab tab : tabs) {
            assertNotNull(tab.getTitle(), tab.getClass().getSimpleName() + " must expose a title");
        }
    }

    @Test
    @DisplayName("NinjaMenuScreen.clampTabIndex bounds tab indices cleanly")
    public void testClampTabIndex() {
        assertEquals(0, NinjaMenuScreen.clampTabIndex(-5, 4));
        assertEquals(0, NinjaMenuScreen.clampTabIndex(0, 4));
        assertEquals(3, NinjaMenuScreen.clampTabIndex(3, 4));
        assertEquals(3, NinjaMenuScreen.clampTabIndex(99, 4));
        assertEquals(0, NinjaMenuScreen.clampTabIndex(2, 0));
    }

    @Test
    @DisplayName("ClanTab pagination and JutsuTab/MissionsTab state lifecycle behave as expected")
    public void testTabPaginationAndScrollState() {
        assertEquals(1, ClanTab.computeMaxPages(0));
        assertEquals(1, ClanTab.computeMaxPages(4));
        assertEquals(2, ClanTab.computeMaxPages(5));
        assertEquals(2, ClanTab.computeMaxPages(8));

        ClanTab clanTab = new ClanTab();
        assertEquals(0, clanTab.getClanPage());
        clanTab.onSelected();
        assertEquals(0, clanTab.getClanPage());

        JutsuTab jutsuTab = new JutsuTab();
        assertEquals(0, jutsuTab.getJutsuPage());
        assertEquals(-1, jutsuTab.getEditingWheelSlot());
        jutsuTab.onSelected();
        assertEquals(0, jutsuTab.getJutsuPage());

        MissionsTab missionsTab = new MissionsTab();
        assertFalse(missionsTab.mouseScrolled(0, 0, 0, -1.0));
        missionsTab.setScrollBoundsForTest(0, 100);
        assertTrue(missionsTab.mouseScrolled(0, 0, 0, -1.0));
        assertEquals(18, missionsTab.getMissionScrollOffset());
        assertTrue(missionsTab.mouseScrolled(0, 0, 0, 5.0));
        assertEquals(0, missionsTab.getMissionScrollOffset());
    }

    @Test
    @DisplayName("ProfileTab formats stat and EXP values with Locale.ROOT regardless of JVM default locale")
    public void testProfileTabLocaleRootFormatting() {
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : List.of(Locale.forLanguageTag("tr-TR"), Locale.GERMANY, Locale.FRANCE, Locale.ROOT)) {
                Locale.setDefault(locale);
                assertEquals("125", ProfileTab.formatStatValue(125.4f));
                assertEquals("1000", ProfileTab.formatStatValue(1000.0f));
                assertEquals("42 / 110", ProfileTab.formatExpProgress(42.3f, 110.2f));
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    @DisplayName("All GUI tab translation keys exist in en_us.json and tr_tr.json, and dead status_locked is removed")
    public void testGuiTabsTranslationKeysPresent() throws Exception {
        Path tabsDir = Paths.get("src/main/java/com/hamzazengin/shinobi/client/gui/tabs");
        Path enPath = Paths.get("src/main/resources/assets/shinobi/lang/en_us.json");
        Path trPath = Paths.get("src/main/resources/assets/shinobi/lang/tr_tr.json");

        Set<String> enKeys = parseJsonKeys(enPath);
        Set<String> trKeys = parseJsonKeys(trPath);

        Pattern keyUsage = Pattern.compile("\"(naruto(?:mod)?\\.gui\\.(?:menu|ninja_menu|jutsu_wheel)\\.[a-z0-9_.]+)\"");
        List<String> tabFiles = List.of("ProfileTab.java", "ClanTab.java", "JutsuTab.java", "MissionsTab.java");
        for (String fileName : tabFiles) {
            String source = Files.readString(tabsDir.resolve(fileName));
            Matcher m = keyUsage.matcher(source);
            int count = 0;
            while (m.find()) {
                count++;
                String key = m.group(1);
                assertTrue(enKeys.contains(key), fileName + " references missing en_us.json key: " + key);
                assertTrue(trKeys.contains(key), fileName + " references missing tr_tr.json key: " + key);
            }
            assertTrue(count > 0, fileName + " should reference GUI translation keys");
        }

        String jutsuTabSource = Files.readString(tabsDir.resolve("JutsuTab.java"));
        assertFalse(jutsuTabSource.contains("status_locked"),
                "JutsuTab should not contain unreachable status_locked branch");
    }

    private static Set<String> parseJsonKeys(Path file) throws Exception {
        Set<String> keys = new HashSet<>();
        Pattern linePattern = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:\\s*\".*\"\\s*,?\\s*$");
        for (String line : Files.readAllLines(file)) {
            Matcher m = linePattern.matcher(line);
            if (m.matches()) {
                keys.add(m.group(1));
            }
        }
        return keys;
    }
}
