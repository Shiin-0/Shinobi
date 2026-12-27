package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Pure, headless-testable rules for daily Sensei mastery training with
 * diminishing returns (T1..T5) and a +25% village element synergy bonus.
 */
public final class SenseiTrainingHelper {

    public static final String TRAINING_TAG = "shinobi_sensei_training";
    private static final String KEY_DAY_INDEX = "dayIndex";
    private static final String KEY_USED_SESSIONS = "usedSessions";

    public static final int MAX_SESSIONS_PER_DAY = 2;
    public static final long DAY_LENGTH_TICKS = 24000L;
    public static final float CHAKRA_COST = 30.0F;
    public static final float STAMINA_COST = 25.0F;
    public static final float SYNERGY_MULTIPLIER = 1.25F;

    private static final Set<String> EXCLUDED_UTILITY_PATHS = Set.of(
            "leap",
            "water_walk",
            "chakra_charge"
    );

    private SenseiTrainingHelper() {
    }

    public static boolean isTrainableAbilityId(@Nullable Identifier abilityId) {
        if (abilityId == null) {
            return false;
        }
        return !EXCLUDED_UTILITY_PATHS.contains(abilityId.getPath());
    }

    public static boolean isTrainableAbility(@Nullable Ability ability, int currentMastery) {
        if (ability == null || currentMastery >= NinjaMasteryHelper.MAX_MASTERY) {
            return false;
        }
        return isTrainableAbilityId(ability.getRegistryName());
    }

    public static boolean hasVillageSynergy(@Nullable ChakraElement abilityElement, @Nullable ShinobiVillage village) {
        if (abilityElement == null || village == null || abilityElement == ChakraElement.NONE) {
            return false;
        }
        return abilityElement == village.getElement();
    }

    public static int computeBaseMasteryGain(int currentMastery) {
        if (currentMastery < 50) {
            return 24;
        }
        if (currentMastery < 150) {
            return 18;
        }
        if (currentMastery < 350) {
            return 14;
        }
        if (currentMastery < 700) {
            return 10;
        }
        return 6;
    }

    public static int computeMasteryGain(int currentMastery, boolean villageSynergy) {
        int base = computeBaseMasteryGain(currentMastery);
        return villageSynergy ? Math.round(base * SYNERGY_MULTIPLIER) : base;
    }

    public static int computeBaseEmeraldCost(int currentMastery) {
        if (currentMastery < 50) {
            return 4;
        }
        if (currentMastery < 150) {
            return 6;
        }
        if (currentMastery < 350) {
            return 8;
        }
        if (currentMastery < 700) {
            return 10;
        }
        return 12;
    }

    public static int computeEmeraldCost(int currentMastery, @Nullable VillageReputationTier tier) {
        int base = computeBaseEmeraldCost(currentMastery);
        if (tier == null || tier.getDiscountPercent() <= 0) {
            return base;
        }
        return Math.max(1, Math.round(base * tier.getPriceMultiplier()));
    }

    public static long computeDayIndex(long gameTime) {
        return Math.max(0L, gameTime) / DAY_LENGTH_TICKS;
    }

    public static long ticksUntilDailyReset(long gameTime) {
        long safe = Math.max(0L, gameTime);
        return DAY_LENGTH_TICKS - (safe % DAY_LENGTH_TICKS);
    }

    public static int getSessionsUsedToday(@Nullable CompoundTag persistentData, long gameTime) {
        if (persistentData == null) {
            return 0;
        }
        CompoundTag tag = persistentData.getCompoundOrEmpty(TRAINING_TAG);
        long savedDay = tag.getLongOr(KEY_DAY_INDEX, -1L);
        if (savedDay != computeDayIndex(gameTime)) {
            return 0;
        }
        return Math.max(0, Math.min(MAX_SESSIONS_PER_DAY, tag.getIntOr(KEY_USED_SESSIONS, 0)));
    }

    public static void recordSessionUsed(CompoundTag persistentData, long gameTime) {
        long today = computeDayIndex(gameTime);
        int used = getSessionsUsedToday(persistentData, gameTime);
        CompoundTag tag = new CompoundTag();
        tag.putLong(KEY_DAY_INDEX, today);
        tag.putInt(KEY_USED_SESSIONS, Math.min(MAX_SESSIONS_PER_DAY, used + 1));
        persistentData.put(TRAINING_TAG, tag);
    }
}
