package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.client.gui.NinjaMenuScreen;
import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import com.hamzazengin.shinobi.network.c2s.ServerSquadActionPacket;
import com.hamzazengin.shinobi.squad.SquadMemberView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/**
 * Fifth tab in {@link NinjaMenuScreen} for creating, managing, and viewing the player's ninja squad.
 */
public class SquadTab implements NinjaMenuTab {

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.squad");
    }

    @Override
    public void init(TabContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return;
        }
        int boxW = context.boxWidth();
        int boxH = context.boxHeight();
        int boxX = context.centerX() - boxW / 2;
        int boxY = context.boxY();
        boolean inSquad = ClientSquadState.isInSquad();
        boolean isLeader = ClientSquadState.isLeader(mc.player.getUUID());

        int btnY = boxY + boxH - 28;
        if (!inSquad) {
            context.addWidget(Button.builder(
                    Component.translatable("shinobi.squad.btn.create"),
                    b -> sendAction(ServerSquadActionPacket.Action.CREATE, mc.player.getScoreboardName() + "'s Squad")
            ).bounds(boxX + 18, btnY, 130, 20).build());

            context.addWidget(Button.builder(
                    Component.translatable("shinobi.squad.btn.accept"),
                    b -> sendAction(ServerSquadActionPacket.Action.ACCEPT, "")
            ).bounds(boxX + 158, btnY, 100, 20).build());

            context.addWidget(Button.builder(
                    Component.translatable("shinobi.squad.btn.decline"),
                    b -> sendAction(ServerSquadActionPacket.Action.DECLINE, "")
            ).bounds(boxX + 266, btnY, 60, 20).build());
            return;
        }

        if (isLeader) {
            Component ffLabel = Component.translatable(
                    ClientSquadState.isFriendlyFire() ? "shinobi.squad.btn.ff_on" : "shinobi.squad.btn.ff_off");
            context.addWidget(Button.builder(
                    ffLabel,
                    b -> sendAction(ServerSquadActionPacket.Action.TOGGLE_FF, "")
            ).bounds(boxX + 18, btnY, 118, 20).build());

            context.addWidget(Button.builder(
                    Component.translatable("shinobi.squad.btn.disband"),
                    b -> sendAction(ServerSquadActionPacket.Action.DISBAND, "")
            ).bounds(boxX + 144, btnY, 90, 20).build());
        }

        context.addWidget(Button.builder(
                Component.translatable("shinobi.squad.btn.leave"),
                b -> sendAction(ServerSquadActionPacket.Action.LEAVE, "")
        ).bounds(boxX + boxW - 96, btnY, 80, 20).build());
    }

    @Override
    public void render(GuiGraphicsExtractor guiGraphics, TabContext context, int mouseX, int mouseY) {
        Font font = context.font();
        int boxW = context.boxWidth();
        int boxX = context.centerX() - boxW / 2;
        int leftX = boxX + 18;
        int y = context.boxY() + 14;

        if (!ClientSquadState.isInSquad()) {
            guiGraphics.text(font, Component.translatable("shinobi.squad.tab.empty_title"), leftX, y, 0xFFF8FAFC, false);
            y += 16;
            guiGraphics.text(font, Component.translatable("shinobi.squad.tab.empty_hint"), leftX, y, 0xFF94A3B8, false);
            y += 14;
            guiGraphics.text(font, Component.translatable("shinobi.squad.tab.cmd_hint"), leftX, y, 0xFF64748B, false);
            return;
        }

        String header = ClientSquadState.getSquadName() + " (" + ClientSquadState.getMembers().size() + ")";
        guiGraphics.text(font, header, leftX, y, 0xFFFBBF24, false);
        String ffText = ClientSquadState.isFriendlyFire() ? "FF: ON" : "FF: OFF";
        guiGraphics.text(font, ffText, boxX + boxW - font.width(ffText) - 18, y,
                ClientSquadState.isFriendlyFire() ? 0xFFF87171 : 0xFF4ADE80, false);
        y += 18;

        List<SquadMemberView> members = ClientSquadState.getMembers();
        for (SquadMemberView member : members) {
            String rowBg = member.online() ? "● " : "○ ";
            String nameText = rowBg + (member.leader() ? "★ " : "") + member.name();
            int nameColor = member.online() ? 0xFFF8FAFC : 0xFF64748B;
            guiGraphics.text(font, nameText, leftX, y, nameColor, false);

            if (member.online()) {
                String stats = "HP " + member.healthPercent() + "%  |  CP " + member.chakraPercent() + "%";
                guiGraphics.text(font, stats, boxX + boxW - font.width(stats) - 18, y, 0xFFCBD5E1, false);
            }
            y += 18;
        }

        if (!ClientSquadState.getSharedMissionId().isEmpty()) {
            y += 8;
            guiGraphics.text(font, "Shared Mission: " + ClientSquadState.getSharedMissionId(), leftX, y, 0xFF38BDF8, false);
        }
    }

    private static void sendAction(ServerSquadActionPacket.Action action, String arg) {
        ClientPacketDistributor.sendToServer(new ServerSquadActionPacket(action, arg));
    }
}
