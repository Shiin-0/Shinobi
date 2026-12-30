package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Permanent regression tests for v1.5 visual, armor texture, model UV dimension,
 * weapon pose, water-walk, and boss bar contrast fixes.
 */
class V15VisualAndEntityRegressionTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/shinobi");
    private static final Path DATA = Path.of("src/main/resources/data/shinobi");
    private static final Path JAVA_SRC = Path.of("src/main/java/com/hamzazengin/shinobi");

    private static BufferedImage readPng(Path path) throws IOException {
        assertTrue(Files.exists(path), "Missing PNG asset: " + path);
        BufferedImage img = ImageIO.read(path.toFile());
        assertNotNull(img, "Unreadable PNG image: " + path);
        return img;
    }

    @Test
    void armorTexturesExistAndAkatsukiLeaderCloakIsBound() throws IOException {
        BufferedImage leaderArmor = readPng(ASSETS.resolve("textures/models/armor/akatsuki_leader_cloak.png"));
        BufferedImage baseArmor = readPng(ASSETS.resolve("textures/models/armor/akatsuki_cloak.png"));
        assertEquals(64, leaderArmor.getWidth());
        assertEquals(64, leaderArmor.getHeight());
        assertEquals(64, baseArmor.getWidth());
        assertEquals(64, baseArmor.getHeight());

        String rendererSrc = Files.readString(JAVA_SRC.resolve("client/renderer/ShinobiRenderer.java"));
        assertTrue(rendererSrc.contains("ShinobiItems.AKATSUKI_LEADER_CLOAK"),
                "ShinobiRenderer must bind AKATSUKI_LEADER_CLOAK to prevent missing magenta/black armor texture");
        assertTrue(rendererSrc.contains("textures/models/armor/akatsuki_leader_cloak.png"),
                "ShinobiRenderer must reference textures/models/armor/akatsuki_leader_cloak.png");
    }

    @Test
    void v15EntityAndEffectTextureDimensionsMatchModels() throws IOException {
        BufferedImage boss = readPng(ASSETS.resolve("textures/entity/akatsuki_leader_boss.png"));
        assertEquals(128, boss.getWidth());
        assertEquals(128, boss.getHeight());
        // Verify face region (8..16, 8..16) in HumanoidModel UV space is opaque skin/hair/eyes, not empty
        assertTrue(((boss.getRGB(11, 12) >>> 24) & 0xFF) > 200, "Boss face center UV (11,12) must be opaque");

        BufferedImage echo = readPng(ASSETS.resolve("textures/entity/path_echo.png"));
        assertEquals(64, echo.getWidth());
        assertEquals(64, echo.getHeight());
        assertTrue(((echo.getRGB(11, 12) >>> 24) & 0xFF) > 200, "PathEcho face center UV (11,12) must be opaque");

        BufferedImage chibaku = readPng(ASSETS.resolve("textures/entity/chibaku_core.png"));
        assertEquals(256, chibaku.getWidth());
        assertEquals(256, chibaku.getHeight());
    }

    @Test
    void v15ItemIconsAre64x64() throws IOException {
        BufferedImage cloakIcon = readPng(ASSETS.resolve("textures/item/akatsuki_leader_cloak.png"));
        assertEquals(64, cloakIcon.getWidth());
        assertEquals(64, cloakIcon.getHeight());

        BufferedImage rodIcon = readPng(ASSETS.resolve("textures/item/chakra_receiver_rod.png"));
        assertEquals(64, rodIcon.getWidth());
        assertEquals(64, rodIcon.getHeight());
    }

    @Test
    void chakraReceiverRodModelAndBetterCombatPresetAreValid() throws IOException {
        JsonObject model = JsonParser.parseString(
                Files.readString(ASSETS.resolve("models/item/chakra_receiver_rod.json"))).getAsJsonObject();
        assertEquals("minecraft:item/handheld", model.get("parent").getAsString());
        assertTrue(model.has("display"), "chakra_receiver_rod model must define explicit handheld display transforms");
        JsonObject display = model.getAsJsonObject("display");
        assertTrue(display.has("thirdperson_righthand"));
        assertTrue(display.has("firstperson_righthand"));

        JsonObject weaponAttr = JsonParser.parseString(
                Files.readString(DATA.resolve("weapon_attributes/chakra_receiver_rod.json"))).getAsJsonObject();
        assertEquals("bettercombat:katana", weaponAttr.get("parent").getAsString(),
                "Receiver rod should use katana swing preset instead of horizontal spear");
    }

    @Test
    void bossAndEchoTickWaterWalkAndUseHighContrastBossBar() throws IOException {
        String bossSrc = Files.readString(JAVA_SRC.resolve("entity/mob/AkatsukiLeaderBossEntity.java"));
        assertTrue(bossSrc.contains("ShinobiWaterWalkHelper.tickWaterWalk(this)"),
                "AkatsukiLeaderBossEntity must tick water walk helper so it stays above the river surface");
        assertTrue(bossSrc.contains("ChatFormatting.GOLD"),
                "Phase 1-2 boss bar title must use high-contrast GOLD formatting");
        assertTrue(bossSrc.contains("ChatFormatting.WHITE"),
                "Phase 3 boss bar title must use high-contrast WHITE formatting");
        int setNameIdx = bossSrc.indexOf("this.bossEvent.setName(");
        assertTrue(setNameIdx > 0, "AkatsukiLeaderBossEntity must call this.bossEvent.setName(...)");
        String setNameBlock = bossSrc.substring(setNameIdx, Math.min(bossSrc.length(), setNameIdx + 180));
        assertFalse(setNameBlock.contains("ChatFormatting.DARK_PURPLE") || setNameBlock.contains("ChatFormatting.DARK_RED"),
                "Boss bar title must not revert to low-contrast DARK_PURPLE or DARK_RED");

        String echoSrc = Files.readString(JAVA_SRC.resolve("entity/mob/PathEchoEntity.java"));
        assertTrue(echoSrc.contains("ShinobiWaterWalkHelper.tickWaterWalk(this)"),
                "PathEchoEntity must tick water walk helper so echoes walk cleanly on water");
    }
}
