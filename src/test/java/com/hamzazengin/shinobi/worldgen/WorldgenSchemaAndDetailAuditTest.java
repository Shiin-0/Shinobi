package com.hamzazengin.shinobi.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import static com.hamzazengin.shinobi.worldgen.WorldgenAuditTestFixture.DATA_DIR;
import static com.hamzazengin.shinobi.worldgen.WorldgenAuditTestFixture.TEMPLATE_POOL_DIR;

/**
 * Audits template_pool NBT files, spawn override schemas, architectural detail thresholds, lighting/sparsity, and village house variants.
 */
public class WorldgenSchemaAndDetailAuditTest {

    @Test
    public void testAllTemplatePoolLocationsHaveValidNbtFiles() throws IOException {
        Assertions.assertTrue(Files.isDirectory(TEMPLATE_POOL_DIR), "template_pool directory must exist!");

        List<Path> poolFiles;
        try (Stream<Path> walk = Files.walk(TEMPLATE_POOL_DIR)) {
            poolFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }

        Assertions.assertFalse(poolFiles.isEmpty(), "At least one template_pool JSON must exist!");

        List<String> checkedLocations = new ArrayList<>();
        for (Path poolFile : poolFiles) {
            JsonObject root = JsonParser.parseString(Files.readString(poolFile)).getAsJsonObject();
            JsonArray elements = root.getAsJsonArray("elements");
            Assertions.assertNotNull(elements, "template_pool must contain 'elements': " + poolFile);
            Assertions.assertFalse(elements.isEmpty(), "template_pool 'elements' must not be empty: " + poolFile);

            for (JsonElement elem : elements) {
                JsonObject elementObj = elem.getAsJsonObject().getAsJsonObject("element");
                Assertions.assertNotNull(elementObj, "Missing 'element' object in " + poolFile);
                if (!elementObj.has("location")) {
                    continue;
                }
                String location = elementObj.get("location").getAsString();
                String[] parts = location.split(":", 2);
                Assertions.assertEquals(2, parts.length, "Invalid ResourceLocation: " + location);

                Path nbtPath = DATA_DIR.resolve(parts[0]).resolve("structure").resolve(parts[1] + ".nbt");
                Assertions.assertTrue(Files.isRegularFile(nbtPath),
                        "Missing structure .nbt file for location '" + location + "' at " + nbtPath);

                byte[] raw = Files.readAllBytes(nbtPath);
                Assertions.assertTrue(raw.length >= 10, "Structure .nbt file is too small: " + nbtPath);
                Assertions.assertEquals((byte) 0x1F, raw[0], "Invalid Gzip magic byte 0 in " + nbtPath);
                Assertions.assertEquals((byte) 0x8B, raw[1], "Invalid Gzip magic byte 1 in " + nbtPath);

                try (GZIPInputStream gzis = new GZIPInputStream(new ByteArrayInputStream(raw))) {
                    int rootTag = gzis.read();
                    Assertions.assertEquals(10, rootTag, "Decompressed NBT must start with TAG_Compound (10): " + nbtPath);
                    byte[] rest = gzis.readAllBytes();
                    Assertions.assertTrue(rest.length > 0, "Decompressed NBT payload must not be empty: " + nbtPath);
                }

                checkedLocations.add(location);
            }
        }

        Assertions.assertFalse(checkedLocations.isEmpty(), "Expected at least one structure location to be audited!");
    }

    @Test
    public void testAllStructureSpawnOverridesUseCountSchema() throws IOException {
        Path structureDir = DATA_DIR.resolve("shinobi/worldgen/structure");
        Assertions.assertTrue(Files.isDirectory(structureDir), "worldgen/structure directory must exist!");

        try (Stream<Path> walk = Files.walk(structureDir)) {
            List<Path> structureFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();
            Assertions.assertFalse(structureFiles.isEmpty(), "At least one structure JSON must exist!");

            for (Path structureFile : structureFiles) {
                JsonObject root = JsonParser.parseString(Files.readString(structureFile)).getAsJsonObject();
                if (!root.has("spawn_overrides")) {
                    continue;
                }
                JsonObject overrides = root.getAsJsonObject("spawn_overrides");
                for (String category : overrides.keySet()) {
                    JsonObject catObj = overrides.getAsJsonObject(category);
                    if (!catObj.has("spawns")) {
                        continue;
                    }
                    JsonArray spawns = catObj.getAsJsonArray("spawns");
                    for (JsonElement elem : spawns) {
                        JsonObject spawn = elem.getAsJsonObject();
                        Assertions.assertFalse(spawn.has("minCount") || spawn.has("maxCount"),
                                structureFile.getFileName() + " uses legacy 1.20.1 minCount/maxCount instead of 26.3 'count'");
                        Assertions.assertTrue(spawn.has("count"),
                                structureFile.getFileName() + " spawn entry missing required 26.3 'count' field");
                        Assertions.assertTrue(spawn.has("weight"),
                                structureFile.getFileName() + " spawn entry missing 'weight' field");
                    }
                }
            }
        }
    }

    @Test
    public void testAllStructuresMeetArchitecturalDetailThresholds() throws IOException {
        List<String> expectedStructures = List.of(
                "konoha_village", "suna_village", "kiri_village", "kumo_village", "iwa_village",
                "valley_of_the_end", "chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout"
        );
        Path structureDir = DATA_DIR.resolve("shinobi/worldgen/structure");
        for (String name : expectedStructures) {
            Path structFile = structureDir.resolve(name + ".json");
            Assertions.assertTrue(Files.isRegularFile(structFile), "Missing worldgen/structure/" + name + ".json");
            JsonObject structJson = JsonParser.parseString(Files.readString(structFile)).getAsJsonObject();
            String startPool = structJson.get("start_pool").getAsString();
            String poolName = startPool.split(":", 2)[1];
            Assertions.assertTrue(Files.isRegularFile(TEMPLATE_POOL_DIR.resolve(poolName + ".json")),
                    "Missing start_pool JSON for " + name + ": " + startPool);
        }

        List<Path> poolFiles;
        try (Stream<Path> walk = Files.walk(TEMPLATE_POOL_DIR)) {
            poolFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }
        Assertions.assertTrue(poolFiles.size() >= 25, "Expected at least 25 template_pool files across all 10 structures");

        for (Path poolFile : poolFiles) {
            JsonObject root = JsonParser.parseString(Files.readString(poolFile)).getAsJsonObject();
            JsonArray elements = root.getAsJsonArray("elements");
            for (JsonElement elem : elements) {
                JsonObject elementObj = elem.getAsJsonObject().getAsJsonObject("element");
                if (!elementObj.has("location")) {
                    continue;
                }
                String location = elementObj.get("location").getAsString();
                String[] parts = location.split(":", 2);
                Path nbtPath = DATA_DIR.resolve(parts[0]).resolve("structure").resolve(parts[1] + ".nbt");

                net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                        nbtPath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                net.minecraft.nbt.ListTag sizeTag = rootTag.getListOrEmpty("size");
                Assertions.assertEquals(3, sizeTag.size(), "Structure NBT missing 3D size: " + location);
                int sx = sizeTag.getIntOr(0, 0);
                int sy = sizeTag.getIntOr(1, 0);
                int sz = sizeTag.getIntOr(2, 0);
                Assertions.assertTrue(
                        Math.max(sx, sz) >= 15 && Math.min(sx, sz) >= 13 && sy >= 10 && (sx * sy * sz) >= 2000,
                        "Structure piece is too small for architectural detail (" + sx + "x" + sy + "x" + sz + "): " + location);

                net.minecraft.nbt.ListTag paletteTag = rootTag.getListOrEmpty("palette");
                net.minecraft.nbt.ListTag blocksTag = rootTag.getListOrEmpty("blocks");
                java.util.Set<String> nonAirNames = new java.util.HashSet<>();
                int airState = -1;
                for (int i = 0; i < paletteTag.size(); i++) {
                    String blockName = paletteTag.getCompoundOrEmpty(i).getStringOr("Name", "");
                    if ("minecraft:air".equals(blockName)) {
                        airState = i;
                    } else if (!blockName.isEmpty()) {
                        nonAirNames.add(blockName);
                    }
                }
                Assertions.assertTrue(nonAirNames.size() >= 6,
                        "Structure piece lacks material/architectural variety (non-air palette=" + nonAirNames.size() + "): " + location);

                int nonAirCount = 0;
                for (int i = 0; i < blocksTag.size(); i++) {
                    if (blocksTag.getCompoundOrEmpty(i).getIntOr("state", -1) != airState) {
                        nonAirCount++;
                    }
                }
                Assertions.assertTrue(nonAirCount >= 380,
                        "Structure piece has too few blocks (" + nonAirCount + "): " + location);
            }
        }
    }

    @Test
    public void testSecondRevisionStructureLightingEntitiesAndSparsity() throws IOException {
        java.util.Set<String> lightBlocks = java.util.Set.of(
                "minecraft:lantern", "minecraft:soul_lantern", "minecraft:ochre_froglight",
                "minecraft:sea_lantern", "minecraft:shroomlight", "minecraft:glowstone", "minecraft:torch",
                "shinobi:paper_lantern", "shinobi:stone_lantern");

        // 1. Every .nbt structure piece in template pools must include illumination blocks
        List<Path> poolFiles;
        try (Stream<Path> walk = Files.walk(TEMPLATE_POOL_DIR)) {
            poolFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }
        Assertions.assertTrue(poolFiles.size() >= 30, "Expected 30 template_pool files including Valley & Ichiraku pools");

        for (Path poolFile : poolFiles) {
            JsonObject root = JsonParser.parseString(Files.readString(poolFile)).getAsJsonObject();
            for (JsonElement elem : root.getAsJsonArray("elements")) {
                JsonObject elementObj = elem.getAsJsonObject().getAsJsonObject("element");
                if (!elementObj.has("location")) {
                    continue;
                }
                String location = elementObj.get("location").getAsString();
                String[] parts = location.split(":", 2);
                Path nbtPath = DATA_DIR.resolve(parts[0]).resolve("structure").resolve(parts[1] + ".nbt");
                net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                        nbtPath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                net.minecraft.nbt.ListTag paletteTag = rootTag.getListOrEmpty("palette");
                boolean hasLight = false;
                for (int i = 0; i < paletteTag.size(); i++) {
                    if (lightBlocks.contains(paletteTag.getCompoundOrEmpty(i).getStringOr("Name", ""))) {
                        hasLight = true;
                        break;
                    }
                }
                Assertions.assertTrue(hasLight, "Structure piece lacks illumination blocks: " + location);
            }
        }

        // 2. Single Ichiraku Ramen per Konoha village
        JsonObject uniqueIchiraku = JsonParser.parseString(
                Files.readString(TEMPLATE_POOL_DIR.resolve("konoha_ichiraku_unique.json"))).getAsJsonObject();
        Assertions.assertEquals(1, uniqueIchiraku.getAsJsonArray("elements").size());
        Assertions.assertEquals("shinobi:konoha_ichiraku_house",
                uniqueIchiraku.getAsJsonArray("elements").get(0).getAsJsonObject()
                        .getAsJsonObject("element").get("location").getAsString());

        String konohaAddonsRaw = Files.readString(TEMPLATE_POOL_DIR.resolve("konoha_village_addons.json"));
        Assertions.assertFalse(konohaAddonsRaw.contains("konoha_ichiraku_house"),
                "konoha_village_addons must not contain konoha_ichiraku_house so it spawns only once");

        // 3. Akatsuki Hideout: empty spawn_overrides + exact 1 akatsuki_ninja + 5 rogue_ninja embedded in NBT
        Path structureDir = DATA_DIR.resolve("shinobi/worldgen/structure");
        JsonObject akatsukiStruct = JsonParser.parseString(
                Files.readString(structureDir.resolve("akatsuki_hideout.json"))).getAsJsonObject();
        Assertions.assertEquals(0, akatsukiStruct.getAsJsonObject("spawn_overrides").size(),
                "akatsuki_hideout must not continuously spawn mobs via spawn_overrides");

        net.minecraft.nbt.CompoundTag akatsukiNbt = net.minecraft.nbt.NbtIo.readCompressed(
                DATA_DIR.resolve("shinobi/structure/akatsuki_hideout.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag akatsukiEntities = akatsukiNbt.getListOrEmpty("entities");
        int akatsukiCount = 0;
        int rogueCount = 0;
        for (int i = 0; i < akatsukiEntities.size(); i++) {
            String entId = akatsukiEntities.getCompoundOrEmpty(i).getCompoundOrEmpty("nbt").getStringOr("id", "");
            if ("shinobi:akatsuki_ninja".equals(entId)) {
                akatsukiCount++;
            } else if ("shinobi:rogue_ninja".equals(entId)) {
                rogueCount++;
            }
        }
        Assertions.assertEquals(1, akatsukiCount, "akatsuki_hideout.nbt must contain exact 1 akatsuki_ninja");
        Assertions.assertEquals(5, rogueCount, "akatsuki_hideout.nbt must contain exact 5 rogue_ninja");

        // 4. All 5 villages: empty spawn_overrides + village-specific ninja & villager embedded in NBTs
        for (String v : List.of("konoha", "suna", "kiri", "kumo", "iwa")) {
            JsonObject vStruct = JsonParser.parseString(
                    Files.readString(structureDir.resolve(v + "_village.json"))).getAsJsonObject();
            Assertions.assertEquals(0, vStruct.getAsJsonObject("spawn_overrides").size(),
                    v + "_village must rely on one-time NBT entities instead of continuous spawn_overrides");
            String startLoc = JsonParser.parseString(Files.readString(TEMPLATE_POOL_DIR.resolve(v + "_village.json")))
                    .getAsJsonObject().getAsJsonArray("elements").get(0).getAsJsonObject()
                    .getAsJsonObject("element").get("location").getAsString().split(":", 2)[1];
            net.minecraft.nbt.CompoundTag hubNbt = net.minecraft.nbt.NbtIo.readCompressed(
                    DATA_DIR.resolve("shinobi/structure/" + startLoc + ".nbt"),
                    net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            net.minecraft.nbt.ListTag hubEnts = hubNbt.getListOrEmpty("entities");
            int ninjas = 0;
            int villagers = 0;
            for (int i = 0; i < hubEnts.size(); i++) {
                String entId = hubEnts.getCompoundOrEmpty(i).getCompoundOrEmpty("nbt").getStringOr("id", "");
                if (("shinobi:" + v + "_ninja").equals(entId)) ninjas++;
                if (("shinobi:" + v + "_villager").equals(entId)) villagers++;
            }
            Assertions.assertTrue(ninjas >= 1 && villagers >= 1,
                    v + " start piece must embed both " + v + "_ninja and " + v + "_villager");
        }

        // 5. Three structure_sets (cross-excluded villages + landmarks, plus Stronghold-parity concentric_rings Valley of the End)
        Path setDir = DATA_DIR.resolve("shinobi/worldgen/structure_set");
        try (Stream<Path> walk = Files.walk(setDir)) {
            List<Path> sets = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".json")).sorted().toList();
            Assertions.assertEquals(3, sets.size(),
                    "Expected 3 structure_sets (shinobi_villages.json + shinobi_landmarks.json + valley_of_the_end.json)");

            Path villagesPath = setDir.resolve("shinobi_villages.json");
            Path landmarksPath = setDir.resolve("shinobi_landmarks.json");
            Path valleyPath = setDir.resolve("valley_of_the_end.json");
            Assertions.assertTrue(Files.isRegularFile(villagesPath), "Expected shinobi_villages.json");
            Assertions.assertTrue(Files.isRegularFile(landmarksPath), "Expected shinobi_landmarks.json");
            Assertions.assertTrue(Files.isRegularFile(valleyPath), "Expected valley_of_the_end.json");
            Assertions.assertFalse(Files.exists(setDir.resolve("shinobi_structures.json")),
                    "Legacy unified shinobi_structures.json must be deleted");

            JsonObject villagesRoot = JsonParser.parseString(Files.readString(villagesPath)).getAsJsonObject();
            JsonArray villageStructs = villagesRoot.getAsJsonArray("structures");
            Assertions.assertEquals(5, villageStructs.size(), "shinobi_villages.json must contain all 5 villages");
            java.util.Set<String> presentVillages = new java.util.HashSet<>();
            for (JsonElement elem : villageStructs) {
                presentVillages.add(elem.getAsJsonObject().get("structure").getAsString());
            }
            for (String name : List.of("konoha_village", "suna_village", "kiri_village", "kumo_village", "iwa_village")) {
                Assertions.assertTrue(presentVillages.contains("shinobi:" + name),
                        "shinobi_villages.json missing shinobi:" + name);
            }
            JsonObject villagePlacement = villagesRoot.getAsJsonObject("placement");
            Assertions.assertEquals("minecraft:random_spread", villagePlacement.get("type").getAsString());
            int vSpacing = villagePlacement.get("spacing").getAsInt();
            int vSep = villagePlacement.get("separation").getAsInt();
            Assertions.assertTrue(vSpacing >= 36 && vSep >= 14 && vSep < vSpacing && vSep >= vSpacing * 0.35,
                    "Village spacing/separation out of balanced bounds: " + vSpacing + "/" + vSep);
            Assertions.assertTrue(villagePlacement.has("exclusion_zone") && villagePlacement.get("exclusion_zone").isJsonObject(),
                    "shinobi_villages.json placement must specify exclusion_zone");
            JsonObject villageExclusion = villagePlacement.getAsJsonObject("exclusion_zone");
            Assertions.assertEquals("minecraft:villages", villageExclusion.get("other_set").getAsString(),
                    "shinobi_villages exclusion_zone.other_set must target minecraft:villages");
            Assertions.assertTrue(villageExclusion.get("chunk_count").getAsInt() >= 10,
                    "shinobi_villages exclusion_zone.chunk_count must be >= 10");

            JsonObject landmarksRoot = JsonParser.parseString(Files.readString(landmarksPath)).getAsJsonObject();
            JsonArray landmarkStructs = landmarksRoot.getAsJsonArray("structures");
            Assertions.assertEquals(4, landmarkStructs.size(), "shinobi_landmarks.json must contain the 4 non-Valley landmarks");
            java.util.Set<String> presentLandmarks = new java.util.HashSet<>();
            for (JsonElement elem : landmarkStructs) {
                presentLandmarks.add(elem.getAsJsonObject().get("structure").getAsString());
            }
            for (String name : List.of("chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout")) {
                Assertions.assertTrue(presentLandmarks.contains("shinobi:" + name),
                        "shinobi_landmarks.json missing shinobi:" + name);
            }
            Assertions.assertFalse(presentLandmarks.contains("shinobi:valley_of_the_end"),
                    "valley_of_the_end must live in its own concentric_rings structure_set");
            JsonObject landmarkPlacement = landmarksRoot.getAsJsonObject("placement");
            Assertions.assertEquals("minecraft:random_spread", landmarkPlacement.get("type").getAsString());
            int lSpacing = landmarkPlacement.get("spacing").getAsInt();
            int lSep = landmarkPlacement.get("separation").getAsInt();
            Assertions.assertTrue(lSpacing >= 36 && lSep >= 14 && lSep < lSpacing && lSep >= lSpacing * 0.35,
                    "Landmark spacing/separation out of balanced bounds: " + lSpacing + "/" + lSep);
            Assertions.assertTrue(landmarkPlacement.has("exclusion_zone") && landmarkPlacement.get("exclusion_zone").isJsonObject(),
                    "shinobi_landmarks.json placement must specify exclusion_zone");
            JsonObject landmarkExclusion = landmarkPlacement.getAsJsonObject("exclusion_zone");
            Assertions.assertEquals("shinobi:shinobi_villages", landmarkExclusion.get("other_set").getAsString(),
                    "shinobi_landmarks exclusion_zone.other_set must target shinobi:shinobi_villages");
            Assertions.assertTrue(landmarkExclusion.get("chunk_count").getAsInt() >= 12,
                    "shinobi_landmarks exclusion_zone.chunk_count must be >= 12");

            JsonObject valleyRoot = JsonParser.parseString(Files.readString(valleyPath)).getAsJsonObject();
            JsonArray valleyStructs = valleyRoot.getAsJsonArray("structures");
            Assertions.assertEquals(1, valleyStructs.size(), "valley_of_the_end.json must contain exactly 1 structure");
            Assertions.assertEquals("shinobi:valley_of_the_end",
                    valleyStructs.get(0).getAsJsonObject().get("structure").getAsString());
            JsonObject valleyPlacement = valleyRoot.getAsJsonObject("placement");
            Assertions.assertEquals("minecraft:concentric_rings", valleyPlacement.get("type").getAsString());
            Assertions.assertEquals(32, valleyPlacement.get("distance").getAsInt());
            Assertions.assertEquals(3, valleyPlacement.get("spread").getAsInt());
            Assertions.assertEquals(128, valleyPlacement.get("count").getAsInt());
            Assertions.assertEquals("#shinobi:has_structure/valley_of_the_end",
                    valleyPlacement.get("preferred_biomes").getAsString());

            java.util.Set<Integer> salts = new java.util.HashSet<>();
            salts.add(villagePlacement.get("salt").getAsInt());
            salts.add(landmarkPlacement.get("salt").getAsInt());
            salts.add(valleyPlacement.get("salt").getAsInt());
            Assertions.assertEquals(3, salts.size(), "All 3 structure_set salts must be unique");
        }

        // 6. 3rd revision audits: zero glass_pane blocks in any .nbt, no fountain/plaza in village_addons, and no y>=2 water in fountains
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");
        try (Stream<Path> walk = Files.walk(structNbtDir)) {
            List<Path> nbtFiles = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".nbt")).toList();
            Assertions.assertFalse(nbtFiles.isEmpty());
            for (Path nbtPath : nbtFiles) {
                net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                        nbtPath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                net.minecraft.nbt.ListTag paletteTag = rootTag.getListOrEmpty("palette");
                for (int i = 0; i < paletteTag.size(); i++) {
                    String blockName = paletteTag.getCompoundOrEmpty(i).getStringOr("Name", "");
                    Assertions.assertFalse(blockName.contains("glass_pane"),
                            "Structure .nbt must use full glass blocks instead of glass_pane (" + blockName + "): " + nbtPath.getFileName());
                }
            }
        }

        for (String bannedPlaza : List.of("konoha_crossroad", "suna_courtyard", "kiri_canal_plaza", "kumo_cloud_plaza", "iwa_pillars")) {
            String villagePrefix = bannedPlaza.split("_", 2)[0];
            String addonsRaw = Files.readString(TEMPLATE_POOL_DIR.resolve(villagePrefix + "_village_addons.json"));
            Assertions.assertFalse(addonsRaw.contains(bannedPlaza),
                    villagePrefix + "_village_addons.json must not contain repeating fountain/plaza " + bannedPlaza);
        }

        for (String fountainPiece : List.of("konoha_crossroad", "suna_courtyard")) {
            net.minecraft.nbt.CompoundTag nbt = net.minecraft.nbt.NbtIo.readCompressed(
                    structNbtDir.resolve(fountainPiece + ".nbt"),
                    net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            net.minecraft.nbt.ListTag palette = nbt.getListOrEmpty("palette");
            int waterState = -1;
            for (int i = 0; i < palette.size(); i++) {
                if ("minecraft:water".equals(palette.getCompoundOrEmpty(i).getStringOr("Name", ""))) {
                    waterState = i;
                    break;
                }
            }
            if (waterState >= 0) {
                net.minecraft.nbt.ListTag blocks = nbt.getListOrEmpty("blocks");
                for (int i = 0; i < blocks.size(); i++) {
                    net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
                    if (b.getIntOr("state", -1) == waterState) {
                        int y = b.getListOrEmpty("pos").getIntOr(1, -1);
                        Assertions.assertTrue(y <= 1,
                                fountainPiece + ".nbt must recess fountain water at y<=1 to avoid slab leaks (found y=" + y + ")");
                    }
                }
            }
        }
    }

    @Test
    public void testAllFiveVillagesHaveHouseVariantsInAddons() throws IOException {
        java.util.Map<String, List<String>> expectedHouseVariants = java.util.Map.of(
                "konoha", List.of("konoha_house_two_story", "konoha_house_courtyard"),
                "suna", List.of("suna_house_terrace", "suna_house_bazaar"),
                "kiri", List.of("kiri_house_stilt", "kiri_house_teahouse"),
                "kumo", List.of("kumo_house_loft", "kumo_house_veranda"),
                "iwa", List.of("iwa_house_citadel", "iwa_house_terrace")
        );
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");

        for (var entry : expectedHouseVariants.entrySet()) {
            String village = entry.getKey();
            Path addonsPoolPath = TEMPLATE_POOL_DIR.resolve(village + "_village_addons.json");
            Assertions.assertTrue(Files.isRegularFile(addonsPoolPath), "Missing " + addonsPoolPath);

            JsonObject pool = JsonParser.parseString(Files.readString(addonsPoolPath)).getAsJsonObject();
            java.util.Set<String> locations = new java.util.HashSet<>();
            for (JsonElement elem : pool.getAsJsonArray("elements")) {
                JsonObject elementObj = elem.getAsJsonObject().getAsJsonObject("element");
                if (elementObj.has("location")) {
                    locations.add(elementObj.get("location").getAsString());
                }
            }

            int matchedVariants = 0;
            for (String variant : entry.getValue()) {
                String expectedLoc = "shinobi:" + variant;
                Assertions.assertTrue(locations.contains(expectedLoc),
                        village + "_village_addons.json must reference " + expectedLoc);
                Path nbtPath = structNbtDir.resolve(variant + ".nbt");
                Assertions.assertTrue(Files.isRegularFile(nbtPath),
                        "Missing house variant .nbt file: " + nbtPath);
                matchedVariants++;
            }
            Assertions.assertTrue(matchedVariants >= 2,
                    village + " must have at least 2 house variant .nbt files in " + village + "_village_addons.json");
        }
    }
}
