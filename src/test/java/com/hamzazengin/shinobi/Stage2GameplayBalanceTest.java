package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ArmoredSusanooAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility;
import com.hamzazengin.shinobi.abilities.jutsus.DeepForestEmergenceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EighthGateOfDeathAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KirinAbility;
import com.hamzazengin.shinobi.abilities.jutsus.MudWallAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterBulletAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WindBreakerAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodPrisonAbility;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.events.PlayerEvents;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for Stage 2 — Gameplay & Balance Inconsistencies (Phases 1–5):
 * 1. Core elemental jutsu assignments, dual-nature Mokuton affinity, and element-neutral Water Walk
 * 2. 0–700 mastery curve alignment (Sharingan, Eight Gates, Gate of Death, Sage Mode, Susanoo, Rinnegan)
 * 3. JutsuUnlockRules ACADEMY_STUDENT guard and Java-JSON parity across all 48 jutsus
 * 4. Hyūga & Nara clan passives (including 0t cooldown guard and cooldown-gated chakra drain)
 */
public class Stage2GameplayBalanceTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("Phase 1: Core elemental jutsus, dual-nature Mokuton affinity, and element-neutral WaterWalk")
    void testElementsAndNatureAffinity() {
        assertEquals(ChakraElement.LIGHTNING, new ChidoriAbility().getChakraElement());
        assertEquals(ChakraElement.LIGHTNING, new KirinAbility().getChakraElement());
        assertEquals(ChakraElement.WATER, new WaterBulletAbility().getChakraElement());
        assertEquals(ChakraElement.WIND, new WindBreakerAbility().getChakraElement());
        assertEquals(ChakraElement.EARTH, new MudWallAbility().getChakraElement());
        assertEquals(ChakraElement.WIND, new RasenshurikenAbility().getChakraElement());
        assertEquals(ChakraElement.NONE, new WaterWalkAbility().getChakraElement());

        // Mokuton dual-nature affinity matches both WATER and EARTH, never FIRE
        WoodPrisonAbility woodPrison = new WoodPrisonAbility();
        DeepForestEmergenceAbility deepForest = new DeepForestEmergenceAbility();
        assertEquals(ChakraElement.NONE, woodPrison.getChakraElement());
        assertEquals(ChakraElement.NONE, deepForest.getChakraElement());

        NinjaData waterData = new NinjaData(true);
        waterData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju"));
        waterData.setChakraNature("WATER");
        waterData.setChakraNatureDiscovered(true);
        assertTrue(ChakraNatureLogic.hasNatureBonus(waterData, woodPrison));
        assertTrue(ChakraNatureLogic.hasNatureBonus(waterData, deepForest));
        assertFalse(ChakraNatureLogic.hasNatureBonus(waterData, new WaterWalkAbility()));

        NinjaData earthData = new NinjaData(true);
        earthData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju"));
        earthData.setChakraNature("EARTH");
        earthData.setChakraNatureDiscovered(true);
        assertTrue(ChakraNatureLogic.hasNatureBonus(earthData, woodPrison));
        assertTrue(ChakraNatureLogic.hasNatureBonus(earthData, deepForest));

        NinjaData fireData = new NinjaData(true);
        fireData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju"));
        fireData.setChakraNature("FIRE");
        fireData.setChakraNatureDiscovered(true);
        assertFalse(ChakraNatureLogic.hasNatureBonus(fireData, woodPrison));
        assertFalse(ChakraNatureLogic.hasNatureBonus(fireData, deepForest));

        // Verify x1.15 damage and x0.85 cost actually trigger for Mokuton with WATER affinity
        assertEquals(woodPrison.getDefaultDamage() * ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER,
                woodPrison.getDamage(waterData), 1.0E-4F);
        assertEquals(woodPrison.getDefaultChakraCost() * ChakraNatureLogic.NATURE_COST_MULTIPLIER,
                woodPrison.getFinalChakraCost(null, waterData), 1.0E-4F);
    }

    @Test
    @DisplayName("Phase 2: All progressive mastery thresholds align monotonically to 0–700")
    void testMasteryThresholdsAndMonotonicCurve() {
        // Sharingan 0 / 200 / 450 / 700
        assertEquals(0, SharinganAbility.SharinganStage.ONE_TOMOE.getMinMastery());
        assertEquals(200, SharinganAbility.SharinganStage.TWO_TOMOE.getMinMastery());
        assertEquals(450, SharinganAbility.SharinganStage.THREE_TOMOE.getMinMastery());
        assertEquals(700, SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery());

        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(700));
        assertEquals(700, new AmaterasuAbility().getRequiredMastery());
        assertEquals(700, new SusanooRibcageAbility().getRequiredMastery());
        assertEquals(150, new ArmoredSusanooAbility().getRequiredMastery());
        assertEquals(350, RinneganAbility.REQUIRED_ARMORED_SUSANOO_MASTERY);

        // Eight Gates 0 / 40 / 100 / 200 / 350 / 500 / 700 -> Gate of Death 700
        assertEquals(0, EightGatesAbility.GateStage.GATE_1.getMinMastery());
        assertEquals(40, EightGatesAbility.GateStage.GATE_2.getMinMastery());
        assertEquals(100, EightGatesAbility.GateStage.GATE_3.getMinMastery());
        assertEquals(200, EightGatesAbility.GateStage.GATE_4.getMinMastery());
        assertEquals(350, EightGatesAbility.GateStage.GATE_5.getMinMastery());
        assertEquals(500, EightGatesAbility.GateStage.GATE_6.getMinMastery());
        assertEquals(700, EightGatesAbility.GateStage.GATE_7.getMinMastery());
        assertEquals(700, EighthGateOfDeathAbility.REQUIRED_MASTERY);
        assertEquals(EightGatesAbility.GateStage.GATE_7.getMinMastery(), new EighthGateOfDeathAbility().getRequiredMastery());

        // Sage Mode 0 / 350 / 700
        assertEquals(350, SageModeHelper.STAGE_2_MASTERY_THRESHOLD);
        assertEquals(700, SageModeHelper.STAGE_3_MASTERY_THRESHOLD);
        assertEquals(1, SageModeHelper.getSageStage(349));
        assertEquals(2, SageModeHelper.getSageStage(350));
        assertEquals(3, SageModeHelper.getSageStage(700));
    }

    @Test
    @DisplayName("Phase 3: JutsuUnlockRules blocks ACADEMY_STUDENT bypass when clan/scroll required and JSONs carry requiredRank")
    void testUnlockRulesGuardAndJsonRequiredRank() throws IOException {
        Ability clanAcademyDummy = new Ability() {
            @Override
            public ActivationType activationType() {
                return ActivationType.INSTANT;
            }

            @Override
            public NinjaRank getDefaultRequiredRank() {
                return NinjaRank.ACADEMY_STUDENT;
            }

            @Override
            public String getRequiredClanPath() {
                return "uchiha";
            }

            @Override
            public void performServer(Player player, com.hamzazengin.shinobi.capabilities.INinjaData data, int ticksActive) {}
        };
        NinjaData nonUchiha = new NinjaData(true);
        nonUchiha.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga"));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, clanAcademyDummy,
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "test_clan_dummy")),
                "ACADEMY_STUDENT rank must NOT bypass clan restriction");

        // All 48 jutsu JSON files must declare requiredRank
        try (var stream = Files.list(Path.of("src/main/resources/data/shinobi/jutsus"))) {
            var jsonFiles = stream.filter(p -> p.toString().endsWith(".json")).toList();
            assertEquals(48, jsonFiles.size());
            for (Path p : jsonFiles) {
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                assertTrue(obj.has("requiredRank") && !obj.get("requiredRank").getAsString().isBlank(),
                        "Missing requiredRank in " + p.getFileName());
            }
        }
    }

    @Test
    @DisplayName("Phase 4: Hyūga Gentle Fist/cost passives and Nara -10% cooldown passive (preserving 0t cooldowns)")
    void testHyugaAndNaraClanPassives() {
        Identifier hyugaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
        Identifier naraClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "nara");

        // Hyūga -10% chakra cost
        NinjaData hyuga = new NinjaData(true);
        hyuga.setClan(hyugaClan);
        ChidoriAbility chidori = new ChidoriAbility();
        assertEquals(chidori.getDefaultChakraCost() * 0.90F, chidori.getFinalChakraCost(null, hyuga), 1.0E-4F);

        // Hyūga +2.0F unarmed bonus & +10% Gentle Fist jutsu bonus
        assertEquals(3.0F, PlayerEvents.applyHyugaUnarmedDamageBonus(1.0F, hyugaClan, true, true), 1.0E-4F);
        assertEquals(1.0F, PlayerEvents.applyHyugaUnarmedDamageBonus(1.0F, hyugaClan, false, true), 1.0E-4F);
        assertEquals(11.0F, PlayerEvents.applyHyugaGentleFistJutsuBonus(10.0F, hyugaClan), 1.0E-4F);

        // Hyūga cooldown-gated 6.0 CP drain (safe against creative and zero/negative chakra)
        UUID attacker = UUID.randomUUID();
        NinjaData victim = new NinjaData(true);
        victim.setChakra(4.0F);
        assertEquals(0.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, true, 100L), 1.0E-4F);
        assertEquals(4.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 100L), 1.0E-4F);
        assertEquals(0.0F, victim.getChakra(), 1.0E-4F);
        victim.setChakra(50.0F);
        assertEquals(0.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 120L), 1.0E-4F,
                "Drain must respect 40-tick cooldown");
        assertEquals(6.0F, PlayerEvents.tryApplyHyugaChakraDrain(attacker, victim, false, 140L), 1.0E-4F);
        assertEquals(44.0F, victim.getChakra(), 1.0E-4F);
        PlayerEvents.clearAllPlayerCaches();

        // Nara -10% cooldown on positive cooldown jutsus, 0t MUST remain 0t
        NinjaData nara = new NinjaData(true);
        nara.setClan(naraClan);
        assertEquals(108, chidori.getCooldown(nara), "Chidori 120t * 0.90 = 108t for Nara");
        assertEquals(0, new WaterWalkAbility().getCooldown(nara), "0t utility abilities must remain 0t for Nara");
        assertEquals(0, new RinneganAbility().getCooldown(nara), "0t Rinnegan must remain 0t for Nara");
    }
}
