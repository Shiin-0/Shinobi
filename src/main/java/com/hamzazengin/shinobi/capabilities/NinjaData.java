package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.data.NinjaJutsuData;
import com.hamzazengin.shinobi.capabilities.data.NinjaMissionData;
import com.hamzazengin.shinobi.capabilities.data.NinjaProgressionData;
import com.hamzazengin.shinobi.capabilities.data.NinjaResourceData;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.network.sync.NinjaSyncFields;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Concrete {@link INinjaData} implementation with fully private field encapsulation,
 * O(1) self/public dirty-bitmask tracking, throttling snapshots, and modular sub-component delegation.
 */
public class NinjaData implements INinjaData {

    private static final Identifier SHARINGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "sharingan");

    private final NinjaResourceData resourceData = new NinjaResourceData();
    private final NinjaProgressionData progressionData = new NinjaProgressionData();
    private final NinjaJutsuData jutsuData = new NinjaJutsuData();
    private final NinjaMissionData missionData = new NinjaMissionData();

    // --- 33 Encapsulated Synced State Fields (ZERO public instance fields) ---
    private float chakra;
    private float stamina;
    private float maxChakra;
    private float maxStamina;
    @Nullable
    private Identifier clan;
    private boolean clanLocked;
    private String rank = "ACADEMY_STUDENT";
    private float chakraExp;
    private float staminaExp;
    private int enemiesDefeated;
    private int rogueNinjasDefeated;
    private int akatsukiNinjasDefeated;
    private int jutsusCastCount;
    private String unlockedJutsus = "";
    private final TrackedMasteryMap jutsuMastery = new TrackedMasteryMap();
    private String activeMissionId = "";
    private int missionProgress;
    private int completedMissionsCount;
    private String missionStatus = "NONE";
    @Nullable
    private Identifier currentlyChanneled;
    private int ticksChanneled;
    private ToggleAbilityData toggleAbilityData;
    private String activeHandJutsu = "";
    private int activeHandJutsuTicks;
    private int activeJutsusFlag;
    private boolean kageHatEquipped;
    private String equippedJutsus = ";;;;;;;";
    private int selectedJutsuSlot;
    private String summoningContract = "ninken";
    private int bossesDefeated;
    private int sRankMissionsCompleted;
    private String chakraNature = "";
    private boolean chakraNatureDiscovered;
    private long lastRationClaimTick = -1L;

    // --- Derived Public Visual Stages (privacy-preserving sync for remote observers) ---
    private byte syncedSharinganStage = 0;
    private byte syncedSageStage = 1;

    // --- Dirty-Bitmask & Sync Throttling State ---
    private long dirtySelfMask;
    private byte dirtyPublicMask;
    private boolean applyingSync;

    private float lastSyncedChakra;
    private float lastSyncedStamina;
    private int lastSyncedHandTicks;
    private long lastChakraSyncTick = Long.MIN_VALUE;
    private long lastStaminaSyncTick = Long.MIN_VALUE;
    private long lastTicksChanneledSyncTick = Long.MIN_VALUE;
    private long lastChakraExpSyncTick = Long.MIN_VALUE;
    private long lastStaminaExpSyncTick = Long.MIN_VALUE;
    private long lastHandTicksSyncTick = Long.MIN_VALUE;

    public NinjaData() {
        this(true);
    }

    public NinjaData(boolean isServer) {
        this.toggleAbilityData = createTrackedToggleData();
        if (isServer) {
            this.resourceData.initServerDefaults(this);
            this.progressionData.initServerDefaults(this);
            this.jutsuData.initServerDefaults(this);
            this.jutsuData.initToggleData(this);
            recomputeDerivedVisualStages(false);
        }
        clearAllDirty();
    }

    private ToggleAbilityData createTrackedToggleData() {
        ToggleAbilityData data = new ToggleAbilityData();
        attachToggleDirtyListener(data);
        return data;
    }

    private void attachToggleDirtyListener(@Nullable ToggleAbilityData data) {
        if (data != null) {
            data.setDirtyListener(() -> {
                markSelfDirty(NinjaSyncFields.SELF_TOGGLE_ABILITY_DATA);
                markPublicDirty(NinjaSyncFields.PUBLIC_TOGGLE_ABILITY_DATA);
            });
        }
    }

    // --- Static Helpers ---
    public static boolean isScrollRequiredJutsu(Identifier id) {
        return NinjaMasteryHelper.isScrollRequiredJutsu(id);
    }

    public static boolean isClanRestrictedJutsu(Identifier id) {
        return NinjaMasteryHelper.isClanRestrictedJutsu(id);
    }

    public static void applyDeathPenalty(INinjaData original, INinjaData future, boolean hasEighthGateToggle) {
        NinjaMasteryHelper.applyDeathPenalty(original, future, hasEighthGateToggle);
    }

    // --- Dirty-Bitmask & Sync Tracking API ---
    public void markSelfDirty(long bit) {
        if (!this.applyingSync) {
            this.dirtySelfMask |= (bit & NinjaSyncFields.ALL_SELF_MASK);
        }
    }

    public void markPublicDirty(byte bit) {
        if (!this.applyingSync) {
            this.dirtyPublicMask = (byte) ((this.dirtyPublicMask | bit) & NinjaSyncFields.ALL_PUBLIC_MASK);
        }
    }

    public long getDirtySelfMask() {
        return this.dirtySelfMask;
    }

    public byte getDirtyPublicMask() {
        return this.dirtyPublicMask;
    }

    public void clearSelfDirtyBits(long mask) {
        this.dirtySelfMask &= ~mask;
    }

    public void clearPublicDirtyBits(byte mask) {
        this.dirtyPublicMask = (byte) (this.dirtyPublicMask & ~mask);
    }

    public void clearAllDirty() {
        this.dirtySelfMask = 0L;
        this.dirtyPublicMask = 0;
    }

    public void runSyncApply(Runnable action) {
        if (action == null) {
            return;
        }
        boolean previous = this.applyingSync;
        this.applyingSync = true;
        try {
            action.run();
        } finally {
            this.applyingSync = previous;
        }
    }

    public void recomputeDerivedVisualStages(boolean markDirtyIfChanged) {
        int sharinganMastery = this.jutsuMastery.getOrDefault(SHARINGAN_ID, 0);
        byte nextSharingan = (byte) SharinganAbility.getStage(sharinganMastery).ordinal();
        if (this.syncedSharinganStage != nextSharingan) {
            this.syncedSharinganStage = nextSharingan;
            if (markDirtyIfChanged) {
                markPublicDirty(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
            }
        }

        int sageMastery = this.jutsuMastery.getOrDefault(SageModeHelper.SAGE_MODE_ID, 0);
        byte nextSage = (byte) SageModeHelper.clampStage(SageModeHelper.getSageStage(sageMastery));
        if (this.syncedSageStage != nextSage) {
            this.syncedSageStage = nextSage;
            if (markDirtyIfChanged) {
                markPublicDirty(NinjaSyncFields.PUBLIC_SAGE_STAGE);
            }
        }
    }

    public SharinganStage getSyncedSharinganStage() {
        SharinganStage[] stages = SharinganStage.values();
        int idx = this.syncedSharinganStage;
        if (idx < 0 || idx >= stages.length) {
            return SharinganStage.ONE_TOMOE;
        }
        return stages[idx];
    }

    public byte getSyncedSharinganStageOrdinal() {
        return this.syncedSharinganStage;
    }

    public void setRawSyncedSharinganStage(byte ordinal) {
        SharinganStage[] stages = SharinganStage.values();
        byte clamped = (ordinal >= 0 && ordinal < stages.length) ? ordinal : 0;
        if (this.syncedSharinganStage != clamped) {
            this.syncedSharinganStage = clamped;
            markPublicDirty(NinjaSyncFields.PUBLIC_SHARINGAN_STAGE);
        }
    }

    public int getSyncedSageStage() {
        return SageModeHelper.clampStage(this.syncedSageStage);
    }

    public byte getSyncedSageStageByte() {
        return (byte) SageModeHelper.clampStage(this.syncedSageStage);
    }

    public void setRawSyncedSageStage(byte stage) {
        byte clamped = (byte) SageModeHelper.clampStage(stage);
        if (this.syncedSageStage != clamped) {
            this.syncedSageStage = clamped;
            markPublicDirty(NinjaSyncFields.PUBLIC_SAGE_STAGE);
        }
    }

    public float getLastSyncedChakra() {
        return this.lastSyncedChakra;
    }

    public float getLastSyncedStamina() {
        return this.lastSyncedStamina;
    }

    public int getLastSyncedHandTicks() {
        return this.lastSyncedHandTicks;
    }

    public long getLastChakraSyncTick() {
        return this.lastChakraSyncTick;
    }

    public long getLastStaminaSyncTick() {
        return this.lastStaminaSyncTick;
    }

    public long getLastTicksChanneledSyncTick() {
        return this.lastTicksChanneledSyncTick;
    }

    public long getLastChakraExpSyncTick() {
        return this.lastChakraExpSyncTick;
    }

    public long getLastStaminaExpSyncTick() {
        return this.lastStaminaExpSyncTick;
    }

    public long getLastHandTicksSyncTick() {
        return this.lastHandTicksSyncTick;
    }

    public void recordSelfSyncSent(long sentMask, long currentTick) {
        if ((sentMask & NinjaSyncFields.SELF_CHAKRA) != 0L) {
            this.lastSyncedChakra = this.chakra;
            this.lastChakraSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_STAMINA) != 0L) {
            this.lastSyncedStamina = this.stamina;
            this.lastStaminaSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_TICKS_CHANNELED) != 0L) {
            this.lastTicksChanneledSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_CHAKRA_EXP) != 0L) {
            this.lastChakraExpSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_STAMINA_EXP) != 0L) {
            this.lastStaminaExpSyncTick = currentTick;
        }
        if ((sentMask & NinjaSyncFields.SELF_ACTIVE_HAND_TICKS) != 0L) {
            this.lastSyncedHandTicks = this.activeHandJutsuTicks;
            this.lastHandTicksSyncTick = currentTick;
        }
    }

    // --- Raw Accessors (side-effect-free on domain rules, value-change dirty tracking) ---
    public String getRawRank() {
        return this.rank;
    }

    public void setRawRank(@Nullable String rank) {
        String safe = rank != null ? rank : "ACADEMY_STUDENT";
        if (!Objects.equals(this.rank, safe)) {
            this.rank = safe;
            markSelfDirty(NinjaSyncFields.SELF_RANK);
        }
    }

    public void setRawChakra(float chakra) {
        if (Float.compare(this.chakra, chakra) != 0) {
            this.chakra = chakra;
            markSelfDirty(NinjaSyncFields.SELF_CHAKRA);
        }
    }

    public void setRawStamina(float stamina) {
        if (Float.compare(this.stamina, stamina) != 0) {
            this.stamina = stamina;
            markSelfDirty(NinjaSyncFields.SELF_STAMINA);
        }
    }

    public float getRawMaxChakra() {
        return this.maxChakra;
    }

    public void setRawMaxChakra(float maxChakra) {
        if (Float.compare(this.maxChakra, maxChakra) != 0) {
            this.maxChakra = maxChakra;
            markSelfDirty(NinjaSyncFields.SELF_MAX_CHAKRA);
        }
    }

    public float getRawMaxStamina() {
        return this.maxStamina;
    }

    public void setRawMaxStamina(float maxStamina) {
        if (Float.compare(this.maxStamina, maxStamina) != 0) {
            this.maxStamina = maxStamina;
            markSelfDirty(NinjaSyncFields.SELF_MAX_STAMINA);
        }
    }

    public void setRawClan(@Nullable Identifier clan) {
        if (!Objects.equals(this.clan, clan)) {
            this.clan = clan;
            markSelfDirty(NinjaSyncFields.SELF_CLAN);
        }
    }

    public void setRawKageHatEquipped(boolean equipped) {
        if (this.kageHatEquipped != equipped) {
            this.kageHatEquipped = equipped;
            markSelfDirty(NinjaSyncFields.SELF_KAGE_HAT_EQUIPPED);
        }
    }

    public String getRawUnlockedJutsus() {
        return this.unlockedJutsus;
    }

    public void setRawUnlockedJutsus(@Nullable String jutsus) {
        String safe = jutsus != null ? jutsus : "";
        if (!Objects.equals(this.unlockedJutsus, safe)) {
            this.unlockedJutsus = safe;
            markSelfDirty(NinjaSyncFields.SELF_UNLOCKED_JUTSUS);
        }
    }

    public String getRawEquippedJutsus() {
        return this.equippedJutsus;
    }

    public void setRawEquippedJutsus(@Nullable String equipped) {
        String safe = equipped != null ? equipped : ";;;;;;;";
        if (!Objects.equals(this.equippedJutsus, safe)) {
            this.equippedJutsus = safe;
            markSelfDirty(NinjaSyncFields.SELF_EQUIPPED_JUTSUS);
        }
    }

    public int getRawSelectedJutsuSlot() {
        return this.selectedJutsuSlot;
    }

    public void setRawSelectedJutsuSlot(int slot) {
        if (this.selectedJutsuSlot != slot) {
            this.selectedJutsuSlot = slot;
            markSelfDirty(NinjaSyncFields.SELF_SELECTED_JUTSU_SLOT);
        }
    }

    public String getRawActiveMissionId() {
        return this.activeMissionId;
    }

    public void setRawActiveMissionId(@Nullable String missionId) {
        String safe = missionId != null ? missionId : "";
        if (!Objects.equals(this.activeMissionId, safe)) {
            this.activeMissionId = safe;
            markSelfDirty(NinjaSyncFields.SELF_ACTIVE_MISSION_ID);
        }
    }

    public void setRawMissionProgress(int progress) {
        if (this.missionProgress != progress) {
            this.missionProgress = progress;
            markSelfDirty(NinjaSyncFields.SELF_MISSION_PROGRESS);
        }
    }

    public void setRawCompletedMissionsCount(int count) {
        if (this.completedMissionsCount != count) {
            this.completedMissionsCount = count;
            markSelfDirty(NinjaSyncFields.SELF_COMPLETED_MISSIONS);
        }
    }

    public String getRawMissionStatus() {
        return this.missionStatus;
    }

    public void setRawMissionStatus(@Nullable String status) {
        String safe = status != null ? status : "NONE";
        if (!Objects.equals(this.missionStatus, safe)) {
            this.missionStatus = safe;
            markSelfDirty(NinjaSyncFields.SELF_MISSION_STATUS);
        }
    }

    public String getRawSummoningContract() {
        return this.summoningContract;
    }

    public void setRawSummoningContract(@Nullable String contract) {
        String safe = (contract == null || contract.isBlank()) ? "ninken" : contract;
        if (!Objects.equals(this.summoningContract, safe)) {
            this.summoningContract = safe;
            markSelfDirty(NinjaSyncFields.SELF_SUMMONING_CONTRACT);
        }
    }

    public void setRawBossesDefeated(int count) {
        if (this.bossesDefeated != count) {
            this.bossesDefeated = count;
            markSelfDirty(NinjaSyncFields.SELF_BOSSES_DEFEATED);
        }
    }

    public void setRawSRankMissionsCompleted(int count) {
        if (this.sRankMissionsCompleted != count) {
            this.sRankMissionsCompleted = count;
            markSelfDirty(NinjaSyncFields.SELF_S_RANK_MISSIONS);
        }
    }

    public String getRawChakraNature() {
        return this.chakraNature;
    }

    public void setRawChakraNature(@Nullable String nature) {
        String safe = nature != null ? nature : "";
        if (!Objects.equals(this.chakraNature, safe)) {
            this.chakraNature = safe;
            markSelfDirty(NinjaSyncFields.SELF_CHAKRA_NATURE);
        }
    }

    public void setRawChakraRegenCooldown(int value) {
        this.resourceData.setRawChakraRegenCooldown(Math.max(0, value));
    }

    public void setRawChakraExp(float value) {
        if (Float.compare(this.chakraExp, value) != 0) {
            this.chakraExp = value;
            markSelfDirty(NinjaSyncFields.SELF_CHAKRA_EXP);
        }
    }

    public void setRawStaminaExp(float value) {
        if (Float.compare(this.staminaExp, value) != 0) {
            this.staminaExp = value;
            markSelfDirty(NinjaSyncFields.SELF_STAMINA_EXP);
        }
    }

    public int getRawEnemiesDefeated() {
        return this.enemiesDefeated;
    }

    public int getRawJutsusCastCount() {
        return this.jutsusCastCount;
    }

    public void setRawCurrentlyChanneled(@Nullable Identifier abilityId) {
        if (!Objects.equals(this.currentlyChanneled, abilityId)) {
            this.currentlyChanneled = abilityId;
            markSelfDirty(NinjaSyncFields.SELF_CURRENTLY_CHANNELED);
        }
    }

    public void setRawTicksChanneled(int ticks) {
        if (this.ticksChanneled != ticks) {
            this.ticksChanneled = ticks;
            markSelfDirty(NinjaSyncFields.SELF_TICKS_CHANNELED);
        }
    }

    public String getRawActiveHandJutsu() {
        return this.activeHandJutsu;
    }

    public void setRawActiveHandJutsu(@Nullable String jutsu) {
        String safe = jutsu != null ? jutsu : "";
        if (!Objects.equals(this.activeHandJutsu, safe)) {
            this.activeHandJutsu = safe;
            markSelfDirty(NinjaSyncFields.SELF_ACTIVE_HAND_JUTSU);
            markPublicDirty(NinjaSyncFields.PUBLIC_ACTIVE_HAND_JUTSU);
        }
    }

    public void setRawActiveHandJutsuTicks(int ticks) {
        int clamped = Math.max(0, ticks);
        if (this.activeHandJutsuTicks != clamped) {
            this.activeHandJutsuTicks = clamped;
            markSelfDirty(NinjaSyncFields.SELF_ACTIVE_HAND_TICKS);
        }
    }

    public void decrementClientActiveHandJutsuTicks() {
        if (this.activeHandJutsuTicks > 0) {
            this.activeHandJutsuTicks--;
            if (this.activeHandJutsuTicks <= 0) {
                this.activeHandJutsu = "";
            }
        }
    }

    public ToggleAbilityData getRawToggleAbilityData() {
        return this.toggleAbilityData;
    }

    public void setRawToggleAbilityData(@Nullable ToggleAbilityData data) {
        ToggleAbilityData next = data != null ? data : new ToggleAbilityData();
        attachToggleDirtyListener(next);
        boolean changed = !Objects.equals(this.toggleAbilityData, next);
        this.toggleAbilityData = next;
        if (changed) {
            markSelfDirty(NinjaSyncFields.SELF_TOGGLE_ABILITY_DATA);
            markPublicDirty(NinjaSyncFields.PUBLIC_TOGGLE_ABILITY_DATA);
        }
    }

    public void replaceSyncedMasteryMap(@Nullable Map<Identifier, Integer> synced) {
        this.jutsuMastery.replaceSilently(synced);
        recomputeDerivedVisualStages(false);
    }

    public void updateClientData() {
        this.jutsuData.updateClientData(this);
    }

    // --- INinjaData: Resources & Regeneration ---
    @Override
    public float getChakra() {
        return this.chakra;
    }

    @Override
    public float getMaxChakra() {
        return this.resourceData.getMaxChakra(this);
    }

    @Override
    public float getBaseMaxChakra() {
        return this.maxChakra;
    }

    @Override
    public float getStamina() {
        return this.stamina;
    }

    @Override
    public float getMaxStamina() {
        return this.resourceData.getMaxStamina(this);
    }

    @Override
    public float getBaseMaxStamina() {
        return this.maxStamina;
    }

    @Override
    public void setChakra(float chakra) {
        this.resourceData.setChakra(this, chakra);
    }

    @Override
    public void setStamina(float stamina) {
        this.resourceData.setStamina(this, stamina);
    }

    @Override
    public void setMaxChakra(float amount) {
        setBaseMaxChakra(amount);
    }

    @Override
    public void setMaxStamina(float amount) {
        setBaseMaxStamina(amount);
    }

    @Override
    public void setBaseMaxChakra(float amount) {
        this.resourceData.setBaseMaxChakra(this, amount);
    }

    @Override
    public void setBaseMaxStamina(float amount) {
        this.resourceData.setBaseMaxStamina(this, amount);
    }

    @Override
    public void useChakra(float amount, int cooldown) {
        this.resourceData.useChakra(this, amount, cooldown);
    }

    @Override
    public void useStamina(float amount, int cooldown) {
        this.resourceData.useStamina(this, amount, cooldown);
    }

    @Override
    public void addChakra(float amount) {
        setChakra(this.chakra + amount);
    }

    @Override
    public void addStamina(float amount) {
        setStamina(this.stamina + amount);
    }

    @Override
    public void lockChakraRegen(int ticks) {
        this.resourceData.lockChakraRegen(ticks);
    }

    @Override
    public int getChakraRegenCooldown() {
        return this.resourceData.getChakraRegenCooldown();
    }

    @Override
    public boolean isChakraRegenLocked() {
        return this.resourceData.isChakraRegenLocked();
    }

    @Override
    public float getChakraExp() {
        return this.chakraExp;
    }

    @Override
    public void addChakraExp(float amount) {
        if (amount > 0.0f) {
            setChakraExp(this.chakraExp + amount);
        }
    }

    @Override
    public void setChakraExp(float amount) {
        this.resourceData.setChakraExp(this, amount);
    }

    @Override
    public float getStaminaExp() {
        return this.staminaExp;
    }

    @Override
    public void addStaminaExp(float amount) {
        if (amount > 0.0f) {
            setStaminaExp(this.staminaExp + amount);
        }
    }

    @Override
    public void setStaminaExp(float amount) {
        this.resourceData.setStaminaExp(this, amount);
    }

    @Override
    public boolean isCreativeMode() {
        return this.resourceData.isCreativeMode();
    }

    @Override
    public void setCreativeMode(boolean creative) {
        this.resourceData.setCreativeMode(creative);
    }

    // --- INinjaData: Clan, Rank & Combat Stats ---
    @Override
    @Nullable
    public Identifier getClan() {
        return this.clan;
    }

    @Override
    public void setClan(Identifier clan) {
        this.progressionData.setClan(this, clan);
    }

    @Override
    public void forceSetClan(Identifier clan) {
        this.progressionData.forceSetClan(this, clan);
    }

    @Override
    public boolean isClanLocked() {
        return this.clanLocked;
    }

    @Override
    public void setClanLocked(boolean locked) {
        if (this.clanLocked != locked) {
            this.clanLocked = locked;
            markSelfDirty(NinjaSyncFields.SELF_CLAN_LOCKED);
        }
    }

    @Override
    public String getRank() {
        return this.progressionData.getRank(this);
    }

    @Override
    public void setRank(String rank) {
        this.progressionData.setRank(this, rank, this.resourceData);
    }

    @Override
    public int getEnemiesDefeated() {
        return this.progressionData.getEnemiesDefeated(this);
    }

    @Override
    public void addEnemyDefeated() {
        NinjaMasteryHelper.addEnemyDefeated(this);
    }

    @Override
    public void setEnemiesDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.enemiesDefeated != clamped) {
            this.enemiesDefeated = clamped;
            markSelfDirty(NinjaSyncFields.SELF_ENEMIES_DEFEATED);
        }
    }

    @Override
    public int getRogueNinjasDefeated() {
        return this.rogueNinjasDefeated;
    }

    @Override
    public void addRogueNinjaDefeated() {
        setRogueNinjasDefeated(this.rogueNinjasDefeated + 1);
    }

    @Override
    public void setRogueNinjasDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.rogueNinjasDefeated != clamped) {
            this.rogueNinjasDefeated = clamped;
            markSelfDirty(NinjaSyncFields.SELF_ROGUE_DEFEATED);
        }
    }

    @Override
    public int getAkatsukiNinjasDefeated() {
        return this.akatsukiNinjasDefeated;
    }

    @Override
    public void addAkatsukiNinjaDefeated() {
        setAkatsukiNinjasDefeated(this.akatsukiNinjasDefeated + 1);
    }

    @Override
    public void setAkatsukiNinjasDefeated(int count) {
        int clamped = Math.max(0, count);
        if (this.akatsukiNinjasDefeated != clamped) {
            this.akatsukiNinjasDefeated = clamped;
            markSelfDirty(NinjaSyncFields.SELF_AKATSUKI_DEFEATED);
        }
    }

    @Override
    public int getJutsusCastCount() {
        return this.progressionData.getJutsusCastCount(this);
    }

    @Override
    public void addJutsuCast() {
        NinjaMasteryHelper.addJutsuCast(this);
    }

    @Override
    public void setJutsusCastCount(int count) {
        int clamped = Math.max(0, count);
        if (this.jutsusCastCount != clamped) {
            this.jutsusCastCount = clamped;
            markSelfDirty(NinjaSyncFields.SELF_JUTSUS_CAST);
        }
    }

    @Override
    public boolean canRankUp() {
        return NinjaMasteryHelper.canRankUp(this);
    }

    @Override
    public boolean rankUp() {
        return NinjaMasteryHelper.rankUp(this);
    }

    @Override
    public void resetData() {
        this.progressionData.reset(this);
        this.resourceData.reset(this);
        this.jutsuData.reset(this);
        this.missionData.reset(this);
        clearActiveHandJutsu();
        setRawCurrentlyChanneled(null);
        setRawTicksChanneled(0);
        setRawKageHatEquipped(false);
        setRawSummoningContract("ninken");
        setRawBossesDefeated(0);
        setRawSRankMissionsCompleted(0);
        setShimonPenaltyActive(false);
        recomputeDerivedVisualStages(true);
    }

    // --- INinjaData: Jutsu Unlocks & Mastery ---
    @Override
    public boolean isAbilityUnlocked(Ability ability) {
        return NinjaMasteryHelper.isAbilityUnlocked(this, ability);
    }

    @Override
    public boolean isAbilityUnlocked(Identifier abilityId) {
        return NinjaMasteryHelper.isAbilityUnlocked(this, abilityId);
    }

    @Override
    public void unlockAbility(Identifier abilityId) {
        this.jutsuData.unlockAbility(this, abilityId);
    }

    @Override
    public void lockAbility(Identifier abilityId) {
        this.jutsuData.lockAbility(this, abilityId);
    }

    @Override
    public Set<Identifier> getUnlockedAbilities() {
        return this.jutsuData.getUnlockedAbilities(this);
    }

    @Override
    public String getUnlockedJutsusString() {
        return this.jutsuData.getUnlockedJutsusString(this);
    }

    @Override
    public void setUnlockedJutsusString(String jutsus) {
        this.jutsuData.setUnlockedJutsusString(this, jutsus);
    }

    @Override
    public Map<Identifier, Integer> getJutsuMasteryMap() {
        return this.jutsuMastery;
    }

    @Override
    public int getMastery(Identifier jutsuId) {
        return NinjaMasteryHelper.getMastery(this.jutsuMastery, jutsuId);
    }

    @Override
    public void setMastery(Identifier jutsuId, int amount) {
        NinjaMasteryHelper.setMastery(this.jutsuMastery, jutsuId, amount);
    }

    @Override
    public void addMastery(Identifier jutsuId, int amount) {
        this.jutsuData.addMastery(this, jutsuId, amount);
    }

    @Override
    public void incrementJutsuMastery(Identifier jutsuId, boolean isToggle) {
        this.jutsuData.incrementJutsuMastery(this, jutsuId, isToggle);
    }

    // --- INinjaData: Cooldowns, Channeling, Toggles, Hand Jutsu & Flags ---
    @Override
    public HashMap<String, CooldownTickEvent> getCooldownEvents() {
        return this.jutsuData.getCooldownEvents();
    }

    @Override
    @Nullable
    public Identifier getCurrentlyChanneledAbility() {
        return this.currentlyChanneled;
    }

    @Override
    public int getCurrentlyChanneledTicks() {
        return this.ticksChanneled;
    }

    @Override
    public void setCurrentlyChanneledAbility(Player player, @Nullable Ability ability) {
        NinjaChannelAndEquipmentHelper.setCurrentlyChanneledAbility(this, player, ability);
    }

    @Override
    public ToggleAbilityData getToggleAbilityData() {
        return this.jutsuData.getToggleAbilityData(this);
    }

    @Override
    public void updateServerData(Player player) {
        this.jutsuData.updateServerData(this, player, this.resourceData);
    }

    @Override
    public void scheduleDelayedTickEvent(Consumer<Player> consumer, int tickDelay) {
        this.jutsuData.scheduleDelayedTickEvent(consumer, tickDelay);
    }

    @Override
    public String getActiveHandJutsu() {
        return this.jutsuData.getActiveHandJutsu(this);
    }

    @Override
    public int getActiveHandJutsuTicks() {
        return this.activeHandJutsuTicks;
    }

    @Override
    public void setActiveHandJutsu(String jutsu, int ticks) {
        this.jutsuData.setActiveHandJutsu(this, jutsu, ticks);
    }

    @Override
    public void clearActiveHandJutsu() {
        this.jutsuData.clearActiveHandJutsu(this);
    }

    @Override
    public boolean isShimonPenaltyActive() {
        return this.jutsuData.isShimonPenaltyActive();
    }

    @Override
    public void setShimonPenaltyActive(boolean active) {
        this.jutsuData.setShimonPenaltyActive(active);
    }

    @Override
    public int getActiveJutsusFlag() {
        return this.activeJutsusFlag;
    }

    @Override
    public void setActiveJutsusFlag(int flag) {
        if (this.activeJutsusFlag != flag) {
            this.activeJutsusFlag = flag;
            markSelfDirty(NinjaSyncFields.SELF_ACTIVE_JUTSUS_FLAG);
            markPublicDirty(NinjaSyncFields.PUBLIC_ACTIVE_JUTSUS_FLAG);
        }
    }

    @Override
    public boolean isJutsuActive(int flag) {
        return this.jutsuData.isJutsuActive(this, flag);
    }

    @Override
    public void setJutsuActive(int flag, boolean active) {
        this.jutsuData.setJutsuActive(this, flag, active);
    }

    // --- INinjaData: 8-Slot Jutsu Wheel & Missions ---
    @Override
    @Nullable
    public Identifier getEquippedJutsu(int slot) {
        return this.jutsuData.getEquippedJutsu(this, slot);
    }

    @Override
    public void setEquippedJutsu(int slot, @Nullable Identifier abilityId) {
        this.jutsuData.setEquippedJutsu(this, slot, abilityId);
    }

    @Override
    public List<Identifier> getEquippedJutsusList() {
        return this.jutsuData.getEquippedJutsusList(this);
    }

    @Override
    public String getEquippedJutsusString() {
        return this.jutsuData.getEquippedJutsusString(this);
    }

    @Override
    public void setEquippedJutsusString(String serialized) {
        this.jutsuData.setEquippedJutsusString(this, serialized);
    }

    @Override
    public int getSelectedJutsuSlot() {
        return this.jutsuData.getSelectedJutsuSlot(this);
    }

    @Override
    public void setSelectedJutsuSlot(int slot) {
        this.jutsuData.setSelectedJutsuSlot(this, slot);
    }

    @Override
    @Nullable
    public Identifier getSelectedJutsuId() {
        return this.jutsuData.getSelectedJutsuId(this);
    }

    @Override
    public String getActiveMissionId() {
        return this.missionData.getActiveMissionId(this);
    }

    @Override
    public void setActiveMissionId(String missionId) {
        this.missionData.setActiveMissionId(this, missionId);
    }

    @Override
    public int getMissionProgress() {
        return this.missionProgress;
    }

    @Override
    public void setMissionProgress(int progress) {
        this.missionData.setMissionProgress(this, progress);
    }

    @Override
    public int getCompletedMissionsCount() {
        return this.completedMissionsCount;
    }

    @Override
    public void setCompletedMissionsCount(int count) {
        this.missionData.setCompletedMissionsCount(this, count);
    }

    @Override
    public String getMissionStatus() {
        return this.missionData.getMissionStatus(this);
    }

    @Override
    public void setMissionStatus(String status) {
        this.missionData.setMissionStatus(this, status);
    }

    @Override
    public boolean acceptMission(NinjaMission mission) {
        return this.missionData.acceptMission(this, mission);
    }

    @Override
    public boolean incrementMissionProgress(int amount) {
        return this.missionData.incrementMissionProgress(this, amount);
    }

    @Override
    public void abandonMission() {
        this.missionData.abandonMission(this);
    }

    @Override
    public boolean claimMissionReward() {
        return this.missionData.claimMissionReward(this);
    }

    // --- INinjaData: Extended Progression & NBT ---
    @Override
    public boolean isKageHatEquipped() {
        return this.kageHatEquipped;
    }

    @Override
    public void setKageHatEquipped(boolean equipped) {
        this.resourceData.setKageHatEquipped(this, equipped);
    }

    @Override
    public String getSummoningContract() {
        return this.progressionData.getSummoningContract(this);
    }

    @Override
    public void setSummoningContract(String contract) {
        this.progressionData.setSummoningContract(this, contract);
    }

    @Override
    public int getBossesDefeated() {
        return this.bossesDefeated;
    }

    @Override
    public void setBossesDefeated(int count) {
        this.progressionData.setBossesDefeated(this, count);
    }

    @Override
    public int getSRankMissionsCompleted() {
        return this.sRankMissionsCompleted;
    }

    @Override
    public void setSRankMissionsCompleted(int count) {
        this.progressionData.setSRankMissionsCompleted(this, count);
    }

    @Override
    public String getChakraNature() {
        return this.progressionData.getChakraNature(this);
    }

    @Override
    public void setChakraNature(String nature) {
        this.progressionData.setChakraNature(this, nature);
    }

    @Override
    public boolean isChakraNatureDiscovered() {
        return this.chakraNatureDiscovered;
    }

    @Override
    public void setChakraNatureDiscovered(boolean discovered) {
        if (this.chakraNatureDiscovered != discovered) {
            this.chakraNatureDiscovered = discovered;
            markSelfDirty(NinjaSyncFields.SELF_NATURE_DISCOVERED);
        }
    }

    public long getLastRationClaimTick() {
        return this.lastRationClaimTick;
    }

    public void setLastRationClaimTick(long tick) {
        this.lastRationClaimTick = tick;
    }

    @Override
    public void saveNBTData(CompoundTag compoundTag) {
        NinjaDataSerializer.serializeNBT(this, compoundTag);
    }

    @Override
    public void loadNBTData(CompoundTag compoundTag) {
        NinjaDataSerializer.deserializeNBT(this, compoundTag);
        recomputeDerivedVisualStages(false);
    }

    @Override
    public void serialize(ValueOutput output) {
        NinjaDataSerializer.serialize(this, output);
    }

    @Override
    public void deserialize(ValueInput input) {
        NinjaDataSerializer.deserialize(this, input);
        recomputeDerivedVisualStages(false);
    }

    private final class TrackedMasteryMap extends HashMap<Identifier, Integer> {

        private void onMutation() {
            markSelfDirty(NinjaSyncFields.SELF_JUTSU_MASTERY);
            recomputeDerivedVisualStages(true);
        }

        void replaceSilently(@Nullable Map<Identifier, Integer> source) {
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
                onMutation();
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
                onMutation();
            }
        }

        @Override
        public Integer remove(Object key) {
            if (!containsKey(key)) {
                return null;
            }
            Integer removed = super.remove(key);
            onMutation();
            return removed;
        }

        @Override
        public boolean remove(Object key, Object value) {
            boolean removed = super.remove(key, value);
            if (removed) {
                onMutation();
            }
            return removed;
        }

        @Override
        public void clear() {
            if (!isEmpty()) {
                super.clear();
                onMutation();
            }
        }

        @Override
        public Integer replace(Identifier key, Integer value) {
            if (!containsKey(key)) {
                return null;
            }
            Integer prev = super.replace(key, value);
            if (!Objects.equals(prev, value)) {
                onMutation();
            }
            return prev;
        }

        @Override
        public boolean replace(Identifier key, Integer oldValue, Integer newValue) {
            boolean replaced = super.replace(key, oldValue, newValue);
            if (replaced && !Objects.equals(oldValue, newValue)) {
                onMutation();
            }
            return replaced;
        }

        @Override
        public Integer computeIfAbsent(Identifier key, Function<? super Identifier, ? extends Integer> mappingFunction) {
            boolean existed = containsKey(key);
            Integer result = super.computeIfAbsent(key, mappingFunction);
            if (!existed && containsKey(key)) {
                onMutation();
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
                onMutation();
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
                onMutation();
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
                onMutation();
            }
            return result;
        }
    }
}
