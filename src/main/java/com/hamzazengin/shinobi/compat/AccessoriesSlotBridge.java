package com.hamzazengin.shinobi.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Zero-dependency, lazy-loaded soft bridge for the optional Accessories mod.
 * Resolves {@link MethodHandle} references once on first use when Accessories is present.
 * Disables itself permanently after logging a single warning on any unexpected API mismatch.
 */
final class AccessoriesSlotBridge {

    private static final Logger LOGGER = LoggerFactory.getLogger(AccessoriesSlotBridge.class);

    private static volatile boolean initialized = false;
    private static volatile boolean available = false;

    private static MethodHandle getCapabilityHandle;
    private static MethodHandle getAllEquippedHandle;
    private static MethodHandle stackFromEntryHandle;

    private AccessoriesSlotBridge() {
    }

    /**
     * Returns all non-empty {@link ItemStack}s currently equipped in Accessories slots for the given entity,
     * or an empty list if Accessories is absent, disabled, or encounters an API mismatch.
     */
    static List<ItemStack> getEquippedStacks(LivingEntity entity) {
        if (entity == null || !ShinobiCompat.isAccessoriesLoaded()) {
            return Collections.emptyList();
        }
        if (!ensureInitialized()) {
            return Collections.emptyList();
        }
        try {
            Object capability = getCapabilityHandle.invoke(entity);
            if (capability == null) {
                return Collections.emptyList();
            }
            Object equippedObj = getAllEquippedHandle.invoke(capability);
            if (!(equippedObj instanceof List<?> entries) || entries.isEmpty()) {
                return Collections.emptyList();
            }
            List<ItemStack> result = null;
            for (Object entry : entries) {
                if (entry == null) {
                    continue;
                }
                Object stackObj = stackFromEntryHandle.invoke(entry);
                if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                    if (result == null) {
                        result = new ArrayList<>();
                    }
                    result.add(stack);
                }
            }
            return result != null ? result : Collections.emptyList();
        } catch (Throwable t) {
            disableWithWarning("Failed to read equipped Accessories slots; falling back to vanilla-only equipment.", t);
            return Collections.emptyList();
        }
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return available;
        }
        synchronized (AccessoriesSlotBridge.class) {
            if (initialized) {
                return available;
            }
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> capabilityClass = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
                var getMethod = capabilityClass.getMethod("get", LivingEntity.class);
                getCapabilityHandle = lookup.unreflect(getMethod);

                var allEquippedMethod = capabilityClass.getMethod("getAllEquipped");
                getAllEquippedHandle = lookup.unreflect(allEquippedMethod);

                Class<?> slotEntryClass = Class.forName("io.wispforest.accessories.api.slot.SlotEntryReference");
                stackFromEntryHandle = lookup.unreflect(slotEntryClass.getMethod("stack"));

                available = true;
            } catch (Throwable t) {
                disableWithWarning("Accessories API signature unavailable or incompatible; disabling Accessories soft-bridge.", t);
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
