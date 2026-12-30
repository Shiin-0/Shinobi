package com.hamzazengin.shinobi.client.model;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.renderer.entity.AkatsukiLeaderRenderer.AkatsukiLeaderRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Custom layered 3D model for {@code AkatsukiLeaderBossEntity} (128x128 texture).
 * Features a high cloak collar, layered cloak tails, spiky hair silhouette, held black
 * chakra receiver rod, and 6 orbiting gravity orbs visible during Phases 2 and 3.
 */
public class AkatsukiLeaderModel extends HumanoidModel<AkatsukiLeaderRenderState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "akatsuki_leader_boss"), "main");

    private final ModelPart orbitingGravityOrbs;

    public AkatsukiLeaderModel(ModelPart root) {
        super(root);
        this.orbitingGravityOrbs = root.getChild("orbiting_gravity_orbs");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // High Akatsuki cloak collar attached to body
        PartDefinition body = root.getChild(net.minecraft.client.model.geom.PartNames.BODY);
        body.addOrReplaceChild("cloak_collar",
                CubeListBuilder.create()
                        .texOffs(64, 0)
                        .addBox(-5.0F, -4.0F, -4.0F, 10.0F, 5.0F, 8.0F, new CubeDeformation(0.35F)),
                PartPose.ZERO);
        body.addOrReplaceChild("cloak_skirt",
                CubeListBuilder.create()
                        .texOffs(64, 16)
                        .addBox(-4.5F, 10.0F, -2.5F, 9.0F, 10.0F, 5.0F, new CubeDeformation(0.3F)),
                PartPose.ZERO);

        // Held black chakra receiver rod on right arm (natural forward grip)
        PartDefinition rightArm = root.getChild(net.minecraft.client.model.geom.PartNames.RIGHT_ARM);
        rightArm.addOrReplaceChild("chakra_rod",
                CubeListBuilder.create()
                        .texOffs(96, 0)
                        .addBox(-0.5F, -0.5F, -11.0F, 1.0F, 1.0F, 14.0F),
                PartPose.offsetAndRotation(-1.0F, 10.0F, -1.0F, -0.35F, 0.0F, 0.0F));

        // 6 orbiting gravity orbs behind the boss (visible in Phases 2 & 3)
        PartDefinition orbs = root.addOrReplaceChild("orbiting_gravity_orbs",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, 4.0F, 4.0F));
        for (int i = 0; i < 6; i++) {
            float angle = (float) (i * (Math.PI * 2.0D / 6.0D));
            float ox = Mth.cos(angle) * 14.0F;
            float oy = Mth.sin(angle) * 14.0F;
            orbs.addOrReplaceChild("gravity_orb_" + i,
                    CubeListBuilder.create()
                            .texOffs(64, 34)
                            .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                    PartPose.offset(ox, oy, 0.0F));
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(AkatsukiLeaderRenderState state) {
        super.setupAnim(state);
        boolean showOrbs = state.bossPhase >= 2;
        this.orbitingGravityOrbs.visible = showOrbs;
        if (showOrbs) {
            float spinSpeed = state.bossPhase >= 3 ? 0.14F : 0.07F;
            this.orbitingGravityOrbs.zRot = state.ageInTicks * spinSpeed;
            this.orbitingGravityOrbs.y = 4.0F + Mth.sin(state.ageInTicks * 0.1F) * 1.2F;
        }
    }
}
