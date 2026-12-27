package com.hamzazengin.shinobi.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.model.entity.SusanooRibcageModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.EightGatesAuraModel;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.VisualState;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ArmoredSusanooLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.hamzazengin.shinobi.util.ColorUtil;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import javax.annotation.Nullable;

/**
 * Renders 3D World-Space Jutsu Effects in first-person mode:
 * - 3D Translucent Armored Susanoo (Kanseitai Susanoo: Yoroi) or Susanoo Skeletal Ribcage enveloping the player's first-person view
 * - 3D Eight Gates (Hachimon Tonkō) Crimson Steam Vortex Ring on the ground at the player's feet
 */
@EventBusSubscriber(value = Dist.CLIENT, modid = ShinobiMod.MOD_ID)
public class FirstPersonWorldRenderer {

    private static final Identifier SUSANOO_TEXTURE =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "textures/entity/jutsu/susanoo_ribcage.png");

    private static SusanooRibcageModel susanooModel;
    private static ArmoredSusanooModel armoredSusanooModel;
    private static EightGatesAuraModel gatesAuraModel;
    private static final HumanoidRenderState SUSANOO_RENDER_STATE = new HumanoidRenderState();

    public record FirstPersonAuraState(
            boolean hasSusanooRibcage,
            boolean hasArmoredSusanoo,
            boolean hasEightGates,
            boolean hasEightGatesDeath,
            boolean hasWaterWalk
    ) {
        public boolean hasAnyEffect() {
            return hasSusanooRibcage || hasArmoredSusanoo || hasEightGates || hasWaterWalk;
        }

        public boolean shouldRenderArmoredSusanoo() {
            return hasArmoredSusanoo;
        }

        public boolean shouldRenderRibcageOnly() {
            return hasSusanooRibcage && !hasArmoredSusanoo;
        }
    }

    public static FirstPersonAuraState resolveAuraState(@Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return new FirstPersonAuraState(false, false, false, false, false);
        }
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        boolean hasSusanoo = toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.SUSANOO_RIBCAGE.getId());
        boolean hasArmoredSusanoo = toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
        boolean hasEightGatesDeath = ninjaData.isEighthGateActive()
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.EIGHT_GATES_DEATH.getId()));
        boolean hasEightGates = ninjaData.isEightGatesActive() || hasEightGatesDeath
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.EIGHT_GATES.getId()));
        boolean hasWaterWalk = ninjaData.isWaterWalkActive()
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.WATER_WALK.getId()));
        return new FirstPersonAuraState(hasSusanoo, hasArmoredSusanoo, hasEightGates, hasEightGatesDeath, hasWaterWalk);
    }

    public static void prepareArmoredSusanooFirstPerson(ArmoredSusanooModel model,
                                                       HumanoidRenderState renderState,
                                                       boolean isCrouching,
                                                       float ageInTicks) {
        renderState.isCrouching = isCrouching;
        renderState.ageInTicks = ageInTicks;
        model.setFirstPersonView(true);
    }

    public static void resetModels() {
        susanooModel = null;
        armoredSusanooModel = null;
        gatesAuraModel = null;
    }

    private static void initModelsIfNeeded() {
        if (susanooModel == null || armoredSusanooModel == null || gatesAuraModel == null) {
            EntityModelSet modelSet = Minecraft.getInstance().getEntityModels();
            if (modelSet != null) {
                if (susanooModel == null) {
                    susanooModel = new SusanooRibcageModel(modelSet.bakeLayer(ShinobiRenderEvents.SUSANOO_RIBCAGE_LAYER));
                }
                if (armoredSusanooModel == null) {
                    armoredSusanooModel = new ArmoredSusanooModel(modelSet.bakeLayer(ArmoredSusanooModel.LAYER_LOCATION));
                }
                if (gatesAuraModel == null) {
                    gatesAuraModel = new EightGatesAuraModel(modelSet.bakeLayer(ShinobiRenderEvents.EIGHT_GATES_AURA_LAYER));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        if (!com.hamzazengin.shinobi.config.ShinobiConfig.enableFirstPersonJutsu) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || player.isInvisible()) {
            return;
        }

        INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        FirstPersonAuraState auraState = resolveAuraState(ninjaData);
        if (!auraState.hasAnyEffect()) {
            return;
        }

        initModelsIfNeeded();
        if (susanooModel == null || armoredSusanooModel == null || gatesAuraModel == null) {
            return;
        }

        CameraRenderState camera = event.getLevelRenderState().cameraRenderState;
        Vec3 camPos = camera.pos;
        float partialTicks = camera.cameraEntityPartialTicks;
        PoseStack poseStack = event.getPoseStack();
        SubmitNodeCollector submitNodeCollector = event.getSubmitNodeCollector();

        double px = Mth.lerp(partialTicks, player.xo, player.getX()) - camPos.x;
        double py = Mth.lerp(partialTicks, player.yo, player.getY()) - camPos.y;
        double pz = Mth.lerp(partialTicks, player.zo, player.getZ()) - camPos.z;
        float ageInTicks = player.tickCount + partialTicks;

        // 1. Armored Susanoo (Kanseitai Susanoo: Yoroi) or Susanoo Ribcage surrounding player body in 1st person
        if (auraState.shouldRenderArmoredSusanoo()) {
            poseStack.pushPose();
            try {
                poseStack.translate(px, py, pz);

                float bodyYaw = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
                poseStack.rotateDegrees(Axis.YP, 180.0F - bodyYaw);
                RenderMathUtil.scaleEntityModel(poseStack, 1.0F);
                poseStack.translate(0.0D, -1.501D - 0.35D, 0.0D);
                RenderMathUtil.scaleUniform(poseStack, 1.38F);

                prepareArmoredSusanooFirstPerson(armoredSusanooModel, SUSANOO_RENDER_STATE, player.isCrouching(), ageInTicks);

                int armorTint = ColorUtil.argb(0.24F, 0.82F, 0.62F, 1.0F);
                submitNodeCollector.submitModel(
                        armoredSusanooModel,
                        SUSANOO_RENDER_STATE,
                        poseStack,
                        RenderTypes.entityTranslucent(ArmoredSusanooLayer.ARMORED_SUSANOO_TEXTURE),
                        RenderMathUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        armorTint,
                        null,
                        EntityRenderState.NO_OUTLINE
                );
            } finally {
                poseStack.popPose();
            }
        } else if (auraState.shouldRenderRibcageOnly()) {
            poseStack.pushPose();
            try {
                poseStack.translate(px, py, pz);

                float bodyYaw = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
                poseStack.rotateDegrees(Axis.YP, 180.0F - bodyYaw);
                RenderMathUtil.scaleEntityModel(poseStack, 1.0F);
                poseStack.translate(0.0D, -1.501D - 0.06D, 0.0D);
                RenderMathUtil.scaleUniform(poseStack, 1.22F);

                SUSANOO_RENDER_STATE.isCrouching = player.isCrouching();
                SUSANOO_RENDER_STATE.ageInTicks = ageInTicks;
                susanooModel.setFirstPersonView(true);
                int color = ColorUtil.argb(0.50F, 1.0F, 0.55F, 0.25F);
                submitNodeCollector.submitModel(
                        susanooModel,
                        SUSANOO_RENDER_STATE,
                        poseStack,
                        RenderTypes.entityTranslucent(SUSANOO_TEXTURE),
                        RenderMathUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        color,
                        null,
                        EntityRenderState.NO_OUTLINE
                );
            } finally {
                poseStack.popPose();
            }
        }

        // 2. Eight Gates (Hachimon Tonkō) Horizontal Circular Vapor Rings at ground level around feet
        if (auraState.hasEightGates()) {
            poseStack.pushPose();
            try {
                poseStack.translate(px, py + 0.05D, pz);
                RenderMathUtil.scaleUniform(poseStack, 0.65F);

                int color = auraState.hasEightGatesDeath()
                        ? ColorUtil.argb(0.85F, 0.95F, 0.10F, 0.15F)
                        : ColorUtil.argb(0.80F, 0.35F, 0.80F, 1.0F);
                submitNodeCollector.submitModel(
                        gatesAuraModel,
                        new VisualState(ageInTicks, 0.0F),
                        poseStack,
                        RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_WIND),
                        RenderMathUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        color,
                        null,
                        EntityRenderState.NO_OUTLINE
                );
            } finally {
                poseStack.popPose();
            }
        }

        // 3. Water Walk circular blue chakra aura pinned to the actual water surface (single source of truth)
        Double waterSurfaceY = com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.getActiveWaterSurfaceY(player);
        if (waterSurfaceY != null) {
            poseStack.pushPose();
            try {
                poseStack.translate(px, (waterSurfaceY + 0.02D) - camPos.y, pz);
                RenderMathUtil.scaleUniform(poseStack, 0.35F);

                int color = ColorUtil.argb(0.75F, 0.10F, 0.55F, 1.0F);
                submitNodeCollector.submitModel(
                        gatesAuraModel,
                        new VisualState((player.tickCount + partialTicks) * 1.5F, 0.0F),
                        poseStack,
                        RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_WIND),
                        RenderMathUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY,
                        color,
                        null,
                        EntityRenderState.NO_OUTLINE
                );
            } finally {
                poseStack.popPose();
            }
        }
    }
}
