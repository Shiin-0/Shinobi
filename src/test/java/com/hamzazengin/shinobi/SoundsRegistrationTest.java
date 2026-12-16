package com.hamzazengin.shinobi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.sounds.NarutoSounds;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Stream;

/**
 * Unit test verifying that all SoundEvents registered in NarutoSounds are properly mapped in sounds.json
 * and that no duplicate placeholder .ogg files exist.
 */
public class SoundsRegistrationTest {

    private static final Path SOUNDS_JSON = Paths.get("src/main/resources/assets/shinobi/sounds.json");
    private static final Path SOUNDS_DIR = Paths.get("src/main/resources/assets/shinobi/sounds");
    private static final Set<String> ALLOWED_DUPLICATES = Set.of();

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void testAllRegisteredSoundsExistInSoundsJson() throws IOException {
        Assertions.assertTrue(Files.exists(SOUNDS_JSON), "sounds.json must exist!");

        Set<String> registeredSounds = new HashSet<>();
        NarutoSounds.SOUNDS.getEntries().forEach(entry -> registeredSounds.add(entry.getId().getPath()));

        Assertions.assertFalse(registeredSounds.isEmpty(), "At least one SoundEvent must be registered!");

        JsonObject soundsJson = JsonParser.parseString(Files.readString(SOUNDS_JSON)).getAsJsonObject();
        Set<String> jsonKeys = soundsJson.keySet();

        Set<String> missing = new HashSet<>(registeredSounds);
        missing.removeAll(jsonKeys);

        Assertions.assertTrue(missing.isEmpty(),
                "SoundEvents registered in NarutoSounds but missing in sounds.json: " + missing);
    }

    @Test
    public void testNoDuplicatePlaceholderSoundFiles() throws IOException, NoSuchAlgorithmException {
        Assertions.assertTrue(Files.isDirectory(SOUNDS_DIR), "Sounds directory must exist!");

        Map<String, List<String>> hashToFiles = new LinkedHashMap<>();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        try (Stream<Path> walk = Files.walk(SOUNDS_DIR)) {
            List<Path> oggFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".ogg"))
                    .sorted()
                    .toList();

            Assertions.assertFalse(oggFiles.isEmpty(), "At least one .ogg sound file must exist!");

            for (Path ogg : oggFiles) {
                String relPath = SOUNDS_DIR.relativize(ogg).toString().replace('\\', '/');
                if (ALLOWED_DUPLICATES.contains(relPath)) {
                    continue;
                }
                byte[] bytes = Files.readAllBytes(ogg);
                byte[] hashBytes = digest.digest(bytes);
                StringBuilder hex = new StringBuilder(hashBytes.length * 2);
                for (byte b : hashBytes) {
                    hex.append(String.format("%02x", b));
                }
                hashToFiles.computeIfAbsent(hex.toString(), k -> new ArrayList<>()).add(relPath);
            }
        }

        List<String> duplicateGroups = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : hashToFiles.entrySet()) {
            if (entry.getValue().size() > 1) {
                duplicateGroups.add(entry.getKey().substring(0, 12) + "... -> " + entry.getValue());
            }
        }

        Assertions.assertTrue(duplicateGroups.isEmpty(),
                "Duplicate placeholder .ogg files detected (identical SHA-256): " + duplicateGroups);
    }

    @Test
    public void testAllBossSoundsRegisteredAndValidOggFilesOnDisk() throws IOException {
        List<String> expectedBossSoundKeys = List.of(
                "boss.uchiha.ambient",
                "boss.uchiha.hurt",
                "boss.uchiha.death",
                "boss.uchiha.challenge",
                "boss.uchiha.susanoo",
                "boss.sage.ambient",
                "boss.sage.hurt",
                "boss.sage.death",
                "boss.sage.roar",
                "boss.akatsuki.ambient",
                "boss.akatsuki.hurt",
                "boss.akatsuki.death",
                "boss.chunin.ambient",
                "boss.chunin.hurt",
                "boss.chunin.death"
        );

        Set<String> registeredPaths = new HashSet<>();
        NarutoSounds.SOUNDS.getEntries().forEach(entry -> registeredPaths.add(entry.getId().getPath()));

        JsonObject soundsJson = JsonParser.parseString(Files.readString(SOUNDS_JSON)).getAsJsonObject();

        for (String key : expectedBossSoundKeys) {
            Assertions.assertTrue(registeredPaths.contains(key),
                    "NarutoSounds must register boss sound event: " + key);
            Assertions.assertTrue(soundsJson.has(key),
                    "sounds.json must define boss sound event: " + key);

            JsonObject entry = soundsJson.getAsJsonObject(key);
            Assertions.assertTrue(entry.has("subtitle"),
                    "Boss sound must define a subtitle for: " + key);

            var soundArray = entry.getAsJsonArray("sounds");
            Assertions.assertFalse(soundArray.isEmpty(), "Boss sound entry must list at least one .ogg: " + key);
            for (var el : soundArray) {
                String soundRef = el.isJsonPrimitive() ? el.getAsString() : el.getAsJsonObject().get("name").getAsString();
                Assertions.assertTrue(soundRef.startsWith("shinobi:boss/"),
                        "Boss sound must reference shinobi:boss/* file, got: " + soundRef);
                String relPath = soundRef.substring("shinobi:".length()) + ".ogg";
                Path oggPath = SOUNDS_DIR.resolve(relPath);
                Assertions.assertTrue(Files.isRegularFile(oggPath), "Missing boss .ogg file: " + oggPath);
                byte[] bytes = Files.readAllBytes(oggPath);
                Assertions.assertTrue(bytes.length > 4, "Boss .ogg file must be non-empty: " + oggPath);
                Assertions.assertEquals('O', (char) bytes[0]);
                Assertions.assertEquals('g', (char) bytes[1]);
                Assertions.assertEquals('g', (char) bytes[2]);
                Assertions.assertEquals('S', (char) bytes[3]);
            }
        }
    }
}
