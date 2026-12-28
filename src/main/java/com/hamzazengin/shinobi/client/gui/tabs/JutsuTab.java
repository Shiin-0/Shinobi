package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.gui.NinjaMenuRenderUtils;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeCategory;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeEdge;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeLayout;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeModel;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeNode;
import com.hamzazengin.shinobi.client.gui.tree.NodeVisualState;
import com.hamzazengin.shinobi.network.c2s.ServerUpdateJutsuLoadoutPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Data-driven visual Jutsu Tree &amp; 8-slot loadout tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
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

    private final com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport viewport =
            new com.hamzazengin.shinobi.client.gui.tree.JutsuTreeViewport();

    // Cached viewport bounds updated on init/render for mouse interaction
    private int canvasX;
    private int canvasY;
    private int canvasW;
    private int canvasH;
    @Nullable
    private JutsuTreeLayout currentLayout;

    // Compact bottom-right zoom bar geometry: [- | 100% | +]
    private static final int ZOOM_BAR_H = 14;
    private static final int ZOOM_BTN_W = 14;
    private static final int ZOOM_PCT_W = 30;
    private static final int ZOOM_BAR_W = ZOOM_BTN_W + ZOOM_PCT_W + ZOOM_BTN_W;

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

    public int getJutsuPage() {
        return 0;
    }

    public int getEditingWheelSlot() {
        return this.editingWheelSlot;
    }

    public JutsuTreeCategory getActiveCategory() {
        return this.activeCategory;
    }

    public boolean isMyClanOnly() {
        return this.myClanOnly;
    }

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

        // Top Bar: 3 Category Tab Buttons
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

        // Optional Clan filter toggle (shown only in CLAN tab)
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

        // Detail & 8-Slot Loadout Buttons
        initLoadoutWidgets(context, ninjaData, layout, boxX, boxY, boxW, boxH);
    }

    private void initLoadoutWidgets(TabContext context,
                                    @Nullable INinjaData ninjaData,
                                    JutsuTreeLayout layout,
                                    int boxX, int boxY, int boxW, int boxH) {
        JutsuTreeNode selectedNode = this.selectedNodeId != null ? layout.getNode(this.selectedNodeId) : null;
        boolean canAssignSelected = selectedNode != null
                && selectedNode.wheelEquippable()
                && ninjaData != null
                && JutsuUnlockRules.checkAbilityUnlocked(ninjaData, selectedNode.ability(), selectedNode.id());

        int panelX;
        int panelW;
        int slotStartY;
        int cols;
        int rows;
        int slotBtnW;
        int slotBtnH;
        int slotGap = 2;

        if (isSideBySide(boxW)) {
            int detailW = boxW - this.canvasW - 12;
            panelX = this.canvasX + this.canvasW + 4;
            panelW = detailW;
            cols = 4;
            rows = 2;
            slotBtnW = Math.max(24, (panelW - 8 - slotGap * (cols - 1)) / cols);
            slotBtnH = 16;
            slotStartY = boxY + boxH - (rows * slotBtnH + (rows - 1) * slotGap + 22);
        } else {
            panelX = boxX + 4;
            panelW = boxW - 8;
            cols = 8;
            rows = 1;
            slotBtnW = Math.max(20, (panelW - 8 - slotGap * (cols - 1)) / cols);
            slotBtnH = 16;
            slotStartY = boxY + boxH - slotBtnH - 22;
        }

        int gridTotalW = cols * slotBtnW + (cols - 1) * slotGap;
        int gridStartX = panelX + (panelW - gridTotalW) / 2;

        for (int slot = 0; slot < INinjaData.MAX_JUTSU_SLOTS; slot++) {
            final int targetSlot = slot;
            int col = slot % cols;
            int row = slot / cols;
            Identifier equippedId = ninjaData != null ? ninjaData.getEquippedJutsu(slot) : null;
            Ability equippedAbility = equippedId != null ? ShinobiAbilities.getAbility(equippedId) : null;
            boolean isOccupied = equippedId != null;
            boolean isTargetSelected = slot == this.editingWheelSlot;
            boolean hasSelectedHere = selectedNode != null && selectedNode.id().equals(equippedId);

            String labelText;
            if (hasSelectedHere) {
                labelText = "§a§l" + (slot + 1);
            } else if (isTargetSelected) {
                labelText = "§6" + (slot + 1) + (isOccupied ? "•" : "");
            } else if (isOccupied) {
                labelText = "§f" + (slot + 1) + "•";
            } else {
                labelText = "§7" + (slot + 1);
            }

            Button slotBtn = Button.builder(Component.literal(labelText), b -> {
                if (ninjaData == null) {
                    return;
                }
                this.editingWheelSlot = targetSlot;
                if (canAssignSelected) {
                    assignToSlot(ninjaData, targetSlot, selectedNode.id());
                } else {
                    ClientPacketDistributor.sendToServer(ServerUpdateJutsuLoadoutPacket.selectSlot(targetSlot));
                    ninjaData.setSelectedJutsuSlot(targetSlot);
                }
                context.reinit();
            }).bounds(gridStartX + col * (slotBtnW + slotGap), slotStartY + row * (slotBtnH + slotGap), slotBtnW, slotBtnH).build();

            if (equippedAbility != null) {
                slotBtn.setTooltip(Tooltip.create(
                        Component.literal("#" + (slot + 1) + ": ").withStyle(ChatFormatting.GOLD)
                                .append(Component.translatable(equippedAbility.getTranslationKey()).copy().withStyle(ChatFormatting.WHITE))
                ));
            } else {
                slotBtn.setTooltip(Tooltip.create(
                        Component.literal("#" + (slot + 1) + ": ").withStyle(ChatFormatting.GOLD)
                                .append(Component.translatable("naruto.gui.jutsu_wheel.empty").copy().withStyle(ChatFormatting.GRAY))
                ));
            }
            context.addWidget(slotBtn);
        }

        // Clear button for the active/equipped slot
        int clearY = slotStartY + rows * slotBtnH + (rows - 1) * slotGap + 3;
        int clearW = Math.min(panelW - 8, 68);
        int equippedSlotOfSelected = selectedNode != null ? NodeVisualState.resolveEquippedSlot(selectedNode.id(), ninjaData) : -1;
        int slotToClear = equippedSlotOfSelected >= 0 ? equippedSlotOfSelected : this.editingWheelSlot;
        Button clearBtn = Button.builder(Component.translatable("naruto.gui.ninja_menu.jutsu.clear_slot"), b -> {
            if (ninjaData != null && slotToClear >= 0 && slotToClear < INinjaData.MAX_JUTSU_SLOTS) {
                assignToSlot(ninjaData, slotToClear, null);
                context.reinit();
            }
        }).bounds(panelX + (panelW - clearW) / 2, clearY, clearW, 15).build();
        clearBtn.active = ninjaData != null && slotToClear >= 0 && ninjaData.getEquippedJutsu(slotToClear) != null;
        context.addWidget(clearBtn);
    }

    private void assignToSlot(INinjaData ninjaData, int slot, @Nullable Identifier abilityId) {
        ClientPacketDistributor.sendToServer(ServerUpdateJutsuLoadoutPacket.assignSlot(slot, abilityId));
        ninjaData.setEquippedJutsu(slot, abilityId);
    }

    private void quickToggleOrAssign(INinjaData ninjaData, JutsuTreeNode node) {
        if (!node.wheelEquippable()) {
            return;
        }
        if (!JutsuUnlockRules.checkAbilityUnlocked(ninjaData, node.ability(), node.id())) {
            return;
        }
        int existingSlot = NodeVisualState.resolveEquippedSlot(node.id(), ninjaData);
        if (existingSlot >= 0) {
            assignToSlot(ninjaData, existingSlot, null);
            return;
        }
        int targetSlot = this.editingWheelSlot;
        if (targetSlot < 0 || targetSlot >= INinjaData.MAX_JUTSU_SLOTS || ninjaData.getEquippedJutsu(targetSlot) != null) {
            for (int s = 0; s < INinjaData.MAX_JUTSU_SLOTS; s++) {
                if (ninjaData.getEquippedJutsu(s) == null) {
                    targetSlot = s;
                    break;
                }
            }
        }
        if (targetSlot < 0 || targetSlot >= INinjaData.MAX_JUTSU_SLOTS) {
            targetSlot = 0;
        }
        this.editingWheelSlot = targetSlot;
        assignToSlot(ninjaData, targetSlot, node.id());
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

    private int zoomBarX() {
        return this.canvasX + this.canvasW - ZOOM_BAR_W - 4;
    }

    private int zoomBarY() {
        return this.canvasY + this.canvasH - ZOOM_BAR_H - 4;
    }

    private boolean handleZoomBarClick(double mouseX, double mouseY, int button) {
        if (button != 0 || this.currentLayout == null) {
            return false;
        }
        int bx = zoomBarX();
        int by = zoomBarY();
        if (mouseX < bx || mouseX >= bx + ZOOM_BAR_W || mouseY < by || mouseY >= by + ZOOM_BAR_H) {
            return false;
        }
        if (mouseX < bx + ZOOM_BTN_W) {
            this.viewport.zoomByCenter(-1.0D, this.canvasX, this.canvasY, this.canvasW, this.canvasH,
                    this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
        } else if (mouseX < bx + ZOOM_BTN_W + ZOOM_PCT_W) {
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
        if (this.currentLayout == null) {
            return false;
        }
        if (mouseX < this.canvasX || mouseX >= this.canvasX + this.canvasW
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
        if (this.currentLayout == null) {
            return false;
        }
        if (mouseX < this.canvasX || mouseX >= this.canvasX + this.canvasW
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
                    quickToggleOrAssign(context.ninjaData(), hit);
                }
                context.reinit();
                return true;
            }
            return false;
        }
        if (button == 0) {
            this.viewport.beginPointer(mouseX, mouseY);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(TabContext context, double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!this.viewport.isPointerDown() || button != 0 || this.currentLayout == null) {
            return false;
        }
        return this.viewport.dragPointer(mouseX, mouseY, dragX, dragY,
                this.canvasW, this.canvasH,
                this.currentLayout.contentWidth(), this.currentLayout.contentHeight());
    }

    @Override
    public boolean mouseReleased(TabContext context, double mouseX, double mouseY, int button) {
        if (this.viewport.isPointerDown() && button == 0) {
            boolean wasDrag = this.viewport.endPointer();
            if (!wasDrag && this.currentLayout != null) {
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

        // Outer minimalist dark panel
        graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xCC111118);
        graphics.outline(boxX, boxY, boxW, boxH, 0xFF444466);

        // Top bar divider + unlocked/total counter
        graphics.fill(boxX, boxY + TOP_BAR_H, boxX + boxW, boxY + TOP_BAR_H + 1, 0xFF33334A);
        int unlockedCount = 0;
        for (JutsuTreeNode node : layout.nodes()) {
            if (JutsuUnlockRules.checkAbilityUnlocked(ninjaData, node.ability(), node.id())) {
                unlockedCount++;
            }
        }
        String countText = Component.translatable("shinobi.gui.tree.counter", unlockedCount, layout.nodes().size()).getString();
        graphics.text(font, countText, boxX + boxW - font.width(countText) - 6, boxY + 7, 0xFFCCCCDD);

        // Canvas viewport background
        graphics.fill(this.canvasX, this.canvasY, this.canvasX + this.canvasW, this.canvasY + this.canvasH, 0xDD0B0B12);
        graphics.outline(this.canvasX, this.canvasY, this.canvasW, this.canvasH, 0xFF33334A);

        JutsuTreeNode hoveredNode = findNodeAtViewport(layout, mouseX, mouseY);

        renderTreeCanvas(graphics, font, ninjaData, layout, hoveredNode);
        renderZoomControls(graphics, font);
        renderDetailPanel(graphics, font, ninjaData, layout, boxX, boxY, boxW, boxH);
    }

    private void renderZoomControls(GuiGraphicsExtractor graphics, Font font) {
        int bx = zoomBarX();
        int by = zoomBarY();
        graphics.fill(bx, by, bx + ZOOM_BAR_W, by + ZOOM_BAR_H, 0xDD111520);
        graphics.outline(bx, by, ZOOM_BAR_W, ZOOM_BAR_H, 0xFF334155);
        graphics.fill(bx + ZOOM_BTN_W, by + 1, bx + ZOOM_BTN_W + 1, by + ZOOM_BAR_H - 1, 0xFF334155);
        graphics.fill(bx + ZOOM_BTN_W + ZOOM_PCT_W, by + 1, bx + ZOOM_BTN_W + ZOOM_PCT_W + 1, by + ZOOM_BAR_H - 1, 0xFF334155);

        graphics.text(font, "-", bx + 5, by + 3, 0xFFE2E8F0, false);
        String pct = this.viewport.getZoomPercent() + "%";
        graphics.text(font, pct, bx + ZOOM_BTN_W + (ZOOM_PCT_W - font.width(pct)) / 2, by + 3, 0xFFCBD5E1, false);
        graphics.text(font, "+", bx + ZOOM_BTN_W + ZOOM_PCT_W + 4, by + 3, 0xFFE2E8F0, false);
    }

    private void renderTreeCanvas(GuiGraphicsExtractor graphics,
                                  Font font,
                                  INinjaData ninjaData,
                                  JutsuTreeLayout layout,
                                  @Nullable JutsuTreeNode hoveredNode) {
        graphics.enableScissor(this.canvasX + 1, this.canvasY + 1, this.canvasX + this.canvasW - 1, this.canvasY + this.canvasH - 1);
        float zoom = this.viewport.getZoom();
        graphics.pose().pushMatrix();
        try {
        graphics.pose().translate((float) this.canvasX, (float) this.canvasY);
        graphics.pose().scale(zoom, zoom);
        graphics.pose().translate((float) -this.viewport.getPanX(), (float) -this.viewport.getPanY());
        int ox = 0;
        int oy = 0;
        String playerClan = resolvePlayerClanPath(ninjaData);

        // Lane headers & subtle separators
        for (JutsuTreeLayout.LaneHeader header : layout.laneHeaders()) {
            int hy = oy + header.y();
            int accent = resolveLaneAccentColor(layout.category(), header.laneKey());
            boolean isOtherClan = layout.category() == JutsuTreeCategory.CLAN
                    && (playerClan == null || !playerClan.equals(header.laneKey()));
            int labelColor = isOtherClan ? 0xFF777788 : (0xFF000000 | (accent & 0x00FFFFFF));
            String laneLabel = formatLaneLabel(layout.category(), header.laneKey());
            graphics.text(font, laneLabel, ox + JutsuTreeModel.CANVAS_PAD_X, hy + 1, labelColor);
            int lineX = ox + JutsuTreeModel.CANVAS_PAD_X + font.width(laneLabel) + 4;
            int lineEnd = ox + Math.max(layout.contentWidth() - JutsuTreeModel.CANVAS_PAD_X, this.canvasW - 8);
            if (lineEnd > lineX) {
                graphics.fill(lineX, hy + 5, lineEnd, hy + 6, isOtherClan ? 0x44555566 : ((accent & 0x00FFFFFF) | 0x55000000));
            }
        }

        // Prerequisite edges (orthogonal elbow lines)
        for (JutsuTreeEdge edge : layout.edges()) {
            JutsuTreeNode src = layout.getNode(edge.sourceId());
            JutsuTreeNode dst = layout.getNode(edge.targetId());
            if (src == null || dst == null) {
                continue;
            }
            NodeVisualState srcState = NodeVisualState.resolve(src.ability(), src.id(), ninjaData);
            NodeVisualState dstState = NodeVisualState.resolve(dst.ability(), dst.id(), ninjaData);
            boolean isHighlighted = (this.selectedNodeId != null && (edge.sourceId().equals(this.selectedNodeId) || edge.targetId().equals(this.selectedNodeId)))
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

            int x1 = ox + src.rightEdgeX();
            int y1 = oy + src.centerY();
            int x2 = ox + dst.x();
            int y2 = oy + dst.centerY();
            int midX = (x1 + x2) / 2;

            drawHorizontalLine(graphics, x1, midX, y1, lineColor);
            drawVerticalLine(graphics, midX, y1, y2, lineColor);
            drawHorizontalLine(graphics, midX, x2, y2, lineColor);
            // Tiny arrowhead at target left edge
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

        // Nodes
        for (JutsuTreeNode node : layout.nodes()) {
            int nx = ox + node.x();
            int ny = oy + node.y();
            int nw = node.width();
            int nh = node.height();

            NodeVisualState state = NodeVisualState.resolve(node.ability(), node.id(), ninjaData);
            boolean isSelected = node.id().equals(this.selectedNodeId);
            boolean isHovered = hoveredNode != null && node.id().equals(hoveredNode.id());
            boolean isOtherClan = layout.category() == JutsuTreeCategory.CLAN
                    && node.requiredClanPath() != null
                    && (playerClan == null || !playerClan.equals(node.requiredClanPath()));

            int accentColor = resolveLaneAccentColor(node.category(), node.laneKey());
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
            // Left element/clan accent bar
            graphics.fill(nx + 1, ny + 1, nx + 3, ny + nh - 1, isOtherClan ? 0xFF3A3A4A : (0xFF000000 | (accentColor & 0x00FFFFFF)));

            // Row 1: Short name + state marker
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

            // Row 2: 5-tier mastery dots + slot/type tag
            int mastery = ninjaData.getMastery(node.id());
            int tier = Ability.getMasteryTier(mastery);
            int dotY = ny + nh - 7;
            for (int t = 1; t <= 5; t++) {
                int dx = nx + 5 + (t - 1) * 5;
                int dotColor;
                if (state == NodeVisualState.LOCKED || state == NodeVisualState.AVAILABLE) {
                    dotColor = 0xFF2B2B3A;
                } else {
                    dotColor = t <= tier ? 0xFF5EEAD4 : 0xFF334155;
                }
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

        } finally {
            graphics.pose().popMatrix();
        }
        graphics.disableScissor();
    }

    private void renderDetailPanel(GuiGraphicsExtractor graphics,
                                   Font font,
                                   INinjaData ninjaData,
                                   JutsuTreeLayout layout,
                                   int boxX, int boxY, int boxW, int boxH) {
        boolean sideBySide = isSideBySide(boxW);
        int panelX;
        int panelY;
        int panelW;
        int panelH;
        if (sideBySide) {
            panelX = this.canvasX + this.canvasW + 4;
            panelY = this.canvasY;
            panelW = boxW - this.canvasW - 12;
            panelH = this.canvasH;
        } else {
            panelX = boxX + 4;
            panelY = this.canvasY + this.canvasH + 4;
            panelW = boxW - 8;
            panelH = Math.max(40, boxY + boxH - panelY - 3);
        }

        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xCC14141F);
        graphics.outline(panelX, panelY, panelW, panelH, 0xFF3A3A54);

        JutsuTreeNode node = this.selectedNodeId != null ? layout.getNode(this.selectedNodeId) : null;
        if (node == null) {
            graphics.centeredText(font, Component.translatable("shinobi.gui.tree.select_hint").withStyle(ChatFormatting.GRAY),
                    panelX + panelW / 2, panelY + 14, 0xFF888899);
            return;
        }

        Ability ability = node.ability();
        Identifier id = node.id();
        Player player = Minecraft.getInstance() != null ? Minecraft.getInstance().player : null;
        NodeVisualState state = NodeVisualState.resolve(ability, id, ninjaData);

        int y = panelY + 4;
        int textX = panelX + 5;
        int innerW = panelW - 10;

        // Node name
        String name = Component.translatable(ability.getTranslationKey()).getString();
        if (font.width(name) > innerW) {
            name = font.plainSubstrByWidth(name, Math.max(12, innerW - 6)) + "…";
        }
        graphics.text(font, "§f§l" + name, textX, y, 0xFFFFFFFF);
        y += 11;

        // Type + Element/Clan badge line
        String typeStr = ability.activationType().name();
        ChatFormatting elemColor = NinjaMenuRenderUtils.getElementColor(ability.getChakraElement());
        boolean hasAffinity = ChakraNatureLogic.hasNatureBonus(ninjaData, ability);
        String elemStr = Component.translatable("naruto.element." + ability.getChakraElement().getName()).getString();
        String metaLine = "§7" + typeStr + " · " + elemColor + elemStr + (hasAffinity ? " §a★" : "");
        if (font.width(metaLine) > innerW) {
            metaLine = font.plainSubstrByWidth(metaLine, Math.max(12, innerW - 6)) + "…";
        }
        graphics.text(font, metaLine, textX, y, 0xFFBBBBCC);
        y += 10;

        // Compact stats line (cost / cooldown / damage)
        String costStr = NinjaMenuRenderUtils.formatStatNumber(resolveEffectiveChakraCost(ability, player, ninjaData));
        String cdStr = String.format(Locale.ROOT, "%.1fs", resolveEffectiveCooldown(ability, ninjaData) / 20.0f);
        float effDmg = resolveEffectiveDamage(ability, ninjaData);
        String statsLine = effDmg > 0.05f
                ? "§b" + costStr + "C §7· §e" + cdStr + " §7· §c" + NinjaMenuRenderUtils.formatStatNumber(effDmg)
                : "§b" + costStr + "C §7· §e" + cdStr;
        graphics.text(font, statsLine, textX, y, 0xFFDDDDDD);
        y += 10;

        if (sideBySide) {
            // Mastery bar
            int mastery = ninjaData.getMastery(id);
            int tier = Ability.getMasteryTier(mastery);
            String mLabel = Component.translatable("shinobi.gui.tree.mastery_short", tier, mastery).getString();
            graphics.text(font, mLabel, textX, y, 0xFF5EEAD4);
            y += 9;
            NinjaMenuRenderUtils.renderBar(graphics, textX, y, innerW, 4,
                    (float) Ability.getMasteryProgress(mastery), 0xFF2DD4BF, 0xFF1F2937);
            y += 8;

            // Status / Missing requirements
            int slotAreaTop = boxY + boxH - (2 * 16 + 2 + 22) - 4;
            if (state == NodeVisualState.UNLOCKED || state == NodeVisualState.EQUIPPED) {
                if (!node.wheelEquippable()) {
                    String keyHint = node.dojutsu()
                            ? Component.translatable("naruto.gui.ninja_menu.jutsu.dojutsu_key").getString()
                            : Component.translatable("shinobi.gui.tree.utility_keybind").getString();
                    NinjaMenuRenderUtils.drawWrapped(font, graphics, Component.literal(keyHint).withStyle(ChatFormatting.LIGHT_PURPLE), textX, y, innerW, 0xFFD8B4FE);
                } else {
                    String statusKey = state == NodeVisualState.EQUIPPED ? "shinobi.gui.tree.state.equipped" : "shinobi.gui.tree.state.unlocked";
                    graphics.text(font, Component.translatable(statusKey).withStyle(ChatFormatting.GREEN), textX, y, 0xFF4ADE80);
                }
            } else {
                List<Component> reqs = buildMissingRequirements(ability, id, ninjaData);
                for (Component req : reqs) {
                    if (y + font.lineHeight > slotAreaTop) {
                        break;
                    }
                    String reqStr = req.getString();
                    if (font.width(reqStr) > innerW) {
                        reqStr = font.plainSubstrByWidth(reqStr, Math.max(12, innerW - 6)) + "…";
                    }
                    graphics.text(font, reqStr, textX, y, state == NodeVisualState.AVAILABLE ? 0xFFFBBF24 : 0xFFF87171);
                    y += 9;
                }
            }
        }
    }

    private static List<Component> buildMissingRequirements(Ability ability, Identifier id, INinjaData ninjaData) {
        List<Component> list = new ArrayList<>();
        String requiredClan = JutsuUnlockRules.getEffectiveRequiredClanPath(ability, id);
        if (requiredClan != null) {
            Identifier playerClan = ninjaData.getClan();
            if (playerClan == null || !requiredClan.equals(playerClan.getPath())) {
                list.add(Component.translatable("shinobi.gui.tree.req.clan", formatClanDisplay(requiredClan)));
            }
        }
        NinjaRank reqRank = ability.getRequiredRank();
        NinjaRank curRank = NinjaRank.fromString(ninjaData.getRank());
        if (!curRank.isAtLeast(reqRank)) {
            list.add(Component.translatable("shinobi.gui.tree.req.rank", Component.translatable(reqRank.getTranslationKey())));
        }
        int reqMastery = ability.getRequiredMastery();
        for (Identifier prereq : ability.getPrerequisites()) {
            if (prereq == null) {
                continue;
            }
            boolean ok = reqMastery > 0
                    ? ninjaData.getMastery(prereq) >= reqMastery
                    : ninjaData.isAbilityUnlocked(prereq);
            if (!ok) {
                Ability pa = ShinobiAbilities.getAbility(prereq);
                String pName = pa != null ? Component.translatable(pa.getTranslationKey()).getString() : prereq.getPath();
                if (reqMastery > 0) {
                    list.add(Component.translatable("shinobi.gui.tree.req.prereq_mastery", pName, reqMastery));
                } else {
                    list.add(Component.translatable("shinobi.gui.tree.req.prereq", pName));
                }
            }
        }
        boolean scrollReq = JutsuUnlockRules.isEffectivelyScrollRequired(ability, id);
        if (scrollReq && !ninjaData.getUnlockedAbilities().contains(id)) {
            list.add(Component.translatable("shinobi.gui.tree.req.scroll"));
        }
        return list;
    }

    @Override
    public void renderPostWidgets(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null || this.currentLayout == null || this.viewport.didDrag()) {
            return;
        }
        JutsuTreeNode hovered = findNodeAtViewport(this.currentLayout, mouseX, mouseY);
        if (hovered == null) {
            return;
        }

        Ability ability = hovered.ability();
        Identifier id = hovered.id();
        JutsuDataManager.JutsuStats syncedStats = JutsuDataManager.get(id);
        Player player = Minecraft.getInstance() != null ? Minecraft.getInstance().player : null;
        int mastery = ninjaData.getMastery(id);
        int tier = Ability.getMasteryTier(mastery);
        NodeVisualState state = NodeVisualState.resolve(ability, id, ninjaData);

        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable(ability.getTranslationKey()).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        ChakraElement element = ability.getChakraElement();
        Component elemName = Component.translatable("naruto.element." + element.getName())
                .withStyle(NinjaMenuRenderUtils.getElementColor(element));
        tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.element", elemName).withStyle(ChatFormatting.GRAY));

        float effCost = resolveEffectiveChakraCost(ability, player, ninjaData);
        tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.chakra_cost",
                Component.literal(NinjaMenuRenderUtils.formatStatNumber(effCost)).withStyle(ChatFormatting.AQUA))
                .withStyle(ChatFormatting.GRAY));

        int effCd = resolveEffectiveCooldown(ability, ninjaData);
        tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.cooldown",
                Component.literal(String.format(Locale.ROOT, "%.1fs", effCd / 20.0f)).withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY));

        float rawDmg = (syncedStats != null && syncedStats.baseDamage() >= 0f)
                ? syncedStats.baseDamage()
                : ability.getDefaultDamage();
        if (rawDmg > 0f) {
            float effDmg = resolveEffectiveDamage(ability, ninjaData);
            tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.base_damage",
                    Component.literal(NinjaMenuRenderUtils.formatStatNumber(effDmg)).withStyle(ChatFormatting.RED))
                    .withStyle(ChatFormatting.GRAY));
        }

        if (state == NodeVisualState.UNLOCKED || state == NodeVisualState.EQUIPPED) {
            tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.level", tier, mastery));
            if (hovered.wheelEquippable()) {
                tooltip.add(Component.translatable("shinobi.gui.tree.hint.right_click").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            for (Component req : buildMissingRequirements(ability, id, ninjaData)) {
                tooltip.add(req.copy().withStyle(state == NodeVisualState.AVAILABLE ? ChatFormatting.YELLOW : ChatFormatting.RED));
            }
        }

        graphics.setComponentTooltipForNextFrame(context.font(), tooltip, mouseX, mouseY);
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

    private static int resolveLaneAccentColor(JutsuTreeCategory category, String laneKey) {
        if (laneKey == null) {
            return 0xFF94A3B8;
        }
        return switch (category) {
            case ELEMENTAL -> switch (laneKey) {
                case "fire" -> 0xFFEF4444;
                case "water" -> 0xFF3B82F6;
                case "earth" -> 0xFFD97706;
                case "wind" -> 0xFF22C55E;
                case "lightning" -> 0xFF38BDF8;
                default -> 0xFF94A3B8;
            };
            case CLAN -> switch (laneKey) {
                case "uchiha" -> 0xFFDC2626;
                case "hyuga" -> 0xFFE2E8F0;
                case "uzumaki" -> 0xFFF97316;
                case "nara" -> 0xFF94A3B8;
                case "senju" -> 0xFF16A34A;
                case "kaguya" -> 0xFFCBD5E1;
                default -> 0xFFA78BFA;
            };
            case CORE_AND_SPECIAL -> switch (laneKey) {
                case "utility" -> 0xFF94A3B8;
                case "medical" -> 0xFF34D399;
                case "forbidden" -> 0xFFFB7185;
                default -> 0xFF60A5FA;
            };
        };
    }

    private static String formatLaneLabel(JutsuTreeCategory category, String laneKey) {
        if (category == JutsuTreeCategory.ELEMENTAL) {
            return Component.translatable("naruto.element." + laneKey).getString();
        }
        if (category == JutsuTreeCategory.CLAN) {
            return formatClanDisplay(laneKey);
        }
        return Component.translatable("shinobi.gui.tree.lane." + laneKey).getString();
    }

    private static String formatClanDisplay(String clanPath) {
        if (clanPath == null || clanPath.isEmpty()) {
            return "-";
        }
        return switch (clanPath) {
            case "hyuga" -> "Hyūga";
            default -> Character.toUpperCase(clanPath.charAt(0)) + clanPath.substring(1);
        };
    }

    public static float resolveEffectiveChakraCost(Ability ability, @Nullable Player player, @Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0f;
        }
        return ability.getFinalChakraCost(player, ninjaData);
    }

    public static int resolveEffectiveCooldown(Ability ability, @Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0;
        }
        return ability.getCooldown(ninjaData);
    }

    public static float resolveEffectiveDamage(Ability ability, @Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0f;
        }
        return ability.getDamage(ninjaData);
    }
}
