package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.resources.Identifier;

/**
 * Server-safe catalog of selectable HUD chakra/stamina bar themes.
 * Intentionally avoids any {@code net.minecraft.client.*} imports because
 * {@code ShinobiConfig} reads {@link BarInfo#values()} during common config setup.
 */
public class BarDesigns {

    public enum BarInfo {
        DEFAULT("defaultbar", 86, 8),
        KATANA("katana", 94, 1),
        KUBI("kubi", 86, 11),
        KUNAI("kunai", 86, 9),
        LAMP("lampshade", 86, 8),
        SCEPTER("scepter", 86, 9),
        SCROLL("scroll", 86, 8),
        UNNAMED("unnamedbar", 74, 23);

        public final Identifier texture;
        public final int width;
        public final int offset;

        BarInfo(String textureName, int width, int offset) {
            this.texture = Identifier.fromNamespaceAndPath(
                    ShinobiMod.MOD_ID,
                    "textures/gui/chakrabars/" + textureName + ".png"
            );
            this.width = width;
            this.offset = offset;
        }
    }
}
