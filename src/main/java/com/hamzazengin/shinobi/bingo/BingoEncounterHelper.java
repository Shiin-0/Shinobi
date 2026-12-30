package com.hamzazengin.shinobi.bingo;

import com.hamzazengin.shinobi.bingo.BingoHuntManager.ActiveHunt;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.BingoBookProfile;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.squad.SharedMissionHelper;
import com.hamzazengin.shinobi.squad.Squad;
import com.hamzazengin.shinobi.squad.SquadManager;
import com.hamzazengin.shinobi.village.ShinobiVillage;
import com.hamzazengin.shinobi.village.VillageReputationService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles Bingo hunt lazy proximity spawning, proximity glow, combat tracking,
 * squad reward distribution, and village defense Wave 3 intelligence hooks.
 */
final class BingoEncounterHelper {

    private static final int SPAWN_GLOW_TICKS = 100;
    private static final int PROXIMITY_GLOW_TICKS = 60;

    private BingoEncounterHelper() {
    }

    static void recordDamage(LivingEntity victim, UUID contributorPlayerId, float damageAmount) {
        if (victim == null || contributorPlayerId == null || damageAmount <= 0.0F) {
            return;
        }
        UUID ownerId = BingoHuntState.getOwnerForTargetEntity(victim.getUUID());
        ActiveHunt hunt = BingoHuntState.getActiveHunt(ownerId);
        if (hunt == null) {
            return;
        }
        hunt.damageByPlayer.merge(contributorPlayerId, damageAmount, Float::sum);
    }

    static void recordKill(LivingEntity victim, @Nullable UUID killerPlayerId) {
        if (victim == null) {
            return;
        }
        UUID ownerId = BingoHuntState.removeOwnerForTargetEntity(victim.getUUID());
        if (ownerId == null) {
            return;
        }
        ActiveHunt hunt = BingoHuntState.removeHunt(ownerId);
        if (hunt == null) {
            return;
        }
        if (victim.level() instanceof ServerLevel level) {
            awardVictory(level, hunt, victim.blockPosition(), killerPlayerId);
        }
    }

    static void awardVictory(ServerLevel level, ActiveHunt hunt, BlockPos deathPos, @Nullable UUID killerPlayerId) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        List<ServerPlayer> candidates = collectEligibleSquadParticipants(server, hunt.ownerId, level, deathPos);
        int rewardedCount = 0;

        for (ServerPlayer participant : candidates) {
            float dmg = hunt.damageByPlayer.getOrDefault(participant.getUUID(), 0.0F);
            boolean isKiller = participant.getUUID().equals(killerPlayerId);
            if (!BingoHuntManager.meetsContributionThreshold(dmg, isKiller)) {
                continue;
            }
            giveHuntReward(level, participant, hunt);
            rewardedCount++;
        }

        // Guarantee the killer gets rewards if somehow not in owner's squad (e.g., admin complete)
        if (rewardedCount == 0 && killerPlayerId != null) {
            ServerPlayer killer = server.getPlayerList().getPlayer(killerPlayerId);
            if (killer != null && killer.isAlive()) {
                giveHuntReward(level, killer, hunt);
            }
        }
    }

    private static List<ServerPlayer> collectEligibleSquadParticipants(MinecraftServer server,
                                                                       UUID ownerId,
                                                                       ServerLevel level,
                                                                       BlockPos centerPos) {
        List<ServerPlayer> list = new ArrayList<>();
        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
        double maxDistSqr = BingoHuntManager.REWARD_SHARE_RADIUS * BingoHuntManager.REWARD_SHARE_RADIUS;

        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && owner.blockPosition().distSqr(centerPos) <= maxDistSqr) {
            list.add(owner);
        }
        Squad squad = SquadManager.getSquadForPlayer(ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.getUUID().equals(ownerId) || !member.isAlive()) {
                    continue;
                }
                if (SharedMissionHelper.isWithinShareRange(
                        member.level().dimension().equals(level.dimension()),
                        member.blockPosition().distSqr(centerPos),
                        BingoHuntManager.REWARD_SHARE_RADIUS)) {
                    list.add(member);
                }
            }
        }
        return list;
    }

    static void giveHuntReward(ServerLevel level, ServerPlayer player, ActiveHunt hunt) {
        BingoTargetDefinition def = hunt.target;
        giveItemOrDrop(player, new ItemStack(ShinobiItems.CRIMSON_SEAL_FRAGMENT.get(), def.sealFragmentCount()));
        if (def.emeraldReward() > 0) {
            giveItemOrDrop(player, new ItemStack(Items.EMERALD, def.emeraldReward()));
        }
        if (def.xpReward() > 0) {
            player.giveExperiencePoints(def.xpReward());
        }

        int repAwarded = 0;
        if (hunt.sourceVillage != null && def.reputationReward() > 0) {
            VillageReputationService.modifyReputation(player, hunt.sourceVillage, def.reputationReward(), true);
            repAwarded = def.reputationReward();
        }

        if (repAwarded > 0 && hunt.sourceVillage != null) {
            player.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.victory_village",
                    def.getDisplayNameComponent(),
                    def.sealFragmentCount(),
                    def.xpReward(),
                    repAwarded,
                    Component.translatable(hunt.sourceVillage.getTranslationKey())
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.victory",
                    def.getDisplayNameComponent(),
                    def.sealFragmentCount(),
                    def.xpReward()
            ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.85F, 1.0F);
    }

    static void giveItemOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation(player.level(), stack);
        }
    }

    static void onDefenseLeaderSpawned(ServerLevel level, ShinobiVillage village,
                                       LivingEntity leader, boolean elite) {
        if (BingoHuntState.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        double maxDistSqr = BingoHuntManager.REWARD_SHARE_RADIUS * BingoHuntManager.REWARD_SHARE_RADIUS;
        for (ActiveHunt hunt : BingoHuntState.activeHunts()) {
            ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
            if (owner != null && owner.level().dimension().equals(level.dimension())
                    && owner.distanceToSqr(leader) <= maxDistSqr) {
                owner.sendSystemMessage(Component.translatable("shinobi.bingo.defense_leader_hint")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    static void onDefenseLeaderDefeated(ServerLevel level, ShinobiVillage village,
                                        LivingEntity leader, boolean elite,
                                        Map<UUID, Float> damageByPlayer,
                                        @Nullable UUID killerPlayerId) {
        if (BingoHuntState.isEmpty()) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        String sessionKey = village.getId() + ":" + leader.getUUID();
        if (!BingoHuntState.claimDefenseIntel(sessionKey)) {
            return;
        }
        for (Map.Entry<UUID, Float> entry : damageByPlayer.entrySet()) {
            UUID playerId = entry.getKey();
            ActiveHunt hunt = BingoHuntState.getActiveHunt(playerId);
            if (hunt == null) {
                continue;
            }
            boolean isKiller = playerId.equals(killerPlayerId);
            if (!BingoHuntManager.meetsContributionThreshold(entry.getValue(), isKiller)) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || !player.isAlive()) {
                continue;
            }
            hunt.expiresAtTick += BingoHuntManager.INTEL_BONUS_TICKS;
            giveItemOrDrop(player, new ItemStack(ShinobiItems.CRIMSON_SEAL_FRAGMENT.get(), 1));
            player.sendSystemMessage(Component.translatable("shinobi.bingo.defense_intel_reward", 5)
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
    }

    static void tickActiveHunts(MinecraftServer server) {
        List<UUID> toRemove = null;

        for (ActiveHunt hunt : BingoHuntState.activeHunts()) {
            ServerLevel level = server.getLevel(hunt.dimension);
            if (level == null) {
                if (toRemove == null) {
                    toRemove = new ArrayList<>();
                }
                toRemove.add(hunt.ownerId);
                continue;
            }
            long now = level.getGameTime();
            if (BingoHuntManager.isContractExpired(hunt.expiresAtTick, now)) {
                discardSpawnedTarget(level, hunt);
                ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
                if (owner != null) {
                    owner.sendSystemMessage(Component.translatable(
                            "shinobi.bingo.timeout", hunt.target.getDisplayNameComponent())
                            .withStyle(ChatFormatting.RED));
                }
                if (toRemove == null) {
                    toRemove = new ArrayList<>();
                }
                toRemove.add(hunt.ownerId);
                continue;
            }

            if (hunt.spawnedEntityId == null) {
                if (isAnyHunterNearAnchor(server, hunt, level) && level.isLoaded(hunt.anchorPos)) {
                    spawnTargetEntity(level, server, hunt, now);
                }
            } else {
                Entity entity = level.getEntity(hunt.spawnedEntityId);
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    if (now - hunt.lastGlowTick >= PROXIMITY_GLOW_TICKS
                            && isAnyHunterNearEntity(server, hunt, level, living, BingoHuntManager.GLOW_PROXIMITY_RADIUS)) {
                        living.addEffect(new MobEffectInstance(MobEffects.GLOWING, PROXIMITY_GLOW_TICKS, 0, false, false));
                        hunt.lastGlowTick = now;
                    }
                }
            }
        }

        if (toRemove != null) {
            for (UUID ownerId : toRemove) {
                BingoHuntState.removeHunt(ownerId);
            }
        }
    }

    private static boolean isAnyHunterNearAnchor(MinecraftServer server, ActiveHunt hunt, ServerLevel level) {
        double maxSqr = BingoHuntManager.LAZY_SPAWN_RADIUS * BingoHuntManager.LAZY_SPAWN_RADIUS;
        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && horizontalDistSqr(owner.blockPosition(), hunt.anchorPos) <= maxSqr) {
            return true;
        }
        Squad squad = SquadManager.getSquadForPlayer(hunt.ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.isAlive()
                        && member.level().dimension().equals(level.dimension())
                        && horizontalDistSqr(member.blockPosition(), hunt.anchorPos) <= maxSqr) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isAnyHunterNearEntity(MinecraftServer server, ActiveHunt hunt,
                                                   ServerLevel level, LivingEntity entity, double radius) {
        double maxSqr = radius * radius;
        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null && owner.isAlive()
                && owner.level().dimension().equals(level.dimension())
                && owner.distanceToSqr(entity) <= maxSqr) {
            return true;
        }
        Squad squad = SquadManager.getSquadForPlayer(hunt.ownerId);
        if (squad != null) {
            for (ServerPlayer member : SquadManager.getOnlineMembers(server, squad)) {
                if (member.isAlive()
                        && member.level().dimension().equals(level.dimension())
                        && member.distanceToSqr(entity) <= maxSqr) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double horizontalDistSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static void spawnTargetEntity(ServerLevel level, MinecraftServer server, ActiveHunt hunt, long now) {
        int x = hunt.anchorPos.getX();
        int z = hunt.anchorPos.getZ();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawnPos = new BlockPos(x, Math.max(level.getMinY() + 2, y), z);

        Mob mob;
        if (hunt.target.entityArchetype() == BingoTargetDefinition.EntityArchetype.AKATSUKI_VANGUARD) {
            AkatsukiNinjaEntity akatsuki = ShinobiEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.EVENT);
            mob = akatsuki;
        } else {
            RogueNinjaEntity rogue = ShinobiEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.EVENT);
            mob = rogue;
        }
        if (mob == null) {
            return;
        }

        mob.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        mob.setPersistenceRequired();
        var maxHpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(hunt.target.maxHealth());
            mob.setHealth((float) hunt.target.maxHealth());
        }
        var armorAttr = mob.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(hunt.target.armor());
        }

        Component wantedName = Component.literal("[S-Rank] ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                .append(hunt.target.getDisplayNameComponent().copy().withStyle(ChatFormatting.GOLD));
        mob.setCustomName(wantedName);
        mob.setCustomNameVisible(true);
        mob.getPersistentData().putBoolean(BingoHuntManager.BINGO_TARGET_TAG, true);
        mob.getPersistentData().putString(BingoHuntManager.BINGO_OWNER_TAG, hunt.ownerId.toString());
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPAWN_GLOW_TICKS, 0, false, false));

        if (mob instanceof RogueNinjaEntity rogue) {
            rogue.setBingoProfile(new BingoBookProfile(
                    BingoBookProfile.RankTier.S,
                    hunt.target.id(),
                    hunt.target.element(),
                    hunt.target.maxHealth(),
                    BingoBookProfile.buildJutsuProfile(BingoBookProfile.RankTier.S, hunt.target.element())
            ));
        }

        level.addFreshEntity(mob);
        hunt.spawnedEntityId = mob.getUUID();
        hunt.lastGlowTick = now;
        BingoHuntState.bindTargetEntity(mob.getUUID(), hunt.ownerId);

        ServerPlayer owner = server.getPlayerList().getPlayer(hunt.ownerId);
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable(
                    "shinobi.bingo.target_spotted", hunt.target.getDisplayNameComponent())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            level.playSound(null, owner.blockPosition(), SoundEvents.RAID_HORN.value(),
                    SoundSource.HOSTILE, 0.85F, 1.1F);
        }
    }

    static void discardSpawnedTarget(@Nullable ServerLevel level, ActiveHunt hunt) {
        if (hunt.spawnedEntityId == null) {
            return;
        }
        UUID entityId = hunt.spawnedEntityId;
        hunt.spawnedEntityId = null;
        BingoHuntState.removeOwnerForTargetEntity(entityId);
        if (level != null) {
            Entity entity = level.getEntity(entityId);
            if (entity != null) {
                entity.discard();
            }
        }
    }
}
