package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.SageModeHelper;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Primary in-game HUD coordinator managing client tick updates, chakra/stamina bars,
 * the bottom-right selected jutsu badge, radial jutsu wheel, first-person aura vignettes,
 * and flash overlay rendering.
 */
public class ShinobiInGameGUI {

    private static final int MIN_BADGE_WIDTH = 64;
    private static final int MAX_BADGE_WIDTH = 180;
    private static final int BADGE_HEIGHT = 14;
    private static final int BADGE_MARGIN = 8;
    private static final int BADGE_BOTTOM_OFFSET = 31;

    private final ChakraAndStaminaGUI chakraAndStaminaGUI;

    public ShinobiInGameGUI() {
        this.chakraAndStaminaGUI = new ChakraAndStaminaGUI();
    }

    public void resetHud() {
        this.chakraAndStaminaGUI.reset();
    }

    @SubscribeEvent
    public void clientTickEvent(ClientTickEvent.Post event) {
        this.chakraAndStaminaGUI.tick();
        FlashOverlayManager.tick();
    }

    @SubscribeEvent
    public void renderGameOverlay(RenderGuiLayerEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event == null || mc == null || mc.level == null || mc.player == null
                || mc.gui == null || mc.gui.hud == null || mc.gui.hud.isHidden()) {
            return;
        }
        Identifier layerName = event.getName();
        GuiGraphicsExtractor guiGraphics = event.getGuiGraphics();

        if (VanillaGuiLayers.CAMERA_OVERLAYS.equals(layerName)) {
            renderFirstPersonVignettes(guiGraphics, event.getPartialTick().getGameTimeDeltaPartialTick(true));
        } else if (VanillaGuiLayers.HOTBAR.equals(layerName)) {
            this.chakraAndStaminaGUI.render(guiGraphics);
            renderSelectedJutsuHudBadge(guiGraphics);
            JutsuWheelOverlay.render(guiGraphics);
            SquadHudOverlay.render(guiGraphics);
            ShinobiTargetHudOverlay.render(guiGraphics);
            ShinobiWarningHud.render(guiGraphics);
            ElementalComboHud.render(guiGraphics);
            VillageEntryBannerHud.render(guiGraphics);
        }
    }

    /**
     * Resolves pulsing peripheral vignette ARGB colors for active first-person shinobi states.
     * Priority suppressions:
     * <ul>
     *     <li>Armored Susanoo suppresses Skeletal Susanoo Ribcage.</li>
     *     <li>Rinnegan suppresses Sharingan and Byakugan.</li>
     * </ul>
     */
    public static int[] resolveFirstPersonVignetteColors(@Nullable INinjaData ninjaData,
                                                         boolean sageModeHelperActive,
                                                         float ticks) {
        if (ninjaData == null) {
            return new int[0];
        }

        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        boolean hasArmoredSusanoo = toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.ARMORED_SUSANOO.getId());
        boolean hasRibcageSusanoo = !hasArmoredSusanoo && toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.SUSANOO_RIBCAGE.getId());

        boolean hasRinnegan = toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.RINNEGAN.getId());
        boolean hasSharingan = !hasRinnegan && (ninjaData.isSharinganActive()
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.SHARINGAN.getId())));
        boolean hasByakugan = !hasRinnegan && (ninjaData.isByakuganActive()
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.BYAKUGAN.getId())));

        boolean hasEighthGate = ninjaData.isEighthGateActive()
                || (toggleData != null && toggleData.hasToggleAbility(ShinobiAbilities.EIGHT_GATES_DEATH.getId()));
        boolean hasByakugo = toggleData != null
                && toggleData.hasToggleAbility(ShinobiAbilities.BYAKUGO_SEAL.getId());
        boolean hasSageMode = ninjaData.isSageModeActive() || sageModeHelperActive;

        int[] buffer = new int[6];
        int count = 0;
        float pulse = 0.5F + 0.5F * Mth.sin(ticks * 0.14F);

        if (hasArmoredSusanoo) {
            buffer[count++] = makeVignetteArgb(0.10F + 0.04F * pulse, 168, 85, 247);
        } else if (hasRibcageSusanoo) {
            buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 251, 146, 60);
        }

        if (hasRinnegan) {
            buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 147, 51, 234);
        } else {
            if (hasSharingan) {
                buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 220, 38, 38);
            }
            if (hasByakugan) {
                buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 125, 211, 252);
            }
        }

        if (hasEighthGate) {
            buffer[count++] = makeVignetteArgb(0.12F + 0.06F * pulse, 185, 28, 28);
        }

        if (hasByakugo) {
            buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 192, 132, 252);
        }

        if (hasSageMode) {
            buffer[count++] = makeVignetteArgb(0.10F + 0.05F * pulse, 245, 158, 11);
        }

        if (count == 0) {
            return new int[0];
        }
        int[] result = new int[count];
        System.arraycopy(buffer, 0, result, 0, count);
        return result;
    }

    private static int makeVignetteArgb(float alpha, int r, int g, int b) {
        int a = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
        return ARGB.color(a, r, g, b);
    }

    private void renderFirstPersonVignettes(GuiGraphicsExtractor guiGraphics, float partialTick) {
        if (!com.hamzazengin.shinobi.config.ShinobiConfig.enableFirstPersonJutsu) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (guiGraphics == null || mc == null || mc.level == null || mc.options == null
                || !mc.options.getCameraType().isFirstPerson()
                || !(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        boolean sageActive = SageModeHelper.isSageModeActive(player);
        float ticks = player.tickCount + partialTick;
        int[] colors = resolveFirstPersonVignetteColors(ninjaData, sageActive, ticks);
        if (colors.length == 0) {
            return;
        }

        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        int edgeX = Math.max(12, w / 16);
        int edgeY = Math.max(10, h / 14);

        for (int color : colors) {
            guiGraphics.fill(0, 0, w, edgeY, color);
            guiGraphics.fill(0, h - edgeY, w, h, color);
            guiGraphics.fill(0, edgeY, edgeX, h - edgeY, color);
            guiGraphics.fill(w - edgeX, edgeY, w, h - edgeY, color);
        }
    }

    public void renderSelectedJutsuHudBadge(GuiGraphicsExtractor guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (guiGraphics == null || mc == null || mc.level == null || mc.font == null
                || !(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (ninjaData == null) {
            return;
        }

        int screenW = guiGraphics.guiWidth();
        int screenH = guiGraphics.guiHeight();
        Font font = mc.font;

        int selectedSlot = ninjaData.getSelectedJutsuSlot();
        Identifier abilityId = ninjaData.getEquippedJutsu(selectedSlot);
        Ability ability = ShinobiAbilities.getAbility(abilityId);
        if (ability != null && !ability.isWheelEquippable()) {
            ability = null;
        }

        int maxBadgeW = clampMaxBadgeWidth(screenW);

        if (ability == null) {
            String emptyLabel = "○ —";
            int pillW = Math.min(maxBadgeW, font.width(emptyLabel) + 12);
            int[] pos = computeBadgePosition(screenW, screenH, pillW, BADGE_HEIGHT);
            guiGraphics.fill(pos[0], pos[1], pos[0] + pillW, pos[1] + BADGE_HEIGHT, 0xAA0C111A);
            guiGraphics.outline(pos[0], pos[1], pillW, BADGE_HEIGHT, 0x7764748B);
            guiGraphics.text(font, emptyLabel, pos[0] + 6, pos[1] + 3, 0xFF94A3B8, false);
            return;
        }

        int accentColor = JutsuWheelOverlay.getElementAccentColor(ability.getChakraElement());
        String suffix = "";
        int suffixColor = 0xFFCBD5E1;

        String activeHand = ninjaData.getActiveHandJutsu();
        int activeHandTicks = ninjaData.getActiveHandJutsuTicks();
        CooldownTickEvent cooldown = ninjaData.getCooldownEvents().get(ability.getTranslationKey());
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        boolean isToggled = ability.activationType() == Ability.ActivationType.TOGGLE
                && toggleData != null
                && toggleData.hasToggleAbility(abilityId);

        if (activeHandTicks > 0 && activeHand != null && !activeHand.isEmpty()
                && abilityId != null && activeHand.equalsIgnoreCase(abilityId.getPath())) {
            suffix = String.format(Locale.ROOT, " %.1fs", activeHandTicks / 20.0F);
            suffixColor = 0xFFFACC15;
        } else if (cooldown != null && cooldown.ticks > 0) {
            suffix = String.format(Locale.ROOT, " %.1fs", cooldown.ticks / 20.0F);
            suffixColor = 0xFFF87171;
        } else if (isToggled) {
            suffix = " •";
            suffixColor = 0xFF4ADE80;
        }

        String rawName = Component.translatable(ability.getTranslationKey()).getString();
        String dotPrefix = "● ";
        int fixedOverhead = 12 + font.width(dotPrefix) + font.width(suffix);
        int availableNameWidth = Math.max(16, maxBadgeW - fixedOverhead);
        String displayName = font.width(rawName) > availableNameWidth
                ? font.plainSubstrByWidth(rawName, Math.max(4, availableNameWidth - font.width("..."))) + "..."
                : rawName;

        int pillW = Math.min(maxBadgeW, Math.max(36, fixedOverhead + font.width(displayName)));
        int[] pos = computeBadgePosition(screenW, screenH, pillW, BADGE_HEIGHT);
        int pillX = pos[0];
        int pillY = pos[1];

        guiGraphics.fill(pillX, pillY, pillX + pillW, pillY + BADGE_HEIGHT, 0xCC0D1320);
        guiGraphics.outline(pillX, pillY, pillW, BADGE_HEIGHT, accentColor);

        int cursorX = pillX + 6;
        int textY = pillY + 3;
        guiGraphics.text(font, dotPrefix, cursorX, textY, accentColor, false);
        cursorX += font.width(dotPrefix);
        guiGraphics.text(font, displayName, cursorX, textY, 0xFFF8FAFC, false);
        cursorX += font.width(displayName);
        if (!suffix.isEmpty()) {
            guiGraphics.text(font, suffix, cursorX, textY, suffixColor, false);
        }
    }

    static int clampMaxBadgeWidth(int screenWidth) {
        return Mth.clamp((int) Math.round(screenWidth * 0.40D), MIN_BADGE_WIDTH, MAX_BADGE_WIDTH);
    }

    static int[] computeBadgePosition(int screenWidth, int screenHeight, int pillW, int pillH) {
        int pillX = Math.max(BADGE_MARGIN, screenWidth - pillW - BADGE_MARGIN);
        int pillY = screenHeight - BADGE_BOTTOM_OFFSET - pillH;
        return new int[]{pillX, pillY};
    }
}
