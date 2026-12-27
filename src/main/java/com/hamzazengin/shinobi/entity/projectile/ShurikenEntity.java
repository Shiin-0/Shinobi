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
 * Thrown shuriken throwing-star projectile that tracks spin ticks while airborne
 * and stops spinning once embedded in the ground.
 */
public class ShurikenEntity extends AbstractArrow {

    private int rotateTicks;
    private int prevRotateTicks;
    private final int rotOffset;

    public ShurikenEntity(EntityType<? extends ShurikenEntity> type, Level worldIn) {
        super(type, worldIn);
        this.rotateTicks = this.random.nextInt(140);
        this.prevRotateTicks = this.rotateTicks;
        this.rotOffset = this.random.nextInt(100) - 50;
    }

    public ShurikenEntity(Level worldIn, LivingEntity shooter) {
        this(ShinobiEntities.SHURIKEN.get(), shooter, worldIn);
    }

    public ShurikenEntity(EntityType<? extends ShurikenEntity> type, LivingEntity shooter, Level worldIn) {
        super(type, shooter, worldIn, new ItemStack(ShinobiItems.SHURIKEN.get()), null);
        this.rotateTicks = this.random.nextInt(140);
        this.prevRotateTicks = this.rotateTicks;
        this.rotOffset = this.random.nextInt(100) - 50;
    }

    public ShurikenEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        super(ShinobiEntities.SHURIKEN.get(), x, y, z, worldIn, pickupItem, null);
        this.pickup = Pickup.ALLOWED;
        this.rotateTicks = this.random.nextInt(140);
        this.prevRotateTicks = this.rotateTicks;
        this.rotOffset = this.random.nextInt(100) - 50;
    }

    @Override
    public void tick() {
        this.prevRotateTicks = this.rotateTicks;
        if (!this.isInGround()) {
            this.rotateTicks++;
        }
        super.tick();
    }

    public int getRotateTicks() {
        return this.rotateTicks;
    }

    public int getPrevRotateTicks() {
        return this.prevRotateTicks;
    }

    public int getRotOffset() {
        return this.rotOffset;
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
        return new ItemStack(ShinobiItems.SHURIKEN.get());
    }
}
