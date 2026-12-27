package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Single source of truth for the five Great Shinobi Villages.
 * Shared across reputation, region detection, HUD banners, commands, and upcoming v1.3 phases.
 */
public enum ShinobiVillage {
    KONOHA("konoha", "konoha_village", ChakraElement.FIRE, 0x22C55E),
    SUNA("suna", "suna_village", ChakraElement.WIND, 0xEAB308),
    KIRI("kiri", "kiri_village", ChakraElement.WATER, 0x38BDF8),
    KUMO("kumo", "kumo_village", ChakraElement.LIGHTNING, 0xA855F7),
    IWA("iwa", "iwa_village", ChakraElement.EARTH, 0xD97706);

    public static final int COUNT = values().length;

    private final String id;
    private final Identifier structureId;
    private final ChakraElement element;
    private final int accentColorRgb;
    private final String translationKey;
    private final String shortTranslationKey;

    ShinobiVillage(String id, String structurePath, ChakraElement element, int accentColorRgb) {
        this.id = id;
        this.structureId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, structurePath);
        this.element = element;
        this.accentColorRgb = accentColorRgb & 0x00FFFFFF;
        this.translationKey = "village.shinobi." + id;
        this.shortTranslationKey = "village.shinobi." + id + ".short";
    }

    public String getId() {
        return this.id;
    }

    public Identifier getStructureId() {
        return this.structureId;
    }

    public ChakraElement getElement() {
        return this.element;
    }

    public int getAccentColor() {
        return this.accentColorRgb;
    }

    public int getAccentColorArgb() {
        return 0xFF000000 | this.accentColorRgb;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }

    public String getShortTranslationKey() {
        return this.shortTranslationKey;
    }

    public VillageNinjaEntity.VillageType toVillageType() {
        return switch (this) {
            case KONOHA -> VillageNinjaEntity.VillageType.KONOHA;
            case SUNA -> VillageNinjaEntity.VillageType.SUNA;
            case KIRI -> VillageNinjaEntity.VillageType.KIRI;
            case KUMO -> VillageNinjaEntity.VillageType.KUMO;
            case IWA -> VillageNinjaEntity.VillageType.IWA;
        };
    }

    public static ShinobiVillage fromVillageType(@Nullable VillageNinjaEntity.VillageType type) {
        if (type == null) {
            return KONOHA;
        }
        return switch (type) {
            case KONOHA -> KONOHA;
            case SUNA -> SUNA;
            case KIRI -> KIRI;
            case KUMO -> KUMO;
            case IWA -> IWA;
        };
    }

    @Nullable
    public static ShinobiVillage fromStructureId(@Nullable Identifier structureId) {
        if (structureId == null) {
            return null;
        }
        for (ShinobiVillage village : values()) {
            if (village.structureId.equals(structureId)) {
                return village;
            }
        }
        return null;
    }

    @Nullable
    public static ShinobiVillage byId(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (ShinobiVillage village : values()) {
            if (village.id.equals(normalized) || village.structureId.toString().equals(normalized)
                    || village.structureId.getPath().equals(normalized)) {
                return village;
            }
        }
        return null;
    }
}
