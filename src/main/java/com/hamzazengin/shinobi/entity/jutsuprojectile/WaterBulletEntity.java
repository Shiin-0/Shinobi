package com.hamzazengin.shinobi.entity.jutsuprojectile;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Suiton: Water Bullet Projectile Entity (Mizurappa / Suikōdan)
 * Heavy growing water projectile matching Fireball scale with splash AoE knockback,
 * fire extinguishing (preserving Amaterasu), and zero block destruction.
 */
public class WaterBulletEntity extends ThrowableItemProjectile implements JutsuProjectile {

    public static final float INITIAL_SCALE = 0.35F;
    public static final float GROW_SCALE = 0.65F;
    public static final float GROW_TIME = 10.0F;
    public static final float ENTITY_SIZE = 2.4F;
    public static final float DRAGON_SIZE_MULT = 1.35F;
    public static final double SPLASH_RADIUS = 3.2D;
    public static final double DRAGON_SPLASH_RADIUS = 4.2D;
    public static final float SPLASH_DAMAGE_RATIO = 0.65F;
    public static final int EXTINGUISH_RADIUS = 2;

    private static final EntityDataAccessor<Integer> DATA_MAX_LIFE =
            SynchedEntityData.defineId(WaterBulletEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(WaterBulletEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_IS_DRAGON =
            SynchedEntityData.defineId(WaterBulletEntity.class, EntityDataSerializers.BOOLEAN);

    private int jutsuPower = 50;
    private float prevMotionYaw;
    private float prevMotionPitch;
    private float motionYaw;
    private float motionPitch;
    private boolean hasMotionRot = false;
    private int lockedTargetId = -1;
    private int directHitEntityId = -1;

    public static float computeYawFromMotion(Vec3 motion) {
        return (float) (Mth.atan2(-motion.x, motion.z) * (180.0D / Math.PI));
    }

    public static float computePitchFromMotion(Vec3 motion) {
        return (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * (180.0D / Math.PI));
    }

    public static float computeGrowthScale(float ageTicks) {
        float growth = Mth.clamp(ageTicks / GROW_TIME, 0.0F, 1.0F);
        return INITIAL_SCALE + GROW_SCALE * growth;
    }

    public void alignRotationToMovement() {
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) {
            float yaw = computeYawFromMotion(motion);
            float pitch = computePitchFromMotion(motion);
            this.setYRot(yaw);
            this.setXRot(pitch);
            this.prevMotionYaw = yaw;
            this.prevMotionPitch = pitch;
            this.motionYaw = yaw;
            this.motionPitch = pitch;
            this.hasMotionRot = true;
        }
    }

    public boolean hasMotionRot() {
        return this.hasMotionRot;
    }

    public float getPrevMotionYaw() {
        return this.prevMotionYaw;
    }

    public float getPrevMotionPitch() {
        return this.prevMotionPitch;
    }

    private void syncRotationFromMotion() {
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() > 1.0E-6D) {
            this.motionYaw = computeYawFromMotion(motion);
            this.motionPitch = computePitchFromMotion(motion);
            if (!this.hasMotionRot) {
                this.prevMotionYaw = this.motionYaw;
                this.prevMotionPitch = this.motionPitch;
                this.hasMotionRot = true;
            }
            this.setYRot(this.motionYaw);
            this.setXRot(this.motionPitch);
        }
    }

    @Override
    public ChakraElement getElement() {
        return ChakraElement.WATER;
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
            extinguishNearbyNormalFires(serverLevel, this.blockPosition(), EXTINGUISH_RADIUS);
            serverLevel.playSound(null, this.blockPosition(), ShinobiSounds.WATER_BULLET_IMPACT.get(), SoundSource.PLAYERS, 1.45F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.SPLASH,
                    this.getX(), this.getY() + 0.6D, this.getZ(),
                    28, 0.7D, 0.6D, 0.7D, 0.16D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP,
                    this.getX(), this.getY() + 0.6D, this.getZ(),
                    14, 0.6D, 0.5D, 0.6D, 0.08D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        this.discard();
    }

    public static int extinguishNearbyNormalFires(ServerLevel serverLevel, BlockPos center, int radius) {
        if (serverLevel == null || center == null || radius < 0) {
            return 0;
        }
        int extinguished = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!serverLevel.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = serverLevel.getBlockState(cursor);
                    if (state.is(ShinobiBlocks.AMATERASU_FIRE.get())) {
                        continue;
                    }
                    if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
                        serverLevel.removeBlock(cursor, false);
                        extinguished++;
                    }
                }
            }
        }
        return extinguished;
    }

    public WaterBulletEntity(EntityType<? extends WaterBulletEntity> type, Level level) {
        super(type, level);
    }

    public WaterBulletEntity(Level level, LivingEntity shooter) {
        super(ShinobiEntities.WATER_BULLET.get(), shooter, level, new ItemStack(Items.WATER_BUCKET));
        this.setNoGravity(true);
    }

    public WaterBulletEntity(Level level, double x, double y, double z) {
        super(ShinobiEntities.WATER_BULLET.get(), x, y, z, level, new ItemStack(Items.WATER_BUCKET));
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MAX_LIFE, 40);
        builder.define(DATA_DAMAGE, 12.0F);
        builder.define(DATA_IS_DRAGON, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_IS_DRAGON.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float scale = computeGrowthScale(this.tickCount);
        float base = this.isDragon() ? ENTITY_SIZE * DRAGON_SIZE_MULT : ENTITY_SIZE;
        float size = Math.max(0.35F, base * scale);
        return EntityDimensions.scalable(size, size);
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

    @Override
    protected Item getDefaultItem() {
        return Items.WATER_BUCKET;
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

    public boolean isDragon() {
        return this.entityData.get(DATA_IS_DRAGON);
    }

    public void setDragon(boolean dragon) {
        this.entityData.set(DATA_IS_DRAGON, dragon);
        if (dragon) {
            this.jutsuPower = 90;
        }
        this.refreshDimensions();
    }

    @Override
    protected double getDefaultGravity() {
        return this.isNoGravity() ? 0.0D : 0.02D;
    }

    @Override
    public void tick() {
        Vec3 preMotion = this.getDeltaMovement();
        if (!this.hasMotionRot && preMotion.lengthSqr() > 1.0E-6D) {
            this.alignRotationToMovement();
        } else if (this.hasMotionRot) {
            this.prevMotionYaw = this.motionYaw;
            this.prevMotionPitch = this.motionPitch;
        }

        super.tick();

        if (this.tickCount <= 12) {
            this.refreshDimensions();
        }

        if (this.level().isClientSide()) {
            this.syncRotationFromMotion();
            float spread = 0.45F + 0.55F * computeGrowthScale(this.tickCount);
            double centerY = this.getY() + this.getBbHeight() * 0.45D;
            int splashCount = this.isDragon() ? 3 : 2;
            for (int i = 0; i < splashCount; i++) {
                double angle = (this.tickCount * 0.6D) + (i * Math.PI * 2.0D / splashCount);
                this.level().addParticle(ParticleTypes.SPLASH,
                        this.getX() + Math.cos(angle) * spread * 0.55D,
                        centerY + (this.random.nextDouble() - 0.5D) * spread * 0.5D,
                        this.getZ() + Math.sin(angle) * spread * 0.55D,
                        0.0D, 0.06D, 0.0D);
            }
            this.level().addParticle(
                    (this.tickCount & 1) == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.DRIPPING_WATER,
                    this.getX() + (this.random.nextDouble() - 0.5D) * spread,
                    centerY + (this.random.nextDouble() - 0.5D) * spread * 0.4D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * spread,
                    0.0D, -0.02D, 0.0D);
        } else if (this.level() instanceof ServerLevel serverLevel) {
            if (this.isDragon() && this.tickCount > 2) {
                this.steerTowardNearestTarget(serverLevel);
            }
            this.syncRotationFromMotion();

            if (this.isAlive()) {
                Entity owner = this.getOwner();
                AABB clashBox = this.getBoundingBox().inflate(this.isDragon() ? 0.65D : 0.35D);
                List<Entity> others = this.level().getEntities(this, clashBox,
                        e -> e instanceof JutsuProjectile
                                && (!(e instanceof JutsuVisualEffectEntity visual) || JutsuProjectile.isBarrierForProjectile(visual, owner))
                                && e.isAlive() && e != this && !this.isPassengerOfSameVehicle(e));
                for (Entity e : others) {
                    if (e instanceof JutsuProjectile other && this.isAlive() && e.isAlive()) {
                        if (other instanceof net.minecraft.world.entity.projectile.Projectile p && owner != null && p.getOwner() != null
                                && (p.getOwner() == owner || ShadowCloneEntity.areAllies(owner, p.getOwner()))) {
                            continue;
                        }
                        this.handleClash(other);
                        if (!this.isAlive()) {
                            return;
                        }
                    }
                }
            }

            if (this.tickCount >= this.getMaxLife()) {
                this.discard();
                return;
            }
            if (this.isAlive()) {
                int lightLevel = com.hamzazengin.shinobi.events.JutsuLightManager.resolveLightLevelForEntityClass(this.getClass());
                if (lightLevel > 0) {
                    com.hamzazengin.shinobi.events.JutsuLightManager.updateLight(
                            serverLevel, this, this.blockPosition(), lightLevel);
                }
            }
        }
    }

    private void steerTowardNearestTarget(ServerLevel serverLevel) {
        Vec3 motion = this.getDeltaMovement();
        double speed = motion.length();
        if (speed < 1.0E-4D) {
            return;
        }
        Vec3 forward = motion.scale(1.0D / speed);

        LivingEntity bestTarget = null;
        if (this.lockedTargetId >= 0) {
            Entity cached = serverLevel.getEntity(this.lockedTargetId);
            if (cached instanceof LivingEntity living && living.isAlive() && this.canHitEntity(living)) {
                Vec3 toTarget = living.getEyePosition().subtract(this.position());
                double distSq = toTarget.lengthSqr();
                if (distSq >= 1.0E-4D && distSq <= 196.0D
                        && forward.dot(toTarget) > 0.35D * Math.sqrt(distSq)) {
                    bestTarget = living;
                }
            }
            if (bestTarget == null) {
                this.lockedTargetId = -1;
            }
        }

        if (bestTarget == null || this.tickCount % 3 == 0) {
            AABB searchBox = this.getBoundingBox().inflate(12.0D);
            List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, searchBox,
                    e -> e.isAlive() && this.canHitEntity(e));
            LivingEntity scannedBest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (LivingEntity candidate : candidates) {
                Vec3 toTarget = candidate.getEyePosition().subtract(this.position());
                double distSq = toTarget.lengthSqr();
                if (distSq < 1.0E-4D || distSq > 196.0D) {
                    continue;
                }
                if (forward.dot(toTarget) > 0.35D * Math.sqrt(distSq) && distSq < bestDistSq) {
                    bestDistSq = distSq;
                    scannedBest = candidate;
                }
            }
            bestTarget = scannedBest;
            this.lockedTargetId = bestTarget != null ? bestTarget.getId() : -1;
        }

        if (bestTarget != null) {
            Vec3 desiredDir = bestTarget.getEyePosition().subtract(this.position()).normalize();
            Vec3 newDir = forward.scale(0.84D).add(desiredDir.scale(0.16D)).normalize();
            this.setDeltaMovement(newDir.scale(speed));
            this.needsSync = true;
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            Entity hitEntity = result.getEntity();
            Entity owner = this.getOwner();
            if (hitEntity == owner) {
                return;
            }
            this.directHitEntityId = hitEntity.getId();

            float dmg = this.getDamage();
            if (owner instanceof LivingEntity livingOwner) {
                hitEntity.hurtServer(serverLevel, serverLevel.damageSources().mobProjectile(this, livingOwner), dmg);
            } else {
                hitEntity.hurtServer(serverLevel, serverLevel.damageSources().drown(), dmg);
            }

            hitEntity.clearFire();
            if (hitEntity instanceof LivingEntity livingTarget) {
                double pushScale = this.isDragon() ? 1.85D : 1.45D;
                Vec3 motion = this.getDeltaMovement();
                Vec3 dir = motion.lengthSqr() > 1.0E-4D ? motion.normalize() : new Vec3(0, 0, 1);
                Vec3 push = dir.scale(pushScale).add(0.0D, this.isDragon() ? 0.45D : 0.35D, 0.0D);
                livingTarget.setDeltaMovement(push);
                livingTarget.needsSync = true;
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            Vec3 impactPos = result != null && result.getLocation() != null ? result.getLocation() : this.position();
            BlockPos impactBlock = BlockPos.containing(impactPos);
            extinguishNearbyNormalFires(serverLevel, impactBlock, EXTINGUISH_RADIUS);

            double splashRadius = this.isDragon() ? DRAGON_SPLASH_RADIUS : SPLASH_RADIUS;
            float splashDamage = this.getDamage() * SPLASH_DAMAGE_RATIO;
            Entity owner = this.getOwner();
            AABB splashBox = new AABB(
                    impactPos.x - splashRadius, impactPos.y - splashRadius, impactPos.z - splashRadius,
                    impactPos.x + splashRadius, impactPos.y + splashRadius, impactPos.z + splashRadius);
            List<LivingEntity> splashTargets = serverLevel.getEntitiesOfClass(LivingEntity.class, splashBox,
                    e -> e.isAlive()
                            && e.getId() != this.directHitEntityId
                            && e != owner
                            && !(owner != null && ShadowCloneEntity.areAllies(owner, e))
                            && e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).distanceToSqr(impactPos) <= splashRadius * splashRadius);
            for (LivingEntity splashTarget : splashTargets) {
                if (owner instanceof LivingEntity livingOwner) {
                    splashTarget.hurtServer(serverLevel, serverLevel.damageSources().mobProjectile(this, livingOwner), splashDamage);
                } else {
                    splashTarget.hurtServer(serverLevel, serverLevel.damageSources().drown(), splashDamage);
                }
                splashTarget.clearFire();
                Vec3 away = splashTarget.position().subtract(impactPos);
                Vec3 horizAway = new Vec3(away.x, 0.0D, away.z);
                Vec3 pushDir = horizAway.lengthSqr() > 1.0E-4D ? horizAway.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
                double knock = this.isDragon() ? 1.15D : 0.85D;
                splashTarget.setDeltaMovement(splashTarget.getDeltaMovement().add(pushDir.x * knock, 0.28D, pushDir.z * knock));
                splashTarget.needsSync = true;
            }

            serverLevel.playSound(null, impactBlock, ShinobiSounds.WATER_BULLET_IMPACT.get(), SoundSource.PLAYERS, 1.55F, this.isDragon() ? 0.85F : 0.96F);
            serverLevel.sendParticles(ParticleTypes.SPLASH,
                    impactPos.x, impactPos.y + 0.45D, impactPos.z,
                    this.isDragon() ? 45 : 32, 0.9D, 0.6D, 0.9D, 0.18D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP,
                    impactPos.x, impactPos.y + 0.45D, impactPos.z,
                    this.isDragon() ? 22 : 14, 0.7D, 0.5D, 0.7D, 0.10D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("MaxLife", this.getMaxLife());
        output.putFloat("Damage", this.getDamage());
        output.putBoolean("IsDragon", this.isDragon());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setMaxLife(input.getIntOr("MaxLife", 40));
        this.setDamage(input.getFloatOr("Damage", 12.0F));
        this.setDragon(input.getBooleanOr("IsDragon", false));
    }

    @Override
    public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        if (this.level() instanceof ServerLevel serverLevel
                && com.hamzazengin.shinobi.events.JutsuLightManager.hasActiveLights()) {
            com.hamzazengin.shinobi.events.JutsuLightManager.removeLight(serverLevel, this.getUUID());
        }
        super.remove(reason);
    }
}
