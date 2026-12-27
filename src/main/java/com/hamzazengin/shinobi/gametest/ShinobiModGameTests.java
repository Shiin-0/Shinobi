package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import com.hamzazengin.shinobi.network.c2s.ServerSelectClanPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.Consumer;

/**
 * NeoForge GameTests for Shinobi server security, jutsu execution, capability state, and packet codecs.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShinobiModGameTests {

    private static final Identifier EMPTY_STRUCTURE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "empty");

    private static final ResourceKey<Consumer<GameTestHelper>> FN_SECURITY_AND_RATE_LIMIT =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "security_and_rate_limit"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_JUTSU_CHAKRA_AND_COOLDOWN =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_chakra_and_cooldown"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_MISSION_AND_PACKET_CODECS =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "mission_and_packet_codecs"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_EXPANSION_INTEGRATION =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "expansion_structures_and_entities"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_PHASE3A_BUILDING_MATERIALS =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "phase3a_building_materials"));
    private static final ResourceKey<Consumer<GameTestHelper>> FN_PHASE4A_SOUND_EVENTS =
            ResourceKey.create(Registries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "phase4a_sound_events"));

    public static boolean isGameTestEnabled() {
        return isGameTestEnabled(
                Boolean.getBoolean("neoforge.enableGameTest"),
                System.getProperty("neoforge.enabledGameTestNamespaces", "")
        );
    }

    public static boolean isGameTestEnabled(boolean enableFlag, String enabledNamespaces) {
        if (enableFlag) {
            return true;
        }
        if (enabledNamespaces == null || enabledNamespaces.isBlank()) {
            return false;
        }
        for (String namespace : enabledNamespaces.split(",")) {
            if (ShinobiMod.MOD_ID.equals(namespace.trim())) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void registerTestFunctions(RegisterEvent event) {
        if (!isGameTestEnabled()) {
            return;
        }
        event.register(Registries.TEST_FUNCTION, helper -> {
            helper.register(FN_SECURITY_AND_RATE_LIMIT, ShinobiModGameTests::testSecurityAndRateLimit);
            helper.register(FN_JUTSU_CHAKRA_AND_COOLDOWN, ShinobiModGameTests::testJutsuChakraAndCooldown);
            helper.register(FN_MISSION_AND_PACKET_CODECS, ShinobiModGameTests::testMissionAndPacketCodecs);
            helper.register(FN_EXPANSION_INTEGRATION, ShinobiModGameTests::testExpansionStructuresAndEntities);
            helper.register(FN_PHASE3A_BUILDING_MATERIALS, ShinobiModGameTests::testPhase3ABuildingMaterials);
            helper.register(FN_PHASE4A_SOUND_EVENTS, ShinobiModGameTests::phase4aSoundEventsRegistered);
        });
    }

    @SubscribeEvent
    public static void registerGameTests(RegisterGameTestsEvent event) {
        if (!isGameTestEnabled()) {
            return;
        }
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "default"),
                new TestEnvironmentDefinition.AllOf()
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "security_and_rate_limit"),
                new FunctionGameTestInstance(FN_SECURITY_AND_RATE_LIMIT, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "jutsu_chakra_and_cooldown"),
                new FunctionGameTestInstance(FN_JUTSU_CHAKRA_AND_COOLDOWN, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "mission_and_packet_codecs"),
                new FunctionGameTestInstance(FN_MISSION_AND_PACKET_CODECS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "expansion_structures_and_entities"),
                new FunctionGameTestInstance(FN_EXPANSION_INTEGRATION, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "phase3a_building_materials"),
                new FunctionGameTestInstance(FN_PHASE3A_BUILDING_MATERIALS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
        event.registerTest(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "phase4a_sound_events"),
                new FunctionGameTestInstance(FN_PHASE4A_SOUND_EVENTS, new TestData<>(env, EMPTY_STRUCTURE, 40, 0, true))
        );
    }

    @SuppressWarnings("removal")
    private static void testSecurityAndRateLimit(GameTestHelper helper) {
        ServerSecurityValidator.resetRateLimits();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);

        helper.assertTrue(ServerSecurityValidator.validatePlayerState(player), "Live mock player must pass player state check");

        for (int i = 0; i < ServerSecurityValidator.MAX_PACKETS_PER_WINDOW; i++) {
            helper.assertTrue(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                    "Packet within rate limit window should be allowed");
        }
        helper.assertFalse(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                "Packet exceeding MAX_PACKETS_PER_WINDOW must be rejected");

        ServerSecurityValidator.clearPlayer(player.getUUID());
        helper.assertTrue(ServerSecurityValidator.validateRateLimit(player, "TestPacket"),
                "Cleared player should be allowed again");

        Identifier defaultClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi");
        Identifier uchihaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        helper.assertFalse(ServerSecurityValidator.validateClanSelection(player, ninjaData, defaultClan),
                "Default shinobi clan cannot be manually selected");
        helper.assertTrue(ServerSecurityValidator.validateClanSelection(player, ninjaData, uchihaClan),
                "Valid clan should be selectable when unlocked");

        ninjaData.setClan(uchihaClan);
        ninjaData.setClanLocked(true);
        helper.assertFalse(ServerSecurityValidator.validateClanSelection(player, ninjaData, uchihaClan),
                "Locked clan must reject subsequent clan selection");

        ServerSecurityValidator.resetRateLimits();
        helper.succeed();
    }

    @SuppressWarnings("removal")
    private static void testJutsuChakraAndCooldown(GameTestHelper helper) {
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

    @SuppressWarnings("removal")
    private static void testMissionAndPacketCodecs(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);

        // Mission lifecycle on ServerPlayer capability
        ninjaData.acceptMission(NinjaMission.D_RANK_PATROL);
        helper.assertValueEqual(ninjaData.getActiveMissionId(), NinjaMission.D_RANK_PATROL.getId(), "active mission id");

        for (int i = 0; i < NinjaMission.D_RANK_PATROL.getTargetCount(); i++) {
            ninjaData.incrementMissionProgress(1);
        }
        helper.assertTrue(ninjaData.claimMissionReward(), "Completed mission reward should be claimable");
        helper.assertValueEqual(ninjaData.getCompletedMissionsCount(), 1, "completed missions count");
        helper.assertValueEqual(ninjaData.getRank(), NinjaRank.ACADEMY_STUDENT.name(), "initial rank");

        // Packet codec round-trips
        Identifier expectedAbilityId = ShinobiAbilities.FIREBALL.getId();
        FriendlyByteBuf abilityBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerAbilityActivatePacket.encode(new ServerAbilityActivatePacket(expectedAbilityId), abilityBuf);
            ServerAbilityActivatePacket decodedAbility = ServerAbilityActivatePacket.decode(abilityBuf);
            helper.assertTrue(decodedAbility.type().equals(ServerAbilityActivatePacket.TYPE), "ability packet type");
            helper.assertTrue(expectedAbilityId.equals(decodedAbility.getAbilityId()), "ability packet abilityId");
        } finally {
            abilityBuf.release();
        }

        Identifier expectedClanId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        FriendlyByteBuf clanBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerSelectClanPacket.encode(new ServerSelectClanPacket(expectedClanId), clanBuf);
            ServerSelectClanPacket decodedClan = ServerSelectClanPacket.decode(clanBuf);
            helper.assertTrue(decodedClan.type().equals(ServerSelectClanPacket.TYPE), "clan packet type");
            helper.assertTrue(expectedClanId.equals(decodedClan.getClanId()), "clan packet clanId");
        } finally {
            clanBuf.release();
        }

        FriendlyByteBuf missionBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerMissionActionPacket.encode(
                    new ServerMissionActionPacket(ServerMissionActionPacket.Action.ACCEPT_MISSION, NinjaMission.D_RANK_PATROL.getId()),
                    missionBuf);
            ServerMissionActionPacket decodedMission = ServerMissionActionPacket.decode(missionBuf);
            helper.assertTrue(decodedMission.type().equals(ServerMissionActionPacket.TYPE), "mission packet type");
            helper.assertValueEqual(decodedMission.action(), ServerMissionActionPacket.Action.ACCEPT_MISSION, "mission packet action");
            helper.assertValueEqual(decodedMission.missionId(), NinjaMission.D_RANK_PATROL.getId(), "mission packet missionId");
        } finally {
            missionBuf.release();
        }

        FriendlyByteBuf rankBuf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ServerRankUpPacket.encode(new ServerRankUpPacket(), rankBuf);
            ServerRankUpPacket decodedRank = ServerRankUpPacket.decode(rankBuf);
            helper.assertTrue(decodedRank.type().equals(ServerRankUpPacket.TYPE), "rank packet type");
        } finally {
            rankBuf.release();
        }

        helper.succeed();
    }

    private static void testExpansionStructuresAndEntities(GameTestHelper helper) {
        // Phase 1 abilities registered
        helper.assertTrue(ShinobiAbilities.PHOENIX_FLOWER.get() != null, "Phoenix Flower ability must be registered");
        helper.assertTrue(ShinobiAbilities.CHIDORI_STREAM.get() != null, "Chidori Stream ability must be registered");
        helper.assertTrue(ShinobiAbilities.MYSTICAL_PALM.get() != null, "Mystical Palm ability must be registered");

        // Phase 2 Kubikiribocho live ItemStack blood-repair check
        net.minecraft.world.item.ItemStack blade = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.KUBIKIRIBOCHO.get());
        blade.setDamageValue(50);
        com.hamzazengin.shinobi.item.weapons.KubikiribochoItem.applyBloodRepair(blade, true);
        helper.assertValueEqual(blade.getDamageValue(), 35, "Kubikiribocho kill repair");

        // Phase 3 & 2nd Revision VillageNinja & ShinobiVillager spawns and merchant offers
        com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity guard =
                com.hamzazengin.shinobi.entity.ShinobiEntities.VILLAGE_NINJA.get().create(
                        helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        helper.assertTrue(guard != null, "VillageNinjaEntity must instantiate cleanly");
        if (guard != null) {
            guard.setVillageType(com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity.VillageType.KUMO);
            guard.equipForVillage(com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity.VillageType.KUMO, helper.getLevel().getRandom());
            helper.assertTrue(
                    guard.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(
                            com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_CLOUD.get()),
                    "Kumo Village Ninja must equip Cloud Headband");
            helper.assertTrue(
                    guard.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(
                            com.hamzazengin.shinobi.item.ShinobiItems.CLOUD_JONIN_VEST.get()),
                    "Kumo Village Ninja must equip Cloud Jonin Vest");
        }

        for (var entry : java.util.Map.of(
                com.hamzazengin.shinobi.entity.ShinobiEntities.KONOHA_NINJA.get(), com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_LEAF.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.SUNA_NINJA.get(), com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_SAND.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.KIRI_NINJA.get(), com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_MIST.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.KUMO_NINJA.get(), com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_CLOUD.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.IWA_NINJA.get(), com.hamzazengin.shinobi.item.ShinobiItems.HEADBAND_ROCK.get()).entrySet()) {
            var ninja = entry.getKey().create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            helper.assertTrue(ninja != null, "Per-village ninja must instantiate");
            if (ninja != null) {
                ninja.equipForVillage(ninja.getVillageType(), helper.getLevel().getRandom());
                helper.assertTrue(ninja.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(entry.getValue()),
                        "Per-village ninja must equip matching headband: " + ninja.getVillageType());
            }
        }

        for (var villagerType : java.util.List.of(
                com.hamzazengin.shinobi.entity.ShinobiEntities.KONOHA_VILLAGER.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.SUNA_VILLAGER.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.KIRI_VILLAGER.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.KUMO_VILLAGER.get(),
                com.hamzazengin.shinobi.entity.ShinobiEntities.IWA_VILLAGER.get())) {
            var villager = villagerType.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            helper.assertTrue(villager != null, "ShinobiVillagerEntity must instantiate");
            if (villager != null) {
                helper.assertValueEqual(villager.getOffers().size(), 14,
                        "ShinobiVillagerEntity offer count for " + villager.getVillageType());
            }
        }

        // Phase 3 structures & template pools loaded cleanly in datapack registries
        var structureRegistry = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (String structName : new String[]{
                "konoha_village", "suna_village", "kiri_village", "kumo_village", "iwa_village",
                "valley_of_the_end", "chunin_arena", "myobokuzan_shrine", "uchiha_shrine", "akatsuki_hideout"}) {
            helper.assertTrue(
                    structureRegistry.get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, structName)).isPresent(),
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
                    poolRegistry.get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, poolName)).isPresent(),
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
                    structMgr.get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, nbtName)).isPresent(),
                    "Structure template NBT must load cleanly in StructureTemplateManager: " + nbtName);
        }

        // Verify Phoenix Flower spawns 4 mini fireballs and Chidori Stream spawns persistent field effect
        net.minecraft.world.entity.player.Player caster = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        net.minecraft.core.BlockPos testOrigin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        caster.setPos(testOrigin.getX() + 0.5D, testOrigin.getY(), testOrigin.getZ() + 0.5D);
        NinjaData casterData = caster.getData(NinjaCapabilityHandler.NINJA_DATA);
        ShinobiAbilities.PHOENIX_FLOWER.get().performServer(caster, casterData, 0);
        var fireballs = helper.getLevel().getEntitiesOfClass(
                com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity.class,
                caster.getBoundingBox().inflate(8.0D),
                fb -> fb.getOwner() == caster && fb.isPhoenixMini());
        helper.assertValueEqual(fireballs.size(), 4, "Phoenix Flower mini fireball spawn count");
        for (var fb : fireballs) {
            fb.tick();
            helper.assertTrue(fb.isAlive(), "Phoenix Flower mini fireball must not self-clash with sibling fireballs");
        }

        ShinobiAbilities.CHIDORI_STREAM.get().performServer(caster, casterData, 0);
        var fields = helper.getLevel().getEntitiesOfClass(
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(6.0D),
                fx -> fx.getVisualType() == com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_CHIDORI_BURST
                        && fx.getTargetId() == caster.getId());
        helper.assertValueEqual(fields.size(), 1, "Chidori Stream persistent electric field entity count");
        helper.assertTrue(fields.get(0).getMaxLife() >= 30, "Chidori Stream field maxLife must be >= 30 ticks (1.5s)");

        var advancements = helper.getLevel().getServer().getAdvancements();
        for (String advPath : new String[]{
                "shinobi/five_great_nations", "shinobi/sage_of_myobokuzan", "shinobi/seven_swordsmen",
                "shinobi/rank_jonin", "shinobi/rank_anbu", "shinobi/clan_uchiha", "shinobi/clan_hyuga",
                "shinobi/clan_uzumaki", "shinobi/clan_senju", "shinobi/clan_kaguya", "shinobi/clan_nara",
                "shinobi/medical_shinobi", "shinobi/eight_gates_master", "shinobi/master_rasenshuriken",
                "shinobi/thunder_god_kirin", "shinobi/wind_demon_fuma", "shinobi/arena_champion",
                "shinobi/akatsuki_hunter", "shinobi/valley_of_the_end"}) {
            helper.assertTrue(
                    advancements.get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, advPath)) != null,
                    "Advancement must load cleanly: " + advPath);
        }

        // Phase 2 registry checks
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.CHAKRA_METAL_ORE.get() != null, "Chakra Metal Ore must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.DEEPSLATE_CHAKRA_METAL_ORE.get() != null, "Deepslate Chakra Metal Ore must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.CHAKRA_METAL_BLOCK.get() != null, "Chakra Metal Block must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.MAKIBISHI.get() != null, "Makibishi must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.WIRE_TRAP.get() != null, "Wire Trap must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.WEAPON_RACK.get() != null, "Weapon Rack must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.RAW_CHAKRA_METAL.get() != null, "Raw Chakra Metal must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlockEntities.WEAPON_RACK.get() != null, "Weapon Rack BlockEntity must be registered");
        helper.assertTrue(
                helper.getLevel().registryAccess()
                        .lookupOrThrow(ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("worldgen/feature")))
                        .get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "ore_chakra_metal")).isPresent(),
                "Chakra Metal ore feature must load cleanly in worldgen/feature registry");
        helper.assertTrue(
                helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
                        .get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "ore_chakra_metal_placed")).isPresent(),
                "Chakra Metal ore placed feature must load cleanly in worldgen/placed_feature registry");

        // Phase 2 live WeaponRackBlock + WeaponRackBlockEntity comparator & slot workflow
        net.minecraft.core.BlockPos rackPos = new net.minecraft.core.BlockPos(2, 1, 2);
        helper.setBlock(rackPos, com.hamzazengin.shinobi.block.ShinobiBlocks.WEAPON_RACK.get().defaultBlockState());
        com.hamzazengin.shinobi.block.WeaponRackBlockEntity rackEntity =
                helper.getBlockEntity(rackPos, com.hamzazengin.shinobi.block.WeaponRackBlockEntity.class);
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 0, "Empty weapon rack analog signal");

        net.minecraft.world.item.ItemStack kunaiStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.KUNAI.get(), 2);
        int slot1 = rackEntity.placeItem(com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_UPPER, kunaiStack);
        helper.assertValueEqual(slot1, com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_UPPER, "Weapon rack upper slot placement");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 7, "1-slot weapon rack analog signal");

        net.minecraft.world.item.ItemStack shurikenStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.SHURIKEN.get(), 1);
        int slot2 = rackEntity.placeItem(com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_LOWER, shurikenStack);
        helper.assertValueEqual(slot2, com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_LOWER, "Weapon rack lower slot placement");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 15, "Full weapon rack analog signal");

        net.minecraft.world.item.ItemStack extracted = rackEntity.takeItem(com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_UPPER);
        helper.assertTrue(extracted.is(com.hamzazengin.shinobi.item.ShinobiItems.KUNAI.get()), "Weapon rack should return Kunai");
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 7, "Weapon rack analog signal after 1 extract");
        rackEntity.takeItem(com.hamzazengin.shinobi.block.WeaponRackBlockEntity.SLOT_LOWER);
        helper.assertValueEqual(rackEntity.getAnalogOutputSignal(), 0, "Weapon rack analog signal when emptied");

        // Phase 2 live MakibishiBlock state & WireTrapBlock + PaperBombBlock synergy check
        net.minecraft.core.BlockPos trapPos = new net.minecraft.core.BlockPos(3, 1, 2);
        helper.setBlock(trapPos, com.hamzazengin.shinobi.block.ShinobiBlocks.MAKIBISHI.get().defaultBlockState());
        helper.assertValueEqual(
                helper.getBlockState(trapPos).getValue(com.hamzazengin.shinobi.block.weapons.MakibishiBlock.CHARGES),
                com.hamzazengin.shinobi.block.weapons.MakibishiBlock.MAX_CHARGES,
                "Default Makibishi charge count");
        helper.assertTrue(
                com.hamzazengin.shinobi.block.weapons.WireTrapBlock.isPaperBombState(
                        com.hamzazengin.shinobi.block.ShinobiBlocks.PAPER_BOMB.get().defaultBlockState()),
                "WireTrap must recognize PaperBombBlock state");

        // Phase 2 live declarative JutsuUnlockRules check on registered abilities
        helper.assertTrue(ShinobiAbilities.RASENGAN.get().requiresScroll(), "Registered Rasengan must require scroll");
        helper.assertTrue("uchiha".equals(ShinobiAbilities.SHARINGAN.get().getRequiredClanPath()), "Registered Sharingan must require uchiha clan");

        // Phase 3 live registry, jutsu & item integration checks
        helper.assertTrue(ShinobiAbilities.ASH_PILE_BURNING.get() != null, "Ash Pile Burning ability must be registered");
        helper.assertTrue(ShinobiAbilities.WATER_ENCAMPMENT_WALL.get() != null, "Water Encampment Wall ability must be registered");
        helper.assertTrue(ShinobiAbilities.CHAKRA_SCALPEL.get() != null, "Chakra Scalpel ability must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.GUNBAI_UCHIWA.get() != null, "Gunbai Uchiwa must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.MEDICAL_POUCH.get() != null, "Medical Pouch must be registered");

        ShinobiAbilities.ASH_PILE_BURNING.get().performServer(caster, casterData, 0);
        var ashClouds = helper.getLevel().getEntitiesOfClass(
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(14.0D),
                fx -> fx.getVisualType() == com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_ASH_CLOUD);
        helper.assertValueEqual(ashClouds.size(), 1, "Ash Pile Burning cloud entity count");
        ashClouds.get(0).detonateAshCloud(helper.getLevel());
        helper.assertFalse(ashClouds.get(0).isAlive(), "Detonated Ash Cloud must discard cleanly");

        ShinobiAbilities.WATER_ENCAMPMENT_WALL.get().performServer(caster, casterData, 0);
        var waterWalls = helper.getLevel().getEntitiesOfClass(
                com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.class,
                caster.getBoundingBox().inflate(8.0D),
                fx -> fx.getVisualType() == com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity.TYPE_WATER_WALL);
        helper.assertValueEqual(waterWalls.size(), 1, "Water Encampment Wall barrier entity count");

        ShinobiAbilities.CHAKRA_SCALPEL.get().performServer(caster, casterData, 0);
        helper.assertTrue("chakra_scalpel".equals(casterData.getActiveHandJutsu()), "Chakra Scalpel must set activeHandJutsu");
        helper.assertTrue(casterData.getActiveHandJutsuTicks() >= 200, "Chakra Scalpel duration must be >= 200 ticks");
        com.hamzazengin.shinobi.abilities.jutsus.ChakraScalpelAbility.executeStrike(caster, casterData, null);
        helper.assertTrue("chakra_scalpel".equals(casterData.getActiveHandJutsu()), "Chakra Scalpel must remain active after strike");

        caster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 100, 0));
        caster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 100, 1));
        int cleansed = com.hamzazengin.shinobi.item.MedicalPouchItem.cleanseEffects(caster);
        helper.assertValueEqual(cleansed, 2, "Medical Pouch cleansed debuff count");
        helper.assertFalse(caster.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "Poison must be cleansed");

        net.minecraft.world.item.ItemStack pouchStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.MEDICAL_POUCH.get());
        helper.assertValueEqual(pouchStack.getMaxDamage(), com.hamzazengin.shinobi.item.MedicalPouchItem.MAX_DURABILITY,
                "Medical Pouch max durability");
        net.minecraft.world.item.ItemStack gunbaiStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.GUNBAI_UCHIWA.get());
        helper.assertFalse(gunbaiStack.isEmpty(), "Gunbai Uchiwa ItemStack must instantiate");

        helper.assertTrue(
                helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE_TYPE)
                        .get(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "anchored_jigsaw")).isPresent(),
                "Custom shinobi:anchored_jigsaw StructureType must be registered");

        // v0.2.0 live registry, Mission Board, Mission v2, Hiraishin & Sage Mode checks
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.FLASH_BOMB.get() != null, "Flash Bomb item must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.HIRAISHIN_KUNAI.get() != null, "Hiraishin Kunai item must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.SAGE_TRIAL_BOSS_SPAWN_EGG.get() != null, "Sage Trial Boss spawn egg must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.MISSION_BOARD.get() != null, "Mission Board block must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.FLASH_BOMB.get() != null, "Flash Bomb entity must be registered");
        var directFlash = com.hamzazengin.shinobi.entity.projectile.FlashBombEntity.computePlayerFlash(
                new net.minecraft.world.phys.Vec3(0.0D, 64.0D, 0.0D),
                new net.minecraft.world.phys.Vec3(1.0D, 0.0D, 0.0D),
                new net.minecraft.world.phys.Vec3(1.0D, 64.0D, 0.0D),
                1.0D);
        var awayFlash = com.hamzazengin.shinobi.entity.projectile.FlashBombEntity.computePlayerFlash(
                new net.minecraft.world.phys.Vec3(0.0D, 64.0D, 0.0D),
                new net.minecraft.world.phys.Vec3(-1.0D, 0.0D, 0.0D),
                new net.minecraft.world.phys.Vec3(6.0D, 64.0D, 0.0D),
                6.0D);
        helper.assertTrue(directFlash.durationTicks() <= 40, "Direct flash duration must not exceed 40 ticks (2.0s)");
        helper.assertTrue(directFlash.strongFlash() && directFlash.intensity() >= 0.90F, "Close direct flash must be high intensity");
        helper.assertTrue(!awayFlash.strongFlash() && awayFlash.durationTicks() < directFlash.durationTicks(),
                "Facing-away far flash must be weaker and shorter than close direct flash");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.HIRAISHIN_KUNAI.get() != null, "Hiraishin Kunai entity must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.SAGE_TRIAL_BOSS.get() != null, "Sage Trial Boss entity must be registered");
        helper.assertTrue(ShinobiAbilities.HIRAISHIN.get() != null, "Hiraishin ability must be registered");
        helper.assertTrue(ShinobiAbilities.SAGE_MODE.get() != null, "Sage Mode ability must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.capabilities.MissionDataManager.getAll().size() >= 9,
                "MissionDataManager must expose at least 9 missions");

        net.minecraft.core.BlockPos boardPos = new net.minecraft.core.BlockPos(6, 1, 5);
        net.minecraft.world.level.block.state.BlockState boardState =
                com.hamzazengin.shinobi.block.ShinobiBlocks.MISSION_BOARD.get().defaultBlockState();
        helper.setBlock(boardPos, boardState);
        com.hamzazengin.shinobi.block.ShinobiBlocks.MISSION_BOARD.get().setPlacedBy(
                helper.getLevel(), helper.absolutePos(boardPos), boardState, null,
                new net.minecraft.world.item.ItemStack(com.hamzazengin.shinobi.block.ShinobiBlocks.ITEM_MISSION_BOARD.get()));
        helper.assertTrue(helper.getBlockState(boardPos).is(com.hamzazengin.shinobi.block.ShinobiBlocks.MISSION_BOARD.get()),
                "Mission Board block must place cleanly");
        helper.assertTrue(helper.getBlockState(boardPos).hasProperty(com.hamzazengin.shinobi.block.MissionBoardBlock.PART),
                "Mission Board must define PART property");
        helper.assertValueEqual(helper.getBlockState(boardPos).getValue(com.hamzazengin.shinobi.block.MissionBoardBlock.PART),
                com.hamzazengin.shinobi.block.MissionBoardBlock.BoardPart.BOTTOM_CENTER,
                "Mission Board anchor part");
        helper.assertValueEqual(helper.getBlockState(boardPos.west()).getValue(com.hamzazengin.shinobi.block.MissionBoardBlock.PART),
                com.hamzazengin.shinobi.block.MissionBoardBlock.BoardPart.BOTTOM_LEFT,
                "Mission Board bottom_left part");
        helper.assertValueEqual(helper.getBlockState(boardPos.above(2).east()).getValue(com.hamzazengin.shinobi.block.MissionBoardBlock.PART),
                com.hamzazengin.shinobi.block.MissionBoardBlock.BoardPart.TOP_RIGHT,
                "Mission Board top_right part");
        helper.setBlock(boardPos.above(2).east(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        helper.assertTrue(helper.getBlockState(boardPos).isAir(),
                "Breaking top_right of 3x3 Mission Board must cleanly clear anchor block without orphans");
        helper.assertTrue(com.hamzazengin.shinobi.block.ShinobiBlocks.TRAINING_DUMMY.get().defaultBlockState()
                .hasProperty(com.hamzazengin.shinobi.block.TrainingDummyBlock.HALF),
                "Training Dummy must define DOUBLE_BLOCK_HALF property");

        com.hamzazengin.shinobi.capabilities.SageModeHelper.activateSageMode(caster, 1, false);
        helper.assertTrue(com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(caster),
                "Sage Mode must activate via SageModeHelper");
        helper.assertTrue(com.hamzazengin.shinobi.capabilities.SageModeHelper.applySageModeDamageMultiplier(10.0F, caster) > 11.9F,
                "Active Stage 1 Sage Mode must boost damage by +20%");
        com.hamzazengin.shinobi.capabilities.SageModeHelper.activateSageMode(caster, 3, false);
        helper.assertTrue(com.hamzazengin.shinobi.capabilities.SageModeHelper.applySageModeDamageMultiplier(10.0F, caster) > 14.4F,
                "Active Stage 3 Sage Mode must boost damage by +45%");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.SAGE_TRIAL_BOSS.get().getWidth() >= 2.0F,
                "Toad Sage Boss hitbox width must match 3D toad boss model");

        // Chakra Wolf (Dev Kurt) entity, hitbox, and spawn egg checks
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.CHAKRA_WOLF.get() != null,
                "Chakra Wolf entity must be registered");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.CHAKRA_WOLF.get().getWidth() >= 0.8F,
                "Chakra Wolf hitbox width must be >= 0.8F");
        helper.assertTrue(com.hamzazengin.shinobi.entity.ShinobiEntities.CHAKRA_WOLF.get().getHeight() >= 1.0F,
                "Chakra Wolf hitbox height must be >= 1.0F");
        com.hamzazengin.shinobi.entity.mob.ChakraWolfEntity wolf =
                com.hamzazengin.shinobi.entity.ShinobiEntities.CHAKRA_WOLF.get().create(
                        helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        helper.assertTrue(wolf != null, "ChakraWolfEntity must instantiate cleanly");
        helper.assertTrue(com.hamzazengin.shinobi.item.ShinobiItems.CHAKRA_WOLF_SPAWN_EGG.get() != null,
                "Chakra Wolf spawn egg must be registered");
        net.minecraft.world.item.ItemStack wolfEggStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.CHAKRA_WOLF_SPAWN_EGG.get());
        helper.assertFalse(wolfEggStack.isEmpty(), "Chakra Wolf spawn egg ItemStack must instantiate");

        // Enchantable item tags & custom registry consistency
        net.minecraft.world.item.ItemStack samehadaStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.SAMEHADA.get());
        helper.assertTrue(samehadaStack.is(net.minecraft.tags.ItemTags.SWORDS), "Samehada must be in #minecraft:swords");
        helper.assertTrue(samehadaStack.is(net.minecraft.tags.ItemTags.create(Identifier.withDefaultNamespace("enchantable/sword"))),
                "Samehada must be in #minecraft:enchantable/sword");
        net.minecraft.world.item.ItemStack vestStack = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.JONIN_VEST.get());
        helper.assertTrue(vestStack.is(net.minecraft.tags.ItemTags.create(Identifier.withDefaultNamespace("enchantable/chest_armor"))),
                "Jonin Vest must be in #minecraft:enchantable/chest_armor");

        helper.assertTrue(com.hamzazengin.shinobi.clans.ShinobiClans.getAllClanIds().size() >= 7,
                "ShinobiClans.getAllClanIds() must expose all registered clans");
        helper.assertTrue(ShinobiAbilities.getAllAbilityIds().size() >= 40,
                "ShinobiAbilities.getAllAbilityIds() must expose all registered abilities");

        // PaperBombEntity TraceableEntity owner resolution
        com.hamzazengin.shinobi.entity.item.PaperBombEntity bomb = new com.hamzazengin.shinobi.entity.item.PaperBombEntity(
                helper.getLevel(), testOrigin.getX(), testOrigin.getY() + 1.0D, testOrigin.getZ(), caster);
        helper.assertTrue(bomb.getOwner() == caster, "PaperBombEntity must resolve TraceableEntity owner");

        // Dispenser support for all 8 throwable ninja items (owner == null safety)
        net.minecraft.world.item.Item[] throwables = {
                com.hamzazengin.shinobi.item.ShinobiItems.KUNAI.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.EXPLOSIVE_KUNAI.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.HIRAISHIN_KUNAI.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.SHURIKEN.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.FUMA_SHURIKEN.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.SENBON.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.SMOKE_BOMB.get(),
                com.hamzazengin.shinobi.item.ShinobiItems.FLASH_BOMB.get()
        };
        net.minecraft.core.Position dispensePos = net.minecraft.world.phys.Vec3.atCenterOf(testOrigin.above(2));
        for (net.minecraft.world.item.Item item : throwables) {
            helper.assertTrue(item instanceof net.minecraft.world.item.ProjectileItem,
                    item + " must implement ProjectileItem for dispenser support");
            net.minecraft.world.item.ProjectileItem projItem = (net.minecraft.world.item.ProjectileItem) item;
            net.minecraft.world.entity.projectile.Projectile proj = projItem.asProjectile(
                    helper.getLevel(), dispensePos, new net.minecraft.world.item.ItemStack(item), net.minecraft.core.Direction.NORTH);
            helper.assertTrue(proj != null, item + " asProjectile() must return a non-null projectile");
            helper.assertTrue(proj.getOwner() == null, item + " dispensed projectile must have null owner");
            helper.assertTrue(net.minecraft.world.level.block.DispenserBlock.DISPENSER_REGISTRY.containsKey(item),
                    item + " must be registered in DispenserBlock.DISPENSER_REGISTRY");
        }

        // 360-degree wall-walk tangent-space projection checks
        net.minecraft.world.phys.Vec3 wallNormal = new net.minecraft.world.phys.Vec3(0.0D, 0.0D, 1.0D);
        net.minecraft.world.phys.Vec3 lookAtWall = new net.minecraft.world.phys.Vec3(0.0D, 0.0D, -1.0D);
        net.minecraft.world.phys.Vec3 idleVel = com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility
                .computeWallWalkVelocity(wallNormal, lookAtWall, 0.0F, 0.0F, 0.0F, 0.24D);
        helper.assertTrue(Math.abs(idleVel.y) < 1.0E-4D && Math.abs(idleVel.x) < 1.0E-4D,
                "Wall-walk idle input must cling without drifting");
        net.minecraft.world.phys.Vec3 upVel = com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility
                .computeWallWalkVelocity(wallNormal, lookAtWall, 1.0F, 0.0F, 0.0F, 0.24D);
        helper.assertTrue(upVel.y > 0.1D, "Wall-walk W looking at wall must climb up");
        net.minecraft.world.phys.Vec3 downVel = com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility
                .computeWallWalkVelocity(wallNormal, lookAtWall, 1.0F, 0.0F, 45.0F, 0.24D);
        helper.assertTrue(downVel.y < -0.1D, "Wall-walk W looking down must descend");
        net.minecraft.world.phys.Vec3 strafeVel = com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility
                .computeWallWalkVelocity(wallNormal, lookAtWall, 0.0F, 1.0F, 0.0F, 0.24D);
        helper.assertTrue(Math.abs(strafeVel.x) > 0.1D && Math.abs(strafeVel.y) < 1.0E-4D,
                "Wall-walk strafe input must move horizontally along wall plane");

        // Twin Tanto draw -> offhand spawn -> hotbar switch / sheathe -> dupe prevention
        net.minecraft.world.item.ItemStack twinMain = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.TWIN_TANTO.get());
        helper.assertFalse(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.isDrawn(twinMain),
                "Fresh Twin Tanto must start sheathed");
        caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, twinMain);
        caster.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        boolean drew = com.hamzazengin.shinobi.item.weapons.TwinTantoItem.tryDraw(caster, caster.getMainHandItem());
        helper.assertTrue(drew, "Twin Tanto must draw cleanly when offhand is empty");
        helper.assertTrue(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.isDrawn(caster.getMainHandItem()),
                "Twin Tanto must be marked drawn after tryDraw");
        helper.assertTrue(caster.getOffhandItem().is(com.hamzazengin.shinobi.item.ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                "Drawing Twin Tanto must place linked offhand blade in offhand slot");
        helper.assertTrue(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.areLinkedPair(
                caster.getMainHandItem(), caster.getOffhandItem()),
                "Main and offhand Twin Tanto blades must share pair ID");
        // Simulate hotbar slot switch: swap mainhand to empty slot -> invariant must delete offhand & sheathe main
        net.minecraft.world.item.ItemStack movedMain = caster.getMainHandItem().copy();
        caster.getInventory().setItem(5, movedMain);
        caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
        helper.assertTrue(caster.getOffhandItem().isEmpty(),
                "Offhand Twin Tanto must be removed when switching away from main blade");
        helper.assertFalse(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.isDrawn(caster.getInventory().getItem(5)),
                "Main Twin Tanto must revert to sheathed when not held");
        // Cleanup test slot
        caster.getInventory().setItem(5, net.minecraft.world.item.ItemStack.EMPTY);

        // Twin Tanto combat regression: hitting a mob (including Better Combat offhand swap) must keep it drawn
        net.minecraft.world.item.ItemStack combatMain = new net.minecraft.world.item.ItemStack(
                com.hamzazengin.shinobi.item.ShinobiItems.TWIN_TANTO.get());
        caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, combatMain);
        caster.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        helper.assertTrue(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.tryDraw(caster, caster.getMainHandItem()),
                "Twin Tanto must draw cleanly for combat regression test");
        com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity dummyTarget =
                com.hamzazengin.shinobi.entity.ShinobiEntities.VILLAGE_NINJA.get().create(
                        helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        helper.assertTrue(dummyTarget != null, "Dummy target NPC must instantiate");
        if (dummyTarget != null) {
            // Simulate normal mainhand hit
            caster.getMainHandItem().hurtEnemy(dummyTarget, caster);
            com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
            helper.assertTrue(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.isDrawn(caster.getMainHandItem()),
                    "Twin Tanto must stay drawn after mainhand hit");
            helper.assertTrue(caster.getOffhandItem().is(com.hamzazengin.shinobi.item.ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                    "Offhand Twin Tanto must remain present after mainhand hit");

            // Simulate Better Combat temporary hand swap during offhand strike
            net.minecraft.world.item.ItemStack origMain = caster.getMainHandItem();
            net.minecraft.world.item.ItemStack origOff = caster.getOffhandItem();
            caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, origOff);
            caster.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, origMain);
            origOff.hurtEnemy(dummyTarget, caster);
            caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, origMain);
            caster.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, origOff);
            com.hamzazengin.shinobi.item.weapons.TwinTantoLifecycleHandler.enforceInventoryInvariant(caster);
            helper.assertTrue(com.hamzazengin.shinobi.item.weapons.TwinTantoItem.isDrawn(caster.getMainHandItem()),
                    "Twin Tanto must stay drawn after Better Combat offhand strike");
            helper.assertTrue(caster.getOffhandItem().is(com.hamzazengin.shinobi.item.ShinobiItems.TWIN_TANTO_OFFHAND.get()),
                    "Offhand Twin Tanto must not self-delete on offhand strike");

            // Underwater chakra NPC surfacing test
            net.minecraft.core.BlockPos waterCol = testOrigin.above(1).east(4);
            helper.setBlock(waterCol, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            helper.setBlock(waterCol.above(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            net.minecraft.core.BlockPos absWater = helper.absolutePos(waterCol);
            dummyTarget.setPos(absWater.getX() + 0.5D, absWater.getY() + 0.1D, absWater.getZ() + 0.5D);
            dummyTarget.setDeltaMovement(0.0D, -0.05D, 0.0D);
            helper.assertTrue(dummyTarget.canWalkOnWater(),
                    "Chakra NPC canWalkOnWater() must remain active while alive");
            for (int t = 0; t < 15; t++) {
                com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.tickWaterWalk(dummyTarget);
                dummyTarget.setPos(dummyTarget.getX(), dummyTarget.getY() + dummyTarget.getDeltaMovement().y, dummyTarget.getZ());
            }
            helper.assertTrue(dummyTarget.getY() >= absWater.getY() + 1.8D,
                    "Submerged chakra NPC must surface cleanly onto water column top, got Y=" + dummyTarget.getY());
            dummyTarget.discard();
        }
        caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        caster.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);

        helper.succeed();
    }

    private static void testPhase3ABuildingMaterials(GameTestHelper helper) {
        java.util.List<net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block>> phase3aBlocks =
                java.util.List.of(
                        com.hamzazengin.shinobi.block.ShinobiBlocks.KAWARA_TILES,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.KAWARA_STAIRS,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.KAWARA_SLAB,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.SHIKKUI_PLASTER,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.SHIKKUI_TIMBER_WALL,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.SHOJI_DOOR,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.PAPER_LANTERN,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.CHABUDAI_TABLE,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.ZABUTON_CUSHION,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.SCROLL_SHELF,
                        com.hamzazengin.shinobi.block.ShinobiBlocks.NOREN_CURTAIN
                );
        for (var ref : phase3aBlocks) {
            helper.assertTrue(ref.get() != null, "Phase 3A block must be registered: " + ref.getId());
        }

        net.minecraft.core.BlockPos origin = new net.minecraft.core.BlockPos(1, 2, 1);

        // Shoji door opens and closes properly
        net.minecraft.core.BlockPos doorPos = origin;
        net.minecraft.world.level.block.DoorBlock shojiDoor =
                (net.minecraft.world.level.block.DoorBlock) com.hamzazengin.shinobi.block.ShinobiBlocks.SHOJI_DOOR.get();
        net.minecraft.world.level.block.state.BlockState doorLower = shojiDoor.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)
                .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, false);
        net.minecraft.world.level.block.state.BlockState doorUpper = doorLower
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
        helper.setBlock(doorPos, doorLower);
        helper.setBlock(doorPos.above(), doorUpper);
        shojiDoor.setOpen(null, helper.getLevel(), helper.getBlockState(doorPos), helper.absolutePos(doorPos), true);
        helper.assertTrue(helper.getBlockState(doorPos).getValue(net.minecraft.world.level.block.DoorBlock.OPEN),
                "Shoji door must open when setOpen(..., true) is called");
        shojiDoor.setOpen(null, helper.getLevel(), helper.getBlockState(doorPos), helper.absolutePos(doorPos), false);
        helper.assertFalse(helper.getBlockState(doorPos).getValue(net.minecraft.world.level.block.DoorBlock.OPEN),
                "Shoji door must close when setOpen(..., false) is called");

        // Paper lantern emits light >= 14 across ceiling, wall, and floor attachments
        net.minecraft.core.BlockPos lanternPos = origin.east(2);
        for (net.minecraft.world.level.block.state.properties.AttachFace face :
                net.minecraft.world.level.block.state.properties.AttachFace.values()) {
            net.minecraft.world.level.block.state.BlockState lanternState =
                    com.hamzazengin.shinobi.block.ShinobiBlocks.PAPER_LANTERN.get().defaultBlockState()
                            .setValue(com.hamzazengin.shinobi.block.PaperLanternBlock.FACE, face);
            helper.setBlock(lanternPos, lanternState);
            int light = helper.getBlockState(lanternPos).getLightEmission(helper.getLevel(), helper.absolutePos(lanternPos));
            helper.assertTrue(light >= 14,
                    "Paper lantern light level must be >= 14 for face=" + face + ", got " + light);
        }

        // Noren curtain has an empty collision shape so entities walk straight through
        net.minecraft.core.BlockPos norenPos = origin.east(4);
        helper.setBlock(norenPos, com.hamzazengin.shinobi.block.ShinobiBlocks.NOREN_CURTAIN.get().defaultBlockState());
        helper.assertTrue(
                helper.getBlockState(norenPos).getCollisionShape(helper.getLevel(), helper.absolutePos(norenPos)).isEmpty(),
                "Noren curtain must have an empty collision shape");

        // Chabudai table and zabuton cushion have low non-empty shapes
        net.minecraft.core.BlockPos tablePos = origin.south(2);
        helper.setBlock(tablePos, com.hamzazengin.shinobi.block.ShinobiBlocks.CHABUDAI_TABLE.get().defaultBlockState());
        var tableShape = helper.getBlockState(tablePos).getShape(helper.getLevel(), helper.absolutePos(tablePos));
        helper.assertFalse(tableShape.isEmpty(), "Chabudai table shape must not be empty");
        helper.assertTrue(tableShape.max(net.minecraft.core.Direction.Axis.Y) < 0.6D,
                "Chabudai table must be a low table (< 0.6 blocks tall)");

        net.minecraft.core.BlockPos cushionPos = origin.south(2).east(2);
        helper.setBlock(cushionPos, com.hamzazengin.shinobi.block.ShinobiBlocks.ZABUTON_CUSHION.get().defaultBlockState());
        var cushionShape = helper.getBlockState(cushionPos).getShape(helper.getLevel(), helper.absolutePos(cushionPos));
        helper.assertFalse(cushionShape.isEmpty(), "Zabuton cushion shape must not be empty");
        helper.assertTrue(cushionShape.max(net.minecraft.core.Direction.Axis.Y) <= 0.2D,
                "Zabuton cushion must be a low floor cushion (<= 0.2 blocks tall)");

        // Shikkui timber wall supports X, Y, Z pillar axes
        net.minecraft.core.BlockPos pillarPos = origin.south(2).east(4);
        net.minecraft.world.level.block.Block timberBlock = com.hamzazengin.shinobi.block.ShinobiBlocks.SHIKKUI_TIMBER_WALL.get();
        helper.assertTrue(timberBlock instanceof net.minecraft.world.level.block.RotatedPillarBlock,
                "shikkui_timber_wall must be a RotatedPillarBlock");
        for (net.minecraft.core.Direction.Axis axis : net.minecraft.core.Direction.Axis.values()) {
            helper.setBlock(pillarPos, timberBlock.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, axis));
            helper.assertValueEqual(
                    helper.getBlockState(pillarPos).getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS),
                    axis,
                    "shikkui_timber_wall axis");
        }

        // Zabuton cushion sitting mechanic + zero-leak SeatEntity cleanup
        helper.setBlock(cushionPos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        net.minecraft.core.BlockPos absCushionPos = helper.absolutePos(cushionPos);
        net.minecraft.world.phys.AABB seatBox = new net.minecraft.world.phys.AABB(absCushionPos);
        ServerPlayer sitter = helper.makeMockServerPlayerInLevel();
        sitter.setPos(absCushionPos.getX() + 0.5D, absCushionPos.getY() + 0.2D, absCushionPos.getZ() + 0.5D);
        sitter.setShiftKeyDown(false);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(absCushionPos),
                net.minecraft.core.Direction.UP,
                absCushionPos,
                false);
        net.minecraft.world.InteractionResult sitRes = helper.getBlockState(cushionPos)
                .useWithoutItem(helper.getLevel(), sitter, hit);
        helper.assertTrue(sitRes.consumesAction(), "Right-clicking zabuton cushion must consume interaction");
        helper.assertTrue(sitter.isPassenger(), "Player must be riding SeatEntity after right-clicking cushion");
        var seatsAfterSit = helper.getLevel().getEntitiesOfClass(com.hamzazengin.shinobi.entity.SeatEntity.class, seatBox);
        helper.assertValueEqual(seatsAfterSit.size(), 1, "Exactly one SeatEntity should exist on cushion");
        helper.assertFalse(seatsAfterSit.getFirst().shouldBeSaved(), "SeatEntity must not be saved to chunk NBT");

        // Dismounting discards the SeatEntity immediately
        sitter.stopRiding();
        helper.assertFalse(sitter.isPassenger(), "Player must dismount cleanly");
        var seatsAfterDismount = helper.getLevel().getEntitiesOfClass(com.hamzazengin.shinobi.entity.SeatEntity.class, seatBox);
        helper.assertTrue(seatsAfterDismount.isEmpty(), "SeatEntity must be discarded immediately on dismount");

        // Breaking the cushion while occupied ejects passenger and discards SeatEntity
        helper.getBlockState(cushionPos).useWithoutItem(helper.getLevel(), sitter, hit);
        helper.assertTrue(sitter.isPassenger(), "Player must sit again before break test");
        helper.setBlock(cushionPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        helper.assertFalse(sitter.isPassenger(), "Breaking cushion must eject seated passenger");
        var seatsAfterBreak = helper.getLevel().getEntitiesOfClass(com.hamzazengin.shinobi.entity.SeatEntity.class, seatBox);
        helper.assertTrue(seatsAfterBreak.isEmpty(), "Breaking cushion must discard SeatEntity immediately");

        helper.succeed();
    }

    public static void phase4aSoundEventsRegistered(GameTestHelper helper) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT;
        var expected = java.util.List.of(
                com.hamzazengin.shinobi.sounds.ShinobiSounds.WATER_BULLET_CAST,
                com.hamzazengin.shinobi.sounds.ShinobiSounds.WATER_BULLET_IMPACT,
                com.hamzazengin.shinobi.sounds.ShinobiSounds.TWIN_TANTO_DRAW,
                com.hamzazengin.shinobi.sounds.ShinobiSounds.TWIN_TANTO_SHEATHE,
                com.hamzazengin.shinobi.sounds.ShinobiSounds.FLASH_BOMB_DETONATE
        );
        for (var holder : expected) {
            helper.assertTrue(holder.isBound(), "SoundEvent holder must be bound: " + holder.getId());
            helper.assertTrue(registry.containsKey(holder.getId()),
                    "BuiltInRegistries.SOUND_EVENT must contain: " + holder.getId());
        }
        helper.succeed();
    }
}
