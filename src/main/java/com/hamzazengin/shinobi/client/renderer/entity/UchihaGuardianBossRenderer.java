package com.hamzazengin.shinobi.client.renderer.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ArmoredSusanooLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SharinganEyesLayer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.SusanooRibcageLayer;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer for {@link UchihaGuardianBossEntity}.
 * Uses a dedicated {@link UchihaBossRenderState} extending {@link HumanoidRenderState} (NOT {@code AvatarRenderState})
 * so {@code EntityRenderDispatcher} routes directly to this renderer instead of vanilla {@code AvatarRenderer}.
 */
public class UchihaGuardianBossRenderer extends HumanoidMobRenderer<
        UchihaGuardianBossEntity,
        UchihaGuardianBossRenderer.UchihaBossRenderState,
        HumanoidModel<UchihaGuardianBossRenderer.UchihaBossRenderState>> {

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            ShinobiMod.MOD_ID, "textures/entity/mob/uchiha_boss.png");

    /**
     * Dedicated render state extending {@link HumanoidRenderState} so Minecraft's
     * {@code EntityRenderDispatcher} does not hijack rendering to {@code AvatarRenderer}.
     */
    public static class UchihaBossRenderState extends HumanoidRenderState {
    }

    public UchihaGuardianBossRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.55F);
        this.addLayer(new HumanoidArmorLayer<>(
                this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                context.getEquipmentRenderer()
        ));
        this.addLayer(new SharinganEyesLayer<>(this));
        this.addLayer(new SusanooRibcageLayer<>(this, context.getModelSet()));
        this.addLayer(new ArmoredSusanooLayer<>(this, context.getModelSet()));
    }

    @Override
    public UchihaBossRenderState createRenderState() {
        return new UchihaBossRenderState();
    }

    @Override
    public void extractRenderState(UchihaGuardianBossEntity entity, UchihaBossRenderState state, float partialTick) {
        if (entity == null || state == null) {
            return;
        }
        super.extractRenderState(entity, state, partialTick);
        // NINJA_RENDER_DATA_KEY is populated via ShinobiRenderEvents.registerRenderStateModifiers after resetRenderData().
    }

    public static ShinobiRenderEvents.NinjaRenderStateData createBossRenderStateData(int susanooStage) {
        return new ShinobiRenderEvents.NinjaRenderStateData(
                susanooStage == UchihaGuardianBossEntity.SUSANOO_STAGE_RIBCAGE,
                susanooStage >= UchihaGuardianBossEntity.SUSANOO_STAGE_ARMORED,
                false,
                true,
                SharinganAbility.SharinganStage.MANGEKYOU.getTexture(),
                false,
                "",
                false,
                false,
                false,
                false,
                0
        );
    }

    @Override
    public Identifier getTextureLocation(UchihaBossRenderState state) {
        return TEXTURE;
    }
}
