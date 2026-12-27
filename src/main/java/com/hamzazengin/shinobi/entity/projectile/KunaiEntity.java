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
 * Thrown kunai projectile entity with custom thud impact sound and retrievable kunai pickup.
 */
public class KunaiEntity extends AbstractArrow {

    public KunaiEntity(EntityType<? extends KunaiEntity> type, Level worldIn) {
        super(type, worldIn);
    }

    public KunaiEntity(Level worldIn, LivingEntity shooter) {
        this(ShinobiEntities.KUNAI.get(), shooter, worldIn);
    }

    public KunaiEntity(EntityType<? extends KunaiEntity> type, LivingEntity shooter, Level worldIn) {
        this(type, shooter, worldIn, new ItemStack(ShinobiItems.KUNAI.get()));
    }

    protected KunaiEntity(EntityType<? extends KunaiEntity> type, LivingEntity shooter, Level worldIn, ItemStack pickupItem) {
        super(type, shooter, worldIn, pickupItem, null);
    }

    public KunaiEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        this(ShinobiEntities.KUNAI.get(), x, y, z, worldIn, pickupItem);
    }

    protected KunaiEntity(EntityType<? extends KunaiEntity> type, double x, double y, double z, Level worldIn, ItemStack pickupItem) {
        super(type, x, y, z, worldIn, pickupItem, null);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return ShinobiSounds.KUNAI_THUD.get();
    }

    @Override
    public void setSoundEvent(SoundEvent sound) {
        super.setSoundEvent(this.getDefaultHitGroundSoundEvent());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ShinobiItems.KUNAI.get());
    }
}
