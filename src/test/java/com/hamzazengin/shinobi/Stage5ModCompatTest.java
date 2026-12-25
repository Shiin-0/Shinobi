package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge;
import com.hamzazengin.shinobi.item.NarutoItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Stage 5 external mod compatibility:
 * zero-crash optional bridges, category-level anti-stacking, Curios/Accessories tag integrity,
 * and JEI plugin isolation + 8-language info keys.
 */
class Stage5ModCompatTest {

    private static final List<String> KAGE_HATS = List.of(
            "shinobi:kage_hat",
            "shinobi:kazekage_hat",
            "shinobi:mizukage_hat",
            "shinobi:raikage_hat",
            "shinobi:tsuchikage_hat"
    );

    private static final List<String> BELT_ITEMS = List.of(
            "shinobi:medical_pouch",
            "shinobi:sealed_ammo_scroll",
            "shinobi:bingo_book",
            "shinobi:shinobi_tracker_scroll"
    );

    private static final List<String> JEI_INFO_KEYS = List.of(
            "jei.shinobi.info.jutsu_scrolls",
            "jei.shinobi.info.chakra_paper",
            "jei.shinobi.info.summoning_contract_scroll",
            "jei.shinobi.info.clan_rebirth_scroll",
            "jei.shinobi.info.twin_tanto",
            "jei.shinobi.info.sealed_ammo_scroll",
            "jei.shinobi.info.kage_hats",
            "jei.shinobi.info.boss_drops"
    );

    private static final List<String> LOCALES = List.of(
            "en_us.json", "tr_tr.json", "de_de.json", "es_es.json",
            "fr_fr.json", "ja_jp.json", "pt_br.json", "ru_ru.json"
    );

    @Test
    @DisplayName("Optional compat bridges return safe defaults without throwing when mods are absent")
    void bridgesFailSafeWhenUnloaded() {
        assertFalse(ShinobiCompat.isCuriosLoaded());
        assertFalse(ShinobiCompat.isAccessoriesLoaded());
        assertFalse(ShinobiCompat.isJeiLoaded());
        assertFalse(ShinobiCompat.isEmiLoaded());

        assertTrue(ShinobiEquipmentBridge.getExtraAccessoryStacks(null).isEmpty());
        assertEquals(Items.AIR, ShinobiEquipmentBridge.resolvePrimaryKageHat(null));
        assertFalse(ShinobiEquipmentBridge.hasKageHat(null));
        assertEquals(0.0F, ShinobiEquipmentBridge.computeAccessoryStaminaRegenBonus(null), 1.0E-5F);
        assertEquals(0.0F, ShinobiEquipmentBridge.computeAccessoryChakraRegenBonus(null), 1.0E-5F);
        assertFalse(ShinobiEquipmentBridge.shouldHideNameplate(null));
    }

    @Test
    @DisplayName("Anti-stacking enforces single Kage hat, max head bonus, and extra-slot nameplate hiding")
    void antiStackingAndNameplateRules() {
        Item vanillaKage = NarutoItems.KAGE_HAT.get();
        Item extraRaikage = NarutoItems.RAIKAGE_HAT.get();
        Item plainHead = Items.IRON_HELMET;

        assertEquals(vanillaKage,
                ShinobiEquipmentBridge.selectPrimaryKageHat(vanillaKage, List.of(extraRaikage)));
        assertEquals(extraRaikage,
                ShinobiEquipmentBridge.selectPrimaryKageHat(plainHead, List.of(extraRaikage)));
        assertEquals(Items.AIR,
                ShinobiEquipmentBridge.selectPrimaryKageHat(plainHead, List.of(Items.LEATHER_HELMET)));

        // Category max rule prevents 2x stacking across vanilla HEAD + Curios/Accessories head slots
        assertEquals(0.15F,
                ShinobiEquipmentBridge.computeCappedHeadBonus(0.10F, List.of(0.15F, 0.08F)), 1.0E-5F);
        assertEquals(0.12F,
                ShinobiEquipmentBridge.computeCappedHeadBonus(0.12F, List.of(0.12F)), 1.0E-5F);
        assertEquals(0.09F,
                ShinobiEquipmentBridge.computeCappedHeadBonus(0.0F, List.of(0.09F)), 1.0E-5F);

        Item mask = NarutoItems.RED_ANBU_MASK.get();
        assertTrue(ShinobiEquipmentBridge.anyHidesNameplate(mask, List.of(), item -> item == mask));
        assertTrue(ShinobiEquipmentBridge.anyHidesNameplate(plainHead, List.of(mask), item -> item == mask));
        assertFalse(ShinobiEquipmentBridge.anyHidesNameplate(plainHead, List.of(Items.STICK), item -> item == mask));
    }

    @Test
    @DisplayName("Curios and Accessories tags reference valid NarutoItems and cover Kage hats, masks, headbands, and belts")
    void curiosAndAccessoriesTagsAreCompleteAndValid() throws IOException {
        String itemsSource = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/item/NarutoItems.java"), StandardCharsets.UTF_8);

        Set<String> curiosHead = readTagValues(Path.of("src/main/resources/data/curios/tags/item/head.json"));
        Set<String> accessoriesHat = readTagValues(Path.of("src/main/resources/data/accessories/tags/item/hat.json"));
        Set<String> curiosBelt = readTagValues(Path.of("src/main/resources/data/curios/tags/item/belt.json"));
        Set<String> accessoriesBelt = readTagValues(Path.of("src/main/resources/data/accessories/tags/item/belt.json"));

        assertEquals(curiosHead, accessoriesHat, "Curios head.json and Accessories hat.json must stay in parity");
        assertEquals(curiosBelt, accessoriesBelt, "Curios belt.json and Accessories belt.json must stay in parity");

        assertTrue(curiosHead.containsAll(KAGE_HATS), "All 5 Kage hats must be present in head/hat tags");
        assertTrue(curiosBelt.containsAll(BELT_ITEMS), "All 4 belt items must be present in belt tags");
        assertEquals(34, curiosHead.size(), "Expected 5 Kage hats + 5 ANBU masks + 24 headbands = 34 items");

        for (String id : curiosHead) {
            String path = id.substring(id.indexOf(':') + 1);
            assertTrue(itemsSource.contains("\"" + path + "\""),
                    "Tag entry missing from NarutoItems: " + id);
        }
        for (String id : curiosBelt) {
            String path = id.substring(id.indexOf(':') + 1);
            assertTrue(itemsSource.contains("\"" + path + "\""),
                    "Tag entry missing from NarutoItems: " + id);
        }
    }

    @Test
    @DisplayName("JEI plugin is strictly isolated and all 8 info keys exist in all 8 locales")
    void jeiPluginIsolationAndLangParity() throws IOException {
        Path mainJava = Path.of("src/main/java");
        try (Stream<Path> files = Files.walk(mainJava)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (file.toString().contains("compat/jei/") || file.toString().contains("compat\\jei\\")) {
                    continue;
                }
                String src = Files.readString(file, StandardCharsets.UTF_8);
                assertFalse(src.contains("mezz.jei"),
                        "Non-JEI class must never import mezz.jei API: " + file);
                assertFalse(src.contains("ShinobiJeiPlugin"),
                        "Core classes must never reference ShinobiJeiPlugin directly: " + file);
            }
        }

        Path langDir = Path.of("src/main/resources/assets/shinobi/lang");
        for (String locale : LOCALES) {
            JsonObject json = JsonParser.parseString(Files.readString(langDir.resolve(locale), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            for (String key : JEI_INFO_KEYS) {
                assertTrue(json.has(key) && !json.get(key).getAsString().isBlank(),
                        "Missing or empty JEI key '" + key + "' in " + locale);
            }
        }
    }

    private static Set<String> readTagValues(Path tagPath) throws IOException {
        JsonObject obj = JsonParser.parseString(Files.readString(tagPath, StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonArray values = obj.getAsJsonArray("values");
        Set<String> result = new HashSet<>();
        for (JsonElement elem : values) {
            result.add(elem.getAsString());
        }
        return result;
    }
}
