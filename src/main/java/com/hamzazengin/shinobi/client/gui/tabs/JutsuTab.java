package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.client.gui.tabs.jutsu.JutsuTabCanvasRenderer;
import com.hamzazengin.shinobi.client.gui.tabs.jutsu.JutsuTabDetailPanel;
import com.hamzazengin.shinobi.client.gui.tabs.jutsu.JutsuTabLoadoutController;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeCategory;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeLayout;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeModel;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeNode;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Data-driven visual Jutsu Tree &amp; 8-slot loadout tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 * Delegates rendering and loadout controls to {@code client.gui.tabs.jutsu}.
 */
public class JutsuTab implements NinjaMenuTab {

    public static final int PREFERRED_WIDTH = 460;
    public static final int PREFERRED_HEIGHT = 250;
    public static final int SIDE_BY_SIDE_MIN_WIDTH = 300;
    private static final int TOP_BAR_H = 22;

    private JutsuTreeModel treeModel;
    private JutsuTreeCategory activeCategory = JutsuTreeCategory.ELEMENTAL;
    private boolean myClanOnly = false;
    private int editingWheelSlot = -1;
    @Nullable
    private Identifier selectedNodeId = null;

    private final JutsuTreeViewport viewport = new JutsuTreeViewport();

    // Cached viewport bounds updated on init/render for mouse interaction
    private int canvasX;
    private int canvasY;
    private int canvasW;
    private int canvasH;
    @Nullable
    private JutsuTreeLayout currentLayout;

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.jutsus");
    }

    @Override
    public int preferredBoxWidth(int screenWidth, int defaultWidth) {
        return Math.max(defaultWidth, Math.min(PREFERRED_WIDTH, screenWidth - 16));
    }

    @Override
    public int preferredBoxHeight(int screenHeight, int defaultHeight) {
        return Math.max(defaultHeight, Math.min(PREFERRED_HEIGHT, screenHeight - 62));
    }

    @Override
    public void onSelected() {
        if (this.currentLayout != null) {
            this.viewport.resetView(this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
        } else {
            this.viewport.resetView(1, 1, 1, 1);
        }
    }

    public int getJutsuPage() { return 0; }
    public int getEditingWheelSlot() { return this.editingWheelSlot; }
    public JutsuTreeCategory getActiveCategory() { return this.activeCategory; }
    public boolean isMyClanOnly() { return this.myClanOnly; }

    private JutsuTreeModel ensureModel() {
        if (this.treeModel == null || this.treeModel.totalNodeCount() == 0) {
            this.treeModel = JutsuTreeModel.buildFromRegistry();
        }
        return this.treeModel;
    }

    @Nullable
    private String resolvePlayerClanPath(@Nullable INinjaData ninjaData) {
        if (ninjaData == null || ninjaData.getClan() == null) {
            return null;
        }
        return ninjaData.getClan().getPath();
    }

    private JutsuTreeLayout rebuildLayout(@Nullable INinjaData ninjaData) {
        JutsuTreeModel model = ensureModel();
        String playerClan = resolvePlayerClanPath(ninjaData);
        boolean filterClan = this.activeCategory == JutsuTreeCategory.CLAN && this.myClanOnly && playerClan != null;
        this.currentLayout = model.layout(this.activeCategory, playerClan, filterClan);
        return this.currentLayout;
    }

    private boolean isSideBySide(int boxWidth) {
        return boxWidth >= SIDE_BY_SIDE_MIN_WIDTH;
    }

    private void computeRegions(TabContext context) {
        int boxX = context.centerX() - context.boxWidth() / 2;
        int boxY = context.boxY();
        int boxW = context.boxWidth();
        int boxH = context.boxHeight();

        int bodyY = boxY + TOP_BAR_H + 3;
        int bodyH = Math.max(40, boxH - TOP_BAR_H - 6);

        if (isSideBySide(boxW)) {
            int detailW = Math.min(138, Math.max(114, boxW / 3));
            this.canvasX = boxX + 4;
            this.canvasY = bodyY;
            this.canvasW = Math.max(80, boxW - detailW - 12);
            this.canvasH = bodyH;
        } else {
            int detailH = Math.max(66, Math.min(82, bodyH / 2));
            this.canvasX = boxX + 4;
            this.canvasY = bodyY;
            this.canvasW = Math.max(80, boxW - 8);
            this.canvasH = Math.max(40, bodyH - detailH - 4);
        }
    }

    @Override
    public void init(TabContext context) {
        INinjaData ninjaData = context.ninjaData();
        if (this.editingWheelSlot < 0 || this.editingWheelSlot >= INinjaData.MAX_JUTSU_SLOTS) {
            this.editingWheelSlot = ninjaData != null
                    ? Math.max(0, Math.min(INinjaData.MAX_JUTSU_SLOTS - 1, ninjaData.getSelectedJutsuSlot()))
                    : 0;
        }

        computeRegions(context);
        JutsuTreeLayout layout = rebuildLayout(ninjaData);

        if (this.selectedNodeId == null || layout.getNode(this.selectedNodeId) == null) {
            this.selectedNodeId = layout.nodes().isEmpty() ? null : layout.nodes().getFirst().id();
        }
        this.viewport.clampPan(this.canvasW, this.canvasH, layout.contentWidth(), layout.contentHeight());

        int boxX = context.centerX() - context.boxWidth() / 2;
        int boxY = context.boxY();
        int boxW = context.boxWidth();
        int boxH = context.boxHeight();

        int catGap = 3;
        int catW = Math.min(76, Math.max(54, (boxW - 120) / 3));
        int catX = boxX + 4;
        int catY = boxY + 2;
        for (JutsuTreeCategory category : JutsuTreeCategory.values()) {
            final JutsuTreeCategory targetCat = category;
            boolean isActive = this.activeCategory == category;
            Component label = isActive
                    ? Component.literal("§6§l").append(Component.translatable(category.getTranslationKey()))
                    : Component.translatable(category.getTranslationKey());
            Button catBtn = Button.builder(label, b -> {
                if (this.activeCategory != targetCat) {
                    this.activeCategory = targetCat;
                    this.viewport.resetView(this.canvasW, this.canvasH, layout.contentWidth(), layout.contentHeight());
                    this.selectedNodeId = null;
                    context.reinit();
                }
            }).bounds(catX, catY, catW, 18).build();
            context.addWidget(catBtn);
            catX += catW + catGap;
        }

        if (this.activeCategory == JutsuTreeCategory.CLAN) {
            String filterKey = this.myClanOnly
                    ? "shinobi.gui.tree.filter.all_clans"
                    : "shinobi.gui.tree.filter.my_clan";
            int filterW = Math.min(84, Math.max(56, boxX + boxW - 54 - catX));
            if (filterW >= 46) {
                Button filterBtn = Button.builder(Component.translatable(filterKey), b -> {
                    this.myClanOnly = !this.myClanOnly;
                    this.viewport.resetView(this.canvasW, this.canvasH, layout.contentWidth(), layout.contentHeight());
                    this.selectedNodeId = null;
                    context.reinit();
                }).bounds(catX + 2, catY, filterW, 18).build();
                context.addWidget(filterBtn);
            }
        }

        JutsuTabLoadoutController.initLoadoutWidgets(
                context, ninjaData, layout, this.selectedNodeId, this.editingWheelSlot,
                slot -> this.editingWheelSlot = slot,
                isSideBySide(boxW), this.canvasX, this.canvasW, boxX, boxY, boxW, boxH);
    }

    @Nullable
    private JutsuTreeNode findNodeAtViewport(@Nullable JutsuTreeLayout layout, double mouseX, double mouseY) {
        if (layout == null) {
            return null;
        }
        if (mouseX < this.canvasX || mouseX >= this.canvasX + this.canvasW
                || mouseY < this.canvasY || mouseY >= this.canvasY + this.canvasH) {
            return null;
        }
        double cx = this.viewport.screenToCanvasX(mouseX, this.canvasX);
        double cy = this.viewport.screenToCanvasY(mouseY, this.canvasY);
        for (JutsuTreeNode node : layout.nodes()) {
            if (cx >= node.x() && cx <= node.x() + node.width()
                    && cy >= node.y() && cy <= node.y() + node.height()) {
                return node;
            }
        }
        return null;
    }

    private int zoomBarX() { return this.canvasX + this.canvasW - JutsuTabCanvasRenderer.ZOOM_BAR_W - 4; }
    private int zoomBarY() { return this.canvasY + this.canvasH - JutsuTabCanvasRenderer.ZOOM_BAR_H - 4; }

    private boolean handleZoomBarClick(double mouseX, double mouseY, int button) {
        if (button != 0 || this.currentLayout == null) {
            return false;
        }
        int bx = zoomBarX();
        int by = zoomBarY();
        if (mouseX < bx || mouseX >= bx + JutsuTabCanvasRenderer.ZOOM_BAR_W
                || mouseY < by || mouseY >= by + JutsuTabCanvasRenderer.ZOOM_BAR_H) {
            return false;
        }
        if (mouseX < bx + JutsuTabCanvasRenderer.ZOOM_BTN_W) {
            this.viewport.zoomByCenter(-1.0D, this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
        } else if (mouseX < bx + JutsuTabCanvasRenderer.ZOOM_BTN_W + JutsuTabCanvasRenderer.ZOOM_PCT_W) {
            this.viewport.resetView(this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
        } else {
            this.viewport.zoomByCenter(1.0D, this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.currentLayout == null
                || mouseX < this.canvasX || mouseX >= this.canvasX + this.canvasW
                || mouseY < this.canvasY || mouseY >= this.canvasY + this.canvasH) {
            return false;
        }
        if (Math.abs(scrollY) > 0.001D) {
            this.viewport.zoomAt(mouseX, mouseY, scrollY,
                    this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
            return true;
        }
        if (Math.abs(scrollX) > 0.001D) {
            this.viewport.beginPointer(mouseX, mouseY);
            this.viewport.dragPointer(mouseX + 10.0D, mouseY, scrollX * 22.0D, 0.0D,
                    this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
            this.viewport.endPointer();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(TabContext context, double mouseX, double mouseY, int button) {
        if (this.currentLayout == null
                || mouseX < this.canvasX || mouseX >= this.canvasX + this.canvasW
                || mouseY < this.canvasY || mouseY >= this.canvasY + this.canvasH) {
            return false;
        }
        if (handleZoomBarClick(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 1) {
            JutsuTreeNode hit = findNodeAtViewport(this.currentLayout, mouseX, mouseY);
            if (hit != null) {
                this.selectedNodeId = hit.id();
                if (context.ninjaData() != null) {
                    this.editingWheelSlot = JutsuTabLoadoutController.quickToggleOrAssign(
                            context.ninjaData(), hit, this.editingWheelSlot);
                }
                context.reinit();
                return true;
            }
            return false;
        }
        if (button == 0 || button == 2) {
            this.viewport.beginPointer(mouseX, mouseY, button);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(TabContext context, double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!this.viewport.isPointerDown() || button != this.viewport.getPointerButton() || this.currentLayout == null) {
            return false;
        }
        return this.viewport.dragPointer(mouseX, mouseY, dragX, dragY,
                this.canvasW, this.canvasH,
                this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
    }

    @Override
    public boolean mouseReleased(TabContext context, double mouseX, double mouseY, int button) {
        if (this.viewport.isPointerDown() && button == this.viewport.getPointerButton()) {
            boolean wasDrag = this.viewport.endPointer();
            if (!wasDrag && button == 0 && this.currentLayout != null) {
                JutsuTreeNode hit = findNodeAtViewport(this.currentLayout, mouseX, mouseY);
                if (hit != null) {
                    this.selectedNodeId = hit.id();
                    context.reinit();
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        Font font = context.font();
        computeRegions(context);
        JutsuTreeLayout layout = rebuildLayout(ninjaData);
        this.viewport.clampPan(this.canvasW, this.canvasH, layout.contentWidth(), layout.contentHeight());

        int boxX = context.centerX() - context.boxWidth() / 2;
        int boxY = context.boxY();
        int boxW = context.boxWidth();
        int boxH = context.boxHeight();

        graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xCC111118);
        graphics.outline(boxX, boxY, boxW, boxH, 0xFF444466);
        graphics.fill(boxX, boxY + TOP_BAR_H, boxX + boxW, boxY + TOP_BAR_H + 1, 0xFF33334A);

        int unlockedCount = 0;
        for (JutsuTreeNode node : layout.nodes()) {
            if (JutsuUnlockRules.checkAbilityUnlocked(ninjaData, node.ability(), node.id())) {
                unlockedCount++;
            }
        }
        String countText = Component.translatable("shinobi.gui.tree.counter", unlockedCount, layout.nodes().size()).getString();
        graphics.text(font, countText, boxX + boxW - font.width(countText) - 6, boxY + 7, 0xFFCCCCDD);

        graphics.fill(this.canvasX, this.canvasY, this.canvasX + this.canvasW, this.canvasY + this.canvasH, 0xDD0B0B12);
        graphics.outline(this.canvasX, this.canvasY, this.canvasW, this.canvasH, 0xFF33334A);

        JutsuTreeNode hoveredNode = findNodeAtViewport(layout, mouseX, mouseY);
        JutsuTabCanvasRenderer.renderTreeCanvas(graphics, font, ninjaData, layout, this.viewport,
                this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                resolvePlayerClanPath(ninjaData), this.selectedNodeId, hoveredNode);
        JutsuTabCanvasRenderer.renderZoomControls(graphics, font, this.viewport, zoomBarX(), zoomBarY());
        JutsuTabDetailPanel.renderDetailPanel(graphics, font, ninjaData, layout, this.selectedNodeId,
                isSideBySide(boxW), this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                boxX, boxY, boxW, boxH);
    }

    @Override
    public void renderPostWidgets(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null || this.currentLayout == null || this.viewport.didDrag()) {
            return;
        }
        JutsuTreeNode hovered = findNodeAtViewport(this.currentLayout, mouseX, mouseY);
        if (hovered != null) {
            JutsuTabDetailPanel.renderNodeTooltip(graphics, context.font(), ninjaData, hovered, mouseX, mouseY);
        }
    }

    public static float resolveEffectiveChakraCost(Ability ability, @Nullable Player player, @Nullable INinjaData ninjaData) {
        return JutsuTabDetailPanel.resolveEffectiveChakraCost(ability, player, ninjaData);
    }

    public static int resolveEffectiveCooldown(Ability ability, @Nullable INinjaData ninjaData) {
        return JutsuTabDetailPanel.resolveEffectiveCooldown(ability, ninjaData);
    }

    public static float resolveEffectiveDamage(Ability ability, @Nullable INinjaData ninjaData) {
        return JutsuTabDetailPanel.resolveEffectiveDamage(ability, ninjaData);
    }
}
