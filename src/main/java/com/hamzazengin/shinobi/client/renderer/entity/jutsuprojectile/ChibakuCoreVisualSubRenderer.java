package com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile;

import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.VisualState;
import com.hamzazengin.shinobi.client.renderer.SmoothMeshHelper;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer.VisualEffectRenderState;
import com.hamzazengin.shinobi.client.util.RenderMathUtil;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sub-renderer and zero-allocation palette/geometry helper for Chibaku Tensei meteor visuals.
 */
final class ChibakuCoreVisualSubRenderer {

    private static final int CHIBAKU_SHELL_COUNT = 32;
    private static final int CHIBAKU_DEBRIS_COUNT = 24;
    private static final float[] CHIBAKU_SHELL_DX = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_SHELL_DY = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_SHELL_DZ = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_SHELL_RX = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_SHELL_RY = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_SHELL_SCALE = new float[CHIBAKU_SHELL_COUNT];
    private static final float[] CHIBAKU_DEBRIS_PHASE = new float[CHIBAKU_DEBRIS_COUNT];
    private static final float[] CHIBAKU_DEBRIS_ANGLE = new float[CHIBAKU_DEBRIS_COUNT];
    private static final float[] CHIBAKU_DEBRIS_SCALE = new float[CHIBAKU_DEBRIS_COUNT];

    private static final BlockState[] PALETTE_GRASS = new BlockState[]{
            Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.STONE.defaultBlockState()};
    private static final BlockState[] PALETTE_SAND = new BlockState[]{
            Blocks.SANDSTONE.defaultBlockState(), Blocks.SAND.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState()};
    private static final BlockState[] PALETTE_SNOW = new BlockState[]{
            Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), Blocks.STONE.defaultBlockState()};
    private static final BlockState[] PALETTE_NETHER = new BlockState[]{
            Blocks.NETHERRACK.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState()};
    private static final BlockState[] PALETTE_STONE = new BlockState[]{
            Blocks.COBBLESTONE.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(), Blocks.STONE.defaultBlockState()};

    static {
        double goldenAngle = Math.PI * (1.0D + Math.sqrt(5.0D));
        for (int k = 0; k < CHIBAKU_SHELL_COUNT; k++) {
            float phi = (float) Math.acos(1.0D - 2.0D * ((k + 0.5D) / CHIBAKU_SHELL_COUNT));
            float theta = (float) (goldenAngle * k);
            CHIBAKU_SHELL_DX[k] = Mth.sin(phi) * Mth.cos(theta);
            CHIBAKU_SHELL_DY[k] = Mth.cos(phi);
            CHIBAKU_SHELL_DZ[k] = Mth.sin(phi) * Mth.sin(theta);
            CHIBAKU_SHELL_RX[k] = k * 37.0F;
            CHIBAKU_SHELL_RY[k] = k * 53.0F;
            CHIBAKU_SHELL_SCALE[k] = 0.95F + (k % 4) * 0.10F;
        }
        for (int d = 0; d < CHIBAKU_DEBRIS_COUNT; d++) {
            CHIBAKU_DEBRIS_PHASE[d] = d / (float) CHIBAKU_DEBRIS_COUNT;
            CHIBAKU_DEBRIS_ANGLE[d] = d * 1.18F;
            CHIBAKU_DEBRIS_SCALE[d] = 0.65F + (d % 3) * 0.16F;
        }
    }

    private ChibakuCoreVisualSubRenderer() {
    }

    static BlockState[] resolvePaletteBlocks(ChibakuTenseiRules.MeteorPalette palette) {
        return switch (palette) {
            case GRASS -> PALETTE_GRASS;
            case SAND -> PALETTE_SAND;
            case SNOW -> PALETTE_SNOW;
            case NETHER -> PALETTE_NETHER;
            default -> PALETTE_STONE;
        };
    }

    static void registerHandlers(JutsuEffectSubRenderer[] table) {
        table[JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE] = ChibakuCoreVisualSubRenderer::renderChibakuCore;
    }

    private static void renderChibakuCore(VisualEffectRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                          RenderType renderType, RenderType eyesType, VisualState visualState,
                                          float fadeOut, int fullBright, int solidLight) {
        double camDist = Math.sqrt(Math.max(0.0D, state.distanceToCameraSq));
        float debrisCamAlpha = ChibakuTenseiRules.computeDebrisCameraAlpha(camDist);
        float elapsedTick = state.progress * ChibakuTenseiRules.VISUAL_TOTAL_TICKS;
        float maxMeteorR = state.visualScale >= 2.0F ? state.visualScale : ChibakuTenseiRules.METEOR_MIN_RADIUS;
        float meteorRatio = Mth.clamp(
                (maxMeteorR - ChibakuTenseiRules.METEOR_MIN_RADIUS)
                        / (ChibakuTenseiRules.METEOR_MAX_RADIUS - ChibakuTenseiRules.METEOR_MIN_RADIUS),
                0.0F, 1.0F);
        double riseHeight = ChibakuTenseiRules.MIN_RISE_HEIGHT
                + (ChibakuTenseiRules.MAX_RISE_HEIGHT - ChibakuTenseiRules.MIN_RISE_HEIGHT) * meteorRatio;
        float yOff = ChibakuTenseiRules.computeSyncedVerticalOffset(elapsedTick, riseHeight);
        boolean bursting = elapsedTick >= ChibakuTenseiRules.TOTAL_LIFE_TICKS;
        float rawBurstT = bursting ? Mth.clamp(
                (elapsedTick - ChibakuTenseiRules.TOTAL_LIFE_TICKS) / (float) ChibakuTenseiRules.IMPACT_FADE_TICKS,
                0.0F, 1.0F) : 0.0F;
        float burstEase = 1.0F - (1.0F - rawBurstT) * (1.0F - rawBurstT);
        float bodyFade = (bursting ? (1.0F - rawBurstT) : 1.0F) * debrisCamAlpha;

        if (bodyFade <= 0.01F) {
            return;
        }
        float growT = Mth.clamp((elapsedTick - ChibakuTenseiRules.STAGE1_END_TICK)
                / (float) (ChibakuTenseiRules.STAGE2_END_TICK - ChibakuTenseiRules.STAGE1_END_TICK), 0.0F, 1.0F);
        float easedGrow = 1.0F - (1.0F - growT) * (1.0F - growT);
        float radius = Math.max(0.65F, Mth.lerp(easedGrow, 0.65F, maxMeteorR));
        float spin = state.age * 0.042F;
        var pal = ChibakuTenseiRules.resolvePaletteFromRgb(state.biomeR, state.biomeG, state.biomeB);
        float[] coreRgb = ChibakuTenseiRules.computeMeteorCoreColor(pal);
        final float cr = coreRgb[0];
        final float cg = coreRgb[1];
        final float cb = coreRgb[2];

        // Expanding ground shockwave ring on synced impact (28t eased fade)
        if (bursting) {
            poseStack.pushPose();
            poseStack.translate(0.0D, -riseHeight + 0.16D, 0.0D);
            float ringR = maxMeteorR + burstEase * (maxMeteorR * 2.2F + 7.5F);
            float ringAlpha = (1.0F - rawBurstT) * 0.78F * debrisCamAlpha;
            collector.submitCustomGeometry(poseStack,
                    RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_STONE_SPIKES), (pose, vc) ->
                            SmoothMeshHelper.renderTorusRing(
                                    pose, vc, ringR, 0.14F + burstEase * 0.08F, 40, 8, fullBright,
                                    cr * 1.35F, cg * 1.30F, cb * 1.25F, ringAlpha));
            poseStack.popPose();
        }

        poseStack.pushPose();
        poseStack.translate(0.0D, yOff, 0.0D);
        poseStack.rotateDegrees(Axis.YP, spin * 57.2958F);

        // 1. Solid neutral rock/basalt inner core (ZERO purple tint on rock body)
        if (!bursting) {
            final float sphereR = radius * 0.88F;
            final float coreR = Math.min(0.85F, 0.48F + easedGrow * 0.35F);
            if (elapsedTick < 28.0F) {
                collector.submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_CHIBAKU_CORE), (pose, vc) -> {
                            SmoothMeshHelper.renderSphere(
                                    pose, vc, coreR, 18, 12, fullBright, 0.02F, 0.02F, 0.03F, 0.98F * bodyFade);
                            SmoothMeshHelper.renderTorusRing(
                                    pose, vc, coreR * 1.35F, 0.04F, 32, 8, fullBright,
                                    0.46F, 0.22F, 0.70F, 0.26F * bodyFade);
                        });
            } else {
                int skyLit = RenderMathUtil.clampMinLight(state.lightCoords, 0x00D000D0);
                collector.submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_STONE_SPIKES), (pose, vc) ->
                                SmoothMeshHelper.renderDirectionalSphere(
                                        pose, vc, sphereR, 22, 14, skyLit,
                                        cr, cg, cb, 0.99F * bodyFade));
                collector.submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucent(JutsuVisualEffectRenderer.TEX_CHIBAKU_CORE), (pose, vc) ->
                                SmoothMeshHelper.renderTorusRing(
                                        pose, vc, sphereR * 1.18F, 0.04F, 36, 8, fullBright,
                                        0.44F, 0.22F, 0.66F, 0.16F * bodyFade));
            }
        }

        // 2. 32 tightly embedded normal-scaled real Minecraft BlockStates (zero allocation static tables)
        if (easedGrow > 0.04F && debrisCamAlpha > 0.01F) {
            for (int k = 0; k < CHIBAKU_SHELL_COUNT; k++) {
                float dist = bursting
                        ? (radius * 0.80F + burstEase * (7.5F + (k % 5) * 2.2F))
                        : (radius * 0.80F);
                float sx = CHIBAKU_SHELL_DX[k] * dist;
                float sy = CHIBAKU_SHELL_DY[k] * dist;
                float sz = CHIBAKU_SHELL_DZ[k] * dist;
                float blockScale = (CHIBAKU_SHELL_SCALE[k] + 0.10F) * (0.60F + 0.45F * easedGrow)
                        * (bursting ? Math.max(0.05F, 1.0F - rawBurstT * 0.88F) : 1.0F);
                if (blockScale < 0.08F) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(sx, sy, sz);
                poseStack.rotateDegrees(Axis.XP, CHIBAKU_SHELL_RX[k] + (bursting ? burstEase * 210.0F : 0.0F));
                poseStack.rotateDegrees(Axis.YP, CHIBAKU_SHELL_RY[k] + (bursting ? burstEase * 180.0F : 0.0F));
                poseStack.scale(blockScale, blockScale, blockScale);
                poseStack.translate(-0.5D, -0.5D, -0.5D);
                collector.submitMovingBlock(poseStack, state.chibakuBlocks[k % 3], state.outlineColor);
                poseStack.popPose();
            }
        }

        // 3. 24 real Minecraft blocks spiraling upward from terrain into the meteor (Stage 2)
        if (elapsedTick >= ChibakuTenseiRules.STAGE1_END_TICK
                && elapsedTick < ChibakuTenseiRules.STAGE2_END_TICK
                && debrisCamAlpha > 0.01F) {
            float stageP = (elapsedTick - ChibakuTenseiRules.STAGE1_END_TICK) / 70.0F;
            for (int d = 0; d < CHIBAKU_DEBRIS_COUNT; d++) {
                float cycle = (stageP * 2.2F + CHIBAKU_DEBRIS_PHASE[d]) % 1.0F;
                float angle = spin * 2.8F + CHIBAKU_DEBRIS_ANGLE[d];
                float dist = radius * 0.90F + (1.0F - cycle) * 8.0F;
                float dy = (float) (-(1.0F - cycle) * riseHeight);
                float dx = Mth.cos(angle) * dist;
                float dz = Mth.sin(angle) * dist;
                float blockScale = CHIBAKU_DEBRIS_SCALE[d];
                poseStack.pushPose();
                poseStack.translate(dx, dy, dz);
                poseStack.rotateDegrees(Axis.XP, spin * 65.0F + d * 29.0F);
                poseStack.rotateDegrees(Axis.ZP, spin * 48.0F + d * 41.0F);
                poseStack.scale(blockScale, blockScale, blockScale);
                poseStack.translate(-0.5D, -0.5D, -0.5D);
                collector.submitMovingBlock(poseStack, state.chibakuBlocks[d % 3], state.outlineColor);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }
}
