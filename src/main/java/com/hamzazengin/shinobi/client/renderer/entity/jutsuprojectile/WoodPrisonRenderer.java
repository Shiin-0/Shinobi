package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WoodPrisonEntity;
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

public class WoodPrisonRenderer extends EntityRenderer<WoodPrisonEntity, WoodPrisonRenderer.WoodPrisonRenderState> {

    public static final Identifier WOOD_PRISON_TEX =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/projectiles/wood_prison_obj.png");
    public static final Identifier WOOD_PRISON_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/wood_prison.obj");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(WOOD_PRISON_TEX);
    private static final float BASE_SCALE = 1.35F;

    public static class WoodPrisonRenderState extends EntityRenderState {
        public float cageYaw;
        public float age;
        public float progress;
    }

    public WoodPrisonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public WoodPrisonRenderState createRenderState() {
        return new WoodPrisonRenderState();
    }

    @Override
    public void extractRenderState(WoodPrisonEntity entity, WoodPrisonRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, (float) entity.getMaxLife());
        state.cageYaw = entity.getCageYaw();
        state.age = age;
        state.progress = Mth.clamp(age / maxLife, 0.0F, 1.0F);
    }

    @Override
    public void submit(WoodPrisonRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        int solidLight = com.hamzazengin.shinobi.client.util.RenderMathUtil.clampMinLight(
                state.lightCoords, com.hamzazengin.shinobi.client.util.RenderMathUtil.MIN_AMBIENT_LIGHT);
        JutsuObjMesh mesh = JutsuObjMesh.getOrLoad(WOOD_PRISON_OBJ);

        // Smooth rising-from-ground emergence over the first 8 ticks (0.2 -> 1.0 Y scale)
        float emergeT = Mth.clamp(state.age / 8.0F, 0.0F, 1.0F);
        float smoothEmerge = emergeT * emergeT * (3.0F - 2.0F * emergeT);
        float riseY = Mth.lerp(smoothEmerge, 0.2F, 1.0F);

        poseStack.pushPose();
        try {
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.cageYaw);
            poseStack.scale(BASE_SCALE, BASE_SCALE * riseY, BASE_SCALE);
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) ->
                    mesh.render(pose, consumer, solidLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F)
            );
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }
}
