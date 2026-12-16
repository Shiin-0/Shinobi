package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.RasenganSphereModel;
import com.hamzazengin.shinobi.entity.jutsuprojectile.EarthBulletEntity;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class EarthBulletRenderer extends EntityRenderer<EarthBulletEntity, EarthBulletRenderer.EarthBulletRenderState> {

    public static final Identifier EARTH_BULLET_TEX =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/projectiles/earth_bullet_obj.png");
    public static final Identifier EARTH_BULLET_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/earth_bullet.obj");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(EARTH_BULLET_TEX);

    public static class EarthBulletRenderState extends EntityRenderState {
        public float yRot;
        public float xRot;
        public float age;
        public float progress;
        public boolean molten;
    }

    public EarthBulletRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public EarthBulletRenderState createRenderState() {
        return new EarthBulletRenderState();
    }

    @Override
    public void extractRenderState(EarthBulletEntity entity, EarthBulletRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, (float) entity.getMaxLife());
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.age = age;
        state.progress = Mth.clamp(age / maxLife, 0.0F, 1.0F);
        state.molten = entity.isMolten();
    }

    @Override
    public void submit(EarthBulletRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        float fadeOut = RenderMathUtil.fadeOut(state.progress, 0.85F);
        int solidLight = RenderMathUtil.clampMinLight(state.lightCoords, RenderMathUtil.MIN_AMBIENT_LIGHT);
        JutsuObjMesh mesh = JutsuObjMesh.getOrLoad(EARTH_BULLET_OBJ);

        poseStack.pushPose();
        try {
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            poseStack.rotateDegrees(Axis.XP, state.xRot);
            poseStack.translate(0.0D, 0.25D, 0.0D);

            // Smooth flight tumble rotation
            poseStack.rotateDegrees(Axis.ZP, state.age * 14.0F);
            poseStack.rotateDegrees(Axis.XP, state.age * 11.0F);

            final boolean molten = state.molten;
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) ->
                    mesh.render(
                            pose, consumer,
                            molten ? RenderMathUtil.FULL_BRIGHT : solidLight,
                            OverlayTexture.NO_OVERLAY,
                            molten ? 1.0F : 0.95F,
                            molten ? 0.62F : 0.92F,
                            molten ? 0.35F : 0.88F,
                            fadeOut
                    )
            );

            if (molten) {
                submitNodeCollector.submitCustomGeometry(
                        poseStack,
                        RenderTypes.entityTranslucentCull(JutsuVisualEffectRenderer.TEX_AMATERASU),
                        (pose, consumer) ->
                                RasenganSphereModel.renderSmoothSphere(
                                        pose, consumer, 0.56F, 10, 14,
                                        RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                                        1.0F, 0.38F, 0.08F, 0.55F * fadeOut
                                )
                );
                submitNodeCollector.order(1).submitCustomGeometry(
                        poseStack,
                        RenderTypes.eyes(JutsuVisualEffectRenderer.TEX_AMATERASU),
                        (pose, consumer) ->
                                RasenganSphereModel.renderSmoothSphere(
                                        pose, consumer, 0.57F, 10, 14,
                                        RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                                        1.0F, 0.45F, 0.12F, 0.50F * fadeOut
                                )
                );
            }
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }
}
