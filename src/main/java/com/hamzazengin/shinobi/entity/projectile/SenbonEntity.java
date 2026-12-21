package com.hamzazengin.shinobi.entity.projectile;

import com.hamzazengin.shinobi.entity.NarutoEntities;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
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
        this(NarutoEntities.SENBON.get(), shooter, worldIn);
    }

    public SenbonEntity(EntityType<? extends SenbonEntity> type, LivingEntity shooter, Level worldIn) {
        super(type, shooter, worldIn, new ItemStack(NarutoItems.SENBON.get()), null);
    }

    public SenbonEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        super(NarutoEntities.SENBON.get(), x, y, z, worldIn, pickupItem, null);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return NarutoSounds.NEEDLE_HIT.get();
    }

    @Override
    public void setSoundEvent(SoundEvent sound) {
        super.setSoundEvent(this.getDefaultHitGroundSoundEvent());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(NarutoItems.SENBON.get());
    }
}
