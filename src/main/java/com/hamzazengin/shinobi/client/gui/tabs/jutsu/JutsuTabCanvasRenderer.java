package com.hamzazengin.shinobi.client.gui.tabs.jutsu;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeCategory;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeEdge;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeLayout;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeModel;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeNode;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport;
import com.hamzazengin.shinobi.client.gui.tree.NodeVisualState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/**
 * Renders the pannable/zoomable Jutsu tree canvas and zoom control bar.
 */
public final class JutsuTabCanvasRenderer {

    public static final int ZOOM_BAR_H = 14;
    public static final int ZOOM_BTN_W = 14;
    public static final int ZOOM_PCT_W = 30;
    public static final int ZOOM_BAR_W = ZOOM_BTN_W + ZOOM_PCT_W + ZOOM_BTN_W;

    private JutsuTabCanvasRenderer() {
    }

    public static void renderZoomControls(GuiGraphicsExtractor graphics, Font font,
                                          JutsuTreeViewport viewport, int bx, int by) {
        graphics.fill(bx, by, bx + ZOOM_BAR_W, by + ZOOM_BAR_H, 0xDD111520);
        graphics.outline(bx, by, ZOOM_BAR_W, ZOOM_BAR_H, 0xFF334155);
        graphics.fill(bx + ZOOM_BTN_W, by + 1, bx + ZOOM_BTN_W + 1, by + ZOOM_BAR_H - 1, 0xFF334155);
        graphics.fill(bx + ZOOM_BTN_W + ZOOM_PCT_W, by + 1, bx + ZOOM_BTN_W + ZOOM_PCT_W + 1, by + ZOOM_BAR_H - 1, 0xFF334155);

        graphics.text(font, "-", bx + 5, by + 3, 0xFFE2E8F0, false);
        String pct = viewport.getZoomPercent() + "%";
        graphics.text(font, pct, bx + ZOOM_BTN_W + (ZOOM_PCT_W - font.width(pct)) / 2, by + 3, 0xFFCBD5E1, false);
        graphics.text(font, "+", bx + ZOOM_BTN_W + ZOOM_PCT_W + 4, by + 3, 0xFFE2E8F0, false);
    }

    public static void renderTreeCanvas(GuiGraphicsExtractor graphics,
                                        Font font,
                                        INinjaData ninjaData,
                                        JutsuTreeLayout layout,
                                        JutsuTreeViewport viewport,
                                        int canvasX, int canvasY, int canvasW, int canvasH,
                                        @Nullable String playerClan,
                                        @Nullable Identifier selectedNodeId,
                                        @Nullable JutsuTreeNode hoveredNode) {
        graphics.enableScissor(canvasX + 1, canvasY + 1, canvasX + canvasW - 1, canvasY + canvasH - 1);
        float zoom = viewport.getZoom();
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate((float) canvasX, (float) canvasY);
            graphics.pose().scale(zoom, zoom);
            graphics.pose().translate((float) -viewport.getPanX(), (float) -viewport.getPanY());

            renderLaneHeaders(graphics, font, layout, canvasW, playerClan);
            renderEdges(graphics, font, ninjaData, layout, selectedNodeId, hoveredNode);
            renderNodes(graphics, font, ninjaData, layout, playerClan, selectedNodeId, hoveredNode);
        } finally {
            graphics.pose().popMatrix();
        }
        graphics.disableScissor();
    }

    private static void renderLaneHeaders(GuiGraphicsExtractor graphics, Font font,
                                          JutsuTreeLayout layout, int canvasW,
                                          @Nullable String playerClan) {
        for (JutsuTreeLayout.LaneHeader header : layout.laneHeaders()) {
            int hy = header.y();
            int accent = JutsuTabDetailPanel.resolveLaneAccentColor(layout.category(), header.laneKey());
            boolean isOtherClan = layout.category() == JutsuTreeCategory.CLAN
                    && (playerClan == null || !playerClan.equals(header.laneKey()));
            int labelColor = isOtherClan ? 0xFF777788 : (0xFF000000 | (accent & 0x00FFFFFF));
            String laneLabel = JutsuTabDetailPanel.formatLaneLabel(layout.category(), header.laneKey());
            graphics.text(font, laneLabel, JutsuTreeModel.CANVAS_PAD_X, hy + 1, labelColor);
            int lineX = JutsuTreeModel.CANVAS_PAD_X + font.width(laneLabel) + 4;
            int lineEnd = Math.max(layout.contentWidth() - JutsuTreeModel.CANVAS_PAD_X, canvasW - 8);
            if (lineEnd > lineX) {
                graphics.fill(lineX, hy + 5, lineEnd, hy + 6,
                        isOtherClan ? 0x44555566 : ((accent & 0x00FFFFFF) | 0x55000000));
            }
        }
    }

    private static void renderEdges(GuiGraphicsExtractor graphics, Font font, INinjaData ninjaData,
                                    JutsuTreeLayout layout, @Nullable Identifier selectedNodeId,
                                    @Nullable JutsuTreeNode hoveredNode) {
        for (JutsuTreeEdge edge : layout.edges()) {
            JutsuTreeNode src = layout.getNode(edge.sourceId());
            JutsuTreeNode dst = layout.getNode(edge.targetId());
            if (src == null || dst == null) {
                continue;
            }
            NodeVisualState srcState = NodeVisualState.resolve(src.ability(), src.id(), ninjaData);
            NodeVisualState dstState = NodeVisualState.resolve(dst.ability(), dst.id(), ninjaData);
            boolean isHighlighted = (selectedNodeId != null && (edge.sourceId().equals(selectedNodeId) || edge.targetId().equals(selectedNodeId)))
                    || (hoveredNode != null && (edge.sourceId().equals(hoveredNode.id()) || edge.targetId().equals(hoveredNode.id())));

            int lineColor;
            if (isHighlighted) {
                lineColor = 0xFFFFD166;
            } else if (srcState == NodeVisualState.LOCKED || srcState == NodeVisualState.AVAILABLE) {
                lineColor = 0x88555566;
            } else if (dstState == NodeVisualState.UNLOCKED || dstState == NodeVisualState.EQUIPPED) {
                lineColor = 0xFF4ADE80;
            } else {
                lineColor = 0xBB7AA2F7;
            }

            int x1 = src.rightEdgeX();
            int y1 = src.centerY();
            int x2 = dst.x();
            int y2 = dst.centerY();
            int midX = (x1 + x2) / 2;

            drawHorizontalLine(graphics, x1, midX, y1, lineColor);
            drawVerticalLine(graphics, midX, y1, y2, lineColor);
            drawHorizontalLine(graphics, midX, x2, y2, lineColor);
            graphics.fill(x2 - 2, y2 - 1, x2, y2 + 2, lineColor);

            if (isHighlighted && edge.requiredMastery() > 0) {
                String tag = "sharingan".equals(edge.sourceId().getPath()) && edge.requiredMastery() >= 700
                        ? "MS"
                        : "M" + edge.requiredMastery();
                int tw = font.width(tag);
                int lx = midX - tw / 2;
                int ly = (y1 + y2) / 2 - 4;
                graphics.fill(lx - 1, ly - 1, lx + tw + 1, ly + font.lineHeight, 0xEE0B0B12);
                graphics.text(font, tag, lx, ly, 0xFFFFD166);
            }
        }
    }

    private static void renderNodes(GuiGraphicsExtractor graphics, Font font, INinjaData ninjaData,
                                    JutsuTreeLayout layout, @Nullable String playerClan,
                                    @Nullable Identifier selectedNodeId,
                                    @Nullable JutsuTreeNode hoveredNode) {
        for (JutsuTreeNode node : layout.nodes()) {
            int nx = node.x();
            int ny = node.y();
            int nw = node.width();
            int nh = node.height();

            NodeVisualState state = NodeVisualState.resolve(node.ability(), node.id(), ninjaData);
            boolean isSelected = node.id().equals(selectedNodeId);
            boolean isHovered = hoveredNode != null && node.id().equals(hoveredNode.id());
            boolean isOtherClan = layout.category() == JutsuTreeCategory.CLAN
                    && node.requiredClanPath() != null
                    && (playerClan == null || !playerClan.equals(node.requiredClanPath()));

            int accentColor = JutsuTabDetailPanel.resolveLaneAccentColor(node.category(), node.laneKey());
            int bgColor = switch (state) {
                case EQUIPPED -> 0xDD152E1E;
                case UNLOCKED -> 0xDD14212B;
                case AVAILABLE -> 0xDD2A2112;
                case LOCKED -> isOtherClan ? 0xAA121218 : 0xCC161620;
            };
            int borderColor;
            if (isSelected) {
                borderColor = 0xFFFFC857;
            } else if (isHovered) {
                borderColor = 0xFF93C5FD;
            } else {
                borderColor = switch (state) {
                    case EQUIPPED -> 0xFF4ADE80;
                    case UNLOCKED -> 0xFF4E89AE;
                    case AVAILABLE -> 0xFFD97706;
                    case LOCKED -> isOtherClan ? 0xFF2B2B38 : 0xFF3E3E52;
                };
            }

            graphics.fill(nx, ny, nx + nw, ny + nh, bgColor);
            graphics.outline(nx, ny, nw, nh, borderColor);
            graphics.fill(nx + 1, ny + 1, nx + 3, ny + nh - 1,
                    isOtherClan ? 0xFF3A3A4A : (0xFF000000 | (accentColor & 0x00FFFFFF)));

            String stateGlyph = switch (state) {
                case AVAILABLE -> "§6✦";
                case LOCKED -> "§8×";
                default -> "";
            };
            int glyphW = stateGlyph.isEmpty() ? 0 : font.width(stateGlyph) + 2;
            String rawName = Component.translatable(node.ability().getTranslationKey()).getString();
            int maxNameW = Math.max(20, nw - 8 - glyphW);
            String shortName = font.width(rawName) > maxNameW
                    ? font.plainSubstrByWidth(rawName, Math.max(10, maxNameW - 6)) + "…"
                    : rawName;
            int nameColor = switch (state) {
                case EQUIPPED -> 0xFFE6FFEA;
                case UNLOCKED -> 0xFFE8EEF5;
                case AVAILABLE -> 0xFFFDE68A;
                case LOCKED -> isOtherClan ? 0xFF777788 : 0xFF9999AA;
            };
            graphics.text(font, shortName, nx + 5, ny + 3, nameColor);
            if (!stateGlyph.isEmpty()) {
                graphics.text(font, stateGlyph, nx + nw - glyphW - 1, ny + 3, 0xFFFFFFFF);
            }

            int mastery = ninjaData.getMastery(node.id());
            int tier = Ability.getMasteryTier(mastery);
            int dotY = ny + nh - 7;
            for (int t = 1; t <= 5; t++) {
                int dx = nx + 5 + (t - 1) * 5;
                int dotColor = (state == NodeVisualState.LOCKED || state == NodeVisualState.AVAILABLE)
                        ? 0xFF2B2B3A
                        : (t <= tier ? 0xFF5EEAD4 : 0xFF334155);
                graphics.fill(dx, dotY, dx + 3, dotY + 3, dotColor);
            }

            int equippedSlot = NodeVisualState.resolveEquippedSlot(node.id(), ninjaData);
            String rightTag;
            int rightColor;
            if (equippedSlot >= 0) {
                rightTag = "#" + (equippedSlot + 1);
                rightColor = 0xFF4ADE80;
            } else if (node.dojutsu()) {
                rightTag = "D";
                rightColor = 0xFFC084FC;
            } else if (node.utility()) {
                rightTag = "U";
                rightColor = 0xFF94A3B8;
            } else {
                rightTag = "T" + tier;
                rightColor = state == NodeVisualState.LOCKED ? 0xFF666677 : 0xFF99AABB;
            }
            graphics.text(font, rightTag, nx + nw - font.width(rightTag) - 3, ny + nh - 9, rightColor);
        }
    }

    private static void drawHorizontalLine(GuiGraphicsExtractor graphics, int x1, int x2, int y, int color) {
        int start = Math.min(x1, x2);
        int end = Math.max(x1, x2);
        graphics.fill(start, y, end + 1, y + 1, color);
    }

    private static void drawVerticalLine(GuiGraphicsExtractor graphics, int x, int y1, int y2, int color) {
        int start = Math.min(y1, y2);
        int end = Math.max(y1, y2);
        graphics.fill(x, start, x + 1, end + 1, color);
    }
}
