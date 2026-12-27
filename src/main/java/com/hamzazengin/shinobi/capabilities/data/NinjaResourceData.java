package com.hamzazengin.shinobi.capabilities.data;

import com.hamzazengin.shinobi.capabilities.ChakraStaminaLogic;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;

/**
 * Manages chakra, stamina, experience, regeneration cooldowns, and creative-mode resource state
 * for {@link NinjaData}.
 */
public class NinjaResourceData {

    private boolean creativeMode = false;

    private final ChakraStaminaLogic.RegenInfo chakraRegenInfo =
            new ChakraStaminaLogic.RegenInfo(ShinobiConfig.chakraRegenRate > 0 ? ShinobiConfig.chakraRegenRate : 0.05f);
    private final ChakraStaminaLogic.RegenInfo staminaRegenInfo =
            new ChakraStaminaLogic.RegenInfo(ShinobiConfig.staminaRegenRate > 0 ? ShinobiConfig.staminaRegenRate : 0.4f);

    public void initServerDefaults(NinjaData data) {
        data.setRawMaxChakra(ShinobiConfig.startingChakra > 0 ? ShinobiConfig.startingChakra : 100.0f);
        data.setRawMaxStamina(ShinobiConfig.startingStamina > 0 ? ShinobiConfig.startingStamina : 100.0f);
        data.setRawChakra(data.getMaxChakra());
        data.setRawStamina(data.getMaxStamina());
        data.setRawChakraExp(0);
        data.setRawStaminaExp(0);
        data.setRawKageHatEquipped(false);
    }

    public void reset(NinjaData data) {
        data.setRawMaxChakra(ShinobiConfig.startingChakra > 0 ? ShinobiConfig.startingChakra : 100.0f);
        data.setRawMaxStamina(ShinobiConfig.startingStamina > 0 ? ShinobiConfig.startingStamina : 100.0f);
        data.setRawChakraExp(0);
        data.setRawStaminaExp(0);
        data.setRawChakra(data.getMaxChakra());
        data.setRawStamina(data.getMaxStamina());
        this.chakraRegenInfo.cooldown = 0;
        this.staminaRegenInfo.cooldown = 0;
        data.setRawKageHatEquipped(false);
    }

    public ChakraStaminaLogic.RegenInfo getChakraRegenInfo() {
        return this.chakraRegenInfo;
    }

    public ChakraStaminaLogic.RegenInfo getStaminaRegenInfo() {
        return this.staminaRegenInfo;
    }

    public boolean isCreativeMode() {
        return this.creativeMode;
    }

    public void setCreativeMode(boolean creative) {
        this.creativeMode = creative;
    }

    public float getMaxChakra(NinjaData data) {
        return ChakraStaminaLogic.computeMaxChakra(
                data.getRawMaxChakra(), data.getRawRank(), data.getClan(), data.isKageHatEquipped());
    }

    public float getMaxStamina(NinjaData data) {
        return ChakraStaminaLogic.computeMaxStamina(
                data.getRawMaxStamina(), data.getRawRank(), data.getClan());
    }

    public void setKageHatEquipped(NinjaData data, boolean equipped) {
        data.setRawKageHatEquipped(equipped);
        float maxC = data.getMaxChakra();
        if (data.getChakra() > maxC) {
            data.setRawChakra(maxC);
        }
    }

    public void setChakra(NinjaData data, float chakra) {
        float max = data.getMaxChakra();
        data.setRawChakra(Math.min(Math.max(chakra, 0), max));
    }

    public void setStamina(NinjaData data, float stamina) {
        float max = data.getMaxStamina();
        data.setRawStamina(Math.min(Math.max(stamina, 0), max));
    }

    public void setBaseMaxChakra(NinjaData data, float amount) {
        float minChakra = Math.max(10.0F, com.hamzazengin.shinobi.config.ShinobiConfig.startingChakra);
        float maxChakra = Math.max(minChakra, com.hamzazengin.shinobi.config.ShinobiConfig.maxChakra);
        data.setRawMaxChakra(Math.min(Math.max(minChakra, amount), maxChakra));
        float max = data.getMaxChakra();
        if (data.getChakra() > max) {
            data.setRawChakra(max);
        }
    }

    public void setBaseMaxStamina(NinjaData data, float amount) {
        float minStamina = Math.max(10.0F, com.hamzazengin.shinobi.config.ShinobiConfig.startingStamina);
        float maxStamina = Math.max(minStamina, com.hamzazengin.shinobi.config.ShinobiConfig.maxStamina);
        data.setRawMaxStamina(Math.min(Math.max(minStamina, amount), maxStamina));
        float max = data.getMaxStamina();
        if (data.getStamina() > max) {
            data.setRawStamina(max);
        }
    }

    public void clampToMax(NinjaData data) {
        float maxC = data.getMaxChakra();
        float maxS = data.getMaxStamina();
        if (data.getChakra() > maxC) {
            data.setRawChakra(maxC);
        }
        if (data.getStamina() > maxS) {
            data.setRawStamina(maxS);
        }
    }

    public void setChakraExp(NinjaData data, float amount) {
        data.setRawChakraExp(Math.max(0f, amount));
    }

    public void setStaminaExp(NinjaData data, float amount) {
        data.setRawStaminaExp(Math.max(0f, amount));
    }

    public void useChakra(NinjaData data, float amount, int cooldown) {
        ChakraStaminaLogic.useChakra(data, amount, cooldown, this.chakraRegenInfo);
    }

    public void useStamina(NinjaData data, float amount, int cooldown) {
        ChakraStaminaLogic.useStamina(data, amount, cooldown, this.staminaRegenInfo);
    }

    public void lockChakraRegen(int ticks) {
        if (ticks > 0) {
            this.chakraRegenInfo.cooldown = Math.max(this.chakraRegenInfo.cooldown, ticks);
        }
    }

    public int getChakraRegenCooldown() {
        return this.chakraRegenInfo.cooldown;
    }

    public boolean isChakraRegenLocked() {
        return this.chakraRegenInfo.cooldown > 0;
    }

    public void setRawChakraRegenCooldown(int value) {
        this.chakraRegenInfo.cooldown = value;
    }
}
