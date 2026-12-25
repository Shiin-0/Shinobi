package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.utility.ChakraChargeAbility;
import com.hamzazengin.shinobi.abilities.utility.LeapAbility;
import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ServerSecurityValidatorTest {

    private NinjaData ninjaData;

    @BeforeEach
    public void setup() {
        ServerSecurityValidator.resetRateLimits();
        this.ninjaData = new NinjaData(true);
    }

    @Test
    @DisplayName("Verify tick-based rate limit allows 20 packets per 20-tick window and drops excess")
    public void testRateLimitWindow() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        // First 20 packets in window [100..119] must pass
        for (int i = 0; i < ServerSecurityValidator.MAX_PACKETS_PER_WINDOW; i++) {
            assertTrue(ServerSecurityValidator.allowPacket(playerA, 100L + (i % 10), "TestPacket"),
                    "Packet #" + (i + 1) + " within limit should be allowed");
        }

        // 21st and 22nd packet in the same 20-tick window must be silently dropped
        assertFalse(ServerSecurityValidator.allowPacket(playerA, 115L, "TestPacket"));
        assertFalse(ServerSecurityValidator.allowPacket(playerA, 119L, "TestPacket"));

        // Different player must remain unaffected
        assertTrue(ServerSecurityValidator.allowPacket(playerB, 115L, "TestPacket"));

        // Once 20 ticks elapse (tick >= 120), window resets and allows packets again
        assertTrue(ServerSecurityValidator.allowPacket(playerA, 120L, "TestPacket"));

        // Clearing player resets state immediately
        ServerSecurityValidator.clearPlayer(playerA);
        for (int i = 0; i < ServerSecurityValidator.MAX_PACKETS_PER_WINDOW; i++) {
            assertTrue(ServerSecurityValidator.allowPacket(playerA, 121L, "TestPacket"));
        }
    }

    @Test
    @DisplayName("Verify ability unlock, cooldown, and chakra sufficiency checks")
    public void testAbilitySecurityChecks() {
        FireballJutsuAbility fireball = new FireballJutsuAbility();
        fireball.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball"));

        RasenganAbility rasengan = new RasenganAbility();
        rasengan.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rasengan"));

        ChakraChargeAbility chakraCharge = new ChakraChargeAbility();
        chakraCharge.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chakra_charge"));

        LeapAbility leap = new LeapAbility();
        leap.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "leap"));

        // Academy student cannot use Genin fireball or scroll-locked rasengan
        assertFalse(ServerSecurityValidator.isAbilityUnlocked(ninjaData, fireball));
        assertFalse(ServerSecurityValidator.isAbilityUnlocked(ninjaData, rasengan));
        assertTrue(ServerSecurityValidator.isAbilityUnlocked(ninjaData, chakraCharge));
        assertTrue(ServerSecurityValidator.isAbilityUnlocked(ninjaData, leap));

        // Promote to Genin -> fireball unlocked, rasengan still locked (scroll-only)
        ninjaData.setRank("GENIN");
        assertTrue(ServerSecurityValidator.isAbilityUnlocked(ninjaData, fireball));
        assertFalse(ServerSecurityValidator.isAbilityUnlocked(ninjaData, rasengan));

        // Unlock rasengan explicitly
        ninjaData.unlockAbility(rasengan.getRegistryName());
        assertTrue(ServerSecurityValidator.isAbilityUnlocked(ninjaData, rasengan));

        // Cooldown checks
        assertTrue(ServerSecurityValidator.isCooldownReady(ninjaData, fireball));
        ninjaData.getCooldownEvents().put(fireball.getTranslationKey(), new CooldownTickEvent(40));
        assertFalse(ServerSecurityValidator.isCooldownReady(ninjaData, fireball));
        ninjaData.getCooldownEvents().remove(fireball.getTranslationKey());
        assertTrue(ServerSecurityValidator.isCooldownReady(ninjaData, fireball));

        // Chakra sufficiency checks (0-cost abilities must still work at 0 chakra)
        ninjaData.setChakra(0f);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, chakraCharge, false),
                "Chakra charge must remain usable at 0 chakra");
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, leap, false),
                "Stamina-only Leap must pass chakra pre-check");
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, fireball, false));
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, fireball, true),
                "Creative mode should pass validator chakra check");

        ninjaData.setChakra(fireball.getScaledChakraCost(ninjaData));
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, fireball, false));
    }

    @Test
    @DisplayName("Verify toggle ability chakra pre-checks (Sharingan, Byakugan & Susanoo)")
    public void testToggleChakraPreChecks() {
        SharinganAbility sharingan = new SharinganAbility();
        sharingan.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan"));

        ByakuganAbility byakugan = new ByakuganAbility();
        byakugan.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan"));

        SusanooRibcageAbility susanoo = new SusanooRibcageAbility();
        susanoo.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage"));

        ninjaData.setChakra(0f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, byakugan, false));
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, susanoo, false));

        // 0.01f is insufficient for Sharingan & Byakugan (tick cost = 0.25f at 0 mastery)
        ninjaData.setChakra(0.01f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, byakugan, false));

        // Exact initial chakra cost passes (Sharingan & Byakugan default initial cost = 8.0f)
        float sharinganInit = sharingan.getInitialChakraCost(ninjaData);
        assertEquals(8.0f, sharinganInit, 0.001f);
        ninjaData.setChakra(sharinganInit);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));

        float byakuganInit = byakugan.getInitialChakraCost(ninjaData);
        assertEquals(8.0f, byakuganInit, 0.001f);
        ninjaData.setChakra(byakuganInit);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, byakugan, false));

        float sharinganCost0 = sharingan.getTickChakraCost(ninjaData);
        assertEquals(0.25f, sharinganCost0, 0.001f);
        float byakuganCost0 = byakugan.getTickChakraCost(ninjaData);
        assertEquals(0.25f, byakuganCost0, 0.001f);

        // Mastery reduction lowers required chakra for Sharingan & Byakugan
        ninjaData.addMastery(sharingan.getRegistryName(), 1000);
        float sharinganCost1000 = sharingan.getTickChakraCost(ninjaData);
        assertEquals(0.15f, sharinganCost1000, 0.001f);
        float sharinganInit1000 = sharingan.getInitialChakraCost(ninjaData);
        ninjaData.setChakra(sharinganInit1000 - 0.01f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));
        ninjaData.setChakra(sharinganInit1000);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));

        ninjaData.addMastery(byakugan.getRegistryName(), 700);
        float byakuganCost700 = byakugan.getTickChakraCost(ninjaData);
        assertEquals(0.15f, byakuganCost700, 0.001f);
        float byakuganInit700 = byakugan.getInitialChakraCost(ninjaData);
        ninjaData.setChakra(byakuganInit700 - 0.01f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, byakugan, false));
        ninjaData.setChakra(byakuganInit700);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, byakugan, false));

        ninjaData.setChakra(20f);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, sharingan, false));
        assertFalse(ServerSecurityValidator.hasSufficientChakra(ninjaData, susanoo, false));

        ninjaData.setChakra(70f);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(ninjaData, susanoo, false));
    }

    @Test
    @DisplayName("Verify clan selection rejects locked, default 'shinobi', and invalid clans")
    public void testClanSelectionSecurity() {
        Identifier uchiha = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        Identifier hyuga = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
        Identifier shinobi = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi");

        // Reject default 'shinobi', null, or non-existent clan
        assertFalse(ServerSecurityValidator.canSelectClan(ninjaData, shinobi, true));
        assertFalse(ServerSecurityValidator.canSelectClan(ninjaData, null, true));
        assertFalse(ServerSecurityValidator.canSelectClan(ninjaData, uchiha, false));

        // Allow valid clan when unlocked
        assertTrue(ServerSecurityValidator.canSelectClan(ninjaData, uchiha, true));

        // Lock clan -> reject any subsequent clan selection
        ninjaData.forceSetClan(uchiha);
        assertTrue(ninjaData.isClanLocked());
        assertFalse(ServerSecurityValidator.canSelectClan(ninjaData, hyuga, true));
        assertFalse(ServerSecurityValidator.canSelectClan(ninjaData, uchiha, true));
    }

    @Test
    @DisplayName("Verify rank-up security enforces server-side progression requirements")
    public void testRankUpSecurity() {
        assertFalse(ServerSecurityValidator.canRankUp(null));
        assertFalse(ServerSecurityValidator.canRankUp(ninjaData),
                "Academy Student without chakra/cast requirements must not rank up");

        ninjaData.setBaseMaxChakra(120.0f);
        ninjaData.setJutsusCastCount(8);
        assertTrue(ServerSecurityValidator.canRankUp(ninjaData));
    }

    @Test
    @DisplayName("Verify toggle cast-count anti-spam cooldown (100 ticks) and cleanup")
    public void testToggleCastCountCooldown() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");
        Identifier byakugan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "byakugan");

        assertFalse(ServerSecurityValidator.shouldCountToggleCast((UUID) null, sharingan, 10L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, null, 10L));

        // First activation counts
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 100L));

        // Immediate re-toggles within 100 ticks are blocked
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 101L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 199L));

        // Different ability and different player are unaffected
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, byakugan, 101L));
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerB, sharingan, 101L));

        // After 100 ticks elapse, activation counts again and restarts the cooldown
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 200L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 250L));

        // Tick rollback / restart resets safely
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 10L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 50L));

        // clearPlayer resets only that player
        ServerSecurityValidator.clearPlayer(playerA);
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerA, sharingan, 51L));
        assertFalse(ServerSecurityValidator.shouldCountToggleCast(playerB, sharingan, 150L));

        // resetRateLimits clears all players
        ServerSecurityValidator.resetRateLimits();
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(playerB, sharingan, 151L));
    }

    @Test
    @DisplayName("Verify zero-cost clamp guard and Kage Hat -15% discount consistency")
    public void testZeroCostGuardAndHatDiscountConsistency() {
        ChakraChargeAbility chakraCharge = new ChakraChargeAbility();
        chakraCharge.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "chakra_charge"));

        assertEquals(0.0f, chakraCharge.getScaledChakraCost(ninjaData), 0.001f);
        assertEquals(0.0f, chakraCharge.getFinalChakraCost(null, ninjaData), 0.001f);
        assertEquals(0.0f, Ability.applyElementalHatDiscount(ChakraElement.FIRE, ChakraElement.FIRE, 0.0f), 0.001f);

        // Positive cost gets -15% on matching element, clamped to >= 1.0f only when positive
        assertEquals(25.5f, Ability.applyElementalHatDiscount(ChakraElement.FIRE, ChakraElement.FIRE, 30.0f), 0.001f);
        assertEquals(30.0f, Ability.applyElementalHatDiscount(ChakraElement.WATER, ChakraElement.FIRE, 30.0f), 0.001f);
        assertEquals(1.0f, Ability.applyElementalHatDiscount(ChakraElement.FIRE, ChakraElement.FIRE, 1.0f), 0.001f);

        ninjaData.setClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha"));
        FireballJutsuAbility fireball = new FireballJutsuAbility();
        fireball.setRegistryName(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball"));
        float expectedCost = fireball.getScaledChakraCost(ninjaData);
        assertEquals(expectedCost, fireball.getFinalChakraCost(null, ninjaData), 0.001f);

        ninjaData.setChakra(expectedCost - 0.1f);
        assertFalse(ServerSecurityValidator.hasSufficientChakra(null, ninjaData, fireball, false));

        ninjaData.setChakra(expectedCost);
        assertTrue(ServerSecurityValidator.hasSufficientChakra(null, ninjaData, fireball, false));
        assertTrue(fireball.tryConsume(null, ninjaData, expectedCost, 0f, 30));
        assertEquals(0.0f, ninjaData.getChakra(), 0.001f);
        assertFalse(fireball.tryConsume(null, ninjaData, 1.0f, 0f, 30));
        assertFalse(fireball.tryConsume(null, null, 1.0f, 0f, 30));
    }

    @Test
    @DisplayName("Verify TOGGLE_CAST_TIMESTAMPS evicts stale entries once tracked players exceed 500")
    public void testToggleCastTimestampEviction() {
        Identifier sharingan = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

        // Populate 505 players at tick 100
        for (int i = 0; i < 505; i++) {
            assertTrue(ServerSecurityValidator.shouldCountToggleCast(UUID.randomUUID(), sharingan, 100L));
        }
        assertEquals(505, ServerSecurityValidator.getTrackedTogglePlayerCount());

        // Within TTL (<= 1200 ticks), entries are retained even above 500
        UUID recentPlayer = UUID.randomUUID();
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(recentPlayer, sharingan, 1200L));
        assertEquals(506, ServerSecurityValidator.getTrackedTogglePlayerCount());

        // Past TTL (> 1200 ticks after 100L -> tick 2500L), all stale entries are evicted
        UUID latestPlayer = UUID.randomUUID();
        assertTrue(ServerSecurityValidator.shouldCountToggleCast(latestPlayer, sharingan, 2500L));
        assertEquals(1, ServerSecurityValidator.getTrackedTogglePlayerCount(),
                "Stale TOGGLE_CAST_TIMESTAMPS entries > 1200 ticks old must be evicted when size > 500");
    }
}
