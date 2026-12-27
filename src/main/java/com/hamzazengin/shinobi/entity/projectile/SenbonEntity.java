package com.hamzazengin.shinobi.entity.projectile;

import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Thrown metal senbon needle projectile entity.
 */
public class SenbonEntity extends AbstractArrow {

    public SenbonEntity(EntityType<? extends SenbonEntity> type, Level worldIn) {
        super(type, worldIn);
    }

    public SenbonEntity(Level worldIn, LivingEntity shooter) {
        this(ShinobiEntities.SENBON.get(), shooter, worldIn);
    }

    public SenbonEntity(EntityType<? extends SenbonEntity> type, LivingEntity shooter, Level worldIn) {
        super(type, shooter, worldIn, new ItemStack(ShinobiItems.SENBON.get()), null);
    }

    public SenbonEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        super(ShinobiEntities.SENBON.get(), x, y, z, worldIn, pickupItem, null);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return ShinobiSounds.NEEDLE_HIT.get();
    }

    @Override
    public void setSoundEvent(SoundEvent sound) {
        super.setSoundEvent(this.getDefaultHitGroundSoundEvent());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ShinobiItems.SENBON.get());
    }
}
