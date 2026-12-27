package com.hamzazengin.shinobi.combat;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Single source of truth for all 8 elemental synergy combos triggered by
 * {@code ElementalInteractionHandler}. Pure metadata free of Minecraft UI dependencies.
 */
public enum ElementalComboType {
    ELECTROCUTION("water_lightning", "shinobi.combo.water_lightning", "shinobi.combo.effect.water_lightning", 0xFF38BDF8),
    GROUNDING("earth_lightning", "shinobi.combo.earth_lightning", "shinobi.combo.effect.earth_lightning", 0xFFF59E0B),
    FLAME_TEMPEST("wind_fire", "shinobi.combo.wind_fire", "shinobi.combo.effect.wind_fire", 0xFFFB923C),
    MOLTEN_IMPACT("fire_earth", "shinobi.combo.fire_earth", "shinobi.combo.effect.fire_earth", 0xFFEF4444),
    STEAM_BURST("fire_water_clash", "shinobi.combo.fire_water_clash", "shinobi.combo.effect.fire_water_clash", 0xFFE2E8F0),
    GALE_SURGE("wind_water", "shinobi.combo.wind_water", "shinobi.combo.effect.wind_water", 0xFF22D3EE),
    MUD_QUAGMIRE("earth_water", "shinobi.combo.earth_water", "shinobi.combo.effect.earth_water", 0xFF84CC16),
    ASH_DETONATION("ash_detonation", "shinobi.combo.ash_detonation", "shinobi.combo.effect.ash_detonation", 0xFFF97316);

    private static final Map<String, ElementalComboType> BY_ID;

    static {
        Map<String, ElementalComboType> map = new HashMap<>();
        for (ElementalComboType type : values()) {
            map.put(type.id, type);
        }
        BY_ID = Map.copyOf(map);
    }

    private final String id;
    private final String translationKey;
    private final String effectTranslationKey;
    private final int accentColorArgb;

    ElementalComboType(String id, String translationKey, String effectTranslationKey, int accentColorArgb) {
        this.id = id;
        this.translationKey = translationKey;
        this.effectTranslationKey = effectTranslationKey;
        this.accentColorArgb = accentColorArgb;
    }

    public String id() {
        return this.id;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public String effectTranslationKey() {
        return this.effectTranslationKey;
    }

    public int accentColorArgb() {
        return this.accentColorArgb;
    }

    @Nullable
    public static ElementalComboType fromId(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        return BY_ID.get(id);
    }
}
