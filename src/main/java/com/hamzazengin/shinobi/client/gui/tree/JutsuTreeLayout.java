package com.hamzazengin.shinobi.client.gui.tree;

import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Computed, non-overlapping geometry for a single {@link JutsuTreeCategory} tab.
 */
public final class JutsuTreeLayout {

    public record LaneHeader(String laneKey, int y, int height) {
    }

    private final JutsuTreeCategory category;
    private final List<JutsuTreeNode> nodes;
    private final Map<Identifier, JutsuTreeNode> nodesById;
    private final List<JutsuTreeEdge> edges;
    private final List<LaneHeader> laneHeaders;
    private final int contentWidth;
    private final int contentHeight;

    public JutsuTreeLayout(JutsuTreeCategory category,
                           List<JutsuTreeNode> nodes,
                           Map<Identifier, JutsuTreeNode> nodesById,
                           List<JutsuTreeEdge> edges,
                           List<LaneHeader> laneHeaders,
                           int contentWidth,
                           int contentHeight) {
        this.category = category;
        this.nodes = Collections.unmodifiableList(nodes);
        this.nodesById = Collections.unmodifiableMap(nodesById);
        this.edges = Collections.unmodifiableList(edges);
        this.laneHeaders = Collections.unmodifiableList(laneHeaders);
        this.contentWidth = Math.max(0, contentWidth);
        this.contentHeight = Math.max(0, contentHeight);
    }

    public JutsuTreeCategory category() {
        return this.category;
    }

    public List<JutsuTreeNode> nodes() {
        return this.nodes;
    }

    @Nullable
    public JutsuTreeNode getNode(@Nullable Identifier id) {
        return id != null ? this.nodesById.get(id) : null;
    }

    public List<JutsuTreeEdge> edges() {
        return this.edges;
    }

    public List<LaneHeader> laneHeaders() {
        return this.laneHeaders;
    }

    public int contentWidth() {
        return this.contentWidth;
    }

    public int contentHeight() {
        return this.contentHeight;
    }

    public int maxPanX(int viewportWidth) {
        return Math.max(0, this.contentWidth - Math.max(0, viewportWidth));
    }

    public int maxPanY(int viewportHeight) {
        return Math.max(0, this.contentHeight - Math.max(0, viewportHeight));
    }

    public double clampPanX(double panX, int viewportWidth) {
        return Math.max(0.0, Math.min(maxPanX(viewportWidth), panX));
    }

    public double clampPanY(double panY, int viewportHeight) {
        return Math.max(0.0, Math.min(maxPanY(viewportHeight), panY));
    }

    /**
     * Resolves the node under screen coordinates {@code (mouseX, mouseY)}, strictly rejecting
     * coordinates outside the clipped viewport rectangle.
     */
    @Nullable
    public JutsuTreeNode findNodeAt(double mouseX, double mouseY,
                                    int viewportX, int viewportY,
                                    int viewportWidth, int viewportHeight,
                                    double panX, double panY) {
        if (viewportWidth <= 0 || viewportHeight <= 0) {
            return null;
        }
        if (mouseX < viewportX || mouseX >= viewportX + viewportWidth
                || mouseY < viewportY || mouseY >= viewportY + viewportHeight) {
            return null;
        }
        double canvasX = mouseX - viewportX + panX;
        double canvasY = mouseY - viewportY + panY;
        for (JutsuTreeNode node : this.nodes) {
            if (node.contains(canvasX, canvasY)) {
                return node;
            }
        }
        return null;
    }
}
