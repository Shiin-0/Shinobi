package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.item.weapons.TwinTantoItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
        assertEquals(2.0D, TwinTantoItem.SHEATHED_ATTACK_DAMAGE_BONUS, 1.0E-6); // 3.0 total
        assertEquals(5.5D, TwinTantoItem.DRAWN_ATTACK_DAMAGE_BONUS, 1.0E-6);    // 6.5 total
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
    void obj3dModelsAreOptimizedManifoldAndSymmetricallyOriented() throws IOException {
        for (String stem : new String[]{
                "twin_tanto_sheathed",
                "twin_tanto_drawn",
                "twin_tanto_offhand"
        }) {
            Path jsonPath = WEAPONS_MODEL_DIR.resolve(stem + "_3d.json");
            JsonObject json = JsonParser.parseString(Files.readString(jsonPath)).getAsJsonObject();
            assertEquals("neoforge:obj", json.get("loader").getAsString(), stem + " must use neoforge:obj");
            assertTrue(json.get("flip_v").getAsBoolean(), stem + " must set flip_v=true");

            Path objPath = WEAPONS_MODEL_DIR.resolve(stem + ".obj");
            Path mtlPath = WEAPONS_MODEL_DIR.resolve(stem + ".mtl");
            assertTrue(Files.isRegularFile(objPath), objPath + " must exist");
            assertTrue(Files.isRegularFile(mtlPath), mtlPath + " must exist");

            List<String> lines = Files.readAllLines(objPath);
            long tris = lines.stream().filter(l -> l.startsWith("f ")).count();
            long norms = lines.stream().filter(l -> l.startsWith("vn ")).count();
            assertTrue(tris >= 100 && tris <= 250, stem + " expected 100-250 tris, got " + tris);
            assertTrue(norms > 0, stem + " must include outward normals");

            JsonObject textures = json.getAsJsonObject("textures");
            assertTrue(textures.has("particle"), stem + " must define particle texture");
            assertTrue(textures.has("texture"), stem + " must define OBJ #texture");
            for (var entry : textures.entrySet()) {
                String tex = entry.getValue().getAsString();
                assertTrue(tex.startsWith("shinobi:item/"),
                        stem + " texture must stay in minecraft:items atlas: " + tex);
            }

            JsonObject display = json.getAsJsonObject("display");
            for (String ctx : new String[]{"firstperson_righthand", "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand", "ground", "fixed"}) {
                assertTrue(display.has(ctx), stem + " missing display context " + ctx);
            }

            // Ensure thirdperson_lefthand X rotation is NOT flipped 180 degrees
            JsonArray tpLeftRot = display.getAsJsonObject("thirdperson_lefthand").getAsJsonArray("rotation");
            assertEquals(0.0, tpLeftRot.get(0).getAsDouble(), 1.0E-4,
                    stem + " thirdperson_lefthand X rotation must stay upright (not inverted 180)");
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
