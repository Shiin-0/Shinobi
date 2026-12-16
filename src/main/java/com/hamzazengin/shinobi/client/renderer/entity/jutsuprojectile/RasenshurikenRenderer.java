package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.client.model.jutsu.RasenganSphereModel;
import com.hamzazengin.shinobi.entity.jutsuprojectile.RasenshurikenEntity;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public class RasenshurikenRenderer extends EntityRenderer<RasenshurikenEntity, RasenshurikenRenderer.RasenshurikenRenderState> {

    public static final Identifier RASENSHURIKEN_TEX =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/projectiles/rasenshuriken_obj.png");
    public static final Identifier RASENSHURIKEN_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/rasenshuriken.obj");
    public static final Identifier RASENSHURIKEN_RING_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/rasenshuriken_ring.obj");

    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(RASENSHURIKEN_TEX);
    private static final RenderType EYES_RENDER_TYPE = RenderTypes.eyes(RASENSHURIKEN_TEX);
    private static final float BASE_SCALE = 1.45F;

    public static class RasenshurikenRenderState extends EntityRenderState {
        public float age;
        public float scale = BASE_SCALE;
    }

    public RasenshurikenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public RasenshurikenRenderState createRenderState() {
        return new RasenshurikenRenderState();
    }

    @Override
    public void extractRenderState(RasenshurikenEntity entity, RasenshurikenRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.age = entity.time + partialTicks;
        state.scale = entity.isImpacted()
                ? BASE_SCALE + (entity.getVortexTicks() + partialTicks) * 0.14F
                : BASE_SCALE;
    }

    @Override
    public void submit(RasenshurikenRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        JutsuObjMesh shurikenMesh = JutsuObjMesh.getOrLoad(RASENSHURIKEN_OBJ);
        JutsuObjMesh ringMesh = JutsuObjMesh.getOrLoad(RASENSHURIKEN_RING_OBJ);

        poseStack.pushPose();
        try {
            poseStack.translate(0.0D, 0.35D, 0.0D);
            poseStack.scale(state.scale, state.scale, state.scale);

            // Smooth procedural glowing Rasengan sphere core at the shuriken center
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) ->
                    RasenganSphereModel.renderSmoothSphere(
                            pose, consumer, 0.28F, 18, 28, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.75F, 0.96F, 1.0F, 0.85F
                    )
            );
            submitNodeCollector.order(1).submitCustomGeometry(poseStack, EYES_RENDER_TYPE, (pose, consumer) ->
                    RasenganSphereModel.renderSmoothSphere(
                            pose, consumer, 0.30F, 18, 28, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.55F, 0.92F, 1.0F, 0.60F
                    )
            );

            // Spinning shuriken blades (translucent body + additive eyes glow)
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, state.age * 38.0F);
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) ->
                    shurikenMesh.render(
                            pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.88F, 0.97F, 1.0F, 0.90F
                    )
            );
            submitNodeCollector.order(1).submitCustomGeometry(poseStack, EYES_RENDER_TYPE, (pose, consumer) ->
                    shurikenMesh.render(
                            pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.55F, 0.92F, 1.0F, 0.60F
                    )
            );
            poseStack.popPose();

            // Counter-rotating wind chakra ring with additive eyes glow
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, -state.age * 24.0F);
            submitNodeCollector.order(1).submitCustomGeometry(poseStack, EYES_RENDER_TYPE, (pose, consumer) ->
                    ringMesh.render(
                            pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.60F, 0.94F, 1.0F, 0.72F
                    )
            );
            poseStack.popPose();
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }

    @Override
    protected int getBlockLightLevel(RasenshurikenEntity entity, BlockPos pos) {
        return 15;
    }
}
