package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.data.NinjaJutsuData;
import com.hamzazengin.shinobi.capabilities.data.NinjaMissionData;
import com.hamzazengin.shinobi.capabilities.data.NinjaProgressionData;
import com.hamzazengin.shinobi.capabilities.data.NinjaResourceData;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Concrete {@link INinjaData} facade delegating sync tracking to {@link NinjaSyncState},
 * raw synced state storage to {@link NinjaSyncedFields}, and domain logic to modular sub-components.
 */
public class NinjaData implements INinjaData {

    private final NinjaResourceData resourceData = new NinjaResourceData();
    private final NinjaProgressionData progressionData = new NinjaProgressionData();
    private final NinjaJutsuData jutsuData = new NinjaJutsuData();
    private final NinjaMissionData missionData = new NinjaMissionData();
    private final NinjaSyncState syncState = new NinjaSyncState();
    private final NinjaSyncedFields fields = new NinjaSyncedFields(this.syncState);

    public NinjaData() {
        this(true);
    }

    public NinjaData(boolean isServer) {
        if (isServer) {
            this.resourceData.initServerDefaults(this);
            this.progressionData.initServerDefaults(this);
            this.jutsuData.initServerDefaults(this);
            this.jutsuData.initToggleData(this);
            recomputeDerivedVisualStages(false);
        }
        clearAllDirty();
    }

    // --- Static Helpers ---
    public static boolean isScrollRequiredJutsu(Identifier id) { return NinjaMasteryHelper.isScrollRequiredJutsu(id); }
    public static boolean isClanRestrictedJutsu(Identifier id) { return NinjaMasteryHelper.isClanRestrictedJutsu(id); }
    public static void applyDeathPenalty(INinjaData original, INinjaData future, boolean hasEighthGateToggle) {
        NinjaMasteryHelper.applyDeathPenalty(original, future, hasEighthGateToggle);
    }

    // --- Dirty-Bitmask & Sync Tracking API ---
    public void markSelfDirty(long bit) { this.syncState.markSelfDirty(bit); }
    public void markPublicDirty(byte bit) { this.syncState.markPublicDirty(bit); }
    public long getDirtySelfMask() { return this.syncState.getDirtySelfMask(); }
    public byte getDirtyPublicMask() { return this.syncState.getDirtyPublicMask(); }
    public void clearSelfDirtyBits(long mask) { this.syncState.clearSelfDirtyBits(mask); }
    public void clearPublicDirtyBits(byte mask) { this.syncState.clearPublicDirtyBits(mask); }
    public void clearAllDirty() { this.syncState.clearAllDirty(); }
    public void runSyncApply(Runnable action) { this.syncState.runSyncApply(action); }

    public void recomputeDerivedVisualStages(boolean markDirtyIfChanged) {
        this.syncState.recomputeDerivedVisualStages(this.fields.jutsuMastery, markDirtyIfChanged);
    }

    public SharinganStage getSyncedSharinganStage() { return this.syncState.getSyncedSharinganStage(); }
    public byte getSyncedSharinganStageOrdinal() { return this.syncState.getSyncedSharinganStageOrdinal(); }
    public void setRawSyncedSharinganStage(byte ordinal) { this.syncState.setRawSyncedSharinganStage(ordinal); }
    public int getSyncedSageStage() { return this.syncState.getSyncedSageStage(); }
    public byte getSyncedSageStageByte() { return this.syncState.getSyncedSageStageByte(); }
    public void setRawSyncedSageStage(byte stage) { this.syncState.setRawSyncedSageStage(stage); }

    public float getLastSyncedChakra() { return this.syncState.getLastSyncedChakra(); }
    public float getLastSyncedStamina() { return this.syncState.getLastSyncedStamina(); }
    public int getLastSyncedHandTicks() { return this.syncState.getLastSyncedHandTicks(); }
    public long getLastChakraSyncTick() { return this.syncState.getLastChakraSyncTick(); }
    public long getLastStaminaSyncTick() { return this.syncState.getLastStaminaSyncTick(); }
    public long getLastTicksChanneledSyncTick() { return this.syncState.getLastTicksChanneledSyncTick(); }
    public long getLastChakraExpSyncTick() { return this.syncState.getLastChakraExpSyncTick(); }
    public long getLastStaminaExpSyncTick() { return this.syncState.getLastStaminaExpSyncTick(); }
    public long getLastHandTicksSyncTick() { return this.syncState.getLastHandTicksSyncTick(); }

    public void recordSelfSyncSent(long sentMask, long currentTick) {
        this.syncState.recordSelfSyncSent(sentMask, currentTick,
                this.fields.chakra, this.fields.stamina, this.fields.activeHandJutsuTicks);
    }

    // --- Raw Accessors (side-effect-free on domain rules, value-change dirty tracking) ---
    public String getRawRank() { return this.fields.getRawRank(); }
    public void setRawRank(@Nullable String rank) { this.fields.setRawRank(rank); }
    public void setRawChakra(float chakra) { this.fields.setRawChakra(chakra); }
    public void setRawStamina(float stamina) { this.fields.setRawStamina(stamina); }
    public float getRawMaxChakra() { return this.fields.getRawMaxChakra(); }
    public void setRawMaxChakra(float maxChakra) { this.fields.setRawMaxChakra(maxChakra); }
    public float getRawMaxStamina() { return this.fields.getRawMaxStamina(); }
    public void setRawMaxStamina(float maxStamina) { this.fields.setRawMaxStamina(maxStamina); }
    public void setRawClan(@Nullable Identifier clan) { this.fields.setRawClan(clan); }
    public void setRawKageHatEquipped(boolean equipped) { this.fields.setRawKageHatEquipped(equipped); }
    public String getRawUnlockedJutsus() { return this.fields.getRawUnlockedJutsus(); }
    public void setRawUnlockedJutsus(@Nullable String jutsus) { this.fields.setRawUnlockedJutsus(jutsus); }
    public String getRawEquippedJutsus() { return this.fields.getRawEquippedJutsus(); }
    public void setRawEquippedJutsus(@Nullable String equipped) { this.fields.setRawEquippedJutsus(equipped); }
    public int getRawSelectedJutsuSlot() { return this.fields.getRawSelectedJutsuSlot(); }
    public void setRawSelectedJutsuSlot(int slot) { this.fields.setRawSelectedJutsuSlot(slot); }
    public String getRawActiveMissionId() { return this.fields.getRawActiveMissionId(); }
    public void setRawActiveMissionId(@Nullable String missionId) { this.fields.setRawActiveMissionId(missionId); }
    public void setRawMissionProgress(int progress) { this.fields.setRawMissionProgress(progress); }
    public void setRawCompletedMissionsCount(int count) { this.fields.setRawCompletedMissionsCount(count); }
    public String getRawMissionStatus() { return this.fields.getRawMissionStatus(); }
    public void setRawMissionStatus(@Nullable String status) { this.fields.setRawMissionStatus(status); }
    public String getRawSummoningContract() { return this.fields.getRawSummoningContract(); }
    public void setRawSummoningContract(@Nullable String contract) { this.fields.setRawSummoningContract(contract); }
    public void setRawBossesDefeated(int count) { this.fields.setRawBossesDefeated(count); }
    public void setRawSRankMissionsCompleted(int count) { this.fields.setRawSRankMissionsCompleted(count); }
    public String getRawChakraNature() { return this.fields.getRawChakraNature(); }
    public void setRawChakraNature(@Nullable String nature) { this.fields.setRawChakraNature(nature); }
    public void setRawChakraRegenCooldown(int value) { this.resourceData.setRawChakraRegenCooldown(Math.max(0, value)); }
    public void setRawChakraExp(float value) { this.fields.setRawChakraExp(value); }
    public void setRawStaminaExp(float value) { this.fields.setRawStaminaExp(value); }
    public int getRawEnemiesDefeated() { return this.fields.getRawEnemiesDefeated(); }
    public int getRawJutsusCastCount() { return this.fields.getRawJutsusCastCount(); }
    public void setRawCurrentlyChanneled(@Nullable Identifier abilityId) { this.fields.setRawCurrentlyChanneled(abilityId); }
    public void setRawTicksChanneled(int ticks) { this.fields.setRawTicksChanneled(ticks); }
    public String getRawActiveHandJutsu() { return this.fields.getRawActiveHandJutsu(); }
    public void setRawActiveHandJutsu(@Nullable String jutsu) { this.fields.setRawActiveHandJutsu(jutsu); }
    public void setRawActiveHandJutsuTicks(int ticks) { this.fields.setRawActiveHandJutsuTicks(ticks); }
    public void decrementClientActiveHandJutsuTicks() { this.fields.decrementClientActiveHandJutsuTicks(); }
    public ToggleAbilityData getRawToggleAbilityData() { return this.fields.getRawToggleAbilityData(); }
    public void setRawToggleAbilityData(@Nullable ToggleAbilityData data) { this.fields.setRawToggleAbilityData(data); }
    public void replaceSyncedMasteryMap(@Nullable Map<Identifier, Integer> synced) { this.fields.replaceSyncedMasteryMap(synced); }
    public void updateClientData() { this.jutsuData.updateClientData(this); }

    // --- INinjaData: Resources & Regeneration ---
    @Override public float getChakra() { return this.fields.chakra; }
    @Override public float getMaxChakra() { return this.resourceData.getMaxChakra(this); }
    @Override public float getBaseMaxChakra() { return this.fields.maxChakra; }
    @Override public float getStamina() { return this.fields.stamina; }
    @Override public float getMaxStamina() { return this.resourceData.getMaxStamina(this); }
    @Override public float getBaseMaxStamina() { return this.fields.maxStamina; }
    @Override public void setChakra(float chakra) { this.resourceData.setChakra(this, chakra); }
    @Override public void setStamina(float stamina) { this.resourceData.setStamina(this, stamina); }
    @Override public void setMaxChakra(float amount) { setBaseMaxChakra(amount); }
    @Override public void setMaxStamina(float amount) { setBaseMaxStamina(amount); }
    @Override public void setBaseMaxChakra(float amount) { this.resourceData.setBaseMaxChakra(this, amount); }
    @Override public void setBaseMaxStamina(float amount) { this.resourceData.setBaseMaxStamina(this, amount); }
    @Override public void useChakra(float amount, int cooldown) { this.resourceData.useChakra(this, amount, cooldown); }
    @Override public void useStamina(float amount, int cooldown) { this.resourceData.useStamina(this, amount, cooldown); }
    @Override public void addChakra(float amount) { setChakra(this.fields.chakra + amount); }
    @Override public void addStamina(float amount) { setStamina(this.fields.stamina + amount); }
    @Override public void lockChakraRegen(int ticks) { this.resourceData.lockChakraRegen(ticks); }
    @Override public int getChakraRegenCooldown() { return this.resourceData.getChakraRegenCooldown(); }
    @Override public boolean isChakraRegenLocked() { return this.resourceData.isChakraRegenLocked(); }
    @Override public float getChakraExp() { return this.fields.chakraExp; }
    @Override public void addChakraExp(float amount) { if (amount > 0.0f) setChakraExp(this.fields.chakraExp + amount); }
    @Override public void setChakraExp(float amount) { this.resourceData.setChakraExp(this, amount); }
    @Override public float getStaminaExp() { return this.fields.staminaExp; }
    @Override public void addStaminaExp(float amount) { if (amount > 0.0f) setStaminaExp(this.fields.staminaExp + amount); }
    @Override public void setStaminaExp(float amount) { this.resourceData.setStaminaExp(this, amount); }
    @Override public boolean isCreativeMode() { return this.resourceData.isCreativeMode(); }
    @Override public void setCreativeMode(boolean creative) { this.resourceData.setCreativeMode(creative); }

    // --- INinjaData: Clan, Rank & Combat Stats ---
    @Override @Nullable public Identifier getClan() { return this.fields.clan; }
    @Override public void setClan(Identifier clan) { this.progressionData.setClan(this, clan); }
    @Override public void forceSetClan(Identifier clan) { this.progressionData.forceSetClan(this, clan); }
    @Override public boolean isClanLocked() { return this.fields.clanLocked; }
    @Override public void setClanLocked(boolean locked) { this.fields.setRawClanLocked(locked); }
    @Override public String getRank() { return this.progressionData.getRank(this); }
    @Override public void setRank(String rank) { this.progressionData.setRank(this, rank, this.resourceData); }
    @Override public int getEnemiesDefeated() { return this.progressionData.getEnemiesDefeated(this); }
    @Override public void addEnemyDefeated() { NinjaMasteryHelper.addEnemyDefeated(this); }
    @Override public void setEnemiesDefeated(int count) { this.fields.setRawEnemiesDefeated(count); }
    @Override public int getRogueNinjasDefeated() { return this.fields.rogueNinjasDefeated; }
    @Override public void addRogueNinjaDefeated() { setRogueNinjasDefeated(this.fields.rogueNinjasDefeated + 1); }
    @Override public void setRogueNinjasDefeated(int count) { this.fields.setRawRogueNinjasDefeated(count); }
    @Override public int getAkatsukiNinjasDefeated() { return this.fields.akatsukiNinjasDefeated; }
    @Override public void addAkatsukiNinjaDefeated() { setAkatsukiNinjasDefeated(this.fields.akatsukiNinjasDefeated + 1); }
    @Override public void setAkatsukiNinjasDefeated(int count) { this.fields.setRawAkatsukiNinjasDefeated(count); }
    @Override public int getJutsusCastCount() { return this.progressionData.getJutsusCastCount(this); }
    @Override public void addJutsuCast() { NinjaMasteryHelper.addJutsuCast(this); }
    @Override public void setJutsusCastCount(int count) { this.fields.setRawJutsusCastCount(count); }
    @Override public boolean canRankUp() { return NinjaMasteryHelper.canRankUp(this); }
    @Override public boolean rankUp() { return NinjaMasteryHelper.rankUp(this); }

    @Override
    public void resetData() {
        this.progressionData.reset(this);
        this.resourceData.reset(this);
        this.jutsuData.reset(this);
        this.missionData.reset(this);
        recomputeDerivedVisualStages(true);
    }

    // --- INinjaData: Jutsu Unlocks & Mastery ---
    @Override public boolean isAbilityUnlocked(Ability ability) { return NinjaMasteryHelper.isAbilityUnlocked(this, ability); }
    @Override public boolean isAbilityUnlocked(Identifier abilityId) { return NinjaMasteryHelper.isAbilityUnlocked(this, abilityId); }
    @Override public void unlockAbility(Identifier abilityId) { this.jutsuData.unlockAbility(this, abilityId); }
    @Override public void lockAbility(Identifier abilityId) { this.jutsuData.lockAbility(this, abilityId); }
    @Override public Set<Identifier> getUnlockedAbilities() { return this.jutsuData.getUnlockedAbilities(this); }
    @Override public String getUnlockedJutsusString() { return this.jutsuData.getUnlockedJutsusString(this); }
    @Override public void setUnlockedJutsusString(String jutsus) { this.jutsuData.setUnlockedJutsusString(this, jutsus); }
    @Override public Map<Identifier, Integer> getJutsuMasteryMap() { return this.fields.jutsuMastery; }
    @Override public int getMastery(Identifier jutsuId) { return NinjaMasteryHelper.getMastery(this.fields.jutsuMastery, jutsuId); }
    @Override public void setMastery(Identifier jutsuId, int amount) { NinjaMasteryHelper.setMastery(this.fields.jutsuMastery, jutsuId, amount); }
    @Override public void addMastery(Identifier jutsuId, int amount) { this.jutsuData.addMastery(this, jutsuId, amount); }
    @Override public void incrementJutsuMastery(Identifier jutsuId, boolean isToggle) { this.jutsuData.incrementJutsuMastery(this, jutsuId, isToggle); }

    // --- INinjaData: Cooldowns, Channeling, Toggles, Hand Jutsu & Flags ---
    @Override public HashMap<String, CooldownTickEvent> getCooldownEvents() { return this.jutsuData.getCooldownEvents(); }
    @Override @Nullable public Identifier getCurrentlyChanneledAbility() { return this.fields.currentlyChanneled; }
    @Override public int getCurrentlyChanneledTicks() { return this.fields.ticksChanneled; }
    @Override public void setCurrentlyChanneledAbility(Player player, @Nullable Ability ability) {
        NinjaChannelAndEquipmentHelper.setCurrentlyChanneledAbility(this, player, ability);
    }
    @Override public ToggleAbilityData getToggleAbilityData() { return this.jutsuData.getToggleAbilityData(this); }
    @Override public void updateServerData(Player player) { this.jutsuData.updateServerData(this, player, this.resourceData); }
    @Override public void scheduleDelayedTickEvent(Consumer<Player> consumer, int tickDelay) {
        this.jutsuData.scheduleDelayedTickEvent(consumer, tickDelay);
    }
    @Override public String getActiveHandJutsu() { return this.jutsuData.getActiveHandJutsu(this); }
    @Override public int getActiveHandJutsuTicks() { return this.fields.activeHandJutsuTicks; }
    @Override public void setActiveHandJutsu(String jutsu, int ticks) { this.jutsuData.setActiveHandJutsu(this, jutsu, ticks); }
    @Override public void clearActiveHandJutsu() { this.jutsuData.clearActiveHandJutsu(this); }
    @Override public boolean isShimonPenaltyActive() { return this.jutsuData.isShimonPenaltyActive(); }
    @Override public void setShimonPenaltyActive(boolean active) { this.jutsuData.setShimonPenaltyActive(active); }
    @Override public int getActiveJutsusFlag() { return this.fields.activeJutsusFlag; }
    @Override public void setActiveJutsusFlag(int flag) { this.fields.setRawActiveJutsusFlag(flag); }
    @Override public boolean isJutsuActive(int flag) { return this.jutsuData.isJutsuActive(this, flag); }
    @Override public void setJutsuActive(int flag, boolean active) { this.jutsuData.setJutsuActive(this, flag, active); }

    // --- INinjaData: 8-Slot Jutsu Wheel & Missions ---
    @Override @Nullable public Identifier getEquippedJutsu(int slot) { return this.jutsuData.getEquippedJutsu(this, slot); }
    @Override public void setEquippedJutsu(int slot, @Nullable Identifier abilityId) { this.jutsuData.setEquippedJutsu(this, slot, abilityId); }
    @Override public List<Identifier> getEquippedJutsusList() { return this.jutsuData.getEquippedJutsusList(this); }
    @Override public String getEquippedJutsusString() { return this.jutsuData.getEquippedJutsusString(this); }
    @Override public void setEquippedJutsusString(String serialized) { this.jutsuData.setEquippedJutsusString(this, serialized); }
    @Override public int getSelectedJutsuSlot() { return this.jutsuData.getSelectedJutsuSlot(this); }
    @Override public void setSelectedJutsuSlot(int slot) { this.jutsuData.setSelectedJutsuSlot(this, slot); }
    @Override @Nullable public Identifier getSelectedJutsuId() { return this.jutsuData.getSelectedJutsuId(this); }
    @Override public String getActiveMissionId() { return this.missionData.getActiveMissionId(this); }
    @Override public void setActiveMissionId(String missionId) { this.missionData.setActiveMissionId(this, missionId); }
    @Override public int getMissionProgress() { return this.fields.missionProgress; }
    @Override public void setMissionProgress(int progress) { this.missionData.setMissionProgress(this, progress); }
    @Override public int getCompletedMissionsCount() { return this.fields.completedMissionsCount; }
    @Override public void setCompletedMissionsCount(int count) { this.missionData.setCompletedMissionsCount(this, count); }
    @Override public String getMissionStatus() { return this.missionData.getMissionStatus(this); }
    @Override public void setMissionStatus(String status) { this.missionData.setMissionStatus(this, status); }
    @Override public boolean acceptMission(NinjaMission mission) { return this.missionData.acceptMission(this, mission); }
    @Override public boolean incrementMissionProgress(int amount) { return this.missionData.incrementMissionProgress(this, amount); }
    @Override public void abandonMission() { this.missionData.abandonMission(this); }
    @Override public boolean claimMissionReward() { return this.missionData.claimMissionReward(this); }

    // --- INinjaData: Extended Progression & NBT ---
    @Override public boolean isKageHatEquipped() { return this.fields.kageHatEquipped; }
    @Override public void setKageHatEquipped(boolean equipped) { this.resourceData.setKageHatEquipped(this, equipped); }
    @Override public String getSummoningContract() { return this.progressionData.getSummoningContract(this); }
    @Override public void setSummoningContract(String contract) { this.progressionData.setSummoningContract(this, contract); }
    @Override public int getBossesDefeated() { return this.fields.bossesDefeated; }
    @Override public void setBossesDefeated(int count) { this.progressionData.setBossesDefeated(this, count); }
    @Override public int getSRankMissionsCompleted() { return this.fields.sRankMissionsCompleted; }
    @Override public void setSRankMissionsCompleted(int count) { this.progressionData.setSRankMissionsCompleted(this, count); }
    @Override public String getChakraNature() { return this.progressionData.getChakraNature(this); }
    @Override public void setChakraNature(String nature) { this.progressionData.setChakraNature(this, nature); }
    @Override public boolean isChakraNatureDiscovered() { return this.fields.chakraNatureDiscovered; }
    @Override public void setChakraNatureDiscovered(boolean discovered) { this.fields.setRawChakraNatureDiscovered(discovered); }
    @Override public boolean isOnboardingHintShown() { return this.fields.onboardingHintShown; }
    @Override public void setOnboardingHintShown(boolean shown) { this.fields.onboardingHintShown = shown; }
    public long getLastRationClaimTick() { return this.fields.lastRationClaimTick; }
    public void setLastRationClaimTick(long tick) { this.fields.lastRationClaimTick = tick; }

    @Override public void saveNBTData(CompoundTag compoundTag) { NinjaDataSerializer.serializeNBT(this, compoundTag); }
    @Override public void loadNBTData(CompoundTag compoundTag) {
        NinjaDataSerializer.deserializeNBT(this, compoundTag);
        recomputeDerivedVisualStages(false);
    }
    @Override public void serialize(ValueOutput output) { NinjaDataSerializer.serialize(this, output); }
    @Override public void deserialize(ValueInput input) {
        NinjaDataSerializer.deserialize(this, input);
        recomputeDerivedVisualStages(false);
    }
}
