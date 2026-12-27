package com.hamzazengin.shinobi.gametest;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.resources.Identifier;

/**
 * Shared package-private helpers for Shinobi GameTest classes.
 */
final class ShinobiGameTestSupport {

    private ShinobiGameTestSupport() {
    }

    static Identifier modId(String path) {
        return Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, path);
    }
}
