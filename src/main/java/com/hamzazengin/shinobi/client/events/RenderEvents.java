package com.hamzazengin.shinobi.client.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.client.ClientPacketHelper;
import com.hamzazengin.shinobi.item.interfaces.IShouldHideNameplate;
import com.hamzazengin.shinobi.network.c2s.ServerTriggerHandJutsuPacket;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Client-side rendering and interaction event hooks:
 * <ul>
 *     <li>Hides overhead nameplates when wearing headgear implementing {@link IShouldHideNameplate}.</li>
 *     <li>Triggers active hand jutsus on left-click in air or against blocks without breaking blocks.</li>
 * </ul>
 */
@EventBusSubscriber(value = Dist.CLIENT, modid = ShinobiMod.MOD_ID)
public class RenderEvents {

    @SubscribeEvent
    public static void playerRenderEvent(RenderPlayerEvent.Pre<?> event) {
        // Reserved player pre-render hook for future pose/layer integration.
    }

    @SubscribeEvent
    public static void renderNameplateEvent(RenderNameTagEvent.CanRender event) {
        if (event == null) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof LivingEntity living) {
            ItemStack headStack = living.getItemBySlot(EquipmentSlot.HEAD);
            if (!headStack.isEmpty()
                    && headStack.getItem() instanceof IShouldHideNameplate hideNameplate
                    && hideNameplate.shouldHideNameplate(living)) {
                event.setCanRender(TriState.FALSE);
            }
        }
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (event == null) {
            return;
        }
        Player player = event.getEntity();
        if (hasActiveHandJutsu(player)) {
            ClientPacketHelper.sendToServer(new ServerTriggerHandJutsuPacket(-1));
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event == null) {
            return;
        }
        Player player = event.getEntity();
        if (hasActiveHandJutsu(player)) {
            if (event.getLevel().isClientSide()
                    && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
                ClientPacketHelper.sendToServer(new ServerTriggerHandJutsuPacket(-1));
            }
            event.setCanceled(true);
        }
    }

    private static boolean hasActiveHandJutsu(Player player) {
        if (player == null) {
            return false;
        }
        INinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (ninjaData == null) {
            return false;
        }
        String activeHand = ninjaData.getActiveHandJutsu();
        return ninjaData.getActiveHandJutsuTicks() > 0 && activeHand != null && !activeHand.isEmpty();
    }
}
