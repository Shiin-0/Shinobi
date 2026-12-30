package com.hamzazengin.shinobi.abilities.jutsus;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.JutsuCombatHelper;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientCameraShakePacket;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Senju Clan Kage Secret Technique: Wood Golem Technique (Mokujin no Jutsu).
 * Encases the caster in a towering carved wooden golem exoskeleton with a curved
 * wood dragon crest, granting Kage-tier durability (Resistance II, +20% damage reduction,
 * +0.80 transient knockback resistance), melee bonus (+6.5) with 25t sustain heal (+1.5 HP),
 * an opening 6.0m awakening shock (14.0), and periodic 55t root shockwaves (12.0).
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class WoodGolemAbility extends Ability implements Ability.Toggled, Ability.HandleEnded, Ability.Cooldown {

    public static final Identifier WOOD_GOLEM_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wood_golem");
    public static final Identifier DEEP_FOREST_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "deep_forest_emergence");
    public static final Identifier WOOD_PRISON_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wood_prison");
    public static final Identifier ARMORED_SUSANOO_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armored_susanoo");
    public static final Identifier SUSANOO_RIBCAGE_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "susanoo_ribcage");

    public static final Identifier KNOCKBACK_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "wood_golem_knockback_resist");

    public static final int REQUIRED_PREREQ_MASTERY = 150;

    public static final float CHAKRA_COST = 135.0F;
    public static final float STAMINA_COST = 15.0F;
    public static final float DRAIN_PER_TICK = 1.35F;
    public static final int COOLDOWN_TICKS = 480;
    public static final float BASE_DAMAGE = 14.0F; // Opening awakening shock
    public static final double OPENING_RADIUS = 6.0D;
    public static final double PULSE_RADIUS = 5.5D;
    public static final int PULSE_INTERVAL_TICKS = 55;

    public static double computePulseRadius(int mastery) {
        return PULSE_RADIUS * (1.0D + 0.45D * Ability.getMasteryProgress(mastery));
    }
    public static final float PULSE_BASE_DAMAGE = 12.0F;
    public static final float PULSE_CHAKRA_DRAIN_PVP = 12.0F;
    public static final float PULSE_HEAL_AMOUNT = 1.0F;

    public static final float MELEE_BONUS_DAMAGE = 6.5F;
    public static final float MELEE_HEAL_AMOUNT = 1.5F;
    public static final int MELEE_HEAL_COOLDOWN_TICKS = 25;
    public static final float INCOMING_DAMAGE_MULTIPLIER = 0.80F; // +20% extra Kage mitigation
    public static final double KNOCKBACK_RESISTANCE_BONUS = 0.80D;

    private static final DustParticleOptions JADE_CHAKRA = new DustParticleOptions(0xFF59FFA8, 1.35F);
    private static final BlockParticleOption OAK_BARK =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_LOG.defaultBlockState());

    private static final Map<UUID, Long> LAST_MELEE_HEAL_TICK = new ConcurrentHashMap<>();

    @Override
    public ActivationType activationType() {
        return ActivationType.TOGGLE;
    }

    @Override
    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.KAGE;
    }

    @Override
    public String getRequiredClanPath() {
        return "senju";
    }

    @Override
    public boolean matchesNatureAffinity(@Nullable INinjaData ninjaData) {
        return ChakraNatureLogic.hasNatureBonus(ninjaData, ChakraElement.WATER)
                || ChakraNatureLogic.hasNatureBonus(ninjaData, ChakraElement.EARTH);
    }

    @Override
    public List<Identifier> getPrerequisites() {
        return List.of(DEEP_FOREST_ID, WOOD_PRISON_ID);
    }

    @Override
    public int getRequiredMastery() {
        return REQUIRED_PREREQ_MASTERY;
    }

    @Override
    public float getDefaultChakraCost() {
        return CHAKRA_COST;
    }

    @Override
    public float getDefaultStaminaCost() {
        return STAMINA_COST;
    }

    @Override
    public int getDefaultCooldown() {
        return COOLDOWN_TICKS;
    }

    @Override
    public float getDefaultDamage() {
        return BASE_DAMAGE;
    }

    public float getInitialChakraCost(@Nullable INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(25.0F, getChakraCost() * getChakraCostMultiplier(mastery));
    }

    public float getSustainedChakraCost(@Nullable INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        float baseDrain = getExtraParam("drain_per_tick", DRAIN_PER_TICK);
        return Math.max(0.45F, baseDrain * getChakraCostMultiplier(mastery));
    }

    @Override
    public float getActivationChakraRequirement(@Nullable Player player, @Nullable INinjaData ninjaData) {
        return getInitialChakraCost(ninjaData);
    }

    public float getActivationStaminaRequirement(@Nullable Player player, @Nullable INinjaData ninjaData) {
        return getStaminaCost();
    }

    /**
     * Pure helper: returns incoming damage after Wood Golem's +20% Kage mitigation.
     */
    public static float applyIncomingDamageMitigation(float amount, boolean woodGolemActive) {
        return woodGolemActive ? amount * INCOMING_DAMAGE_MULTIPLIER : amount;
    }

    /**
     * Pure helper: adds Wood Golem's +6.5 melee bonus when active on direct melee attacks.
     */
    public static float applyMeleeBonus(float amount, boolean woodGolemActive, boolean isDirectMelee) {
        return (woodGolemActive && isDirectMelee) ? amount + MELEE_BONUS_DAMAGE : amount;
    }

    /**
     * Pure helper: enforces the 25-tick internal cooldown on melee sustain heals.
     */
    public static boolean canTriggerMeleeHeal(@Nullable Long lastHealTick, long currentTick) {
        return lastHealTick == null || currentTick < lastHealTick
                || (currentTick - lastHealTick) >= MELEE_HEAL_COOLDOWN_TICKS;
    }

    /**
     * Checks and records melee sustain heal eligibility for {@code player}.
     */
    public static boolean tryConsumeMeleeHeal(UUID playerId, long currentTick) {
        Long last = LAST_MELEE_HEAL_TICK.get(playerId);
        if (!canTriggerMeleeHeal(last, currentTick)) {
            return false;
        }
        LAST_MELEE_HEAL_TICK.put(playerId, currentTick);
        return true;
    }

    /**
     * Pure helper: identifies toggle abilities that cannot coexist with Wood Golem's full-body shell.
     */
    public static boolean isConflictingShellToggle(@Nullable Identifier id) {
        return ARMORED_SUSANOO_ID.equals(id) || SUSANOO_RIBCAGE_ID.equals(id);
    }

    public static void deactivateConflictingShells(Player player, INinjaData ninjaData) {
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        if (toggleData == null) {
            return;
        }
        for (Identifier conflictId : List.of(ARMORED_SUSANOO_ID, SUSANOO_RIBCAGE_ID)) {
            if (!toggleData.hasToggleAbility(conflictId)) {
                continue;
            }
            Ability conflictAbility = null;
            try {
                conflictAbility = ShinobiAbilities.getAbility(conflictId);
            } catch (Throwable ignored) {
                ShinobiMod.LOGGER.debug("Skipping registry lookup for {} outside bootstrapped environment", conflictId);
            }
            if (conflictAbility != null) {
                toggleData.removeAbilityEnded(player, ninjaData, conflictAbility);
            } else {
                toggleData.removeAbility(conflictId);
            }
        }
    }

    private static void applyKnockbackResistance(Player player) {
        AttributeInstance attr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attr != null && attr.getModifier(KNOCKBACK_MODIFIER_ID) == null) {
            attr.addTransientModifier(new AttributeModifier(
                    KNOCKBACK_MODIFIER_ID, KNOCKBACK_RESISTANCE_BONUS, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void removeKnockbackResistance(@Nullable LivingEntity entity) {
        if (entity == null) {
            return;
        }
        AttributeInstance attr = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attr != null) {
            attr.removeModifier(KNOCKBACK_MODIFIER_ID);
        }
    }

    @Override
    public boolean canActivate(Player player, INinjaData ninjaData) {
        if (!super.canActivate(player, ninjaData)) {
            return false;
        }
        if (!isExplicitlyUnlocked(ninjaData)
                && (ninjaData == null || ninjaData.getClan() == null || !ninjaData.getClan().getPath().equalsIgnoreCase("senju"))) {
            if (player != null) {
                player.sendOverlayMessage(Component.translatable("jutsu.fail.notclan",
                        Component.literal("Senju").withStyle(ChatFormatting.DARK_GREEN)));
            }
            return false;
        }
        return true;
    }

    @Override
    public boolean handleCost(Player player, INinjaData ninjaData, int ticksActive) {
        if (player.getAbilities().instabuild) {
            if (ticksActive == 0) {
                deactivateConflictingShells(player, ninjaData);
            }
            return true;
        }
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        Identifier reg = getRegistryName();
        boolean isInitial = toggleData == null || reg == null
                || toggleData.getActiveTicks(reg) == 0 || !toggleData.hasToggleAbility(reg);
        if (isInitial) {
            deactivateConflictingShells(player, ninjaData);
            return tryConsume(player, ninjaData, getInitialChakraCost(ninjaData), getStaminaCost(), 30);
        }
        float drain = getSustainedChakraCost(ninjaData);
        if (ninjaData.getChakra() < drain) {
            return false;
        }
        ninjaData.useChakra(drain, 30);
        return true;
    }

    @Override
    public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Refresh Resistance II & knockback resistance while active
        MobEffectInstance existing = player.getEffect(MobEffects.RESISTANCE);
        if (existing == null || existing.getAmplifier() < 1 || existing.getDuration() <= 15) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 1, false, false, true));
        }
        applyKnockbackResistance(player);

        if (ticksActive == 0) {
            deactivateConflictingShells(player, ninjaData);
            float openingDamage = this.getDamage(ninjaData);
            Vec3 center = player.position();

            serverLevel.playSound(null, player.blockPosition(),
                    ShinobiSounds.WOOD_GOLEM.get(), SoundSource.PLAYERS, 1.55F, 0.96F);
            PacketHandler.sendToTrackingAndSelf(
                    new ClientCameraShakePacket(0.75F, 12, center.add(0.0D, 1.0D, 0.0D), 18.0F), player);

            JutsuLightManager.updateLight(serverLevel, player, player.blockPosition().above(),
                    JutsuLightManager.LIGHT_CHAKRA, 30);

            spawnRootShock(serverLevel, player, center, OPENING_RADIUS, openingDamage, 40, true);
            return;
        }

        if (ticksActive % PULSE_INTERVAL_TICKS == 0) {
            int mastery = ninjaData != null ? ninjaData.getMastery(this.getRegistryName()) : 0;
            float pulseDamage = PULSE_BASE_DAMAGE * getPowerMultiplier(mastery);
            List<LivingEntity> hit = spawnRootShock(serverLevel, player, player.position(),
                    PULSE_RADIUS, pulseDamage, 30, false);
            if (!hit.isEmpty()) {
                serverLevel.playSound(null, player.blockPosition(),
                        ShinobiSounds.WOOD_EMERGE.get(), SoundSource.PLAYERS, 1.15F, 0.88F);
                if (player.getHealth() < player.getMaxHealth()) {
                    player.heal(PULSE_HEAL_AMOUNT);
                }
            }
        }
    }

    private static List<LivingEntity> spawnRootShock(ServerLevel serverLevel, Player caster, Vec3 center,
                                                     double radius, float rawDamage, int slowTicks, boolean opening) {
        List<LivingEntity> targets = JutsuCombatHelper.findHostileTargetsInRadius(
                serverLevel, caster, center, radius, 3.0D);

        for (LivingEntity target : targets) {
            JutsuCombatHelper.resetInvulnerableTime(target);
            float finalDmg = JutsuCombatHelper.scalePvpDamage(rawDamage, target);
            target.hurtServer(serverLevel, JutsuCombatHelper.playerOrMagicDamage(serverLevel, caster), finalDmg);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slowTicks, 1, false, true));

            if (opening) {
                Vec3 diff = target.position().subtract(center);
                Vec3 horiz = new Vec3(diff.x, 0.0D, diff.z);
                Vec3 dir = horiz.lengthSqr() > 1.0E-4D ? horiz.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
                JutsuCombatHelper.applyVelocity(target, new Vec3(dir.x * 0.55D, 0.35D, dir.z * 0.55D), true);
            } else if (target instanceof Player targetPlayer) {
                INinjaData tData = targetPlayer.getData(com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler.NINJA_DATA);
                if (tData != null) {
                    tData.setChakra(Math.max(0.0F, tData.getChakra() - PULSE_CHAKRA_DRAIN_PVP));
                }
            }

            serverLevel.sendParticles(JADE_CHAKRA,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                    opening ? 14 : 8, 0.30D, 0.35D, 0.30D, 0.03D,
                    ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        }

        serverLevel.sendParticles(OAK_BARK,
                center.x, center.y + 0.35D, center.z,
                opening ? 38 : 20, radius * 0.48D, 0.35D, radius * 0.48D, 0.08D,
                ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
        return targets;
    }

    @Override
    public void performToggleClient(Player player, INinjaData ninjaData) {
        // Rendered via WoodGolemLayer driven by ToggleAbilityData.
    }

    @Override
    public void handleAbilityEnded(Player player, INinjaData ninjaData, int ticksActive) {
        removeKnockbackResistance(player);
        LAST_MELEE_HEAL_TICK.remove(player.getUUID());
        MobEffectInstance existing = player.getEffect(MobEffects.RESISTANCE);
        if (existing != null && existing.getAmplifier() == 1 && existing.getDuration() <= 40) {
            player.removeEffect(MobEffects.RESISTANCE);
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            JutsuLightManager.removeLight(serverLevel, player.getUUID());
            serverLevel.playSound(null, player.blockPosition(),
                    SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 1.15F, 0.72F);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        removeKnockbackResistance(event.getEntity());
        LAST_MELEE_HEAL_TICK.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            removeKnockbackResistance(player);
            LAST_MELEE_HEAL_TICK.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        LAST_MELEE_HEAL_TICK.clear();
    }
}
