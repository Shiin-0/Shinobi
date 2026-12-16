package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile.CatalogEntry;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile.RankTier;
import com.hamzazengin.shinobi.network.s2c.ClientOpenBingoBookPacket.NearbyTargetEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Locale;

/**
 * Dark-parchment shinobi dossier screen displaying nearby active Bingo Book targets
 * (with exact distance & 8-way cardinal direction) and the paginated wanted shinobi catalog.
 */
public class BingoBookScreen extends Screen {

    public static final int PANEL_WIDTH = 360;
    public static final int PANEL_HEIGHT = 226;
    public static final int CATALOG_PER_PAGE = 2;
    private static final int MAX_NEARBY_DISPLAYED = 4;

    private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private final List<NearbyTargetEntry> nearbyTargets;
    private int catalogPage = 0;

    private Button prevButton;
    private Button nextButton;

    public BingoBookScreen(List<NearbyTargetEntry> nearbyTargets) {
        super(Component.translatable("naruto.gui.bingo_book.title"));
        this.nearbyTargets = nearbyTargets != null ? List.copyOf(nearbyTargets) : List.of();
    }

    public static String getCardinalDirection(double dx, double dz) {
        if (!Double.isFinite(dx) || !Double.isFinite(dz) || (Math.abs(dx) < 1.0E-6D && Math.abs(dz) < 1.0E-6D)) {
            return "N";
        }
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        if (angle < 0.0D) {
            angle += 360.0D;
        }
        int index = (int) Math.round(angle / 45.0D) % 8;
        return CARDINALS[index];
    }

    public static int computeMaxCatalogPages(int totalEntries) {
        return Math.max(1, (int) Math.ceil((double) totalEntries / CATALOG_PER_PAGE));
    }

    private int panelWidth() {
        return Math.max(220, Math.min(PANEL_WIDTH, this.width - 16));
    }

    private int panelHeight() {
        return Math.max(150, Math.min(PANEL_HEIGHT, this.height - 16));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;
        int btnY = top + ph - 26;

        List<CatalogEntry> catalog = BingoBookProfile.getCatalogEntries();
        int maxPages = computeMaxCatalogPages(catalog.size());
        this.catalogPage = Math.max(0, Math.min(maxPages - 1, this.catalogPage));

        this.prevButton = this.addRenderableWidget(Button.builder(
                Component.translatable("naruto.gui.ninja_menu.btn.previous"),
                b -> {
                    if (this.catalogPage > 0) {
                        this.catalogPage--;
                        updatePaginationButtons(maxPages);
                    }
                }).bounds(left + 14, btnY, 80, 20).build());

        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                b -> this.onClose()
        ).bounds(left + (pw - 80) / 2, btnY, 80, 20).build());

        this.nextButton = this.addRenderableWidget(Button.builder(
                Component.translatable("naruto.gui.ninja_menu.btn.next"),
                b -> {
                    if (this.catalogPage < maxPages - 1) {
                        this.catalogPage++;
                        updatePaginationButtons(maxPages);
                    }
                }).bounds(left + pw - 94, btnY, 80, 20).build());

        updatePaginationButtons(maxPages);
    }

    private void updatePaginationButtons(int maxPages) {
        if (this.prevButton != null) {
            this.prevButton.active = this.catalogPage > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = this.catalogPage < maxPages - 1;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;
        int centerX = this.width / 2;

        // Dark-parchment shinobi dossier frame
        graphics.fill(left, top, left + pw, top + ph, 0xEE1A1511);
        graphics.outline(left, top, pw, ph, 0xFFB88A44);
        graphics.outline(left + 3, top + 3, pw - 6, ph - 6, 0xFF4A3520);

        // Title header
        graphics.centeredText(
                this.font,
                Component.translatable("naruto.gui.bingo_book.title").copy()
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                centerX,
                top + 8,
                0xFFFFCC55
        );

        // Section 1: Nearby Active Bingo Targets
        int nearbyTop = top + 22;
        int nearbyHeight = 70;
        graphics.fill(left + 10, nearbyTop, left + pw - 10, nearbyTop + nearbyHeight, 0xCC130F0C);
        graphics.outline(left + 10, nearbyTop, pw - 20, nearbyHeight, 0xFF6B4C28);

        graphics.text(
                this.font,
                Component.translatable("naruto.gui.bingo_book.nearby_header").copy()
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                left + 16,
                nearbyTop + 4,
                0xFFFF7744
        );

        if (this.nearbyTargets.isEmpty()) {
            graphics.centeredText(
                    this.font,
                    Component.translatable("naruto.gui.bingo_book.no_nearby").copy()
                            .withStyle(ChatFormatting.GRAY),
                    centerX,
                    nearbyTop + 32,
                    0xFFAA9988
            );
        } else {
            int shown = Math.min(MAX_NEARBY_DISPLAYED, this.nearbyTargets.size());
            int maxRowWidth = pw - 32;
            for (int i = 0; i < shown; i++) {
                NearbyTargetEntry target = this.nearbyTargets.get(i);
                String dir = getCardinalDirection(target.dx(), target.dz());
                boolean isSRank = target.rank().toUpperCase(Locale.ROOT).startsWith("S");
                int rowColor = isSRank ? 0xFFFF6655 : 0xFFFFBB55;
                Component elementComp = formatElementComponent(target.element());
                Component templateWithoutName = Component.translatable(
                        "naruto.gui.bingo_book.target_line",
                        target.rank(),
                        "",
                        elementComp,
                        target.distanceMeters(),
                        dir
                );
                int maxNameWidth = Math.max(24, maxRowWidth - this.font.width(templateWithoutName));
                String displayName = clampTextToWidth(target.name(), maxNameWidth);
                Component line = Component.translatable(
                        "naruto.gui.bingo_book.target_line",
                        target.rank(),
                        displayName,
                        elementComp,
                        target.distanceMeters(),
                        dir
                );
                if (this.font.width(line) > maxRowWidth) {
                    List<FormattedCharSequence> split = this.font.split(line, maxRowWidth);
                    if (!split.isEmpty()) {
                        graphics.text(this.font, split.get(0), left + 16, nearbyTop + 16 + i * 13, rowColor);
                        continue;
                    }
                }
                graphics.text(this.font, line, left + 16, nearbyTop + 16 + i * 13, rowColor);
            }
        }

        graphics.horizontalLine(left + 10, left + pw - 11, top + 95, 0xFF8C6635);

        // Section 2: Paginated Wanted Shinobi Catalog
        List<CatalogEntry> catalog = BingoBookProfile.getCatalogEntries();
        int maxPages = computeMaxCatalogPages(catalog.size());
        int currentPage = Math.max(0, Math.min(maxPages - 1, this.catalogPage));

        int catalogHeaderY = top + 100;
        graphics.text(
                this.font,
                Component.translatable("naruto.gui.bingo_book.catalog_header").copy()
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                left + 12,
                catalogHeaderY,
                0xFFFFCC66
        );
        String pageStr = (currentPage + 1) + " / " + maxPages;
        graphics.text(
                this.font,
                pageStr,
                left + pw - 14 - this.font.width(pageStr),
                catalogHeaderY,
                0xFFCCBB99
        );

        int startIdx = currentPage * CATALOG_PER_PAGE;
        int endIdx = Math.min(startIdx + CATALOG_PER_PAGE, catalog.size());
        int cardX = left + 10;
        int cardW = pw - 20;
        int cardH = 38;
        int cardGap = 4;
        int firstCardY = top + 112;

        for (int i = startIdx; i < endIdx; i++) {
            CatalogEntry entry = catalog.get(i);
            int cardY = firstCardY + (i - startIdx) * (cardH + cardGap);
            boolean isSRank = entry.rankTier() == RankTier.S;
            int borderColor = isSRank ? 0xFF992222 : 0xFF8C6635;

            graphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xCC221A14);
            graphics.outline(cardX, cardY, cardW, cardH, borderColor);

            Component metaRight = formatElementComponent(entry.elementTheme().name()).copy()
                    .append(" | " + entry.healthRangeLabel());
            int metaWidth = this.font.width(metaRight);
            graphics.text(
                    this.font,
                    metaRight,
                    cardX + cardW - 8 - metaWidth,
                    cardY + 5,
                    0xFFDDBB88
            );

            String rankPrefix = (isSRank ? "§4§l[" : "§c§l[") + entry.rankTier().getPrefix() + "] §6";
            int maxAliasWidth = Math.max(24, cardW - 16 - metaWidth - 6 - this.font.width(rankPrefix));
            String titleLine = rankPrefix + clampTextToWidth(entry.alias(), maxAliasWidth);
            graphics.text(this.font, titleLine, cardX + 8, cardY + 5, 0xFFFFFFFF);

            Component bountyText = Component.translatable(
                    "naruto.gui.bingo_book.bounty_info",
                    entry.minEmeralds(),
                    entry.maxEmeralds(),
                    entry.rareScrollChancePercent(),
                    entry.xpReward()
            );
            List<FormattedCharSequence> wrapped = this.font.split(bountyText, cardW - 16);
            int textY = cardY + 18;
            for (int lineIdx = 0; lineIdx < Math.min(2, wrapped.size()); lineIdx++) {
                graphics.text(this.font, wrapped.get(lineIdx), cardX + 8, textY + lineIdx * 10, 0xFFCCCCCC);
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
    }

    private String clampTextToWidth(String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        int ellipsisW = this.font.width("...");
        if (maxWidth > ellipsisW) {
            return this.font.plainSubstrByWidth(text, maxWidth - ellipsisW) + "...";
        }
        return this.font.plainSubstrByWidth(text, maxWidth);
    }

    public static Component formatElementComponent(String rawElement) {
        if (rawElement == null || rawElement.isBlank()) {
            return Component.translatable("naruto.element.none");
        }
        String lower = rawElement.trim().toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "fire", "wind", "lightning", "earth", "water" ->
                    Component.translatable("naruto.element." + lower);
            default -> Component.translatable("naruto.element.none");
        };
    }

    public static String formatElementLabel(String rawElement) {
        if (rawElement == null || rawElement.isBlank()) {
            return "Unknown";
        }
        String lower = rawElement.trim().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
