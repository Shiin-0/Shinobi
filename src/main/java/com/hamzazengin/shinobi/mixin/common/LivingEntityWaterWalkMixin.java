package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityWaterWalkMixin {

    @Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
    private void shinobi$canStandOnWater(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if (!WaterWalkAbility.isWalkableWaterFluid(fluid)) {
            return;
        }
        Object self = this;
        if (self instanceof Player player) {
            if (player.isSpectator()
                    || player.getAbilities().flying
                    || WaterWalkAbility.isPlayerIntentionallyDiving(player)) {
                return;
            }
            if (WaterWalkAbility.hasActiveWaterWalk(player) && WaterWalkAbility.isWaterWalkSurfaceActive(player)) {
                cir.setReturnValue(true);
            }
        } else if (self instanceof com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker walker
                && walker.canWalkOnWater()) {
            cir.setReturnValue(true);
        }
    }
}
