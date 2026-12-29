package com.hamzazengin.shinobi.client.gui.tabs.jutsu;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.client.gui.tabs.NinjaMenuTab.TabContext;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeLayout;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeNode;
import com.hamzazengin.shinobi.client.gui.tree.NodeVisualState;
import com.hamzazengin.shinobi.network.c2s.ServerUpdateJutsuLoadoutPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import javax.annotation.Nullable;
import java.util.function.IntConsumer;

/**
 * Manages the 8-slot Jutsu wheel loadout buttons and slot assignment/clearing logic for JutsuTab.
 */
public final class JutsuTabLoadoutController {

    private JutsuTabLoadoutController() {
    }

    public static void initLoadoutWidgets(TabContext context,
                                          @Nullable INinjaData ninjaData,
                                          JutsuTreeLayout layout,
                                          @Nullable Identifier selectedNodeId,
                                          int editingWheelSlot,
                                          IntConsumer onEditingSlotChanged,
                                          boolean sideBySide,
                                          int canvasX, int canvasW,
                                          int boxX, int boxY, int boxW, int boxH) {
        JutsuTreeNode selectedNode = selectedNodeId != null ? layout.getNode(selectedNodeId) : null;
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
        int slotBtnH = 16;
        int slotGap = 2;

        if (sideBySide) {
            int detailW = boxW - canvasW - 12;
            panelX = canvasX + canvasW + 4;
            panelW = detailW;
            cols = 4;
            rows = 2;
            slotBtnW = Math.max(24, (panelW - 8 - slotGap * (cols - 1)) / cols);
            slotStartY = boxY + boxH - (rows * slotBtnH + (rows - 1) * slotGap + 22);
        } else {
            panelX = boxX + 4;
            panelW = boxW - 8;
            cols = 8;
            rows = 1;
            slotBtnW = Math.max(20, (panelW - 8 - slotGap * (cols - 1)) / cols);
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
            boolean isTargetSelected = slot == editingWheelSlot;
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
                onEditingSlotChanged.accept(targetSlot);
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

        int clearY = slotStartY + rows * slotBtnH + (rows - 1) * slotGap + 3;
        int clearW = Math.min(panelW - 8, 68);
        int equippedSlotOfSelected = selectedNode != null ? NodeVisualState.resolveEquippedSlot(selectedNode.id(), ninjaData) : -1;
        int slotToClear = equippedSlotOfSelected >= 0 ? equippedSlotOfSelected : editingWheelSlot;
        Button clearBtn = Button.builder(Component.translatable("naruto.gui.ninja_menu.jutsu.clear_slot"), b -> {
            if (ninjaData != null && slotToClear >= 0 && slotToClear < INinjaData.MAX_JUTSU_SLOTS) {
                assignToSlot(ninjaData, slotToClear, null);
                context.reinit();
            }
        }).bounds(panelX + (panelW - clearW) / 2, clearY, clearW, 15).build();
        clearBtn.active = ninjaData != null && slotToClear >= 0 && ninjaData.getEquippedJutsu(slotToClear) != null;
        context.addWidget(clearBtn);
    }

    public static void assignToSlot(INinjaData ninjaData, int slot, @Nullable Identifier abilityId) {
        ClientPacketDistributor.sendToServer(ServerUpdateJutsuLoadoutPacket.assignSlot(slot, abilityId));
        ninjaData.setEquippedJutsu(slot, abilityId);
    }

    public static int quickToggleOrAssign(INinjaData ninjaData, JutsuTreeNode node, int editingWheelSlot) {
        if (!node.wheelEquippable() || !JutsuUnlockRules.checkAbilityUnlocked(ninjaData, node.ability(), node.id())) {
            return editingWheelSlot;
        }
        int existingSlot = NodeVisualState.resolveEquippedSlot(node.id(), ninjaData);
        if (existingSlot >= 0) {
            assignToSlot(ninjaData, existingSlot, null);
            return editingWheelSlot;
        }
        int targetSlot = editingWheelSlot;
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
        assignToSlot(ninjaData, targetSlot, node.id());
        return targetSlot;
    }
}
