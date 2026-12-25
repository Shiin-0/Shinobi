package com.hamzazengin.shinobi.events;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility.SharinganStage;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.MissionDefinition;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaMission;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.entity.NarutoEntities;
import com.hamzazengin.shinobi.entity.ShadowCloneEntity;
import com.hamzazengin.shinobi.entity.jutsuprojectile.BoneShrapnelEntity;
import com.hamzazengin.shinobi.entity.mob.AkatsukiNinjaEntity;
import com.hamzazengin.shinobi.entity.mob.RogueNinjaEntity;
import com.hamzazengin.shinobi.item.NarutoItems;
import com.hamzazengin.shinobi.item.armor.NarutoArmorItem;
import com.hamzazengin.shinobi.item.weapons.AnbuTantoItem;
import com.hamzazengin.shinobi.item.weapons.KubikiribochoItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central server-side player event coordinator for rank/armor passives, clan/dojutsu
 * combat hooks, hand-jutsu dynamic lighting, structure visit missions, and nighttime shinobi encounters.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class PlayerEvents {

    public static final float SAGE_CLOAK_DAMAGE_MULTIPLIER = 1.12F;

    public static final Identifier ARMOR_AGILITY_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armor_movement_agility");
    public static final Identifier ARMOR_STEALTH_AGILITY_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "armor_stealth_agility");
    public static final Identifier RANK_MOVEMENT_SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_movement_speed");
    public static final Identifier RANK_JUMP_STRENGTH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_jump_strength");
    public static final Identifier RANK_SAFE_FALL_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rank_safe_fall_distance");

    private static final Identifier KAGUYA_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "kaguya");
    public static final Identifier HYUGA_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hyuga");
    public static final float HYUGA_UNARMED_DAMAGE_BONUS = 2.0F;
    public static final float HYUGA_GENTLE_FIST_JUTSU_MULTIPLIER = 1.10F;
    public static final float HYUGA_CHAKRA_DRAIN_AMOUNT = 6.0F;
    public static final int HYUGA_CHAKRA_DRAIN_COOLDOWN_TICKS = 40;
    private static final String VISITED_STRUCTURES_KEY = "shinobi_visited_structures";
    private static final TagKey<Structure> SHINOBI_VILLAGES_TAG =
            TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi_villages"));
    private static final TagKey<Structure> SHINOBI_LANDMARKS_TAG =
            TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi_landmarks"));

    private static final int MAX_TRACKED_PLAYERS = 500;
    public static final int MAX_COOLDOWN_ENTRIES = 2048;

    private static final Map<UUID, Long> SHARINGAN_DODGE_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SHARINGAN_GENJUTSU_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PRETA_PATH_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HYUGA_DRAIN_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, CachedMovementState> MOVEMENT_STATE_CACHE = new ConcurrentHashMap<>();

    private record CachedMovementState(String rank, float moveBonus, float stealthBonus, boolean crouching) {
    }

    // --- Pure Mathematical & Predicate Helpers ---

    public static void recordDojutsuCooldown(Map<UUID, Long> map, UUID playerId, long currentTick) {
        if (map == null || playerId == null) {
            return;
        }
        if (!map.containsKey(playerId) && map.size() >= MAX_COOLDOWN_ENTRIES) {
            map.clear();
        }
        map.put(playerId, currentTick);
    }

    public static boolean isDojutsuCooldownReady(Map<UUID, Long> map, UUID playerId, long currentTick, int cooldownTicks) {
        if (map == null || playerId == null) {
            return false;
        }
        Long lastTick = map.get(playerId);
        return lastTick == null || (currentTick - lastTick) >= cooldownTicks;
    }

    public static boolean isKageHat(@Nullable Item item) {
        if (item == null) {
            return false;
        }
        return item == NarutoItems.KAGE_HAT.get()
                || item == NarutoItems.KAZEKAGE_HAT.get()
                || item == NarutoItems.MIZUKAGE_HAT.get()
                || item == NarutoItems.RAIKAGE_HAT.get()
                || item == NarutoItems.TSUCHIKAGE_HAT.get();
    }

    public static boolean isJoninVest(@Nullable Item item) {
        if (item == null) {
            return false;
        }
        return item == NarutoItems.JONIN_VEST.get()
                || item == NarutoItems.SAND_JONIN_VEST.get()
                || item == NarutoItems.MIST_JONIN_VEST.get()
                || item == NarutoItems.CLOUD_JONIN_VEST.get()
                || item == NarutoItems.ROCK_JONIN_VEST.get();
    }

    public static ChakraElement getKageHatElement(@Nullable Item item) {
        if (item == null) {
            return ChakraElement.NONE;
        }
        if (item == NarutoItems.KAGE_HAT.get()) {
            return ChakraElement.FIRE;
        }
        if (item == NarutoItems.KAZEKAGE_HAT.get()) {
            return ChakraElement.WIND;
        }
        if (item == NarutoItems.MIZUKAGE_HAT.get()) {
            return ChakraElement.WATER;
        }
        if (item == NarutoItems.RAIKAGE_HAT.get()) {
            return ChakraElement.LIGHTNING;
        }
        if (item == NarutoItems.TSUCHIKAGE_HAT.get()) {
            return ChakraElement.EARTH;
        }
        return ChakraElement.NONE;
    }

    public static float applySageCloakDamageMultiplier(float amount, boolean wearingSageCloak) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return wearingSageCloak ? amount * SAGE_CLOAK_DAMAGE_MULTIPLIER : amount;
    }

    public static float applyWarringStatesReduction(float amount, boolean wearingWarringStatesArmor,
                                                    boolean isJutsuOrExplosion) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return (wearingWarringStatesArmor && isJutsuOrExplosion) ? amount * 0.85F : amount;
    }

    public static float applyDeclarativeJutsuDamageReduction(float amount, float reduction) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        float clamped = Math.max(0.0F, Math.min(reduction, 0.60F));
        return amount * (1.0F - clamped);
    }

    public static float applyAnbuStealthSynergyDamage(float amount, boolean hasSynergy) {
        if (amount <= 0.0F) {
            return 0.0F;
        }
        return hasSynergy ? amount * (1.0F + NarutoArmorItem.ANBU_BOOTS_BACKSTAB_SYNERGY_BONUS) : amount;
    }

    public static float applyKnockbackResistance(float strength, float bonus) {
        if (strength <= 0.0F) {
            return 0.0F;
        }
        float clamped = Math.max(0.0F, Math.min(bonus, 0.85F));
        return strength * (1.0F - clamped);
    }

    public static double applyArmorFallReduction(double distance, float reduction) {
        if (distance <= 0.0D) {
            return 0.0D;
        }
        float clamped = Math.max(0.0F, Math.min(reduction, 0.90F));
        return distance * (1.0D - clamped);
    }

    public static double computeArmorMovementAttributeDelta(float movementSpeedBonus, float stealthSpeedBonus,
                                                            boolean isCrouching) {
        float safeMove = Math.max(0.0F, movementSpeedBonus);
        float safeStealth = isCrouching ? Math.max(0.0F, stealthSpeedBonus) : 0.0F;
        return (safeMove + safeStealth) * 0.1D;
    }

    public static boolean isCompletelyUnarmored(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                && player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
    }

    public static float applyRankUnarmedDamageBonus(float baseDamage, @Nullable NinjaRank rank,
                                                    boolean isMainHandEmpty, boolean isDirectMelee) {
        if (rank == null || !isMainHandEmpty || !isDirectMelee) {
            return baseDamage;
        }
        return baseDamage + rank.getUnarmedDamageBonus();
    }

    public static float applyRankUnarmoredDamageReduction(float amount, @Nullable NinjaRank rank,
                                                          boolean completelyUnarmored,
                                                          boolean bypassesInvulnerability) {
        if (amount <= 0.0F || rank == null || !completelyUnarmored || bypassesInvulnerability) {
            return Math.max(0.0F, amount);
        }
        float reduction = Math.max(0.0F, Math.min(rank.getUnarmoredDamageReduction(), 0.60F));
        return amount * (1.0F - reduction);
    }

    public static double applyRankFallDistanceReduction(double distance, @Nullable NinjaRank rank) {
        if (distance <= 0.0D || rank == null) {
            return Math.max(0.0D, distance);
        }
        float reduction = Math.max(0.0F, Math.min(rank.getFallDamageReduction(), 0.85F));
        return distance * (1.0D - reduction);
    }

    public static float applyVillageArmorDamageReduction(float amount, @Nullable ChakraElement hatAffinity,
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

    public static boolean isWarringStatesReducedDamage(@Nullable DamageSource source) {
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

    public static boolean isKaguyaDamageBoosted(@Nullable Identifier clan, boolean isDirectMelee,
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

    public static float applyHyugaGentleFistJutsuBonus(float baseDamage, @Nullable Identifier clan) {
        if (baseDamage <= 0.0F || !HYUGA_CLAN_ID.equals(clan)) {
            return Math.max(0.0F, baseDamage);
        }
        return baseDamage * HYUGA_GENTLE_FIST_JUTSU_MULTIPLIER;
    }

    public static float applyHyugaUnarmedDamageBonus(float baseDamage, @Nullable Identifier clan,
                                                     boolean isMainHandEmpty, boolean isDirectMelee) {
        if (!HYUGA_CLAN_ID.equals(clan) || !isMainHandEmpty || !isDirectMelee) {
            return baseDamage;
        }
        return baseDamage + HYUGA_UNARMED_DAMAGE_BONUS;
    }

    /**
     * Attempts a cooldown-gated Gentle Fist chakra drain on a non-ally, non-creative/spectator target.
     * Returns the amount of chakra actually drained (always {@code >= 0}).
     */
    public static float tryApplyHyugaChakraDrain(@Nullable UUID attackerId,
                                                 @Nullable com.hamzazengin.shinobi.capabilities.INinjaData victimData,
                                                 boolean victimCreativeOrSpectator,
                                                 long currentTick) {
        if (attackerId == null || victimData == null || victimCreativeOrSpectator) {
            return 0.0F;
        }
        if (!isDojutsuCooldownReady(HYUGA_DRAIN_COOLDOWNS, attackerId, currentTick, HYUGA_CHAKRA_DRAIN_COOLDOWN_TICKS)) {
            return 0.0F;
        }
        float currentChakra = Math.max(0.0F, victimData.getChakra());
        if (currentChakra <= 0.0F) {
            return 0.0F;
        }
        float drained = Math.min(currentChakra, HYUGA_CHAKRA_DRAIN_AMOUNT);
        victimData.setChakra(currentChakra - drained);
        recordDojutsuCooldown(HYUGA_DRAIN_COOLDOWNS, attackerId, currentTick);
        return drained;
    }

    @Nullable
    public static String markStructureVisited(@Nullable String existingVisited, @Nullable ChunkPos chunkPos) {
        if (chunkPos == null) {
            return null;
        }
        return markStructureVisited(existingVisited, chunkPos.pack());
    }

    @Nullable
    public static String markStructureVisited(@Nullable String existingVisited, long chunkKey) {
        Set<Long> validKeys = new LinkedHashSet<>();
        if (existingVisited != null && !existingVisited.isBlank()) {
            for (String token : existingVisited.split(",")) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    validKeys.add(Long.parseLong(trimmed));
                } catch (NumberFormatException ignored) {
                    // Discard malformed legacy entries cleanly
                }
            }
        }
        if (!validKeys.add(chunkKey)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (Long key : validKeys) {
            if (!sb.isEmpty()) {
                sb.append(',');
            }
            sb.append(key);
        }
        return sb.toString();
    }

    // --- Event Subscribers ---

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer serverPlayer) || player.level().isClientSide()) {
            return;
        }
        ServerLevel serverLevel = serverPlayer.level();
        NinjaData data = serverPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
        long gameTime = serverLevel.getGameTime();

        syncMovementAttributes(serverPlayer, data, gameTime);
        syncHandJutsuLight(serverLevel, serverPlayer, data);
        if (serverPlayer.onGround()) {
            com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(serverPlayer.getUUID());
        }
        if (serverPlayer.onGround()
                || com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.isStandingOnWaterSurface(serverPlayer)
                || com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.canWallWalk(serverPlayer)) {
            com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.resetAirJump(serverPlayer.getUUID());
        }

        long staggeredTime = gameTime + Math.abs(serverPlayer.getId());
        if (staggeredTime % 100L == 0L) {
            checkStructureVisitMission(serverLevel, serverPlayer, data);
        }
        if (staggeredTime % 600L == 0L) {
            trySpawnNighttimeShinobiEncounter(serverLevel, serverPlayer, data);
        }

        com.hamzazengin.shinobi.capabilities.SageModeHelper.tickServer(serverPlayer);

        if (staggeredTime % 20L == 0L) {
            applyVillageAndKageAuras(serverLevel, serverPlayer);
        }
    }

    private static void syncMovementAttributes(ServerPlayer player, NinjaData data, long gameTime) {
        if (MOVEMENT_STATE_CACHE.size() > MAX_TRACKED_PLAYERS) {
            MOVEMENT_STATE_CACHE.clear();
        }
        String rankName = data.getRank();
        float moveBonus = NarutoArmorItem.getTotalMovementSpeedBonus(player);
        float stealthBonus = NarutoArmorItem.getTotalStealthSpeedBonus(player);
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
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, ARMOR_AGILITY_MODIFIER_ID,
                computeArmorMovementAttributeDelta(moveBonus, 0.0F, false),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, ARMOR_STEALTH_AGILITY_MODIFIER_ID,
                computeArmorMovementAttributeDelta(0.0F, stealthBonus, crouching),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.MOVEMENT_SPEED, RANK_MOVEMENT_SPEED_MODIFIER_ID,
                rank.getMovementSpeedBonus(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyTransientModifier(player, Attributes.JUMP_STRENGTH, RANK_JUMP_STRENGTH_MODIFIER_ID,
                rank.getJumpStrengthBonus(),
                AttributeModifier.Operation.ADD_VALUE);
        applyTransientModifier(player, Attributes.SAFE_FALL_DISTANCE, RANK_SAFE_FALL_MODIFIER_ID,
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

    private static void syncHandJutsuLight(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (data.getActiveHandJutsuTicks() > 0 && !data.getActiveHandJutsu().isEmpty()) {
            int lightLevel = JutsuLightManager.resolveLightLevelForHandJutsu(data.getActiveHandJutsu());
            if (lightLevel > 0) {
                JutsuLightManager.updateLight(level, player, player.blockPosition(), lightLevel);
                return;
            }
        }
        JutsuLightManager.removeLight(level, player.getUUID());
    }

    private static void checkStructureVisitMission(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (NinjaMission.MissionStatus.fromString(data.getMissionStatus()) != NinjaMission.MissionStatus.IN_PROGRESS) {
            return;
        }
        MissionDefinition mission = MissionDataManager.get(data.getActiveMissionId());
        if (mission == null || mission.targetType() != NinjaMission.TargetType.VISIT_STRUCTURE) {
            return;
        }
        BlockPos pos = player.blockPosition();
        boolean inStructure = level.structureManager().getStructureWithPieceAt(pos, SHINOBI_VILLAGES_TAG).isValid()
                || level.structureManager().getStructureWithPieceAt(pos, SHINOBI_LANDMARKS_TAG).isValid();
        if (!inStructure) {
            return;
        }
        CompoundTag persisted = player.getPersistentData();
        String existing = persisted.getStringOr(VISITED_STRUCTURES_KEY, "");
        String updated = markStructureVisited(existing, ChunkPos.containing(pos));
        if (updated != null) {
            persisted.putString(VISITED_STRUCTURES_KEY, updated);
            if (data.incrementMissionProgress(1)) {
                player.sendSystemMessage(Component.translatable("naruto.mission.completed", mission.getTitleComponent())
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static void trySpawnNighttimeShinobiEncounter(ServerLevel level, ServerPlayer player, NinjaData data) {
        if (!Level.OVERWORLD.equals(level.dimension())
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !level.isDarkOutside()) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        RandomSource random = level.getRandom();
        if (random.nextFloat() >= 0.22F) {
            return;
        }
        AABB checkBox = player.getBoundingBox().inflate(48.0D);
        int nearbyHostiles = level.getEntitiesOfClass(RogueNinjaEntity.class, checkBox).size()
                + level.getEntitiesOfClass(AkatsukiNinjaEntity.class, checkBox).size();
        if (nearbyHostiles >= 2) {
            return;
        }

        double angle = random.nextDouble() * Math.PI * 2.0D;
        double dist = 20.0D + random.nextDouble() * 14.0D;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
        int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
        BlockPos columnProbe = new BlockPos(x, player.getBlockY(), z);
        if (!level.isLoaded(columnProbe)) {
            return;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawnPos = new BlockPos(x, y, z);
        BlockPos belowPos = spawnPos.below();
        if (!level.isLoaded(spawnPos) || !level.isInWorldBounds(spawnPos)
                || level.getMaxLocalRawBrightness(spawnPos) > 7
                || !level.getBlockState(spawnPos).isAir()
                || !level.getBlockState(spawnPos.above()).isAir()) {
            return;
        }
        var belowState = level.getBlockState(belowPos);
        if (belowState.getCollisionShape(level, belowPos).isEmpty() || !belowState.getFluidState().isEmpty()) {
            return;
        }

        NinjaRank rank = NinjaRank.fromString(data.getRank());
        boolean spawnAkatsuki = rank.isAtLeast(NinjaRank.CHUNIN) && random.nextFloat() < 0.18F;
        Entity spawned = spawnAkatsuki
                ? NarutoEntities.AKATSUKI_NINJA.get().create(level, EntitySpawnReason.NATURAL)
                : NarutoEntities.ROGUE_NINJA.get().create(level, EntitySpawnReason.NATURAL);
        if (spawned != null) {
            spawned.snapTo(x + 0.5D, y, z + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(spawned);
        }
    }

    private static void applyVillageAndKageAuras(ServerLevel level, ServerPlayer player) {
        Item helmet = player.getItemBySlot(EquipmentSlot.HEAD).getItem();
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

        if (helmet == NarutoItems.MIZUKAGE_HAT.get() && player.isInWaterOrRain()) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 45, 0, true, false));
        }
        if (helmet == NarutoItems.RAIKAGE_HAT.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false));
        }
        if (chest == NarutoItems.MIST_JONIN_VEST.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        Entity causingEntity = source.getEntity();
        Entity directEntity = source.getDirectEntity();

        if (victim instanceof net.minecraft.server.level.ServerPlayer sp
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
            amount = applyHyugaUnarmedDamageBonus(amount, attackerData.getClan(), isMainHandEmpty, isDirectMelee);

            if (HYUGA_CLAN_ID.equals(attackerData.getClan())
                    && isDirectMelee && isMainHandEmpty
                    && victim instanceof ServerPlayer targetPlayer
                    && !targetPlayer.isCreative() && !targetPlayer.isSpectator()
                    && !com.hamzazengin.shinobi.squad.SquadManager.isFriendlyFireBlocked(attacker.getUUID(), targetPlayer.getUUID())) {
                NinjaData targetData = targetPlayer.getData(NinjaCapabilityHandler.NINJA_DATA);
                tryApplyHyugaChakraDrain(attacker.getUUID(), targetData, false, victim.level().getGameTime());
            }

            if (isKaguyaDamageBoosted(attackerData.getClan(), isDirectMelee, attackerData.getActiveHandJutsu())
                    || (KAGUYA_CLAN_ID.equals(attackerData.getClan()) && directEntity instanceof BoneShrapnelEntity)) {
                amount *= 1.20F;
            }

            if (isDirectMelee && attacker.getMainHandItem().getItem() instanceof AnbuTantoItem
                    && AnbuTantoItem.isStealthBackstab(attacker, victim)) {
                amount *= AnbuTantoItem.BACKSTAB_MULTIPLIER;
                if (NarutoArmorItem.hasAnbuStealthSynergy(attacker)) {
                    amount = applyAnbuStealthSynergyDamage(amount, true);
                }
            }

            boolean wearingSageCloak = attacker.getItemBySlot(EquipmentSlot.CHEST).getItem()
                    == NarutoItems.SAGE_CLOAK.get();
            amount = applySageCloakDamageMultiplier(amount, wearingSageCloak);

            if (com.hamzazengin.shinobi.capabilities.SageModeHelper.isSageModeActive(attacker)) {
                amount = com.hamzazengin.shinobi.capabilities.SageModeHelper.applySageModeDamageMultiplier(amount, attacker);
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
                    isCompletelyUnarmored(defender), source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));

            if (KAGUYA_CLAN_ID.equals(defenderData.getClan())) {
                amount *= 0.85F;
            }

            Item chestItem = defender.getItemBySlot(EquipmentSlot.CHEST).getItem();
            boolean wearingWarringStates = chestItem == NarutoItems.WARRING_STATES_ARMOR.get();
            boolean isJutsuOrExplosion = isWarringStatesReducedDamage(source);
            amount = applyWarringStatesReduction(amount, wearingWarringStates, isJutsuOrExplosion);

            if (isJutsuOrExplosion) {
                amount = applyDeclarativeJutsuDamageReduction(amount, NarutoArmorItem.getTotalJutsuDamageReduction(defender));
            }

            ChakraElement hatAffinity = getKageHatElement(defender.getItemBySlot(EquipmentSlot.HEAD).getItem());
            amount = applyVillageArmorDamageReduction(
                    amount,
                    hatAffinity,
                    chestItem == NarutoItems.SAND_JONIN_VEST.get(),
                    chestItem == NarutoItems.CLOUD_JONIN_VEST.get(),
                    chestItem == NarutoItems.ROCK_JONIN_VEST.get(),
                    source.is(DamageTypeTags.IS_FIRE),
                    source.is(DamageTypeTags.IS_LIGHTNING),
                    source.is(DamageTypeTags.IS_EXPLOSION),
                    isProjectile
            );
        }

        event.setAmount(Math.max(0.0F, amount));
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        float strength = event.getStrength();
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() == NarutoItems.TSUCHIKAGE_HAT.get()) {
            strength *= 0.60F;
        }
        float kbBonus = NarutoArmorItem.getTotalKnockbackResistance(player);
        event.setStrength(applyKnockbackResistance(strength, kbBonus));
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player killer) {
            ItemStack mainHand = killer.getMainHandItem();
            if (mainHand.getItem() instanceof KubikiribochoItem) {
                KubikiribochoItem.applyBloodRepair(mainHand, true);
                killer.heal(KubikiribochoItem.KILL_HEAL_AMOUNT);
            }
        }
    }

    @SubscribeEvent
    public static void livingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() == NarutoItems.SAGE_CLOAK.get()) {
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
        distance = applyArmorFallReduction(distance, NarutoArmorItem.getTotalFallDamageReduction(player));
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        distance = applyRankFallDistanceReduction(distance, NinjaRank.fromString(data.getRank()));
        event.setDistance(Math.max(0.0D, distance));
    }

    @SubscribeEvent
    public static void onLeftClickBlockServer(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player == null || event.getLevel().isClientSide()) {
            return;
        }
        NinjaData data = player.getData(NinjaCapabilityHandler.NINJA_DATA);
        if (data != null && data.getActiveHandJutsuTicks() > 0
                && data.getActiveHandJutsu() != null && !data.getActiveHandJutsu().isEmpty()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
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

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        MOVEMENT_STATE_CACHE.remove(id);
        SHARINGAN_DODGE_COOLDOWNS.remove(id);
        SHARINGAN_GENJUTSU_COOLDOWNS.remove(id);
        PRETA_PATH_COOLDOWNS.remove(id);
        HYUGA_DRAIN_COOLDOWNS.remove(id);
        HiraishinMarkerTracker.clearMarker(id);
        com.hamzazengin.shinobi.abilities.utility.DodgeHelper.clearPlayerState(id);
        com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearPlayerState(id);
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearWallJumpState(id);
        com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearTeleportGrace(id);
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearOwnerClones(id, true);
        if (player.level() instanceof ServerLevel sl) {
            JutsuLightManager.removeLight(sl, id);
        }
    }

    public static void clearAllPlayerCaches() {
        MOVEMENT_STATE_CACHE.clear();
        SHARINGAN_DODGE_COOLDOWNS.clear();
        SHARINGAN_GENJUTSU_COOLDOWNS.clear();
        PRETA_PATH_COOLDOWNS.clear();
        HYUGA_DRAIN_COOLDOWNS.clear();
        com.hamzazengin.shinobi.abilities.utility.DoubleJumpHelper.clearAllState();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllState();
        com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility.clearAllGrace();
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearAll();
    }
}
