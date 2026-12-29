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
 * Kaguya Bracken Dance (Sawarabi no Mai) — Layered 3D bone forest:
 * <ul>
 *   <li>Central spinal/rib bone spire (center_spire_core, center_spire_rib_a/b)</li>
 *   <li>6 angled inner razor bone blades (inner_blade_0..5)</li>
 *   <li>8 outer perimeter jagged bone spears (outer_spear_0..7)</li>
 *   <li>Ground fracture/marrow ring base at y + 0.04</li>
 * </ul>
 * 3-phase animation: 0–10% outward eruption, 10–88% subtle pulse, 88–100% shatter flare &amp; shrink.
 */
public class BrackenDanceModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bracken_dance"), "main");

    private static final int INNER_COUNT = 6;
    private static final int OUTER_COUNT = 8;

    private final ModelPart centerSpire;
    private final ModelPart innerRing;
    private final ModelPart outerRing;
    private final ModelPart groundFractureBase;

    public BrackenDanceModel(ModelPart part) {
        super(part, RenderTypes::entityTranslucent);
        this.centerSpire = part.getChild("center_spire");
        this.innerRing = part.getChild("inner_ring");
        this.outerRing = part.getChild("outer_ring");
        this.groundFractureBase = part.getChild("ground_fracture_base");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Central curved spinal bone spire
        PartDefinition spire = root.addOrReplaceChild("center_spire", CubeListBuilder.create(), PartPose.ZERO);
        spire.addOrReplaceChild("center_spire_core",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -42.0F, -4.5F, 9.0F, 42.0F, 9.0F),
                PartPose.ZERO);
        spire.addOrReplaceChild("center_spire_tip",
                CubeListBuilder.create().texOffs(16, 0).addBox(-2.5F, -54.0F, -2.5F, 5.0F, 14.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.08F, 0.45F, 0.0F));
        spire.addOrReplaceChild("center_spire_rib_a",
                CubeListBuilder.create().texOffs(32, 0).addBox(-2.2F, -32.0F, -2.2F, 4.4F, 34.0F, 4.4F),
                PartPose.offsetAndRotation(5.5F, 0.0F, 0.0F, 0.14F, 0.0F, -0.26F));
        spire.addOrReplaceChild("center_spire_rib_b",
                CubeListBuilder.create().texOffs(32, 0).addBox(-2.2F, -30.0F, -2.2F, 4.4F, 32.0F, 4.4F),
                PartPose.offsetAndRotation(-5.5F, 0.0F, 1.5F, -0.14F, 0.2F, 0.28F));

        // 6 angled inner razor bone blades
        PartDefinition inner = root.addOrReplaceChild("inner_ring", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < INNER_COUNT; i++) {
            float angle = (float) (i * (Math.PI * 2.0D / INNER_COUNT));
            float r = 18.0F;
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float tiltX = Mth.sin(angle) * 0.24F;
            float tiltZ = -Mth.cos(angle) * 0.24F;
            inner.addOrReplaceChild("inner_blade_" + i,
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-2.4F, -32.0F, -2.4F, 4.8F, 32.0F, 4.8F)
                            .texOffs(16, 0).addBox(-1.4F, -42.0F, -1.4F, 2.8F, 12.0F, 2.8F),
                    PartPose.offsetAndRotation(x, 0.0F, z, tiltX, angle, tiltZ));
        }

        // 8 outer perimeter jagged bone spears
        PartDefinition outer = root.addOrReplaceChild("outer_ring", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < OUTER_COUNT; i++) {
            float angle = (float) ((i + 0.5F) * (Math.PI * 2.0D / OUTER_COUNT));
            float r = 34.0F;
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float tiltX = Mth.sin(angle) * 0.30F;
            float tiltZ = -Mth.cos(angle) * 0.30F;
            float h = (i % 2 == 0) ? 28.0F : 22.0F;
            outer.addOrReplaceChild("outer_spear_" + i,
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-2.0F, -h, -2.0F, 4.0F, h, 4.0F)
                            .texOffs(24, 0).addBox(-1.1F, -h - 9.0F, -1.1F, 2.2F, 10.0F, 2.2F),
                    PartPose.offsetAndRotation(x, 0.0F, z, tiltX, angle, tiltZ));
        }

        // Ground fracture base ring
        PartDefinition base = root.addOrReplaceChild("ground_fracture_base", CubeListBuilder.create(), PartPose.ZERO);
        JutsuModelGeometryHelper.addCircularXZRing(base, "fracture_seg_", 12, 22.0F,
                0.0F, -0.5F, 0.0F, 0, 192,
                -6.5F, -0.5F, -1.5F, 13.0F, 1.0F, 3.0F);

        return LayerDefinition.create(mesh, 256, 256);
    }

    /**
     * Pure eruption factor: 0.00-0.10 rapid ease-out rise, 0.10-0.88 hold, 0.88-1.00 shatter collapse.
     */
    public static float computeEruptionFactor(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p < 0.10F) {
            float t = p / 0.10F;
            return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        }
        if (p > 0.88F) {
            float r = (p - 0.88F) / 0.12F;
            return Math.max(0.0F, 1.0F - r * r);
        }
        return 1.0F;
    }

    /**
     * Pure shatter flare glow factor over the final 12% of the animation.
     */
    public static float computeShatterGlow(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p <= 0.88F) {
            return 0.0F;
        }
        return Mth.clamp((p - 0.88F) / 0.12F, 0.0F, 1.0F);
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float p = state.progress();
        float deploy = computeEruptionFactor(p);
        float innerDeploy = computeEruptionFactor(Math.max(0.0F, p - 0.02F));
        float outerDeploy = computeEruptionFactor(Math.max(0.0F, p - 0.04F));
        float pulse = 1.0F + 0.03F * Mth.sin(state.age() * 0.40F);

        this.centerSpire.yScale = Math.max(0.05F, deploy * pulse);
        this.innerRing.yScale = Math.max(0.05F, innerDeploy * pulse);
        this.outerRing.yScale = Math.max(0.05F, outerDeploy);
        this.groundFractureBase.xScale = Math.max(0.2F, deploy);
        this.groundFractureBase.zScale = Math.max(0.2F, deploy);
    }
}
