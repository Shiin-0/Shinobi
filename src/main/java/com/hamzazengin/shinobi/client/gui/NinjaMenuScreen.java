package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.client.gui.tabs.ClanTab;
import com.hamzazengin.shinobi.client.gui.tabs.JutsuTab;
import com.hamzazengin.shinobi.client.gui.tabs.MissionsTab;
import com.hamzazengin.shinobi.client.gui.tabs.NinjaMenuTab;
import com.hamzazengin.shinobi.client.gui.tabs.ProfileTab;
import com.hamzazengin.shinobi.client.gui.tabs.SquadTab;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NinjaMenuScreen extends Screen implements NinjaMenuTab.TabContext {

    public static final int BOX_WIDTH = 340;
    public static final int BOX_HEIGHT = 195;
    private static final int TOP_Y = 24;
    private static final int BOX_Y = TOP_Y + 28;

    private final List<NinjaMenuTab> tabs = List.of(
            new ProfileTab(),
            new ClanTab(),
            new JutsuTab(),
            new MissionsTab(),
            new SquadTab()
    );
    private final List<Ability> allAbilities = new ArrayList<>();
    private int activeTab;

    public NinjaMenuScreen() {
        this(0);
    }

    public NinjaMenuScreen(int initialTab) {
        super(Component.translatable("naruto.gui.ninja_menu.title"));
        this.activeTab = clampTabIndex(initialTab, this.tabs.size());
    }

    public static int clampTabIndex(int tabIndex, int tabCount) {
        if (tabCount <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(tabCount - 1, tabIndex));
    }

    public List<NinjaMenuTab> getTabs() {
        return this.tabs;
    }

    public int getActiveTabIndex() {
        return this.activeTab;
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        int centerX = this.width / 2;
        int tabBtnW = 64;
        int tabGap = 4;
        int tabCount = this.tabs.size();
        int totalTabsW = tabBtnW * tabCount + tabGap * (tabCount - 1);
        int tabStartX = centerX - totalTabsW / 2;

        for (int i = 0; i < tabCount; i++) {
            final int tabIdx = i;
            Component baseTitle = this.tabs.get(i).getTitle();
            Component label = this.activeTab == i
                    ? Component.literal("§6§l[ ").append(baseTitle).append(" ]")
                    : baseTitle;
            this.addRenderableWidget(Button.builder(label, b -> switchTab(tabIdx))
                    .bounds(tabStartX + (tabBtnW + tabGap) * i, TOP_Y, tabBtnW, 20)
                    .build());
        }

        // Quick-access Guide button on top-right
        int guideBtnW = 54;
        int guideBtnX = Math.min(this.width - guideBtnW - 6, tabStartX + totalTabsW + 8);
        this.addRenderableWidget(Button.builder(
                Component.translatable("naruto.gui.guide.btn_short"),
                b -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null && mc.gui != null) {
                        mc.gui.setScreen(new ShinobiGuideScreen(this));
                    }
                }
        ).bounds(guideBtnX, TOP_Y, guideBtnW, 20).build());

        // Cache and sort only unlocked non-utility abilities from simplest to most complex
        this.allAbilities.clear();
        INinjaData ninjaData = this.ninjaData();
        if (ninjaData != null) {
            ShinobiAbilities.ABILITY.getEntries().forEach(entry -> {
                Ability ability = entry.get();
                if (!ability.isUtilityAbility() && ninjaData.isAbilityUnlocked(ability)) {
                    this.allAbilities.add(ability);
                }
            });
        }
        this.allAbilities.sort(Ability.COMPLEXITY_COMPARATOR);

        this.tabs.get(this.activeTab).init(this);
    }

    private void switchTab(int tab) {
        this.activeTab = clampTabIndex(tab, this.tabs.size());
        this.tabs.get(this.activeTab).onSelected();
        this.init();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int centerX = this.width / 2;
        int headerY = 10;

        graphics.centeredText(
                this.font,
                Component.translatable("naruto.gui.ninja_menu.header").copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                centerX,
                headerY,
                0xFFFFAA00);

        if (this.ninjaData() == null) {
            return;
        }

        NinjaMenuTab currentTab = this.tabs.get(this.activeTab);
        currentTab.render(graphics, this, mouseX, mouseY);

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);

        currentTab.renderPostWidgets(graphics, this, mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.tabs.get(this.activeTab).mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (super.mouseClicked(event, isDoubleClick)) {
            return true;
        }
        if (event != null && this.tabs.get(this.activeTab).mouseClicked(this, event.x(), event.y(), event.button())) {
            this.setDragging(true);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (event != null && this.tabs.get(this.activeTab).mouseDragged(this, event.x(), event.y(), event.button(), dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.setDragging(false);
        if (event != null && this.tabs.get(this.activeTab).mouseReleased(this, event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        this.setDragging(false);
        if (this.activeTab >= 0 && this.activeTab < this.tabs.size()) {
            this.tabs.get(this.activeTab).mouseReleased(this, -1.0D, -1.0D, 0);
            this.tabs.get(this.activeTab).mouseReleased(this, -1.0D, -1.0D, 2);
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // --- TabContext implementation ---

    @Override
    public Font font() {
        return this.font;
    }

    @Override
    public int width() {
        return this.width;
    }

    @Override
    public int height() {
        return this.height;
    }

    @Override
    public int centerX() {
        return this.width / 2;
    }

    @Override
    public int boxY() {
        return BOX_Y;
    }

    @Override
    public int boxWidth() {
        int base = Math.max(200, Math.min(BOX_WIDTH, this.width - 16));
        return Math.max(200, Math.min(this.width - 12, this.tabs.get(this.activeTab).preferredBoxWidth(this.width, base)));
    }

    @Override
    public int boxHeight() {
        int base = Math.max(120, Math.min(BOX_HEIGHT, this.height - 76));
        return Math.max(120, Math.min(this.height - 58, this.tabs.get(this.activeTab).preferredBoxHeight(this.height, base)));
    }

    @Override
    @Nullable
    public INinjaData ninjaData() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getData(NinjaCapabilityHandler.NINJA_DATA) : null;
    }

    @Override
    public List<Ability> unlockedAbilities() {
        return Collections.unmodifiableList(this.allAbilities);
    }

    @Override
    public <T extends AbstractWidget> T addWidget(T widget) {
        return this.addRenderableWidget(widget);
    }

    @Override
    public void reinit() {
        this.init();
    }

    @Override
    public void closeScreen() {
        this.onClose();
    }
}
