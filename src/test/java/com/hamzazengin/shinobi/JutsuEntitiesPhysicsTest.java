package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.abilities.jutsus.AdamantineChainsAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KirinAbility;
import com.hamzazengin.shinobi.abilities.jutsus.MudWallAbility;
import com.hamzazengin.shinobi.abilities.jutsus.MysticalPalmAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterBulletAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WindBreakerAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodPrisonAbility;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.FireballJutsuEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuProjectile;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.MudWallEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WaterBulletEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WoodPrisonEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Sub-stage 2.1: Jutsu Entity and Physics Decoupling.
 * Verifies modular entity hierarchy, physics constants, registrations, and ability behavior.
 */
public class JutsuEntitiesPhysicsTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("Verify WaterBulletEntity extends ThrowableItemProjectile")
    public void testWaterBulletHierarchy() {
        assertTrue(ThrowableItemProjectile.class.isAssignableFrom(WaterBulletEntity.class),
                "WaterBulletEntity must extend ThrowableItemProjectile");
    }

    @Test
    @DisplayName("Verify MudWallEntity physical AABB dimensions, health, and duration constants")
    public void testMudWallPhysicsConstants() {
        assertEquals(3.2F, MudWallEntity.DEFAULT_WIDTH, 0.01F);
        assertEquals(2.8F, MudWallEntity.DEFAULT_HEIGHT, 0.01F);
        assertTrue(MudWallEntity.DEFAULT_MAX_HEALTH > 0.0F, "MudWallEntity must have positive health");
        assertTrue(MudWallEntity.DEFAULT_MAX_LIFE > 0, "MudWallEntity must have positive duration limit");
    }

    @Test
    @DisplayName("Verify WoodPrisonEntity cage trap dimensions and duration constants")
    public void testWoodPrisonConstants() {
        assertTrue(WoodPrisonEntity.CAGE_RADIUS > 0.0D);
        assertTrue(WoodPrisonEntity.CAGE_HEIGHT > 0.0D);
        assertTrue(WoodPrisonEntity.DEFAULT_MAX_LIFE > 0);
    }

    @Test
    @DisplayName("Verify ShinobiEntities registers WATER_BULLET, MUD_WALL, and WOOD_PRISON")
    public void testEntityRegistrations() {
        assertEquals("water_bullet", ShinobiEntities.WATER_BULLET.getId().getPath());
        assertEquals("mud_wall", ShinobiEntities.MUD_WALL.getId().getPath());
        assertEquals("wood_prison", ShinobiEntities.WOOD_PRISON.getId().getPath());
    }

    @Test
    @DisplayName("Verify modular jutsu abilities and ShinobiRenderEvents entityRenderers contract")
    public void testAbilityAndRendererContracts() throws NoSuchMethodException {
        assertTrue(Ability.class.isAssignableFrom(WaterBulletAbility.class));
        assertTrue(Ability.class.isAssignableFrom(MudWallAbility.class));
        assertTrue(Ability.class.isAssignableFrom(WoodPrisonAbility.class));
        assertNotNull(ShinobiRenderEvents.class.getDeclaredMethod(
                "entityRenderers", EntityRenderersEvent.RegisterRenderers.class));
    }

    @Test
    @DisplayName("Verify Kawarimi spiral search avoids walls, mastery scales, and requires no logs")
    public void testKawarimiSafeOpenSpaceAndScaling() {
        double dist0 = KawarimiJutsuAbility.getScaledTeleportDistance(0);
        double dist100 = KawarimiJutsuAbility.getScaledTeleportDistance(100);
        assertTrue(dist0 > dist100, "Kawarimi distance must decrease from max (0 mastery) to min (100 mastery)");

        int cd0 = KawarimiJutsuAbility.getScaledCooldownTicks(0);
        int cd100 = KawarimiJutsuAbility.getScaledCooldownTicks(100);
        assertTrue(cd0 > cd100, "Kawarimi cooldown must decrease as mastery increases");

        KawarimiJutsuAbility kawarimi = new KawarimiJutsuAbility();
        assertTrue(kawarimi.getScaledActivationDelay(0) > kawarimi.getScaledActivationDelay(100),
                "Kawarimi cast duration must decrease as mastery increases");

        BlockPos anchor = new BlockPos(10, 64, 10);
        BlockPos openSpot = new BlockPos(12, 64, 10);
        BlockPos found = KawarimiJutsuAbility.findSafeOpenBlockPos(
                pos -> pos.equals(openSpot),
                anchor,
                6
        );
        assertEquals(openSpot, found, "Spiral search must skip blocked anchor and return nearest safe open spot");

        BlockPos none = KawarimiJutsuAbility.findSafeOpenBlockPos(
                pos -> false,
                anchor,
                6
        );
        assertNull(none, "Must return null when no safe open space exists");
    }

    @Test
    @DisplayName("Verify WaterBulletEntity yaw=atan2(-x,z) and pitch=atan2(y,horiz) conventions")
    public void testWaterBulletMotionRotationConvention() {
        assertEquals(0.0F, WaterBulletEntity.computeYawFromMotion(new Vec3(0, 0, 1)), 0.01F);
        assertEquals(-90.0F, WaterBulletEntity.computeYawFromMotion(new Vec3(1, 0, 0)), 0.01F);
        assertEquals(90.0F, WaterBulletEntity.computeYawFromMotion(new Vec3(-1, 0, 0)), 0.01F);
        assertEquals(180.0F, Math.abs(WaterBulletEntity.computeYawFromMotion(new Vec3(0, 0, -1))), 0.01F);
        assertEquals(45.0F, WaterBulletEntity.computePitchFromMotion(new Vec3(0, 1, 1)), 0.01F);
        assertEquals(-45.0F, WaterBulletEntity.computePitchFromMotion(new Vec3(0, -1, 1)), 0.01F);

        assertEquals(FireballJutsuEntity.ENTITY_SIZE, WaterBulletEntity.ENTITY_SIZE, 1.0E-4F);
        assertEquals(FireballJutsuEntity.INITIAL_SCALE, WaterBulletEntity.INITIAL_SCALE, 1.0E-4F);
        assertEquals(FireballJutsuEntity.GROW_SCALE, WaterBulletEntity.GROW_SCALE, 1.0E-4F);
        assertEquals(0.35F, WaterBulletEntity.computeGrowthScale(0.0F), 1.0E-4F);
        assertEquals(1.00F, WaterBulletEntity.computeGrowthScale(10.0F), 1.0E-4F);
        assertEquals(0.65F, WaterBulletEntity.SPLASH_DAMAGE_RATIO, 1.0E-4F);
        assertEquals(0, WaterBulletEntity.extinguishNearbyNormalFires(null, null, 2));
    }

    @Test
    @DisplayName("Verify JutsuCombatHelper.lightningDamage signature and ShadowCloneEntity.areAllies null safety")
    public void testLightningDamageHelperAndAllyNullSafety() throws NoSuchMethodException {
        var method = JutsuCombatHelper.class.getMethod(
                "lightningDamage",
                ServerLevel.class,
                Entity.class,
                LivingEntity.class);
        assertEquals(DamageSource.class, method.getReturnType());

        assertFalse(ShadowCloneEntity.areAllies(null, null),
                "areAllies(null, null) must safely return false");
        assertNull(ShadowCloneEntity.resolveRootOwnerUUID(null),
                "resolveRootOwnerUUID(null) must safely return null");
    }

    @Test
    @DisplayName("Verify assigned Ability subclasses adopt getFinalChakraCost in handleCost")
    public void testAssignedAbilitiesAdoptFinalChakraCost() {
        List<Ability> assignedAbilities = List.of(
                new AdamantineChainsAbility(),
                new BoneDanceAbility(),
                new KawarimiJutsuAbility(),
                new KirinAbility(),
                new MudWallAbility(),
                new MysticalPalmAbility(),
                new RasenshurikenAbility(),
                new WindBreakerAbility(),
                new WoodPrisonAbility()
        );

        NinjaData data = new NinjaData(true);
        data.setRank("KAGE");
        for (Ability ability : assignedAbilities) {
            String requiredClan = ability.getRequiredClanPath();
            data.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID,
                    requiredClan != null && !requiredClan.isBlank() ? requiredClan : "shinobi"));
            data.setMaxChakra(500.0f);
            data.setChakra(500.0f);
            data.setMaxStamina(500.0f);
            data.setStamina(500.0f);
            float expectedCost = ability.getFinalChakraCost(null, data);
            if (ability instanceof MysticalPalmAbility) {
                assertTrue(ability.handleCost(null, data, 0));
                assertTrue(data.getChakra() < 500.0f, "MysticalPalm pulse should consume chakra");
            } else if (!(ability instanceof KawarimiJutsuAbility)) {
                assertTrue(ability.handleCost(null, data, 0),
                        ability.getClass().getSimpleName() + ".handleCost should succeed with ample chakra");
                assertEquals(500.0f - expectedCost, data.getChakra(), 0.01f,
                        ability.getClass().getSimpleName() + " must deduct getFinalChakraCost");
            }
        }
    }

    @Test
    @DisplayName("Verify JutsuCombatHelper.awardMeleeCombatMastery cooldown, initial hit, respawn reset, and melee toggle listeners")
    public void testMeleeCombatMasteryAndToggleCombatEvents() {
        var ninjaData = new NinjaData(true);
        var persistentData = new CompoundTag();
        var abilityId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates");
        String tickKey = "shinobi_eight_gates_last_hit_tick";

        assertFalse(JutsuCombatHelper.awardMeleeCombatMastery(
                null, persistentData, tickKey, abilityId, 5, 20, 2));
        assertFalse(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, null, tickKey, abilityId, 5, 20, 2));
        assertFalse(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, null, abilityId, 5, 20, 2));
        assertFalse(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, tickKey, null, 5, 20, 2));

        assertTrue(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, tickKey, abilityId, 5, 20, 2));
        assertEquals(2, ninjaData.getMastery(abilityId));

        assertFalse(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, tickKey, abilityId, 24, 20, 2));
        assertEquals(2, ninjaData.getMastery(abilityId));

        assertTrue(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, tickKey, abilityId, 25, 20, 2));
        assertEquals(4, ninjaData.getMastery(abilityId));

        assertTrue(JutsuCombatHelper.awardMeleeCombatMastery(
                ninjaData, persistentData, tickKey, abilityId, 3, 20, 2));
        assertEquals(6, ninjaData.getMastery(abilityId));

        assertTrue(Ability.Toggled.class.isAssignableFrom(EightGatesAbility.class));
        assertTrue(Ability.Toggled.class.isAssignableFrom(SharinganAbility.class));
    }

    @Test
    @DisplayName("Verify Water Wall dimensions, pickability, barrier geometry, and Fireball extinguish API")
    public void testWaterWallDimensionsPickabilityAndFireballExtinguish() throws NoSuchMethodException {
        assertEquals(5.2F, JutsuVisualEffectEntity.WATER_WALL_WIDTH, 0.001F);
        assertEquals(3.2F, JutsuVisualEffectEntity.WATER_WALL_HEIGHT, 0.001F);

        Vec3 wallOrigin = new Vec3(10.0D, 64.0D, 10.0D);
        assertTrue(JutsuVisualEffectEntity.isBlockedByWaterWall(
                new Vec3(11.5D, 65.2D, 10.5D), wallOrigin, 3.0D, 2.8D));
        assertFalse(JutsuVisualEffectEntity.isBlockedByWaterWall(
                new Vec3(14.5D, 65.2D, 10.5D), wallOrigin, 3.0D, 2.8D));
        assertFalse(JutsuVisualEffectEntity.isBlockedByWaterWall(
                new Vec3(10.0D, 68.0D, 10.0D), wallOrigin, 3.0D, 2.8D));

        assertNotNull(JutsuVisualEffectEntity.class.getDeclaredMethod("isPickable"));
        assertNotNull(JutsuVisualEffectEntity.class.getDeclaredMethod("canBeCollidedWith", Entity.class));
        assertNotNull(JutsuVisualEffectEntity.class.getDeclaredMethod("getWaterWallBarrierBox"));
        assertNotNull(FireballJutsuEntity.class.getDeclaredMethod("extinguishByWaterWall", ServerLevel.class));
    }

    @Test
    @DisplayName("Verify WaterWallModel emergence finishes by tick 6 regardless of maxLife and WaterBullet implements JutsuProjectile")
    public void testWaterWallModelEmergenceAndWaterProjectileElement() throws NoSuchMethodException {
        net.minecraft.client.model.geom.ModelPart root =
                com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.WaterWallModel.createLayer().bakeRoot();
        com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.WaterWallModel model =
                new com.hamzazengin.shinobi.client.model.jutsu.JutsuVisualModels.WaterWallModel(root);
        net.minecraft.client.model.geom.ModelPart waveBase = root.getChild("wave_base");

        for (int maxLife : new int[]{100, 180, 1000}) {
            model.setupAnim(6.0F, 6.0F / maxLife);
            assertEquals(0.0F, waveBase.y, 0.001F,
                    "WaterWallModel emergence must be 0.0F by tick 6 for maxLife=" + maxLife);
        }

        assertTrue(JutsuProjectile.class.isAssignableFrom(WaterBulletEntity.class),
                "WaterBulletEntity must implement JutsuProjectile");
        assertEquals(ChakraElement.WATER, WaterBulletEntity.class.getDeclaredMethod("getElement").getReturnType() == ChakraElement.class
                ? ChakraElement.WATER : ChakraElement.NONE);
    }
}
