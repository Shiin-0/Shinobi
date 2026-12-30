package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.*;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders all 21 custom 3D Jutsu Models for JutsuVisualEffectEntity with
 * full-bright chakra illumination, smooth animations, and translucent shaders.
 */
public class JutsuVisualEffectRenderer extends EntityRenderer<JutsuVisualEffectEntity, JutsuVisualEffectRenderer.VisualEffectRenderState> {

    public static final Identifier TEX_KIRIN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/kirin_dragon.png");
    public static final Identifier TEX_WOOD = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/wood_prison.png");
    public static final Identifier TEX_BONE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/bone_forest.png");
    public static final Identifier TEX_RASENGAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/rasengan_sphere.png");
    public static final Identifier TEX_CHIDORI = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chidori_burst.png");
    public static final Identifier TEX_WATER = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/water_vortex.png");
    public static final Identifier TEX_WIND = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/wind_shockwave.png");
    public static final Identifier TEX_AMATERASU = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/amaterasu_flame.png");
    public static final Identifier TEX_SHADOW = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_bind.png");
    public static final Identifier TEX_EARTH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/earth_wall.png");
    public static final Identifier TEX_STONE_SPIKES = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/stone_spikes.png");
    public static final Identifier TEX_ADAMANTINE_CHAINS = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/adamantine_chains.png");
    public static final Identifier TEX_ASH_CLOUD = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/ash_cloud.png");
    public static final Identifier TEX_WATER_WALL = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/water_wall.png");
    public static final Identifier TEX_CHAKRA_SCALPEL = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chakra_scalpel.png");
    public static final Identifier TEX_HAKKE_KAITEN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/hakke_kaiten.png");
    public static final Identifier TEX_SHADOW_STRANGLE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_strangle.png");
    public static final Identifier TEX_DEEP_FOREST = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/deep_forest.png");
    public static final Identifier TEX_CHAKRA_TRANSFER = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/chakra_transfer.png");
    public static final Identifier TEX_HIRAISHIN_SLASH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/hiraishin_slash.png");
    public static final Identifier TEX_SHINRA_TENSEI = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shinra_tensei.png");
    public static final Identifier TEX_SUSANOO_SLASH = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/susanoo_slash.png");
    public static final Identifier TEX_BAGUA_64_PALMS = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/eight_trigrams_bagua.png");
    public static final Identifier TEX_SHADOW_SEWING = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/shadow_sewing_needle.png");
    public static final Identifier TEX_FOUR_VIOLET_FLAMES = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/four_violet_flames.png");
    public static final Identifier TEX_BRACKEN_DANCE = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/bracken_dance.png");

    private final KirinDragonModel kirinModel;
    private final WoodPrisonModel woodModel;
    private final BoneForestModel boneModel;
    private final RasenganSphereModel rasenganModel;
    private final ChidoriBurstModel chidoriModel;
    private final WaterVortexModel waterModel;
    private final WindShockwaveModel windModel;
    private final AmaterasuFlameModel amaterasuModel;
    private final ShadowBindModel shadowModel;
    private final EarthWallModel earthModel;
    private final StoneSpikesModel stoneSpikesModel;
    private final AdamantineChainsModel adamantineChainsModel;
    private final AshCloudModel ashCloudModel;
    private final WaterWallModel waterWallModel;
    private final HakkeKaitenModel hakkeKaitenModel;
    private final ShadowStrangleModel shadowStrangleModel;
    private final DeepForestModel deepForestModel;
    private final ChakraTransferModel chakraTransferModel;
    private final HiraishinSlashModel hiraishinSlashModel;
    private final ShinraTenseiModel shinraTenseiModel;
    private final SusanooSlashModel susanooSlashModel;
    private final EightTrigrams64PalmsModel eightTrigrams64PalmsModel;
    private final ShadowSewingModel shadowSewingModel;
    private final FourVioletFlamesModel fourVioletFlamesModel;
    private static final Identifier TEX_CHIBAKU_CORE = Identifier.fromNamespaceAndPath(
            ShinobiMod.MOD_ID, "textures/entity/chibaku_core.png");
    private final BrackenDanceModel brackenDanceModel;

    public static class VisualEffectRenderState extends EntityRenderState {
        public int visualType;
        public float effectYaw;
        public float age;
        public float progress;
        public float visualScale = 1.0F;
        public double dxOrigin;
        public double dyOrigin;
        public double dzOrigin;
        public boolean hasOriginOffset;
        public float biomeR = 0.42F;
        public float biomeG = 0.41F;
        public float biomeB = 0.45F;
    }

    public JutsuVisualEffectRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.kirinModel = new KirinDragonModel(ctx.bakeLayer(ShinobiRenderEvents.KIRIN_DRAGON_LAYER));
        this.woodModel = new WoodPrisonModel(ctx.bakeLayer(ShinobiRenderEvents.WOOD_PRISON_LAYER));
        this.boneModel = new BoneForestModel(ctx.bakeLayer(ShinobiRenderEvents.BONE_FOREST_LAYER));
        this.rasenganModel = new RasenganSphereModel(ctx.bakeLayer(ShinobiRenderEvents.RASENGAN_SPHERE_LAYER));
        this.chidoriModel = new ChidoriBurstModel(ctx.bakeLayer(ShinobiRenderEvents.CHIDORI_BURST_LAYER));
        this.waterModel = new WaterVortexModel(ctx.bakeLayer(ShinobiRenderEvents.WATER_VORTEX_LAYER));
        this.windModel = new WindShockwaveModel(ctx.bakeLayer(ShinobiRenderEvents.WIND_SHOCKWAVE_LAYER));
        this.amaterasuModel = new AmaterasuFlameModel(ctx.bakeLayer(ShinobiRenderEvents.AMATERASU_FLAME_LAYER));
        this.shadowModel = new ShadowBindModel(ctx.bakeLayer(ShinobiRenderEvents.SHADOW_BIND_LAYER));
        this.earthModel = new EarthWallModel(ctx.bakeLayer(ShinobiRenderEvents.EARTH_WALL_LAYER));
        this.stoneSpikesModel = new StoneSpikesModel(ctx.bakeLayer(ShinobiRenderEvents.STONE_SPIKES_LAYER));
        this.adamantineChainsModel = new AdamantineChainsModel(ctx.bakeLayer(ShinobiRenderEvents.ADAMANTINE_CHAINS_LAYER));
        this.ashCloudModel = new AshCloudModel(ctx.bakeLayer(ShinobiRenderEvents.ASH_CLOUD_LAYER));
        this.waterWallModel = new WaterWallModel(ctx.bakeLayer(ShinobiRenderEvents.WATER_WALL_LAYER));
        this.hakkeKaitenModel = new HakkeKaitenModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.HakkeKaitenModel.LAYER_LOCATION));
        this.shadowStrangleModel = new ShadowStrangleModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShadowStrangleModel.LAYER_LOCATION));
        this.deepForestModel = new DeepForestModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.DeepForestModel.LAYER_LOCATION));
        this.chakraTransferModel = new ChakraTransferModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ChakraTransferModel.LAYER_LOCATION));
        this.hiraishinSlashModel = new HiraishinSlashModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.HiraishinSlashModel.LAYER_LOCATION));
        this.shinraTenseiModel = new ShinraTenseiModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShinraTenseiModel.LAYER_LOCATION));
        this.susanooSlashModel = new SusanooSlashModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.SusanooSlashModel.LAYER_LOCATION));
        this.eightTrigrams64PalmsModel = new EightTrigrams64PalmsModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel.LAYER_LOCATION));
        this.shadowSewingModel = new ShadowSewingModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel.LAYER_LOCATION));
        this.fourVioletFlamesModel = new FourVioletFlamesModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.LAYER_LOCATION));
        this.brackenDanceModel = new BrackenDanceModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.LAYER_LOCATION));
    }

    @Override
    public VisualEffectRenderState createRenderState() {
        return new VisualEffectRenderState();
    }

    @Override
    public void extractRenderState(JutsuVisualEffectEntity entity, VisualEffectRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, (float) entity.getMaxLife());
        state.visualType = entity.getVisualType();
        state.effectYaw = entity.getEffectYaw();
        state.age = age;
        state.progress = Mth.clamp(age / maxLife, 0.0F, 1.0F);
        state.visualScale = entity.getVisualScale();
        var origin = entity.getOriginPos();
        if (state.visualType == JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE && origin.lengthSqr() > 1.0E-4D) {
            state.biomeR = Mth.clamp((float) origin.x, 0.0F, 1.0F);
            state.biomeG = Mth.clamp((float) origin.y, 0.0F, 1.0F);
            state.biomeB = Mth.clamp((float) origin.z, 0.0F, 1.0F);
        } else {
            state.biomeR = 0.42F;
            state.biomeG = 0.41F;
            state.biomeB = 0.45F;
        }
        if ((state.visualType == JutsuVisualEffectEntity.TYPE_SHADOW_SEWING
                || state.visualType == JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL)
                && origin.lengthSqr() > 1.0E-4D) {
            state.dxOrigin = origin.x - entity.getX();
            state.dyOrigin = origin.y - entity.getY();
            state.dzOrigin = origin.z - entity.getZ();
            state.hasOriginOffset = true;
        } else {
            state.hasOriginOffset = false;
        }
    }

    @Override
    public void submit(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        int type = state.visualType;
        Identifier tex = getTextureLocation(type);
        RenderType renderType = (type == JutsuVisualEffectEntity.TYPE_EARTH_WALL
                || type == JutsuVisualEffectEntity.TYPE_STONE_SPIKES
                || type == JutsuVisualEffectEntity.TYPE_BONE_FOREST
                || type == JutsuVisualEffectEntity.TYPE_WOOD_PRISON
                || type == JutsuVisualEffectEntity.TYPE_DEEP_FOREST)
                ? RenderTypes.entityCutout(tex)
                : RenderTypes.entityTranslucentCull(tex);

        poseStack.pushPose();
        try {
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.effectYaw);

            float fadeOut = RenderMathUtil.fadeOut(state.progress, 0.82F);
            int fullBright = RenderMathUtil.FULL_BRIGHT;
            int solidLight = RenderMathUtil.clampMinLight(state.lightCoords, RenderMathUtil.MIN_AMBIENT_LIGHT);
            VisualState visualState = new VisualState(state.age, state.progress);
            RenderType eyesType = RenderTypes.eyes(tex);

            switch (type) {
                case JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.65F);
                    int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.kirinModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.55F * fadeOut, 0.45F, 0.82F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.kirinModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_WOOD_PRISON -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.25F);
                    submitNodeCollector.submitModel(this.woodModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_BONE_FOREST -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.2F);
                    submitNodeCollector.submitModel(this.boneModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE -> {
                    poseStack.translate(0.0D, 1.0D, 0.0D);
                    RenderMathUtil.scaleEntityModel(poseStack, 0.85F + state.progress * 1.35F);
                    float alpha = 0.88F * fadeOut;
                    submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                            this.rasenganModel.renderProcedural(pose, vc, state.age, fullBright, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha));
                    float glowAlpha = 0.50F * fadeOut;
                    submitNodeCollector.order(1).submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                            this.rasenganModel.renderProcedural(pose, vc, state.age, fullBright, OverlayTexture.NO_OVERLAY, 0.45F, 0.85F, 1.0F, glowAlpha));
                }
                case JutsuVisualEffectEntity.TYPE_CHIDORI_BURST -> {
                    poseStack.translate(0.0D, 1.0D, 0.0D);
                    RenderMathUtil.scaleEntityModel(poseStack, 1.45F + Mth.sin(state.age * 0.75F) * 0.22F);
                    int color = ColorUtil.argb(0.90F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.chidoriModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.55F * fadeOut, 0.45F, 0.85F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.chidoriModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_WATER_VORTEX -> {
                    poseStack.translate(0.0D, 0.9D, 0.0D);
                    float scale = 1.15F + (state.progress > 0.7F ? (state.progress - 0.7F) * 2.2F : 0.0F);
                    RenderMathUtil.scaleEntityModel(poseStack, scale);
                    int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.waterModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.40F * fadeOut, 0.25F, 0.72F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.waterModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE -> {
                    poseStack.translate(0.0D, 1.0D, 0.0D);
                    RenderMathUtil.scaleEntityModel(poseStack, 0.85F + state.progress * 1.65F);
                    int color = ColorUtil.argb(0.82F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.windModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.38F * fadeOut, 0.75F, 1.0F, 0.92F);
                    submitNodeCollector.order(1).submitModel(this.windModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
                    int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.amaterasuModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.48F * fadeOut, 0.85F, 0.18F, 0.18F);
                    submitNodeCollector.order(1).submitModel(this.amaterasuModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_SHADOW_BIND -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.1F);
                    int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.shadowModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_EARTH_WALL -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.0F);
                    submitNodeCollector.submitModel(this.earthModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_STONE_SPIKES -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.18F);
                    submitNodeCollector.submitModel(this.stoneSpikesModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.25F);
                    int color = ColorUtil.argb(0.95F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.adamantineChainsModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.50F * fadeOut, 1.0F, 0.85F, 0.25F);
                    submitNodeCollector.order(1).submitModel(this.adamantineChainsModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_ASH_CLOUD -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.40F + state.progress * 0.25F);
                    int color = ColorUtil.argb(0.88F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.ashCloudModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.45F * fadeOut, 1.0F, 0.45F, 0.12F);
                    submitNodeCollector.order(1).submitModel(this.ashCloudModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_WATER_WALL -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
                    int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.waterWallModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.38F * fadeOut, 0.25F, 0.72F, 1.0F);
                    submitNodeCollector.submitModel(this.waterWallModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.55F);
                    int color = ColorUtil.argb(0.88F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.hakkeKaitenModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.50F * fadeOut, 0.45F, 0.90F, 1.0F);
                    submitNodeCollector.submitModel(this.hakkeKaitenModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
                    int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.shadowStrangleModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_DEEP_FOREST -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.35F);
                    submitNodeCollector.submitModel(this.deepForestModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.20F);
                    int color = ColorUtil.argb(0.90F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.chakraTransferModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.48F * fadeOut, 0.45F, 1.0F, 0.65F);
                    submitNodeCollector.submitModel(this.chakraTransferModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.35F);
                    int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.hiraishinSlashModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.55F * fadeOut, 1.0F, 0.90F, 0.40F);
                    submitNodeCollector.submitModel(this.hiraishinSlashModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI -> {
                    float masterScale = Math.max(1.0F, state.visualScale);
                    float progress = state.progress;
                    float innerRadius = (0.55F + progress * 2.1F) * masterScale;
                    float outerRadius = (0.85F + Mth.sqrt(progress) * 4.8F) * masterScale;

                    float innerAlpha = 0.72F * fadeOut;
                    float innerGlowAlpha = 0.54F * fadeOut;
                    float outerAlpha = 0.44F * fadeOut;
                    float outerGlowAlpha = 0.30F * fadeOut;

                    // Two-layer smooth spherical gravity dome centered around blast origin (+1.0Y)
                    poseStack.pushPose();
                    poseStack.translate(0.0D, 1.0D, 0.0D);

                    poseStack.pushPose();
                    poseStack.rotateDegrees(Axis.YP, state.age * 9.0F);
                    submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                            RasenganSphereModel.renderSmoothSphere(
                                    pose, vc, innerRadius, 16, 24, fullBright, OverlayTexture.NO_OVERLAY,
                                    0.94F, 0.96F, 1.0F, innerAlpha));
                    submitNodeCollector.submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                            RasenganSphereModel.renderSmoothSphere(
                                    pose, vc, innerRadius, 16, 24, fullBright, OverlayTexture.NO_OVERLAY,
                                    0.88F, 0.90F, 1.0F, innerGlowAlpha));
                    poseStack.popPose();

                    poseStack.pushPose();
                    poseStack.rotateDegrees(Axis.YP, -state.age * 5.5F);
                    poseStack.rotateDegrees(Axis.ZP, 12.0F);
                    submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                            RasenganSphereModel.renderSmoothSphere(
                                    pose, vc, outerRadius, 20, 28, fullBright, OverlayTexture.NO_OVERLAY,
                                    0.82F, 0.74F, 1.0F, outerAlpha));
                    submitNodeCollector.submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                            RasenganSphereModel.renderSmoothSphere(
                                    pose, vc, outerRadius, 20, 28, fullBright, OverlayTexture.NO_OVERLAY,
                                    0.72F, 0.58F, 1.0F, outerGlowAlpha));
                    poseStack.popPose();

                    poseStack.popPose();

                    // Ground shockwaves + tilted gravity refraction rings
                    RenderMathUtil.scaleEntityModel(poseStack, 1.55F * masterScale);
                    int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.shinraTenseiModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.56F * fadeOut, 0.76F, 0.64F, 1.0F);
                    submitNodeCollector.submitModel(this.shinraTenseiModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH -> {
                    RenderMathUtil.scaleEntityModel(poseStack, 1.65F);
                    int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.susanooSlashModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(0.54F * fadeOut, 0.95F, 0.25F, 0.55F);
                    submitNodeCollector.submitModel(this.susanooSlashModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS -> {
                    float openT = Mth.clamp(state.age / 4.0F, 0.0F, 1.0F);
                    float easeOpen = 1.0F - (1.0F - openT) * (1.0F - openT) * (1.0F - openT);
                    float pulse = com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel.computeWavePulse(state.age);
                    float climax = com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel.computeClimaxBurst(state.age);
                    float radius = 8.0F * easeOpen * (1.0F + climax * 0.08F);

                    // Crisp 256x256 ground Bagua seal disc (z-fighting offset y + 0.04)
                    poseStack.pushPose();
                    poseStack.translate(0.0D, 0.04D, 0.0D);
                    poseStack.rotateDegrees(Axis.YP, state.age * (4.2F + state.progress * 3.8F));
                    float discAlpha = Mth.clamp((0.88F + pulse * 0.10F + climax * 0.12F) * fadeOut, 0.0F, 1.0F);
                    float glowAlpha = Mth.clamp((0.46F + pulse * 0.30F + climax * 0.42F) * fadeOut, 0.0F, 1.0F);
                    RenderType baguaTranslucent = RenderTypes.entityTranslucent(TEX_BAGUA_64_PALMS);
                    submitNodeCollector.submitCustomGeometry(poseStack, baguaTranslucent, (pose, vc) ->
                            renderFlatGroundDisc(pose, vc, radius, fullBright, OverlayTexture.NO_OVERLAY,
                                    0.91F, 1.0F, 1.0F, discAlpha));
                    submitNodeCollector.order(1).submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                            renderFlatGroundDisc(pose, vc, radius * (1.015F + climax * 0.04F), fullBright, OverlayTexture.NO_OVERLAY,
                                    0.37F + climax * 0.45F, 0.91F + climax * 0.09F, 1.0F, glowAlpha));
                    poseStack.popPose();

                    // Multi-layered 3D counter-rotating rings, core seal, shockwave rings & 8 pillar spokes
                    RenderMathUtil.scaleEntityModel(poseStack, 2.60F);
                    int ringColor = ColorUtil.argb(Mth.clamp((0.86F + climax * 0.14F) * fadeOut, 0.0F, 1.0F), 0.92F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.eightTrigrams64PalmsModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, ringColor, null, state.outlineColor);
                    int ringGlow = ColorUtil.argb(Mth.clamp((0.44F + pulse * 0.28F + climax * 0.40F) * fadeOut, 0.0F, 1.0F),
                            0.36F + climax * 0.42F, 0.91F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.eightTrigrams64PalmsModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, ringGlow, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_SHADOW_SEWING -> {
                    float ext = com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel.computeSpearExtension(state.progress);
                    float shatter = com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel.computeShatterPulse(state.age);

                    // Dynamic ground shadow ribbon connecting caster origin -> target XYZ
                    if (state.hasOriginOffset && ext > 0.02F) {
                        poseStack.pushPose();
                        poseStack.rotateDegrees(Axis.YP, -(180.0F - state.effectYaw));
                        double dx = state.dxOrigin;
                        double dy = state.dyOrigin + 0.05D;
                        double dz = state.dzOrigin;
                        double horizLen = Math.hypot(dx, dz);
                        if (horizLen > 0.15D) {
                            float ribbonAlpha = Mth.clamp((0.92F + shatter * 0.08F) * fadeOut, 0.0F, 1.0F);
                            RenderType shadowType = RenderTypes.entityTranslucent(TEX_SHADOW_SEWING);
                            submitNodeCollector.submitCustomGeometry(poseStack, shadowType, (pose, vc) ->
                                    renderShadowRibbon(pose, vc, (float) dx, (float) dy, (float) dz, ext,
                                            fullBright, OverlayTexture.NO_OVERLAY, ribbonAlpha));
                        }
                        poseStack.popPose();
                    }

                    // Multi-faceted 3D piercing shadow spear cluster + lock ring at target (~28% grander silhouette)
                    RenderMathUtil.scaleEntityModel(poseStack, 1.60F);
                    int coreColor = ColorUtil.argb(0.96F * fadeOut, 1.0F, 1.0F, 1.0F);
                    submitNodeCollector.submitModel(this.shadowSewingModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, coreColor, null, state.outlineColor);
                    int indigoRim = ColorUtil.argb(Mth.clamp((0.46F + shatter * 0.44F) * fadeOut, 0.0F, 1.0F),
                            0.49F + shatter * 0.25F, 0.30F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.shadowSewingModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, indigoRim, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES -> {
                    float deploy = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeDeployFactor(state.progress);
                    float shrink = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeCollapseShrink(state.progress);
                    float finale = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeFinaleGlow(state.progress);
                    float finaleFade = 1.0F - finale * 0.72F;
                    float pulse = 0.5F + 0.5F * Mth.sin(state.age * 0.32F);

                    // Crisp ground Uzumaki seal disc at y + 0.04 (z-fighting protected)
                    poseStack.pushPose();
                    poseStack.translate(0.0D, 0.04D, 0.0D);
                    float discAlpha = Mth.clamp((0.36F + pulse * 0.14F + finale * 0.42F) * deploy * finaleFade, 0.0F, 0.92F);
                    RenderType sealType = RenderTypes.entityTranslucent(TEX_FOUR_VIOLET_FLAMES);
                    submitNodeCollector.submitCustomGeometry(poseStack, sealType, (pose, vc) ->
                            renderFlatGroundDisc(pose, vc, 8.0F * Math.max(0.1F, deploy * shrink), fullBright, OverlayTexture.NO_OVERLAY,
                                    0.78F + finale * 0.22F, 0.49F + finale * 0.34F, 1.0F, discAlpha));
                    poseStack.popPose();

                    // Ornate 4-pillar violet flame barrier scaled to exact ±8.0m footprint (model corner c=32 -> 4.0x)
                    poseStack.scale(shrink, 1.0F, shrink);
                    RenderMathUtil.scaleEntityModel(poseStack, 4.0F);
                    float wallAlpha = Mth.clamp((0.46F + pulse * 0.12F + finale * 0.36F) * finaleFade, 0.0F, 0.92F);
                    int wallColor = ColorUtil.argb(wallAlpha, 0.85F, 0.58F + finale * 0.30F, 1.0F);
                    submitNodeCollector.submitModel(this.fourVioletFlamesModel, visualState, poseStack,
                            RenderTypes.entityTranslucent(TEX_FOUR_VIOLET_FLAMES), fullBright, OverlayTexture.NO_OVERLAY, wallColor, null, state.outlineColor);
                    int glowColor = ColorUtil.argb(Mth.clamp((0.32F + pulse * 0.16F + finale * 0.50F) * finaleFade, 0.0F, 0.95F),
                            0.78F + finale * 0.22F, 0.42F + finale * 0.38F, 1.0F);
                    submitNodeCollector.order(1).submitModel(this.fourVioletFlamesModel, visualState, poseStack,
                            eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
                }
                case JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE -> {
                    float erupt = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.computeEruptionFactor(state.progress);
                    float shatter = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.computeShatterGlow(state.progress);
                    float brackenFade = 1.0F - shatter * 0.78F;

                    // Ground fracture/marrow ring disc at y + 0.04 (z-fighting protected)
                    poseStack.pushPose();
                    poseStack.translate(0.0D, 0.04D, 0.0D);
                    float discAlpha = Mth.clamp((0.44F + shatter * 0.42F) * erupt * brackenFade, 0.0F, 0.92F);
                    submitNodeCollector.submitCustomGeometry(poseStack,
                            RenderTypes.entityTranslucent(TEX_BRACKEN_DANCE), (pose, vc) ->
                                    renderFlatGroundDisc(pose, vc, 9.0F * Math.max(0.15F, erupt), fullBright,
                                            OverlayTexture.NO_OVERLAY, 0.92F, 0.86F - shatter * 0.28F, 0.80F - shatter * 0.35F, discAlpha));
                    poseStack.popPose();

                    // Layered bone forest scaled to ~9.0m radius (outer_ring r=32.5 -> 4.2x)
                    // Invert X and Y to match RenderMathUtil.scaleEntityModel so -Y model spires rise into world +Y
                    float scaleXZ = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.DEFAULT_SCALE_XZ * (1.0F + shatter * 0.14F);
                    float scaleY = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.DEFAULT_SCALE_Y;
                    poseStack.scale(-scaleXZ, -scaleY, scaleXZ);
                    int boneTint = ColorUtil.argb(Mth.clamp(brackenFade, 0.0F, 1.0F),
                            1.0F, 0.96F - shatter * 0.18F, 0.92F - shatter * 0.25F);
                    submitNodeCollector.submitModel(this.brackenDanceModel, visualState, poseStack,
                            RenderTypes.entityTranslucent(TEX_BRACKEN_DANCE), solidLight, OverlayTexture.NO_OVERLAY, boneTint, null, state.outlineColor);
                    if (shatter > 0.01F) {
                        int flareColor = ColorUtil.argb(Mth.clamp(shatter * 0.65F * brackenFade, 0.0F, 0.85F),
                                0.95F, 0.78F, 0.68F);
                        submitNodeCollector.order(1).submitModel(this.brackenDanceModel, visualState, poseStack,
                                eyesType, fullBright, OverlayTexture.NO_OVERLAY, flareColor, null, state.outlineColor);
                    }
                }
                case JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE -> {
                    double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
                    float nearFade = com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.computeNearCameraAlpha(camDist);
                    float fade = com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.computeFadeAlpha(state.progress) * nearFade;
                    if (fade > 0.01F) {
                        float radius = com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.computeSphereRadius(state.progress);
                        float yOff = com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.computeVerticalOffset(state.progress);
                        float spin = state.age * 0.045F;
                        float br = state.biomeR;
                        float bg = state.biomeG;
                        float bb = state.biomeB;

                        // Subtle dark ground impact ring during Stage 3 meteor slam
                        if (state.progress >= 0.78F) {
                            float slamT = Mth.clamp((state.progress - 0.78F) / 0.22F, 0.0F, 1.0F);
                            poseStack.pushPose();
                            poseStack.translate(0.0D, -com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.CORE_RISE_HEIGHT + 0.12D, 0.0D);
                            float ringR = state.progress < 0.90F ? 5.2F * (1.0F - slamT * 0.35F) : 3.5F + slamT * 11.0F;
                            submitNodeCollector.submitCustomGeometry(poseStack,
                                    RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                            com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderTorusRing(
                                                    pose, vc, ringR, 0.12F, 36, 8, fullBright,
                                                    br * 0.65F, bg * 0.62F, bb * 0.60F, 0.55F * fade));
                            poseStack.popPose();
                        }

                        poseStack.pushPose();
                        poseStack.translate(0.0D, yOff, 0.0D);
                        poseStack.rotateDegrees(Axis.YP, spin * 57.2958F);

                        // 1. Compact dense pure-black gravity singularity + thin dark rim
                        submitNodeCollector.submitCustomGeometry(poseStack,
                                RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) -> {
                                    float coreR = Math.min(0.82F, 0.45F + state.progress * 0.38F);
                                    com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                            pose, vc, coreR, 18, 12, fullBright, 0.03F, 0.02F, 0.04F, 0.98F * fade);
                                    com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                            pose, vc, coreR * 1.14F, 14, 10, fullBright, 0.14F, 0.08F, 0.18F, 0.24F * fade);
                                });

                        // 2. Layered rock/terrain meteor shell built from 24 accreting biome-colored chunks
                        float shellGrow = Mth.clamp((state.progress - 0.12F) / 0.55F, 0.0F, 1.0F);
                        if (shellGrow > 0.01F) {
                            for (int k = 0; k < 24; k++) {
                                float phi = (float) Math.acos(1.0D - 2.0D * ((k + 0.5D) / 24.0D));
                                float theta = (float) (Math.PI * (1.0D + Math.sqrt(5.0D)) * k);
                                float dist;
                                if (state.progress < 0.88F) {
                                    dist = radius * (0.68F + (k % 3) * 0.11F) * (0.35F + 0.65F * shellGrow);
                                } else {
                                    float blast = (state.progress - 0.88F) / 0.12F;
                                    dist = radius * 0.82F + blast * 12.5F;
                                }
                                float sx = Mth.sin(phi) * Mth.cos(theta) * dist;
                                float sy = Mth.cos(phi) * dist;
                                float sz = Mth.sin(phi) * Mth.sin(theta) * dist;
                                float shade = 0.72F + (k % 4) * 0.10F;
                                float rockR = (0.48F + (k % 3) * 0.18F) * (0.45F + 0.55F * shellGrow);
                                poseStack.pushPose();
                                poseStack.translate(sx, sy, sz);
                                poseStack.rotateDegrees(Axis.XP, (k * 37.0F) + spin * 28.0F);
                                poseStack.rotateDegrees(Axis.YP, (k * 53.0F) - spin * 22.0F);
                                submitNodeCollector.submitCustomGeometry(poseStack,
                                        RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                                com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                                        pose, vc, rockR, 10, 7, fullBright,
                                                        br * shade, bg * shade, bb * shade, 0.96F * fade));
                                poseStack.popPose();
                            }
                        }

                        // 3. 18 spiraling debris rocks streaming up from the terrain into the meteor
                        if (state.progress < 0.88F) {
                            for (int d = 0; d < 18; d++) {
                                float phaseOffset = d / 18.0F;
                                float cycle = (state.progress * 2.1F + phaseOffset) % 1.0F;
                                float angle = spin * 2.6F + d * 1.22F;
                                float dist = radius * 0.95F + (1.0F - cycle) * 8.2F;
                                float dy = -(1.0F - cycle) * 10.5F;
                                float dx = Mth.cos(angle) * dist;
                                float dz = Mth.sin(angle) * dist;
                                float chunkR = 0.24F + (d % 3) * 0.10F;
                                float shade = 0.68F + (d % 3) * 0.14F;
                                poseStack.pushPose();
                                poseStack.translate(dx, dy, dz);
                                submitNodeCollector.submitCustomGeometry(poseStack,
                                        RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                                com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                                        pose, vc, chunkR, 8, 6, fullBright,
                                                        br * shade, bg * shade, bb * shade, 0.94F * fade));
                                poseStack.popPose();
                            }
                        }
                        poseStack.popPose();
                    }
                }
                case JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH -> {
                    double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
                    float nearFade = com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.computeNearCameraAlpha(camDist);
                    float alpha = Mth.clamp(0.45F + state.progress * 0.40F, 0.0F, 0.85F) * nearFade;
                    if (alpha > 0.01F) {
                        poseStack.translate(0.0D, 0.08D, 0.0D);
                        float radius = 8.5F * Math.max(0.25F, state.progress);
                        submitNodeCollector.submitCustomGeometry(poseStack,
                                RenderTypes.entityTranslucent(TEX_SHINRA_TENSEI), (pose, vc) ->
                                        com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderTorusRing(
                                                pose, vc, radius, 0.14F, 36, 8, fullBright,
                                                0.95F, 0.32F, 0.32F, alpha));
                    }
                }
                case JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH -> {
                    double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
                    float nearFade = com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.computeNearCameraAlpha(camDist);
                    float alpha = Mth.clamp(0.45F + state.progress * 0.40F, 0.0F, 0.85F) * nearFade;
                    if (alpha > 0.01F) {
                        poseStack.translate(0.0D, 0.08D, 0.0D);
                        float radius = 4.5F * Math.max(0.35F, 1.0F - state.progress * 0.65F);
                        submitNodeCollector.submitCustomGeometry(poseStack,
                                RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                        com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderTorusRing(
                                                pose, vc, radius, 0.12F, 32, 8, fullBright,
                                                0.68F, 0.24F, 0.92F, alpha));
                    }
                }
                case JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE -> {
                    double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
                    float nearFade = com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.computeNearCameraAlpha(camDist);
                    float easeOut = 1.0F - (1.0F - state.progress) * (1.0F - state.progress);
                    float fadeEnd = state.progress > 0.75F ? (1.0F - state.progress) / 0.25F : 1.0F;
                    float alpha = Mth.clamp(fadeEnd, 0.0F, 1.0F) * nearFade;
                    if (alpha > 0.01F) {
                        float maxR = Math.max(4.0F, state.visualScale > 0.5F ? state.visualScale : 7.5F);
                        float radius = maxR * (0.18F + 0.82F * easeOut);
                        poseStack.translate(0.0D, 1.0D, 0.0D);
                        submitNodeCollector.submitCustomGeometry(poseStack,
                                RenderTypes.entityTranslucent(TEX_SHINRA_TENSEI), (pose, vc) -> {
                                    com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                            pose, vc, radius * 0.92F, 18, 12, fullBright,
                                            0.88F, 0.90F, 0.98F, 0.24F * alpha);
                                    com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                            pose, vc, radius, 18, 12, fullBright,
                                            0.76F, 0.68F, 0.96F, 0.14F * alpha);
                                    com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderTorusRing(
                                            pose, vc, radius, 0.18F, 36, 8, fullBright,
                                            0.92F, 0.92F, 1.0F, 0.68F * alpha);
                                });
                    }
                }
                case JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL -> {
                    double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
                    float nearFade = com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.computeNearCameraAlpha(camDist);
                    float fadeEnd = state.progress > 0.80F ? (1.0F - state.progress) / 0.20F : 1.0F;
                    float alpha = Mth.clamp(fadeEnd, 0.0F, 1.0F) * nearFade;
                    if (alpha > 0.01F) {
                        for (int ring = 0; ring < 3; ring++) {
                            float t = Mth.clamp((state.progress - ring * 0.14F) / 0.72F, 0.0F, 1.0F);
                            if (t <= 0.0F || t >= 1.0F) {
                                continue;
                            }
                            float rx = state.hasOriginOffset ? (float) (state.dxOrigin * t) : 0.0F;
                            float ry = state.hasOriginOffset ? (float) (state.dyOrigin * t) : 0.0F;
                            float rz = state.hasOriginOffset ? (float) (state.dzOrigin * t) : 0.0F;
                            float ringR = 1.6F * (1.0F - t * 0.62F);
                            float ringAlpha = alpha * (1.0F - t * 0.35F);
                            poseStack.pushPose();
                            poseStack.translate(rx, ry, rz);
                            submitNodeCollector.submitCustomGeometry(poseStack,
                                    RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                            com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderTorusRing(
                                                    pose, vc, ringR, 0.10F, 28, 8, fullBright,
                                                    0.66F, 0.22F, 0.92F, 0.72F * ringAlpha));
                            poseStack.popPose();
                        }
                        if (state.hasOriginOffset) {
                            poseStack.pushPose();
                            poseStack.translate(state.dxOrigin, state.dyOrigin, state.dzOrigin);
                            submitNodeCollector.submitCustomGeometry(poseStack,
                                    RenderTypes.entityTranslucent(TEX_CHIBAKU_CORE), (pose, vc) ->
                                            com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper.renderSphere(
                                                    pose, vc, 0.34F, 14, 10, fullBright,
                                                    0.14F, 0.06F, 0.24F, 0.82F * alpha));
                            poseStack.popPose();
                        }
                    }
                }
            }
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }

    private static void renderFlatGroundDisc(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vc,
                                             float radius, int light, int overlay,
                                             float r, float g, float b, float a) {
        vc.addVertex(pose, -radius, 0.0F, -radius).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, -radius, 0.0F, radius).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, radius, 0.0F, radius).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, radius, 0.0F, -radius).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static void renderShadowRibbon(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vc,
                                           float ox, float oy, float oz, float ext,
                                           int light, int overlay, float alpha) {
        float ex = ox * (1.0F - ext);
        float ey = oy * (1.0F - ext) + 0.04F;
        float ez = oz * (1.0F - ext);
        float vx = ex - ox;
        float vz = ez - oz;
        float len = (float) Math.hypot(vx, vz);
        if (len < 0.05F) {
            return;
        }
        float nx = (-vz / len) * 0.19F;
        float nz = (vx / len) * 0.19F;
        float nxTip = nx * 0.45F;
        float nzTip = nz * 0.45F;

        int segments = 6;
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments;
            float t1 = (i + 1) / (float) segments;
            float x0 = Mth.lerp(t0, ox, ex);
            float y0 = Mth.lerp(t0, oy, ey) + 0.05F + Mth.sin(t0 * (float) Math.PI) * 0.12F;
            float z0 = Mth.lerp(t0, oz, ez);
            float x1 = Mth.lerp(t1, ox, ex);
            float y1 = Mth.lerp(t1, oy, ey) + 0.05F + Mth.sin(t1 * (float) Math.PI) * 0.12F;
            float z1 = Mth.lerp(t1, oz, ez);
            float wx0 = Mth.lerp(t0, nx, nxTip);
            float wz0 = Mth.lerp(t0, nz, nzTip);
            float wx1 = Mth.lerp(t1, nx, nxTip);
            float wz1 = Mth.lerp(t1, nz, nzTip);

            vc.addVertex(pose, x0 - wx0, y0, z0 - wz0).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(0.0F, t0).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            vc.addVertex(pose, x1 - wx1, y1, z1 - wz1).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(0.0F, t1).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            vc.addVertex(pose, x1 + wx1, y1, z1 + wz1).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(1.0F, t1).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            vc.addVertex(pose, x0 + wx0, y0, z0 + wz0).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(1.0F, t0).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    /**
     * Pure culling box resolver guaranteeing wide-area 3D jutsu visuals are never
     * frustum-culled when the player stands inside or looks away from the entity center.
     */
    public static net.minecraft.world.phys.AABB computeCullingBox(int visualType,
                                                                  net.minecraft.world.phys.Vec3 pos,
                                                                  @javax.annotation.Nullable net.minecraft.world.phys.Vec3 originPos,
                                                                  net.minecraft.world.phys.AABB defaultBox) {
        return switch (visualType) {
            case JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES -> new net.minecraft.world.phys.AABB(
                    pos.x - 9.5D, pos.y - 1.0D, pos.z - 9.5D,
                    pos.x + 9.5D, pos.y + 11.0D, pos.z + 9.5D);
            case JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE -> new net.minecraft.world.phys.AABB(
                    pos.x - 10.5D, pos.y - 1.0D, pos.z - 10.5D,
                    pos.x + 10.5D, pos.y + 9.0D, pos.z + 10.5D);
            case JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS -> new net.minecraft.world.phys.AABB(
                    pos.x - 9.0D, pos.y - 1.0D, pos.z - 9.0D,
                    pos.x + 9.0D, pos.y + 5.0D, pos.z + 9.0D);
            case JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE -> new net.minecraft.world.phys.AABB(
                    pos.x - 16.0D, pos.y - 2.0D, pos.z - 16.0D,
                    pos.x + 16.0D, pos.y + 24.0D, pos.z + 16.0D);
            case JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH,
                 JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH -> new net.minecraft.world.phys.AABB(
                    pos.x - 10.0D, pos.y - 1.0D, pos.z - 10.0D,
                    pos.x + 10.0D, pos.y + 4.0D, pos.z + 10.0D);
            case JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE -> new net.minecraft.world.phys.AABB(
                    pos.x - 10.5D, pos.y - 2.0D, pos.z - 10.5D,
                    pos.x + 10.5D, pos.y + 10.0D, pos.z + 10.5D);
            case JutsuVisualEffectEntity.TYPE_SHADOW_SEWING,
                 JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL -> {
                if (originPos != null && originPos.lengthSqr() > 1.0E-4D) {
                    double pad = visualType == JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL ? 3.0D : 2.5D;
                    double minX = Math.min(pos.x, originPos.x) - pad;
                    double minY = Math.min(pos.y, originPos.y) - pad;
                    double minZ = Math.min(pos.z, originPos.z) - pad;
                    double maxX = Math.max(pos.x, originPos.x) + pad;
                    double maxY = Math.max(pos.y, originPos.y) + pad + 2.0D;
                    double maxZ = Math.max(pos.z, originPos.z) + pad;
                    yield new net.minecraft.world.phys.AABB(minX, minY, minZ, maxX, maxY, maxZ);
                }
                yield new net.minecraft.world.phys.AABB(
                        pos.x - 3.0D, pos.y - 1.0D, pos.z - 3.0D,
                        pos.x + 3.0D, pos.y + 4.5D, pos.z + 3.0D);
            }
            default -> defaultBox;
        };
    }

    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(JutsuVisualEffectEntity entity, float partialTick) {
        return computeCullingBox(entity.getVisualType(), entity.position(), entity.getOriginPos(),
                super.getBoundingBoxForCulling(entity, partialTick));
    }

    @Override
    protected int getBlockLightLevel(JutsuVisualEffectEntity entity, BlockPos pos) {
        int type = entity.getVisualType();
        if (type == JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON
                || type == JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE
                || type == JutsuVisualEffectEntity.TYPE_CHIDORI_BURST
                || type == JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR
                || type == JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS
                || type == JutsuVisualEffectEntity.TYPE_ASH_CLOUD
                || type == JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN
                || type == JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER
                || type == JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH
                || type == JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI
                || type == JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH
                || type == JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS
                || type == JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES) {
            return 15;
        }
        return super.getBlockLightLevel(entity, pos);
    }

    private static Identifier getTextureLocation(int type) {
        return switch (type) {
            case JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON -> TEX_KIRIN;
            case JutsuVisualEffectEntity.TYPE_WOOD_PRISON -> TEX_WOOD;
            case JutsuVisualEffectEntity.TYPE_BONE_FOREST -> TEX_BONE;
            case JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE -> TEX_RASENGAN;
            case JutsuVisualEffectEntity.TYPE_CHIDORI_BURST -> TEX_CHIDORI;
            case JutsuVisualEffectEntity.TYPE_WATER_VORTEX -> TEX_WATER;
            case JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE -> TEX_WIND;
            case JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR -> TEX_AMATERASU;
            case JutsuVisualEffectEntity.TYPE_SHADOW_BIND -> TEX_SHADOW;
            case JutsuVisualEffectEntity.TYPE_EARTH_WALL -> TEX_EARTH;
            case JutsuVisualEffectEntity.TYPE_STONE_SPIKES -> TEX_STONE_SPIKES;
            case JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS -> TEX_ADAMANTINE_CHAINS;
            case JutsuVisualEffectEntity.TYPE_ASH_CLOUD -> TEX_ASH_CLOUD;
            case JutsuVisualEffectEntity.TYPE_WATER_WALL -> TEX_WATER_WALL;
            case JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN -> TEX_HAKKE_KAITEN;
            case JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE -> TEX_SHADOW_STRANGLE;
            case JutsuVisualEffectEntity.TYPE_DEEP_FOREST -> TEX_DEEP_FOREST;
            case JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER -> TEX_CHAKRA_TRANSFER;
            case JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH -> TEX_HIRAISHIN_SLASH;
            case JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI -> TEX_SHINRA_TENSEI;
            case JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH -> TEX_SUSANOO_SLASH;
            case JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS -> TEX_BAGUA_64_PALMS;
            case JutsuVisualEffectEntity.TYPE_SHADOW_SEWING -> TEX_SHADOW_SEWING;
            case JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES -> TEX_FOUR_VIOLET_FLAMES;
            case JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE -> TEX_BRACKEN_DANCE;
            case JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE,
                 JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH,
                 JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL -> TEX_CHIBAKU_CORE;
            case JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH,
                 JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE -> TEX_SHINRA_TENSEI;
            default -> TEX_RASENGAN;
        };
    }
}
