package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.capabilities.data.TrackedMasteryMap;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.network.sync.NinjaSyncFields;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Objects;

/**
 * Package-private container for the 33 encapsulated synced state fields of {@link NinjaData}
 * and their side-effect-free raw accessors with value-change dirty tracking.
 */
final class NinjaSyncedFields {

    private final NinjaSyncState syncState;

    // --- 33 Encapsulated Synced State Fields (ZERO public instance fields) ---
    float chakra;
    float stamina;
    float maxChakra;
    float maxStamina;
    @Nullable
    Identifier clan;
    boolean clanLocked;
    String rank = "ACADEMY_STUDENT";
    float chakraExp;
    float staminaExp;
    int enemiesDefeated;
    int rogueNinjasDefeated;
    int akatsukiNinjasDefeated;
    int jutsusCastCount;
    String unlockedJutsus = "";
    final TrackedMasteryMap jutsuMastery;
    String activeMissionId = "";
    int missionProgress;
    int completedMissionsCount;
    String missionStatus = "NONE";
    @Nullable
    Identifier currentlyChanneled;
    int ticksChanneled;
    ToggleAbilityData toggleAbilityData;
    String activeHandJutsu = "";
    int activeHandJutsuTicks;
    int activeJutsusFlag;
    boolean kageHatEquipped;
    String equippedJutsus = ";;;;;;;";
    int selectedJutsuSlot;
    String summoningContract = "ninken";
    int bossesDefeated;
    int sRankMissionsCompleted;
    String chakraNature = "";
    boolean chakraNatureDiscovered;
    boolean onboardingHintShown;
    long lastRationClaimTick = -1L;

    NinjaSyncedFields(NinjaSyncState syncState) {
        this.syncState = syncState;
        this.jutsuMastery = new TrackedMasteryMap(this::onMasteryChanged);
        this.toggleAbilityData = createTrackedToggleData();
    }

    private void onMasteryChanged() {
        this.syncState.markSelfDirty(NinjaSyncFields.SELF_JUTSU_MASTERY);
        this.syncState.recomputeDerivedVisualStages(this.jutsuMastery, true);
    }

    private ToggleAbilityData createTrackedToggleData() {
        ToggleAbilityData data = new ToggleAbilityData();
        attachToggleDirtyListener(data);
        return data;
    }

    private void attachToggleDirtyListener(@Nullable ToggleAbilityData data) {
        if (data != null) {
            data.setDirtyListener(() -> {
                this.syncState.markSelfDirty(NinjaSyncFields.SELF_TOGGLE_ABILITY_DATA);
                this.syncState.markPublicDirty(NinjaSyncFields.PUBLIC_TOGGLE_ABILITY_DATA);
            });
        }
    }

    String getRawRank() { return this.rank; }

    void setRawRank(@Nullable String rank) {
        String safe = rank != null ? rank : "ACADEMY_STUDENT";
        if (!Objects.equals(this.rank, safe)) {
            this.rank = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_RANK);
        }
    }

    void setRawChakra(float chakra) {
        if (Float.compare(this.chakra, chakra) != 0) {
            this.chakra = chakra;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CHAKRA);
        }
    }

    void setRawStamina(float stamina) {
        if (Float.compare(this.stamina, stamina) != 0) {
            this.stamina = stamina;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_STAMINA);
        }
    }

    float getRawMaxChakra() { return this.maxChakra; }

    void setRawMaxChakra(float maxChakra) {
        if (Float.compare(this.maxChakra, maxChakra) != 0) {
            this.maxChakra = maxChakra;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_MAX_CHAKRA);
        }
    }

    float getRawMaxStamina() { return this.maxStamina; }

    void setRawMaxStamina(float maxStamina) {
        if (Float.compare(this.maxStamina, maxStamina) != 0) {
            this.maxStamina = maxStamina;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_MAX_STAMINA);
        }
    }

    void setRawClan(@Nullable Identifier clan) {
        if (!Objects.equals(this.clan, clan)) {
            this.clan = clan;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CLAN);
        }
    }

    void setRawClanLocked(boolean locked) {
        if (this.clanLocked != locked) {
            this.clanLocked = locked;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CLAN_LOCKED);
        }
    }

    void setRawKageHatEquipped(boolean equipped) {
        if (this.kageHatEquipped != equipped) {
            this.kageHatEquipped = equipped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_KAGE_HAT_EQUIPPED);
        }
    }

    String getRawUnlockedJutsus() { return this.unlockedJutsus; }

    void setRawUnlockedJutsus(@Nullable String jutsus) {
        String safe = jutsus != null ? jutsus : "";
        if (!Objects.equals(this.unlockedJutsus, safe)) {
            this.unlockedJutsus = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_UNLOCKED_JUTSUS);
        }
    }

    String getRawEquippedJutsus() { return this.equippedJutsus; }

    void setRawEquippedJutsus(@Nullable String equipped) {
        String safe = equipped != null ? equipped : ";;;;;;;";
        if (!Objects.equals(this.equippedJutsus, safe)) {
            this.equippedJutsus = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_EQUIPPED_JUTSUS);
        }
    }

    int getRawSelectedJutsuSlot() { return this.selectedJutsuSlot; }

    void setRawSelectedJutsuSlot(int slot) {
        if (this.selectedJutsuSlot != slot) {
            this.selectedJutsuSlot = slot;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_SELECTED_JUTSU_SLOT);
        }
    }

    String getRawActiveMissionId() { return this.activeMissionId; }

    void setRawActiveMissionId(@Nullable String missionId) {
        String safe = missionId != null ? missionId : "";
        if (!Objects.equals(this.activeMissionId, safe)) {
            this.activeMissionId = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ACTIVE_MISSION_ID);
        }
    }

    void setRawMissionProgress(int progress) {
        if (this.missionProgress != progress) {
            this.missionProgress = progress;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_MISSION_PROGRESS);
        }
    }

    void setRawCompletedMissionsCount(int count) {
        if (this.completedMissionsCount != count) {
            this.completedMissionsCount = count;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_COMPLETED_MISSIONS);
        }
    }

    String getRawMissionStatus() { return this.missionStatus; }

    void setRawMissionStatus(@Nullable String status) {
        String safe = status != null ? status : "NONE";
        if (!Objects.equals(this.missionStatus, safe)) {
            this.missionStatus = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_MISSION_STATUS);
        }
    }

    String getRawSummoningContract() { return this.summoningContract; }

    void setRawSummoningContract(@Nullable String contract) {
        String safe = (contract == null || contract.isBlank()) ? "ninken" : contract;
        if (!Objects.equals(this.summoningContract, safe)) {
            this.summoningContract = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_SUMMONING_CONTRACT);
        }
    }

    void setRawBossesDefeated(int count) {
        if (this.bossesDefeated != count) {
            this.bossesDefeated = count;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_BOSSES_DEFEATED);
        }
    }

    void setRawSRankMissionsCompleted(int count) {
        if (this.sRankMissionsCompleted != count) {
            this.sRankMissionsCompleted = count;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_S_RANK_MISSIONS);
        }
    }

    String getRawChakraNature() { return this.chakraNature; }

    void setRawChakraNature(@Nullable String nature) {
        String safe = nature != null ? nature : "";
        if (!Objects.equals(this.chakraNature, safe)) {
            this.chakraNature = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CHAKRA_NATURE);
        }
    }

    void setRawChakraNatureDiscovered(boolean discovered) {
        if (this.chakraNatureDiscovered != discovered) {
            this.chakraNatureDiscovered = discovered;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_NATURE_DISCOVERED);
        }
    }

    void setRawChakraExp(float value) {
        if (Float.compare(this.chakraExp, value) != 0) {
            this.chakraExp = value;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CHAKRA_EXP);
        }
    }

    void setRawStaminaExp(float value) {
        if (Float.compare(this.staminaExp, value) != 0) {
            this.staminaExp = value;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_STAMINA_EXP);
        }
    }

    int getRawEnemiesDefeated() { return this.enemiesDefeated; }

    void setRawEnemiesDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.enemiesDefeated != clamped) {
            this.enemiesDefeated = clamped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ENEMIES_DEFEATED);
        }
    }

    void setRawRogueNinjasDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.rogueNinjasDefeated != clamped) {
            this.rogueNinjasDefeated = clamped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ROGUE_DEFEATED);
        }
    }

    void setRawAkatsukiNinjasDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.akatsukiNinjasDefeated != clamped) {
            this.akatsukiNinjasDefeated = clamped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_AKATSUKI_DEFEATED);
        }
    }

    int getRawJutsusCastCount() { return this.jutsusCastCount; }

    void setRawJutsusCastCount(int count) {
        int clamped = Math.max(0, count);
        if (this.jutsusCastCount != clamped) {
            this.jutsusCastCount = clamped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_JUTSUS_CAST);
        }
    }

    void setRawCurrentlyChanneled(@Nullable Identifier abilityId) {
        if (!Objects.equals(this.currentlyChanneled, abilityId)) {
            this.currentlyChanneled = abilityId;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_CURRENTLY_CHANNELED);
        }
    }

    void setRawTicksChanneled(int ticks) {
        if (this.ticksChanneled != ticks) {
            this.ticksChanneled = ticks;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_TICKS_CHANNELED);
        }
    }

    String getRawActiveHandJutsu() { return this.activeHandJutsu; }

    void setRawActiveHandJutsu(@Nullable String jutsu) {
        String safe = jutsu != null ? jutsu : "";
        if (!Objects.equals(this.activeHandJutsu, safe)) {
            this.activeHandJutsu = safe;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ACTIVE_HAND_JUTSU);
            this.syncState.markPublicDirty(NinjaSyncFields.PUBLIC_ACTIVE_HAND_JUTSU);
        }
    }

    void setRawActiveHandJutsuTicks(int ticks) {
        int clamped = Math.max(0, ticks);
        if (this.activeHandJutsuTicks != clamped) {
            this.activeHandJutsuTicks = clamped;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ACTIVE_HAND_TICKS);
        }
    }

    void setRawActiveJutsusFlag(int flag) {
        if (this.activeJutsusFlag != flag) {
            this.activeJutsusFlag = flag;
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_ACTIVE_JUTSUS_FLAG);
            this.syncState.markPublicDirty(NinjaSyncFields.PUBLIC_ACTIVE_JUTSUS_FLAG);
        }
    }

    void decrementClientActiveHandJutsuTicks() {
        if (this.activeHandJutsuTicks > 0) {
            this.activeHandJutsuTicks--;
            if (this.activeHandJutsuTicks <= 0) {
                this.activeHandJutsu = "";
            }
        }
    }

    ToggleAbilityData getRawToggleAbilityData() { return this.toggleAbilityData; }

    void setRawToggleAbilityData(@Nullable ToggleAbilityData data) {
        ToggleAbilityData next = data != null ? data : new ToggleAbilityData();
        attachToggleDirtyListener(next);
        boolean changed = !Objects.equals(this.toggleAbilityData, next);
        this.toggleAbilityData = next;
        if (changed) {
            this.syncState.markSelfDirty(NinjaSyncFields.SELF_TOGGLE_ABILITY_DATA);
            this.syncState.markPublicDirty(NinjaSyncFields.PUBLIC_TOGGLE_ABILITY_DATA);
        }
    }

    void replaceSyncedMasteryMap(@Nullable Map<Identifier, Integer> synced) {
        this.jutsuMastery.replaceSilently(synced);
        this.syncState.recomputeDerivedVisualStages(this.jutsuMastery, false);
    }
}
