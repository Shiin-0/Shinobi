package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Audit test ensuring that 3D weapons use Minecraft 26.3 Client Item definitions
 * (minecraft:select with minecraft:display_context) pointing to existing 3D and GUI models,
 * that the 3D models define first-person hand perspectives, and that no legacy
 * neoforge:separate_transforms loaders remain in models/item.
 */
public class ItemModelTransformsTest {

    private static final Path ITEMS_DIR = Paths.get("src/main/resources/assets/shinobi/items");
    private static final Path MODELS_ITEM_DIR = Paths.get("src/main/resources/assets/shinobi/models/item");

    private Path resolveModelPath(String modelId) {
        if (modelId == null) return null;
        if (modelId.startsWith("shinobi:")) {
            String path = modelId.substring("shinobi:".length());
            if (path.startsWith("item/")) {
                path = path.substring("item/".length());
            }
            return MODELS_ITEM_DIR.resolve(path + ".json");
        }
        return null;
    }

    @Test
    public void testClientItemModelsIntegrity() throws IOException {
        List<String> errors = new ArrayList<>();
        int selectDisplayContextCount = 0;

        Assertions.assertTrue(Files.isDirectory(ITEMS_DIR),
                "Client items directory must exist: " + ITEMS_DIR);

        try (Stream<Path> stream = Files.walk(ITEMS_DIR, 1)) {
            List<Path> files = stream.filter(p -> p.toString().endsWith(".json")).toList();
            for (Path path : files) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    JsonObject modelObj = json.getAsJsonObject("model");
                    if (modelObj == null) {
                        errors.add(path.getFileName() + ": Missing 'model' object!");
                        continue;
                    }
                    String type = modelObj.has("type") ? modelObj.get("type").getAsString() : "";
                    String property = modelObj.has("property") ? modelObj.get("property").getAsString() : "";
                    if ("minecraft:select".equals(type) && "minecraft:display_context".equals(property)) {
                        selectDisplayContextCount++;

                        // Validate fallback (3D model)
                        JsonObject fallback = modelObj.getAsJsonObject("fallback");
                        if (fallback == null || !fallback.has("model")) {
                            errors.add(path.getFileName() + ": Missing 'fallback.model'!");
                        } else {
                            String fallbackModel = fallback.get("model").getAsString();
                            Path fallbackPath = resolveModelPath(fallbackModel);
                            if (fallbackPath == null || !Files.exists(fallbackPath)) {
                                errors.add(path.getFileName() + ": Fallback 3D model '" + fallbackModel + "' does not resolve to an existing file!");
                            } else {
                                try (Reader baseReader = Files.newBufferedReader(fallbackPath)) {
                                    JsonObject baseJson = JsonParser.parseReader(baseReader).getAsJsonObject();
                                    if (!baseJson.has("display") || !baseJson.getAsJsonObject("display").has("firstperson_righthand")) {
                                        errors.add(path.getFileName() + ": Fallback 3D model '" + fallbackModel + "' missing 'firstperson_righthand' display!");
                                    }
                                }
                            }
                        }

                        // Validate cases (gui, ground, fixed -> _gui model)
                        JsonArray cases = modelObj.getAsJsonArray("cases");
                        if (cases == null || cases.isEmpty()) {
                            errors.add(path.getFileName() + ": Missing 'cases' array!");
                        } else {
                            Set<String> coveredContexts = new HashSet<>();
                            for (JsonElement caseElem : cases) {
                                JsonObject caseObj = caseElem.getAsJsonObject();
                                JsonArray whenArr = caseObj.getAsJsonArray("when");
                                if (whenArr != null) {
                                    for (JsonElement w : whenArr) {
                                        coveredContexts.add(w.getAsString());
                                    }
                                }
                                JsonObject caseModel = caseObj.getAsJsonObject("model");
                                if (caseModel == null || !caseModel.has("model")) {
                                    errors.add(path.getFileName() + ": Case missing 'model.model'!");
                                } else {
                                    String guiModel = caseModel.get("model").getAsString();
                                    Path guiPath = resolveModelPath(guiModel);
                                    if (guiPath == null || !Files.exists(guiPath)) {
                                        errors.add(path.getFileName() + ": GUI model '" + guiModel + "' does not resolve to an existing file!");
                                    }
                                }
                            }
                            if (!coveredContexts.contains("gui")) {
                                errors.add(path.getFileName() + ": Missing display_context 'gui' in cases!");
                            }
                        }
                    }
                }
            }
        }

        // Ensure no legacy neoforge:separate_transforms remain in models/item and every item model has a client item definition
        try (Stream<Path> stream = Files.walk(MODELS_ITEM_DIR, 1)) {
            List<Path> files = stream.filter(p -> p.toString().endsWith(".json")).toList();
            for (Path path : files) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    JsonElement loaderElem = json.get("loader");
                    if (loaderElem != null && "neoforge:separate_transforms".equals(loaderElem.getAsString())) {
                        errors.add(path.getFileName() + ": Still uses removed 'neoforge:separate_transforms' loader!");
                    }
                }
                Path clientItemPath = ITEMS_DIR.resolve(path.getFileName());
                if (!Files.exists(clientItemPath)) {
                    errors.add(path.getFileName() + ": Missing client item definition at " + clientItemPath);
                }
            }
        }

        // Ensure all 3D weapon models declare a particle texture
        Path weaponsDir = MODELS_ITEM_DIR.resolve("weapons");
        if (Files.isDirectory(weaponsDir)) {
            try (Stream<Path> stream = Files.walk(weaponsDir, 1)) {
                List<Path> files = stream.filter(p -> p.toString().endsWith("_3d.json")).toList();
                for (Path path : files) {
                    try (Reader reader = Files.newBufferedReader(path)) {
                        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                        JsonObject textures = json.getAsJsonObject("textures");
                        if (textures == null || !textures.has("particle")) {
                            errors.add(path.getFileName() + ": Missing 'textures.particle' reference!");
                        }
                    }
                }
            }
        }

        // Ensure conflicting 1.20.1 blocks.json atlas override does not exist
        Path conflictingAtlas = Paths.get("src/main/resources/assets/minecraft/atlases/blocks.json");
        Assertions.assertFalse(Files.exists(conflictingAtlas),
                "Conflicting blocks.json atlas override must be removed for 26.3: " + conflictingAtlas);

        Assertions.assertTrue(selectDisplayContextCount >= 8,
                "Expected at least 8 weapon items to use minecraft:select + minecraft:display_context, but found " + selectDisplayContextCount);
        Assertions.assertTrue(errors.isEmpty(),
                "Found " + errors.size() + " item model errors:\n" + String.join("\n", errors));
    }

    @Test
    public void testRedesigned3DWeaponModelsAndTextures() throws IOException {
        Path weaponsDir = MODELS_ITEM_DIR.resolve("weapons");
        Path texDir = Paths.get("src/main/resources/assets/shinobi/textures/item/weapons");

        // Ensure Chakra Blade has been completely removed
        Assertions.assertFalse(Files.exists(ITEMS_DIR.resolve("chakra_blades.json")),
                "chakra_blades client item definition must be removed");
        Assertions.assertFalse(Files.exists(weaponsDir.resolve("chakra_blades_3d.json")),
                "chakra_blades_3d.json must be removed");

        List<String> legendaryWeapons = List.of(
                "samehada", "kubikiribocho", "gunbai_uchiwa", "kusanagi_sword", "fuma_shuriken");
        List<String> allWeapons = List.of(
                "samehada", "kubikiribocho", "gunbai_uchiwa", "kusanagi_sword", "fuma_shuriken",
                "anbu_tanto", "bone_sword",
                "kunai", "explosive_kunai", "hiraishin_kunai", "shuriken", "senbon", "flash_bomb", "smoke_bomb");

        for (String weapon : allWeapons) {
            Path modelPath = weaponsDir.resolve(weapon + "_3d.json");
            Assertions.assertTrue(Files.isRegularFile(modelPath), "Missing 3D weapon model: " + modelPath);
            JsonObject root = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();

            Assertions.assertEquals("neoforge:obj", root.get("loader").getAsString(),
                    weapon + "_3d.json must use neoforge:obj loader");
            Assertions.assertEquals("shinobi:models/item/weapons/" + weapon + ".obj", root.get("model").getAsString(),
                    weapon + "_3d.json must reference its single-piece .obj model");
            JsonObject textures = root.getAsJsonObject("textures");
            Assertions.assertNotNull(textures, weapon + "_3d.json missing textures object");
            Assertions.assertTrue(textures.has("texture"), weapon + "_3d.json missing textures.texture");
            Assertions.assertEquals("shinobi:item/weapons/" + weapon + "_3d", textures.get("texture").getAsString(),
                    weapon + "_3d.json must map textures.texture to shinobi:item/weapons/" + weapon + "_3d");

            // Verify legendary weapons have larger majestic 3rd-person scale
            JsonObject display = root.getAsJsonObject("display");
            Assertions.assertNotNull(display, weapon + "_3d.json missing display object");
            JsonArray tpScale = display.getAsJsonObject("thirdperson_righthand").getAsJsonArray("scale");
            double scaleY = tpScale.get(1).getAsDouble();
            if (legendaryWeapons.contains(weapon)) {
                Assertions.assertTrue(scaleY >= 1.05,
                        "Legendary weapon " + weapon + " must have majestic 3rd-person scale >= 1.05, found " + scaleY);
            }

            // Verify single-piece OBJ geometry
            Path objPath = weaponsDir.resolve(weapon + ".obj");
            Assertions.assertTrue(Files.isRegularFile(objPath), "Missing OBJ file: " + objPath);
            List<String> objLines = Files.readAllLines(objPath);
            long objectCount = objLines.stream().filter(l -> l.startsWith("o ")).count();
            Assertions.assertEquals(1, objectCount, weapon + ".obj must be a single-piece object (1 'o ' declaration)");
            Assertions.assertTrue(objLines.stream().anyMatch(l -> l.equals("mtllib " + weapon + ".mtl")),
                    weapon + ".obj must reference mtllib " + weapon + ".mtl");
            Assertions.assertTrue(objLines.stream().anyMatch(l -> l.startsWith("v ")), weapon + ".obj missing vertices");
            Assertions.assertTrue(objLines.stream().anyMatch(l -> l.startsWith("vt ")), weapon + ".obj missing UVs");
            Assertions.assertTrue(objLines.stream().anyMatch(l -> l.startsWith("vn ")), weapon + ".obj missing normals");
            Assertions.assertTrue(objLines.stream().anyMatch(l -> l.startsWith("f ")), weapon + ".obj missing faces");

            // Verify MTL material
            Path mtlPath = weaponsDir.resolve(weapon + ".mtl");
            Assertions.assertTrue(Files.isRegularFile(mtlPath), "Missing MTL file: " + mtlPath);
            String mtlContent = Files.readString(mtlPath);
            Assertions.assertTrue(mtlContent.contains("map_Kd #texture"),
                    weapon + ".mtl must reference map_Kd #texture");

            // Verify square minimalist PNG texture (>= 128x128)
            Path texPath = texDir.resolve(weapon + "_3d.png");
            Assertions.assertTrue(Files.isRegularFile(texPath), "Missing 3D weapon texture: " + texPath);
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(texPath.toFile());
            Assertions.assertNotNull(img);
            Assertions.assertTrue(img.getWidth() >= 128 && img.getWidth() == img.getHeight(),
                    weapon + "_3d.png must be a square texture >= 128px, found " + img.getWidth() + "x" + img.getHeight());
        }
    }

    @Test
    public void testNoMixedAtlasesInItemModels() throws IOException {
        List<String> errors = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(MODELS_ITEM_DIR)) {
            for (Path modelPath : stream.filter(p -> p.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(modelPath)) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    if (!json.has("textures") || !json.get("textures").isJsonObject()) {
                        continue;
                    }
                    boolean hasItemTex = false;
                    boolean hasBlockTex = false;
                    JsonObject textures = json.getAsJsonObject("textures");
                    for (var entry : textures.entrySet()) {
                        if ("particle".equals(entry.getKey()) || !entry.getValue().isJsonPrimitive()) {
                            continue;
                        }
                        String val = entry.getValue().getAsString();
                        String path = val.contains(":") ? val.substring(val.indexOf(':') + 1) : val;
                        if (path.startsWith("item/")) {
                            hasItemTex = true;
                        } else if (path.startsWith("block/")) {
                            hasBlockTex = true;
                        }
                    }
                    if (hasItemTex && hasBlockTex) {
                        errors.add(MODELS_ITEM_DIR.relativize(modelPath)
                                + ": Mixes 'item/' and 'block/' texture atlases (breaks MC 26.3 CuboidItemModelWrapper!)");
                    }
                }
            }
        }
        Assertions.assertTrue(errors.isEmpty(), "Mixed atlas errors found:\n" + String.join("\n", errors));
    }
}
