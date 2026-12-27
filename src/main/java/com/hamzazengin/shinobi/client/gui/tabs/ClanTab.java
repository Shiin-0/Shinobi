package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.clans.Clan;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.network.c2s.ServerSelectClanPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * Clan Selection tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 */
public class ClanTab implements NinjaMenuTab {

    public static final int CLANS_PER_PAGE = 4;

    private int clanPage = 0;

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.clans");
    }

    @Override
    public void onSelected() {
        this.clanPage = 0;
    }

    public int getClanPage() {
        return this.clanPage;
    }

    public static List<DeferredHolder<Clan, ? extends Clan>> getSelectableClans() {
        List<DeferredHolder<Clan, ? extends Clan>> list = new ArrayList<>();
        for (DeferredHolder<Clan, ? extends Clan> entry : ShinobiClans.CLANS.getEntries()) {
            if (!entry.getId().getPath().equalsIgnoreCase("shinobi")) {
                list.add(entry);
            }
        }
        return list;
    }

    public static int computeMaxPages(int totalClans) {
        return Math.max(1, (int) Math.ceil((double) totalClans / CLANS_PER_PAGE));
    }

    @Override
    public void init(TabContext context) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        boolean isLocked = ninjaData.isClanLocked();

        List<DeferredHolder<Clan, ? extends Clan>> clans = getSelectableClans();
        int maxPages = computeMaxPages(clans.size());
        if (this.clanPage >= maxPages) {
            this.clanPage = maxPages - 1;
        }

        int startIndex = this.clanPage * CLANS_PER_PAGE;
        int endIndex = Math.min(startIndex + CLANS_PER_PAGE, clans.size());

        int centerX = context.centerX();
        int boxY = context.boxY();
        int boxWidth = context.boxWidth();
        int boxHeight = context.boxHeight();

        int cardStartY = boxY + 32;
        int cardH = 38;
        int cardGap = 3;
        int boxX = centerX - boxWidth / 2;

        final java.util.List<Button> clanButtons = new java.util.ArrayList<>();
        for (int i = startIndex; i < endIndex; i++) {
            final DeferredHolder<Clan, ? extends Clan> clanEntry = clans.get(i);
            final Identifier clanLoc = clanEntry.getId();
            int cardY = cardStartY + (i - startIndex) * (cardH + cardGap);
            int btnY = cardY + 9;

            boolean isCurrentClan = ninjaData.getClan() != null && ninjaData.getClan().equals(clanLoc);

            Component label;
            if (isCurrentClan) {
                label = Component.literal("§a").append(Component.translatable("naruto.gui.ninja_menu.clan.current"));
            } else if (isLocked) {
                label = Component.literal("§8").append(Component.translatable("naruto.gui.ninja_menu.clan.locked"));
            } else {
                label = Component.literal("§e").append(Component.translatable("naruto.gui.ninja_menu.clan.select"));
            }

            Button clanBtn = Button.builder(
                            label,
                            b -> {
                                if (!ninjaData.isClanLocked()) {
                                    for (Button btn : clanButtons) {
                                        btn.active = false;
                                    }
                                    ClientPacketDistributor.sendToServer(new ServerSelectClanPacket(clanLoc));
                                }
                            })
                    .bounds(boxX + boxWidth - 82, btnY, 75, 20)
                    .build();

            clanBtn.active = !isLocked && !isCurrentClan;
            clanButtons.add(clanBtn);
            context.addWidget(clanBtn);
        }

        int navBtnY = Math.min(boxY + boxHeight + 4, context.height() - 24);
        if (this.clanPage > 0) {
            context.addWidget(Button.builder(Component.translatable("naruto.gui.ninja_menu.btn.previous"), b -> {
                this.clanPage--;
                context.reinit();
            }).bounds(centerX - 150, navBtnY, 75, 20).build());
        }
        if (this.clanPage < maxPages - 1) {
            context.addWidget(Button.builder(Component.translatable("naruto.gui.ninja_menu.btn.next"), b -> {
                this.clanPage++;
                context.reinit();
            }).bounds(centerX + 75, navBtnY, 75, 20).build());
        }
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        Font font = context.font();
        int centerX = context.centerX();
        int boxY = context.boxY();
        int boxWidth = context.boxWidth();
        int boxHeight = context.boxHeight();
        int boxX = centerX - boxWidth / 2;

        int warnH = 28;
        if (ninjaData.isClanLocked()) {
            graphics.fill(boxX, boxY, boxX + boxWidth, boxY + warnH, 0xEE441111);
            graphics.outline(boxX, boxY, boxWidth, warnH, 0xFFFF2222);
            graphics.centeredText(font, Component.translatable("shinobi.gui.menu.clan.sealed_title").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), centerX, boxY + 4, 0xFFFF5555);
            graphics.centeredText(font, Component.translatable("shinobi.gui.menu.clan.sealed_desc").withStyle(ChatFormatting.GRAY), centerX, boxY + 15, 0xFFAAAAAA);
        } else {
            graphics.fill(boxX, boxY, boxX + boxWidth, boxY + warnH, 0xEE443311);
            graphics.outline(boxX, boxY, boxWidth, warnH, 0xFFFFAA00);
            graphics.centeredText(font, Component.translatable("shinobi.gui.menu.clan.warning_title").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), centerX, boxY + 4, 0xFFFFAA00);
            graphics.centeredText(font, Component.translatable("shinobi.gui.menu.clan.warning_desc").withStyle(ChatFormatting.WHITE), centerX, boxY + 15, 0xFFFFFFFF);
        }

        List<DeferredHolder<Clan, ? extends Clan>> clans = getSelectableClans();
        int maxPages = computeMaxPages(clans.size());
        int startIndex = this.clanPage * CLANS_PER_PAGE;
        int endIndex = Math.min(startIndex + CLANS_PER_PAGE, clans.size());

        int cardStartY = boxY + 32;
        int cardH = 38;
        int cardGap = 3;
        int maxTextW = boxWidth - 96;

        for (int i = startIndex; i < endIndex; i++) {
            DeferredHolder<Clan, ? extends Clan> clanEntry = clans.get(i);
            Identifier clanLoc = clanEntry.getId();
            Clan clan = clanEntry.get();
            boolean isCurrent = ninjaData.getClan() != null && ninjaData.getClan().equals(clanLoc);
            int bgCol = isCurrent ? 0xCC113311 : 0xCC111116;
            int borderCol = isCurrent ? 0xFF22AA22 : 0xFF444455;

            int cardY = cardStartY + (i - startIndex) * (cardH + cardGap);

            graphics.fill(boxX, cardY, boxX + boxWidth, cardY + cardH, bgCol);
            graphics.outline(boxX, cardY, boxWidth, cardH, borderCol);

            String title = clan != null ? clan.getName().getString() : clanLoc.getPath();
            graphics.text(font, "§6" + title, boxX + 8, cardY + 4, 0xFFFFFFFF);

            String desc = clan != null ? clan.getDescription().getString() : "";
            int lineY = cardY + 16;
            for (FormattedCharSequence line : getCachedWrappedDesc(font, clanLoc, desc, maxTextW)) {
                graphics.text(font, line, boxX + 8, lineY, 0xFFAAAAAA);
                lineY += font.lineHeight + 1;
            }
        }

        int navTextY = Math.min(boxY + boxHeight + 10, context.height() - 18);
        graphics.centeredText(font, Component.translatable("shinobi.gui.menu.clan.page", this.clanPage + 1, maxPages).withStyle(ChatFormatting.YELLOW), centerX, navTextY, 0xFFFFFF88);
    }

    private final java.util.Map<Identifier, List<FormattedCharSequence>> wrappedDescCache = new java.util.HashMap<>();
    private int cachedWrapWidth = -1;

    private List<FormattedCharSequence> getCachedWrappedDesc(Font font, Identifier clanLoc, String desc, int maxTextW) {
        if (this.cachedWrapWidth != maxTextW) {
            this.wrappedDescCache.clear();
            this.cachedWrapWidth = maxTextW;
        }
        return this.wrappedDescCache.computeIfAbsent(clanLoc, k -> font.split(Component.literal(desc), maxTextW));
    }
}
