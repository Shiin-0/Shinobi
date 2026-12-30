package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verifies P2 item icons (64x64 RGBA), MC 26.3 client item/model JSONs,
 * shapeless recipes & recipe advancements, and 8-language localization parity
 * and non-English translations for all 25 new P2 keys.
 */
public class P2AssetsAndLocalizationTest {

    private static final Path ASSETS_DIR = Paths.get("src/main/resources/assets/shinobi");
    private static final Path DATA_DIR = Paths.get("src/main/resources/data/shinobi");
    private static final Path LANG_DIR = ASSETS_DIR.resolve("lang");

    private static final List<String> ALL_LANGS = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"
    );

    private static final List<String> NON_EN_LANGS = List.of(
            "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"
    );

    private static final List<String> P2_KEYS = List.of(
            "item.shinobi.chakra_paper",
            "item.shinobi.chakra_paper.desc",
            "naruto.chakra_nature.discovered",
            "naruto.chakra_nature.already_known",
            "naruto.chakra_nature.unknown",
            "naruto.gui.ninja_menu.profile.chakra_nature",
            "naruto.chakra_nature.reaction.fire",
            "naruto.chakra_nature.reaction.wind",
            "naruto.chakra_nature.reaction.lightning",
            "naruto.chakra_nature.reaction.earth",
            "naruto.chakra_nature.reaction.water",
            "shinobi:rinnegan",
            "jutsu.rinnegan.requires_awakening",
            "jutsu.shinra_tensei.requires_rinnegan",
            "jutsu.rinnegan.preta_absorb",
            "jutsu.sharingan.dodge",
            "naruto.mission.on_cooldown",
            "item.shinobi.bingo_book",
            "item.shinobi.bingo_book.desc",
            "naruto.gui.bingo_book.title",
            "naruto.gui.bingo_book.nearby_header",
            "naruto.gui.bingo_book.no_nearby",
            "naruto.gui.bingo_book.catalog_header",
            "naruto.gui.bingo_book.target_line",
            "naruto.gui.bingo_book.bounty_info"
    );

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%(?:\\d+\\$)?[sd]");

    @Test
    public void testP2ItemIconsAre64x64RgbaAnd263ModelsValid() throws IOException {
        assertItemAssetChain("chakra_paper", "item/weapons/chakra_paper");
        assertItemAssetChain("bingo_book", "item/scrolls/bingo_book");
    }

    private void assertItemAssetChain(String itemId, String expectedTexturePath) throws IOException {
        Path clientItemPath = ASSETS_DIR.resolve("items").resolve(itemId + ".json");
        Path modelPath = ASSETS_DIR.resolve("models/item").resolve(itemId + ".json");
        Path texturePath = ASSETS_DIR.resolve("textures").resolve(expectedTexturePath + ".png");

        Assertions.assertTrue(Files.isRegularFile(clientItemPath), "Missing client item JSON: " + clientItemPath);
        Assertions.assertTrue(Files.isRegularFile(modelPath), "Missing item model JSON: " + modelPath);
        Assertions.assertTrue(Files.isRegularFile(texturePath), "Missing 64x64 texture PNG: " + texturePath);

        JsonObject clientRoot = JsonParser.parseString(Files.readString(clientItemPath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject modelObj = clientRoot.getAsJsonObject("model");
        Assertions.assertNotNull(modelObj, clientItemPath + " missing 'model'");
        Assertions.assertEquals("minecraft:model", modelObj.get("type").getAsString());
        Assertions.assertEquals("shinobi:item/" + itemId, modelObj.get("model").getAsString());

        JsonObject modelJson = JsonParser.parseString(Files.readString(modelPath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        Assertions.assertEquals("minecraft:item/generated", modelJson.get("parent").getAsString());
        JsonObject textures = modelJson.getAsJsonObject("textures");
        Assertions.assertNotNull(textures, modelPath + " missing 'textures'");
        Assertions.assertEquals("shinobi:" + expectedTexturePath, textures.get("layer0").getAsString());

        BufferedImage img = ImageIO.read(texturePath.toFile());
        Assertions.assertNotNull(img, "Could not decode PNG: " + texturePath);
        Assertions.assertEquals(64, img.getWidth(), texturePath + " width must be 64");
        Assertions.assertEquals(64, img.getHeight(), texturePath + " height must be 64");
        Assertions.assertTrue(img.getColorModel().hasAlpha(), texturePath + " must be RGBA with alpha channel");
    }

    @Test
    public void testP2RecipesAndRecipeAdvancements() throws IOException {
        assertShapelessRecipe(
                "chakra_paper",
                List.of("minecraft:paper", "shinobi:chakra_metal"),
                "shinobi:chakra_paper",
                2
        );
        assertShapelessRecipe(
                "bingo_book",
                List.of("minecraft:book", "minecraft:ink_sac", "shinobi:chakra_metal"),
                "shinobi:bingo_book",
                1
        );

        assertRecipeAdvancement("chakra_paper", "shinobi:chakra_metal");
        assertRecipeAdvancement("bingo_book", "shinobi:chakra_metal");
    }

    private void assertShapelessRecipe(String recipeId, List<String> expectedIngredients, String resultId, int count)
            throws IOException {
        Path recipePath = DATA_DIR.resolve("recipe").resolve(recipeId + ".json");
        Assertions.assertTrue(Files.isRegularFile(recipePath), "Missing recipe JSON: " + recipePath);

        JsonObject root = JsonParser.parseString(Files.readString(recipePath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        Assertions.assertEquals("minecraft:crafting_shapeless", root.get("type").getAsString());

        JsonArray ingredientsArr = root.getAsJsonArray("ingredients");
        Assertions.assertNotNull(ingredientsArr, recipePath + " missing 'ingredients'");
        List<String> actualIngredients = new ArrayList<>();
        for (JsonElement elem : ingredientsArr) {
            actualIngredients.add(elem.getAsString());
        }
        Assertions.assertEquals(expectedIngredients, actualIngredients,
                "Unexpected ingredients in " + recipePath);

        JsonObject result = root.getAsJsonObject("result");
        Assertions.assertNotNull(result, recipePath + " missing 'result'");
        Assertions.assertEquals(resultId, result.get("id").getAsString());
        Assertions.assertEquals(count, result.get("count").getAsInt());
    }

    private void assertRecipeAdvancement(String recipeId, String expectedIngredient) throws IOException {
        Path advPath = DATA_DIR.resolve("advancement/recipes").resolve(recipeId + ".json");
        Assertions.assertTrue(Files.isRegularFile(advPath), "Missing recipe advancement JSON: " + advPath);

        JsonObject root = JsonParser.parseString(Files.readString(advPath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        Assertions.assertEquals("minecraft:recipes/root", root.get("parent").getAsString());

        JsonObject criteria = root.getAsJsonObject("criteria");
        Assertions.assertNotNull(criteria, advPath + " missing 'criteria'");

        JsonObject hasTheRecipe = criteria.getAsJsonObject("has_the_recipe");
        Assertions.assertNotNull(hasTheRecipe, advPath + " missing 'has_the_recipe'");
        Assertions.assertEquals("minecraft:recipe_unlocked", hasTheRecipe.get("trigger").getAsString());
        Assertions.assertEquals("shinobi:" + recipeId,
                hasTheRecipe.getAsJsonObject("conditions").get("recipes").getAsString());

        JsonObject hasIngredient = criteria.getAsJsonObject("has_ingredient");
        Assertions.assertNotNull(hasIngredient, advPath + " missing 'has_ingredient'");
        Assertions.assertEquals("minecraft:inventory_changed", hasIngredient.get("trigger").getAsString());
        JsonArray items = hasIngredient.getAsJsonObject("conditions").getAsJsonArray("items");
        Assertions.assertFalse(items.isEmpty(), advPath + " has_ingredient items must not be empty");
        Assertions.assertEquals(expectedIngredient, items.get(0).getAsJsonObject().get("items").getAsString());

        JsonArray rewardsRecipes = root.getAsJsonObject("rewards").getAsJsonArray("recipes");
        Assertions.assertEquals(1, rewardsRecipes.size());
        Assertions.assertEquals("shinobi:" + recipeId, rewardsRecipes.get(0).getAsString());
    }

    @Test
    public void testP2LocalizationParityAndNonEnglishTranslations() throws IOException {
        Assertions.assertEquals(25, P2_KEYS.size(), "Expected exactly 25 P2 localization keys");

        Map<String, String> en = loadLang("en_us");
        List<String> enKeys = new ArrayList<>(en.keySet());
        Assertions.assertEquals(1304, enKeys.size(), "Expected 1304 total keys in en_us.json");

        for (String key : P2_KEYS) {
            Assertions.assertTrue(en.containsKey(key), "Missing P2 key in en_us.json: " + key);
            Assertions.assertFalse(en.get(key).isBlank(), "Blank P2 value in en_us.json: " + key);
        }

        // Verify P2 keys appear in identical order across all 8 files
        List<String> enP2Order = enKeys.stream().filter(P2_KEYS::contains).toList();
        Assertions.assertEquals(P2_KEYS, enP2Order, "P2 keys in en_us.json must match exact expected order");

        for (String lang : ALL_LANGS) {
            Map<String, String> data = loadLang(lang);
            Assertions.assertEquals("Rinnegan", data.get("shinobi:rinnegan"),
                    "shinobi:rinnegan must be canonical 'Rinnegan' in " + lang + ".json");
        }

        for (String lang : NON_EN_LANGS) {
            Map<String, String> target = loadLang(lang);
            List<String> targetKeys = new ArrayList<>(target.keySet());
            Assertions.assertEquals(enKeys, targetKeys,
                    lang + ".json must have exact same keys in exact same order as en_us.json");

            List<String> untranslated = new ArrayList<>();
            for (String key : P2_KEYS) {
                String enVal = en.get(key);
                String targetVal = target.get(key);
                Assertions.assertNotNull(targetVal, "Missing " + key + " in " + lang + ".json");
                Assertions.assertFalse(targetVal.isBlank(), "Blank " + key + " in " + lang + ".json");

                List<String> expectedPlaceholders = extractPlaceholders(enVal);
                List<String> actualPlaceholders = extractPlaceholders(targetVal);
                Assertions.assertEquals(expectedPlaceholders.stream().sorted().toList(),
                        actualPlaceholders.stream().sorted().toList(),
                        "Placeholder mismatch for " + key + " in " + lang + ".json");

                if (!"shinobi:rinnegan".equals(key) && Objects.equals(enVal, targetVal)) {
                    untranslated.add(key + " -> " + targetVal);
                }
            }

            Assertions.assertTrue(untranslated.isEmpty(),
                    "Found untranslated English P2 strings in " + lang + ".json: " + untranslated);
        }
    }

    @Test
    public void testFormatStringsAcrossAllEightLangs() throws IOException {
        Pattern cooldownWithUnit = Pattern.compile("%s\\s*[^\\s.!?]+");
        for (String lang : ALL_LANGS) {
            Map<String, String> data = loadLang(lang);

            String targetLine = data.get("naruto.gui.bingo_book.target_line");
            Assertions.assertNotNull(targetLine, "Missing target_line in " + lang);
            for (int idx = 1; idx <= 5; idx++) {
                Assertions.assertTrue(targetLine.contains("%" + idx + "$s"),
                        "target_line missing %" + idx + "$s in " + lang + ".json: " + targetLine);
            }
            String formattedTarget = Assertions.assertDoesNotThrow(
                    () -> String.format(targetLine, "S-Rank", "Homura", "Fire (Katon)", 120, "NE"),
                    "target_line failed String.format in " + lang + ".json");
            Assertions.assertTrue(formattedTarget.contains("NE"),
                    "Formatted target_line must include compass direction in " + lang + ".json");

            String bountyInfo = data.get("naruto.gui.bingo_book.bounty_info");
            Assertions.assertNotNull(bountyInfo, "Missing bounty_info in " + lang);
            Assertions.assertTrue(bountyInfo.contains("%1$s") && bountyInfo.contains("%2$s")
                            && bountyInfo.contains("%3$s%%") && bountyInfo.contains("%4$s"),
                    "bounty_info must use %1$s, %2$s, %3$s%%, %4$s in " + lang + ".json: " + bountyInfo);
            String formattedBounty = Assertions.assertDoesNotThrow(
                    () -> String.format(bountyInfo, 4, 7, 50, 75),
                    "bounty_info failed String.format in " + lang + ".json");
            Assertions.assertTrue(formattedBounty.contains("50%"),
                    "Formatted bounty_info must render 50% in " + lang + ".json");

            String cooldown = data.get("naruto.mission.on_cooldown");
            Assertions.assertNotNull(cooldown, "Missing naruto.mission.on_cooldown in " + lang);
            Assertions.assertTrue(cooldownWithUnit.matcher(cooldown).find(),
                    "naruto.mission.on_cooldown must include a seconds unit after %s in " + lang + ".json: " + cooldown);
            Assertions.assertDoesNotThrow(() -> String.format(cooldown, 45L),
                    "naruto.mission.on_cooldown failed String.format in " + lang + ".json");

            String bingoDesc = data.get("item.shinobi.bingo_book.desc");
            Assertions.assertNotNull(bingoDesc, "Missing item.shinobi.bingo_book.desc in " + lang);
            Assertions.assertFalse(bingoDesc.contains("Akatsuki") || bingoDesc.contains("Акацуки") || bingoDesc.contains("暁"),
                    "bingo_book.desc must not falsely claim live Akatsuki tracking in " + lang + ".json");
        }
    }

    @Test
    public void testAllJutsuTranslationKeysExistInAllLanguages() throws IOException {
        Path abilitiesFile = Paths.get("src/main/java/com/hamzazengin/shinobi/abilities/ShinobiAbilities.java");
        String src = Files.readString(abilitiesFile, StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("register\\(\"([a-z0-9_]+)\"").matcher(src);
        List<String> abilityPaths = new ArrayList<>();
        while (m.find()) {
            abilityPaths.add(m.group(1));
        }
        Assertions.assertEquals(53, abilityPaths.size(), "Expected 53 registered abilities in ShinobiAbilities");

        List<String> allLangs = new ArrayList<>();
        allLangs.add("en_us");
        allLangs.addAll(NON_EN_LANGS);
        for (String lang : allLangs) {
            Map<String, String> data = loadLang(lang);
            for (String path : abilityPaths) {
                String key = "jutsu.shinobi." + path;
                String val = data.get(key);
                Assertions.assertNotNull(val, "Missing jutsu translation key " + key + " in " + lang + ".json");
                Assertions.assertFalse(val.isBlank(), "Blank jutsu translation key " + key + " in " + lang + ".json");
            }
        }
    }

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

    private static List<String> extractPlaceholders(String text) {
        List<String> list = new ArrayList<>();
        Matcher m = PLACEHOLDER_PATTERN.matcher(text);
        while (m.find()) {
            list.add(m.group());
        }
        return list;
    }
}
