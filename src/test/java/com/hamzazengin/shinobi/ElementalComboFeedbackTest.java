package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.client.gui.ElementalComboHud;
import com.hamzazengin.shinobi.combat.ElementalComboType;
import com.hamzazengin.shinobi.events.ElementalComboRewards;
import com.hamzazengin.shinobi.network.s2c.ClientElementalComboPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Shinobi v1.2 Phase 2: {@link ElementalComboType}, {@link ElementalComboRewards},
 * {@link ClientElementalComboPacket}, and {@link ElementalComboHud}.
 */
public class ElementalComboFeedbackTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void cleanup() {
        ElementalComboRewards.clearAll();
        ElementalComboHud.clear();
    }

    @Test
    @DisplayName("All 8 ElementalComboType entries have unique IDs, valid colors, and lang entries in en_us.json")
    void testComboCatalogIntegrity() throws Exception {
        ElementalComboType[] values = ElementalComboType.values();
        assertEquals(8, values.length);

        JsonObject en = JsonParser.parseString(
                Files.readString(Path.of("src/main/resources/assets/shinobi/lang/en_us.json"), StandardCharsets.UTF_8)
        ).getAsJsonObject();

        Set<String> seenIds = new HashSet<>();
        for (ElementalComboType type : values) {
            assertTrue(seenIds.add(type.id()), "Duplicate combo ID: " + type.id());
            assertSame(type, ElementalComboType.fromId(type.id()));
            assertNotEquals(0, type.accentColorArgb() & 0x00FFFFFF, "Combo accent color must be visible: " + type);
            assertTrue(en.has(type.translationKey()), "Missing en_us key: " + type.translationKey());
            assertFalse(en.get(type.translationKey()).getAsString().isBlank());
            assertTrue(en.has(type.effectTranslationKey()), "Missing en_us effect key: " + type.effectTranslationKey());
            assertFalse(en.get(type.effectTranslationKey()).getAsString().isBlank());
        }
        assertNull(ElementalComboType.fromId("unknown_combo"));
        assertNull(ElementalComboType.fromId(null));
    }

    @Test
    @DisplayName("Anti-farm cooldown blocks repeated rewards per player/combo and distinguishes enemy vs environment hits")
    void testAntiFarmRewardsAndCleanup() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();
        Identifier fireball = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball");

        // First enemy hit grants full XP + mastery
        var first = ElementalComboRewards.tryGrantReward(playerA, ElementalComboType.ELECTROCUTION, 100L, true, fireball);
        assertTrue(first.awarded());
        assertEquals(ElementalComboRewards.ENEMY_HIT_CHAKRA_XP, first.chakraXp());
        assertEquals(ElementalComboRewards.ENEMY_HIT_MASTERY_GAIN, first.masteryGain());

        // Same combo within 80 ticks is suppressed
        var spam = ElementalComboRewards.tryGrantReward(playerA, ElementalComboType.ELECTROCUTION, 150L, true, fireball);
        assertFalse(spam.awarded());
        assertEquals(0.0F, spam.chakraXp());
        assertEquals(0, spam.masteryGain());

        // Different combo type for the same player is independent and grants reduced environment XP without mastery
        var otherCombo = ElementalComboRewards.tryGrantReward(playerA, ElementalComboType.FLAME_TEMPEST, 150L, false, fireball);
        assertTrue(otherCombo.awarded());
        assertEquals(ElementalComboRewards.ENVIRONMENT_CHAKRA_XP, otherCombo.chakraXp());
        assertEquals(0, otherCombo.masteryGain());

        // Same combo after cooldown expires grants reward again
        var afterCd = ElementalComboRewards.tryGrantReward(playerA, ElementalComboType.ELECTROCUTION, 180L, true, fireball);
        assertTrue(afterCd.awarded());

        // Different player is independent
        var playerBReward = ElementalComboRewards.tryGrantReward(playerB, ElementalComboType.ELECTROCUTION, 110L, true, fireball);
        assertTrue(playerBReward.awarded());

        // Mastery helper clamps safely
        Map<Identifier, Integer> mastery = new HashMap<>();
        ElementalComboRewards.applyMasteryBonus(mastery, fireball, afterCd.masteryGain());
        assertEquals(ElementalComboRewards.ENEMY_HIT_MASTERY_GAIN, mastery.get(fireball));

        // Logout & server stop cleanup
        ElementalComboRewards.clearPlayer(playerA);
        assertEquals(1, ElementalComboRewards.trackedEntryCount());
        ElementalComboRewards.clearAll();
        assertEquals(0, ElementalComboRewards.trackedEntryCount());
    }

    @Test
    @DisplayName("ClientElementalComboPacket encodes and decodes cleanly with bounded values")
    void testPacketCodecRoundTrip() {
        ClientElementalComboPacket normal = new ClientElementalComboPacket(ElementalComboType.MOLTEN_IMPACT.id(), true, 2);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientElementalComboPacket.encode(buf, normal);
        ClientElementalComboPacket decoded = ClientElementalComboPacket.decode(buf);
        assertEquals(normal, decoded);

        ClientElementalComboPacket clamped = new ClientElementalComboPacket("x".repeat(200), false, 999);
        assertEquals(ClientElementalComboPacket.MAX_ID_LENGTH, clamped.comboTypeId().length());
        assertEquals(ClientElementalComboPacket.MAX_MASTERY_GAIN, clamped.masteryGain());
        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        ClientElementalComboPacket.encode(buf2, clamped);
        ClientElementalComboPacket decoded2 = ClientElementalComboPacket.decode(buf2);
        assertEquals(clamped, decoded2);
    }

    @Test
    @DisplayName("ElementalComboHud computes fade-in, hold, fade-out alpha and handles replacement/clear")
    void testComboHudLifecycle() {
        assertEquals(0.0F, ElementalComboHud.computeAlpha(1000L));

        ElementalComboHud.showRaw(ElementalComboType.GALE_SURGE, true, 2, 1000L);
        assertEquals(ElementalComboType.GALE_SURGE, ElementalComboHud.getCurrentCombo());
        assertTrue(ElementalComboHud.isCurrentBonusXp());
        assertEquals(2, ElementalComboHud.getCurrentMasteryGain());

        // Fade-in midpoint
        assertEquals(0.5F, ElementalComboHud.computeAlpha(1075L), 0.01F);
        // Full hold
        assertEquals(1.0F, ElementalComboHud.computeAlpha(1500L), 0.01F);
        // Fade-out midpoint
        long fadeMid = 1000L + ElementalComboHud.FADE_IN_MS + ElementalComboHud.HOLD_MS + ElementalComboHud.FADE_OUT_MS / 2L;
        assertEquals(0.5F, ElementalComboHud.computeAlpha(fadeMid), 0.02F);
        // Expired
        assertEquals(0.0F, ElementalComboHud.computeAlpha(1000L + ElementalComboHud.TOTAL_DURATION_MS + 10L), 0.01F);

        // Overwrite with newer combo
        ElementalComboHud.showRaw(ElementalComboType.ASH_DETONATION, false, 0, 2000L);
        assertEquals(ElementalComboType.ASH_DETONATION, ElementalComboHud.getCurrentCombo());
        assertFalse(ElementalComboHud.isCurrentBonusXp());
        assertEquals(0, ElementalComboHud.getCurrentMasteryGain());

        ElementalComboHud.clear();
        assertNull(ElementalComboHud.getCurrentCombo());
        assertEquals(0.0F, ElementalComboHud.computeAlpha(2100L));
    }
}
