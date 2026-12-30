package com.hamzazengin.shinobi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiAbility;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression audit tests for Shinobi v1.5 comprehensive fixes:
 * - Complete removal of PathEchoEntity / PathEchoRenderer / path_echo.png
 * - Zero standalone "Chibaku" (must be "Chibaku Tensei") across all 8 lang files
 * - Localized ability names in JutsuCommandHandlers
 * - Post-Rinnegan prerequisite ladder: rinnegan -> (shinra, bansho_tenin) -> shinra_tensei -> chibaku_tensei
 */
class V15ComprehensiveAuditTest {

    private static final List<String> ALL_LOCALES = List.of(
            "en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru"
    );
    private static final Pattern STANDALONE_CHIBAKU = Pattern.compile("Chibaku(?!\\s+Tensei)");

    @Test
    void pathEchoFilesAreCompletelyRemoved() {
        assertFalse(Files.exists(Path.of("src/main/java/com/hamzazengin/shinobi/entity/mob/PathEchoEntity.java")));
        assertFalse(Files.exists(Path.of("src/main/java/com/hamzazengin/shinobi/client/renderer/entity/PathEchoRenderer.java")));
        assertFalse(Files.exists(Path.of("src/main/resources/assets/shinobi/textures/entity/path_echo.png")));
    }

    @Test
    void allLocalesUseChibakuTenseiAndDropPathEchoKey() throws IOException {
        for (String loc : ALL_LOCALES) {
            String raw = Files.readString(Path.of("src/main/resources/assets/shinobi/lang/" + loc + ".json"), StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            assertFalse(obj.has("entity.shinobi.path_echo"), loc + ".json must not retain entity.shinobi.path_echo");
            for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    String val = entry.getValue().getAsString();
                    assertFalse(STANDALONE_CHIBAKU.matcher(val).find(),
                            loc + ".json key '" + entry.getKey() + "' contains standalone 'Chibaku': " + val);
                }
            }
        }
    }

    @Test
    void jutsuCommandHandlersUseLocalizedAbilityName() throws IOException {
        String src = Files.readString(Path.of("src/main/java/com/hamzazengin/shinobi/commands/JutsuCommandHandlers.java"), StandardCharsets.UTF_8);
        assertTrue(src.contains("Component.translatable(ability.getTranslationKey())"),
                "JutsuCommandHandlers must format ability names using Component.translatable(ability.getTranslationKey())");
    }

    @Test
    void postRinneganPrerequisiteLadderIsEnforced() {
        Identifier rinnegan = Identifier.fromNamespaceAndPath("shinobi", "rinnegan");
        Identifier shinra = ShinraAbility.SHINRA_ID;
        Identifier bansho = BanshoTeninAbility.BANSHO_TENIN_ID;
        Identifier shinraTensei = Identifier.fromNamespaceAndPath("shinobi", "shinra_tensei");

        assertEquals(List.of(rinnegan), new ShinraAbility().getPrerequisites());
        assertEquals(List.of(rinnegan), new BanshoTeninAbility().getPrerequisites());
        assertEquals(List.of(shinra, bansho), new ShinraTenseiAbility().getPrerequisites());
        assertEquals(List.of(shinraTensei), new ChibakuTenseiAbility().getPrerequisites());
    }
}
