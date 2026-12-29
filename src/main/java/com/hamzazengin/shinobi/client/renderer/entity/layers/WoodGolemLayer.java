package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.entity.WoodGolemModel;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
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
 * Renders the towering Senju Wood Golem (Mokujin no Jutsu) 3D exoskeleton around players
 * who have the {@code wood_golem} toggle active. Uses existing {@code ToggleAbilityData}
 * state via {@link ShinobiRenderEvents.NinjaRenderStateData}.
 */
public class WoodGolemLayer<S extends HumanoidRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {

    public static final Identifier WOOD_GOLEM_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/wood_golem_armor.png");

    private final WoodGolemModel<S> golemModel;

    public WoodGolemLayer(RenderLayerParent<S, M> renderer, EntityModelSet modelSet) {
        super(renderer);
        this.golemModel = new WoodGolemModel<>(modelSet.bakeLayer(WoodGolemModel.LAYER_LOCATION));
    }

    public static boolean shouldRender(@Nullable HumanoidRenderState state) {
        if (state == null || state.isInvisible) {
            return false;
        }
        ShinobiRenderEvents.NinjaRenderStateData data = state.getRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY);
        return data != null && data.hasWoodGolem();
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S state, float yRot, float xRot) {
        if (!shouldRender(state)) {
            return;
        }
        this.golemModel.setFirstPersonView(false);
        this.golemModel.setupAnim(state);

        poseStack.pushPose();
        try {
            // Ground-anchored towering silhouette matching ArmoredSusanooLayer framing
            poseStack.translate(0.0D, -0.58D, 0.0D);
            poseStack.scale(1.38F, 1.38F, 1.38F);

            submitNodeCollector.submitModel(this.golemModel, state, poseStack,
                    RenderTypes.entityTranslucent(WOOD_GOLEM_TEXTURE),
                    packedLight, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);

            int jadeGlow = ColorUtil.argb(0.42F, 0.35F, 1.00F, 0.66F);
            submitNodeCollector.order(1).submitModel(this.golemModel, state, poseStack,
                    RenderTypes.eyes(WOOD_GOLEM_TEXTURE),
                    0x00F000F0, OverlayTexture.NO_OVERLAY, jadeGlow, null, state.outlineColor);
        } finally {
            poseStack.popPose();
        }
    }
}
