package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.ShadowCloneRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.UchihaGuardianBossRenderer;
import com.hamzazengin.shinobi.client.renderer.entity.layers.ArmoredSusanooLayer;
import com.hamzazengin.shinobi.entity.ai.NinjaJutsuProfile;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.worldgen.UchihaShrinePostProcessor;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.renderstate.RenderStateExtensions;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Behavioral unit tests for {@link UchihaGuardianBossEntity},
 * {@link UchihaGuardianBossRenderer}, and {@link UchihaShrinePostProcessor}.
 */
public class UchihaGuardianBossTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("UchihaGuardianBossEntity attributes, profile, duel gating, and phase transitions behave deterministically")
    public void testAttributesProfileDuelGatingAndPhaseTransitions() {
        assertEquals(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan"), UchihaGuardianBossEntity.SHARINGAN_ID);
        assertEquals(32.0D, UchihaGuardianBossEntity.BOSS_PARTICIPATION_RADIUS, 0.0001D);
        assertEquals(150, UchihaGuardianBossEntity.SHARINGAN_MASTERY_BONUS);

        AttributeSupplier attrs = UchihaGuardianBossEntity.createAttributes().build();
        assertEquals(260.0D, attrs.getBaseValue(Attributes.MAX_HEALTH), 0.0001D);
        assertEquals(0.36D, attrs.getBaseValue(Attributes.MOVEMENT_SPEED), 0.0001D);
        assertEquals(9.0D, attrs.getBaseValue(Attributes.ATTACK_DAMAGE), 0.0001D);
        assertEquals(0.45D, attrs.getBaseValue(Attributes.KNOCKBACK_RESISTANCE), 0.0001D);
        assertEquals(38.0D, attrs.getBaseValue(Attributes.FOLLOW_RANGE), 0.0001D);

        NinjaJutsuProfile profile = UchihaGuardianBossEntity.createUchihaBossProfile();
        assertTrue(profile.isFireballEnabled());
        assertTrue(profile.isKawarimiEnabled());
        assertEquals(32, profile.getGlobalCooldownTicks());
        assertEquals(7, profile.getHandSealWindupTicks());

        // Progressive Susanoo thresholds: <=75% Ribcage (stage 1), <=40% Armored (stage 2)
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(260.0F, 260.0F, 0));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(195.01F, 260.0F, 0));
        assertTrue(UchihaGuardianBossEntity.shouldTriggerRibcage(195.0F, 260.0F, 0));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(150.0F, 260.0F, 1));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(100.0F, 260.0F, 2));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerRibcage(0.0F, 0.0F, 0));

        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(260.0F, 260.0F, 0));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(104.01F, 260.0F, 1));
        assertTrue(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(104.0F, 260.0F, 1));
        assertTrue(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(80.0F, 260.0F, 0));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(80.0F, 260.0F, 2));
        assertFalse(UchihaGuardianBossEntity.shouldTriggerArmoredSusanoo(0.0F, 0.0F, 0));

        // Protected friendlies & duel gating
        assertTrue(UchihaGuardianBossEntity.isProtectedFriendlyClass(VillageNinjaEntity.class));
        assertTrue(UchihaGuardianBossEntity.isProtectedFriendlyClass(ShinobiVillagerEntity.class));
        assertTrue(UchihaGuardianBossEntity.isProtectedFriendlyClass(ChuninChampionEntity.class));
        assertTrue(UchihaGuardianBossEntity.isProtectedFriendlyClass(SageTrialBossEntity.class));
        assertTrue(UchihaGuardianBossEntity.isProtectedFriendlyClass(UchihaGuardianBossEntity.class));
        assertFalse(UchihaGuardianBossEntity.canAttackTargetClass(VillageNinjaEntity.class, true));
        assertFalse(UchihaGuardianBossEntity.canAttackTargetClass(Player.class, false));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(Player.class, true));
        assertFalse(UchihaGuardianBossEntity.canAttackTargetClass(ShadowCloneEntity.class, false));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(ShadowCloneEntity.class, true));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(RogueNinjaEntity.class, false));
        assertTrue(UchihaGuardianBossEntity.canAttackTargetClass(AkatsukiNinjaEntity.class, false));
        assertFalse(UchihaGuardianBossEntity.isValidHostileTarget(null));
        assertFalse(UchihaGuardianBossEntity.shouldClearTargetOutsideDuel(null, false));
    }

    @Test
    @DisplayName("Susanoo damage reduction scales across Stage 0 (0%), Stage 1 Ribcage (25%), and Stage 2 Armored (40%)")
    public void testSusanooDamageReductionAndSharinganMasteryBonus() {
        assertEquals(0.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(0.0F, 2), 0.0001F);
        assertEquals(0.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(-5.0F, 1), 0.0001F);
        assertEquals(100.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, 0), 0.0001F);
        assertEquals(75.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, 1), 0.0001F);
        assertEquals(60.0F, UchihaGuardianBossEntity.applySusanooDamageReduction(100.0F, 2), 0.0001F);

        Identifier uchihaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        Identifier hyugaClan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");

        assertEquals(150, UchihaGuardianBossEntity.computeSharinganMasteryBonus(uchihaClan, false));
        assertEquals(150, UchihaGuardianBossEntity.computeSharinganMasteryBonus(hyugaClan, true));
        assertEquals(150, UchihaGuardianBossEntity.computeSharinganMasteryBonus(null, true));
        assertEquals(0, UchihaGuardianBossEntity.computeSharinganMasteryBonus(hyugaClan, false));
        assertEquals(0, UchihaGuardianBossEntity.computeSharinganMasteryBonus(null, false));
    }

    @Test
    @DisplayName("UchihaGuardianBossRenderer uses non-AvatarRenderState and reflects Mangekyo Sharingan + progressive Susanoo")
    public void testBossRenderStateData() {
        // Regression guard: boss render state MUST NOT extend AvatarRenderState or EntityRenderDispatcher hijacks it to Steve
        assertTrue(HumanoidRenderState.class.isAssignableFrom(UchihaGuardianBossRenderer.UchihaBossRenderState.class));
        assertFalse(AvatarRenderState.class.isAssignableFrom(UchihaGuardianBossRenderer.UchihaBossRenderState.class));

        Identifier expectedEye = SharinganAbility.SharinganStage.MANGEKYOU.getTexture();

        ShinobiRenderEvents.NinjaRenderStateData stageZero = UchihaGuardianBossRenderer.createBossRenderStateData(0);
        assertTrue(stageZero.hasSharingan());
        assertEquals(expectedEye, stageZero.eyeTexture());
        assertFalse(stageZero.hasSusanooRibcage());
        assertFalse(stageZero.hasArmoredSusanoo());

        ShinobiRenderEvents.NinjaRenderStateData stageOne = UchihaGuardianBossRenderer.createBossRenderStateData(1);
        assertTrue(stageOne.hasSharingan());
        assertEquals(expectedEye, stageOne.eyeTexture());
        assertTrue(stageOne.hasSusanooRibcage());
        assertFalse(stageOne.hasArmoredSusanoo());

        ShinobiRenderEvents.NinjaRenderStateData stageTwo = UchihaGuardianBossRenderer.createBossRenderStateData(2);
        assertTrue(stageTwo.hasSharingan());
        assertEquals(expectedEye, stageTwo.eyeTexture());
        assertFalse(stageTwo.hasSusanooRibcage());
        assertTrue(stageTwo.hasArmoredSusanoo());

        // Verify ArmoredSusanooLayer.shouldRender works cleanly with UchihaBossRenderState
        UchihaGuardianBossRenderer.UchihaBossRenderState bossState = new UchihaGuardianBossRenderer.UchihaBossRenderState();
        bossState.setRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY, stageOne);
        assertFalse(ArmoredSusanooLayer.shouldRender(bossState));
        bossState.setRenderData(ShinobiRenderEvents.NINJA_RENDER_DATA_KEY, stageTwo);
        assertTrue(ArmoredSusanooLayer.shouldRender(bossState));
        assertFalse(ArmoredSusanooLayer.shouldRender(null));
    }

    @Test
    @DisplayName("UchihaShrinePostProcessor matches uchiha_shrine pieces and prevents duplicate boss spawns")
    public void testShrinePostProcessorPieceMatchingAndDedup() {
        assertFalse(UchihaShrinePostProcessor.isShrinePiece(null));

        StructurePoolElement shrineElement = StructurePoolElement
                .single("shinobi:uchiha_shrine")
                .apply(StructureTemplatePool.Projection.RIGID);
        StructurePoolElement courtyardElement = StructurePoolElement
                .single("shinobi:uchiha_courtyard")
                .apply(StructureTemplatePool.Projection.RIGID);
        StructurePoolElement emptyElement = StructurePoolElement
                .empty()
                .apply(StructureTemplatePool.Projection.RIGID);

        BoundingBox box = new BoundingBox(0, 64, 0, 36, 91, 36);
        PoolElementStructurePiece shrinePiece = new PoolElementStructurePiece(
                null, shrineElement, BlockPos.ZERO, 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING);
        PoolElementStructurePiece courtyardPiece = new PoolElementStructurePiece(
                null, courtyardElement, BlockPos.ZERO, 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING);
        PoolElementStructurePiece emptyPiece = new PoolElementStructurePiece(
                null, emptyElement, BlockPos.ZERO, 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING);

        assertTrue(UchihaShrinePostProcessor.isShrinePiece(shrinePiece));
        assertFalse(UchihaShrinePostProcessor.isShrinePiece(courtyardPiece));
        assertFalse(UchihaShrinePostProcessor.isShrinePiece(emptyPiece));

        AtomicReference<AABB> capturedBox = new AtomicReference<>();
        AtomicBoolean getLevelCalled = new AtomicBoolean(false);
        AtomicBoolean bossPresent = new AtomicBoolean(true);

        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getMinY" -> {
                            return -64;
                        }
                        case "getMaxY" -> {
                            return 320;
                        }
                        case "getBlockState" -> {
                            BlockPos p = (BlockPos) args[0];
                            return p.getY() <= 69 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        }
                        case "getEntitiesOfClass" -> {
                            capturedBox.set((AABB) args[1]);
                            return bossPresent.get() ? List.<Object>of(new Object()) : Collections.emptyList();
                        }
                        case "getLevel" -> {
                            getLevelCalled.set(true);
                            throw new AssertionError("getLevel() must not be called when an existing boss is present");
                        }
                        default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                    }
                });

        BoundingBox chunkBox = new BoundingBox(16, 60, 16, 31, 95, 31);
        UchihaShrinePostProcessor.maybeSpawnUchihaBoss(level, box, chunkBox);
        assertFalse(getLevelCalled.get());
        assertNotNull(capturedBox.get());
        assertEquals(18 - 14.0D, capturedBox.get().minX, 0.001D);
        assertEquals(18 + 1 + 14.0D, capturedBox.get().maxX, 0.001D);

        // Outside chunkBox exits immediately before checking entities or getLevel
        capturedBox.set(null);
        BoundingBox outsideChunk = new BoundingBox(0, 60, 0, 15, 95, 15);
        UchihaShrinePostProcessor.maybeSpawnUchihaBoss(level, box, outsideChunk);
        assertNull(capturedBox.get());
        assertFalse(getLevelCalled.get());
    }

    @Test
    @DisplayName("All 4 bosses expose dedicated custom SoundEvents and distinct boss sound IDs")
    public void testDedicatedBossSoundEventsAndOverrides() throws NoSuchMethodException {
        List<DeferredHolder<SoundEvent, SoundEvent>> bossHolders = List.of(
                ShinobiSounds.UCHIHA_BOSS_AMBIENT,
                ShinobiSounds.UCHIHA_BOSS_HURT,
                ShinobiSounds.UCHIHA_BOSS_DEATH,
                ShinobiSounds.UCHIHA_BOSS_CHALLENGE,
                ShinobiSounds.UCHIHA_BOSS_SUSANOO,
                ShinobiSounds.SAGE_BOSS_AMBIENT,
                ShinobiSounds.SAGE_BOSS_HURT,
                ShinobiSounds.SAGE_BOSS_DEATH,
                ShinobiSounds.SAGE_BOSS_ROAR,
                ShinobiSounds.AKATSUKI_BOSS_AMBIENT,
                ShinobiSounds.AKATSUKI_BOSS_HURT,
                ShinobiSounds.AKATSUKI_BOSS_DEATH,
                ShinobiSounds.CHUNIN_BOSS_AMBIENT,
                ShinobiSounds.CHUNIN_BOSS_HURT,
                ShinobiSounds.CHUNIN_BOSS_DEATH
        );

        Set<Identifier> uniqueIds = new HashSet<>();
        for (DeferredHolder<SoundEvent, SoundEvent> holder : bossHolders) {
            assertNotNull(holder, "Boss SoundEvent holder must not be null");
            assertNotNull(holder.getId(), "Boss SoundEvent ID must not be null");
            assertTrue(holder.getId().getPath().startsWith("boss."),
                    "Boss SoundEvent path must start with boss.: " + holder.getId());
            assertTrue(uniqueIds.add(holder.getId()),
                    "Duplicate boss SoundEvent ID detected: " + holder.getId());
        }
        assertEquals(15, uniqueIds.size());

        // Verify all 4 boss entity classes override ambient, hurt, and death sound methods
        for (Class<?> bossClass : List.of(
                UchihaGuardianBossEntity.class,
                SageTrialBossEntity.class,
                AkatsukiNinjaEntity.class,
                ChuninChampionEntity.class)) {
            assertEquals(bossClass, bossClass.getDeclaredMethod("getAmbientSound").getDeclaringClass(),
                    bossClass.getSimpleName() + " must override getAmbientSound()");
            assertEquals(bossClass, bossClass.getDeclaredMethod("getHurtSound", DamageSource.class).getDeclaringClass(),
                    bossClass.getSimpleName() + " must override getHurtSound(DamageSource)");
            assertEquals(bossClass, bossClass.getDeclaredMethod("getDeathSound").getDeclaringClass(),
                    bossClass.getSimpleName() + " must override getDeathSound()");
        }
    }

    @Test
    @DisplayName("ShinobiRenderEvents.registerRenderStateModifiers runs cleanly and boss/clone renderers populate NINJA_RENDER_DATA_KEY in extractRenderState")
    public void testRenderStateModifiersRegisteredForBossAndShadowClone() throws Exception {
        RegisterRenderStateModifiersEvent event = new RegisterRenderStateModifiersEvent();
        assertDoesNotThrow(() -> ShinobiRenderEvents.registerRenderStateModifiers(event));

        String uchihaRendererSrc = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/hamzazengin/shinobi/client/renderer/entity/UchihaGuardianBossRenderer.java"));
        assertTrue(uchihaRendererSrc.contains("NINJA_RENDER_DATA_KEY"),
                "UchihaGuardianBossRenderer must populate NINJA_RENDER_DATA_KEY in extractRenderState");

        String cloneRendererSrc = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/hamzazengin/shinobi/client/renderer/entity/ShadowCloneRenderer.java"));
        assertTrue(cloneRendererSrc.contains("NINJA_RENDER_DATA_KEY"),
                "ShadowCloneRenderer must populate NINJA_RENDER_DATA_KEY in extractRenderState");
    }
}
