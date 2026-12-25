package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Automated unit tests for the Water->Wall transition fix, wall-base wall-jump guard,
 * and 8-language NeoForge ConfigurationScreen translation keys.
 */
class WaterToWallAndConfigTest {

    @Test
    void wallJumpBlockedOnGroundOrWaterSurfaceAndAllowedWhileClimbingAboveSurface() {
        Assertions.assertFalse(WaterWalkAbility.isEligibleForWallJump(true, false, true, false),
                "Wall-jump must not trigger when standing on ground");
        Assertions.assertFalse(WaterWalkAbility.isEligibleForWallJump(false, true, true, false),
                "Wall-jump must not trigger when standing on water surface");
        Assertions.assertFalse(WaterWalkAbility.isEligibleForWallJump(false, true, true, true),
                "Wall-jump must not trigger while water surface flag is active");
        Assertions.assertFalse(WaterWalkAbility.isEligibleForWallJump(false, false, false, true),
                "Wall-jump must not trigger when not clinging to a wall");
        Assertions.assertFalse(WaterWalkAbility.isEligibleForWallJump(false, false, true, false),
                "Wall-jump must not trigger at the base of a wall (< 0.35 block clearance)");
        Assertions.assertTrue(WaterWalkAbility.isEligibleForWallJump(false, false, true, true),
                "Wall-jump should trigger when clinging to a wall above ground and water surfaces");
    }

    @Test
    void wallWalkActiveAllowsTransitionFromWaterSurfaceWhenNotSubmerged() {
        Assertions.assertTrue(WaterWalkAbility.isWallWalkActive(true, false, false, true),
                "Wall walking must activate when touching a valid wall and not submerged");
        Assertions.assertFalse(WaterWalkAbility.isWallWalkActive(true, false, true, true),
                "Wall walking must stay disabled when genuinely submerged in water");
        Assertions.assertFalse(WaterWalkAbility.isWallWalkActive(true, true, false, true),
                "Wall walking must detach while sneaking");
    }

    @Test
    void configTitleAndCategoriesExistInEnglishAndTurkish() throws IOException {
        String[] required = {
                "shinobi.configuration.title",
                "shinobi.configuration.section.shinobi.client.toml",
                "shinobi.configuration.section.shinobi.server.toml",
                "shinobi.configuration.server",
                "shinobi.configuration.client",
                "shinobi.configuration.ui",
                "shinobi.configuration.player",
                "shinobi.configuration.energy_bars",
                "shinobi.configuration.dodge",
                "shinobi.configuration.double_jump",
                "shinobi.configuration.ambush",
                "shinobi.configuration.ai",
                "shinobi.configuration.clones",
                "shinobi.configuration.jutsu",
                "shinobi.configuration.weapons",
                "shinobi.configuration.squad",
                "shinobi.configuration.duel"
        };
        for (String locale : new String[]{"en_us", "tr_tr"}) {
            Path p = Path.of("src/main/resources/assets/shinobi/lang/" + locale + ".json");
            JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : required) {
                Assertions.assertTrue(obj.has(key) && !obj.get(key).getAsString().isBlank(),
                        "Missing or blank key " + key + " in " + locale + ".json");
            }
        }
    }
}
