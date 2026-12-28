package com.hamzazengin.shinobi.village;

import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.ShinobiVillagerEntity;
import com.hamzazengin.shinobi.entity.mob.VillageNinjaEntity;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientVillageEntryPacket;
import com.hamzazengin.shinobi.network.s2c.ClientVillageReputationSyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.UUID;

/**
 * Central server-side service coordinating village reputation mutations,
 * mission source tracking, anti-farm rules, NPC reactions, and S2C sync packets.
 */
public final class VillageReputationService {

    public static final int DEFENSE_KILL_ROGUE = 10;
    public static final int DEFENSE_KILL_AKATSUKI = 25;
    public static final int NPC_ATTACK_PENALTY = -15;
    public static final int NPC_KILL_PENALTY = -60;
    public static final int SENSEI_ATTACK_PENALTY = -25;
    public static final int SENSEI_KILL_PENALTY = -80;

    private static final VillageReputationTracker TRACKER = new VillageReputationTracker();

    private VillageReputationService() {
    }

    public static VillageReputationTracker getTracker() {
        return TRACKER;
    }

    public static int getMissionReputationReward(@Nullable String rankLabel) {
        if (rankLabel == null || rankLabel.isBlank()) {
            return 25;
        }
        String norm = rankLabel.trim().toUpperCase(Locale.ROOT);
        if (norm.startsWith("S") || norm.contains("ANBU") || norm.contains("KAGE")) {
            return 80;
        }
        if (norm.startsWith("A")) {
            return 60;
        }
        if (norm.startsWith("B")) {
            return 45;
        }
        if (norm.startsWith("C")) {
            return 35;
        }
        return 25;
    }

    public static VillageReputationData getData(Player player) {
        return player.getData(NinjaCapabilityHandler.VILLAGE_REPUTATION);
    }

    public static int getScore(Player player, ShinobiVillage village) {
        return getData(player).getScore(village);
    }

    public static VillageReputationTier getTier(Player player, ShinobiVillage village) {
        return getData(player).getTier(village);
    }

    public static void syncToPlayer(ServerPlayer player) {
        syncToPlayer(player, "", 0);
    }

    public static void syncToPlayer(ServerPlayer player, String changedVillageId, int delta) {
        VillageReputationData data = getData(player);
        PacketHandler.sendToPlayer(
                new ClientVillageReputationSyncPacket(data.getAllScores(), changedVillageId, delta),
                player
        );
    }

    public static VillageReputationData.MutationResult setReputation(ServerPlayer player,
                                                                     ShinobiVillage village,
                                                                     int score,
                                                                     boolean notifyFeedback) {
        VillageReputationData data = getData(player);
        VillageReputationData.MutationResult result = data.setScore(village, score);
        syncToPlayer(player, village.getId(), result.actualDelta());
        if (!result.newTier().isHostile()) {
            clearVillageAggroForPlayer(player, village);
        }
        if (notifyFeedback && result.tierChanged()) {
            notifyTierChange(player, result);
        }
        return result;
    }

    public static VillageReputationData.MutationResult modifyReputation(ServerPlayer player,
                                                                        ShinobiVillage village,
                                                                        int delta,
                                                                        boolean notifyFeedback) {
        VillageReputationData data = getData(player);
        VillageReputationData.MutationResult result = data.addScore(village, delta);
        if (result.changed()) {
            syncToPlayer(player, village.getId(), result.actualDelta());
            if (!result.newTier().isHostile()) {
                clearVillageAggroForPlayer(player, village);
            }
            if (notifyFeedback && result.tierChanged()) {
                notifyTierChange(player, result);
            }
        }
        return result;
    }

    public static void clearVillageAggroForPlayer(ServerPlayer player, ShinobiVillage village) {
        ServerLevel level = player.level();
        net.minecraft.world.phys.AABB box = player.getBoundingBox().inflate(64.0D);
        for (VillageNinjaEntity guard : level.getEntitiesOfClass(VillageNinjaEntity.class, box)) {
            if (ShinobiVillage.fromVillageType(guard.getVillageType()) == village) {
                if (player.equals(guard.getTarget())) {
                    guard.setTarget(null);
                }
                if (player.equals(guard.getLastHurtByMob())) {
                    guard.setLastHurtByMob(null);
                }
            }
        }
        for (com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity sensei
                : level.getEntitiesOfClass(com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity.class, box)) {
            if (sensei.getVillage() == village) {
                if (player.equals(sensei.getTarget())) {
                    sensei.setTarget(null);
                }
                if (player.equals(sensei.getLastHurtByMob())) {
                    sensei.setLastHurtByMob(null);
                }
            }
        }
    }

    public static void onMissionAccepted(ServerPlayer player) {
        ShinobiVillage village = VillageRegionHelper.findVillageAt(player.level(), player.blockPosition());
        getData(player).setActiveMissionSourceVillage(village);
    }

    public static void onMissionAbandoned(ServerPlayer player) {
        getData(player).setActiveMissionSourceVillage(null);
    }

    public static void onMissionCompleted(ServerPlayer player, @Nullable String rankLabel) {
        VillageReputationData data = getData(player);
        ShinobiVillage source = data.getActiveMissionSourceVillage();
        data.setActiveMissionSourceVillage(null);

        ShinobiVillage targetVillage = source != null
                ? source
                : VillageRegionHelper.findVillageAt(player.level(), player.blockPosition());
        if (targetVillage == null) {
            return;
        }
        int reward = getMissionReputationReward(rankLabel);
        modifyReputation(player, targetVillage, reward, true);
    }

    public static void onEntityDamaged(ServerPlayer attacker, LivingEntity target) {
        if (attacker.isCreative() || attacker.isSpectator()) {
            return;
        }
        ShinobiVillage village = resolveVillageForNpc(target);
        if (village == null) {
            return;
        }
        long gameTime = attacker.level().getGameTime();
        if (!TRACKER.tryConsumeAttackPenaltyDebounce(attacker.getUUID(), target.getId(), gameTime)) {
            return;
        }
        int penalty = (target instanceof com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity)
                ? SENSEI_ATTACK_PENALTY
                : NPC_ATTACK_PENALTY;
        modifyReputation(attacker, village, penalty, true);
    }

    public static void onEntityKilled(ServerPlayer killer, LivingEntity victim) {
        if (killer.isCreative() || killer.isSpectator()) {
            return;
        }
        ShinobiVillage npcVillage = resolveVillageForNpc(victim);
        if (npcVillage != null) {
            int penalty = (victim instanceof com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity)
                    ? SENSEI_KILL_PENALTY
                    : NPC_KILL_PENALTY;
            modifyReputation(killer, npcVillage, penalty, true);
            return;
        }

        int defenseReward = 0;
        if (victim instanceof AkatsukiNinjaEntity) {
            defenseReward = DEFENSE_KILL_AKATSUKI;
        } else if (victim instanceof RogueNinjaEntity) {
            defenseReward = DEFENSE_KILL_ROGUE;
        }
        if (defenseReward <= 0) {
            return;
        }

        ServerLevel level = killer.level();
        ShinobiVillage defenseVillage = VillageRegionHelper.findVillageAtOrWithinBuffer(
                level, victim.blockPosition(), VillageRegionHelper.DEFAULT_DEFENSE_BUFFER_BLOCKS);
        if (defenseVillage == null) {
            return;
        }
        int allowed = TRACKER.consumeDefenseKillGain(
                killer.getUUID(), defenseVillage, defenseReward, level.getGameTime());
        if (allowed > 0) {
            modifyReputation(killer, defenseVillage, allowed, true);
        }
    }

    public static void tickVillageEntry(ServerPlayer player) {
        ServerLevel level = player.level();
        ShinobiVillage current = VillageRegionHelper.findVillageAt(level, player.blockPosition());
        if (TRACKER.checkAndRecordVillageEntry(player.getUUID(), current, level.getGameTime()) && current != null) {
            int score = getScore(player, current);
            PacketHandler.sendToPlayer(new ClientVillageEntryPacket(current.getId(), score), player);
        }
    }

    @Nullable
    public static ShinobiVillage resolveVillageForNpc(LivingEntity entity) {
        if (entity instanceof com.hamzazengin.shinobi.entity.mob.VillageSenseiEntity sensei) {
            return sensei.getVillage();
        }
        if (entity instanceof VillageNinjaEntity guard) {
            return ShinobiVillage.fromVillageType(guard.getVillageType());
        }
        if (entity instanceof ShinobiVillagerEntity villager) {
            return ShinobiVillage.fromVillageType(villager.getVillageType());
        }
        return null;
    }

    private static void notifyTierChange(ServerPlayer player, VillageReputationData.MutationResult result) {
        boolean increased = result.tierIncreased();
        boolean hostileDrop = !increased && result.newTier().isHostile();
        player.level().playSound(
                null,
                player.blockPosition(),
                increased ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.NOTE_BLOCK_BASS.value(),
                SoundSource.PLAYERS,
                increased ? 0.65F : (hostileDrop ? 0.9F : 0.7F),
                increased ? 1.15F : (hostileDrop ? 0.55F : 0.75F)
        );
        Component villageName = Component.translatable(result.village().getTranslationKey());
        Component tierName = Component.translatable(result.newTier().getTranslationKey());
        player.sendSystemMessage(Component.translatable(
                increased ? "shinobi.reputation.tier_up" : "shinobi.reputation.tier_down",
                villageName, tierName, result.newScore()
        ).withStyle(increased ? ChatFormatting.GREEN : (hostileDrop ? ChatFormatting.DARK_RED : ChatFormatting.RED)));
    }

    public static void clearPlayer(UUID playerId) {
        TRACKER.clearPlayer(playerId);
    }

    public static void clearAll() {
        TRACKER.clearAll();
    }
}
