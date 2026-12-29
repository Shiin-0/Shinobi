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
 * Audits terrain anchoring, water framing, and landmark-specific dimensions and features (Myobokuzan, Uchiha Shrine, Akatsuki Hideout).
 */
public class WorldgenLandmarkAuditTest {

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

}
