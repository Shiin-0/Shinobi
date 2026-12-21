package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.item.weapons.TwinTantoItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TwinTantoTest {

    private static final Path ITEMS_DIR = Path.of("src/main/resources/assets/shinobi/items");
    private static final Path WEAPONS_MODEL_DIR = Path.of("src/main/resources/assets/shinobi/models/item/weapons");
    private static final Path WEAPON_ATTR_DIR = Path.of("src/main/resources/data/shinobi/weapon_attributes");

    @Test
    void comboCyclesAndResetsAfterWindow() {
        UUID id = UUID.randomUUID();
        long t0 = 10_000L;
        assertEquals(0, TwinTantoLifecycleHandler.nextComboStep(id, t0));
        assertEquals(1, TwinTantoLifecycleHandler.nextComboStep(id, t0 + 350L));
        assertEquals(2, TwinTantoLifecycleHandler.nextComboStep(id, t0 + 700L));
        assertEquals(0, TwinTantoLifecycleHandler.nextComboStep(id, t0 + 1000L));
        // After combo window expires, resets back to step 0
        assertEquals(0, TwinTantoLifecycleHandler.nextComboStep(id, t0 + 1000L + TwinTantoItem.COMBO_WINDOW_MS + 50L));
    }

    @Test
    void drawnStatsExceedSheathedStats() {
        assertTrue(TwinTantoItem.DRAWN_ATTACK_DAMAGE_BONUS > TwinTantoItem.SHEATHED_ATTACK_DAMAGE_BONUS);
        assertTrue(TwinTantoItem.DRAWN_ATTACK_SPEED_BONUS > TwinTantoItem.SHEATHED_ATTACK_SPEED_BONUS);
        assertEquals(6, TwinTantoItem.TOGGLE_COOLDOWN_TICKS);
    }

    @Test
    void conditionalClientItemDefinitionIsValid() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(ITEMS_DIR.resolve("twin_tanto.json"))).getAsJsonObject();
        JsonObject model = root.getAsJsonObject("model");
        assertEquals("minecraft:condition", model.get("type").getAsString());
        assertEquals("minecraft:has_component", model.get("property").getAsString());
        assertEquals("shinobi:twin_tanto_drawn", model.get("component").getAsString());
        assertTrue(model.has("on_true"));
        assertTrue(model.has("on_false"));

        JsonObject offRoot = JsonParser.parseString(Files.readString(ITEMS_DIR.resolve("twin_tanto_offhand.json"))).getAsJsonObject();
        assertEquals("minecraft:select", offRoot.getAsJsonObject("model").get("type").getAsString());
    }

    @Test
    void minimal3dModelsStayWithinBudgetAndUseItemsAtlas() throws IOException {
        for (String name : new String[]{
                "twin_tanto_sheathed_3d.json",
                "twin_tanto_drawn_3d.json",
                "twin_tanto_offhand_3d.json"
        }) {
            JsonObject json = JsonParser.parseString(Files.readString(WEAPONS_MODEL_DIR.resolve(name))).getAsJsonObject();
            JsonArray elements = json.getAsJsonArray("elements");
            assertNotNull(elements, name + " must have elements");
            assertTrue(elements.size() <= 8, name + " must stay <= 8 elements, got " + elements.size());

            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(textures.has("particle"), name + " must define particle texture");
            for (var entry : textures.entrySet()) {
                String tex = entry.getValue().getAsString();
                assertTrue(tex.startsWith("shinobi:item/"),
                        name + " texture must stay in minecraft:items atlas: " + tex);
            }

            JsonObject display = json.getAsJsonObject("display");
            for (String ctx : new String[]{"firstperson_righthand", "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand", "ground", "fixed"}) {
                assertTrue(display.has(ctx), name + " missing display context " + ctx);
            }

            for (JsonElement elem : elements) {
                JsonObject obj = elem.getAsJsonObject();
                JsonArray from = obj.getAsJsonArray("from");
                JsonArray to = obj.getAsJsonArray("to");
                for (int i = 0; i < 3; i++) {
                    assertTrue(from.get(i).getAsDouble() >= -16.0 && to.get(i).getAsDouble() <= 32.0,
                            name + " element out of bounds");
                }
            }
        }
    }

    @Test
    void betterCombatAttributesConfiguredForDualWield() throws IOException {
        for (String name : new String[]{"twin_tanto.json", "twin_tanto_offhand.json"}) {
            JsonObject json = JsonParser.parseString(Files.readString(WEAPON_ATTR_DIR.resolve(name))).getAsJsonObject();
            JsonObject attrs = json.getAsJsonObject("attributes");
            assertFalse(attrs.get("two_handed").getAsBoolean(), name + " must be one-handed for dual-wield");
            assertEquals("dagger", attrs.get("category").getAsString());
            assertTrue(attrs.get("attack_range").getAsDouble() >= 2.25);
        }
    }
}
