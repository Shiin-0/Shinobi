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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Verifies that every 2D inventory icon PNG under textures/item/ (excluding *_3d.png)
 * is strictly 64x64 pixels, that every client item definition resolves to valid models
 * and existing textures, and that all headband variants use distinct textures.
 */
public class ItemIconResolutionTest {

    private static final Path ASSETS_DIR = Paths.get("src/main/resources/assets/shinobi");
    private static final Path TEXTURES_DIR = ASSETS_DIR.resolve("textures");
    private static final Path ITEM_TEXTURES_DIR = TEXTURES_DIR.resolve("item");
    private static final Path ITEMS_DIR = ASSETS_DIR.resolve("items");
    private static final Path MODELS_DIR = ASSETS_DIR.resolve("models");

    @Test
    public void testAllNon3DItemIconsAre64x64() throws IOException {
        Assertions.assertTrue(Files.isDirectory(ITEM_TEXTURES_DIR),
                "Missing item textures directory: " + ITEM_TEXTURES_DIR);
        Assertions.assertTrue(Files.isRegularFile(ITEM_TEXTURES_DIR.resolve("uchiha_boss_spawn_egg.png")),
                "Missing new uchiha_boss_spawn_egg.png texture");

        List<String> errors = new ArrayList<>();
        int checkedCount = 0;

        try (Stream<Path> stream = Files.walk(ITEM_TEXTURES_DIR)) {
            List<Path> pngs = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".png"))
                    .filter(p -> !p.getFileName().toString().endsWith("_3d.png"))
                    .sorted()
                    .toList();

            for (Path png : pngs) {
                checkedCount++;
                BufferedImage img = ImageIO.read(png.toFile());
                if (img == null) {
                    errors.add(ITEM_TEXTURES_DIR.relativize(png) + ": Could not decode PNG");
                    continue;
                }
                if (img.getWidth() != 64 || img.getHeight() != 64) {
                    errors.add(ITEM_TEXTURES_DIR.relativize(png)
                            + ": Expected 64x64, found " + img.getWidth() + "x" + img.getHeight());
                }
            }
        }

        Assertions.assertTrue(checkedCount >= 115,
                "Expected at least 115 2D item icons, found " + checkedCount);
        Assertions.assertTrue(errors.isEmpty(),
                "Found non-64x64 item icons:\n" + String.join("\n", errors));
    }

    @Test
    public void testAllClientItemModelsResolveToValidTextures() throws IOException {
        Assertions.assertTrue(Files.isDirectory(ITEMS_DIR),
                "Missing client items directory: " + ITEMS_DIR);

        List<String> errors = new ArrayList<>();
        Map<String, String> headbandTextures = new HashMap<>();

        try (Stream<Path> stream = Files.walk(ITEMS_DIR, 1)) {
            List<Path> clientItems = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();

            for (Path clientItemPath : clientItems) {
                String itemFile = clientItemPath.getFileName().toString();
                JsonObject root = JsonParser.parseString(Files.readString(clientItemPath)).getAsJsonObject();
                JsonObject modelObj = root.getAsJsonObject("model");
                if (modelObj == null) {
                    errors.add(itemFile + ": Missing 'model' object");
                    continue;
                }

                List<String> referencedModels = new ArrayList<>();
                collectClientModelRefs(modelObj, referencedModels);
                if (referencedModels.isEmpty()) {
                    errors.add(itemFile + ": No model references found");
                    continue;
                }

                for (String modelId : referencedModels) {
                    validateModelAndTextures(itemFile, modelId, errors, new HashSet<>());
                }

                if (itemFile.startsWith("headband_")) {
                    String tex = resolveLayer0Texture(referencedModels.get(0));
                    if (tex == null) {
                        errors.add(itemFile + ": Headband did not resolve a layer0 texture");
                    } else {
                        String prev = headbandTextures.putIfAbsent(tex, itemFile);
                        if (prev != null) {
                            errors.add(itemFile + ": Shares headband texture '" + tex + "' with " + prev);
                        }
                    }
                }
            }
        }

        Assertions.assertTrue(errors.isEmpty(),
                "Client item model/texture resolution errors:\n" + String.join("\n", errors));
    }

    private void collectClientModelRefs(JsonObject modelObj, List<String> out) {
        String type = modelObj.has("type") ? modelObj.get("type").getAsString() : "";
        if ("minecraft:model".equals(type) && modelObj.has("model")) {
            out.add(modelObj.get("model").getAsString());
        } else if ("minecraft:select".equals(type)) {
            if (modelObj.has("fallback")) {
                collectClientModelRefs(modelObj.getAsJsonObject("fallback"), out);
            }
            if (modelObj.has("cases")) {
                JsonArray cases = modelObj.getAsJsonArray("cases");
                for (JsonElement elem : cases) {
                    JsonObject caseObj = elem.getAsJsonObject();
                    if (caseObj.has("model")) {
                        collectClientModelRefs(caseObj.getAsJsonObject("model"), out);
                    }
                }
            }
        } else if ("minecraft:condition".equals(type)) {
            if (modelObj.has("on_true")) {
                collectClientModelRefs(modelObj.getAsJsonObject("on_true"), out);
            }
            if (modelObj.has("on_false")) {
                collectClientModelRefs(modelObj.getAsJsonObject("on_false"), out);
            }
        }
    }

    private void validateModelAndTextures(String sourceItem, String modelId, List<String> errors, Set<String> visited)
            throws IOException {
        if (!modelId.startsWith("shinobi:")) {
            return; // vanilla model/template
        }
        if (!visited.add(modelId)) {
            return;
        }
        String relModel = modelId.substring("shinobi:".length());
        Path modelPath = MODELS_DIR.resolve(relModel + ".json");
        if (!Files.isRegularFile(modelPath)) {
            errors.add(sourceItem + ": Missing model file " + modelPath);
            return;
        }

        JsonObject modelJson = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
        if (modelJson.has("parent")) {
            validateModelAndTextures(sourceItem, modelJson.get("parent").getAsString(), errors, visited);
        }
        if (modelJson.has("textures")) {
            JsonObject textures = modelJson.getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                String texVal = entry.getValue().getAsString();
                if (texVal.startsWith("#") || !texVal.startsWith("shinobi:")) {
                    continue;
                }
                String relTex = texVal.substring("shinobi:".length());
                Path texPath = TEXTURES_DIR.resolve(relTex + ".png");
                if (!Files.isRegularFile(texPath)) {
                    errors.add(sourceItem + " (" + modelId + "): Missing texture " + texPath);
                }
            }
        }
    }

    private String resolveLayer0Texture(String modelId) throws IOException {
        if (modelId == null || !modelId.startsWith("shinobi:")) {
            return null;
        }
        Path modelPath = MODELS_DIR.resolve(modelId.substring("shinobi:".length()) + ".json");
        if (!Files.isRegularFile(modelPath)) {
            return null;
        }
        JsonObject modelJson = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
        if (modelJson.has("textures")) {
            JsonObject textures = modelJson.getAsJsonObject("textures");
            if (textures.has("layer0")) {
                return textures.get("layer0").getAsString();
            }
        }
        if (modelJson.has("parent")) {
            return resolveLayer0Texture(modelJson.get("parent").getAsString());
        }
        return null;
    }
}
