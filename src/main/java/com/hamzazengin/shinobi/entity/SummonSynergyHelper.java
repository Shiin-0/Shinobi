package com.hamzazengin.shinobi.entity;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized, leak-safe server state and pure calculation helper for the 4 summoning contract synergies:
 * <ul>
 *     <li><b>Toad ({@link MarkType#TOAD_OIL}):</b> 120t oil coating; consumed by owner's fire attacks for
 *         +25% bonus damage (capped at +8.0F) and 60t ignition.</li>
 *     <li><b>Snake ({@link MarkType#SNAKE_VENOM}):</b> 100t venom vulnerability; owner's melee/weapon hits deal ×1.18.</li>
 *     <li><b>Slug (Chakra Link):</b> restores +8.0F chakra to owner (+5.0F to nearby squad allies) and grants
 *         80t of ×1.25 passive chakra regen.</li>
 *     <li><b>Ninken ({@link MarkType#NINKEN_MARK}):</b> 120t prey mark + Glowing; owner's attacks deal ×1.15.</li>
 * </ul>
 */
public final class SummonSynergyHelper {

    public static final int TOAD_OIL_DURATION_TICKS = 120;
    public static final float TOAD_OIL_FIRE_BONUS_RATIO = 0.25F;
    public static final float TOAD_OIL_MAX_BONUS_DAMAGE = 8.0F;
    public static final int TOAD_OIL_IGNITE_TICKS = 60;

    public static final int SNAKE_VENOM_DURATION_TICKS = 100;
    public static final float SNAKE_VENOM_MELEE_MULTIPLIER = 1.18F;

    public static final int NINKEN_MARK_DURATION_TICKS = 120;
    public static final float NINKEN_MARK_DAMAGE_MULTIPLIER = 1.15F;
    public static final int NINKEN_MARK_GLOW_TICKS = 120;

    public static final float SLUG_OWNER_CHAKRA_RESTORE = 8.0F;
    public static final float SLUG_ALLY_CHAKRA_RESTORE = 5.0F;
    public static final int SLUG_LINK_DURATION_TICKS = 80;
    public static final float SLUG_LINK_REGEN_MULTIPLIER = 1.25F;

    public enum MarkType {
        TOAD_OIL,
        SNAKE_VENOM,
        NINKEN_MARK
    }

    private record MarkKey(UUID targetId, MarkType type) {
    }

    private record MarkEntry(UUID ownerId, long expiresAtTick) {
    }

    private static final Map<MarkKey, MarkEntry> ACTIVE_MARKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SLUG_CHAKRA_LINKS = new ConcurrentHashMap<>();

    private SummonSynergyHelper() {
    }

    public static void applyMark(@Nullable UUID targetId,
                                 @Nullable MarkType type,
                                 @Nullable UUID ownerId,
                                 long gameTick,
                                 int durationTicks) {
        if (targetId == null || type == null || ownerId == null || durationTicks <= 0) {
            return;
        }
        pruneIfLarge(gameTick);
        // Refresh duration without stacking multipliers.
        ACTIVE_MARKS.put(new MarkKey(targetId, type), new MarkEntry(ownerId, gameTick + durationTicks));
    }

    public static boolean hasActiveMark(@Nullable UUID targetId,
                                        @Nullable MarkType type,
                                        @Nullable UUID attackerOwnerId,
                                        long gameTick) {
        if (targetId == null || type == null || attackerOwnerId == null) {
            return false;
        }
        MarkKey key = new MarkKey(targetId, type);
        MarkEntry entry = ACTIVE_MARKS.get(key);
        if (entry == null) {
            return false;
        }
        if (gameTick >= entry.expiresAtTick()) {
            ACTIVE_MARKS.remove(key, entry);
            return false;
        }
        return attackerOwnerId.equals(entry.ownerId());
    }

    /**
     * Atomically checks and consumes {@link MarkType#TOAD_OIL} for the given owner,
     * returning the bonus fire damage (+25%, capped at {@value #TOAD_OIL_MAX_BONUS_DAMAGE}).
     */
    public static float consumeToadOilBonus(@Nullable UUID targetId,
                                            @Nullable UUID attackerOwnerId,
                                            float baseDamage,
                                            long gameTick) {
        if (targetId == null || attackerOwnerId == null || baseDamage <= 0.0F) {
            return 0.0F;
        }
        MarkKey key = new MarkKey(targetId, MarkType.TOAD_OIL);
        MarkEntry entry = ACTIVE_MARKS.get(key);
        if (entry == null) {
            return 0.0F;
        }
        if (gameTick >= entry.expiresAtTick()) {
            ACTIVE_MARKS.remove(key, entry);
            return 0.0F;
        }
        if (!attackerOwnerId.equals(entry.ownerId())) {
            return 0.0F;
        }
        if (ACTIVE_MARKS.remove(key, entry)) {
            return computeToadOilBonus(baseDamage);
        }
        return 0.0F;
    }

    public static float computeToadOilBonus(float baseDamage) {
        if (baseDamage <= 0.0F) {
            return 0.0F;
        }
        return Math.min(TOAD_OIL_MAX_BONUS_DAMAGE, baseDamage * TOAD_OIL_FIRE_BONUS_RATIO);
    }

    public static float computeSnakeVenomDamage(float baseDamage, boolean active) {
        if (baseDamage <= 0.0F) {
            return 0.0F;
        }
        return active ? baseDamage * SNAKE_VENOM_MELEE_MULTIPLIER : baseDamage;
    }

    public static float computeNinkenMarkDamage(float baseDamage, boolean active) {
        if (baseDamage <= 0.0F) {
            return 0.0F;
        }
        return active ? baseDamage * NINKEN_MARK_DAMAGE_MULTIPLIER : baseDamage;
    }

    public static void applySlugChakraLink(@Nullable UUID playerId, long gameTick) {
        if (playerId == null) {
            return;
        }
        pruneIfLarge(gameTick);
        SLUG_CHAKRA_LINKS.put(playerId, gameTick + SLUG_LINK_DURATION_TICKS);
    }

    public static float getSlugChakraRegenMultiplier(@Nullable UUID playerId, long gameTick) {
        if (playerId == null) {
            return 1.0F;
        }
        Long expires = SLUG_CHAKRA_LINKS.get(playerId);
        if (expires == null) {
            return 1.0F;
        }
        if (gameTick >= expires) {
            SLUG_CHAKRA_LINKS.remove(playerId, expires);
            return 1.0F;
        }
        return SLUG_LINK_REGEN_MULTIPLIER;
    }

    public static void clearEntity(@Nullable UUID entityId) {
        if (entityId == null) {
            return;
        }
        ACTIVE_MARKS.keySet().removeIf(k -> entityId.equals(k.targetId()));
    }

    public static void clearPlayer(@Nullable UUID playerId) {
        if (playerId == null) {
            return;
        }
        SLUG_CHAKRA_LINKS.remove(playerId);
        ACTIVE_MARKS.entrySet().removeIf(e -> playerId.equals(e.getKey().targetId()) || playerId.equals(e.getValue().ownerId()));
    }

    public static void pruneExpired(long gameTick) {
        ACTIVE_MARKS.entrySet().removeIf(e -> gameTick >= e.getValue().expiresAtTick());
        SLUG_CHAKRA_LINKS.entrySet().removeIf(e -> gameTick >= e.getValue());
    }

    private static void pruneIfLarge(long gameTick) {
        if (ACTIVE_MARKS.size() > 256 || SLUG_CHAKRA_LINKS.size() > 256) {
            pruneExpired(gameTick);
        }
    }

    public static int activeMarkCount() {
        return ACTIVE_MARKS.size();
    }

    public static int activeSlugLinkCount() {
        return SLUG_CHAKRA_LINKS.size();
    }

    public static void clearAll() {
        ACTIVE_MARKS.clear();
        SLUG_CHAKRA_LINKS.clear();
    }
}
