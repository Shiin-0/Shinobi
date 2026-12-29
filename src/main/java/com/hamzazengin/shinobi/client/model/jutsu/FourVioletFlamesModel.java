package com.hamzazengin.shinobi.client.model.jutsu;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Uzumaki Four Violet Flames Formation (Shishienjin) — Ornate 4-pillar seal cage:
 * <ul>
 *   <li>4 carved amethyst corner pillars with ground base plinths (pillar_base_*)</li>
 *   <li>4 counter-rotating upper seal rings &amp; flame crowns</li>
 *   <li>4 translucent runic barrier walls + roof seal with center Uzumaki seal + ground seal frame</li>
 * </ul>
 * 3-phase animation: 0–8% drop/rise ease-out, 8–93% rotating rings &amp; pulse,
 * 93–100% inward collapse shrink + magenta flare.
 */
public class FourVioletFlamesModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "four_violet_flames"), "main");

    private final ModelPart pillarNe;
    private final ModelPart pillarNw;
    private final ModelPart pillarSe;
    private final ModelPart pillarSw;
    private final ModelPart pillarRingNe;
    private final ModelPart pillarRingNw;
    private final ModelPart pillarRingSe;
    private final ModelPart pillarRingSw;
    private final ModelPart wallN;
    private final ModelPart wallS;
    private final ModelPart wallE;
    private final ModelPart wallW;
    private final ModelPart roofSeal;
    private final ModelPart groundSealFrame;

    public FourVioletFlamesModel(ModelPart part) {
        super(part, RenderTypes::entityTranslucent);
        this.pillarNe = part.getChild("pillar_ne");
        this.pillarNw = part.getChild("pillar_nw");
        this.pillarSe = part.getChild("pillar_se");
        this.pillarSw = part.getChild("pillar_sw");
        this.pillarRingNe = part.getChild("pillar_ring_ne");
        this.pillarRingNw = part.getChild("pillar_ring_nw");
        this.pillarRingSe = part.getChild("pillar_ring_se");
        this.pillarRingSw = part.getChild("pillar_ring_sw");
        this.wallN = part.getChild("wall_n");
        this.wallS = part.getChild("wall_s");
        this.wallE = part.getChild("wall_e");
        this.wallW = part.getChild("wall_w");
        this.roofSeal = part.getChild("roof_seal");
        this.groundSealFrame = part.getChild("ground_seal_frame");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Corner coordinate in model units (scaled in renderer to ±8.0 blocks)
        float c = 32.0F;
        float h = 36.0F;

        PartDefinition pNe = root.addOrReplaceChild("pillar_ne", createPillarCubes(h), PartPose.offset(c, 0.0F, -c));
        pNe.addOrReplaceChild("pillar_crown_ne", createCrownCubes(h), PartPose.ZERO);
        pNe.addOrReplaceChild("pillar_base_ne", createBasePlinthCubes(), PartPose.ZERO);

        PartDefinition pNw = root.addOrReplaceChild("pillar_nw", createPillarCubes(h), PartPose.offset(-c, 0.0F, -c));
        pNw.addOrReplaceChild("pillar_crown_nw", createCrownCubes(h), PartPose.ZERO);
        pNw.addOrReplaceChild("pillar_base_nw", createBasePlinthCubes(), PartPose.ZERO);

        PartDefinition pSe = root.addOrReplaceChild("pillar_se", createPillarCubes(h), PartPose.offset(c, 0.0F, c));
        pSe.addOrReplaceChild("pillar_crown_se", createCrownCubes(h), PartPose.ZERO);
        pSe.addOrReplaceChild("pillar_base_se", createBasePlinthCubes(), PartPose.ZERO);

        PartDefinition pSw = root.addOrReplaceChild("pillar_sw", createPillarCubes(h), PartPose.offset(-c, 0.0F, c));
        pSw.addOrReplaceChild("pillar_crown_sw", createCrownCubes(h), PartPose.ZERO);
        pSw.addOrReplaceChild("pillar_base_sw", createBasePlinthCubes(), PartPose.ZERO);

        PartDefinition rNe = root.addOrReplaceChild("pillar_ring_ne", CubeListBuilder.create(), PartPose.offset(c, -h + 4.0F, -c));
        addRingSegments(rNe, "pillar_ring_ne_seg_");
        PartDefinition rNw = root.addOrReplaceChild("pillar_ring_nw", CubeListBuilder.create(), PartPose.offset(-c, -h + 4.0F, -c));
        addRingSegments(rNw, "pillar_ring_nw_seg_");
        PartDefinition rSe = root.addOrReplaceChild("pillar_ring_se", CubeListBuilder.create(), PartPose.offset(c, -h + 4.0F, c));
        addRingSegments(rSe, "pillar_ring_se_seg_");
        PartDefinition rSw = root.addOrReplaceChild("pillar_ring_sw", CubeListBuilder.create(), PartPose.offset(-c, -h + 4.0F, c));
        addRingSegments(rSw, "pillar_ring_sw_seg_");

        // 4 translucent runic barrier walls
        root.addOrReplaceChild("wall_n",
                CubeListBuilder.create().texOffs(0, 0).addBox(-c, -h, -0.5F, c * 2.0F, h, 1.0F),
                PartPose.offset(0.0F, 0.0F, -c));
        root.addOrReplaceChild("wall_s",
                CubeListBuilder.create().texOffs(0, 0).addBox(-c, -h, -0.5F, c * 2.0F, h, 1.0F),
                PartPose.offset(0.0F, 0.0F, c));
        root.addOrReplaceChild("wall_e",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -h, -c, 1.0F, h, c * 2.0F),
                PartPose.offset(c, 0.0F, 0.0F));
        root.addOrReplaceChild("wall_w",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -h, -c, 1.0F, h, c * 2.0F),
                PartPose.offset(-c, 0.0F, 0.0F));

        // Translucent ceiling seal + centered Uzumaki spiral seal plate
        PartDefinition roof = root.addOrReplaceChild("roof_seal",
                CubeListBuilder.create().texOffs(0, 0).addBox(-c, -0.5F, -c, c * 2.0F, 1.0F, c * 2.0F),
                PartPose.offset(0.0F, -h, 0.0F));
        roof.addOrReplaceChild("roof_center_seal",
                CubeListBuilder.create().texOffs(0, 0).addBox(-11.0F, -0.9F, -11.0F, 22.0F, 0.6F, 22.0F),
                PartPose.ZERO);

        // Ground seal frame (rendered slightly above y=0 to avoid z-fighting)
        PartDefinition frame = root.addOrReplaceChild("ground_seal_frame", CubeListBuilder.create(), PartPose.ZERO);
        frame.addOrReplaceChild("frame_n",
                CubeListBuilder.create().texOffs(0, 0).addBox(-c, -0.4F, -1.5F, c * 2.0F, 0.8F, 3.0F),
                PartPose.offset(0.0F, -0.6F, -c));
        frame.addOrReplaceChild("frame_s",
                CubeListBuilder.create().texOffs(0, 0).addBox(-c, -0.4F, -1.5F, c * 2.0F, 0.8F, 3.0F),
                PartPose.offset(0.0F, -0.6F, c));
        frame.addOrReplaceChild("frame_e",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -0.4F, -c, 3.0F, 0.8F, c * 2.0F),
                PartPose.offset(c, -0.6F, 0.0F));
        frame.addOrReplaceChild("frame_w",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -0.4F, -c, 3.0F, 0.8F, c * 2.0F),
                PartPose.offset(-c, -0.6F, 0.0F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static CubeListBuilder createPillarCubes(float h) {
        return CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -h, -3.5F, 7.0F, h, 7.0F)
                .texOffs(32, 0).addBox(-4.8F, -4.0F, -4.8F, 9.6F, 4.0F, 9.6F);
    }

    private static CubeListBuilder createBasePlinthCubes() {
        return CubeListBuilder.create()
                .texOffs(32, 24).addBox(-6.6F, -1.2F, -6.6F, 13.2F, 1.2F, 13.2F);
    }

    private static CubeListBuilder createCrownCubes(float h) {
        return CubeListBuilder.create()
                .texOffs(32, 16).addBox(-5.0F, -h - 4.0F, -5.0F, 10.0F, 4.0F, 10.0F);
    }

    private static void addRingSegments(PartDefinition ring, String prefix) {
        JutsuModelGeometryHelper.addCircularXZRing(ring, prefix, 8, 7.2F,
                0.0F, 0.0F, 0.0F, 0, 0,
                -3.0F, -0.8F, -0.8F, 6.0F, 1.6F, 1.6F);
    }

    /**
     * Pure 3-phase animation curve helper:
     * 0.00-0.08: rapid ease-out deploy (0.0 -> 1.0)
     * 0.08-0.93: active barrier hold (1.0)
     * 0.93-1.00: collapse finale (1.0 -> 0.0)
     */
    public static float computeDeployFactor(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p < 0.08F) {
            float t = p / 0.08F;
            return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        }
        if (p > 0.93F) {
            float r = (p - 0.93F) / 0.07F;
            return Math.max(0.0F, 1.0F - r * r);
        }
        return 1.0F;
    }

    /**
     * Pure inward collapse shrink factor over the final ~14 ticks ({@code progress 0.93..1.00}).
     */
    public static float computeCollapseShrink(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p <= 0.93F) {
            return 1.0F;
        }
        float r = (p - 0.93F) / 0.07F;
        return Math.max(0.15F, 1.0F - 0.85F * r * r);
    }

    /**
     * Pure finale glow factor peaking during the 93-100% collapse phase.
     */
    public static float computeFinaleGlow(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p < 0.93F) {
            return 0.0F;
        }
        return Mth.clamp((p - 0.93F) / 0.07F, 0.0F, 1.0F);
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float age = state.age();
        float progress = state.progress();
        float deploy = computeDeployFactor(progress);
        float pulse = 1.0F + 0.025F * Mth.sin(age * 0.35F);

        this.pillarNe.yScale = deploy;
        this.pillarNw.yScale = deploy;
        this.pillarSe.yScale = deploy;
        this.pillarSw.yScale = deploy;

        float ringRot = age * 0.14F;
        this.pillarRingNe.yRot = ringRot;
        this.pillarRingNw.yRot = -ringRot;
        this.pillarRingSe.yRot = -ringRot;
        this.pillarRingSw.yRot = ringRot;

        this.wallN.yScale = deploy * pulse;
        this.wallS.yScale = deploy * pulse;
        this.wallE.yScale = deploy * pulse;
        this.wallW.yScale = deploy * pulse;

        this.roofSeal.xScale = deploy;
        this.roofSeal.zScale = deploy;
        this.groundSealFrame.xScale = Math.max(0.1F, deploy);
        this.groundSealFrame.zScale = Math.max(0.1F, deploy);
    }
}
