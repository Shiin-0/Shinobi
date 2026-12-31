package com.hamzazengin.shinobi.client.model.entity;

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

/**
 * Custom layered 3D model for {@code AkatsukiLeaderBossEntity} (128x128 texture).
 * Features a high cloak collar, layered cloak tails, spiky hair silhouette, held black
 * chakra receiver rod, and 6 orbiting gravity orbs visible during Phases 2 and 3.
 */
public class AkatsukiLeaderModel extends HumanoidModel<AkatsukiLeaderRenderState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "akatsuki_leader_boss"), "main");

    public AkatsukiLeaderModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Lowered, slim Akatsuki cloak collar that frames the neck/chin without covering the nose or piercings
        PartDefinition body = root.getChild(net.minecraft.client.model.geom.PartNames.BODY);
        body.addOrReplaceChild("cloak_collar",
                CubeListBuilder.create()
                        .texOffs(64, 0)
                        .addBox(-4.6F, -1.5F, -3.4F, 9.2F, 3.0F, 6.8F, new CubeDeformation(0.2F)),
                PartPose.ZERO);
        body.addOrReplaceChild("cloak_skirt",
                CubeListBuilder.create()
                        .texOffs(64, 16)
                        .addBox(-4.5F, 10.0F, -2.5F, 9.0F, 10.0F, 5.0F, new CubeDeformation(0.3F)),
                PartPose.ZERO);

        // Slim dark metallic chakra receiver rod held in right hand (natural forward-upward grip)
        PartDefinition rightArm = root.getChild(net.minecraft.client.model.geom.PartNames.RIGHT_ARM);
        rightArm.addOrReplaceChild("chakra_rod",
                CubeListBuilder.create()
                        .texOffs(96, 0)
                        .addBox(-0.325F, -0.325F, -10.5F, 0.65F, 0.65F, 13.5F),
                PartPose.offsetAndRotation(-1.0F, 9.5F, -1.5F, -1.15F, 0.08F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(AkatsukiLeaderRenderState state) {
        super.setupAnim(state);
    }
}
