package com.hamzazengin.shinobi.client.renderer.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.model.AkatsukiLeaderModel;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer for {@link AkatsukiLeaderBossEntity} using {@link AkatsukiLeaderModel} (128x128 texture).
 */
public class AkatsukiLeaderRenderer extends HumanoidMobRenderer<
        AkatsukiLeaderBossEntity,
        AkatsukiLeaderRenderer.AkatsukiLeaderRenderState,
        AkatsukiLeaderModel> {

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            ShinobiMod.MOD_ID, "textures/entity/akatsuki_leader_boss.png");

    public static class AkatsukiLeaderRenderState extends HumanoidRenderState {
        public int bossPhase = 1;
        public boolean chibakuChanneling = false;
    }

    public AkatsukiLeaderRenderer(EntityRendererProvider.Context context) {
        super(context, new AkatsukiLeaderModel(context.bakeLayer(AkatsukiLeaderModel.LAYER_LOCATION)), 0.65F);
    }

    @Override
    public AkatsukiLeaderRenderState createRenderState() {
        return new AkatsukiLeaderRenderState();
    }

    @Override
    public void extractRenderState(AkatsukiLeaderBossEntity entity, AkatsukiLeaderRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (entity != null && state != null) {
            state.bossPhase = entity.getPhase();
            state.chibakuChanneling = entity.isChibakuChanneling();
        }
    }

    @Override
    public Identifier getTextureLocation(AkatsukiLeaderRenderState state) {
        return TEXTURE;
    }
}
