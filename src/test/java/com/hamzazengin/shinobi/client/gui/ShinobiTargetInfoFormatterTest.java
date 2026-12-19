package com.hamzazengin.shinobi.client.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShinobiTargetInfoFormatterTest {

    @Test
    void healthPercentAndTextAreClamped() {
        assertEquals(50, ShinobiTargetInfoFormatter.computeHealthPercent(10.0F, 20.0F));
        assertEquals(100, ShinobiTargetInfoFormatter.computeHealthPercent(30.0F, 20.0F));
        assertEquals(0, ShinobiTargetInfoFormatter.computeHealthPercent(-5.0F, 20.0F));
        assertEquals(0, ShinobiTargetInfoFormatter.computeHealthPercent(10.0F, 0.0F));
        assertEquals("10 / 20 HP", ShinobiTargetInfoFormatter.formatHealthText(10.2F, 20.0F));
    }

    @Test
    void subtitleFormattingMatchesSquadAndNonSquadTargets() {
        assertEquals("[Squad] CP 75% • Sage",
                ShinobiTargetInfoFormatter.formatSubtitle("Shinobi", true, 75, "Sage"));
        assertEquals("Rogue Ninja",
                ShinobiTargetInfoFormatter.formatSubtitle("Rogue Ninja", false, null, null));
        assertEquals("Shinobi • Sharingan",
                ShinobiTargetInfoFormatter.formatSubtitle("Shinobi", false, null, "Sharingan"));
    }

    @Test
    void barColorsDistinguishSquadHostileAndNeutral() {
        assertEquals(0xFF22C55E, ShinobiTargetInfoFormatter.resolveBarColor(true, false));
        assertEquals(0xFFEF4444, ShinobiTargetInfoFormatter.resolveBarColor(false, true));
        assertEquals(0xFF38BDF8, ShinobiTargetInfoFormatter.resolveBarColor(false, false));
    }
}
