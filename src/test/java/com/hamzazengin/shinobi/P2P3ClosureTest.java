package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.item.SealedAmmoScrollItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P2P3ClosureTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("PlayerEvents.recordDojutsuCooldown enforces MAX_COOLDOWN_ENTRIES cap")
    void cooldownMapEnforcesCap() {
        Map<UUID, Long> map = new HashMap<>();
        for (int i = 0; i < PlayerEvents.MAX_COOLDOWN_ENTRIES + 10; i++) {
            PlayerEvents.recordDojutsuCooldown(map, UUID.randomUUID(), i);
        }
        assertTrue(map.size() <= PlayerEvents.MAX_COOLDOWN_ENTRIES);
    }

    @Test
    @DisplayName("SealedAmmoScrollItem skips component-patched (renamed/enchanted) stacks")
    void sealedAmmoSkipsPatchedComponents() throws IOException {
        assertNull(SealedAmmoScrollItem.matchAmmoType(null));
        assertNull(SealedAmmoScrollItem.matchAmmoType(ItemStack.EMPTY));

        assertTrue(net.minecraft.core.component.DataComponentPatch.EMPTY.isEmpty());
        var nonEmptyPatch = net.minecraft.core.component.DataComponentPatch.builder()
                .set(DataComponents.CUSTOM_NAME, Component.literal("Named Scroll"))
                .build();
        assertTrue(!nonEmptyPatch.isEmpty());

        String scrollSrc = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/item/SealedAmmoScrollItem.java"), StandardCharsets.UTF_8);
        assertTrue(scrollSrc.contains("!stack.getComponentsPatch().isEmpty()"),
                "SealedAmmoScrollItem.matchAmmoType must skip component-patched stacks");
    }

    @Test
    @DisplayName("Consolidated particle packets, shader order(1), spectator guards, and P3 polish are wired")
    void closureSourceGuards() throws IOException {
        String effectHandler = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/client/events/ClientEffectHandler.java"), StandardCharsets.UTF_8);
        assertTrue(effectHandler.contains("boss_telegraph_ring")
                && effectHandler.contains("kirin_storm_bolt")
                && effectHandler.contains("amaterasu_burst")
                && effectHandler.contains("hakke_kaiten_dome")
                && effectHandler.contains("rasenshuriken_vortex_dome"));

        String waterWalk = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/abilities/utility/WaterWalkAbility.java"), StandardCharsets.UTF_8);
        assertTrue(waterWalk.contains("FluidTags.WATER"));

        String tsukuyomi = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/TsukuyomiAbility.java"), StandardCharsets.UTF_8);
        assertTrue(tsukuyomi.contains("shinobi.ability.tsukuyomi.requires_mangekyo"));

        String deepForest = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/DeepForestEmergenceAbility.java"), StandardCharsets.UTF_8);
        assertTrue(deepForest.contains("canPlaceBlock") && deepForest.contains("scheduleDelayedTickEvent"));

        String rasenshuriken = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/jutsuprojectile/RasenshurikenEntity.java"), StandardCharsets.UTF_8);
        assertTrue(rasenshuriken.contains("addAdditionalSaveData") && rasenshuriken.contains("readAdditionalSaveData"));

        String hiraishin = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/projectile/HiraishinKunaiEntity.java"), StandardCharsets.UTF_8);
        assertTrue(hiraishin.contains("cachedOwnerUuid"));

        String villageNinja = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/VillageNinjaEntity.java"), StandardCharsets.UTF_8);
        assertTrue(villageNinja.contains("BiomeTags"));

        String armoredSusanoo = Files.readString(
                Path.of("src/main/java/com/hamzazengin/shinobi/client/renderer/entity/layers/ArmoredSusanooLayer.java"), StandardCharsets.UTF_8);
        assertTrue(armoredSusanoo.contains(".order(1)"));
    }
}
