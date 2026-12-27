package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.ShadowCloneRenderer;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

import javax.annotation.Nullable;

/**
 * Renders the Strength of a Hundred Seal (Byakugo no Jutsu) glowing violet forehead diamond
 * and creeping black-violet Yin Seal markings across the face, neck, torso, and forearms.
 */
public class ByakugoSealLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {

    public static final Identifier BYAKUGO_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/byakugo_seal.png");

    private final HumanoidModel<S> wideSealModel;
    private final HumanoidModel<S> slimSealModel;

    public ByakugoSealLayer(RenderLayerParent<S, M> parent) {
        super(parent);
        this.wideSealModel = createSealOverlayModel(false);
        this.slimSealModel = createSealOverlayModel(true);
    }

    public ByakugoSealLayer(RenderLayerParent<S, M> parent, EntityModelSet modelSet) {
        this(parent);
    }

    private HumanoidModel<S> createSealOverlayModel(boolean slim) {
        HumanoidModel<S> model = new HumanoidModel<>(
                LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.025F), slim), 64, 64).bakeRoot()
        );
        model.hat.visible = false;
        model.leftLeg.visible = false;
        model.rightLeg.visible = false;
        return model;
    }

    public static boolean shouldRender(@Nullable HumanoidRenderState state) {
        if (state == null || state.isInvisible) {
            return false;
        }
        ShinobiRenderEvents.NinjaRenderStateData data = state.getRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY);
        return data != null && data.hasByakugoSeal();
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S state, float yRot, float xRot) {
        if (poseStack == null || submitNodeCollector == null || !shouldRender(state)) {
            return;
        }

        boolean isSlim = false;
        if (state instanceof AvatarRenderState avatarState) {
            isSlim = avatarState.skin != null && avatarState.skin.model() == PlayerModelType.SLIM;
        } else if (state instanceof ShadowCloneRenderer.ShadowCloneRenderState cloneState) {
            isSlim = cloneState.isSlim;
        }
        HumanoidModel<S> sealModel = isSlim ? this.slimSealModel : this.wideSealModel;

        submitNodeCollector.submitModel(
                sealModel,
                state,
                poseStack,
                RenderTypes.entityTranslucent(BYAKUGO_TEXTURE),
                RenderMathUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                -1,
                null,
                state.outlineColor
        );

        int violetGlow = ColorUtil.argb(0.45F, 0.85F, 0.45F, 1.0F);
        submitNodeCollector.order(1).submitModel(
                sealModel,
                state,
                poseStack,
                RenderTypes.eyes(BYAKUGO_TEXTURE),
                RenderMathUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                violetGlow,
                null,
                state.outlineColor
        );
    }
}
