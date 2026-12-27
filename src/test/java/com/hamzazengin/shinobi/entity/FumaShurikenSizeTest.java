package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.client.renderer.entity.FumaShurikenRenderer;
import com.hamzazengin.shinobi.entity.projectile.FumaShurikenEntity;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for Fuma Shuriken 3D Model-Matched Hitbox (2.35F x 0.35F),
 * renderer vertical center alignment (0.175D), and safe launch offset (1.25D).
 */
public class FumaShurikenSizeTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("FUMA_SHURIKEN hitbox dimensions match 3D model at 2.35F x 0.35F")
    public void testFumaShurikenDimensions() {
        Assertions.assertEquals(2.35F, ShinobiEntities.FUMA_SHURIKEN_WIDTH, 1.0E-5F);
        Assertions.assertEquals(0.35F, ShinobiEntities.FUMA_SHURIKEN_HEIGHT, 1.0E-5F);
        Assertions.assertEquals(ShinobiMod.MOD_ID, ShinobiEntities.FUMA_SHURIKEN.getId().getNamespace());
        Assertions.assertEquals("fuma_shuriken", ShinobiEntities.FUMA_SHURIKEN.getId().getPath());

        if (ShinobiEntities.FUMA_SHURIKEN.isBound()) {
            var dimensions = ShinobiEntities.FUMA_SHURIKEN.get().getDimensions();
            Assertions.assertEquals(2.35F, dimensions.width(), 1.0E-5F);
            Assertions.assertEquals(0.35F, dimensions.height(), 1.0E-5F);
        }
    }

    @Test
    @DisplayName("FumaShurikenRenderer vertical alignment matches exact center of 0.35F hitbox height (0.175D)")
    public void testFumaShurikenRendererOffset() {
        Assertions.assertEquals(0.175D, FumaShurikenRenderer.VERTICAL_CENTER_OFFSET, 1.0E-6D);
        Assertions.assertEquals(ShinobiEntities.FUMA_SHURIKEN_HEIGHT * 0.5D,
                FumaShurikenRenderer.VERTICAL_CENTER_OFFSET, 1.0E-6D);
    }

    @Test
    @DisplayName("FumaShurikenEntity safe forward launch offset is 1.25D and clears 1.175F hitbox radius")
    public void testSafeSpawnForwardOffset() {
        Assertions.assertEquals(1.25D, FumaShurikenEntity.SAFE_SPAWN_FORWARD_OFFSET, 1.0E-5D);
        Assertions.assertTrue(FumaShurikenEntity.SAFE_SPAWN_FORWARD_OFFSET >= ShinobiEntities.FUMA_SHURIKEN_WIDTH * 0.5D,
                "Forward launch offset should clear half of the 2.35F hitbox width (1.175F)");

        Vec3 spawn = FumaShurikenEntity.computeSafeSpawnPosition(
                10.0D, 65.5D, 20.0D,
                new Vec3(0.0D, 0.0D, 2.0D),
                FumaShurikenEntity.SAFE_SPAWN_FORWARD_OFFSET);
        Assertions.assertEquals(10.0D, spawn.x, 1.0E-5D);
        Assertions.assertEquals(65.5D, spawn.y, 1.0E-5D);
        Assertions.assertEquals(21.25D, spawn.z, 1.0E-5D);
    }
}
