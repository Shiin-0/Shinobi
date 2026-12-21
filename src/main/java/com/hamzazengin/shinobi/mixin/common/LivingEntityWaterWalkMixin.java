package com.hamzazengin.shinobi.mixin.common;

import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityWaterWalkMixin {

    @Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
    private void shinobi$canStandOnWater(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if (!(fluid.is(Fluids.WATER) || fluid.is(Fluids.FLOWING_WATER))) {
            return;
        }
        Object self = this;
        if (self instanceof Player player && WaterWalkAbility.hasActiveWaterWalk(player)) {
            cir.setReturnValue(true);
        } else if (self instanceof com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker walker
                && walker.canWalkOnWater()) {
            cir.setReturnValue(true);
        }
    }
}
