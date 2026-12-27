package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.block.MissionBoardBlock;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.FlashBombRenderer;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.projectile.FlashBombEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.weapons.FlashBombItem;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.server.Bootstrap;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class FlashBombAndMissionBoardTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void testRegistryAndAssetWiring() throws Exception {
        assertEquals("flash_bomb", ShinobiItems.FLASH_BOMB.getId().getPath());
        assertEquals("mission_board", ShinobiBlocks.MISSION_BOARD.getId().getPath());
        assertEquals("flash_bomb", ShinobiEntities.FLASH_BOMB.getId().getPath());
        assertTrue(EntityRenderer.class.isAssignableFrom(FlashBombRenderer.class),
                "FlashBombRenderer must extend EntityRenderer");
        assertNotNull(ShinobiRenderEvents.class.getDeclaredMethod(
                "entityRenderers", EntityRenderersEvent.RegisterRenderers.class));

        assertTrue(Files.exists(Paths.get("src/main/resources/data/shinobi/recipe/flash_bomb.json")));
        assertTrue(Files.exists(Paths.get("src/main/resources/data/shinobi/recipe/mission_board.json")));
        assertTrue(Files.exists(Paths.get("src/main/resources/data/shinobi/loot_table/blocks/mission_board.json")));
    }

    @Test
    public void testClassContracts() {
        assertTrue(FlashBombItem.class.getSuperclass().getSimpleName().equals("Item"));
        assertTrue(FlashBombEntity.class.getSuperclass().getSimpleName().equals("ThrowableItemProjectile"));
        assertTrue(MissionBoardBlock.class.getSuperclass().getSimpleName().equals("RotatableDecorativeBlock"));
        assertEquals(9, MissionBoardBlock.BoardPart.values().length);
    }

    @Test
    public void testMissionBoardMultiBlockAssets() throws Exception {
        String[] parts = {
                "bottom_left", "bottom_center", "bottom_right",
                "mid_left", "mid_center", "mid_right",
                "top_left", "top_center", "top_right"
        };
        String[] facings = {"north", "south", "east", "west"};

        String blockstateJson = Files.readString(Paths.get("src/main/resources/assets/shinobi/blockstates/mission_board.json"));
        for (String part : parts) {
            assertTrue(Files.exists(Paths.get("src/main/resources/assets/shinobi/models/block/mission_board_" + part + ".json")),
                    "Missing 3x3 block model for part: " + part);
            for (String facing : facings) {
                assertTrue(blockstateJson.contains("facing=" + facing + ",part=" + part),
                        "Missing blockstate variant for facing=" + facing + ",part=" + part);
            }
        }
        assertFalse(Files.exists(Paths.get("src/main/resources/assets/shinobi/models/block/mission_board_lower.json")));
        assertFalse(Files.exists(Paths.get("src/main/resources/assets/shinobi/models/block/mission_board_upper.json")));

        String lootJson = Files.readString(Paths.get("src/main/resources/data/shinobi/loot_table/blocks/mission_board.json"));
        assertTrue(lootJson.contains("\"part\": \"bottom_center\""));
        assertFalse(lootJson.contains("\"half\": \"lower\""));
    }
}
