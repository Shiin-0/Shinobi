package com.hamzazengin.shinobi.network;

import com.hamzazengin.shinobi.network.s2c.ClientWarningPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated-server-safe helper that routes short gameplay warnings to {@code ShinobiWarningHud}
 * via {@link ClientWarningPacket} with per-player, per-key 3s spam protection.
 * Never references any client-only class or {@code ClientConfigSection}.
 */
public final class ShinobiWarningSender {

    private ShinobiWarningSender() {
    }

    public static void send(@Nullable Player player, Component message) {
        send(player, message, resolveWarningColor(message), NotificationCategory.ROUTINE_ACTION_BAR);
    }

    public static void send(@Nullable Player player, Component message, int colorArgb) {
        send(player, message, colorArgb, NotificationCategory.ROUTINE_ACTION_BAR);
    }

    public static void sendRoutine(@Nullable Player player, Component message) {
        send(player, message, resolveWarningColor(message), NotificationCategory.ROUTINE_ACTION_BAR);
    }

    public static void sendAmbient(@Nullable Player player, Component message) {
        send(player, message, ClientWarningPacket.DEFAULT_WARNING_COLOR, NotificationCategory.AMBIENT_HINT);
    }

    public static void sendCritical(@Nullable Player player, Component message) {
        send(player, message, ClientWarningPacket.DEFAULT_WARNING_COLOR, NotificationCategory.CRITICAL);
    }

    public static void send(@Nullable Player player, Component message, int colorArgb, NotificationCategory category) {
        if (!(player instanceof ServerPlayer serverPlayer) || message == null) {
            return;
        }
        String throttleKey = message.getContents() instanceof TranslatableContents tc
                ? tc.getKey()
                : message.getString();
        if (!NotificationThrottle.shouldAllow(serverPlayer.getUUID(), throttleKey, category, System.currentTimeMillis())) {
            return;
        }
        if (message.getContents() instanceof TranslatableContents tc) {
            Object[] rawArgs = tc.getArgs();
            List<String> args = new ArrayList<>(rawArgs.length);
            List<Boolean> isTrans = new ArrayList<>(rawArgs.length);
            for (Object a : rawArgs) {
                if (a instanceof Component comp && comp.getContents() instanceof TranslatableContents argTc) {
                    args.add(argTc.getKey());
                    isTrans.add(Boolean.TRUE);
                } else if (a != null) {
                    args.add(a instanceof Component comp ? comp.getString() : String.valueOf(a));
                    isTrans.add(Boolean.FALSE);
                } else {
                    args.add("");
                    isTrans.add(Boolean.FALSE);
                }
            }
            PacketHandler.sendToPlayer(new ClientWarningPacket(tc.getKey(), args, isTrans, colorArgb, category), serverPlayer);
        } else {
            PacketHandler.sendToPlayer(new ClientWarningPacket(message.getString(), List.of(), List.of(), colorArgb, category), serverPlayer);
        }
    }

    public static void sendKey(@Nullable Player player, String translationKey, @Nullable String argTranslationKey, int colorArgb) {
        if (!(player instanceof ServerPlayer serverPlayer) || translationKey == null || translationKey.isEmpty()) {
            return;
        }
        if (!NotificationThrottle.shouldAllow(serverPlayer.getUUID(), translationKey,
                NotificationCategory.ROUTINE_ACTION_BAR, System.currentTimeMillis())) {
            return;
        }
        if (argTranslationKey != null && !argTranslationKey.isEmpty()) {
            PacketHandler.sendToPlayer(
                    new ClientWarningPacket(translationKey, List.of(argTranslationKey), List.of(Boolean.TRUE),
                            colorArgb, NotificationCategory.ROUTINE_ACTION_BAR),
                    serverPlayer
            );
        } else {
            PacketHandler.sendToPlayer(
                    new ClientWarningPacket(translationKey, List.of(), List.of(),
                            colorArgb, NotificationCategory.ROUTINE_ACTION_BAR),
                    serverPlayer
            );
        }
    }

    private static int resolveWarningColor(@Nullable Component message) {
        if (message != null && message.getContents() instanceof TranslatableContents tc) {
            String key = tc.getKey();
            if (key.contains("notenoughstamina") || key.contains("notenoughchakra") || key.contains("cooldown")) {
                return ClientWarningPacket.RESOURCE_WARNING_COLOR;
            }
        }
        return ClientWarningPacket.DEFAULT_WARNING_COLOR;
    }
}
