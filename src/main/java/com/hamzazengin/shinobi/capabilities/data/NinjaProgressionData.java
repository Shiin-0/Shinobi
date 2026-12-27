package com.hamzazengin.shinobi.capabilities.data;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper;
import net.minecraft.resources.Identifier;

/**
 * Manages shinobi identity (clan, rank), combat/milestone counters, and summoning contract
 * for {@link NinjaData}.
 */
public class NinjaProgressionData {

    public void initServerDefaults(NinjaData data) {
        data.setRawClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi"));
        data.setClanLocked(false);
        data.setRawRank("ACADEMY_STUDENT");
        data.setRawChakraNature("");
        data.setChakraNatureDiscovered(false);
    }

    public void reset(NinjaData data) {
        data.setRawRank("ACADEMY_STUDENT");
        data.setRawClan(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi"));
        data.setClanLocked(false);
        data.setEnemiesDefeated(0);
        data.setRogueNinjasDefeated(0);
        data.setAkatsukiNinjasDefeated(0);
        data.setJutsusCastCount(0);
        data.setRawChakraNature("");
        data.setChakraNatureDiscovered(false);
        data.setRawSummoningContract("ninken");
        data.setRawBossesDefeated(0);
        data.setRawSRankMissionsCompleted(0);
    }

    public void setClan(NinjaData data, Identifier clan) {
        // Clan cannot be changed once locked by player
        if (data.isClanLocked()) {
            return;
        }
        data.setRawClan(clan);
    }

    public void forceSetClan(NinjaData data, Identifier clan) {
        data.setRawClan(clan);
        data.setClanLocked(true);
    }

    public String getRank(NinjaData data) {
        String rawRank = data.getRawRank();
        return rawRank != null ? rawRank : "ACADEMY_STUDENT";
    }

    public void setRank(NinjaData data, String rank, NinjaResourceData resourceData) {
        data.setRawRank(rank);
        // Clamp current stats if rank change adjusted max caps
        resourceData.clampToMax(data);
    }

    public int getEnemiesDefeated(NinjaData data) {
        return NinjaMasteryHelper.getEnemiesDefeated(getRank(data), data.getRawEnemiesDefeated());
    }

    public int getJutsusCastCount(NinjaData data) {
        return NinjaMasteryHelper.getJutsusCastCount(getRank(data), data.getRawJutsusCastCount());
    }

    public String getSummoningContract(NinjaData data) {
        String raw = data.getRawSummoningContract();
        return (raw == null || raw.isBlank()) ? "ninken" : raw;
    }

    public void setSummoningContract(NinjaData data, String contract) {
        data.setRawSummoningContract(contract);
    }

    public void setBossesDefeated(NinjaData data, int count) {
        data.setRawBossesDefeated(Math.max(0, count));
    }

    public void setSRankMissionsCompleted(NinjaData data, int count) {
        data.setRawSRankMissionsCompleted(Math.max(0, count));
    }

    public String getChakraNature(NinjaData data) {
        String raw = data.getRawChakraNature();
        return raw != null ? raw : "";
    }

    public void setChakraNature(NinjaData data, String nature) {
        data.setRawChakraNature(nature);
    }
}
