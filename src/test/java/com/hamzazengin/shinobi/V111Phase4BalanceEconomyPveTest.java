package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.clans.ClanLateGameScaling;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Shinobi v1.1.1 Phase 4 (Amaterasu & death penalty balance,
 * ore_chakra_metal & legendary catalyst economy, PvE chakra disruption,
 * and non-Uchiha ANBU/Kage passive bridge scaling).
 */
class V111Phase4BalanceEconomyPveTest {

    @Test
    void amaterasuParityAndBalancedDps() throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/data/shinobi/jutsus/amaterasu.json"))).getAsJsonObject();
        AmaterasuAbility ability = new AmaterasuAbility();

        assertEquals(30.0f, json.get("base_damage").getAsFloat(), 0.001f);
        assertEquals(240, json.get("cooldown_ticks").getAsInt());
        assertEquals(ability.getDefaultDamage(), json.get("base_damage").getAsFloat(), 0.001f);
        assertEquals(ability.getDefaultCooldown(), json.get("cooldown_ticks").getAsInt());

        float effDamage = 30.0f * 1.5f; // direct + black fire burn
        float dps = effDamage / (240.0f / 20.0f);
        assertEquals(45.0f, effDamage, 0.001f);
        assertEquals(3.75f, dps, 0.01f);
    }

    @Test
    void deathPenaltyUsesRankAwareFloorToPreventSoftLock() {
        assertEquals(100.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.ACADEMY_STUDENT), 0.001f);
        assertEquals(100.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.GENIN), 0.001f);
        assertEquals(100.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.CHUNIN), 0.001f);
        assertEquals(156.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.JONIN), 0.001f);
        assertEquals(228.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.ANBU), 0.001f);
        assertEquals(300.0f, NinjaMasteryHelper.computeRankPenaltyFloorChakra(NinjaRank.KAGE), 0.001f);

        NinjaData original = new NinjaData(false);
        original.setRank(NinjaRank.KAGE.name());
        original.setBaseMaxChakra(320.0f);
        original.setBaseMaxStamina(220.0f);
        NinjaData future = new NinjaData(false);
        future.setRank(NinjaRank.KAGE.name());
        NinjaMasteryHelper.applyDeathPenalty(original, future, true); // 0.75x eighth gate death
        assertEquals(300.0f, future.getBaseMaxChakra(), 0.001f,
                "Kage 8th Gate death must not collapse baseMaxChakra below Kage floor (300)");
        assertEquals(210.0f, future.getBaseMaxStamina(), 0.001f,
                "Kage 8th Gate death must not collapse baseMaxStamina below Kage floor (210)");
    }

    @Test
    void chakraMetalOreTightenedAndRelicCoreEconomyWired() throws IOException {
        JsonObject feature = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/data/shinobi/worldgen/feature/ore_chakra_metal.json"))).getAsJsonObject();
        assertEquals(5, feature.get("size").getAsInt());

        JsonObject placed = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/data/shinobi/worldgen/placed_feature/ore_chakra_metal_placed.json"))).getAsJsonObject();
        assertEquals(4, placed.getAsJsonArray("placement").get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals(64, placed.getAsJsonArray("placement").get(2).getAsJsonObject()
                .getAsJsonObject("height").getAsJsonObject("max_inclusive").get("absolute").getAsInt());

        // Catalyst must NOT have a crafting recipe of its own
        assertFalse(Files.exists(Path.of("src/main/resources/data/shinobi/recipe/chakra_relic_core.json")),
                "chakra_relic_core must remain non-craftable");

        // All 9 legendary recipes must require shinobi:chakra_relic_core
        List<String> legendaries = List.of(
                "samehada", "gunbai_uchiwa", "kusanagi_sword", "kubikiribocho",
                "warring_states_armor", "warring_states_leggings", "warring_states_boots",
                "akatsuki_cloak", "sage_cloak"
        );
        for (String id : legendaries) {
            String content = Files.readString(Path.of("src/main/resources/data/shinobi/recipe/" + id + ".json"));
            assertTrue(content.contains("shinobi:chakra_relic_core"),
                    id + ".json must require shinobi:chakra_relic_core");
        }

        // Boss/elite entity loot tables & 5 landmark chests must contain chakra_relic_core
        List<String> lootPaths = List.of(
                "src/main/resources/data/shinobi/loot_table/entities/uchiha_boss.json",
                "src/main/resources/data/shinobi/loot_table/entities/sage_trial_boss.json",
                "src/main/resources/data/shinobi/loot_table/entities/chunin_champion.json",
                "src/main/resources/data/shinobi/loot_table/entities/akatsuki_ninja.json",
                "src/main/resources/data/shinobi/loot_table/chests/akatsuki_hideout.json",
                "src/main/resources/data/shinobi/loot_table/chests/chunin_arena.json",
                "src/main/resources/data/shinobi/loot_table/chests/myobokuzan_shrine.json",
                "src/main/resources/data/shinobi/loot_table/chests/uchiha_shrine.json",
                "src/main/resources/data/shinobi/loot_table/chests/valley_of_the_end.json"
        );
        for (String lp : lootPaths) {
            String content = Files.readString(Path.of(lp));
            assertTrue(content.contains("shinobi:chakra_relic_core"),
                    lp + " must drop shinobi:chakra_relic_core");
        }
    }

    @Test
    void pveChakraDisruptionRespectsCapResistAndWeaken() {
        NinjaJutsuCooldowns cds = new NinjaJutsuCooldowns(10);
        assertTrue(cds.applyChakraDisruption(30, 80));
        assertEquals(40, cds.getGlobalJutsuCooldown());
        assertEquals(80, cds.getDisruptionWeakenTicks());
        assertEquals(0.82f, cds.getDisruptedDamageMultiplier(), 0.001f);

        // Immediate follow-up must be resisted (anti-stunlock)
        assertFalse(cds.applyChakraDisruption(30, 80));
        assertEquals(40, cds.getGlobalJutsuCooldown());

        // Advance past resist window and verify MAX_DISRUPTED_GLOBAL_COOLDOWN cap (120)
        for (int i = 0; i < NinjaJutsuCooldowns.DISRUPTION_RESIST_TICKS; i++) {
            cds.tick();
        }
        assertTrue(cds.applyChakraDisruption(200, 80));
        assertEquals(NinjaJutsuCooldowns.MAX_DISRUPTED_GLOBAL_COOLDOWN, cds.getGlobalJutsuCooldown());

        assertEquals(0.82f, cds.consumeDisruptedDamageMultiplier(), 0.001f);
        assertEquals(1.0f, cds.getDisruptedDamageMultiplier(), 0.001f);
    }

    @Test
    void nonUchihaClansScaleSmoothlyAtAnbuAndKage() {
        // Base ranks unchanged
        assertEquals(0.90f, ClanLateGameScaling.getNaraCooldownMultiplier(NinjaRank.JONIN), 0.001f);
        assertEquals(0.90f, ClanLateGameScaling.getShinobiChakraCostMultiplier(NinjaRank.CHUNIN), 0.001f);
        assertEquals(0.85f, ClanLateGameScaling.getKaguyaIncomingDamageMultiplier(NinjaRank.GENIN), 0.001f);
        assertEquals(1.00f, ClanLateGameScaling.getHyugaUnarmedMultiplier(NinjaRank.JONIN), 0.001f);
        assertEquals(0.00f, ClanLateGameScaling.getUzumakiMaxChakraBonusRatio(NinjaRank.JONIN), 0.001f);
        assertEquals(1.00f, ClanLateGameScaling.getSenjuStaminaAndVitalityMultiplier(NinjaRank.JONIN), 0.001f);

        // ANBU & Kage bridge progression
        assertEquals(0.86f, ClanLateGameScaling.getNaraCooldownMultiplier(NinjaRank.ANBU), 0.001f);
        assertEquals(0.82f, ClanLateGameScaling.getNaraCooldownMultiplier(NinjaRank.KAGE), 0.001f);
        assertEquals(0.87f, ClanLateGameScaling.getShinobiChakraCostMultiplier(NinjaRank.ANBU), 0.001f);
        assertEquals(0.84f, ClanLateGameScaling.getShinobiChakraCostMultiplier(NinjaRank.KAGE), 0.001f);
        assertEquals(0.82f, ClanLateGameScaling.getKaguyaIncomingDamageMultiplier(NinjaRank.ANBU), 0.001f);
        assertEquals(0.80f, ClanLateGameScaling.getKaguyaIncomingDamageMultiplier(NinjaRank.KAGE), 0.001f);
        assertEquals(1.15f, ClanLateGameScaling.getHyugaUnarmedMultiplier(NinjaRank.ANBU), 0.001f);
        assertEquals(1.30f, ClanLateGameScaling.getHyugaUnarmedMultiplier(NinjaRank.KAGE), 0.001f);
        assertEquals(0.08f, ClanLateGameScaling.getUzumakiMaxChakraBonusRatio(NinjaRank.ANBU), 0.001f);
        assertEquals(0.16f, ClanLateGameScaling.getUzumakiMaxChakraBonusRatio(NinjaRank.KAGE), 0.001f);
        assertEquals(1.08f, ClanLateGameScaling.getSenjuStaminaAndVitalityMultiplier(NinjaRank.ANBU), 0.001f);
        assertEquals(1.16f, ClanLateGameScaling.getSenjuStaminaAndVitalityMultiplier(NinjaRank.KAGE), 0.001f);
    }
}
