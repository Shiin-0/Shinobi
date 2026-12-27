package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.entity.SusanooRibcageModel;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.resources.Identifier;

public class SusanooRibcageLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {

    private static final Identifier SUSANOO_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/susanoo_ribcage.png");
    private final SusanooRibcageModel ribcageModel;

    public SusanooRibcageLayer(RenderLayerParent<S, M> parent, EntityModelSet modelSet) {
        super(parent);
        this.ribcageModel = new SusanooRibcageModel(modelSet.bakeLayer(ShinobiRenderEvents.SUSANOO_RIBCAGE_LAYER));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S state, float yRot, float xRot) {
        if (state == null || state.isInvisible || poseStack == null || submitNodeCollector == null || this.ribcageModel == null) {
            return;
        }
        ShinobiRenderEvents.NinjaRenderStateData data = state.getRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY);
        if (data == null || !data.hasSusanooRibcage() || data.hasArmoredSusanoo()) {
            return;
        }

        poseStack.pushPose();
        // Imposing +18% scale to give Susanoo a majestic presence enveloping the entity
        poseStack.translate(0.0D, -0.06D, 0.0D);
        RenderMathUtil.scaleUniform(poseStack, 1.18F);

        this.ribcageModel.setFirstPersonView(false);
        int tintColor = ColorUtil.argb(0.55F, 1.0F, 0.55F, 0.25F);
        submitNodeCollector.submitModel(
                this.ribcageModel,
                state,
                poseStack,
                RenderTypes.entityTranslucent(SUSANOO_TEXTURE),
                RenderMathUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                tintColor,
                null,
                state.outlineColor
        );
        poseStack.popPose();
    }
}
