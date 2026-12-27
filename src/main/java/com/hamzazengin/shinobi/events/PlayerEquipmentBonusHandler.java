package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles equipment, armor, and ninja-rank passive bonuses including movement attribute
 * synchronization, village/Kage auras, fall damage reduction, and knockback resistance.
 * Serves as the centralized equipment-query point for future Curios/Accessories integration.
 */
final class PlayerEquipmentBonusHandler {

    private static final int MAX_TRACKED_PLAYERS = 500;
    private static final Map<UUID, CachedMovementState> MOVEMENT_STATE_CACHE = new ConcurrentHashMap<>();

    private record CachedMovementState(String rank, float moveBonus, float stealthBonus, boolean crouching) {
    }

    private PlayerEquipmentBonusHandler() {
    }

    static boolean isKageHat(@Nullable Item item) {
        if (item == null) {
            return false;
        }
        return item == ShinobiItems.KAGE_HAT.get()
                || item == ShinobiItems.KAZEKAGE_HAT.get()
                || item == ShinobiItems.MIZUKAGE_HAT.get()
                || item == ShinobiItems.RAIKAGE_HAT.get()
                || item == ShinobiItems.TSUCHIKAGE_HAT.get();
    }

    static boolean isJoninVest(@Nullable Item item) {
        if (item == null) {
            return false;
        }
        return item == ShinobiItems.JONIN_VEST.get()
                || item == ShinobiItems.SAND_JONIN_VEST.get()
                || item == ShinobiItems.MIST_JONIN_VEST.get()
                || item == ShinobiItems.CLOUD_JONIN_VEST.get()
                || item == ShinobiItems.ROCK_JONIN_VEST.get();
    }

    static ChakraElement getKageHatElement(@Nullable Item item) {
        if (item == null) {
            return ChakraElement.NONE;
        }
        if (item == ShinobiItems.KAGE_HAT.get()) {
            return ChakraElement.FIRE;
        }
        if (item == ShinobiItems.KAZEKAGE_HAT.get()) {
            return ChakraElement.WIND;
        }
        if (item == ShinobiItems.MIZUKAGE_HAT.get()) {
            return ChakraElement.WATER;
        }
        if (item == ShinobiItems.RAIKAGE_HAT.get()) {
            return ChakraElement.LIGHTNING;
        }
        if (item == ShinobiItems.TSUCHIKAGE_HAT.get()) {
            return ChakraElement.EARTH;
        }
        return ChakraElement.NONE;
    }

    static float applyKnockbackResistance(float strength, float bonus) {
        if (strength <= 0.0F) {
            return 0.0F;
        }
        float clamped = Math.max(0.0F, Math.min(bonus, 0.85F));
        return strength * (1.0F - clamped);
    }

    static double applyArmorFallReduction(double distance, float reduction) {
        if (distance <= 0.0D) {
            return 0.0D;
        }
        float clamped = Math.max(0.0F, Math.min(reduction, 0.90F));
        return distance * (1.0D - clamped);
    }

    static double computeArmorMovementAttributeDelta(float movementSpeedBonus, float stealthSpeedBonus,
                                                     boolean isCrouching) {
        float safeMove = Math.max(0.0F, movementSpeedBonus);
        float safeStealth = isCrouching ? Math.max(0.0F, stealthSpeedBonus) : 0.0F;
        return (safeMove + safeStealth) * 0.1D;
    }

    static boolean isCompletelyUnarmored(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                && player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
    }

    static double applyRankFallDistanceReduction(double distance, @Nullable NinjaRank rank) {
        if (distance <= 0.0D || rank == null) {
            return Math.max(0.0D, distance);
        }
        float reduction = Math.max(0.0F, Math.min(rank.getFallDamageReduction(), 0.85F));
        return distance * (1.0D - reduction);
    }

    static void syncMovementAttributes(ServerPlayer player, NinjaData data, long gameTime) {
        if (MOVEMENT_STATE_CACHE.size() > MAX_TRACKED_PLAYERS) {
            MOVEMENT_STATE_CACHE.clear();
        }
        String rankName = data.getRank();
        float moveBonus = ShinobiArmorItem.getTotalMovementSpeedBonus(player);
        float stealthBonus = ShinobiArmorItem.getTotalStealthSpeedBonus(player);
        boolean crouching = player.isCrouching();

        CachedMovementState cached = MOVEMENT_STATE_CACHE.get(player.getUUID());
        boolean unchanged = cached != null
                && cached.crouching() == crouching
                && Float.compare(cached.moveBonus(), moveBonus) == 0
                && Float.compare(cached.stealthBonus(), stealthBonus) == 0
                && cached.rank().equals(rankName);
        if (unchanged && gameTime % 40L != 0L) {
            return;
        }
        if (!unchanged) {
            MOVEMENT_STATE_CACHE.put(player.getUUID(), new CachedMovementState(rankName, moveBonus, stealthBonus, crouching));
        }

        NinjaRank rank = NinjaRank.fromString(rankName);
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, PlayerEvents.ARMOR_AGILITY_MODIFIER_ID,
                computeArmorMovementAttributeDelta(moveBonus, 0.0F, false),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, PlayerEvents.ARMOR_STEALTH_AGILITY_MODIFIER_ID,
                computeArmorMovementAttributeDelta(0.0F, stealthBonus, crouching),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, PlayerEvents.RANK_MOVEMENT_SPEED_MODIFIER_ID,
                rank.getMovementSpeedBonus(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyTransientModifier(player, Attributes.JUMP_STRENGTH, PlayerEvents.RANK_JUMP_STRENGTH_MODIFIER_ID,
                rank.getJumpStrengthBonus(),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.SAFE_FALL_DISTANCE, PlayerEvents.RANK_SAFE_FALL_MODIFIER_ID,
                rank.getSafeFallDistanceBonus(),
                AttributeModifier.Operation.ADD_VALUE);
    }

    private static void applyTransientModifier(ServerPlayer player, Holder<Attribute> attribute,
                                               Identifier modifierId, double value,
                                               AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier existing = instance.getModifier(modifierId);
        if (Math.abs(value) < 1.0E-6D) {
            if (existing != null) {
                instance.removeModifier(modifierId);
            }
            return;
        }
        if (existing != null && Math.abs(existing.amount() - value) < 1.0E-6D && existing.operation() == operation) {
            return;
        }
        instance.removeModifier(modifierId);
        instance.addTransientModifier(new AttributeModifier(modifierId, value, operation));
    }

    static void applyVillageAndKageAuras(ServerLevel level, ServerPlayer player) {
        Item helmet = com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge.resolvePrimaryKageHat(player);
        Item chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();

        if (isKageHat(helmet)) {
            AABB auraBox = player.getBoundingBox().inflate(16.0D);
            List<Entity> allies = level.getEntities(player, auraBox, e -> {
                if (e instanceof ShadowCloneEntity clone) {
                    return player.getUUID().equals(ShadowCloneEntity.resolveRootOwnerUUID(clone));
                }
                if (e instanceof TamableAnimal pet) {
                    return pet.isOwnedBy(player);
                }
                return false;
            });
            for (Entity ally : allies) {
                if (ally instanceof LivingEntity livingAlly) {
                    livingAlly.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 45, 0, true, false));
                    livingAlly.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false));
                }
            }
        }

        if (helmet == ShinobiItems.MIZUKAGE_HAT.get() && player.isInWaterOrRain()) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 45, 0, true, false));
        }
        if (helmet == ShinobiItems.RAIKAGE_HAT.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false));
        }
        if (chest == ShinobiItems.MIST_JONIN_VEST.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
        }
    }

    static void handleLivingKnockBack(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        float strength = event.getStrength();
        if (com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge.resolvePrimaryKageHat(player)
                == ShinobiItems.TSUCHIKAGE_HAT.get()) {
            strength *= 0.60F;
        }
        float kbBonus = ShinobiArmorItem.getTotalKnockbackResistance(player);
        event.setStrength(applyKnockbackResistance(strength, kbBonus));
    }

    static void handleLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() == ShinobiItems.SAGE_CLOAK.get()) {
            event.setDistance(0.0D);
            event.setDamageMultiplier(0.0F);
            return;
        }
        double distance = event.getDistance();
        if (distance <= 0.0D) {
            return;
        }
        if (distance < 9.0D) {
            distance *= 0.3D;
        } else {
            distance = 2.7D + (distance - 9.0D) * 0.6D;
        }
        distance = applyArmorFallReduction(distance, ShinobiArmorItem.getTotalFallDamageReduction(player));
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        distance = applyRankFallDistanceReduction(distance, NinjaRank.fromString(data.getRank()));
        event.setDistance(Math.max(0.0D, distance));
    }

    static void clearPlayerMovementCache(UUID playerId) {
        MOVEMENT_STATE_CACHE.remove(playerId);
    }

    static void clearAllMovementCaches() {
        MOVEMENT_STATE_CACHE.clear();
    }
}
