package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.utility.DodgeHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class GameplayPolishAndMechanicsTest {

    @Test
    @DisplayName("Phase 1: DodgeHelper velocity math, eligibility rules, and 2-tick i-frame tracking")
    void testDodgeHelperMechanics() {
        // Looking South (yRot = 0): forward is +Z, left is +X, right is -X, back is -Z
        Vec3 left = DodgeHelper.computeDodgeVelocity(0.0F, DodgeHelper.DodgeDirection.LEFT);
        assertEquals(DodgeHelper.DODGE_HORIZONTAL_SPEED, left.x, 1.0E-4D);
        assertEquals(DodgeHelper.DODGE_VERTICAL_BOOST, left.y, 1.0E-4D);
        assertEquals(0.0D, left.z, 1.0E-4D);

        Vec3 right = DodgeHelper.computeDodgeVelocity(0.0F, DodgeHelper.DodgeDirection.RIGHT);
        assertEquals(-DodgeHelper.DODGE_HORIZONTAL_SPEED, right.x, 1.0E-4D);
        assertEquals(DodgeHelper.DODGE_VERTICAL_BOOST, right.y, 1.0E-4D);
        assertEquals(0.0D, right.z, 1.0E-4D);

        Vec3 back = DodgeHelper.computeDodgeVelocity(0.0F, DodgeHelper.DodgeDirection.BACK);
        assertEquals(0.0D, back.x, 1.0E-4D);
        assertEquals(DodgeHelper.DODGE_VERTICAL_BOOST, back.y, 1.0E-4D);
        assertEquals(-DodgeHelper.DODGE_HORIZONTAL_SPEED, back.z, 1.0E-4D);

        assertTrue(DodgeHelper.canDodge(true, false, false, false, 20.0F, 100L, Long.MIN_VALUE));
        assertFalse(DodgeHelper.canDodge(false, false, false, false, 50.0F, 100L, Long.MIN_VALUE), "Must not dodge mid-air");
        assertFalse(DodgeHelper.canDodge(true, true, false, false, 50.0F, 100L, Long.MIN_VALUE), "Must not dodge underwater");
        assertFalse(DodgeHelper.canDodge(true, false, false, false, 19.9F, 100L, Long.MIN_VALUE), "Needs 20 stamina");
        assertFalse(DodgeHelper.canDodge(true, false, false, false, 50.0F, 129L, 100L), "Must respect 30-tick cooldown");
        assertTrue(DodgeHelper.canDodge(true, false, false, false, 50.0F, 130L, 100L));

        UUID id = UUID.randomUUID();
        DodgeHelper.recordDodge(id, 200L);
        assertTrue(DodgeHelper.hasActiveIFrames(id, 200L));
        assertTrue(DodgeHelper.hasActiveIFrames(id, 202L));
        assertFalse(DodgeHelper.hasActiveIFrames(id, 203L));
        DodgeHelper.clearPlayerState(id);
        assertFalse(DodgeHelper.hasActiveIFrames(id, 200L));
    }

    @Test
    @DisplayName("Phase 2: Juice localization keys and ClientEffectHandler visual paths exist")
    void testJuiceLangKeysAndEffectHandlers() throws IOException {
        String[] requiredKeys = {
                "shinobi.ability.dodge",
                "shinobi.combo.water_lightning",
                "shinobi.combo.earth_lightning",
                "shinobi.combo.wind_fire",
                "shinobi.combo.fire_earth",
                "shinobi.combo.fire_water_clash",
                "shinobi.combo.wind_water",
                "shinobi.combo.earth_water"
        };
        JsonObject en = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/shinobi/lang/en_us.json"))).getAsJsonObject();
        JsonObject tr = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/shinobi/lang/tr_tr.json"))).getAsJsonObject();
        for (String key : requiredKeys) {
            assertTrue(en.has(key), "en_us.json missing key: " + key);
            assertTrue(tr.has(key), "tr_tr.json missing key: " + key);
        }

        String effectHandlerSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/client/events/ClientEffectHandler.java"));
        assertTrue(effectHandlerSrc.contains("\"dodge_dash\""));
        assertTrue(effectHandlerSrc.contains("\"steam_clash\""));
        assertTrue(effectHandlerSrc.contains("\"chakra_activation\""));
    }

    @Test
    @DisplayName("Phase 3: ElementalInteractionHandler supports Fire+Water clash, Wind+Water Mist Wave, and Earth+Water Mud Trap")
    void testElementalSynergyExpansion() throws IOException {
        String handlerSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/events/ElementalInteractionHandler.java"));
        assertTrue(handlerSrc.contains("tryFireWaterClash"));
        assertTrue(handlerSrc.contains("triggerWindWaterMistWave"));
        assertTrue(handlerSrc.contains("triggerEarthWaterMudTrap"));
        assertTrue(handlerSrc.contains("onElementalComboTriggered"));

        String fireballSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/entity/jutsuprojectile/FireballJutsuEntity.java"));
        assertTrue(fireballSrc.contains("tryFireWaterClash"));
    }

    @Test
    @DisplayName("Phase 4: WaterWalkAbility Ledge Vault, Wall Jump math, and PacketHandler registrations")
    void testWallWalkAndPacketRegistrations() throws IOException {
        assertTrue(WaterWalkAbility.shouldLedgeVault(true, false, 0.1D, 1.0F));
        assertFalse(WaterWalkAbility.shouldLedgeVault(true, true, 0.1D, 1.0F));
        assertFalse(WaterWalkAbility.shouldLedgeVault(false, false, 0.1D, 1.0F));
        assertFalse(WaterWalkAbility.shouldLedgeVault(true, false, 0.1D, 0.0F));

        Vec3 jumpVel = WaterWalkAbility.computeWallJumpVelocity(new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D));
        assertTrue(jumpVel.x > 0.5D, "Wall jump should push away from wall normal");
        assertEquals(WaterWalkAbility.WALL_JUMP_VERTICAL_SPEED, jumpVel.y, 1.0E-4D);

        UUID id = UUID.randomUUID();
        assertTrue(WaterWalkAbility.canWallJump(id, 50L, WaterWalkAbility.WALL_JUMP_STAMINA_COST));
        assertFalse(WaterWalkAbility.canWallJump(id, 50L, WaterWalkAbility.WALL_JUMP_STAMINA_COST - 0.1F));
        WaterWalkAbility.recordWallJump(id, 50L);
        assertFalse(WaterWalkAbility.canWallJump(id, 59L, 50.0F));
        assertTrue(WaterWalkAbility.canWallJump(id, 60L, 50.0F));
        WaterWalkAbility.clearWallJumpState(id);

        String packetHandlerSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/network/PacketHandler.java"));
        assertTrue(packetHandlerSrc.contains("ServerDodgePacket.TYPE"));
        assertTrue(packetHandlerSrc.contains("ServerWallJumpPacket.TYPE"));
    }
}
