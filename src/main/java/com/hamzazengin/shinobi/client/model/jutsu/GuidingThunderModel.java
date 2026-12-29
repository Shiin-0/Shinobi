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
 * Wandering Shinobi Guiding Thunder (Hiraishin: Dorai) — Vertical oriented space-time seal barrier:
 * <ul>
 *   <li>Clockwise-rotating octagonal gold outer seal ring (outer_seal_ring)</li>
 *   <li>Counter-rotating inner calligraphy ring (inner_formula_ring)</li>
 *   <li>Double-sided translucent cyan rift core plane (rift_core_plane)</li>
 *   <li>4 corner anchor nodes (anchor_ne/nw/se/sw) and ground glow contact bar</li>
 * </ul>
 * 3-phase animation: 0–10% iris open, 10–86% counter-rotation, 86–100% spiral collapse &amp; flare.
 */
public class GuidingThunderModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "guiding_thunder"), "main");

    private final ModelPart outerSealRing;
    private final ModelPart innerFormulaRing;
    private final ModelPart riftCorePlane;
    private final ModelPart anchors;
    private final ModelPart groundGlowBar;

    public GuidingThunderModel(ModelPart part) {
        super(part, RenderTypes::entityTranslucent);
        this.outerSealRing = part.getChild("outer_seal_ring");
        this.innerFormulaRing = part.getChild("inner_formula_ring");
        this.riftCorePlane = part.getChild("rift_core_plane");
        this.anchors = part.getChild("anchors");
        this.groundGlowBar = part.getChild("ground_glow_bar");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        float centerY = -20.0F;

        // Outer octagonal/circular seal ring in the XY plane
        PartDefinition outer = root.addOrReplaceChild("outer_seal_ring", CubeListBuilder.create(), PartPose.offset(0.0F, centerY, 0.0F));
        addVerticalXYRing(outer, "outer_seg_", 12, 22.0F, 6.2F, 1.8F, 1.4F);

        // Counter-rotating inner calligraphy ring
        PartDefinition inner = root.addOrReplaceChild("inner_formula_ring", CubeListBuilder.create(), PartPose.offset(0.0F, centerY, 0.0F));
        addVerticalXYRing(inner, "inner_seg_", 8, 14.0F, 5.4F, 1.3F, 1.0F);

        // Translucent electric-cyan rift core plane
        root.addOrReplaceChild("rift_core_plane",
                CubeListBuilder.create().texOffs(0, 0).addBox(-21.0F, -21.0F, -0.4F, 42.0F, 42.0F, 0.8F),
                PartPose.offset(0.0F, centerY, 0.0F));

        // 4 corner anchor nodes
        PartDefinition anchorRoot = root.addOrReplaceChild("anchors", CubeListBuilder.create(), PartPose.offset(0.0F, centerY, 0.0F));
        anchorRoot.addOrReplaceChild("anchor_ne",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.2F, -2.2F, -1.6F, 4.4F, 4.4F, 3.2F),
                PartPose.offset(17.5F, -17.5F, 0.0F));
        anchorRoot.addOrReplaceChild("anchor_nw",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.2F, -2.2F, -1.6F, 4.4F, 4.4F, 3.2F),
                PartPose.offset(-17.5F, -17.5F, 0.0F));
        anchorRoot.addOrReplaceChild("anchor_se",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.2F, -2.2F, -1.6F, 4.4F, 4.4F, 3.2F),
                PartPose.offset(17.5F, 17.5F, 0.0F));
        anchorRoot.addOrReplaceChild("anchor_sw",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.2F, -2.2F, -1.6F, 4.4F, 4.4F, 3.2F),
                PartPose.offset(-17.5F, 17.5F, 0.0F));

        // Ground contact glow bar
        root.addOrReplaceChild("ground_glow_bar",
                CubeListBuilder.create().texOffs(0, 0).addBox(-22.0F, -0.6F, -2.0F, 44.0F, 1.2F, 4.0F),
                PartPose.offset(0.0F, -0.4F, 0.0F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void addVerticalXYRing(PartDefinition parent, String prefix, int segments,
                                          float radius, float segWidth, float segHeight, float segDepth) {
        for (int i = 0; i < segments; i++) {
            float angle = (float) (i * (Math.PI * 2.0D / segments));
            float x = Mth.cos(angle) * radius;
            float y = Mth.sin(angle) * radius;
            parent.addOrReplaceChild(prefix + i,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-segWidth * 0.5F, -segHeight * 0.5F, -segDepth * 0.5F,
                                    segWidth, segHeight, segDepth),
                    PartPose.offsetAndRotation(x, y, 0.0F, 0.0F, 0.0F, angle + (float) (Math.PI * 0.5D)));
        }
    }

    /**
     * Pure 3-phase iris scale factor:
     * 0.00-0.10: rapid ease-out iris open (0.0 -> 1.0)
     * 0.10-0.86: active barrier hold (1.0)
     * 0.86-1.00: spiral collapse shrink (1.0 -> 0.12)
     */
    public static float computeIrisScale(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p < 0.10F) {
            float t = p / 0.10F;
            return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        }
        if (p > 0.86F) {
            float r = (p - 0.86F) / 0.14F;
            return Math.max(0.12F, 1.0F - 0.88F * r * r);
        }
        return 1.0F;
    }

    /**
     * Pure collapse discharge glow factor over the final 14% of the barrier lifetime.
     */
    public static float computeCollapseGlow(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p <= 0.86F) {
            return 0.0F;
        }
        return Mth.clamp((p - 0.86F) / 0.14F, 0.0F, 1.0F);
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float p = state.progress();
        float scale = computeIrisScale(p);
        float spinBoost = 1.0F + computeCollapseGlow(p) * 3.0F;

        this.outerSealRing.zRot = state.age() * 0.045F * spinBoost;
        this.innerFormulaRing.zRot = -state.age() * 0.075F * spinBoost;
        this.outerSealRing.xScale = scale;
        this.outerSealRing.yScale = scale;
        this.innerFormulaRing.xScale = scale;
        this.innerFormulaRing.yScale = scale;
        this.riftCorePlane.xScale = scale;
        this.riftCorePlane.yScale = scale;
        this.anchors.xScale = scale;
        this.anchors.yScale = scale;
        this.groundGlowBar.xScale = scale;
    }
}
