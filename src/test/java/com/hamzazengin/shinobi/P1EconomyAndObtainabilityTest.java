package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.hamzazengin.shinobi.item.IchirakuRamenItem;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorMaterial;
import com.hamzazengin.shinobi.loot.AddShinobiLootModifier;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Tests for P1 Phase 2 Economy, Armor Balance, Loot Coverage, and Recipe Obtainability.
 */
public class P1EconomyAndObtainabilityTest {

    private static final Path DATA_DIR = Paths.get("src/main/resources/data/shinobi");

    @BeforeAll
    static void bootstrapMinecraftRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("Verify IchirakuRamenItem heal, regen, chakra/stamina restore, and 10s cooldown constants")
    void testIchirakuRamenBalanceConstants() {
        Assertions.assertEquals(4.0F, IchirakuRamenItem.DIRECT_HEAL_AMOUNT, 0.001F);
        Assertions.assertEquals(200, IchirakuRamenItem.REGEN_DURATION_TICKS);
        Assertions.assertEquals(60.0f, IchirakuRamenItem.CHAKRA_RESTORE, 0.001f);
        Assertions.assertEquals(60.0f, IchirakuRamenItem.STAMINA_RESTORE, 0.001f);
        Assertions.assertEquals(200, IchirakuRamenItem.COOLDOWN_TICKS);
    }

    @Test
    @DisplayName("Verify HEADBAND and CHUNIN_MAT sit below Diamond tier while higher tiers remain intact")
    void testArmorMaterialProgression() {
        int diamondDurability = ArmorMaterials.DIAMOND.durability();
        float diamondToughness = ArmorMaterials.DIAMOND.toughness();
        Assertions.assertEquals(33, diamondDurability);
        Assertions.assertEquals(2.0F, diamondToughness, 0.001F);

        Assertions.assertEquals(15, ShinobiArmorMaterial.HEADBAND.durability());
        Assertions.assertEquals(0.5F, ShinobiArmorMaterial.HEADBAND.toughness(), 0.001F);
        Assertions.assertTrue(ShinobiArmorMaterial.HEADBAND.durability() < diamondDurability);
        Assertions.assertTrue(ShinobiArmorMaterial.HEADBAND.toughness() < diamondToughness);
        Assertions.assertEquals(2, ShinobiArmorMaterial.HEADBAND.defense().get(ArmorType.BOOTS));
        Assertions.assertEquals(4, ShinobiArmorMaterial.HEADBAND.defense().get(ArmorType.LEGGINGS));
        Assertions.assertEquals(5, ShinobiArmorMaterial.HEADBAND.defense().get(ArmorType.CHESTPLATE));
        Assertions.assertEquals(2, ShinobiArmorMaterial.HEADBAND.defense().get(ArmorType.HELMET));
        Assertions.assertEquals(4, ShinobiArmorMaterial.HEADBAND.defense().get(ArmorType.BODY));

        Assertions.assertEquals(22, ShinobiArmorMaterial.CHUNIN_MAT.durability());
        Assertions.assertEquals(1.0F, ShinobiArmorMaterial.CHUNIN_MAT.toughness(), 0.001F);
        Assertions.assertTrue(ShinobiArmorMaterial.CHUNIN_MAT.durability() < diamondDurability);
        Assertions.assertTrue(ShinobiArmorMaterial.CHUNIN_MAT.toughness() < diamondToughness);
        Assertions.assertEquals(2, ShinobiArmorMaterial.CHUNIN_MAT.defense().get(ArmorType.BOOTS));
        Assertions.assertEquals(5, ShinobiArmorMaterial.CHUNIN_MAT.defense().get(ArmorType.LEGGINGS));
        Assertions.assertEquals(6, ShinobiArmorMaterial.CHUNIN_MAT.defense().get(ArmorType.CHESTPLATE));
        Assertions.assertEquals(2, ShinobiArmorMaterial.CHUNIN_MAT.defense().get(ArmorType.HELMET));
        Assertions.assertEquals(5, ShinobiArmorMaterial.CHUNIN_MAT.defense().get(ArmorType.BODY));

        // Verify higher tiers remain intact
        Assertions.assertEquals(38, ShinobiArmorMaterial.ANBU_MAT.durability());
        Assertions.assertEquals(40, ShinobiArmorMaterial.JONIN_MAT.durability());
        Assertions.assertEquals(42, ShinobiArmorMaterial.AKATSUKI_MAT.durability());
        Assertions.assertEquals(42, ShinobiArmorMaterial.SAGE_MAT.durability());
        Assertions.assertEquals(44, ShinobiArmorMaterial.WARRING_STATES_MAT.durability());
    }

    @Test
    @DisplayName("Verify chest_scroll_chidori_stream.json and all 9 scroll GLMs decode cleanly")
    void testScrollLootModifiersIncludeChidoriStream() throws IOException {
        Path modifiersDir = DATA_DIR.resolve("loot_modifiers");
        Path chidoriStreamGlm = modifiersDir.resolve("chest_scroll_chidori_stream.json");
        Assertions.assertTrue(Files.isRegularFile(chidoriStreamGlm),
                "Missing chest_scroll_chidori_stream.json GLM");

        List<String> allScrollGlmItems = List.of(
                "chest_scroll_rasengan",
                "chest_scroll_chidori",
                "chest_scroll_shadow_clone",
                "chest_scroll_kirin",
                "chest_scroll_eight_gates",
                "chest_scroll_rasenshuriken",
                "chest_scroll_stone_spikes",
                "chest_scroll_water_dragon",
                "chest_scroll_chidori_stream"
        );

        for (String name : allScrollGlmItems) {
            Path glmPath = modifiersDir.resolve(name + ".json");
            Assertions.assertTrue(Files.isRegularFile(glmPath), "Missing scroll GLM: " + name);
            JsonObject modObj = JsonParser.parseString(Files.readString(glmPath)).getAsJsonObject();
            DataResult<AddShinobiLootModifier> res = AddShinobiLootModifier.CODEC.codec().parse(JsonOps.INSTANCE, modObj);
            Assertions.assertTrue(res.result().isPresent(),
                    "Failed to decode " + name + ": " + res.error().map(DataResult.Error::message).orElse(""));
        }

        JsonObject chidoriStreamObj = JsonParser.parseString(Files.readString(chidoriStreamGlm)).getAsJsonObject();
        Assertions.assertEquals("shinobi:scroll_chidori_stream", chidoriStreamObj.get("item").getAsString());
        Assertions.assertEquals("shinobi:add_naruto_loot", chidoriStreamObj.get("type").getAsString());
        Assertions.assertFalse(chidoriStreamObj.has("conditions"));

        // Verify all ultra-rare legendary weapon, armor, and scroll GLMs decode cleanly with <= 0.015 chance
        List<String> legendaryGlms = List.of(
                "chest_legendary_clan_rebirth_scroll",
                "chest_legendary_kusanagi_sword",
                "chest_legendary_samehada",
                "chest_legendary_kubikiribocho",
                "chest_legendary_gunbai_uchiwa",
                "chest_legendary_hiraishin_kunai",
                "chest_legendary_sage_cloak",
                "chest_legendary_akatsuki_cloak",
                "chest_legendary_warring_states_armor",
                "chest_legendary_warring_states_leggings",
                "chest_legendary_warring_states_boots"
        );
        for (String name : legendaryGlms) {
            Path glmPath = modifiersDir.resolve(name + ".json");
            Assertions.assertTrue(Files.isRegularFile(glmPath), "Missing legendary GLM: " + name);
            JsonObject modObj = JsonParser.parseString(Files.readString(glmPath)).getAsJsonObject();
            Assertions.assertTrue(modObj.get("chance").getAsFloat() <= 0.015F,
                    name + " must remain ultra-rare (<= 1.5%)");
            DataResult<AddShinobiLootModifier> res = AddShinobiLootModifier.CODEC.codec().parse(JsonOps.INSTANCE, modObj);
            Assertions.assertTrue(res.result().isPresent(),
                    "Failed to decode " + name + ": " + res.error().map(DataResult.Error::message).orElse(""));
        }

        // Verify village_house chest loot table exists and uses <= 50% random_chance
        Path villageHouseLoot = DATA_DIR.resolve("loot_table/chests/village_house.json");
        Assertions.assertTrue(Files.isRegularFile(villageHouseLoot), "Missing village_house.json chest loot table");
        JsonObject vhObj = JsonParser.parseString(Files.readString(villageHouseLoot)).getAsJsonObject();
        JsonObject vhPool = vhObj.getAsJsonArray("pools").get(0).getAsJsonObject();
        Assertions.assertTrue(vhPool.getAsJsonObject("condition").get("chance").getAsFloat() <= 0.50F,
                "village_house.json must have <= 50% spawn chance");
    }

    @Test
    @DisplayName("Verify all 4 regional Kage hat recipes and all 24 headbands are obtainable with zero recipe conflicts")
    void testKageHatAndHeadbandObtainabilityAndNoConflicts() throws IOException {
        Path recipeDir = DATA_DIR.resolve("recipe");
        Path advDir = DATA_DIR.resolve("advancement").resolve("recipes");

        List<String> kageHats = List.of(
                "kage_hat", "kazekage_hat", "mizukage_hat", "raikage_hat", "tsuchikage_hat"
        );
        for (String hat : kageHats) {
            assertValidRecipeAndAdvancement(recipeDir, advDir, hat, "shinobi:" + hat);
        }

        List<String> craftableHeadbands = List.of(
                "headband_blue",
                "headband_black",
                "headband_red",
                "headband_leaf_black",
                "headband_sound",
                "headband_waterfall",
                "headband_rain",
                "headband_grass",
                "headband_lava",
                "headband_leaf_scratched",
                "headband_leaf_black_scratched",
                "headband_rock_scratched",
                "headband_sand_scratched",
                "headband_sound_scratched",
                "headband_mist_scratched",
                "headband_waterfall_scratched",
                "headband_cloud_scratched",
                "headband_rain_scratched",
                "headband_grass_scratched"
        );
        for (String headband : craftableHeadbands) {
            assertValidRecipeAndAdvancement(recipeDir, advDir, headband, "shinobi:" + headband);
        }

        // Verify the 5 main village headbands are obtainable via their village chest loot tables
        Map<String, String> villageHeadbands = Map.of(
                "konoha_village.json", "shinobi:headband_leaf",
                "iwa_village.json", "shinobi:headband_rock",
                "suna_village.json", "shinobi:headband_sand",
                "kiri_village.json", "shinobi:headband_mist",
                "kumo_village.json", "shinobi:headband_cloud"
        );
        Path chestsDir = DATA_DIR.resolve("loot_table").resolve("chests");
        for (Map.Entry<String, String> entry : villageHeadbands.entrySet()) {
            Assertions.assertTrue(chestLootContainsItem(chestsDir.resolve(entry.getKey()), entry.getValue()),
                    entry.getKey() + " must contain " + entry.getValue());
        }

        // Verify zero shaped or shapeless recipe ingredient conflicts across ALL recipes
        Map<String, String> shapedSignatures = new HashMap<>();
        Map<String, String> shapelessSignatures = new HashMap<>();
        try (Stream<Path> walk = Files.list(recipeDir)) {
            for (Path recipeFile : walk.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                JsonObject root = JsonParser.parseString(Files.readString(recipeFile)).getAsJsonObject();
                String type = root.get("type").getAsString();
                String fileName = recipeFile.getFileName().toString();
                if ("minecraft:crafting_shaped".equals(type)) {
                    JsonObject key = root.getAsJsonObject("key");
                    StringBuilder sig = new StringBuilder();
                    for (JsonElement rowElem : root.getAsJsonArray("pattern")) {
                        String row = rowElem.getAsString();
                        for (int i = 0; i < row.length(); i++) {
                            char c = row.charAt(i);
                            sig.append(c == ' ' ? " " : key.get(String.valueOf(c)).toString()).append('|');
                        }
                        sig.append('/');
                    }
                    String prev = shapedSignatures.putIfAbsent(sig.toString(), fileName);
                    Assertions.assertNull(prev, "Shaped recipe conflict between " + prev + " and " + fileName);
                } else if ("minecraft:crafting_shapeless".equals(type)) {
                    List<String> ingredients = new ArrayList<>();
                    for (JsonElement ing : root.getAsJsonArray("ingredients")) {
                        ingredients.add(ing.toString());
                    }
                    ingredients.sort(String::compareTo);
                    String sig = String.join(",", ingredients);
                    String prev = shapelessSignatures.putIfAbsent(sig, fileName);
                    Assertions.assertNull(prev, "Shapeless recipe conflict between " + prev + " and " + fileName);
                }
            }
        }
    }

    @Test
    @DisplayName("Verify Konoha Village, Uchiha Shrine, and Valley of the End chests use 26.3 schema without removed legacy disc")
    void testStructureChestLootSchemaWithoutRemovedDisc() throws IOException {
        Path chestsDir = DATA_DIR.resolve("loot_table").resolve("chests");
        for (String chestFile : List.of("konoha_village.json", "uchiha_shrine.json", "valley_of_the_end.json")) {
            Path path = chestsDir.resolve(chestFile);
            Assertions.assertTrue(Files.isRegularFile(path), "Missing chest loot table: " + chestFile);
            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            JsonArray pools = root.getAsJsonArray("pools");
            Assertions.assertNotNull(pools, chestFile + " missing pools");
            for (JsonElement poolElem : pools) {
                JsonObject pool = poolElem.getAsJsonObject();
                Assertions.assertFalse(pool.has("conditions"), chestFile + " uses legacy conditions");
                for (JsonElement entryElem : pool.getAsJsonArray("entries")) {
                    JsonObject entry = entryElem.getAsJsonObject();
                    Assertions.assertFalse(entry.has("functions"), chestFile + " uses legacy functions");
                    Assertions.assertTrue(entry.has("name") && !entry.get("name").getAsString().isBlank(),
                            chestFile + " entry must declare a valid item name");
                }
            }
        }
    }

    private static void assertValidRecipeAndAdvancement(Path recipeDir, Path advDir, String name, String expectedResultId)
            throws IOException {
        Path recipePath = recipeDir.resolve(name + ".json");
        Assertions.assertTrue(Files.isRegularFile(recipePath), "Missing recipe: " + recipePath);
        JsonObject root = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
        JsonObject result = root.getAsJsonObject("result");
        Assertions.assertNotNull(result, name + " missing result");
        Assertions.assertEquals(expectedResultId, result.get("id").getAsString(), name + " unexpected result.id");

        Path advPath = advDir.resolve(name + ".json");
        Assertions.assertTrue(Files.isRegularFile(advPath), "Missing recipe advancement: " + advPath);
    }

    private static boolean chestLootContainsItem(Path chestLootPath, String itemId) throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(chestLootPath)).getAsJsonObject();
        for (JsonElement poolElem : root.getAsJsonArray("pools")) {
            for (JsonElement entryElem : poolElem.getAsJsonObject().getAsJsonArray("entries")) {
                if (itemId.equals(entryElem.getAsJsonObject().get("name").getAsString())) {
                    return true;
                }
            }
        }
        return false;
    }
}
