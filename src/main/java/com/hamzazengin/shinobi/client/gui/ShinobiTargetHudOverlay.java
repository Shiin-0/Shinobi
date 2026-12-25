package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.hamzazengin.shinobi.config.NarutoConfig;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Compact Mob Health HUD supporting all {@link LivingEntity} targets within configurable range
 * (default 16 blocks, block-occluded raycast), defaulting to {@code TOP_LEFT} to avoid Boss Bar conflicts.
 */
public final class ShinobiTargetHudOverlay {

    private static final long FADE_OUT_MS = 300L;

    private static LivingEntity lastTarget = null;
    private static String lastName = "";
    private static float lastHealth = 0.0F;
    private static float lastMaxHealth = 20.0F;
    private static long lastSeenMs = 0L;

    private ShinobiTargetHudOverlay() {
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        boolean enabled = NarutoConfig.mobHealthHudEnabled && NarutoConfig.showTargetInfoHud;
        if (!ShinobiCompat.shouldShowBuiltInTargetHud(
                enabled,
                NarutoConfig.hideTargetHudIfExternalLoaded,
                ShinobiCompat.hasExternalTargetHud())) {
            clear();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            clear();
            return;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        LivingEntity target = findTarget(mc, NarutoConfig.targetInfoMaxDistance);

        float alpha = 1.0F;
        if (target != null) {
            lastTarget = target;
            lastName = target.getName().getString();
            lastHealth = Math.max(0.0F, target.getHealth());
            lastMaxHealth = Math.max(1.0F, target.getMaxHealth());
            lastSeenMs = nowMs;
        } else if (lastTarget != null && (nowMs - lastSeenMs) < FADE_OUT_MS) {
            alpha = 1.0F - ((nowMs - lastSeenMs) / (float) FADE_OUT_MS);
        } else {
            clear();
            return;
        }

        NarutoConfig.MobHudPosition pos = NarutoConfig.mobHealthHudPosition != null
                ? NarutoConfig.mobHealthHudPosition
                : NarutoConfig.MobHudPosition.TOP_LEFT;
        int activeBossBars = getActiveBossBarCount(mc);

        // In TOP_CENTER mode, hide duplicate bar if the target already displays a Boss Bar.
        if (pos == NarutoConfig.MobHudPosition.TOP_CENTER && activeBossBars > 0 && isBossBarEntity(lastTarget)) {
            return;
        }

        int screenW = guiGraphics.guiWidth();
        int boxW = ShinobiTargetInfoFormatter.COMPACT_WIDTH;
        int boxH = ShinobiTargetInfoFormatter.COMPACT_HEIGHT;
        int x = ShinobiTargetInfoFormatter.computeHudX(pos, screenW, boxW);
        int y = ShinobiTargetInfoFormatter.computeHudY(pos, activeBossBars);

        int alphaByte = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
        int bgAlpha = Mth.clamp(Math.round(alpha * 0xCC), 0, 255);
        if (alphaByte < 16) {
            return;
        }

        Font font = mc.font;
        final float textScale = 0.75F;
        String hpText = ShinobiTargetInfoFormatter.formatCompactHealthText(lastHealth, lastMaxHealth);
        int hpTextW = font.width(hpText);
        int availPx = Math.round((boxW - 10) / textScale);
        int maxNameW = Math.max(20, availPx - 6 - hpTextW);
        String name = lastName;
        if (font.width(name) > maxNameW) {
            name = font.plainSubstrByWidth(name, Math.max(8, maxNameW - font.width("..."))) + "...";
        }

        int hpPercent = ShinobiTargetInfoFormatter.computeHealthPercent(lastHealth, lastMaxHealth);
        int barColor = applyAlpha(ShinobiTargetInfoFormatter.resolveHealthGradientColor(hpPercent), alphaByte);
        int bgColor = (bgAlpha << 24) | 0x0D1320;
        int borderColor = ARGB.color(alphaByte, 51, 65, 85);
        int nameColor = ARGB.color(alphaByte, 248, 250, 252);
        int hpColor = ARGB.color(alphaByte, 226, 232, 240);
        int barBgColor = ARGB.color(alphaByte, 30, 41, 59);

        guiGraphics.fill(x, y, x + boxW, y + boxH, bgColor);
        guiGraphics.outline(x, y, boxW, boxH, borderColor);

        guiGraphics.pose().pushMatrix();
        try {
            guiGraphics.pose().translate(x + 4.0F, y + 3.5F);
            guiGraphics.pose().scale(textScale, textScale);
            guiGraphics.text(font, name, 0, 0, nameColor, false);
            guiGraphics.text(font, hpText, Math.max(0, availPx - hpTextW), 0, hpColor, false);
        } finally {
            guiGraphics.pose().popMatrix();
        }

        int barX = x + 4;
        int barY = y + 12;
        int barW = boxW - 8;
        int barH = 4;
        guiGraphics.fill(barX, barY, barX + barW, barY + barH, barBgColor);
        int fillW = Math.round(barW * (hpPercent / 100.0F));
        if (fillW > 0) {
            guiGraphics.fill(barX, barY, barX + fillW, barY + barH, barColor);
        }
    }

    @Nullable
    private static LivingEntity findTarget(Minecraft mc, double maxDistance) {
        Entity camera = mc.getCameraEntity();
        Player viewer = mc.player;
        if (camera == null || viewer == null || mc.level == null) {
            return null;
        }
        double dist = Math.max(4.0D, Math.min(32.0D, maxDistance));
        Vec3 eye = camera.getEyePosition(1.0F);
        Vec3 look = camera.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(dist));

        // 1. Block occlusion clip so entities behind solid walls are never shown.
        BlockHitResult blockHit = mc.level.clip(new ClipContext(
                eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera));
        double maxDistSq = dist * dist;
        if (blockHit.getType() != HitResult.Type.MISS) {
            maxDistSq = blockHit.getLocation().distanceToSqr(eye);
            end = blockHit.getLocation();
        }

        // 2. Entity raycast along the occluded segment.
        AABB searchBox = camera.getBoundingBox().expandTowards(look.scale(dist)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                camera,
                eye,
                end,
                searchBox,
                e -> isValidTarget(viewer, e),
                maxDistSq
        );
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    private static boolean isValidTarget(Player viewer, Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity == viewer) {
            return false;
        }
        if (living instanceof ArmorStand || !living.isAlive() || living.getHealth() <= 0.0F) {
            return false;
        }
        if (living.isSpectator() || living.isInvisibleTo(viewer)) {
            return false;
        }
        return true;
    }

    private static boolean isBossBarEntity(@Nullable LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof UchihaGuardianBossEntity
                || entity instanceof SageTrialBossEntity
                || entity instanceof ChuninChampionEntity;
    }

    private static int getActiveBossBarCount(Minecraft mc) {
        try {
            Object overlay = findBossOverlay(mc);
            if (overlay == null) {
                return 0;
            }
            var eventsField = overlay.getClass().getDeclaredField("events");
            eventsField.setAccessible(true);
            Object map = eventsField.get(overlay);
            if (map instanceof java.util.Map<?, ?> m) {
                return m.size();
            }
        } catch (ReflectiveOperationException ignored) {
            // Safe fallback if field name changes in a future mapping
        }
        return 0;
    }

    @Nullable
    private static Object findBossOverlay(Minecraft mc) throws ReflectiveOperationException {
        if (mc.gui == null) {
            return null;
        }
        Object[] candidates = mc.gui.hud != null ? new Object[]{mc.gui.hud, mc.gui} : new Object[]{mc.gui};
        for (Object holder : candidates) {
            try {
                var method = holder.getClass().getMethod("getBossOverlay");
                return method.invoke(holder);
            } catch (NoSuchMethodException ignored) {
                // try field lookup
            }
            for (var field : holder.getClass().getDeclaredFields()) {
                if (field.getType().getSimpleName().contains("BossHealthOverlay")
                        || field.getName().toLowerCase(java.util.Locale.ROOT).contains("boss")) {
                    field.setAccessible(true);
                    Object val = field.get(holder);
                    if (val != null) {
                        return val;
                    }
                }
            }
        }
        return null;
    }

    private static int applyAlpha(int rgb, int alphaByte) {
        return (alphaByte << 24) | (rgb & 0x00FFFFFF);
    }

    public static void clear() {
        lastTarget = null;
        lastName = "";
        lastHealth = 0.0F;
        lastMaxHealth = 20.0F;
        lastSeenMs = 0L;
    }
}
