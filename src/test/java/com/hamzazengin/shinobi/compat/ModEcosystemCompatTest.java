package com.hamzazengin.shinobi.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ModEcosystemCompatTest {

    private static final List<String> TAG_FILES = List.of(
            "src/main/resources/data/curios/tags/item/head.json",
            "src/main/resources/data/curios/tags/item/belt.json",
            "src/main/resources/data/accessories/tags/item/hat.json",
            "src/main/resources/data/accessories/tags/item/belt.json"
    );

    private Set<String> extractRegisteredItemIds() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/item/ShinobiItems.java"));
        Set<String> ids = new HashSet<>();
        Matcher direct = Pattern.compile("registerItem\\(\\s*\"([^\"]+)\"").matcher(source);
        while (direct.find()) {
            ids.add("shinobi:" + direct.group(1));
        }
        Matcher headband = Pattern.compile("createHeadband\\(\"([^\"]+)\"").matcher(source);
        while (headband.find()) {
            ids.add("shinobi:" + headband.group(1));
        }
        Matcher anbu = Pattern.compile("createAnbuMask\\(\"([^\"]+)\"").matcher(source);
        while (anbu.find()) {
            ids.add("shinobi:" + anbu.group(1));
        }
        Matcher armor = Pattern.compile("registerArmor\\(\\s*\"([^\"]+)\"").matcher(source);
        while (armor.find()) {
            ids.add("shinobi:" + armor.group(1));
        }
        return ids;
    }

    @Test
    void compatTagsAreValidNonReplacingAndReferenceRealItems() throws IOException {
        Set<String> registered = extractRegisteredItemIds();
        assertTrue(registered.contains("shinobi:headband_leaf"));
        assertTrue(registered.contains("shinobi:red_anbu_mask"));
        assertTrue(registered.contains("shinobi:medical_pouch"));

        for (String rel : TAG_FILES) {
            Path path = Path.of(rel);
            assertTrue(Files.exists(path), "Missing compat tag file: " + rel);
            JsonObject obj = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            assertFalse(obj.get("replace").getAsBoolean(), rel + " must use replace=false");
            JsonArray values = obj.getAsJsonArray("values");
            assertTrue(values.size() > 0, rel + " must not be empty");
            for (JsonElement el : values) {
                String id = el.getAsString();
                assertTrue(registered.contains(id), rel + " references unknown item id: " + id);
            }
        }
    }

    @Test
    void shinobiCompatSafeInHeadlessEnvironment() {
        assertFalse(ShinobiCompat.isJadeLoaded());
        assertFalse(ShinobiCompat.isWthitLoaded());
        assertFalse(ShinobiCompat.hasExternalTargetHud());
        assertTrue(ShinobiCompat.shouldShowBuiltInTargetHud(true, true, false));
        assertFalse(ShinobiCompat.shouldShowBuiltInTargetHud(true, true, true));
        assertTrue(ShinobiCompat.shouldShowBuiltInTargetHud(true, false, true));
        assertFalse(ShinobiCompat.shouldShowBuiltInTargetHud(false, false, false));
    }
}
