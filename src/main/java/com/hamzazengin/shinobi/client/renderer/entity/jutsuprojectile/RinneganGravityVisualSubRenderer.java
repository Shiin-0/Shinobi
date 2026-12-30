package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.RasenganSphereModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.ShinraTenseiModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.VisualState;
import com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer.VisualEffectRenderState;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Sub-renderer handling Rinnegan gravity effects and boss telegraphs:
 * Shinra Tensei, Boss Shinra Telegraph, Boss Bansho Telegraph,
 * Shinra Smooth Wave, and Bansho Smooth Pull.
 */
final class RinneganGravityVisualSubRenderer {

    private final ShinraTenseiModel shinraTenseiModel;

    RinneganGravityVisualSubRenderer(EntityRendererProvider.Context ctx) {
        this.shinraTenseiModel = new ShinraTenseiModel(
                ctx.bakeLayer(com.hamzazengin.shinobi.client.model.jutsu.ShinraTenseiModel.LAYER_LOCATION));
    }

    void registerHandlers(JutsuEffectSubRenderer[] table) {
        table[JutsuVisualEffectEntity.TYPE_SHINRA_TENSEI] = this::renderShinraTensei;
        table[JutsuVisualEffectEntity.TYPE_BOSS_SHINRA_TELEGRAPH] = this::renderBossShinraTelegraph;
        table[JutsuVisualEffectEntity.TYPE_BOSS_BANSHO_TELEGRAPH] = this::renderBossBanshoTelegraph;
        table[JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE] = this::renderShinraSmoothWave;
        table[JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL] = this::renderBanshoSmoothPull;
    }

    private void renderShinraTensei(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                    RenderType renderType, RenderType eyesType, VisualState visualState,
                                    float fadeOut, int fullBright, int solidLight) {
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
        collector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                RasenganSphereModel.renderSmoothSphere(
                        pose, vc, innerRadius, 16, 24, fullBright, OverlayTexture.NO_OVERLAY,
                        0.94F, 0.96F, 1.0F, innerAlpha));
        collector.submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                RasenganSphereModel.renderSmoothSphere(
                        pose, vc, innerRadius, 16, 24, fullBright, OverlayTexture.NO_OVERLAY,
                        0.88F, 0.90F, 1.0F, innerGlowAlpha));
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, -state.age * 5.5F);
        poseStack.rotateDegrees(Axis.ZP, 12.0F);
        collector.submitCustomGeometry(poseStack, renderType, (pose, vc) ->
                RasenganSphereModel.renderSmoothSphere(
                        pose, vc, outerRadius, 20, 28, fullBright, OverlayTexture.NO_OVERLAY,
                        0.82F, 0.74F, 1.0F, outerAlpha));
        collector.submitCustomGeometry(poseStack, eyesType, (pose, vc) ->
                RasenganSphereModel.renderSmoothSphere(
                        pose, vc, outerRadius, 20, 28, fullBright, OverlayTexture.NO_OVERLAY,
                        0.72F, 0.58F, 1.0F, outerGlowAlpha));
        poseStack.popPose();

        poseStack.popPose();

        // Ground shockwaves + tilted gravity refraction rings
        RenderMathUtil.scaleEntityModel(poseStack, 1.55F * masterScale);
        int color = ColorUtil.argb(0.86F * fadeOut, 1.0F, 1.0F, 1.0F);
        collector.submitModel(this.shinraTenseiModel, visualState, poseStack, renderType, fullBright, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
        int glowColor = ColorUtil.argb(0.56F * fadeOut, 0.76F, 0.64F, 1.0F);
        collector.submitModel(this.shinraTenseiModel, visualState, poseStack, eyesType, fullBright, OverlayTexture.NO_OVERLAY, glowColor, null, state.outlineColor);
    }

    private void renderBossShinraTelegraph(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                           RenderType renderType, RenderType eyesType, VisualState visualState,
                                           float fadeOut, int fullBright, int solidLight) {
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float nearFade = SmoothMeshHelper.computeNearCameraAlpha(camDist);
        float alpha = Mth.clamp(0.45F + state.progress * 0.40F, 0.0F, 0.85F) * nearFade;
        if (alpha > 0.01F) {
            poseStack.translate(0.0D, 0.08D, 0.0D);
            float radius = 8.5F * Math.max(0.25F, state.progress);
            collector.submitCustomGeometry(poseStack,
                    RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_SHINRA_TENSEI), (pose, vc) ->
                            SmoothMeshHelper.renderTorusRing(
                                    pose, vc, radius, 0.14F, 36, 8, fullBright,
                                    0.95F, 0.32F, 0.32F, alpha));
        }
    }

    private void renderBossBanshoTelegraph(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                           RenderType renderType, RenderType eyesType, VisualState visualState,
                                           float fadeOut, int fullBright, int solidLight) {
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float nearFade = SmoothMeshHelper.computeNearCameraAlpha(camDist);
        float alpha = Mth.clamp(0.45F + state.progress * 0.40F, 0.0F, 0.85F) * nearFade;
        if (alpha > 0.01F) {
            poseStack.translate(0.0D, 0.08D, 0.0D);
            float radius = 4.5F * Math.max(0.35F, 1.0F - state.progress * 0.65F);
            collector.submitCustomGeometry(poseStack,
                    RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_CHIBAKU_CORE), (pose, vc) ->
                            SmoothMeshHelper.renderTorusRing(
                                    pose, vc, radius, 0.12F, 32, 8, fullBright,
                                    0.68F, 0.24F, 0.92F, alpha));
        }
    }

    private void renderShinraSmoothWave(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                        RenderType renderType, RenderType eyesType, VisualState visualState,
                                        float fadeOut, int fullBright, int solidLight) {
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float nearFade = SmoothMeshHelper.computeNearCameraAlpha(camDist);
        float easeOut = 1.0F - (1.0F - state.progress) * (1.0F - state.progress);
        float fadeEnd = state.progress > 0.72F ? (1.0F - state.progress) / 0.28F : 1.0F;
        float alpha = Mth.clamp(fadeEnd, 0.0F, 1.0F) * nearFade;
        if (alpha > 0.01F) {
            float maxR = Math.max(4.0F, state.visualScale > 0.5F ? state.visualScale : 7.5F);
            float radius = maxR * (0.18F + 0.82F * easeOut);
            // Fast ultra-translucent air dome during first ~7 ticks (progress <= 0.55F)
            float domeFade = state.progress <= 0.55F ? (1.0F - (state.progress / 0.55F)) : 0.0F;
            poseStack.translate(0.0D, 1.0D, 0.0D);
            collector.submitCustomGeometry(poseStack,
                    RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_SHINRA_TENSEI), (pose, vc) -> {
                        if (domeFade > 0.01F) {
                            SmoothMeshHelper.renderSphere(
                                    pose, vc, radius, 20, 12, fullBright,
                                    0.90F, 0.93F, 1.0F, 0.18F * domeFade * nearFade);
                        }
                        SmoothMeshHelper.renderTorusRing(
                                pose, vc, radius, 0.14F, 40, 8, fullBright,
                                0.94F, 0.94F, 1.0F, 0.72F * alpha);
                    });
        }
    }

    private void renderBanshoSmoothPull(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                        RenderType renderType, RenderType eyesType, VisualState visualState,
                                        float fadeOut, int fullBright, int solidLight) {
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float nearFade = SmoothMeshHelper.computeNearCameraAlpha(camDist);
        float fadeEnd = state.progress > 0.80F ? (1.0F - state.progress) / 0.20F : 1.0F;
        float alpha = Mth.clamp(fadeEnd, 0.0F, 1.0F) * nearFade;
        if (alpha > 0.01F) {
            // Undo entity yaw so dxOrigin/dyOrigin/dzOrigin align strictly with world target->caster axis
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -(180.0F - state.effectYaw));
            double ax = state.hasOriginOffset ? state.dxOrigin : 0.0D;
            double ay = state.hasOriginOffset ? state.dyOrigin : 0.0D;
            double az = state.hasOriginOffset ? state.dzOrigin : 1.0D;
            Quaternionf axisRot = JutsuVisualEffectRenderer.computePullAxisRotation(ax, ay, az);
            RenderType coreType = RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_CHIBAKU_CORE);
            Matrix4f rotMatrix = new Matrix4f().rotation(axisRot);
            for (int ring = 0; ring < 4; ring++) {
                float t = Mth.clamp((state.progress - ring * 0.12F) / 0.64F, 0.0F, 1.0F);
                if (t <= 0.0F || t >= 1.0F) {
                    continue;
                }
                float rx = (float) (ax * t);
                float ry = (float) (ay * t);
                float rz = (float) (az * t);
                float ringR = Mth.lerp(t, 1.35F, 0.32F);
                float ringAlpha = alpha * (1.0F - t * 0.30F) * 0.52F;
                poseStack.pushPose();
                poseStack.translate(rx, ry, rz);
                poseStack.mulPose(rotMatrix);
                collector.submitCustomGeometry(poseStack, coreType, (pose, vc) ->
                        SmoothMeshHelper.renderTorusRing(
                                pose, vc, ringR, 0.045F, 32, 8, fullBright,
                                0.48F, 0.16F, 0.78F, ringAlpha));
                poseStack.popPose();
            }
            poseStack.popPose();
        }
    }
}
