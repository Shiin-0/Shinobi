package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.block.MissionBoardBlock;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaDataSerializer;
import com.hamzazengin.shinobi.worldgen.VillageMissionBoardPostProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class VillageInteractionsFixTest {

    @Test
    @DisplayName("All 5 great village centerpieces have deterministic MissionBoard placements and valid rotations")
    void testVillagePlacementsAndRotationMath() {
        List<String> expected = List.of(
                "konoha_plaza", "suna_dome", "kiri_tower", "kumo_peak_tower", "iwa_keep");
        assertEquals(5, VillageMissionBoardPostProcessor.VILLAGE_PLACEMENTS.size());
        for (String name : expected) {
            assertTrue(
                    VillageMissionBoardPostProcessor.VILLAGE_PLACEMENTS.stream()
                            .anyMatch(p -> p.templatePath().equals(name)),
                    "Missing MissionBoard placement for " + name);
            assertTrue(
                    Files.exists(Path.of("src/main/resources/data/shinobi/structure/" + name + ".nbt")),
                    "Structure NBT missing for " + name);
        }

        // Verify transformLocalPos maps local coords symmetrically into pieceBox for all 4 rotations
        BoundingBox box = new BoundingBox(100, 64, 200, 128, 85, 228);
        assertEquals(new BlockPos(118, 66, 205),
                VillageMissionBoardPostProcessor.transformLocalPos(box, Rotation.NONE, 18, 2, 5));
        assertEquals(new BlockPos(123, 66, 218),
                VillageMissionBoardPostProcessor.transformLocalPos(box, Rotation.CLOCKWISE_90, 18, 2, 5));
        assertEquals(new BlockPos(110, 66, 223),
                VillageMissionBoardPostProcessor.transformLocalPos(box, Rotation.CLOCKWISE_180, 18, 2, 5));
        assertEquals(new BlockPos(105, 66, 210),
                VillageMissionBoardPostProcessor.transformLocalPos(box, Rotation.COUNTERCLOCKWISE_90, 18, 2, 5));
    }

    @Test
    @DisplayName("MissionBoard daily ration cooldown is persistent in NinjaData NBT")
    void testPersistentDailyRationCooldown() {
        assertTrue(MissionBoardBlock.canClaimDailyRation(-1L, 0L));
        assertTrue(MissionBoardBlock.canClaimDailyRation(-1L, 5000L));
        assertFalse(MissionBoardBlock.canClaimDailyRation(1000L, 1000L));
        assertFalse(MissionBoardBlock.canClaimDailyRation(1000L, 24999L));
        assertTrue(MissionBoardBlock.canClaimDailyRation(1000L, 25000L));

        NinjaData original = new NinjaData();
        assertEquals(-1L, original.getLastRationClaimTick());
        original.setLastRationClaimTick(42000L);

        CompoundTag tag = new CompoundTag();
        NinjaDataSerializer.serializeNBT(original, tag);

        NinjaData restored = new NinjaData();
        NinjaDataSerializer.deserializeNBT(restored, tag);
        assertEquals(42000L, restored.getLastRationClaimTick());
        assertFalse(MissionBoardBlock.canClaimDailyRation(restored.getLastRationClaimTick(), 50000L));
        assertTrue(MissionBoardBlock.canClaimDailyRation(restored.getLastRationClaimTick(), 66000L));
    }

    @Test
    @DisplayName("All 8 locale files mention Ichiraku Ramen Speed and Haste warmth buffs")
    void testIchirakuRamenLocalizationUpdated() throws IOException {
        List<String> locales = List.of(
                "en_us.json", "tr_tr.json", "de_de.json", "es_es.json",
                "fr_fr.json", "ja_jp.json", "pt_br.json", "ru_ru.json");
        for (String loc : locales) {
            String content = Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + loc));
            assertTrue(content.contains("item.shinobi.ichiraku_ramen.desc"), "Missing key in " + loc);
            assertTrue(content.contains("3m") || content.contains("3 dk") || content.contains("3 Min.")
                            || content.contains("3分") || content.contains("3 мин"),
                    "Ichiraku Ramen tooltip in " + loc + " should mention 3-minute buffs");
        }
    }

    @Test
    @DisplayName("AnchoredJigsawStructure invokes VillageMissionBoardPostProcessor and PlayerEvents keeps cooldown")
    void testWiring() throws IOException {
        String jigsaw = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/worldgen/AnchoredJigsawStructure.java"));
        assertTrue(jigsaw.contains("VillageMissionBoardPostProcessor.maybePlaceMissionBoard"));

        String events = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/events/PlayerEvents.java"));
        assertFalse(events.contains("clearRationCooldown"),
                "PlayerEvents.onPlayerLoggedOut must not clear persisted ration cooldown");
    }
}
