package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.abilities.jutsus.ArmoredSusanooAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakugoSealAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EighthGateOfDeathAbility;
import com.hamzazengin.shinobi.abilities.jutsus.HiraishinLevelTwoAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KirinAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowPossessionAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SummoningAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodPrisonAbility;
import com.hamzazengin.shinobi.abilities.utility.LeapAbility;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShinobiSummonEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WoodPrisonEntity;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class P1JutsuBalanceTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void resetJutsuDataManager() {
        JutsuDataManager.applySynced(Map.of());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, path);
    }

    @Test
    @DisplayName("Ability.getRequiredRank and getEffectiveRequiredRank respect JutsuDataManager and safely fall back on invalid rank")
    void requiredRankDelegatesToJutsuDataManagerWithSafeFallback() {
        Identifier byakugoId = id("byakugo_seal");
        ByakugoSealAbility byakugo = new ByakugoSealAbility();
        byakugo.setRegistryName(byakugoId);
        assertEquals(NinjaRank.ANBU, byakugo.getRequiredRank());

        JutsuDataManager.applySynced(Map.of(
                byakugoId,
                new JutsuDataManager.JutsuStats(65.0f, 0.0f, 100, 0.0f, "KAGE", Map.of("drain_per_tick", 0.65f))
        ));
        assertEquals(NinjaRank.KAGE, byakugo.getRequiredRank());
        assertEquals(NinjaRank.KAGE, byakugo.getEffectiveRequiredRank());

        NinjaData anbu = new NinjaData(true);
        anbu.setRank("ANBU");
        assertFalse(byakugo.canActivate(null, anbu), "ANBU must not activate KAGE-overridden jutsu");

        // Unknown/invalid requiredRank must fall back to default (ANBU), NOT ACADEMY_STUDENT
        JutsuDataManager.applySynced(Map.of(
                byakugoId,
                new JutsuDataManager.JutsuStats(65.0f, 0.0f, 100, 0.0f, "NOT_A_RANK", Map.of())
        ));
        assertEquals(NinjaRank.ANBU, byakugo.getRequiredRank());
        assertTrue(byakugo.canActivate(null, anbu));

        // Legacy subclass still overriding getRequiredRank() respects datapack override via getEffectiveRequiredRank()
        Identifier rasenganId = id("rasengan");
        RasenganAbility rasengan = new RasenganAbility();
        rasengan.setRegistryName(rasenganId);
        JutsuDataManager.applySynced(Map.of(
                rasenganId,
                new JutsuDataManager.JutsuStats(40.0f, 0.0f, 160, 22.0f, "JONIN", Map.of())
        ));
        assertEquals(NinjaRank.JONIN, rasengan.getEffectiveRequiredRank());
        assertFalse(rasengan.canActivate(null, anbu.getRank().equals("ANBU") ? createChuninData() : anbu));
    }

    private static NinjaData createChuninData() {
        NinjaData chunin = new NinjaData(true);
        chunin.setRank("CHUNIN");
        return chunin;
    }

    @Test
    @DisplayName("Ability.getScaledCooldown uses getCooldownMultiplier without hidden halving")
    void scaledCooldownMatchesMasteryMultiplier() {
        KirinAbility kirin = new KirinAbility();
        assertEquals(220, kirin.getScaledCooldown(220, 0));
        assertEquals(Math.round(220 * 0.90f), kirin.getScaledCooldown(220, 50));
        assertEquals(Math.round(220 * 0.80f), kirin.getScaledCooldown(220, 150));
        assertEquals(Math.round(220 * 0.70f), kirin.getScaledCooldown(220, 350));
        assertEquals(Math.round(220 * 0.60f), kirin.getScaledCooldown(220, 700));
        assertEquals(0, kirin.getScaledCooldown(0, 0));
        assertEquals(5, kirin.getScaledCooldown(4, 700));
    }

    @Test
    @DisplayName("SusanooRibcage reads JSON cost/drain and enforces mutual exclusion with ArmoredSusanoo")
    void susanooJsonWiringAndMutualExclusion() {
        Identifier ribId = id("susanoo_ribcage");
        Identifier armoredId = id("armored_susanoo");
        Identifier sharinganId = id("sharingan");

        SusanooRibcageAbility ribcage = new SusanooRibcageAbility();
        ribcage.setRegistryName(ribId);
        ArmoredSusanooAbility armored = new ArmoredSusanooAbility();
        armored.setRegistryName(armoredId);

        JutsuDataManager.applySynced(Map.of(
                ribId, new JutsuDataManager.JutsuStats(60.0f, 0.0f, 100, 0.0f, null, Map.of("drain_per_tick", 0.35f)),
                armoredId, new JutsuDataManager.JutsuStats(140.0f, 0.0f, 500, 24.0f, "KAGE", Map.of("drain_per_tick", 1.35f))
        ));

        NinjaData data = new NinjaData(true);
        data.setRank("KAGE");
        data.forceSetClan(id("uchiha"));
        data.unlockAbility(sharinganId);
        data.addMastery(sharinganId, SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery());
        data.setBaseMaxChakra(300.0f);
        data.setChakra(300.0f);

        assertEquals(60.0f, ribcage.getInitialChakraCost(data), 0.001f);
        assertEquals(0.35f, ribcage.getSustainedChakraCost(data), 0.001f);
        assertEquals(140.0f, armored.getInitialChakraCost(data), 0.001f);
        assertEquals(1.35f, armored.getSustainedChakraCost(data), 0.001f);

        // Activate Ribcage
        data.getToggleAbilityData().addAbilityStarted(null, data, ribcage);
        assertTrue(ribcage.handleCost(null, data, 0));
        assertEquals(240.0f, data.getChakra(), 0.001f);
        data.getToggleAbilityData().incrementAbilityTicks(ribId);
        assertTrue(ribcage.handleCost(null, data, 0));
        assertEquals(239.65f, data.getChakra(), 0.001f);
        assertTrue(data.getToggleAbilityData().hasToggleAbility(ribId));

        // Attempt to activate Armored with insufficient chakra -> Ribcage stays active
        data.setChakra(50.0f);
        data.getToggleAbilityData().addAbilityStarted(null, data, armored);
        assertFalse(armored.handleCost(null, data, 0));
        assertTrue(data.getToggleAbilityData().hasToggleAbility(ribId));

        // Activate Armored with sufficient chakra -> automatically disables Ribcage
        data.setChakra(200.0f);
        assertTrue(armored.handleCost(null, data, 0));
        assertFalse(data.getToggleAbilityData().hasToggleAbility(ribId), "Activating Armored Susanoo must disable Ribcage");
        assertEquals(60.0f, data.getChakra(), 0.001f);

        // Activate Ribcage while Armored is active -> automatically disables Armored
        data.setChakra(200.0f);
        data.getToggleAbilityData().addAbilityStarted(null, data, ribcage);
        assertTrue(ribcage.handleCost(null, data, 0));
        assertFalse(data.getToggleAbilityData().hasToggleAbility(armoredId), "Activating Ribcage must disable Armored Susanoo");
    }

    @Test
    @DisplayName("Susanoo tiers have Resistance II (Ribcage) vs Resistance III + Absorption II (Armored)")
    void susanooResistanceAndAbsorptionTiers() throws IOException {
        String ribSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/SusanooRibcageAbility.java"));
        String armoredSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/ArmoredSusanooAbility.java"));

        assertTrue(ribSrc.contains("MobEffects.RESISTANCE, 40, 1"), "Susanoo Ribcage must apply Resistance II (amp 1)");
        assertTrue(ribSrc.contains("MobEffects.FIRE_RESISTANCE, 40, 0"), "Susanoo Ribcage must apply Fire Resistance");
        assertFalse(ribSrc.contains("MobEffects.ABSORPTION"), "Susanoo Ribcage must not grant Absorption");

        assertTrue(armoredSrc.contains("MobEffects.RESISTANCE, 40, 2"), "Armored Susanoo must apply Resistance III (amp 2)");
        assertTrue(armoredSrc.contains("MobEffects.ABSORPTION, 120, 1"), "Armored Susanoo must apply Absorption II (amp 1)");
        assertTrue(armoredSrc.contains("MobEffects.FIRE_RESISTANCE, 40, 0"), "Armored Susanoo must apply Fire Resistance");
    }

    @Test
    @DisplayName("ByakugoSeal, Sharingan, Byakugan, WaterWalk, Leap, EightGates, EighthGate, and Kawarimi read JSON stats")
    void remainingAbilitiesWireJsonStats() {
        Identifier byakugoId = id("byakugo_seal");
        Identifier sharinganId = id("sharingan");
        Identifier byakuganId = id("byakugan");
        Identifier waterWalkId = id("water_walk");
        Identifier leapId = id("leap");
        Identifier eightGatesId = id("eight_gates");
        Identifier eightGatesDeathId = id("eight_gates_death");
        Identifier kawarimiId = id("kawarimi");

        JutsuDataManager.applySynced(Map.of(
                byakugoId, new JutsuDataManager.JutsuStats(65.0f, 0.0f, 100, 0.0f, "ANBU", Map.of("drain_per_tick", 0.85f)),
                sharinganId, new JutsuDataManager.JutsuStats(8.0f, 0.0f, 40, 0.0f, null, Map.of("drain_per_tick", 0.40f)),
                byakuganId, new JutsuDataManager.JutsuStats(8.0f, 0.0f, 40, 0.0f, null, Map.of("drain_per_tick", 0.30f)),
                waterWalkId, new JutsuDataManager.JutsuStats(2.0f, 0.0f, 0, 0.0f, null, Map.of("push_cost", 1.5f, "steady_cost", 0.2f)),
                leapId, new JutsuDataManager.JutsuStats(3.0f, 12.0f, 30, 0.0f, null, Map.of()),
                eightGatesId, new JutsuDataManager.JutsuStats(2.0f, 20.0f, 90, 0.0f, null, Map.of("drain_multiplier", 2.0f)),
                eightGatesDeathId, new JutsuDataManager.JutsuStats(0.0f, 45.0f, 240, 0.0f, null, Map.of("drain_per_tick", 0.50f)),
                kawarimiId, new JutsuDataManager.JutsuStats(18.0f, 6.0f, 100, 0.0f, null, Map.of())
        ));

        ByakugoSealAbility byakugo = new ByakugoSealAbility();
        byakugo.setRegistryName(byakugoId);
        NinjaData data = new NinjaData(true);
        data.setBaseMaxChakra(300.0f);
        data.setChakra(300.0f);
        data.setBaseMaxStamina(300.0f);
        data.setStamina(300.0f);
        assertEquals(65.0f, byakugo.getInitialChakraCost(data), 0.001f);
        assertEquals(0.85f, byakugo.getSustainedChakraCost(data), 0.001f);

        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(sharinganId);
        data.forceSetClan(id("uchiha"));
        assertEquals(8.0f, sharingan.getInitialChakraCost(data), 0.001f);
        assertEquals(0.40f, sharingan.getTickChakraCost(data), 0.001f);
        data.setChakra(7.5f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(data, sharingan, false));
        data.setChakra(8.0f);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(data, sharingan, false));
        sharingan.handleCost(null, data, 0);
        assertEquals(0.0f, data.getChakra(), 0.001f);

        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(byakuganId);
        data.forceSetClan(id("hyuga"));
        assertEquals(8.0f, byakugan.getInitialChakraCost(data), 0.001f);
        assertEquals(0.30f, byakugan.getTickChakraCost(data), 0.001f);
        data.setChakra(8.0f);
        assertTrue(byakugan.handleCost(null, data, 0));
        assertEquals(0.0f, data.getChakra(), 0.001f);

        WaterWalkAbility waterWalk = new WaterWalkAbility();
        waterWalk.setRegistryName(waterWalkId);
        data.setChakra(2.0f);
        assertTrue(waterWalk.handleCost(null, data, 0));
        assertEquals(0.2f, data.getChakra(), 0.001f);

        LeapAbility leap = new LeapAbility();
        leap.setRegistryName(leapId);
        assertEquals(30, leap.getCooldown(0));
        data.setChakra(10.0f);
        data.setStamina(20.0f);
        assertTrue(leap.handleCost(null, data, 0));
        assertEquals(7.3f, data.getChakra(), 0.001f);
        assertEquals(8.0f, data.getStamina(), 0.001f);

        EightGatesAbility eightGates = new EightGatesAbility();
        eightGates.setRegistryName(eightGatesId);
        assertEquals(90, eightGates.getCooldown(0));
        data.setChakra(10.0f);
        data.setStamina(25.0f);
        data.getToggleAbilityData().addAbilityStarted(null, data, eightGates);
        assertTrue(eightGates.handleCost(null, data, 0));
        assertEquals(8.2f, data.getChakra(), 0.001f);
        assertEquals(5.0f, data.getStamina(), 0.001f);
        data.getToggleAbilityData().incrementAbilityTicks(eightGatesId);
        assertTrue(eightGates.handleCost(null, data, 0));
        // Gate 1 base 0.05 * drain_multiplier 2.0 = 0.10
        assertEquals(4.90f, data.getStamina(), 0.001f);

        EighthGateOfDeathAbility deathGate = new EighthGateOfDeathAbility();
        deathGate.setRegistryName(eightGatesDeathId);
        data.setStamina(45.5f);
        data.getToggleAbilityData().addAbilityStarted(null, data, deathGate);
        assertTrue(deathGate.handleCost(null, data, 0));
        assertEquals(0.5f, data.getStamina(), 0.001f);
        data.getToggleAbilityData().incrementAbilityTicks(eightGatesDeathId);
        assertTrue(deathGate.handleCost(null, data, 0));
        assertEquals(0.0f, data.getStamina(), 0.001f);

        KawarimiJutsuAbility kawarimi = new KawarimiJutsuAbility();
        kawarimi.setRegistryName(kawarimiId);
        assertEquals(100, kawarimi.getCooldown(0));
        assertEquals(30, kawarimi.getCooldown(100));
        data.setChakra(20.0f);
        data.setStamina(10.0f);
        assertTrue(kawarimi.handleCost(null, data, 0));
        assertEquals(3.8f, data.getChakra(), 0.001f);
        assertEquals(4.0f, data.getStamina(), 0.001f);
    }

    @Test
    @DisplayName("Kirin, ShadowPossession, BoneDance, WoodPrison, and Summoning wire damage & visual/entity values")
    void combatAbilitiesWireJsonDamageAndEntities() throws NoSuchMethodException {
        Identifier kirinId = id("kirin");
        Identifier shadowId = id("shadow_possession");
        Identifier boneId = id("bone_dance");
        Identifier woodId = id("wood_prison");
        Identifier summonId = id("summoning");

        JutsuDataManager.applySynced(Map.of(
                kirinId, new JutsuDataManager.JutsuStats(130.0f, 0.0f, 500, 80.0f, null, Map.of()),
                shadowId, new JutsuDataManager.JutsuStats(32.0f, 0.0f, 240, 6.0f, null, Map.of()),
                boneId, new JutsuDataManager.JutsuStats(60.0f, 0.0f, 240, 12.0f, null, Map.of()),
                woodId, new JutsuDataManager.JutsuStats(28.0f, 0.0f, 280, 9.0f, null, Map.of()),
                summonId, new JutsuDataManager.JutsuStats(40.0f, 0.0f, 400, 11.0f, null, Map.of())
        ));

        NinjaData data = new NinjaData(true);

        KirinAbility kirin = new KirinAbility();
        kirin.setRegistryName(kirinId);
        assertEquals(64.0f, kirin.getDefaultDamage(), 0.001f);
        assertEquals(102.4f, kirin.getDamage(data), 0.001f);
        // Default "shinobi" clan receives -10% chakra cost discount (145 * 0.90 = 130.5)
        assertEquals(130.5f, kirin.getActivationChakraRequirement(null, data), 0.001f);
        data.forceSetClan(id("uchiha"));
        assertEquals(145.0f, kirin.getActivationChakraRequirement(null, data), 0.001f);

        ShadowPossessionAbility shadow = new ShadowPossessionAbility();
        shadow.setRegistryName(shadowId);
        assertEquals(2.0f, shadow.getDefaultDamage(), 0.001f);
        assertEquals(6.0f, shadow.getDamage(data), 0.001f);

        BoneDanceAbility bone = new BoneDanceAbility();
        bone.setRegistryName(boneId);
        assertEquals(12.0f, bone.getDamage(data), 0.001f);

        WoodPrisonAbility wood = new WoodPrisonAbility();
        wood.setRegistryName(woodId);
        assertEquals(9.0f, wood.getDamage(data), 0.001f);

        SummoningAbility summon = new SummoningAbility();
        summon.setRegistryName(summonId);
        assertEquals(6.0f, summon.getDefaultDamage(), 0.001f);
        assertEquals(11.0f, summon.getDamage(data), 0.001f);

        assertNotNull(WoodPrisonEntity.class.getMethod("setEffectDamage", float.class));
        assertNotNull(WoodPrisonEntity.class.getMethod("getEffectDamage"));
        assertNotNull(ShinobiSummonEntity.class.getMethod("applyContractStats", float.class, float.class));
    }

    @Test
    @DisplayName("Sage Mode, Chidori Stream conductivity, Kirin/BoneForest visual damage, and HiraishinLevelTwo safety fixes")
    void sourceLevelBalanceFixesAreWiredCleanly() throws IOException {
        String playerEventsSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/events/PlayerEvents.java"));
        assertFalse(playerEventsSrc.contains("isSageModeActive(attacker)\n                    && (!isDirectMelee"),
                "Sage Mode damage bonus must not exclude playerAttack jutsus");
        assertTrue(playerEventsSrc.contains("if (com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(attacker)) {"),
                "Sage Mode damage bonus must apply cleanly to active Sage Mode attackers");

        String bindSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/jutsuprojectile/visual/BindAndAuraVisualBehavior.java"));
        assertFalse(bindSrc.contains("victim.isInWaterOrRain() ? pulseDmg * 1.25F : pulseDmg"),
                "Chidori Stream must not duplicate ElementalInteractionHandler's 1.25x conductivity bonus");

        String areaSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/jutsuprojectile/visual/AreaEffectVisualBehavior.java"));
        assertTrue(areaSrc.contains("entity.getEffectDamage() > 0.0F ? entity.getEffectDamage() : 7.0F"),
                "tickBoneForest must read entity.getEffectDamage()");
        assertTrue(areaSrc.contains("entity.getEffectDamage() > 0.0F ? entity.getEffectDamage() : 32.0F"),
                "tickKirinDragon must read entity.getEffectDamage()");

        String hiraishin2Src = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/HiraishinLevelTwoAbility.java"));
        assertTrue(hiraishin2Src.contains("HiraishinMarkerTracker.findSafeTeleportPos(serverLevel, rawDest)"),
                "Hiraishin Level 2 behind-target destination must pass through findSafeTeleportPos");
        assertTrue(hiraishin2Src.contains("resolveSafeDestination(serverLevel, rawForward, serverPlayer.position())"),
                "Hiraishin Level 2 forward fallback must pass through findSafeTeleportPos");

        Vec3 fallback = new Vec3(1.0D, 64.0D, 2.0D);
        assertEquals(fallback, HiraishinLevelTwoAbility.resolveSafeDestination(null, new Vec3(10.0D, 64.0D, 10.0D), fallback));
    }
}
