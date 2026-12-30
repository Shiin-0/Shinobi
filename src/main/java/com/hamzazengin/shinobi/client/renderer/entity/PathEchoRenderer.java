package com.hamzazengin.shinobi.client.renderer.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.entity.mob.PathEchoEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer for lightweight {@link PathEchoEntity} summons (64x64 spectral texture).
 */
public class PathEchoRenderer extends HumanoidMobRenderer<
        PathEchoEntity,
        PathEchoRenderer.PathEchoRenderState,
        HumanoidModel<PathEchoRenderer.PathEchoRenderState>> {

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            ShinobiMod.MOD_ID, "textures/entity/path_echo.png");

    public static class PathEchoRenderState extends HumanoidRenderState {
    }

    public PathEchoRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public PathEchoRenderState createRenderState() {
        return new PathEchoRenderState();
    }

    @Override
    public Identifier getTextureLocation(PathEchoRenderState state) {
        return TEXTURE;
    }
}
