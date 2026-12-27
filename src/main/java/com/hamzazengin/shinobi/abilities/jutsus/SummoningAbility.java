package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShinobiSummonEntity;
import com.hamzazengin.shinobi.entity.SummoningContract;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Kuchiyose no Jutsu (Summoning Technique)
 * Summons a contract-bound shinobi creature (Ninken, Toad, Snake, or Slug) to aid the caster.
 */
public class SummoningAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public float getDefaultChakraCost() {
        return 40.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 20 * 20;
    }

    @Override
    public float getDefaultDamage() {
        return 6.0f;
    }

    public float getEffectiveBaseAttackDamage(@javax.annotation.Nullable INinjaData ninjaData) {
        float baseAttack = this.getDamage();
        if (ninjaData != null) {
            if (com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.hasNatureBonus(ninjaData, this.getChakraElement())) {
                baseAttack *= com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;
            }
            if (RinneganAbility.isRinneganActive(ninjaData)) {
                baseAttack *= com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;
            }
        }
        return baseAttack;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float powerMult = getPowerMultiplier(mastery);
        float masteryScale = 1.0F + 0.25F * (Ability.getMasteryTier(mastery) - 1) / 4.0F;

        // Enforce 1 active summon per player
        List<ShinobiSummonEntity> existing = serverLevel.getEntitiesOfClass(
                ShinobiSummonEntity.class,
                player.getBoundingBox().inflate(96.0D),
                s -> player.getUUID().equals(s.getOwnerUUID()));
        for (ShinobiSummonEntity oldSummon : existing) {
            oldSummon.poof();
        }

        String contractId = (ninjaData != null && ninjaData.getSummoningContract() != null && !ninjaData.getSummoningContract().isBlank())
                ? ninjaData.getSummoningContract()
                : player.getPersistentData().getStringOr("shinobi_summoning_contract", SummoningContract.NINKEN.getId());
        SummoningContract contract = SummoningContract.fromId(contractId);

        Vec3 look = player.getLookAngle();
        Vec3 spawnPos = player.position().add(look.x * 2.0, 0.2, look.z * 2.0);

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.CLONE_POOF.get(), SoundSource.PLAYERS, 1.4f, 0.85f);
        serverLevel.sendParticles(ParticleTypes.CLOUD, spawnPos.x, spawnPos.y + 0.5, spawnPos.z, 30, 0.6, 0.5, 0.6, 0.08,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

        ShinobiSummonEntity summon = ShinobiEntities.SHINOBI_SUMMON.get().create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
        if (summon != null) {
            summon.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0f);
            summon.setOwner(player);
            summon.setContract(contract);
            summon.setMasteryScale(masteryScale);
            summon.applyContractStats(powerMult, getEffectiveBaseAttackDamage(ninjaData));

            int lifetimeTicks = Math.min(1400, Math.max(600, (int) (600 * powerMult)));
            summon.setLifetimeTicks(lifetimeTicks);

            serverLevel.addFreshEntity(summon);
            JutsuLightManager.updateLight(serverLevel, summon, summon.blockPosition().above(),
                    JutsuLightManager.LIGHT_CHAKRA, 12);
            PacketHandler.sendToTrackingAndSelf(
                    new ClientCameraShakePacket(0.30F, 6, spawnPos, 16.0F), player);

            if (ninjaData != null) {
                com.hamzazengin.shinobi.capabilities.MissionDefinition active =
                        com.hamzazengin.shinobi.capabilities.MissionDataManager.get(ninjaData.getActiveMissionId());
                if (active != null
                        && active.targetType() == com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.SUMMON_ALLY
                        && com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.fromString(ninjaData.getMissionStatus())
                        == com.hamzazengin.shinobi.capabilities.NinjaMission.MissionStatus.IN_PROGRESS) {
                    boolean justCompleted = ninjaData.incrementMissionProgress(1);
                    if (justCompleted) {
                        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                                "naruto.mission.completed",
                                active.getTitleComponent())
                                .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD));
                    }
                    if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                        com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateMissionProgress(sp, active.id(), 1);
                    }
                }
            }
        }
    }
}

