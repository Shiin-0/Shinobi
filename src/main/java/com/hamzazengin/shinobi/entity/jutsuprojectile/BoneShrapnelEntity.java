package com.hamzazengin.shinobi.entity.jutsuprojectile;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Shikotsumyaku: Teshi Sendan (Ten-Finger Drilling Bullets)
 * High-velocity spinning 3D bone lance projectile.
 */
public class BoneShrapnelEntity extends ThrowableProjectile implements JutsuProjectile {

    private static final EntityDataAccessor<Integer> DATA_MAX_LIFE =
            SynchedEntityData.defineId(BoneShrapnelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(BoneShrapnelEntity.class, EntityDataSerializers.FLOAT);

    private static final BlockParticleOption BONE_PARTICLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());

    private int jutsuPower = 30;

    public BoneShrapnelEntity(EntityType<? extends BoneShrapnelEntity> type, Level level) {
        super(type, level);
    }

    public BoneShrapnelEntity(Level level, LivingEntity shooter) {
        super(ShinobiEntities.BONE_SHRAPNEL.get(), shooter.getX(), shooter.getEyeY() - 0.15D, shooter.getZ(), level);
        this.setOwner(shooter);
        this.setNoGravity(true);
    }

    public BoneShrapnelEntity(Level level, double x, double y, double z) {
        super(ShinobiEntities.BONE_SHRAPNEL.get(), x, y, z, level);
        this.setNoGravity(true);
    }

    public void alignRotationToMovement() {
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) {
            float yaw = (float) (Mth.atan2(-motion.x, motion.z) * (180.0D / Math.PI));
            float pitch = (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * (180.0D / Math.PI));
            this.setYRot(yaw);
            this.setXRot(pitch);
            this.yRotO = yaw;
            this.xRotO = pitch;
        }
    }

    @Override
    public ChakraElement getElement() {
        return ChakraElement.NONE;
    }

    @Override
    public int getJutsuPower() {
        return this.jutsuPower;
    }

    @Override
    public void weaken(int amount) {
        this.jutsuPower = Math.max(0, this.jutsuPower - amount);
        if (this.jutsuPower <= 0) {
            this.explodeAndDiscard();
        }
    }

    @Override
    public void explodeAndDiscard() {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 1.35F);
            serverLevel.sendParticles(BONE_PARTICLE,
                    this.getX(), this.getY() + 0.15D, this.getZ(),
                    10, 0.25D, 0.25D, 0.25D, 0.10D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 0.15D, this.getZ(),
                    5, 0.15D, 0.15D, 0.15D, 0.08D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        this.discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_MAX_LIFE, 28);
        builder.define(DATA_DAMAGE, 4.5F);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof JutsuVisualEffectEntity visual) {
            return JutsuProjectile.isBarrierForProjectile(visual, this.getOwner());
        }
        Entity owner = this.getOwner();
        if (target == owner || (owner != null && target.getUUID().equals(owner.getUUID()))
                || ShadowCloneEntity.areAllies(owner, target)) {
            return false;
        }
        return super.canHitEntity(target);
    }

    public int getMaxLife() {
        return this.entityData.get(DATA_MAX_LIFE);
    }

    public void setMaxLife(int maxLife) {
        this.entityData.set(DATA_MAX_LIFE, maxLife);
    }

    public float getDamage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    public void setDamage(float damage) {
        this.entityData.set(DATA_DAMAGE, damage);
    }

    @Override
    protected double getDefaultGravity() {
        return this.isNoGravity() ? 0.0D : 0.015D;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide()) {
            this.level().addParticle(BONE_PARTICLE,
                    this.getX() + (this.random.nextDouble() - 0.5D) * 0.18D,
                    this.getY() + 0.15D + (this.random.nextDouble() - 0.5D) * 0.18D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 0.18D,
                    0.0D, 0.01D, 0.0D);
        } else if (this.level() instanceof ServerLevel serverLevel) {
            if (this.isAlive()) {
                AABB clashBox = this.getBoundingBox().inflate(0.25D);
                List<Entity> others = this.level().getEntities(this, clashBox,
                        e -> e instanceof JutsuProjectile
                                && (!(e instanceof JutsuVisualEffectEntity visual) || JutsuProjectile.isBarrierForProjectile(visual, this.getOwner()))
                                && e.isAlive() && e != this && !this.isPassengerOfSameVehicle(e));
                Entity owner = this.getOwner();
                for (Entity e : others) {
                    if (e instanceof Projectile p && ShadowCloneEntity.areAllies(owner, p.getOwner())) {
                        continue;
                    }
                    if (e instanceof JutsuProjectile other && this.isAlive() && e.isAlive()) {
                        this.handleClash(other);
                        if (!this.isAlive()) {
                            return;
                        }
                    }
                }
            }

            if (this.tickCount >= this.getMaxLife()) {
                this.discard();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            Entity hitEntity = result.getEntity();
            Entity owner = this.getOwner();
            if (hitEntity == owner || ShadowCloneEntity.areAllies(owner, hitEntity)) {
                return;
            }

            hitEntity.setInvulnerableTime(0);
            float dmg = this.getDamage();
            if (owner instanceof LivingEntity livingOwner) {
                hitEntity.hurtServer(serverLevel, serverLevel.damageSources().mobProjectile(this, livingOwner), dmg);
            } else {
                hitEntity.hurtServer(serverLevel, serverLevel.damageSources().generic(), dmg);
            }

            if (hitEntity instanceof LivingEntity livingTarget) {
                Vec3 motion = this.getDeltaMovement();
                Vec3 dir = motion.lengthSqr() > 1.0E-4D ? motion.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
                livingTarget.push(dir.x * 0.35D, 0.12D, dir.z * 0.35D);
                livingTarget.needsSync = true;
            }

            serverLevel.sendParticles(ParticleTypes.CRIT,
                    hitEntity.getX(), hitEntity.getY() + hitEntity.getBbHeight() * 0.5D, hitEntity.getZ(),
                    6, 0.15D, 0.15D, 0.15D, 0.08D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            this.explodeAndDiscard();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("MaxLife", this.getMaxLife());
        output.putFloat("Damage", this.getDamage());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setMaxLife(input.getIntOr("MaxLife", 28));
        this.setDamage(input.getFloatOr("Damage", 4.5F));
    }
}
