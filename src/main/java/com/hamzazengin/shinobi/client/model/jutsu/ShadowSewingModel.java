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
 * Nara Shadow Sewing (Kage Nui) — Multi-faceted 3D piercing shadow spear cluster:
 * <ul>
 *   <li>Root shadow pool at the caster origin (rendered dynamically in renderer)</li>
 *   <li>Segmented ground shadow tendril reaching from caster origin to target XYZ</li>
 *   <li>3 angled tapered shadow spears (needle_main, needle_barb_left, needle_barb_right)</li>
 *   <li>Rotating dark shadow lock ring beneath the pinned target</li>
 * </ul>
 * Animation curve: 0-15% snappy lunge (ease-out overshoot), 15-80% pinned tremor, 80-100% retract.
 */
public class ShadowSewingModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shadow_sewing"), "main");

    private final ModelPart casterShadowPool;
    private final ModelPart tendrilSegment;
    private final ModelPart needleMain;
    private final ModelPart needleBarbLeft;
    private final ModelPart needleBarbRight;
    private final ModelPart targetShadowRing;

    public ShadowSewingModel(ModelPart part) {
        super(part, RenderTypes::entityTranslucent);
        this.casterShadowPool = part.getChild("caster_shadow_pool");
        this.tendrilSegment = part.getChild("tendril_segment");
        this.needleMain = part.getChild("needle_main");
        this.needleBarbLeft = part.getChild("needle_barb_left");
        this.needleBarbRight = part.getChild("needle_barb_right");
        this.targetShadowRing = part.getChild("target_shadow_ring");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Caster root pool (drawn at caster origin in renderer or as local anchor)
        root.addOrReplaceChild("caster_shadow_pool",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-11.0F, -0.6F, -11.0F, 22.0F, 0.6F, 22.0F),
                PartPose.ZERO);

        // Ground shadow tendril segment (stretched dynamically toward caster origin)
        root.addOrReplaceChild("tendril_segment",
                CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-2.2F, -0.7F, -8.0F, 4.4F, 0.9F, 16.0F),
                PartPose.ZERO);

        // Main center piercing shadow spear (multi-tiered tapered shaft + needle point)
        PartDefinition main = root.addOrReplaceChild("needle_main",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -16.0F, -2.0F, 4.0F, 16.0F, 4.0F)
                        .texOffs(16, 0).addBox(-1.4F, -30.0F, -1.4F, 2.8F, 14.0F, 2.8F)
                        .texOffs(28, 0).addBox(-0.8F, -42.0F, -0.8F, 1.6F, 12.0F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.5F, -0.24F, 0.0F, 0.0F));
        main.addOrReplaceChild("needle_main_tip",
                CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-0.45F, -48.0F, -0.45F, 0.9F, 6.0F, 0.9F),
                PartPose.ZERO);

        // Left angled shadow barb spear
        PartDefinition left = root.addOrReplaceChild("needle_barb_left",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.6F, -14.0F, -1.6F, 3.2F, 14.0F, 3.2F)
                        .texOffs(16, 0).addBox(-1.1F, -26.0F, -1.1F, 2.2F, 12.0F, 2.2F)
                        .texOffs(28, 0).addBox(-0.6F, -36.0F, -0.6F, 1.2F, 10.0F, 1.2F),
                PartPose.offsetAndRotation(-8.5F, 0.0F, -3.5F, 0.22F, 0.45F, 0.34F));
        left.addOrReplaceChild("needle_left_tip",
                CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-0.35F, -41.0F, -0.35F, 0.7F, 5.0F, 0.7F),
                PartPose.ZERO);

        // Right angled shadow barb spear
        PartDefinition right = root.addOrReplaceChild("needle_barb_right",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.6F, -14.0F, -1.6F, 3.2F, 14.0F, 3.2F)
                        .texOffs(16, 0).addBox(-1.1F, -26.0F, -1.1F, 2.2F, 12.0F, 2.2F)
                        .texOffs(28, 0).addBox(-0.6F, -36.0F, -0.6F, 1.2F, 10.0F, 1.2F),
                PartPose.offsetAndRotation(8.5F, 0.0F, -3.5F, 0.22F, -0.45F, -0.34F));
        right.addOrReplaceChild("needle_right_tip",
                CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-0.35F, -41.0F, -0.35F, 0.7F, 5.0F, 0.7F),
                PartPose.ZERO);

        // Target ground shadow lock seal ring
        PartDefinition lockRing = root.addOrReplaceChild("target_shadow_ring", CubeListBuilder.create(), PartPose.ZERO);
        JutsuModelGeometryHelper.addCircularXZRing(lockRing, "tsr_seg_", 12, 13.5F,
                -0.4F, 0.0F, 0.0F, 0, 16,
                -3.8F, -0.45F, -0.9F, 7.6F, 0.9F, 1.8F);

        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * Pure animation curve helper:
     * 0.00 - 0.15: rapid lunge with slight ease-out overshoot (peak 1.12)
     * 0.15 - 0.80: pinned tremor (subtle oscillation around 1.00)
     * 0.80 - 1.00: clean retract back to 0.00
     */
    public static float computeSpearExtension(float progress) {
        float p = Mth.clamp(progress, 0.0F, 1.0F);
        if (p < 0.15F) {
            float t = p / 0.15F;
            // Ease-out back overshoot
            float c1 = 1.70158F;
            float c3 = c1 + 1.0F;
            float u = t - 1.0F;
            return Math.max(0.05F, 1.0F + c3 * u * u * u + c1 * u * u);
        }
        if (p <= 0.80F) {
            return 1.0F + Mth.sin((p - 0.15F) * 55.0F) * 0.035F;
        }
        float r = (p - 0.80F) / 0.20F;
        return Math.max(0.0F, 1.0F - r * r);
    }

    /**
     * Pure animation helper: peaks at Stage 2 Shadow Shatter ({@code t=24}) for a brief
     * indigo tension flare before retraction.
     */
    public static float computeShatterPulse(float ageTicks) {
        float dt = Math.abs(ageTicks - 24.0F);
        if (dt > 7.0F) {
            return 0.0F;
        }
        return 1.0F - (dt / 7.0F);
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float age = state.age();
        float progress = state.progress();
        float ext = computeSpearExtension(progress);
        float shatter = computeShatterPulse(age);

        this.casterShadowPool.yRot = age * 0.12F;
        this.casterShadowPool.xScale = Math.max(0.1F, ext * (1.0F + shatter * 0.14F));
        this.casterShadowPool.zScale = Math.max(0.1F, ext * (1.0F + shatter * 0.14F));

        this.tendrilSegment.xScale = (0.85F + 0.15F * Mth.sin(age * 0.45F)) * (1.0F + shatter * 0.22F);
        this.tendrilSegment.zScale = ext;

        float tremor = (progress >= 0.15F && progress <= 0.80F)
                ? Mth.sin(age * 1.4F) * (0.025F + shatter * 0.045F)
                : 0.0F;

        float spearBoost = 1.0F + shatter * 0.18F;
        this.needleMain.yScale = ext * spearBoost;
        this.needleMain.xRot = -0.24F + tremor;

        float barbExt = Mth.clamp(ext * 1.04F * spearBoost, 0.0F, 1.30F);
        this.needleBarbLeft.yScale = barbExt;
        this.needleBarbLeft.zRot = 0.34F - tremor;

        this.needleBarbRight.yScale = barbExt;
        this.needleBarbRight.zRot = -0.34F + tremor;

        this.targetShadowRing.yRot = -age * (0.28F + shatter * 0.45F);
        float ringScale = Math.max(0.1F, ext * (1.0F + 0.06F * Mth.sin(age * 0.6F) + shatter * 0.25F));
        this.targetShadowRing.xScale = ringScale;
        this.targetShadowRing.zScale = ringScale;
    }
}
