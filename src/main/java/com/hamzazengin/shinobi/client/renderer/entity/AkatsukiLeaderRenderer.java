package com.hamzazengin.shinobi.client.renderer.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.entity.AkatsukiLeaderModel;
import com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renderer for {@link AkatsukiLeaderBossEntity} using {@link AkatsukiLeaderModel} (128x128 texture)
 * and smooth shader-friendly orbiting gravity spheres via {@link SmoothMeshHelper} in Phases 2 and 3.
 */
public class AkatsukiLeaderRenderer extends HumanoidMobRenderer<
        AkatsukiLeaderBossEntity,
        AkatsukiLeaderRenderer.AkatsukiLeaderRenderState,
        AkatsukiLeaderModel> {

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            ShinobiMod.MOD_ID, "textures/entity/akatsuki_leader_boss.png");

    public static class AkatsukiLeaderRenderState extends HumanoidRenderState {
        public int bossPhase = 1;
        public boolean chibakuChanneling = false;
    }

    public AkatsukiLeaderRenderer(EntityRendererProvider.Context context) {
        super(context, new AkatsukiLeaderModel(context.bakeLayer(AkatsukiLeaderModel.LAYER_LOCATION)), 0.65F);
    }

    @Override
    public AkatsukiLeaderRenderState createRenderState() {
        return new AkatsukiLeaderRenderState();
    }

    @Override
    public void extractRenderState(AkatsukiLeaderBossEntity entity, AkatsukiLeaderRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (entity != null && state != null) {
            state.bossPhase = entity.getPhase();
            state.chibakuChanneling = entity.isChibakuChanneling();
        }
    }

    @Override
    public void submit(AkatsukiLeaderRenderState state, PoseStack poseStack,
                       SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        if (state.bossPhase < 2) {
            return;
        }
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float nearFade = SmoothMeshHelper.computeNearCameraAlpha(camDist);
        if (nearFade <= 0.01F) {
            return;
        }
        float spinSpeed = state.bossPhase >= 3 ? 0.12F : 0.06F;
        float bob = Mth.sin(state.ageInTicks * 0.09F) * 0.08F;
        float orbitRadius = 0.88F;
        int light = 0xF000F0;

        poseStack.pushPose();
        try {
            poseStack.translate(0.0D, 1.38D + bob, 0.36D);
            for (int i = 0; i < 6; i++) {
                float angle = state.ageInTicks * spinSpeed + (float) (i * (Math.PI * 2.0D / 6.0D));
                float ox = Mth.cos(angle) * orbitRadius;
                float oy = Mth.sin(angle) * orbitRadius * 0.82F;
                float oz = Mth.sin(angle * 2.0F) * 0.12F;
                poseStack.pushPose();
                poseStack.translate(ox, oy, oz);
                submitNodeCollector.submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucent(TEXTURE), (pose, vc) -> {
                            // Dark obsidian-black smooth core
                            SmoothMeshHelper.renderSphere(pose, vc, 0.105F, 14, 10,
                                    light, 0.07F, 0.05F, 0.10F, 0.96F * nearFade);
                            // Thin translucent violet-crimson outer aura
                            SmoothMeshHelper.renderSphere(pose, vc, 0.145F, 14, 10,
                                    light, 0.56F, 0.16F, 0.36F, 0.34F * nearFade);
                        });
                poseStack.popPose();
            }
        } finally {
            poseStack.popPose();
        }
    }

    @Override
    public Identifier getTextureLocation(AkatsukiLeaderRenderState state) {
        return TEXTURE;
    }
}
