package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneFollowOwnerGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneHoldPositionGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneOwnerHurtByTargetGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneOwnerHurtTargetGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.ClonePatrolAroundOwnerGoal;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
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

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

public class ShadowCloneEntity extends PathfinderMob {

    public static final int MODE_FOLLOW = 0;
    public static final int MODE_PATROL = 1;
    public static final int MODE_HOLD = 2;

    private static final EntityDataAccessor<Optional<net.minecraft.world.entity.EntityReference<LivingEntity>>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<String> DATA_OWNER_NAME =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFESPAN =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_IS_SLIM =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_COMMAND_MODE =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUUID;
    private int lifeTicks = 600; // 30 seconds default
    private final java.util.List<Identifier> unlockedCloneJutsus = new java.util.ArrayList<>();
    private int cloneJutsuCooldown = 0;
    private boolean fastJutsuCooldown = false;
    private boolean decoyMode = false;

    public void setDecoyMode(boolean decoyMode) {
        this.decoyMode = decoyMode;
        if (decoyMode) {
            this.setNoAi(true);
        }
    }

    public boolean isDecoyMode() {
        return this.decoyMode;
    }

    public ShadowCloneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
    }

    public void setUnlockedCloneJutsus(java.util.List<Identifier> jutsus) {
        this.unlockedCloneJutsus.clear();
        if (jutsus != null) {
            this.unlockedCloneJutsus.addAll(jutsus);
        }
    }

    public java.util.List<Identifier> getUnlockedCloneJutsus() {
        return this.unlockedCloneJutsus;
    }

    public void setFastJutsuCooldown(boolean fast) {
        this.fastJutsuCooldown = fast;
    }

    public boolean isFastJutsuCooldown() {
        return this.fastJutsuCooldown;
    }

    public int getCloneJutsuCooldown() {
        return this.cloneJutsuCooldown;
    }

    public void setCloneJutsuCooldown(int ticks) {
        this.cloneJutsuCooldown = ticks;
    }

    private static final EntityDataAccessor<String> DATA_ACTIVE_ABILITIES =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_SHARINGAN_STAGE =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HACHIMON_GATE =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SAGE_MODE_STAGE =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_ACTIVE_HAND_JUTSU =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.STRING);

    public static final float ARMORED_SUSANOO_MELEE_MULTIPLIER = 1.25F;
    public static final float ARMORED_SUSANOO_CLEAVE_DAMAGE = 6.0F;
    public static final float RIBCAGE_SUSANOO_AURA_DAMAGE = 3.9F;
    private static final Identifier ARMORED_SUSANOO_KB_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "clone_armored_susanoo_kb");
    private static final Identifier CLONE_BONUS_DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(com.hamzazengin.shinobi.ShinobiMod.MOD_ID, "clone_bonus_melee_damage");
    private static final DustParticleOptions SAGE_CLONE_AURA_DUST = new DustParticleOptions(0xFFFFAA22, 1.15F);
    private static final DustParticleOptions SUSANOO_PURPLE_DUST = new DustParticleOptions(0xFFAA44EE, 1.35F);

    private int activeHandJutsuTicks = 0;
    private long pretaCooldownUntilTick = 0L;
    private long sharinganDodgeCooldownUntilTick = 0L;
    private long sharinganGenjutsuCooldownUntilTick = 0L;
    private java.util.Set<String> cachedActiveAbilities = java.util.Collections.emptySet();
    private String lastParsedAbilitiesData = "";
    private final net.minecraft.core.BlockPos.MutableBlockPos waterWalkCheckPos = new net.minecraft.core.BlockPos.MutableBlockPos();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER_UUID, Optional.empty());
        builder.define(DATA_OWNER_NAME, "");
        builder.define(DATA_MAX_LIFESPAN, 600);
        builder.define(DATA_IS_SLIM, false);
        builder.define(DATA_COMMAND_MODE, MODE_FOLLOW);
        builder.define(DATA_ACTIVE_ABILITIES, "");
        builder.define(DATA_SHARINGAN_STAGE, 0);
        builder.define(DATA_HACHIMON_GATE, 0);
        builder.define(DATA_SAGE_MODE_STAGE, 0);
        builder.define(DATA_ACTIVE_HAND_JUTSU, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACTIVE_ABILITIES.equals(key)) {
            this.refreshActiveAbilitiesCache(this.entityData.get(DATA_ACTIVE_ABILITIES));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0D) // 2 hearts base health
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new CloneWaterWalkNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return ShadowCloneEntity.this.isUnderWater() && super.canUse();
            }
        });
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(2, new CloneJutsuAttackGoal(this));
        this.goalSelector.addGoal(3, new CloneFollowOwnerGoal(this, 1.25D));
        this.goalSelector.addGoal(3, new ClonePatrolAroundOwnerGoal(this, 1.05D));
        this.goalSelector.addGoal(3, new CloneHoldPositionGoal(this, 1.15D));
        this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0D) {
            @Override
            public boolean canUse() {
                if (ShadowCloneEntity.this.getCommandMode() == MODE_HOLD
                        || ShadowCloneEntity.this.getCommandMode() == MODE_PATROL) return false;
                return super.canUse();
            }
        });
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new CloneOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new CloneOwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                (target, serverLevel) -> target instanceof Enemy && !(target instanceof ShadowCloneEntity) && (this.ownerUUID == null || !target.getUUID().equals(this.ownerUUID))));
    }

    private static final class CloneWalkNodeEvaluator extends net.minecraft.world.level.pathfinder.WalkNodeEvaluator {
        @Override
        public net.minecraft.world.level.pathfinder.PathType getPathType(
                net.minecraft.world.level.pathfinder.PathfindingContext context, int x, int y, int z) {
            net.minecraft.world.level.pathfinder.PathType type = super.getPathType(context, x, y, z);
            if (type == net.minecraft.world.level.pathfinder.PathType.WATER) {
                return net.minecraft.world.level.pathfinder.PathType.WALKABLE;
            }
            if (type == net.minecraft.world.level.pathfinder.PathType.OPEN) {
                net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
                if (!context.level().getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                        && context.level().getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                    return net.minecraft.world.level.pathfinder.PathType.WALKABLE;
                }
            }
            return type;
        }

        @Override
        protected double getFloorLevel(net.minecraft.core.BlockPos pos) {
            if (this.currentContext != null
                    && !this.currentContext.level().getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                    && this.currentContext.level().getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                return (double) pos.getY();
            }
            return super.getFloorLevel(pos);
        }
    }

    private static final class CloneWaterWalkNavigation extends net.minecraft.world.entity.ai.navigation.GroundPathNavigation {
        CloneWaterWalkNavigation(ShadowCloneEntity clone, Level level) {
            super(clone, level);
        }

        @Override
        protected net.minecraft.world.level.pathfinder.PathFinder createPathFinder(int maxVisitedNodes) {
            this.nodeEvaluator = new CloneWalkNodeEvaluator();
            return new net.minecraft.world.level.pathfinder.PathFinder(this.nodeEvaluator, maxVisitedNodes);
        }

        @Override
        protected boolean canUpdatePath() {
            return this.mob.onGround() || this.mob.isInWater() || this.mob.isInLiquid();
        }

        @Override
        public boolean isStableDestination(net.minecraft.core.BlockPos pos) {
            if (!this.level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                    && this.level.getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                return true;
            }
            return this.level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) || super.isStableDestination(pos);
        }
    }

    public void setOwner(Player player) {
        if (player != null) {
            this.ownerUUID = player.getUUID();
            this.entityData.set(DATA_OWNER_UUID, Optional.of(net.minecraft.world.entity.EntityReference.of(player)));
            String name = player.getGameProfile().name();
            this.entityData.set(DATA_OWNER_NAME, name);
            this.setCustomName(player.getName());
            this.setCustomNameVisible(true);

            // Copy player equipment
            for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                net.minecraft.world.item.ItemStack stack = player.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    this.setItemSlot(slot, stack.copy());
                    this.setDropChance(slot, 0.0F); // Prevent duplication
                }
            }
        }
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).map(net.minecraft.world.entity.EntityReference::getUUID).orElse(this.ownerUUID);
    }

    public String getOwnerName() {
        return this.entityData.get(DATA_OWNER_NAME);
    }

    public void setMaxLifespan(int ticks) {
        this.lifeTicks = ticks;
        this.entityData.set(DATA_MAX_LIFESPAN, ticks);
    }

    public int getMaxLifespan() {
        return this.entityData.get(DATA_MAX_LIFESPAN);
    }

    @Nullable
    public Player getOwner() {
        UUID uuid = this.getOwnerUUID();
        if (uuid == null) return null;
        return this.level().getPlayerByUUID(uuid);
    }

    @Nullable
    private net.minecraft.core.BlockPos holdAnchorPos;

    @Nullable
    public net.minecraft.core.BlockPos getHoldAnchorPos() {
        return this.holdAnchorPos;
    }

    public int getCommandMode() {
        return this.entityData.get(DATA_COMMAND_MODE);
    }

    public void setCommandMode(int mode) {
        this.entityData.set(DATA_COMMAND_MODE, mode);
        if (mode == MODE_HOLD) {
            this.holdAnchorPos = this.blockPosition();
        }
    }

    public void setIsSlim(boolean slim) {
        this.entityData.set(DATA_IS_SLIM, slim);
    }

    public boolean isSlim() {
        return this.entityData.get(DATA_IS_SLIM);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getUUID().equals(this.getOwnerUUID()) && player.isCrouching()) {
            if (!this.level().isClientSide()) {
                int nextMode = (this.getCommandMode() + 1) % 3;
                java.util.List<ShadowCloneEntity> clones = this.level().getEntitiesOfClass(
                        ShadowCloneEntity.class,
                        player.getBoundingBox().inflate(64.0D),
                        c -> player.getUUID().equals(c.getOwnerUUID())
                );
                for (ShadowCloneEntity clone : clones) {
                    clone.setCommandMode(nextMode);
                }

                String modeKey = switch (nextMode) {
                    case MODE_PATROL -> "naruto.clone.mode.patrol";
                    case MODE_HOLD -> "naruto.clone.mode.hold";
                    default -> "naruto.clone.mode.follow";
                };

                player.sendOverlayMessage(
                        net.minecraft.network.chat.Component.translatable("naruto.clone.order",
                                net.minecraft.network.chat.Component.translatable(modeKey))
                );
                this.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        UUID owner = this.getOwnerUUID();
        if (owner != null) {
            output.store("Owner", UUIDUtil.CODEC, owner);
        }
        output.putString("OwnerName", this.getOwnerName());
        output.putInt("LifeTicks", this.lifeTicks);
        output.putInt("MaxLifespan", this.getMaxLifespan());
        output.putBoolean("IsSlim", this.isSlim());
        output.putInt("CommandMode", this.getCommandMode());
        output.putString("ActiveAbilities", this.entityData.get(DATA_ACTIVE_ABILITIES));
        output.putInt("SharinganStage", this.getSharinganStage());
        output.putInt("HachimonGate", this.getHachimonGate());
        output.putInt("SageModeStage", this.getSageModeStage());
        output.putString("ActiveHandJutsu", this.getActiveHandJutsu());
        output.putInt("ActiveHandJutsuTicks", this.activeHandJutsuTicks);
        output.putBoolean("DecoyMode", this.decoyMode);
        output.putBoolean("FastJutsuCooldown", this.fastJutsuCooldown);
        if (!this.unlockedCloneJutsus.isEmpty()) {
            output.store("UnlockedCloneJutsus", net.minecraft.resources.Identifier.CODEC.listOf(),
                    java.util.List.copyOf(this.unlockedCloneJutsus));
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Owner", UUIDUtil.CODEC).ifPresent(uuid -> {
            this.ownerUUID = uuid;
            this.entityData.set(DATA_OWNER_UUID, Optional.of(net.minecraft.world.entity.EntityReference.of(uuid)));
        });
        this.entityData.set(DATA_OWNER_NAME, input.getStringOr("OwnerName", ""));
        this.lifeTicks = input.getIntOr("LifeTicks", 600);
        this.entityData.set(DATA_MAX_LIFESPAN, input.getIntOr("MaxLifespan", 600));
        this.entityData.set(DATA_IS_SLIM, input.getBooleanOr("IsSlim", false));
        this.setCommandMode(input.getIntOr("CommandMode", MODE_FOLLOW));
        this.entityData.set(DATA_ACTIVE_ABILITIES, input.getStringOr("ActiveAbilities", ""));
        this.entityData.set(DATA_SHARINGAN_STAGE, input.getIntOr("SharinganStage", 0));
        this.entityData.set(DATA_HACHIMON_GATE, input.getIntOr("HachimonGate", 0));
        this.entityData.set(DATA_SAGE_MODE_STAGE, clampSageModeStage(input.getIntOr("SageModeStage", 0)));
        this.entityData.set(DATA_ACTIVE_HAND_JUTSU, input.getStringOr("ActiveHandJutsu", ""));
        this.activeHandJutsuTicks = input.getIntOr("ActiveHandJutsuTicks", 0);
        this.setDecoyMode(input.getBooleanOr("DecoyMode", false));
        this.fastJutsuCooldown = input.getBooleanOr("FastJutsuCooldown", false);
        this.unlockedCloneJutsus.clear();
        input.read("UnlockedCloneJutsus", net.minecraft.resources.Identifier.CODEC.listOf())
                .ifPresent(this.unlockedCloneJutsus::addAll);
        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
        if (this.hasActiveAbility("armored_susanoo")) {
            this.applyArmoredSusanooKnockbackResistance();
        }
    }

    @Override
    public boolean canStandOnFluid(net.minecraft.world.level.material.FluidState fluidState) {
        if (fluidState.is(net.minecraft.tags.FluidTags.WATER)) {
            return true;
        }
        return super.canStandOnFluid(fluidState);
    }

    private boolean isWaterBlock(net.minecraft.core.BlockPos pos) {
        net.minecraft.world.level.material.FluidState fluidState = this.level().getFluidState(pos);
        return fluidState.is(net.minecraft.tags.FluidTags.WATER);
    }

    public boolean isStandingOnWaterSurface() {
        if (this.isInWater() || this.isSpectator()) {
            return false;
        }
        net.minecraft.core.BlockPos below = net.minecraft.core.BlockPos.containing(this.getX(), this.getY() - 0.15D, this.getZ());
        if (isWaterBlock(below)) {
            return true;
        }
        net.minecraft.core.BlockPos justBelow = net.minecraft.core.BlockPos.containing(this.getX(), this.getY() - 0.05D, this.getZ());
        return isWaterBlock(justBelow);
    }

    private void updateWaterWalkMovement() {
        int blockX = (int) Math.floor(this.getX());
        int blockZ = (int) Math.floor(this.getZ());
        net.minecraft.core.BlockPos.MutableBlockPos mutablePos = this.waterWalkCheckPos;

        boolean steadyCheck = isWaterBlock(mutablePos.set(blockX, (int) Math.round(this.getY() - 0.56f), blockZ));
        boolean pushUpFast = isWaterBlock(mutablePos.set(blockX, (int) Math.round(this.getY()), blockZ));
        boolean pushUpNormal = isWaterBlock(mutablePos.set(blockX, (int) Math.round(this.getY() - 0.47f), blockZ));

        if (!steadyCheck && !pushUpFast && !pushUpNormal) {
            return;
        }

        net.minecraft.world.phys.Vec3 vec = this.getDeltaMovement();
        double resultingYSpeed = vec.y();
        if (this.isInWater() && pushUpFast) {
            resultingYSpeed = Math.min(0.6D, resultingYSpeed + 0.2D);
        } else if (this.isInWater() && pushUpNormal) {
            resultingYSpeed = Math.min(0.2D, resultingYSpeed + 0.1D);
        } else if (steadyCheck && resultingYSpeed < 0.0D) {
            resultingYSpeed = 0.0D;
            this.resetFallDistance();
            this.setOnGround(true);
        }
        this.setDeltaMovement(vec.x(), resultingYSpeed, vec.z());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isSpectator() && this.isAlive()) {
            this.updateWaterWalkMovement();
        }
        if (!this.level().isClientSide()) {
            if (this.cloneJutsuCooldown > 0) {
                this.cloneJutsuCooldown--;
            }
            if (this.activeHandJutsuTicks > 0) {
                this.activeHandJutsuTicks--;
                if (this.activeHandJutsuTicks == 0) {
                    this.entityData.set(DATA_ACTIVE_HAND_JUTSU, "");
                }
            }
            if (this.level() instanceof ServerLevel serverLevel) {
                int handLightLevel = this.activeHandJutsuTicks > 0
                        ? com.hamzazengin.shinobi.events.JutsuLightManager.resolveLightLevelForHandJutsu(this.getActiveHandJutsu())
                        : com.hamzazengin.shinobi.events.JutsuLightManager.LIGHT_NONE;
                if (handLightLevel > 0) {
                    com.hamzazengin.shinobi.events.JutsuLightManager.updateLight(
                            serverLevel, this, this.blockPosition().above(), handLightLevel);
                } else if (com.hamzazengin.shinobi.events.JutsuLightManager.hasActiveLights()) {
                    com.hamzazengin.shinobi.events.JutsuLightManager.removeLight(serverLevel, this.getUUID());
                }
                if (this.tickCount % 4 == 0 && (this.hasActiveAbility("sage_mode") || this.getSageModeStage() > 0)) {
                    serverLevel.sendParticles(SAGE_CLONE_AURA_DUST,
                            this.getX(), this.getY() + 0.95D, this.getZ(),
                            3, 0.35D, 0.45D, 0.35D, 0.02D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            this.getX(), this.getY() + 1.0D, this.getZ(),
                            1, 0.25D, 0.4D, 0.25D, 0.01D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }
            if (this.tickCount % 20 == 0 && this.level() instanceof ServerLevel serverLevel) {
                applyPeriodicAbilityEffects(serverLevel);
            }
            this.lifeTicks--;
            if (this.lifeTicks <= 0) {
                this.poof();
            }
        }
    }

    private void applyPeriodicAbilityEffects(ServerLevel serverLevel) {
        if (this.hasActiveAbility("byakugan")) {
            net.minecraft.world.phys.AABB field = this.getBoundingBox().inflate(24.0D);
            java.util.List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                    e -> e != this && e.isAlive() && !areAllies(this, e));
            for (LivingEntity entity : nearby) {
                entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.GLOWING, 30, 0, false, false, false));
            }
        }
        int sharinganStage = this.getSharinganStage();
        if (this.hasActiveAbility("sharingan") && sharinganStage > 0) {
            double radius = 6.0D + Math.max(0, sharinganStage - 1) * 2.0D;
            int slowAmp = sharinganStage >= 3 ? 1 : 0;
            boolean applyWeakness = sharinganStage >= 2;
            net.minecraft.world.phys.AABB field = this.getBoundingBox().inflate(radius);
            java.util.List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, field,
                    e -> e != this && e.isAlive() && !areAllies(this, e));
            for (LivingEntity enemy : enemies) {
                enemy.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.SLOWNESS, 40, slowAmp, false, false));
                if (applyWeakness) {
                    enemy.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WEAKNESS, 40, 0, false, false));
                }
            }
        }
        if (this.hasActiveAbility("sage_mode")) {
            int sageStage = Math.max(1, this.getSageModeStage());
            double sensingRadius = com.hamzazengin.shinobi.capabilities.SageModeHelper.getSageSensoryRadius(sageStage);
            double maxDistSq = sensingRadius * sensingRadius;
            net.minecraft.world.phys.AABB senseBox = this.getBoundingBox().inflate(sensingRadius);
            java.util.List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, senseBox,
                    e -> e != this && e.isAlive() && !e.isSpectator() && !areAllies(this, e)
                            && this.distanceToSqr(e) <= maxDistSq);
            for (LivingEntity entity : nearby) {
                entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.GLOWING, 30, 0, false, false, false));
            }
            serverLevel.sendParticles(SAGE_CLONE_AURA_DUST,
                    this.getX(), this.getY() + 0.95D, this.getZ(),
                    5, 0.35D, 0.45D, 0.35D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
        if (this.hasActiveAbility("armored_susanoo")) {
            net.minecraft.world.effect.MobEffectInstance existingAbs = this.getEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
            if (existingAbs == null || existingAbs.getAmplifier() < 1 || this.tickCount % 100 == 0) {
                this.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.ABSORPTION, 120, 1, false, false, false));
            }
            net.minecraft.world.phys.AABB auraBox = this.getBoundingBox().inflate(3.2D);
            java.util.List<LivingEntity> nearbyHostiles = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e.isAlive() && e != this && !areAllies(this, e));
            for (LivingEntity target : nearbyHostiles) {
                net.minecraft.world.phys.Vec3 delta = target.position().subtract(this.position());
                net.minecraft.world.phys.Vec3 horiz = new net.minecraft.world.phys.Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    net.minecraft.world.phys.Vec3 push = horiz.normalize().scale(0.55D);
                    target.push(push.x, 0.18D, push.z);
                    target.needsSync = true;
                }
            }
            serverLevel.sendParticles(SUSANOO_PURPLE_DUST,
                    this.getX(), this.getY() + 1.05D, this.getZ(),
                    5, 0.65D, 0.75D, 0.65D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        } else if (this.hasActiveAbility("susanoo_ribcage")) {
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX() + (this.getRandom().nextDouble() - 0.5) * 1.5,
                    this.getY() + 0.15,
                    this.getZ() + (this.getRandom().nextDouble() - 0.5) * 1.5,
                    1, 0, 0.02, 0, 0.01,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            net.minecraft.world.phys.AABB auraBox = this.getBoundingBox().inflate(3.0D);
            java.util.List<LivingEntity> enemies = serverLevel.getEntitiesOfClass(LivingEntity.class, auraBox,
                    e -> e != this && e.isAlive() && !areAllies(this, e));
            for (LivingEntity enemy : enemies) {
                net.minecraft.world.phys.Vec3 delta = enemy.position().subtract(this.position());
                net.minecraft.world.phys.Vec3 horiz = new net.minecraft.world.phys.Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    net.minecraft.world.phys.Vec3 push = horiz.normalize().scale(1.2D);
                    enemy.push(push.x, 0.45D, push.z);
                    enemy.needsSync = true;
                }
                enemy.hurtServer(serverLevel, serverLevel.damageSources().mobAttack(this), RIBCAGE_SUSANOO_AURA_DAMAGE);
            }
        }
        if (this.hasActiveAbility("byakugo_seal") && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.5F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    4, 0.35D, 0.5D, 0.35D, 0.02D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, net.minecraft.world.entity.Entity target) {
        boolean hasSageMode = this.hasActiveAbility("sage_mode");
        int sageStage = hasSageMode ? Math.max(1, this.getSageModeStage()) : 0;
        boolean hasArmoredSusanoo = this.hasActiveAbility("armored_susanoo");
        boolean applyBonus = target instanceof LivingEntity living && !areAllies(this, living)
                && (sageStage > 0 || hasArmoredSusanoo);

        net.minecraft.world.entity.ai.attributes.AttributeInstance attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        net.minecraft.world.entity.ai.attributes.AttributeModifier bonusModifier = null;
        if (applyBonus && attackAttr != null) {
            attackAttr.removeModifier(CLONE_BONUS_DAMAGE_MODIFIER_ID);
            float baseDamage = (float) attackAttr.getValue();
            float multiplier = computeCloneMeleeDamageMultiplier(sageStage, hasArmoredSusanoo);
            float bonusDamage = Math.max(0.0F, baseDamage * (multiplier - 1.0F));
            if (hasArmoredSusanoo) {
                bonusDamage += ARMORED_SUSANOO_CLEAVE_DAMAGE;
            }
            if (bonusDamage > 0.0F) {
                bonusModifier = new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CLONE_BONUS_DAMAGE_MODIFIER_ID,
                        bonusDamage,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
                );
                attackAttr.addTransientModifier(bonusModifier);
            }
        }

        boolean hit;
        try {
            hit = super.doHurtTarget(serverLevel, target);
        } finally {
            if (attackAttr != null && bonusModifier != null) {
                attackAttr.removeModifier(CLONE_BONUS_DAMAGE_MODIFIER_ID);
            }
        }

        if (hit && target instanceof LivingEntity livingTarget && !areAllies(this, livingTarget)) {
            if (this.hasActiveAbility("byakugan")) {
                serverLevel.playSound(null, livingTarget.getX(), livingTarget.getY(), livingTarget.getZ(),
                        net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9F, 1.4F);
                serverLevel.playSound(null, livingTarget.getX(), livingTarget.getY(), livingTarget.getZ(),
                        net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.8F);
                serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT,
                        livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                        8, 0.2D, 0.2D, 0.2D, 0.1D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                        6, 0.2D, 0.2D, 0.2D, 0.05D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                livingTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WEAKNESS, 60, 0, false, false));
                livingTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.SLOWNESS, 40, 0, false, false));
                if (livingTarget instanceof Player targetPlayer) {
                    targetPlayer.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA)
                            .lockChakraRegen(com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility.CHAKRA_LOCK_TICKS);
                }
            }

            if (sageStage > 0 || hasArmoredSusanoo) {
                net.minecraft.world.phys.Vec3 delta = livingTarget.position().subtract(this.position());
                net.minecraft.world.phys.Vec3 horiz = new net.minecraft.world.phys.Vec3(delta.x, 0.0D, delta.z);
                net.minecraft.world.phys.Vec3 dir;
                if (horiz.lengthSqr() > 1.0E-4D) {
                    dir = horiz.normalize();
                } else {
                    net.minecraft.world.phys.Vec3 look = this.getLookAngle();
                    net.minecraft.world.phys.Vec3 lookHoriz = new net.minecraft.world.phys.Vec3(look.x, 0.0D, look.z);
                    dir = lookHoriz.lengthSqr() > 1.0E-4D ? lookHoriz.normalize() : net.minecraft.world.phys.Vec3.ZERO;
                }

                if (sageStage > 0 && livingTarget.isAlive()) {
                    double kbHoriz = 0.35D + 0.15D * sageStage;
                    double kbVert = 0.15D + 0.05D * sageStage;
                    livingTarget.push(dir.x * kbHoriz, kbVert, dir.z * kbHoriz);
                    livingTarget.needsSync = true;
                    serverLevel.sendParticles(SAGE_CLONE_AURA_DUST,
                            livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                            8, 0.35D, 0.35D, 0.35D, 0.03D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }

                if (hasArmoredSusanoo) {
                    if (livingTarget.isAlive()) {
                        livingTarget.push(dir.x * 0.90D, 0.32D, dir.z * 0.90D);
                        livingTarget.needsSync = true;
                    }
                    serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                            livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                            2, 0.4D, 0.3D, 0.4D, 0.0D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    serverLevel.sendParticles(SUSANOO_PURPLE_DUST,
                            livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() * 0.5D, livingTarget.getZ(),
                            10, 0.45D, 0.45D, 0.45D, 0.03D,
                            ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                }
            }
        }
        return hit;
    }

    @Nullable
    public static UUID resolveRootOwnerUUID(@Nullable net.minecraft.world.entity.Entity entity) {
        if (entity == null) return null;
        if (entity instanceof Player player) {
            return player.getUUID();
        }
        if (entity instanceof ShadowCloneEntity clone) {
            return clone.getOwnerUUID();
        }
        if (entity instanceof ShinobiSummonEntity summon) {
            return summon.getOwnerUUID();
        }
        if (entity instanceof net.minecraft.world.entity.projectile.Projectile projectile && projectile.getOwner() != null) {
            return resolveRootOwnerUUID(projectile.getOwner());
        }
        return null;
    }

    public static boolean areOwnerUUIDsAllied(@Nullable UUID entityUuidA, @Nullable UUID entityUuidB,
                                              @Nullable UUID rootOwnerA, @Nullable UUID rootOwnerB) {
        if (entityUuidA != null && entityUuidA.equals(entityUuidB)) {
            return true;
        }
        return rootOwnerA != null && rootOwnerA.equals(rootOwnerB);
    }

    public static boolean areAllies(@Nullable net.minecraft.world.entity.Entity a, @Nullable net.minecraft.world.entity.Entity b) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        return areOwnerUUIDsAllied(a.getUUID(), b.getUUID(), resolveRootOwnerUUID(a), resolveRootOwnerUUID(b));
    }

    public static float computeIncomingCloneDamage(float amount, boolean hasRibcage, boolean hasArmoredSusanoo) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        if (hasArmoredSusanoo) {
            return amount * 0.40F;
        }
        if (hasRibcage) {
            return amount * 0.60F;
        }
        return amount;
    }

    public static float computeCloneMeleeDamageMultiplier(int sageStage, boolean hasArmoredSusanoo) {
        float sageMultiplier = sageStage > 0
                ? com.hamzazengin.shinobi.capabilities.SageModeHelper.getSageDamageMultiplier(sageStage)
                : 1.0F;
        float susanooMultiplier = hasArmoredSusanoo ? ARMORED_SUSANOO_MELEE_MULTIPLIER : 1.0F;
        return sageMultiplier * susanooMultiplier;
    }

    public static float computeCloneJutsuDamageMultiplier(int sageStage, boolean hasRinnegan) {
        float sageMultiplier = sageStage > 0
                ? com.hamzazengin.shinobi.capabilities.SageModeHelper.getSageDamageMultiplier(sageStage)
                : 1.0F;
        float rinneganMultiplier = hasRinnegan
                ? com.hamzazengin.shinobi.capabilities.ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER
                : 1.0F;
        return sageMultiplier * rinneganMultiplier;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (areAllies(this, source.getEntity()) || areAllies(this, source.getDirectEntity())) {
            return false;
        }
        long gameTime = serverLevel.getGameTime();
        net.minecraft.world.entity.Entity directEntity = source.getDirectEntity();
        boolean isProjectile = directEntity instanceof net.minecraft.world.entity.projectile.Projectile
                || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE);

        if (this.hasActiveAbility("rinnegan") && isProjectile && gameTime >= this.pretaCooldownUntilTick) {
            this.pretaCooldownUntilTick = gameTime + com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility.PRETA_COOLDOWN_TICKS;
            amount = com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility.computePretaReducedDamage(amount);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 1.0D, this.getZ(),
                    12, 0.4D, 0.5D, 0.4D, 0.05D, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                    net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
        } else if (this.hasActiveAbility("sharingan")) {
            com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage[] stages =
                    com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage.values();
            int stageIdx = Math.max(0, Math.min(stages.length - 1, this.getSharinganStage() - 1));
            var stage = stages[stageIdx];
            if (isProjectile
                    && gameTime >= this.sharinganDodgeCooldownUntilTick
                    && this.getRandom().nextFloat() < com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.getDodgeChanceForStage(stage)) {
                this.sharinganDodgeCooldownUntilTick = gameTime + com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SHARINGAN_DODGE_COOLDOWN_TICKS;
                return false;
            }
            if (directEntity instanceof LivingEntity meleeAttacker && meleeAttacker != this
                    && !areAllies(this, meleeAttacker)
                    && com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.supportsGenjutsuCounter(stage)
                    && gameTime >= this.sharinganGenjutsuCooldownUntilTick) {
                this.sharinganGenjutsuCooldownUntilTick = gameTime + com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SHARINGAN_GENJUTSU_COOLDOWN_TICKS;
                meleeAttacker.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.SLOWNESS, 50, 1));
                meleeAttacker.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WEAKNESS, 50, 0));
            }
        }

        boolean hasRibcage = this.hasActiveAbility("susanoo_ribcage");
        boolean hasArmoredSusanoo = this.hasActiveAbility("armored_susanoo");
        float adjustedAmount = computeIncomingCloneDamage(amount, hasRibcage, hasArmoredSusanoo);
        boolean result = super.hurtServer(serverLevel, source, adjustedAmount);
        if (result && (hasRibcage || hasArmoredSusanoo) && this.isAlive()) {
            if (directEntity instanceof LivingEntity livingAttacker
                    && livingAttacker.isAlive()
                    && !areAllies(this, livingAttacker)
                    && this.distanceToSqr(livingAttacker) <= 16.0D) {
                net.minecraft.world.phys.Vec3 delta = livingAttacker.position().subtract(this.position());
                net.minecraft.world.phys.Vec3 horiz = new net.minecraft.world.phys.Vec3(delta.x, 0.0D, delta.z);
                if (horiz.lengthSqr() > 1.0E-4D) {
                    double recoil = hasArmoredSusanoo ? 0.65D : 0.45D;
                    net.minecraft.world.phys.Vec3 push = horiz.normalize().scale(recoil);
                    livingAttacker.push(push.x, 0.18D, push.z);
                    livingAttacker.needsSync = true;
                }
            }
        }
        if (result && this.getHealth() <= 0.0F) {
            this.poof();
        }
        return result;
    }

    public static java.util.Set<String> collectActiveAbilityIds(com.hamzazengin.shinobi.capabilities.INinjaData ninjaData) {
        return collectActiveAbilityIds(null, ninjaData);
    }

    public static java.util.Set<String> collectActiveAbilityIds(@Nullable Player owner,
                                                                @Nullable com.hamzazengin.shinobi.capabilities.INinjaData ninjaData) {
        if (ninjaData == null && owner == null) {
            return java.util.Collections.emptySet();
        }
        com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData toggleData =
                ninjaData != null ? ninjaData.getToggleAbilityData() : null;
        java.util.HashSet<Identifier> toggleAbilities = toggleData != null ? toggleData.getAbilitiesHashSet() : null;
        boolean hasToggle = toggleAbilities != null && !toggleAbilities.isEmpty();
        boolean sharingan = ninjaData != null && ninjaData.isSharinganActive();
        boolean byakugan = ninjaData != null && ninjaData.isByakuganActive();
        boolean eightGates = ninjaData != null && ninjaData.isEightGatesActive();
        boolean eighthGate = ninjaData != null && ninjaData.isEighthGateActive();
        boolean waterWalk = ninjaData != null && ninjaData.isWaterWalkActive();
        boolean sageMode = (ninjaData != null && ninjaData.isSageModeActive())
                || (owner != null && com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(owner));

        if (!hasToggle && !sharingan && !byakugan && !eightGates && !eighthGate && !waterWalk && !sageMode) {
            return java.util.Collections.emptySet();
        }

        java.util.Set<String> activeIds = new java.util.LinkedHashSet<>();
        if (hasToggle) {
            for (Identifier id : toggleAbilities) {
                if (id != null) {
                    activeIds.add(id.toString());
                }
            }
        }
        if (sharingan) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":sharingan");
        if (byakugan) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":byakugan");
        if (eightGates) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":eight_gates");
        if (eighthGate) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":eight_gates_death");
        if (waterWalk) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":water_walk");
        if (sageMode) activeIds.add(com.hamzazengin.shinobi.ShinobiMod.MOD_ID + ":sage_mode");
        return activeIds;
    }

    public void copyActiveAbilitiesFrom(@Nullable Player owner, @Nullable com.hamzazengin.shinobi.capabilities.INinjaData ninjaData) {
        if (ninjaData == null && owner == null) return;
        java.util.Set<String> activeIds = collectActiveAbilityIds(owner, ninjaData);

        this.entityData.set(DATA_ACTIVE_ABILITIES, activeIds.isEmpty() ? "" : String.join(",", activeIds));

        if (ninjaData != null && ninjaData.getActiveHandJutsuTicks() > 0 && ninjaData.getActiveHandJutsu() != null && !ninjaData.getActiveHandJutsu().isEmpty()) {
            this.setActiveHandJutsu(ninjaData.getActiveHandJutsu(), ninjaData.getActiveHandJutsuTicks());
        } else {
            this.setActiveHandJutsu("", 0);
        }

        int lifespan = Math.max(1200, this.getMaxLifespan());

        this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);

        if (hasActiveAbility("rinnegan")) {
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.SPEED, lifespan, 1);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE, lifespan, 0);
        }

        if (hasActiveAbility("sharingan")) {
            int stage = ninjaData != null
                    ? com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.getStage(ninjaData).ordinal() + 1
                    : 1;
            this.entityData.set(DATA_SHARINGAN_STAGE, stage);
            int speedAmp = stage >= 3 ? 1 : 0;
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.SPEED, lifespan, speedAmp);
            if (stage >= 3) {
                addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.STRENGTH, lifespan, 0);
            }
            if (stage >= 4) {
                addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE, lifespan, 0);
            }
        } else {
            this.entityData.set(DATA_SHARINGAN_STAGE, 0);
        }

        if (hasActiveAbility("sage_mode")) {
            int masteryStage = com.hamzazengin.shinobi.capabilities.SageModeHelper.getSageStage(ninjaData);
            int activeOwnerStage = owner != null
                    ? com.hamzazengin.shinobi.capabilities.SageModeHelper.getActiveSageStage(owner)
                    : 0;
            int sageStage = com.hamzazengin.shinobi.capabilities.SageModeHelper.clampStage(Math.max(masteryStage, activeOwnerStage));
            this.entityData.set(DATA_SAGE_MODE_STAGE, sageStage);

            int speedAmp = sageStage >= 2 ? 1 : 0;
            int strengthAmp = sageStage >= 3 ? 1 : 0;
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.SPEED, lifespan, speedAmp);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.STRENGTH, lifespan, strengthAmp);
            if (sageStage >= 2) {
                int jumpAmp = sageStage >= 3 ? 1 : 0;
                addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.JUMP_BOOST, lifespan, jumpAmp);
            }
            if (sageStage >= 3) {
                addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.REGENERATION, lifespan, 0);
                addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE, lifespan, 0);
            }
        } else {
            this.entityData.set(DATA_SAGE_MODE_STAGE, 0);
        }

        if (hasActiveAbility("susanoo_ribcage")) {
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE, lifespan, 1);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, lifespan, 0);
        }

        if (hasActiveAbility("armored_susanoo")) {
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE, lifespan, 2);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.STRENGTH, lifespan, 1);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, lifespan, 0);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.ABSORPTION, 120, 1);
            this.applyArmoredSusanooKnockbackResistance();
        }

        if (hasActiveAbility("byakugo_seal")) {
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.REGENERATION, lifespan, 1);
        }

        if (hasActiveAbility("eight_gates_death")) {
            this.entityData.set(DATA_HACHIMON_GATE, 8);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.STRENGTH, lifespan, 3);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.SPEED, lifespan, 3);
        } else if (hasActiveAbility("eight_gates")) {
            int gate = ninjaData != null
                    ? com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility.getStage(ninjaData).ordinal() + 1
                    : 1;
            this.entityData.set(DATA_HACHIMON_GATE, gate);
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.STRENGTH, lifespan, Math.min(2, gate / 3));
            addOrUpgradeEffect(net.minecraft.world.effect.MobEffects.SPEED, lifespan, Math.min(2, gate / 3));
        } else {
            this.entityData.set(DATA_HACHIMON_GATE, 0);
        }
    }

    private void addOrUpgradeEffect(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int duration, int amplifier) {
        net.minecraft.world.effect.MobEffectInstance existing = this.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier || existing.getDuration() < duration) {
            int finalAmp = existing != null ? Math.max(existing.getAmplifier(), amplifier) : amplifier;
            int finalDur = existing != null ? Math.max(existing.getDuration(), duration) : duration;
            this.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, finalDur, finalAmp, false, false));
        }
    }

    private void applyArmoredSusanooKnockbackResistance() {
        net.minecraft.world.entity.ai.attributes.AttributeInstance kbAttr = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null && kbAttr.getModifier(ARMORED_SUSANOO_KB_MODIFIER_ID) == null) {
            kbAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                    ARMORED_SUSANOO_KB_MODIFIER_ID,
                    0.8D,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    private java.util.Set<String> getOrRefreshActiveAbilitiesCache() {
        String data = this.entityData.get(DATA_ACTIVE_ABILITIES);
        String normalized = data != null ? data : "";
        if (!normalized.equals(this.lastParsedAbilitiesData)) {
            this.refreshActiveAbilitiesCache(normalized);
        }
        return this.cachedActiveAbilities;
    }

    private void refreshActiveAbilitiesCache(@Nullable String data) {
        String normalized = data != null ? data : "";
        this.lastParsedAbilitiesData = normalized;
        this.cachedActiveAbilities = parseActiveAbilities(normalized);
    }

    public static java.util.Set<String> parseActiveAbilities(@Nullable String data) {
        if (data == null || data.isEmpty()) {
            return java.util.Collections.emptySet();
        }
        java.util.Set<String> parsed = new java.util.HashSet<>();
        int start = 0;
        int len = data.length();
        while (start < len) {
            int comma = data.indexOf(',', start);
            int end = (comma >= 0) ? comma : len;
            if (end > start) {
                String token = data.substring(start, end);
                parsed.add(token);
                int colon = token.indexOf(':');
                if (colon >= 0 && colon + 1 < token.length()) {
                    parsed.add(token.substring(colon + 1));
                }
            }
            start = end + 1;
        }
        return parsed;
    }

    public java.util.Set<String> getActiveAbilitiesSnapshot() {
        return java.util.Collections.unmodifiableSet(this.getOrRefreshActiveAbilitiesCache());
    }

    public boolean hasActiveAbility(String abilityPath) {
        if (abilityPath == null || abilityPath.isEmpty()) return false;
        java.util.Set<String> abilities = this.getOrRefreshActiveAbilitiesCache();
        return !abilities.isEmpty() && abilities.contains(abilityPath);
    }

    public int getSharinganStage() {
        return this.entityData.get(DATA_SHARINGAN_STAGE);
    }

    public int getHachimonGate() {
        return this.entityData.get(DATA_HACHIMON_GATE);
    }

    public int getSageModeStage() {
        return clampSageModeStage(this.entityData.get(DATA_SAGE_MODE_STAGE));
    }

    public static int clampSageModeStage(int stage) {
        return Math.max(0, Math.min(3, stage));
    }

    public String getActiveHandJutsu() {
        String val = this.entityData.get(DATA_ACTIVE_HAND_JUTSU);
        return val != null ? val : "";
    }

    public void setActiveHandJutsu(String jutsu, int ticks) {
        this.entityData.set(DATA_ACTIVE_HAND_JUTSU, jutsu != null ? jutsu : "");
        this.activeHandJutsuTicks = Math.max(0, ticks);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel serverLevel, DamageSource damageSource) {
        // Shadow clones vanish into thin smoke and never drop copied gear
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel serverLevel, DamageSource source, boolean recentlyHit) {
        // Anti-dupe protection
    }

    @Override
    protected void dropEquipment(ServerLevel serverLevel) {
        // Anti-dupe protection
    }

    public void poof() {
        if (this.level() instanceof ServerLevel serverLevel) {
            if (com.hamzazengin.shinobi.events.JutsuLightManager.hasActiveLights()) {
                com.hamzazengin.shinobi.events.JutsuLightManager.removeLight(serverLevel, this.getUUID());
            }
            if (!this.decoyMode) {
                serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.8, this.getZ(),
                        25, 0.4, 0.5, 0.4, 0.05, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.playSound(null, this.blockPosition(), NarutoSounds.CLONE_POOF.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }
        this.discard();
    }

    @Override
    public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator.clearClone(this.getUUID());
        if (this.level() instanceof ServerLevel serverLevel
                && com.hamzazengin.shinobi.events.JutsuLightManager.hasActiveLights()) {
            com.hamzazengin.shinobi.events.JutsuLightManager.removeLight(serverLevel, this.getUUID());
        }
        super.remove(reason);
    }
}
