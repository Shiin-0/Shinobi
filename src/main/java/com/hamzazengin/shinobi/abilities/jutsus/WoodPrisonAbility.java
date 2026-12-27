package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.JutsuTargetingHelper;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.jutsuprojectile.WoodPrisonEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Mokuton: Jukai Kōtan (Wood Style: Deep Forest Emergence)
 * Senju Clan Kekkei Genkai: Erects swirling organic root pillars from the earth,
 * trapping enemies in place, dealing crushing nature damage, and siphoning life force back to the caster.
 */
public class WoodPrisonAbility extends Ability implements Ability.Cooldown {

    @Override
    public ActivationType activationType() {
        return ActivationType.INSTANT;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.GENIN;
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
    public int getDefaultCooldown() {
        return 14 * 20;
    }

    @Override
    public float getDefaultChakraCost() {
        return 28.0f;
    }

    @Override
    public float getDefaultDamage() {
        return 3.5f;
    }

    public static double getScaledRange(int mastery) {
        return com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.scaleRange(
                20.0D, mastery, com.hamzazengin.shinobi.capabilities.NinjaMasteryHelper.JutsuScalingProfile.CONTROL_SPREAD);
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("senju"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Senju").withStyle(ChatFormatting.GREEN)));
            }
            return false;
        }
        return tryConsume(player, ninjaData, getFinalChakraCost(player, ninjaData), 0, 40);
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
        int prisonLife = Ability.getScaledDurationTicks(75, mastery, 0.60D);

        Vec3 center = JutsuTargetingHelper.resolveTargetOrGroundOrigin(serverLevel, player, getScaledRange(mastery), 2.8D);

        serverLevel.playSound(null, BlockPos.containing(center), com.hamzazengin.shinobi.sounds.ShinobiSounds.WOOD_PRISON_ERUPT.get(), SoundSource.PLAYERS, 1.6f, 0.9f);
        serverLevel.playSound(null, BlockPos.containing(center), SoundEvents.CHERRY_WOOD_PLACE, SoundSource.PLAYERS, 1.8f, 0.7f);

        // Erupt 3D Intertwined Wood Prison Root Dome & Pillars (WoodPrisonEntity handles periodic constriction damage & healing)
        WoodPrisonEntity woodPrison = WoodPrisonEntity.create(
                serverLevel, center.x, center.y, center.z,
                prisonLife, player.getYRot(), player.getUUID());
        woodPrison.setEffectDamage(this.getDamage(ninjaData));
        serverLevel.addFreshEntity(woodPrison);
    }
}
