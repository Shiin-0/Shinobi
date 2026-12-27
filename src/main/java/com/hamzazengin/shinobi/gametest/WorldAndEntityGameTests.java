package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper;
import com.hamzazengin.shinobi.entity.mob.ChakraWolfEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;

/**
 * GameTests covering villages, structures, template pools, advancements, entities, and the expansion integration suite.
 */
final class WorldAndEntityGameTests {

    private WorldAndEntityGameTests() {
    }

    static void testExpansionStructuresAndEntities(GameTestHelper helper) {
        JutsuAndCombatGameTests.checkPhase1AbilitiesRegistered(helper);
        ItemAndBlockGameTests.checkKubikiribochoBloodRepair(helper);

        checkVillageEntitiesAndOffers(helper);
        checkStructuresAndTemplatePools(helper);

        Player caster = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos testOrigin = helper.absolutePos(new BlockPos(1, 2, 1));
        caster.setPos(testOrigin.getX() + 0.5D, testOrigin.getY(), testOrigin.getZ() + 0.5D);
        NinjaData casterData = caster.getData(NinjaCapabilityHandler.NINJA_DATA);

        JutsuAndCombatGameTests.checkPhoenixFlowerAndChidoriStream(helper, caster, casterData);
        checkAdvancementsAndWorldgenFeatures(helper);
        ItemAndBlockGameTests.checkPhase2BlocksAndTraps(helper);
        JutsuAndCombatGameTests.checkUnlockRulesAndPhase3Jutsus(helper, caster, casterData);
        ItemAndBlockGameTests.checkPhase3AndV020ItemsAndBlocks(helper, caster);
        checkV020EntitiesAndMissionData(helper);
        JutsuAndCombatGameTests.checkSageModeAndRegistries(helper, caster);
        checkChakraWolf(helper);
        JutsuAndCombatGameTests.checkClanAndAbilityRegistries(helper);
        ItemAndBlockGameTests.checkEnchantTagsAndDispenserSupport(helper, caster, testOrigin);
        JutsuAndCombatGameTests.checkWallWalkProjection(helper);

        VillageNinjaEntity dummyTarget = ShinobiEntities.VILLAGE_NINJA.get().create(
                helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(dummyTarget != null, "Dummy target NPC must instantiate");
        ItemAndBlockGameTests.checkTwinTantoLifecycleAndCombat(helper, caster, dummyTarget);
        if (dummyTarget != null) {
            checkUnderwaterNpcSurfacing(helper, dummyTarget, testOrigin);
            dummyTarget.discard();
        }
        caster.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        caster.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        helper.succeed();
    }

    private static void checkVillageEntitiesAndOffers(GameTestHelper helper) {
        VillageNinjaEntity guard = ShinobiEntities.VILLAGE_NINJA.get().create(
                helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(guard != null, "VillageNinjaEntity must instantiate cleanly");
        if (guard != null) {
            guard.setVillageType(VillageNinjaEntity.VillageType.KUMO);
            guard.equipForVillage(VillageNinjaEntity.VillageType.KUMO, helper.getLevel().getRandom());
            helper.assertTrue(
                    guard.getItemBySlot(EquipmentSlot.HEAD).is(ShinobiItems.HEADBAND_CLOUD.get()),
                    "Kumo Village Ninja must equip Cloud Headband");
            helper.assertTrue(
                    guard.getItemBySlot(EquipmentSlot.CHEST).is(ShinobiItems.CLOUD_JONIN_VEST.get()),
                    "Kumo Village Ninja must equip Cloud Jonin Vest");
        }

        for (var entry : Map.of(
                ShinobiEntities.KONOHA_NINJA.get(), ShinobiItems.HEADBAND_LEAF.get(),
                ShinobiEntities.SUNA_NINJA.get(), ShinobiItems.HEADBAND_SAND.get(),
                ShinobiEntities.KIRI_NINJA.get(), ShinobiItems.HEADBAND_MIST.get(),
                ShinobiEntities.KUMO_NINJA.get(), ShinobiItems.HEADBAND_CLOUD.get(),
                ShinobiEntities.IWA_NINJA.get(), ShinobiItems.HEADBAND_ROCK.get()).entrySet()) {
            var ninja = entry.getKey().create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(ninja != null, "Per-village ninja must instantiate");
            if (ninja != null) {
                ninja.equipForVillage(ninja.getVillageType(), helper.getLevel().getRandom());
                helper.assertTrue(ninja.getItemBySlot(EquipmentSlot.HEAD).is(entry.getValue()),
                        "Per-village ninja must equip matching headband: " + ninja.getVillageType());
            }
        }

        for (var villagerType : List.of(
                ShinobiEntities.KONOHA_VILLAGER.get(),
                ShinobiEntities.SUNA_VILLAGER.get(),
                ShinobiEntities.KIRI_VILLAGER.get(),
                ShinobiEntities.KUMO_VILLAGER.get(),
                ShinobiEntities.IWA_VILLAGER.get())) {
            var villager = villagerType.create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(villager != null, "ShinobiVillagerEntity must instantiate");
            if (villager != null) {
                helper.assertValueEqual(villager.getOffers().size(), 14,
                        "ShinobiVillagerEntity offer count for " + villager.getVillageType());
            }
        }
    }

    private static void checkStructuresAndTemplatePools(GameTestHelper helper) {
        var structureRegistry = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (String structName : new String[]{
                "konoha_village", "suna_village", "kiri_village", "kumo_village", "iwa_village",
                "valley_of_the_end", "chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout"}) {
            helper.assertTrue(
                    structureRegistry.get(ShinobiGameTestSupport.modId(structName)).isPresent(),
                    "Structure must load cleanly: " + structName);
        }

        var poolRegistry = helper.getLevel().registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        for (String poolName : new String[]{
                "konoha_village", "konoha_streets", "konoha_village_addons", "konoha_ichiraku_unique",
                "suna_village", "suna_streets", "suna_village_addons",
                "kiri_village", "kiri_streets", "kiri_village_addons",
                "kumo_village", "kumo_streets", "kumo_village_addons",
                "iwa_village", "iwa_streets", "iwa_village_addons",
                "valley_of_the_end", "valley_of_the_end_addons", "valley_hashirama_pool", "valley_madara_pool", "valley_river_pool",
                "chunin_arena", "chunin_arena_addons", "chunin_kage_pool",
                "myobokuzan_shrine", "myobokuzan_shrine_addons",
                "uchiha_shrine", "uchiha_shrine_addons",
                "akatsuki_hideout", "akatsuki_hideout_addons"}) {
            helper.assertTrue(
                    poolRegistry.get(ShinobiGameTestSupport.modId(poolName)).isPresent(),
                    "Template pool must load cleanly: " + poolName);
        }

        var structMgr = helper.getLevel().getStructureTemplateManager();
        for (String nbtName : new String[]{
                "konoha_plaza", "konoha_main_street", "konoha_crossroad", "konoha_gate", "konoha_training_ground", "konoha_ichiraku_house", "konoha_house", "konoha_house_courtyard", "konoha_house_two_story", "konoha_dojo",
                "suna_dome", "suna_avenue", "suna_courtyard", "suna_gate", "suna_barracks", "suna_workshop", "suna_house_bazaar", "suna_house_terrace",
                "kiri_tower", "kiri_bridge", "kiri_canal_plaza", "kiri_gate", "kiri_harbor_house", "kiri_house_stilt", "kiri_house_teahouse", "kiri_armory",
                "kumo_peak_tower", "kumo_sky_bridge", "kumo_cloud_plaza", "kumo_gate", "kumo_thunder_dojo", "kumo_pavilion", "kumo_house_loft", "kumo_house_veranda",
                "iwa_keep", "iwa_stone_bridge", "iwa_pillars", "iwa_gate", "iwa_forge", "iwa_dwelling", "iwa_house_citadel", "iwa_house_terrace",
                "valley_waterfall", "valley_hashirama_statue", "valley_madara_statue", "valley_lower_river", "valley_canyon_walls", "valley_shore",
                "chunin_arena_floor", "chunin_stands", "chunin_kage_box",
                "myobokuzan_sanctuary", "myobokuzan_torii",
                "uchiha_shrine", "uchiha_courtyard",
                "akatsuki_hideout", "akatsuki_canyon"}) {
            helper.assertTrue(
                    structMgr.get(ShinobiGameTestSupport.modId(nbtName)).isPresent(),
                    "Structure template NBT must load cleanly in StructureTemplateManager: " + nbtName);
        }
    }

    private static void checkAdvancementsAndWorldgenFeatures(GameTestHelper helper) {
        var advancements = helper.getLevel().getServer().getAdvancements();
        for (String advPath : new String[]{
                "shinobi/five_great_nations", "shinobi/sage_of_myobokuzan", "shinobi/seven_swordsmen",
                "shinobi/rank_jonin", "shinobi/rank_anbu", "shinobi/clan_uchiha", "shinobi/clan_hyuga",
                "shinobi/clan_uzumaki", "shinobi/clan_senju", "shinobi/clan_kaguya", "shinobi/clan_nara",
                "shinobi/medical_shinobi", "shinobi/eight_gates_master", "shinobi/master_rasenshuriken",
                "shinobi/thunder_god_kirin", "shinobi/wind_demon_fuma", "shinobi/arena_champion",
                "shinobi/akatsuki_hunter", "shinobi/valley_of_the_end"}) {
            helper.assertTrue(
                    advancements.get(ShinobiGameTestSupport.modId(advPath)) != null,
                    "Advancement must load cleanly: " + advPath);
        }

        helper.assertTrue(
                helper.getLevel().registryAccess()
                        .lookupOrThrow(ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("worldgen/feature")))
                        .get(ShinobiGameTestSupport.modId("ore_chakra_metal")).isPresent(),
                "Chakra Metal ore feature must load cleanly in worldgen/feature registry");
        helper.assertTrue(
                helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                        .get(ShinobiGameTestSupport.modId("ore_chakra_metal_placed")).isPresent(),
                "Chakra Metal ore placed feature must load cleanly in worldgen/placed_feature registry");
        helper.assertTrue(
                helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE_TYPE)
                        .get(ShinobiGameTestSupport.modId("anchored_jigsaw")).isPresent(),
                "Custom shinobi:anchored_jigsaw StructureType must be registered");
    }

    private static void checkV020EntitiesAndMissionData(GameTestHelper helper) {
        helper.assertTrue(ShinobiEntities.HIRAISHIN_KUNAI.get() != null, "Hiraishin Kunai entity must be registered");
        helper.assertTrue(ShinobiEntities.SAGE_TRIAL_BOSS.get() != null, "Sage Trial Boss entity must be registered");
        helper.assertTrue(ShinobiEntities.SAGE_TRIAL_BOSS.get().getWidth() >= 2.0F,
                "Toad Sage Boss hitbox width must match 3D toad boss model");
        helper.assertTrue(MissionDataManager.getAll().size() >= 9,
                "MissionDataManager must expose at least 9 missions");
    }

    private static void checkChakraWolf(GameTestHelper helper) {
        helper.assertTrue(ShinobiEntities.CHAKRA_WOLF.get() != null, "Chakra Wolf entity must be registered");
        helper.assertTrue(ShinobiEntities.CHAKRA_WOLF.get().getWidth() >= 0.8F,
                "Chakra Wolf hitbox width must be >= 0.8F");
        helper.assertTrue(ShinobiEntities.CHAKRA_WOLF.get().getHeight() >= 1.0F,
                "Chakra Wolf hitbox height must be >= 1.0F");
        ChakraWolfEntity wolf = ShinobiEntities.CHAKRA_WOLF.get().create(
                helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(wolf != null, "ChakraWolfEntity must instantiate cleanly");
        helper.assertTrue(ShinobiItems.CHAKRA_WOLF_SPAWN_EGG.get() != null,
                "Chakra Wolf spawn egg must be registered");
        ItemStack wolfEggStack = new ItemStack(ShinobiItems.CHAKRA_WOLF_SPAWN_EGG.get());
        helper.assertFalse(wolfEggStack.isEmpty(), "Chakra Wolf spawn egg ItemStack must instantiate");
    }

    private static void checkUnderwaterNpcSurfacing(GameTestHelper helper, VillageNinjaEntity dummyTarget, BlockPos testOrigin) {
        BlockPos waterCol = testOrigin.above(1).east(4);
        helper.setBlock(waterCol, Blocks.WATER.defaultBlockState());
        helper.setBlock(waterCol.above(), Blocks.WATER.defaultBlockState());
        BlockPos absWater = helper.absolutePos(waterCol);
        dummyTarget.setPos(absWater.getX() + 0.5D, absWater.getY() + 0.1D, absWater.getZ() + 0.5D);
        dummyTarget.setDeltaMovement(0.0D, -0.05D, 0.0D);
        helper.assertTrue(dummyTarget.canWalkOnWater(),
                "Chakra NPC canWalkOnWater() must remain active while alive");
        for (int t = 0; t < 15; t++) {
            ShinobiWaterWalkHelper.tickWaterWalk(dummyTarget);
            dummyTarget.setPos(dummyTarget.getX(), dummyTarget.getY() + dummyTarget.getDeltaMovement().y, dummyTarget.getZ());
        }
        helper.assertTrue(dummyTarget.getY() >= absWater.getY() + 1.8D,
                "Submerged chakra NPC must surface cleanly onto water column top, got Y=" + dummyTarget.getY());
    }
}
