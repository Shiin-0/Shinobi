package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.item.ShinobiTrackerScrollItem;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for Phase 1 P0 fixes:
 * - SERVER_CONFIG / CLIENT_CONFIG split
 * - Dynamic ShinobiConfig-driven chakra/stamina clamps and death penalty floors
 * - ShinobiTrackerScrollItem cooldown constant
 * - Presence of Minecraft enchantable and NeoForge conventional c: tags
 */
public class P0ConfigAndResourceClampTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ShinobiConfig separates SERVER_CONFIG and CLIENT_CONFIG cleanly")
    void testServerAndClientConfigSplit() {
        assertNotNull(ShinobiConfig.SERVER_CONFIG);
        assertNotNull(ShinobiConfig.CLIENT_CONFIG);
        assertNotSame(ShinobiConfig.SERVER_CONFIG, ShinobiConfig.CLIENT_CONFIG);

        Object maxChakraSpec = ShinobiConfig.SERVER_CONFIG.getSpec().get(
                List.of(ShinobiConfig.SERVER, ShinobiConfig.CATEGORY_PLAYER, ShinobiConfig.CATEGORY_ENERGY_BARS, "maxChakra"));
        assertInstanceOf(ModConfigSpec.ValueSpec.class, maxChakraSpec);

        Object clientUiInServer = ShinobiConfig.SERVER_CONFIG.getSpec().get(
                List.of(ShinobiConfig.CLIENT, ShinobiConfig.CATEGORY_UI, "chakraBarDesign"));
        assertNull(clientUiInServer, "Client UI spec must not be inside SERVER_CONFIG");

        Object serverInClient = ShinobiConfig.CLIENT_CONFIG.getSpec().get(
                List.of(ShinobiConfig.SERVER, ShinobiConfig.CATEGORY_PLAYER, ShinobiConfig.CATEGORY_ENERGY_BARS, "maxChakra"));
        assertNull(serverInClient, "Server gameplay spec must not be inside CLIENT_CONFIG");
    }

    @Test
    @DisplayName("NinjaResourceData and death penalty honor custom ShinobiConfig chakra/stamina caps")
    void testDynamicResourceClampsAndDeathPenalty() {
        float origStartChakra = ShinobiConfig.startingChakra;
        float origMaxChakra = ShinobiConfig.maxChakra;
        float origStartStamina = ShinobiConfig.startingStamina;
        float origMaxStamina = ShinobiConfig.maxStamina;
        try {
            ShinobiConfig.startingChakra = 50.0F;
            ShinobiConfig.maxChakra = 5000.0F;
            ShinobiConfig.startingStamina = 40.0F;
            ShinobiConfig.maxStamina = 3000.0F;

            NinjaData data = new NinjaData(true);
            data.setBaseMaxChakra(2500.0F);
            assertEquals(2500.0F, data.getBaseMaxChakra(), 1.0E-4F);

            data.setBaseMaxChakra(9999.0F);
            assertEquals(5000.0F, data.getBaseMaxChakra(), 1.0E-4F);

            data.setBaseMaxChakra(20.0F);
            assertEquals(50.0F, data.getBaseMaxChakra(), 1.0E-4F);

            data.setBaseMaxStamina(2200.0F);
            assertEquals(2200.0F, data.getBaseMaxStamina(), 1.0E-4F);

            // Death penalty above 1000 must NOT truncate back down to 1000
            data.setBaseMaxChakra(2500.0F);
            NinjaData future = new NinjaData(true);
            NinjaMasteryHelper.applyDeathPenalty(data, future, false);
            assertEquals(2375.0F, future.getBaseMaxChakra(), 1.0E-4F);
            assertEquals(2090.0F, future.getBaseMaxStamina(), 1.0E-4F);
        } finally {
            ShinobiConfig.startingChakra = origStartChakra;
            ShinobiConfig.maxChakra = origMaxChakra;
            ShinobiConfig.startingStamina = origStartStamina;
            ShinobiConfig.maxStamina = origMaxStamina;
        }
    }

    @Test
    @DisplayName("ShinobiTrackerScrollItem defines non-zero search cooldown")
    void testTrackerScrollCooldown() {
        assertTrue(ShinobiTrackerScrollItem.SEARCH_COOLDOWN_TICKS >= 60);
    }

    @Test
    @DisplayName("Minecraft enchantable tags and NeoForge conventional c: tags exist")
    void testEnchantableAndConventionalTagsExist() {
        Path dataRoot = Paths.get("src/main/resources/data");
        assertTrue(Files.isRegularFile(dataRoot.resolve("minecraft/tags/item/swords.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("minecraft/tags/item/enchantable/sword.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("minecraft/tags/item/enchantable/armor.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("minecraft/tags/item/enchantable/durability.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("c/tags/block/ores/chakra_metal.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("c/tags/item/ingots/chakra_metal.json")));
        assertTrue(Files.isRegularFile(dataRoot.resolve("c/tags/item/raw_materials/chakra_metal.json")));
    }
}
