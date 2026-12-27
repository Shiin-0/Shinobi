package com.hamzazengin.shinobi.client.gui.tree;

import net.minecraft.resources.Identifier;

/**
 * Directed prerequisite edge from {@code sourceId} to {@code targetId} in the visual jutsu tree.
 */
public record JutsuTreeEdge(Identifier sourceId, Identifier targetId, int requiredMastery) {
}
