package com.hamzazengin.shinobi.client.gui;

import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.client.squad.ClientSquadState;
import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.hamzazengin.shinobi.config.NarutoConfig;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ChakraWolfEntity;
import com.hamzazengin.shinobi.entity.mob.ChuninChampionEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.SageTrialBossEntity;
import com.hamzazengin.shinobi.entity.mob.UchihaGuardianBossEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.squad.SquadMemberView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Built-in lightweight target info HUD (Jade/WTHIT fallback).
 * Strictly respects privacy: non-squad players only display name, health, and publicly synced eye/aura state.
 */
public final class ShinobiTargetHudOverlay {

    private static final int BOX_WIDTH = 138;
    private static final int BOX_HEIGHT = 34;
    private static final int TOP_Y = 8;

    private ShinobiTargetHudOverlay() {
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (!ShinobiCompat.shouldShowBuiltInTargetHud(
                NarutoConfig.showTargetInfoHud,
                NarutoConfig.hideTargetHudIfExternalLoaded,
                ShinobiCompat.hasExternalTargetHud())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            return;
        }
        Entity picked = mc.crosshairPickEntity;
        if (!(picked instanceof LivingEntity target) || target == mc.player || !target.isAlive()) {
            return;
        }
        double maxDist = NarutoConfig.targetInfoMaxDistance;
        if (mc.player.distanceToSqr(target) > maxDist * maxDist) {
            return;
        }

        boolean isSquadMate = false;
        boolean isHostile = false;
        String archetypeLabel = null;
        Integer squadChakraPercent = null;
        String publicAuraTag = null;

        if (target instanceof Player otherPlayer) {
            SquadMemberView squadView = ClientSquadState.findMember(otherPlayer.getUUID());
            if (squadView != null) {
                isSquadMate = true;
                squadChakraPercent = squadView.chakraPercent();
            } else {
                archetypeLabel = I18n.get("shinobi.target.player");
            }
            NinjaData pub = otherPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
            publicAuraTag = resolvePublicAuraTag(pub);
        } else {
            archetypeLabel = resolveShinobiMobLabel(target);
            if (archetypeLabel == null) {
                return;
            }
            isHostile = target instanceof RogueNinjaEntity
                    || target instanceof AkatsukiNinjaEntity
                    || target instanceof ChuninChampionEntity
                    || target instanceof UchihaGuardianBossEntity
                    || target instanceof SageTrialBossEntity;
        }

        Font font = mc.font;
        String title = target.getName().getString();
        String subtitle = ShinobiTargetInfoFormatter.formatSubtitle(archetypeLabel, isSquadMate, squadChakraPercent, publicAuraTag);
        int hpPercent = ShinobiTargetInfoFormatter.computeHealthPercent(target.getHealth(), target.getMaxHealth());
        int barColor = ShinobiTargetInfoFormatter.resolveBarColor(isSquadMate, isHostile);

        int screenW = mc.getWindow().getGuiScaledWidth();
        int boxW = Math.max(BOX_WIDTH, Math.min(200, Math.max(font.width(title), font.width(subtitle)) + 16));
        int x = (screenW - boxW) / 2;
        int y = TOP_Y;

        guiGraphics.fill(x, y, x + boxW, y + BOX_HEIGHT, 0xCC0D1320);
        guiGraphics.outline(x, y, boxW, BOX_HEIGHT, isSquadMate ? 0xFF22C55E : (isHostile ? 0xFFEF4444 : 0xFF334155));

        guiGraphics.text(font, title, x + 6, y + 4, 0xFFF8FAFC, false);
        if (!subtitle.isEmpty()) {
            guiGraphics.text(font, subtitle, x + 6, y + 14, isSquadMate ? 0xFF86EFAC : 0xFFCBD5E1, false);
        }

        int barX = x + 6;
        int barY = y + 25;
        int barW = boxW - 12;
        int barH = 5;
        guiGraphics.fill(barX, barY, barX + barW, barY + barH, 0xFF1E293B);
        int fillW = Math.round(barW * (hpPercent / 100.0F));
        if (fillW > 0) {
            guiGraphics.fill(barX, barY, barX + fillW, barY + barH, barColor);
        }
    }

    @Nullable
    private static String resolvePublicAuraTag(@Nullable NinjaData pub) {
        if (pub == null) {
            return null;
        }
        if (pub.getSyncedSageStageByte() > 1) {
            return I18n.get("shinobi.target.aura.sage");
        }
        if (pub.getSyncedSharinganStageOrdinal() > 0) {
            return I18n.get("shinobi.target.aura.sharingan");
        }
        return null;
    }

    @Nullable
    private static String resolveShinobiMobLabel(LivingEntity entity) {
        if (entity instanceof AkatsukiNinjaEntity) return I18n.get("shinobi.target.akatsuki");
        if (entity instanceof UchihaGuardianBossEntity) return I18n.get("shinobi.target.boss");
        if (entity instanceof SageTrialBossEntity) return I18n.get("shinobi.target.boss");
        if (entity instanceof ChuninChampionEntity) return I18n.get("shinobi.target.champion");
        if (entity instanceof RogueNinjaEntity) return I18n.get("shinobi.target.rogue");
        if (entity instanceof VillageNinjaEntity) return I18n.get("shinobi.target.village");
        if (entity instanceof ChakraWolfEntity) return I18n.get("shinobi.target.summon");
        return null;
    }
}
