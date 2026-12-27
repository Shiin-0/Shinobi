package com.hamzazengin.shinobi.entity.projectile;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Thrown explosive kunai projectile that detonates immediately on entity impact
 * or 10 ticks after embedding in a block.
 */
public class ExplosiveKunaiEntity extends KunaiEntity {

    private static final int GROUND_FUSE_TICKS = 10;

    public ExplosiveKunaiEntity(EntityType<? extends ExplosiveKunaiEntity> type, Level worldIn) {
        super(type, worldIn);
        this.pickup = Pickup.DISALLOWED;
    }

    public ExplosiveKunaiEntity(Level worldIn, LivingEntity shooter) {
        super(ShinobiEntities.EXPLOSIVE_KUNAI.get(), shooter, worldIn, new ItemStack(ShinobiItems.EXPLOSIVE_KUNAI.get()));
        this.pickup = Pickup.DISALLOWED;
    }

    public ExplosiveKunaiEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        super(ShinobiEntities.EXPLOSIVE_KUNAI.get(), x, y, z, worldIn, pickupItem);
        this.pickup = Pickup.DISALLOWED;
    }

    public static void explodeKunai(Entity entity) {
        if (entity == null || entity.level().isClientSide()) {
            return;
        }
        Entity source = entity instanceof ExplosiveKunaiEntity kunai && kunai.getOwner() != null
                ? kunai.getOwner()
                : entity;
        explodeAt(entity.level(), entity.position(), source, entity);
    }

    public static void explodeAt(Level level, net.minecraft.world.phys.Vec3 pos, @Nullable Entity source) {
        explodeAt(level, pos, source, source);
    }

    private static void explodeAt(Level level, net.minecraft.world.phys.Vec3 pos,
                                  @Nullable Entity protectionSource, @Nullable Entity directSource) {
        if (level == null || level.isClientSide() || pos == null) {
            return;
        }
        net.minecraft.core.BlockPos blockPos = net.minecraft.core.BlockPos.containing(pos);
        Level.ExplosionInteraction interaction = WorldProtectionHelper.getExplosionInteraction(
                level,
                blockPos,
                protectionSource,
                ShinobiConfig.kunaiBlockDamage
        );
        level.explode(
                directSource,
                pos.x,
                pos.y,
                pos.z,
                ShinobiConfig.kunaiExplosionRadius,
                interaction
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.isInGround() && this.inGroundTime >= GROUND_FUSE_TICKS) {
            explodeKunai(this);
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide()) {
            explodeKunai(this);
            this.discard();
        }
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
        return new ItemStack(ShinobiItems.EXPLOSIVE_KUNAI.get());
    }
}
