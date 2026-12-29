package com.hamzazengin.shinobi.client;

import com.hamzazengin.shinobi.client.model.jutsu.FourVioletFlamesModel;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies expanded frustum culling AABBs for wide-area 3D jutsu effects so barriers,
 * Bagua seals, and shadow tendrils never vanish when looking away from the center.
 */
class JutsuCullingBoxTest {

    private static final AABB TINY_DEFAULT = new AABB(-0.5D, 0.0D, -0.5D, 0.5D, 1.0D, 0.5D);

    @Test
    void fourVioletFlamesCullingBoxCoversFullBarrierAndCorners() {
        Vec3 center = new Vec3(10.0D, 64.0D, -20.0D);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES, center, null, TINY_DEFAULT);

        assertEquals(0.5D, box.minX, 0.001D);
        assertEquals(19.5D, box.maxX, 0.001D);
        assertEquals(63.0D, box.minY, 0.001D);
        assertEquals(75.0D, box.maxY, 0.001D);
        assertEquals(-29.5D, box.minZ, 0.001D);
        assertEquals(-10.5D, box.maxZ, 0.001D);

        // Player standing inside facing away from center toward +X/+Z wall is still covered
        assertTrue(box.contains(new Vec3(18.0D, 65.0D, -12.0D)));
        assertTrue(box.contains(new Vec3(2.0D, 73.0D, -28.0D)));
    }

    @Test
    void eightTrigrams64PalmsCullingBoxCoversFullBaguaSeal() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_EIGHT_TRIGRAMS_64_PALMS, center, null, TINY_DEFAULT);

        assertEquals(-9.0D, box.minX, 0.001D);
        assertEquals(9.0D, box.maxX, 0.001D);
        assertEquals(63.0D, box.minY, 0.001D);
        assertEquals(69.0D, box.maxY, 0.001D);
        assertEquals(-9.0D, box.minZ, 0.001D);
        assertEquals(9.0D, box.maxZ, 0.001D);
    }

    @Test
    void shadowSewingCullingBoxUnionsCasterOriginAndTargetWithMargin() {
        Vec3 target = new Vec3(15.0D, 64.0D, 4.0D);
        Vec3 origin = new Vec3(-2.0D, 64.0D, -3.0D);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_SHADOW_SEWING, target, origin, TINY_DEFAULT);

        assertEquals(-4.5D, box.minX, 0.001D);
        assertEquals(17.5D, box.maxX, 0.001D);
        assertEquals(-5.5D, box.minZ, 0.001D);
        assertEquals(6.5D, box.maxZ, 0.001D);
        assertTrue(box.contains(origin));
        assertTrue(box.contains(target));
    }

    @Test
    void fourVioletFlamesCollapseShrinkCurveIsSmooth() {
        assertEquals(1.0F, FourVioletFlamesModel.computeCollapseShrink(0.0F), 0.001F);
        assertEquals(1.0F, FourVioletFlamesModel.computeCollapseShrink(0.93F), 0.001F);
        float mid = FourVioletFlamesModel.computeCollapseShrink(0.965F);
        assertTrue(mid > 0.15F && mid < 1.0F, "Mid-collapse should smoothly shrink: " + mid);
        assertEquals(0.15F, FourVioletFlamesModel.computeCollapseShrink(1.0F), 0.001F);
    }

    @Test
    void brackenDanceCullingBoxCoversBoneForest() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_BRACKEN_DANCE, center, null, TINY_DEFAULT);

        assertEquals(-10.5D, box.minX, 0.001D);
        assertEquals(10.5D, box.maxX, 0.001D);
        assertEquals(63.0D, box.minY, 0.001D);
        assertEquals(73.0D, box.maxY, 0.001D);
        assertEquals(-10.5D, box.minZ, 0.001D);
        assertEquals(10.5D, box.maxZ, 0.001D);
        assertTrue(box.contains(new Vec3(9.0D, 65.0D, 0.0D)));
        assertTrue(box.contains(new Vec3(-9.0D, 71.0D, -1.0D)));
    }

    @Test
    void guidingThunderCullingBoxCoversOrientedBarrier() {
        Vec3 center = new Vec3(5.0D, 64.0D, -5.0D);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_GUIDING_THUNDER, center, null, TINY_DEFAULT);

        assertEquals(-1.5D, box.minX, 0.001D);
        assertEquals(11.5D, box.maxX, 0.001D);
        assertEquals(63.0D, box.minY, 0.001D);
        assertEquals(70.5D, box.maxY, 0.001D);
        assertEquals(-11.5D, box.minZ, 0.001D);
        assertEquals(1.5D, box.maxZ, 0.001D);
        assertTrue(box.contains(new Vec3(8.5D, 69.0D, -8.5D)));
    }
}
