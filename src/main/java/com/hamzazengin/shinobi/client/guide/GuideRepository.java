package com.hamzazengin.shinobi.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads, caches, and searches bundled Shinobi Mod Guide Markdown chapters from
 * {@code assets/shinobi/guide/<locale>/index.json}.
 */
public final class GuideRepository {

    public static final String LOCALE_TR = "tr_tr";
    public static final String LOCALE_EN = "en_us";

    private static final Map<String, List<GuideChapter>> CACHE = new ConcurrentHashMap<>();

    private GuideRepository() {
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static String resolveDefaultLocale() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getLanguageManager() != null) {
            String selected = mc.getLanguageManager().getSelected();
            if (selected != null && selected.toLowerCase(Locale.ROOT).startsWith("tr")) {
                return LOCALE_TR;
            }
        }
        return LOCALE_EN;
    }

    public static List<GuideChapter> getChapters(String requestedLocale) {
        String normalized = normalizeLocale(requestedLocale);
        return CACHE.computeIfAbsent(normalized, GuideRepository::loadChaptersForLocale);
    }

    public static String normalizeLocale(@Nullable String locale) {
        if (locale != null && locale.toLowerCase(Locale.ROOT).startsWith("tr")) {
            return LOCALE_TR;
        }
        return LOCALE_EN;
    }

    private static List<GuideChapter> loadChaptersForLocale(String locale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null) {
            return List.of();
        }
        ResourceManager rm = mc.getResourceManager();
        List<GuideChapter> loaded = loadFromResourceManager(rm, locale);
        if (!loaded.isEmpty()) {
            return loaded;
        }
        String fallback = LOCALE_TR.equals(locale) ? LOCALE_EN : LOCALE_TR;
        return loadFromResourceManager(rm, fallback);
    }

    private static List<GuideChapter> loadFromResourceManager(ResourceManager rm, String locale) {
        Identifier indexId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "guide/" + locale + "/index.json");
        Optional<Resource> indexRes = rm.getResource(indexId);
        if (indexRes.isEmpty()) {
            return List.of();
        }

        List<GuideChapter> chapters = new ArrayList<>();
        try (InputStreamReader reader = new InputStreamReader(indexRes.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("chapters");
            if (arr == null) {
                return List.of();
            }
            for (JsonElement elem : arr) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                JsonObject obj = elem.getAsJsonObject();
                String id = obj.has("id") ? obj.get("id").getAsString() : "";
                String title = obj.has("title") ? obj.get("title").getAsString() : id;
                String file = obj.has("file") ? obj.get("file").getAsString() : "";
                if (file.isEmpty()) {
                    continue;
                }
                String markdown = readTextResource(rm, Identifier.fromNamespaceAndPath(
                        ShinobiMod.MOD_ID, "guide/" + locale + "/" + file));
                chapters.add(GuideMarkdownParser.parseChapter(id, title, file, markdown));
            }
        } catch (Exception e) {
            ShinobiMod.LOGGER.error("Failed to load Shinobi guide index for locale {}", locale, e);
        }
        return List.copyOf(chapters);
    }

    private static String readTextResource(ResourceManager rm, Identifier id) {
        Optional<Resource> res = rm.getResource(id);
        if (res.isEmpty()) {
            return "";
        }
        try (var stream = res.get().open()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ShinobiMod.LOGGER.error("Failed to read Shinobi guide chapter {}", id, e);
            return "";
        }
    }

    /**
     * Resolves a relative Markdown link (e.g. {@code 01-kurulum-ve-baslangic.md} or {@code ../README.md})
     * to a chapter index in {@code chapters}, or {@code -1} if not found.
     */
    public static int resolveChapterIndexByLink(List<GuideChapter> chapters, @Nullable String linkTarget) {
        if (chapters == null || chapters.isEmpty() || linkTarget == null || linkTarget.isBlank()) {
            return -1;
        }
        String clean = linkTarget.trim();
        int hash = clean.indexOf('#');
        if (hash >= 0) {
            clean = clean.substring(0, hash);
        }
        int lastSlash = clean.lastIndexOf('/');
        String fileName = lastSlash >= 0 ? clean.substring(lastSlash + 1) : clean;
        for (int i = 0; i < chapters.size(); i++) {
            GuideChapter ch = chapters.get(i);
            if (ch.fileName().equalsIgnoreCase(fileName) || ch.id().equalsIgnoreCase(fileName)) {
                return i;
            }
        }
        return -1;
    }
}
