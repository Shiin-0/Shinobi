package com.hamzazengin.shinobi.client.renderer;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.block.ShinobiBlockEntities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.model.entity.NinkenSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SlugSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SnakeSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SusanooRibcageModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSageBossModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSummonModel;
import com.hamzazengin.shinobi.client.model.item.model.AnbuMaskModel;
import com.hamzazengin.shinobi.client.model.item.model.HeadbandModel;
import com.hamzazengin.shinobi.client.model.item.model.KageHatModel;
import com.hamzazengin.shinobi.client.model.item.model.ShinobiArmorModel;
import com.hamzazengin.shinobi.client.model.jutsu.AdamantineChainsModel;
import com.hamzazengin.shinobi.client.model.jutsu.AmaterasuFlameModel;
import com.hamzazengin.shinobi.client.model.jutsu.AshCloudModel;
import com.hamzazengin.shinobi.client.model.jutsu.BoneForestModel;
import com.hamzazengin.shinobi.client.model.jutsu.BoneShrapnelModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChakraScalpelModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChakraTransferModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChidoriBurstModel;
import com.hamzazengin.shinobi.client.model.jutsu.DeepForestModel;
import com.hamzazengin.shinobi.client.model.jutsu.EarthWallModel;
import com.hamzazengin.shinobi.client.model.jutsu.EightGatesAuraModel;
import com.hamzazengin.shinobi.client.model.jutsu.FireballJutsuModel;
import com.hamzazengin.shinobi.client.model.jutsu.FumaShurikenModel;
import com.hamzazengin.shinobi.client.model.jutsu.HakkeKaitenModel;
import com.hamzazengin.shinobi.client.model.jutsu.HiraishinSlashModel;
import com.hamzazengin.shinobi.client.model.jutsu.KirinDragonModel;
import com.hamzazengin.shinobi.client.model.jutsu.RasenganSphereModel;
import com.hamzazengin.shinobi.client.model.jutsu.RasenshurikenModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowBindModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowStrangleModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShinraTenseiModel;
import com.hamzazengin.shinobi.client.model.jutsu.StoneSpikesModel;
import com.hamzazengin.shinobi.client.model.jutsu.SusanooSlashModel;
import com.hamzazengin.shinobi.client.model.jutsu.WaterVortexModel;
import com.hamzazengin.shinobi.client.model.jutsu.WaterWallModel;
import com.hamzazengin.shinobi.client.model.jutsu.WindShockwaveModel;
import com.hamzazengin.shinobi.client.model.jutsu.WoodPrisonModel;
import com.hamzazengin.shinobi.client.renderer.blockentity.WeaponRackRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.AkatsukiMobRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ExplosiveKunaiRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.FlashBombRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.FumaShurikenRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.HiraishinKunaiRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.KunaiRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.PaperBombRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.SenbonRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ShadowCloneRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ShinobiMobRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ShinobiSummonRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ShurikenRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.SmokeBombRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.ToadSageBossRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.UchihaGuardianBossRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.BoneShrapnelRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.EarthBulletRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.FireballJutsuRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.MudWallRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.RasenshurikenRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.VacuumSphereRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.WaterBulletRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.WoodPrisonRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ArmoredSusanooLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ByakugoSealLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.JutsuHandAuraLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SharinganEyesLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SusanooRibcageLayer;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Central client-side render event hub: registers all 50 model layer definitions (36 declared here + 14 external),
 * all entity & block-entity renderers, player visual layers, render-state modifiers,
 * resource reload listener, and custom 3D armor {@link IClientItemExtensions}.
 */
@EventBusSubscriber(value = Dist.CLIENT, modid = ShinobiMod.MOD_ID)
public class ShinobiRenderEvents {

    public static final ContextKey<NinjaRenderStateData> NINJA_RENDER_DATA_KEY =
            new ContextKey<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "ninja_render_data"));

    private static final SharinganAbility.SharinganStage[] SHARINGAN_STAGES = SharinganAbility.SharinganStage.values();

    public record NinjaRenderStateData(
            boolean hasSusanooRibcage,
            boolean hasArmoredSusanoo,
            boolean hasByakugoSeal,
            boolean hasSharingan,
            @Nullable Identifier eyeTexture,
            boolean hasByakugan,
            String activeHandJutsu,
            boolean hasEightGates,
            boolean hasEightGatesDeath,
            boolean hasWaterWalk,
            boolean hasSageMode,
            int sageModeStage,
            boolean hasRinnegan,
            boolean hasWoodGolem
    ) {
        public NinjaRenderStateData(
                boolean hasSusanooRibcage,
                boolean hasArmoredSusanoo,
                boolean hasByakugoSeal,
                boolean hasSharingan,
                @Nullable Identifier eyeTexture,
                boolean hasByakugan,
                String activeHandJutsu,
                boolean hasEightGates,
                boolean hasEightGatesDeath,
                boolean hasWaterWalk,
                boolean hasSageMode,
                int sageModeStage,
                boolean hasRinnegan
        ) {
            this(hasSusanooRibcage, hasArmoredSusanoo, hasByakugoSeal, hasSharingan, eyeTexture,
                    hasByakugan, activeHandJutsu, hasEightGates, hasEightGatesDeath,
                    hasWaterWalk, hasSageMode, sageModeStage, hasRinnegan, false);
        }

        public NinjaRenderStateData(
                boolean hasSusanooRibcage,
                boolean hasArmoredSusanoo,
                boolean hasByakugoSeal,
                boolean hasSharingan,
                @Nullable Identifier eyeTexture,
                boolean hasByakugan,
                String activeHandJutsu,
                boolean hasEightGates,
                boolean hasEightGatesDeath,
                boolean hasWaterWalk,
                boolean hasSageMode,
                int sageModeStage
        ) {
            this(hasSusanooRibcage, hasArmoredSusanoo, hasByakugoSeal, hasSharingan, eyeTexture,
                    hasByakugan, activeHandJutsu, hasEightGates, hasEightGatesDeath,
                    hasWaterWalk, hasSageMode, sageModeStage, false, false);
        }

        public static final NinjaRenderStateData EMPTY = new NinjaRenderStateData(
                false, false, false, false, null, false, "",
                false, false, false, false, 0, false, false);

        public static NinjaRenderStateData fromPlayer(@Nullable Player player) {
            if (player == null) {
                return EMPTY;
            }
            NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (data == null) {
                return EMPTY;
            }

            ToggleAbilityData toggleData = data.getToggleAbilityData();
            boolean hasSusanoo = toggleData != null
                    && toggleData.hasToggleAbility(ShinobiAbilities.SUSANOO_RIBCAGE.getId());
            boolean hasArmoredSusanoo = toggleData != null
                    && toggleData.hasToggleAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
            boolean hasByakugo = toggleData != null
                    && toggleData.hasToggleAbility(ShinobiAbilities.BYAKUGO_SEAL.getId());

            boolean hasRinnegan = toggleData != null
                    && toggleData.hasToggleAbility(ShinobiAbilities.RINNEGAN.getId());
            boolean hasSharingan = !hasRinnegan && (data.isSharinganActive()
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.SHARINGAN.getId())));
            boolean hasByakugan = !hasRinnegan && !hasSharingan && (data.isByakuganActive()
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.BYAKUGAN.getId())));

            Identifier eyeTexture = null;
            if (hasRinnegan) {
                eyeTexture = RinneganAbility.RINNEGAN_EYES_TEXTURE;
            } else if (hasSharingan) {
                SharinganAbility.SharinganStage stage = data.getSyncedSharinganStage();
                eyeTexture = stage != null ? stage.getTexture() : SHARINGAN_STAGES[0].getTexture();
            }

            String handJutsu = data.getActiveHandJutsuTicks() > 0 ? data.getActiveHandJutsu() : "";
            boolean hasEightGatesDeath = data.isEighthGateActive()
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.EIGHT_GATES_DEATH.getId()));
            boolean hasEightGates = data.isEightGatesActive() || hasEightGatesDeath
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.EIGHT_GATES.getId()));
            boolean hasWaterWalk = data.isWaterWalkActive()
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.WATER_WALK.getId()));

            int syncedSageStage = data.getSyncedSageStage();
            boolean hasSageMode = data.isSageModeActive()
                    || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.SAGE_MODE.getId()));
            int resolvedSageStage = hasSageMode ? Math.max(1, Math.min(3, syncedSageStage)) : 0;

            boolean hasWoodGolem = toggleData != null
                    && toggleData.hasToggleAbility(ShinobiAbilities.WOOD_GOLEM.getId());

            return new NinjaRenderStateData(
                    hasSusanoo,
                    hasArmoredSusanoo,
                    hasByakugo,
                    hasSharingan,
                    eyeTexture,
                    hasByakugan,
                    handJutsu != null ? handJutsu : "",
                    hasEightGates,
                    hasEightGatesDeath,
                    hasWaterWalk,
                    hasSageMode,
                    resolvedSageStage,
                    hasRinnegan,
                    hasWoodGolem
            );
        }
    }

    // --- Armor, Headgear, Projectile & Aura Model Layers (20) ---
    public static final ModelLayerLocation ANBU_MASK_LAYER = layer("anbu_mask");
    public static final ModelLayerLocation ANBU_MASK_WITHOUT_EARS_LAYER = layer("anbu_mask_without_ears");
    public static final ModelLayerLocation HEADBAND_LAYER = layer("headband");
    public static final ModelLayerLocation FIREBALL_LAYER = layer("fireball");
    public static final ModelLayerLocation RASENSHURIKEN_LAYER = layer("rasenshuriken");
    public static final ModelLayerLocation FUMA_SHURIKEN_LAYER = layer("fuma_shuriken");
    public static final ModelLayerLocation CHUNIN_VEST_LAYER = layer("chunin_vest");
    public static final ModelLayerLocation ANBU_ARMOR_LAYER = layer("anbu_armor");
    public static final ModelLayerLocation AKATSUKI_CLOAK_LAYER = layer("akatsuki_cloak");
    public static final ModelLayerLocation JONIN_VEST_LAYER = layer("jonin_vest");
    public static final ModelLayerLocation WARRING_STATES_ARMOR_LAYER = layer("warring_states_armor");
    public static final ModelLayerLocation KAGE_HAT_LAYER = layer("kage_hat");
    public static final ModelLayerLocation SAGE_CLOAK_LAYER = layer("sage_cloak");
    public static final ModelLayerLocation SHINOBI_LEGGINGS_LAYER = layer("shinobi_leggings");
    public static final ModelLayerLocation SHINOBI_SANDALS_LAYER = layer("shinobi_sandals");
    public static final ModelLayerLocation ANBU_LEGGINGS_LAYER = layer("anbu_leggings");
    public static final ModelLayerLocation ANBU_BOOTS_LAYER = layer("anbu_boots");
    public static final ModelLayerLocation WARRING_STATES_LEGGINGS_LAYER = layer("warring_states_leggings");
    public static final ModelLayerLocation WARRING_STATES_BOOTS_LAYER = layer("warring_states_boots");
    public static final ModelLayerLocation SUSANOO_RIBCAGE_LAYER = layer("susanoo_ribcage");

    // --- Visual Jutsu Effect Model Layers (16) ---
    public static final ModelLayerLocation KIRIN_DRAGON_LAYER = layer("kirin_dragon");
    public static final ModelLayerLocation WOOD_PRISON_LAYER = layer("wood_prison");
    public static final ModelLayerLocation BONE_FOREST_LAYER = layer("bone_forest");
    public static final ModelLayerLocation RASENGAN_SPHERE_LAYER = layer("rasengan_sphere");
    public static final ModelLayerLocation CHIDORI_BURST_LAYER = layer("chidori_burst");
    public static final ModelLayerLocation WATER_VORTEX_LAYER = layer("water_vortex");
    public static final ModelLayerLocation WIND_SHOCKWAVE_LAYER = layer("wind_shockwave");
    public static final ModelLayerLocation AMATERASU_FLAME_LAYER = layer("amaterasu_flame");
    public static final ModelLayerLocation SHADOW_BIND_LAYER = layer("shadow_bind");
    public static final ModelLayerLocation EARTH_WALL_LAYER = layer("earth_wall");
    public static final ModelLayerLocation STONE_SPIKES_LAYER = layer("stone_spikes");
    public static final ModelLayerLocation ADAMANTINE_CHAINS_LAYER = layer("adamantine_chains");
    public static final ModelLayerLocation EIGHT_GATES_AURA_LAYER = layer("eight_gates_aura");
    public static final ModelLayerLocation ASH_CLOUD_LAYER = layer("ash_cloud");
    public static final ModelLayerLocation WATER_WALL_LAYER = layer("water_wall");
    public static final ModelLayerLocation CHAKRA_SCALPEL_LAYER = layer("chakra_scalpel");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, name), "main");
    }

    @SubscribeEvent
    public static void entityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Weapon & Trap Projectiles (9)
        event.registerEntityRenderer(ShinobiEntities.KUNAI.get(), KunaiRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.SENBON.get(), SenbonRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.EXPLOSIVE_KUNAI.get(), ExplosiveKunaiRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.HIRAISHIN_KUNAI.get(), HiraishinKunaiRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.SHURIKEN.get(), ShurikenRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.FUMA_SHURIKEN.get(), FumaShurikenRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.PAPER_BOMB.get(), PaperBombRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.SMOKE_BOMB.get(), SmokeBombRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.FLASH_BOMB.get(), FlashBombRenderer::new);

        // Jutsu Projectiles & Area Constructs (9)
        event.registerEntityRenderer(ShinobiEntities.FIREBALL_JUTSU.get(), FireballJutsuRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.RASENSHURIKEN.get(), RasenshurikenRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.WATER_BULLET.get(), WaterBulletRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.EARTH_BULLET.get(), EarthBulletRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.VACUUM_SPHERE.get(), VacuumSphereRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.BONE_SHRAPNEL.get(), BoneShrapnelRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.MUD_WALL.get(), MudWallRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.WOOD_PRISON.get(), WoodPrisonRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.JUTSU_VISUAL_EFFECT.get(), JutsuVisualEffectRenderer::new);

        // Clones, Summons, Hostiles & Bosses (8)
        event.registerEntityRenderer(ShinobiEntities.SHADOW_CLONE.get(), ShadowCloneRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.SHINOBI_SUMMON.get(), ShinobiSummonRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.ROGUE_NINJA.get(), ctx -> new ShinobiMobRenderer<>(ctx, "rogue_ninja"));
        event.registerEntityRenderer(ShinobiEntities.AKATSUKI_NINJA.get(), AkatsukiMobRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.CHUNIN_CHAMPION.get(), ctx -> new ShinobiMobRenderer<>(ctx, "konoha_ninja"));
        event.registerEntityRenderer(ShinobiEntities.SAGE_TRIAL_BOSS.get(), ToadSageBossRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.UCHIHA_BOSS.get(), UchihaGuardianBossRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.AKATSUKI_LEADER_BOSS.get(),
                com.hamzazengin.shinobi.client.renderer.entity.AkatsukiLeaderRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.PATH_ECHO.get(),
                com.hamzazengin.shinobi.client.renderer.entity.PathEchoRenderer::new);
        event.registerEntityRenderer(ShinobiEntities.CHAKRA_WOLF.get(), ChakraWolfRenderer::new);

        // Village Defenders & Villagers (11)
        event.registerEntityRenderer(ShinobiEntities.VILLAGE_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, true)));
        event.registerEntityRenderer(ShinobiEntities.KONOHA_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, false)));
        event.registerEntityRenderer(ShinobiEntities.SUNA_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, false)));
        event.registerEntityRenderer(ShinobiEntities.KIRI_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, false)));
        event.registerEntityRenderer(ShinobiEntities.KUMO_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, false)));
        event.registerEntityRenderer(ShinobiEntities.IWA_NINJA.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, e -> com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer.resolveNinjaTexture(e, false)));
        event.registerEntityRenderer(ShinobiEntities.KONOHA_VILLAGER.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveVillagerTexture));
        event.registerEntityRenderer(ShinobiEntities.SUNA_VILLAGER.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveVillagerTexture));
        event.registerEntityRenderer(ShinobiEntities.KIRI_VILLAGER.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveVillagerTexture));
        event.registerEntityRenderer(ShinobiEntities.KUMO_VILLAGER.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveVillagerTexture));
        event.registerEntityRenderer(ShinobiEntities.IWA_VILLAGER.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveVillagerTexture));
        event.registerEntityRenderer(ShinobiEntities.VILLAGE_SENSEI.get(),
                ctx -> new com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer<>(
                        ctx, com.hamzazengin.shinobi.client.renderer.entity.VariantShinobiMobRenderer::resolveSenseiTexture));

        // Utility Entities
        event.registerEntityRenderer(ShinobiEntities.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);

        // Block Entities
        event.registerBlockEntityRenderer(ShinobiBlockEntities.WEAPON_RACK.get(), WeaponRackRenderer::new);
    }

    @SubscribeEvent
    public static void reloadListener(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "naruto_renderer"), new ShinobiRenderer());
    }

    @SubscribeEvent
    public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        // Armor, Headgear, Projectile & Aura Layers (20)
        event.registerLayerDefinition(ANBU_MASK_LAYER, () -> AnbuMaskModel.createLayer(true));
        event.registerLayerDefinition(
                com.hamzazengin.shinobi.client.model.AkatsukiLeaderModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.AkatsukiLeaderModel::createBodyLayer);
        event.registerLayerDefinition(
                com.hamzazengin.shinobi.client.model.jutsu.ChibakuCoreModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.jutsu.ChibakuCoreModel::createBodyLayer);
        event.registerLayerDefinition(ANBU_MASK_WITHOUT_EARS_LAYER, () -> AnbuMaskModel.createLayer(false));
        event.registerLayerDefinition(HEADBAND_LAYER, HeadbandModel::createLayer);
        event.registerLayerDefinition(FIREBALL_LAYER, FireballJutsuModel::createLayer);
        event.registerLayerDefinition(RASENSHURIKEN_LAYER, RasenshurikenModel::createLayer);
        event.registerLayerDefinition(FUMA_SHURIKEN_LAYER, FumaShurikenModel::createLayer);
        event.registerLayerDefinition(CHUNIN_VEST_LAYER, ShinobiArmorModel::createChuninVestLayer);
        event.registerLayerDefinition(ANBU_ARMOR_LAYER, ShinobiArmorModel::createAnbuArmorLayer);
        event.registerLayerDefinition(AKATSUKI_CLOAK_LAYER, ShinobiArmorModel::createAkatsukiCloakLayer);
        event.registerLayerDefinition(JONIN_VEST_LAYER, ShinobiArmorModel::createJoninVestLayer);
        event.registerLayerDefinition(WARRING_STATES_ARMOR_LAYER, ShinobiArmorModel::createWarringStatesArmorLayer);
        event.registerLayerDefinition(KAGE_HAT_LAYER, KageHatModel::createLayer);
        event.registerLayerDefinition(SAGE_CLOAK_LAYER, ShinobiArmorModel::createSageCloakLayer);
        event.registerLayerDefinition(SHINOBI_LEGGINGS_LAYER, ShinobiArmorModel::createShinobiLeggingsLayer);
        event.registerLayerDefinition(SHINOBI_SANDALS_LAYER, ShinobiArmorModel::createShinobiSandalsLayer);
        event.registerLayerDefinition(ANBU_LEGGINGS_LAYER, ShinobiArmorModel::createAnbuLeggingsLayer);
        event.registerLayerDefinition(ANBU_BOOTS_LAYER, ShinobiArmorModel::createAnbuBootsLayer);
        event.registerLayerDefinition(WARRING_STATES_LEGGINGS_LAYER, ShinobiArmorModel::createWarringStatesLeggingsLayer);
        event.registerLayerDefinition(WARRING_STATES_BOOTS_LAYER, ShinobiArmorModel::createWarringStatesBootsLayer);
        event.registerLayerDefinition(SUSANOO_RIBCAGE_LAYER, SusanooRibcageModel::createLayer);

        // Visual Jutsu Layers (16)
        event.registerLayerDefinition(KIRIN_DRAGON_LAYER, KirinDragonModel::createLayer);
        event.registerLayerDefinition(WOOD_PRISON_LAYER, WoodPrisonModel::createLayer);
        event.registerLayerDefinition(BONE_FOREST_LAYER, BoneForestModel::createLayer);
        event.registerLayerDefinition(RASENGAN_SPHERE_LAYER, RasenganSphereModel::createLayer);
        event.registerLayerDefinition(CHIDORI_BURST_LAYER, ChidoriBurstModel::createLayer);
        event.registerLayerDefinition(WATER_VORTEX_LAYER, WaterVortexModel::createLayer);
        event.registerLayerDefinition(WIND_SHOCKWAVE_LAYER, WindShockwaveModel::createLayer);
        event.registerLayerDefinition(AMATERASU_FLAME_LAYER, AmaterasuFlameModel::createLayer);
        event.registerLayerDefinition(SHADOW_BIND_LAYER, ShadowBindModel::createLayer);
        event.registerLayerDefinition(EARTH_WALL_LAYER, EarthWallModel::createLayer);
        event.registerLayerDefinition(STONE_SPIKES_LAYER, StoneSpikesModel::createLayer);
        event.registerLayerDefinition(ADAMANTINE_CHAINS_LAYER, AdamantineChainsModel::createLayer);
        event.registerLayerDefinition(EIGHT_GATES_AURA_LAYER, EightGatesAuraModel::createLayer);
        event.registerLayerDefinition(ASH_CLOUD_LAYER, AshCloudModel::createLayer);
        event.registerLayerDefinition(WATER_WALL_LAYER, WaterWallModel::createLayer);
        event.registerLayerDefinition(CHAKRA_SCALPEL_LAYER, ChakraScalpelModel::createLayer);

        // External Model Layer Locations (16)
        event.registerLayerDefinition(ArmoredSusanooModel.LAYER_LOCATION, ArmoredSusanooModel::createBodyLayer);
        event.registerLayerDefinition(ToadSageBossModel.LAYER_LOCATION, ToadSageBossModel::createBodyLayer);
        event.registerLayerDefinition(ToadSummonModel.LAYER_LOCATION, ToadSummonModel::createBodyLayer);
        event.registerLayerDefinition(SnakeSummonModel.LAYER_LOCATION, SnakeSummonModel::createBodyLayer);
        event.registerLayerDefinition(SlugSummonModel.LAYER_LOCATION, SlugSummonModel::createBodyLayer);
        event.registerLayerDefinition(NinkenSummonModel.LAYER_LOCATION, NinkenSummonModel::createBodyLayer);
        event.registerLayerDefinition(BoneShrapnelModel.LAYER_LOCATION, BoneShrapnelModel::createLayer);
        event.registerLayerDefinition(HakkeKaitenModel.LAYER_LOCATION, HakkeKaitenModel::createLayer);
        event.registerLayerDefinition(ShadowStrangleModel.LAYER_LOCATION, ShadowStrangleModel::createLayer);
        event.registerLayerDefinition(DeepForestModel.LAYER_LOCATION, DeepForestModel::createLayer);
        event.registerLayerDefinition(ChakraTransferModel.LAYER_LOCATION, ChakraTransferModel::createLayer);
        event.registerLayerDefinition(HiraishinSlashModel.LAYER_LOCATION, HiraishinSlashModel::createLayer);
        event.registerLayerDefinition(ShinraTenseiModel.LAYER_LOCATION, ShinraTenseiModel::createLayer);
        event.registerLayerDefinition(SusanooSlashModel.LAYER_LOCATION, SusanooSlashModel::createLayer);
        event.registerLayerDefinition(com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel::createLayer);
        event.registerLayerDefinition(com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel::createLayer);
        event.registerLayerDefinition(com.hamzazengin.shinobi.client.model.entity.WoodGolemModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.entity.WoodGolemModel::createBodyLayer);
        event.registerLayerDefinition(com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel::createLayer);
        event.registerLayerDefinition(com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.LAYER_LOCATION,
                com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel::createLayer);
    }

    @SubscribeEvent
    public static void entityLayers(EntityRenderersEvent.AddLayers event) {
        EntityModelSet modelSet = event.getEntityModels();
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<?> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) {
                renderer.addLayer(new SusanooRibcageLayer<>(renderer, modelSet));
                renderer.addLayer(new ArmoredSusanooLayer<>(renderer, modelSet));
                renderer.addLayer(new com.hamzazengin.shinobi.client.renderer.entity.layers.WoodGolemLayer<>(renderer, modelSet));
                renderer.addLayer(new ByakugoSealLayer<>(renderer, modelSet));
                renderer.addLayer(new SharinganEyesLayer<>(renderer));
                renderer.addLayer(new JutsuHandAuraLayer<>(renderer, modelSet));
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState renderState) {
                if (avatar instanceof Player player && renderState != null) {
                    renderState.setRenderData(NINJA_RENDER_DATA_KEY, NinjaRenderStateData.fromPlayer(player));
                }
            }
        });

        event.registerEntityModifier(ShadowCloneRenderer.class, (entity, renderState) -> {
            if (entity != null && renderState != null) {
                renderState.setRenderData(NINJA_RENDER_DATA_KEY, ShadowCloneRenderer.createNinjaRenderStateData(entity));
            }
        });
        event.registerEntityModifier(UchihaGuardianBossRenderer.class, (entity, renderState) -> {
            if (entity != null && renderState != null) {
                renderState.setRenderData(NINJA_RENDER_DATA_KEY,
                        UchihaGuardianBossRenderer.createBossRenderStateData(entity.getSusanooStage()));
            }
        });
    }

    private static final java.util.Map<String, Identifier> ARMOR_TEXTURE_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        List<Item> armorItems = new ArrayList<>();
        for (DeferredHolder<Item, ? extends Item> entry : ShinobiItems.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof ShinobiArmorItem) {
                armorItems.add(item);
            }
        }

        if (armorItems.isEmpty()) {
            return;
        }

        IClientItemExtensions armorExtensions = new IClientItemExtensions() {
            @Override
            @SuppressWarnings("rawtypes")
            public Model getHumanoidArmorModel(ItemStack itemStack, EquipmentClientInfo.LayerType layerType, Model original) {
                if (itemStack.getItem() instanceof ShinobiArmorItem armorItem
                        && armorItem.getArmorModel() instanceof HumanoidModel<?> customModel) {
                    return customModel;
                }
                return original;
            }

            @Override
            public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type,
                                              EquipmentClientInfo.Layer layer, Identifier defaultTexture) {
                if (stack.getItem() instanceof ShinobiArmorItem armorItem) {
                    String texture = armorItem.getArmorTexture();
                    if (texture != null && !texture.isBlank()) {
                        return ARMOR_TEXTURE_CACHE.computeIfAbsent(texture,
                                tex -> Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, tex));
                    }
                }
                return defaultTexture;
            }
        };

        event.registerItem(armorExtensions, armorItems.toArray(Item[]::new));
    }
}
