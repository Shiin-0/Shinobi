package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.*;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer.VisualEffectRenderState;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Sub-renderer handling elemental and nature jutsu visual effects:
 * Kirin, Wood Prison, Rasengan Sphere, Chidori Burst, Water Vortex, Wind Shockwave,
 * Amaterasu Pillar, Earth Wall, Stone Spikes, Ash Cloud, Water Wall, and Deep Forest.
 */
final class ElementalVisualSubRenderer {

    private final KirinDragonModel kirinModel;
    private final WoodPrisonModel woodModel;
    private final RasenganSphereModel rasenganModel;
    private final ChidoriBurstModel chidoriModel;
    private final WaterVortexModel waterModel;
    private final WindShockwaveModel windModel;
    private final AmaterasuFlameModel amaterasuModel;
    private final EarthWallModel earthModel;
    private final StoneSpikesModel stoneSpikesModel;
    private final AshCloudModel ashCloudModel;
    private final WaterWallModel waterWallModel;
    private final DeepForestModel deepForestModel;

    ElementalVisualSubRenderer(EntityRendererProvider.Context ctx) {
        this.kirinModel = new KirinDragonModel(ctx.bakeLayer(ShinobiRenderEvents.KIRIN_DRAGON_LAYER));
        this.woodModel = new WoodPrisonModel(ctx.bakeLayer(ShinobiRenderEvents.WOOD_PRISON_LAYER));
        this.rasenganModel = new RasenganSphereModel(ctx.bakeLayer(ShinobiRenderEvents.RASENGAN_SPHERE_LAYER));
        this.chidoriModel = new ChidoriBurstModel(ctx.bakeLayer(ShinobiRenderEvents.CHIDORI_BURST_LAYER));
        this.waterModel = new WaterVortexModel(ctx.bakeLayer(ShinobiRenderEvents.WATER_VORTEX_LAYER));
        this.windModel = new WindShockwaveModel(ctx.bakeLayer(ShinobiRenderEvents.WIND_SHOCKWAVE_LAYER));
        this.amaterasuModel = new AmaterasuFlameModel(ctx.bakeLayer(ShinobiRenderEvents.AMATERASU_FLAME_LAYER));
        this.earthModel = new EarthWallModel(ctx.bakeLayer(ShinobiRenderEvents.EARTH_WALL_LAYER));
        this.stoneSpikesModel = new StoneSpikesModel(ctx.bakeLayer(ShinobiRenderEvents.STONE_SPIKES_LAYER));
        this.ashCloudModel = new AshCloudModel(ctx.bakeLayer(ShinobiRenderEvents.ASH_CLOUD_LAYER));
        this.waterWallModel = new WaterWallModel(ctx.bakeLayer(ShinobiRenderEvents.WATER_WALL_LAYER));
        this.deepForestModel = new DeepForestModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.DeepForestModel.LAYER_LOCATION));
    }

    void registerHandlers(JutsuEffectSubRenderer[] table) {
        table[JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON] = this::renderKirin;
        table[JutsuVisualEffectEntity.TYPE_WOOD_PRISON] = this::renderWoodPrison;
        table[JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE] = this::renderRasenganSphere;
        table[JutsuVisualEffectEntity.TYPE_CHIDORI_BURST] = this::renderChidoriBurst;
        table[JutsuVisualEffectEntity.TYPE_WATER_VORTEX] = this::renderWaterVortex;
        table[JutsuVisualEffectEntity.TYPE_WIND_SHOCKWAVE] = this::renderWindShockwave;
        table[JutsuVisualEffectEntity.TYPE_AMATERASU_PILLAR] = this::renderAmaterasuPillar;
        table[JutsuVisualEffectEntity.TYPE_EARTH_WALL] = this::renderEarthWall;
        table[JutsuVisualEffectEntity.TYPE_STONE_SPIKES] = this::renderStoneSpikes;
        table[JutsuVisualEffectEntity.TYPE_ASH_CLOUD] = this::renderAshCloud;
        table[JutsuVisualEffectEntity.TYPE_WATER_WALL] = this::renderWaterWall;
        table[JutsuVisualEffectEntity.TYPE_DEEP_FOREST] = this::renderDeepForest;
    }

    private void renderKirin(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                             RenderType renderType, RenderType eyesType, VisualState visualState,
                             float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.65F);
        int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.kirinModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.55F * fadeOut, 0.45F, 0.82F, 1.0F);
        collector.order(1).submitModel(this.kirinModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderWoodPrison(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  RenderType renderType, RenderType eyesType, VisualState visualState,
                                  float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.25F);
        collector.submitModel(this.woodModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
    }

    private void renderRasenganSphere(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                      RenderType renderType, RenderType eyesType, VisualState visualState,
                                      float fadeOut, int fullBright, int solidLight) {
        poseStack.translate(0.0D, 1.0D, 0.0D);
        RenderMathUtil.scaleEntityModel(poseStack, 0.85F + state.progress * 1.35F);
        float alpha = 0.88F * fadeOut;
        collector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                this.rasenganModel.renderProcedural(pose, vc, state.age, fullBright, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha));
        float glowAlpha = 0.50F * fadeOut;
        collector.order(1).submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                this.rasenganModel.renderProcedural(pose, vc, state.age, fullBright, OverlayTexture.NO_OVERLAY, 0.45F, 0.85F, 1.0F, glowAlpha));
    }

    private void renderChidoriBurst(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                    RenderType renderType, RenderType eyesType, VisualState visualState,
                                    float fadeOut, int fullBright, int solidLight) {
        poseStack.translate(0.0D, 1.0D, 0.0D);
        RenderMathUtil.scaleEntityModel(poseStack, 1.45F + Mth.sin(state.age * 0.75F) * 0.22F);
        int color = ColorUtil.argb(0.90F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.chidoriModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.55F * fadeOut, 0.45F, 0.85F, 1.0F);
        collector.order(1).submitModel(this.chidoriModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderWaterVortex(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                   RenderType renderType, RenderType eyesType, VisualState visualState,
                                   float fadeOut, int fullBright, int solidLight) {
        poseStack.translate(0.0D, 0.9D, 0.0D);
        float scale = 1.15F + (state.progress > 0.7F ? (state.progress - 0.7F) * 2.2F : 0.0F);
        RenderMathUtil.scaleEntityModel(poseStack, scale);
        int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.waterModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.40F * fadeOut, 0.25F, 0.72F, 1.0F);
        collector.order(1).submitModel(this.waterModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderWindShockwave(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                     RenderType renderType, RenderType eyesType, VisualState visualState,
                                     float fadeOut, int fullBright, int solidLight) {
        poseStack.translate(0.0D, 1.0D, 0.0D);
        RenderMathUtil.scaleEntityModel(poseStack, 0.85F + state.progress * 1.65F);
        int color = ColorUtil.argb(0.82F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.windModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.38F * fadeOut, 0.75F, 1.0F, 0.92F);
        collector.order(1).submitModel(this.windModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderAmaterasuPillar(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                       RenderType renderType, RenderType eyesType, VisualState visualState,
                                       float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
        int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.amaterasuModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.48F * fadeOut, 0.85F, 0.18F, 0.18F);
        collector.order(1).submitModel(this.amaterasuModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderEarthWall(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                 RenderType renderType, RenderType eyesType, VisualState visualState,
                                 float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.0F);
        collector.submitModel(this.earthModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
    }

    private void renderStoneSpikes(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                   RenderType renderType, RenderType eyesType, VisualState visualState,
                                   float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.18F);
        collector.submitModel(this.stoneSpikesModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
    }

    private void renderAshCloud(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                RenderType renderType, RenderType eyesType, VisualState visualState,
                                float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.40F + state.progress * 0.25F);
        int color = ColorUtil.argb(0.88F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.ashCloudModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.45F * fadeOut, 1.0F, 0.45F, 0.12F);
        collector.order(1).submitModel(this.ashCloudModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderWaterWall(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                 RenderType renderType, RenderType eyesType, VisualState visualState,
                                 float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
        int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.waterWallModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.38F * fadeOut, 0.25F, 0.72F, 1.0F);
        collector.submitModel(this.waterWallModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderDeepForest(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  RenderType renderType, RenderType eyesType, VisualState visualState,
                                  float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.35F);
        collector.submitModel(this.deepForestModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
    }
}
