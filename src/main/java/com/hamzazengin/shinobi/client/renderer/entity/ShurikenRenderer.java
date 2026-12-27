package com.hamzazengin.shinobi.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.projectile.ShurikenEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders spinning thrown shuriken projectiles using the 3D {@code SHURIKEN} item model.
 */
public class ShurikenRenderer extends EntityRenderer<ShurikenEntity, ShurikenRenderer.ShurikenRenderState> {

    public static final Identifier RES_ARROW =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/projectiles/kunai.png");

    public static final double VERTICAL_CENTER_OFFSET = 0.175D;

    private final ItemModelResolver itemModelResolver;
    private ItemStack shurikenStack;

    public static class ShurikenRenderState extends EntityRenderState {
        public float yRot;
        public float xRot;
        public int rotOffset;
        public float spinDegrees;
        public final ItemStackRenderState item = new ItemStackRenderState();
    }

    public ShurikenRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public ShurikenRenderState createRenderState() {
        return new ShurikenRenderState();
    }

    @Override
    public void extractRenderState(ShurikenEntity entity, ShurikenRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
        state.rotOffset = entity.getRotOffset();
        float interpTicks = Mth.lerp(partialTicks, entity.getPrevRotateTicks(), entity.getRotateTicks());
        state.spinDegrees = interpTicks * -50.0F;

        if (this.shurikenStack == null) {
            this.shurikenStack = new ItemStack(ShinobiItems.SHURIKEN.get());
        }
        this.itemModelResolver.updateForNonLiving(state.item, this.shurikenStack, ItemDisplayContext.NONE, entity);
    }

    @Override
    public void submit(ShurikenRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        poseStack.pushPose();
        try {
            poseStack.translate(0.0D, VERTICAL_CENTER_OFFSET, 0.0D);
            poseStack.rotateDegrees(Axis.YP, state.yRot - 90.0F);
            poseStack.rotateDegrees(Axis.ZP, state.xRot);
            poseStack.rotateDegrees(Axis.XP, 90.0F + state.rotOffset * 0.6F);
            poseStack.rotateDegrees(Axis.ZP, state.spinDegrees);
            poseStack.scale(0.65F, 0.65F, 0.65F);
            state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        } finally {
            poseStack.popPose();
        }
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
    }
}
