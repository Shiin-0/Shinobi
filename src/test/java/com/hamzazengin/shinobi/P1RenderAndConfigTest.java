package com.hamzazengin.shinobi;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.client.gui.BarDesigns;
import com.hamzazengin.shinobi.client.gui.ShinobiInGameGUI;
import com.hamzazengin.shinobi.client.model.entity.ArmoredSusanooModel;
import com.hamzazengin.shinobi.client.model.jutsu.RasenganSphereModel;
import com.hamzazengin.shinobi.client.renderer.FirstPersonWorldRenderer;
import com.hamzazengin.shinobi.client.renderer.blockentity.WeaponRackRenderer;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 3 P1 rendering & config fixes:
 * - ShinobiConfig chakraBarDesign max bound (length - 1) and safe clamping
 * - RasenganSphereModel ~75% vertex budget reduction while preserving 4 concentric shells
 * - WeaponRackRenderer non-FIXED 3D display context and horizontal shelf transforms
 * - FirstPersonWorldRenderer Armored Susanoo support and head-mesh culling
 * - ShinobiInGameGUI subtle first-person aura vignettes for Armored Susanoo, Sharingan, Byakugo Seal, and Sage Mode
 */
public class P1RenderAndConfigTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ShinobiConfig chakraBarDesign range max is BarInfo.values().length - 1 and clamps safely")
    void testChakraBarDesignMaxBoundAndClamping() {
        int barCount = BarDesigns.BarInfo.values().length;
        int expectedMax = barCount - 1;
        assertTrue(expectedMax >= 0);

        Object specObj = ShinobiConfig.CLIENT_CONFIG.getSpec()
                .get(List.of(ShinobiConfig.CLIENT, ShinobiConfig.CATEGORY_UI, "chakraBarDesign"));
        assertInstanceOf(ModConfigSpec.ValueSpec.class, specObj,
                "chakraBarDesign ValueSpec must be registered under client.ui");
        ModConfigSpec.ValueSpec valueSpec = (ModConfigSpec.ValueSpec) specObj;

        assertTrue(valueSpec.test(0), "Minimum chakraBarDesign index 0 must be valid");
        assertTrue(valueSpec.test(expectedMax), "Maximum chakraBarDesign index (length - 1) must be valid");
        assertFalse(valueSpec.test(barCount), "Out-of-bounds chakraBarDesign index == length must be rejected");
        assertFalse(valueSpec.test(-1), "Negative chakraBarDesign index must be rejected");

        assertEquals(0, ShinobiConfig.clampChakraBarDesign(-3));
        assertEquals(expectedMax, ShinobiConfig.clampChakraBarDesign(expectedMax));
        assertEquals(expectedMax, ShinobiConfig.clampChakraBarDesign(barCount + 5));

        int originalDesign = ShinobiConfig.chakraBarDesign;
        try {
            ShinobiConfig.chakraBarDesign = barCount + 2;
            assertEquals(expectedMax, ShinobiConfig.getChakraBarDesign());
            ShinobiConfig.chakraBarDesign = -1;
            assertEquals(0, ShinobiConfig.getChakraBarDesign());
        } finally {
            ShinobiConfig.chakraBarDesign = originalDesign;
        }
    }

    @Test
    @DisplayName("RasenganSphereModel.renderProcedural cuts per-frame vertex budget by ~75% across 4 shells")
    void testRasenganSphereModelVertexBudgetOptimization() {
        RasenganSphereModel model = new RasenganSphereModel(RasenganSphereModel.createLayer().bakeRoot());
        AtomicInteger vertexCount = new AtomicInteger(0);

        VertexConsumer countingConsumer = (VertexConsumer) Proxy.newProxyInstance(
                VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class},
                (proxy, method, args) -> {
                    if ("addVertex".equals(method.getName())) {
                        vertexCount.incrementAndGet();
                    }
                    if (method.getReturnType().isAssignableFrom(VertexConsumer.class)) {
                        return proxy;
                    }
                    return null;
                }
        );

        model.renderProcedural(new PoseStack(), countingConsumer, 12.0F, 15728880, 655360, 1.0F, 1.0F, 1.0F, 1.0F);

        int singlePassVerts = vertexCount.get();
        int expectedSinglePassVerts = 3 * (12 * 18 * 4) + (10 * 16 * 4); // 2592 + 640 = 3232
        assertEquals(expectedSinglePassVerts, singlePassVerts,
                "Expected 3232 vertices per renderProcedural call ((12x18)x3 + (10x16))");
        int twoPassFrameVerts = singlePassVerts * 2; // 6464 (down from 25856 = 75% reduction)
        assertTrue(twoPassFrameVerts <= 7000,
                "Two-pass Rasengan render per frame must stay well under 7000 vertices (was " + twoPassFrameVerts + ")");
    }

    @Test
    @DisplayName("WeaponRackRenderer uses non-FIXED 3D display context and orients vertical weapons horizontally on shelf")
    void testWeaponRackUses3DDisplayContextAndHorizontalTransform() {
        ItemDisplayContext ctx = WeaponRackRenderer.SHELF_DISPLAY_CONTEXT;
        assertNotNull(ctx);
        assertEquals(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ctx);
        assertNotEquals(ItemDisplayContext.FIXED, ctx);
        assertNotEquals(ItemDisplayContext.GUI, ctx);
        assertNotEquals(ItemDisplayContext.GROUND, ctx);

        // Verify vertical +Y weapon axis maps horizontally along +X when rack faces NORTH (yRot = 0)
        PoseStack northStack = new PoseStack();
        WeaponRackRenderer.applyShelfItemTransform(northStack, 0.72D, 0.0F);
        Vector3f northDir = northStack.last().pose().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
        assertTrue(northDir.x > 0.5F, "Vertical weapon +Y must map to horizontal +X on NORTH-facing rack");
        assertEquals(0.0F, northDir.y, 1e-4F, "Horizontal shelf weapon must have zero vertical Y tilt");
        assertEquals(0.0F, northDir.z, 1e-4F, "NORTH-facing shelf weapon must lie flush along X (zero Z component)");

        // Verify WEST-facing rack (yRot = 90) maps vertical +Y horizontally along Z
        PoseStack westStack = new PoseStack();
        WeaponRackRenderer.applyShelfItemTransform(westStack, 0.34D, 90.0F);
        Vector3f westDir = westStack.last().pose().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
        assertEquals(0.0F, westDir.x, 1e-4F);
        assertEquals(0.0F, westDir.y, 1e-4F);
        assertTrue(Math.abs(westDir.z) > 0.5F, "WEST-facing shelf weapon must lie horizontally along Z");
    }

    @Test
    @DisplayName("FirstPersonWorldRenderer supports Armored Susanoo and hides camera-blocking head meshes")
    void testFirstPersonArmoredSusanooSupportAndHeadCulling() {
        assertFalse(FirstPersonWorldRenderer.resolveAuraState(null).hasAnyEffect());

        NinjaData data = new NinjaData(true);
        data.getToggleAbilityData().addAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
        FirstPersonWorldRenderer.FirstPersonAuraState armoredOnly = FirstPersonWorldRenderer.resolveAuraState(data);
        assertTrue(armoredOnly.hasAnyEffect());
        assertTrue(armoredOnly.hasArmoredSusanoo());
        assertTrue(armoredOnly.shouldRenderArmoredSusanoo());
        assertFalse(armoredOnly.shouldRenderRibcageOnly());

        // When both ribcage and armored Susanoo are toggled, armored Susanoo takes precedence
        data.getToggleAbilityData().addAbility(ShinobiAbilities.SUSANOO_RIBCAGE.getId());
        FirstPersonWorldRenderer.FirstPersonAuraState both = FirstPersonWorldRenderer.resolveAuraState(data);
        assertTrue(both.shouldRenderArmoredSusanoo());
        assertFalse(both.shouldRenderRibcageOnly());

        // Ribcage only
        data.getToggleAbilityData().removeAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
        FirstPersonWorldRenderer.FirstPersonAuraState ribcageOnly = FirstPersonWorldRenderer.resolveAuraState(data);
        assertFalse(ribcageOnly.shouldRenderArmoredSusanoo());
        assertTrue(ribcageOnly.shouldRenderRibcageOnly());

        // Central/front-obstructing parts must be hidden in 1st person while peripheral frame remains visible
        ArmoredSusanooModel model = new ArmoredSusanooModel(ArmoredSusanooModel.createBodyLayer().bakeRoot());
        HumanoidRenderState state = new HumanoidRenderState();
        FirstPersonWorldRenderer.prepareArmoredSusanooFirstPerson(model, state, true, 42.5F);

        assertTrue(state.isCrouching);
        assertEquals(42.5F, state.ageInTicks, 1e-4F);
        assertFalse(model.head.visible, "ArmoredSusanooModel head must be hidden in 1st person");
        assertFalse(model.head.getChild("visor_eyes").visible);
        assertFalse(model.head.getChild("mask_crest").visible);
        assertFalse(model.body.getChild("torso_armor").visible);
        assertFalse(model.body.getChild("chest_plate").visible);
        assertFalse(model.rightArm.visible, "ArmoredSusanooModel rightArm must be hidden in 1st person");
        assertFalse(model.leftArm.visible, "ArmoredSusanooModel leftArm must be hidden in 1st person");
        assertFalse(model.body.getChild("waist_tassets").getChild("tasset_front").visible);
        for (int i = 0; i < 3; i++) {
            assertFalse(model.body.getChild("rib_left").getChild("rib_left_front_" + i).visible);
            assertFalse(model.body.getChild("rib_right").getChild("rib_right_front_" + i).visible);
            assertTrue(model.body.getChild("rib_left").getChild("rib_left_flank_" + i).visible);
            assertTrue(model.body.getChild("rib_right").getChild("rib_right_flank_" + i).visible);
        }
        assertTrue(model.body.visible, "ArmoredSusanooModel body frame should remain visible");
        assertTrue(model.body.getChild("dorsal_spine").visible);
        assertTrue(model.body.getChild("rib_left").visible);

        // Switching back to 3rd person must restore all parts to visible
        model.setFirstPersonView(false);
        assertTrue(model.head.visible);
        assertTrue(model.head.getChild("visor_eyes").visible);
        assertTrue(model.head.getChild("mask_crest").visible);
        assertTrue(model.body.getChild("torso_armor").visible);
        assertTrue(model.body.getChild("chest_plate").visible);
        assertTrue(model.rightArm.visible);
        assertTrue(model.leftArm.visible);
        assertTrue(model.body.getChild("waist_tassets").getChild("tasset_front").visible);
        for (int i = 0; i < 3; i++) {
            assertTrue(model.body.getChild("rib_left").getChild("rib_left_front_" + i).visible);
            assertTrue(model.body.getChild("rib_right").getChild("rib_right_front_" + i).visible);
        }
    }

    @Test
    @DisplayName("ShinobiInGameGUI produces gentle-alpha vignettes for Armored Susanoo, Sharingan, Byakugo Seal, and Sage Mode")
    void testFirstPersonAuraVignettesForNewAbilities() {
        assertEquals(0, ShinobiInGameGUI.resolveFirstPersonVignetteColors(null, false, 0.0F).length);

        NinjaData empty = new NinjaData(true);
        assertEquals(0, ShinobiInGameGUI.resolveFirstPersonVignetteColors(empty, false, 0.0F).length);

        NinjaData armored = new NinjaData(true);
        armored.getToggleAbilityData().addAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
        int[] armoredColors = ShinobiInGameGUI.resolveFirstPersonVignetteColors(armored, false, 15.0F);
        assertSingleGentleVignette(armoredColors, "ARMORED_SUSANOO");
        float armoredAlpha = ((armoredColors[0] >>> 24) & 0xFF) / 255.0F;
        assertTrue(armoredAlpha <= 0.15F, "Armored Susanoo vignette alpha should stay subtle (<= 0.15F), got " + armoredAlpha);

        NinjaData sharingan = new NinjaData(true);
        sharingan.setSharinganActive(true);
        assertSingleGentleVignette(ShinobiInGameGUI.resolveFirstPersonVignetteColors(sharingan, false, 15.0F), "SHARINGAN");

        NinjaData byakugo = new NinjaData(true);
        byakugo.getToggleAbilityData().addAbility(ShinobiAbilities.BYAKUGO_SEAL.getId());
        assertSingleGentleVignette(ShinobiInGameGUI.resolveFirstPersonVignetteColors(byakugo, false, 15.0F), "BYAKUGO_SEAL");

        NinjaData sage = new NinjaData(true);
        sage.setSageModeActive(true);
        assertSingleGentleVignette(ShinobiInGameGUI.resolveFirstPersonVignetteColors(sage, false, 15.0F), "SAGE_MODE");
    }

    private static void assertSingleGentleVignette(int[] colors, String label) {
        assertEquals(1, colors.length, label + " should emit 1 peripheral vignette color");
        int alphaByte = (colors[0] >>> 24) & 0xFF;
        float alpha = alphaByte / 255.0F;
        assertTrue(alpha >= 0.08F && alpha <= 0.20F,
                label + " vignette alpha should stay gentle (~0.10-0.18F), got " + alpha);
    }
}
