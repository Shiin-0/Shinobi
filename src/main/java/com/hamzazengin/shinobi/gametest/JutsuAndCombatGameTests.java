package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.ChakraScalpelAbility;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests covering jutsu registration, chakra/cooldown gating, combat effects, Sage Mode, and wall-walking.
 */
final class JutsuAndCombatGameTests {

    private JutsuAndCombatGameTests() {
    }

    @SuppressWarnings("removal")
    static void testJutsuChakraAndCooldown(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        Ability fireball = ShinobiAbilities.FIREBALL.get();

        helper.assertFalse(ServerSecurityValidator.validateAbilityActivation(player, ninjaData, fireball, true),
                "Locked fireball ability must fail activation check");

        ninjaData.unlockAbility(fireball.getRegistryName());
        ninjaData.setChakra(100.0f);

        helper.assertTrue(ServerSecurityValidator.validateAbilityActivation(player, ninjaData, fireball, true),
                "Unlocked fireball with sufficient chakra must pass activation check");

        boolean paid = fireball.handleCost(player, ninjaData);
        helper.assertTrue(paid, "handleCost should succeed when chakra >= cost");
        helper.assertTrue(ninjaData.getChakra() < 100.0f, "Chakra must be deducted after handleCost");
        helper.assertTrue(ninjaData.getChakraRegenCooldown() > 0, "Chakra regen cooldown must be set after spending chakra");

        if (fireball instanceof Ability.Cooldown cooldownAbility) {
            cooldownAbility.registerCooldown(ninjaData, fireball.getTranslationKey());
            helper.assertFalse(ServerSecurityValidator.validateAbilityActivation(player, ninjaData, fireball, true),
                    "Ability on cooldown must fail activation check");
        }

        helper.succeed();
    }

    static void checkPhase1AbilitiesRegistered(GameTestHelper helper) {
        helper.assertTrue(ShinobiAbilities.PHOENIX_FLOWER.get() != null, "Phoenix Flower ability must be registered");
        helper.assertTrue(ShinobiAbilities.CHIDORI_STREAM.get() != null, "Chidori Stream ability must be registered");
        helper.assertTrue(ShinobiAbilities.MYSTICAL_PALM.get() != null, "Mystical Palm ability must be registered");
    }

    static void checkPhoenixFlowerAndChidoriStream(GameTestHelper helper, Player caster, NinjaData casterData) {
        ShinobiAbilities.PHOENIX_FLOWER.get().performServer(caster, casterData, 0);
        var fireballs = helper.getLevel().getEntitiesOfClass(
                FireballJutsuEntity.class,
                caster.getBoundingBox().inflate(8.0D),
                fb -> fb.getOwner() == caster && fb.isPhoenixMini());
        helper.assertValueEqual(fireballs.size(), 4, "Phoenix Flower mini fireball spawn count");
        for (var fb : fireballs) {
            fb.tick();
            helper.assertTrue(fb.isAlive(), "Phoenix Flower mini fireball must not self-clash with sibling fireballs");
        }

        ShinobiAbilities.CHIDORI_STREAM.get().performServer(caster, casterData, 0);
        var fields = helper.getLevel().getEntitiesOfClass(
                JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(6.0D),
                fx -> fx.getVisualType() == JutsuVisualEffectEntity.TYPE_CHIDORI_BURST
                        && fx.getTargetId() == caster.getId());
        helper.assertValueEqual(fields.size(), 1, "Chidori Stream persistent electric field entity count");
        helper.assertTrue(fields.get(0).getMaxLife() >= 30, "Chidori Stream field maxLife must be >= 30 ticks (1.5s)");
    }

    static void checkUnlockRulesAndPhase3Jutsus(GameTestHelper helper, Player caster, NinjaData casterData) {
        // Phase 2 live declarative JutsuUnlockRules check on registered abilities
        helper.assertTrue(ShinobiAbilities.RASENGAN.get().requiresScroll(), "Registered Rasengan must require scroll");
        helper.assertTrue("uchiha".equals(ShinobiAbilities.SHARINGAN.get().getRequiredClanPath()), "Registered Sharingan must require uchiha clan");

        // Phase 3 live jutsu checks
        helper.assertTrue(ShinobiAbilities.ASH_PILE_BURNING.get() != null, "Ash Pile Burning ability must be registered");
        helper.assertTrue(ShinobiAbilities.WATER_ENCAMPMENT_WALL.get() != null, "Water Encampment Wall ability must be registered");
        helper.assertTrue(ShinobiAbilities.CHAKRA_SCALPEL.get() != null, "Chakra Scalpel ability must be registered");

        ShinobiAbilities.ASH_PILE_BURNING.get().performServer(caster, casterData, 0);
        var ashClouds = helper.getLevel().getEntitiesOfClass(
                JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(14.0D),
                fx -> fx.getVisualType() == JutsuVisualEffectEntity.TYPE_ASH_CLOUD);
        helper.assertValueEqual(ashClouds.size(), 1, "Ash Pile Burning cloud entity count");
        ashClouds.get(0).detonateAshCloud(helper.getLevel());
        helper.assertFalse(ashClouds.get(0).isAlive(), "Detonated Ash Cloud must discard cleanly");

        ShinobiAbilities.WATER_ENCAMPMENT_WALL.get().performServer(caster, casterData, 0);
        var waterWalls = helper.getLevel().getEntitiesOfClass(
                JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(8.0D),
                fx -> fx.getVisualType() == JutsuVisualEffectEntity.TYPE_WATER_WALL);
        helper.assertValueEqual(waterWalls.size(), 1, "Water Encampment Wall barrier entity count");

        ShinobiAbilities.CHAKRA_SCALPEL.get().performServer(caster, casterData, 0);
        helper.assertTrue("chakra_scalpel".equals(casterData.getActiveHandJutsu()), "Chakra Scalpel must set activeHandJutsu");
        helper.assertTrue(casterData.getActiveHandJutsuTicks() >= 200, "Chakra Scalpel duration must be >= 200 ticks");
        ChakraScalpelAbility.executeStrike(caster, casterData, null);
        helper.assertTrue("chakra_scalpel".equals(casterData.getActiveHandJutsu()), "Chakra Scalpel must remain active after strike");
    }

    static void checkSageModeAndRegistries(GameTestHelper helper, Player caster) {
        helper.assertTrue(ShinobiAbilities.HIRAISHIN.get() != null, "Hiraishin ability must be registered");
        helper.assertTrue(ShinobiAbilities.SAGE_MODE.get() != null, "Sage Mode ability must be registered");

        SageModeHelper.activateSageMode(caster, 1, false);
        helper.assertTrue(SageModeHelper.isSageModeActive(caster),
                "Sage Mode must activate via SageModeHelper");
        helper.assertTrue(SageModeHelper.applySageModeDamageMultiplier(10.0F, caster) > 11.9F,
                "Active Stage 1 Sage Mode must boost damage by +20%");
        SageModeHelper.activateSageMode(caster, 3, false);
        helper.assertTrue(SageModeHelper.applySageModeDamageMultiplier(10.0F, caster) > 14.4F,
                "Active Stage 3 Sage Mode must boost damage by +45%");
    }

    static void checkClanAndAbilityRegistries(GameTestHelper helper) {
        helper.assertTrue(ShinobiClans.getAllClanIds().size() >= 7,
                "ShinobiClans.getAllClanIds() must expose all registered clans");
        helper.assertTrue(ShinobiAbilities.getAllAbilityIds().size() >= 40,
                "ShinobiAbilities.getAllAbilityIds() must expose all registered abilities");
    }

    static void checkWallWalkProjection(GameTestHelper helper) {
        Vec3 wallNormal = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 lookAtWall = new Vec3(0.0D, 0.0D, -1.0D);
        Vec3 idleVel = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookAtWall, 0.0F, 0.0F, 0.0F, 0.24D);
        helper.assertTrue(Math.abs(idleVel.y) < 1.0E-4D && Math.abs(idleVel.x) < 1.0E-4D,
                "Wall-walk idle input must cling without drifting");
        Vec3 upVel = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookAtWall, 1.0F, 0.0F, 0.0F, 0.24D);
        helper.assertTrue(upVel.y > 0.1D, "Wall-walk W looking at wall must climb up");
        Vec3 downVel = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookAtWall, 1.0F, 0.0F, 45.0F, 0.24D);
        helper.assertTrue(downVel.y < -0.1D, "Wall-walk W looking down must descend");
        Vec3 strafeVel = WaterWalkAbility.computeWallWalkVelocity(wallNormal, lookAtWall, 0.0F, 1.0F, 0.0F, 0.24D);
        helper.assertTrue(Math.abs(strafeVel.x) > 0.1D && Math.abs(strafeVel.y) < 1.0E-4D,
                "Wall-walk strafe input must move horizontally along wall plane");
    }
}
