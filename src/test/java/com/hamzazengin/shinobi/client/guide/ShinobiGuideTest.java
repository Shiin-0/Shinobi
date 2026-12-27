package com.hamzazengin.shinobi.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.guide.GuideChapter.CalloutBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.CodeBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.DividerBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.FormattedSpan;
import com.hamzazengin.shinobi.client.guide.GuideChapter.GuideBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.HeadingBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.ListItemBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.TableBlock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the in-game Shinobi Mod Guide Markdown parser, bundled assets, search, and link resolution.
 */
public class ShinobiGuideTest {

    @Test
    @DisplayName("GuideMarkdownParser parses headings, tables, callouts, lists, code blocks, dividers, and inline links")
    void testMarkdownParserRichBlocks() {
        String md = """
                # Shinobi Guide

                Welcome to **Shinobi** with `Chakra` and [Chapter 1](01-kurulum-ve-baslangic.md).

                ---

                > [!TIP]
                > Press `H` to open the guide anytime!

                | Key | Action |
                | --- | --- |
                | **`H`** | Mod Guide |

                - First *item*
                1. Ordered item

                ```
                [I][C][I]
                ```
                """;

        GuideChapter chapter = GuideMarkdownParser.parseChapter("test", "Test", "README.md", md);
        List<GuideBlock> blocks = chapter.blocks();
        assertTrue(blocks.stream().anyMatch(b -> b instanceof HeadingBlock h && h.level() == 1));
        assertTrue(blocks.stream().anyMatch(b -> b instanceof DividerBlock));
        assertTrue(blocks.stream().anyMatch(b -> b instanceof CalloutBlock c && "TIP".equals(c.type())));
        assertTrue(blocks.stream().anyMatch(b -> b instanceof TableBlock t && t.headers().size() == 2 && t.rows().size() == 1));
        assertTrue(blocks.stream().anyMatch(b -> b instanceof ListItemBlock));
        assertTrue(blocks.stream().anyMatch(b -> b instanceof CodeBlock code && code.lines().contains("[I][C][I]")));

        List<FormattedSpan> inline = GuideMarkdownParser.parseInline("See [Chapter 1](01-kurulum-ve-baslangic.md) and **bold** `code`");
        assertTrue(inline.stream().anyMatch(s -> "01-kurulum-ve-baslangic.md".equals(s.linkTarget())));
        assertTrue(inline.stream().anyMatch(FormattedSpan::bold));
        assertTrue(inline.stream().anyMatch(FormattedSpan::code));
    }

    @Test
    @DisplayName("Bundled tr_tr and en_us guide manifests and Markdown chapters parse cleanly and support search")
    void testBundledGuideAssetsParseAndSearch() throws IOException {
        Path trIndex = Path.of("src/main/resources/assets/shinobi/guide/tr_tr/index.json");
        Path enIndex = Path.of("src/main/resources/assets/shinobi/guide/en_us/index.json");
        assertTrue(Files.exists(trIndex), "tr_tr/index.json must exist");
        assertTrue(Files.exists(enIndex), "en_us/index.json must exist");

        JsonObject trRoot = JsonParser.parseString(Files.readString(trIndex)).getAsJsonObject();
        JsonArray trChapters = trRoot.getAsJsonArray("chapters");
        assertEquals(7, trChapters.size(), "Turkish guide must have 7 chapters");

        int susanooMatches = 0;
        for (var elem : trChapters) {
            JsonObject obj = elem.getAsJsonObject();
            String file = obj.get("file").getAsString();
            Path mdPath = trIndex.getParent().resolve(file);
            assertTrue(Files.exists(mdPath), "Missing bundled chapter: " + file);
            GuideChapter ch = GuideMarkdownParser.parseChapter(
                    obj.get("id").getAsString(),
                    obj.get("title").getAsString(),
                    file,
                    Files.readString(mdPath)
            );
            assertFalse(ch.blocks().isEmpty(), "Parsed chapter must not be empty: " + file);
            susanooMatches += ch.countMatches("Susanoo");
        }
        assertTrue(susanooMatches > 0, "Guide search for 'Susanoo' must find matches");
    }

    @Test
    @DisplayName("GuideRepository resolves chapter links and ShinobiKeyHandler registers H guide keybind")
    void testLinkResolutionAndKeybindRegistration() throws IOException {
        GuideChapter c0 = GuideMarkdownParser.parseChapter("overview", "Overview", "README.md", "# Overview");
        GuideChapter c1 = GuideMarkdownParser.parseChapter("01-kurulum-ve-baslangic", "Ch 1", "01-kurulum-ve-baslangic.md", "# Ch 1");
        List<GuideChapter> list = List.of(c0, c1);

        assertEquals(1, GuideRepository.resolveChapterIndexByLink(list, "01-kurulum-ve-baslangic.md"));
        assertEquals(0, GuideRepository.resolveChapterIndexByLink(list, "../README.md#top"));
        assertEquals(-1, GuideRepository.resolveChapterIndexByLink(list, "nonexistent.md"));

        String keyHandlerSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/client/keybinds/ShinobiKeyHandler.java"));
        assertTrue(keyHandlerSrc.contains("key.shinobi.guide"), "ShinobiKeyHandler must register key.shinobi.guide");
        assertTrue(keyHandlerSrc.contains("InputConstants.KEY_H"), "ShinobiKeyHandler must bind guide key to H");
    }
}
