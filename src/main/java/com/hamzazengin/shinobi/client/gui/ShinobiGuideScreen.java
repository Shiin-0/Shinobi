package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.client.guide.GuideChapter;
import com.hamzazengin.shinobi.client.guide.GuideChapter.CalloutBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.CodeBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.DividerBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.FormattedSpan;
import com.hamzazengin.shinobi.client.guide.GuideChapter.GuideBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.HeadingBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.ListItemBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.ParagraphBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.TableBlock;
import com.hamzazengin.shinobi.client.guide.GuideRepository;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Two-column dark-parchment in-game Shinobi Mod Guide reader with live search,
 * chapter navigation, 8-locale language cycling, dynamic KeyMapping placeholders,
 * clickable internal Markdown links, and rich Markdown rendering (headings, tables,
 * callouts, lists, and code blocks).
 */
public class ShinobiGuideScreen extends Screen {

    public record LinkHitbox(int x1, int y1, int x2, int y2, String target) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2;
        }
    }

    private static final Pattern KEY_PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{key:([^}]+)}}");

    public static final int MAX_PANEL_WIDTH = 440;
    public static final int MAX_PANEL_HEIGHT = 250;
    private static final int SIDEBAR_WIDTH = 128;
    private static final int SCROLL_STEP = 16;

    @Nullable
    private final Screen parentScreen;
    private String currentLocale;
    private List<GuideChapter> chapters = List.of();
    private int selectedChapterIndex = 0;
    private String searchQuery = "";
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private int sidebarButtonWidth = 116;

    private int contentLeft = 0;
    private int contentTop = 0;
    private int contentRight = 0;
    private int contentBottom = 0;
    private final List<LinkHitbox> linkHitboxes = new ArrayList<>();

    private EditBox searchBox;
    private Button prevButton;
    private Button nextButton;
    private Button langButton;
    private final List<Button> chapterButtons = new ArrayList<>();

    public ShinobiGuideScreen() {
        this(null);
    }

    public ShinobiGuideScreen(@Nullable Screen parentScreen) {
        super(Component.translatable("naruto.gui.guide.title"));
        this.parentScreen = parentScreen;
        this.currentLocale = GuideRepository.resolveDefaultLocale();
        this.chapters = GuideRepository.getChapters(this.currentLocale);
    }

    private int panelWidth() {
        return Math.max(280, Math.min(MAX_PANEL_WIDTH, this.width - 16));
    }

    private int panelHeight() {
        return Math.max(170, Math.min(MAX_PANEL_HEIGHT, this.height - 16));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        this.chapterButtons.clear();

        if (this.chapters.isEmpty()) {
            this.chapters = GuideRepository.getChapters(this.currentLocale);
        }
        if (!this.chapters.isEmpty()) {
            this.selectedChapterIndex = Math.max(0, Math.min(this.chapters.size() - 1, this.selectedChapterIndex));
        }

        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;
        int sidebarW = Math.min(SIDEBAR_WIDTH, pw / 3);

        // Language toggle button (8-locale cycle) in top-right header
        Component langLabel = Component.literal(GuideRepository.shortLabel(this.currentLocale))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        this.langButton = this.addRenderableWidget(Button.builder(langLabel, b -> toggleLocale())
                .bounds(left + pw - 38, top + 5, 30, 16)
                .tooltip(Tooltip.create(Component.translatable("naruto.gui.guide.lang_tooltip")))
                .build());

        // Search box in top of left sidebar
        int searchX = left + 8;
        int searchY = top + 26;
        int searchW = sidebarW - 12;
        this.sidebarButtonWidth = searchW;
        this.searchBox = new EditBox(this.font, searchX, searchY, searchW, 16,
                Component.translatable("naruto.gui.guide.search"));
        this.searchBox.setHint(Component.translatable("naruto.gui.guide.search").withStyle(ChatFormatting.DARK_GRAY));
        this.searchBox.setMaxLength(64);
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchBox);

        // Chapter sidebar buttons sized dynamically so all chapters fit at GUI Scale 2, 3, and 4
        int listTop = searchY + 21;
        int listBottom = top + ph - 28;
        int count = Math.max(1, this.chapters.size());
        int availH = Math.max(1, listBottom - listTop);
        int btnGap = availH >= count * 19 ? 3 : (availH >= count * 15 ? 2 : 1);
        int btnHeight = Math.max(11, Math.min(18, (availH - Math.max(0, count - 1) * btnGap) / count));
        for (int i = 0; i < this.chapters.size(); i++) {
            int btnY = listTop + i * (btnHeight + btnGap);
            if (btnY + btnHeight > listBottom + 2) {
                break;
            }
            final int idx = i;
            GuideChapter ch = this.chapters.get(i);
            Component label = buildChapterButtonLabel(ch, idx == this.selectedChapterIndex);
            Button btn = this.addRenderableWidget(Button.builder(label, b -> selectChapter(idx))
                    .bounds(searchX, btnY, searchW, btnHeight)
                    .tooltip(Tooltip.create(Component.literal(ch.title())))
                    .build());
            this.chapterButtons.add(btn);
        }

        // Bottom navigation bar
        int btnY = top + ph - 24;
        this.prevButton = this.addRenderableWidget(Button.builder(
                Component.translatable("naruto.gui.ninja_menu.btn.previous"),
                b -> selectChapter(this.selectedChapterIndex - 1)
        ).bounds(left + 10, btnY, 80, 18).build());

        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                b -> this.onClose()
        ).bounds(left + (pw - 80) / 2, btnY, 80, 18).build());

        this.nextButton = this.addRenderableWidget(Button.builder(
                Component.translatable("naruto.gui.ninja_menu.btn.next"),
                b -> selectChapter(this.selectedChapterIndex + 1)
        ).bounds(left + pw - 90, btnY, 80, 18).build());

        updateNavigationButtons();
    }

    private Component buildChapterButtonLabel(GuideChapter ch, boolean selected) {
        String title = ch.title();
        int matches = ch.countMatches(this.searchQuery);
        String suffix = (!this.searchQuery.isBlank() && matches > 0) ? " (" + matches + ")" : "";
        String full = title + suffix;
        int maxTextWidth = Math.max(24, this.sidebarButtonWidth - 10);
        if (this.font.width(full) > maxTextWidth) {
            int ellipsisW = this.font.width("…");
            String trimmed = this.font.plainSubstrByWidth(full, Math.max(12, maxTextWidth - ellipsisW));
            full = trimmed + "…";
        }
        if (selected) {
            return Component.literal(full).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        }
        if (!this.searchQuery.isBlank() && matches == 0) {
            return Component.literal(full).withStyle(ChatFormatting.DARK_GRAY);
        }
        return Component.literal(full).withStyle(ChatFormatting.GRAY);
    }

    private void onSearchChanged(String newQuery) {
        this.searchQuery = newQuery != null ? newQuery : "";
        for (int i = 0; i < this.chapterButtons.size() && i < this.chapters.size(); i++) {
            this.chapterButtons.get(i).setMessage(buildChapterButtonLabel(this.chapters.get(i), i == this.selectedChapterIndex));
        }
        // Jump to first matching chapter if current chapter has 0 matches
        if (!this.searchQuery.isBlank() && !this.chapters.isEmpty()
                && this.chapters.get(this.selectedChapterIndex).countMatches(this.searchQuery) == 0) {
            for (int i = 0; i < this.chapters.size(); i++) {
                if (this.chapters.get(i).countMatches(this.searchQuery) > 0) {
                    this.selectedChapterIndex = i;
                    this.scrollOffset = 0;
                    for (int j = 0; j < this.chapterButtons.size() && j < this.chapters.size(); j++) {
                        this.chapterButtons.get(j).setMessage(buildChapterButtonLabel(this.chapters.get(j), j == this.selectedChapterIndex));
                    }
                    updateNavigationButtons();
                    break;
                }
            }
        }
    }

    private void selectChapter(int index) {
        if (this.chapters.isEmpty()) {
            return;
        }
        this.selectedChapterIndex = Math.max(0, Math.min(this.chapters.size() - 1, index));
        this.scrollOffset = 0;
        for (int i = 0; i < this.chapterButtons.size() && i < this.chapters.size(); i++) {
            this.chapterButtons.get(i).setMessage(buildChapterButtonLabel(this.chapters.get(i), i == this.selectedChapterIndex));
        }
        updateNavigationButtons();
    }

    private void toggleLocale() {
        this.currentLocale = GuideRepository.nextLocale(this.currentLocale);
        this.chapters = GuideRepository.getChapters(this.currentLocale);
        if (!this.chapters.isEmpty()) {
            this.selectedChapterIndex = Math.max(0, Math.min(this.chapters.size() - 1, this.selectedChapterIndex));
        } else {
            this.selectedChapterIndex = 0;
        }
        this.scrollOffset = 0;
        this.init();
    }

    private void updateNavigationButtons() {
        if (this.prevButton != null) {
            this.prevButton.active = this.selectedChapterIndex > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = !this.chapters.isEmpty() && this.selectedChapterIndex < this.chapters.size() - 1;
        }
    }

    @Override
    public void onClose() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(this.parentScreen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll > 0) {
            int delta = (int) (-scrollY * SCROLL_STEP);
            this.scrollOffset = Math.max(0, Math.min(this.maxScroll, this.scrollOffset + delta));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Pure hit-test helper verifying that {@code (mouseX, mouseY)} falls inside both
     * the scissored content viewport and a recorded link rectangle.
     */
    @Nullable
    public static LinkHitbox findLinkAt(List<LinkHitbox> hitboxes, double mouseX, double mouseY,
                                        int viewLeft, int viewTop, int viewRight, int viewBottom) {
        if (hitboxes == null || hitboxes.isEmpty()) {
            return null;
        }
        if (mouseX < viewLeft || mouseX > viewRight || mouseY < viewTop || mouseY > viewBottom) {
            return null;
        }
        for (LinkHitbox box : hitboxes) {
            if (box != null && box.contains(mouseX, mouseY)) {
                return box;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event != null && event.button() == 0) {
            LinkHitbox hit = findLinkAt(this.linkHitboxes, event.x(), event.y(),
                    this.contentLeft, this.contentTop, this.contentRight, this.contentBottom);
            if (hit != null) {
                int targetIndex = GuideRepository.resolveChapterIndexByLink(this.chapters, hit.target());
                if (targetIndex >= 0) {
                    selectChapter(targetIndex);
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null && mc.getSoundManager() != null) {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;
        int sidebarW = Math.min(SIDEBAR_WIDTH, pw / 3);

        // Dark-parchment shinobi dossier frame
        graphics.fill(left, top, left + pw, top + ph, 0xEE1A1511);
        graphics.outline(left, top, pw, ph, 0xFFB88A44);
        graphics.outline(left + 3, top + 3, pw - 6, ph - 6, 0xFF4A3520);

        // Header title
        graphics.centeredText(
                this.font,
                Component.translatable("naruto.gui.guide.title").copy()
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                left + pw / 2,
                top + 9,
                0xFFFFCC55
        );

        // Sidebar divider
        int contentX = left + sidebarW + 4;
        int contentY = top + 26;
        int contentW = pw - sidebarW - 14;
        int contentH = ph - 56;
        this.contentLeft = contentX + 1;
        this.contentTop = contentY + 1;
        this.contentRight = contentX + contentW - 1;
        this.contentBottom = contentY + contentH - 1;
        this.linkHitboxes.clear();

        graphics.fill(contentX - 3, contentY, contentX - 2, contentY + contentH, 0xFF6B4C28);

        // Content area background
        graphics.fill(contentX, contentY, contentX + contentW, contentY + contentH, 0xCC120E0B);
        graphics.outline(contentX, contentY, contentW, contentH, 0xFF5A4024);

        // Render active chapter inside scissored viewport
        if (!this.chapters.isEmpty()) {
            GuideChapter chapter = this.chapters.get(this.selectedChapterIndex);
            int innerX = contentX + 8;
            int innerW = contentW - 20;

            graphics.enableScissor(this.contentLeft, this.contentTop, this.contentRight, this.contentBottom);
            int y = contentY + 6 - this.scrollOffset;
            int startY = y;

            for (GuideBlock block : chapter.blocks()) {
                y = renderBlock(graphics, block, innerX, y, innerW, contentY, contentY + contentH);
            }

            LinkHitbox hovered = findLinkAt(this.linkHitboxes, mouseX, mouseY,
                    this.contentLeft, this.contentTop, this.contentRight, this.contentBottom);
            if (hovered != null) {
                graphics.fill(hovered.x1() - 1, hovered.y1() - 1, hovered.x2() + 1, hovered.y2(), 0x4433DDFF);
                graphics.fill(hovered.x1() - 1, hovered.y2() - 1, hovered.x2() + 1, hovered.y2(), 0xCC77FFFF);
            }

            int totalHeight = (y - startY) + 10;
            this.maxScroll = Math.max(0, totalHeight - contentH);
            if (this.scrollOffset > this.maxScroll) {
                this.scrollOffset = this.maxScroll;
            }
            graphics.disableScissor();

            // Scrollbar track & thumb
            if (this.maxScroll > 0) {
                int barX = contentX + contentW - 7;
                int barY = contentY + 4;
                int barH = contentH - 8;
                graphics.fill(barX, barY, barX + 3, barY + barH, 0x664A3520);
                int thumbH = Math.max(16, (int) ((float) contentH / totalHeight * barH));
                int thumbY = barY + (int) ((float) this.scrollOffset / this.maxScroll * (barH - thumbH));
                graphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFFB88A44);
            }
        } else {
            graphics.centeredText(
                    this.font,
                    Component.translatable("naruto.gui.guide.empty").copy().withStyle(ChatFormatting.GRAY),
                    contentX + contentW / 2,
                    contentY + contentH / 2 - 4,
                    0xFFAAAAAA
            );
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
    }

    private int renderBlock(GuiGraphicsExtractor graphics, GuideBlock block, int x, int y, int maxW, int viewTop, int viewBottom) {
        if (block instanceof HeadingBlock heading) {
            int color = switch (heading.level()) {
                case 1 -> 0xFFFFCC44;
                case 2 -> 0xFF66D9EF;
                default -> 0xFFE6C07B;
            };
            Component text = buildStyledComponent(heading.spans(), true);
            List<FormattedCharSequence> lines = this.font.split(text, maxW);
            y += heading.level() == 1 ? 2 : 5;
            for (FormattedCharSequence line : lines) {
                if (y + 10 >= viewTop && y <= viewBottom) {
                    graphics.text(this.font, line, x, y, color, false);
                    recordLineLinkHitboxes(line, x, y, 10);
                }
                y += 11;
            }
            if (heading.level() <= 2 && y >= viewTop && y <= viewBottom) {
                graphics.fill(x, y - 1, x + maxW, y, heading.level() == 1 ? 0x99B88A44 : 0x5566D9EF);
            }
            return y + 4;
        }

        if (block instanceof DividerBlock) {
            if (y + 4 >= viewTop && y <= viewBottom) {
                graphics.fill(x, y + 2, x + maxW, y + 3, 0x776B4C28);
            }
            return y + 7;
        }

        if (block instanceof ParagraphBlock para) {
            Component text = buildStyledComponent(para.spans(), false);
            List<FormattedCharSequence> lines = this.font.split(text, maxW);
            for (FormattedCharSequence line : lines) {
                if (y + 10 >= viewTop && y <= viewBottom) {
                    graphics.text(this.font, line, x, y, 0xFFE8DFD1, false);
                    recordLineLinkHitboxes(line, x, y, 10);
                }
                y += 10;
            }
            return y + 4;
        }

        if (block instanceof ListItemBlock item) {
            int indentPx = Math.min(3, item.indent()) * 10;
            String bullet = item.bullet() + " ";
            int bulletW = this.font.width(bullet);
            Component text = buildStyledComponent(item.spans(), false);
            List<FormattedCharSequence> lines = this.font.split(text, Math.max(40, maxW - indentPx - bulletW));
            for (int i = 0; i < lines.size(); i++) {
                if (y + 10 >= viewTop && y <= viewBottom) {
                    if (i == 0) {
                        graphics.text(this.font, bullet, x + indentPx, y, 0xFFFFBB44, false);
                    }
                    FormattedCharSequence line = lines.get(i);
                    graphics.text(this.font, line, x + indentPx + bulletW, y, 0xFFE8DFD1, false);
                    recordLineLinkHitboxes(line, x + indentPx + bulletW, y, 10);
                }
                y += 10;
            }
            return y + 2;
        }

        if (block instanceof CalloutBlock callout) {
            int accentColor = switch (callout.type()) {
                case "TIP" -> 0xFF55DD77;
                case "WARNING", "CAUTION" -> 0xFFFF8844;
                default -> 0xFF55AAFF;
            };
            Component text = Component.literal("[" + callout.type() + "] ")
                    .withStyle(ChatFormatting.BOLD)
                    .append(buildStyledComponent(callout.spans(), false));
            List<FormattedCharSequence> lines = this.font.split(text, Math.max(40, maxW - 12));
            int boxH = lines.size() * 10 + 6;
            if (y + boxH >= viewTop && y <= viewBottom) {
                graphics.fill(x, y, x + maxW, y + boxH, 0x88241E18);
                graphics.fill(x, y, x + 3, y + boxH, accentColor);
            }
            int ly = y + 3;
            for (FormattedCharSequence line : lines) {
                if (ly + 10 >= viewTop && ly <= viewBottom) {
                    graphics.text(this.font, line, x + 7, ly, 0xFFF0E6D6, false);
                    recordLineLinkHitboxes(line, x + 7, ly, 10);
                }
                ly += 10;
            }
            return y + boxH + 5;
        }

        if (block instanceof CodeBlock code) {
            List<FormattedCharSequence> wrappedLines = new ArrayList<>();
            int wrapW = Math.max(40, maxW - 10);
            for (String codeLine : code.lines()) {
                String resolved = resolveKeyPlaceholders(codeLine);
                if (resolved.isEmpty()) {
                    wrappedLines.add(FormattedCharSequence.EMPTY);
                } else {
                    wrappedLines.addAll(this.font.split(Component.literal(resolved), wrapW));
                }
            }
            int boxH = Math.max(1, wrappedLines.size()) * 10 + 6;
            if (y + boxH >= viewTop && y <= viewBottom) {
                graphics.fill(x, y, x + maxW, y + boxH, 0xCC0C0A08);
                graphics.outline(x, y, maxW, boxH, 0xFF4A3520);
            }
            int ly = y + 3;
            for (FormattedCharSequence line : wrappedLines) {
                if (ly + 10 >= viewTop && ly <= viewBottom) {
                    graphics.text(this.font, line, x + 5, ly, 0xFF98E6A8, false);
                }
                ly += 10;
            }
            return y + boxH + 5;
        }

        if (block instanceof TableBlock table) {
            int colCount = Math.max(1, table.headers().size());
            int colW = Math.max(20, maxW / colCount);
            y = renderTableRow(graphics, table.headers(), x, y, colW, colCount, maxW, 0xAA3A2B1C, 0xFFFFCC55, true, viewTop, viewBottom);
            for (int r = 0; r < table.rows().size(); r++) {
                int bg = (r % 2 == 0) ? 0x661F1812 : 0x4416110D;
                y = renderTableRow(graphics, table.rows().get(r), x, y, colW, colCount, maxW, bg, 0xFFE8DFD1, false, viewTop, viewBottom);
            }
            return y + 5;
        }

        return y;
    }

    private int renderTableRow(GuiGraphicsExtractor graphics, List<List<FormattedSpan>> cells,
                               int x, int y, int colW, int colCount, int maxW, int bgColor, int textColor,
                               boolean boldDefault, int viewTop, int viewBottom) {
        int maxLines = 1;
        List<List<FormattedCharSequence>> wrappedCols = new ArrayList<>(colCount);
        for (int c = 0; c < colCount; c++) {
            List<FormattedSpan> cellSpans = c < cells.size() ? cells.get(c) : List.of();
            Component cellComp = buildStyledComponent(cellSpans, boldDefault);
            List<FormattedCharSequence> wrapped = this.font.split(cellComp, Math.max(14, colW - 6));
            wrappedCols.add(wrapped);
            maxLines = Math.max(maxLines, wrapped.size());
        }
        int rowH = maxLines * 10 + 4;
        int totalW = Math.min(maxW, colW * colCount);
        if (y + rowH >= viewTop && y <= viewBottom) {
            graphics.fill(x, y, x + totalW, y + rowH, bgColor);
            graphics.outline(x, y, totalW, rowH, 0x555A4024);
        }
        for (int c = 0; c < colCount; c++) {
            List<FormattedCharSequence> lines = wrappedCols.get(c);
            int ly = y + 2;
            for (FormattedCharSequence line : lines) {
                if (ly + 10 >= viewTop && ly <= viewBottom) {
                    int cellX = x + c * colW + 3;
                    graphics.text(this.font, line, cellX, ly, textColor, false);
                    recordLineLinkHitboxes(line, cellX, ly, 10);
                }
                ly += 10;
            }
        }
        return y + rowH;
    }

    private void recordLineLinkHitboxes(FormattedCharSequence line, int lineX, int lineY, int lineH) {
        final int[] cursorX = {lineX};
        final int[] runStart = {-1};
        final String[] runTarget = {null};
        line.accept((idx, style, codePoint) -> {
            String target = style != null ? style.getInsertion() : null;
            String glyph = new String(Character.toChars(codePoint));
            int glyphW = this.font.width(glyph);
            if (target != null && !target.isBlank()) {
                if (runTarget[0] == null) {
                    runStart[0] = cursorX[0];
                    runTarget[0] = target;
                } else if (!runTarget[0].equals(target)) {
                    this.linkHitboxes.add(new LinkHitbox(runStart[0], lineY, cursorX[0], lineY + lineH, runTarget[0]));
                    runStart[0] = cursorX[0];
                    runTarget[0] = target;
                }
            } else if (runTarget[0] != null) {
                this.linkHitboxes.add(new LinkHitbox(runStart[0], lineY, cursorX[0], lineY + lineH, runTarget[0]));
                runStart[0] = -1;
                runTarget[0] = null;
            }
            cursorX[0] += glyphW;
            return true;
        });
        if (runTarget[0] != null) {
            this.linkHitboxes.add(new LinkHitbox(runStart[0], lineY, cursorX[0], lineY + lineH, runTarget[0]));
        }
    }

    private Component buildStyledComponent(List<FormattedSpan> spans, boolean forceBold) {
        MutableComponent root = Component.empty();
        for (FormattedSpan span : spans) {
            String resolvedText = resolveKeyPlaceholders(span.text());
            MutableComponent part = Component.literal(resolvedText);
            if (span.linkTarget() != null) {
                String linkTarget = span.linkTarget();
                part = part.withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withInsertion(linkTarget));
            } else if (span.code()) {
                part = part.withStyle(ChatFormatting.YELLOW);
            }
            if (forceBold || span.bold()) {
                part = part.withStyle(ChatFormatting.BOLD);
            }
            if (span.italic()) {
                part = part.withStyle(ChatFormatting.ITALIC);
            }
            root.append(part);
        }
        return root;
    }

    private static String resolveKeyPlaceholders(@Nullable String text) {
        if (text == null || !text.contains("{{key:")) {
            return text != null ? text : "";
        }
        Matcher matcher = KEY_PLACEHOLDER_PATTERN.matcher(text);
        if (!matcher.find()) {
            return text;
        }
        matcher.reset();
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String keyName = matcher.group(1).trim();
            String replacement = lookupKeyLabel(keyName);
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String lookupKeyLabel(String keyName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            for (KeyMapping mapping : mc.options.keyMappings) {
                if (mapping.getName().equals(keyName)) {
                    return mapping.getTranslatedKeyMessage().getString();
                }
            }
        }
        return switch (keyName) {
            case "key.shinobi.jutsu_wheel" -> "V";
            case "key.shinobi.use_jutsu" -> "R";
            case "key.shinobi.chakra_charge" -> "C";
            case "key.shinobi.water_walk" -> "B";
            case "key.shinobi.leap" -> "X";
            case "key.shinobi.ninja_menu" -> "J";
            case "key.shinobi.dojutsu" -> "G";
            case "key.shinobi.guide" -> "H";
            default -> keyName;
        };
    }
}
