package com.hamzazengin.shinobi.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.renderer.NarutoRenderEvents;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

import javax.annotation.Nullable;

/**
 * Renders the Strength of a Hundred Seal (Byakugo no Jutsu) glowing violet forehead diamond
 * and creeping black-violet Yin Seal markings across the face, neck, torso, and forearms.
 */
public class ByakugoSealLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public static final Identifier BYAKUGO_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/eyes/byakugo_seal.png");

    private final PlayerModel wideSealModel;
    private final PlayerModel slimSealModel;

    public ByakugoSealLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
        this.wideSealModel = createSealOverlayModel(false);
        this.slimSealModel = createSealOverlayModel(true);
    }

    public ByakugoSealLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet modelSet) {
        this(parent);
    }

    private static PlayerModel createSealOverlayModel(boolean slim) {
        PlayerModel model = new PlayerModel(
                LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.025F), slim), 64, 64).bakeRoot(),
                slim
        );
        model.hat.visible = false;
        model.jacket.visible = false;
        model.leftSleeve.visible = false;
        model.rightSleeve.visible = false;
        model.leftPants.visible = false;
        model.rightPants.visible = false;
        model.leftLeg.visible = false;
        model.rightLeg.visible = false;
        return model;
    }

    public static boolean shouldRender(@Nullable AvatarRenderState state) {
        if (state == null || state.isInvisible) {
            return false;
        }
        NarutoRenderEvents.NinjaRenderStateData data = state.getRenderData(NarutoRenderEvents.NINJA_RENDER_DATA_KEY);
        return data != null && data.hasByakugoSeal();
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       AvatarRenderState state, float yRot, float xRot) {
        if (poseStack == null || submitNodeCollector == null || !shouldRender(state)) {
            return;
        }

        boolean isSlim = state.skin != null && state.skin.model() == PlayerModelType.SLIM;
        PlayerModel sealModel = isSlim ? this.slimSealModel : this.wideSealModel;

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
