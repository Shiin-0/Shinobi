package com.hamzazengin.shinobi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phase 5 P1 localization and audio audit test:
 * - Exact key count and order parity across all 8 languages (including 8 new jutsu subtitles)
 * - Zero untranslated English prose under advancements/missions/gui/elements
 * - Every gameplay sound event in sounds.json has a localized subtitle
 * - Tooltip synchronization (Ichiraku Ramen, Medical Pouch, Kage Hat) and Turkish terminology consistency
 */
public class P1LocalizationAndAudioTest {

    private static final Path LANG_DIR = Paths.get("src/main/resources/assets/shinobi/lang");
    private static final Path SOUNDS_JSON = Paths.get("src/main/resources/assets/shinobi/sounds.json");

    private static final List<String> ALL_LANGS = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"
    );

    private static final List<String> NON_EN_LANGS = List.of(
            "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"
    );

    private static final List<String> NEW_SUBTITLE_KEYS = List.of(
            "shinobi.subtitle.kaiten_spin",
            "shinobi.subtitle.wood_emerge",
            "shinobi.subtitle.bone_shrapnel",
            "shinobi.subtitle.shinra_tensei",
            "shinobi.subtitle.byakugo_activate",
            "shinobi.subtitle.susanoo_armor",
            "shinobi.subtitle.summon_contract",
            "shinobi.subtitle.shadow_strangle"
    );

    private static final List<String> TRANSLATED_PREFIXES = List.of(
            "advancements.shinobi.",
            "naruto.mission.",
            "mission.shinobi.",
            "naruto.gui.",
            "naruto.element."
    );

    /**
     * Exact keys under TRANSLATED_PREFIXES whose canonical value is legitimately identical to English
     * in specific languages (shared loanwords, romaji, or identical native spelling).
     */
    private static final Map<String, Set<String>> ALLOWED_IDENTICAL_COGNATES = Map.of(
            "tr_tr", Set.of("naruto.gui.ninja_menu.jutsu_detail.element"),
            "de_de", Set.of(
                    "naruto.gui.ninja_menu.profile.clan_label",
                    "naruto.gui.ninja_menu.profile.chakra",
                    "naruto.element.wind",
                    "naruto.gui.ninja_menu.jutsu_detail.element",
                    "naruto.gui.ninja_menu.jutsu.dojutsu_key"
            ),
            "es_es", Set.of(
                    "naruto.gui.ninja_menu.profile.clan_label",
                    "naruto.gui.ninja_menu.profile.chakra",
                    "naruto.gui.ninja_menu.profile.stat_value",
                    "naruto.gui.ninja_menu.jutsu.dojutsu_key"
            ),
            "fr_fr", Set.of(
                    "naruto.gui.ninja_menu.profile.chakra",
                    "naruto.gui.ninja_menu.tab.missions",
                    "naruto.gui.ninja_menu.jutsu.dojutsu_key"
            ),
            "ja_jp", Set.of(),
            "pt_br", Set.of(
                    "naruto.gui.ninja_menu.profile.chakra",
                    "naruto.gui.ninja_menu.profile.stat_value",
                    "naruto.gui.ninja_menu.jutsu.dojutsu_key"
            ),
            "ru_ru", Set.of()
    );

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%(?:\\d+\\$)?[sd]");

    private static Map<String, String> loadLang(String lang) throws IOException {
        Path file = LANG_DIR.resolve(lang + ".json");
        Assertions.assertTrue(Files.isRegularFile(file), "Missing language file: " + file);
        JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            map.put(entry.getKey(), entry.getValue().getAsString());
        }
        return map;
    }

    @Test
    public void testExactKeyParityAndOrderAcrossAllEightLanguages() throws IOException {
        Map<String, String> en = loadLang("en_us");
        List<String> enKeys = new ArrayList<>(en.keySet());
        Assertions.assertEquals(1077, enKeys.size(), "Expected 1077 localization keys in en_us.json");

        for (String subtitleKey : NEW_SUBTITLE_KEYS) {
            Assertions.assertTrue(en.containsKey(subtitleKey), "Missing new subtitle in en_us.json: " + subtitleKey);
            Assertions.assertFalse(en.get(subtitleKey).isBlank(), "Blank subtitle in en_us.json: " + subtitleKey);
        }

        for (String lang : NON_EN_LANGS) {
            Map<String, String> target = loadLang(lang);
            List<String> targetKeys = new ArrayList<>(target.keySet());
            Assertions.assertEquals(enKeys, targetKeys,
                    lang + ".json must have exact same keys in exact same order as en_us.json");

            for (String key : enKeys) {
                List<String> expectedPlaceholders = extractPlaceholders(en.get(key));
                List<String> actualPlaceholders = extractPlaceholders(target.get(key));
                Assertions.assertEquals(expectedPlaceholders.stream().sorted().toList(),
                        actualPlaceholders.stream().sorted().toList(),
                        "Format placeholder mismatch for " + key + " in " + lang + ".json");
            }
        }
    }

    @Test
    public void testZeroUntranslatedEnglishStringsInTargetCategories() throws IOException {
        Map<String, String> en = loadLang("en_us");

        for (String lang : NON_EN_LANGS) {
            Map<String, String> target = loadLang(lang);
            Set<String> allowedCognates = ALLOWED_IDENTICAL_COGNATES.getOrDefault(lang, Set.of());
            List<String> untranslated = new ArrayList<>();

            for (Map.Entry<String, String> entry : en.entrySet()) {
                String key = entry.getKey();
                boolean matchesPrefix = TRANSLATED_PREFIXES.stream().anyMatch(key::startsWith);
                if (!matchesPrefix || allowedCognates.contains(key)) {
                    continue;
                }
                if (Objects.equals(entry.getValue(), target.get(key))) {
                    untranslated.add(key + " -> " + entry.getValue());
                }
            }

            Assertions.assertTrue(untranslated.isEmpty(),
                    "Found untranslated English strings in " + lang + ".json: " + untranslated);
        }
    }

    @Test
    public void testAllGameplaySoundsHaveLocalizedSubtitles() throws IOException {
        JsonObject sounds = JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8))
                .getAsJsonObject();

        Map<String, Map<String, String>> allLangs = new LinkedHashMap<>();
        for (String lang : ALL_LANGS) {
            allLangs.put(lang, loadLang(lang));
        }

        for (Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
            String eventName = entry.getKey();
            JsonObject soundObj = entry.getValue().getAsJsonObject();
            Assertions.assertTrue(soundObj.has("subtitle"),
                    "Gameplay sound event '" + eventName + "' in sounds.json must define a 'subtitle'");
            String subtitleKey = soundObj.get("subtitle").getAsString();
            Assertions.assertFalse(subtitleKey.isBlank(),
                    "Gameplay sound event '" + eventName + "' has a blank subtitle key");

            for (String lang : ALL_LANGS) {
                Assertions.assertTrue(allLangs.get(lang).containsKey(subtitleKey),
                        "Subtitle key '" + subtitleKey + "' for '" + eventName + "' missing in " + lang + ".json");
            }
        }
    }

    @Test
    public void testTooltipSyncAndTurkishTerminologyConsistency() throws IOException {
        Map<String, String> en = loadLang("en_us");
        Map<String, String> tr = loadLang("tr_tr");

        for (String lang : ALL_LANGS) {
            Map<String, String> data = loadLang(lang);
            String ramenDesc = data.get("item.shinobi.ichiraku_ramen.desc");
            Assertions.assertTrue(ramenDesc.contains("60") && ramenDesc.contains("10"),
                    "ichiraku_ramen.desc in " + lang + ".json must mention +60 Chakra/Stamina and 10s Regen I: " + ramenDesc);

            String kageDesc = data.get("item.shinobi.kage_hat.desc");
            Assertions.assertTrue(kageDesc.contains("15%") || kageDesc.contains("%15"),
                    "kage_hat.desc in " + lang + ".json must include +15% / +%15: " + kageDesc);
        }

        String enPouch = en.get("item.shinobi.medical_pouch.desc").toLowerCase(Locale.ROOT);
        for (String effect : List.of("poison", "wither", "slowness", "weakness", "blindness", "nausea", "darkness")) {
            Assertions.assertTrue(enPouch.contains(effect),
                    "en_us.json medical_pouch.desc must mention " + effect + ": " + enPouch);
        }

        String trPouch = tr.get("item.shinobi.medical_pouch.desc").toLowerCase(new Locale("tr", "TR"));
        for (String effect : List.of("zehir", "solma", "yavaşlık", "zayıflık", "körlük", "bulantı", "karanlığı")) {
            Assertions.assertTrue(trPouch.contains(effect),
                    "tr_tr.json medical_pouch.desc must mention " + effect + ": " + trPouch);
        }

        for (String vestKey : List.of(
                "item.shinobi.sand_jonin_vest.desc",
                "item.shinobi.mist_jonin_vest.desc",
                "item.shinobi.cloud_jonin_vest.desc",
                "item.shinobi.rock_jonin_vest.desc"
        )) {
            String desc = tr.get(vestKey);
            Assertions.assertTrue(desc.contains("Kondisyon"),
                    vestKey + " in tr_tr.json must use 'Kondisyon' for Stamina: " + desc);
            Assertions.assertFalse(desc.contains("Dayanıklılık"),
                    vestKey + " in tr_tr.json must not use 'Dayanıklılık' for Stamina: " + desc);
        }

        Assertions.assertTrue(tr.get("item.shinobi.kubikiribocho.desc").contains("Dayanıklılık"),
                "kubikiribocho.desc weapon durability in tr_tr.json should keep 'Dayanıklılık'");
        Assertions.assertTrue(tr.get("item.shinobi.tsuchikage_hat.desc").contains("Geri İtme Direnci"),
                "tsuchikage_hat.desc in tr_tr.json must use 'Geri İtme Direnci'");
        Assertions.assertFalse(tr.get("item.shinobi.tsuchikage_hat.desc").contains("Savrulma Direnci"),
                "tsuchikage_hat.desc in tr_tr.json must not use 'Savrulma Direnci'");
    }

    private static List<String> extractPlaceholders(String text) {
        List<String> list = new ArrayList<>();
        Matcher m = PLACEHOLDER_PATTERN.matcher(text);
        while (m.find()) {
            list.add(m.group());
        }
        return list;
    }
}
