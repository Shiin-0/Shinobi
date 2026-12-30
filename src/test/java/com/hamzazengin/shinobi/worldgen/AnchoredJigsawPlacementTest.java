package com.hamzazengin.shinobi.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Unit tests for overhead terrain clearing, water/lava filtering, vertical shift, structure-set JSONs, and chunk boundary helpers.
 */
public class AnchoredJigsawPlacementTest {

    @BeforeAll
    static void bootstrapRegistries() {
        AnchoredJigsawTestFixture.bootstrapRegistries();
    }

    @Test
    public void testNaturalOverhangBlockClassification() {
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STONE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.TERRACOTTA.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                        net.minecraft.resources.Identifier.withDefaultNamespace("orange_terracotta")).defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.RED_SAND.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.SANDSTONE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DIRT.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.GRASS_BLOCK.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.ANDESITE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.DEEPSLATE.defaultBlockState()));
        Assertions.assertTrue(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.IRON_ORE.defaultBlockState()));

        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.AIR.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_PLANKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.STONE_BRICKS.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.OAK_FENCE.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isNaturalOverhangBlock(Blocks.LANTERN.defaultBlockState()));
    }

    @Test
    public void testWaterEdgeFramingHelper() {
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();

        // Basin water adjacent to air should be framed
        Assertions.assertTrue(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, air, stone, stone, 65, 60));
        // Bottom layer of a 2-deep pool (y <= minY + 6, water above) should still be framed
        Assertions.assertTrue(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, water, stone, stone, 65, 60));

        // Adjacent water-to-water (jigsaw river connection) must stay open
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, water, air, stone, stone, 65, 60));
        // Already framed by solid block
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, stone, air, stone, stone, 65, 60));
        // Non-water source block
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(stone, air, air, stone, stone, 65, 60));
        // Waterfall cascade (y > minY + 6 with water above/below) must not be bricked up
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, water, water, stone, 80, 60));
        // Water directly below neighbor air (waterfall splash) must not be sealed
        Assertions.assertFalse(AnchoredJigsawStructure.isWaterEdgeToFrame(water, air, air, stone, water, 65, 60));
    }

    @Test
    public void testAllStructureJsonsUseExpectedTerrainAdaptation() throws IOException {
        Path structureDir = Path.of("src/main/resources/data/shinobi/worldgen/structure");
        Assertions.assertTrue(Files.isDirectory(structureDir), "Expected structure directory at " + structureDir);

        List<Path> jsonFiles;
        try (Stream<Path> paths = Files.list(structureDir)) {
            jsonFiles = paths.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }

        List<String> noneAdaptationFiles = List.of(
                "kiri_village.json",
                "valley_of_the_end.json"
        );
        Assertions.assertEquals(10, jsonFiles.size(), "Expected 10 structure JSON files");
        for (Path jsonFile : jsonFiles) {
            String content = Files.readString(jsonFile);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            Assertions.assertTrue(obj.has("terrain_adaptation"), "Missing terrain_adaptation in " + jsonFile.getFileName());
            String fileName = jsonFile.getFileName().toString();
            String expected = "kumo_village.json".equals(fileName)
                    ? "beard_box"
                    : (noneAdaptationFiles.contains(fileName) ? "none" : "beard_thin");
            Assertions.assertEquals(expected, obj.get("terrain_adaptation").getAsString(),
                    "Expected terrain_adaptation=" + expected + " in " + fileName);
        }
    }

    @Test
    public void testWaterAndLavaDetectionHelpers() {
        Assertions.assertTrue(AnchoredJigsawStructure.isLavaBlock(Blocks.LAVA.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isLavaBlock(Blocks.WATER.defaultBlockState()));
        Assertions.assertFalse(AnchoredJigsawStructure.isLavaBlock(Blocks.STONE.defaultBlockState()));

        // Strict center water check when allowShallowWater == false (depth must be 0)
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectCenterWater(false, 64, 64));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectCenterWater(false, 65, 64));

        // Shallow water allowed up to 6 blocks when allowShallowWater == true
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectCenterWater(true, 68, 62));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectCenterWater(true, 69, 62));

        // Perimeter sample rejection threshold (deepWaterLimit = 1 when allowShallowWater == false)
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectWaterSample(64, 64, 1));
        Assertions.assertFalse(AnchoredJigsawStructure.shouldRejectWaterSample(65, 64, 1));
        Assertions.assertTrue(AnchoredJigsawStructure.shouldRejectWaterSample(66, 64, 1));
    }

    @Test
    public void testComputeSafeVerticalShift() {
        int seaLevel = 62;

        // Never shift downward negatively when already above seaLevel + 1
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-10, 75, seaLevel, false));
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-1, 63, seaLevel, false));

        // Clamp positive upward shifts to [0, 4]
        Assertions.assertEquals(2, AnchoredJigsawStructure.computeSafeVerticalShift(2, 70, seaLevel, false));
        Assertions.assertEquals(4, AnchoredJigsawStructure.computeSafeVerticalShift(8, 70, seaLevel, false));

        // Lift structures at or below seaLevel up to seaLevel + 1 (63)
        Assertions.assertEquals(1, AnchoredJigsawStructure.computeSafeVerticalShift(0, 62, seaLevel, false));
        Assertions.assertEquals(4, AnchoredJigsawStructure.computeSafeVerticalShift(-5, 59, seaLevel, false));
        Assertions.assertEquals(3, AnchoredJigsawStructure.computeSafeVerticalShift(1, 60, seaLevel, false));

        // Preserve valley_of_the_end sunken offset (no sea-level lift, still no downward burial)
        Assertions.assertEquals(0, AnchoredJigsawStructure.computeSafeVerticalShift(-5, 58, seaLevel, true));
        Assertions.assertEquals(2, AnchoredJigsawStructure.computeSafeVerticalShift(2, 58, seaLevel, true));
    }

    @Test
    public void testClearOverheadNaturalTerrainWithoutAirGapAndTerracedBorder() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> blocks.getOrDefault(((BlockPos) args[0]).immutable(), Blocks.AIR.defaultBlockState());
                    case "setBlock" -> {
                        blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                        yield true;
                    }
                    default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                });

        BoundingBox chunkBox = new BoundingBox(0, 0, 0, 15, 255, 15);
        BoundingBox pieceBox = new BoundingBox(5, 60, 5, 8, 65, 8);

        // Place structure roof at y = 65 (no air gap between roof and natural overhang)
        blocks.put(new BlockPos(6, 65, 6), Blocks.OAK_PLANKS.defaultBlockState());
        // Terracotta and stone sitting directly on pieceBox.maxY() + 1 = 66 with NO air gap
        blocks.put(new BlockPos(6, 66, 6), Blocks.TERRACOTTA.defaultBlockState());
        blocks.put(new BlockPos(6, 67, 6), Blocks.STONE.defaultBlockState());
        // Floating water above pieceBox.maxY()
        blocks.put(new BlockPos(6, 68, 6), Blocks.WATER.defaultBlockState());

        // Organic Euclidean border at dist = 1 (x = 4, z = 6): clears from minY + 3 + round(1.0 * 1.65) = 65 upward
        blocks.put(new BlockPos(4, 64, 6), Blocks.DIRT.defaultBlockState());
        blocks.put(new BlockPos(4, 65, 6), Blocks.TERRACOTTA.defaultBlockState());
        blocks.put(new BlockPos(4, 66, 6), Blocks.STONE.defaultBlockState());

        // Organic Euclidean border at dist = 2 (x = 3, z = 6): clears from minY + 3 + round(2.0 * 1.65) + organicNoise upward
        blocks.put(new BlockPos(3, 64, 6), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(3, 65, 6), Blocks.STONE.defaultBlockState());
        blocks.put(new BlockPos(3, 66, 6), Blocks.STONE.defaultBlockState());

        int[][] baseYs = new int[4][4];
        for (int xi = 0; xi < 4; xi++) {
            for (int zi = 0; zi < 4; zi++) {
                baseYs[xi][zi] = 60;
            }
        }

        AnchoredJigsawStructure.clearOverheadNaturalTerrain(
                level,
                new BlockPos.MutableBlockPos(),
                chunkBox,
                new PiecesContainer(List.of()),
                null,
                pieceBox,
                5, 8, 5, 8,
                65,
                256,
                baseYs
        );

        // Roof preserved, direct-contact overhang and water cleared despite zero air gap
        Assertions.assertEquals(Blocks.OAK_PLANKS, blocks.get(new BlockPos(6, 65, 6)).getBlock());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 66, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 67, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(6, 68, 6)).isAir());

        // Gentler Euclidean border checks (exposed dirt converts to grass; dist >= 2 applies organic noise)
        Assertions.assertEquals(Blocks.GRASS_BLOCK, blocks.get(new BlockPos(4, 64, 6)).getBlock());
        Assertions.assertTrue(blocks.get(new BlockPos(4, 65, 6)).isAir());
        Assertions.assertTrue(blocks.get(new BlockPos(4, 66, 6)).isAir());
        int expectedStartDist2 = 60 + 3 + (int) Math.round(2.0D * 1.65D)
                + (int) Math.round(StructureFoundationBuilder.computeOrganicNoise(3, 6));
        Assertions.assertEquals(Blocks.STONE, blocks.get(new BlockPos(3, 64, 6)).getBlock());
        if (expectedStartDist2 <= 66) {
            Assertions.assertTrue(blocks.get(new BlockPos(3, 66, 6)).isAir());
        } else {
            Assertions.assertEquals(Blocks.STONE, blocks.get(new BlockPos(3, 66, 6)).getBlock());
        }
    }

    @Test
    public void testSurfaceWithinBounds() {
        Assertions.assertFalse(AnchoredJigsawStructure.isSurfaceWithinBounds(84, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(85, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(120, 85, 200));
        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(200, 85, 200));
        Assertions.assertFalse(AnchoredJigsawStructure.isSurfaceWithinBounds(201, 85, 200));

        Assertions.assertTrue(AnchoredJigsawStructure.isSurfaceWithinBounds(64, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    public void testMyobokuzanShrineJsonHeightAndBiomes() throws IOException {
        Path shrineJson = Path.of("src/main/resources/data/shinobi/worldgen/structure/myobokuzan_shrine.json");
        Assertions.assertTrue(Files.exists(shrineJson), "Expected myobokuzan_shrine.json at " + shrineJson);

        JsonObject obj = JsonParser.parseString(Files.readString(shrineJson)).getAsJsonObject();
        Assertions.assertEquals(70, obj.get("min_surface_y").getAsInt());
        Assertions.assertEquals(22, obj.get("max_height_variance").getAsInt());
        Assertions.assertEquals(24, obj.get("sample_radius").getAsInt());
        Assertions.assertEquals("beard_thin", obj.get("terrain_adaptation").getAsString());

        Assertions.assertEquals("#shinobi:has_structure/myobokuzan_shrine", obj.get("biomes").getAsString());

        Path uchihaJsonPath = Path.of("src/main/resources/data/shinobi/worldgen/structure/uchiha_shrine.json");
        Assertions.assertTrue(Files.exists(uchihaJsonPath), "Expected uchiha_shrine.json at " + uchihaJsonPath);
        JsonObject uchihaObj = JsonParser.parseString(Files.readString(uchihaJsonPath)).getAsJsonObject();
        Assertions.assertEquals(112, uchihaObj.get("max_distance_from_center").getAsInt());
        Assertions.assertEquals(24, uchihaObj.get("sample_radius").getAsInt());
        Assertions.assertEquals(14, uchihaObj.get("max_height_variance").getAsInt());
        Assertions.assertEquals(40, uchihaObj.get("max_foundation_depth").getAsInt());
        Assertions.assertEquals("beard_thin", uchihaObj.get("terrain_adaptation").getAsString());
    }

    @Test
    public void testSplitCrossExcludedStructureSetsDecodeCleanly() throws IOException {
        Path setDir = Path.of("src/main/resources/data/shinobi/worldgen/structure_set");
        Assertions.assertFalse(Files.exists(setDir.resolve("shinobi_structures.json")),
                "Legacy shinobi_structures.json must be removed");

        Path villagesPath = setDir.resolve("shinobi_villages.json");
        Path landmarksPath = setDir.resolve("shinobi_landmarks.json");
        Assertions.assertTrue(Files.isRegularFile(villagesPath), "Expected shinobi_villages.json at " + villagesPath);
        Assertions.assertTrue(Files.isRegularFile(landmarksPath), "Expected shinobi_landmarks.json at " + landmarksPath);

        HolderGetter<Structure> structureGetter = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Structure>> get(ResourceKey<Structure> key) {
                return Optional.of(Holder.Reference.createStandAlone(this, key));
            }

            @Override
            public Optional<HolderSet.Named<Structure>> get(TagKey<Structure> tagKey) {
                return Optional.of(HolderSet.emptyNamed(this, tagKey));
            }
        };
        HolderGetter<StructureSet> structureSetGetter = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<StructureSet>> get(ResourceKey<StructureSet> key) {
                return Optional.of(Holder.Reference.createStandAlone(this, key));
            }

            @Override
            public Optional<HolderSet.Named<StructureSet>> get(TagKey<StructureSet> tagKey) {
                return Optional.of(HolderSet.emptyNamed(this, tagKey));
            }
        };
        HolderGetter<Biome> biomeGetter = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Biome>> get(ResourceKey<Biome> key) {
                return Optional.of(Holder.Reference.createStandAlone(this, key));
            }

            @Override
            public Optional<HolderSet.Named<Biome>> get(TagKey<Biome> tagKey) {
                return Optional.of(HolderSet.emptyNamed(this, tagKey));
            }
        };
        RegistryOps<JsonElement> registryOps = RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @SuppressWarnings("unchecked")
            @Override
            public <T> Optional<HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> registryKey) {
                if (Registries.STRUCTURE.equals(registryKey)) {
                    return Optional.of((HolderGetter<T>) structureGetter);
                }
                if (Registries.STRUCTURE_SET.equals(registryKey)) {
                    return Optional.of((HolderGetter<T>) structureSetGetter);
                }
                if (Registries.BIOME.equals(registryKey)) {
                    return Optional.of((HolderGetter<T>) biomeGetter);
                }
                return Optional.empty();
            }
        });

        JsonElement villagesJson = JsonParser.parseString(Files.readString(villagesPath));
        DataResult<StructureSet> villagesResult = StructureSet.DIRECT_CODEC.parse(registryOps, villagesJson);
        Assertions.assertTrue(villagesResult.result().isPresent(),
                "Failed to decode shinobi_villages.json via StructureSet.DIRECT_CODEC: "
                        + villagesResult.error().map(DataResult.Error::message).orElse(""));
        StructureSet villages = villagesResult.result().get();
        Assertions.assertEquals(5, villages.structures().size());
        Assertions.assertInstanceOf(RandomSpreadStructurePlacement.class, villages.placement());
        RandomSpreadStructurePlacement villagePlacement = (RandomSpreadStructurePlacement) villages.placement();
        Assertions.assertEquals(46, villagePlacement.spacing());
        Assertions.assertEquals(20, villagePlacement.separation());
        JsonObject villageExclusion = villagesJson.getAsJsonObject().getAsJsonObject("placement").getAsJsonObject("exclusion_zone");
        Assertions.assertEquals(10, villageExclusion.get("chunk_count").getAsInt());
        Assertions.assertEquals("minecraft:villages", villageExclusion.get("other_set").getAsString());

        JsonElement landmarksJson = JsonParser.parseString(Files.readString(landmarksPath));
        DataResult<StructureSet> landmarksResult = StructureSet.DIRECT_CODEC.parse(registryOps, landmarksJson);
        Assertions.assertTrue(landmarksResult.result().isPresent(),
                "Failed to decode shinobi_landmarks.json via StructureSet.DIRECT_CODEC: "
                        + landmarksResult.error().map(DataResult.Error::message).orElse(""));
        StructureSet landmarks = landmarksResult.result().get();
        Assertions.assertEquals(4, landmarks.structures().size());
        Assertions.assertInstanceOf(RandomSpreadStructurePlacement.class, landmarks.placement());
        RandomSpreadStructurePlacement landmarkPlacement = (RandomSpreadStructurePlacement) landmarks.placement();
        Assertions.assertEquals(52, landmarkPlacement.spacing());
        Assertions.assertEquals(22, landmarkPlacement.separation());
        JsonObject landmarkExclusion = landmarksJson.getAsJsonObject().getAsJsonObject("placement").getAsJsonObject("exclusion_zone");
        Assertions.assertEquals(12, landmarkExclusion.get("chunk_count").getAsInt());
        Assertions.assertEquals("shinobi:shinobi_villages", landmarkExclusion.get("other_set").getAsString());

        Path valleyPath = setDir.resolve("valley_of_the_end.json");
        Assertions.assertTrue(Files.isRegularFile(valleyPath), "Expected valley_of_the_end.json at " + valleyPath);
        JsonElement valleyJson = JsonParser.parseString(Files.readString(valleyPath));
        DataResult<StructureSet> valleyResult = StructureSet.DIRECT_CODEC.parse(registryOps, valleyJson);
        Assertions.assertTrue(valleyResult.result().isPresent(),
                "Failed to decode valley_of_the_end.json via StructureSet.DIRECT_CODEC: "
                        + valleyResult.error().map(DataResult.Error::message).orElse(""));
        StructureSet valley = valleyResult.result().get();
        Assertions.assertEquals(1, valley.structures().size());
        Assertions.assertInstanceOf(ConcentricRingsStructurePlacement.class, valley.placement());
        ConcentricRingsStructurePlacement valleyPlacement = (ConcentricRingsStructurePlacement) valley.placement();
        Assertions.assertEquals(32, valleyPlacement.distance());
        Assertions.assertEquals(3, valleyPlacement.spread());
        Assertions.assertEquals(128, valleyPlacement.count());
    }

    @Test
    public void testExpandedChunkBoundaryIntersectionHelper() {
        BoundingBox pieceBox = new BoundingBox(16, 60, 16, 31, 90, 31);
        BoundingBox adjacentChunk = new BoundingBox(0, 0, 16, 15, 255, 31);
        BoundingBox farChunk = new BoundingBox(-16, 0, 16, -1, 255, 31);
        BoundingBox verticalDisjointChunk = new BoundingBox(0, 100, 16, 15, 255, 31);

        // Piece does not intersect adjacentChunk directly, but does when expanded by PERIMETER_MAX_RADIUS (10)
        Assertions.assertFalse(pieceBox.intersects(adjacentChunk));
        Assertions.assertTrue(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, adjacentChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));

        // Chunk 17 blocks away is outside PERIMETER_MAX_RADIUS
        Assertions.assertFalse(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, farChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));

        // Vertically disjoint chunk must not intersect
        Assertions.assertFalse(AnchoredJigsawStructure.intersectsExpandedHorizontal(
                pieceBox, verticalDisjointChunk, AnchoredJigsawStructure.PERIMETER_MAX_RADIUS));
    }

    @Test
    public void testIwaVillageBiomeTagExcludesMeadow() throws IOException {
        Path tagPath = Path.of("src/main/resources/data/shinobi/tags/worldgen/biome/has_structure/iwa_village.json");
        Assertions.assertTrue(Files.exists(tagPath), "Expected iwa_village biome tag at " + tagPath);

        JsonObject obj = JsonParser.parseString(Files.readString(tagPath)).getAsJsonObject();
        List<String> values = obj.getAsJsonArray("values").asList().stream()
                .map(JsonElement::getAsString)
                .toList();
        Assertions.assertFalse(values.contains("minecraft:meadow"), "iwa_village must not spawn in minecraft:meadow");
        Assertions.assertTrue(values.contains("minecraft:stony_peaks"));
        Assertions.assertTrue(values.contains("minecraft:windswept_hills"));
        Assertions.assertTrue(values.contains("minecraft:windswept_gravelly_hills"));
        Assertions.assertTrue(values.contains("minecraft:badlands"));
        Assertions.assertTrue(values.contains("minecraft:eroded_badlands"));
        Assertions.assertTrue(values.contains("minecraft:wooded_badlands"));
    }

}
