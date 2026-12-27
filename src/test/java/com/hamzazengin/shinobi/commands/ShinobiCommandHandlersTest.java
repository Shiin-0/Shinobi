package com.hamzazengin.shinobi.commands;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.clans.Clan;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for input validation helpers in {@link ShinobiCommandHandlers}.
 */
public class ShinobiCommandHandlersTest {

    private static final Identifier TEMP_TEST_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "unit_test_clan");

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanupTestClan() {
        ShinobiClans.CLAN_MAP.remove(TEMP_TEST_CLAN_ID);
    }

    @Test
    @DisplayName("tryParseModId accepts valid lowercase identifiers and rejects invalid inputs")
    public void testTryParseModId() {
        Identifier valid = ShinobiCommandHandlers.tryParseModId("uchiha");
        assertNotNull(valid);
        assertEquals(ShinobiMod.MOD_ID, valid.getNamespace());
        assertEquals("uchiha", valid.getPath());

        assertNotNull(ShinobiCommandHandlers.tryParseModId("eight_gates"));
        assertNotNull(ShinobiCommandHandlers.tryParseModId("shadow_clone"));

        // Invalid identifiers must return null instead of throwing
        assertNull(ShinobiCommandHandlers.tryParseModId(null));
        assertNull(ShinobiCommandHandlers.tryParseModId(""));
        assertNull(ShinobiCommandHandlers.tryParseModId("   "));
        assertNull(ShinobiCommandHandlers.tryParseModId(".."));
        assertNull(ShinobiCommandHandlers.tryParseModId("../uchiha"));
        assertNull(ShinobiCommandHandlers.tryParseModId("foo..bar"));
        assertNull(ShinobiCommandHandlers.tryParseModId("Uchiha"));
        assertNull(ShinobiCommandHandlers.tryParseModId("FIREBALL"));
        assertNull(ShinobiCommandHandlers.tryParseModId("Shadow_Clone"));
        assertNull(ShinobiCommandHandlers.tryParseModId("uchiha clan"));
        assertNull(ShinobiCommandHandlers.tryParseModId(" fireball"));
        assertNull(ShinobiCommandHandlers.tryParseModId("fire:ball"));
    }

    @Test
    @DisplayName("setClan validation helper rejects null and unknown clans while accepting registered clans")
    public void testClanValidationHelper() {
        assertFalse(ShinobiCommandHandlers.isValidClan(null));
        assertFalse(ShinobiCommandHandlers.isValidClan(
                ShinobiCommandHandlers.tryParseModId("nonexistent_clan")));
        assertFalse(ShinobiCommandHandlers.isValidClan(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "unknown_clan_xyz")));

        ShinobiClans.CLAN_MAP.put(TEMP_TEST_CLAN_ID,
                new Clan(Component.literal("Test Clan"), Component.literal("Test Description")));
        assertTrue(ShinobiCommandHandlers.isValidClan(TEMP_TEST_CLAN_ID));
    }

    @Test
    @DisplayName("lockJutsu validation helper rejects null and unregistered jutsus")
    public void testJutsuValidationHelper() {
        assertFalse(ShinobiCommandHandlers.isValidJutsu(null));
        assertFalse(ShinobiCommandHandlers.isValidJutsu(
                ShinobiCommandHandlers.tryParseModId("unregistered_jutsu_xyz")));
        assertFalse(ShinobiCommandHandlers.isValidJutsu(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "does_not_exist")));
    }

    @Test
    @DisplayName("resolveJutsuId defaults omitted or minecraft namespace to shinobi and preserves explicit namespaces")
    public void testResolveJutsuIdDefaultsToShinobiNamespace() {
        Identifier expected = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra_tensei");
        assertEquals(expected, ShinobiCommandHandlers.resolveJutsuId("shinra_tensei"));
        assertEquals(expected, ShinobiCommandHandlers.resolveJutsuId("shinobi:shinra_tensei"));
        assertEquals(expected, ShinobiCommandHandlers.resolveJutsuId(Identifier.withDefaultNamespace("shinra_tensei")));
        assertEquals(expected, ShinobiCommandHandlers.resolveJutsuId(expected));

        assertNull(ShinobiCommandHandlers.resolveJutsuId((String) null));
        assertNull(ShinobiCommandHandlers.resolveJutsuId((Identifier) null));
        assertNull(ShinobiCommandHandlers.resolveJutsuId("   "));
        assertNull(ShinobiCommandHandlers.resolveJutsuId("../shinra_tensei"));
        assertNull(ShinobiCommandHandlers.resolveJutsuId("INVALID_UPPER"));
    }

    @Test
    @DisplayName("NinjaMasteryHelper clamps setMastery and addMastery to [0, MAX_MASTERY]")
    public void testMasteryCapClampAndOverflowProtection() {
        java.util.Map<Identifier, Integer> masteryMap = new java.util.HashMap<>();
        Identifier jutsuId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinra_tensei");

        com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.setMastery(masteryMap, jutsuId, 1_000_000_000);
        assertEquals(com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.MAX_MASTERY,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMastery(masteryMap, jutsuId));

        com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.setMastery(masteryMap, jutsuId, -50);
        assertEquals(0, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMastery(masteryMap, jutsuId));

        com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.setMastery(masteryMap, jutsuId, 9_500);
        com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.addMastery(masteryMap, jutsuId, Integer.MAX_VALUE);
        assertEquals(com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.MAX_MASTERY,
                com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.getMastery(masteryMap, jutsuId));
    }
}
