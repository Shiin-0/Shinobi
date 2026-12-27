package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.ShadowCloneRenderer;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for full Shadow Clone cast-time snapshot inheritance, Sage Mode/Susanoo/Byakugo combat math,
 * and {@link ShadowCloneRenderer#createNinjaRenderStateData} visual layer state propagation.
 */
public class ShadowCloneAbilityInheritanceTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("collectActiveAbilityIds collects Sage Mode, Susanoo Ribcage, Armored Susanoo, Byakugo Seal, Dojutsu, Eight Gates, and Water Walk")
    void testCollectActiveAbilityIdsIncludesAllCombatAndVisualAbilities() {
        assertTrue(ShadowCloneEntity.collectActiveAbilityIds(null).isEmpty());
        assertTrue(ShadowCloneEntity.collectActiveAbilityIds(null, null).isEmpty());

        NinjaData data = new NinjaData(true);
        assertTrue(ShadowCloneEntity.collectActiveAbilityIds(null, data).isEmpty());

        data.setSageModeActive(true);
        data.setSharinganActive(true);
        data.setByakuganActive(true);
        data.setEightGatesActive(true);
        data.setEighthGateActive(true);
        data.setWaterWalkActive(true);

        ToggleAbilityData toggleData = data.getToggleAbilityData();
        toggleData.getAbilitiesHashSet().add(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage"));
        toggleData.getAbilitiesHashSet().add(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armored_susanoo"));
        toggleData.getAbilitiesHashSet().add(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugo_seal"));

        Set<String> activeIds = ShadowCloneEntity.collectActiveAbilityIds(null, data);
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":sage_mode"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":susanoo_ribcage"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":armored_susanoo"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":byakugo_seal"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":sharingan"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":byakugan"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":eight_gates"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":eight_gates_death"));
        assertTrue(activeIds.contains(ShinobiMod.MOD_ID + ":water_walk"));
        assertEquals(activeIds, ShadowCloneEntity.collectActiveAbilityIds(data));

        // Serialized comma-joined string round-trips into both full IDs and ability paths
        Set<String> parsed = ShadowCloneEntity.parseActiveAbilities(String.join(",", activeIds));
        assertTrue(parsed.contains("sage_mode"));
        assertTrue(parsed.contains("susanoo_ribcage"));
        assertTrue(parsed.contains("armored_susanoo"));
        assertTrue(parsed.contains("byakugo_seal"));
        assertTrue(parsed.contains("sharingan"));
        assertTrue(parsed.contains("byakugan"));
        assertTrue(parsed.contains("eight_gates"));
        assertTrue(parsed.contains("eight_gates_death"));
        assertTrue(parsed.contains("water_walk"));
    }

    @Test
    @DisplayName("ShadowCloneRenderer.createNinjaRenderStateData accurately resolves Sage Mode stages, Sharingan stages, Byakugan, Susanoo, and Byakugo Seal")
    void testShadowCloneRendererCreateNinjaRenderStateData() {
        ShinobiRenderEvents.NinjaRenderStateData nullState = ShadowCloneRenderer.createNinjaRenderStateData(null);
        assertFalse(nullState.hasSageMode());
        assertEquals(0, nullState.sageModeStage());
        assertFalse(nullState.hasSharingan());
        assertNull(nullState.eyeTexture());
        assertFalse(nullState.hasByakugan());
        assertFalse(nullState.hasSusanooRibcage());
        assertFalse(nullState.hasArmoredSusanoo());
        assertFalse(nullState.hasByakugoSeal());
        assertEquals("", nullState.activeHandJutsu());

        // Sage Mode stages 1..3 + fallback stage 0 -> 1 and >3 clamped -> 3
        for (int stage = 1; stage <= 3; stage++) {
            ShinobiRenderEvents.NinjaRenderStateData sageData = ShadowCloneRenderer.createNinjaRenderStateData(
                    Set.of(ShinobiMod.MOD_ID + ":sage_mode"), 0, 0, stage, "");
            assertTrue(sageData.hasSageMode());
            assertEquals(stage, sageData.sageModeStage());
        }
        ShinobiRenderEvents.NinjaRenderStateData sageFallback = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of("sage_mode"), 0, 0, 0, "");
        assertTrue(sageFallback.hasSageMode());
        assertEquals(1, sageFallback.sageModeStage());

        ShinobiRenderEvents.NinjaRenderStateData sageClamped = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of("sage_mode"), 0, 0, 7, "");
        assertTrue(sageClamped.hasSageMode());
        assertEquals(3, sageClamped.sageModeStage());

        // Sharingan stages 1..4 eye textures
        SharinganAbility.SharinganStage[] sharinganStages = SharinganAbility.SharinganStage.values();
        for (int stage = 1; stage <= sharinganStages.length; stage++) {
            ShinobiRenderEvents.NinjaRenderStateData sharinganData = ShadowCloneRenderer.createNinjaRenderStateData(
                    Set.of(ShinobiMod.MOD_ID + ":sharingan"), stage, 0, 0, "");
            assertTrue(sharinganData.hasSharingan());
            assertEquals(sharinganStages[stage - 1].getTexture(), sharinganData.eyeTexture());
            assertFalse(sharinganData.hasSageMode());
            assertEquals(0, sharinganData.sageModeStage());
        }

        // Byakugan, Susanoo Ribcage, Armored Susanoo, Byakugo Seal, Eight Gates, Water Walk, and Hand Jutsu
        ShinobiRenderEvents.NinjaRenderStateData fullData = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of(
                        ShinobiMod.MOD_ID + ":byakugan",
                        ShinobiMod.MOD_ID + ":susanoo_ribcage",
                        ShinobiMod.MOD_ID + ":armored_susanoo",
                        ShinobiMod.MOD_ID + ":byakugo_seal",
                        ShinobiMod.MOD_ID + ":eight_gates",
                        ShinobiMod.MOD_ID + ":water_walk",
                        ShinobiMod.MOD_ID + ":sage_mode"
                ),
                0, 5, 3, "rasengan"
        );
        assertTrue(fullData.hasByakugan());
        assertTrue(fullData.hasSusanooRibcage());
        assertTrue(fullData.hasArmoredSusanoo());
        assertTrue(fullData.hasByakugoSeal());
        assertTrue(fullData.hasEightGates());
        assertFalse(fullData.hasEightGatesDeath());
        assertTrue(fullData.hasWaterWalk());
        assertTrue(fullData.hasSageMode());
        assertEquals(3, fullData.sageModeStage());
        assertEquals("rasengan", fullData.activeHandJutsu());

        ShinobiRenderEvents.NinjaRenderStateData deathGateData = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of(ShinobiMod.MOD_ID + ":eight_gates_death"), 0, 8, 0, "chidori");
        assertTrue(deathGateData.hasEightGates());
        assertTrue(deathGateData.hasEightGatesDeath());
        assertEquals("chidori", deathGateData.activeHandJutsu());
    }

    @Test
    @DisplayName("ShadowCloneEntity combat damage helpers and base fragility match balance specification")
    void testCloneCombatDamageMathAndFragilityPreservation() {
        // Base fragility preserved
        AttributeSupplier cloneAttrs = ShadowCloneEntity.createAttributes().build();
        assertEquals(4.0D, cloneAttrs.getBaseValue(Attributes.MAX_HEALTH), 0.0001D);

        // Incoming damage reduction: none (0%), ribcage (40%), armored susanoo (60%, takes precedence)
        assertEquals(10.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, false, false), 0.0001F);
        assertEquals(6.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, true, false), 0.0001F);
        assertEquals(4.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, false, true), 0.0001F);
        assertEquals(4.0F, ShadowCloneEntity.computeIncomingCloneDamage(10.0F, true, true), 0.0001F);
        assertEquals(0.0F, ShadowCloneEntity.computeIncomingCloneDamage(0.0F, true, true), 0.0001F);
        assertEquals(0.0F, ShadowCloneEntity.computeIncomingCloneDamage(-5.0F, false, true), 0.0001F);

        // Melee multiplier: Sage Mode stage 1..3 (1.20 / 1.32 / 1.45) and Armored Susanoo (1.25x)
        assertEquals(1.0F, ShadowCloneEntity.computeCloneMeleeDamageMultiplier(0, false), 0.0001F);
        assertEquals(SageModeHelper.STAGE_1_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(1, false), 0.0001F);
        assertEquals(SageModeHelper.STAGE_2_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(2, false), 0.0001F);
        assertEquals(SageModeHelper.STAGE_3_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(3, false), 0.0001F);
        assertEquals(ShadowCloneEntity.ARMORED_SUSANOO_MELEE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(0, true), 0.0001F);
        assertEquals(SageModeHelper.STAGE_3_DAMAGE_MULTIPLIER * ShadowCloneEntity.ARMORED_SUSANOO_MELEE_MULTIPLIER,
                ShadowCloneEntity.computeCloneMeleeDamageMultiplier(3, true), 0.0001F);
        assertEquals(6.0F, ShadowCloneEntity.ARMORED_SUSANOO_CLEAVE_DAMAGE, 0.0001F);

        // Sage Mode stage clamping
        assertEquals(0, ShadowCloneEntity.clampSageModeStage(-2));
        assertEquals(0, ShadowCloneEntity.clampSageModeStage(0));
        assertEquals(1, ShadowCloneEntity.clampSageModeStage(1));
        assertEquals(2, ShadowCloneEntity.clampSageModeStage(2));
        assertEquals(3, ShadowCloneEntity.clampSageModeStage(3));
        assertEquals(3, ShadowCloneEntity.clampSageModeStage(9));
    }

    @Test
    @DisplayName("ShadowCloneEntity preserves cast-time snapshot without periodic owner re-sync in tick()")
    void testCastTimeSnapshotPreservedWithoutPeriodicOwnerResync() throws IOException {
        Path entityPath = Paths.get("src/main/java/com/hamzazengin/shinobi/entity/ShadowCloneEntity.java");
        String entitySource = Files.readString(entityPath);

        assertFalse(entitySource.contains("syncActiveAbilitiesFromOwner"),
                "ShadowCloneEntity must not periodically re-sync active abilities from owner after spawn");
        assertTrue(entitySource.contains("DATA_SAGE_MODE_STAGE"),
                "ShadowCloneEntity must define DATA_SAGE_MODE_STAGE synched data");
        assertTrue(entitySource.contains("\"SageModeStage\""),
                "ShadowCloneEntity must serialize/deserialize SageModeStage");

        Path rendererPath = Paths.get("src/main/java/com/hamzazengin/shinobi/client/renderer/entity/ShadowCloneRenderer.java");
        String rendererSource = Files.readString(rendererPath);
        assertTrue(rendererSource.contains("entity.getSageModeStage()"),
                "ShadowCloneRenderer must forward ShadowCloneEntity#getSageModeStage()");
    }

    @Test
    @DisplayName("ShadowCloneRenderState extends HumanoidRenderState and NOT AvatarRenderState (prevents AvatarRenderer hijack)")
    void testShadowCloneRenderStateHierarchy() {
        assertTrue(net.minecraft.client.renderer.entity.state.HumanoidRenderState.class
                .isAssignableFrom(ShadowCloneRenderer.ShadowCloneRenderState.class));
        assertFalse(net.minecraft.client.renderer.entity.state.AvatarRenderState.class
                .isAssignableFrom(ShadowCloneRenderer.ShadowCloneRenderState.class));
    }

    @Test
    @DisplayName("ShadowCloneRenderer supports Sage Mode + Dojutsu combination and standingOnWater foot discs")
    void testSagePlusDojutsuAndWaterWalkRenderState() {
        ShinobiRenderEvents.NinjaRenderStateData sageSharingan = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of(ShinobiMod.MOD_ID + ":sage_mode", ShinobiMod.MOD_ID + ":sharingan"),
                4, 0, 3, "", false
        );
        assertTrue(sageSharingan.hasSageMode());
        assertEquals(3, sageSharingan.sageModeStage());
        assertTrue(sageSharingan.hasSharingan());
        assertEquals(SharinganAbility.SharinganStage.MANGEKYOU.getTexture(), sageSharingan.eyeTexture());
        assertFalse(sageSharingan.hasWaterWalk());

        ShinobiRenderEvents.NinjaRenderStateData waterStanding = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of(), 0, 0, 0, "", true
        );
        assertTrue(waterStanding.hasWaterWalk());
    }

    @Test
    @DisplayName("computeCloneJutsuDamageMultiplier scales with Sage Mode and Rinnegan, and innate water walk is enabled")
    void testCloneJutsuDamageMultiplierAndInnateWaterWalk() throws IOException {
        assertEquals(1.0F, ShadowCloneEntity.computeCloneJutsuDamageMultiplier(0, false), 0.0001F);
        assertEquals(SageModeHelper.STAGE_3_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneJutsuDamageMultiplier(3, false), 0.0001F);
        assertEquals(com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneJutsuDamageMultiplier(0, true), 0.0001F);
        assertEquals(SageModeHelper.STAGE_2_DAMAGE_MULTIPLIER
                        * com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER,
                ShadowCloneEntity.computeCloneJutsuDamageMultiplier(2, true), 0.0001F);

        String mixinSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/mixin/common/LiquidBlockWalkMixin.java"));
        assertTrue(mixinSrc.contains("ChakraWaterWalker"),
                "LiquidBlockWalkMixin must support ChakraWaterWalker water collision");

        String eyesLayerSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/client/renderer/entity/layers/SharinganEyesLayer.java"));
        assertTrue(eyesLayerSrc.contains("renderSagePigmentQuad") && !eyesLayerSrc.contains("renderSagePigmentQuad(poseStack, submitNodeCollector, packedLight);\n            Identifier sageEyeTexture"),
                "SharinganEyesLayer must not return early after Sage Mode pigment when Dojutsu is also active");
    }

    @Test
    @DisplayName("ShadowCloneEntity uses shared ShinobiWaterWalkNavigation, underwater-only FloatGoal, 16px water collision, and non-conflicting follow AI")
    void testCloneWaterWalkNavigationAndGoalPriorities() throws IOException {
        String entitySrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/entity/ShadowCloneEntity.java"));
        assertTrue(entitySrc.contains("ShinobiWaterWalkNavigation"),
                "ShadowCloneEntity must use shared ShinobiWaterWalkNavigation for water surface pathfinding");
        assertTrue(entitySrc.contains("ChakraWaterWalker"),
                "ShadowCloneEntity must implement ChakraWaterWalker");
        assertTrue(entitySrc.contains("isUnderWater()"),
                "FloatGoal on ShadowCloneEntity must only trigger when underwater, not on the water surface");
        assertTrue(entitySrc.contains("this.tickCount % 4 == 0"),
                "ShadowCloneEntity must emit Sage Mode aura particles every 4 ticks matching player");

        String evalSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/entity/ai/ShinobiWaterWalkNodeEvaluator.java"));
        assertTrue(evalSrc.contains("getFloorLevel") && evalSrc.contains("PathType.OPEN"),
                "ShinobiWaterWalkNodeEvaluator must evaluate air above water as WALKABLE with floor level pos.getY()");

        String mixinSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/mixin/common/LiquidBlockWalkMixin.java"));
        assertTrue(mixinSrc.contains("Shapes.block()"),
                "LiquidBlockWalkMixin must return full 16px Shapes.block() for ChakraWaterWalker on surface water");

        String goalsSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/entity/ai/ShadowCloneGoals.java"));
        assertTrue(goalsSrc.contains("solidOrWaterBelow"),
                "CloneFollowOwnerGoal.teleportNearOwner must support teleporting onto water surfaces");
        assertTrue(goalsSrc.contains("576.0D"),
                "CloneFollowOwnerGoal must yield to combat goals when clone has an active target within 24 blocks");

        String renderEventsSrc = Files.readString(Paths.get("src/main/java/com/hamzazengin/shinobi/client/renderer/ShinobiRenderEvents.java"));
        assertTrue(renderEventsSrc.contains("registerEntityModifier(ShadowCloneRenderer.class"),
                "ShinobiRenderEvents must register ShadowCloneRenderer entity modifier after resetRenderData()");
        assertTrue(renderEventsSrc.contains("registerEntityModifier(UchihaGuardianBossRenderer.class"),
                "ShinobiRenderEvents must register UchihaGuardianBossRenderer entity modifier after resetRenderData()");
    }
}
