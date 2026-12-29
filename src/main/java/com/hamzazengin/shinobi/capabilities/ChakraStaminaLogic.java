package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Stateless helper for chakra, stamina, experience scaling, and server-side regeneration.
 */
public final class ChakraStaminaLogic {

    public static class RegenInfo {
        public float regenRate;
        public int cooldown;

        public RegenInfo(float regenRate) {
            this.regenRate = regenRate;
        }

        public boolean canRegen() {
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            return true;
        }
    }

    private ChakraStaminaLogic() {}

    public static final float KAGE_HAT_CHAKRA_BONUS = 60.0f;
    public static final float SENJU_STAT_BONUS = 30.0f;

    public static float computeMaxChakra(float baseMaxChakra, String rank, Identifier clan) {
        return computeMaxChakra(baseMaxChakra, rank, clan, false);
    }

    public static float computeMaxChakra(float baseMaxChakra, String rank, Identifier clan, boolean hasKageHat) {
        NinjaRank currentRank = NinjaRank.fromString(rank);
        float total = baseMaxChakra + currentRank.getChakraBonus();
        if (clan != null && "uzumaki".equals(clan.getPath())) {
            total *= 1.25f;
        } else if (clan != null && "senju".equals(clan.getPath())) {
            total += SENJU_STAT_BONUS;
        }
        if (hasKageHat) {
            total += KAGE_HAT_CHAKRA_BONUS;
        }
        return total;
    }

    public static float computeMaxStamina(float baseMaxStamina, String rank) {
        return computeMaxStamina(baseMaxStamina, rank, null);
    }

    public static float computeMaxStamina(float baseMaxStamina, String rank, Identifier clan) {
        NinjaRank currentRank = NinjaRank.fromString(rank);
        float total = baseMaxStamina + currentRank.getStaminaBonus();
        if (clan != null && "senju".equals(clan.getPath())) {
            total += SENJU_STAT_BONUS;
        }
        return total;
    }

    public static float getRequiredChakraExp(float baseMaxChakra) {
        if (baseMaxChakra < 150.0f) {
            return Math.max(1.0f, 30.0f + (baseMaxChakra - 100.0f) * 0.50f);
        }
        return Math.max(1.0f, 55.0f + (baseMaxChakra - 150.0f) * 1.10f);
    }

    public static float getRequiredStaminaExp(float baseMaxStamina) {
        return Math.max(1.0f, 50.0f + (baseMaxStamina - 100.0f) * 1.10f);
    }

    public static void addChakraExp(NinjaData data, float amount) {
        if (amount <= 0f) {
            return;
        }
        float cap = ShinobiConfig.maxChakra > 0 ? ShinobiConfig.maxChakra : 1000f;
        float baseMax = data.getRawMaxChakra();
        if (baseMax >= cap) {
            data.setRawChakraExp(0f);
            return;
        }
        float exp = data.getChakraExp() + amount;
        while (baseMax < cap) {
            float neededExp = getRequiredChakraExp(baseMax);
            if (exp < neededExp) {
                break;
            }
            exp -= neededExp;
            data.setRawMaxChakra(Math.min(baseMax + 5.0f, cap));
            baseMax = data.getRawMaxChakra();
        }
        if (baseMax >= cap) {
            exp = 0f;
        }
        if (data.getChakra() > data.getMaxChakra()) {
            data.setRawChakra(data.getMaxChakra());
        }
        data.setRawChakraExp(Math.max(0f, exp));
    }

    public static void addStaminaExp(NinjaData data, float amount) {
        if (amount <= 0f) {
            return;
        }
        float cap = ShinobiConfig.maxStamina > 0 ? ShinobiConfig.maxStamina : 800f;
        float baseMax = data.getRawMaxStamina();
        if (baseMax >= cap) {
            data.setRawStaminaExp(0f);
            return;
        }
        float exp = data.getStaminaExp() + amount;
        while (baseMax < cap) {
            float neededExp = getRequiredStaminaExp(baseMax);
            if (exp < neededExp) {
                break;
            }
            exp -= neededExp;
            data.setRawMaxStamina(Math.min(baseMax + 5.0f, cap));
            baseMax = data.getRawMaxStamina();
        }
        if (baseMax >= cap) {
            exp = 0f;
        }
        if (data.getStamina() > data.getMaxStamina()) {
            data.setRawStamina(data.getMaxStamina());
        }
        data.setRawStaminaExp(Math.max(0f, exp));
    }

    public static void useChakra(NinjaData data, float amount, int cooldown, RegenInfo chakraRegenInfo) {
        if (!data.isCreativeMode()) {
            data.setRawChakra(Math.max(0f, data.getChakra() - amount));
        }
        chakraRegenInfo.cooldown = Math.max(cooldown, chakraRegenInfo.cooldown);
        addChakraExp(data, amount * 0.10f);
    }

    public static void useStamina(NinjaData data, float amount, int cooldown, RegenInfo staminaRegenInfo) {
        if (!data.isCreativeMode()) {
            data.setRawStamina(Math.max(0f, data.getStamina() - amount));
        }
        staminaRegenInfo.cooldown = Math.max(cooldown, staminaRegenInfo.cooldown);
        addStaminaExp(data, amount * 0.10f);
    }

    public static void addChakra(NinjaData data, float amount) {
        data.setRawChakra(Math.min(Math.max(data.getChakra() + amount, 0f), data.getMaxChakra()));
    }

    public static void addStamina(NinjaData data, float amount) {
        data.setRawStamina(Math.min(Math.max(data.getStamina() + amount, 0f), data.getMaxStamina()));
    }

    public static float getChestplateStaminaRegenMultiplier(boolean isChuninOrJoninVest, boolean isAnbuArmor) {
        if (isChuninOrJoninVest) {
            return 1.25f;
        }
        if (isAnbuArmor) {
            return 1.15f;
        }
        return 1.0f;
    }

    public static float getChestplateChakraRegenMultiplier(boolean isSageCloak, boolean isAkatsukiCloak, boolean isJoninVest, boolean isAnbuArmor) {
        if (isSageCloak) {
            return 1.50f;
        }
        if (isAkatsukiCloak) {
            return 1.35f;
        }
        if (isJoninVest) {
            return 1.20f;
        }
        if (isAnbuArmor) {
            return 1.15f;
        }
        return 1.0f;
    }

    /**
     * Converts a summed regen bonus from {@link ShinobiArmorItem#getAccessoryStaminaRegenBonus}
     * or {@link ShinobiArmorItem#getAccessoryChakraRegenBonus} (vanilla {@code HEAD}/{@code LEGS}/{@code FEET}
     * armor slots) into a multiplicative regen factor.
     */
    public static float getAccessoryRegenMultiplier(float bonus) {
        return 1.0f + Math.max(0.0f, bonus);
    }

    public static void tickRegen(NinjaData data, Player player, RegenInfo staminaRegenInfo, RegenInfo chakraRegenInfo) {
        Item chestItem = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        boolean isJoninVest = com.hamzazengin.shinobi.events.PlayerEvents.isJoninVest(chestItem);
        boolean isChuninVest = chestItem == ShinobiItems.CHUNIN_VEST.get();
        boolean isAnbuArmor = chestItem == ShinobiItems.ANBU_ARMOR.get();
        boolean isAkatsukiCloak = chestItem == ShinobiItems.AKATSUKI_CLOAK.get();
        boolean isSageCloak = chestItem == ShinobiItems.SAGE_CLOAK.get();
        Identifier clan = data.getClan();

        if (staminaRegenInfo.canRegen()) {
            float staminaRegen = ShinobiConfig.staminaRegenRate > 0 ? ShinobiConfig.staminaRegenRate : staminaRegenInfo.regenRate;
            if (clan != null && "nara".equals(clan.getPath())) {
                staminaRegen *= 1.3f;
            }
            staminaRegen *= getChestplateStaminaRegenMultiplier(isChuninVest || isJoninVest, isAnbuArmor);
            staminaRegen *= getAccessoryRegenMultiplier(ShinobiArmorItem.getAccessoryStaminaRegenBonus(player));
            staminaRegen *= Math.max(0.0f, ShinobiConfig.staminaRegenMultiplier);
            data.setRawStamina(data.getStamina() + staminaRegen);
        }

        if (chakraRegenInfo.canRegen()) {
            float chakraRegen = ShinobiConfig.chakraRegenRate > 0 ? ShinobiConfig.chakraRegenRate : chakraRegenInfo.regenRate;
            if (clan != null && "uzumaki".equals(clan.getPath())) {
                chakraRegen *= 2.0f;
            } else if (clan != null && "senju".equals(clan.getPath())) {
                chakraRegen *= 1.4f;
            }
            chakraRegen *= getChestplateChakraRegenMultiplier(isSageCloak, isAkatsukiCloak, isJoninVest, isAnbuArmor);
            chakraRegen *= getAccessoryRegenMultiplier(ShinobiArmorItem.getAccessoryChakraRegenBonus(player));
            chakraRegen *= com.hamzazengin.shinobi.entity.SummonSynergyHelper.getSlugChakraRegenMultiplier(
                    player.getUUID(), player.level().getGameTime());
            chakraRegen *= com.hamzazengin.shinobi.abilities.jutsus.FourVioletFlamesAbility
                    .getAllyChakraRegenMultiplier(player);
            chakraRegen *= Math.max(0.0f, ShinobiConfig.chakraRegenMultiplier);
            data.setRawChakra(data.getChakra() + chakraRegen);
        }

        if (clan != null && "senju".equals(clan.getPath()) && player.tickCount % 80 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(1.0F);
        }

        float curMaxStamina = data.getMaxStamina();
        float curMaxChakra = data.getMaxChakra();
        data.setRawStamina(Math.min(Math.max(data.getStamina(), 0f), curMaxStamina));
        data.setRawChakra(Math.min(Math.max(data.getChakra(), 0f), curMaxChakra));
    }
}
