package com.hamzazengin.shinobi.client.gui.tabs.jutsu;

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
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeLayout;
import com.hamzazengin.shinobi.client.gui.tree.JutsuTreeNode;
import com.hamzazengin.shinobi.client.gui.tree.NodeVisualState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Renders the Jutsu detail side/bottom panel, hover tooltips, requirement lists,
 * lane styling, and effective stat calculations.
 */
public final class JutsuTabDetailPanel {

    private JutsuTabDetailPanel() {
    }

    public static void renderDetailPanel(GuiGraphicsExtractor graphics,
                                         Font font,
                                         INinjaData ninjaData,
                                         JutsuTreeLayout layout,
                                         @Nullable Identifier selectedNodeId,
                                         boolean sideBySide,
                                         int canvasX, int canvasY, int canvasW, int canvasH,
                                         int boxX, int boxY, int boxW, int boxH) {
        int panelX;
        int panelY;
        int panelW;
        int panelH;
        if (sideBySide) {
            panelX = canvasX + canvasW + 4;
            panelY = canvasY;
            panelW = boxW - canvasW - 12;
            panelH = canvasH;
        } else {
            panelX = boxX + 4;
            panelY = canvasY + canvasH + 4;
            panelW = boxW - 8;
            panelH = Math.max(40, boxY + boxH - panelY - 3);
        }

        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xCC14141F);
        graphics.outline(panelX, panelY, panelW, panelH, 0xFF3A3A54);

        JutsuTreeNode node = selectedNodeId != null ? layout.getNode(selectedNodeId) : null;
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

        String name = Component.translatable(ability.getTranslationKey()).getString();
        if (font.width(name) > innerW) {
            name = font.plainSubstrByWidth(name, Math.max(12, innerW - 6)) + "…";
        }
        graphics.text(font, "§f§l" + name, textX, y, 0xFFFFFFFF);
        y += 11;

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

        String costStr = NinjaMenuRenderUtils.formatStatNumber(resolveEffectiveChakraCost(ability, player, ninjaData));
        String cdStr = String.format(Locale.ROOT, "%.1fs", resolveEffectiveCooldown(ability, ninjaData) / 20.0f);
        float effDmg = resolveEffectiveDamage(ability, ninjaData);
        String statsLine = effDmg > 0.05f
                ? "§b" + costStr + "C §7· §e" + cdStr + " §7· §c" + NinjaMenuRenderUtils.formatStatNumber(effDmg)
                : "§b" + costStr + "C §7· §e" + cdStr;
        graphics.text(font, statsLine, textX, y, 0xFFDDDDDD);
        y += 10;

        if (sideBySide) {
            int mastery = ninjaData.getMastery(id);
            int tier = Ability.getMasteryTier(mastery);
            String mLabel = Component.translatable("shinobi.gui.tree.mastery_short", tier, mastery).getString();
            graphics.text(font, mLabel, textX, y, 0xFF5EEAD4);
            y += 9;
            NinjaMenuRenderUtils.renderBar(graphics, textX, y, innerW, 4,
                    (float) Ability.getMasteryProgress(mastery), 0xFF2DD4BF, 0xFF1F2937);
            y += 8;

            int slotAreaTop = boxY + boxH - (2 * 16 + 2 + 22) - 4;
            if (state == NodeVisualState.UNLOCKED || state == NodeVisualState.EQUIPPED) {
                if (!node.wheelEquippable()) {
                    String keyHint = node.dojutsu()
                            ? Component.translatable("naruto.gui.ninja_menu.jutsu.dojutsu_key").getString()
                            : Component.translatable("shinobi.gui.tree.utility_keybind").getString();
                    NinjaMenuRenderUtils.drawWrapped(font, graphics,
                            Component.literal(keyHint).withStyle(ChatFormatting.LIGHT_PURPLE),
                            textX, y, innerW, 0xFFD8B4FE);
                } else {
                    String statusKey = state == NodeVisualState.EQUIPPED
                            ? "shinobi.gui.tree.state.equipped"
                            : "shinobi.gui.tree.state.unlocked";
                    graphics.text(font, Component.translatable(statusKey).withStyle(ChatFormatting.GREEN),
                            textX, y, 0xFF4ADE80);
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
                    graphics.text(font, reqStr, textX, y,
                            state == NodeVisualState.AVAILABLE ? 0xFFFBBF24 : 0xFFF87171);
                    y += 9;
                }
            }
        }
    }

    public static void renderNodeTooltip(GuiGraphicsExtractor graphics, Font font,
                                         INinjaData ninjaData, JutsuTreeNode hovered,
                                         int mouseX, int mouseY) {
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

        graphics.setComponentTooltipForNextFrame(font, tooltip, mouseX, mouseY);
    }

    public static List<Component> buildMissingRequirements(Ability ability, Identifier id, INinjaData ninjaData) {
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

    public static int resolveLaneAccentColor(JutsuTreeCategory category, String laneKey) {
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

    public static String formatLaneLabel(JutsuTreeCategory category, String laneKey) {
        if (category == JutsuTreeCategory.ELEMENTAL) {
            return Component.translatable("naruto.element." + laneKey).getString();
        }
        if (category == JutsuTreeCategory.CLAN) {
            return formatClanDisplay(laneKey);
        }
        return Component.translatable("shinobi.gui.tree.lane." + laneKey).getString();
    }

    public static String formatClanDisplay(String clanPath) {
        if (clanPath == null || clanPath.isEmpty()) {
            return "-";
        }
        return switch (clanPath) {
            case "hyuga" -> "Hyūga";
            default -> Character.toUpperCase(clanPath.charAt(0)) + clanPath.substring(1);
        };
    }

    public static float resolveEffectiveChakraCost(Ability ability, @Nullable Player player, @Nullable INinjaData ninjaData) {
        return ability == null ? 0f : ability.getFinalChakraCost(player, ninjaData);
    }

    public static int resolveEffectiveCooldown(Ability ability, @Nullable INinjaData ninjaData) {
        return ability == null ? 0 : ability.getCooldown(ninjaData);
    }

    public static float resolveEffectiveDamage(Ability ability, @Nullable INinjaData ninjaData) {
        return ability == null ? 0f : ability.getDamage(ninjaData);
    }
}
