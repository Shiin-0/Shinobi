package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.config.NarutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Renders the smoothed Chakra (left) and Stamina (right) resource bars flanking the hotbar,
 * with cached outlined numeric labels, configurable auto-hide fading, low-stamina warning flash,
 * and mini Wall/Water Walk status icons.
 */
public class ChakraAndStaminaGUI {

    public static final BarDesigns.BarInfo[] barTypes = BarDesigns.BarInfo.values();

    private static final int TEX_WIDTH = 100;
    private static final int TEX_HEIGHT = 44;
    private static final int BAR_HEIGHT = 22;
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int BAR_MARGIN = 6;
    private static final int ICON_SIZE = 14;
    private static final int ICON_GAP = 3;
    private static final float MIN_AUTO_HIDE_ALPHA = 0.15F;
    private static final float SMOOTHING_RATE = 10.0F;
    private static final float MAX_DT_SECONDS = 0.10F;
    private static final long LOW_STAMINA_WARNING_MS = 500L;

    private static long lowStaminaWarningUntilMs = 0L;

    public static void triggerLowStaminaWarning() {
        lowStaminaWarningUntilMs = (System.nanoTime() / 1_000_000L) + LOW_STAMINA_WARNING_MS;
    }

    private boolean shouldRender;
    private boolean initialized;

    private float targetChakra;
    private float targetMaxChakra = 100.0F;
    private float displayChakra;

    private float targetStamina;
    private float targetMaxStamina = 100.0F;
    private float displayStamina;

    private float lastPlayerHealth = -1.0F;
    private float hudAlpha = 1.0F;
    private int fadeDelayRemaining;
    private long lastRenderNanos;

    private int cachedChakraInt = Integer.MIN_VALUE;
    private int cachedMaxChakraInt = Integer.MIN_VALUE;
    private String cachedChakraLabel = "0/0";

    private int cachedStaminaInt = Integer.MIN_VALUE;
    private int cachedMaxStaminaInt = Integer.MIN_VALUE;
    private String cachedStaminaLabel = "0/0";

    public ChakraAndStaminaGUI() {
    }

    public void reset() {
        this.shouldRender = false;
        this.initialized = false;
        this.targetChakra = 0.0F;
        this.targetMaxChakra = 100.0F;
        this.displayChakra = 0.0F;
        this.targetStamina = 0.0F;
        this.targetMaxStamina = 100.0F;
        this.displayStamina = 0.0F;
        this.lastPlayerHealth = -1.0F;
        this.hudAlpha = 1.0F;
        this.fadeDelayRemaining = 0;
        this.lastRenderNanos = 0L;
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.player == null
                || !(mc.getCameraEntity() instanceof Player player)) {
            this.shouldRender = false;
            this.initialized = false;
            return;
        }

        INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (ninjaData == null) {
            this.shouldRender = false;
            return;
        }

        this.shouldRender = true;
        float prevChakra = this.targetChakra;
        float prevStamina = this.targetStamina;

        this.targetChakra = Math.max(0.0F, ninjaData.getChakra());
        this.targetMaxChakra = Math.max(0.0F, ninjaData.getMaxChakra());
        this.targetStamina = Math.max(0.0F, ninjaData.getStamina());
        this.targetMaxStamina = Math.max(0.0F, ninjaData.getMaxStamina());

        boolean bigChakraJump = Math.abs(this.targetChakra - this.displayChakra) > Math.max(50.0F, this.targetMaxChakra * 0.5F);
        boolean bigStaminaJump = Math.abs(this.targetStamina - this.displayStamina) > Math.max(50.0F, this.targetMaxStamina * 0.5F);

        if (!this.initialized || bigChakraJump) {
            this.displayChakra = this.targetChakra;
        }
        if (!this.initialized || bigStaminaJump) {
            this.displayStamina = this.targetStamina;
        }
        this.initialized = true;

        float currentHealth = player.getHealth();
        boolean damaged = this.lastPlayerHealth >= 0.0F && currentHealth < this.lastPlayerHealth - 0.01F;
        this.lastPlayerHealth = currentHealth;

        boolean resourcesChanged = Math.abs(this.targetChakra - prevChakra) > 0.05F
                || Math.abs(this.targetStamina - prevStamina) > 0.05F;
        boolean resourcesNotFull = (this.targetMaxChakra > 0.0F && this.targetChakra < this.targetMaxChakra - 0.5F)
                || (this.targetMaxStamina > 0.0F && this.targetStamina < this.targetMaxStamina - 0.5F);

        if (!NarutoConfig.autoHideHud) {
            this.hudAlpha = 1.0F;
            this.fadeDelayRemaining = Math.max(0, NarutoConfig.hudFadeDelayTicks);
        } else if (resourcesChanged || damaged || resourcesNotFull || JutsuWheelOverlay.isOpen()) {
            this.hudAlpha = 1.0F;
            this.fadeDelayRemaining = Math.max(0, NarutoConfig.hudFadeDelayTicks);
        } else if (this.fadeDelayRemaining > 0) {
            this.fadeDelayRemaining--;
        } else {
            this.hudAlpha = Mth.lerp(0.08F, this.hudAlpha, MIN_AUTO_HIDE_ALPHA);
            if (Math.abs(this.hudAlpha - MIN_AUTO_HIDE_ALPHA) < 0.005F) {
                this.hudAlpha = MIN_AUTO_HIDE_ALPHA;
            }
        }
    }

    public void render(GuiGraphicsExtractor guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (guiGraphics == null || !this.shouldRender || mc == null || mc.level == null
                || mc.gui == null || mc.gui.hud == null || mc.gui.hud.isHidden() || barTypes.length == 0) {
            return;
        }

        long now = System.nanoTime();
        float dt = this.lastRenderNanos == 0L
                ? 0.016F
                : Math.min(MAX_DT_SECONDS, Math.max(0.0F, (now - this.lastRenderNanos) / 1.0E9F));
        this.lastRenderNanos = now;

        float alphaSmooth = 1.0F - (float) Math.exp(-SMOOTHING_RATE * dt);
        this.displayChakra = Mth.lerp(alphaSmooth, this.displayChakra, this.targetChakra);
        this.displayStamina = Mth.lerp(alphaSmooth, this.displayStamina, this.targetStamina);

        int designIndex = NarutoConfig.getChakraBarDesign();
        BarDesigns.BarInfo barInfo = barTypes[designIndex];

        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();
        int centerX = screenWidth / 2;

        int barY = screenHeight - BAR_HEIGHT - 2;
        int offhandOffset = (mc.player != null && !mc.player.getOffhandItem().isEmpty()) ? 29 : 0;
        int chakraBarX = Math.max(4, centerX - HOTBAR_HALF_WIDTH - offhandOffset - BAR_MARGIN - TEX_WIDTH);
        int staminaBarX = Math.min(screenWidth - TEX_WIDTH - 4, centerX + HOTBAR_HALF_WIDTH + BAR_MARGIN);

        float chakraRatio = this.targetMaxChakra > 0.0F
                ? Mth.clamp(this.displayChakra / this.targetMaxChakra, 0.0F, 1.0F)
                : 0.0F;
        float staminaRatio = this.targetMaxStamina > 0.0F
                ? Mth.clamp(this.displayStamina / this.targetMaxStamina, 0.0F, 1.0F)
                : 0.0F;

        int alphaByte = Mth.clamp((int) Math.round(this.hudAlpha * 255.0F), 0, 255);
        int whiteTint = ARGB.color(alphaByte, 255, 255, 255);
        int chakraTint = ARGB.color(alphaByte, 230, 62, 62);
        int staminaTint = ARGB.color(alphaByte, 56, 206, 98);

        // Background / frame layer (bottom half of 100x44 texture: v=22)
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, barInfo.texture,
                chakraBarX, barY, 0.0F, (float) BAR_HEIGHT,
                TEX_WIDTH, BAR_HEIGHT, TEX_WIDTH, TEX_HEIGHT, whiteTint);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, barInfo.texture,
                staminaBarX, barY, 0.0F, (float) BAR_HEIGHT,
                TEX_WIDTH, BAR_HEIGHT, TEX_WIDTH, TEX_HEIGHT, whiteTint);

        // Fill layer (top half of 100x44 texture: v=0)
        int chakraFillPx = Math.round(barInfo.width * chakraRatio);
        if (chakraFillPx > 0) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, barInfo.texture,
                    chakraBarX + barInfo.offset, barY, (float) barInfo.offset, 0.0F,
                    chakraFillPx, BAR_HEIGHT, TEX_WIDTH, TEX_HEIGHT, chakraTint);
        }

        int staminaFillPx = Math.round(barInfo.width * staminaRatio);
        if (staminaFillPx > 0) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, barInfo.texture,
                    staminaBarX + barInfo.offset, barY, (float) barInfo.offset, 0.0F,
                    staminaFillPx, BAR_HEIGHT, TEX_WIDTH, TEX_HEIGHT, staminaTint);
        }

        if (NarutoConfig.showBarText && alphaByte >= 24 && mc.font != null) {
            updateLabelCaches();
            Font font = mc.font;
            int textY = screenHeight - 26;
            int textColor = ARGB.color(alphaByte, 255, 255, 255);
            int outlineColor = ARGB.color(alphaByte, 16, 16, 20);

            int chakraTextX = chakraBarX + (TEX_WIDTH - font.width(this.cachedChakraLabel)) / 2;
            int staminaTextX = staminaBarX + (TEX_WIDTH - font.width(this.cachedStaminaLabel)) / 2;

            drawOutlinedText(guiGraphics, font, this.cachedChakraLabel, chakraTextX, textY, textColor, outlineColor);
            drawOutlinedText(guiGraphics, font, this.cachedStaminaLabel, staminaTextX, textY, textColor, outlineColor);
        }

        // ~0.5s flashing orange/red border around Stamina bar on insufficient stamina for Double Jump
        long nowMs = System.nanoTime() / 1_000_000L;
        if (nowMs < lowStaminaWarningUntilMs) {
            long rem = lowStaminaWarningUntilMs - nowMs;
            boolean pulseRed = (rem / 85L) % 2L == 0L;
            int warnColor = pulseRed ? 0xFFEF4444 : 0xFFF97316;
            guiGraphics.outline(staminaBarX - 1, barY - 1, TEX_WIDTH + 2, BAR_HEIGHT + 2, warnColor);
        }

        // Mini 14x14 movement status badges (Water Walk + Wall Walk) next to Stamina bar
        if (NarutoConfig.movementStatusIconsEnabled && mc.player != null && WaterWalkAbility.hasActiveWaterWalk(mc.player)) {
            boolean onWater = WaterWalkAbility.isStandingOnWaterSurface(mc.player);
            boolean onWall = WaterWalkAbility.isActivelyClingingToWall(mc.player.getUUID());
            int iconsY = barY + (BAR_HEIGHT - ICON_SIZE) / 2;
            int waterIconX = staminaBarX + TEX_WIDTH + 4;
            int wallIconX = waterIconX + ICON_SIZE + ICON_GAP;
            if (wallIconX + ICON_SIZE > screenWidth - 2) {
                // Fall back to sitting directly above the right edge of the Stamina bar on narrow screens.
                iconsY = barY - ICON_SIZE - 4;
                wallIconX = staminaBarX + TEX_WIDTH - ICON_SIZE;
                waterIconX = wallIconX - ICON_SIZE - ICON_GAP;
            }
            renderWaterWalkIcon(guiGraphics, waterIconX, iconsY, onWater);
            renderWallWalkIcon(guiGraphics, wallIconX, iconsY, onWall);
        }
    }

    private static void renderWaterWalkIcon(GuiGraphicsExtractor gui, int x, int y, boolean highlighted) {
        int bg = highlighted ? 0xE60C4A6E : 0xB80D1320;
        int border = highlighted ? 0xFF38BDF8 : 0xFF334155;
        int glyph = highlighted ? 0xFF7DD3FC : 0xFF94A3B8;
        gui.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, bg);
        gui.outline(x, y, ICON_SIZE, ICON_SIZE, border);
        // Minimal two-row stylized wave glyph
        gui.fill(x + 3, y + 5, x + 6, y + 6, glyph);
        gui.fill(x + 6, y + 4, x + 9, y + 5, glyph);
        gui.fill(x + 9, y + 5, x + 11, y + 6, glyph);
        gui.fill(x + 3, y + 9, x + 5, y + 10, glyph);
        gui.fill(x + 5, y + 8, x + 8, y + 9, glyph);
        gui.fill(x + 8, y + 9, x + 11, y + 10, glyph);
    }

    private static void renderWallWalkIcon(GuiGraphicsExtractor gui, int x, int y, boolean highlighted) {
        int bg = highlighted ? 0xE61E3A5F : 0xB80D1320;
        int border = highlighted ? 0xFF60A5FA : 0xFF334155;
        int glyph = highlighted ? 0xFFBAE6FD : 0xFF94A3B8;
        int wall = highlighted ? 0xFFF59E0B : 0xFF64748B;
        gui.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, bg);
        gui.outline(x, y, ICON_SIZE, ICON_SIZE, border);
        // Minimal vertical brick wall + upward chakra step glyph
        gui.fill(x + 3, y + 3, x + 5, y + 11, wall);
        gui.fill(x + 7, y + 4, x + 11, y + 5, glyph);
        gui.fill(x + 8, y + 5, x + 10, y + 11, glyph);
    }

    private void updateLabelCaches() {
        int cNow = Math.round(this.displayChakra);
        int cMax = Math.round(this.targetMaxChakra);
        if (cNow != this.cachedChakraInt || cMax != this.cachedMaxChakraInt) {
            this.cachedChakraInt = cNow;
            this.cachedMaxChakraInt = cMax;
            this.cachedChakraLabel = cNow + "/" + cMax;
        }

        int sNow = Math.round(this.displayStamina);
        int sMax = Math.round(this.targetMaxStamina);
        if (sNow != this.cachedStaminaInt || sMax != this.cachedMaxStaminaInt) {
            this.cachedStaminaInt = sNow;
            this.cachedMaxStaminaInt = sMax;
            this.cachedStaminaLabel = sNow + "/" + sMax;
        }
    }

    private static void drawOutlinedText(GuiGraphicsExtractor guiGraphics, Font font, String text,
                                         int x, int y, int color, int outlineColor) {
        guiGraphics.text(font, text, x - 1, y, outlineColor, false);
        guiGraphics.text(font, text, x + 1, y, outlineColor, false);
        guiGraphics.text(font, text, x, y - 1, outlineColor, false);
        guiGraphics.text(font, text, x, y + 1, outlineColor, false);
        guiGraphics.text(font, text, x, y, color, false);
    }
}
