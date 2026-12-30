package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.BoneShrapnelEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import com.hamzazengin.shinobi.item.weapons.AnbuTantoItem;
import com.hamzazengin.shinobi.item.weapons.KubikiribochoItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles player combat damage modifiers, clan/dojutsu combat passives (Kaguya, Hyuga Gentle Fist,
 * Sharingan, Rinnegan Preta Path), weapon kill/backstab hooks, and associated cooldown trackers.
 */
final class PlayerCombatEventHandler {

    private static final Identifier KAGUYA_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "kaguya");

    private static final Map<UUID, Long> SHARINGAN_DODGE_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SHARINGAN_GENJUTSU_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PRETA_PATH_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HYUGA_DRAIN_COOLDOWNS = new ConcurrentHashMap<>();

    private PlayerCombatEventHandler() {
    }

    static void recordDojutsuCooldown(Map<UUID, Long> map, UUID playerId, long currentTick) {
        if (map == null || playerId == null) {
            return;
        }
        if (!map.containsKey(playerId) && map.size() >= PlayerEvents.MAX_COOLDOWN_ENTRIES) {
            map.clear();
        }
        map.put(playerId, currentTick);
    }

    static boolean isDojutsuCooldownReady(Map<UUID, Long> map, UUID playerId, long currentTick, int cooldownTicks) {
        if (map == null || playerId == null) {
            return false;
        }
        Long lastTick = map.get(playerId);
        return lastTick == null || (currentTick - lastTick) >= cooldownTicks;
    }

    static float applySageCloakDamageMultiplier(float amount, boolean wearingSageCloak) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return wearingSageCloak ? amount * PlayerEvents.SAGE_CLOAK_DAMAGE_MULTIPLIER : amount;
    }

    static float applyWarringStatesReduction(float amount, boolean wearingWarringStatesArmor,
                                             boolean isJutsuOrExplosion) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return (wearingWarringStatesArmor && isJutsuOrExplosion) ? amount * 0.85F : amount;
    }

    static float applyDeclarativeJutsuDamageReduction(float amount, float reduction) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        float clamped = Math.max(0.0F, Math.min(reduction, 0.60F));
        return amount * (1.0F - clamped);
    }

    static float applyAnbuStealthSynergyDamage(float amount, boolean hasSynergy) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return hasSynergy ? amount * (1.0F + ShinobiArmorItem.ANBU_BOOTS_BACKSTAB_SYNERGY_BONUS) : amount;
    }

    static float applyRankUnarmedDamageBonus(float baseDamage, @Nullable NinjaRank rank,
                                             boolean isMainHandEmpty, boolean isDirectMelee) {
        if (rank == null || !isMainHandEmpty || !isDirectMelee) {
            return baseDamage;
        }
        return baseDamage + rank.getUnarmedDamageBonus();
    }

    static float applyRankUnarmoredDamageReduction(float amount, @Nullable NinjaRank rank,
                                                   boolean completelyUnarmored,
                                                   boolean bypassesInvulnerability) {
        if (amount <= 0.0F || rank == null || !completelyUnarmored || bypassesInvulnerability) {
            return Math.max(0.0F, amount);
        }
        float reduction = Math.max(0.0F, Math.min(rank.getUnarmoredDamageReduction(), 0.60F));
        return amount * (1.0F - reduction);
    }

    static float applyVillageArmorDamageReduction(float amount, @Nullable ChakraElement hatAffinity,
                                                  boolean isSandVest, boolean isCloudVest, boolean isRockVest,
                                                  boolean isFire, boolean isLightning,
                                                  boolean isExplosion, boolean isProjectile) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        float result = amount;
        if (hatAffinity == ChakraElement.WIND && isProjectile) {
            result *= 0.85F;
        }
        if (isSandVest && isFire) {
            result *= 0.75F;
        }
        if (isCloudVest && isLightning) {
            result *= 0.75F;
        }
        if (isRockVest && isExplosion) {
            result *= 0.80F;
        }
        return result;
    }

    static boolean isWarringStatesReducedDamage(@Nullable DamageSource source) {
        if (source == null) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return true;
        }
        return source.typeHolder().unwrapKey()
                .map(key -> ShinobiMod.MOD_ID.equals(key.identifier().getNamespace()))
                .orElse(false);
    }

    static boolean isKaguyaDamageBoosted(@Nullable Identifier clan, boolean isDirectMelee,
                                         @Nullable String activeJutsuId) {
        if (!KAGUYA_CLAN_ID.equals(clan)) {
            return false;
        }
        if (isDirectMelee) {
            return true;
        }
        if (activeJutsuId == null || activeJutsuId.isEmpty()) {
            return false;
        }
        String normalized = activeJutsuId.contains(":")
                ? activeJutsuId.substring(activeJutsuId.indexOf(':') + 1)
                : activeJutsuId;
        return "bone_dance".equals(normalized) || "digital_shrapnel".equals(normalized);
    }

    static float applyHyugaGentleFistJutsuBonus(float baseDamage, @Nullable Identifier clan) {
        if (baseDamage <= 0.0F || !PlayerEvents.HYUGA_CLAN_ID.equals(clan)) {
            return Math.max(0.0F, baseDamage);
        }
        return baseDamage * PlayerEvents.HYUGA_GENTLE_FIST_JUTSU_MULTIPLIER;
    }

    static float applyHyugaUnarmedDamageBonus(float baseDamage, @Nullable Identifier clan,
                                              boolean isMainHandEmpty, boolean isDirectMelee) {
        if (!PlayerEvents.HYUGA_CLAN_ID.equals(clan) || !isMainHandEmpty || !isDirectMelee) {
            return baseDamage;
        }
        return baseDamage + PlayerEvents.HYUGA_UNARMED_DAMAGE_BONUS;
    }

    static float tryApplyHyugaChakraDrain(@Nullable UUID attackerId,
                                          @Nullable INinjaData victimData,
                                          boolean victimCreativeOrSpectator,
                                          long currentTick) {
        if (attackerId == null || victimData == null || victimCreativeOrSpectator) {
            return 0.0F;
        }
        if (!isDojutsuCooldownReady(HYUGA_DRAIN_COOLDOWNS, attackerId, currentTick, PlayerEvents.HYUGA_CHAKRA_DRAIN_COOLDOWN_TICKS)) {
            return 0.0F;
        }
        float currentChakra = Math.max(0.0F, victimData.getChakra());
        if (currentChakra <= 0.0F) {
            return 0.0F;
        }
        float drained = Math.min(currentChakra, PlayerEvents.HYUGA_CHAKRA_DRAIN_AMOUNT);
        victimData.setChakra(currentChakra - drained);
        recordDojutsuCooldown(HYUGA_DRAIN_COOLDOWNS, attackerId, currentTick);
        return drained;
    }

    static void handleLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        Entity causingEntity = source.getEntity();
        Entity directEntity = source.getDirectEntity();

        if (victim instanceof ServerPlayer sp
                && victim.level() instanceof ServerLevel sl
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && com.hamzazengin.shinobi.abilities.utility.DodgeHelper.hasActiveIFrames(sp.getUUID(), sl.getGameTime())) {
            event.setCanceled(true);
            return;
        }

        if (causingEntity != null && ShadowCloneEntity.areAllies(causingEntity, victim)) {
            event.setCanceled(true);
            return;
        }

        float amount = event.getAmount();

        // --- Attacker Offensive Modifiers ---
        if (causingEntity instanceof Player attacker) {
            NinjaData attackerData = attacker.getData(NinjaCapabilityHandler.NINJA_DATA);
            NinjaRank attackerRank = NinjaRank.fromString(attackerData.getRank());
            boolean isDirectMelee = directEntity == attacker;
            boolean isMainHandEmpty = attacker.getMainHandItem().isEmpty();

            amount = applyRankUnarmedDamageBonus(amount, attackerRank, isMainHandEmpty, isDirectMelee);
            float hyugaBefore = amount;
            amount = applyHyugaUnarmedDamageBonus(amount, attackerData.getClan(), isMainHandEmpty, isDirectMelee);
            if (amount > hyugaBefore) {
                float bonus = (amount - hyugaBefore)
                        * com.hamzazengin.shinobi.clans.ClanLateGameScaling.getHyugaUnarmedMultiplier(attackerRank);
                amount = hyugaBefore + bonus;
            }

            if (PlayerEvents.HYUGA_CLAN_ID.equals(attackerData.getClan()) && isDirectMelee && isMainHandEmpty) {
                if (victim instanceof ServerPlayer targetPlayer
                        && !targetPlayer.isCreative() && !targetPlayer.isSpectator()
                        && !com.hamzazengin.shinobi.squad.SquadManager.isFriendlyFireBlocked(attacker.getUUID(), targetPlayer.getUUID())) {
                    NinjaData targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
                    tryApplyHyugaChakraDrain(attacker.getUUID(), targetData, false, victim.level().getGameTime());
                } else if (victim instanceof com.hamzazengin.shinobi.entity.ai.NinjaJutsuUser jutsuUser) {
                    if (isDojutsuCooldownReady(HYUGA_DRAIN_COOLDOWNS, attacker.getUUID(),
                            victim.level().getGameTime(), PlayerEvents.HYUGA_CHAKRA_DRAIN_COOLDOWN_TICKS)
                            && jutsuUser.applyChakraDisruption(
                                    com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns.DEFAULT_DISRUPTION_COOLDOWN_ADD,
                                    com.hamzazengin.shinobi.entity.ai.NinjaJutsuCooldowns.DEFAULT_DISRUPTION_WEAKEN_TICKS)) {
                        recordDojutsuCooldown(HYUGA_DRAIN_COOLDOWNS, attacker.getUUID(), victim.level().getGameTime());
                        if (victim.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.ENCHANT, victim.getX(), victim.getY() + 1.0D, victim.getZ(),
                                    8, 0.3D, 0.4D, 0.3D, 0.04D,
                                    net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                            sl.playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                                    SoundSource.PLAYERS, 0.6F, 1.4F);
                        }
                    }
                }
            }

            if (isKaguyaDamageBoosted(attackerData.getClan(), isDirectMelee, attackerData.getActiveHandJutsu())
                    || (KAGUYA_CLAN_ID.equals(attackerData.getClan()) && directEntity instanceof BoneShrapnelEntity)) {
                amount *= 1.20F;
            }

            if (isDirectMelee && attacker.getMainHandItem().getItem() instanceof AnbuTantoItem
                    && AnbuTantoItem.isStealthBackstab(attacker, victim)) {
                amount *= AnbuTantoItem.BACKSTAB_MULTIPLIER;
                if (ShinobiArmorItem.hasAnbuStealthSynergy(attacker)) {
                    amount = applyAnbuStealthSynergyDamage(amount, true);
                }
            }

            boolean wearingSageCloak = attacker.getItemBySlot(EquipmentSlot.CHEST).getItem()
                    == ShinobiItems.SAGE_CLOAK.get();
            amount = applySageCloakDamageMultiplier(amount, wearingSageCloak);

            amount = PlayerEvents.applyAttackerSageModeBonus(attacker, amount);

            var attackerToggles = attackerData.getToggleAbilityData();
            if (attackerToggles != null && attackerToggles.hasToggleAbility(
                    com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility.WOOD_GOLEM_ID)) {
                amount = com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility
                        .applyMeleeBonus(amount, true, isDirectMelee);
                if (isDirectMelee && attacker.level() instanceof ServerLevel atkLevel) {
                    if (com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility
                            .tryConsumeMeleeHeal(attacker.getUUID(), atkLevel.getGameTime())
                            && attacker.getHealth() < attacker.getMaxHealth()) {
                        attacker.heal(com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility.MELEE_HEAL_AMOUNT);
                    }
                    net.minecraft.world.phys.Vec3 away = victim.position().subtract(attacker.position());
                    double horiz = Math.hypot(away.x, away.z);
                    if (horiz > 1.0E-4D) {
                        victim.push((away.x / horiz) * 0.45D, 0.22D, (away.z / horiz) * 0.45D);
                        victim.needsSync = true;
                    }
                }
            }

            if (isDirectMelee && com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility
                    .isOwnerInsideActiveForest(attacker)) {
                boolean holdingBoneOrKaguya = attacker.getMainHandItem().getItem()
                        instanceof com.hamzazengin.shinobi.item.weapons.BoneSwordItem
                        || (attackerData.getClan() != null
                        && "kaguya".equals(attackerData.getClan().getPath()));
                amount = com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility
                        .applyBoneMeleeSynergyBonus(amount, true, holdingBoneOrKaguya);
            }
        }

        // --- Summon Contract Synergy Modifiers (owner + owner's shadow clones) ---
        UUID synergyOwnerId = null;
        if (causingEntity instanceof Player p) {
            synergyOwnerId = p.getUUID();
        } else if (causingEntity instanceof ShadowCloneEntity clone && clone.getOwnerUUID() != null) {
            synergyOwnerId = clone.getOwnerUUID();
        } else if (causingEntity instanceof com.hamzazengin.shinobi.entity.ShinobiSummonEntity summon && summon.getOwnerUUID() != null) {
            synergyOwnerId = summon.getOwnerUUID();
        }
        if (synergyOwnerId != null && !synergyOwnerId.equals(victim.getUUID()) && victim.level() instanceof ServerLevel synergyLevel) {
            long gameTime = synergyLevel.getGameTime();
            boolean isDirectMelee = directEntity == causingEntity;
            boolean isFireAttack = source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
            if (isFireAttack) {
                float bonus = com.hamzazengin.shinobi.entity.SummonSynergyHelper.consumeToadOilBonus(
                        victim.getUUID(), synergyOwnerId, amount, gameTime);
                if (bonus > 0.0F) {
                    amount += bonus;
                    victim.igniteForTicks(com.hamzazengin.shinobi.entity.SummonSynergyHelper.TOAD_OIL_IGNITE_TICKS);
                    synergyLevel.sendParticles(ParticleTypes.FLAME,
                            victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(),
                            12, 0.4D, 0.35D, 0.4D, 0.05D,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    synergyLevel.playSound(null, victim.blockPosition(), SoundEvents.FIRECHARGE_USE,
                            SoundSource.PLAYERS, 0.75F, 1.2F);
                }
            }
            if (isDirectMelee && com.hamzazengin.shinobi.entity.SummonSynergyHelper.hasActiveMark(
                    victim.getUUID(), com.hamzazengin.shinobi.entity.SummonSynergyHelper.MarkType.SNAKE_VENOM,
                    synergyOwnerId, gameTime)) {
                amount = com.hamzazengin.shinobi.entity.SummonSynergyHelper.computeSnakeVenomDamage(amount, true);
                synergyLevel.sendParticles(ParticleTypes.ITEM_SLIME,
                        victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(),
                        6, 0.25D, 0.25D, 0.25D, 0.03D,
                        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
            }
            if (com.hamzazengin.shinobi.entity.SummonSynergyHelper.hasActiveMark(
                    victim.getUUID(), com.hamzazengin.shinobi.entity.SummonSynergyHelper.MarkType.NINKEN_MARK,
                    synergyOwnerId, gameTime)) {
                amount = com.hamzazengin.shinobi.entity.SummonSynergyHelper.computeNinkenMarkDamage(amount, true);
            }
        }

        // --- Defender Defensive Modifiers ---
        if (victim instanceof Player defender) {
            NinjaData defenderData = defender.getData(NinjaCapabilityHandler.NINJA_DATA);
            long gameTime = defender.level().getGameTime();
            boolean isProjectile = directEntity instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE);

            if (RinneganAbility.isRinneganActive(defenderData) && isProjectile
                    && isDojutsuCooldownReady(PRETA_PATH_COOLDOWNS, defender.getUUID(), gameTime, RinneganAbility.PRETA_COOLDOWN_TICKS)) {
                recordDojutsuCooldown(PRETA_PATH_COOLDOWNS, defender.getUUID(), gameTime);
                float absorbedChakra = RinneganAbility.computePretaAbsorbedChakra(amount);
                amount = RinneganAbility.computePretaReducedDamage(amount);
                defenderData.addChakra(absorbedChakra);
                if (defender.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ENCHANT, defender.getX(), defender.getY() + 1.0D, defender.getZ(),
                            12, 0.4D, 0.5D, 0.4D, 0.05D,
                            net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket.RandomizationType.DEFAULT);
                    sl.playSound(null, defender.getX(), defender.getY(), defender.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
                }
            } else if (defenderData.isSharinganActive()) {
                SharinganStage stage = SharinganAbility.getStage(defenderData);
                if (isProjectile
                        && isDojutsuCooldownReady(SHARINGAN_DODGE_COOLDOWNS, defender.getUUID(), gameTime, SharinganAbility.SHARINGAN_DODGE_COOLDOWN_TICKS)
                        && defender.getRandom().nextFloat() < SharinganAbility.getDodgeChanceForStage(stage)) {
                    recordDojutsuCooldown(SHARINGAN_DODGE_COOLDOWNS, defender.getUUID(), gameTime);
                    event.setCanceled(true);
                    return;
                }
                if (directEntity instanceof LivingEntity meleeAttacker && meleeAttacker != defender
                        && SharinganAbility.supportsGenjutsuCounter(stage)
                        && isDojutsuCooldownReady(SHARINGAN_GENJUTSU_COOLDOWNS, defender.getUUID(), gameTime, SharinganAbility.SHARINGAN_GENJUTSU_COOLDOWN_TICKS)) {
                    recordDojutsuCooldown(SHARINGAN_GENJUTSU_COOLDOWNS, defender.getUUID(), gameTime);
                    meleeAttacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
                    meleeAttacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));
                }
            }

            NinjaRank defenderRank = NinjaRank.fromString(defenderData.getRank());
            amount = applyRankUnarmoredDamageReduction(amount, defenderRank,
                    PlayerEquipmentBonusHandler.isCompletelyUnarmored(defender),
                    source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));

            if (KAGUYA_CLAN_ID.equals(defenderData.getClan())) {
                amount *= com.hamzazengin.shinobi.clans.ClanLateGameScaling.getKaguyaIncomingDamageMultiplier(defenderRank);
            }

            var defenderToggles = defenderData.getToggleAbilityData();
            if (defenderToggles != null && defenderToggles.hasToggleAbility(
                    com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility.WOOD_GOLEM_ID)) {
                amount = com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility
                        .applyIncomingDamageMitigation(amount, true);
            }

            Item chestItem = defender.getItemBySlot(EquipmentSlot.CHEST).getItem();
            boolean wearingWarringStates = chestItem == ShinobiItems.WARRING_STATES_ARMOR.get();
            boolean isJutsuOrExplosion = isWarringStatesReducedDamage(source);
            amount = applyWarringStatesReduction(amount, wearingWarringStates, isJutsuOrExplosion);

            if (isJutsuOrExplosion) {
                amount = applyDeclarativeJutsuDamageReduction(amount, ShinobiArmorItem.getTotalJutsuDamageReduction(defender));
            }

            ChakraElement hatAffinity = PlayerEquipmentBonusHandler.getKageHatElement(
                    com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge.resolvePrimaryKageHat(defender));
            amount = applyVillageArmorDamageReduction(
                    amount,
                    hatAffinity,
                    chestItem == ShinobiItems.SAND_JONIN_VEST.get(),
                    chestItem == ShinobiItems.CLOUD_JONIN_VEST.get(),
                    chestItem == ShinobiItems.ROCK_JONIN_VEST.get(),
                    source.is(DamageTypeTags.IS_FIRE),
                    source.is(DamageTypeTags.IS_LIGHTNING),
                    source.is(DamageTypeTags.IS_EXPLOSION),
                    isProjectile
            );
        }

        if (causingEntity instanceof ServerPlayer attackerPlayer && attackerPlayer != victim && amount > 0.0F) {
            com.hamzazengin.shinobi.village.VillageReputationService.onEntityDamaged(attackerPlayer, victim);
        }
        if (synergyOwnerId != null && amount > 0.0F) {
            com.hamzazengin.shinobi.village.VillageDefenseManager.recordDamage(victim, synergyOwnerId, amount);
            com.hamzazengin.shinobi.bingo.BingoHuntManager.recordDamage(victim, synergyOwnerId, amount);
        }

        event.setAmount(Math.max(0.0F, amount));
    }

    static void handleLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }
        com.hamzazengin.shinobi.entity.SummonSynergyHelper.clearEntity(victim.getUUID());
        Entity killerEntity = event.getSource().getEntity();
        UUID killerOwnerId = null;
        if (killerEntity instanceof Player p) {
            killerOwnerId = p.getUUID();
        } else if (killerEntity instanceof ShadowCloneEntity clone && clone.getOwnerUUID() != null) {
            killerOwnerId = clone.getOwnerUUID();
        } else if (killerEntity instanceof com.hamzazengin.shinobi.entity.ShinobiSummonEntity summon && summon.getOwnerUUID() != null) {
            killerOwnerId = summon.getOwnerUUID();
        }
        com.hamzazengin.shinobi.village.VillageDefenseManager.recordKill(victim, killerOwnerId);
        com.hamzazengin.shinobi.bingo.BingoHuntManager.recordKill(victim, killerOwnerId);
        if (killerEntity instanceof Player killer) {
            ItemStack mainHand = killer.getMainHandItem();
            if (mainHand.getItem() instanceof KubikiribochoItem) {
                KubikiribochoItem.applyBloodRepair(mainHand, true);
                killer.heal(KubikiribochoItem.KILL_HEAL_AMOUNT);
            }
        }
    }

    static void handleAttackEntity(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        if (attacker == null || attacker.level().isClientSide()) {
            return;
        }
        if (!(event.getTarget() instanceof LivingEntity target) || target == attacker) {
            return;
        }
        NinjaData data = attacker.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (data.isByakuganActive()) {
            ByakuganAbility.applyChakraLockStrike(attacker, target);
        }
    }

    static void clearPlayerCooldowns(UUID playerId) {
        SHARINGAN_DODGE_COOLDOWNS.remove(playerId);
        SHARINGAN_GENJUTSU_COOLDOWNS.remove(playerId);
        PRETA_PATH_COOLDOWNS.remove(playerId);
        HYUGA_DRAIN_COOLDOWNS.remove(playerId);
    }

    static void clearAllCooldowns() {
        SHARINGAN_DODGE_COOLDOWNS.clear();
        SHARINGAN_GENJUTSU_COOLDOWNS.clear();
        PRETA_PATH_COOLDOWNS.clear();
        HYUGA_DRAIN_COOLDOWNS.clear();
    }
}
