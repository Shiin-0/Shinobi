package com.hamzazengin.shinobi.client.gui.tree;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.capabilities.JutsuUnlockRules;
import com.hamzazengin.shinobi.capabilities.NinjaRank;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/**
 * Visual unlock/loadout state for a jutsu tree node, independent of rendering APIs.
 */
public enum NodeVisualState {
    EQUIPPED,
    UNLOCKED,
    AVAILABLE,
    LOCKED;

    public static NodeVisualState resolve(Ability ability,
                                          @Nullable Identifier abilityId,
                                          @Nullable INinjaData ninjaData) {
        if (ability == null || ninjaData == null) {
            return LOCKED;
        }
        Identifier id = abilityId != null ? abilityId : ability.getRegistryName();

        if (id != null && ability.isWheelEquippable()) {
            for (int slot = 0; slot < INinjaData.MAX_JUTSU_SLOTS; slot++) {
                if (id.equals(ninjaData.getEquippedJutsu(slot))) {
                    return EQUIPPED;
                }
            }
        }

        if (JutsuUnlockRules.checkAbilityUnlocked(ninjaData, ability, id)) {
            return UNLOCKED;
        }

        String requiredClanPath = JutsuUnlockRules.getEffectiveRequiredClanPath(ability, id);
        if (requiredClanPath != null) {
            Identifier playerClan = ninjaData.getClan();
            if (playerClan == null || !requiredClanPath.equals(playerClan.getPath())) {
                return LOCKED;
            }
        }

        NinjaRank playerRank = NinjaRank.fromString(ninjaData.getRank());
        NinjaRank requiredRank = ability.getRequiredRank();
        if (!playerRank.isAtLeast(requiredRank)) {
            return LOCKED;
        }

        if (!ability.getPrerequisites().isEmpty() && !ability.meetsPrerequisites(ninjaData)) {
            return LOCKED;
        }

        boolean requiresScroll = JutsuUnlockRules.isEffectivelyScrollRequired(ability, id);
        if (requiresScroll && (id == null || !ninjaData.getUnlockedAbilities().contains(id))) {
            return AVAILABLE;
        }

        return LOCKED;
    }

    public static int resolveEquippedSlot(@Nullable Identifier abilityId, @Nullable INinjaData ninjaData) {
        if (abilityId == null || ninjaData == null) {
            return -1;
        }
        for (int slot = 0; slot < INinjaData.MAX_JUTSU_SLOTS; slot++) {
            if (abilityId.equals(ninjaData.getEquippedJutsu(slot))) {
                return slot;
            }
        }
        return -1;
    }
}
