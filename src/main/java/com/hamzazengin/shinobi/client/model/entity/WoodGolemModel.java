package com.hamzazengin.shinobi.client.model.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Senju Wood Golem (Mokujin no Jutsu) — Full-body carved wooden golem exoskeleton
 * with horned mask, jade chakra core/eyes, heavy pauldrons, limb plates, and a
 * curved segmented wooden dragon crest arching behind the shoulders.
 */
public class WoodGolemModel<S extends HumanoidRenderState> extends EntityModel<S> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wood_golem"), "main");

    private final ModelPart golemHead;
    private final ModelPart golemTorso;
    private final ModelPart leftArmArmor;
    private final ModelPart rightArmArmor;
    private final ModelPart leftLegArmor;
    private final ModelPart rightLegArmor;
    private final ModelPart backWoodDragonCrest;

    public WoodGolemModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        this.golemHead = root.getChild("golem_head");
        this.golemTorso = root.getChild("golem_torso");
        this.leftArmArmor = root.getChild("left_arm_armor");
        this.rightArmArmor = root.getChild("right_arm_armor");
        this.leftLegArmor = root.getChild("left_leg_armor");
        this.rightLegArmor = root.getChild("right_leg_armor");
        this.backWoodDragonCrest = root.getChild("back_wood_dragon_crest");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Horned carved wooden mask head + glowing jade eyes
        PartDefinition head = root.addOrReplaceChild("golem_head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -9.5F, -5.0F, 10.0F, 10.0F, 10.0F)
                        .texOffs(40, 0).addBox(-4.5F, -3.5F, -5.8F, 9.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("horn_left",
                CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.2F, -7.0F, -1.2F, 2.4F, 7.0F, 2.4F),
                PartPose.offsetAndRotation(-4.2F, -9.0F, -1.2F, 0.25F, 0.0F, -0.45F));
        head.addOrReplaceChild("horn_right",
                CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.2F, -7.0F, -1.2F, 2.4F, 7.0F, 2.4F),
                PartPose.offsetAndRotation(4.2F, -9.0F, -1.2F, 0.25F, 0.0F, 0.45F));
        head.addOrReplaceChild("jade_eyes",
                CubeListBuilder.create()
                        .texOffs(10, 10).addBox(-3.5F, -6.2F, -5.4F, 2.4F, 1.5F, 0.6F)
                        .texOffs(10, 10).addBox(1.1F, -6.2F, -5.4F, 2.4F, 1.5F, 0.6F),
                PartPose.ZERO);

        // Layered carved bark torso & ribcage + jade core strip
        PartDefinition torso = root.addOrReplaceChild("golem_torso",
                CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-5.8F, -0.5F, -3.6F, 11.6F, 13.0F, 7.2F)
                        .texOffs(40, 24).addBox(-4.8F, 1.5F, -4.5F, 9.6F, 7.0F, 1.8F),
                PartPose.ZERO);
        torso.addOrReplaceChild("waist_bark_plate",
                CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-5.2F, 10.5F, -4.2F, 10.4F, 4.0F, 8.4F),
                PartPose.ZERO);

        // Heavy wooden pauldrons & arm gauntlets
        PartDefinition leftArm = root.addOrReplaceChild("left_arm_armor",
                CubeListBuilder.create()
                        .texOffs(44, 40).addBox(-1.5F, -2.5F, -3.2F, 5.8F, 13.0F, 6.4F),
                PartPose.offset(5.2F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("left_pauldron",
                CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-2.0F, -4.5F, -4.2F, 7.2F, 5.2F, 8.4F),
                PartPose.rotation(0.0F, 0.0F, 0.16F));

        PartDefinition rightArm = root.addOrReplaceChild("right_arm_armor",
                CubeListBuilder.create()
                        .texOffs(44, 40).addBox(-4.3F, -2.5F, -3.2F, 5.8F, 13.0F, 6.4F),
                PartPose.offset(-5.2F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("right_pauldron",
                CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-5.2F, -4.5F, -4.2F, 7.2F, 5.2F, 8.4F),
                PartPose.rotation(0.0F, 0.0F, -0.16F));

        // Leg greaves
        root.addOrReplaceChild("left_leg_armor",
                CubeListBuilder.create()
                        .texOffs(0, 72).addBox(-2.4F, 0.0F, -2.8F, 4.8F, 12.2F, 5.6F),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("right_leg_armor",
                CubeListBuilder.create()
                        .texOffs(0, 72).addBox(-2.4F, 0.0F, -2.8F, 4.8F, 12.2F, 5.6F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));

        // Curved segmented wooden dragon/root arch crest behind shoulders
        PartDefinition crest = root.addOrReplaceChild("back_wood_dragon_crest",
                CubeListBuilder.create(), PartPose.offset(0.0F, 1.5F, 4.2F));
        for (int i = 0; i < 7; i++) {
            float angle = -1.20F + (i * 0.40F);
            float cx = Mth.sin(angle) * 14.5F;
            float cy = -Mth.cos(angle) * 14.5F + 2.0F;
            crest.addOrReplaceChild("crest_seg_" + i,
                    CubeListBuilder.create()
                            .texOffs(72, 20).addBox(-2.8F, -2.4F, -2.0F, 5.6F, 4.8F, 4.0F),
                    PartPose.offsetAndRotation(cx, cy, 0.0F, 0.0F, 0.0F, angle));
        }

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void setFirstPersonView(boolean firstPerson) {
        this.golemHead.visible = !firstPerson;
        this.golemTorso.visible = !firstPerson;
        this.leftArmArmor.visible = !firstPerson;
        this.rightArmArmor.visible = !firstPerson;
        this.backWoodDragonCrest.visible = !firstPerson;
    }

    @Override
    public void setupAnim(S state) {
        super.setupAnim(state);
        float age = state.ageInTicks;

        this.golemHead.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.golemHead.yRot = state.yRot * Mth.DEG_TO_RAD;

        this.rightArmArmor.xRot = Mth.cos(state.walkAnimationPos * 0.6662F + (float) Math.PI) * 1.4F * state.walkAnimationSpeed;
        this.leftArmArmor.xRot = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
        this.rightLegArmor.xRot = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
        this.leftLegArmor.xRot = Mth.cos(state.walkAnimationPos * 0.6662F + (float) Math.PI) * 1.4F * state.walkAnimationSpeed;

        // Subtle organic breathing sway on the curved wooden dragon crest
        this.backWoodDragonCrest.xRot = 0.08F + Mth.sin(age * 0.12F) * 0.06F;
        this.backWoodDragonCrest.zRot = Mth.cos(age * 0.09F) * 0.04F;
    }
}
