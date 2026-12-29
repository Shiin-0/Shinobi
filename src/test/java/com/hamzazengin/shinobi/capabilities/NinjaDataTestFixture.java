package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * Shared test fixture helpers for {@link NinjaData} domain unit tests.
 */
final class NinjaDataTestFixture {

    private NinjaDataTestFixture() {
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, path);
    }

    static final class DummyAbility extends Ability {
        boolean executed = false;

        DummyAbility(Identifier id) {
            this.setRegistryName(id);
        }

        @Override
        public ActivationType activationType() {
            return ActivationType.INSTANT;
        }

        @Override
        public void performServer(Player player, INinjaData ninjaData, int ticksActive) {
            this.executed = true;
        }
    }
}
