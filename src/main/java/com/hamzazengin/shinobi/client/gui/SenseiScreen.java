package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.network.c2s.ServerSenseiActionPacket;
import com.hamzazengin.shinobi.network.s2c.ClientOpenSenseiScreenPacket;
import com.hamzazengin.shinobi.village.SenseiTradeOffer;
import com.hamzazengin.shinobi.village.SenseiTrainingHelper;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Dark-minimalist 2-tab Sensei interaction screen (Supply &amp; Elemental Mastery Training)
 * styled after {@link NinjaMenuScreen} and {@link BingoBookScreen}.
 * Supports live in-place refreshes via {@link #applyUpdate(ClientOpenSenseiScreenPacket)}.
 */
public class SenseiScreen extends Screen {

    public static final int PANEL_WIDTH = 360;
    public static final int PANEL_HEIGHT = 226;
    private static final int ROW_HEIGHT = 26;
    private static final int MAX_VISIBLE_ROWS = 4;

    private int senseiEntityId;
    private ShinobiVillage village;
    private int reputationScore;
    private int sessionsUsedToday;
    private int maxSessionsPerDay;
    private long ticksUntilDailyReset;
    private List<SenseiTradeOffer> offers;

    private int activeTab = 0; // 0 = Supply, 1 = Training
    private int scrollOffset = 0;
    private String feedbackKey = "";
    private boolean feedbackError = false;
    private long feedbackExpiresAtMs = 0L;

    private Button supplyTabBtn;
    private Button trainingTabBtn;
    private final List<Button> rowActionButtons = new ArrayList<>();

    public SenseiScreen(ClientOpenSenseiScreenPacket packet) {
        super(Component.translatable("shinobi.gui.sensei.title"));
        this.applyUpdateInternal(packet);
    }

    public int getSenseiEntityId() {
        return this.senseiEntityId;
    }

    public void applyUpdate(ClientOpenSenseiScreenPacket packet) {
        this.applyUpdateInternal(packet);
        if (this.minecraft != null) {
            this.rebuildWidgets();
        }
    }

    private void applyUpdateInternal(ClientOpenSenseiScreenPacket packet) {
        this.senseiEntityId = packet.senseiEntityId();
        ShinobiVillage parsed = ShinobiVillage.byId(packet.villageId());
        this.village = parsed != null ? parsed : ShinobiVillage.KONOHA;
        this.reputationScore = packet.reputationScore();
        this.sessionsUsedToday = packet.sessionsUsedToday();
        this.maxSessionsPerDay = packet.maxSessionsPerDay();
        this.ticksUntilDailyReset = packet.ticksUntilDailyReset();
        this.offers = packet.offers() != null ? List.copyOf(packet.offers()) : List.of();
        if (packet.feedbackKey() != null && !packet.feedbackKey().isEmpty()) {
            this.feedbackKey = packet.feedbackKey();
            this.feedbackError = packet.feedbackError();
            this.feedbackExpiresAtMs = System.nanoTime() / 1_000_000L + 3000L;
        }
    }

    private int panelWidth() {
        return Math.max(240, Math.min(PANEL_WIDTH, this.width - 16));
    }

    private int panelHeight() {
        return Math.max(170, Math.min(PANEL_HEIGHT, this.height - 16));
    }

    private int listStartY(int top) {
        return top + 66;
    }

    @Override
    protected void init() {
        super.init();
        this.rebuildWidgets();
    }

    @Override
    public void rebuildWidgets() {
        this.clearWidgets();
        this.rowActionButtons.clear();

        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;
        int tabY = top + 40;
        int tabW = (pw - 32) / 2;

        this.supplyTabBtn = this.addRenderableWidget(Button.builder(
                Component.translatable("shinobi.gui.sensei.tab.supply"),
                b -> {
                    this.activeTab = 0;
                    this.scrollOffset = 0;
                    this.rebuildWidgets();
                }).bounds(left + 12, tabY, tabW, 18).build());
        this.supplyTabBtn.active = this.activeTab != 0;

        this.trainingTabBtn = this.addRenderableWidget(Button.builder(
                Component.translatable("shinobi.gui.sensei.tab.training"),
                b -> {
                    this.activeTab = 1;
                    this.scrollOffset = 0;
                    this.rebuildWidgets();
                }).bounds(left + 20 + tabW, tabY, tabW, 18).build());
        this.trainingTabBtn.active = this.activeTab != 1;

        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                b -> this.onClose()
        ).bounds(left + pw - 74, top + ph - 24, 62, 18).build());

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            INinjaData playerData = mc.player.getData(NinjaCapabilityHandler.NINJA_DATA);
            VillageReputationTier tier = VillageReputationTier.fromScore(this.reputationScore);
            var activeDef = com.hamzazengin.shinobi.capabilities.MissionDataManager.get(playerData.getActiveMissionId());
            int bottomBtnX = left + 12;
            if (activeDef != null
                    && activeDef.targetType() == com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.DEFEND_VILLAGE
                    && com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.fromString(playerData.getMissionStatus())
                            == com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.IN_PROGRESS
                    && tier.ordinal() >= VillageReputationTier.ALLY.ordinal()) {
                this.addRenderableWidget(Button.builder(
                        Component.translatable("shinobi.gui.sensei.btn.defend"),
                        b -> {
                            ClientPacketDistributor.sendToServer(new ServerSenseiActionPacket(
                                    ServerSenseiActionPacket.Action.START_DEFENSE, this.senseiEntityId, ""));
                            this.onClose();
                        }
                ).bounds(bottomBtnX, top + ph - 24, 90, 18).build());
                bottomBtnX += 94;
            }
            NinjaRank playerRank = NinjaRank.fromString(playerData.getRank());
            if (playerRank.getLevel() >= NinjaRank.JONIN.getLevel()
                    && tier.ordinal() >= VillageReputationTier.ALLY.ordinal()) {
                this.addRenderableWidget(Button.builder(
                        Component.translatable("shinobi.gui.sensei.btn.bingo"),
                        b -> {
                            ClientPacketDistributor.sendToServer(new ServerSenseiActionPacket(
                                    ServerSenseiActionPacket.Action.START_BINGO_HUNT, this.senseiEntityId, ""));
                            this.onClose();
                        }
                ).bounds(bottomBtnX, top + ph - 24, 88, 18).build());
            }
        }

        populateRowButtons(left, top, pw);
    }

    private void populateRowButtons(int left, int top, int pw) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return;
        }
        INinjaData data = mc.player.getData(NinjaCapabilityHandler.NINJA_DATA);
        VillageReputationTier tier = VillageReputationTier.fromScore(this.reputationScore);
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        Inventory inv = mc.player.getInventory();
        int startY = listStartY(top);

        if (this.activeTab == 0) {
            int maxScroll = Math.max(0, this.offers.size() - MAX_VISIBLE_ROWS);
            this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset));
            int visible = Math.min(MAX_VISIBLE_ROWS, this.offers.size() - this.scrollOffset);
            for (int i = 0; i < visible; i++) {
                SenseiTradeOffer offer = this.offers.get(this.scrollOffset + i);
                int rowY = startY + i * ROW_HEIGHT;
                int emeraldCost = offer.effectiveEmeraldCost(tier);
                boolean unlocked = offer.meetsTier(tier) && offer.meetsRank(rank);
                boolean canAfford = hasItem(inv, Items.EMERALD, emeraldCost)
                        && (!offer.hasSecondaryCost() || hasItemById(inv, offer.secondaryItemId(), offer.secondaryCount()));

                Button buyBtn = this.addRenderableWidget(Button.builder(
                        Component.translatable(unlocked ? "shinobi.gui.sensei.btn.buy" : "shinobi.gui.sensei.btn.locked"),
                        b -> ClientPacketDistributor.sendToServer(new ServerSenseiActionPacket(
                                ServerSenseiActionPacket.Action.BUY_TRADE, this.senseiEntityId, offer.id()))
                ).bounds(left + pw - 68, rowY + 4, 54, 18).build());
                buyBtn.active = unlocked && canAfford;
                this.rowActionButtons.add(buyBtn);
            }
        } else if (tier.ordinal() >= VillageReputationTier.ALLY.ordinal()) {
            List<Ability> trainable = getSortedTrainableAbilities(data);
            int maxScroll = Math.max(0, trainable.size() - MAX_VISIBLE_ROWS);
            this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset));
            int visible = Math.min(MAX_VISIBLE_ROWS, trainable.size() - this.scrollOffset);
            boolean sessionsLeft = this.sessionsUsedToday < this.maxSessionsPerDay;

            for (int i = 0; i < visible; i++) {
                Ability ability = trainable.get(this.scrollOffset + i);
                int rowY = startY + i * ROW_HEIGHT;
                int mastery = data.getAbilityMastery(ability);
                int emeraldCost = SenseiTrainingHelper.computeEmeraldCost(mastery, tier);
                boolean hasEmeralds = hasItem(inv, Items.EMERALD, emeraldCost);
                boolean hasResources = data.getChakra() >= SenseiTrainingHelper.CHAKRA_COST
                        && data.getStamina() >= SenseiTrainingHelper.STAMINA_COST;
                boolean canAfford = hasEmeralds && hasResources;

                Identifier abilityId = ability.getRegistryName();
                Button trainBtn = this.addRenderableWidget(Button.builder(
                        Component.translatable("shinobi.gui.sensei.btn.train"),
                        b -> {
                            if (abilityId != null) {
                                ClientPacketDistributor.sendToServer(new ServerSenseiActionPacket(
                                        ServerSenseiActionPacket.Action.TRAIN_JUTSU, this.senseiEntityId, abilityId.toString()));
                            }
                        }
                ).bounds(left + pw - 68, rowY + 4, 54, 18).build());
                trainBtn.active = sessionsLeft && canAfford && abilityId != null;
                if (!trainBtn.active) {
                    if (!sessionsLeft) {
                        trainBtn.setTooltip(Tooltip.create(Component.translatable("shinobi.sensei.feedback.daily_limit")));
                    } else if (!hasEmeralds) {
                        trainBtn.setTooltip(Tooltip.create(Component.translatable("shinobi.sensei.feedback.insufficient_items")));
                    } else if (!hasResources) {
                        trainBtn.setTooltip(Tooltip.create(Component.translatable("shinobi.sensei.feedback.insufficient_resources")));
                    }
                }
                this.rowActionButtons.add(trainBtn);
            }
        }
    }

    private List<Ability> getSortedTrainableAbilities(INinjaData data) {
        List<Ability> result = new ArrayList<>();
        for (var entry : ShinobiAbilities.ABILITY.getEntries()) {
            if (!entry.isBound()) {
                continue;
            }
            Identifier id = entry.getId();
            Ability ability = entry.get();
            if (ability.getRegistryName() == null) {
                ability.setRegistryName(id);
            }
            if (JutsuUnlockRules.checkAbilityUnlocked(data, ability, id)
                    && SenseiTrainingHelper.isTrainableAbility(ability, data.getMastery(id))) {
                result.add(ability);
            }
        }
        result.sort(Comparator
                .comparing((Ability a) -> !SenseiTrainingHelper.hasVillageSynergy(a.getChakraElement(), this.village))
                .thenComparing(a -> Component.translatable(a.getTranslationKey()).getString()));
        return result;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int delta = scrollY > 0 ? -1 : (scrollY < 0 ? 1 : 0);
        if (delta != 0) {
            this.scrollOffset += delta;
            this.rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int pw = panelWidth();
        int ph = panelHeight();
        int left = (this.width - pw) / 2;
        int top = (this.height - ph) / 2;

        // Dark translucent backdrop matching NinjaMenuScreen / ElementalComboHud language
        graphics.fill(left, top, left + pw, top + ph, 0xEE12141A);
        graphics.outline(left, top, pw, ph, 0xFF33384F);
        graphics.fill(left + 1, top + 1, left + pw - 1, top + 3, this.village.getAccentColorArgb());

        VillageReputationTier tier = VillageReputationTier.fromScore(this.reputationScore);
        Component senseiTitle = Component.translatable("entity.shinobi.village_sensei." + this.village.getId());
        graphics.text(this.font, senseiTitle, left + 12, top + 10, 0xFFF1F5F9, true);

        Component elementLabel = Component.translatable("naruto.element." + this.village.getElement().getName());
        Component synergyBadge = Component.translatable("shinobi.gui.sensei.synergy_badge", elementLabel);
        graphics.text(this.font, synergyBadge, left + 12, top + 22, this.village.getAccentColorArgb(), false);

        String rightTop = Component.translatable(tier.getTranslationKey()).getString()
                + " · " + this.reputationScore
                + (tier.getDiscountPercent() > 0 ? " (-" + tier.getDiscountPercent() + "%)" : "");
        graphics.text(this.font, rightTop, left + pw - 12 - this.font.width(rightTop), top + 10, tier.getColorArgb(), false);

        String sessionStr = Component.translatable("shinobi.gui.sensei.sessions",
                this.sessionsUsedToday, this.maxSessionsPerDay).getString();
        graphics.text(this.font, sessionStr, left + pw - 12 - this.font.width(sessionStr), top + 22, 0xFF94A3B8, false);

        int startY = listStartY(top);
        int listH = MAX_VISIBLE_ROWS * ROW_HEIGHT;
        graphics.fill(left + 10, startY - 2, left + pw - 10, startY + listH + 2, 0xAA0C0E14);
        graphics.outline(left + 10, startY - 2, pw - 20, listH + 4, 0xFF282D40);

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            INinjaData data = mc.player.getData(NinjaCapabilityHandler.NINJA_DATA);
            if (this.activeTab == 0) {
                renderSupplyRows(graphics, data, tier, left, startY, pw, mouseX, mouseY);
            } else {
                renderTrainingRows(graphics, data, tier, left, startY, pw);
            }
        }

        // Feedback line
        long nowMs = System.nanoTime() / 1_000_000L;
        if (!this.feedbackKey.isEmpty() && nowMs < this.feedbackExpiresAtMs) {
            Component fb = Component.translatable(this.feedbackKey);
            graphics.text(this.font, fb, left + 12, top + ph - 19,
                    this.feedbackError ? 0xFFF87171 : 0xFF4ADE80, false);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderSupplyRows(GuiGraphicsExtractor graphics, INinjaData data,
                                  VillageReputationTier tier, int left, int startY, int pw,
                                  int mouseX, int mouseY) {
        NinjaRank rank = NinjaRank.fromString(data.getRank());
        int visible = Math.min(MAX_VISIBLE_ROWS, this.offers.size() - this.scrollOffset);
        for (int i = 0; i < visible; i++) {
            SenseiTradeOffer offer = this.offers.get(this.scrollOffset + i);
            int rowY = startY + i * ROW_HEIGHT;
            boolean unlocked = offer.meetsTier(tier) && offer.meetsRank(rank);

            graphics.fill(left + 12, rowY + 1, left + pw - 12, rowY + ROW_HEIGHT - 1,
                    unlocked ? 0xAA1A1E28 : 0x8814161E);
            Item item = BuiltInRegistries.ITEM.getOptional(offer.resultItemId()).orElse(Items.PAPER);
            ItemStack stack = new ItemStack(item, offer.resultCount());
            graphics.item(stack, left + 16, rowY + 4);

            String name = stack.getHoverName().getString();
            if (offer.resultCount() > 1) {
                name += " ×" + offer.resultCount();
            }
            int maxNameW = pw - 180;
            if (this.font.width(name) > maxNameW) {
                name = this.font.plainSubstrByWidth(name, Math.max(20, maxNameW - 6)) + "…";
            }
            graphics.text(this.font, name, left + 36, rowY + 4, unlocked ? 0xFFF1F5F9 : 0xFF64748B, false);

            int effEmeralds = offer.effectiveEmeraldCost(tier);
            String costLine = effEmeralds + " E" + (offer.hasSecondaryCost() ? " + " + offer.secondaryCount() + "M" : "");
            if (!unlocked) {
                costLine += " · " + Component.translatable(offer.resolvedMinTier().getTranslationKey()).getString();
            }
            graphics.text(this.font, costLine, left + 36, rowY + 14, unlocked ? 0xFF4ADE80 : 0xFFF87171, false);

            if (mouseX >= left + 16 && mouseX <= left + 32 && mouseY >= rowY + 4 && mouseY <= rowY + 20) {
                graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
            }
        }
        if (this.offers.isEmpty()) {
            graphics.text(this.font, Component.translatable("shinobi.gui.sensei.no_offers"),
                    left + 18, startY + 10, 0xFF94A3B8, false);
        }
    }

    private void renderTrainingRows(GuiGraphicsExtractor graphics, INinjaData data,
                                    VillageReputationTier tier, int left, int startY, int pw) {
        if (tier.ordinal() < VillageReputationTier.ALLY.ordinal()) {
            graphics.text(this.font,
                    Component.translatable("shinobi.gui.sensei.training_locked").withStyle(ChatFormatting.YELLOW),
                    left + 18, startY + 16, 0xFFFACC15, false);
            return;
        }
        List<Ability> trainable = getSortedTrainableAbilities(data);
        if (trainable.isEmpty()) {
            graphics.text(this.font, Component.translatable("shinobi.gui.sensei.no_jutsus"),
                    left + 18, startY + 16, 0xFF94A3B8, false);
            return;
        }
        int visible = Math.min(MAX_VISIBLE_ROWS, trainable.size() - this.scrollOffset);
        for (int i = 0; i < visible; i++) {
            Ability ability = trainable.get(this.scrollOffset + i);
            int rowY = startY + i * ROW_HEIGHT;
            int mastery = data.getAbilityMastery(ability);
            boolean synergy = SenseiTrainingHelper.hasVillageSynergy(ability.getChakraElement(), this.village);
            int gain = SenseiTrainingHelper.computeMasteryGain(mastery, synergy);
            int cost = SenseiTrainingHelper.computeEmeraldCost(mastery, tier);

            graphics.fill(left + 12, rowY + 1, left + pw - 12, rowY + ROW_HEIGHT - 1,
                    synergy ? 0xAA1F2937 : 0xAA1A1E28);
            if (synergy) {
                graphics.fill(left + 12, rowY + 1, left + 14, rowY + ROW_HEIGHT - 1, this.village.getAccentColorArgb());
            }

            String label = Component.translatable(ability.getTranslationKey()).getString()
                    + "  (T" + NinjaMasteryHelper.getMasteryTier(mastery) + ")";
            if (synergy) {
                label += "  +25%";
            }
            graphics.text(this.font, label, left + 18, rowY + 4, synergy ? 0xFFFDE68A : 0xFFF1F5F9, false);

            String detail = "+" + gain + " XP · " + cost + " E · "
                    + (int) SenseiTrainingHelper.CHAKRA_COST + " CP / " + (int) SenseiTrainingHelper.STAMINA_COST + " SP";
            graphics.text(this.font, detail, left + 18, rowY + 14, 0xFF94A3B8, false);
        }
    }

    private static boolean hasItem(Inventory inv, Item target, int count) {
        int found = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(target)) {
                found += s.getCount();
                if (found >= count) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasItemById(Inventory inv, Identifier id, int count) {
        if (id == null) {
            return true;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return item != null && hasItem(inv, item, count);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
