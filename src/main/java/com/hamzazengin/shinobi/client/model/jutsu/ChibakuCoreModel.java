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
 * Multi-layered 3D Chibaku planetary gravity core (256x256 texture):
 * <ul>
 *   <li>{@code core_sphere}: cracked basalt/deepslate core</li>
 *   <li>{@code gravity_ring_outer} & {@code gravity_ring_inner}: counter-rotating violet-crimson rings</li>
 *   <li>{@code debris_chunk_0..5}: 6 orbiting rock fragments</li>
 * </ul>
 * 3-phase animation: 0-12% rise/grow (ease-out), 12-86% spin & pulse, 86-100% collapse/fade.
 */
public class ChibakuCoreModel extends Model<JutsuVisualModels.VisualState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chibaku_core"), "main");

    private static final int DEBRIS_COUNT = 6;

    private final ModelPart coreSphere;
    private final ModelPart gravityRingOuter;
    private final ModelPart gravityRingInner;
    private final ModelPart[] debrisChunks = new ModelPart[DEBRIS_COUNT];

    public ChibakuCoreModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        this.coreSphere = root.getChild("core_sphere");
        this.gravityRingOuter = root.getChild("gravity_ring_outer");
        this.gravityRingInner = root.getChild("gravity_ring_inner");
        for (int i = 0; i < DEBRIS_COUNT; i++) {
            this.debrisChunks[i] = root.getChild("debris_chunk_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("core_sphere",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-12.0F, -12.0F, -12.0F, 24.0F, 24.0F, 24.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("gravity_ring_outer",
                CubeListBuilder.create()
                        .texOffs(0, 64)
                        .addBox(-24.0F, -1.5F, -24.0F, 48.0F, 3.0F, 4.0F)
                        .texOffs(0, 64)
                        .addBox(-24.0F, -1.5F, 20.0F, 48.0F, 3.0F, 4.0F)
                        .texOffs(0, 74)
                        .addBox(-24.0F, -1.5F, -20.0F, 4.0F, 3.0F, 40.0F)
                        .texOffs(0, 74)
                        .addBox(20.0F, -1.5F, -20.0F, 4.0F, 3.0F, 40.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("gravity_ring_inner",
                CubeListBuilder.create()
                        .texOffs(96, 64)
                        .addBox(-18.0F, -1.5F, -18.0F, 36.0F, 3.0F, 3.0F)
                        .texOffs(96, 64)
                        .addBox(-18.0F, -1.5F, 15.0F, 36.0F, 3.0F, 3.0F)
                        .texOffs(96, 74)
                        .addBox(-18.0F, -1.5F, -15.0F, 3.0F, 3.0F, 30.0F)
                        .texOffs(96, 74)
                        .addBox(15.0F, -1.5F, -15.0F, 3.0F, 3.0F, 30.0F),
                PartPose.rotation(0.45F, 0.0F, 0.35F));

        for (int i = 0; i < DEBRIS_COUNT; i++) {
            float angle = (float) (i * (Math.PI * 2.0D / DEBRIS_COUNT));
            float radius = 26.0F + (i % 2) * 5.0F;
            float ox = Mth.cos(angle) * radius;
            float oy = (i % 3 - 1) * 8.0F;
            float oz = Mth.sin(angle) * radius;
            root.addOrReplaceChild("debris_chunk_" + i,
                    CubeListBuilder.create()
                            .texOffs(128, 0)
                            .addBox(-3.5F, -3.5F, -3.5F, 7.0F, 7.0F, 7.0F),
                    PartPose.offset(ox, oy, oz));
        }

        return LayerDefinition.create(mesh, 256, 256);
    }

    public static float computeGrowthFactor(float progress) {
        if (progress < 0.12F) {
            float t = Mth.clamp(progress / 0.12F, 0.0F, 1.0F);
            return 1.0F - (1.0F - t) * (1.0F - t);
        }
        if (progress > 0.86F) {
            float t = Mth.clamp((progress - 0.86F) / 0.14F, 0.0F, 1.0F);
            return Math.max(0.05F, 1.0F - t * 0.95F);
        }
        return 1.0F;
    }

    public static float computeFadeAlpha(float progress) {
        if (progress > 0.86F) {
            float t = Mth.clamp((progress - 0.86F) / 0.14F, 0.0F, 1.0F);
            return Math.max(0.0F, 1.0F - t);
        }
        return 1.0F;
    }

    @Override
    public void setupAnim(JutsuVisualModels.VisualState state) {
        super.setupAnim(state);
        float age = state.age();
        this.coreSphere.yRot = age * 0.05F;
        this.coreSphere.xRot = age * 0.03F;

        this.gravityRingOuter.yRot = age * 0.09F;
        this.gravityRingOuter.zRot = 0.25F + Mth.sin(age * 0.04F) * 0.15F;

        this.gravityRingInner.yRot = -age * 0.14F;
        this.gravityRingInner.xRot = -0.35F + Mth.cos(age * 0.05F) * 0.15F;

        for (int i = 0; i < DEBRIS_COUNT; i++) {
            float baseAngle = (float) (i * (Math.PI * 2.0D / DEBRIS_COUNT));
            float orbitAngle = baseAngle + age * (0.06F + (i % 2) * 0.03F);
            float radius = (26.0F + (i % 2) * 5.0F) * (1.0F + Mth.sin(age * 0.08F + i) * 0.08F);
            this.debrisChunks[i].x = Mth.cos(orbitAngle) * radius;
            this.debrisChunks[i].z = Mth.sin(orbitAngle) * radius;
            this.debrisChunks[i].y = (i % 3 - 1) * 8.0F + Mth.sin(age * 0.09F + i * 1.3F) * 2.5F;
            this.debrisChunks[i].xRot = age * 0.08F + i;
            this.debrisChunks[i].yRot = age * 0.07F - i;
        }
    }
}
