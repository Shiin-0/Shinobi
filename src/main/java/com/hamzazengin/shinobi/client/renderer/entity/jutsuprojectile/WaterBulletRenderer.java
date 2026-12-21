package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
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
import net.minecraft.world.phys.Vec3;

public class WaterBulletRenderer extends EntityRenderer<WaterBulletEntity, WaterBulletRenderer.WaterBulletRenderState> {

    private static final Identifier WATER_BULLET_OBJ = Identifier.fromNamespaceAndPath("shinobi", "models/entity/jutsu/water_bullet.obj");
    private static final Identifier WATER_BULLET_TEX = Identifier.fromNamespaceAndPath("shinobi", "textures/entity/jutsu/projectiles/water_bullet_obj.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(WATER_BULLET_TEX);
    private static final RenderType EYES_RENDER_TYPE = RenderTypes.eyes(WATER_BULLET_TEX);

    public static final float STANDARD_BASE_SCALE = 2.55F;

    public static class WaterBulletRenderState extends EntityRenderState {
        public float yRot;
        public float xRot;
        public float age;
        public float progress;
        public float scale = STANDARD_BASE_SCALE * WaterBulletEntity.INITIAL_SCALE;
        public boolean isDragon;
    }

    public WaterBulletRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public WaterBulletRenderState createRenderState() {
        return new WaterBulletRenderState();
    }

    @Override
    public void extractRenderState(WaterBulletEntity entity, WaterBulletRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, (float) entity.getMaxLife());
        Vec3 motion = entity.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) {
            float targetYaw = WaterBulletEntity.computeYawFromMotion(motion);
            float targetPitch = WaterBulletEntity.computePitchFromMotion(motion);
            if (entity.hasMotionRot()) {
                state.yRot = Mth.rotLerp(partialTicks, entity.getPrevMotionYaw(), targetYaw);
                state.xRot = Mth.lerp(partialTicks, entity.getPrevMotionPitch(), targetPitch);
            } else {
                state.yRot = targetYaw;
                state.xRot = targetPitch;
            }
        } else {
            state.yRot = entity.getYRot(partialTicks);
            state.xRot = entity.getXRot(partialTicks);
        }
        state.age = age;
        state.progress = Mth.clamp(age / maxLife, 0.0F, 1.0F);
        state.isDragon = entity.isDragon();
        float dragonMult = state.isDragon ? WaterBulletEntity.DRAGON_SIZE_MULT : 1.0F;
        state.scale = STANDARD_BASE_SCALE * dragonMult * WaterBulletEntity.computeGrowthScale(age);
    }

    @Override
    public void submit(WaterBulletRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        JutsuObjMesh mesh = JutsuObjMesh.getOrLoad(WATER_BULLET_OBJ);
        float fadeOut = RenderMathUtil.fadeOut(state.progress, 0.82F);
        float age = state.age;
        float scale = state.scale;
        float pulse = 1.0F + 0.05F * Mth.sin(age * 0.55F);

        poseStack.pushPose();
        try {
            poseStack.translate(0.0D, scale * 0.44D, 0.0D);
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            poseStack.rotateDegrees(Axis.XP, state.xRot);

            // 1. Dense swirling inner water core
            poseStack.pushPose();
            float coreScale = scale * 0.72F * (1.0F - 0.04F * Mth.sin(age * 0.55F));
            poseStack.scale(coreScale, coreScale, coreScale);
            poseStack.rotateDegrees(Axis.ZP, age * 16.0F);
            submitNodeCollector.submitCustomGeometry(poseStack, EYES_RENDER_TYPE, (pose, consumer) ->
                    mesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.35F, 0.82F, 1.0F, 0.52F * fadeOut)
            );
            poseStack.popPose();

            // 2. Main heavy water mass (Fireball-matched scale)
            poseStack.pushPose();
            float bodyScale = scale * pulse;
            poseStack.scale(bodyScale, bodyScale, bodyScale);
            poseStack.rotateDegrees(Axis.ZP, -age * 10.5F);
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) ->
                    mesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.92F, 0.98F, 1.0F, 0.92F * fadeOut)
            );
            poseStack.popPose();

            // 3. Counter-rotating translucent foam/mist shell (1.16x)
            poseStack.pushPose();
            float shellScale = scale * 1.16F * pulse;
            poseStack.scale(shellScale, shellScale, shellScale);
            poseStack.rotateDegrees(Axis.ZP, age * 13.5F);
            poseStack.rotateDegrees(Axis.XP, age * 6.0F);
            submitNodeCollector.submitCustomGeometry(poseStack, EYES_RENDER_TYPE, (pose, consumer) ->
                    mesh.render(pose, consumer, RenderMathUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            0.55F, 0.90F, 1.0F, 0.34F * fadeOut)
            );
            poseStack.popPose();
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }
}
