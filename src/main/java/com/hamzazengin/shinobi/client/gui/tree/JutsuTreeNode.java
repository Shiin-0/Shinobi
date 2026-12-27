package com.hamzazengin.shinobi.client.gui.tree;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/**
 * Positioned node within a {@link JutsuTreeLayout} canvas, free of Minecraft UI dependencies.
 */
public record JutsuTreeNode(
        Identifier id,
        Ability ability,
        JutsuTreeCategory category,
        String laneKey,
        int column,
        int row,
        int x,
        int y,
        int width,
        int height,
        NinjaRank requiredRank,
        @Nullable String requiredClanPath,
        boolean scrollRequired,
        boolean wheelEquippable,
        boolean dojutsu,
        boolean utility,
        ChakraElement element
) {
    public boolean contains(double canvasX, double canvasY) {
        return canvasX >= x && canvasX <= x + width && canvasY >= y && canvasY <= y + height;
    }

    public int rightEdgeX() {
        return x + width;
    }

    public int centerY() {
        return y + height / 2;
    }

    public int centerX() {
        return x + width / 2;
    }

    public int bottomEdgeY() {
        return y + height;
    }

    public boolean intersects(JutsuTreeNode other) {
        if (other == null) {
            return false;
        }
        return this.x < other.x + other.width
                && this.x + this.width > other.x
                && this.y < other.y + other.height
                && this.y + this.height > other.y;
    }
}
