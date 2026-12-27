package com.hamzazengin.shinobi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.commands.ShinobiCommandHandlers;
import com.hamzazengin.shinobi.entity.jutsuprojectile.BoneShrapnelEntity;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P3InfrastructureAndMaintenanceTest {

    @Test
    @DisplayName("Dead SRG AccessTransformer is removed and no longer referenced in build.gradle or neoforge.mods.toml")
    void deadAccessTransformerRemoved() throws IOException {
        assertFalse(Files.exists(Path.of("src/main/resources/META-INF/accesstransformer.cfg")),
                "Dead SRG accesstransformer.cfg must be removed");

        String buildGradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertFalse(buildGradle.contains("accesstransformer.cfg"),
                "build.gradle must not reference deleted accesstransformer.cfg");
        assertTrue(buildGradle.contains("checkDataJson"),
                "build.gradle must register checkDataJson task");

        String modsToml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertFalse(modsToml.contains("accesstransformer.cfg"),
                "neoforge.mods.toml must not reference deleted accesstransformer.cfg");
    }

    @Test
    @DisplayName("sounds.json no longer contains legacy ignored category fields")
    void soundsJsonHasNoLegacyCategory() throws IOException {
        String raw = Files.readString(Path.of("src/main/resources/assets/shinobi/sounds.json"), StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        assertFalse(root.isEmpty());
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            JsonObject obj = entry.getValue().getAsJsonObject();
            assertFalse(obj.has("category"),
                    "sounds.json entry '" + entry.getKey() + "' must not have legacy 'category' field");
        }
    }

    @Test
    @DisplayName("ShinobiClans and ShinobiAbilities expose all IDs for addon-aware commands")
    void registryHelpersExposeAllIds() {
        assertTrue(ShinobiClans.getAllClanIds().size() >= 7);
        assertTrue(ShinobiAbilities.getAllAbilityIds().size() >= 40);
        assertTrue(ShinobiClans.getAllClanIds().contains(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha")));
        assertTrue(ShinobiAbilities.getAllAbilityIds().contains(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "fireball")));
    }

    @Test
    @DisplayName("ShinobiCommandHandlers EXP helpers never return negative values")
    void commandExpHelpersNeverNegative() {
        assertTrue(ShinobiCommandHandlers.computeChakraExpNeeded(10.0F) >= 1.0F);
        assertTrue(ShinobiCommandHandlers.computeStaminaExpNeeded(10.0F) >= 1.0F);
        assertEquals(30.0F, ShinobiCommandHandlers.computeChakraExpNeeded(100.0F));
        assertEquals(50.0F, ShinobiCommandHandlers.computeStaminaExpNeeded(100.0F));
    }

    @Test
    @DisplayName("P3 gameplay polish guards are present in TrainingDummy, Tsukuyomi, Samehada, Kubikiribocho, and JutsuTargetingHelper")
    void p3GameplayPolishSourceGuards() throws IOException {
        String dummySrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/block/TrainingDummyBlock.java"), StandardCharsets.UTF_8);
        assertTrue(dummySrc.contains(BoneShrapnelEntity.class.getSimpleName()),
                "TrainingDummyBlock must handle BoneShrapnelEntity");

        String tsukuyomiSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/abilities/jutsus/TsukuyomiAbility.java"), StandardCharsets.UTF_8);
        assertTrue(tsukuyomiSrc.contains("hasLineOfSight") && tsukuyomiSrc.contains("isSpectator"),
                "TsukuyomiAbility must require line of sight and exclude spectators");

        String samehadaSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/item/weapons/SamehadaItem.java"), StandardCharsets.UTF_8);
        assertTrue(samehadaSrc.contains("ArmorStand"),
                "SamehadaItem must skip ArmorStand targets");

        String kubiSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/item/weapons/KubikiribochoItem.java"), StandardCharsets.UTF_8);
        assertTrue(kubiSrc.contains("ArmorStand") && kubiSrc.contains("areAllies"),
                "KubikiribochoItem must skip ArmorStand and allied targets");

        String targetSrc = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/abilities/JutsuTargetingHelper.java"), StandardCharsets.UTF_8);
        assertTrue(targetSrc.contains("getCollisionShape") && targetSrc.contains("isSpectator"),
                "JutsuTargetingHelper must check solid collision shapes and exclude spectators");
    }
}
