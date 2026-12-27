package com.hamzazengin.shinobi.capabilities.data;

import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * {@link HashMap} specialization for jutsu mastery points that invokes a mutation callback
 * whenever an entry actually changes, enabling accurate dirty-mask tracking without
 * spurious sync packets.
 */
public final class TrackedMasteryMap extends HashMap<Identifier, Integer> {

    private final Runnable onMutation;

    public TrackedMasteryMap(Runnable onMutation) {
        this.onMutation = Objects.requireNonNull(onMutation, "onMutation");
    }

    /**
     * Replaces all entries without triggering {@link #onMutation} (used when applying
     * authoritative server sync payloads on the client).
     */
    public void replaceSilently(@Nullable Map<Identifier, Integer> source) {
        super.clear();
        if (source != null) {
            for (Map.Entry<Identifier, Integer> entry : source.entrySet()) {
                if (entry != null && entry.getKey() != null && entry.getValue() != null) {
                    super.put(entry.getKey(), entry.getValue());
                }
            }
        }
    }

    @Override
    public Integer put(Identifier key, Integer value) {
        boolean existed = containsKey(key);
        Integer previous = super.put(key, value);
        if (!existed || !Objects.equals(previous, value)) {
            this.onMutation.run();
        }
        return previous;
    }

    @Override
    public void putAll(Map<? extends Identifier, ? extends Integer> m) {
        if (m == null || m.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (Map.Entry<? extends Identifier, ? extends Integer> entry : m.entrySet()) {
            boolean existed = containsKey(entry.getKey());
            Integer prev = super.put(entry.getKey(), entry.getValue());
            if (!existed || !Objects.equals(prev, entry.getValue())) {
                changed = true;
            }
        }
        if (changed) {
            this.onMutation.run();
        }
    }

    @Override
    public Integer remove(Object key) {
        if (!containsKey(key)) {
            return null;
        }
        Integer removed = super.remove(key);
        this.onMutation.run();
        return removed;
    }

    @Override
    public boolean remove(Object key, Object value) {
        boolean removed = super.remove(key, value);
        if (removed) {
            this.onMutation.run();
        }
        return removed;
    }

    @Override
    public void clear() {
        if (!isEmpty()) {
            super.clear();
            this.onMutation.run();
        }
    }

    @Override
    public Integer replace(Identifier key, Integer value) {
        if (!containsKey(key)) {
            return null;
        }
        Integer prev = super.replace(key, value);
        if (!Objects.equals(prev, value)) {
            this.onMutation.run();
        }
        return prev;
    }

    @Override
    public boolean replace(Identifier key, Integer oldValue, Integer newValue) {
        boolean replaced = super.replace(key, oldValue, newValue);
        if (replaced && !Objects.equals(oldValue, newValue)) {
            this.onMutation.run();
        }
        return replaced;
    }

    @Override
    public Integer computeIfAbsent(Identifier key, Function<? super Identifier, ? extends Integer> mappingFunction) {
        boolean existed = containsKey(key);
        Integer result = super.computeIfAbsent(key, mappingFunction);
        if (!existed && containsKey(key)) {
            this.onMutation.run();
        }
        return result;
    }

    @Override
    public Integer computeIfPresent(Identifier key,
                                    BiFunction<? super Identifier, ? super Integer, ? extends Integer> remappingFunction) {
        boolean existed = containsKey(key);
        Integer before = get(key);
        Integer result = super.computeIfPresent(key, remappingFunction);
        if (existed && (!containsKey(key) || !Objects.equals(before, result))) {
            this.onMutation.run();
        }
        return result;
    }

    @Override
    public Integer compute(Identifier key,
                           BiFunction<? super Identifier, ? super Integer, ? extends Integer> remappingFunction) {
        boolean existed = containsKey(key);
        Integer before = get(key);
        Integer result = super.compute(key, remappingFunction);
        boolean existsAfter = containsKey(key);
        if (existed != existsAfter || (existsAfter && !Objects.equals(before, result))) {
            this.onMutation.run();
        }
        return result;
    }

    @Override
    public Integer merge(Identifier key, Integer value,
                         BiFunction<? super Integer, ? super Integer, ? extends Integer> remappingFunction) {
        boolean existed = containsKey(key);
        Integer before = get(key);
        Integer result = super.merge(key, value, remappingFunction);
        boolean existsAfter = containsKey(key);
        if (existed != existsAfter || (existsAfter && !Objects.equals(before, result))) {
            this.onMutation.run();
        }
        return result;
    }
}
