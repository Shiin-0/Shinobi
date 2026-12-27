package com.hamzazengin.shinobi.client.keybinds;

import com.mojang.blaze3d.platform.InputConstants;
import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.client.ClientPacketHelper;
import com.hamzazengin.shinobi.client.gui.JutsuWheelOverlay;
import com.hamzazengin.shinobi.client.gui.NinjaMenuScreen;
import com.hamzazengin.shinobi.client.gui.ShinobiGuideScreen;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityChannelPacket;
import com.hamzazengin.shinobi.network.c2s.ServerUpdateJutsuLoadoutPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Registers all 8 Shinobi client keybindings and routes key presses/releases
 * to ability activation, channeling, jutsu wheel selection, the ninja menu, and the mod guide screen.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID, value = Dist.CLIENT)
public class ShinobiKeyHandler {

    public static final KeyMapping.Category NARUTO_CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "keys"));

    private static final List<KeyBindingTickHeld> REGISTERED_KEYS = new ArrayList<>();
    private static boolean keyMappingsRegistered = false;

    public static KeyBindingTickHeld JUTSU_WHEEL_KEY;
    public static KeyBindingTickHeld USE_JUTSU_KEY;
    public static KeyBindingTickHeld CHAKRA_CHARGE_KEY;
    public static KeyBindingTickHeld WATER_WALK_KEY;
    public static KeyBindingTickHeld LEAP_KEY;
    public static KeyBindingTickHeld NINJA_MENU_KEY;
    public static KeyBindingTickHeld DOJUTSU_KEY;
    public static KeyBindingTickHeld GUIDE_KEY;

    @Nullable
    private static Identifier activeSlotChannelId;
    private static boolean chargingChakra;

    public static void resetState() {
        activeSlotChannelId = null;
        chargingChakra = false;
    }

    public static void registerKeyBinds() {
        if (!REGISTERED_KEYS.isEmpty()) {
            return;
        }
        JUTSU_WHEEL_KEY = registerKeyBind("key.shinobi.jutsu_wheel", InputConstants.KEY_V, ShinobiKeyHandler::onJutsuWheelKey);
        USE_JUTSU_KEY = registerKeyBind("key.shinobi.use_jutsu", InputConstants.KEY_R, ShinobiKeyHandler::onUseJutsuKey);
        CHAKRA_CHARGE_KEY = registerKeyBind("key.shinobi.chakra_charge", InputConstants.KEY_C, ShinobiKeyHandler::onChakraChargeKey);
        WATER_WALK_KEY = registerKeyBind("key.shinobi.water_walk", InputConstants.KEY_B, ShinobiKeyHandler::onWaterWalkKey);
        LEAP_KEY = registerKeyBind("key.shinobi.leap", InputConstants.KEY_X, ShinobiKeyHandler::onLeapKey);
        NINJA_MENU_KEY = registerKeyBind("key.shinobi.ninja_menu", InputConstants.KEY_J, ShinobiKeyHandler::onNinjaMenuKey);
        DOJUTSU_KEY = registerKeyBind("key.shinobi.dojutsu", InputConstants.KEY_G, ShinobiKeyHandler::onDojutsuKey);
        GUIDE_KEY = registerKeyBind("key.shinobi.guide", InputConstants.KEY_H, ShinobiKeyHandler::onGuideKey);
    }

    public static KeyBindingTickHeld registerKeyBind(String name, int keyCode, @Nullable Consumer<Boolean> clickConsumer) {
        KeyBindingTickHeld key = new KeyBindingTickHeld(name, keyCode, NARUTO_CATEGORY);
        key.setKeyConflictContext(net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME);
        key.registerClickConsumer(clickConsumer);
        REGISTERED_KEYS.add(key);
        return key;
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        if (keyMappingsRegistered) {
            return;
        }
        keyMappingsRegistered = true;
        registerKeyBinds();
        event.registerCategory(NARUTO_CATEGORY);
        for (KeyBindingTickHeld key : REGISTERED_KEYS) {
            event.register(key);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        for (KeyBindingTickHeld key : REGISTERED_KEYS) {
            key.update();
        }
    }

    private static boolean canDispatchWorldInput() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.level != null && mc.player != null && mc.gui != null && mc.gui.screen() == null;
    }

    private static void onJutsuWheelKey(boolean pressed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        if (pressed) {
            if (!canDispatchWorldInput()) {
                return;
            }
            NinjaData data = mc.player.getData(NinjaCapabilityHandler.NINJA_DATA);
            JutsuWheelOverlay.open(data.getSelectedJutsuSlot());
            if (mc.mouseHandler != null) {
                mc.mouseHandler.releaseMouse();
            }
        } else if (JutsuWheelOverlay.isOpen()) {
            int hovered = JutsuWheelOverlay.getHoveredSlot();
            JutsuWheelOverlay.close();
            if (mc.player != null && hovered >= 0) {
                ClientPacketHelper.sendToServer(ServerUpdateJutsuLoadoutPacket.selectSlot(hovered));
            }
            if (mc.gui != null && mc.gui.screen() == null && mc.mouseHandler != null) {
                mc.mouseHandler.grabMouse();
            }
        }
    }

    private static void onUseJutsuKey(boolean pressed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        if (pressed) {
            if (!canDispatchWorldInput()) {
                return;
            }
            NinjaData data = mc.player.getData(NinjaCapabilityHandler.NINJA_DATA);
            Identifier selectedId = data.getSelectedJutsuId();
            if (selectedId == null) {
                return;
            }
            Ability ability = ShinobiAbilities.getAbility(selectedId);
            if (ability == null) {
                return;
            }
            if (ability.activationType() == Ability.ActivationType.CHANNELED) {
                activeSlotChannelId = selectedId;
                ShinobiAbilities.handleCharging(selectedId, ServerAbilityChannelPacket.ChannelStatus.START);
            } else {
                ShinobiAbilities.triggerAbility(selectedId);
            }
        } else if (activeSlotChannelId != null) {
            Identifier id = activeSlotChannelId;
            activeSlotChannelId = null;
            if (mc.player != null) {
                Ability ability = ShinobiAbilities.getAbility(id);
                int heldTicks = USE_JUTSU_KEY != null ? USE_JUTSU_KEY.consumeReleaseDuration() : 0;
                ServerAbilityChannelPacket.ChannelStatus status = ServerAbilityChannelPacket.ChannelStatus.STOP;
                if (ability instanceof Ability.Channeled channeled && heldTicks < channeled.getMinChannelTicks()) {
                    status = ServerAbilityChannelPacket.ChannelStatus.MIN_ACTIVATE;
                }
                ShinobiAbilities.handleCharging(id, status);
            }
        }
    }

    private static void onChakraChargeKey(boolean pressed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        Identifier id = ShinobiAbilities.CHAKRA_CHARGE.getId();
        if (pressed) {
            if (!canDispatchWorldInput()) {
                return;
            }
            chargingChakra = true;
            ShinobiAbilities.handleCharging(id, ServerAbilityChannelPacket.ChannelStatus.START);
        } else if (chargingChakra) {
            chargingChakra = false;
            if (mc.player != null) {
                ShinobiAbilities.handleCharging(id, ServerAbilityChannelPacket.ChannelStatus.STOP);
            }
        }
    }

    private static void onWaterWalkKey(boolean pressed) {
        if (!pressed || !canDispatchWorldInput()) {
            return;
        }
        ShinobiAbilities.triggerAbility(ShinobiAbilities.WATER_WALK.getId());
    }

    private static void onLeapKey(boolean pressed) {
        if (!pressed || !canDispatchWorldInput()) {
            return;
        }
        Identifier id = ShinobiAbilities.LEAP.getId();
        Ability leap = ShinobiAbilities.getAbility(id);
        if (leap != null && leap.activationType() == Ability.ActivationType.CHANNELED) {
            ShinobiAbilities.handleCharging(id, ServerAbilityChannelPacket.ChannelStatus.START);
        } else {
            ShinobiAbilities.triggerAbility(id);
        }
    }

    private static void onNinjaMenuKey(boolean pressed) {
        if (!pressed || !canDispatchWorldInput()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(new NinjaMenuScreen());
        }
    }

    private static void onDojutsuKey(boolean pressed) {
        if (!pressed || !canDispatchWorldInput()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc != null ? mc.player : null;
        if (player == null) {
            return;
        }
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        Identifier targetDojutsu = ShinobiAbilities.resolveNextDojutsuForCycle(data);
        if (targetDojutsu != null) {
            ShinobiAbilities.triggerAbility(targetDojutsu);
        }
    }

    private static void onGuideKey(boolean pressed) {
        if (!pressed || !canDispatchWorldInput()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(new ShinobiGuideScreen());
        }
    }
}
