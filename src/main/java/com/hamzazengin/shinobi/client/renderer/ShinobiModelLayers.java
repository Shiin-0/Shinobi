package com.hamzazengin.shinobi.client.renderer;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.entity.AkatsukiLeaderModel;
import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.model.entity.NinkenSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SlugSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SnakeSummonModel;
import com.hamzazengin.shinobi.client.model.entity.SusanooRibcageModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSageBossModel;
import com.hamzazengin.shinobi.client.model.entity.ToadSummonModel;
import com.hamzazengin.shinobi.client.model.entity.WoodGolemModel;
import com.hamzazengin.shinobi.client.model.item.model.AnbuMaskModel;
import com.hamzazengin.shinobi.client.model.item.model.HeadbandModel;
import com.hamzazengin.shinobi.client.model.item.model.KageHatModel;
import com.hamzazengin.shinobi.client.model.item.model.ShinobiArmorModel;
import com.hamzazengin.shinobi.client.model.jutsu.AdamantineChainsModel;
import com.hamzazengin.shinobi.client.model.jutsu.AmaterasuFlameModel;
import com.hamzazengin.shinobi.client.model.jutsu.AshCloudModel;
import com.hamzazengin.shinobi.client.model.jutsu.BoneForestModel;
import com.hamzazengin.shinobi.client.model.jutsu.BoneShrapnelModel;
import com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChakraScalpelModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChakraTransferModel;
import com.hamzazengin.shinobi.client.model.jutsu.ChidoriBurstModel;
import com.hamzazengin.shinobi.client.model.jutsu.DeepForestModel;
import com.hamzazengin.shinobi.client.model.jutsu.EarthWallModel;
import com.hamzazengin.shinobi.client.model.jutsu.EightGatesAuraModel;
import com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel;
import com.hamzazengin.shinobi.client.model.jutsu.FireballJutsuModel;
import com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel;
import com.hamzazengin.shinobi.client.model.jutsu.FumaShurikenModel;
import com.hamzazengin.shinobi.client.model.jutsu.HakkeKaitenModel;
import com.hamzazengin.shinobi.client.model.jutsu.HiraishinSlashModel;
import com.hamzazengin.shinobi.client.model.jutsu.KirinDragonModel;
import com.hamzazengin.shinobi.client.model.jutsu.RasenganSphereModel;
import com.hamzazengin.shinobi.client.model.jutsu.RasenshurikenModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowBindModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShadowStrangleModel;
import com.hamzazengin.shinobi.client.model.jutsu.ShinraTenseiModel;
import com.hamzazengin.shinobi.client.model.jutsu.StoneSpikesModel;
import com.hamzazengin.shinobi.client.model.jutsu.SusanooSlashModel;
import com.hamzazengin.shinobi.client.model.jutsu.WaterVortexModel;
import com.hamzazengin.shinobi.client.model.jutsu.WaterWallModel;
import com.hamzazengin.shinobi.client.model.jutsu.WindShockwaveModel;
import com.hamzazengin.shinobi.client.model.jutsu.WoodPrisonModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Central registry of all Shinobi {@link ModelLayerLocation} constants and their layer definitions.
 * Extracted from {@link ShinobiRenderEvents} to keep registration separate from render-state/layer hooks.
 */
public final class ShinobiModelLayers {

    private ShinobiModelLayers() {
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

    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        // Armor, Headgear, Projectile & Aura Layers (20)
        event.registerLayerDefinition(ANBU_MASK_LAYER, () -> AnbuMaskModel.createLayer(true));
        event.registerLayerDefinition(AkatsukiLeaderModel.LAYER_LOCATION, AkatsukiLeaderModel::createBodyLayer);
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

        // External Model Layer Locations (19)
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
        event.registerLayerDefinition(EightTrigrams64PalmsModel.LAYER_LOCATION, EightTrigrams64PalmsModel::createLayer);
        event.registerLayerDefinition(ShadowSewingModel.LAYER_LOCATION, ShadowSewingModel::createLayer);
        event.registerLayerDefinition(WoodGolemModel.LAYER_LOCATION, WoodGolemModel::createBodyLayer);
        event.registerLayerDefinition(FourVioletFlamesModel.LAYER_LOCATION, FourVioletFlamesModel::createLayer);
        event.registerLayerDefinition(BrackenDanceModel.LAYER_LOCATION, BrackenDanceModel::createLayer);
    }
}
