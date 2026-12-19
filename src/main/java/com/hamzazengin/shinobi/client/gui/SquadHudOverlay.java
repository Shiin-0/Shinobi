package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import com.hamzazengin.shinobi.squad.SquadMemberView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * Compact left-side HUD displaying online squad members, health, and chakra percentage.
 */
public final class SquadHudOverlay {

    private static final int X = 8;
    private static final int START_Y = 58;
    private static final int ROW_W = 104;
    private static final int ROW_H = 18;
    private static final int ROW_GAP = 3;

    private SquadHudOverlay() {
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (!ClientSquadState.isInSquad()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return;
        }
        List<SquadMemberView> members = ClientSquadState.getMembers();
        if (members.size() <= 1) {
            return;
        }

        Font font = mc.font;
        int y = START_Y;
        String localName = mc.player.getScoreboardName();

        for (SquadMemberView member : members) {
            if (!member.online() || member.playerId().equals(mc.player.getUUID())) {
                continue;
            }
            guiGraphics.fill(X, y, X + ROW_W, y + ROW_H, 0xAA0C111A);
            guiGraphics.outline(X, y, ROW_W, ROW_H, member.leader() ? 0xFFF59E0B : 0xFF334155);

            String label = (member.leader() ? "★ " : "") + member.name();
            if (font.width(label) > ROW_W - 8) {
                label = font.plainSubstrByWidth(label, ROW_W - 14) + "..";
            }
            guiGraphics.text(font, label, X + 4, y + 3, 0xFFF8FAFC, false);

            int barX = X + 4;
            int barW = ROW_W - 8;
            // Health bar (green)
            guiGraphics.fill(barX, y + 12, barX + barW, y + 14, 0xFF1E293B);
            int hpW = Math.round(barW * (member.healthPercent() / 100.0F));
            if (hpW > 0) {
                guiGraphics.fill(barX, y + 12, barX + hpW, y + 14, 0xFF22C55E);
            }
            // Chakra bar (blue)
            guiGraphics.fill(barX, y + 15, barX + barW, y + 16, 0xFF1E293B);
            int cpW = Math.round(barW * (member.chakraPercent() / 100.0F));
            if (cpW > 0) {
                guiGraphics.fill(barX, y + 15, barX + cpW, y + 16, 0xFF38BDF8);
            }

            y += ROW_H + ROW_GAP;
        }
        // Keep variable reference clear for potential future self-row toggle
        if (localName.isEmpty()) {
            return;
        }
    }
}
