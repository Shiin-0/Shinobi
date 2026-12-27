package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ai.ChakraWaterWalker;
import com.hamzazengin.shinobi.entity.ai.CloneComboCoordinator;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneFollowOwnerGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneHoldPositionGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneJutsuAttackGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneOwnerHurtByTargetGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.CloneOwnerHurtTargetGoal;
import com.hamzazengin.shinobi.entity.ai.ShadowCloneGoals.ClonePatrolAroundOwnerGoal;
import com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkNavigation;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Shadow Clone entity managing synced data, NBT persistence, AI goal registration,
 * {@link ShadowCloneTracker} lifecycle, and anti-dupe protections. Delegates heritage/aura
 * logic to {@link ShadowCloneHeritageHelper} and combat logic to {@link ShadowCloneCombatHelper}.
 */
public class ShadowCloneEntity extends PathfinderMob implements ChakraWaterWalker {

    public static final int MODE_FOLLOW = 0;
    public static final int MODE_PATROL = 1;
    public static final int MODE_HOLD = 2;

    public static final float ARMORED_SUSANOO_MELEE_MULTIPLIER = 1.25F;
    public static final float ARMORED_SUSANOO_CLEAVE_DAMAGE = 6.0F;
    public static final float RIBCAGE_SUSANOO_AURA_DAMAGE = 3.9F;

    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<String> DATA_OWNER_NAME =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFESPAN =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_IS_SLIM =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_COMMAND_MODE =
            SynchedEntityData.defineId(ShadowCloneEntity.class, EntityDataSerializers.INT);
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

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private BlockPos holdAnchorPos;
    private int lifeTicks = 600; // 30 seconds default
    private final List<Identifier> unlockedCloneJutsus = new ArrayList<>();
    private int cloneJutsuCooldown = 0;
    private boolean fastJutsuCooldown = false;
    private boolean decoyMode = false;
    private int activeHandJutsuTicks = 0;
    private long pretaCooldownUntilTick = 0L;
    private long sharinganDodgeCooldownUntilTick = 0L;
    private long sharinganGenjutsuCooldownUntilTick = 0L;
    private Set<String> cachedActiveAbilities = Collections.emptySet();
    private String lastParsedAbilitiesData = "";

    public ShadowCloneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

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
    protected PathNavigation createNavigation(Level level) {
        return new ShinobiWaterWalkNavigation(this, level);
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
                (target, serverLevel) -> target instanceof Enemy && !(target instanceof ShadowCloneEntity)
                        && (this.ownerUUID == null || !target.getUUID().equals(this.ownerUUID))));
    }

    public void setDecoyMode(boolean decoyMode) {
        this.decoyMode = decoyMode;
        if (decoyMode) {
            this.setNoAi(true);
        }
    }

    public boolean isDecoyMode() {
        return this.decoyMode;
    }

    public void setUnlockedCloneJutsus(List<Identifier> jutsus) {
        this.unlockedCloneJutsus.clear();
        if (jutsus != null) {
            this.unlockedCloneJutsus.addAll(jutsus);
        }
    }

    public List<Identifier> getUnlockedCloneJutsus() {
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

    public void setOwner(Player player) {
        if (player != null) {
            this.ownerUUID = player.getUUID();
            this.entityData.set(DATA_OWNER_UUID, Optional.of(EntityReference.of(player)));
            this.entityData.set(DATA_OWNER_NAME, player.getGameProfile().name());
            this.setCustomName(player.getName());
            this.setCustomNameVisible(true);
            ShadowCloneHeritageHelper.copyOwnerEquipment(this, player);
        }
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).map(EntityReference::getUUID).orElse(this.ownerUUID);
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
    public BlockPos getHoldAnchorPos() {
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
                List<ShadowCloneEntity> clones = this.level().getEntitiesOfClass(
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
                        Component.translatable("naruto.clone.order", Component.translatable(modeKey))
                );
                this.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                        SoundSource.PLAYERS, 0.8f, 1.2f);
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
            output.store("UnlockedCloneJutsus", Identifier.CODEC.listOf(), List.copyOf(this.unlockedCloneJutsus));
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Owner", UUIDUtil.CODEC).ifPresent(uuid -> {
            this.ownerUUID = uuid;
            this.entityData.set(DATA_OWNER_UUID, Optional.of(EntityReference.of(uuid)));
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
        input.read("UnlockedCloneJutsus", Identifier.CODEC.listOf())
                .ifPresent(this.unlockedCloneJutsus::addAll);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        if (this.hasActiveAbility("armored_susanoo")) {
            ShadowCloneHeritageHelper.applyArmoredSusanooKnockbackResistance(this);
        }
    }

    @Override
    public boolean canStandOnFluid(FluidState fluidState) {
        if (fluidState.is(FluidTags.WATER)) {
            return true;
        }
        return super.canStandOnFluid(fluidState);
    }

    private boolean isWaterBlock(BlockPos pos) {
        return this.level().getFluidState(pos).is(FluidTags.WATER);
    }

    public boolean isStandingOnWaterSurface() {
        if (this.isInWater() || this.isSpectator()) {
            return false;
        }
        BlockPos below = BlockPos.containing(this.getX(), this.getY() - 0.15D, this.getZ());
        if (isWaterBlock(below)) {
            return true;
        }
        BlockPos justBelow = BlockPos.containing(this.getX(), this.getY() - 0.05D, this.getZ());
        return isWaterBlock(justBelow);
    }

    @Override
    public void tick() {
        super.tick();
        com.hamzazengin.shinobi.entity.ai.ShinobiWaterWalkHelper.tickWaterWalk(this);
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
                        ? JutsuLightManager.resolveLightLevelForHandJutsu(this.getActiveHandJutsu())
                        : JutsuLightManager.LIGHT_NONE;
                if (handLightLevel > 0) {
                    JutsuLightManager.updateLight(serverLevel, this, this.blockPosition().above(), handLightLevel);
                } else if (JutsuLightManager.hasActiveLights()) {
                    JutsuLightManager.removeLight(serverLevel, this.getUUID());
                }
                if (this.tickCount % 4 == 0 && (this.hasActiveAbility("sage_mode") || this.getSageModeStage() > 0)) {
                    serverLevel.sendParticles(ShadowCloneHeritageHelper.SAGE_CLONE_AURA_DUST,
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
                ShadowCloneHeritageHelper.applyPeriodicAbilityEffects(this, serverLevel);
            }
            this.lifeTicks--;
            if (this.lifeTicks <= 0) {
                this.poof();
            }
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel serverLevel, Entity target) {
        boolean hasSageMode = this.hasActiveAbility("sage_mode");
        int sageStage = hasSageMode ? Math.max(1, this.getSageModeStage()) : 0;
        boolean hasArmoredSusanoo = this.hasActiveAbility("armored_susanoo");
        AttributeInstance attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeModifier bonusModifier = ShadowCloneCombatHelper.applyTransientMeleeBonus(
                this, attackAttr, target, sageStage, hasArmoredSusanoo);

        boolean hit;
        try {
            hit = super.doHurtTarget(serverLevel, target);
        } finally {
            if (attackAttr != null && bonusModifier != null) {
                attackAttr.removeModifier(ShadowCloneCombatHelper.CLONE_BONUS_DAMAGE_MODIFIER_ID);
            }
        }

        if (hit && target instanceof LivingEntity livingTarget && !areAllies(this, livingTarget)) {
            ShadowCloneCombatHelper.applyMeleePostHitEffects(this, serverLevel, livingTarget, sageStage, hasArmoredSusanoo);
        }
        return hit;
    }

    @Nullable
    public static UUID resolveRootOwnerUUID(@Nullable Entity entity) {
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
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) {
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

    public static boolean areAllies(@Nullable Entity a, @Nullable Entity b) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        return areOwnerUUIDsAllied(a.getUUID(), b.getUUID(), resolveRootOwnerUUID(a), resolveRootOwnerUUID(b));
    }

    public static float computeIncomingCloneDamage(float amount, boolean hasRibcage, boolean hasArmoredSusanoo) {
        return ShadowCloneCombatHelper.computeIncomingCloneDamage(amount, hasRibcage, hasArmoredSusanoo);
    }

    public static float computeCloneMeleeDamageMultiplier(int sageStage, boolean hasArmoredSusanoo) {
        return ShadowCloneCombatHelper.computeCloneMeleeDamageMultiplier(sageStage, hasArmoredSusanoo);
    }

    public static float computeCloneJutsuDamageMultiplier(int sageStage, boolean hasRinnegan) {
        return ShadowCloneCombatHelper.computeCloneJutsuDamageMultiplier(sageStage, hasRinnegan);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (areAllies(this, source.getEntity()) || areAllies(this, source.getDirectEntity())) {
            return false;
        }
        float defendedAmount = ShadowCloneCombatHelper.resolveDojutsuIncomingDefense(this, serverLevel, source, amount);
        if (defendedAmount < 0.0F) {
            return false;
        }
        boolean hasRibcage = this.hasActiveAbility("susanoo_ribcage");
        boolean hasArmoredSusanoo = this.hasActiveAbility("armored_susanoo");
        float adjustedAmount = computeIncomingCloneDamage(defendedAmount, hasRibcage, hasArmoredSusanoo);
        boolean result = super.hurtServer(serverLevel, source, adjustedAmount);
        if (result && (hasRibcage || hasArmoredSusanoo) && this.isAlive()) {
            ShadowCloneCombatHelper.applySusanooRecoil(this, source, hasArmoredSusanoo);
        }
        if (result && this.getHealth() <= 0.0F) {
            this.poof();
        }
        return result;
    }

    public static Set<String> collectActiveAbilityIds(INinjaData ninjaData) {
        return ShadowCloneHeritageHelper.collectActiveAbilityIds(null, ninjaData);
    }

    public static Set<String> collectActiveAbilityIds(@Nullable Player owner, @Nullable INinjaData ninjaData) {
        return ShadowCloneHeritageHelper.collectActiveAbilityIds(owner, ninjaData);
    }

    public void copyActiveAbilitiesFrom(@Nullable Player owner, @Nullable INinjaData ninjaData) {
        ShadowCloneHeritageHelper.copyActiveAbilitiesFrom(this, owner, ninjaData);
    }

    public static Set<String> parseActiveAbilities(@Nullable String data) {
        return ShadowCloneHeritageHelper.parseActiveAbilities(data);
    }

    private Set<String> getOrRefreshActiveAbilitiesCache() {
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

    public Set<String> getActiveAbilitiesSnapshot() {
        return Collections.unmodifiableSet(this.getOrRefreshActiveAbilitiesCache());
    }

    public boolean hasActiveAbility(String abilityPath) {
        if (abilityPath == null || abilityPath.isEmpty()) return false;
        Set<String> abilities = this.getOrRefreshActiveAbilitiesCache();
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

    // --- Package-Private Accessors for Heritage & Combat Helpers ---

    void setActiveAbilitiesRaw(String value) {
        this.entityData.set(DATA_ACTIVE_ABILITIES, value);
    }

    void setSharinganStageRaw(int stage) {
        this.entityData.set(DATA_SHARINGAN_STAGE, stage);
    }

    void setHachimonGateRaw(int gate) {
        this.entityData.set(DATA_HACHIMON_GATE, gate);
    }

    void setSageModeStageRaw(int stage) {
        this.entityData.set(DATA_SAGE_MODE_STAGE, stage);
    }

    long getPretaCooldownUntilTick() {
        return this.pretaCooldownUntilTick;
    }

    void setPretaCooldownUntilTick(long tick) {
        this.pretaCooldownUntilTick = tick;
    }

    long getSharinganDodgeCooldownUntilTick() {
        return this.sharinganDodgeCooldownUntilTick;
    }

    void setSharinganDodgeCooldownUntilTick(long tick) {
        this.sharinganDodgeCooldownUntilTick = tick;
    }

    long getSharinganGenjutsuCooldownUntilTick() {
        return this.sharinganGenjutsuCooldownUntilTick;
    }

    void setSharinganGenjutsuCooldownUntilTick(long tick) {
        this.sharinganGenjutsuCooldownUntilTick = tick;
    }

    // --- Anti-Dupe & Entity Lifecycle ---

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
            if (JutsuLightManager.hasActiveLights()) {
                JutsuLightManager.removeLight(serverLevel, this.getUUID());
            }
            if (!this.decoyMode) {
                serverLevel.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.8, this.getZ(),
                        25, 0.4, 0.5, 0.4, 0.05, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                serverLevel.playSound(null, this.blockPosition(), ShinobiSounds.CLONE_POOF.get(),
                        SoundSource.PLAYERS, 1.0f, 1.0f);
            }
        }
        this.discard();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide() && !this.decoyMode) {
            UUID owner = this.getOwnerUUID();
            if (owner != null) {
                ShadowCloneTracker.registerClone(owner, this);
                ShadowCloneTracker.enforceLimitForExisting(owner, ShinobiConfig.maxActiveClonesPerPlayer);
                ShadowCloneTracker.enforceGlobalLimitForExisting(ShinobiConfig.maxGlobalActiveClones);
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        ShadowCloneTracker.unregisterClone(this);
        CloneComboCoordinator.clearClone(this.getUUID());
        if (this.level() instanceof ServerLevel serverLevel && JutsuLightManager.hasActiveLights()) {
            JutsuLightManager.removeLight(serverLevel, this.getUUID());
        }
        super.remove(reason);
    }
}
