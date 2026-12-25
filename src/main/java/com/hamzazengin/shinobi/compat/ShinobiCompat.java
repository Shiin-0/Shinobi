package com.hamzazengin.shinobi.compat;

import net.neoforged.fml.ModList;

/**
 * Central optional-mod compatibility guard.
 * Zero compile-time dependency on external mods; all checks safely delegate to {@link ModList}.
 * <p>
 * Note: {@code curios} and {@code accessories} integration is intentionally tag-only
 * ({@code data/curios/tags/item/*} and {@code data/accessories/tags/item/*}) without runtime
 * slot-API coupling; gameplay regen bonuses read vanilla armor slots via {@code NarutoArmorItem}.
 */
public final class ShinobiCompat {

    public static final String BETTER_COMBAT = "bettercombat";
    public static final String CURIOS = "curios";
    public static final String ACCESSORIES = "accessories";
    public static final String JADE = "jade";
    public static final String WTHIT = "wthit";
    public static final String JEI = "jei";
    public static final String EMI = "emi";

    private ShinobiCompat() {
    }

    public static boolean isModLoaded(String modId) {
        if (modId == null || modId.isBlank()) {
            return false;
        }
        try {
            ModList modList = ModList.get();
            return modList != null && modList.isLoaded(modId);
        } catch (Throwable ignored) {
            // Safe fallback in headless unit tests where ModList is not initialized.
            return false;
        }
    }

    public static boolean isBetterCombatLoaded() {
        return isModLoaded(BETTER_COMBAT);
    }

    public static boolean isCuriosLoaded() {
        return isModLoaded(CURIOS);
    }

    public static boolean isAccessoriesLoaded() {
        return isModLoaded(ACCESSORIES);
    }

    public static boolean isJadeLoaded() {
        return isModLoaded(JADE);
    }

    public static boolean isWthitLoaded() {
        return isModLoaded(WTHIT);
    }

    public static boolean isJeiLoaded() {
        return isModLoaded(JEI);
    }

    public static boolean isEmiLoaded() {
        return isModLoaded(EMI);
    }

    /**
     * Returns true if an external target-info HUD mod (Jade or WTHIT) is loaded.
     */
    public static boolean hasExternalTargetHud() {
        return isJadeLoaded() || isWthitLoaded();
    }

    /**
     * Pure helper for determining whether Shinobi's built-in target HUD should render.
     */
    public static boolean shouldShowBuiltInTargetHud(boolean configEnabled, boolean hideIfExternalLoaded, boolean externalLoaded) {
        if (!configEnabled) {
            return false;
        }
        return !(hideIfExternalLoaded && externalLoaded);
    }
}
