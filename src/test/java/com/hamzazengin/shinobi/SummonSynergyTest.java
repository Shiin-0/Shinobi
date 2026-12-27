package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.entity.SummonSynergyHelper;
import com.hamzazengin.shinobi.entity.SummoningContract;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless JUnit 5 tests for Shinobi v1.2 Phase 3: all 4 summoning contract synergy passives,
 * anti-stacking duration refresh, ownership isolation, chakra link clamping, cleanup, and 8-lang tooltips.
 */
public class SummonSynergyTest {

    @AfterEach
    void cleanup() {
        SummonSynergyHelper.clearAll();
    }

    @Test
    @DisplayName("Toad Oil grants +25% fire damage capped at +8.0F, consumes once, and expires cleanly")
    void testToadOilSynergy() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        // Low damage: +25%
        SummonSynergyHelper.applyMark(target, SummonSynergyHelper.MarkType.TOAD_OIL, owner, 100L,
                SummonSynergyHelper.TOAD_OIL_DURATION_TICKS);
        assertEquals(0.0F, SummonSynergyHelper.consumeToadOilBonus(target, other, 20.0F, 110L), 0.001F);
        assertEquals(5.0F, SummonSynergyHelper.consumeToadOilBonus(target, owner, 20.0F, 110L), 0.001F);
        // Consumed once -> subsequent DoT tick must not trigger again
        assertEquals(0.0F, SummonSynergyHelper.consumeToadOilBonus(target, owner, 20.0F, 111L), 0.001F);

        // High damage: capped at +8.0F
        SummonSynergyHelper.applyMark(target, SummonSynergyHelper.MarkType.TOAD_OIL, owner, 200L,
                SummonSynergyHelper.TOAD_OIL_DURATION_TICKS);
        assertEquals(SummonSynergyHelper.TOAD_OIL_MAX_BONUS_DAMAGE,
                SummonSynergyHelper.consumeToadOilBonus(target, owner, 100.0F, 210L), 0.001F);

        // Expiry
        SummonSynergyHelper.applyMark(target, SummonSynergyHelper.MarkType.TOAD_OIL, owner, 300L,
                SummonSynergyHelper.TOAD_OIL_DURATION_TICKS);
        assertEquals(0.0F, SummonSynergyHelper.consumeToadOilBonus(target, owner, 20.0F,
                300L + SummonSynergyHelper.TOAD_OIL_DURATION_TICKS), 0.001F);
    }

    @Test
    @DisplayName("Snake Venom applies ×1.18 melee damage, refreshes without stacking, and isolates by owner")
    void testSnakeVenomSynergy() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        SummonSynergyHelper.applyMark(target, SummonSynergyHelper.MarkType.SNAKE_VENOM, owner, 100L,
                SummonSynergyHelper.SNAKE_VENOM_DURATION_TICKS);
        // Re-apply refreshes duration without stacking
        SummonSynergyHelper.applyMark(target, SummonSynergyHelper.MarkType.SNAKE_VENOM, owner, 150L,
                SummonSynergyHelper.SNAKE_VENOM_DURATION_TICKS);
        assertEquals(1, SummonSynergyHelper.activeMarkCount());

        assertTrue(SummonSynergyHelper.hasActiveMark(target, SummonSynergyHelper.MarkType.SNAKE_VENOM, owner, 220L));
        assertFalse(SummonSynergyHelper.hasActiveMark(target, SummonSynergyHelper.MarkType.SNAKE_VENOM, other, 220L));
        assertEquals(11.8F, SummonSynergyHelper.computeSnakeVenomDamage(10.0F, true), 0.001F);
        assertEquals(10.0F, SummonSynergyHelper.computeSnakeVenomDamage(10.0F, false), 0.001F);

        // Expired after 150 + 100 = 250
        assertFalse(SummonSynergyHelper.hasActiveMark(target, SummonSynergyHelper.MarkType.SNAKE_VENOM, owner, 250L));
    }

    @Test
    @DisplayName("Slug Chakra Link applies ×1.25 passive regen multiplier for 80t and addChakra respects max cap")
    void testSlugChakraLinkSynergy() {
        UUID player = UUID.randomUUID();
        assertEquals(1.0F, SummonSynergyHelper.getSlugChakraRegenMultiplier(player, 100L), 0.001F);

        SummonSynergyHelper.applySlugChakraLink(player, 100L);
        assertEquals(SummonSynergyHelper.SLUG_LINK_REGEN_MULTIPLIER,
                SummonSynergyHelper.getSlugChakraRegenMultiplier(player, 140L), 0.001F);
        assertEquals(1.0F, SummonSynergyHelper.getSlugChakraRegenMultiplier(player,
                100L + SummonSynergyHelper.SLUG_LINK_DURATION_TICKS), 0.001F);

        NinjaData data = new NinjaData();
        data.setRawMaxChakra(100.0F);
        data.setRawChakra(96.0F);
        ChakraStaminaLogic.addChakra(data, SummonSynergyHelper.SLUG_OWNER_CHAKRA_RESTORE);
        assertEquals(data.getMaxChakra(), data.getChakra(), 0.001F);
    }

    @Test
    @DisplayName("Ninken Mark applies ×1.15 damage and respects expiry and cleanup")
    void testNinkenMarkAndCleanup() {
        UUID owner = UUID.randomUUID();
        UUID targetA = UUID.randomUUID();
        UUID targetB = UUID.randomUUID();

        SummonSynergyHelper.applyMark(targetA, SummonSynergyHelper.MarkType.NINKEN_MARK, owner, 50L,
                SummonSynergyHelper.NINKEN_MARK_DURATION_TICKS);
        SummonSynergyHelper.applyMark(targetB, SummonSynergyHelper.MarkType.NINKEN_MARK, owner, 50L,
                SummonSynergyHelper.NINKEN_MARK_DURATION_TICKS);
        SummonSynergyHelper.applySlugChakraLink(owner, 50L);

        assertTrue(SummonSynergyHelper.hasActiveMark(targetA, SummonSynergyHelper.MarkType.NINKEN_MARK, owner, 100L));
        assertEquals(11.5F, SummonSynergyHelper.computeNinkenMarkDamage(10.0F, true), 0.001F);

        SummonSynergyHelper.clearEntity(targetA);
        assertFalse(SummonSynergyHelper.hasActiveMark(targetA, SummonSynergyHelper.MarkType.NINKEN_MARK, owner, 100L));
        assertEquals(1, SummonSynergyHelper.activeMarkCount());

        SummonSynergyHelper.clearPlayer(owner);
        assertEquals(0, SummonSynergyHelper.activeMarkCount());
        assertEquals(0, SummonSynergyHelper.activeSlugLinkCount());
    }

    @Test
    @DisplayName("All 4 summoning contract synergy tooltip keys exist across all 8 language files")
    void testSynergyTooltipKeysPresentInAllLanguages() throws Exception {
        List<String> locales = List.of("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");
        for (String locale : locales) {
            JsonObject json = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json"),
                            StandardCharsets.UTF_8)
            ).getAsJsonObject();
            for (SummoningContract contract : SummoningContract.values()) {
                String key = contract.getSynergyTranslationKey();
                assertTrue(json.has(key), locale + ".json missing " + key);
                assertFalse(json.get(key).getAsString().isBlank(), locale + ".json blank " + key);
            }
        }
    }
}
