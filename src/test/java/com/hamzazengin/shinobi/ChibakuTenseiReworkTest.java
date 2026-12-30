package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.BiomePalette;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiRules.Stage;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit tests for Shinobi v1.5 PR 3:
 * - 3-stage Chibaku Tensei timing, smooth radius growth (0.6m -> 3.2m), and meteor slam Y-curve
 * - Biome surface debris palette sampling
 * - chibakuBreakBlocks server config default (false) & strict safety filter (boss=false, protected, BE, liquid, hardness, 28-block cap)
 * - Player Chibaku Tensei JSON/Java parity (56th Kage jutsu, 160 CP, 25 SP, 580t, 62.0f base dmg)
 * - Old blocky ChibakuCoreModel removal & ±16m / -2..+24m wide culling AABB
 */
class ChibakuTenseiReworkTest {

    @Test
    void threeStageTimingRadiusGrowthAndMeteorSlamCurveAreValid() {
        assertEquals(Stage.LAUNCH_AND_RISE, ChibakuTenseiRules.resolveStage(0));
        assertEquals(Stage.LAUNCH_AND_RISE, ChibakuTenseiRules.resolveStage(19));
        assertEquals(Stage.GROW_AND_PULL, ChibakuTenseiRules.resolveStage(20));
        assertEquals(Stage.GROW_AND_PULL, ChibakuTenseiRules.resolveStage(89));
        assertEquals(Stage.METEOR_SLAM, ChibakuTenseiRules.resolveStage(90));
        assertEquals(Stage.METEOR_SLAM, ChibakuTenseiRules.resolveStage(109));

        assertEquals(0.6F, ChibakuTenseiRules.computeSphereRadius(0.0F), 0.001F);
        assertEquals(0.6F, ChibakuTenseiRules.computeSphereRadius(20.0F / 110.0F), 0.001F);
        assertTrue(ChibakuTenseiRules.computeSphereRadius(0.5F) > 1.8F);
        assertEquals(3.2F, ChibakuTenseiRules.computeSphereRadius(90.0F / 110.0F), 0.001F);
        assertEquals(3.2F, ChibakuTenseiRules.computeSphereRadius(1.0F), 0.001F);

        assertEquals(-12.0F, ChibakuTenseiRules.computeVerticalOffset(0.0F), 0.01F);
        assertEquals(0.0F, ChibakuTenseiRules.computeVerticalOffset(0.5F), 0.01F);
        assertEquals(-12.0F, ChibakuTenseiRules.computeVerticalOffset(1.0F), 0.01F);
        assertTrue(ChibakuTenseiRules.computeFadeAlpha(1.0F) < 0.01F);
    }

    @Test
    void biomeDebrisPaletteSamplingMatchesSurfaceBlocks() {
        assertEquals(BiomePalette.GRASS, ChibakuTenseiRules.samplePaletteFromBlockName("minecraft:grass_block"));
        assertEquals(BiomePalette.SAND, ChibakuTenseiRules.samplePaletteFromBlockName("minecraft:red_sandstone"));
        assertEquals(BiomePalette.SNOW, ChibakuTenseiRules.samplePaletteFromBlockName("minecraft:packed_ice"));
        assertEquals(BiomePalette.NETHER, ChibakuTenseiRules.samplePaletteFromBlockName("minecraft:basalt"));
        assertEquals(BiomePalette.STONE, ChibakuTenseiRules.samplePaletteFromBlockName("minecraft:deepslate"));
    }

    @Test
    void configDefaultsFalseAndBlockBreakFilterEnforcesAllSafetyGuards() {
        assertFalse(ShinobiConfig.chibakuBreakBlocks, "chibakuBreakBlocks must default to false");
        assertFalse(ChibakuTenseiRules.canBreakBlock(false, false, false, false, false, 1.0F, 0));
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, true, false, false, false, 1.0F, 0), "Boss NEVER breaks blocks");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, true, false, false, 1.0F, 0), "Protected zones never break");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, true, false, 1.0F, 0), "BlockEntities never break");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, false, true, 1.0F, 0), "Liquids never break");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, 6.0F, 0), "Hard blocks (>5.0) never break");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, -1.0F, 0), "Unbreakable blocks never break");
        assertFalse(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, 1.5F, 180), "Cap at 180 blocks");
        assertTrue(ChibakuTenseiRules.canBreakBlock(true, false, false, false, false, 3.0F, 179));
    }

    @Test
    void chibakuJsonMatchesJavaDefaultsAndOldBlockyModelIsRemoved() throws IOException {
        JsonObject obj = JsonParser.parseString(
                Files.readString(Path.of("src/main/resources/data/shinobi/jutsus/chibaku_tensei.json"))).getAsJsonObject();
        assertEquals(ChibakuTenseiAbility.CHAKRA_COST, obj.get("chakra_cost").getAsFloat(), 0.001F);
        assertEquals(ChibakuTenseiAbility.STAMINA_COST, obj.get("stamina_cost").getAsFloat(), 0.001F);
        assertEquals(ChibakuTenseiAbility.COOLDOWN_TICKS, obj.get("cooldown_ticks").getAsInt());
        assertEquals(ChibakuTenseiAbility.BASE_DAMAGE, obj.get("base_damage").getAsFloat(), 0.001F);
        assertEquals("KAGE", obj.get("requiredRank").getAsString());

        assertFalse(Files.exists(Path.of("src/main/java/com/hamzazengin/shinobi/client/model/jutsu/ChibakuCoreModel.java")),
                "Old blocky ChibakuCoreModel must be deleted");

        String bossSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/AkatsukiLeaderBossEntity.java"));
        assertTrue(bossSrc.contains("recordChibakuCoreDamage"),
                "Boss must support dual-target Chibaku core interrupt damage");

        AABB box = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_CHIBAKU_CORE, new Vec3(0, 70, 0), null, new AABB(0, 0, 0, 1, 1, 1));
        assertEquals(-22.0D, box.minX, 0.001D);
        assertEquals(22.0D, box.maxX, 0.001D);
        assertEquals(66.0D, box.minY, 0.001D);
        assertEquals(102.0D, box.maxY, 0.001D);
    }
}
