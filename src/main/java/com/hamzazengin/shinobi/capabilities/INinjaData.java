package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Core contract for per-player ninja progression, resources, jutsus, loadout, and mission state.
 */
public interface INinjaData extends ValueIOSerializable {

    int JUTSU_FLAG_SHARINGAN = 1 << 0;
    int JUTSU_FLAG_BYAKUGAN = 1 << 1;
    int JUTSU_FLAG_EIGHT_GATES = 1 << 2;
    int JUTSU_FLAG_WATER_WALK = 1 << 3;
    int JUTSU_FLAG_EIGHT_GATES_DEATH = 1 << 4;
    int JUTSU_FLAG_SAGE_MODE = 1 << 5;

    int MAX_JUTSU_SLOTS = 8;

    // --- Resources & Regeneration ---
    float getChakra();

    float getMaxChakra();

    float getBaseMaxChakra();

    float getStamina();

    float getMaxStamina();

    float getBaseMaxStamina();

    void setChakra(float chakra);

    void setStamina(float stamina);

    void setMaxChakra(float amount);

    void setMaxStamina(float amount);

    void setBaseMaxChakra(float amount);

    void setBaseMaxStamina(float amount);

    void useChakra(float amount, int cooldown);

    void useStamina(float amount, int cooldown);

    void addChakra(float amount);

    void addStamina(float amount);

    void lockChakraRegen(int ticks);

    int getChakraRegenCooldown();

    boolean isChakraRegenLocked();

    float getChakraExp();

    void addChakraExp(float amount);

    void setChakraExp(float amount);

    float getStaminaExp();

    void addStaminaExp(float amount);

    void setStaminaExp(float amount);

    boolean isCreativeMode();

    void setCreativeMode(boolean creative);

    // --- Clan, Rank & Combat Stats ---
    @Nullable
    Identifier getClan();

    void setClan(Identifier clan);

    void forceSetClan(Identifier clan);

    boolean isClanLocked();

    void setClanLocked(boolean locked);

    String getRank();

    void setRank(String rank);

    int getEnemiesDefeated();

    void addEnemyDefeated();

    void setEnemiesDefeated(int count);

    int getRogueNinjasDefeated();

    void addRogueNinjaDefeated();

    void setRogueNinjasDefeated(int count);

    int getAkatsukiNinjasDefeated();

    void addAkatsukiNinjaDefeated();

    void setAkatsukiNinjasDefeated(int count);

    int getJutsusCastCount();

    void addJutsuCast();

    void setJutsusCastCount(int count);

    boolean canRankUp();

    boolean rankUp();

    void resetData();

    // --- Jutsu Unlocks & Mastery ---
    boolean isAbilityUnlocked(Ability ability);

    boolean isAbilityUnlocked(Identifier abilityId);

    void unlockAbility(Identifier abilityId);

    void lockAbility(Identifier abilityId);

    Set<Identifier> getUnlockedAbilities();

    String getUnlockedJutsusString();

    void setUnlockedJutsusString(String jutsus);

    Map<Identifier, Integer> getJutsuMasteryMap();

    int getMastery(Identifier jutsuId);

    void setMastery(Identifier jutsuId, int amount);

    void addMastery(Identifier jutsuId, int amount);

    void incrementJutsuMastery(Identifier jutsuId, boolean isToggle);

    default int getAbilityMastery(@Nullable Ability ability) {
        if (ability == null) {
            return 0;
        }
        Identifier id = ability.getRegistryName();
        return id != null ? getMastery(id) : 0;
    }

    // --- Cooldowns, Channeling, Toggles, Hand Jutsu & Flags ---
    HashMap<String, CooldownTickEvent> getCooldownEvents();

    @Nullable
    Identifier getCurrentlyChanneledAbility();

    int getCurrentlyChanneledTicks();

    void setCurrentlyChanneledAbility(Player player, @Nullable Ability ability);

    ToggleAbilityData getToggleAbilityData();

    void updateServerData(Player player);

    void scheduleDelayedTickEvent(Consumer<Player> consumer, int tickDelay);

    String getActiveHandJutsu();

    int getActiveHandJutsuTicks();

    void setActiveHandJutsu(String jutsu, int ticks);

    void clearActiveHandJutsu();

    boolean isShimonPenaltyActive();

    void setShimonPenaltyActive(boolean active);

    int getActiveJutsusFlag();

    void setActiveJutsusFlag(int flag);

    boolean isJutsuActive(int flag);

    void setJutsuActive(int flag, boolean active);

    default boolean isSharinganActive() {
        return isJutsuActive(JUTSU_FLAG_SHARINGAN);
    }

    default void setSharinganActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_SHARINGAN, active);
    }

    default boolean isByakuganActive() {
        return isJutsuActive(JUTSU_FLAG_BYAKUGAN);
    }

    default void setByakuganActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_BYAKUGAN, active);
    }

    default boolean isEightGatesActive() {
        return isJutsuActive(JUTSU_FLAG_EIGHT_GATES);
    }

    default void setEightGatesActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_EIGHT_GATES, active);
    }

    default boolean isWaterWalkActive() {
        return isJutsuActive(JUTSU_FLAG_WATER_WALK);
    }

    default void setWaterWalkActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_WATER_WALK, active);
    }

    default boolean isEighthGateActive() {
        return isJutsuActive(JUTSU_FLAG_EIGHT_GATES_DEATH);
    }

    default void setEighthGateActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_EIGHT_GATES_DEATH, active);
    }

    default boolean isSageModeActive() {
        return isJutsuActive(JUTSU_FLAG_SAGE_MODE);
    }

    default void setSageModeActive(boolean active) {
        setJutsuActive(JUTSU_FLAG_SAGE_MODE, active);
    }

    // --- 8-Slot Jutsu Wheel & Missions ---
    @Nullable
    Identifier getEquippedJutsu(int slot);

    void setEquippedJutsu(int slot, @Nullable Identifier abilityId);

    List<Identifier> getEquippedJutsusList();

    String getEquippedJutsusString();

    void setEquippedJutsusString(String serialized);

    int getSelectedJutsuSlot();

    void setSelectedJutsuSlot(int slot);

    @Nullable
    Identifier getSelectedJutsuId();

    String getActiveMissionId();

    void setActiveMissionId(String missionId);

    int getMissionProgress();

    void setMissionProgress(int progress);

    int getCompletedMissionsCount();

    void setCompletedMissionsCount(int count);

    String getMissionStatus();

    void setMissionStatus(String status);

    boolean acceptMission(NinjaMission mission);

    boolean incrementMissionProgress(int amount);

    void abandonMission();

    boolean claimMissionReward();

    // --- Extended Progression & NBT ---
    default boolean isKageHatEquipped() {
        return false;
    }

    default void setKageHatEquipped(boolean equipped) {
    }

    default String getSummoningContract() {
        return "ninken";
    }

    default void setSummoningContract(String contract) {
    }

    default int getBossesDefeated() {
        return 0;
    }

    default void addBossDefeated() {
        setBossesDefeated(getBossesDefeated() + 1);
    }

    default void setBossesDefeated(int count) {
    }

    default int getSRankMissionsCompleted() {
        return 0;
    }

    default void addSRankMissionCompleted() {
        setSRankMissionsCompleted(getSRankMissionsCompleted() + 1);
    }

    default void setSRankMissionsCompleted(int count) {
    }

    default String getChakraNature() {
        return "";
    }

    default void setChakraNature(String nature) {
    }

    default boolean isChakraNatureDiscovered() {
        return false;
    }

    default void setChakraNatureDiscovered(boolean discovered) {
    }

    default boolean isOnboardingHintShown() {
        return false;
    }

    default void setOnboardingHintShown(boolean shown) {
    }

    void saveNBTData(CompoundTag compoundTag);

    void loadNBTData(CompoundTag compoundTag);
}
