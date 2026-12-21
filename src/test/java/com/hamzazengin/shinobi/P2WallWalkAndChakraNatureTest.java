package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.abilities.jutsus.SummoningAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.item.ChakraPaperItem;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class P2WallWalkAndChakraNatureTest {

    private static final Identifier UCHIHA = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
    private static final Identifier SENJU = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju");
    private static final Identifier HYUGA = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
    private static final Identifier SHINOBI = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi");
    private static final Identifier RINNEGAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rinnegan");

    private static final class TestElementAbility extends Ability {
        private final ChakraElement element;
        private final float cost;
        private final float damage;

        TestElementAbility(ChakraElement element, float cost, float damage) {
            this.element = element;
            this.cost = cost;
            this.damage = damage;
        }

        @Override
        public ActivationType activationType() {
            return ActivationType.INSTANT;
        }

        @Override
        public ChakraElement getChakraElement() {
            return this.element;
        }

        @Override
        public float getDefaultChakraCost() {
            return this.cost;
        }

        @Override
        public float getDefaultDamage() {
            return this.damage;
        }

        @Override
        public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        }
    }

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void resetJutsuDataManager() {
        JutsuDataManager.applySynced(Map.of());
    }

    @Test
    @DisplayName("WaterWalkAbility pure wall-walk helpers and null-safety checks")
    void wallWalkPureHelpersAndNullSafety() {
        assertTrue(WaterWalkAbility.isWallWalkActive(true, false, false, true));
        assertFalse(WaterWalkAbility.isWallWalkActive(false, false, false, true));
        assertFalse(WaterWalkAbility.isWallWalkActive(true, true, false, true));
        assertFalse(WaterWalkAbility.isWallWalkActive(true, false, true, true));
        assertFalse(WaterWalkAbility.isWallWalkActive(true, false, false, false));

        assertFalse(WaterWalkAbility.isTouchingClimbableWall(null));
        assertFalse(WaterWalkAbility.canWallWalk(null));

        Identifier waterWalkId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_walk");
        JutsuDataManager.applySynced(Map.of(
                waterWalkId,
                new JutsuDataManager.JutsuStats(2.0f, 0.0f, 0, 0.0f, null, Map.of("wall_cost", 0.22f))
        ));
        WaterWalkAbility waterWalk = new WaterWalkAbility();
        waterWalk.setRegistryName(waterWalkId);
        assertEquals(0.22f, waterWalk.getExtraParam("wall_cost", 0.14f), 0.0001f);

        NinjaData data = new NinjaData(true);
        data.setChakra(10.0f);
        data.getToggleAbilityData().addAbilityStarted(null, data, waterWalk);
        data.getToggleAbilityData().incrementAbilityTicks(waterWalkId);
        assertTrue(waterWalk.handleCost(null, data, 0));
        assertEquals(10.0f, data.getChakra(), 0.0001f);
    }

    @Test
    @DisplayName("ServerGamePacketListenerImplMixin exempts wall-walking players from support-block kicks")
    void mixinExemptsWallWalkPlayers() throws IOException {
        String mixinSrc = Files.readString(Path.of(
                "src/main/java/com/hamzazengin/shinobi/mixin/common/ServerGamePacketListenerImplMixin.java"));
        assertTrue(mixinSrc.contains("WaterWalkAbility.canWallWalk(this.player)"),
                "ServerGamePacketListenerImplMixin must exempt wall-walking players");
    }

    @Test
    @DisplayName("ChakraNatureLogic assigns deterministic natures by clan and UUID and parses safely")
    void chakraNatureAssignmentAndParsing() {
        assertEquals(1.15F, ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER, 0.0001F);
        assertEquals(0.85F, ChakraNatureLogic.NATURE_COST_MULTIPLIER, 0.0001F);
        assertEquals(1.25F, ChakraNatureLogic.NATURE_MASTERY_MULTIPLIER, 0.0001F);

        UUID uuidEvenLsb = new UUID(0x1234L, 0x0002L);
        UUID uuidOddLsb = new UUID(0x1234L, 0x0003L);

        assertEquals(ChakraElement.FIRE, ChakraNatureLogic.assignNatureForPlayer(uuidEvenLsb, UCHIHA));
        assertEquals(ChakraElement.FIRE, ChakraNatureLogic.assignNatureForPlayer(uuidOddLsb, UCHIHA));

        assertEquals(ChakraElement.WATER, ChakraNatureLogic.assignNatureForPlayer(uuidEvenLsb, SENJU));
        assertEquals(ChakraElement.EARTH, ChakraNatureLogic.assignNatureForPlayer(uuidOddLsb, SENJU));

        // Deterministic for other clans and spans all 5 core elements across UUIDs
        ChakraElement first = ChakraNatureLogic.assignNatureForPlayer(uuidEvenLsb, HYUGA);
        assertEquals(first, ChakraNatureLogic.assignNatureForPlayer(uuidEvenLsb, HYUGA));
        assertNotEquals(ChakraElement.NONE, first);

        Set<ChakraElement> seen = EnumSet.noneOf(ChakraElement.class);
        for (int i = 0; i < 40; i++) {
            ChakraElement assigned = ChakraNatureLogic.assignNatureForPlayer(new UUID(i * 31L, i * 17L + 1), SHINOBI);
            assertNotEquals(ChakraElement.NONE, assigned);
            seen.add(assigned);
        }
        assertEquals(EnumSet.of(ChakraElement.FIRE, ChakraElement.WIND, ChakraElement.LIGHTNING, ChakraElement.EARTH, ChakraElement.WATER), seen);

        assertEquals(ChakraElement.FIRE, ChakraNatureLogic.parseNature("fire"));
        assertEquals(ChakraElement.WIND, ChakraNatureLogic.parseNature(" WIND "));
        assertEquals(ChakraElement.LIGHTNING, ChakraNatureLogic.parseNature("Lightning"));
        assertEquals(ChakraElement.EARTH, ChakraNatureLogic.parseNature("EARTH"));
        assertEquals(ChakraElement.WATER, ChakraNatureLogic.parseNature("water"));
        assertEquals(ChakraElement.NONE, ChakraNatureLogic.parseNature(null));
        assertEquals(ChakraElement.NONE, ChakraNatureLogic.parseNature(""));
        assertEquals(ChakraElement.NONE, ChakraNatureLogic.parseNature("NONE"));
        assertEquals(ChakraElement.NONE, ChakraNatureLogic.parseNature("invalid"));
    }

    @Test
    @DisplayName("NinjaData persists chakraNature and chakraNatureDiscovered with backwards-compatible NBT defaults")
    void ninjaDataChakraNaturePersistenceAndDefaults() {
        NinjaData data = new NinjaData(true);
        assertEquals("", data.getChakraNature());
        assertFalse(data.isChakraNatureDiscovered());

        // Legacy NBT without chakraNature tags defaults cleanly and does not break round-trip
        CompoundTag legacyEmpty = new CompoundTag();
        data.setChakraNature("FIRE");
        data.setChakraNatureDiscovered(true);
        data.loadNBTData(legacyEmpty);
        assertEquals("", data.getChakraNature());
        assertFalse(data.isChakraNatureDiscovered());

        // Save and load discovered nature
        data.setChakraNature("LIGHTNING");
        data.setChakraNatureDiscovered(true);
        CompoundTag saved = new CompoundTag();
        data.saveNBTData(saved);
        assertEquals("LIGHTNING", saved.getStringOr("chakraNature", ""));
        assertTrue(saved.getBooleanOr("chakraNatureDiscovered", false));

        NinjaData restored = new NinjaData(true);
        restored.loadNBTData(saved);
        assertEquals("LIGHTNING", restored.getChakraNature());
        assertTrue(restored.isChakraNatureDiscovered());

        restored.resetData();
        assertEquals("", restored.getChakraNature());
        assertFalse(restored.isChakraNatureDiscovered());
    }

    @Test
    @DisplayName("Ability cost and damage apply Chakra Nature affinity and Rinnegan bonuses only when active/discovered")
    void abilityCostAndDamageBonuses() {
        Ability fireJutsu = new TestElementAbility(ChakraElement.FIRE, 100.0f, 20.0f);
        Ability waterJutsu = new TestElementAbility(ChakraElement.WATER, 100.0f, 20.0f);
        Ability nonElemental = new TestElementAbility(ChakraElement.NONE, 100.0f, 20.0f);

        NinjaData data = new NinjaData(true);
        data.forceSetClan(UCHIHA); // Avoids wandering shinobi -10% cost bonus

        // Assigned but NOT discovered -> no bonus
        data.setChakraNature("FIRE");
        data.setChakraNatureDiscovered(false);
        assertFalse(ChakraNatureLogic.hasNatureBonus(data, ChakraElement.FIRE));
        assertEquals(100.0f, fireJutsu.getFinalChakraCost(null, data), 0.001f);
        assertEquals(20.0f, fireJutsu.getDamage(data), 0.001f);

        // Discovered FIRE -> -15% cost and +15% damage on FIRE only
        data.setChakraNatureDiscovered(true);
        assertTrue(ChakraNatureLogic.hasNatureBonus(data, ChakraElement.FIRE));
        assertFalse(ChakraNatureLogic.hasNatureBonus(data, ChakraElement.WATER));
        assertFalse(ChakraNatureLogic.hasNatureBonus(data, ChakraElement.NONE));

        assertEquals(85.0f, fireJutsu.getFinalChakraCost(null, data), 0.001f);
        assertEquals(23.0f, fireJutsu.getDamage(data), 0.001f);
        assertEquals(100.0f, waterJutsu.getFinalChakraCost(null, data), 0.001f);
        assertEquals(20.0f, waterJutsu.getDamage(data), 0.001f);
        assertEquals(100.0f, nonElemental.getFinalChakraCost(null, data), 0.001f);
        assertEquals(20.0f, nonElemental.getDamage(data), 0.001f);

        // Activate Rinnegan -> grants -15% elemental cost and +15% damage, stacking with discovered nature
        data.getToggleAbilityData().addAbility(RINNEGAN);
        assertTrue(Ability.isRinneganActive(data));
        assertEquals(85.0f * 0.85f, fireJutsu.getFinalChakraCost(null, data), 0.001f);
        assertEquals(20.0f * 1.15f * 1.15f, fireJutsu.getDamage(data), 0.001f);
        assertEquals(85.0f, waterJutsu.getFinalChakraCost(null, data), 0.001f);
        assertEquals(23.0f, waterJutsu.getDamage(data), 0.001f);
        assertEquals(100.0f, nonElemental.getFinalChakraCost(null, data), 0.001f);
        assertEquals(23.0f, nonElemental.getDamage(data), 0.001f);
    }

    @Test
    @DisplayName("NinjaMasteryHelper applies +25% (minimum +1) mastery gain when nature affinity matches")
    void masteryGainNatureAffinityBonus() {
        assertEquals(5, NinjaMasteryHelper.calculateMasteryGain(0, false, UCHIHA, false));
        assertEquals(6, NinjaMasteryHelper.calculateMasteryGain(0, false, UCHIHA, true));

        assertEquals(2, NinjaMasteryHelper.calculateMasteryGain(0, true, UCHIHA, false));
        assertEquals(3, NinjaMasteryHelper.calculateMasteryGain(0, true, UCHIHA, true));

        // High mastery base gain = 1 -> at least gain + 1 = 2
        assertEquals(1, NinjaMasteryHelper.calculateMasteryGain(600, false, UCHIHA, false));
        assertEquals(2, NinjaMasteryHelper.calculateMasteryGain(600, false, UCHIHA, true));

        // Stacks with Wandering Shinobi bonus (5 -> 6 -> round(6 * 1.25) = 8)
        assertEquals(8, NinjaMasteryHelper.calculateMasteryGain(0, false, SHINOBI, true));
    }

    @Test
    @DisplayName("ChakraPaperItem discovers without overwriting and ProfileTab/ChakraPaperItem use exact lang keys")
    void chakraPaperDiscoveryAndLangKeys() throws IOException {
        NinjaData data = new NinjaData(true);
        data.forceSetClan(UCHIHA);
        UUID playerUuid = UUID.randomUUID();

        assertTrue(ChakraPaperItem.discoverNature(playerUuid, data));
        assertTrue(data.isChakraNatureDiscovered());
        assertEquals("FIRE", data.getChakraNature());

        // Subsequent use does not rediscover or overwrite existing nature
        assertFalse(ChakraPaperItem.discoverNature(playerUuid, data));
        assertEquals("FIRE", data.getChakraNature());

        // Pre-assigned nature is preserved on discovery
        NinjaData preAssigned = new NinjaData(true);
        preAssigned.setChakraNature("WIND");
        assertTrue(ChakraPaperItem.discoverNature(playerUuid, preAssigned));
        assertEquals("WIND", preAssigned.getChakraNature());
        assertTrue(preAssigned.isChakraNatureDiscovered());

        String paperSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/item/ChakraPaperItem.java"));
        assertTrue(paperSrc.contains("naruto.chakra_nature.discovered"));
        assertTrue(paperSrc.contains("naruto.chakra_nature.already_known"));
        assertTrue(paperSrc.contains("naruto.chakra_nature.reaction."));
        assertTrue(paperSrc.contains("item.shinobi.chakra_paper.desc"));
        assertTrue(paperSrc.contains("appendHoverText"));

        String profileSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/client/gui/tabs/ProfileTab.java"));
        assertTrue(profileSrc.contains("naruto.gui.ninja_menu.profile.chakra_nature"));
        assertTrue(profileSrc.contains("naruto.chakra_nature.unknown"));
    }

    @Test
    @DisplayName("water_walk.json defines wall_cost and WaterWalkAbility scales sustained costs with Water Nature and Rinnegan")
    void waterWalkJsonWallCostAndSustainedScaling() throws IOException {
        String jsonText = Files.readString(Path.of("src/main/resources/data/shinobi/jutsus/water_walk.json"));
        JsonObject root = JsonParser.parseString(jsonText).getAsJsonObject();
        JsonObject extraParams = root.getAsJsonObject("extra_params");
        assertNotNull(extraParams, "water_walk.json must define extra_params");
        assertTrue(extraParams.has("wall_cost"), "water_walk.json extra_params must define wall_cost");
        assertEquals(0.14f, extraParams.get("wall_cost").getAsFloat(), 0.0001f);

        Identifier waterWalkId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_walk");
        WaterWalkAbility waterWalk = new WaterWalkAbility();
        waterWalk.setRegistryName(waterWalkId);

        NinjaData data = new NinjaData(true);
        data.forceSetClan(UCHIHA);
        assertEquals(0.14f, waterWalk.computeSustainedChakraCost(null, data, 0.14f), 0.0001f);

        // Discovered Water Nature reduces sustained cost by 15%
        data.setChakraNature("WATER");
        data.setChakraNatureDiscovered(true);
        assertEquals(0.14f * 0.85f, waterWalk.computeSustainedChakraCost(null, data, 0.14f), 0.0001f);
        assertEquals(0.12f * 0.85f, waterWalk.computeSustainedChakraCost(null, data, 0.12f), 0.0001f);
        assertEquals(1.0f * 0.85f, waterWalk.computeSustainedChakraCost(null, data, 1.0f), 0.0001f);

        // Active Rinnegan stacks another 15% discount on Water Walk sustained cost
        data.getToggleAbilityData().addAbility(RINNEGAN);
        assertEquals(0.14f * 0.85f * 0.85f, waterWalk.computeSustainedChakraCost(null, data, 0.14f), 0.0001f);

        // Floor of 0.01f is respected for tiny costs
        assertEquals(0.01f, waterWalk.computeSustainedChakraCost(null, data, 0.005f), 0.0001f);
        assertEquals(0.0f, waterWalk.computeSustainedChakraCost(null, data, 0.0f), 0.0001f);
    }

    @Test
    @DisplayName("WaterWalkAbility climb helpers avoid server runaway loop and ServerGamePacketListenerImplMixin resets anti-fly counters")
    void wallWalkMovementAndAntiFlyMixinReset() throws IOException {
        // Pure climb/hover helpers: client drives upward climb only on active input/collision/horizontal motion
        assertTrue(WaterWalkAbility.shouldClimbWall(0.5F, false, 0.0D));
        assertTrue(WaterWalkAbility.shouldClimbWall(0.0F, true, 0.0D));
        assertTrue(WaterWalkAbility.shouldClimbWall(0.0F, false, 0.01D));
        assertFalse(WaterWalkAbility.shouldClimbWall(0.0F, false, 0.0D));

        // Client with upward velocity but no input/collision/horizontal movement must NOT re-trigger 0.28 climb
        assertEquals(0.28D, WaterWalkAbility.computeWallWalkYSpeed(true, 0.0D, 1.0F, false, 0.0D), 0.0001D);
        assertEquals(0.10D, WaterWalkAbility.computeWallWalkYSpeed(true, 0.10D, 0.0F, false, 0.0D), 0.0001D);
        assertEquals(0.0D, WaterWalkAbility.computeWallWalkYSpeed(true, -0.08D, 0.0F, false, 0.0D), 0.0001D);

        // Server never injects artificial 0.28D climb and only clamps downward fall (< 0.0 -> 0.0)
        assertEquals(0.0D, WaterWalkAbility.computeWallWalkYSpeed(false, 0.0D, 1.0F, true, 0.2D), 0.0001D);
        assertEquals(0.0D, WaterWalkAbility.computeWallWalkYSpeed(false, -0.15D, 0.0F, false, 0.0D), 0.0001D);

        // 360° tangent-space wall walk (wall normal points toward player: -Z)
        Vec3 wallNormal = new Vec3(0.0D, 0.0D, -1.0D);
        Vec3 lookIntoWall = new Vec3(0.0D, 0.0D, 1.0D);
        // Idle clings firmly
        assertEquals(Vec3.ZERO, WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 0.0F, 0.0F, 0.0F, 0.24D));
        // Straight ahead + W climbs up
        Vec3 climbUp = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 1.0F, 0.0F, 0.0F, 0.24D);
        assertTrue(climbUp.y > 0.20D && climbUp.z > 0.0D, "Facing wall + W must climb up with wall stickiness");
        // Looking down (>25 deg) + W descends
        Vec3 climbDown = WaterWalkAbility.computeWallWalkVelocity(wallNormal, new Vec3(0.0D, -0.64D, 0.77D), 1.0F, 0.0F, 40.0F, 0.24D);
        assertTrue(climbDown.y < -0.20D, "Looking down + W must descend");
        // Facing wall + S descends
        Vec3 backDown = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, -1.0F, 0.0F, 0.0F, 0.24D);
        assertTrue(backDown.y < -0.20D, "Facing wall + S must descend");
        // Facing wall + A (xxa=+1) moves purely left (+X) without forced climb
        Vec3 strafeLeft = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 0.0F, 1.0F, 0.0F, 0.24D);
        assertTrue(strafeLeft.x > 0.20D && Math.abs(strafeLeft.y) < 1.0E-4D, "Facing wall + A must strafe horizontally left");
        // Facing wall + D (xxa=-1) moves purely right (-X) without forced climb
        Vec3 strafeRight = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 0.0F, -1.0F, 0.0F, 0.24D);
        assertTrue(strafeRight.x < -0.20D && Math.abs(strafeRight.y) < 1.0E-4D, "Facing wall + D must strafe horizontally right");
        // Diagonal W+A moves up AND left
        Vec3 diagUpLeft = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookIntoWall, 1.0F, 1.0F, 0.0F, 0.24D);
        assertTrue(diagUpLeft.x > 0.12D && diagUpLeft.y > 0.12D, "Facing wall + W+A must move diagonally up-left");
        // Looking away + W detaches cleanly
        assertTrue(WaterWalkAbility.shouldDetachFromWall(wallNormal, new Vec3(0.0D, 0.0D, -1.0D), 1.0F));
        assertFalse(WaterWalkAbility.shouldDetachFromWall(wallNormal, lookIntoWall, 1.0F));

        String waterWalkSrc = Files.readString(Path.of(
                "src/main/java/com/hamzazengin/shinobi/abilities/utility/WaterWalkAbility.java"));
        assertFalse(waterWalkSrc.contains("resultingYSpeed > 0.05D"),
                "Wall climb condition must not self-sustain on resultingYSpeed > 0.05D");
        assertFalse(waterWalkSrc.contains("player.needsSync = true"),
                "Wall-walking must not spam ServerPlayer motion sync packets");
        assertTrue(waterWalkSrc.contains("ninjaData.incrementJutsuMastery(reg, true)"),
                "WaterWalkAbility must use incrementJutsuMastery for Water Nature +25% bonus");

        String mixinSrc = Files.readString(Path.of(
                "src/main/java/com/hamzazengin/shinobi/mixin/common/ServerGamePacketListenerImplMixin.java"));
        assertTrue(mixinSrc.contains("private boolean clientIsFloating;"),
                "Mixin must shadow clientIsFloating");
        assertTrue(mixinSrc.contains("private int aboveGroundTickCount;"),
                "Mixin must shadow aboveGroundTickCount");
        assertTrue(mixinSrc.contains("this.clientIsFloating = false;"),
                "Mixin must reset clientIsFloating during wall-walking");
        assertTrue(mixinSrc.contains("this.aboveGroundTickCount = 0;"),
                "Mixin must reset aboveGroundTickCount during wall-walking");
    }

    @Test
    @DisplayName("WaterWalk mastery gain scales +25% with discovered Water Chakra Nature")
    void waterWalkMasteryGainWithWaterNature() {
        Identifier waterWalkId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "water_walk");
        WaterWalkAbility waterWalk = new WaterWalkAbility();
        waterWalk.setRegistryName(waterWalkId);
        assertEquals(ChakraElement.WATER, waterWalk.getChakraElement());

        NinjaData waterNinja = new NinjaData(true);
        waterNinja.forceSetClan(UCHIHA);
        waterNinja.setChakraNature("WATER");
        waterNinja.setChakraNatureDiscovered(false);
        assertFalse(ChakraNatureLogic.hasNatureBonus(waterNinja, waterWalk.getChakraElement()));

        // Toggle mastery gain at mastery 0: base = 2, with Water Nature affinity = 3
        java.util.Map<Identifier, Integer> noAffinityMap = new java.util.HashMap<>();
        NinjaMasteryHelper.incrementJutsuMastery(
                noAffinityMap, waterWalkId, true, waterNinja.getClan(),
                ChakraNatureLogic.hasNatureBonus(waterNinja, waterWalk.getChakraElement()));
        assertEquals(2, noAffinityMap.get(waterWalkId));

        waterNinja.setChakraNatureDiscovered(true);
        assertTrue(ChakraNatureLogic.hasNatureBonus(waterNinja, waterWalk.getChakraElement()));

        java.util.Map<Identifier, Integer> waterAffinityMap = new java.util.HashMap<>();
        NinjaMasteryHelper.incrementJutsuMastery(
                waterAffinityMap, waterWalkId, true, waterNinja.getClan(),
                ChakraNatureLogic.hasNatureBonus(waterNinja, waterWalk.getChakraElement()));
        assertEquals(3, waterAffinityMap.get(waterWalkId));
    }

    @Test
    @DisplayName("SusanooRibcage and Summoning apply Rinnegan +15% bonus without double-applying powerMult")
    void susanooRibcageAndSummoningRinneganBonuses() throws IOException {
        Identifier ribId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage");
        Identifier summonId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "summoning");

        JutsuDataManager.applySynced(Map.of(
                ribId, new JutsuDataManager.JutsuStats(60.0f, 0.0f, 100, 0.0f, null, Map.of("drain_per_tick", 0.35f)),
                summonId, new JutsuDataManager.JutsuStats(40.0f, 0.0f, 400, 11.0f, null, Map.of())
        ));

        SusanooRibcageAbility ribcage = new SusanooRibcageAbility();
        ribcage.setRegistryName(ribId);
        SummoningAbility summoning = new SummoningAbility();
        summoning.setRegistryName(summonId);

        NinjaData data = new NinjaData(true);
        data.addMastery(ribId, 150);   // tier 3 -> powerMult 1.25f
        data.addMastery(summonId, 150); // tier 3 -> powerMult 1.25f

        // Without Rinnegan: Susanoo Ribcage keeps 6.0f * 1.25f = 7.5f, Summoning keeps 11.0f base (applied once in applyContractStats)
        assertEquals(6.0f * 1.25f, ribcage.getAuraDamage(data), 0.001f);
        assertEquals(11.0f, summoning.getEffectiveBaseAttackDamage(data), 0.001f);

        // With Rinnegan active: +15% bonus applied once on each
        data.getToggleAbilityData().addAbility(RINNEGAN);
        assertEquals(6.0f * 1.25f * 1.15f, ribcage.getAuraDamage(data), 0.001f);
        assertEquals(11.0f * 1.15f, summoning.getEffectiveBaseAttackDamage(data), 0.001f);

        String summonSrc = Files.readString(Path.of(
                "src/main/java/com/hamzazengin/shinobi/abilities/jutsus/SummoningAbility.java"));
        assertFalse(summonSrc.contains("applyContractStats(powerMult, this.getDamage(ninjaData))"),
                "SummoningAbility must not pass getDamage(ninjaData) into applyContractStats (would double-apply powerMult)");
    }
}
