package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EighthGateOfDeathAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowCloneAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowPossessionAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.jutsus.TsukuyomiAbility;
import com.hamzazengin.shinobi.abilities.utility.ChakraChargeAbility;
import com.hamzazengin.shinobi.abilities.utility.LeapAbility;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.DummyAbility;
import static com.hamzazengin.shinobi.capabilities.NinjaDataTestFixture.id;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ability prerequisites, mastery tier multipliers,
 * clan/rank restrictions, Dōjutsu resolution, and hand-seal timing constants.
 */
public class NinjaAbilityRulesTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify Ability standard chakra cost scaling by mastery")
    public void testStandardChakraCostScaling() {
        FireballJutsuAbility fireball = new FireballJutsuAbility();
        Identifier fireballId = id("fireball");
        fireball.setRegistryName(fireballId);

        float baseCost = fireball.getDefaultChakraCost();
        ninjaData.setMastery(fireballId, 0);
        assertEquals(baseCost, fireball.getScaledChakraCost(ninjaData), 0.01f);

        ninjaData.setMastery(fireballId, 50);
        assertEquals(baseCost * 0.90f, fireball.getScaledChakraCost(ninjaData), 0.01f);
    }

    @Test
    @DisplayName("Verify RasenshurikenAbility requires Rasengan with 100+ mastery")
    public void testRasenshurikenPrerequisites() {
        RasenshurikenAbility rasenshuriken = new RasenshurikenAbility();
        rasenshuriken.setRegistryName(id("rasenshuriken"));
        Identifier rasengan = id("rasengan");

        assertEquals(List.of(rasengan), rasenshuriken.getPrerequisites());
        assertEquals(100, rasenshuriken.getRequiredMastery());

        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData));

        ninjaData.unlockAbility(rasengan);
        ninjaData.addMastery(rasengan, 50);
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData));

        ninjaData.addMastery(rasengan, 49);
        assertEquals(99, ninjaData.getMastery(rasengan));
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData));

        ninjaData.addMastery(rasengan, 1);
        assertEquals(100, ninjaData.getMastery(rasengan));
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData));

        ninjaData.addMastery(rasengan, 50);
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData));
    }

    @Test
    @DisplayName("Verify prerequisite locks prevent unlock until mastery and rank requirements are met")
    public void testPrerequisiteLockAndUnlockLogic() {
        RasenshurikenAbility rasenshuriken = new RasenshurikenAbility();
        rasenshuriken.setRegistryName(id("rasenshuriken"));
        Identifier rasengan = id("rasengan");

        ninjaData.setRank("GENIN");
        assertFalse(rasenshuriken.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(rasenshuriken));

        ninjaData.unlockAbility(rasengan);
        ninjaData.addMastery(rasengan, 100);
        assertTrue(rasenshuriken.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(rasenshuriken));

        ninjaData.setRank("JONIN");
        assertTrue(ninjaData.isAbilityUnlocked(rasenshuriken));
    }

    @Test
    @DisplayName("Verify Sharingan evolution stages based on mastery")
    public void testSharinganEvolutionStages() {
        assertEquals(SharinganAbility.SharinganStage.ONE_TOMOE, SharinganAbility.getStage(0));
        assertEquals(SharinganAbility.SharinganStage.ONE_TOMOE, SharinganAbility.getStage(199));
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(200));
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(449));
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(450));
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(699));
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(700));
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(8000));

        Identifier sharingan = id("sharingan");
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 200);
        assertEquals(SharinganAbility.SharinganStage.TWO_TOMOE, SharinganAbility.getStage(ninjaData));
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 250);
        assertEquals(SharinganAbility.SharinganStage.THREE_TOMOE, SharinganAbility.getStage(ninjaData));
        assertFalse(SharinganAbility.hasMangekyou(ninjaData));

        ninjaData.addMastery(sharingan, 250);
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU, SharinganAbility.getStage(ninjaData));
        assertTrue(SharinganAbility.hasMangekyou(ninjaData));
    }

    @Test
    @DisplayName("Verify SusanooRibcageAbility requires Uchiha clan and Mangekyou stage")
    public void testSusanooRequiresMangekyou() {
        SusanooRibcageAbility susanoo = new SusanooRibcageAbility();
        susanoo.setRegistryName(id("susanoo_ribcage"));
        Identifier sharingan = id("sharingan");

        ninjaData.setRank("JONIN");

        ninjaData.setClan(id("hyuga"));
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        ninjaData.forceSetClan(id("uchiha"));
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(susanoo.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        ninjaData.unlockAbility(sharingan);
        ninjaData.addMastery(sharingan, 450);
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(susanoo.meetsPrerequisites(ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        ninjaData.addMastery(sharingan, 250);
        assertTrue(susanoo.canActivate(null, ninjaData));
        assertTrue(susanoo.meetsPrerequisites(ninjaData));

        ninjaData.setRank("GENIN");
        assertFalse(susanoo.canActivate(null, ninjaData));
        assertFalse(ninjaData.isAbilityUnlocked(susanoo));

        ninjaData.setRank("JONIN");
        assertTrue(susanoo.canActivate(null, ninjaData));
        assertTrue(ninjaData.isAbilityUnlocked(susanoo));
    }

    @Test
    @DisplayName("Verify Amaterasu requires Uchiha clan, active Sharingan, and Mangekyo stage")
    public void testAmaterasuRequiresMangekyou() {
        AmaterasuAbility amaterasu = new AmaterasuAbility();
        amaterasu.setRegistryName(id("amaterasu"));
        Identifier sharingan = id("sharingan");

        ninjaData.setRank("JONIN");

        ninjaData.setClan(id("hyuga"));
        assertFalse(amaterasu.canActivate(null, ninjaData));

        ninjaData.forceSetClan(id("uchiha"));
        ninjaData.unlockAbility(sharingan);
        ninjaData.addMastery(sharingan, 5000);
        assertFalse(amaterasu.canActivate(null, ninjaData));

        ninjaData.setJutsuActive(NinjaData.JUTSU_FLAG_SHARINGAN, true);
        NinjaData lowMasteryData = new NinjaData(true);
        lowMasteryData.setRank("JONIN");
        lowMasteryData.forceSetClan(id("uchiha"));
        lowMasteryData.unlockAbility(sharingan);
        lowMasteryData.addMastery(sharingan, 450);
        lowMasteryData.setJutsuActive(NinjaData.JUTSU_FLAG_SHARINGAN, true);
        assertFalse(amaterasu.canActivate(null, lowMasteryData));

        assertTrue(amaterasu.canActivate(null, ninjaData));
    }

    @Test
    @DisplayName("Verify Eight Gates stages progression and Eighth Gate of Death requirement")
    public void testEightGatesStagesAndDeathGate() {
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(0));
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(39));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(40));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(99));
        assertEquals(EightGatesAbility.GateStage.GATE_3, EightGatesAbility.getStage(100));
        assertEquals(EightGatesAbility.GateStage.GATE_4, EightGatesAbility.getStage(200));
        assertEquals(EightGatesAbility.GateStage.GATE_5, EightGatesAbility.getStage(350));
        assertEquals(EightGatesAbility.GateStage.GATE_6, EightGatesAbility.getStage(500));
        assertEquals(EightGatesAbility.GateStage.GATE_7, EightGatesAbility.getStage(700));

        EighthGateOfDeathAbility deathGate = new EighthGateOfDeathAbility();
        deathGate.setRegistryName(id("eight_gates_death"));
        Identifier eightGates = id("eight_gates");

        ninjaData.setRank("JONIN");
        ninjaData.unlockAbility(eightGates);
        ninjaData.addMastery(eightGates, 600);
        assertFalse(deathGate.meetsPrerequisites(ninjaData));
        assertFalse(deathGate.canActivate(null, ninjaData));

        ninjaData.addMastery(eightGates, 1000);
        assertTrue(deathGate.meetsPrerequisites(ninjaData));
        assertTrue(deathGate.canActivate(null, ninjaData));
    }

    @Test
    @DisplayName("Verify Ability global mastery tiers and cost/power/cooldown multipliers")
    public void testAbilityMasteryTiersAndMultipliers() {
        assertEquals(1, Ability.getMasteryTier(0));
        assertEquals(1, Ability.getMasteryTier(49));
        assertEquals(2, Ability.getMasteryTier(50));
        assertEquals(2, Ability.getMasteryTier(149));
        assertEquals(3, Ability.getMasteryTier(150));
        assertEquals(3, Ability.getMasteryTier(349));
        assertEquals(4, Ability.getMasteryTier(350));
        assertEquals(4, Ability.getMasteryTier(699));
        assertEquals(5, Ability.getMasteryTier(700));
        assertEquals(5, Ability.getMasteryTier(2000));

        assertEquals(1.00f, Ability.getChakraCostMultiplier(0), 0.001f);
        assertEquals(0.90f, Ability.getChakraCostMultiplier(50), 0.001f);
        assertEquals(0.80f, Ability.getChakraCostMultiplier(150), 0.001f);
        assertEquals(0.70f, Ability.getChakraCostMultiplier(350), 0.001f);
        assertEquals(0.60f, Ability.getChakraCostMultiplier(700), 0.001f);

        assertEquals(1.00f, Ability.getPowerMultiplier(0), 0.001f);
        assertEquals(1.12f, Ability.getPowerMultiplier(50), 0.001f);
        assertEquals(1.25f, Ability.getPowerMultiplier(150), 0.001f);
        assertEquals(1.40f, Ability.getPowerMultiplier(350), 0.001f);
        assertEquals(1.60f, Ability.getPowerMultiplier(700), 0.001f);

        assertEquals(1.00f, Ability.getCooldownMultiplier(0), 0.001f);
        assertEquals(0.90f, Ability.getCooldownMultiplier(50), 0.001f);
        assertEquals(0.80f, Ability.getCooldownMultiplier(150), 0.001f);
        assertEquals(0.70f, Ability.getCooldownMultiplier(350), 0.001f);
        assertEquals(0.60f, Ability.getCooldownMultiplier(700), 0.001f);
    }

    @Test
    @DisplayName("Verify Shadow Clone count and lifespan scaling with mastery")
    public void testShadowCloneMasteryScaling() {
        assertEquals(1, ShadowCloneAbility.getCloneCount(0));
        assertEquals(1, ShadowCloneAbility.getCloneCount(99));
        assertEquals(2, ShadowCloneAbility.getCloneCount(100));
        assertEquals(2, ShadowCloneAbility.getCloneCount(299));
        assertEquals(4, ShadowCloneAbility.getCloneCount(300));
        assertEquals(4, ShadowCloneAbility.getCloneCount(699));
        assertEquals(8, ShadowCloneAbility.getCloneCount(700));
        assertEquals(8, ShadowCloneAbility.getCloneCount(1000));

        assertEquals(400, ShadowCloneAbility.getCloneLifespan(0));
        assertEquals(400, ShadowCloneAbility.getCloneLifespan(99));
        assertEquals(600, ShadowCloneAbility.getCloneLifespan(100));
        assertEquals(600, ShadowCloneAbility.getCloneLifespan(299));
        assertEquals(900, ShadowCloneAbility.getCloneLifespan(300));
        assertEquals(900, ShadowCloneAbility.getCloneLifespan(699));
        assertEquals(1200, ShadowCloneAbility.getCloneLifespan(700));
        assertEquals(1200, ShadowCloneAbility.getCloneLifespan(1500));
    }

    @Test
    @DisplayName("Verify scaled activation delay formula (50% halved base) and mastery reduction")
    public void testScaledActivationDelayFormula() {
        BoneDanceAbility geninAbility = new BoneDanceAbility();
        assertTrue(geninAbility.requiresActivationDelay());
        assertEquals(10, geninAbility.getBaseActivationDelayTicks());
        assertEquals(10, geninAbility.getScaledActivationDelay(0));
        assertEquals(10, geninAbility.getScaledActivationDelay(50));
        assertEquals(9, geninAbility.getScaledActivationDelay(100));
        assertEquals(8, geninAbility.getScaledActivationDelay(200));
        assertEquals(5, geninAbility.getScaledActivationDelay(500));
        assertEquals(1, geninAbility.getScaledActivationDelay(900));
        assertEquals(0, geninAbility.getScaledActivationDelay(1000));
        assertEquals(0, geninAbility.getScaledActivationDelay(1500));

        ShadowCloneAbility chuninAbility = new ShadowCloneAbility();
        assertTrue(chuninAbility.requiresActivationDelay());
        assertEquals(8, chuninAbility.getBaseActivationDelayTicks());
        assertEquals(8, chuninAbility.getScaledActivationDelay(0));
        assertEquals(7, chuninAbility.getScaledActivationDelay(100));
        assertEquals(6, chuninAbility.getScaledActivationDelay(200));
        assertEquals(4, chuninAbility.getScaledActivationDelay(500));
        assertEquals(0, chuninAbility.getScaledActivationDelay(1000));

        RasenshurikenAbility joninAbility = new RasenshurikenAbility();
        assertTrue(joninAbility.requiresActivationDelay());
        assertEquals(6, joninAbility.getBaseActivationDelayTicks());
        assertEquals(6, joninAbility.getScaledActivationDelay(0));
        assertEquals(5, joninAbility.getScaledActivationDelay(100));
        assertEquals(5, joninAbility.getScaledActivationDelay(200));
        assertEquals(3, joninAbility.getScaledActivationDelay(500));
        assertEquals(0, joninAbility.getScaledActivationDelay(1000));
    }

    @Test
    @DisplayName("Verify scaled cooldown uses getCooldownMultiplier without hidden halving")
    public void testScaledCooldownFormula() {
        ShadowCloneAbility ability = new ShadowCloneAbility();
        assertEquals(200, ability.getScaledCooldown(200, 0));
        assertEquals(180, ability.getScaledCooldown(200, 50));
        assertEquals(160, ability.getScaledCooldown(200, 150));
        assertEquals(140, ability.getScaledCooldown(200, 350));
        assertEquals(120, ability.getScaledCooldown(200, 700));
        assertEquals(120, ability.getScaledCooldown(200, 1500));
        assertEquals(0, ability.getScaledCooldown(0, 0));
        assertEquals(5, ability.getScaledCooldown(6, 700));
    }

    @Test
    @DisplayName("Verify tiered mastery increment curve and setMastery")
    public void testTieredMasteryIncrementCurve() {
        ninjaData.setClan(id("uchiha"));
        Identifier jutsu = id("fireball");
        assertEquals(0, ninjaData.getMastery(jutsu));

        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(5, ninjaData.getMastery(jutsu));
        ninjaData.incrementJutsuMastery(jutsu, true);
        assertEquals(7, ninjaData.getMastery(jutsu));

        ninjaData.setMastery(jutsu, 100);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(103, ninjaData.getMastery(jutsu));

        ninjaData.setMastery(jutsu, 250);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(252, ninjaData.getMastery(jutsu));

        ninjaData.setMastery(jutsu, 500);
        ninjaData.incrementJutsuMastery(jutsu, false);
        assertEquals(501, ninjaData.getMastery(jutsu));
    }

    @Test
    @DisplayName("Verify Eight Gates (Hachimon) faster stage thresholds")
    public void testEightGatesStageThresholds() {
        assertEquals(EightGatesAbility.GateStage.GATE_1, EightGatesAbility.getStage(0));
        assertEquals(EightGatesAbility.GateStage.GATE_2, EightGatesAbility.getStage(40));
        assertEquals(EightGatesAbility.GateStage.GATE_3, EightGatesAbility.getStage(100));
        assertEquals(EightGatesAbility.GateStage.GATE_4, EightGatesAbility.getStage(200));
        assertEquals(EightGatesAbility.GateStage.GATE_5, EightGatesAbility.getStage(350));
        assertEquals(EightGatesAbility.GateStage.GATE_6, EightGatesAbility.getStage(500));
        assertEquals(EightGatesAbility.GateStage.GATE_7, EightGatesAbility.getStage(700));
    }

    @Test
    @DisplayName("Verify utility abilities require zero activation delay")
    public void testUtilityAbilitiesRequireZeroDelay() {
        LeapAbility leapAbility = new LeapAbility();
        assertFalse(leapAbility.requiresActivationDelay());
        assertEquals(0, leapAbility.getScaledActivationDelay(0));
        assertEquals(0, leapAbility.getScaledActivationDelay(500));
    }

    @Test
    @DisplayName("Verify Shadow Clone command modes constants")
    public void testShadowCloneCommandModes() {
        assertEquals(0, ShadowCloneEntity.MODE_FOLLOW);
        assertEquals(1, ShadowCloneEntity.MODE_PATROL);
        assertEquals(2, ShadowCloneEntity.MODE_HOLD);
    }

    @Test
    @DisplayName("Verify ShadowPossession is locked to Nara clan and clan jutsus are blocked from scrolls")
    public void testNaraShadowPossessionAndClanScrollRestriction() {
        ShadowPossessionAbility shadowPossession = new ShadowPossessionAbility();
        shadowPossession.setRegistryName(id("shadow_possession"));

        ninjaData.setRank("GENIN");

        ninjaData.setClan(id("shinobi"));
        assertFalse(shadowPossession.canActivate(null, ninjaData));

        ninjaData.forceSetClan(id("uchiha"));
        assertFalse(shadowPossession.canActivate(null, ninjaData));

        ninjaData.forceSetClan(id("nara"));
        assertTrue(shadowPossession.canActivate(null, ninjaData));

        assertTrue(NinjaData.isClanRestrictedJutsu(id("shadow_possession")));
        assertTrue(NinjaData.isClanRestrictedJutsu(id("amaterasu")));
        assertTrue(NinjaData.isClanRestrictedJutsu(id("susanoo_ribcage")));
        assertFalse(NinjaData.isClanRestrictedJutsu(id("rasengan")));

        NinjaData unlockedNonNara = new NinjaData(true);
        unlockedNonNara.setRank("ACADEMY_STUDENT");
        unlockedNonNara.setClan(id("uchiha"));
        assertFalse(unlockedNonNara.isAbilityUnlocked(shadowPossession));
        assertFalse(shadowPossession.canActivate(null, unlockedNonNara));

        unlockedNonNara.unlockAbility(id("shadow_possession"));
        assertTrue(unlockedNonNara.isAbilityUnlocked(shadowPossession));
        assertTrue(shadowPossession.canActivate(null, unlockedNonNara));
    }

    @Test
    @DisplayName("Verify Ability.COMPLEXITY_COMPARATOR sorts by rank level, resource cost, then registry name")
    public void testAbilityComplexityComparator() {
        Ability charge = new ChakraChargeAbility();
        charge.setRegistryName(id("chakra_charge"));

        Ability dummyA = new DummyAbility(id("a_dummy"));
        Ability dummyB = new DummyAbility(id("b_dummy"));

        Ability fireball = new FireballJutsuAbility();
        fireball.setRegistryName(id("fireball"));

        Ability chidori = new ChidoriAbility();
        chidori.setRegistryName(id("chidori"));

        Ability rasengan = new RasenganAbility();
        rasengan.setRegistryName(id("rasengan"));

        Ability amaterasu = new AmaterasuAbility();
        amaterasu.setRegistryName(id("amaterasu"));

        List<Ability> list = new ArrayList<>(
                List.of(amaterasu, rasengan, fireball, dummyB, chidori, dummyA, charge));
        list.sort(Ability.COMPLEXITY_COMPARATOR);

        assertEquals(List.of(charge, dummyA, dummyB, fireball, chidori, rasengan, amaterasu), list);
    }

    @Test
    @DisplayName("Verify rank requirements: Rasengan & Chidori require Chunin, Tsukuyomi requires Jonin")
    public void testRankRequirementsForJutsus() {
        Ability rasengan = new RasenganAbility();
        Ability chidori = new ChidoriAbility();
        Ability tsukuyomi = new TsukuyomiAbility();

        ninjaData.forceSetClan(id("uchiha"));
        ninjaData.setSharinganActive(true);
        ninjaData.setMastery(id("sharingan"), 1000);

        ninjaData.setRank(NinjaRank.GENIN.name());
        assertFalse(rasengan.canActivate(null, ninjaData));
        assertFalse(chidori.canActivate(null, ninjaData));
        assertFalse(tsukuyomi.canActivate(null, ninjaData));

        ninjaData.setRank(NinjaRank.CHUNIN.name());
        assertTrue(rasengan.canActivate(null, ninjaData));
        assertTrue(chidori.canActivate(null, ninjaData));
        assertFalse(tsukuyomi.canActivate(null, ninjaData));

        ninjaData.setRank(NinjaRank.JONIN.name());
        assertTrue(rasengan.canActivate(null, ninjaData));
        assertTrue(chidori.canActivate(null, ninjaData));
        assertEquals(NinjaRank.JONIN, tsukuyomi.getRequiredRank());
        assertTrue(NinjaRank.fromString(ninjaData.getRank()).isAtLeast(tsukuyomi.getRequiredRank()));
    }

    @Test
    @DisplayName("Verify ShinobiAbilities.resolveDojutsuForPlayer resolves clan Dōjutsu and prioritizes active toggles")
    public void testResolveDojutsuForPlayer() {
        Identifier sharinganId = id("sharingan");
        Identifier byakuganId = id("byakugan");
        Identifier fireballId = id("fireball");

        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(sharinganId);
        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(byakuganId);
        Ability fireball = new FireballJutsuAbility();
        fireball.setRegistryName(fireballId);

        List<Ability> candidates = List.of(fireball, sharingan, byakugan);

        assertNull(ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        ninjaData.setRank("GENIN");
        assertNull(ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        ninjaData.forceSetClan(id("uchiha"));
        ninjaData.setRank("ACADEMY_STUDENT");
        assertNull(ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        ninjaData.setRank("GENIN");
        assertEquals(sharinganId, ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        ninjaData.forceSetClan(id("hyuga"));
        assertEquals(byakuganId, ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));

        ninjaData.forceSetClan(id("uchiha"));
        Identifier customDojutsuId = id("custom_dojutsu");
        Ability customDojutsu = new Ability() {
            {
                setRegistryName(customDojutsuId);
            }

            @Override
            public ActivationType activationType() {
                return ActivationType.TOGGLE;
            }

            @Override
            public boolean isDojutsu() {
                return true;
            }

            @Override
            public void performServer(Player player, INinjaData data, int ticksActive) {
            }
        };
        List<Ability> multiDojutsuCandidates = List.of(fireball, sharingan, byakugan, customDojutsu);

        assertEquals(sharinganId, ShinobiAbilities.resolveDojutsuForPlayer(multiDojutsuCandidates, ninjaData));

        ninjaData.getToggleAbilityData().addAbility(customDojutsuId);
        assertEquals(customDojutsuId, ShinobiAbilities.resolveDojutsuForPlayer(multiDojutsuCandidates, ninjaData));

        ninjaData.getToggleAbilityData().clear();
        ninjaData.getToggleAbilityData().addAbility(sharinganId);
        assertEquals(sharinganId, ShinobiAbilities.resolveDojutsuForPlayer(candidates, ninjaData));
    }

    @Test
    @DisplayName("Verify ServerAbilityActivatePacket rapid 3-seal timing and strictly increasing pitches")
    public void testRapidHandSealSequenceConstants() {
        int[] delays = ServerAbilityActivatePacket.HAND_SEAL_DELAY_TICKS;
        float[] pitches = ServerAbilityActivatePacket.HAND_SEAL_PITCHES;

        assertArrayEquals(new int[]{0, 2, 4}, delays);
        assertEquals(3, pitches.length);

        for (int i = 1; i < pitches.length; i++) {
            assertTrue(pitches[i] > pitches[i - 1],
                    "Hand-seal pitches must be strictly increasing at index " + i);
        }
    }
}
