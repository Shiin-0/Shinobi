package com.hamzazengin.shinobi.item.weapons;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.compat.ShinobiCompat;
import com.hamzazengin.shinobi.item.ShinobiItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zero-dupe lifecycle guard and vanilla 3-hit alternating combo handler for {@link TwinTantoItem}.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class TwinTantoLifecycleHandler {

    private static final class ComboState {
        long lastHitMs;
        int step;
    }

    private static final Map<UUID, ComboState> COMBO_STATES = new ConcurrentHashMap<>();

    private TwinTantoLifecycleHandler() {
    }

    /**
     * Enforces the strict invariant on a player's inventory:
     * - A {@code twin_tanto_offhand} may only exist in the offhand slot when the player's
     *   active mainhand slot holds a drawn {@code twin_tanto} with the exact same pair ID.
     * - Any stray offhand blade is removed immediately.
     * - Any drawn {@code twin_tanto} that is not part of the active pair is automatically sheathed.
     */
    public static void enforceInventoryInvariant(Player player) {
        if (player == null) {
            return;
        }
        Inventory inv = player.getInventory();
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();

        // Handle F-key swap gracefully: offhand twin blade moved into mainhand while main moved to offhand
        if (mainHand.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())
                && offHand.is(ShinobiItems.TWIN_TANTO.get())
                && TwinTantoItem.isDrawn(offHand)) {
            ItemStack mainCopy = offHand.copy();
            TwinTantoItem.markSheathed(mainCopy);
            player.setItemInHand(InteractionHand.MAIN_HAND, mainCopy);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                    SoundSource.PLAYERS, 0.65F, 1.35F);
            mainHand = player.getMainHandItem();
            offHand = player.getOffhandItem();
        }

        boolean validActivePair = TwinTantoItem.areLinkedPair(mainHand, offHand);
        String activePairId = validActivePair ? TwinTantoItem.getPairId(mainHand) : null;
        if (validActivePair) {
            TwinTantoItem.syncOffhandFromMain(mainHand, offHand);
        }

        // Sweep full inventory using pairId matching rather than brittle object reference identity
        int selectedSlot = inv.getSelectedSlot();
        int size = inv.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack slotStack = inv.getItem(i);
            if (slotStack.isEmpty()) {
                continue;
            }
            if (slotStack.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                boolean isActiveOffhandSlot = validActivePair && (i == 40 || slotStack == offHand);
                if (!isActiveOffhandSlot || !java.util.Objects.equals(activePairId, TwinTantoItem.getPairId(slotStack))) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            } else if (slotStack.is(ShinobiItems.TWIN_TANTO.get()) && TwinTantoItem.isDrawn(slotStack)) {
                boolean isActiveMainSlot = validActivePair && (i == selectedSlot || slotStack == mainHand);
                if (!isActiveMainSlot || !java.util.Objects.equals(activePairId, TwinTantoItem.getPairId(slotStack))) {
                    TwinTantoItem.markSheathed(slotStack);
                }
            }
        }
    }

    /**
     * Advances and returns the 3-step vanilla combo index (0 = main, 1 = offhand, 2 = cross-slash).
     */
    public static int nextComboStep(UUID playerId, long nowMs) {
        ComboState state = COMBO_STATES.computeIfAbsent(playerId, ignored -> new ComboState());
        if (nowMs - state.lastHitMs > TwinTantoItem.COMBO_WINDOW_MS) {
            state.step = 0;
        }
        int current = state.step;
        state.step = (current + 1) % 3;
        state.lastHitMs = nowMs;
        return current;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        enforceInventoryInvariant(player);
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        ItemEntity itemEntity = event.getEntity();
        ItemStack tossed = itemEntity.getItem();
        if (tossed.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
            // Cancel tossing the linked offhand blade, remove it, and sheathe its main blade
            event.setCanceled(true);
            itemEntity.discard();
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(ShinobiItems.TWIN_TANTO.get()) && TwinTantoItem.isDrawn(s)) {
                    TwinTantoItem.markSheathed(s);
                } else if (s.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            if (player.getOffhandItem().is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
            return;
        }
        if (tossed.is(ShinobiItems.TWIN_TANTO.get())) {
            TwinTantoItem.markSheathed(tossed);
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemEntity drop = it.next();
            ItemStack stack = drop.getItem();
            if (stack.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                it.remove();
            } else if (stack.is(ShinobiItems.TWIN_TANTO.get())) {
                TwinTantoItem.markSheathed(stack);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        COMBO_STATES.remove(player.getUUID());
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ShinobiItems.TWIN_TANTO_OFFHAND.get())) {
                inv.setItem(i, ItemStack.EMPTY);
            } else if (s.is(ShinobiItems.TWIN_TANTO.get()) && TwinTantoItem.isDrawn(s)) {
                TwinTantoItem.markSheathed(s);
            }
        }
    }

    public static void clearAll() {
        COMBO_STATES.clear();
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        // Let Better Combat drive native dual-wield combos when installed
        if (ShinobiCompat.isBetterCombatLoaded()) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (!TwinTantoItem.areLinkedPair(main, off)) {
            return;
        }

        int step = nextComboStep(player.getUUID(), System.currentTimeMillis());
        if (step == 1) {
            // Alternating offhand slash
            player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.7F, 1.5F);
        } else if (step == 2) {
            // Twin cross-slash finisher
            player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true);
            target.hurtServer(serverLevel, player.damageSources().playerAttack(player), TwinTantoItem.CROSS_SLASH_BONUS_DAMAGE);
            Vec3 pos = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z,
                    2, 0.3D, 0.15D, 0.3D, 0.0D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                    SoundSource.PLAYERS, 0.9F, 1.35F);
        }
    }
}
