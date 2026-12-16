package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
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
import net.minecraft.util.Mth;

/**
 * Renders Great Fireball and Phoenix Flower mini fireball entities using {@code fireball_core.obj}
 * at full brightness with a counter-rotating 1.18x emissive halo layer.
 */
public class FireballJutsuRenderer extends EntityRenderer<FireballJutsuEntity, FireballJutsuRenderer.FireballRenderState> {

    public static final Identifier FIREBALL_TEX =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/projectiles/fireball_obj.png");
    private static final Identifier FIREBALL_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/fireball_core.obj");
    public static final Identifier FIREBALL_LOD_OBJ =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "models/entity/jutsu/fireball_lod.obj");

    private static final RenderType CORE_RENDER_TYPE = RenderTypes.entityTranslucent(FIREBALL_TEX);
    private static final RenderType HALO_RENDER_TYPE = RenderTypes.eyes(FIREBALL_TEX);

    private static final float STANDARD_BASE_SCALE = 2.55F;
    private static final float MINI_BASE_SCALE = 0.72F;
    private static final float BASE_ALPHA = 0.94F;
    private static final float MIN_IMPACT_ALPHA = 0.15F;

    public static class FireballRenderState extends EntityRenderState {
        public float scale = STANDARD_BASE_SCALE;
        public float alpha = BASE_ALPHA;
        public boolean isMini;
        public boolean impacted;
    }

    public FireballJutsuRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public FireballRenderState createRenderState() {
        return new FireballRenderState();
    }

    @Override
    protected int getBlockLightLevel(FireballJutsuEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public void extractRenderState(FireballJutsuEntity entity, FireballRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        boolean mini = entity.isPhoenixMini();
        state.isMini = mini;
        state.impacted = entity.isImpacted();

        float baseScale = mini ? MINI_BASE_SCALE : STANDARD_BASE_SCALE;
        float growthProgress = Mth.clamp((entity.time + partialTicks) / FireballJutsuEntity.GROW_TIME, 0.0F, 1.0F);
        float scale = baseScale * (FireballJutsuEntity.INITIAL_SCALE + FireballJutsuEntity.GROW_SCALE * growthProgress);
        float alpha = BASE_ALPHA;

        if (state.impacted) {
            float impactAge = Math.max(0.0F, entity.getImpactTicks() + partialTicks);
            float impactProgress = Mth.clamp(impactAge / 10.0F, 0.0F, 1.0F);
            scale *= (1.0F + impactProgress * 0.75F);
            alpha = Math.max(MIN_IMPACT_ALPHA, Mth.lerp(impactProgress, BASE_ALPHA, MIN_IMPACT_ALPHA));
        }

        state.scale = scale;
        state.alpha = alpha;
    }

    @Override
    public void submit(FireballRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        JutsuObjMesh lodMesh = JutsuObjMesh.getOrLoad(FIREBALL_LOD_OBJ);
        JutsuObjMesh bodyMesh = state.isMini ? lodMesh : JutsuObjMesh.getOrLoad(FIREBALL_OBJ);
        float age = state.ageInTicks;
        float scale = state.scale;
        float alpha = state.alpha;
        float pulse = 1.0F + 0.055F * Mth.sin(age * 0.65F);
        float inversePulse = 1.0F - 0.045F * Mth.sin(age * 0.65F);

        poseStack.pushPose();
        try {
            poseStack.translate(0.0D, scale * 0.44D, 0.0D);

            // 1. White-hot inner plasma core (LOD mesh)
            poseStack.pushPose();
            float innerScale = scale * 0.72F * inversePulse;
            poseStack.scale(innerScale, innerScale, innerScale);
            poseStack.rotateDegrees(Axis.YP, age * 19.0F);
            poseStack.rotateDegrees(Axis.XP, -age * 13.0F);
            float innerAlpha = Math.max(0.18F, alpha * 0.85F);
            submitNodeCollector.submitCustomGeometry(poseStack, HALO_RENDER_TYPE, (pose, consumer) ->
                    lodMesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            1.0F, 0.94F, 0.68F, innerAlpha));
            poseStack.popPose();

            // 2. Main organic fireball sphere
            poseStack.pushPose();
            float bodyScale = scale * pulse;
            poseStack.scale(bodyScale, bodyScale, bodyScale);
            poseStack.rotateDegrees(Axis.YP, age * 11.0F);
            poseStack.rotateDegrees(Axis.XP, age * 7.0F);
            submitNodeCollector.submitCustomGeometry(poseStack, CORE_RENDER_TYPE, (pose, consumer) ->
                    bodyMesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            1.0F, 0.96F, 0.88F, alpha));
            poseStack.popPose();

            // 3. Counter-rotating orange-red emissive flame shell (LOD mesh)
            poseStack.pushPose();
            float shellScale = scale * 1.16F * pulse;
            poseStack.scale(shellScale, shellScale, shellScale);
            poseStack.rotateDegrees(Axis.YP, -age * 15.5F);
            poseStack.rotateDegrees(Axis.ZP, age * 9.5F);
            float shellAlpha = Math.max(0.12F, alpha * 0.56F);
            submitNodeCollector.submitCustomGeometry(poseStack, HALO_RENDER_TYPE, (pose, consumer) ->
                    lodMesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            1.0F, 0.52F, 0.12F, shellAlpha));
            poseStack.popPose();

            // 4. Outer swirling crimson flame corona (impact expansion, LOD mesh)
            if (state.impacted) {
                poseStack.pushPose();
                float coronaScale = scale * 1.34F * inversePulse;
                poseStack.scale(coronaScale, coronaScale, coronaScale);
                poseStack.rotateDegrees(Axis.YP, age * 8.5F);
                poseStack.rotateDegrees(Axis.XP, -age * 11.5F);
                poseStack.rotateDegrees(Axis.ZP, -age * 6.0F);
                float coronaAlpha = Math.max(0.08F, alpha * 0.28F);
                submitNodeCollector.submitCustomGeometry(poseStack, HALO_RENDER_TYPE, (pose, consumer) ->
                        lodMesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                                0.96F, 0.24F, 0.05F, coronaAlpha));
                poseStack.popPose();
            }
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }
}
