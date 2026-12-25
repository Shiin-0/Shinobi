package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaDataSerializer;
import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for Stage 3: packaging hygiene, compatibility contracts, and NBT schema versioning.
 */
class Stage3PackagingAndHygieneTest {

    @Test
    @DisplayName("NinjaDataSerializer stamps dataVersion=1 on serialize and round-trips cleanly")
    void serializerWritesCurrentDataVersionAndRoundTrips() {
        NinjaData original = new NinjaData();
        original.setRawRank("CHUNIN");
        original.setRawClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        original.setRawMaxChakra(250.0F);
        original.setRawChakra(175.5F);
        original.setRawMaxStamina(180.0F);
        original.setRawStamina(90.0F);
        original.getJutsuMasteryMap().put(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball"), 120);

        CompoundTag nbt = new CompoundTag();
        NinjaDataSerializer.serializeNBT(original, nbt);

        assertTrue(nbt.contains(NinjaDataSerializer.DATA_VERSION_TAG));
        assertEquals(NinjaDataSerializer.CURRENT_DATA_VERSION,
                nbt.getIntOr(NinjaDataSerializer.DATA_VERSION_TAG, -1));

        NinjaData loaded = new NinjaData();
        NinjaDataSerializer.deserializeNBT(loaded, nbt);

        assertEquals("CHUNIN", loaded.getRank());
        assertEquals("uchiha", loaded.getClan().getPath());
        assertEquals(175.5F, loaded.getChakra(), 0.001F);
        assertEquals(90.0F, loaded.getStamina(), 0.001F);
        assertEquals(120, loaded.getJutsuMasteryMap()
                .get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball")));
    }

    @Test
    @DisplayName("Unversioned legacy v0 NBT migrates to v1 without mutating input tag")
    void legacyV0NbtMigratesWithoutMutatingSource() {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("rank", "GENIN");
        legacy.putString("clan", "shinobi:hyuga");
        legacy.putFloat("maxChakra", 200.0F);
        legacy.putFloat("chakra", 88.0F);
        legacy.putFloat("maxStamina", 150.0F);
        legacy.putFloat("stamina", 77.0F);

        CompoundTag migrated = NinjaDataSerializer.migrateTag(legacy, 0);
        assertNotSame(legacy, migrated);
        assertFalse(legacy.contains(NinjaDataSerializer.DATA_VERSION_TAG),
                "migrateTag must not mutate the source CompoundTag in-place");
        assertEquals(NinjaDataSerializer.CURRENT_DATA_VERSION,
                migrated.getIntOr(NinjaDataSerializer.DATA_VERSION_TAG, -1));

        NinjaData loaded = new NinjaData();
        NinjaDataSerializer.deserializeNBT(loaded, legacy);
        assertFalse(legacy.contains(NinjaDataSerializer.DATA_VERSION_TAG));
        assertEquals("GENIN", loaded.getRank());
        assertEquals("hyuga", loaded.getClan().getPath());
        assertEquals(88.0F, loaded.getChakra(), 0.001F);
        assertEquals(77.0F, loaded.getStamina(), 0.001F);
    }

    @Test
    @DisplayName("Future NBT dataVersion loads known fields safely without crashing")
    void futureDataVersionLoadsBestEffort() {
        CompoundTag future = new CompoundTag();
        future.putInt(NinjaDataSerializer.DATA_VERSION_TAG, NinjaDataSerializer.CURRENT_DATA_VERSION + 98);
        future.putString("rank", "JONIN");
        future.putFloat("maxChakra", 300.0F);
        future.putFloat("chakra", 123.0F);
        future.putString("unknownFutureField", "ignored");

        NinjaData loaded = new NinjaData();
        NinjaDataSerializer.deserializeNBT(loaded, future);

        assertEquals("JONIN", loaded.getRank());
        assertEquals(123.0F, loaded.getChakra(), 0.001F);
    }

    @Test
    @DisplayName("Accessory regen multiplier clamps negative values and applies positive bonuses")
    void accessoryRegenMultiplierWorks() {
        assertEquals(1.0F, ChakraStaminaLogic.getAccessoryRegenMultiplier(-0.25F), 0.0001F);
        assertEquals(1.0F, ChakraStaminaLogic.getAccessoryRegenMultiplier(0.0F), 0.0001F);
        assertEquals(1.20F, ChakraStaminaLogic.getAccessoryRegenMultiplier(0.20F), 0.0001F);
        assertFalse(ShinobiCompat.isCuriosLoaded());
        assertFalse(ShinobiCompat.isAccessoriesLoaded());
    }

    @Test
    @DisplayName("Every guide locale contains only markdown chapters referenced by its index.json")
    void guideLocalesHaveNoOrphanMarkdownFiles() throws IOException {
        Path guideRoot = Path.of("src/main/resources/assets/shinobi/guide");
        assertTrue(Files.isDirectory(guideRoot), "guide root directory must exist");

        try (Stream<Path> locales = Files.list(guideRoot)) {
            for (Path locDir : locales.filter(Files::isDirectory).toList()) {
                Path indexPath = locDir.resolve("index.json");
                assertTrue(Files.isRegularFile(indexPath), "missing index.json in " + locDir);
                JsonObject indexJson = JsonParser.parseString(Files.readString(indexPath, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                JsonArray chapters = indexJson.getAsJsonArray("chapters");
                Set<String> referenced = new HashSet<>();
                for (JsonElement elem : chapters) {
                    String file = elem.getAsJsonObject().get("file").getAsString();
                    referenced.add(file);
                    assertTrue(Files.isRegularFile(locDir.resolve(file)),
                            "missing chapter " + file + " in " + locDir);
                }
                try (Stream<Path> mdFiles = Files.list(locDir)) {
                    for (Path md : mdFiles.filter(p -> p.getFileName().toString().endsWith(".md")).toList()) {
                        String name = md.getFileName().toString();
                        assertTrue(referenced.contains(name),
                                "orphan guide markdown " + name + " in " + locDir);
                    }
                }
            }
        }
    }
}
