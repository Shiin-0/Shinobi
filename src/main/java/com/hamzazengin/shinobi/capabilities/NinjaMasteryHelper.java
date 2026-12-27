package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Helper for jutsu mastery XP/tier calculations, unlock/prerequisite checks,
 * rank progression, and death penalty scaling.
 */
public final class NinjaMasteryHelper {

    public static final int MAX_MASTERY = 10_000;

    private NinjaMasteryHelper() {}

    // --- Jutsu Mastery XP & Tier Calculations ---

    public static int getMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId) {
        if (masteryMap == null || jutsuId == null) return 0;
        return masteryMap.getOrDefault(jutsuId, 0);
    }

    public static void setMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId, int amount) {
        if (masteryMap == null || jutsuId == null) return;
        masteryMap.put(jutsuId, Math.clamp(amount, 0, MAX_MASTERY));
    }

    public static void addMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId, int amount) {
        if (masteryMap == null || jutsuId == null || amount == 0) return;
        int current = getMastery(masteryMap, jutsuId);
        int updated = (int) Math.clamp((long) current + amount, 0L, MAX_MASTERY);
        masteryMap.put(jutsuId, updated);
    }

    public static int calculateMasteryGain(int currentMastery, boolean isToggle) {
        return calculateMasteryGain(currentMastery, isToggle, null, false);
    }

    public static int calculateMasteryGain(int currentMastery, boolean isToggle, Identifier clan) {
        return calculateMasteryGain(currentMastery, isToggle, clan, false);
    }

    public static int calculateMasteryGain(int currentMastery, boolean isToggle, Identifier clan, boolean hasNatureAffinity) {
        int gain;
        if (currentMastery < 100) {
            gain = isToggle ? 2 : 5;
        } else if (currentMastery < 250) {
            gain = isToggle ? 2 : 3;
        } else if (currentMastery < 500) {
            gain = isToggle ? 1 : 2;
        } else {
            gain = 1;
        }
        if (clan != null && "shinobi".equals(clan.getPath())) {
            gain = Math.max(gain + 1, Math.round(gain * 1.2f));
        }
        if (hasNatureAffinity) {
            gain = Math.max(gain + 1, Math.round(gain * ChakraNatureLogic.NATURE_MASTERY_MULTIPLIER));
        }
        return gain;
    }

    public static void incrementJutsuMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId, boolean isToggle) {
        incrementJutsuMastery(masteryMap, jutsuId, isToggle, null, false);
    }

    public static void incrementJutsuMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId, boolean isToggle, Identifier clan) {
        incrementJutsuMastery(masteryMap, jutsuId, isToggle, clan, false);
    }

    public static void incrementJutsuMastery(Map<Identifier, Integer> masteryMap, Identifier jutsuId, boolean isToggle, Identifier clan, boolean hasNatureAffinity) {
        if (masteryMap == null || jutsuId == null) return;
        int current = getMastery(masteryMap, jutsuId);
        int gain = calculateMasteryGain(current, isToggle, clan, hasNatureAffinity);
        addMastery(masteryMap, jutsuId, gain);
    }

    public static int getMasteryTier(int mastery) {
        return Ability.getMasteryTier(mastery);
    }

    // --- Centralized Role-Based Speed & Range Mastery Scaling ---

    public enum JutsuScalingProfile {
        /** Fast/agile projectiles (Phoenix Flower, Vacuum Spheres, Digital Shrapnel): scales 1x -> 2x speed with mastery. */
        AGILE_PROJECTILE(1.00D, 0.30D),
        /** Core medium/heavy elemental projectiles (Fireball, Water Bullet, Earth Dragon Bullet): scales 1x -> 2x speed with mastery. */
        HEAVY_PROJECTILE(1.00D, 0.35D),
        /** High-tier / ultimate jutsus (Water Dragon, Rasenshuriken, Amaterasu, Kirin, Tsukuyomi): scales 1x -> 2x speed with mastery. */
        ULTIMATE_JUTSU(1.00D, 0.30D),
        /** Ranged control, ground eruption, and wave/spread jutsus (Shadow*, Wind Breaker, Hakke Kusho, Stone Spikes, Wood*, Chains, Ash). */
        CONTROL_SPREAD(1.00D, 0.40D);

        private final double maxSpeedBonus;
        private final double maxRangeBonus;

        JutsuScalingProfile(double maxSpeedBonus, double maxRangeBonus) {
            this.maxSpeedBonus = maxSpeedBonus;
            this.maxRangeBonus = maxRangeBonus;
        }

        public double getMaxSpeedBonus() {
            return this.maxSpeedBonus;
        }

        public double getMaxRangeBonus() {
            return this.maxRangeBonus;
        }
    }

    public static double getMasteryProgress(int mastery) {
        return Ability.getMasteryProgress(Math.max(0, mastery));
    }

    public static double getSpeedMultiplier(int mastery, JutsuScalingProfile profile) {
        if (profile == null) {
            return 1.0D;
        }
        return 1.0D + (getMasteryProgress(mastery) * profile.getMaxSpeedBonus());
    }

    public static double getRangeMultiplier(int mastery, JutsuScalingProfile profile) {
        if (profile == null) {
            return 1.0D;
        }
        return 1.0D + (getMasteryProgress(mastery) * profile.getMaxRangeBonus());
    }

    public static double scaleSpeed(double baseSpeed, int mastery, JutsuScalingProfile profile) {
        return Math.max(0.05D, baseSpeed * getSpeedMultiplier(mastery, profile));
    }

    public static double scaleRange(double baseRange, int mastery, JutsuScalingProfile profile) {
        return Math.max(1.0D, baseRange * getRangeMultiplier(mastery, profile));
    }

    /**
     * Computes projectile lifespan in ticks so travel distance matches the mastery-scaled target range.
     * Supports both dragless projectiles ({@code dragFactor >= 1.0}) and ThrowableProjectile air drag ({@code 0.99}).
     */
    public static int computeProjectileLifeTicks(double baseRange, double actualSpeed, int mastery,
                                                 JutsuScalingProfile profile, double dragFactor) {
        double targetRange = scaleRange(baseRange, mastery, profile);
        double safeSpeed = Math.max(0.05D, actualSpeed);
        if (dragFactor >= 0.999999D || dragFactor <= 0.0D) {
            return Math.max(10, (int) Math.ceil(targetRange / safeSpeed));
        }
        double oneMinusDrag = 1.0D - dragFactor;
        double ratio = (targetRange * oneMinusDrag) / safeSpeed;
        if (ratio >= 0.98D) {
            // Target distance approaches asymptotic drag ceiling; cap safely
            return Math.max(10, (int) Math.ceil(targetRange / (safeSpeed * 0.5D)));
        }
        double ticks = Math.log(1.0D - ratio) / Math.log(dragFactor);
        return Math.max(10, (int) Math.ceil(ticks));
    }

    // --- Unlock & Prerequisite Checks ---

    public static boolean isScrollRequiredJutsu(Identifier id) {
        return JutsuUnlockRules.isScrollRequiredJutsu(id);
    }

    public static boolean isClanRestrictedJutsu(Identifier id) {
        return JutsuUnlockRules.isClanRestrictedJutsu(id);
    }

    public static boolean isAbilityUnlocked(NinjaData data, Ability ability) {
        if (data == null || ability == null) return false;
        return JutsuUnlockRules.checkAbilityUnlocked(data, ability, ability.getRegistryName());
    }

    public static boolean isAbilityUnlocked(NinjaData data, Identifier abilityId) {
        if (data == null || abilityId == null) return false;
        Ability ability = null;
        try {
            ability = ShinobiAbilities.getAbility(abilityId);
        } catch (Throwable ignored) {
            // ShinobiAbilities or registry may not be initialized in standalone unit tests
        }
        if (ability == null) {
            return data.getUnlockedAbilities().contains(abilityId);
        }
        return JutsuUnlockRules.checkAbilityUnlocked(data, ability, abilityId);
    }

    public static String unlockAbility(String currentUnlocked, Identifier abilityId) {
        return JutsuUnlockRules.addUnlockedAbility(currentUnlocked, abilityId);
    }

    public static String lockAbility(NinjaData data, String currentUnlocked, Identifier abilityId) {
        String updated = JutsuUnlockRules.removeUnlockedAbility(currentUnlocked, abilityId);
        if (data != null && abilityId != null) {
            for (int i = 0; i < INinjaData.MAX_JUTSU_SLOTS; i++) {
                if (abilityId.equals(data.getEquippedJutsu(i))) {
                    data.setEquippedJutsu(i, null);
                }
            }
        }
        return updated;
    }

    public static Set<Identifier> parseUnlockedAbilities(String source) {
        return Collections.unmodifiableSet(JutsuUnlockRules.parseUnlockedAbilities(source));
    }

    // --- Rank Progression Helpers ---

    public static int getEnemiesDefeated(String rank, int rawEnemiesDefeated) {
        return RankProgression.getEnemiesDefeated(rank, rawEnemiesDefeated);
    }

    public static void addEnemyDefeated(NinjaData data) {
        RankProgression.addEnemyDefeated(data);
    }

    public static int getJutsusCastCount(String rank, int rawJutsusCastCount) {
        return RankProgression.getJutsusCastCount(rank, rawJutsusCastCount);
    }

    public static void addJutsuCast(NinjaData data) {
        RankProgression.addJutsuCast(data);
    }

    public static boolean canRankUp(INinjaData data) {
        return RankProgression.canRankUp(data);
    }

    public static boolean rankUp(NinjaData data) {
        return RankProgression.rankUp(data);
    }

    public static float computeRankPenaltyFloorChakra(NinjaRank rank) {
        float baseFloor = Math.max(10.0F, com.hamzazengin.shinobi.config.ShinobiConfig.startingChakra);
        if (rank == null || rank.getLevel() < NinjaRank.JONIN.getLevel()) {
            return baseFloor;
        }
        NinjaRank previous = NinjaRank.values()[Math.max(0, rank.ordinal() - 1)];
        return Math.max(baseFloor, previous.getRequiredChakraToAdvance() * 0.60F);
    }

    public static float computeRankPenaltyFloorStamina(NinjaRank rank) {
        float baseFloor = Math.max(10.0F, com.hamzazengin.shinobi.config.ShinobiConfig.startingStamina);
        if (rank == null || rank.getLevel() < NinjaRank.JONIN.getLevel()) {
            return baseFloor;
        }
        NinjaRank previous = NinjaRank.values()[Math.max(0, rank.ordinal() - 1)];
        return Math.max(baseFloor, previous.getRequiredStaminaToAdvance() * 0.60F);
    }

    public static void applyDeathPenalty(INinjaData original, INinjaData future, boolean hasEighthGateToggle) {
        if (original == null || future == null) {
            return;
        }
        boolean isEighthGateDeath = original.isShimonPenaltyActive()
                || original.isEighthGateActive()
                || hasEighthGateToggle;
        float multiplier = isEighthGateDeath ? 0.75f : 0.95f;

        NinjaRank rank = NinjaRank.fromString(original.getRank());
        float minChakra = computeRankPenaltyFloorChakra(rank);
        float minStamina = computeRankPenaltyFloorStamina(rank);
        float newBaseMaxChakra = Math.max(minChakra, original.getBaseMaxChakra() * multiplier);
        float newBaseMaxStamina = Math.max(minStamina, original.getBaseMaxStamina() * multiplier);

        future.setBaseMaxChakra(newBaseMaxChakra);
        future.setBaseMaxStamina(newBaseMaxStamina);
        future.setChakra(future.getMaxChakra());
        future.setStamina(future.getMaxStamina());

        future.setChakraExp(original.getChakraExp() * multiplier);
        future.setStaminaExp(original.getStaminaExp() * multiplier);

        for (Map.Entry<Identifier, Integer> entry : original.getJutsuMasteryMap().entrySet()) {
            int penalized = (int) Math.floor(entry.getValue() * multiplier);
            future.setMastery(entry.getKey(), Math.max(0, penalized));
        }

        future.setShimonPenaltyActive(false);
        future.setActiveJutsusFlag(0);
        future.clearActiveHandJutsu();
        if (future instanceof NinjaData futureData) {
            futureData.setRawCurrentlyChanneled(null);
            futureData.setRawTicksChanneled(0);
        }
        if (future.getToggleAbilityData() != null) {
            future.getToggleAbilityData().clear();
        }
    }
}
