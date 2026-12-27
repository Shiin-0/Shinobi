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

    public static class VisualEffectRenderState extends EntityRenderState {
        public int visualType;
        public float effectYaw;
        public float age;
        public float progress;
        public float visualScale = 1.0F;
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
            }
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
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
                || type == JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH) {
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
            default -> TEX_RASENGAN;
        };
    }
}
