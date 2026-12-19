package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.MissionDefinition.RewardItem;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.client.gui.NinjaMenuRenderUtils;
import com.hamzazengin.shinobi.network.c2s.ServerMissionActionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Missions tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 */
public class MissionsTab implements NinjaMenuTab {

    private int missionScrollOffset = 0;
    private int missionMaxScroll = 0;
    private final List<Button> missionAcceptButtons = new ArrayList<>();

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.missions");
    }

    public int getMissionScrollOffset() {
        return this.missionScrollOffset;
    }

    public int getMissionMaxScroll() {
        return this.missionMaxScroll;
    }

    public void setScrollBoundsForTest(int scrollOffset, int maxScroll) {
        this.missionMaxScroll = Math.max(0, maxScroll);
        this.missionScrollOffset = Math.max(0, Math.min(this.missionMaxScroll, scrollOffset));
    }

    @Override
    public void init(TabContext context) {
        this.missionAcceptButtons.clear();
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        MissionDefinition active = MissionDataManager.get(ninjaData.getActiveMissionId());
        int centerX = context.centerX();
        int boxY = context.boxY();
        int boxX = centerX - context.boxWidth() / 2;

        if (active != null) {
            this.missionScrollOffset = 0;
            this.missionMaxScroll = 0;
            boolean completed = active.isCompleted(ninjaData);
            int btnY = boxY + 126;
            if (completed) {
                context.addWidget(Button.builder(
                        Component.translatable("naruto.gui.ninja_menu.mission.claim"),
                        b -> {
                            ClientPacketDistributor.sendToServer(new ServerMissionActionPacket(
                                    ServerMissionActionPacket.Action.CLAIM_REWARD,
                                    active.id()));
                            context.closeScreen();
                        }).bounds(centerX - 80, btnY, 160, 22).build());
            } else {
                if (com.hamzazengin.shinobi.client.squad.ClientSquadState.isInSquad()) {
                    context.addWidget(Button.builder(
                            Component.translatable("naruto.gui.ninja_menu.mission.abandon"),
                            b -> {
                                ClientPacketDistributor.sendToServer(new ServerMissionActionPacket(
                                        ServerMissionActionPacket.Action.ABANDON_MISSION,
                                        active.id()));
                                context.closeScreen();
                            }).bounds(centerX - 115, btnY, 108, 22).build());
                    context.addWidget(Button.builder(
                            Component.translatable("shinobi.squad.btn.share_mission"),
                            b -> {
                                ClientPacketDistributor.sendToServer(new com.hamzazengin.shinobi.network.c2s.ServerSquadActionPacket(
                                        com.hamzazengin.shinobi.network.c2s.ServerSquadActionPacket.Action.SHARE_MISSION,
                                        active.id()));
                                context.closeScreen();
                            }).bounds(centerX + 7, btnY, 108, 22).build());
                } else {
                    context.addWidget(Button.builder(
                            Component.translatable("naruto.gui.ninja_menu.mission.abandon"),
                            b -> {
                                ClientPacketDistributor.sendToServer(new ServerMissionActionPacket(
                                        ServerMissionActionPacket.Action.ABANDON_MISSION,
                                        active.id()));
                                context.closeScreen();
                            }).bounds(centerX - 80, btnY, 160, 22).build());
                }
            }
        } else {
            NinjaRank playerRank = NinjaRank.fromString(ninjaData.getRank());
            List<MissionDefinition> missions = MissionDataManager.getAll();
            for (MissionDefinition m : missions) {
                Button acceptBtn = Button.builder(
                        Component.translatable("naruto.gui.ninja_menu.mission.accept"),
                        b -> {
                            ClientPacketDistributor.sendToServer(new ServerMissionActionPacket(
                                    ServerMissionActionPacket.Action.ACCEPT_MISSION,
                                    m.id()));
                            context.closeScreen();
                        }).bounds(boxX + context.boxWidth() - 92, boxY + 32, 80, 20).build();
                acceptBtn.active = m.canAccept(playerRank);
                acceptBtn.visible = false;
                this.missionAcceptButtons.add(acceptBtn);
                context.addWidget(acceptBtn);
            }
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

        graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, 0xCC11111A);
        graphics.outline(boxX, boxY, boxWidth, boxHeight, 0xFF555566);

        NinjaRank rank = NinjaRank.fromString(ninjaData.getRank());
        Component headerInfo = Component.translatable("shinobi.gui.menu.mission.rank_label",
                        Component.translatable(rank.getTranslationKey()).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal("   "))
                .append(Component.translatable("shinobi.gui.menu.mission.completed_count",
                        Component.literal(String.valueOf(ninjaData.getCompletedMissionsCount())).withStyle(ChatFormatting.GREEN))
                        .withStyle(ChatFormatting.YELLOW));
        graphics.text(font, headerInfo, boxX + 12, boxY + 12, 0xFFFFFFFF);

        MissionDefinition active = MissionDataManager.get(ninjaData.getActiveMissionId());
        if (active != null) {
            int cardY = boxY + 30;
            int cardH = 128;
            boolean completed = active.isCompleted(ninjaData);
            int borderCol = completed ? 0xFF33AA33 : 0xFFCC9922;
            graphics.fill(boxX + 10, cardY, boxX + boxWidth - 10, cardY + cardH, 0xCC181824);
            graphics.outline(boxX + 10, cardY, boxWidth - 20, cardH, borderCol);

            String title = "§6§l[" + active.rankLabel() + "] §f" + active.getTitleComponent().getString();
            graphics.text(font, title, boxX + 20, cardY + 8, 0xFFFFFFFF);

            List<FormattedCharSequence> descLines = font.split(active.getDescriptionComponent(), boxWidth - 40);
            int descY = cardY + 21;
            for (int l = 0; l < Math.min(2, descLines.size()); l++) {
                graphics.text(font, descLines.get(l), boxX + 20, descY + l * 10, 0xFFBBBBCC);
            }

            int progress = active.getProgress(ninjaData);
            int target = active.targetCount();
            float ratio = target > 0 ? (float) progress / target : 1.0f;

            Component objectiveText = active.getObjectiveComponent(progress).copy()
                    .withStyle(completed ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
            graphics.text(font, objectiveText, boxX + 20, cardY + 46, 0xFFFFFFFF);

            String rewardItemsStr = formatRewardItems(active.rewardItems());
            MutableComponent progText = Component.translatable(
                            completed ? "shinobi.gui.menu.mission.status_completed" : "shinobi.gui.menu.mission.status_progress",
                            progress, target)
                    .withStyle(completed ? ChatFormatting.GREEN : ChatFormatting.GRAY)
                    .append(Component.literal("   "))
                    .append(Component.translatable("shinobi.gui.menu.mission.reward_xp", active.rewardXp())
                            .withStyle(ChatFormatting.AQUA));
            graphics.text(font, progText, boxX + 20, cardY + 59, 0xFFDDDDDD);

            int barY = cardY + 73;
            if (!rewardItemsStr.isEmpty()) {
                List<FormattedCharSequence> itemLines = font.split(
                        Component.translatable("shinobi.gui.menu.mission.reward_items",
                                Component.literal(rewardItemsStr).withStyle(ChatFormatting.WHITE))
                                .withStyle(ChatFormatting.GREEN),
                        boxWidth - 40);
                for (int l = 0; l < Math.min(1, itemLines.size()); l++) {
                    graphics.text(font, itemLines.get(l), boxX + 20, cardY + 71, 0xFFDDDDDD);
                }
                barY = cardY + 84;
            }

            NinjaMenuRenderUtils.renderBar(graphics, boxX + 20, barY, boxWidth - 40, 10, ratio,
                    completed ? 0xFF33CC33 : 0xFF3399FF, 0xFF222233);
            this.missionMaxScroll = 0;
            return;
        }

        List<MissionDefinition> missions = MissionDataManager.getAll();
        int viewX = boxX + 6;
        int viewY = boxY + 28;
        int viewW = boxWidth - 12;
        int viewH = boxHeight - 36;
        int cardW = viewW - 8;
        int textMaxW = cardW - 96;
        int cardGap = 4;

        ensureMissionLayoutCache(font, missions, rank, textMaxW);
        int missionCount = missions.size();
        int[] cardHeights = this.cachedCardHeights;
        List<List<FormattedCharSequence>> wrappedDescs = this.cachedWrappedDescs;
        List<List<FormattedCharSequence>> wrappedObjs = this.cachedWrappedObjs;
        List<List<FormattedCharSequence>> wrappedRewards = this.cachedWrappedRewards;
        int totalContentH = this.cachedTotalContentH;

        int maxScroll = Math.max(0, totalContentH - viewH);
        int clampedScroll = Math.max(0, Math.min(this.missionScrollOffset, maxScroll));

        graphics.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);

        int cursorY = viewY - clampedScroll;
        for (int i = 0; i < missionCount; i++) {
            MissionDefinition m = missions.get(i);
            int cardH = cardHeights[i];
            int rowY = cursorY;
            boolean eligible = m.canAccept(rank);

            if (rowY + cardH >= viewY && rowY <= viewY + viewH) {
                graphics.fill(viewX + 2, rowY, viewX + 2 + cardW, rowY + cardH, 0xCC181822);
                graphics.outline(viewX + 2, rowY, cardW, cardH, eligible ? 0xFF447744 : 0xFF553333);

                int lineY = rowY + 5;
                String mName = (eligible ? "§6[" + m.rankLabel() + "] §f" : "§8[" + m.rankLabel() + "] ")
                        + m.getTitleComponent().getString();
                graphics.text(font, mName, viewX + 8, lineY, 0xFFFFFFFF);
                lineY += 11;

                for (FormattedCharSequence line : wrappedDescs.get(i)) {
                    graphics.text(font, line, viewX + 8, lineY, 0xFF9999AA);
                    lineY += 10;
                }

                for (FormattedCharSequence line : wrappedObjs.get(i)) {
                    graphics.text(font, line, viewX + 8, lineY, eligible ? 0xFFEEDD77 : 0xFF888899);
                    lineY += 10;
                }

                for (FormattedCharSequence line : wrappedRewards.get(i)) {
                    graphics.text(font, line, viewX + 8, lineY + 1, 0xFFAAAAAA);
                    lineY += 10;
                }
            }

            if (i < this.missionAcceptButtons.size()) {
                Button acceptBtn = this.missionAcceptButtons.get(i);
                int btnY = rowY + (cardH - 20) / 2;
                acceptBtn.setX(viewX + cardW - 84);
                acceptBtn.setY(btnY);
                boolean inViewport = btnY >= viewY && (btnY + 20) <= (viewY + viewH);
                acceptBtn.visible = inViewport;
                acceptBtn.active = eligible && inViewport;
            }

            cursorY += cardH + cardGap;
        }

        graphics.disableScissor();

        if (maxScroll > 0) {
            int barX = viewX + viewW - 4;
            graphics.fill(barX, viewY, barX + 3, viewY + viewH, 0x55333344);
            int thumbH = Math.max(18, (int) ((float) viewH * viewH / totalContentH));
            int thumbY = viewY + (int) ((float) clampedScroll / maxScroll * (viewH - thumbH));
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFFCC9922);
        }

        this.missionScrollOffset = clampedScroll;
        this.missionMaxScroll = maxScroll;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.missionMaxScroll > 0) {
            this.missionScrollOffset = Math.max(0, Math.min(this.missionMaxScroll,
                    this.missionScrollOffset - (int) Math.round(scrollY * 18.0)));
            return true;
        }
        return false;
    }

    private List<MissionDefinition> cachedMissionsRef;
    private NinjaRank cachedRank;
    private int cachedTextMaxW = -1;
    private int[] cachedCardHeights = new int[0];
    private List<List<FormattedCharSequence>> cachedWrappedDescs = List.of();
    private List<List<FormattedCharSequence>> cachedWrappedObjs = List.of();
    private List<List<FormattedCharSequence>> cachedWrappedRewards = List.of();
    private int cachedTotalContentH = 0;

    private void ensureMissionLayoutCache(Font font, List<MissionDefinition> missions, NinjaRank rank, int textMaxW) {
        if (this.cachedMissionsRef == missions && this.cachedRank == rank && this.cachedTextMaxW == textMaxW) {
            return;
        }
        int missionCount = missions.size();
        int[] heights = new int[missionCount];
        List<List<FormattedCharSequence>> descs = new ArrayList<>(missionCount);
        List<List<FormattedCharSequence>> objs = new ArrayList<>(missionCount);
        List<List<FormattedCharSequence>> rewards = new ArrayList<>(missionCount);
        int totalH = 0;
        int cardGap = 4;

        for (int i = 0; i < missionCount; i++) {
            MissionDefinition m = missions.get(i);
            boolean eligible = m.canAccept(rank);
            List<FormattedCharSequence> descLines = font.split(m.getDescriptionComponent(), textMaxW);
            List<FormattedCharSequence> objLines = font.split(m.getObjectiveComponent(0), textMaxW);

            String rewardItemsStr = formatRewardItems(m.rewardItems());
            MutableComponent meta = Component.translatable("shinobi.gui.menu.mission.reward_xp", m.rewardXp())
                    .withStyle(ChatFormatting.AQUA);
            if (!rewardItemsStr.isEmpty()) {
                meta.append(Component.literal(" | ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(rewardItemsStr).withStyle(ChatFormatting.GREEN));
            }
            if (!eligible) {
                meta.append(Component.literal("  "))
                        .append(Component.translatable("shinobi.gui.menu.mission.required_rank",
                                Component.translatable(m.requiredRank().getTranslationKey()))
                                .withStyle(ChatFormatting.RED));
            }
            List<FormattedCharSequence> rewardLines = font.split(meta, textMaxW);

            descs.add(descLines);
            objs.add(objLines);
            rewards.add(rewardLines);
            int h = 6 + 11 + descLines.size() * 10 + objLines.size() * 10 + rewardLines.size() * 10 + 5;
            heights[i] = h;
            totalH += h + (i < missionCount - 1 ? cardGap : 0);
        }

        this.cachedMissionsRef = missions;
        this.cachedRank = rank;
        this.cachedTextMaxW = textMaxW;
        this.cachedCardHeights = heights;
        this.cachedWrappedDescs = descs;
        this.cachedWrappedObjs = objs;
        this.cachedWrappedRewards = rewards;
        this.cachedTotalContentH = totalH;
    }

    private static String formatRewardItems(List<RewardItem> rewardItems) {
        if (rewardItems == null || rewardItems.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rewardItems.size(); i++) {
            RewardItem reward = rewardItems.get(i);
            if (i > 0) {
                sb.append(", ");
            }
            String itemName = BuiltInRegistries.ITEM.getOptional(reward.itemId())
                    .map(item -> new ItemStack(item).getHoverName().getString())
                    .orElse(reward.itemId().getPath());
            sb.append(itemName).append(" x").append(reward.count());
        }
        return sb.toString();
    }
}
