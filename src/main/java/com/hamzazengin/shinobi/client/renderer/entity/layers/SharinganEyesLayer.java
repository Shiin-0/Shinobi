package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/**
 * Renders Sharingan, Byakugan, and Sage Mode eyes + pigment on any humanoid shinobi whenever active.
 */
public class SharinganEyesLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {

    private static final Identifier SHARINGAN_DEFAULT_EYES_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/sharingan_1_tomoe.png");
    private static final Identifier BYAKUGAN_EYES_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/byakugan_eyes.png");
    private static final Identifier RINNEGAN_EYES_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/rinnegan_eyes.png");
    private static final Identifier RINNEGAN_FULL_EYE_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/rinnegan_full_eye.png");

    public SharinganEyesLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S state, float yRot, float xRot) {
        if (state == null || state.isInvisible || poseStack == null || submitNodeCollector == null) {
            return;
        }
        ShinobiRenderEvents.NinjaRenderStateData data = state.getRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY);
        if (data == null || (!data.hasRinnegan() && !data.hasSharingan() && !data.hasByakugan() && !data.hasSageMode())) {
            return;
        }

        if (data.hasSageMode()) {
            renderSagePigmentQuad(poseStack, submitNodeCollector, packedLight);
        }

        if (data.hasRinnegan()) {
            renderFullEyeQuads(poseStack, submitNodeCollector, RenderTypes.entityTranslucent(RINNEGAN_FULL_EYE_TEXTURE));
            return;
        }

        Identifier texture;
        if (data.hasSharingan()) {
            texture = data.eyeTexture() != null ? data.eyeTexture() : SHARINGAN_DEFAULT_EYES_TEXTURE;
        } else if (data.hasByakugan()) {
            texture = BYAKUGAN_EYES_TEXTURE;
        } else {
            texture = SageModeHelper.getSageEyeTexture(data.sageModeStage());
        }
        renderIrisQuads(poseStack, submitNodeCollector, RenderTypes.entityTranslucent(texture));
    }

    private void renderSagePigmentQuad(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        M parentModel = this.getParentModel();
        if (parentModel == null || parentModel.head == null) {
            return;
        }
        poseStack.pushPose();
        parentModel.head.translateAndRotate(poseStack);

        submitNodeCollector.submitCustomGeometry(poseStack,
                RenderTypes.entityTranslucent(SageModeHelper.SAGE_PIGMENT_TEXTURE), (pose, consumer) -> {
                    Matrix4f matrix = pose.pose();
                    float z = -4.03F / 16.0F;
                    drawQuad(consumer, matrix, pose,
                            -4.0F / 16.0F, 4.0F / 16.0F,
                            -8.0F / 16.0F, 0.0F,
                            z,
                            0.125F, 0.25F, 0.125F, 0.25F,
                            packedLight);
                });

        poseStack.popPose();
    }

    private void renderFullEyeQuads(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType renderType) {
        M parentModel = this.getParentModel();
        if (parentModel == null || parentModel.head == null || renderType == null) {
            return;
        }
        poseStack.pushPose();
        parentModel.head.translateAndRotate(poseStack);

        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            float z = -4.06F / 16.0F;
            float yTop = -4.0F / 16.0F;
            float yBottom = -3.0F / 16.0F;
            int fullBright = LightCoordsUtil.FULL_BRIGHT;

            // Right Full Eye (Sclera + Iris): X = [-3/16 .. -1/16]
            drawQuad(consumer, matrix, pose, -3.0F / 16.0F, -1.0F / 16.0F, yTop, yBottom, z,
                    0.0F, 1.0F, 0.0F, 1.0F, fullBright);
            // Left Full Eye (Iris + Sclera, mirrored horizontally): X = [+1/16 .. +3/16]
            drawQuad(consumer, matrix, pose, 1.0F / 16.0F, 3.0F / 16.0F, yTop, yBottom, z,
                    1.0F, 0.0F, 0.0F, 1.0F, fullBright);
        });

        poseStack.popPose();
    }

    private void renderIrisQuads(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType renderType) {
        M parentModel = this.getParentModel();
        if (parentModel == null || parentModel.head == null || renderType == null) {
            return;
        }
        poseStack.pushPose();
        parentModel.head.translateAndRotate(poseStack);

        submitNodeCollector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            float z = -4.06F / 16.0F;
            float yTop = -4.0F / 16.0F;
            float yBottom = -3.0F / 16.0F;
            int fullBright = LightCoordsUtil.FULL_BRIGHT;

            // Right Eye Iris: X = [-2/16 .. -1/16]
            drawQuad(consumer, matrix, pose, -2.0F / 16.0F, -1.0F / 16.0F, yTop, yBottom, z,
                    0.0F, 1.0F, 0.0F, 1.0F, fullBright);
            // Left Eye Iris: X = [+1/16 .. +2/16]
            drawQuad(consumer, matrix, pose, 1.0F / 16.0F, 2.0F / 16.0F, yTop, yBottom, z,
                    0.0F, 1.0F, 0.0F, 1.0F, fullBright);
        });

        poseStack.popPose();
    }

    private static void drawQuad(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose,
                                 float x1, float x2, float y1, float y2, float z,
                                 float u1, float u2, float v1, float v2, int light) {
        consumer.addVertex(matrix, x1, y1, z).setColor(255, 255, 255, 255).setUv(u1, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
        consumer.addVertex(matrix, x1, y2, z).setColor(255, 255, 255, 255).setUv(u1, v2)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
        consumer.addVertex(matrix, x2, y2, z).setColor(255, 255, 255, 255).setUv(u2, v2)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
        consumer.addVertex(matrix, x2, y1, z).setColor(255, 255, 255, 255).setUv(u2, v1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }
}
