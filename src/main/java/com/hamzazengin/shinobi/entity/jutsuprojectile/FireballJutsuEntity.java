package com.hamzazengin.shinobi.entity.jutsuprojectile;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.damagesource.ShinobiDamageSource;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.events.ElementalInteractionHandler;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.util.WorldProtectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Fire-nature jutsu projectile used by both Great Fireball ({@code FireballJutsuAbility})
 * and Phoenix Flower mini fireballs ({@code PhoenixFlowerAbility}), with growing hitboxes,
 * swept barrier/entity collision, elemental synergy/clash, LoS-checked AoE damage, and dynamic light.
 */
public class FireballJutsuEntity extends AbstractHurtingProjectile implements JutsuProjectile {

    public static final float INITIAL_SCALE = 0.35F;
    public static final float GROW_SCALE = 0.65F;
    public static final float GROW_TIME = 10.0F;
    public static final float ENTITY_SIZE = 2.4F;
    public static final float PHOENIX_MINI_SIZE_MULT = 0.36F;
    public static final double BASE_SPEED = 1.03125D;

    private static final EntityDataAccessor<Boolean> DATA_IMPACTED =
            SynchedEntityData.defineId(FireballJutsuEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_IMPACT_TICKS =
            SynchedEntityData.defineId(FireballJutsuEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHOENIX_MINI =
            SynchedEntityData.defineId(FireballJutsuEntity.class, EntityDataSerializers.BOOLEAN);

    public int time;
    public int lifeSpan = 43;
    public float explosionPower = 1.0F;

    private int jutsuPower = 60;
    private boolean windBoosted;
    private float phoenixMiniDamage = 6.0F;

    public FireballJutsuEntity(EntityType<FireballJutsuEntity> entityConstructor, Level level) {
        super(entityConstructor, level);
        this.accelerationPower = 0.1D;
    }

    public FireballJutsuEntity(EntityType<? extends AbstractHurtingProjectile> type,
                               double x, double y, double z,
                               double vx, double vy, double vz, Level level) {
        super(type, x, y, z, new Vec3(vx, vy, vz), level);
        this.accelerationPower = 0.1D;
    }

    public FireballJutsuEntity(LivingEntity shooter, double xVel, double yVel, double zVel) {
        this(ShinobiEntities.FIREBALL_JUTSU.get(),
                shooter.getX(), shooter.getEyeY() - 0.15D, shooter.getZ(),
                xVel, yVel, zVel, shooter.level());
        Vec3 look = shooter.getLookAngle();
        this.setPos(
                shooter.getX() + look.x * 0.9D,
                shooter.getEyeY() - 0.15D + look.y * 0.9D,
                shooter.getZ() + look.z * 0.9D
        );
        this.setOwner(shooter);
        this.setRot(shooter.getYRot(), shooter.getXRot());
        Vec3 dir = new Vec3(xVel, yVel, zVel);
        if (dir.lengthSqr() > 1.0E-6D) {
            this.setDeltaMovement(dir.normalize().scale(BASE_SPEED));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_IMPACTED, false);
        builder.define(DATA_IMPACT_TICKS, 0);
        builder.define(DATA_PHOENIX_MINI, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PHOENIX_MINI.equals(key)) {
            this.refreshDimensions();
        }
    }

    public boolean isWindBoosted() {
        return this.windBoosted;
    }

    public void markWindBoosted() {
        this.windBoosted = true;
    }

    public boolean isPhoenixMini() {
        return this.entityData.get(DATA_PHOENIX_MINI);
    }

    public void setPhoenixMini(float damage) {
        this.entityData.set(DATA_PHOENIX_MINI, true);
        this.phoenixMiniDamage = Math.max(1.0F, damage);
        this.jutsuPower = 25;
        this.lifeSpan = 50;
        this.refreshDimensions();
    }

    public void setPhoenixMini(float damage, Vec3 velocity, int lifeSpanTicks) {
        setPhoenixMini(damage);
        if (velocity != null && velocity.lengthSqr() > 1.0E-6D) {
            this.setDeltaMovement(velocity);
        }
        this.lifeSpan = Math.max(10, lifeSpanTicks);
    }

    @Override
    public ChakraElement getElement() {
        return ChakraElement.FIRE;
    }

    @Override
    public int getJutsuPower() {
        return this.jutsuPower;
    }

    @Override
    public void weaken(int amount) {
        this.jutsuPower = Math.max(0, this.jutsuPower - Math.max(0, amount));
        if (this.jutsuPower <= 0) {
            explodeAndDiscard();
        }
    }

    @Override
    public void explodeAndDiscard() {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            JutsuLightManager.removeLight(serverLevel, this.getUUID());
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    this.getX(), this.getY(), this.getZ(),
                    18, 0.5D, 0.5D, 0.5D, 0.08D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY(), this.getZ(),
                    10, 0.4D, 0.4D, 0.4D, 0.04D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        this.discard();
    }

    public void setFireballSpeedAndRange(float speedMult, int extraLife) {
        float clampedMult = Math.max(0.25F, speedMult);
        this.setDeltaMovement(this.getDeltaMovement().scale(clampedMult));
        if (extraLife > 0) {
            this.lifeSpan += extraLife;
        }
    }

    public void extinguishByWaterWall(ServerLevel serverLevel) {
        if (serverLevel != null) {
            JutsuLightManager.removeLight(serverLevel, this.getUUID());
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY(), this.getZ(),
                    18, 0.5D, 0.5D, 0.5D, 0.05D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.sendParticles(ParticleTypes.SPLASH,
                    this.getX(), this.getY(), this.getZ(),
                    14, 0.4D, 0.4D, 0.4D, 0.08D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        this.discard();
    }

    public boolean isImpacted() {
        return this.entityData.get(DATA_IMPACTED);
    }

    public int getImpactTicks() {
        return this.entityData.get(DATA_IMPACT_TICKS);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float growth = Mth.clamp(this.time / GROW_TIME, 0.0F, 1.0F);
        float scale = INITIAL_SCALE + GROW_SCALE * growth;
        float base = isPhoenixMini() ? ENTITY_SIZE * PHOENIX_MINI_SIZE_MULT : ENTITY_SIZE;
        float size = Math.max(0.2F, base * scale);
        return EntityDimensions.scalable(size, size);
    }

    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target == null || !target.isAlive() || target == this) {
            return false;
        }
        Entity owner = this.getOwner();
        if (target == owner) {
            return false;
        }
        if (target instanceof JutsuVisualEffectEntity visual) {
            return JutsuProjectile.isBarrierForProjectile(visual, owner);
        }
        if (owner != null && ShadowCloneEntity.areAllies(owner, target)) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        this.baseTick();
        this.time++;
        if (this.time <= (int) GROW_TIME) {
            this.refreshDimensions();
        }

        if (this.isImpacted()) {
            this.setDeltaMovement(Vec3.ZERO);
            int nextImpact = this.getImpactTicks() + 1;
            int maxImpactTicks = isPhoenixMini() ? 2 : 3;
            if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
                this.entityData.set(DATA_IMPACT_TICKS, nextImpact);
                spawnImpactRingParticles(serverLevel, nextImpact);
                if (nextImpact >= maxImpactTicks) {
                    JutsuLightManager.removeLight(serverLevel, this.getUUID());
                    this.discard();
                }
            }
            return;
        }

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            int lightLevel = JutsuLightManager.resolveLightLevelForEntity(this);
            if (lightLevel > 0) {
                JutsuLightManager.updateLight(serverLevel, this, this.blockPosition(), lightLevel);
            }

            if (this.isInWater()) {
                extinguishByWaterWall(serverLevel);
                return;
            }
            if (this.isInWaterOrRain()) {
                this.time++;
            }
            if (this.time >= this.lifeSpan) {
                extinguishByWaterWall(serverLevel);
                return;
            }

            Vec3 start = this.position();
            Vec3 velocity = this.getDeltaMovement();
            Vec3 end = start.add(velocity);

            if (checkWaterWallSweep(serverLevel, start, end)) {
                return;
            }
            if (this.tickCount % 2 == 0) {
                var nearbyWaters = serverLevel.getEntitiesOfClass(WaterBulletEntity.class,
                        this.getBoundingBox().inflate(1.25D), WaterBulletEntity::isAlive);
                if (!nearbyWaters.isEmpty()
                        && ElementalInteractionHandler.tryFireWaterClash(serverLevel, this, nearbyWaters.get(0))) {
                    return;
                }
            }
            checkAlliedElementalSynergies(start, end);

            HitResult hitResult = findSweptHit(start, end);
            if (hitResult != null && hitResult.getType() != HitResult.Type.MISS) {
                if (hitResult instanceof EntityHitResult entityHit) {
                    handleEntityCollision(serverLevel, entityHit);
                    return;
                }
                if (hitResult instanceof BlockHitResult blockHit) {
                    triggerImpact(serverLevel, blockHit.getLocation(), null);
                    return;
                }
            }

            this.setPos(end);
            this.updateRotation();
            double spread = isPhoenixMini() ? 0.22D : 0.65D;
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                    isPhoenixMini() ? 2 : 8, spread, spread, spread, 0.03D,
                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            if (!isPhoenixMini() && this.time % 2 == 0) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                        2, spread * 0.8D, spread * 0.8D, spread * 0.8D, 0.015D,
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        } else {
            this.setPos(this.position().add(this.getDeltaMovement()));
        }
    }

    private boolean checkWaterWallSweep(ServerLevel serverLevel, Vec3 start, Vec3 end) {
        AABB sweepBox = this.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.5D);
        List<JutsuVisualEffectEntity> visuals = serverLevel.getEntitiesOfClass(
                JutsuVisualEffectEntity.class, sweepBox,
                v -> v.isAlive() && v.getVisualType() == JutsuVisualEffectEntity.TYPE_WATER_WALL);
        for (JutsuVisualEffectEntity wall : visuals) {
            if (JutsuVisualEffectEntity.isBlockedByWaterWall(end, wall.position(),
                    JutsuVisualEffectEntity.WATER_WALL_WIDTH * 0.5D,
                    JutsuVisualEffectEntity.WATER_WALL_HEIGHT)
                    || wall.getBoundingBox().inflate(0.5D).clip(start, end).isPresent()) {
                extinguishByWaterWall(serverLevel);
                return true;
            }
        }
        return false;
    }

    private void checkAlliedElementalSynergies(Vec3 start, Vec3 end) {
        Entity owner = this.getOwner();
        AABB box = this.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.25D);
        List<Entity> nearby = this.level().getEntities(this, box, e -> e.isAlive() && e != owner);
        for (Entity other : nearby) {
            if (other instanceof EarthBulletEntity earthBullet
                    && !earthBullet.isMolten()
                    && (owner == null || earthBullet.getOwner() == owner || ShadowCloneEntity.areAllies(owner, earthBullet))) {
                ElementalInteractionHandler.igniteEarthWithFire(earthBullet, this);
            } else if (other instanceof VacuumSphereEntity vacuum
                    && !this.isWindBoosted()
                    && (owner == null || vacuum.getOwner() == owner || ShadowCloneEntity.areAllies(owner, vacuum))) {
                ElementalInteractionHandler.boostFireballWithWind(this);
            }
        }
    }

    @Nullable
    private HitResult findSweptHit(Vec3 start, Vec3 end) {
        BlockHitResult blockHit = this.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 entityEnd = end;
        if (blockHit.getType() != HitResult.Type.MISS) {
            BlockState hitState = this.level().getBlockState(blockHit.getBlockPos());
            if (hitState.is(Blocks.LIGHT) || hitState.getCollisionShape(this.level(), blockHit.getBlockPos()).isEmpty()) {
                blockHit = null;
            } else {
                entityEnd = blockHit.getLocation();
            }
        } else {
            blockHit = null;
        }

        AABB searchBox = this.getBoundingBox().expandTowards(entityEnd.subtract(start)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                this.level(), this, start, entityEnd, searchBox, this::canHitEntity);
        return entityHit != null ? entityHit : blockHit;
    }

    private void handleEntityCollision(ServerLevel serverLevel, EntityHitResult hit) {
        Entity target = hit.getEntity();
        if (target instanceof JutsuVisualEffectEntity visual
                && visual.getVisualType() == JutsuVisualEffectEntity.TYPE_WATER_WALL) {
            extinguishByWaterWall(serverLevel);
            return;
        }
        if (target instanceof JutsuProjectile otherProjectile) {
            this.handleClash(otherProjectile);
            if (!this.isAlive()) {
                return;
            }
        }
        triggerImpact(serverLevel, hit.getLocation(), target);
    }

    private void triggerImpact(ServerLevel serverLevel, Vec3 impactPos, @Nullable Entity directTarget) {
        this.setPos(impactPos);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_IMPACTED, true);
        this.entityData.set(DATA_IMPACT_TICKS, 0);

        Entity owner = this.getOwner();
        float baseDamage;
        double radius;

        if (isPhoenixMini()) {
            baseDamage = this.phoenixMiniDamage;
            radius = this.windBoosted ? 3.0D : 2.0D;
        } else {
            int tier = 1;
            if (owner instanceof Player player) {
                var data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
                baseDamage = ShinobiAbilities.FIREBALL.get().getDamage(data);
                tier = Ability.getMasteryTier(data.getMastery(ShinobiAbilities.FIREBALL.getId()));
            } else if (owner instanceof ShadowCloneEntity clone) {
                int sageStage = clone.hasActiveAbility("sage_mode") ? Math.max(1, clone.getSageModeStage()) : 0;
                boolean hasRinnegan = clone.hasActiveAbility("rinnegan");
                baseDamage = ShinobiAbilities.FIREBALL.get().getDamage()
                        * ShadowCloneEntity.computeCloneJutsuDamageMultiplier(sageStage, hasRinnegan);
            } else {
                baseDamage = ShinobiAbilities.FIREBALL.get().getDamage();
            }
            radius = tier >= 5 ? 10.0D : (tier >= 3 ? 9.0D : 8.0D);
            radius *= Math.max(0.5F, this.explosionPower);
        }

        AABB aoeBox = new AABB(impactPos, impactPos).inflate(radius);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, aoeBox,
                e -> e.isAlive() && e != owner && (owner == null || !ShadowCloneEntity.areAllies(owner, e)));

        DamageSource damageSource = ShinobiDamageSource.fireball(this, owner);
        for (LivingEntity victim : victims) {
            double dist = victim.position().distanceTo(impactPos);
            if (dist > radius) {
                continue;
            }
            if (victim != directTarget && !hasLineOfSight(serverLevel, impactPos, victim)) {
                continue;
            }
            float falloff = (float) Math.max(0.25D, 1.0D - (dist / (radius * 1.2D)));
            victim.hurtServer(serverLevel, damageSource, baseDamage * falloff);
            victim.igniteForSeconds(isPhoenixMini() ? 3.0F : 5.0F);
        }

        if (ShinobiConfig.jutsuWorldDamage) {
            placeSurroundingFires(serverLevel, BlockPos.containing(impactPos), isPhoenixMini() ? 1 : 3);
        }

        serverLevel.playSound(null, impactPos.x, impactPos.y, impactPos.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                isPhoenixMini() ? 0.8F : 1.6F, isPhoenixMini() ? 1.3F : 0.9F);
        spawnImpactRingParticles(serverLevel, 1);
    }

    private boolean hasLineOfSight(ServerLevel level, Vec3 origin, LivingEntity target) {
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        double totalDist = origin.distanceTo(targetCenter);
        if (totalDist < 0.25D) {
            return true;
        }
        BlockHitResult clip = level.clip(new ClipContext(
                origin, targetCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (clip.getType() == HitResult.Type.MISS) {
            return true;
        }
        double hitDist = origin.distanceTo(clip.getLocation());
        return hitDist >= totalDist * 0.85D;
    }

    private static final Identifier FIREBALL_RING_EFFECT_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball_impact_ring");

    private void placeSurroundingFires(ServerLevel level, BlockPos center, int fireRadius) {
        for (int dx = -fireRadius; dx <= fireRadius; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -fireRadius; dz <= fireRadius; dz++) {
                    if (dx * dx + dz * dz > fireRadius * fireRadius) {
                        continue;
                    }
                    if (level.getRandom().nextFloat() > 0.30F) {
                        continue;
                    }
                    BlockPos candidate = center.offset(dx, dy, dz);
                    BlockPos below = candidate.below();
                    if (!level.isLoaded(candidate) || !level.isLoaded(below)) {
                        continue;
                    }
                    if (level.getBlockState(candidate).isAir()
                            && level.getBlockState(below).isSolidRender()) {
                        BlockState fireState = BaseFireBlock.getState(level, candidate);
                        if (WorldProtectionHelper.canPlaceBlock(level, candidate, fireState, this.getOwner())) {
                            level.setBlockAndUpdate(candidate, fireState);
                        }
                    }
                }
            }
        }
    }

    private void spawnImpactRingParticles(ServerLevel level, int ringStep) {
        double ringRadius = (isPhoenixMini() ? 0.8D : 1.8D) * ringStep;
        PacketDistributor.sendToPlayersNear(
                level,
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                96.0D,
                new ClientJutsuEffectPacket(
                        FIREBALL_RING_EFFECT_ID,
                        this.position(),
                        Vec3.ZERO,
                        (float) ringRadius,
                        isPhoenixMini() ? 1 : 0
                )
        );
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Time", this.time);
        output.putInt("LifeSpan", this.lifeSpan);
        output.putFloat("ExplosionPower", this.explosionPower);
        output.putInt("JutsuPower", this.jutsuPower);
        output.putBoolean("WindBoosted", this.windBoosted);
        output.putBoolean("PhoenixMini", this.isPhoenixMini());
        output.putFloat("PhoenixMiniDamage", this.phoenixMiniDamage);
        output.putBoolean("Impacted", this.isImpacted());
        output.putInt("ImpactTicks", this.getImpactTicks());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.time = input.getIntOr("Time", 0);
        this.lifeSpan = input.getIntOr("LifeSpan", 43);
        this.explosionPower = input.getFloatOr("ExplosionPower", 1.0F);
        this.jutsuPower = input.getIntOr("JutsuPower", 60);
        this.windBoosted = input.getBooleanOr("WindBoosted", false);
        this.entityData.set(DATA_PHOENIX_MINI, input.getBooleanOr("PhoenixMini", false));
        this.phoenixMiniDamage = input.getFloatOr("PhoenixMiniDamage", 6.0F);
        this.entityData.set(DATA_IMPACTED, input.getBooleanOr("Impacted", false));
        this.entityData.set(DATA_IMPACT_TICKS, input.getIntOr("ImpactTicks", 0));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public float getLightLevelDependentMagicValue() {
        return 1.0F;
    }
}
