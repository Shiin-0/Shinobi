package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.CooldownTickEvent;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * Abstract base contract for all jutsu, utility techniques, and dōjutsu abilities.
 * Centralizes DataPack stat overrides, 5-tier mastery scaling, clan/nature/Rinnegan/Kage-hat
 * discounts, activation cast delays, and resource consumption.
 */
public abstract class Ability {

    private static final Identifier SHINOBI_CLAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "shinobi");
    private static final Identifier RINNEGAN_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "rinnegan");

    public enum ActivationType {
        INSTANT,
        TOGGLE,
        CHANNELED
    }

    public interface Toggled {
        void performToggleClient(Player player, INinjaData ninjaData);
    }

    public interface Channeled {
        default boolean canActivateBelowMinCharge() {
            return true;
        }

        default boolean useChargedMessages() {
            return false;
        }

        default int getMinChannelTicks() {
            return 1;
        }

        default boolean shouldRewardChannelStop(@Nullable Player player, INinjaData ninjaData, int ticksChanneled) {
            return ticksChanneled >= getMinChannelTicks();
        }

        default void handleChannelling(Player player, INinjaData ninjaData, int ticksChanneled) {
        }
    }

    public interface HandleEnded {
        void handleAbilityEnded(@Nullable Player player, INinjaData ninjaData, int ticksActive);
    }

    public interface Cooldown {
        default int getCooldown() {
            return this instanceof Ability ability ? ability.getCooldown() : 0;
        }

        default int getCooldown(@Nullable INinjaData ninjaData) {
            return this instanceof Ability ability ? ability.getCooldown(ninjaData) : getCooldown();
        }

        default boolean checkCooldown(@Nullable Player player, @Nullable INinjaData ninjaData, String translationKey) {
            if (ninjaData == null || translationKey == null) {
                return true;
            }
            CooldownTickEvent cd = ninjaData.getCooldownEvents().get(translationKey);
            if (cd != null && !cd.isComplete()) {
                if (player != null) {
                    int remainingSeconds = Math.max(1, (int) Math.ceil(cd.ticks / 20.0D));
                    com.hamzazengin.shinobi.network.ShinobiWarningSender.send(player,
                            Component.translatable("jutsu.fail.cooldown",
                                    Component.translatable(translationKey), remainingSeconds));
                }
                return false;
            }
            return true;
        }

        default void registerCooldown(@Nullable INinjaData ninjaData, String translationKey) {
            if (ninjaData == null || translationKey == null) {
                return;
            }
            int cooldownTicks = getCooldown(ninjaData);
            if (cooldownTicks > 0) {
                ninjaData.getCooldownEvents().put(translationKey, new CooldownTickEvent(cooldownTicks));
            }
        }
    }

    public static final Comparator<Ability> COMPLEXITY_COMPARATOR = Comparator
            .comparingInt((Ability a) -> a.getEffectiveRequiredRank().getLevel())
            .thenComparingDouble(a -> (double) a.getDefaultChakraCost() + a.getDefaultStaminaCost())
            .thenComparing(a -> {
                Identifier id = a.getRegistryName();
                return id != null ? id.toString() : a.getClass().getSimpleName();
            });

    @Nullable
    private Identifier registryName;

    public Ability() {
    }

    // --- Static Mastery & Modifier Helpers ---

    public static boolean isRinneganActive(@Nullable INinjaData data) {
        if (data == null || data.getToggleAbilityData() == null) {
            return false;
        }
        return data.getToggleAbilityData().hasToggleAbility(RINNEGAN_ID);
    }

    public static int getMasteryTier(int mastery) {
        if (mastery >= 700) {
            return 5;
        }
        if (mastery >= 350) {
            return 4;
        }
        if (mastery >= 150) {
            return 3;
        }
        if (mastery >= 50) {
            return 2;
        }
        return 1;
    }

    public static float getChakraCostMultiplier(int mastery) {
        return switch (getMasteryTier(mastery)) {
            case 2 -> 0.90F;
            case 3 -> 0.80F;
            case 4 -> 0.70F;
            case 5 -> 0.60F;
            default -> 1.00F;
        };
    }

    public static float getPowerMultiplier(int mastery) {
        return switch (getMasteryTier(mastery)) {
            case 2 -> 1.12F;
            case 3 -> 1.25F;
            case 4 -> 1.40F;
            case 5 -> 1.60F;
            default -> 1.00F;
        };
    }

    public static float getCooldownMultiplier(int mastery) {
        return getChakraCostMultiplier(mastery);
    }

    public static double getMasteryProgress(int mastery) {
        return Mth.clamp(mastery / 700.0D, 0.0D, 1.0D);
    }

    public static int getScaledDurationTicks(int baseTicks, int mastery, double maxBonusRatio) {
        if (baseTicks <= 0) {
            return 0;
        }
        double scale = 1.0D + getMasteryProgress(mastery) * Math.max(0.0D, maxBonusRatio);
        return Math.max(1, (int) Math.round(baseTicks * scale));
    }

    public static int applyArmorDelayReduction(@Nullable Player player, int baseDelayTicks) {
        boolean hasJoninVest = player != null
                && PlayerEvents.isJoninVest(player.getItemBySlot(EquipmentSlot.CHEST).getItem());
        return applyArmorDelayReduction(hasJoninVest, baseDelayTicks);
    }

    public static int applyArmorDelayReduction(boolean hasJoninVest, int baseDelayTicks) {
        if (baseDelayTicks <= 0) {
            return 0;
        }
        return hasJoninVest ? Math.max(0, baseDelayTicks - 1) : baseDelayTicks;
    }

    public static float applyElementalHatDiscount(@Nullable ChakraElement hatAffinity,
                                                  @Nullable ChakraElement abilityElement,
                                                  float chakraCost) {
        if (chakraCost <= 0.0F || hatAffinity == null || abilityElement == null
                || hatAffinity == ChakraElement.NONE || abilityElement == ChakraElement.NONE) {
            return chakraCost;
        }
        return hatAffinity == abilityElement ? Math.max(1.0F, chakraCost * 0.85F) : chakraCost;
    }

    // --- Registry Identity & DataPack Resolution ---

    @Nullable
    public Identifier getRegistryName() {
        if (this.registryName != null) {
            return this.registryName;
        }
        try {
            for (var entry : ShinobiAbilities.ABILITY.getEntries()) {
                if (entry.isBound() && entry.get() == this) {
                    this.registryName = entry.getId();
                    return this.registryName;
                }
            }
        } catch (Throwable ignored) {
            // Standalone unit-test environment where registries are not bootstrapped
        }
        return null;
    }

    public Ability setRegistryName(@Nullable Identifier registryName) {
        this.registryName = registryName;
        return this;
    }

    @Nullable
    private JutsuDataManager.JutsuStats getDataStats() {
        Identifier id = getRegistryName();
        return id != null ? JutsuDataManager.get(id) : null;
    }

    // --- Rank, Prerequisites & Unlock Checks ---

    public NinjaRank getDefaultRequiredRank() {
        return NinjaRank.GENIN;
    }

    private static NinjaRank parseRankOrFallback(@Nullable String rankName, NinjaRank fallback) {
        if (rankName == null || rankName.isBlank()) {
            return fallback;
        }
        try {
            return NinjaRank.valueOf(rankName.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    public final NinjaRank getRequiredRank() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.requiredRank() != null && !stats.requiredRank().isBlank()) {
            return parseRankOrFallback(stats.requiredRank(), getDefaultRequiredRank());
        }
        return getDefaultRequiredRank();
    }

    public final NinjaRank getEffectiveRequiredRank() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.requiredRank() != null && !stats.requiredRank().isBlank()) {
            return parseRankOrFallback(stats.requiredRank(), getRequiredRank());
        }
        return getRequiredRank();
    }

    public List<Identifier> getPrerequisites() {
        return List.of();
    }

    public int getRequiredMastery() {
        return 0;
    }

    public boolean requiresScroll() {
        return false;
    }

    @Nullable
    public String getRequiredClanPath() {
        return null;
    }

    public boolean meetsPrerequisites(@Nullable INinjaData ninjaData) {
        List<Identifier> prereqs = getPrerequisites();
        if (prereqs == null || prereqs.isEmpty()) {
            return true;
        }
        if (ninjaData == null) {
            return false;
        }
        int requiredMastery = getRequiredMastery();
        for (Identifier prereq : prereqs) {
            if (prereq == null) {
                continue;
            }
            if (requiredMastery > 0) {
                if (ninjaData.getMastery(prereq) < requiredMastery) {
                    return false;
                }
            } else if (!ninjaData.isAbilityUnlocked(prereq)) {
                return false;
            }
        }
        return true;
    }

    protected boolean isExplicitlyUnlocked(@Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return false;
        }
        Identifier id = getRegistryName();
        return id != null && ninjaData.getUnlockedAbilities().contains(id);
    }

    public boolean canActivate(@Nullable Player player, @Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return false;
        }
        if (isExplicitlyUnlocked(ninjaData)) {
            return true;
        }
        NinjaRank required = getEffectiveRequiredRank();
        NinjaRank current = NinjaRank.fromString(ninjaData.getRank());
        if (!current.isAtLeast(required)) {
            if (player != null) {
                com.hamzazengin.shinobi.network.ShinobiWarningSender.sendRoutine(player,
                        Component.translatable("jutsu.fail.rank",
                                Component.translatable(required.getTranslationKey())).withStyle(ChatFormatting.RED));
            }
            return false;
        }
        return true;
    }

    // --- Metadata & Classification ---

    public boolean isUtilityAbility() {
        return false;
    }

    public boolean isDojutsu() {
        return false;
    }

    public boolean isWheelEquippable() {
        return !isUtilityAbility() && !isDojutsu();
    }

    public boolean playsHandSealSounds() {
        return !isUtilityAbility() && !isDojutsu();
    }

    public abstract ActivationType activationType();

    public ChakraElement getChakraElement() {
        return ChakraElement.NONE;
    }

    // --- Stat & Scaling Accessors ---

    public float getDefaultChakraCost() {
        return 0.0F;
    }

    public float getDefaultStaminaCost() {
        return 0.0F;
    }

    public float getDefaultDamage() {
        return 0.0F;
    }

    public int getDefaultCooldown() {
        return 0;
    }

    public float getChakraCost() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.chakraCost() >= 0.0F) {
            return stats.chakraCost();
        }
        return getDefaultChakraCost();
    }

    public float getStaminaCost() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.staminaCost() >= 0.0F) {
            return stats.staminaCost();
        }
        return getDefaultStaminaCost();
    }

    public float getDamage() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.baseDamage() >= 0.0F) {
            return stats.baseDamage();
        }
        return getDefaultDamage();
    }

    public float getDamage(int mastery) {
        return getDamage() * getPowerMultiplier(mastery) * Math.max(0.0F, ShinobiConfig.jutsuDamageMultiplier);
    }

    /**
     * Returns {@code true} if the player's discovered Chakra Nature matches this ability.
     * Dual-nature Kekkei Genkai abilities (e.g. Mokuton) override this method.
     */
    public boolean matchesNatureAffinity(@Nullable INinjaData ninjaData) {
        return ChakraNatureLogic.hasNatureBonus(ninjaData, getChakraElement());
    }

    public float getDamage(@Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return getDamage() * Math.max(0.0F, ShinobiConfig.jutsuDamageMultiplier);
        }
        float damage = getDamage(ninjaData.getAbilityMastery(this));
        if (matchesNatureAffinity(ninjaData)) {
            damage *= ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;
        }
        if (isRinneganActive(ninjaData)) {
            damage *= ChakraNatureLogic.NATURE_DAMAGE_MULTIPLIER;
        }
        return damage;
    }

    public int getCooldown() {
        JutsuDataManager.JutsuStats stats = getDataStats();
        if (stats != null && stats.cooldownTicks() >= 0) {
            return stats.cooldownTicks();
        }
        return getDefaultCooldown();
    }

    public int getCooldown(int mastery) {
        return getScaledCooldown(getCooldown(), mastery);
    }

    public int getCooldown(@Nullable INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        int cd = getCooldown(mastery);
        if (cd > 0 && ninjaData != null && ninjaData.getClan() != null
                && "nara".equalsIgnoreCase(ninjaData.getClan().getPath())) {
            // Nara tactical intellect passive: -10% base, -14% ANBU, -18% Kage (min 5t).
            float mult = com.hamzazengin.shinobi.clans.ClanLateGameScaling.getNaraCooldownMultiplier(
                    NinjaRank.fromString(ninjaData.getRank()));
            cd = Math.max(5, Math.round(cd * mult));
        }
        return cd;
    }

    public int getScaledCooldown(int baseCooldown, int mastery) {
        if (baseCooldown <= 0) {
            return 0;
        }
        return Math.max(5, Math.round(baseCooldown * getCooldownMultiplier(mastery)));
    }

    public float getExtraParam(String key, float defaultValue) {
        if (key == null) {
            return defaultValue;
        }
        JutsuDataManager.JutsuStats stats = getDataStats();
        return stats != null ? stats.getExtraParam(key, defaultValue) : defaultValue;
    }

    public float getScaledChakraCost(@Nullable INinjaData ninjaData) {
        float base = getChakraCost();
        if (base <= 0.0F) {
            return 0.0F;
        }
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return Math.max(1.0F, base * getChakraCostMultiplier(mastery));
    }

    public boolean requiresActivationDelay() {
        return !isUtilityAbility() && getChakraCost() > 0.0F;
    }

    public int getBaseActivationDelayTicks() {
        if (!requiresActivationDelay()) {
            return 0;
        }
        return switch (getEffectiveRequiredRank()) {
            case JONIN, ANBU, KAGE -> 6;
            case CHUNIN -> 8;
            default -> 10;
        };
    }

    public int getScaledActivationDelay(int mastery) {
        int base = getBaseActivationDelayTicks();
        if (base <= 0) {
            return 0;
        }
        int steps = Math.max(0, Math.min(10, mastery / 100));
        float factor = Math.max(0.0F, 1.0F - (steps * 0.10F));
        return Math.max(0, Math.round(base * factor));
    }

    public int getActivationDelayTicks(@Nullable INinjaData ninjaData) {
        int mastery = ninjaData != null ? ninjaData.getAbilityMastery(this) : 0;
        return getScaledActivationDelay(mastery);
    }

    public float getFinalChakraCost(@Nullable Player player, @Nullable INinjaData ninjaData) {
        float cost = getScaledChakraCost(ninjaData);
        if (cost <= 0.0F) {
            return 0.0F;
        }
        if (ninjaData != null) {
            Identifier clan = ninjaData.getClan();
            if (SHINOBI_CLAN_ID.equals(clan) || (clan != null && "hyuga".equalsIgnoreCase(clan.getPath()))) {
                cost *= com.hamzazengin.shinobi.clans.ClanLateGameScaling.getShinobiChakraCostMultiplier(
                        NinjaRank.fromString(ninjaData.getRank()));
            }
            ChakraElement elem = getChakraElement();
            if (matchesNatureAffinity(ninjaData)) {
                cost *= ChakraNatureLogic.NATURE_COST_MULTIPLIER;
            }
            if (isRinneganActive(ninjaData) && elem != ChakraElement.NONE) {
                cost *= ChakraNatureLogic.NATURE_COST_MULTIPLIER;
            }
        }
        if (player != null) {
            ChakraElement hatAffinity = PlayerEvents.getKageHatElement(
                    com.hamzazengin.shinobi.compat.ShinobiEquipmentBridge.resolvePrimaryKageHat(player));
            cost = applyElementalHatDiscount(hatAffinity, getChakraElement(), cost);
        }
        return Math.max(1.0F, cost);
    }

    public float getActivationChakraRequirement(@Nullable Player player, @Nullable INinjaData ninjaData) {
        return getFinalChakraCost(player, ninjaData);
    }

    // --- Resource Consumption & Execution ---

    public boolean handleCost(Player player, INinjaData ninjaData, int chargeAmount) {
        float chakraCost = getFinalChakraCost(player, ninjaData);
        float staminaCost = getStaminaCost();
        return tryConsume(player, ninjaData, chakraCost, staminaCost, 30);
    }

    public boolean handleCost(Player player, INinjaData ninjaData) {
        return handleCost(player, ninjaData, 0);
    }

    /**
     * Pure helper guaranteeing a cancelled cast can never refund more chakra than
     * was actually deducted, and never refunds chakra in creative mode.
     */
    public static float computeRefundAmount(float actualDeducted, boolean isCreative) {
        if (isCreative || actualDeducted <= 0.0F) {
            return 0.0F;
        }
        return actualDeducted;
    }

    /**
     * Safely refunds the exact discounted chakra cost charged by {@link #handleCost},
     * never exceeding what was deducted and skipping creative-mode players.
     */
    protected float refundActualChakraCost(@Nullable Player player, @Nullable INinjaData ninjaData) {
        if (ninjaData == null) {
            return 0.0F;
        }
        boolean isCreative = ninjaData.isCreativeMode() || (player != null && player.getAbilities().instabuild);
        float refund = computeRefundAmount(getFinalChakraCost(player, ninjaData), isCreative);
        if (refund > 0.0F) {
            ninjaData.addChakra(refund);
        }
        return refund;
    }

    public boolean tryConsume(@Nullable Player player, @Nullable INinjaData ninjaData,
                              float chakraCost, float staminaCost, int regenDelay) {
        if (ninjaData == null) {
            return false;
        }
        if (!ninjaData.isCreativeMode()) {
            if (chakraCost > 0.0F && ninjaData.getChakra() < chakraCost) {
                if (player != null) {
                    com.hamzazengin.shinobi.network.ShinobiWarningSender.send(player,
                            Component.translatable("jutsu.fail.notenoughchakra",
                                    Component.translatable(this.getTranslationKey())));
                }
                return false;
            }
            if (staminaCost > 0.0F && ninjaData.getStamina() < staminaCost) {
                if (player != null) {
                    com.hamzazengin.shinobi.network.ShinobiWarningSender.send(player,
                            Component.translatable("jutsu.fail.notenoughstamina",
                                    Component.translatable(this.getTranslationKey())));
                }
                return false;
            }
        }
        int delay = Math.max(0, regenDelay);
        if (chakraCost > 0.0F) {
            ninjaData.useChakra(chakraCost, delay);
        }
        if (staminaCost > 0.0F) {
            ninjaData.useStamina(staminaCost, delay);
        }
        return true;
    }

    public boolean logInChat() {
        return !isUtilityAbility();
    }

    @Nullable
    public SoundEvent castingSound() {
        return ShinobiSounds.JUTSU_CAST.get();
    }

    public String getTranslationKey() {
        Identifier id = getRegistryName();
        if (id != null) {
            return "jutsu." + id.getNamespace() + "." + id.getPath();
        }
        return "jutsu." + ShinobiMod.MOD_ID + "." + getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
    }

    public abstract void performServer(Player player, INinjaData ninjaData, int ticksActive);

    public void performServer(Player player, INinjaData ninjaData) {
        perform(player, ninjaData, 0);
    }

    public void perform(Player player, INinjaData ninjaData, int ticksActive) {
        performServer(player, ninjaData, ticksActive);
        if (ninjaData != null && activationType() != ActivationType.TOGGLE) {
            Identifier id = getRegistryName();
            if (id != null) {
                ninjaData.incrementJutsuMastery(id, false);
            }
        }
    }

    public void perform(Player player, INinjaData ninjaData) {
        perform(player, ninjaData, 0);
    }
}
