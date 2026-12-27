package com.hamzazengin.shinobi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.block.RotatableDecorativeBlock;
import com.hamzazengin.shinobi.block.ZabutonCushionBlock;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Automated checks for the 1.0.x Final QoL & Audit polish pass.
 */
class FinalQolAndAuditTest {

    @Test
    void serverConfigMultipliersDefaultToOne() {
        ShinobiConfig.resetServerVariablesToDefaults();
        Assertions.assertEquals(1.0F, ShinobiConfig.jutsuDamageMultiplier, 0.0001F);
        Assertions.assertEquals(1.0F, ShinobiConfig.chakraRegenMultiplier, 0.0001F);
        Assertions.assertEquals(1.0F, ShinobiConfig.staminaRegenMultiplier, 0.0001F);
        Assertions.assertTrue(ShinobiConfig.jutsuWorldDamage);
    }

    @Test
    void decorativeAndZabutonBlocksImplementSimpleWaterloggedBlock() {
        Assertions.assertTrue(SimpleWaterloggedBlock.class.isAssignableFrom(RotatableDecorativeBlock.class),
                "RotatableDecorativeBlock must implement SimpleWaterloggedBlock");
        Assertions.assertTrue(SimpleWaterloggedBlock.class.isAssignableFrom(ZabutonCushionBlock.class),
                "ZabutonCushionBlock must implement SimpleWaterloggedBlock");
    }

    @Test
    void allRecipesHaveMatchingRecipeAdvancements() throws IOException {
        Path recipeDir = Path.of("src/main/resources/data/shinobi/recipe");
        Path advDir = Path.of("src/main/resources/data/shinobi/advancement/recipes");
        Assertions.assertTrue(Files.isDirectory(recipeDir));
        Assertions.assertTrue(Files.isDirectory(advDir));

        Set<String> unlocked = new HashSet<>();
        try (Stream<Path> stream = Files.walk(advDir)) {
            for (Path p : stream.filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                if (root.has("rewards")) {
                    JsonObject rewards = root.getAsJsonObject("rewards");
                    if (rewards.has("recipes")) {
                        JsonArray arr = rewards.getAsJsonArray("recipes");
                        for (JsonElement el : arr) {
                            unlocked.add(el.getAsString());
                        }
                    }
                }
            }
        }

        try (Stream<Path> stream = Files.walk(recipeDir)) {
            for (Path p : stream.filter(f -> f.toString().endsWith(".json")).toList()) {
                String rel = recipeDir.relativize(p).toString().replace('\\', '/');
                String id = "shinobi:" + rel.substring(0, rel.length() - ".json".length());
                Assertions.assertTrue(unlocked.contains(id), "Missing recipe advancement for " + id);
            }
        }
    }

    @Test
    void blockLootTablesExistForTraditionalBlocks() {
        Path lootDir = Path.of("src/main/resources/data/shinobi/loot_table/blocks");
        String[] blocks = {
                "kawara_tiles", "kawara_stairs", "kawara_slab",
                "shikkui_plaster", "shikkui_timber_wall",
                "shoji_door", "shoji_panel",
                "tatami", "tatami_slab",
                "chabudai_table", "zabuton_cushion",
                "scroll_shelf", "noren_curtain",
                "paper_lantern", "stone_lantern",
                "bonsai_tree", "weapon_rack",
                "training_dummy", "mission_board"
        };
        for (String name : blocks) {
            Path file = lootDir.resolve(name + ".json");
            Assertions.assertTrue(Files.isRegularFile(file), "Missing block loot table: " + file);
        }
    }
}
