package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.TsukuyomiAbility;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.gui.ShinobiInGameGUI;
import com.hamzazengin.shinobi.client.gui.tabs.JutsuTab;
import com.hamzazengin.shinobi.client.renderer.ShinobiRenderEvents;
import com.hamzazengin.shinobi.client.renderer.entity.ShadowCloneRenderer;
import com.hamzazengin.shinobi.events.PlayerEvents;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class P2DojutsuAndRinneganTest {

    private static final Identifier UCHIHA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
    private static final Identifier HYUGA_CLAN = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static NinjaData createAwakenedUchihaKageData() {
        NinjaData data = new NinjaData(true);
        data.forceSetClan(UCHIHA_CLAN);
        data.setRank(NinjaRank.KAGE.name());
        data.unlockAbility(RinneganAbility.SHARINGAN_ID);
        data.unlockAbility(RinneganAbility.ARMORED_SUSANOO_ID);
        data.setMastery(RinneganAbility.SHARINGAN_ID, SharinganAbility.SharinganStage.MANGEKYOU.getMinMastery());
        data.setMastery(RinneganAbility.ARMORED_SUSANOO_ID, RinneganAbility.REQUIRED_ARMORED_SUSANOO_MASTERY);
        data.setBossesDefeated(RinneganAbility.REQUIRED_BOSSES_DEFEATED);
        data.setSRankMissionsCompleted(RinneganAbility.REQUIRED_S_RANK_MISSIONS);
        return data;
    }

    @Test
    @DisplayName("Uchiha-only Rinnegan awakening enforces all 6 endgame criteria")
    void testUchihaOnlyRinneganAwakeningCriteria() {
        assertFalse(RinneganAbility.canAwakenRinnegan(null));

        NinjaData valid = createAwakenedUchihaKageData();
        assertTrue(RinneganAbility.canAwakenRinnegan(valid), "All 6 criteria satisfied should allow Rinnegan awakening");

        // 1. Non-Uchiha clan rejected even with identical stats
        NinjaData hyuga = createAwakenedUchihaKageData();
        hyuga.forceSetClan(HYUGA_CLAN);
        assertFalse(RinneganAbility.canAwakenRinnegan(hyuga), "Non-Uchiha must not awaken Rinnegan");

        NinjaData noClan = createAwakenedUchihaKageData();
        noClan.forceSetClan(null);
        assertFalse(RinneganAbility.canAwakenRinnegan(noClan), "Null clan must not awaken Rinnegan");

        // 2. Non-Kage rank rejected
        NinjaData anbu = createAwakenedUchihaKageData();
        anbu.setRank(NinjaRank.ANBU.name());
        assertFalse(RinneganAbility.canAwakenRinnegan(anbu), "ANBU rank must not awaken Rinnegan");

        // 3. Sharingan mastery below Mangekyou (700) rejected
        NinjaData lowSharingan = createAwakenedUchihaKageData();
        lowSharingan.setMastery(RinneganAbility.SHARINGAN_ID, 699);
        assertFalse(RinneganAbility.canAwakenRinnegan(lowSharingan), "Sharingan < 700 mastery must fail");

        // 4. Armored Susanoo mastery below 350 rejected
        NinjaData lowSusanoo = createAwakenedUchihaKageData();
        lowSusanoo.setMastery(RinneganAbility.ARMORED_SUSANOO_ID, 349);
        assertFalse(RinneganAbility.canAwakenRinnegan(lowSusanoo), "Armored Susanoo < 350 mastery must fail");

        // 5. Bosses defeated below 3 rejected
        NinjaData fewBosses = createAwakenedUchihaKageData();
        fewBosses.setBossesDefeated(2);
        assertFalse(RinneganAbility.canAwakenRinnegan(fewBosses), "< 3 bosses defeated must fail");

        // 6. S-Rank missions below 1 rejected
        NinjaData noSRank = createAwakenedUchihaKageData();
        noSRank.setSRankMissionsCompleted(0);
        assertFalse(RinneganAbility.canAwakenRinnegan(noSRank), "0 S-rank missions must fail");
    }

    @Test
    @DisplayName("RinneganAbility metadata, unlock rules, toggle lifecycle, and mutual exclusion")
    void testRinneganAbilityContractAndMutualExclusion() {
        RinneganAbility rinnegan = new RinneganAbility();
        rinnegan.setRegistryName(RinneganAbility.RINNEGAN_ID);

        assertEquals(RinneganAbility.RINNEGAN_ID, ShinobiAbilities.RINNEGAN.getId());
        assertEquals(Ability.ActivationType.TOGGLE, rinnegan.activationType());
        assertTrue(rinnegan.isDojutsu());
        assertFalse(rinnegan.isWheelEquippable());
        assertFalse(rinnegan instanceof Ability.Cooldown, "Rinnegan should not impose a toggle cooldown");
        assertEquals(0, rinnegan.getDefaultCooldown());
        assertEquals(NinjaRank.KAGE, rinnegan.getDefaultRequiredRank());
        assertEquals("uchiha", rinnegan.getRequiredClanPath());
        assertFalse(rinnegan.requiresScroll());
        assertEquals(List.of(RinneganAbility.SHARINGAN_ID, RinneganAbility.ARMORED_SUSANOO_ID), rinnegan.getPrerequisites());
        assertEquals(350, rinnegan.getRequiredMastery());

        NinjaData unawakened = createAwakenedUchihaKageData();
        unawakened.setBossesDefeated(1);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(unawakened, rinnegan, RinneganAbility.RINNEGAN_ID));
        assertFalse(rinnegan.canActivate(null, unawakened));

        NinjaData awakened = createAwakenedUchihaKageData();
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(awakened, rinnegan, RinneganAbility.RINNEGAN_ID));
        assertTrue(rinnegan.canActivate(null, awakened));

        // Mutual exclusion: activating Rinnegan deactivates Sharingan & Byakugan
        awakened.setChakra(100.0F);
        awakened.getToggleAbilityData().addAbility(RinneganAbility.SHARINGAN_ID);
        awakened.getToggleAbilityData().addAbility(RinneganAbility.BYAKUGAN_ID);
        assertTrue(rinnegan.handleCost(null, awakened, 0));
        assertFalse(awakened.getToggleAbilityData().hasToggleAbility(RinneganAbility.SHARINGAN_ID));
        assertFalse(awakened.getToggleAbilityData().hasToggleAbility(RinneganAbility.BYAKUGAN_ID));

        assertTrue(awakened.getToggleAbilityData().addAbilityStarted(null, awakened, rinnegan));
        assertTrue(RinneganAbility.isRinneganActive(awakened));
        assertEquals(1, awakened.getToggleAbilityData().incrementAbilityTicks(RinneganAbility.RINNEGAN_ID));

        float beforeDrain = awakened.getChakra();
        assertTrue(rinnegan.handleCost(null, awakened, 0));
        assertEquals(beforeDrain - rinnegan.getTickChakraCost(awakened), awakened.getChakra(), 0.01F);

        // Mutual exclusion: activating Sharingan deactivates Rinnegan & Byakugan
        awakened.getToggleAbilityData().addAbility(RinneganAbility.BYAKUGAN_ID);
        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(RinneganAbility.SHARINGAN_ID);
        assertTrue(sharingan.handleCost(null, awakened, 0));
        assertFalse(RinneganAbility.isRinneganActive(awakened));
        assertFalse(awakened.getToggleAbilityData().hasToggleAbility(RinneganAbility.BYAKUGAN_ID));

        // Mutual exclusion: activating Byakugan deactivates Sharingan & Rinnegan
        NinjaData hyuga = new NinjaData(true);
        hyuga.forceSetClan(HYUGA_CLAN);
        hyuga.setRank(NinjaRank.GENIN.name());
        hyuga.setChakra(100.0F);
        hyuga.getToggleAbilityData().addAbility(RinneganAbility.SHARINGAN_ID);
        hyuga.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(RinneganAbility.BYAKUGAN_ID);
        assertTrue(byakugan.handleCost(null, hyuga, 0));
        assertFalse(hyuga.getToggleAbilityData().hasToggleAbility(RinneganAbility.SHARINGAN_ID));
        assertFalse(hyuga.getToggleAbilityData().hasToggleAbility(RinneganAbility.RINNEGAN_ID));
    }

    @Test
    @DisplayName("Amaterasu and Tsukuyomi allow activation with active Rinnegan + Mangekyou unlocked")
    void testAmaterasuAndTsukuyomiRinneganCompatibility() {
        AmaterasuAbility amaterasu = new AmaterasuAbility();
        amaterasu.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "amaterasu"));
        TsukuyomiAbility tsukuyomi = new TsukuyomiAbility();
        tsukuyomi.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "tsukuyomi"));

        NinjaData data = createAwakenedUchihaKageData();
        assertFalse(data.isSharinganActive());
        assertFalse(RinneganAbility.isRinneganActive(data));
        assertFalse(amaterasu.canActivate(null, data), "Amaterasu must fail with neither eye active");
        assertFalse(tsukuyomi.canActivate(null, data), "Tsukuyomi must fail with neither eye active");

        // Rinnegan active WITHOUT Mangekyou unlocked must still fail
        NinjaData noMangekyou = createAwakenedUchihaKageData();
        noMangekyou.setMastery(RinneganAbility.SHARINGAN_ID, 450);
        noMangekyou.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        assertFalse(amaterasu.canActivate(null, noMangekyou));
        assertFalse(tsukuyomi.canActivate(null, noMangekyou));

        // Rinnegan active WITH Mangekyou unlocked succeeds even if Sharingan is not active
        data.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        assertTrue(amaterasu.canActivate(null, data), "Amaterasu should activate with Rinnegan + Mangekyou");
        assertTrue(tsukuyomi.canActivate(null, data), "Tsukuyomi should activate with Rinnegan + Mangekyou");
    }

    @Test
    @DisplayName("Preta Path damage reduction and chakra absorption math")
    void testPretaPathMath() {
        assertEquals(0.35F, RinneganAbility.PRETA_ABSORB_FRACTION, 1.0E-5F);
        assertEquals(3.0F, RinneganAbility.PRETA_CHAKRA_MULTIPLIER, 1.0E-5F);
        assertEquals(40, RinneganAbility.PRETA_COOLDOWN_TICKS);

        assertEquals(6.5F, RinneganAbility.computePretaReducedDamage(10.0F), 1.0E-4F);
        assertEquals(10.5F, RinneganAbility.computePretaAbsorbedChakra(10.0F), 1.0E-4F);

        assertEquals(0.0F, RinneganAbility.computePretaReducedDamage(0.0F), 1.0E-5F);
        assertEquals(0.0F, RinneganAbility.computePretaReducedDamage(-5.0F), 1.0E-5F);
        assertEquals(0.0F, RinneganAbility.computePretaAbsorbedChakra(0.0F), 1.0E-5F);
        assertEquals(0.0F, RinneganAbility.computePretaAbsorbedChakra(-5.0F), 1.0E-5F);
    }

    @Test
    @DisplayName("Shinra Tensei and Rinnegan enforce Uchiha clan gate and Rinnegan toggle")
    void testShinraTenseiRinneganAndClanGate() {
        Identifier shinraId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra_tensei");
        ShinraTenseiAbility shinra = new ShinraTenseiAbility();
        shinra.setRegistryName(shinraId);

        assertEquals("uchiha", shinra.getRequiredClanPath());
        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(RinneganAbility.RINNEGAN_ID));
        assertTrue(JutsuUnlockRules.isClanRestrictedJutsu(shinraId));
        Identifier shinraPushId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra");
        Identifier banshoId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "bansho_tenin");
        assertEquals(List.of(shinraPushId, banshoId), shinra.getPrerequisites());

        NinjaData data = createAwakenedUchihaKageData();
        data.unlockAbility(shinraPushId);
        data.unlockAbility(banshoId);
        assertTrue(JutsuUnlockRules.checkAbilityUnlocked(data, shinra, shinraId));
        assertFalse(shinra.canActivate(null, data), "Shinra Tensei must fail when Rinnegan is not active");

        data.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        assertTrue(shinra.canActivate(null, data), "Shinra Tensei should activate when Kage Uchiha has Rinnegan active");

        NinjaData nonUchiha = createAwakenedUchihaKageData();
        nonUchiha.forceSetClan(HYUGA_CLAN);
        nonUchiha.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        assertFalse(JutsuUnlockRules.checkAbilityUnlocked(nonUchiha, shinra, shinraId),
                "Non-Uchiha must not unlock Shinra Tensei");
        assertFalse(shinra.canActivate(null, nonUchiha),
                "Non-Uchiha must not activate Shinra Tensei");
    }

    @Test
    @DisplayName("Sharingan active defense dodge chances, genjutsu counter stages, and cooldown helper")
    void testSharinganActiveDefenseHelpers() {
        assertEquals(30, SharinganAbility.SHARINGAN_DODGE_COOLDOWN_TICKS);
        assertEquals(60, SharinganAbility.SHARINGAN_GENJUTSU_COOLDOWN_TICKS);

        assertEquals(0.0F, SharinganAbility.getDodgeChanceForStage(null), 1.0E-5F);
        assertEquals(0.12F, SharinganAbility.getDodgeChanceForStage(SharinganAbility.SharinganStage.ONE_TOMOE), 1.0E-5F);
        assertEquals(0.20F, SharinganAbility.getDodgeChanceForStage(SharinganAbility.SharinganStage.TWO_TOMOE), 1.0E-5F);
        assertEquals(0.28F, SharinganAbility.getDodgeChanceForStage(SharinganAbility.SharinganStage.THREE_TOMOE), 1.0E-5F);
        assertEquals(0.35F, SharinganAbility.getDodgeChanceForStage(SharinganAbility.SharinganStage.MANGEKYOU), 1.0E-5F);

        assertFalse(SharinganAbility.supportsGenjutsuCounter(null));
        assertFalse(SharinganAbility.supportsGenjutsuCounter(SharinganAbility.SharinganStage.ONE_TOMOE));
        assertFalse(SharinganAbility.supportsGenjutsuCounter(SharinganAbility.SharinganStage.TWO_TOMOE));
        assertTrue(SharinganAbility.supportsGenjutsuCounter(SharinganAbility.SharinganStage.THREE_TOMOE));
        assertTrue(SharinganAbility.supportsGenjutsuCounter(SharinganAbility.SharinganStage.MANGEKYOU));

        Map<UUID, Long> cooldownMap = new ConcurrentHashMap<>();
        UUID id = UUID.randomUUID();
        assertTrue(PlayerEvents.isDojutsuCooldownReady(cooldownMap, id, 100L, 30));
        cooldownMap.put(id, 100L);
        assertFalse(PlayerEvents.isDojutsuCooldownReady(cooldownMap, id, 129L, 30));
        assertTrue(PlayerEvents.isDojutsuCooldownReady(cooldownMap, id, 130L, 30));
    }

    @Test
    @DisplayName("G-key cycling, ShadowCloneRenderer Rinnegan state, and Rinnegan vignette suppression")
    void testDojutsuCyclingAndVisuals() {
        RinneganAbility rinnegan = new RinneganAbility();
        rinnegan.setRegistryName(RinneganAbility.RINNEGAN_ID);
        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(RinneganAbility.SHARINGAN_ID);
        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(RinneganAbility.BYAKUGAN_ID);
        List<Ability> candidates = List.of(byakugan, sharingan, rinnegan);

        NinjaData data = createAwakenedUchihaKageData();
        // Both rinnegan and sharingan unlocked; cycle: none -> rinnegan -> sharingan -> sharingan (off)
        assertEquals(RinneganAbility.RINNEGAN_ID, ShinobiAbilities.resolveNextDojutsuForCycle(candidates, data));

        data.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        assertEquals(RinneganAbility.RINNEGAN_ID, ShinobiAbilities.resolveDojutsuForPlayer(candidates, data));
        assertEquals(RinneganAbility.SHARINGAN_ID, ShinobiAbilities.resolveNextDojutsuForCycle(candidates, data));

        data.getToggleAbilityData().clear();
        data.getToggleAbilityData().addAbility(RinneganAbility.SHARINGAN_ID);
        assertEquals(RinneganAbility.SHARINGAN_ID, ShinobiAbilities.resolveNextDojutsuForCycle(candidates, data));

        // 12-arg constructor preserves false default for hasRinnegan
        ShinobiRenderEvents.NinjaRenderStateData legacyState = new ShinobiRenderEvents.NinjaRenderStateData(
                false, false, false, true, SharinganAbility.SharinganStage.MANGEKYOU.getTexture(),
                false, "", false, false, false, false, 0);
        assertFalse(legacyState.hasRinnegan());

        ShinobiRenderEvents.NinjaRenderStateData rinneganState = new ShinobiRenderEvents.NinjaRenderStateData(
                false, false, false, false, RinneganAbility.RINNEGAN_EYES_TEXTURE,
                false, "", false, false, false, false, 0, true);
        assertTrue(rinneganState.hasRinnegan());

        // ShadowCloneRenderer resolves Rinnegan and suppresses Sharingan/Byakugan
        ShinobiRenderEvents.NinjaRenderStateData cloneRinnegan = ShadowCloneRenderer.createNinjaRenderStateData(
                Set.of(ShinobiMod.MOD_ID + ":rinnegan", ShinobiMod.MOD_ID + ":sharingan", ShinobiMod.MOD_ID + ":byakugan"),
                4, 0, 0, "");
        assertTrue(cloneRinnegan.hasRinnegan());
        assertFalse(cloneRinnegan.hasSharingan());
        assertFalse(cloneRinnegan.hasByakugan());
        assertEquals(RinneganAbility.RINNEGAN_EYES_TEXTURE, cloneRinnegan.eyeTexture());

        // First-person vignette emits 1 gentle purple vignette for Rinnegan and suppresses Byakugan & Sharingan
        NinjaData vignetteData = new NinjaData(true);
        vignetteData.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);
        vignetteData.getToggleAbilityData().addAbility(RinneganAbility.BYAKUGAN_ID);
        vignetteData.getToggleAbilityData().addAbility(RinneganAbility.SHARINGAN_ID);
        vignetteData.setByakuganActive(true);
        vignetteData.setSharinganActive(true);
        int[] colors = ShinobiInGameGUI.resolveFirstPersonVignetteColors(vignetteData, false, 10.0F);
        assertEquals(1, colors.length);
        float alpha = ((colors[0] >>> 24) & 0xFF) / 255.0F;
        assertTrue(alpha >= 0.08F && alpha <= 0.20F, "Rinnegan vignette alpha should stay gentle, got " + alpha);
    }

    @Test
    @DisplayName("JutsuTab effective stats helpers apply Chakra Nature and active Rinnegan modifiers")
    void testJutsuTabEffectiveStatsHelpers() {
        FireballJutsuAbility fireball = new FireballJutsuAbility();
        fireball.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball"));

        NinjaData data = new NinjaData(true);
        data.forceSetClan(UCHIHA_CLAN);
        data.setChakraNature("FIRE");
        data.setChakraNatureDiscovered(true);
        data.getToggleAbilityData().addAbility(RinneganAbility.RINNEGAN_ID);

        float expectedCost = Math.max(1.0F, fireball.getDefaultChakraCost()
                * ChakraNatureLogic.NATURE_COST_MULTIPLIER
                * ChakraNatureLogic.NATURE_COST_MULTIPLIER);
        float expectedDamage = fireball.getDefaultDamage()
                * ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER
                * ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;

        assertEquals(expectedCost, JutsuTab.resolveEffectiveChakraCost(fireball, null, data), 1.0E-4F);
        assertEquals(expectedDamage, JutsuTab.resolveEffectiveDamage(fireball, data), 1.0E-4F);
    }

    @Test
    @DisplayName("rinnegan.json and rinnegan_eyes.png assets exist and match specification")
    void testRinneganAssets() throws IOException {
        Path jsonPath = Path.of("src/main/resources/data/shinobi/jutsus/rinnegan.json");
        assertTrue(Files.exists(jsonPath), "rinnegan.json must exist");
        JsonObject obj = JsonParser.parseString(Files.readString(jsonPath)).getAsJsonObject();
        assertEquals(25.0F, obj.get("chakra_cost").getAsFloat(), 1.0E-4F);
        assertEquals(0.0F, obj.get("stamina_cost").getAsFloat(), 1.0E-4F);
        assertEquals(0, obj.get("cooldown_ticks").getAsInt());
        assertEquals(0.0F, obj.get("base_damage").getAsFloat(), 1.0E-4F);
        assertEquals("KAGE", obj.get("requiredRank").getAsString());
        assertEquals(0.45F, obj.getAsJsonObject("extra_params").get("drain_per_tick").getAsFloat(), 1.0E-4F);

        Path texPath = Path.of("src/main/resources/assets/shinobi/textures/entity/eyes/rinnegan_eyes.png");
        assertTrue(Files.exists(texPath), "rinnegan_eyes.png must exist");
        byte[] bytes = Files.readAllBytes(texPath);
        assertTrue(bytes.length > 24, "rinnegan_eyes.png must be a valid PNG");
        // PNG signature + IHDR width/height (bytes 16..24)
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals((byte) 'P', bytes[1]);
        assertEquals((byte) 'N', bytes[2]);
        assertEquals((byte) 'G', bytes[3]);
        int width = ByteBuffer.wrap(bytes, 16, 4).getInt();
        int height = ByteBuffer.wrap(bytes, 20, 4).getInt();
        assertEquals(32, width);
        assertEquals(32, height);

        Path fullEyePath = Path.of("src/main/resources/assets/shinobi/textures/entity/eyes/rinnegan_full_eye.png");
        assertTrue(Files.exists(fullEyePath), "rinnegan_full_eye.png must exist");
        byte[] fullBytes = Files.readAllBytes(fullEyePath);
        assertTrue(fullBytes.length > 24, "rinnegan_full_eye.png must be a valid PNG");
        assertEquals((byte) 0x89, fullBytes[0]);
        assertEquals((byte) 'P', fullBytes[1]);
        assertEquals((byte) 'N', fullBytes[2]);
        assertEquals((byte) 'G', fullBytes[3]);
        assertEquals(64, ByteBuffer.wrap(fullBytes, 16, 4).getInt());
        assertEquals(32, ByteBuffer.wrap(fullBytes, 20, 4).getInt());

        var fullEyeImg = javax.imageio.ImageIO.read(fullEyePath.toFile());
        assertNotNull(fullEyeImg, "rinnegan_full_eye.png must be readable as an image");
        int centerRgb = fullEyeImg.getRGB(39, 15);
        int centerR = (centerRgb >> 16) & 0xFF;
        int centerG = (centerRgb >> 8) & 0xFF;
        int centerB = centerRgb & 0xFF;
        assertTrue(centerR < 60 && centerG < 60 && centerB < 60,
                "rinnegan_full_eye.png pupil must be centered at (39, 15) (u = 0.625)");

        String eyesLayerSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/client/renderer/entity/layers/SharinganEyesLayer.java"));
        assertTrue(eyesLayerSrc.contains("renderFullEyeQuads"),
                "SharinganEyesLayer must render Rinnegan using renderFullEyeQuads");
        assertTrue(eyesLayerSrc.contains("-3.0F / 16.0F") && eyesLayerSrc.contains("3.0F / 16.0F"),
                "SharinganEyesLayer full-eye quads must span both iris and sclera ([-3/16..-1/16] and [+1/16..+3/16])");
    }
}
