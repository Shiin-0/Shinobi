package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Contract for modular tabs rendered inside {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 */
public interface NinjaMenuTab {

    interface TabContext {
        Font font();

        int width();

        int height();

        int centerX();

        int boxY();

        int boxWidth();

        int boxHeight();

        @Nullable
        INinjaData ninjaData();

        List<Ability> unlockedAbilities();

        <T extends AbstractWidget> T addWidget(T widget);

        void reinit();

        void closeScreen();
    }

    Component getTitle();

    default void onSelected() {
    }

    void init(TabContext context);

    void render(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY);

    default void renderPostWidgets(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
    }

    default int preferredBoxWidth(int screenWidth, int defaultWidth) {
        return defaultWidth;
    }

    default int preferredBoxHeight(int screenHeight, int defaultHeight) {
        return defaultHeight;
    }

    default boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }

    default boolean mouseClicked(TabContext context, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseDragged(TabContext context, double mouseX, double mouseY, int button, double dragX, double dragY) {
        return false;
    }

    default boolean mouseReleased(TabContext context, double mouseX, double mouseY, int button) {
        return false;
    }
}
