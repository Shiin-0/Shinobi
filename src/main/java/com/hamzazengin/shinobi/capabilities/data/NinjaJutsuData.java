package com.hamzazengin.shinobi.capabilities.data;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaChannelAndEquipmentHelper;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaTickScheduler;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Manages jutsu unlocks (with parsed cache), mastery progression, equipped loadout slots,
 * active hand/toggle/channeled jutsu state, and delayed tick/cooldown scheduling for {@link NinjaData}.
 */
public class NinjaJutsuData {

    private final NinjaTickScheduler tickScheduler = new NinjaTickScheduler();

    private transient Set<Identifier> cachedUnlockedAbilities;
    private transient String cachedUnlockedJutsusSource;

    private boolean shimonPenaltyActive = false;

    public void initServerDefaults(NinjaData data) {
        data.setRawUnlockedJutsus("");
        data.setRawEquippedJutsus(";;;;;;;");
        data.setRawSelectedJutsuSlot(0);
        data.setActiveJutsusFlag(0);
    }

    public void initToggleData(NinjaData data) {
        data.setRawToggleAbilityData(new ToggleAbilityData());
    }

    public void reset(NinjaData data) {
        data.setRawUnlockedJutsus("");
        data.setRawEquippedJutsus(";;;;;;;");
        data.setRawSelectedJutsuSlot(0);
        data.getJutsuMasteryMap().clear();
        data.setActiveJutsusFlag(0);
        ToggleAbilityData toggleData = data.getRawToggleAbilityData();
        if (toggleData != null) {
            toggleData.clear();
        }
        this.tickScheduler.clear();
        clearActiveHandJutsu(data);
        data.setRawCurrentlyChanneled(null);
        data.setRawTicksChanneled(0);
        this.shimonPenaltyActive = false;
    }

    public void unlockAbility(NinjaData data, Identifier abilityId) {
        data.setRawUnlockedJutsus(NinjaMasteryHelper.unlockAbility(data.getRawUnlockedJutsus(), abilityId));
    }

    public void lockAbility(NinjaData data, Identifier abilityId) {
        data.setRawUnlockedJutsus(NinjaMasteryHelper.lockAbility(data, data.getRawUnlockedJutsus(), abilityId));
    }

    public Set<Identifier> getUnlockedAbilities(NinjaData data) {
        String raw = data.getRawUnlockedJutsus();
        String source = raw != null ? raw : "";
        if (this.cachedUnlockedAbilities == null || !source.equals(this.cachedUnlockedJutsusSource)) {
            this.cachedUnlockedAbilities = NinjaMasteryHelper.parseUnlockedAbilities(source);
            this.cachedUnlockedJutsusSource = source;
        }
        return this.cachedUnlockedAbilities;
    }

    public String getUnlockedJutsusString(NinjaData data) {
        String raw = data.getRawUnlockedJutsus();
        return raw != null ? raw : "";
    }

    public void setUnlockedJutsusString(NinjaData data, String jutsus) {
        data.setRawUnlockedJutsus(jutsus);
    }

    public void addMastery(NinjaData data, Identifier jutsuId, int amount) {
        int before = data.getMastery(jutsuId);
        NinjaMasteryHelper.addMastery(data.getJutsuMasteryMap(), jutsuId, amount);
        checkMasterJutsuMissionProgress(data, before, data.getMastery(jutsuId));
    }

    public void incrementJutsuMastery(NinjaData data, Identifier jutsuId, boolean isToggle) {
        int before = data.getMastery(jutsuId);
        boolean affinity = false;
        if (jutsuId != null) {
            try {
                Ability ability = ShinobiAbilities.getAbility(jutsuId);
                if (ability != null) {
                    affinity = ChakraNatureLogic.hasNatureBonus(data, ability);
                }
            } catch (Throwable ignored) {
                // ShinobiAbilities or registry may not be initialized in standalone unit tests
            }
        }
        NinjaMasteryHelper.incrementJutsuMastery(data.getJutsuMasteryMap(), jutsuId, isToggle, data.getClan(), affinity);
        checkMasterJutsuMissionProgress(data, before, data.getMastery(jutsuId));
    }

    private void checkMasterJutsuMissionProgress(NinjaData data, int beforeMastery, int afterMastery) {
        if (afterMastery <= beforeMastery) {
            return;
        }
        int tierBefore = NinjaMasteryHelper.getMasteryTier(beforeMastery);
        int tierAfter = NinjaMasteryHelper.getMasteryTier(afterMastery);
        if (tierAfter > tierBefore) {
            MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
            if (active != null
                    && active.targetType() == NinjaMission.TargetType.MASTER_JUTSU
                    && NinjaMission.MissionStatus.fromString(data.getMissionStatus()) == NinjaMission.MissionStatus.IN_PROGRESS) {
                data.incrementMissionProgress(1);
            }
        }
    }

    public ToggleAbilityData getToggleAbilityData(NinjaData data) {
        ToggleAbilityData toggleData = data.getRawToggleAbilityData();
        if (toggleData == null) {
            toggleData = new ToggleAbilityData();
            data.setRawToggleAbilityData(toggleData);
        }
        return toggleData;
    }

    public void updateServerData(NinjaData data, Player player, NinjaResourceData resourceData) {
        NinjaChannelAndEquipmentHelper.updateServerData(
                data, player, this.tickScheduler, resourceData.getStaminaRegenInfo(), resourceData.getChakraRegenInfo());
    }

    public void updateClientData(NinjaData data) {
        data.decrementClientActiveHandJutsuTicks();
    }

    public void scheduleDelayedTickEvent(Consumer<Player> consumer, int tickDelay) {
        this.tickScheduler.scheduleDelayedTickEvent(consumer, tickDelay);
    }

    public HashMap<String, CooldownTickEvent> getCooldownEvents() {
        return this.tickScheduler.getCooldownEvents();
    }

    public boolean isShimonPenaltyActive() {
        return this.shimonPenaltyActive;
    }

    public void setShimonPenaltyActive(boolean active) {
        this.shimonPenaltyActive = active;
    }

    public String getActiveHandJutsu(NinjaData data) {
        String raw = data.getRawActiveHandJutsu();
        return raw != null ? raw : "";
    }

    public void setActiveHandJutsu(NinjaData data, String jutsu, int ticks) {
        data.setRawActiveHandJutsu(jutsu);
        data.setRawActiveHandJutsuTicks(ticks);
    }

    public void clearActiveHandJutsu(NinjaData data) {
        data.setRawActiveHandJutsu("");
        data.setRawActiveHandJutsuTicks(0);
    }

    public boolean isJutsuActive(NinjaData data, int flag) {
        return (data.getActiveJutsusFlag() & flag) != 0;
    }

    public void setJutsuActive(NinjaData data, int flag, boolean active) {
        data.setActiveJutsusFlag(NinjaChannelAndEquipmentHelper.setJutsuActiveFlag(data.getActiveJutsusFlag(), flag, active));
    }

    @Nullable
    public Identifier getEquippedJutsu(NinjaData data, int slot) {
        return NinjaChannelAndEquipmentHelper.getEquippedJutsu(data.getRawEquippedJutsus(), slot);
    }

    public void setEquippedJutsu(NinjaData data, int slot, @Nullable Identifier abilityId) {
        data.setRawEquippedJutsus(NinjaChannelAndEquipmentHelper.setEquippedJutsu(data.getRawEquippedJutsus(), slot, abilityId));
    }

    public List<Identifier> getEquippedJutsusList(NinjaData data) {
        return NinjaChannelAndEquipmentHelper.getEquippedJutsusList(data.getRawEquippedJutsus());
    }

    public String getEquippedJutsusString(NinjaData data) {
        String raw = data.getRawEquippedJutsus();
        return raw != null ? raw : ";;;;;;;";
    }

    public void setEquippedJutsusString(NinjaData data, String serialized) {
        data.setRawEquippedJutsus(NinjaChannelAndEquipmentHelper.normalizeEquippedJutsusString(serialized));
    }

    public int getSelectedJutsuSlot(NinjaData data) {
        return NinjaChannelAndEquipmentHelper.clampSelectedJutsuSlot(data.getRawSelectedJutsuSlot());
    }

    public void setSelectedJutsuSlot(NinjaData data, int slot) {
        data.setRawSelectedJutsuSlot(NinjaChannelAndEquipmentHelper.clampSelectedJutsuSlot(slot));
    }

    @Nullable
    public Identifier getSelectedJutsuId(NinjaData data) {
        return getEquippedJutsu(data, getSelectedJutsuSlot(data));
    }
}
