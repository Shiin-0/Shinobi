package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.JutsuVisualEffectEntity;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mokuton: Jukai Kōtan (Wood Style: Deep Forest Emergence)
 * Senju Clan Jonin Technique: Launches a forward wave of massive wood roots and pillars
 * that knock enemies skyward and root them in place.
 */
public class DeepForestEmergenceAbility extends Ability implements Ability.Cooldown {

    private static final BlockParticleOption WOOD_PARTICLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState());

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.JONIN;
    }

    @Override
    public String getRequiredClanPath() {
        return "senju";
    }

    @Override
    public boolean matchesNatureAffinity(@javax.annotation.Nullable INinjaData ninjaData) {
        return com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.hasNatureBonus(
                ninjaData, com.hamzazengin.shinobi.abilities.ChakraElement.WATER)
                || com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.hasNatureBonus(
                ninjaData, com.hamzazengin.shinobi.abilities.ChakraElement.EARTH);
    }

    @Override
    public float getDefaultChakraCost() {
        return 120.0f;
    }

    @Override
    public int getDefaultCooldown() {
        return 380;
    }

    @Override
    public float getDefaultDamage() {
        return 27.0f;
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) return false;
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("senju"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Senju").withStyle(ChatFormatting.GREEN)));
            }
            return false;
        }
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        float damage = this.getDamage(ninjaData);
        int rootDuration = Ability.getScaledDurationTicks(100, mastery, 0.50D);
        int waveLength = (int) Math.round(com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                12.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.CONTROL_SPREAD));

        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        serverLevel.playSound(null, player.blockPosition(), ShinobiSounds.WOOD_EMERGE.get(), SoundSource.PLAYERS, 1.5f, 0.9f);
        PacketHandler.sendToTrackingAndSelf(new ClientCameraShakePacket(0.75f, 14, player.position(), 22.0f), player);

        double[] forestOffsets = {4.0D, 8.0D, 12.0D, 16.0D};
        for (int idx = 0; idx < forestOffsets.length; idx++) {
            double dist = forestOffsets[idx];
            if (dist > waveLength) break;
            Vec3 forestPos = player.position().add(forward.scale(dist));
            JutsuVisualEffectEntity forestVis = JutsuVisualEffectEntity.create(
                    serverLevel, forestPos.x, player.getY(), forestPos.z,
                    JutsuVisualEffectEntity.TYPE_DEEP_FOREST, 52, player.getYRot() + (idx * 35.0F));
            forestVis.setCasterUUID(player.getUUID());
            serverLevel.addFreshEntity(forestVis);
            if (idx == 0) {
                JutsuLightManager.updateLight(serverLevel, forestVis, forestVis.blockPosition().above(),
                        JutsuLightManager.LIGHT_CHAKRA, 18);
            }
        }

        Set<Integer> hitIds = new HashSet<>();
        for (int step = 2; step <= waveLength; step += 2) {
            Vec3 pos = player.position().add(forward.scale(step));
            BlockPos basePos = BlockPos.containing(pos.x, player.getY(), pos.z);

            serverLevel.sendParticles(WOOD_PARTICLE, pos.x, player.getY() + 0.5D, pos.z, 18, 1.2, 0.9, 1.2, 0.12,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x, player.getY() + 1.2D, pos.z, 6, 1.0, 0.8, 1.0, 0.02,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);

            // Temporary oak log pillars if world damage is enabled and block is unprotected
            if (ShinobiConfig.jutsuWorldDamage) {
                List<BlockPos> placedLogs = new java.util.ArrayList<>(3);
                for (int y = 0; y < 3; y++) {
                    BlockPos pillarPos = basePos.above(y);
                    if (serverLevel.isEmptyBlock(pillarPos)
                            && WorldProtectionHelper.canPlaceBlock(serverLevel, pillarPos, Blocks.OAK_LOG.defaultBlockState(), player)) {
                        serverLevel.setBlockAndUpdate(pillarPos, Blocks.OAK_LOG.defaultBlockState());
                        placedLogs.add(pillarPos.immutable());
                    }
                }
                if (!placedLogs.isEmpty() && ninjaData != null) {
                    ninjaData.scheduleDelayedTickEvent(p -> {
                        if (p.level() instanceof ServerLevel sl) {
                            for (BlockPos logPos : placedLogs) {
                                if (sl.isLoaded(logPos) && sl.getBlockState(logPos).is(Blocks.OAK_LOG)) {
                                    sl.setBlockAndUpdate(logPos, Blocks.AIR.defaultBlockState());
                                }
                            }
                        }
                    }, 100);
                }
            }

            AABB hitBox = new AABB(pos.x - 2.2D, player.getY() - 1.5D, pos.z - 2.2D,
                    pos.x + 2.2D, player.getY() + 3.5D, pos.z + 2.2D);
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox,
                    e -> e.isAlive() && e != player && !ShadowCloneEntity.areAllies(player, e));
            for (LivingEntity target : targets) {
                if (hitIds.add(target.getId())) {
                    target.hurtServer(serverLevel, player.damageSources().playerAttack(player),
                            com.hamzazengin.shinobi.abilities.JutsuCombatHelper.scalePvpDamage(damage, target));
                    target.setDeltaMovement(forward.scale(0.65D).add(0.0D, 0.85D, 0.0D));
                    target.needsSync = true;
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, rootDuration, 4, false, true));
                }
            }
        }
    }
}
