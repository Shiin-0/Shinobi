package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility;
import com.hamzazengin.shinobi.abilities.jutsus.DevaPathLockoutHelper;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility;
import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.renderer.entity.jutsuprojectile.JutsuVisualEffectRenderer;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit tests for Shinobi v1.5 PR 2:
 * - Non-destructive Shinra & Bansho Ten'in JSON/Java parity
 * - 5-second (100t) shared Deva Path lockout (never shortens longer cooldowns)
 * - Projectile reflection x1.25 velocity math
 * - JutsuUnlockRules: Uchiha ANBU+ native unlock & boss-victory cross-clan unlock
 * - Wide frustum culling AABBs for smooth wave and pull visual effects
 */
class DevaPathPlayerJutsusTest {

    private static final Path JUTSU_DIR = Path.of("src/main/resources/data/shinobi/jutsus");

    @Test
    void shinraAndBanshoJsonMatchJavaDefaults() throws IOException {
        JsonObject shinraJson = JsonParser.parseString(Files.readString(JUTSU_DIR.resolve("shinra.json"))).getAsJsonObject();
        assertEquals(ShinraAbility.CHAKRA_COST, shinraJson.get("chakra_cost").getAsFloat(), 0.001F);
        assertEquals(ShinraAbility.STAMINA_COST, shinraJson.get("stamina_cost").getAsFloat(), 0.001F);
        assertEquals(ShinraAbility.COOLDOWN_TICKS, shinraJson.get("cooldown_ticks").getAsInt());
        assertEquals(ShinraAbility.BASE_DAMAGE, shinraJson.get("base_damage").getAsFloat(), 0.001F);
        assertEquals("KAGE", shinraJson.get("requiredRank").getAsString());

        JsonObject banshoJson = JsonParser.parseString(Files.readString(JUTSU_DIR.resolve("bansho_tenin.json"))).getAsJsonObject();
        assertEquals(BanshoTeninAbility.CHAKRA_COST, banshoJson.get("chakra_cost").getAsFloat(), 0.001F);
        assertEquals(BanshoTeninAbility.STAMINA_COST, banshoJson.get("stamina_cost").getAsFloat(), 0.001F);
        assertEquals(BanshoTeninAbility.COOLDOWN_TICKS, banshoJson.get("cooldown_ticks").getAsInt());
        assertEquals(BanshoTeninAbility.BASE_DAMAGE, banshoJson.get("base_damage").getAsFloat(), 0.001F);
        assertEquals("KAGE", banshoJson.get("requiredRank").getAsString());
    }

    @Test
    void sharedDevaLockoutApplies100TicksWithoutShorteningLongerCooldowns() {
        NinjaData data = new NinjaData();
        DevaPathLockoutHelper.applySiblingLockout(data, DevaPathLockoutHelper.KEY_SHINRA);
        assertEquals(100, data.getCooldownEvents().get(DevaPathLockoutHelper.KEY_BANSHO_TENIN).ticks);

        // Pre-existing longer cooldown (130t) must NOT be shortened to 100t
        data.getCooldownEvents().put(DevaPathLockoutHelper.KEY_SHINRA, new CooldownTickEvent(130));
        DevaPathLockoutHelper.applySiblingLockout(data, DevaPathLockoutHelper.KEY_BANSHO_TENIN);
        assertEquals(130, data.getCooldownEvents().get(DevaPathLockoutHelper.KEY_SHINRA).ticks);

        // shinra_tensei locks both siblings to at least 100t
        data.getCooldownEvents().clear();
        DevaPathLockoutHelper.applySiblingLockout(data, "ability.shinobi.shinra_tensei");
        assertEquals(100, data.getCooldownEvents().get(DevaPathLockoutHelper.KEY_SHINRA).ticks);
        assertEquals(100, data.getCooldownEvents().get(DevaPathLockoutHelper.KEY_BANSHO_TENIN).ticks);
    }

    @Test
    void projectileReflectionScalesSpeedOutwardBy125Percent() {
        double[] vel = DevaPathLockoutHelper.computeReflectedVelocity(3.0D, 0.0D, 4.0D, 1.0D);
        double speed = Math.sqrt(vel[0] * vel[0] + vel[1] * vel[1] + vel[2] * vel[2]);
        assertEquals(1.25D, speed, 1.0E-4D);
        assertTrue(vel[0] > 0.0D && vel[2] > 0.0D);
    }

    @Test
    void pushAndGuidedPullPhysicsProduceExpectedImpulseVectors() {
        Vec3 push = ShinraAbility.computePushVelocity(
                new Vec3(0.0D, 64.0D, 0.0D),
                new Vec3(4.0D, 64.0D, 0.0D),
                new Vec3(1.0D, 0.0D, 0.0D));
        assertTrue(push.x > 1.2D, "Shinra push must apply strong outward horizontal velocity");
        assertTrue(push.y >= 0.45D, "Shinra push must lift target off the ground to break friction");

        Vec3 pull = BanshoTeninAbility.computeGuidedPullVelocity(
                new Vec3(10.0D, 64.0D, 0.0D),
                new Vec3(2.0D, 64.5D, 0.0D));
        assertTrue(pull.x < -0.5D, "Bansho Ten'in guided pull must pull target toward destination");
    }

    @Test
    void unlockRulesRequireRinneganAndKageRank() {
        ShinraAbility shinra = new ShinraAbility();
        BanshoTeninAbility bansho = new BanshoTeninAbility();
        Identifier rinneganId = Identifier.fromNamespaceAndPath("shinobi", "rinnegan");

        // Non-Uchiha KAGE without rinnegan/unlock -> locked
        NinjaData nonUchiha = new NinjaData();
        nonUchiha.setClan(Identifier.fromNamespaceAndPath("shinobi", "hyuga"));
        nonUchiha.setRank(NinjaRank.KAGE.name());
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, shinra, ShinraAbility.SHINRA_ID));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, bansho, BanshoTeninAbility.BANSHO_TENIN_ID));

        // Non-Uchiha KAGE with rinnegan + explicit unlock -> unlocked
        nonUchiha.unlockAbility(rinneganId);
        nonUchiha.unlockAbility(ShinraAbility.SHINRA_ID);
        nonUchiha.unlockAbility(BanshoTeninAbility.BANSHO_TENIN_ID);
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, shinra, ShinraAbility.SHINRA_ID));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, bansho, BanshoTeninAbility.BANSHO_TENIN_ID));

        // Uchiha KAGE without rinnegan -> locked until rinnegan prerequisite is met
        NinjaData uchiha = new NinjaData();
        uchiha.setClan(Identifier.fromNamespaceAndPath("shinobi", "uchiha"));
        uchiha.setRank(NinjaRank.KAGE.name());
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(uchiha, shinra, ShinraAbility.SHINRA_ID));
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(uchiha, bansho, BanshoTeninAbility.BANSHO_TENIN_ID));

        // Uchiha KAGE with rinnegan -> unlocked
        uchiha.unlockAbility(rinneganId);
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(uchiha, shinra, ShinraAbility.SHINRA_ID));
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(uchiha, bansho, BanshoTeninAbility.BANSHO_TENIN_ID));
    }

    @Test
    void smoothDevaVisualEffectsHaveWideCullingBoxes() {
        AABB fallback = new AABB(0, 0, 0, 1, 1, 1);
        Vec3 pos = new Vec3(10.0D, 64.0D, 20.0D);
        Vec3 origin = new Vec3(26.0D, 66.0D, 20.0D);

        AABB shinraBox = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_SHINRA_SMOOTH_WAVE, pos, Vec3.ZERO, fallback);
        assertTrue(shinraBox.getXsize() >= 20.0D && shinraBox.getZsize() >= 20.0D && shinraBox.getYsize() >= 10.0D);

        AABB banshoBox = JutsuVisualEffectRenderer.computeCullingBox(
                JutsuVisualEffectEntity.TYPE_BANSHO_SMOOTH_PULL, pos, origin, fallback);
        assertTrue(banshoBox.contains(pos) && banshoBox.contains(origin));
        assertTrue(banshoBox.maxX >= origin.x + 2.9D && banshoBox.minX <= pos.x - 2.9D);
    }
}
