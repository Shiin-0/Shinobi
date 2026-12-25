package com.hamzazengin.shinobi.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Zero-dependency, lazy-loaded soft bridge for the optional Curios API mod.
 * Resolves {@link MethodHandle} references once on first use when Curios is present.
 * Disables itself permanently after logging a single warning on any unexpected API mismatch.
 */
final class CuriosSlotBridge {

    private static final Logger LOGGER = LoggerFactory.getLogger(CuriosSlotBridge.class);

    private static volatile boolean initialized = false;
    private static volatile boolean available = false;

    private static MethodHandle getCuriosInventoryHandle;
    private static MethodHandle getEquippedCuriosHandle;
    private static MethodHandle getSlotsHandle;
    private static MethodHandle getStackInSlotHandle;

    private CuriosSlotBridge() {
    }

    /**
     * Returns all non-empty {@link ItemStack}s currently equipped in Curios slots for the given entity,
     * or an empty list if Curios is absent, disabled, or encounters an API mismatch.
     */
    static List<ItemStack> getEquippedStacks(LivingEntity entity) {
        if (entity == null || !ShinobiCompat.isCuriosLoaded()) {
            return Collections.emptyList();
        }
        if (!ensureInitialized()) {
            return Collections.emptyList();
        }
        try {
            Object optInventory = getCuriosInventoryHandle.invoke(entity);
            if (!(optInventory instanceof Optional<?> opt) || opt.isEmpty()) {
                return Collections.emptyList();
            }
            Object curiosInventory = opt.get();
            Object itemHandler = getEquippedCuriosHandle.invoke(curiosInventory);
            if (itemHandler == null) {
                return Collections.emptyList();
            }
            int slots = (int) getSlotsHandle.invoke(itemHandler);
            if (slots <= 0) {
                return Collections.emptyList();
            }
            List<ItemStack> result = null;
            for (int i = 0; i < slots; i++) {
                Object stackObj = getStackInSlotHandle.invoke(itemHandler, i);
                if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                    if (result == null) {
                        result = new ArrayList<>();
                    }
                    result.add(stack);
                }
            }
            return result != null ? result : Collections.emptyList();
        } catch (Throwable t) {
            disableWithWarning("Failed to read equipped Curios slots; falling back to vanilla-only equipment.", t);
            return Collections.emptyList();
        }
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return available;
        }
        synchronized (CuriosSlotBridge.class) {
            if (initialized) {
                return available;
            }
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> curiosApiClass = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Class<?> iCuriosItemHandlerClass = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");

                getCuriosInventoryHandle = lookup.findStatic(
                        curiosApiClass, "getCuriosInventory",
                        MethodType.methodType(Optional.class, LivingEntity.class));

                var getEquippedMethod = iCuriosItemHandlerClass.getMethod("getEquippedCurios");
                getEquippedCuriosHandle = lookup.unreflect(getEquippedMethod);

                Class<?> handlerReturnType = getEquippedMethod.getReturnType();
                getSlotsHandle = lookup.unreflect(handlerReturnType.getMethod("getSlots"));
                getStackInSlotHandle = lookup.unreflect(handlerReturnType.getMethod("getStackInSlot", int.class));

                available = true;
            } catch (Throwable t) {
                disableWithWarning("Curios API signature unavailable or incompatible; disabling Curios soft-bridge.", t);
            } finally {
                initialized = true;
            }
            return available;
        }
    }

    private static void disableWithWarning(String message, Throwable cause) {
        if (!available && initialized) {
            return;
        }
        available = false;
        initialized = true;
        LOGGER.warn("{} ({})", message, cause.toString());
    }
}
