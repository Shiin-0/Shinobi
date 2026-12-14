package com.hamzazengin.shinobi.capabilities;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Stateless helper for ninja mission lifecycle (accept, progress, abandon, claim reward, repeat cooldown).
 */
public final class MissionLogic {

    public static final long COOLDOWN_DC_RANK_TICKS = 2400L;
    public static final long COOLDOWN_BA_RANK_TICKS = 6000L;
    public static final long COOLDOWN_ELITE_RANK_TICKS = 12000L;

    private MissionLogic() {}

    public static long getMissionCooldownTicks(@Nullable MissionDefinition mission) {
        if (mission == null || mission.rankLabel() == null) {
            return COOLDOWN_DC_RANK_TICKS;
        }
        String norm = mission.rankLabel().trim().toUpperCase(Locale.ROOT);
        if (norm.startsWith("S") || norm.contains("ANBU") || norm.contains("KAGE")) {
            return COOLDOWN_ELITE_RANK_TICKS;
        }
        if (norm.startsWith("B") || norm.startsWith("A")) {
            return COOLDOWN_BA_RANK_TICKS;
        }
        return COOLDOWN_DC_RANK_TICKS;
    }

    public static boolean isMissionOnCooldown(@Nullable CompoundTag cooldownTag, @Nullable String missionId, long currentGameTime) {
        if (cooldownTag == null || missionId == null || missionId.isBlank()) {
            return false;
        }
        long unlockTime = cooldownTag.getLongOr(missionId, 0L);
        return unlockTime > currentGameTime;
    }

    public static long getRemainingCooldownSeconds(@Nullable CompoundTag cooldownTag, @Nullable String missionId, long currentGameTime) {
        if (cooldownTag == null || missionId == null || missionId.isBlank()) {
            return 0L;
        }
        long unlockTime = cooldownTag.getLongOr(missionId, 0L);
        long remainingTicks = unlockTime - currentGameTime;
        if (remainingTicks <= 0L) {
            return 0L;
        }
        return (remainingTicks + 19L) / 20L;
    }

    public static void recordMissionCooldown(@Nullable CompoundTag cooldownTag, @Nullable MissionDefinition mission, long currentGameTime) {
        if (cooldownTag == null || mission == null || mission.id().isBlank()) {
            return;
        }
        cooldownTag.putLong(mission.id(), currentGameTime + getMissionCooldownTicks(mission));
    }

    public static void setMissionProgress(NinjaData data, int progress) {
        if (data == null) return;
        int clamped = Math.max(0, progress);
        MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
        if (active != null && active.targetCount() > 0 && clamped >= active.targetCount()) {
            data.setRawMissionProgress(active.targetCount());
            data.setMissionStatus(NinjaMission.MissionStatus.COMPLETED.name());
        } else {
            data.setRawMissionProgress(clamped);
        }
    }

    public static boolean acceptMission(NinjaData data, NinjaMission mission) {
        if (data == null || mission == null) return false;
        MissionDefinition def = MissionDataManager.get(mission.getId());
        return acceptMission(data, def != null ? def : MissionDefinition.fromLegacy(mission));
    }

    public static boolean acceptMission(NinjaData data, MissionDefinition mission) {
        if (data == null || mission == null) return false;
        data.setActiveMissionId(mission.id());
        data.setRawMissionProgress(0);
        data.setMissionStatus(NinjaMission.MissionStatus.IN_PROGRESS.name());
        return true;
    }

    public static boolean incrementMissionProgress(NinjaData data, int amount) {
        if (data == null) return false;
        MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
        if (active == null || NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return false;
        }
        int next = Math.min(active.targetCount(), data.getMissionProgress() + Math.max(0, amount));
        data.setRawMissionProgress(next);
        if (active.targetCount() > 0 && next >= active.targetCount()) {
            data.setMissionStatus(NinjaMission.MissionStatus.COMPLETED.name());
            return true;
        }
        return false;
    }

    public static void abandonMission(NinjaData data) {
        if (data == null) return;
        data.setActiveMissionId("");
        data.setRawMissionProgress(0);
        data.setMissionStatus(NinjaMission.MissionStatus.NONE.name());
    }

    public static boolean claimMissionReward(NinjaData data) {
        return claimMissionReward(data, null);
    }

    public static boolean claimMissionReward(NinjaData data, @Nullable Player player) {
        if (data == null) return false;
        MissionDefinition active = MissionDataManager.get(data.getActiveMissionId());
        if (active == null) return false;
        boolean completedStatus = NinjaMission.MissionStatus.fromString(data.getMissionStatus()) == NinjaMission.MissionStatus.COMPLETED;
        boolean metCount = active.targetCount() > 0 && data.getMissionProgress() >= active.targetCount();
        if (!completedStatus && !metCount) {
            return false;
        }
        float reward = active.rewardXp();
        data.addChakraExp(reward * 0.5f);
        data.addStaminaExp(reward * 0.5f);
        data.setCompletedMissionsCount(data.getCompletedMissionsCount() + 1);
        if (active.rankLabel() != null && active.rankLabel().trim().toUpperCase(Locale.ROOT).startsWith("S")) {
            data.addSRankMissionCompleted();
        }

        if (player != null && !player.level().isClientSide()) {
            for (MissionDefinition.RewardItem rewardItem : active.rewardItems()) {
                BuiltInRegistries.ITEM.getOptional(rewardItem.itemId()).ifPresent(item -> {
                    int remaining = rewardItem.count();
                    int maxStack = Math.max(1, item.getDefaultMaxStackSize());
                    while (remaining > 0) {
                        int give = Math.min(remaining, maxStack);
                        player.getInventory().placeItemBackInInventory(new ItemStack(item, give), Prediction.SERVER_ONLY);
                        remaining -= give;
                    }
                });
            }
        }

        abandonMission(data);
        return true;
    }
}
