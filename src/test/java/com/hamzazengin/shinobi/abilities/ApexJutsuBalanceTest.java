package com.hamzazengin.shinobi.abilities;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiShockwave;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Shinobi v1.4 5-tier apex jutsu balance invariants, Kage cost/cooldown
 * standardization, standardized mastery scaling, and PvP soft-cap damage protection.
 */
class ApexJutsuBalanceTest {

    private static final Path JUTSUS_DIR = Path.of("src/main/resources/data/shinobi/jutsus");

    private static JsonObject readJutsu(String id) throws IOException {
        Path file = JUTSUS_DIR.resolve(id + ".json");
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static float effectiveDamage(String id) throws IOException {
        float base = readJutsu(id).get("base_damage").getAsFloat();
        return switch (id) {
            case "rasenshuriken" -> base * 8.0F;
            case "deep_forest_emergence" -> base * 2.0F;
            case "amaterasu" -> base * 1.5F;
            default -> base;
        };
    }

    @Test
    void tierDamageAveragesAreStrictlyMonotonic() throws IOException {
        List<String> eliteJonin = List.of("water_dragon", "stone_spikes", "chidori_stream", "ash_pile_burning");
        List<String> anbu = List.of("hiraishin_level_two", "amaterasu", "tsukuyomi");
        List<String> kage = List.of(
                "rasenshuriken", "kirin", "shinra_tensei",
                "deep_forest_emergence", "eight_trigrams_64_palms", "shadow_sewing");

        double joninAvg = averageEffectiveDamage(eliteJonin);
        double anbuAvg = averageEffectiveDamage(anbu);
        double kageAvg = averageEffectiveDamage(kage);

        assertTrue(joninAvg >= 28.0D && joninAvg <= 36.0D, "Elite Jonin avg out of band: " + joninAvg);
        assertTrue(anbuAvg >= 38.0D && anbuAvg <= 48.0D, "ANBU avg out of band: " + anbuAvg);
        assertTrue(kageAvg >= 48.0D && kageAvg <= 66.0D, "Kage avg out of band: " + kageAvg);

        assertTrue(joninAvg < anbuAvg, "Elite Jonin average must be strictly below ANBU average");
        assertTrue(anbuAvg < kageAvg, "ANBU average must be strictly below Kage average");
        assertTrue(kageAvg < 82.0D, "Kage average must stay strictly below Forbidden Death Gate budget (82+)");
    }

    @Test
    void kageUltimatesRespectStandardizedCostAndCooldownBand() throws IOException {
        List<String> kage = List.of(
                "rasenshuriken", "kirin", "shinra_tensei",
                "deep_forest_emergence", "eight_trigrams_64_palms", "shadow_sewing");
        for (String id : kage) {
            JsonObject json = readJutsu(id);
            float cp = json.get("chakra_cost").getAsFloat();
            int cd = json.get("cooldown_ticks").getAsInt();
            assertTrue(cp >= 120.0F && cp <= 160.0F, id + " chakra cost out of 120-160 band: " + cp);
            assertTrue(cd >= 380 && cd <= 540, id + " cooldown out of 380-540t band: " + cd);
        }
    }

    @Test
    void pvpScalingKeepsPveFullAndPreventsStandardOneShots() {
        // PvE keeps 100% raw damage
        assertEquals(64.0F, JutsuCombatHelper.scalePvpDamage(64.0F, false, false), 0.001F);
        assertEquals(90.0F, JutsuCombatHelper.scalePvpDamage(90.0F, false, true), 0.001F);

        // Standard Kage ultimates are threatening yet non-oneshot (<= 16.0 HP)
        float kirinPvp = JutsuCombatHelper.scalePvpDamage(64.0F, true, false);
        float rasenPvp = JutsuCombatHelper.scalePvpDamage(60.0F, true, false);
        assertTrue(kirinPvp >= 14.0F && kirinPvp <= 16.0F, "Kirin PvP damage out of band: " + kirinPvp);
        assertTrue(rasenPvp >= 14.0F && rasenPvp <= 16.0F, "Rasenshuriken PvP damage out of band: " + rasenPvp);

        // Extreme raw damage stays strictly capped at 16.0 (standard) and 22.0 (forbidden)
        assertEquals(16.0F, JutsuCombatHelper.scalePvpDamage(200.0F, true, false), 0.001F);
        assertEquals(22.0F, JutsuCombatHelper.scalePvpDamage(200.0F, true, true), 0.001F);

        // Forbidden remains strictly higher threat than standard Kage ultimates
        float forbiddenPvp = JutsuCombatHelper.scalePvpDamage(90.0F, true, true);
        assertTrue(forbiddenPvp > kirinPvp, "Forbidden PvP threat must exceed standard Kage ultimates");
        assertTrue(forbiddenPvp <= 22.0F, "Forbidden PvP damage must stay <= 22.0 HP");
    }

    @Test
    void shinraTenseiMasteryScalingMatchesStandardOneToOnePointSix() {
        assertEquals(52.0F, ShinraTenseiShockwave.computeScaledDamage(52.0F, 0), 0.001F);
        assertEquals(83.2F, ShinraTenseiShockwave.computeScaledDamage(52.0F, 700), 0.05F);
    }

    private static double averageEffectiveDamage(List<String> ids) throws IOException {
        double sum = 0.0D;
        for (String id : ids) {
            sum += effectiveDamage(id);
        }
        return sum / ids.size();
    }
}
