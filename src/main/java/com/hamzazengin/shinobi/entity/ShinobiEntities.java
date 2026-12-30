package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossEntity;
import com.hamzazengin.shinobi.entity.mob.PathEchoEntity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.item.PaperBombEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.BoneShrapnelEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.EarthBulletEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.MudWallEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.RasenshurikenEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.VacuumSphereEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WoodPrisonEntity;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChakraWolfEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.entity.projectile.ExplosiveKunaiEntity;
import com.hamzazengin.shinobi.entity.projectile.FlashBombEntity;
import com.hamzazengin.shinobi.entity.projectile.FumaShurikenEntity;
import com.hamzazengin.shinobi.entity.projectile.HiraishinKunaiEntity;
import com.hamzazengin.shinobi.entity.projectile.KunaiEntity;
import com.hamzazengin.shinobi.entity.projectile.SenbonEntity;
import com.hamzazengin.shinobi.entity.projectile.ShurikenEntity;
import com.hamzazengin.shinobi.entity.projectile.SmokeBombEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.UnaryOperator;

/**
 * Central registration of all 37 Shinobi {@link EntityType} definitions,
 * 19 living entity attribute sets, and natural spawn placement rules.
 */
public class ShinobiEntities {

    public static final float FUMA_SHURIKEN_WIDTH = 2.35F;
    public static final float FUMA_SHURIKEN_HEIGHT = 0.35F;

    public static final DeferredRegister.Entities ENTITIES =
            DeferredRegister.createEntities(ShinobiMod.MOD_ID);

    // --- Weapon & Trap Projectiles (9) ---
    public static final DeferredHolder<EntityType<?>, EntityType<KunaiEntity>> KUNAI =
            register("kunai", KunaiEntity::new, MobCategory.MISC,
                    b -> b.sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<SenbonEntity>> SENBON =
            register("senbon", SenbonEntity::new, MobCategory.MISC,
                    b -> b.sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveKunaiEntity>> EXPLOSIVE_KUNAI =
            register("explosive_kunai", ExplosiveKunaiEntity::new, MobCategory.MISC,
                    b -> b.sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<HiraishinKunaiEntity>> HIRAISHIN_KUNAI =
            register("hiraishin_kunai", HiraishinKunaiEntity::new, MobCategory.MISC,
                    b -> b.sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ShurikenEntity>> SHURIKEN =
            register("shuriken", ShurikenEntity::new, MobCategory.MISC,
                    b -> b.sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<FumaShurikenEntity>> FUMA_SHURIKEN =
            register("fuma_shuriken", FumaShurikenEntity::new, MobCategory.MISC,
                    b -> b.sized(FUMA_SHURIKEN_WIDTH, FUMA_SHURIKEN_HEIGHT).clientTrackingRange(10).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<PaperBombEntity>> PAPER_BOMB =
            register("paper_bomb", PaperBombEntity::new, MobCategory.MISC,
                    b -> b.fireImmune().sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<SmokeBombEntity>> SMOKE_BOMB =
            register("smoke_bomb", SmokeBombEntity::new, MobCategory.MISC,
                    b -> b.sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<FlashBombEntity>> FLASH_BOMB =
            register("flash_bomb", FlashBombEntity::new, MobCategory.MISC,
                    b -> b.sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(10));

    // --- Jutsu Projectiles & Area Constructs (9) ---
    public static final DeferredHolder<EntityType<?>, EntityType<FireballJutsuEntity>> FIREBALL_JUTSU =
            register("fireball_jutsu", FireballJutsuEntity::new, MobCategory.MISC,
                    b -> b.sized(2.4F, 2.4F).clientTrackingRange(10).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<RasenshurikenEntity>> RASENSHURIKEN =
            register("rasenshuriken", RasenshurikenEntity::new, MobCategory.MISC,
                    b -> b.sized(2.0F, 1.0F).clientTrackingRange(10).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<WaterBulletEntity>> WATER_BULLET =
            register("water_bullet", WaterBulletEntity::new, MobCategory.MISC,
                    b -> b.sized(0.75F, 0.75F).clientTrackingRange(10).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<EarthBulletEntity>> EARTH_BULLET =
            register("earth_bullet", EarthBulletEntity::new, MobCategory.MISC,
                    b -> b.sized(0.85F, 0.85F).clientTrackingRange(10).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<VacuumSphereEntity>> VACUUM_SPHERE =
            register("vacuum_sphere", VacuumSphereEntity::new, MobCategory.MISC,
                    b -> b.sized(0.8F, 0.8F).clientTrackingRange(10).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<BoneShrapnelEntity>> BONE_SHRAPNEL =
            register("bone_shrapnel", BoneShrapnelEntity::new, MobCategory.MISC,
                    b -> b.sized(0.45F, 0.45F).clientTrackingRange(8).updateInterval(4));

    public static final DeferredHolder<EntityType<?>, EntityType<MudWallEntity>> MUD_WALL =
            register("mud_wall", MudWallEntity::new, MobCategory.MISC,
                    b -> b.fireImmune().sized(3.0F, 3.0F).clientTrackingRange(10).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<WoodPrisonEntity>> WOOD_PRISON =
            register("wood_prison", WoodPrisonEntity::new, MobCategory.MISC,
                    b -> b.sized(3.0F, 3.0F).clientTrackingRange(10).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<JutsuVisualEffectEntity>> JUTSU_VISUAL_EFFECT =
            register("jutsu_visual_effect", JutsuVisualEffectEntity::new, MobCategory.MISC,
                    b -> b.fireImmune().sized(1.0F, 1.0F).clientTrackingRange(12).updateInterval(2));

    // --- Clones, Summons, Hostiles & Bosses (8) ---
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowCloneEntity>> SHADOW_CLONE =
            register("shadow_clone", ShadowCloneEntity::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiSummonEntity>> SHINOBI_SUMMON =
            register("shinobi_summon", ShinobiSummonEntity::new, MobCategory.CREATURE,
                    b -> b.sized(0.85F, 1.0F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<RogueNinjaEntity>> ROGUE_NINJA =
            register("rogue_ninja", RogueNinjaEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<AkatsukiNinjaEntity>> AKATSUKI_NINJA =
            register("akatsuki_ninja", AkatsukiNinjaEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ChuninChampionEntity>> CHUNIN_CHAMPION =
            register("chunin_champion", ChuninChampionEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<SageTrialBossEntity>> SAGE_TRIAL_BOSS =
            register("sage_trial_boss", SageTrialBossEntity::new, MobCategory.MONSTER,
                    b -> b.sized(2.2F, 2.2F).clientTrackingRange(12));

    public static final DeferredHolder<EntityType<?>, EntityType<UchihaGuardianBossEntity>> UCHIHA_BOSS =
            register("uchiha_boss", UchihaGuardianBossEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.65F, 1.9F).clientTrackingRange(12));

    public static final DeferredHolder<EntityType<?>, EntityType<AkatsukiLeaderBossEntity>> AKATSUKI_LEADER_BOSS =
            register("akatsuki_leader_boss", AkatsukiLeaderBossEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.75F, 2.1F).clientTrackingRange(16).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<PathEchoEntity>> PATH_ECHO =
            register("path_echo", PathEchoEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.65F, 1.9F).clientTrackingRange(12));

    public static final DeferredHolder<EntityType<?>, EntityType<ChakraWolfEntity>> CHAKRA_WOLF =
            register("chakra_wolf", ChakraWolfEntity::new, MobCategory.MONSTER,
                    b -> b.sized(0.9F, 1.05F).clientTrackingRange(10));

    // --- Village Defenders & Villagers (11) ---
    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> VILLAGE_NINJA =
            register("village_ninja", VillageNinjaEntity::new, MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> KONOHA_NINJA =
            registerVillageNinja("konoha_ninja", VillageNinjaEntity.VillageType.KONOHA);
    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> SUNA_NINJA =
            registerVillageNinja("suna_ninja", VillageNinjaEntity.VillageType.SUNA);
    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> KIRI_NINJA =
            registerVillageNinja("kiri_ninja", VillageNinjaEntity.VillageType.KIRI);
    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> KUMO_NINJA =
            registerVillageNinja("kumo_ninja", VillageNinjaEntity.VillageType.KUMO);
    public static final DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> IWA_NINJA =
            registerVillageNinja("iwa_ninja", VillageNinjaEntity.VillageType.IWA);

    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> KONOHA_VILLAGER =
            registerVillager("konoha_villager", VillageNinjaEntity.VillageType.KONOHA);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> SUNA_VILLAGER =
            registerVillager("suna_villager", VillageNinjaEntity.VillageType.SUNA);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> KIRI_VILLAGER =
            registerVillager("kiri_villager", VillageNinjaEntity.VillageType.KIRI);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> KUMO_VILLAGER =
            registerVillager("kumo_villager", VillageNinjaEntity.VillageType.KUMO);
    public static final DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> IWA_VILLAGER =
            registerVillager("iwa_villager", VillageNinjaEntity.VillageType.IWA);

    public static final DeferredHolder<EntityType<?>, EntityType<com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity>> VILLAGE_SENSEI =
            register("village_sensei",
                    com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity::new,
                    MobCategory.CREATURE,
                    b -> b.sized(0.6F, 1.9F).clientTrackingRange(10));

    // --- Utility Entities (1) ---
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT =
            register("seat", SeatEntity::new, MobCategory.MISC,
                    b -> b.sized(0.01F, 0.01F).noSummon().fireImmune().clientTrackingRange(4).updateInterval(20));

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String name,
            EntityType.EntityFactory<T> factory,
            MobCategory category,
            UnaryOperator<EntityType.Builder<T>> customizer) {
        return ENTITIES.register(name, id -> customizer.apply(EntityType.Builder.of(factory, category))
                .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    private static DeferredHolder<EntityType<?>, EntityType<VillageNinjaEntity>> registerVillageNinja(
            String name, VillageNinjaEntity.VillageType villageType) {
        return register(name,
                (type, level) -> new VillageNinjaEntity(type, level, villageType),
                MobCategory.CREATURE,
                b -> b.sized(0.6F, 1.8F).clientTrackingRange(10));
    }

    private static DeferredHolder<EntityType<?>, EntityType<ShinobiVillagerEntity>> registerVillager(
            String name, VillageNinjaEntity.VillageType villageType) {
        return register(name,
                (type, level) -> new ShinobiVillagerEntity(type, level, villageType),
                MobCategory.CREATURE,
                b -> b.sized(0.6F, 1.95F).clientTrackingRange(10));
    }

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public static void entityAttributes(EntityAttributeCreationEvent event) {
        event.put(SHADOW_CLONE.get(), ShadowCloneEntity.createAttributes().build());
        event.put(SHINOBI_SUMMON.get(), ShinobiSummonEntity.createAttributes().build());
        event.put(ROGUE_NINJA.get(), RogueNinjaEntity.createAttributes().build());
        event.put(AKATSUKI_NINJA.get(), AkatsukiNinjaEntity.createAttributes().build());
        event.put(CHUNIN_CHAMPION.get(), ChuninChampionEntity.createAttributes().build());
        event.put(SAGE_TRIAL_BOSS.get(), SageTrialBossEntity.createAttributes().build());
        event.put(UCHIHA_BOSS.get(), UchihaGuardianBossEntity.createAttributes().build());
        event.put(AKATSUKI_LEADER_BOSS.get(), AkatsukiLeaderBossEntity.createAttributes().build());
        event.put(PATH_ECHO.get(), PathEchoEntity.createAttributes().build());
        event.put(CHAKRA_WOLF.get(), ChakraWolfEntity.createAttributes().build());

        event.put(VILLAGE_NINJA.get(), VillageNinjaEntity.createAttributes().build());
        event.put(KONOHA_NINJA.get(), VillageNinjaEntity.createAttributes().build());
        event.put(SUNA_NINJA.get(), VillageNinjaEntity.createAttributes().build());
        event.put(KIRI_NINJA.get(), VillageNinjaEntity.createAttributes().build());
        event.put(KUMO_NINJA.get(), VillageNinjaEntity.createAttributes().build());
        event.put(IWA_NINJA.get(), VillageNinjaEntity.createAttributes().build());

        event.put(KONOHA_VILLAGER.get(), ShinobiVillagerEntity.createAttributes().build());
        event.put(SUNA_VILLAGER.get(), ShinobiVillagerEntity.createAttributes().build());
        event.put(KIRI_VILLAGER.get(), ShinobiVillagerEntity.createAttributes().build());
        event.put(KUMO_VILLAGER.get(), ShinobiVillagerEntity.createAttributes().build());
        event.put(IWA_VILLAGER.get(), ShinobiVillagerEntity.createAttributes().build());

        event.put(VILLAGE_SENSEI.get(), com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                CHAKRA_WOLF.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }
}
