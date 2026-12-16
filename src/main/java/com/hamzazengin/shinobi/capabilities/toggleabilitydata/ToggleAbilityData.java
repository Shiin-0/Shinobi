package com.hamzazengin.shinobi.capabilities.toggleabilitydata;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Tracks active toggleable abilities and server-side active tick durations,
 * firing a dirty listener whenever the underlying active-ability set mutates.
 */
public class ToggleAbilityData {

    private final TrackedAbilitySet activeAbilities;
    private final Map<Identifier, Integer> activeTicks = new HashMap<>();

    @Nullable
    private Runnable dirtyListener;
    private boolean suppressDirty;

    public ToggleAbilityData() {
        this.activeAbilities = new TrackedAbilitySet();
    }

    public ToggleAbilityData(int size) {
        this.activeAbilities = new TrackedAbilitySet(Math.max(0, size));
    }

    public void setDirtyListener(@Nullable Runnable dirtyListener) {
        this.dirtyListener = dirtyListener;
    }

    public void copyFrom(@Nullable ToggleAbilityData other) {
        boolean changed = !this.activeAbilities.isEmpty();
        this.suppressDirty = true;
        try {
            this.activeAbilities.clear();
            this.activeTicks.clear();
            if (other != null) {
                for (Identifier id : other.activeAbilities) {
                    if (id != null && this.activeAbilities.add(id)) {
                        changed = true;
                    }
                }
                this.activeTicks.putAll(other.activeTicks);
            }
        } finally {
            this.suppressDirty = false;
        }
        if (changed) {
            notifyDirty();
        }
    }

    public void replaceSyncedAbilities(@Nullable Collection<Identifier> synced) {
        this.suppressDirty = true;
        try {
            this.activeAbilities.clear();
            if (synced != null) {
                for (Identifier id : synced) {
                    if (id != null) {
                        this.activeAbilities.add(id);
                    }
                }
            }
            this.activeTicks.keySet().retainAll(this.activeAbilities);
        } finally {
            this.suppressDirty = false;
        }
    }

    public boolean addAbility(Identifier ability) {
        if (ability == null) {
            return false;
        }
        boolean added = this.activeAbilities.add(ability);
        if (added) {
            this.activeTicks.put(ability, 0);
        }
        return added;
    }

    public boolean addAbilityStarted(Player player, INinjaData ninjaData, Ability ability) {
        if (ability == null) {
            return false;
        }
        Identifier id = ability.getRegistryName();
        if (id == null) {
            return false;
        }
        boolean added = addAbility(id);
        if (added && player != null
                && ability.activationType() == Ability.ActivationType.TOGGLE
                && ability.logInChat()) {
            player.sendSystemMessage(Component.translatable("jutsu.toggle.enabled",
                    Component.translatable(ability.getTranslationKey())));
        }
        return added;
    }

    public int incrementAbilityTicks(Identifier ability) {
        if (ability == null || !this.activeAbilities.contains(ability)) {
            return 0;
        }
        int next = this.activeTicks.getOrDefault(ability, 0) + 1;
        this.activeTicks.put(ability, next);
        return next;
    }

    public int getActiveTicks(Identifier ability) {
        if (ability == null) {
            return 0;
        }
        return this.activeTicks.getOrDefault(ability, 0);
    }

    public boolean removeAbilityEnded(Player player, INinjaData ninjaData, Ability ability) {
        if (ability == null) {
            return false;
        }
        Identifier id = ability.getRegistryName();
        if (id == null) {
            return false;
        }
        int finalTicks = getActiveTicks(id);
        boolean removed = removeAbility(id);
        if (!removed) {
            return false;
        }
        if (ability instanceof Ability.HandleEnded endedHandler) {
            endedHandler.handleAbilityEnded(player, ninjaData, finalTicks);
        }
        if (player != null
                && ability.activationType() == Ability.ActivationType.TOGGLE
                && ability.logInChat()) {
            player.sendSystemMessage(Component.translatable("jutsu.toggle.disabled",
                    Component.translatable(ability.getTranslationKey())));
        }
        return true;
    }

    public boolean removeAbility(Identifier ability) {
        if (ability == null) {
            return false;
        }
        this.activeTicks.remove(ability);
        return this.activeAbilities.remove(ability);
    }

    public void clearActiveTicks() {
        this.activeTicks.clear();
    }

    public void clear() {
        this.activeTicks.clear();
        this.activeAbilities.clear();
    }

    public HashSet<Identifier> getAbilitiesHashSet() {
        return this.activeAbilities;
    }

    public List<Identifier> getAbilitiesSnapshot() {
        return this.activeAbilities.isEmpty() ? Collections.emptyList() : new ArrayList<>(this.activeAbilities);
    }

    public boolean hasToggleAbility(Identifier ability) {
        return ability != null && this.activeAbilities.contains(ability);
    }

    private void notifyDirty() {
        if (!this.suppressDirty && this.dirtyListener != null) {
            this.dirtyListener.run();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ToggleAbilityData other)) {
            return false;
        }
        return Objects.equals(this.activeAbilities, other.activeAbilities);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.activeAbilities);
    }

    private final class TrackedAbilitySet extends HashSet<Identifier> {

        TrackedAbilitySet() {
            super();
        }

        TrackedAbilitySet(int initialCapacity) {
            super(initialCapacity);
        }

        @Override
        public boolean add(Identifier element) {
            boolean modified = super.add(element);
            if (modified) {
                notifyDirty();
            }
            return modified;
        }

        @Override
        public boolean remove(Object o) {
            boolean modified = super.remove(o);
            if (modified) {
                activeTicks.remove(o);
                notifyDirty();
            }
            return modified;
        }

        @Override
        public void clear() {
            if (!isEmpty()) {
                super.clear();
                activeTicks.clear();
                notifyDirty();
            }
        }

        @Override
        public boolean addAll(Collection<? extends Identifier> c) {
            boolean modified = false;
            if (c != null) {
                for (Identifier id : c) {
                    if (super.add(id)) {
                        modified = true;
                    }
                }
            }
            if (modified) {
                notifyDirty();
            }
            return modified;
        }

        @Override
        public boolean removeAll(Collection<?> c) {
            boolean modified = super.removeAll(c);
            if (modified) {
                activeTicks.keySet().retainAll(this);
                notifyDirty();
            }
            return modified;
        }

        @Override
        public boolean retainAll(Collection<?> c) {
            boolean modified = super.retainAll(c);
            if (modified) {
                activeTicks.keySet().retainAll(this);
                notifyDirty();
            }
            return modified;
        }

        @Override
        public boolean removeIf(Predicate<? super Identifier> filter) {
            boolean modified = super.removeIf(filter);
            if (modified) {
                activeTicks.keySet().retainAll(this);
                notifyDirty();
            }
            return modified;
        }

        @Override
        public Iterator<Identifier> iterator() {
            Iterator<Identifier> delegate = super.iterator();
            return new Iterator<>() {
                @Nullable
                private Identifier lastReturned;

                @Override
                public boolean hasNext() {
                    return delegate.hasNext();
                }

                @Override
                public Identifier next() {
                    this.lastReturned = delegate.next();
                    return this.lastReturned;
                }

                @Override
                public void remove() {
                    delegate.remove();
                    if (this.lastReturned != null) {
                        activeTicks.remove(this.lastReturned);
                        this.lastReturned = null;
                    }
                    notifyDirty();
                }
            };
        }
    }
}
