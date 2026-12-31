package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.capabilities.ChakraNatureLogic;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.NinjaDataSerializer;
import com.hamzazengin.shinobi.client.events.ShinobiTooltipHandler;
import com.hamzazengin.shinobi.item.ChakraPaperItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ChakraNatureRandomnessTest {

    @Test
    @DisplayName("Random chakra nature assignment distributes across all 5 core elements")
    void randomNatureCoversAllFiveElements() {
        RandomSource rng = RandomSource.create(42L);
        Map<ChakraElement, Integer> counts = new EnumMap<>(ChakraElement.class);
        int samples = 1000;
        for (int i = 0; i < samples; i++) {
            ChakraElement element = ChakraNatureLogic.assignRandomNature(rng, null);
            counts.merge(element, 1, Integer::sum);
        }

        for (ChakraElement expected : new ChakraElement[]{
                ChakraElement.FIRE, ChakraElement.WIND, ChakraElement.LIGHTNING, ChakraElement.EARTH, ChakraElement.WATER}) {
            int count = counts.getOrDefault(expected, 0);
            assertTrue(count >= 130 && count <= 270,
                    "Expected ~200 rolls for " + expected + " out of 1000, got " + count);
        }
    }

    @Test
    @DisplayName("Uchiha stays FIRE, Senju alternates WATER/EARTH, and existing nature is not re-rolled")
    void clanLineageAndNoReroll() {
        RandomSource rng = RandomSource.create(12345L);
        Identifier uchiha = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "uchiha");
        Identifier senju = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "senju");

        for (int i = 0; i < 20; i++) {
            assertEquals(ChakraElement.FIRE, ChakraNatureLogic.assignRandomNature(rng, uchiha));
        }

        int senjuWater = 0;
        int senjuEarth = 0;
        for (int i = 0; i < 200; i++) {
            ChakraElement e = ChakraNatureLogic.assignRandomNature(rng, senju);
            assertTrue(e == ChakraElement.WATER || e == ChakraElement.EARTH);
            if (e == ChakraElement.WATER) senjuWater++;
            else senjuEarth++;
        }
        assertTrue(senjuWater > 50 && senjuEarth > 50);

        NinjaData data = new NinjaData(true);
        assertTrue(ChakraPaperItem.discoverNature(data, rng));
        String firstNature = data.getChakraNature();
        assertFalse(ChakraPaperItem.discoverNature(data, rng));
        assertEquals(firstNature, data.getChakraNature());
    }

    @Test
    @DisplayName("onboardingHintShown round-trips NBT and legacy progressed saves suppress the hint")
    void onboardingHintSerializationAndLegacyCompat() {
        NinjaData fresh = new NinjaData(true);
        CompoundTag freshTag = new CompoundTag();
        NinjaDataSerializer.serializeNBT(fresh, freshTag);
        NinjaData loadedFresh = new NinjaData(true);
        NinjaDataSerializer.deserializeNBT(loadedFresh, freshTag);
        assertFalse(loadedFresh.isOnboardingHintShown());

        loadedFresh.setOnboardingHintShown(true);
        CompoundTag shownTag = new CompoundTag();
        NinjaDataSerializer.serializeNBT(loadedFresh, shownTag);
        NinjaData reloadedShown = new NinjaData(true);
        NinjaDataSerializer.deserializeNBT(reloadedShown, shownTag);
        assertTrue(reloadedShown.isOnboardingHintShown());

        // Legacy save with GENIN rank and no onboardingHintShown key must suppress the hint
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("rank", "GENIN");
        NinjaData legacyLoaded = new NinjaData(true);
        NinjaDataSerializer.deserializeNBT(legacyLoaded, legacyTag);
        assertTrue(legacyLoaded.isOnboardingHintShown());
    }

    @Test
    @DisplayName("Shift tooltip folding leaves <=2 description lines intact and folds 3+ lines")
    void tooltipFoldingEdgeCases() {
        Component hint = Component.literal("Hold [Shift]");

        List<Component> shortTip = new ArrayList<>(List.of(
                Component.literal("Title"),
                Component.literal("Line 1"),
                Component.literal("Line 2")
        ));
        ShinobiTooltipHandler.foldTooltipLines(shortTip, false, hint);
        assertEquals(3, shortTip.size());
        assertFalse(shortTip.contains(hint));

        List<Component> longTipCollapsed = new ArrayList<>(List.of(
                Component.literal("Title"),
                Component.literal("Line 1"),
                Component.literal("Line 2"),
                Component.literal("Line 3"),
                Component.literal("Line 4")
        ));
        ShinobiTooltipHandler.foldTooltipLines(longTipCollapsed, false, hint);
        assertEquals(4, longTipCollapsed.size());
        assertSame(hint, longTipCollapsed.get(3));

        List<Component> longTipExpanded = new ArrayList<>(List.of(
                Component.literal("Title"),
                Component.literal("Line 1"),
                Component.literal("Line 2"),
                Component.literal("Line 3")
        ));
        ShinobiTooltipHandler.foldTooltipLines(longTipExpanded, true, hint);
        assertEquals(4, longTipExpanded.size());
        assertFalse(longTipExpanded.contains(hint));
    }
}
