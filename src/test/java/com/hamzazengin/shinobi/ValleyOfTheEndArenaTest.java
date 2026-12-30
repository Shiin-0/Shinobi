package com.hamzazengin.shinobi;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.endgame.ValleyArenaManager;
import com.hamzazengin.shinobi.endgame.ValleyArenaManager.ActivationRejectReason;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValleyOfTheEndArenaTest {

    private static final Gson GSON = new Gson();
    private static final List<String> ALL_LOCALES = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");

    @AfterEach
    void tearDown() {
        ValleyArenaManager.clearAll();
        ValleyArenaManager.clearSummonHandler();
    }

    @Test
    void valleyLowerRiverContainsExactlyOneValleyAltar() throws IOException {
        Path nbtPath = Path.of("src/main/resources/data/shinobi/structure/valley_lower_river.nbt");
        assertTrue(Files.exists(nbtPath), "valley_lower_river.nbt must exist");

        CompoundTag root = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
        ListTag palette = root.getListOrEmpty("palette");
        int altarPaletteIdx = -1;
        for (int i = 0; i < palette.size(); i++) {
            CompoundTag entry = palette.getCompoundOrEmpty(i);
            if ("shinobi:valley_altar".equals(entry.getStringOr("Name", ""))) {
                altarPaletteIdx = i;
                break;
            }
        }
        assertTrue(altarPaletteIdx >= 0, "valley_lower_river.nbt palette must contain shinobi:valley_altar");

        ListTag blocks = root.getListOrEmpty("blocks");
        int altarCount = 0;
        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.getCompoundOrEmpty(i).getIntOr("state", -1) == altarPaletteIdx) {
                altarCount++;
            }
        }
        assertEquals(1, altarCount, "valley_lower_river.nbt must contain exactly 1 shinobi:valley_altar block");
    }

    @Test
    void valleyStructureAndTagsAreValid() throws IOException {
        Path structurePath = Path.of("src/main/resources/data/shinobi/worldgen/structure/valley_of_the_end.json");
        JsonObject structure = GSON.fromJson(Files.readString(structurePath, StandardCharsets.UTF_8), JsonObject.class);
        assertEquals("#shinobi:has_structure/valley_of_the_end", structure.get("biomes").getAsString());

        Path biomeTagPath = Path.of("src/main/resources/data/shinobi/tags/worldgen/biome/has_structure/valley_of_the_end.json");
        assertTrue(Files.exists(biomeTagPath));
        JsonArray biomeValues = GSON.fromJson(Files.readString(biomeTagPath, StandardCharsets.UTF_8), JsonObject.class)
                .getAsJsonArray("values");
        assertFalse(biomeValues.isEmpty());

        Path structureTagPath = Path.of("src/main/resources/data/shinobi/tags/worldgen/structure/valley_of_the_end.json");
        assertTrue(Files.exists(structureTagPath));
        JsonArray structValues = GSON.fromJson(Files.readString(structureTagPath, StandardCharsets.UTF_8), JsonObject.class)
                .getAsJsonArray("values");
        assertTrue(structValues.toString().contains("shinobi:valley_of_the_end"));

        assertEquals(200, com.hamzazengin.shinobi.item.ValleySealMapItem.SEARCH_RADIUS_CHUNKS,
                "ValleySealMapItem must search 200 chunks to reliably locate Stronghold-rarity Valley of the End");

        Path setPath = Path.of("src/main/resources/data/shinobi/worldgen/structure_set/valley_of_the_end.json");
        assertTrue(Files.exists(setPath), "valley_of_the_end structure_set must exist");
        JsonObject placement = GSON.fromJson(Files.readString(setPath, StandardCharsets.UTF_8), JsonObject.class)
                .getAsJsonObject("placement");
        assertEquals("minecraft:concentric_rings", placement.get("type").getAsString());
        assertEquals(32, placement.get("distance").getAsInt());
        assertEquals(3, placement.get("spread").getAsInt());
        assertEquals(128, placement.get("count").getAsInt());
    }

    @Test
    void valleyArenaBoundsCooldownAndEligibilityRules() {
        BlockPos altar = new BlockPos(100, 64, 200);
        assertTrue(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(148, 64, 248)));
        assertTrue(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(52, 48, 152)));
        assertTrue(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(100, 128, 200)));
        assertFalse(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(149, 64, 200)));
        assertFalse(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(100, 47, 200)));
        assertFalse(ValleyArenaManager.isWithinArenaBounds(altar, new BlockPos(100, 129, 200)));

        assertEquals(ActivationRejectReason.WRONG_DIMENSION,
                ValleyArenaManager.checkActivationEligibility(false, NinjaRank.JONIN, false, false));
        assertEquals(ActivationRejectReason.RANK_TOO_LOW,
                ValleyArenaManager.checkActivationEligibility(true, NinjaRank.CHUNIN, false, false));
        assertEquals(ActivationRejectReason.ARENA_ACTIVE,
                ValleyArenaManager.checkActivationEligibility(true, NinjaRank.JONIN, true, false));
        assertEquals(ActivationRejectReason.ON_COOLDOWN,
                ValleyArenaManager.checkActivationEligibility(true, NinjaRank.JONIN, false, true));
        assertEquals(ActivationRejectReason.NONE,
                ValleyArenaManager.checkActivationEligibility(true, NinjaRank.JONIN, false, false));

        assertTrue(ValleyArenaManager.isCooldownActive(6000L, 5999L));
        assertFalse(ValleyArenaManager.isCooldownActive(6000L, 6000L));

        ValleyArenaManager.markArenaActiveForTesting(Level.OVERWORLD, altar, 100L);
        assertTrue(ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar));
        ValleyArenaManager.onServerStopping(null);
        assertFalse(ValleyArenaManager.isArenaActive(Level.OVERWORLD, altar));
    }

    @Test
    void valleySealMapOfferedInAllFiveVillagesAtHonoredPlus() throws IOException {
        for (String village : List.of("konoha", "suna", "kiri", "kumo", "iwa")) {
            Path tradePath = Path.of("src/main/resources/data/shinobi/sensei_trades/" + village + ".json");
            JsonObject obj = GSON.fromJson(Files.readString(tradePath, StandardCharsets.UTF_8), JsonObject.class);
            boolean found = false;
            for (JsonElement el : obj.getAsJsonArray("offers")) {
                JsonObject offer = el.getAsJsonObject();
                if ("shinobi:valley_seal_map".equals(offer.get("result_item").getAsString())) {
                    assertEquals("HONORED", offer.get("min_tier").getAsString(), village + " tier mismatch");
                    assertEquals("JONIN", offer.get("min_rank").getAsString(), village + " rank mismatch");
                    found = true;
                }
            }
            assertTrue(found, village + ".json must offer shinobi:valley_seal_map");
        }
    }

    @Test
    void phase2AssetsAndTranslationsExistInAllEightLocales() throws IOException {
        for (String rel : List.of(
                "src/main/resources/assets/shinobi/blockstates/valley_altar.json",
                "src/main/resources/assets/shinobi/models/block/valley_altar.json",
                "src/main/resources/assets/shinobi/models/block/valley_altar_active.json",
                "src/main/resources/assets/shinobi/items/valley_altar.json",
                "src/main/resources/assets/shinobi/models/item/valley_altar.json",
                "src/main/resources/assets/shinobi/textures/block/valley_altar_top.png",
                "src/main/resources/assets/shinobi/textures/block/valley_altar_side.png",
                "src/main/resources/assets/shinobi/textures/block/valley_altar_bottom.png",
                "src/main/resources/assets/shinobi/items/valley_seal_map.json",
                "src/main/resources/assets/shinobi/models/item/valley_seal_map.json",
                "src/main/resources/assets/shinobi/textures/item/valley_seal_map.png"
        )) {
            assertTrue(Files.exists(Path.of(rel)), "Missing asset: " + rel);
        }

        List<String> keys = List.of(
                "block.shinobi.valley_altar",
                "item.shinobi.valley_seal_map",
                "item.shinobi.valley_seal_map.filled",
                "item.shinobi.valley_seal_map.desc",
                "item.shinobi.valley_seal_map.hint",
                "shinobi.valley.altar.preview",
                "shinobi.valley.altar.need_seal",
                "shinobi.valley.altar.cooldown",
                "shinobi.command.arena.status",
                "shinobi.command.arena.reset"
        );
        for (String loc : ALL_LOCALES) {
            Path path = Path.of("src/main/resources/assets/shinobi/lang/" + loc + ".json");
            JsonObject obj = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonObject.class);
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing '" + key + "' in " + loc + ".json");
            }
        }
    }
}
