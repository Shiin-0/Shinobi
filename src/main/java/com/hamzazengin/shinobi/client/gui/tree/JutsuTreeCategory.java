package com.hamzazengin.shinobi.client.gui.tree;

/**
 * Top-level visual tree categories shown in {@code JutsuTab}.
 * Every registered {@link com.hamzazengin.shinobi.abilities.Ability} belongs to exactly one category.
 */
public enum JutsuTreeCategory {
    ELEMENTAL("shinobi.gui.tree.category.elemental"),
    CLAN("shinobi.gui.tree.category.clan"),
    CORE_AND_SPECIAL("shinobi.gui.tree.category.core");

    private final String translationKey;

    JutsuTreeCategory(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }
}
