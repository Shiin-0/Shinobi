package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.*;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer.VisualEffectRenderState;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Sub-renderer handling clan, barrier, seal, and special weapon visual effects:
 * Bone Forest, Shadow Bind, Adamantine Chains, Hakke Kaiten, Shadow Strangle,
 * Chakra Transfer, Hiraishin Slash, Susanoo Slash, Eight Trigrams 64 Palms,
 * Shadow Sewing, Four Violet Flames, and Bracken Dance.
 */
final class ClanAndSealVisualSubRenderer {

    private final BoneForestModel boneModel;
    private final ShadowBindModel shadowModel;
    private final AdamantineChainsModel adamantineChainsModel;
    private final HakkeKaitenModel hakkeKaitenModel;
    private final ShadowStrangleModel shadowStrangleModel;
    private final ChakraTransferModel chakraTransferModel;
    private final HiraishinSlashModel hiraishinSlashModel;
    private final SusanooSlashModel susanooSlashModel;
    private final EightTrigrams64PalmsModel eightTrigrams64PalmsModel;
    private final ShadowSewingModel shadowSewingModel;
    private final FourVioletFlamesModel fourVioletFlamesModel;
    private final BrackenDanceModel brackenDanceModel;

    ClanAndSealVisualSubRenderer(EntityRendererProvider.Context ctx) {
        this.boneModel = new BoneForestModel(ctx.bakeLayer(ShinobiRenderEvents.BONE_FOREST_LAYER));
        this.shadowModel = new ShadowBindModel(ctx.bakeLayer(ShinobiRenderEvents.SHADOW_BIND_LAYER));
        this.adamantineChainsModel = new AdamantineChainsModel(ctx.bakeLayer(ShinobiRenderEvents.ADAMANTINE_CHAINS_LAYER));
        this.hakkeKaitenModel = new HakkeKaitenModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.HakkeKaitenModel.LAYER_LOCATION));
        this.shadowStrangleModel = new ShadowStrangleModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShadowStrangleModel.LAYER_LOCATION));
        this.chakraTransferModel = new ChakraTransferModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ChakraTransferModel.LAYER_LOCATION));
        this.hiraishinSlashModel = new HiraishinSlashModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.HiraishinSlashModel.LAYER_LOCATION));
        this.susanooSlashModel = new SusanooSlashModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.SusanooSlashModel.LAYER_LOCATION));
        this.eightTrigrams64PalmsModel = new EightTrigrams64PalmsModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.EightTrigrams64PalmsModel.LAYER_LOCATION));
        this.shadowSewingModel = new ShadowSewingModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShadowSewingModel.LAYER_LOCATION));
        this.fourVioletFlamesModel = new FourVioletFlamesModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.LAYER_LOCATION));
        this.brackenDanceModel = new BrackenDanceModel(ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.LAYER_LOCATION));
    }

    void registerHandlers(JutsuEffectSubRenderer[] table) {
        table[JutsuVisualEffectEntity.TYPE_BONE_FOREST] = this::renderBoneForest;
        table[JutsuVisualEffectEntity.TYPE_SHADOW_BIND] = this::renderShadowBind;
        table[JutsuVisualEffectEntity.TYPE_ADAMANTINE_CHAINS] = this::renderAdamantineChains;
        table[JutsuVisualEffectEntity.TYPE_HAKKE_KAITEN] = this::renderHakkeKaiten;
        table[JutsuVisualEffectEntity.TYPE_SHADOW_STRANGLE] = this::renderShadowStrangle;
        table[JutsuVisualEffectEntity.TYPE_CHAKRA_TRANSFER] = this::renderChakraTransfer;
        table[JutsuVisualEffectEntity.TYPE_HIRAISHIN_SLASH] = this::renderHiraishinSlash;
        table[JutsuVisualEffectEntity.TYPE_SUSANOO_SLASH] = this::renderSusanooSlash;
        table[JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS] = this::renderEightTrigrams64Palms;
        table[JutsuVisualEffectEntity.TYPE_SHADOW_SEWING] = this::renderShadowSewing;
        table[JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES] = this::renderFourVioletFlames;
        table[JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE] = this::renderBrackenDance;
    }

    private void renderBoneForest(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  RenderType renderType, RenderType eyesType, VisualState visualState,
                                  float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.2F);
        collector.submitModel(this.boneModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
    }

    private void renderShadowBind(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  RenderType renderType, RenderType eyesType, VisualState visualState,
                                  float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.1F);
        int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.shadowModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
    }

    private void renderAdamantineChains(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                        RenderType renderType, RenderType eyesType, VisualState visualState,
                                        float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.25F);
        int color = ColorUtil.argb(0.95F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.adamantineChainsModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.50F * fadeOut, 1.0F, 0.85F, 0.25F);
        collector.order(1).submitModel(this.adamantineChainsModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderHakkeKaiten(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                   RenderType renderType, RenderType eyesType, VisualState visualState,
                                   float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.55F);
        int color = ColorUtil.argb(0.88F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.hakkeKaitenModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.50F * fadeOut, 0.45F, 0.90F, 1.0F);
        collector.submitModel(this.hakkeKaitenModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderShadowStrangle(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                      RenderType renderType, RenderType eyesType, VisualState visualState,
                                      float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.15F);
        int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.shadowStrangleModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
    }

    private void renderChakraTransfer(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                      RenderType renderType, RenderType eyesType, VisualState visualState,
                                      float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.20F);
        int color = ColorUtil.argb(0.90F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.chakraTransferModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.48F * fadeOut, 0.45F, 1.0F, 0.65F);
        collector.submitModel(this.chakraTransferModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderHiraishinSlash(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                      RenderType renderType, RenderType eyesType, VisualState visualState,
                                      float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.35F);
        int color = ColorUtil.argb(0.94F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.hiraishinSlashModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.55F * fadeOut, 1.0F, 0.90F, 0.40F);
        collector.submitModel(this.hiraishinSlashModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderSusanooSlash(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                    RenderType renderType, RenderType eyesType, VisualState visualState,
                                    float fadeOut, int fullBright, int solidLight) {
        RenderMathUtil.scaleEntityModel(poseStack, 1.65F);
        int color = ColorUtil.argb(0.92F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.susanooSlashModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.54F * fadeOut, 0.95F, 0.25F, 0.55F);
        collector.submitModel(this.susanooSlashModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderEightTrigrams64Palms(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                            RenderType renderType, RenderType eyesType, VisualState visualState,
                                            float fadeOut, int fullBright, int solidLight) {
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
        RenderType baguaTranslucent = RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_BAGUA_64_PALMS);
        collector.submitCustomGeometry(poseStack, baguaTranslucent, (pose, vc) ->
                renderFlatGroundDisc(pose, vc, radius, fullBright, OverlayTexture.NO_OVERLAY,
                        0.91F, 1.0F, 1.0F, discAlpha));
        collector.order(1).submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                renderFlatGroundDisc(pose, vc, radius * (1.015F + climax * 0.04F), fullBright, OverlayTexture.NO_OVERLAY,
                        0.37F + climax * 0.45F, 0.91F + climax * 0.09F, 1.0F, glowAlpha));
        poseStack.popPose();

        // Multi-layered 3D counter-rotating rings, core seal, shockwave rings & 8 pillar spokes
        RenderMathUtil.scaleEntityModel(poseStack, 2.60F);
        int ringColor = ColorUtil.argb(Mth.clamp((0.86F + climax * 0.14F) * fadeOut, 0.0F, 1.0F), 0.92F, 1.0F, 1.0F);
        collector.submitModel(this.eightTrigrams64PalmsModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, ringColor, null, state.outlineColor);
        int ringGlow = ColorUtil.argb(Mth.clamp((0.44F + pulse * 0.28F + climax * 0.40F) * fadeOut, 0.0F, 1.0F),
                0.36F + climax * 0.42F, 0.91F, 1.0F);
        collector.order(1).submitModel(this.eightTrigrams64PalmsModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, ringGlow, null, state.outlineColor);
    }

    private void renderShadowSewing(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                    RenderType renderType, RenderType eyesType, VisualState visualState,
                                    float fadeOut, int fullBright, int solidLight) {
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
                RenderType shadowType = RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_SHADOW_SEWING);
                collector.submitCustomGeometry(poseStack, shadowType, (pose, vc) ->
                        renderShadowRibbon(pose, vc, (float) dx, (float) dy, (float) dz, ext,
                                fullBright, OverlayTexture.NO_OVERLAY, ribbonAlpha));
            }
            poseStack.popPose();
        }

        // Multi-faceted 3D piercing shadow spear cluster + lock ring at target (~28% grander silhouette)
        RenderMathUtil.scaleEntityModel(poseStack, 1.60F);
        int coreColor = ColorUtil.argb(0.96F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.shadowSewingModel, visualState, poseStack, renderType, solidLight, OverlayTexture.NO_OVERLAY, coreColor, null, state.outlineColor);
        int indigoRim = ColorUtil.argb(Mth.clamp((0.46F + shatter * 0.44F) * fadeOut, 0.0F, 1.0F),
                0.49F + shatter * 0.25F, 0.30F, 1.0F);
        collector.order(1).submitModel(this.shadowSewingModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, indigoRim, null, state.outlineColor);
    }

    private void renderFourVioletFlames(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                        RenderType renderType, RenderType eyesType, VisualState visualState,
                                        float fadeOut, int fullBright, int solidLight) {
        float deploy = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeDeployFactor(state.progress);
        float shrink = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeCollapseShrink(state.progress);
        float finale = com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel.computeFinaleGlow(state.progress);
        float finaleFade = 1.0F - finale * 0.72F;
        float pulse = 0.5F + 0.5F * Mth.sin(state.age * 0.32F);

        // Crisp ground Uzumaki seal disc at y + 0.04 (z-fighting protected)
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.04D, 0.0D);
        float discAlpha = Mth.clamp((0.36F + pulse * 0.14F + finale * 0.42F) * deploy * finaleFade, 0.0F, 0.92F);
        RenderType sealType = RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_FOUR_VIOLET_FLAMES);
        collector.submitCustomGeometry(poseStack, sealType, (pose, vc) ->
                renderFlatGroundDisc(pose, vc, 8.0F * Math.max(0.1F, deploy * shrink), fullBright, OverlayTexture.NO_OVERLAY,
                        0.78F + finale * 0.22F, 0.49F + finale * 0.34F, 1.0F, discAlpha));
        poseStack.popPose();

        // Ornate 4-pillar violet flame barrier scaled to exact ±8.0m footprint (model corner c=32 -> 4.0x)
        poseStack.scale(shrink, 1.0F, shrink);
        RenderMathUtil.scaleEntityModel(poseStack, 4.0F);
        float wallAlpha = Mth.clamp((0.46F + pulse * 0.12F + finale * 0.36F) * finaleFade, 0.0F, 0.92F);
        int wallColor = ColorUtil.argb(wallAlpha, 0.85F, 0.58F + finale * 0.30F, 1.0F);
        collector.submitModel(this.fourVioletFlamesModel, visualState, poseStack,
                sealType, fullBright, OverlayTexture.NO_OVERLAY, wallColor, null, state.outlineColor);
        int glowColor = ColorUtil.argb(Mth.clamp((0.32F + pulse * 0.16F + finale * 0.50F) * finaleFade, 0.0F, 0.95F),
                0.78F + finale * 0.22F, 0.42F + finale * 0.38F, 1.0F);
        collector.order(1).submitModel(this.fourVioletFlamesModel, visualState, poseStack,
                eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderBrackenDance(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                    RenderType renderType, RenderType eyesType, VisualState visualState,
                                    float fadeOut, int fullBright, int solidLight) {
        float erupt = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.computeEruptionFactor(state.progress);
        float shatter = com.hamzazengin.shinobi.client.model.jutsu.BrackenDanceModel.computeShatterGlow(state.progress);
        float brackenFade = 1.0F - shatter * 0.78F;

        // Ground fracture/marrow ring disc at y + 0.04 (z-fighting protected)
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.04D, 0.0D);
        float discAlpha = Mth.clamp((0.44F + shatter * 0.42F) * erupt * brackenFade, 0.0F, 0.92F);
        RenderType brackenType = RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_BRACKEN_DANCE);
        collector.submitCustomGeometry(poseStack, brackenType, (pose, vc) ->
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
        collector.submitModel(this.brackenDanceModel, visualState, poseStack,
                brackenType, solidLight, OverlayTexture.NO_OVERLAY, boneTint, null, state.outlineColor);
        if (shatter > 0.01F) {
            int flareColor = ColorUtil.argb(Mth.clamp(shatter * 0.65F * brackenFade, 0.0F, 0.85F),
                    0.95F, 0.78F, 0.68F);
            collector.order(1).submitModel(this.brackenDanceModel, visualState, poseStack,
                    eyesType, fullBright, OverlayTexture.NO_OVERLAY, flareColor, null, state.outlineColor);
        }
    }

    private static void renderFlatGroundDisc(PoseStack.Pose pose, VertexConsumer vc,
                                             float radius, int light, int overlay,
                                             float r, float g, float b, float a) {
        vc.addVertex(pose, -radius, 0.0F, -radius).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, -radius, 0.0F, radius).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, radius, 0.0F, radius).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        vc.addVertex(pose, radius, 0.0F, -radius).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static void renderShadowRibbon(PoseStack.Pose pose, VertexConsumer vc,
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
}
