package com.hamzazengin.shinobi;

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

/**
 * Verifies that every template_pool location under data/shinobi/worldgen/template_pool/
 * resolves to a valid Gzip-compressed Minecraft Structure .nbt file.
 */
public class WorldgenStructureAuditTest {

    private static final Path TEMPLATE_POOL_DIR = Paths.get("src/main/resources/data/shinobi/worldgen/template_pool");
    private static final Path DATA_DIR = Paths.get("src/main/resources/data");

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

        // 5. Two cross-excluded structure_sets (villages + landmarks) preventing overlap and excluding vanilla villages
        Path setDir = DATA_DIR.resolve("shinobi/worldgen/structure_set");
        try (Stream<Path> walk = Files.walk(setDir)) {
            List<Path> sets = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".json")).sorted().toList();
            Assertions.assertEquals(2, sets.size(), "Expected 2 structure_sets (shinobi_villages.json + shinobi_landmarks.json)");

            Path villagesPath = setDir.resolve("shinobi_villages.json");
            Path landmarksPath = setDir.resolve("shinobi_landmarks.json");
            Assertions.assertTrue(Files.isRegularFile(villagesPath), "Expected shinobi_villages.json");
            Assertions.assertTrue(Files.isRegularFile(landmarksPath), "Expected shinobi_landmarks.json");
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
            Assertions.assertTrue(villagePlacement.get("spacing").getAsInt() >= 36, "Village spacing must be >= 36 chunks");
            Assertions.assertTrue(villagePlacement.get("separation").getAsInt() >= 18, "Village separation must be >= 18 chunks");
            Assertions.assertTrue(villagePlacement.has("exclusion_zone") && villagePlacement.get("exclusion_zone").isJsonObject(),
                    "shinobi_villages.json placement must specify exclusion_zone");
            JsonObject villageExclusion = villagePlacement.getAsJsonObject("exclusion_zone");
            Assertions.assertEquals("minecraft:villages", villageExclusion.get("other_set").getAsString(),
                    "shinobi_villages exclusion_zone.other_set must target minecraft:villages");
            Assertions.assertTrue(villageExclusion.get("chunk_count").getAsInt() >= 10,
                    "shinobi_villages exclusion_zone.chunk_count must be >= 10");

            JsonObject landmarksRoot = JsonParser.parseString(Files.readString(landmarksPath)).getAsJsonObject();
            JsonArray landmarkStructs = landmarksRoot.getAsJsonArray("structures");
            Assertions.assertEquals(5, landmarkStructs.size(), "shinobi_landmarks.json must contain all 5 landmarks");
            java.util.Set<String> presentLandmarks = new java.util.HashSet<>();
            for (JsonElement elem : landmarkStructs) {
                presentLandmarks.add(elem.getAsJsonObject().get("structure").getAsString());
            }
            for (String name : List.of("valley_of_the_end", "chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout")) {
                Assertions.assertTrue(presentLandmarks.contains("shinobi:" + name),
                        "shinobi_landmarks.json missing shinobi:" + name);
            }
            JsonObject landmarkPlacement = landmarksRoot.getAsJsonObject("placement");
            Assertions.assertEquals("minecraft:random_spread", landmarkPlacement.get("type").getAsString());
            Assertions.assertTrue(landmarkPlacement.get("spacing").getAsInt() >= 36, "Landmark spacing must be >= 36 chunks");
            Assertions.assertTrue(landmarkPlacement.get("separation").getAsInt() >= 18, "Landmark separation must be >= 18 chunks");
            Assertions.assertTrue(landmarkPlacement.has("exclusion_zone") && landmarkPlacement.get("exclusion_zone").isJsonObject(),
                    "shinobi_landmarks.json placement must specify exclusion_zone");
            JsonObject landmarkExclusion = landmarkPlacement.getAsJsonObject("exclusion_zone");
            Assertions.assertEquals("shinobi:shinobi_villages", landmarkExclusion.get("other_set").getAsString(),
                    "shinobi_landmarks exclusion_zone.other_set must target shinobi:shinobi_villages");
            Assertions.assertTrue(landmarkExclusion.get("chunk_count").getAsInt() >= 12,
                    "shinobi_landmarks exclusion_zone.chunk_count must be >= 12");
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
    public void testFourthRevisionTerrainAnchoringAndFoundations() throws IOException {
        Path structureDir = DATA_DIR.resolve("shinobi/worldgen/structure");
        for (String name : List.of(
                "konoha_village", "suna_village", "kiri_village", "kumo_village", "iwa_village",
                "valley_of_the_end", "chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout")) {
            JsonObject root = JsonParser.parseString(
                    Files.readString(structureDir.resolve(name + ".json"))).getAsJsonObject();
            Assertions.assertEquals("shinobi:anchored_jigsaw", root.get("type").getAsString(),
                    name + ".json must use shinobi:anchored_jigsaw for terrain anchoring");
            Assertions.assertTrue(root.get("max_height_variance").getAsInt() >= 4,
                    name + ".json must specify valid max_height_variance");
            Assertions.assertTrue(root.get("max_foundation_depth").getAsInt() >= 16,
                    name + ".json must specify max_foundation_depth >= 16");
        }

        // Verify rigid projections on all path/addon/shore/wall pools (handled by AnchoredJigsawStructure runtime pillars)
        java.util.Map<String, List<String>> expectedRigidPools = java.util.Map.of(
                "konoha_streets", List.of("shinobi:konoha_main_street"),
                "konoha_village_addons", List.of("shinobi:konoha_training_ground"),
                "suna_streets", List.of("shinobi:suna_avenue"),
                "akatsuki_hideout_addons", List.of("shinobi:akatsuki_canyon"),
                "valley_of_the_end_addons", List.of("shinobi:valley_canyon_walls", "shinobi:valley_shore")
        );
        for (var entry : expectedRigidPools.entrySet()) {
            JsonObject pool = JsonParser.parseString(
                    Files.readString(TEMPLATE_POOL_DIR.resolve(entry.getKey() + ".json"))).getAsJsonObject();
            for (String targetLoc : entry.getValue()) {
                boolean matched = false;
                for (JsonElement el : pool.getAsJsonArray("elements")) {
                    JsonObject obj = el.getAsJsonObject().getAsJsonObject("element");
                    if (targetLoc.equals(obj.get("location").getAsString())) {
                        Assertions.assertEquals("rigid", obj.get("projection").getAsString(),
                                targetLoc + " in " + entry.getKey() + " must use rigid projection");
                        matched = true;
                    }
                }
                Assertions.assertTrue(matched, "Expected element " + targetLoc + " in " + entry.getKey());
            }
        }

        // Verify no template_pool element uses terrain_matching
        try (Stream<Path> walk = Files.walk(TEMPLATE_POOL_DIR)) {
            List<Path> allPools = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".json")).sorted().toList();
            for (Path poolFile : allPools) {
                JsonObject pool = JsonParser.parseString(Files.readString(poolFile)).getAsJsonObject();
                for (JsonElement el : pool.getAsJsonArray("elements")) {
                    JsonObject obj = el.getAsJsonObject().getAsJsonObject("element");
                    if (obj.has("projection")) {
                        Assertions.assertEquals("rigid", obj.get("projection").getAsString(),
                                poolFile.getFileName() + " must use rigid projection");
                    }
                }
            }
        }

        // Verify every grounded .nbt piece has y=0 support under every y=1 non-air column
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");
        try (Stream<Path> walk = Files.walk(structNbtDir)) {
            List<Path> nbtFiles = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".nbt")).sorted().toList();
            for (Path nbtPath : nbtFiles) {
                String fname = nbtPath.getFileName().toString();
                if ("empty.nbt".equals(fname) || "kumo_sky_bridge.nbt".equals(fname)) {
                    continue;
                }
                net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                        nbtPath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                net.minecraft.nbt.ListTag palette = rootTag.getListOrEmpty("palette");
                java.util.Set<Integer> airStates = new java.util.HashSet<>();
                for (int i = 0; i < palette.size(); i++) {
                    String bName = palette.getCompoundOrEmpty(i).getStringOr("Name", "");
                    if ("minecraft:air".equals(bName) || "minecraft:cave_air".equals(bName) || "minecraft:void_air".equals(bName)) {
                        airStates.add(i);
                    }
                }
                java.util.Set<Long> y0 = new java.util.HashSet<>();
                java.util.Set<Long> y1 = new java.util.HashSet<>();
                net.minecraft.nbt.ListTag blocks = rootTag.getListOrEmpty("blocks");
                for (int i = 0; i < blocks.size(); i++) {
                    net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
                    if (airStates.contains(b.getIntOr("state", -1))) {
                        continue;
                    }
                    net.minecraft.nbt.ListTag pos = b.getListOrEmpty("pos");
                    int x = pos.getIntOr(0, 0);
                    int y = pos.getIntOr(1, 0);
                    int z = pos.getIntOr(2, 0);
                    long key = (((long) x) << 32) | (z & 0xffffffffL);
                    if (y == 0) y0.add(key);
                    else if (y == 1) y1.add(key);
                }
                y1.removeAll(y0);
                Assertions.assertTrue(y1.isEmpty(),
                        fname + " has " + y1.size() + " column(s) with y=1 blocks lacking y=0 foundation support");
            }
        }
    }

    @Test
    public void testFifthRevisionWaterFramingAndValleyMonumentChest() throws IOException {
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");

        // 1. Kiri water structures must not leave unframed boundary water at x=0/sx-1/z=0/sz-1
        for (String kiriWaterFile : List.of("kiri_bridge.nbt", "kiri_gate.nbt")) {
            net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                    structNbtDir.resolve(kiriWaterFile), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            net.minecraft.nbt.ListTag sizeTag = rootTag.getListOrEmpty("size");
            int sx = sizeTag.getIntOr(0, 0);
            int sz = sizeTag.getIntOr(2, 0);
            net.minecraft.nbt.ListTag palette = rootTag.getListOrEmpty("palette");
            int waterState = -1;
            for (int i = 0; i < palette.size(); i++) {
                if ("minecraft:water".equals(palette.getCompoundOrEmpty(i).getStringOr("Name", ""))) {
                    waterState = i;
                    break;
                }
            }
            Assertions.assertTrue(waterState >= 0, kiriWaterFile + " should still contain framed water");
            net.minecraft.nbt.ListTag blocks = rootTag.getListOrEmpty("blocks");
            for (int i = 0; i < blocks.size(); i++) {
                net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
                if (b.getIntOr("state", -1) != waterState) continue;
                net.minecraft.nbt.ListTag pos = b.getListOrEmpty("pos");
                int x = pos.getIntOr(0, 0);
                int z = pos.getIntOr(2, 0);
                Assertions.assertTrue(x > 0 && x < sx - 1 && z > 0 && z < sz - 1,
                        kiriWaterFile + " has unframed boundary water at (" + x + "," + z + ")");
            }
        }

        // 2. Hashirama statue uses minimalist palette (no gold/emerald/copper clutter) and includes visible chest
        for (String statueFile : List.of("valley_hashirama_statue.nbt", "valley_madara_statue.nbt")) {
            net.minecraft.nbt.CompoundTag rootTag = net.minecraft.nbt.NbtIo.readCompressed(
                    structNbtDir.resolve(statueFile), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            net.minecraft.nbt.ListTag palette = rootTag.getListOrEmpty("palette");
            int chestState = -1;
            for (int i = 0; i < palette.size(); i++) {
                String bName = palette.getCompoundOrEmpty(i).getStringOr("Name", "");
                if ("minecraft:chest".equals(bName)) {
                    chestState = i;
                }
                if ("valley_hashirama_statue.nbt".equals(statueFile)) {
                    Assertions.assertFalse(
                            "minecraft:gold_block".equals(bName)
                                    || "minecraft:emerald_block".equals(bName)
                                    || "minecraft:copper_block".equals(bName),
                            "valley_hashirama_statue.nbt should use minimalist palette without " + bName);
                }
            }
            Assertions.assertTrue(chestState >= 0, statueFile + " must contain a visible chest");
            boolean foundLootChest = false;
            net.minecraft.nbt.ListTag blocks = rootTag.getListOrEmpty("blocks");
            for (int i = 0; i < blocks.size(); i++) {
                net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
                if (b.getIntOr("state", -1) == chestState) {
                    String loot = b.getCompoundOrEmpty("nbt").getStringOr("LootTable", "");
                    if ("shinobi:chests/valley_of_the_end".equals(loot)) {
                        foundLootChest = true;
                        break;
                    }
                }
            }
            Assertions.assertTrue(foundLootChest, statueFile + " chest must reference shinobi:chests/valley_of_the_end");
        }
    }

    @Test
    public void testMyobokuzanEnlargedDimensionsAndHighlandSurfaceY() throws IOException {
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");

        net.minecraft.nbt.CompoundTag sanctuaryTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("myobokuzan_sanctuary.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag sanctuarySize = sanctuaryTag.getListOrEmpty("size");
        Assertions.assertEquals(3, sanctuarySize.size());
        int sx = sanctuarySize.getIntOr(0, 0);
        int sy = sanctuarySize.getIntOr(1, 0);
        int sz = sanctuarySize.getIntOr(2, 0);
        Assertions.assertTrue(sx >= 40 && sy >= 28 && sz >= 40,
                "myobokuzan_sanctuary.nbt must be at least 40x28x40, got " + sx + "x" + sy + "x" + sz);

        net.minecraft.nbt.CompoundTag toriiTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("myobokuzan_torii.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag toriiSize = toriiTag.getListOrEmpty("size");
        Assertions.assertEquals(3, toriiSize.size());
        int tx = toriiSize.getIntOr(0, 0);
        int ty = toriiSize.getIntOr(1, 0);
        int tz = toriiSize.getIntOr(2, 0);
        Assertions.assertTrue(tx >= 30 && ty >= 20 && tz >= 28,
                "myobokuzan_torii.nbt must be at least 30x20x28, got " + tx + "x" + ty + "x" + tz);

        Path shrineJsonPath = DATA_DIR.resolve("shinobi/worldgen/structure/myobokuzan_shrine.json");
        JsonObject shrineJson = JsonParser.parseString(Files.readString(shrineJsonPath)).getAsJsonObject();
        Assertions.assertTrue(shrineJson.has("min_surface_y") && shrineJson.get("min_surface_y").getAsInt() >= 70,
                "myobokuzan_shrine.json must specify min_surface_y >= 70");
    }

    @Test
    public void testUchihaShrineEnlargedDimensions() throws IOException {
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");

        net.minecraft.nbt.CompoundTag shrineTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("uchiha_shrine.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag shrineSize = shrineTag.getListOrEmpty("size");
        Assertions.assertEquals(3, shrineSize.size());
        int sx = shrineSize.getIntOr(0, 0);
        int sy = shrineSize.getIntOr(1, 0);
        int sz = shrineSize.getIntOr(2, 0);
        Assertions.assertTrue(sx >= 35 && sy >= 26 && sz >= 35,
                "uchiha_shrine.nbt must be at least 35x26x35, got " + sx + "x" + sy + "x" + sz);

        net.minecraft.nbt.CompoundTag courtyardTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("uchiha_courtyard.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag courtyardSize = courtyardTag.getListOrEmpty("size");
        Assertions.assertEquals(3, courtyardSize.size());
        int tx = courtyardSize.getIntOr(0, 0);
        int ty = courtyardSize.getIntOr(1, 0);
        int tz = courtyardSize.getIntOr(2, 0);
        Assertions.assertTrue(tx >= 27 && ty >= 18 && tz >= 23,
                "uchiha_courtyard.nbt must be at least 27x18x23, got " + tx + "x" + ty + "x" + tz);
    }

    @Test
    public void testUchihaShrineStaircaseClearanceCrestAndNoCrimsonStem() throws IOException {
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");
        net.minecraft.nbt.CompoundTag shrineTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("uchiha_shrine.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());

        net.minecraft.nbt.ListTag palette = shrineTag.getListOrEmpty("palette");
        java.util.Set<String> paletteNames = new java.util.HashSet<>();
        java.util.List<String> stateIdToName = new java.util.ArrayList<>(palette.size());
        for (int i = 0; i < palette.size(); i++) {
            String blockName = palette.getCompoundOrEmpty(i).getStringOr("Name", "");
            paletteNames.add(blockName);
            stateIdToName.add(blockName);
        }

        Assertions.assertTrue(paletteNames.contains("minecraft:red_concrete"),
                "uchiha_shrine.nbt must use minecraft:red_concrete for Uchiha crest");
        Assertions.assertTrue(paletteNames.contains("minecraft:white_concrete"),
                "uchiha_shrine.nbt must use minecraft:white_concrete for Uchiha crest");
        Assertions.assertTrue(paletteNames.contains("minecraft:black_concrete"),
                "uchiha_shrine.nbt must use minecraft:black_concrete for Uchiha crest");
        Assertions.assertFalse(paletteNames.contains("minecraft:crimson_stem"),
                "uchiha_shrine.nbt must not contain Nether minecraft:crimson_stem");

        net.minecraft.nbt.CompoundTag courtyardTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("uchiha_courtyard.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag courtyardPalette = courtyardTag.getListOrEmpty("palette");
        for (int i = 0; i < courtyardPalette.size(); i++) {
            String blockName = courtyardPalette.getCompoundOrEmpty(i).getStringOr("Name", "");
            Assertions.assertFalse("minecraft:crimson_stem".equals(blockName),
                    "uchiha_courtyard.nbt must not contain Nether minecraft:crimson_stem");
        }

        // Verify 3-wide staircase entrance & shaft (x=27..29, z=18..25, y=6..11) is 100% air
        // and verify white handle + black border on the Uchiha floor crest (y=5, x=18, z=19..21)
        net.minecraft.nbt.ListTag blocks = shrineTag.getListOrEmpty("blocks");
        int floorWhiteHandleCount = 0;
        for (int i = 0; i < blocks.size(); i++) {
            net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
            net.minecraft.nbt.ListTag pos = b.getListOrEmpty("pos");
            int x = pos.getIntOr(0, -1);
            int y = pos.getIntOr(1, -1);
            int z = pos.getIntOr(2, -1);
            int stateIdx = b.getIntOr("state", -1);
            String blockName = (stateIdx >= 0 && stateIdx < stateIdToName.size()) ? stateIdToName.get(stateIdx) : "";
            if (x >= 27 && x <= 29 && z >= 18 && z <= 25 && y >= 6 && y <= 11) {
                Assertions.assertEquals("minecraft:air", blockName,
                        "Uchiha Shrine staircase clearance (x=27..29, z=18..25, y=6..11) blocked at ("
                                + x + "," + y + "," + z + ") by " + blockName);
            }
            if (y == 5 && x == 18 && z >= 19 && z <= 21) {
                Assertions.assertEquals("minecraft:white_concrete", blockName,
                        "Uchiha floor crest handle at (18,5," + z + ") must be white_concrete");
                floorWhiteHandleCount++;
            }
            if (y == 5 && ((x == 17 || x == 19) && z >= 19 && z <= 21 || (x == 18 && z == 22))) {
                Assertions.assertEquals("minecraft:black_concrete", blockName,
                        "Uchiha floor crest handle border at (" + x + ",5," + z + ") must be black_concrete");
            }
        }
        Assertions.assertEquals(3, floorWhiteHandleCount,
                "Expected 3-block white handle on Uchiha Shrine floor crest");
    }

    @Test
    public void testAkatsukiHideoutEnlargedDimensionsAndVaultChests() throws IOException {
        Path structNbtDir = DATA_DIR.resolve("shinobi/structure");

        net.minecraft.nbt.CompoundTag hideoutTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("akatsuki_hideout.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag hideoutSize = hideoutTag.getListOrEmpty("size");
        Assertions.assertEquals(3, hideoutSize.size());
        int hx = hideoutSize.getIntOr(0, 0);
        int hy = hideoutSize.getIntOr(1, 0);
        int hz = hideoutSize.getIntOr(2, 0);
        Assertions.assertTrue(hx >= 37 && hy >= 26 && hz >= 37,
                "akatsuki_hideout.nbt must be at least 37x26x37, got " + hx + "x" + hy + "x" + hz);

        net.minecraft.nbt.CompoundTag canyonTag = net.minecraft.nbt.NbtIo.readCompressed(
                structNbtDir.resolve("akatsuki_canyon.nbt"),
                net.minecraft.nbt.NbtAccounter.unlimitedHeap());
        net.minecraft.nbt.ListTag canyonSize = canyonTag.getListOrEmpty("size");
        Assertions.assertEquals(3, canyonSize.size());
        int cx = canyonSize.getIntOr(0, 0);
        int cy = canyonSize.getIntOr(1, 0);
        int cz = canyonSize.getIntOr(2, 0);
        Assertions.assertTrue(cx >= 27 && cy >= 16 && cz >= 23,
                "akatsuki_canyon.nbt must be at least 27x16x23, got " + cx + "x" + cy + "x" + cz);

        net.minecraft.nbt.ListTag palette = hideoutTag.getListOrEmpty("palette");
        int chestState = -1;
        for (int i = 0; i < palette.size(); i++) {
            if ("minecraft:chest".equals(palette.getCompoundOrEmpty(i).getStringOr("Name", ""))) {
                chestState = i;
                break;
            }
        }
        Assertions.assertTrue(chestState >= 0, "akatsuki_hideout.nbt must include loot chests");

        int lootChests = 0;
        net.minecraft.nbt.ListTag blocks = hideoutTag.getListOrEmpty("blocks");
        for (int i = 0; i < blocks.size(); i++) {
            net.minecraft.nbt.CompoundTag b = blocks.getCompoundOrEmpty(i);
            if (b.getIntOr("state", -1) == chestState) {
                String loot = b.getCompoundOrEmpty("nbt").getStringOr("LootTable", "");
                if ("shinobi:chests/akatsuki_hideout".equals(loot)) {
                    lootChests++;
                }
            }
        }
        Assertions.assertTrue(lootChests >= 3,
                "akatsuki_hideout.nbt must contain at least 3 akatsuki_hideout loot chests, found " + lootChests);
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
