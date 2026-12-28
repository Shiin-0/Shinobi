package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.HandSealRhythmProfile;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.events.HandSealRhythmManager;
import com.hamzazengin.shinobi.client.guide.GuideMarkdownParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless JUnit 5 tests for Shinobi v1.2 Phase 4: {@link HandSealRhythmProfile},
 * {@link HandSealRhythmManager}, 8-language config parity, and 8-language guide parsing.
 */
public class HandSealRhythmTest {

    @AfterEach
    void cleanup() {
        HandSealRhythmManager.clear();
    }

    @Test
    @DisplayName("HandSealRhythmProfile returns deterministic 0/1/2/3-beat rhythms and smart fallback")
    void testRhythmProfileTiersAndFallback() {
        // 0 beats for rapid mobility utilities
        assertEquals(0, HandSealRhythmProfile.resolve("leap", Ability.ActivationType.INSTANT,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, true, false).beatCount());
        assertEquals(0, HandSealRhythmProfile.resolve("water_walk", Ability.ActivationType.TOGGLE,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, true, false).beatCount());

        // 1 beat for quick utility/dojutsu/channel start
        assertEquals(1, HandSealRhythmProfile.resolve("kawarimi", Ability.ActivationType.INSTANT,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, false, false).beatCount());
        assertEquals(1, HandSealRhythmProfile.resolve("sharingan", Ability.ActivationType.TOGGLE,
                NinjaRank.GENIN, ChakraElement.NONE, false, true).beatCount());
        assertEquals(1, HandSealRhythmProfile.resolve("mystical_palm", Ability.ActivationType.CHANNELED,
                NinjaRank.CHUNIN, ChakraElement.NONE, false, false).beatCount());

        // 2 beats for standard Genin/Chunin jutsus
        var fireball = HandSealRhythmProfile.resolve("fireball", Ability.ActivationType.INSTANT,
                NinjaRank.GENIN, ChakraElement.FIRE, false, false);
        assertEquals(2, fireball.beatCount());
        assertEquals(2, fireball.beats().size());
        assertEquals(0, fireball.beats().getFirst().sealIndex());
        assertEquals(1, fireball.beats().getLast().sealIndex());

        // 3 beats for Jonin/ANBU/Kage signatures
        var rasenshuriken = HandSealRhythmProfile.resolve("rasenshuriken", Ability.ActivationType.INSTANT,
                NinjaRank.JONIN, ChakraElement.WIND, false, false);
        assertEquals(3, rasenshuriken.beatCount());
        assertEquals(3, rasenshuriken.beats().size());

        // Smart fallback for future v1.4 abilities
        assertEquals(3, HandSealRhythmProfile.resolve("future_kage_jutsu", Ability.ActivationType.INSTANT,
                NinjaRank.KAGE, ChakraElement.LIGHTNING, false, false).beatCount());
        assertEquals(2, HandSealRhythmProfile.resolve("future_genin_jutsu", Ability.ActivationType.INSTANT,
                NinjaRank.GENIN, ChakraElement.WATER, false, false).beatCount());
        assertEquals(0, HandSealRhythmProfile.resolve("future_utility", Ability.ActivationType.TOGGLE,
                NinjaRank.GENIN, ChakraElement.NONE, true, false).beatCount());
    }

    @Test
    @DisplayName("HandSealRhythmManager pulse envelope stays in [0..1], replaces cleanly, and clears")
    void testRhythmManagerLifecycle() {
        assertEquals(0.0F, HandSealRhythmManager.samplePulseIntensity(1000L));
        assertFalse(HandSealRhythmManager.isActive(1000L));

        HandSealRhythmManager.triggerRaw(0xFF5522, 2, 280L, 1000L);
        assertTrue(HandSealRhythmManager.isActive(1050L));
        assertEquals(0xFF5522, HandSealRhythmManager.getAccentColorRgb());
        assertEquals(2, HandSealRhythmManager.getBeatCount());

        for (long t = 1000L; t < 1280L; t += 20L) {
            float p = HandSealRhythmManager.samplePulseIntensity(t);
            assertTrue(p >= 0.0F && p <= 1.0F, "Pulse out of range: " + p);
        }
        assertEquals(0.0F, HandSealRhythmManager.samplePulseIntensity(1300L));
        assertFalse(HandSealRhythmManager.isActive(1300L));

        // Clean replacement
        HandSealRhythmManager.triggerRaw(0x44CCFF, 3, 320L, 2000L);
        assertEquals(3, HandSealRhythmManager.getBeatCount());
        assertEquals(0x44CCFF, HandSealRhythmManager.getAccentColorRgb());

        HandSealRhythmManager.clear();
        assertEquals(0, HandSealRhythmManager.getBeatCount());
        assertEquals(0.0F, HandSealRhythmManager.samplePulseIntensity(2050L));
    }

    @Test
    @DisplayName("enableHandSealRhythm config keys exist in all 8 locales and updated guide chapters parse cleanly")
    void testConfigKeysAndAllEightGuidesParse() throws Exception {
        List<String> locales = List.of("de_de", "en_us", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru", "tr_tr");
        for (String locale : locales) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json"),
                            StandardCharsets.UTF_8)
            ).getAsJsonObject();
            assertTrue(lang.has("shinobi.configuration.enableHandSealRhythm"), locale + " missing config key");
            assertTrue(lang.has("shinobi.configuration.enableHandSealRhythm.tooltip"), locale + " missing config tooltip");

            Path ch3 = Path.of("src/main/resources/assets/shinobi/guide/" + locale + "/03-clans-dojutsu-jutsus.md");
            Path ch7 = Path.of("src/main/resources/assets/shinobi/guide/" + locale + "/07-tips-and-audio.md");
            String ch3Text = Files.readString(ch3, StandardCharsets.UTF_8);
            String ch7Text = Files.readString(ch7, StandardCharsets.UTF_8);
            assertTrue(ch3Text.contains("JutsuTab"), locale + " ch3 missing JutsuTab section");
            assertTrue(ch7Text.contains("enableHandSealRhythm"), locale + " ch7 missing enableHandSealRhythm");
            assertFalse(GuideMarkdownParser.parseBlocks(ch3Text).isEmpty(), locale + " ch3 failed to parse");
            assertFalse(GuideMarkdownParser.parseBlocks(ch7Text).isEmpty(), locale + " ch7 failed to parse");
        }
    }

    @Test
    @DisplayName("Leap, water_walk, and kawarimi never trigger first-person orb visuals; normal jutsus keep audio rhythm")
    void testLeapWaterWalkAndKawarimiNeverTriggerFirstPersonOrb() {
        var leapBare = HandSealRhythmProfile.resolve("leap", Ability.ActivationType.INSTANT,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, true, false);
        var leapNamespaced = HandSealRhythmProfile.resolve("shinobi:leap", Ability.ActivationType.INSTANT,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, true, false);
        assertEquals(0, leapBare.beatCount());
        assertEquals(0, leapNamespaced.beatCount());
        assertFalse(HandSealRhythmProfile.hasFirstPersonVisual("leap", leapBare));
        assertFalse(HandSealRhythmProfile.hasFirstPersonVisual("shinobi:leap", leapNamespaced));

        var waterWalk = HandSealRhythmProfile.resolve("shinobi:water_walk", Ability.ActivationType.TOGGLE,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, true, false);
        assertEquals(0, waterWalk.beatCount());
        assertFalse(HandSealRhythmProfile.hasFirstPersonVisual("shinobi:water_walk", waterWalk));

        var kawarimi = HandSealRhythmProfile.resolve("shinobi:kawarimi", Ability.ActivationType.INSTANT,
                NinjaRank.ACADEMY_STUDENT, ChakraElement.NONE, false, false);
        assertEquals(1, kawarimi.beatCount());
        assertFalse(HandSealRhythmProfile.hasFirstPersonVisual("kawarimi", kawarimi));
        assertFalse(HandSealRhythmProfile.hasFirstPersonVisual("shinobi:kawarimi", kawarimi));

        // 0-beat trigger must never activate HandSealRhythmManager
        HandSealRhythmManager.clear();
        HandSealRhythmManager.triggerRaw(0x88CCFF, 0, 280L, 5000L);
        assertFalse(HandSealRhythmManager.isActive(5050L));
        assertEquals(0.0F, HandSealRhythmManager.samplePulseIntensity(5050L));

        // Normal combat jutsus keep their audio rhythm & spark eligibility
        var fireball = HandSealRhythmProfile.resolve("shinobi:fireball", Ability.ActivationType.INSTANT,
                NinjaRank.GENIN, ChakraElement.FIRE, false, false);
        assertEquals(2, fireball.beatCount());
        assertTrue(HandSealRhythmProfile.hasFirstPersonVisual("fireball", fireball));

        var kirin = HandSealRhythmProfile.resolve("shinobi:kirin", Ability.ActivationType.INSTANT,
                NinjaRank.JONIN, ChakraElement.LIGHTNING, false, false);
        assertEquals(3, kirin.beatCount());
        assertTrue(HandSealRhythmProfile.hasFirstPersonVisual("kirin", kirin));
    }
}
