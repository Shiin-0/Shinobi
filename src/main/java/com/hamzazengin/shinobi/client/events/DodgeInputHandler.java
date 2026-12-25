package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.utility.DodgeHelper;
import com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.client.gui.ChakraAndStaminaGUI;
import com.hamzazengin.shinobi.config.NarutoConfig;
import com.hamzazengin.shinobi.network.c2s.ServerDodgePacket;
import com.hamzazengin.shinobi.network.c2s.ServerDoubleJumpPacket;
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
 * detects Space on walls for Ki Nobori Wall Jump, detects edge-triggered mid-air Space for
 * stamina Double Jump (with low-stamina HUD warning), and applies a brief FOV pulse on dodge.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class DodgeInputHandler {

    private static boolean wasLeftDown = false;
    private static boolean wasRightDown = false;
    private static boolean wasBackDown = false;
    private static boolean wasJumpDown = false;
    private static boolean releasedJumpInAir = false;
    private static boolean usedLocalDoubleJump = false;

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

        boolean onGround = player.onGround();
        boolean onWaterSurface = WaterWalkAbility.isStandingOnWaterSurface(player);
        boolean onWall = WaterWalkAbility.canWallWalk(player) && WaterWalkAbility.isActivelyClingingToWall(player.getUUID());
        if (onGround || onWaterSurface || onWall) {
            usedLocalDoubleJump = false;
            releasedJumpInAir = false;
        } else if (!jumpDown && wasJumpDown) {
            releasedJumpInAir = true;
        }

        long windowMs = NarutoConfig.dodgeDoubleTapWindowMs;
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

        if (jumpDown && !wasJumpDown && !onGround) {
            boolean wallJumpEligible = WaterWalkAbility.isEligibleForWallJump(
                    onGround,
                    onWaterSurface,
                    onWall,
                    onWall && WaterWalkAbility.isAboveSupportingSurface(player)
            );
            if (wallJumpEligible) {
                ClientPacketDistributor.sendToServer(new ServerWallJumpPacket());
                usedLocalDoubleJump = false;
                releasedJumpInAir = false;
            } else if (releasedJumpInAir) {
                tryTriggerDoubleJump(player, onGround, onWaterSurface, onWall);
            }
        }

        wasLeftDown = leftDown;
        wasRightDown = rightDown;
        wasBackDown = backDown;
        wasJumpDown = jumpDown;
    }

    private static void tryTriggerDoubleJump(Player player, boolean onGround, boolean onWaterSurface, boolean onWall) {
        boolean inFluid = player.isInWater() || player.isInLava();
        boolean creativeFlying = player.getAbilities().mayfly && player.getAbilities().flying;
        if (!DoubleJumpHelper.isEligibleIgnoringStamina(
                NarutoConfig.doubleJumpEnabled,
                onGround,
                onWaterSurface,
                onWall,
                creativeFlying,
                player.isSpectator(),
                player.isFallFlying(),
                inFluid,
                player.onClimbable(),
                player.isPassenger(),
                usedLocalDoubleJump)) {
            return;
        }

        INinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        float requiredStamina = player.isCreative() ? 0.0F : Math.max(0.0F, NarutoConfig.doubleJumpStaminaCost);
        if (!player.isCreative() && (data == null || data.getStamina() < requiredStamina)) {
            com.hamzazengin.shinobi.client.gui.ShinobiWarningHud.show(
                    net.minecraft.network.chat.Component.translatable(
                            "jutsu.fail.notenoughstamina",
                            net.minecraft.network.chat.Component.translatable("shinobi.ability.double_jump")
                    )
            );
            return;
        }

        usedLocalDoubleJump = true;
        ClientPacketDistributor.sendToServer(new ServerDoubleJumpPacket(player.zza, player.xxa));
    }

    private static void tryTriggerDodge(Player player, DodgeHelper.DodgeDirection direction) {
        if (player == null || player.isSpectator() || player.getAbilities().flying || player.isInWater()) {
            return;
        }
        boolean onSurface = player.onGround() || WaterWalkAbility.isStandingOnWaterSurface(player);
        if (!onSurface) {
            return;
        }
        if (NarutoConfig.dodgeFovPulseEnabled) {
            triggerFovPulse();
        }
        ClientPacketDistributor.sendToServer(new ServerDodgePacket(direction.ordinal()));
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (fovPulseTicks <= 0 || !NarutoConfig.dodgeFovPulseEnabled) {
            return;
        }
        float progress = (float) fovPulseTicks / (float) FOV_PULSE_TOTAL_TICKS;
        event.setFOV(event.getFOV() * (1.0F + NarutoConfig.dodgeFovPulseStrength * progress));
    }
}
