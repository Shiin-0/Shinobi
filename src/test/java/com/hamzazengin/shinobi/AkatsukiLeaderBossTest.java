package com.hamzazengin.shinobi;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AkatsukiLeaderBossTest {

    private static final Gson GSON = new Gson();
    private static final List<String> ALL_LOCALES = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru");

    @Test
    void healthScalingMatchesSpecificationAndCapsAtFourPlayers() {
        assertEquals(1000.0D, AkatsukiLeaderBossRules.calculateScaledMaxHealth(1));
        assertEquals(1250.0D, AkatsukiLeaderBossRules.calculateScaledMaxHealth(2));
        assertEquals(1500.0D, AkatsukiLeaderBossRules.calculateScaledMaxHealth(3));
        assertEquals(1750.0D, AkatsukiLeaderBossRules.calculateScaledMaxHealth(4));
        assertEquals(1750.0D, AkatsukiLeaderBossRules.calculateScaledMaxHealth(6));
    }

    @Test
    void singleHitCapAndForcedPhaseLocksPreventSkippingPhases() {
        assertEquals(135.0F, AkatsukiLeaderBossRules.clampSingleHitDamage(300.0F));
        assertEquals(80.0F, AkatsukiLeaderBossRules.clampSingleHitDamage(80.0F));
        assertEquals(0.0F, AkatsukiLeaderBossRules.clampSingleHitDamage(-10.0F));

        // Phase 1 -> 2 hard lock at 66%
        var p1 = AkatsukiLeaderBossRules.evaluateDamageAndPhase(700.0F, 1000.0F, 1, 300.0F);
        assertEquals(660.0F, p1.resultingHp(), 0.01F);
        assertEquals(2, p1.nextPhase());
        assertTrue(p1.triggeredTransition());

        // Phase 2 -> 3 hard lock at 33%
        var p2 = AkatsukiLeaderBossRules.evaluateDamageAndPhase(360.0F, 1000.0F, 2, 300.0F);
        assertEquals(330.0F, p2.resultingHp(), 0.01F);
        assertEquals(3, p2.nextPhase());
        assertTrue(p2.triggeredTransition());

        // Phase 3 allows reaching 0 HP (clamped by 135 single hit)
        var p3 = AkatsukiLeaderBossRules.evaluateDamageAndPhase(100.0F, 1000.0F, 3, 200.0F);
        assertEquals(0.0F, p3.resultingHp(), 0.01F);
        assertEquals(3, p3.nextPhase());
        assertFalse(p3.triggeredTransition());
    }

    @Test
    void chibakuInterruptEchoCapAndEmptyArenaResetRules() {
        assertFalse(AkatsukiLeaderBossRules.isChibakuInterrupted(89.9F));
        assertTrue(AkatsukiLeaderBossRules.isChibakuInterrupted(90.0F));

        assertTrue(AkatsukiLeaderBossRules.canSpawnMoreEchoes(0));
        assertTrue(AkatsukiLeaderBossRules.canSpawnMoreEchoes(1));
        assertFalse(AkatsukiLeaderBossRules.canSpawnMoreEchoes(2));

        assertFalse(AkatsukiLeaderBossRules.isEmptyArenaExpired(399));
        assertTrue(AkatsukiLeaderBossRules.isEmptyArenaExpired(400));

        assertTrue(ChibakuTenseiRules.computeGrowthFactor(0.0F) < ChibakuTenseiRules.computeGrowthFactor(0.5F));
        assertEquals(1.0F, ChibakuTenseiRules.computeGrowthFactor(0.9F), 0.001F);
        assertTrue(ChibakuTenseiRules.computeFadeAlpha(1.0F) < 0.05F);
    }

    @Test
    void chibakuWideCullingBoxCoversArenaEdges() {
        Vec3 center = new Vec3(100.0, 74.0, 200.0);
        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE, center, null, new AABB(0, 0, 0, 1, 1, 1));
        assertEquals(84.0, box.minX, 0.001);
        assertEquals(116.0, box.maxX, 0.001);
        assertEquals(72.0, box.minY, 0.001);
        assertEquals(98.0, box.maxY, 0.001);
        assertEquals(184.0, box.minZ, 0.001);
        assertEquals(216.0, box.maxZ, 0.001);
    }

    @Test
    void texturesAudioAndTranslationsMatchSpec() throws IOException {
        BufferedImage bossTex = ImageIO.read(Path.of("src/main/resources/assets/shinobi/textures/entity/akatsuki_leader_boss.png").toFile());
        assertEquals(128, bossTex.getWidth());
        assertEquals(128, bossTex.getHeight());

        BufferedImage echoTex = ImageIO.read(Path.of("src/main/resources/assets/shinobi/textures/entity/path_echo.png").toFile());
        assertEquals(64, echoTex.getWidth());
        assertEquals(64, echoTex.getHeight());

        BufferedImage chibakuTex = ImageIO.read(Path.of("src/main/resources/assets/shinobi/textures/entity/chibaku_core.png").toFile());
        assertEquals(256, chibakuTex.getWidth());
        assertEquals(256, chibakuTex.getHeight());

        for (String ogg : List.of("akatsuki_leader_summon.ogg", "akatsuki_leader_gravity_pull.ogg", "akatsuki_leader_chibaku.ogg")) {
            Path p = Path.of("src/main/resources/assets/shinobi/sounds/boss/" + ogg);
            assertTrue(Files.exists(p) && Files.size(p) > 1000L, "Missing/empty audio: " + ogg);
        }

        List<String> keys = List.of(
                "entity.shinobi.akatsuki_leader_boss",
                "entity.shinobi.akatsuki_leader_boss.phase1",
                "entity.shinobi.akatsuki_leader_boss.phase2",
                "entity.shinobi.akatsuki_leader_boss.phase3",
                "entity.shinobi.path_echo",
                "item.shinobi.akatsuki_leader_spawn_egg",
                "shinobi.boss.akatsuki_leader.chibaku_interrupted",
                "shinobi.subtitle.akatsuki_leader_summon",
                "shinobi.subtitle.akatsuki_leader_gravity_pull",
                "shinobi.subtitle.akatsuki_leader_chibaku"
        );
        for (String loc : ALL_LOCALES) {
            JsonObject obj = GSON.fromJson(
                    Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + loc + ".json"), StandardCharsets.UTF_8),
                    JsonObject.class);
            for (String key : keys) {
                assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing '" + key + "' in " + loc + ".json");
            }
        }
    }
}
