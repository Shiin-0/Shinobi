package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Kuchiyose no Jutsu summon entity supporting 4 distinct contracts:
 * Ninken (fast melee hound), Toad (high-jump AOE slam), Snake (venomous strike),
 * and Slug (ally healing & debuff cleanse pulse).
 */
public class ShinobiSummonEntity extends PathfinderMob {

    private static final double BASE_MAX_HEALTH = 32.0D;
    private static final double BASE_MOVEMENT_SPEED = 0.34D;
    private static final double BASE_ATTACK_DAMAGE = 6.0D;

    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(ShinobiSummonEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<String> DATA_CONTRACT =
            SynchedEntityData.defineId(ShinobiSummonEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_MASTERY_SCALE =
            SynchedEntityData.defineId(ShinobiSummonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_ACTION_TICKS =
            SynchedEntityData.defineId(ShinobiSummonEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUUID;
    private int lifetimeTicks = 600;
    private int specialCooldownTicks = 50;
    private int actionMaxTicks = 1;
    private int prevActionTicks = 0;
    private int clientActionTicks = 0;

    public ShinobiSummonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_CONTRACT, SummoningContract.NINKEN.getId());
        builder.define(DATA_MASTERY_SCALE, 1.0F);
        builder.define(DATA_ACTION_TICKS, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, BASE_ATTACK_DAMAGE)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true) {
            @Override
            public boolean canUse() {
                if (ShinobiSummonEntity.this.getContract() == SummoningContract.SLUG) {
                    return false;
                }
                return super.canUse();
            }
        });
        this.goalSelector.addGoal(2, new SummonFollowOwnerGoal(this, 1.2D));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new SummonOwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                (target, serverLevel) -> this.getContract() != SummoningContract.SLUG
                        && target instanceof Enemy
                        && !this.isAlliedToEntity(target)));
    }

    public SummoningContract getContract() {
        return SummoningContract.fromId(this.entityData.get(DATA_CONTRACT));
    }

    public void setContract(@Nullable SummoningContract contract) {
        SummoningContract resolved = contract != null ? contract : SummoningContract.NINKEN;
        this.entityData.set(DATA_CONTRACT, resolved.getId());
        this.setCustomName(Component.translatable(resolved.getTranslationKey()).withStyle(ChatFormatting.GOLD));
        this.setCustomNameVisible(true);
        this.refreshDimensions();
    }

    public float getMasteryScale() {
        return Mth.clamp(this.entityData.get(DATA_MASTERY_SCALE), 1.0F, 1.25F);
    }

    public void setMasteryScale(float scale) {
        this.entityData.set(DATA_MASTERY_SCALE, Mth.clamp(scale, 1.0F, 1.25F));
        this.refreshDimensions();
    }

    public int getActionTicks() {
        return Math.max(0, this.entityData.get(DATA_ACTION_TICKS));
    }

    public void triggerActionTicks(int ticks) {
        int resolved = Math.max(1, ticks);
        this.actionMaxTicks = resolved;
        this.entityData.set(DATA_ACTION_TICKS, resolved);
    }

    public float getActionAnimation(float partialTick) {
        int current = this.getActionTicks();
        if (current <= 0 && this.prevActionTicks <= 0) {
            return 0.0F;
        }
        float interpolated = Mth.lerp(partialTick, (float) this.prevActionTicks, (float) current);
        return Mth.clamp(1.0F - (interpolated / (float) Math.max(1, this.actionMaxTicks)), 0.0F, 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_CONTRACT.equals(key) || DATA_MASTERY_SCALE.equals(key)) {
            this.refreshDimensions();
        } else if (DATA_ACTION_TICKS.equals(key)) {
            int synced = this.getActionTicks();
            if (synced > this.clientActionTicks) {
                this.actionMaxTicks = Math.max(1, synced);
                this.prevActionTicks = synced;
            }
            this.clientActionTicks = synced;
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return getDimensionsForContract(this.getContract(), this.getMasteryScale());
    }

    public static EntityDimensions getDimensionsForContract(SummoningContract contract, float masteryScale) {
        SummoningContract resolved = contract != null ? contract : SummoningContract.NINKEN;
        float width;
        float height;
        switch (resolved) {
            case TOAD -> {
                width = 1.80F;
                height = 1.70F;
            }
            case SNAKE -> {
                width = 1.50F;
                height = 1.35F;
            }
            case SLUG -> {
                width = 1.60F;
                height = 1.15F;
            }
            default -> {
                width = 0.85F;
                height = 0.90F;
            }
        }
        float scale = Mth.clamp(masteryScale, 1.0F, 1.25F);
        return EntityDimensions.scalable(width * scale, height * scale);
    }

    public void applyContractStats(float powerMult) {
        this.applyContractStats(powerMult, (float) BASE_ATTACK_DAMAGE);
    }

    public void applyContractStats(float powerMult, float baseAttackDamage) {
        SummoningContract contract = this.getContract();
        double mult = Math.max(0.5D, powerMult);
        double resolvedBaseAttack = baseAttackDamage > 0.0F ? baseAttackDamage : BASE_ATTACK_DAMAGE;

        AttributeInstance maxHpAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            double maxHp = BASE_MAX_HEALTH * contract.getHealthMultiplier() * mult;
            maxHpAttr.setBaseValue(maxHp);
            this.setHealth((float) maxHp);
        }

        AttributeInstance speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(BASE_MOVEMENT_SPEED * contract.getSpeedMultiplier());
        }

        AttributeInstance attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            attackAttr.setBaseValue(resolvedBaseAttack * contract.getAttackDamageMultiplier() * mult);
        }
    }

    public void setOwner(@Nullable Player player) {
        if (player != null) {
            this.ownerUUID = player.getUUID();
            this.entityData.set(DATA_OWNER_UUID, Optional.of(EntityReference.of(player)));
        } else {
            this.ownerUUID = null;
            this.entityData.set(DATA_OWNER_UUID, Optional.empty());
        }
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.ownerUUID = uuid;
        if (uuid != null) {
            this.entityData.set(DATA_OWNER_UUID, Optional.of(EntityReference.of(uuid)));
        } else {
            this.entityData.set(DATA_OWNER_UUID, Optional.empty());
        }
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).map(EntityReference::getUUID).orElse(this.ownerUUID);
    }

    @Nullable
    public Player getOwner() {
        UUID uuid = this.getOwnerUUID();
        if (uuid == null) return null;
        return this.level().getPlayerByUUID(uuid);
    }

    public int getLifetimeTicks() {
        return this.lifetimeTicks;
    }

    public void setLifetimeTicks(int ticks) {
        this.lifetimeTicks = Math.max(1, ticks);
    }

    public boolean isAlliedToEntity(@Nullable Entity other) {
        if (other == null) return false;
        if (other == this) return true;
        UUID ownerId = this.getOwnerUUID();
        if (ownerId != null && ownerId.equals(other.getUUID())) {
            return true;
        }
        if (other instanceof ShinobiSummonEntity otherSummon) {
            UUID otherOwner = otherSummon.getOwnerUUID();
            return ownerId != null && ownerId.equals(otherOwner);
        }
        Player owner = this.getOwner();
        if (owner != null) {
            return ShadowCloneEntity.areAllies(owner, other);
        }
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (this.getContract() == SummoningContract.SLUG || this.isAlliedToEntity(target)) {
            return false;
        }
        return super.canAttack(target);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.isAlliedToEntity(source.getEntity()) || this.isAlliedToEntity(source.getDirectEntity())) {
            return false;
        }
        return super.hurtServer(serverLevel, source, amount);
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        boolean hit = super.doHurtTarget(serverLevel, target);
        if (hit) {
            this.triggerActionTicks(12);
            if (target instanceof LivingEntity livingTarget && !this.isAlliedToEntity(livingTarget)) {
                UUID ownerId = this.getOwnerUUID();
                long gameTime = serverLevel.getGameTime();
                SummoningContract contract = this.getContract();
                if (contract == SummoningContract.SNAKE) {
                    livingTarget.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                    livingTarget.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0));
                    SummonSynergyHelper.applyMark(livingTarget.getUUID(),
                            SummonSynergyHelper.MarkType.SNAKE_VENOM, ownerId, gameTime,
                            SummonSynergyHelper.SNAKE_VENOM_DURATION_TICKS);
                } else if (contract == SummoningContract.NINKEN) {
                    livingTarget.addEffect(new MobEffectInstance(MobEffects.GLOWING,
                            SummonSynergyHelper.NINKEN_MARK_GLOW_TICKS, 0, false, true));
                    SummonSynergyHelper.applyMark(livingTarget.getUUID(),
                            SummonSynergyHelper.MarkType.NINKEN_MARK, ownerId, gameTime,
                            SummonSynergyHelper.NINKEN_MARK_DURATION_TICKS);
                    serverLevel.sendParticles(ParticleTypes.CRIT,
                            livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.7D, livingTarget.getZ(),
                            6, 0.25D, 0.25D, 0.25D, 0.04D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }
        }
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.prevActionTicks = this.clientActionTicks;
            this.clientActionTicks = this.getActionTicks();
            return;
        }

        int currentAction = this.getActionTicks();
        if (currentAction > 0) {
            this.entityData.set(DATA_ACTION_TICKS, currentAction - 1);
        }

        if (--this.lifetimeTicks <= 0) {
            this.poof();
            return;
        }

        if (this.specialCooldownTicks > 0) {
            this.specialCooldownTicks--;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            SummoningContract contract = this.getContract();
            if (contract == SummoningContract.TOAD && this.specialCooldownTicks <= 0) {
                LivingEntity target = this.getTarget();
                if (target != null && target.isAlive() && this.distanceToSqr(target) <= 36.0D && this.onGround()) {
                    performToadSlam(serverLevel, target);
                    this.specialCooldownTicks = 80;
                }
            } else if (contract == SummoningContract.SLUG && this.specialCooldownTicks <= 0) {
                performSlugHealPulse(serverLevel);
                this.specialCooldownTicks = 60;
            }
        }
    }

    private void performToadSlam(ServerLevel serverLevel, LivingEntity target) {
        Vec3 dir = target.position().subtract(this.position()).normalize();
        this.setDeltaMovement(dir.x * 0.65D, 0.62D, dir.z * 0.65D);
        this.needsSync = true;
        this.triggerActionTicks(18);

        float slamDamage = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.85D);
        AABB area = this.getBoundingBox().inflate(4.5D, 2.0D, 4.5D);
        List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != this && e.isAlive() && !this.isAlliedToEntity(e));
        UUID ownerId = this.getOwnerUUID();
        long gameTime = serverLevel.getGameTime();

        for (LivingEntity enemy : enemies) {
            enemy.hurtServer(serverLevel, this.damageSources().mobAttack(this), slamDamage);
            Vec3 knock = enemy.position().subtract(this.position()).normalize();
            enemy.push(knock.x * 0.85D, 0.45D, knock.z * 0.85D);
            SummonSynergyHelper.applyMark(enemy.getUUID(),
                    SummonSynergyHelper.MarkType.TOAD_OIL, ownerId, gameTime,
                    SummonSynergyHelper.TOAD_OIL_DURATION_TICKS);
            serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                    enemy.getX(), enemy.getY() + enemy.getBbHeight() * 0.5D, enemy.getZ(),
                    6, 0.3D, 0.25D, 0.3D, 0.02D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.25D, this.getZ(),
                18, 1.2D, 0.25D, 1.2D, 0.06D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.NEUTRAL, 0.7f, 1.15f);
        JutsuLightManager.updateLight(serverLevel, this, this.blockPosition().above(),
                JutsuLightManager.LIGHT_FIRE_LIGHTNING, 8);
        PacketHandler.sendToTrackingAndSelf(
                new ClientCameraShakePacket(0.45F, 8, this.position(), 18.0F), this);
    }

    private void performSlugHealPulse(ServerLevel serverLevel) {
        Player owner = this.getOwner();
        long gameTime = serverLevel.getGameTime();
        AABB area = this.getBoundingBox().inflate(10.0D);
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && (e == this || (owner != null && (e == owner || ShadowCloneEntity.areAllies(owner, e)))));

        boolean healedAny = false;
        boolean anyCleansed = false;
        boolean restoredChakra = false;
        for (LivingEntity ally : nearby) {
            if (ally.getHealth() < ally.getMaxHealth()) {
                ally.heal(3.0F);
                healedAny = true;
            }
            boolean cleansed = ally.removeEffect(MobEffects.POISON)
                    | ally.removeEffect(MobEffects.WITHER)
                    | ally.removeEffect(MobEffects.SLOWNESS);
            if (cleansed) {
                anyCleansed = true;
            }
            if (ally instanceof Player allyPlayer && owner != null) {
                var data = allyPlayer.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA);
                if (allyPlayer == owner) {
                    data.addChakra(SummonSynergyHelper.SLUG_OWNER_CHAKRA_RESTORE);
                    SummonSynergyHelper.applySlugChakraLink(owner.getUUID(), gameTime);
                    restoredChakra = true;
                } else {
                    data.addChakra(SummonSynergyHelper.SLUG_ALLY_CHAKRA_RESTORE);
                    restoredChakra = true;
                }
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        allyPlayer.getX(), allyPlayer.getY() + allyPlayer.getBbHeight() * 0.55D, allyPlayer.getZ(),
                        5, 0.3D, 0.35D, 0.3D, 0.02D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
            if (cleansed || healedAny) {
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        ally.getX(), ally.getY() + ally.getBbHeight() * 0.6D, ally.getZ(),
                        6, 0.35D, 0.35D, 0.35D, 0.02D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
        }
        if (healedAny || anyCleansed || restoredChakra) {
            this.triggerActionTicks(24);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.NEUTRAL, 0.7f, 1.3f);
        }
    }

    public void poof() {
        if (this.level() instanceof ServerLevel serverLevel) {
            if (JutsuLightManager.hasActiveLights()) {
                JutsuLightManager.removeLight(serverLevel, this.getUUID());
            }
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.5D, this.getZ(),
                    24, 0.5D, 0.4D, 0.5D, 0.06D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, this.blockPosition(), ShinobiSounds.CLONE_POOF.get(),
                    SoundSource.PLAYERS, 1.0f, 0.9f);
        }
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        UUID owner = this.getOwnerUUID();
        if (owner != null) {
            output.store("OwnerUUID", UUIDUtil.CODEC, owner);
        }
        output.putString("Contract", this.getContract().getId());
        output.putFloat("MasteryScale", this.getMasteryScale());
        output.putInt("LifetimeTicks", this.lifetimeTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("OwnerUUID", UUIDUtil.CODEC).ifPresent(this::setOwnerUUID);
        this.setContract(SummoningContract.fromId(input.getStringOr("Contract", SummoningContract.NINKEN.getId())));
        this.setMasteryScale(input.getFloatOr("MasteryScale", 1.0F));
        this.lifetimeTicks = input.getIntOr("LifetimeTicks", 600);
        this.refreshDimensions();
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel serverLevel, DamageSource damageSource) {
        // Summons vanish into smoke on defeat
    }

    private static final class SummonFollowOwnerGoal extends Goal {
        private final ShinobiSummonEntity summon;
        private final double speedModifier;
        @Nullable
        private Player owner;
        private int timeToRecalcPath;

        SummonFollowOwnerGoal(ShinobiSummonEntity summon, double speedModifier) {
            this.summon = summon;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player owner = this.summon.getOwner();
            if (owner == null || !owner.isAlive() || owner.isSpectator()) {
                return false;
            }
            if (this.summon.distanceToSqr(owner) < 36.0D) {
                return false;
            }
            this.owner = owner;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.owner != null && this.owner.isAlive() && !this.summon.getNavigation().isDone()
                    && this.summon.distanceToSqr(this.owner) > 16.0D;
        }

        @Override
        public void start() {
            this.timeToRecalcPath = 0;
        }

        @Override
        public void stop() {
            this.owner = null;
            this.summon.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.owner == null) return;
            this.summon.getLookControl().setLookAt(this.owner, 10.0F, (float) this.summon.getMaxHeadXRot());
            if (--this.timeToRecalcPath <= 0) {
                this.timeToRecalcPath = 10;
                if (this.summon.distanceToSqr(this.owner) > 576.0D) {
                    net.minecraft.core.BlockPos ownerPos = this.owner.blockPosition();
                    Level lvl = this.summon.level();
                    for (int i = 0; i < 8; i++) {
                        int dx = this.summon.getRandom().nextIntBetweenInclusive(-2, 2);
                        int dz = this.summon.getRandom().nextIntBetweenInclusive(-2, 2);
                        net.minecraft.core.BlockPos candidate = ownerPos.offset(dx, 0, dz);
                        if (lvl.getBlockState(candidate).getCollisionShape(lvl, candidate).isEmpty()
                                && lvl.getBlockState(candidate).getFluidState().isEmpty()
                                && lvl.getBlockState(candidate.above()).getCollisionShape(lvl, candidate.above()).isEmpty()
                                && !lvl.getBlockState(candidate.below()).getCollisionShape(lvl, candidate.below()).isEmpty()) {
                            this.summon.snapTo(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D,
                                    this.summon.getYRot(), this.summon.getXRot());
                            this.summon.needsSync = true;
                            this.summon.getNavigation().stop();
                            break;
                        }
                    }
                } else {
                    this.summon.getNavigation().moveTo(this.owner, this.speedModifier);
                }
            }
        }
    }

    private static final class SummonOwnerHurtByTargetGoal extends TargetGoal {
        private final ShinobiSummonEntity summon;
        @Nullable
        private LivingEntity ownerLastHurtBy;
        private int timestamp;

        SummonOwnerHurtByTargetGoal(ShinobiSummonEntity summon) {
            super(summon, false);
            this.summon = summon;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (this.summon.getContract() == SummoningContract.SLUG) return false;
            Player owner = this.summon.getOwner();
            if (owner == null) return false;
            this.ownerLastHurtBy = owner.getLastHurtByMob();
            int i = owner.getLastHurtByMobTimestamp();
            return i != this.timestamp && this.ownerLastHurtBy != null
                    && !this.summon.isAlliedToEntity(this.ownerLastHurtBy)
                    && this.canAttack(this.ownerLastHurtBy, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurtBy);
            Player owner = this.summon.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtByMobTimestamp();
            }
            super.start();
        }
    }

    private static final class SummonOwnerHurtTargetGoal extends TargetGoal {
        private final ShinobiSummonEntity summon;
        @Nullable
        private LivingEntity ownerLastHurt;
        private int timestamp;

        SummonOwnerHurtTargetGoal(ShinobiSummonEntity summon) {
            super(summon, false);
            this.summon = summon;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (this.summon.getContract() == SummoningContract.SLUG) return false;
            Player owner = this.summon.getOwner();
            if (owner == null) return false;
            this.ownerLastHurt = owner.getLastHurtMob();
            int i = owner.getLastHurtMobTimestamp();
            return i != this.timestamp && this.ownerLastHurt != null
                    && !this.summon.isAlliedToEntity(this.ownerLastHurt)
                    && this.canAttack(this.ownerLastHurt, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            this.mob.setTarget(this.ownerLastHurt);
            Player owner = this.summon.getOwner();
            if (owner != null) {
                this.timestamp = owner.getLastHurtMobTimestamp();
            }
            super.start();
        }
    }
}
