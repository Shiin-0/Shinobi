package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.client.model.jutsu.JutsuObjMesh;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that all jutsu OBJ models exist, declare a single object, parse cleanly
 * via JutsuObjMesh, and that all corresponding *_obj.png textures are valid 128x128 PNGs.
 */
public class JutsuObjModelsTest {

    private static final Path JUTSU_MODELS_DIR = Paths.get("src/main/resources/assets/shinobi/models/entity/jutsu");
    private static final Path JUTSU_TEXTURES_DIR = Paths.get("src/main/resources/assets/shinobi/textures/entity/jutsu/projectiles");

    private static final List<String> EXPECTED_OBJ_FILES = List.of(
            "rasenshuriken.obj",
            "rasenshuriken_ring.obj",
            "wood_prison.obj",
            "bone_shrapnel.obj",
            "earth_bullet.obj",
            "fireball_core.obj",
            "fireball_lod.obj",
            "water_bullet.obj",
            "vacuum_sphere.obj"
    );

    private static final List<String> EXPECTED_OBJ_TEXTURES = List.of(
            "rasenshuriken_obj.png",
            "wood_prison_obj.png",
            "bone_shrapnel_obj.png",
            "earth_bullet_obj.png",
            "fireball_obj.png",
            "water_bullet_obj.png",
            "vacuum_sphere_obj.png"
    );

    @Test
    void testAllJutsuObjModelsExistAndParseCleanly() throws IOException {
        assertTrue(Files.isDirectory(JUTSU_MODELS_DIR),
                "Missing jutsu models directory: " + JUTSU_MODELS_DIR);

        for (String fileName : EXPECTED_OBJ_FILES) {
            Path objPath = JUTSU_MODELS_DIR.resolve(fileName);
            assertTrue(Files.isRegularFile(objPath),
                    "Missing jutsu OBJ model: " + objPath);

            List<String> lines = Files.readAllLines(objPath);
            long objectCount = lines.stream()
                    .filter(line -> line.startsWith("o "))
                    .count();
            assertEquals(1, objectCount,
                    fileName + " should declare exactly one 'o ' object");

            JutsuObjMesh mesh = JutsuObjMesh.parse(lines);
            assertNotNull(mesh, fileName + " failed to parse into JutsuObjMesh");
            assertTrue(mesh.getTriangleCount() > 0,
                    fileName + " must have at least one triangle");
            assertTrue(mesh.getVertexCount() > 0,
                    fileName + " must have at least one vertex");
            if ("fireball_core.obj".equals(fileName)) {
                assertTrue(mesh.getTriangleCount() <= 512,
                        "fireball_core.obj must stay within <= 512 triangles");
            } else if ("fireball_lod.obj".equals(fileName)) {
                assertTrue(mesh.getTriangleCount() <= 220,
                        "fireball_lod.obj must stay within <= 220 triangles");
            }
        }
    }

    @Test
    void testAllJutsuObjTexturesAreValid128x128Pngs() throws IOException {
        assertTrue(Files.isDirectory(JUTSU_TEXTURES_DIR),
                "Missing jutsu projectile textures directory: " + JUTSU_TEXTURES_DIR);

        for (String fileName : EXPECTED_OBJ_TEXTURES) {
            Path pngPath = JUTSU_TEXTURES_DIR.resolve(fileName);
            assertTrue(Files.isRegularFile(pngPath),
                    "Missing jutsu OBJ texture: " + pngPath);

            BufferedImage image = ImageIO.read(pngPath.toFile());
            assertNotNull(image, fileName + " could not be decoded as a valid PNG");
            assertEquals(128, image.getWidth(),
                    fileName + " width must be 128px");
            assertEquals(128, image.getHeight(),
                    fileName + " height must be 128px");
        }
    }
}
