package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import org.joml.Quaternionf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JutsuVisualEffectDispatchTest {

    @Test
    @DisplayName("All 30 visual effect types (0..29) are registered in the O(1) lookup tables")
    void allVisualTypesAreSupportedWithTextures() {
        assertEquals(30, JutsuVisualEffectRenderer.VISUAL_TYPE_COUNT);
        for (int type = 0; type < JutsuVisualEffectRenderer.VISUAL_TYPE_COUNT; type++) {
            assertTrue(JutsuVisualEffectRenderer.isSupportedVisualType(type),
                    "Visual type " + type + " must be registered in TEXTURE_BY_TYPE");
            assertNotNull(JutsuVisualEffectRenderer.getTextureLocation(type),
                    "Visual type " + type + " must resolve to a non-null texture Identifier");
        }
        assertFalse(JutsuVisualEffectRenderer.isSupportedVisualType(-1));
        assertFalse(JutsuVisualEffectRenderer.isSupportedVisualType(JutsuVisualEffectRenderer.VISUAL_TYPE_COUNT));
        assertEquals(JutsuVisualEffectRenderer.TEX_RASENGAN, JutsuVisualEffectRenderer.getTextureLocation(-1));
        assertEquals(JutsuVisualEffectRenderer.TEX_RASENGAN, JutsuVisualEffectRenderer.getTextureLocation(999));
    }

    @Test
    @DisplayName("Cutout and full-bright visual type flags match expected jutsu categories")
    void cutoutAndFullBrightFlagsPreserveParity() {
        assertTrue(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_EARTH_WALL));
        assertTrue(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_STONE_SPIKES));
        assertTrue(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_BONE_FOREST));
        assertTrue(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_WOOD_PRISON));
        assertTrue(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_DEEP_FOREST));
        assertFalse(JutsuVisualEffectRenderer.isCutoutVisualType(JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE));
        assertFalse(JutsuVisualEffectRenderer.isCutoutVisualType(-1));

        assertTrue(JutsuVisualEffectRenderer.isFullBrightVisualType(JutsuVisualEffectEntity.TYPE_KIRIN_DRAGON));
        assertTrue(JutsuVisualEffectRenderer.isFullBrightVisualType(JutsuVisualEffectEntity.TYPE_RASENGAN_SPHERE));
        assertTrue(JutsuVisualEffectRenderer.isFullBrightVisualType(JutsuVisualEffectEntity.TYPE_FOUR_VIOLET_FLAMES));
        assertFalse(JutsuVisualEffectRenderer.isFullBrightVisualType(JutsuVisualEffectEntity.TYPE_EARTH_WALL));
        assertFalse(JutsuVisualEffectRenderer.isFullBrightVisualType(999));
    }

    @Test
    @DisplayName("computePullAxisRotation returns identity for zero vector and valid unit quaternion otherwise")
    void pullAxisRotationHandlesZeroAndUnitVectors() {
        Quaternionf identity = JutsuVisualEffectRenderer.computePullAxisRotation(0.0D, 0.0D, 0.0D);
        assertEquals(0.0F, identity.x, 1.0E-5F);
        assertEquals(0.0F, identity.y, 1.0E-5F);
        assertEquals(0.0F, identity.z, 1.0E-5F);
        assertEquals(1.0F, identity.w, 1.0E-5F);

        Quaternionf horizontal = JutsuVisualEffectRenderer.computePullAxisRotation(5.0D, 0.0D, 0.0D);
        assertEquals(1.0F, horizontal.lengthSquared(), 1.0E-4F);
    }
}
