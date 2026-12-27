package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.clans.Clan;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.client.gui.NinjaMenuRenderUtils;
import com.hamzazengin.shinobi.network.c2s.ServerRankUpPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Profile &amp; Rank Progression tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 */
public class ProfileTab implements NinjaMenuTab {

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.profile");
    }

    @Override
    public void init(TabContext context) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        NinjaRank rank = NinjaRank.fromString(ninjaData.getRank());
        if (rank.getLevel() < NinjaRank.KAGE.getLevel()) {
            boolean canRank = ninjaData.canRankUp();
            NinjaRank next = rank.next();
            Component btnText;
            if (canRank && next != null) {
                btnText = Component.translatable("naruto.gui.ninja_menu.btn.rank_up", Component.translatable(next.getTranslationKey()));
            } else {
                btnText = Component.translatable("naruto.gui.ninja_menu.btn.not_ready");
            }

            int btnY = context.boxY() + context.boxHeight() - 24;

            Button rankBtn = Button.builder(btnText, b -> {
                if (canRank) {
                    b.active = false;
                    ClientPacketDistributor.sendToServer(new ServerRankUpPacket());
                }
            }).bounds(context.centerX() - 120, btnY, 240, 20).build();

            rankBtn.active = canRank;

            if (canRank) {
                rankBtn.setTooltip(Tooltip.create(Component.translatable("naruto.gui.ninja_menu.btn.rank_up_ready").withStyle(ChatFormatting.GREEN)));
            } else {
                MutableComponent tooltipComp = Component.translatable("naruto.gui.ninja_menu.missing_requirements").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                List<Component> missing = rank.getMissingRequirements(ninjaData);
                for (Component req : missing) {
                    tooltipComp.append(Component.literal("\n • ").withStyle(ChatFormatting.GRAY)).append(req.copy().withStyle(ChatFormatting.YELLOW));
                }
                rankBtn.setTooltip(Tooltip.create(tooltipComp));
            }

            context.addWidget(rankBtn);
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

        graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, 0xEE111116);
        graphics.outline(boxX, boxY, boxWidth, boxHeight, 0xFF555577);

        Minecraft mc = Minecraft.getInstance();
        String playerName = mc.player != null ? mc.player.getName().getString() : "Shinobi";

        int y = boxY + 7;
        int x = boxX + 12;
        int contentW = boxWidth - 24;

        Identifier clanLoc = ninjaData.getClan();
        String clanStatusStr;
        if (clanLoc == null || clanLoc.getPath().equalsIgnoreCase("shinobi")) {
            clanStatusStr = Component.translatable("naruto.gui.ninja_menu.profile.clan_label",
                    Component.translatable("naruto.gui.ninja_menu.clan.unselected").getString()).getString();
        } else {
            Clan clan = ShinobiClans.getClan(clanLoc);
            String clanDisplay = clan != null ? clan.getName().getString()
                    : (clanLoc.getPath().substring(0, 1).toUpperCase(Locale.ROOT) + clanLoc.getPath().substring(1));
            String lockBadge = Component.translatable(ninjaData.isClanLocked()
                    ? "naruto.gui.ninja_menu.profile.sealed"
                    : "naruto.gui.ninja_menu.profile.changeable").getString();
            clanStatusStr = Component.translatable("naruto.gui.ninja_menu.profile.clan_label",
                    clanDisplay + " " + lockBadge).getString();
        }

        int clanStrW = font.width(clanStatusStr);
        int maxNameW = contentW - clanStrW - 10;
        String nameStr = "§6§lShinobi: §f" + playerName;
        if (font.width(nameStr) > maxNameW) {
            nameStr = font.plainSubstrByWidth(nameStr, maxNameW - 6) + "...";
        }
        graphics.text(font, nameStr, x, y, 0xFFFFFFFF);
        graphics.text(font, clanStatusStr, boxX + boxWidth - 12 - clanStrW, y, 0xFFFFFFFF);
        y += 12;

        NinjaRank rank = NinjaRank.fromString(ninjaData.getRank());
        float cBonus = rank.getChakraBonus();
        float sBonus = rank.getStaminaBonus();
        String bonusNote = (cBonus > 0 || sBonus > 0)
                ? " " + Component.translatable("naruto.gui.ninja_menu.profile.rank_bonus", (int) cBonus, (int) sBonus).getString()
                : "";
        graphics.text(font, Component.translatable("naruto.gui.ninja_menu.profile.rank_label",
                Component.translatable(rank.getTranslationKey())).append(Component.literal(bonusNote)), x, y, 0xFFFFFFFF);
        y += 11;

        ChakraElement nature = ChakraNatureLogic.parseNature(ninjaData.getChakraNature());
        Component natureValue = (ninjaData.isChakraNatureDiscovered() && nature != ChakraElement.NONE)
                ? Component.translatable("naruto.element." + nature.getName())
                        .withStyle(NinjaMenuRenderUtils.getElementColor(nature))
                : Component.translatable("naruto.chakra_nature.unknown")
                        .withStyle(ChatFormatting.GRAY);
        graphics.text(font, Component.translatable("naruto.gui.ninja_menu.profile.chakra_nature", natureValue), x, y, 0xFFFFFFFF);
        y += 12;

        float chakra = ninjaData.getChakra();
        float maxChakra = ninjaData.getMaxChakra();
        float baseChakra = ninjaData.getBaseMaxChakra();
        String chakraValStr = Component.translatable("naruto.gui.ninja_menu.profile.stat_value",
                formatStatValue(chakra), formatStatValue(maxChakra), formatStatValue(baseChakra)).getString();
        graphics.text(font, Component.translatable("naruto.gui.ninja_menu.profile.chakra"), x, y, 0xFFFFFFFF);
        graphics.text(font, chakraValStr, boxX + boxWidth - 12 - font.width(chakraValStr), y, 0xFFFFFFFF);
        y += 9;
        NinjaMenuRenderUtils.renderBar(graphics, x, y, contentW, 5, maxChakra > 0 ? chakra / maxChakra : 0f, 0xFF2255FF, 0xFF001144);
        y += 7;

        float stamina = ninjaData.getStamina();
        float maxStamina = ninjaData.getMaxStamina();
        float baseStamina = ninjaData.getBaseMaxStamina();
        String staminaValStr = Component.translatable("naruto.gui.ninja_menu.profile.stat_value",
                formatStatValue(stamina), formatStatValue(maxStamina), formatStatValue(baseStamina)).getString();
        graphics.text(font, Component.translatable("naruto.gui.ninja_menu.profile.stamina"), x, y, 0xFFFFFFFF);
        graphics.text(font, staminaValStr, boxX + boxWidth - 12 - font.width(staminaValStr), y, 0xFFFFFFFF);
        y += 9;
        NinjaMenuRenderUtils.renderBar(graphics, x, y, contentW, 5, maxStamina > 0 ? stamina / maxStamina : 0f, 0xFF22DD44, 0xFF003311);
        y += 7;

        int halfW = (contentW - 10) / 2;
        int rightColX = x + halfW + 10;

        float maxChakraCap = Math.max(100.0F, com.hamzazengin.shinobi.config.ShinobiConfig.maxChakra);
        float maxStaminaCap = Math.max(100.0F, com.hamzazengin.shinobi.config.ShinobiConfig.maxStamina);

        float chakraExp = ninjaData.getChakraExp();
        float cNeededExp = com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic.getRequiredChakraExp(baseChakra);
        Component cExpVal = baseChakra >= maxChakraCap
                ? Component.translatable("shinobi.gui.menu.profile.max_stat", (int) maxChakraCap).withStyle(ChatFormatting.GREEN)
                : Component.literal(formatExpProgress(chakraExp, cNeededExp)).withStyle(ChatFormatting.WHITE);
        graphics.text(font, Component.translatable("shinobi.gui.menu.profile.chakra_training").withStyle(ChatFormatting.LIGHT_PURPLE), x, y, 0xFFFFFFFF);
        graphics.text(font, cExpVal, x + halfW - font.width(cExpVal), y, 0xFFFFFFFF);

        float staminaExp = ninjaData.getStaminaExp();
        float sNeededExp = com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic.getRequiredStaminaExp(baseStamina);
        Component sExpVal = baseStamina >= maxStaminaCap
                ? Component.translatable("shinobi.gui.menu.profile.max_stat", (int) maxStaminaCap).withStyle(ChatFormatting.GREEN)
                : Component.literal(formatExpProgress(staminaExp, sNeededExp)).withStyle(ChatFormatting.WHITE);
        graphics.text(font, Component.translatable("shinobi.gui.menu.profile.stamina_training").withStyle(ChatFormatting.DARK_GREEN), rightColX, y, 0xFFFFFFFF);
        graphics.text(font, sExpVal, rightColX + halfW - font.width(sExpVal), y, 0xFFFFFFFF);
        y += 9;

        NinjaMenuRenderUtils.renderBar(graphics, x, y, halfW, 5,
                baseChakra >= maxChakraCap ? 1f : (cNeededExp > 0 ? chakraExp / cNeededExp : 0f), 0xFFAA22EE, 0xFF330044);
        NinjaMenuRenderUtils.renderBar(graphics, rightColX, y, halfW, 5,
                baseStamina >= maxStaminaCap ? 1f : (sNeededExp > 0 ? staminaExp / sNeededExp : 0f), 0xFF22AA66, 0xFF003318);
        y += 9;

        int stripY = renderExamCard(graphics, font, ninjaData, rank, baseChakra, baseStamina, x, y, contentW);
        renderVillageStandingStrip(graphics, font, x, stripY, contentW);
    }

    public static String formatStatValue(float value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }

    public static String formatExpProgress(float current, float needed) {
        return String.format(Locale.ROOT, "%.0f / %.0f", current, needed);
    }

    @Override
    public void renderPostWidgets(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        int boxX = context.centerX() - context.boxWidth() / 2;
        int x = boxX + 12;
        int contentW = context.boxWidth() - 24;
        int stripY = context.boxY() + 143;
        renderVillageStandingTooltip(graphics, context.font(), x, stripY, contentW, mouseX, mouseY);

        NinjaRank rank = NinjaRank.fromString(ninjaData.getRank());
        if (rank.getLevel() < NinjaRank.KAGE.getLevel() && !ninjaData.canRankUp()) {
            int btnY = context.boxY() + context.boxHeight() - 24;
            int btnX = context.centerX() - 120;
            int btnW = 240;
            int btnH = 20;
            if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                List<Component> missing = rank.getMissingRequirements(ninjaData);
                List<Component> tooltipLines = new ArrayList<>();
                tooltipLines.add(Component.translatable("naruto.gui.ninja_menu.missing_requirements").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                for (Component req : missing) {
                    tooltipLines.add(Component.literal(" • ").withStyle(ChatFormatting.GRAY).append(req.copy().withStyle(ChatFormatting.YELLOW)));
                }
                graphics.setComponentTooltipForNextFrame(context.font(), tooltipLines, mouseX, mouseY);
            }
        }
    }

    private static MutableComponent examRequirement(boolean met, String key, Object... args) {
        return Component.literal(met ? "✔ " : "✖ ")
                .append(Component.translatable(key, args))
                .withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    private static Component examHint(boolean ready, String readyKey, String pendingKey) {
        if (ready) {
            return Component.literal("✔ ")
                    .append(Component.translatable(readyKey))
                    .withStyle(ChatFormatting.GREEN);
        }
        return Component.translatable(pendingKey).withStyle(ChatFormatting.GRAY);
    }

    private static int renderExamCard(GuiGraphicsExtractor graphics, Font font, INinjaData ninjaData,
                                      NinjaRank rank, float baseChakra, float baseStamina,
                                      int x, int examBoxY, int contentW) {
        int examBoxH = 48;
        boolean ready = ninjaData.canRankUp();

        if (rank == NinjaRank.KAGE) {
            graphics.fill(x, examBoxY, x + contentW, examBoxY + examBoxH, 0x33FFAA00);
            graphics.outline(x, examBoxY, contentW, examBoxH, 0xFFFFAA00);
            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.kage.title").withStyle(ChatFormatting.GOLD), x + 6, examBoxY + 4, 0xFFFFAA00);
            NinjaMenuRenderUtils.drawWrapped(font, graphics,
                    Component.translatable("naruto.gui.ninja_menu.kage_congrats").copy().withStyle(ChatFormatting.GREEN),
                    x + 6, examBoxY + 15, contentW - 12, 0xFFFFFFFF);
            return examBoxY + examBoxH + 3;
        }

        graphics.fill(x, examBoxY, x + contentW, examBoxY + examBoxH, ready ? 0x3322AA22 : 0x22333344);
        graphics.outline(x, examBoxY, contentW, examBoxH, ready ? 0xFF33CC33 : 0xFF555566);

        if (rank == NinjaRank.ACADEMY_STUDENT) {
            int needC = (int) rank.getRequiredChakraToAdvance();
            int needJ = rank.getRequiredJutsusToAdvance();
            boolean reqC = baseChakra >= needC;
            boolean reqJ = ninjaData.getJutsusCastCount() >= needJ;

            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.academy.title").withStyle(ChatFormatting.YELLOW), x + 6, examBoxY + 4, 0xFFFFAA00);
            graphics.text(font, examRequirement(reqC, "shinobi.gui.menu.exam.base_chakra", (int) Math.min(baseChakra, needC), needC), x + 6, examBoxY + 16, 0xFFFFFFFF);
            graphics.text(font, examRequirement(reqJ, "shinobi.gui.menu.exam.jutsu_practice", Math.min(ninjaData.getJutsusCastCount(), needJ), needJ), x + 160, examBoxY + 16, 0xFFFFFFFF);
            graphics.text(font, examHint(ready, "shinobi.gui.menu.exam.academy.ready", "shinobi.gui.menu.exam.academy.pending"), x + 6, examBoxY + 35, 0xFFAAAAAA);
        } else if (rank == NinjaRank.GENIN) {
            int needC = (int) rank.getRequiredChakraToAdvance();
            int needS = (int) rank.getRequiredStaminaToAdvance();
            int rogueKills = ninjaData.getRogueNinjasDefeated();
            int masteredCount = NinjaRank.countMasteredJutsus(ninjaData, 50);

            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.genin.title").withStyle(ChatFormatting.YELLOW), x + 6, examBoxY + 4, 0xFFFFAA00);
            MutableComponent row1 = examRequirement(baseChakra >= needC, "shinobi.gui.menu.exam.chakra", (int) Math.min(baseChakra, needC), needC)
                    .append(Component.literal("   "))
                    .append(examRequirement(baseStamina >= needS, "shinobi.gui.menu.exam.stamina", (int) Math.min(baseStamina, needS), needS));
            MutableComponent row2 = examRequirement(rogueKills >= 10, "shinobi.gui.menu.exam.rogue_ninjas", Math.min(rogueKills, 10), 10)
                    .append(Component.literal("   "))
                    .append(examRequirement(masteredCount >= 3, "shinobi.gui.menu.exam.mastered_jutsus", Math.min(masteredCount, 3), 3));
            graphics.text(font, row1, x + 6, examBoxY + 15, 0xFFFFFFFF);
            graphics.text(font, row2, x + 6, examBoxY + 25, 0xFFFFFFFF);
            graphics.text(font, examHint(ready, "shinobi.gui.menu.exam.genin.ready", "shinobi.gui.menu.exam.genin.pending"), x + 6, examBoxY + 36, 0xFFAAAAAA);
        } else if (rank == NinjaRank.CHUNIN) {
            int needC = (int) rank.getRequiredChakraToAdvance();
            int needS = (int) rank.getRequiredStaminaToAdvance();
            int akatsukiKills = ninjaData.getAkatsukiNinjasDefeated();
            boolean reqAdv = NinjaRank.hasMasteredAdvancedJutsu(ninjaData, 50);

            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.chunin.title").withStyle(ChatFormatting.YELLOW), x + 6, examBoxY + 4, 0xFFFFAA00);
            MutableComponent row1 = examRequirement(baseChakra >= needC, "shinobi.gui.menu.exam.chakra", (int) Math.min(baseChakra, needC), needC)
                    .append(Component.literal("   "))
                    .append(examRequirement(baseStamina >= needS, "shinobi.gui.menu.exam.stamina", (int) Math.min(baseStamina, needS), needS));
            Component advStatus = Component.translatable(reqAdv ? "shinobi.gui.menu.exam.status_ready" : "shinobi.gui.menu.exam.status_required");
            MutableComponent row2 = examRequirement(akatsukiKills >= 1, "shinobi.gui.menu.exam.akatsuki", Math.min(akatsukiKills, 1), 1)
                    .append(Component.literal("   "))
                    .append(examRequirement(reqAdv, "shinobi.gui.menu.exam.advanced_jutsu", advStatus));
            graphics.text(font, row1, x + 6, examBoxY + 15, 0xFFFFFFFF);
            graphics.text(font, row2, x + 6, examBoxY + 25, 0xFFFFFFFF);
            graphics.text(font, examHint(ready, "shinobi.gui.menu.exam.chunin.ready", "shinobi.gui.menu.exam.chunin.pending"), x + 6, examBoxY + 36, 0xFFAAAAAA);
        } else if (rank == NinjaRank.JONIN) {
            int needC = (int) rank.getRequiredChakraToAdvance();
            int needS = (int) rank.getRequiredStaminaToAdvance();
            int needK = rank.getRequiredEnemiesToAdvance();
            int needJ = rank.getRequiredJutsusToAdvance();
            int unlocked = ninjaData.getUnlockedAbilities().size();
            int bossOrAkatsuki = ninjaData.getAkatsukiNinjasDefeated() + ninjaData.getBossesDefeated();
            int missionsDone = ninjaData.getCompletedMissionsCount();

            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.jonin.title").withStyle(ChatFormatting.YELLOW), x + 6, examBoxY + 4, 0xFFFFAA00);
            MutableComponent row1 = examRequirement(baseChakra >= needC, "shinobi.gui.menu.exam.chakra", (int) Math.min(baseChakra, needC), needC)
                    .append(Component.literal(" "))
                    .append(examRequirement(baseStamina >= needS, "shinobi.gui.menu.exam.stamina", (int) Math.min(baseStamina, needS), needS))
                    .append(Component.literal(" "))
                    .append(examRequirement(ninjaData.getEnemiesDefeated() >= needK, "shinobi.gui.menu.exam.enemies", Math.min(ninjaData.getEnemiesDefeated(), needK), needK));
            MutableComponent row2 = examRequirement(bossOrAkatsuki >= 2, "shinobi.gui.menu.exam.bosses", Math.min(bossOrAkatsuki, 2), 2)
                    .append(Component.literal(" "))
                    .append(examRequirement(missionsDone >= 3, "shinobi.gui.menu.exam.missions_completed", Math.min(missionsDone, 3), 3))
                    .append(Component.literal(" "))
                    .append(examRequirement(unlocked >= needJ, "shinobi.gui.menu.exam.scrolls", Math.min(unlocked, needJ), needJ));
            graphics.text(font, row1, x + 6, examBoxY + 15, 0xFFFFFFFF);
            graphics.text(font, row2, x + 6, examBoxY + 25, 0xFFFFFFFF);
            graphics.text(font, examHint(ready, "shinobi.gui.menu.exam.jonin.ready", "shinobi.gui.menu.exam.jonin.pending"), x + 6, examBoxY + 36, 0xFFAAAAAA);
        } else {
            int needC = (int) rank.getRequiredChakraToAdvance();
            int needS = (int) rank.getRequiredStaminaToAdvance();
            int needK = rank.getRequiredEnemiesToAdvance();
            int needJ = rank.getRequiredJutsusToAdvance();
            int unlocked = ninjaData.getUnlockedAbilities().size();
            int bosses = ninjaData.getBossesDefeated();
            int sRankMissions = ninjaData.getSRankMissionsCompleted();

            graphics.text(font, Component.translatable("shinobi.gui.menu.exam.anbu.title").withStyle(ChatFormatting.YELLOW), x + 6, examBoxY + 4, 0xFFFFAA00);
            MutableComponent row1 = examRequirement(baseChakra >= needC, "shinobi.gui.menu.exam.chakra", (int) Math.min(baseChakra, needC), needC)
                    .append(Component.literal(" "))
                    .append(examRequirement(baseStamina >= needS, "shinobi.gui.menu.exam.stamina", (int) Math.min(baseStamina, needS), needS))
                    .append(Component.literal(" "))
                    .append(examRequirement(ninjaData.getEnemiesDefeated() >= needK, "shinobi.gui.menu.exam.enemies", Math.min(ninjaData.getEnemiesDefeated(), needK), needK));
            MutableComponent row2 = examRequirement(bosses >= 1, "shinobi.gui.menu.exam.bosses", Math.min(bosses, 1), 1)
                    .append(Component.literal(" "))
                    .append(examRequirement(sRankMissions >= 1, "shinobi.gui.menu.exam.s_rank_missions", Math.min(sRankMissions, 1), 1))
                    .append(Component.literal(" "))
                    .append(examRequirement(unlocked >= needJ, "shinobi.gui.menu.exam.scrolls", Math.min(unlocked, needJ), needJ));
            graphics.text(font, row1, x + 6, examBoxY + 15, 0xFFFFFFFF);
            graphics.text(font, row2, x + 6, examBoxY + 25, 0xFFFFFFFF);
            graphics.text(font, examHint(ready, "shinobi.gui.menu.exam.anbu.ready", "shinobi.gui.menu.exam.anbu.pending"), x + 6, examBoxY + 36, 0xFFAAAAAA);
        }
        return examBoxY + examBoxH + 3;
    }

    private static void renderVillageStandingStrip(GuiGraphicsExtractor graphics, Font font,
                                                   int x, int stripY, int contentW) {
        com.hamzazengin.shinobi.village.ShinobiVillage[] villages =
                com.hamzazengin.shinobi.village.ShinobiVillage.values();
        int gap = 3;
        int colW = (contentW - gap * (villages.length - 1)) / villages.length;
        int colH = 25;

        for (int i = 0; i < villages.length; i++) {
            com.hamzazengin.shinobi.village.ShinobiVillage village = villages[i];
            int score = com.hamzazengin.shinobi.client.ClientVillageReputationState.getScore(village);
            com.hamzazengin.shinobi.village.VillageReputationTier tier =
                    com.hamzazengin.shinobi.village.VillageReputationTier.fromScore(score);
            int colX = x + i * (colW + gap);

            graphics.fill(colX, stripY, colX + colW, stripY + colH, 0xCC0F111A);
            graphics.outline(colX, stripY, colW, colH, 0xFF33384F);
            graphics.fill(colX + 1, stripY + 1, colX + 3, stripY + colH - 1, village.getAccentColorArgb());

            String shortName = Component.translatable(village.getShortTranslationKey()).getString();
            String scoreStr = String.valueOf(score);
            int scoreW = font.width(scoreStr);
            int maxNameW = Math.max(12, colW - scoreW - 8);
            if (font.width(shortName) > maxNameW) {
                shortName = font.plainSubstrByWidth(shortName, maxNameW);
            }
            graphics.text(font, shortName, colX + 5, stripY + 3, 0xFFE2E8F0, false);
            graphics.text(font, scoreStr, colX + colW - scoreW - 2, stripY + 3, 0xFFCBD5E1, false);

            String tierLabel = Component.translatable(tier.getTranslationKey()).getString();
            int maxTierW = Math.max(16, colW - 7);
            if (font.width(tierLabel) > maxTierW) {
                tierLabel = font.plainSubstrByWidth(tierLabel, Math.max(10, maxTierW - 5)) + "…";
            }
            graphics.text(font, tierLabel, colX + 5, stripY + 14, tier.getColorArgb(), false);
        }
    }

    private static void renderVillageStandingTooltip(GuiGraphicsExtractor graphics, Font font,
                                                     int x, int stripY, int contentW,
                                                     int mouseX, int mouseY) {
        int colH = 25;
        if (mouseY < stripY || mouseY > stripY + colH) {
            return;
        }
        com.hamzazengin.shinobi.village.ShinobiVillage[] villages =
                com.hamzazengin.shinobi.village.ShinobiVillage.values();
        int gap = 3;
        int colW = (contentW - gap * (villages.length - 1)) / villages.length;

        for (int i = 0; i < villages.length; i++) {
            int colX = x + i * (colW + gap);
            if (mouseX >= colX && mouseX <= colX + colW) {
                com.hamzazengin.shinobi.village.ShinobiVillage village = villages[i];
                int score = com.hamzazengin.shinobi.client.ClientVillageReputationState.getScore(village);
                com.hamzazengin.shinobi.village.VillageReputationTier tier =
                        com.hamzazengin.shinobi.village.VillageReputationTier.fromScore(score);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable("shinobi.gui.menu.profile.village_standing").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(village.getTranslationKey()).withColor(village.getAccentColor()));
                lines.add(Component.translatable(tier.getTranslationKey()).withColor(tier.getColor())
                        .append(Component.literal(" (" + score + ")").withStyle(ChatFormatting.WHITE)));
                if (tier.nextTier() != null) {
                    lines.add(Component.translatable("shinobi.reputation.next_tier",
                            tier.pointsToNextTier(score),
                            Component.translatable(tier.nextTier().getTranslationKey())).withStyle(ChatFormatting.GRAY));
                }
                if (tier.getDiscountPercent() > 0) {
                    lines.add(Component.translatable("shinobi.reputation.discount", tier.getDiscountPercent())
                            .withStyle(ChatFormatting.GREEN));
                }
                graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
                return;
            }
        }
    }
}
