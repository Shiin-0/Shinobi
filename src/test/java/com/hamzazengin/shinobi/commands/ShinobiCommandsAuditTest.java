package com.hamzazengin.shinobi.commands;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.entity.SummoningContract;
import com.hamzazengin.shinobi.village.VillageDefenseManager;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShinobiCommandsAuditTest {

    @Test
    void testAdminUtilityParsersAndScopes() {
        assertEquals(ChakraElement.FIRE, AdminUtilityCommandHandlers.parseNature("fire"));
        assertEquals(ChakraElement.LIGHTNING, AdminUtilityCommandHandlers.parseNature("LIGHTNING"));
        assertNull(AdminUtilityCommandHandlers.parseNature("lava"));
        assertNull(AdminUtilityCommandHandlers.parseNature("none"));

        assertEquals(SummoningContract.TOAD, AdminUtilityCommandHandlers.parseContract("toad"));
        assertEquals(SummoningContract.NINKEN, AdminUtilityCommandHandlers.parseContract("NINKEN"));
        assertNull(AdminUtilityCommandHandlers.parseContract("dragon"));

        assertEquals("all", AdminUtilityCommandHandlers.normalizeCooldownScope(null));
        assertEquals("all", AdminUtilityCommandHandlers.normalizeCooldownScope(""));
        assertEquals("training", AdminUtilityCommandHandlers.normalizeCooldownScope("TRAINING"));
        assertEquals("", AdminUtilityCommandHandlers.normalizeCooldownScope("invalid"));
    }

    @Test
    void testDefenseAdminHelpersSafeWhenEmpty() {
        VillageDefenseManager.clearAll();
        assertTrue(VillageDefenseManager.getActiveDefenseSummaries().isEmpty());
        assertEquals(0, VillageDefenseManager.stopDefense(null, null));
        assertEquals(0, VillageDefenseManager.clearCooldown(null));
    }

    @Test
    void testAll8LocalesAndDocsIncludeNewAdminCommands() throws Exception {
        List<String> locales = List.of("de_de", "en_us", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru", "tr_tr");
        List<String> keys = List.of(
                "shinobi.command.nature.get",
                "shinobi.command.nature.set",
                "shinobi.command.nature.reset",
                "shinobi.command.contract.get",
                "shinobi.command.contract.set",
                "shinobi.command.contract.reset",
                "shinobi.command.cooldown.cleared",
                "shinobi.command.defense.status_none",
                "shinobi.command.defense.stopped",
                "shinobi.command.defense.cooldown_cleared",
                "shinobi.duel.invalid_state",
                "shinobi.duel.blocked_defense"
        );
        for (String locale : locales) {
            Path p = Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json");
            JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            for (String key : keys) {
                assertTrue(obj.has(key), "Missing key " + key + " in " + locale);
            }
        }

        String doc06 = Files.readString(Path.of("docs/guide/06-komutlar-ayarlar-ve-sss.md"));
        assertTrue(doc06.contains("/shinobi nature"));
        assertTrue(doc06.contains("/shinobi contract"));
        assertTrue(doc06.contains("/shinobi cooldown clear"));
        assertTrue(doc06.contains("/shinobi defense"));
    }
}
