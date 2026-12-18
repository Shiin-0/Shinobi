package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.utility.DodgeHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.network.c2s.ServerDodgePacket;
import com.hamzazengin.shinobi.network.c2s.ServerWallJumpPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Detects double-tap on Left (A), Right (D), and Back (S) movement keys to trigger stamina dodge,
 * detects Space on walls for Ki Nobori Wall Jump, and applies a brief FOV pulse for tactile feedback.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class DodgeInputHandler {

    private static boolean wasLeftDown = false;
    private static boolean wasRightDown = false;
    private static boolean wasBackDown = false;
    private static boolean wasJumpDown = false;

    private static long lastLeftTapMs = 0L;
    private static long lastRightTapMs = 0L;
    private static long lastBackTapMs = 0L;

    private static int fovPulseTicks = 0;
    private static final int FOV_PULSE_TOTAL_TICKS = 6;

    public static void triggerFovPulse() {
        fovPulseTicks = FOV_PULSE_TOTAL_TICKS;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (fovPulseTicks > 0) {
            fovPulseTicks--;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options == null || mc.gui == null
                || mc.gui.screen() != null || mc.isPaused()) {
            wasLeftDown = false;
            wasRightDown = false;
            wasBackDown = false;
            wasJumpDown = false;
            return;
        }

        Player player = mc.player;
        boolean leftDown = mc.options.keyLeft.isDown();
        boolean rightDown = mc.options.keyRight.isDown();
        boolean backDown = mc.options.keyDown.isDown();
        boolean jumpDown = mc.options.keyJump.isDown();

        long windowMs = com.hamzazengin.shinobi.config.NarutoConfig.dodgeDoubleTapWindowMs;
        long now = System.currentTimeMillis();

        if (leftDown && !wasLeftDown) {
            if (now - lastLeftTapMs <= windowMs) {
                tryTriggerDodge(player, DodgeHelper.DodgeDirection.LEFT);
                lastLeftTapMs = 0L;
            } else {
                lastLeftTapMs = now;
            }
        }
        if (rightDown && !wasRightDown) {
            if (now - lastRightTapMs <= windowMs) {
                tryTriggerDodge(player, DodgeHelper.DodgeDirection.RIGHT);
                lastRightTapMs = 0L;
            } else {
                lastRightTapMs = now;
            }
        }
        if (backDown && !wasBackDown) {
            if (now - lastBackTapMs <= windowMs) {
                tryTriggerDodge(player, DodgeHelper.DodgeDirection.BACK);
                lastBackTapMs = 0L;
            } else {
                lastBackTapMs = now;
            }
        }
        if (jumpDown && !wasJumpDown && !player.onGround() && WaterWalkAbility.canWallWalk(player)) {
            ClientPacketDistributor.sendToServer(new ServerWallJumpPacket());
        }

        wasLeftDown = leftDown;
        wasRightDown = rightDown;
        wasBackDown = backDown;
        wasJumpDown = jumpDown;
    }

    private static void tryTriggerDodge(Player player, DodgeHelper.DodgeDirection direction) {
        if (player == null || player.isSpectator() || player.getAbilities().flying || player.isInWater()) {
            return;
        }
        boolean onSurface = player.onGround() || WaterWalkAbility.isStandingOnWaterSurface(player);
        if (!onSurface) {
            return;
        }
        if (com.hamzazengin.shinobi.config.NarutoConfig.dodgeFovPulseEnabled) {
            triggerFovPulse();
        }
        ClientPacketDistributor.sendToServer(new ServerDodgePacket(direction.ordinal()));
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (fovPulseTicks <= 0 || !com.hamzazengin.shinobi.config.NarutoConfig.dodgeFovPulseEnabled) {
            return;
        }
        float progress = (float) fovPulseTicks / (float) FOV_PULSE_TOTAL_TICKS;
        event.setFOV(event.getFOV() * (1.0F + com.hamzazengin.shinobi.config.NarutoConfig.dodgeFovPulseStrength * progress));
    }
}
