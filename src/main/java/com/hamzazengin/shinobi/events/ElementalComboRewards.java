package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.combat.ElementalComboType;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight, in-memory anti-farm cooldown tracker for elemental combo XP/mastery rewards.
 * Cleared on player logout and server shutdown to prevent memory leaks.
 */
public final class ElementalComboRewards {

    public static final long COOLDOWN_TICKS = 80L;
    public static final float ENEMY_HIT_CHAKRA_XP = 5.0F;
    public static final int ENEMY_HIT_MASTERY_GAIN = 2;
    public static final float ENVIRONMENT_CHAKRA_XP = 1.5F;

    public record RewardResult(boolean awarded, float chakraXp, int masteryGain) {
        public static final RewardResult NONE = new RewardResult(false, 0.0F, 0);
    }

    private record CooldownKey(UUID playerId, ElementalComboType comboType) {
    }

    private static final Map<CooldownKey, Long> LAST_REWARD_TICK = new ConcurrentHashMap<>();

    private ElementalComboRewards() {
    }

    /**
     * Pure cooldown &amp; reward calculation. Returns {@link RewardResult#NONE} if the player is still
     * within the {@value #COOLDOWN_TICKS}-tick anti-farm window for this specific combo type.
     */
    public static RewardResult tryGrantReward(@Nullable UUID playerId,
                                              @Nullable ElementalComboType comboType,
                                              long gameTick,
                                              boolean hitHostileOrEnemy,
                                              @Nullable Identifier triggeringJutsuId) {
        if (playerId == null || comboType == null) {
            return RewardResult.NONE;
        }
        CooldownKey key = new CooldownKey(playerId, comboType);
        Long lastTick = LAST_REWARD_TICK.get(key);
        if (lastTick != null && gameTick >= lastTick && (gameTick - lastTick) < COOLDOWN_TICKS) {
            return RewardResult.NONE;
        }
        LAST_REWARD_TICK.put(key, gameTick);
        if (hitHostileOrEnemy) {
            int mastery = triggeringJutsuId != null ? ENEMY_HIT_MASTERY_GAIN : 0;
            return new RewardResult(true, ENEMY_HIT_CHAKRA_XP, mastery);
        }
        return new RewardResult(true, ENVIRONMENT_CHAKRA_XP, 0);
    }

    public static void applyMasteryBonus(Map<Identifier, Integer> masteryMap,
                                         @Nullable Identifier jutsuId,
                                         int amount) {
        if (masteryMap == null || jutsuId == null || amount <= 0) {
            return;
        }
        NinjaMasteryHelper.addMastery(masteryMap, jutsuId, amount);
    }

    public static int trackedEntryCount() {
        return LAST_REWARD_TICK.size();
    }

    public static void clearPlayer(@Nullable UUID playerId) {
        if (playerId == null) {
            return;
        }
        LAST_REWARD_TICK.keySet().removeIf(k -> playerId.equals(k.playerId()));
    }

    public static void clearAll() {
        LAST_REWARD_TICK.clear();
    }
}
