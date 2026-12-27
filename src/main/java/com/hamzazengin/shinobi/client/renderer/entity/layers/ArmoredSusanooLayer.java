package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/**
 * Renders the towering 3D Samurai Armored Susanoo avatar enveloping the shinobi at 1.45F scale.
 */
public class ArmoredSusanooLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {

    public static final Identifier ARMORED_SUSANOO_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/armored_susanoo.png");

    private final ArmoredSusanooModel susanooModel;

    public ArmoredSusanooLayer(RenderLayerParent<S, M> parent, EntityModelSet modelSet) {
        super(parent);
        this.susanooModel = new ArmoredSusanooModel(modelSet.bakeLayer(ArmoredSusanooModel.LAYER_LOCATION));
    }

    public static boolean shouldRender(@Nullable HumanoidRenderState state) {
        if (state == null || state.isInvisible) {
            return false;
        }
        ShinobiRenderEvents.NinjaRenderStateData data = state.getRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY);
        return data != null && data.hasArmoredSusanoo();
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S state, float yRot, float xRot) {
        if (poseStack == null || submitNodeCollector == null || this.susanooModel == null || !shouldRender(state)) {
            return;
        }

        poseStack.pushPose();
        // Ground-anchored 1.45F uniform scale: offset Y by 1.501 * (1 - 1.45) = -0.675 so feet stay on ground
        poseStack.translate(0.0D, -0.675D, 0.0D);
        RenderMathUtil.scaleUniform(poseStack, 1.45F);

        this.susanooModel.setFirstPersonView(false);
        int armorTint = ColorUtil.argb(0.76F, 1.0F, 0.92F, 0.98F);
        submitNodeCollector.submitModel(
                this.susanooModel,
                state,
                poseStack,
                RenderTypes.entityTranslucent(ARMORED_SUSANOO_TEXTURE),
                RenderMathUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                armorTint,
                null,
                state.outlineColor
        );

        int auraGlow = ColorUtil.argb(0.28F, 0.95F, 0.45F, 0.85F);
        submitNodeCollector.order(1).submitModel(
                this.susanooModel,
                state,
                poseStack,
                RenderTypes.eyes(ARMORED_SUSANOO_TEXTURE),
                RenderMathUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                auraGlow,
                null,
                state.outlineColor
        );
        poseStack.popPose();
    }
}
