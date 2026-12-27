package com.hamzazengin.shinobi.entity.projectile;

import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.weapons.HiraishinKunaiItem;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Flying Raijin Kunai (Hiraishin Kunai) projectile entity.
 * Registers itself with {@link HiraishinMarkerTracker} when thrown and upon impact,
 * remains marked for 60s to 150s (1200 to 3000 ticks) based on Hiraishin mastery,
 * and emits subtle golden electric sparks.
 */
public class HiraishinKunaiEntity extends KunaiEntity {

    private static final DustParticleOptions GOLD_SEAL_DUST = new DustParticleOptions(0xFFFFD700, 0.7F);

    public HiraishinKunaiEntity(EntityType<? extends HiraishinKunaiEntity> type, Level worldIn) {
        super(type, worldIn);
    }

    public HiraishinKunaiEntity(Level worldIn, LivingEntity shooter) {
        super(ShinobiEntities.HIRAISHIN_KUNAI.get(), shooter, worldIn, new ItemStack(ShinobiItems.HIRAISHIN_KUNAI.get()));
    }

    public HiraishinKunaiEntity(Level worldIn, double x, double y, double z, ItemStack pickupItem) {
        super(ShinobiEntities.HIRAISHIN_KUNAI.get(), x, y, z, worldIn, pickupItem);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (this.tickCount % 10 == 0 && HiraishinMarkerTracker.isKunaiMarked(this, serverLevel.getGameTime())) {
                serverLevel.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        this.getX(), this.getY() + 0.12D, this.getZ(),
                        1, 0.08D, 0.08D, 0.08D, 0.02D,
                        ClientboundLevelParticlesPacket.RandomizationType.DEFAULT
                );
                if (this.tickCount % 20 == 0) {
                    serverLevel.sendParticles(
                            GOLD_SEAL_DUST,
                            this.getX(), this.getY() + 0.15D, this.getZ(),
                            1, 0.06D, 0.06D, 0.06D, 0.0D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT
                    );
                }
            }
        }
    }

    @Override
    protected void tickDespawn() {
        if (this.level() instanceof ServerLevel serverLevel
                && HiraishinMarkerTracker.isKunaiMarked(this, serverLevel.getGameTime())) {
            return;
        }
        super.tickDespawn();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide() && this.getOwner() instanceof Player owner) {
            registerOwnerScaledMarker(owner);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && !this.isRemoved() && this.getOwner() instanceof Player owner) {
            registerOwnerScaledMarker(owner);
        }
    }

    @javax.annotation.Nullable
    private java.util.UUID cachedOwnerUuid;

    private void registerOwnerScaledMarker(Player owner) {
        this.cachedOwnerUuid = owner.getUUID();
        int mastery = HiraishinKunaiItem.getOwnerHiraishinMastery(owner);
        long durationTicks = HiraishinMarkerTracker.getMarkerDurationTicks(mastery);
        HiraishinMarkerTracker.registerMarker(owner, this, this.level().getGameTime(), durationTicks);
    }

    @Override
    public void onRemoval(Entity.RemovalReason reason) {
        super.onRemoval(reason);
        if (!this.level().isClientSide() && reason.shouldDestroy()) {
            java.util.UUID ownerId = this.cachedOwnerUuid;
            if (ownerId == null && this.getOwner() instanceof Player owner) {
                ownerId = owner.getUUID();
            }
            if (ownerId != null) {
                HiraishinMarkerTracker.clearMarkerIfMatches(ownerId, this.getUUID());
            }
        }
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return ShinobiSounds.KUNAI_THUD.get();
    }

    @Override
    public void setSoundEvent(SoundEvent pSound) {
        super.setSoundEvent(this.getDefaultHitGroundSoundEvent());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ShinobiItems.HIRAISHIN_KUNAI.get());
    }
}
