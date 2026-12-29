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
 *   <li>Central curved spinal bone cluster (3-stage tapered spires reaching -54 model units)</li>
 *   <li>6 angled inner razor bone blades (3-stage tapered, -36..-42 model units)</li>
 *   <li>10 outer perimeter jagged bone spears (3-stage tapered, -26..-34 model units)</li>
 *   <li>Wide ground fracture/marrow ring base matching the 9.0m gameplay radius</li>
 * </ul>
 * Note: Minecraft ModelPart uses +Y downward, so all spires extend into -Y and are rendered
 * with inverted X/Y scale ({@code poseStack.scale(-scaleXZ, -scaleY, scaleXZ)}) so they rise
 * straight skyward into world +Y.
 */
public class BrackenDanceModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bracken_dance"), "main");

    public static final float CENTER_SPIRE_TIP_MODEL_Y = -54.0F;
    public static final float INNER_BLADE_MIN_MODEL_Y = -36.0F;
    public static final float INNER_BLADE_MAX_MODEL_Y = -42.0F;
    public static final float OUTER_SPEAR_MIN_MODEL_Y = -26.0F;
    public static final float OUTER_SPEAR_MAX_MODEL_Y = -34.0F;

    public static final float DEFAULT_SCALE_XZ = 4.2F;
    public static final float DEFAULT_SCALE_Y = 2.0F;

    private static final int INNER_COUNT = 6;
    private static final int OUTER_COUNT = 10;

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

        // Central 3-stage tapered spinal bone cluster (height up to -54 -> ~6.75 blocks at scaleY=2.0)
        PartDefinition spire = root.addOrReplaceChild("center_spire", CubeListBuilder.create(), PartPose.ZERO);
        spire.addOrReplaceChild("center_spire_core",
                createTaperedSpire(5.2F, 26.0F, 3.6F, 16.0F, 1.8F, 12.0F, 0, 0),
                PartPose.ZERO);
        spire.addOrReplaceChild("center_spire_barb_a",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1.4F, -14.0F, -1.4F, 2.8F, 14.0F, 2.8F),
                PartPose.offsetAndRotation(2.8F, -18.0F, 0.0F, 0.10F, 0.0F, -0.52F));
        spire.addOrReplaceChild("center_spire_barb_b",
                CubeListBuilder.create().texOffs(32, 0).addBox(-1.3F, -12.0F, -1.3F, 2.6F, 12.0F, 2.6F),
                PartPose.offsetAndRotation(-2.6F, -24.0F, 0.8F, -0.14F, 0.35F, 0.50F));
        spire.addOrReplaceChild("center_spire_rib_a",
                createTaperedSpire(3.4F, 18.0F, 2.2F, 12.0F, 1.1F, 10.0F, 24, 0),
                PartPose.offsetAndRotation(4.6F, 0.0F, -0.8F, 0.14F, 0.25F, -0.28F));
        spire.addOrReplaceChild("center_spire_rib_b",
                createTaperedSpire(3.2F, 17.0F, 2.1F, 11.0F, 1.0F, 9.0F, 24, 0),
                PartPose.offsetAndRotation(-4.6F, 0.0F, 1.2F, -0.14F, -0.20F, 0.30F));

        // 6 angled inner 3-stage tapered razor bone blades (~4.5 - 5.25 blocks)
        PartDefinition inner = root.addOrReplaceChild("inner_ring", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < INNER_COUNT; i++) {
            float angle = (float) (i * (Math.PI * 2.0D / INNER_COUNT));
            float r = 17.5F;
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float tiltX = Mth.sin(angle) * 0.22F;
            float tiltZ = -Mth.cos(angle) * 0.22F;
            float h = (i % 2 == 0) ? 42.0F : 36.0F;
            float baseH = h * 0.48F;
            float midH = h * 0.30F;
            float tipH = h - baseH - midH;
            PartDefinition blade = inner.addOrReplaceChild("inner_blade_" + i,
                    createTaperedSpire(3.2F, baseH, 2.1F, midH, 1.1F, tipH, 0, 0),
                    PartPose.offsetAndRotation(x, 0.0F, z, tiltX, angle, tiltZ));
            blade.addOrReplaceChild("inner_barb_" + i,
                    CubeListBuilder.create().texOffs(32, 0).addBox(-0.9F, -8.5F, -0.9F, 1.8F, 8.5F, 1.8F),
                    PartPose.offsetAndRotation(1.4F, -baseH * 0.72F, 0.0F, 0.08F, 0.0F, -0.58F));
        }

        // 10 outer perimeter jagged 3-stage tapered bone spears (~3.25 - 4.25 blocks)
        PartDefinition outer = root.addOrReplaceChild("outer_ring", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < OUTER_COUNT; i++) {
            float angle = (float) ((i + 0.5F) * (Math.PI * 2.0D / OUTER_COUNT));
            float r = 32.5F;
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float inward = (i % 3 == 0) ? -1.0F : 1.0F;
            float tiltX = Mth.sin(angle) * 0.28F * inward;
            float tiltZ = -Mth.cos(angle) * 0.28F * inward;
            float h = (i % 2 == 0) ? 34.0F : 26.0F;
            float baseH = h * 0.48F;
            float midH = h * 0.30F;
            float tipH = h - baseH - midH;
            outer.addOrReplaceChild("outer_spear_" + i,
                    createTaperedSpire(2.8F, baseH, 1.8F, midH, 0.9F, tipH, 0, 0),
                    PartPose.offsetAndRotation(x, 0.0F, z, tiltX, angle, tiltZ));
        }

        // Wide ground fracture base ring aligned with the 9.0m gameplay area (~8.4m at scaleXZ=4.2)
        PartDefinition base = root.addOrReplaceChild("ground_fracture_base", CubeListBuilder.create(), PartPose.ZERO);
        JutsuModelGeometryHelper.addCircularXZRing(base, "fracture_seg_", 16, 32.0F,
                0.0F, -0.4F, 0.0F, 0, 192,
                -6.8F, -0.4F, -1.6F, 13.6F, 0.8F, 3.2F);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static CubeListBuilder createTaperedSpire(float baseW, float baseH,
                                                      float midW, float midH,
                                                      float tipW, float tipH,
                                                      int u, int v) {
        return CubeListBuilder.create()
                .texOffs(u, v).addBox(-baseW * 0.5F, -baseH, -baseW * 0.5F, baseW, baseH, baseW)
                .texOffs(u + 8, v).addBox(-midW * 0.5F, -(baseH + midH), -midW * 0.5F, midW, midH, midW)
                .texOffs(u + 16, v).addBox(-tipW * 0.5F, -(baseH + midH + tipH), -tipW * 0.5F, tipW, tipH, tipW);
    }

    /**
     * Converts a ModelPart Y coordinate (negative = upward) to world-space height in blocks
     * under {@code poseStack.scale(-scaleXZ, -scaleY, scaleXZ)}.
     */
    public static float computeWorldHeight(float modelY, float scaleY) {
        return (-modelY / 16.0F) * scaleY;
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
