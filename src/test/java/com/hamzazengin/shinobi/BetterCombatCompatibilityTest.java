package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies data-driven Better Combat {@code weapon_attributes} compatibility files
 * for all 10 melee-capable Shinobi weapons and ensures pure throwables are excluded.
 */
public class BetterCombatCompatibilityTest {

    private static final Path ATTR_DIR = Path.of("src/main/resources/data/shinobi/weapon_attributes");

    private static final Map<String, String> EXPECTED_PARENTS = Map.of(
            "kubikiribocho", "bettercombat:claymore",
            "samehada", "bettercombat:claymore",
            "gunbai_uchiwa", "bettercombat:glaive",
            "kusanagi_sword", "bettercombat:sword",
            "bone_sword", "bettercombat:sword",
            "anbu_tanto", "bettercombat:dagger",
            "kunai", "bettercombat:dagger",
            "explosive_kunai", "bettercombat:dagger",
            "hiraishin_kunai", "bettercombat:dagger",
            "senbon", "bettercombat:dagger"
    );

    private static final Map<String, Double> EXPECTED_RANGES = Map.of(
            "kubikiribocho", 3.75D,
            "samehada", 3.5D,
            "gunbai_uchiwa", 3.5D,
            "kusanagi_sword", 3.25D,
            "bone_sword", 2.75D,
            "anbu_tanto", 2.25D,
            "kunai", 2.25D,
            "explosive_kunai", 2.25D,
            "hiraishin_kunai", 2.25D,
            "senbon", 2.0D
    );

    private static final List<String> EXCLUDED_THROWABLES = List.of(
            "shuriken",
            "fuma_shuriken",
            "smoke_bomb",
            "flash_bomb"
    );

    @Test
    @DisplayName("All 10 melee-capable Shinobi weapons define valid Better Combat weapon_attributes")
    void testAllMeleeWeaponsHaveValidWeaponAttributes() throws IOException {
        assertTrue(Files.isDirectory(ATTR_DIR), "Missing weapon_attributes directory");

        String narutoItemsSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/item/ShinobiItems.java"));

        for (Map.Entry<String, String> entry : EXPECTED_PARENTS.entrySet()) {
            String itemId = entry.getKey();
            String expectedParent = entry.getValue();
            double expectedRange = EXPECTED_RANGES.get(itemId);

            assertTrue(narutoItemsSrc.contains("\"" + itemId + "\""),
                    "weapon_attributes itemId must be registered in ShinobiItems: " + itemId);

            Path jsonPath = ATTR_DIR.resolve(itemId + ".json");
            assertTrue(Files.isRegularFile(jsonPath), "Missing Better Combat attributes JSON: " + jsonPath);

            JsonObject obj = JsonParser.parseString(Files.readString(jsonPath)).getAsJsonObject();
            assertEquals(expectedParent, obj.get("parent").getAsString(),
                    "Unexpected Better Combat parent preset for " + itemId);
            assertTrue(obj.has("attributes") && obj.get("attributes").isJsonObject(),
                    "Missing attributes object for " + itemId);
            double actualRange = obj.getAsJsonObject("attributes").get("attack_range").getAsDouble();
            assertEquals(expectedRange, actualRange, 1.0E-4D,
                    "Unexpected attack_range for " + itemId);
        }

        for (String excluded : EXCLUDED_THROWABLES) {
            assertFalse(Files.exists(ATTR_DIR.resolve(excluded + ".json")),
                    "Pure throwable must not have melee weapon_attributes: " + excluded);
        }
    }
}
