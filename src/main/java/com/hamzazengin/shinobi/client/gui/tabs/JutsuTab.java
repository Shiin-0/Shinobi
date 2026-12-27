package com.hamzazengin.shinobi.client.gui.tabs;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuDataManager;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.client.gui.NinjaMenuRenderUtils;
import com.hamzazengin.shinobi.network.c2s.ServerUpdateJutsuLoadoutPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Jutsu Loadout &amp; Encyclopedia tab for {@link com.hamzazengin.shinobi.client.gui.NinjaMenuScreen}.
 */
public class JutsuTab implements NinjaMenuTab {

    public static final int JUTSUS_PER_PAGE = 3;

    private int jutsuPage = 0;
    private int editingWheelSlot = -1;

    @Override
    public Component getTitle() {
        return Component.translatable("naruto.gui.ninja_menu.tab.jutsus");
    }

    @Override
    public void onSelected() {
        this.jutsuPage = 0;
    }

    public int getJutsuPage() {
        return this.jutsuPage;
    }

    public int getEditingWheelSlot() {
        return this.editingWheelSlot;
    }

    @Override
    public void init(TabContext context) {
        INinjaData ninjaData = context.ninjaData();
        List<Ability> allAbilities = context.unlockedAbilities();
        if (this.editingWheelSlot < 0 || this.editingWheelSlot >= INinjaData.MAX_JUTSU_SLOTS) {
            this.editingWheelSlot = ninjaData != null
                    ? Math.max(0, Math.min(INinjaData.MAX_JUTSU_SLOTS - 1, ninjaData.getSelectedJutsuSlot()))
                    : 0;
        }

        int centerX = context.centerX();
        int boxY = context.boxY();
        int boxWidth = context.boxWidth();
        int boxHeight = context.boxHeight();
        int boxX = centerX - boxWidth / 2;

        // 8-slot Radial Wheel Loadout Bar
        int slotBtnW = 38;
        int slotGap = 3;
        int totalSlotsW = slotBtnW * INinjaData.MAX_JUTSU_SLOTS + slotGap * (INinjaData.MAX_JUTSU_SLOTS - 1);
        int slotStartX = centerX - totalSlotsW / 2;
        int slotY = boxY + 14;

        for (int slot = 0; slot < INinjaData.MAX_JUTSU_SLOTS; slot++) {
            final int targetSlot = slot;
            Identifier equippedId = ninjaData != null ? ninjaData.getEquippedJutsu(slot) : null;
            Ability equippedAbility = equippedId != null ? ShinobiAbilities.getAbility(equippedId) : null;
            boolean isOccupied = equippedId != null;
            boolean isSelected = slot == this.editingWheelSlot;

            Component slotLabel;
            if (isSelected) {
                slotLabel = Component.literal("§6§l*#" + (slot + 1) + (isOccupied ? "•" : ""));
            } else if (isOccupied) {
                slotLabel = Component.literal("§a#" + (slot + 1) + "•");
            } else {
                slotLabel = Component.literal("§7#" + (slot + 1));
            }

            Button slotBtn = Button.builder(slotLabel, b -> {
                this.editingWheelSlot = targetSlot;
                context.reinit();
            }).bounds(slotStartX + slot * (slotBtnW + slotGap), slotY, slotBtnW, 20).build();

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

        // Compact Clear button for the selected wheel slot
        int clearW = 62;
        Button clearBtn = Button.builder(Component.translatable("naruto.gui.ninja_menu.jutsu.clear_slot"), b -> {
            if (ninjaData != null) {
                ClientPacketDistributor.sendToServer(ServerUpdateJutsuLoadoutPacket.assignSlot(this.editingWheelSlot, null));
                ninjaData.setEquippedJutsu(this.editingWheelSlot, null);
                context.reinit();
            }
        }).bounds(boxX + boxWidth - clearW - 6, boxY + 37, clearW, 18).build();
        clearBtn.active = ninjaData != null && ninjaData.getEquippedJutsu(this.editingWheelSlot) != null;
        context.addWidget(clearBtn);

        // Jutsu Cards & Equip Buttons
        int maxPages = Math.max(1, (int) Math.ceil((double) allAbilities.size() / JUTSUS_PER_PAGE));
        if (this.jutsuPage >= maxPages) {
            this.jutsuPage = maxPages - 1;
        }
        int startIndex = this.jutsuPage * JUTSUS_PER_PAGE;
        int endIndex = Math.min(startIndex + JUTSUS_PER_PAGE, allAbilities.size());
        int cardStartY = boxY + 60;
        int cardH = 40;
        int cardGap = 4;

        if (ninjaData != null) {
            for (int i = startIndex; i < endIndex; i++) {
                Ability ability = allAbilities.get(i);
                Identifier id = ability.getRegistryName();
                if (id == null || !ability.isWheelEquippable()) continue;

                int cardY = cardStartY + (i - startIndex) * (cardH + cardGap);
                int equippedSlot = -1;
                for (int s = 0; s < INinjaData.MAX_JUTSU_SLOTS; s++) {
                    if (id.equals(ninjaData.getEquippedJutsu(s))) {
                        equippedSlot = s;
                        break;
                    }
                }

                Component equipLabel = equippedSlot >= 0
                        ? Component.literal("§a").append(Component.translatable("naruto.gui.ninja_menu.jutsu.equipped", equippedSlot + 1))
                        : Component.translatable("naruto.gui.ninja_menu.jutsu.equip", this.editingWheelSlot + 1);

                Button equipBtn = Button.builder(equipLabel, b -> {
                    ClientPacketDistributor.sendToServer(ServerUpdateJutsuLoadoutPacket.assignSlot(this.editingWheelSlot, id));
                    ninjaData.setEquippedJutsu(this.editingWheelSlot, id);

                    int nextSlot = -1;
                    for (int offset = 1; offset <= INinjaData.MAX_JUTSU_SLOTS; offset++) {
                        int candidate = (this.editingWheelSlot + offset) % INinjaData.MAX_JUTSU_SLOTS;
                        if (ninjaData.getEquippedJutsu(candidate) == null) {
                            nextSlot = candidate;
                            break;
                        }
                    }
                    if (nextSlot < 0) {
                        nextSlot = (this.editingWheelSlot + 1) % INinjaData.MAX_JUTSU_SLOTS;
                    }
                    this.editingWheelSlot = nextSlot;
                    context.reinit();
                }).bounds(boxX + boxWidth - 78, cardY + 10, 72, 20).build();

                context.addWidget(equipBtn);
            }
        }

        int btnY = Math.min(boxY + boxHeight + 4, context.height() - 24);

        if (this.jutsuPage > 0) {
            context.addWidget(Button.builder(Component.translatable("naruto.gui.ninja_menu.btn.previous"), b -> {
                this.jutsuPage--;
                context.reinit();
            }).bounds(centerX - 150, btnY, 75, 20).build());
        }

        if (this.jutsuPage < maxPages - 1) {
            context.addWidget(Button.builder(Component.translatable("naruto.gui.ninja_menu.btn.next"), b -> {
                this.jutsuPage++;
                context.reinit();
            }).bounds(centerX + 75, btnY, 75, 20).build());
        }
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        Font font = context.font();
        List<Ability> allAbilities = context.unlockedAbilities();
        int centerX = context.centerX();
        int boxY = context.boxY();
        int boxWidth = context.boxWidth();
        int boxHeight = context.boxHeight();
        int boxX = centerX - boxWidth / 2;

        // Top 8-slot Radial Wheel Loadout Bar container
        graphics.fill(boxX, boxY, boxX + boxWidth, boxY + 56, 0xCC111118);
        graphics.outline(boxX, boxY, boxWidth, 56, 0xFF444466);

        String hintStr = Component.translatable("naruto.gui.ninja_menu.jutsu.loadout_hint").getString();
        if (font.width(hintStr) > boxWidth - 8) {
            hintStr = font.plainSubstrByWidth(hintStr, boxWidth - 16) + "...";
        }
        graphics.centeredText(font, "§e" + hintStr, centerX, boxY + 2, 0xFFEEDD88);

        int safeSlot = Math.max(0, Math.min(INinjaData.MAX_JUTSU_SLOTS - 1, this.editingWheelSlot));
        Identifier slotAbilityId = ninjaData.getEquippedJutsu(safeSlot);
        Ability slotAbility = slotAbilityId != null ? ShinobiAbilities.getAbility(slotAbilityId) : null;
        String slotPreview;
        if (slotAbility != null) {
            ChatFormatting slotElemColor = NinjaMenuRenderUtils.getElementColor(slotAbility.getChakraElement());
            String slotName = Component.translatable(slotAbility.getTranslationKey()).getString();
            slotPreview = "§6#" + (safeSlot + 1) + ": " + slotElemColor + slotName;
        } else {
            slotPreview = "§6#" + (safeSlot + 1) + ": §7" + Component.translatable("naruto.gui.jutsu_wheel.empty").getString();
        }
        int maxPreviewWidth = boxWidth - 80;
        if (font.width(slotPreview) > maxPreviewWidth) {
            slotPreview = font.plainSubstrByWidth(slotPreview, maxPreviewWidth - 8) + "...";
        }
        graphics.text(font, slotPreview, boxX + 8, boxY + 42, 0xFFFFFFFF);

        if (allAbilities.isEmpty()) {
            graphics.centeredText(font, Component.translatable("shinobi.gui.menu.jutsu.none_learned").withStyle(ChatFormatting.GRAY), centerX, boxY + 95, 0xFFAAAAAA);
            return;
        }

        int startIndex = this.jutsuPage * JUTSUS_PER_PAGE;
        int endIndex = Math.min(startIndex + JUTSUS_PER_PAGE, allAbilities.size());

        int cardStartY = boxY + 60;
        int cardH = 40;
        int cardGap = 4;
        int maxContentWidth = boxWidth - 92; // Leave space on the right for the 72px Equip button
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();

        for (int i = startIndex; i < endIndex; i++) {
            Ability ability = allAbilities.get(i);
            Identifier id = ability.getRegistryName();
            int cardY = cardStartY + (i - startIndex) * (cardH + cardGap);
            boolean wheelEquippable = ability.isWheelEquippable();

            int equippedSlot = -1;
            if (wheelEquippable && id != null) {
                for (int s = 0; s < INinjaData.MAX_JUTSU_SLOTS; s++) {
                    if (id.equals(ninjaData.getEquippedJutsu(s))) {
                        equippedSlot = s;
                        break;
                    }
                }
            }

            boolean isDojutsuActive = !wheelEquippable && id != null && toggleData != null && toggleData.hasToggleAbility(id);
            int bgColor;
            int borderColor;
            if (!wheelEquippable) {
                bgColor = isDojutsuActive ? 0xCC2A183D : 0xCC1E1428;
                borderColor = isDojutsuActive ? 0xFF9333EA : 0xFF6B21A8;
            } else {
                bgColor = equippedSlot == safeSlot ? 0xCC162D16 : (equippedSlot >= 0 ? 0xCC122814 : 0xCC112211);
                borderColor = equippedSlot == safeSlot ? 0xFFFFAA00 : (equippedSlot >= 0 ? 0xFF33AA33 : 0xFF228822);
            }
            graphics.fill(boxX, cardY, boxX + boxWidth, cardY + cardH, bgColor);
            graphics.outline(boxX, cardY, boxWidth, cardH, borderColor);

            // Row 1: Jutsu name + ChakraElement color tag (+ affinity indicator via single helper)
            ChakraElement element = ability.getChakraElement();
            ChatFormatting elemColor = NinjaMenuRenderUtils.getElementColor(element);
            boolean hasAffinity = com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.hasNatureBonus(ninjaData, ability);
            String elemTag = elemColor + "[" + Component.translatable("naruto.element." + element.getName()).getString() + "]"
                    + (hasAffinity ? " §a★" : "");
            int elemTagWidth = font.width(elemTag);
            String name = Component.translatable(ability.getTranslationKey()).getString();
            int maxNameWidth = Math.max(40, maxContentWidth - elemTagWidth - 6);
            String displayName = font.width(name) > maxNameWidth ? font.plainSubstrByWidth(name, maxNameWidth - 8) + "..." : name;
            String titleText = "§f§l" + displayName;
            graphics.text(font, titleText, boxX + 8, cardY + 4, 0xFFFFFFFF);
            graphics.text(font, elemTag, boxX + 8 + font.width(titleText) + 5, cardY + 4, 0xFFFFFFFF);

            // Row 2: Effective Chakra cost + Cooldown summary + Mastery level (Lv.X)
            Player currentPlayer = Minecraft.getInstance() != null ? Minecraft.getInstance().player : null;
            String costStr = NinjaMenuRenderUtils.formatStatNumber(resolveEffectiveChakraCost(ability, currentPlayer, ninjaData));
            String cdStr = String.format(Locale.ROOT, "%.1fs", resolveEffectiveCooldown(ability, ninjaData) / 20.0f);
            String summaryText = Component.translatable("shinobi.gui.menu.jutsu.summary", costStr, cdStr).getString();

            int mastery = ninjaData.getMastery(id);
            String masteryText;
            if (id != null && "sharingan".equals(id.getPath())) {
                SharinganAbility.SharinganStage stage = SharinganAbility.getStage(mastery);
                masteryText = "§aLv." + Ability.getMasteryTier(mastery) + " §7(" + Component.translatable(stage.getTranslationKey()).getString() + ")";
            } else if (id != null && "eight_gates".equals(id.getPath())) {
                EightGatesAbility.GateStage gstage = EightGatesAbility.getStage(mastery);
                masteryText = "§aLv." + Ability.getMasteryTier(mastery) + " §7(" + Component.translatable(gstage.getTranslationKey()).getString() + ")";
            } else {
                masteryText = "§aLv." + Ability.getMasteryTier(mastery) + " §7(" + mastery + ")";
            }
            int maxMasteryWidth = Math.max(36, maxContentWidth - font.width(summaryText) - 8);
            if (font.width(masteryText) > maxMasteryWidth) {
                masteryText = "§aLv." + Ability.getMasteryTier(mastery);
            }
            int masteryWidth = font.width(masteryText);
            graphics.text(font, summaryText, boxX + 8, cardY + 16, 0xFFDDDDDD);
            graphics.text(font, masteryText, boxX + boxWidth - 84 - masteryWidth, cardY + 16, 0xFFFFFF88);

            // Row 3: Requirement badge
            String reqBadge = resolveRequirementBadge(ability, id);
            if (font.width(reqBadge) > maxContentWidth) {
                reqBadge = font.plainSubstrByWidth(reqBadge, maxContentWidth - 8) + "...";
            }
            graphics.text(font, reqBadge, boxX + 8, cardY + 28, 0xFFAAAAAA);

            // Right-side dedicated keybind badge for non-wheel-equippable abilities (e.g. Dōjutsu)
            if (!wheelEquippable) {
                Component badgeComp = Component.translatable("naruto.gui.ninja_menu.jutsu.dojutsu_key");
                int maxBadgeWidth = 68;
                int badgeW = font.width(badgeComp);
                int badgeY = cardY + 15;
                if (badgeW > maxBadgeWidth) {
                    String truncated = font.plainSubstrByWidth(badgeComp.getString(), maxBadgeWidth - 6) + "...";
                    int drawW = font.width(truncated);
                    int badgeX = Math.max(boxX + boxWidth - 82, boxX + boxWidth - 10 - drawW);
                    graphics.fill(badgeX - 4, badgeY - 3, badgeX + drawW + 4, badgeY + font.lineHeight + 2, 0x992D1646);
                    graphics.outline(badgeX - 4, badgeY - 3, drawW + 8, font.lineHeight + 5, borderColor);
                    graphics.text(font, truncated, badgeX, badgeY, 0xFFD8B4FE);
                } else {
                    int badgeX = Math.max(boxX + boxWidth - 82, boxX + boxWidth - 10 - badgeW);
                    graphics.fill(badgeX - 4, badgeY - 3, badgeX + badgeW + 4, badgeY + font.lineHeight + 2, 0x992D1646);
                    graphics.outline(badgeX - 4, badgeY - 3, badgeW + 8, font.lineHeight + 5, borderColor);
                    graphics.text(font, badgeComp, badgeX, badgeY, 0xFFD8B4FE);
                }
            }
        }

        int maxPages = Math.max(1, (int) Math.ceil((double) allAbilities.size() / JUTSUS_PER_PAGE));
        int navTextY = Math.min(boxY + boxHeight + 10, context.height() - 18);
        graphics.centeredText(font, Component.translatable("shinobi.gui.menu.jutsu.page", this.jutsuPage + 1, maxPages).withStyle(ChatFormatting.YELLOW), centerX, navTextY, 0xFFFFFF88);
    }

    public static float resolveEffectiveChakraCost(Ability ability, @javax.annotation.Nullable Player player, @javax.annotation.Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0f;
        }
        return ability.getFinalChakraCost(player, ninjaData);
    }

    public static int resolveEffectiveCooldown(Ability ability, @javax.annotation.Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0;
        }
        return ability.getCooldown(ninjaData);
    }

    public static float resolveEffectiveDamage(Ability ability, @javax.annotation.Nullable INinjaData ninjaData) {
        if (ability == null) {
            return 0f;
        }
        return ability.getDamage(ninjaData);
    }

    @Override
    public void renderPostWidgets(GuiGraphicsExtractor graphics, TabContext context, int mouseX, int mouseY) {
        INinjaData ninjaData = context.ninjaData();
        if (ninjaData == null) {
            return;
        }
        List<Ability> allAbilities = context.unlockedAbilities();
        int startIndex = this.jutsuPage * JUTSUS_PER_PAGE;
        int endIndex = Math.min(startIndex + JUTSUS_PER_PAGE, allAbilities.size());
        int boxWidth = context.boxWidth();
        int boxX = context.centerX() - boxWidth / 2;
        int cardStartY = context.boxY() + 60;
        int cardH = 40;
        int cardGap = 4;

        for (int i = startIndex; i < endIndex; i++) {
            int cardY = cardStartY + (i - startIndex) * (cardH + cardGap);
            if (mouseX >= boxX && mouseX <= boxX + boxWidth - 82 && mouseY >= cardY && mouseY <= cardY + cardH) {
                Ability ability = allAbilities.get(i);
                Identifier id = ability.getRegistryName();
                JutsuDataManager.JutsuStats syncedStats = id != null ? JutsuDataManager.get(id) : null;
                Player currentPlayer = Minecraft.getInstance() != null ? Minecraft.getInstance().player : null;

                int mastery = ninjaData.getMastery(id);
                int tier = Ability.getMasteryTier(mastery);

                List<Component> tooltip = new ArrayList<>();
                tooltip.add(Component.translatable(ability.getTranslationKey()).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

                // 1. Element Type (ChakraElement color & name)
                ChakraElement element = ability.getChakraElement();
                ChatFormatting elementColor = NinjaMenuRenderUtils.getElementColor(element);
                Component elementName = Component.translatable("naruto.element." + element.getName()).withStyle(elementColor);
                tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.element", elementName).withStyle(ChatFormatting.GRAY));

                // 2. Effective Chakra Cost (from JutsuDataManager with mastery/nature/Rinnegan/equipment modifiers)
                float rawChakraCost = (syncedStats != null && syncedStats.chakraCost() >= 0f)
                        ? syncedStats.chakraCost()
                        : ability.getDefaultChakraCost();
                float effectiveChakraCost = resolveEffectiveChakraCost(ability, currentPlayer, ninjaData);
                String costDisplay = Math.abs(effectiveChakraCost - rawChakraCost) >= 0.05f
                        ? NinjaMenuRenderUtils.formatStatNumber(effectiveChakraCost)
                                + " (" + NinjaMenuRenderUtils.formatStatNumber(rawChakraCost) + ")"
                        : NinjaMenuRenderUtils.formatStatNumber(effectiveChakraCost);
                tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.chakra_cost",
                        Component.literal(costDisplay).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY));

                // 3. Effective Cooldown in seconds (from JutsuDataManager cooldown_ticks + mastery scaling)
                int rawCooldownTicks = (syncedStats != null && syncedStats.cooldownTicks() >= 0)
                        ? syncedStats.cooldownTicks()
                        : ability.getDefaultCooldown();
                int effectiveCooldownTicks = resolveEffectiveCooldown(ability, ninjaData);
                String cooldownSeconds = String.format(Locale.ROOT, "%.1fs", effectiveCooldownTicks / 20.0f);
                if (effectiveCooldownTicks != rawCooldownTicks) {
                    cooldownSeconds += String.format(Locale.ROOT, " (%.1fs)", rawCooldownTicks / 20.0f);
                }
                tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.cooldown",
                        Component.literal(cooldownSeconds).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));

                // 4. Effective Base Damage (only if > 0, applying mastery/nature/Rinnegan modifiers)
                float rawBaseDamage = (syncedStats != null && syncedStats.baseDamage() >= 0f)
                        ? syncedStats.baseDamage()
                        : ability.getDefaultDamage();
                if (rawBaseDamage > 0f) {
                    float effectiveDamage = resolveEffectiveDamage(ability, ninjaData);
                    String damageDisplay = Math.abs(effectiveDamage - rawBaseDamage) >= 0.05f
                            ? NinjaMenuRenderUtils.formatStatNumber(effectiveDamage)
                                    + " (" + NinjaMenuRenderUtils.formatStatNumber(rawBaseDamage) + ")"
                            : NinjaMenuRenderUtils.formatStatNumber(effectiveDamage);
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.base_damage",
                            Component.literal(damageDisplay).withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.GRAY));
                }

                // 5. Unlocked Requirement (NinjaMenuScreen.allAbilities only contains unlocked abilities)
                NinjaRank reqRank = null;
                if (syncedStats != null && syncedStats.requiredRank() != null && !syncedStats.requiredRank().isBlank()) {
                    reqRank = NinjaRank.parseExact(syncedStats.requiredRank());
                }
                if (reqRank == null) {
                    reqRank = ability.getRequiredRank();
                }
                Component reqComp = reqRank != null
                        ? Component.translatable(reqRank.getTranslationKey())
                        : Component.literal("-");
                tooltip.add(Component.translatable("naruto.gui.ninja_menu.jutsu_detail.status_unlocked", reqComp)
                        .withStyle(ChatFormatting.GREEN));

                // Mastery breakdown
                tooltip.add(Component.empty());
                tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.level", tier, mastery));

                int discountPercent = (int) Math.round((1.0f - Ability.getChakraCostMultiplier(mastery)) * 100);
                int powerBonusPercent = (int) Math.round((Ability.getPowerMultiplier(mastery) - 1.0f) * 100);
                int cdReductionPercent = (int) Math.round((1.0f - Ability.getCooldownMultiplier(mastery)) * 100);

                if (discountPercent > 0) {
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.chakra_discount", "§a-%" + discountPercent));
                } else {
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.chakra_discount", "§7%0"));
                }

                if (powerBonusPercent > 0) {
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.power_bonus", "§a+%" + powerBonusPercent));
                } else {
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.power_bonus", "§7%0"));
                }

                if (cdReductionPercent > 0) {
                    tooltip.add(Component.translatable("naruto.gui.ninja_menu.mastery.cooldown_reduction", "§a-%" + cdReductionPercent));
                }

                graphics.setComponentTooltipForNextFrame(context.font(), tooltip, mouseX, mouseY);
                break;
            }
        }
    }

    private static String resolveRequirementBadge(Ability ability, Identifier id) {
        if (!ability.getPrerequisites().isEmpty()) {
            StringBuilder sbPrereq = new StringBuilder();
            for (Identifier p : ability.getPrerequisites()) {
                Ability pa = ShinobiAbilities.getAbility(p);
                String paName = pa != null ? Component.translatable(pa.getTranslationKey()).getString() : p.getPath();
                if (sbPrereq.length() > 0) sbPrereq.append(", ");
                sbPrereq.append(paName);
            }
            return "§b" + Component.translatable("shinobi.gui.menu.jutsu.badge.prereq", sbPrereq.toString(), ability.getRequiredMastery()).getString();
        }
        if (id != null) {
            String path = id.getPath();
            if (path.equals("amaterasu") || path.equals("susanoo_ribcage")) {
                return "§c" + Component.translatable("shinobi.gui.menu.jutsu.badge.uchiha_scroll").getString();
            }
            if (path.equals("eight_gates_death")) {
                return "§4" + Component.translatable("shinobi.gui.menu.jutsu.badge.ultimate_forbidden").getString();
            }
            if (path.equals("eight_gates")) {
                return "§4" + Component.translatable("shinobi.gui.menu.jutsu.badge.forbidden").getString();
            }
            if (path.equals("rasenshuriken")) {
                return "§b" + Component.translatable("shinobi.gui.menu.jutsu.badge.s_rank_scroll").getString();
            }
            if (path.equals("sharingan")) {
                return "§c" + Component.translatable("shinobi.gui.menu.jutsu.badge.uchiha_clan").getString();
            }
            if (path.equals("byakugan")) {
                return "§f" + Component.translatable("shinobi.gui.menu.jutsu.badge.hyuga_clan").getString();
            }
            if (path.equals("wood_prison")) {
                return "§2" + Component.translatable("shinobi.gui.menu.jutsu.badge.senju_clan").getString();
            }
            if (path.equals("bone_dance")) {
                return "§f" + Component.translatable("shinobi.gui.menu.jutsu.badge.kaguya_clan").getString();
            }
            if (path.equals("shadow_possession")) {
                return "§8" + Component.translatable("shinobi.gui.menu.jutsu.badge.nara_clan").getString();
            }
            if (path.equals("adamantine_chains")) {
                return "§c" + Component.translatable("shinobi.gui.menu.jutsu.badge.uzumaki_clan").getString();
            }
        }
        if (NinjaData.isScrollRequiredJutsu(id)) {
            return "§6" + Component.translatable("shinobi.gui.menu.jutsu.badge.scroll_required").getString();
        }
        if (ability.getRequiredRank() == NinjaRank.ACADEMY_STUDENT) {
            return "§7" + Component.translatable("shinobi.gui.menu.jutsu.badge.basic").getString();
        }
        return "§a" + Component.translatable("shinobi.gui.menu.jutsu.badge.rank",
                Component.translatable(ability.getRequiredRank().getTranslationKey()).getString()).getString();
    }
}
