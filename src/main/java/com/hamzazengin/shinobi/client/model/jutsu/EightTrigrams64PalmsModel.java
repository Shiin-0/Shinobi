package com.hamzazengin.shinobi.client.model.jutsu;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.EightTrigrams64PalmsAbility;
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
 * Hyūga Eight Trigrams 64 Palms (Hakke Rokujūyon Shō) — Multi-layered 3D Bagua Seal:
 * <ul>
 *   <li>Counter-rotating outer Bagua ring &amp; inner chakra ring (256x256 geometric texture)</li>
 *   <li>Pulsing center core seal synced to the 6 accelerating palm wave beats</li>
 *   <li>Two staggered rising shockwave rings (impact_ring_a / impact_ring_b) &amp; 8 pillar spokes</li>
 * </ul>
 */
public class EightTrigrams64PalmsModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_trigrams_64_palms"), "main");

    private final ModelPart outerBaguaRing;
    private final ModelPart innerChakraRing;
    private final ModelPart coreSeal;
    private final ModelPart impactRingA;
    private final ModelPart impactRingB;
    private final ModelPart pillarSpokes;

    public EightTrigrams64PalmsModel(ModelPart part) {
        super(part, RenderTypes::entityTranslucent);
        this.outerBaguaRing = part.getChild("outer_bagua_ring");
        this.innerChakraRing = part.getChild("inner_chakra_ring");
        this.coreSeal = part.getChild("core_seal");
        this.impactRingA = part.getChild("impact_ring_a");
        this.impactRingB = part.getChild("impact_ring_b");
        this.pillarSpokes = part.getChild("pillar_spokes");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Layer 1: Outer Bagua rim segments + full-resolution flat seal disc (z-fighting offset y + 0.04 in renderer)
        PartDefinition outer = root.addOrReplaceChild("outer_bagua_ring", CubeListBuilder.create(), PartPose.ZERO);
        JutsuModelGeometryHelper.addCircularXZRing(outer, "ob_seg_", 16, 48.0F,
                -0.6F, 0.0F, 0.0F, 0, 0,
                -9.5F, -0.5F, -1.2F, 19.0F, 1.0F, 2.4F);

        // Layer 2: Counter-rotating inner chakra ring
        PartDefinition inner = root.addOrReplaceChild("inner_chakra_ring", CubeListBuilder.create(), PartPose.offset(0.0F, -0.8F, 0.0F));
        JutsuModelGeometryHelper.addCircularXZRing(inner, "ic_seg_", 12, 26.0F,
                0.0F, 0.0F, 0.0F, 0, 0,
                -7.0F, -0.6F, -1.0F, 14.0F, 1.2F, 2.0F);

        // Layer 2b: Pulsing center chakra core seal
        root.addOrReplaceChild("core_seal",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-10.0F, -1.1F, -10.0F, 20.0F, 0.8F, 20.0F),
                PartPose.ZERO);

        // Layer 3: Rising shockwave impact rings (alternating across the 6 palm waves)
        PartDefinition ringA = root.addOrReplaceChild("impact_ring_a", CubeListBuilder.create(), PartPose.offset(0.0F, -1.5F, 0.0F));
        JutsuModelGeometryHelper.addCircularXZRing(ringA, "ira_seg_", 16, 30.0F,
                0.0F, 0.0F, 0.0F, 0, 0,
                -6.2F, -0.8F, -0.9F, 12.4F, 1.6F, 1.8F);

        PartDefinition ringB = root.addOrReplaceChild("impact_ring_b", CubeListBuilder.create(), PartPose.offset(0.0F, -1.5F, 0.0F));
        JutsuModelGeometryHelper.addCircularXZRing(ringB, "irb_seg_", 16, 36.0F,
                0.0F, 0.0F, 0.0F, 0, 0,
                -7.2F, -0.7F, -0.8F, 14.4F, 1.4F, 1.6F);

        // Layer 3b: 8 thin directional light pillar spokes aligned with the 8 trigrams
        PartDefinition spokes = root.addOrReplaceChild("pillar_spokes", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < 8; i++) {
            float angle = (float) (i * Math.PI / 4.0);
            float dx = Mth.cos(angle) * 44.0F;
            float dz = Mth.sin(angle) * 44.0F;
            spokes.addOrReplaceChild("spoke_" + i,
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-1.1F, -24.0F, -1.1F, 2.2F, 24.0F, 2.2F),
                    PartPose.offsetAndRotation(dx, 0.0F, dz, 0.0F, -angle, 0.0F));
        }

        return LayerDefinition.create(mesh, 256, 256);
    }

    /**
     * Pure animation helper: returns 1.0 right at each wave beat tick and decays smoothly afterward.
     */
    public static float computeWavePulse(float ageTicks) {
        float best = 0.0F;
        for (int waveTick : EightTrigrams64PalmsAbility.WAVE_TICKS) {
            float dt = ageTicks - waveTick;
            if (dt >= 0.0F && dt < 9.0F) {
                float p = 1.0F - (dt / 9.0F);
                if (p > best) {
                    best = p;
                }
            }
        }
        return best;
    }

    /**
     * Pure animation helper: dramatic expansion/glow peak on the 64th Palm climax ({@code t=54}).
     */
    public static float computeClimaxBurst(float ageTicks) {
        int finalTick = EightTrigrams64PalmsAbility.WAVE_TICKS[EightTrigrams64PalmsAbility.WAVE_TICKS.length - 1];
        float dt = ageTicks - finalTick;
        if (dt < 0.0F || dt > 12.0F) {
            return 0.0F;
        }
        return 1.0F - (dt / 12.0F);
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float age = state.age();
        float progress = state.progress();

        // Ease-out rapid unfold over first ~4 ticks (0.2s)
        float openT = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
        float easeOpen = 1.0F - (1.0F - openT) * (1.0F - openT) * (1.0F - openT);

        float pulse = computeWavePulse(age);
        float climax = computeClimaxBurst(age);

        this.outerBaguaRing.yRot = age * 0.075F;
        float outerScale = easeOpen * (1.0F + climax * 0.14F);
        this.outerBaguaRing.xScale = outerScale;
        this.outerBaguaRing.zScale = outerScale;

        // Inner chakra ring accelerates steadily toward the 64th Palm climax
        float accelFactor = 1.0F + progress * 1.45F;
        this.innerChakraRing.yRot = -age * 0.18F * accelFactor;
        float innerScale = easeOpen * (1.0F + pulse * 0.11F + climax * 0.22F);
        this.innerChakraRing.xScale = innerScale;
        this.innerChakraRing.zScale = innerScale;

        this.coreSeal.yRot = age * 0.24F * accelFactor;
        float coreScale = easeOpen * (1.0F + pulse * 0.34F + climax * 0.55F);
        this.coreSeal.xScale = coreScale;
        this.coreSeal.zScale = coreScale;

        // Staggered rising shockwave rings A & B
        float cycleA = (age % 14.0F) / 14.0F;
        this.impactRingA.y = -1.5F - cycleA * (24.0F + climax * 10.0F);
        float scaleA = easeOpen * (0.45F + cycleA * 1.25F + climax * 0.35F);
        this.impactRingA.xScale = scaleA;
        this.impactRingA.zScale = scaleA;
        this.impactRingA.yRot = age * 0.16F * accelFactor;

        float cycleB = ((age + 7.0F) % 14.0F) / 14.0F;
        this.impactRingB.y = -1.5F - cycleB * (28.0F + climax * 12.0F);
        float scaleB = easeOpen * (0.35F + cycleB * 1.35F + climax * 0.40F);
        this.impactRingB.xScale = scaleB;
        this.impactRingB.zScale = scaleB;
        this.impactRingB.yRot = -age * 0.14F * accelFactor;

        // 8 trigram pillars flare upward on each wave beat and dramatically on the 64th Palm
        float fadeTail = 1.0F - Mth.clamp((progress - 0.84F) / 0.16F, 0.0F, 1.0F);
        this.pillarSpokes.yRot = age * 0.06F;
        this.pillarSpokes.yScale = Math.max(0.10F, easeOpen * (0.48F + pulse * 1.05F + climax * 1.15F) * fadeTail);
        this.pillarSpokes.xScale = easeOpen * (1.0F + climax * 0.12F);
        this.pillarSpokes.zScale = easeOpen * (1.0F + climax * 0.12F);
    }
}
