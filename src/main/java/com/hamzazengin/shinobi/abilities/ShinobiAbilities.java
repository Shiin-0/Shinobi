package com.hamzazengin.shinobi.abilities;

import com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraAbility;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.jutsus.AdamantineChainsAbility;
import com.hamzazengin.shinobi.abilities.jutsus.AmaterasuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ArmoredSusanooAbility;
import com.hamzazengin.shinobi.abilities.jutsus.AshPileBurningAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BoneDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.BrackenDanceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakuganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ByakugoSealAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChakraScalpelAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChakraTransferAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ChidoriStreamAbility;
import com.hamzazengin.shinobi.abilities.jutsus.DeepForestEmergenceAbility;
import com.hamzazengin.shinobi.abilities.jutsus.DigitalShrapnelAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EarthDragonBulletAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightGatesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EightTrigrams64PalmsAbility;
import com.hamzazengin.shinobi.abilities.jutsus.EighthGateOfDeathAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FireballJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.FourVioletFlamesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.HakkeKaitenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.HakkeKushoAbility;
import com.hamzazengin.shinobi.abilities.jutsus.HiraishinAbility;
import com.hamzazengin.shinobi.abilities.jutsus.HiraishinLevelTwoAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KawarimiJutsuAbility;
import com.hamzazengin.shinobi.abilities.jutsus.KirinAbility;
import com.hamzazengin.shinobi.abilities.jutsus.MudWallAbility;
import com.hamzazengin.shinobi.abilities.jutsus.MysticalPalmAbility;
import com.hamzazengin.shinobi.abilities.jutsus.PhoenixFlowerAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RasenshurikenAbility;
import com.hamzazengin.shinobi.abilities.jutsus.RinneganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SageModeAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowCloneAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowPossessionAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowSewingAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShadowStrangleAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SharinganAbility;
import com.hamzazengin.shinobi.abilities.jutsus.ShinraTenseiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.StoneSpikesAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SummoningAbility;
import com.hamzazengin.shinobi.abilities.jutsus.SusanooRibcageAbility;
import com.hamzazengin.shinobi.abilities.jutsus.TsukuyomiAbility;
import com.hamzazengin.shinobi.abilities.jutsus.VacuumSpheresAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterBulletAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterDragonAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WaterEncampmentWallAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WindBreakerAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodGolemAbility;
import com.hamzazengin.shinobi.abilities.jutsus.WoodPrisonAbility;
import com.hamzazengin.shinobi.abilities.utility.ChakraChargeAbility;
import com.hamzazengin.shinobi.abilities.utility.LeapAbility;
import com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility;
import com.hamzazengin.shinobi.capabilities.INinjaData;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityActivatePacket;
import com.hamzazengin.shinobi.network.c2s.ServerAbilityChannelPacket;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central NeoForge {@link DeferredRegister} for all 52 Shinobi abilities,
 * O(1) ID lookup cache, client-to-server ability packet bridge, and player dōjutsu cycling.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public class ShinobiAbilities {

    public static final DeferredRegister<Ability> ABILITY =
            DeferredRegister.create(ShinobiRegistries.ABILITY_KEY, ShinobiMod.MOD_ID);

    // --- Utility Abilities (3) ---
    public static final DeferredHolder<Ability, LeapAbility> LEAP =
            ABILITY.register("leap", LeapAbility::new);
    public static final DeferredHolder<Ability, WaterWalkAbility> WATER_WALK =
            ABILITY.register("water_walk", WaterWalkAbility::new);
    public static final DeferredHolder<Ability, ChakraChargeAbility> CHAKRA_CHARGE =
            ABILITY.register("chakra_charge", ChakraChargeAbility::new);

    // --- Core Ninjutsu / Taijutsu (5) ---
    public static final DeferredHolder<Ability, FireballJutsuAbility> FIREBALL =
            ABILITY.register("fireball", FireballJutsuAbility::new);
    public static final DeferredHolder<Ability, KawarimiJutsuAbility> KAWARIMI =
            ABILITY.register("kawarimi", KawarimiJutsuAbility::new);
    public static final DeferredHolder<Ability, RasenganAbility> RASENGAN =
            ABILITY.register("rasengan", RasenganAbility::new);
    public static final DeferredHolder<Ability, ChidoriAbility> CHIDORI =
            ABILITY.register("chidori", ChidoriAbility::new);
    public static final DeferredHolder<Ability, ShadowCloneAbility> SHADOW_CLONE =
            ABILITY.register("shadow_clone", ShadowCloneAbility::new);

    // --- Elemental Jutsus (11) ---
    public static final DeferredHolder<Ability, WaterBulletAbility> WATER_BULLET =
            ABILITY.register("water_bullet", WaterBulletAbility::new);
    public static final DeferredHolder<Ability, WindBreakerAbility> WIND_BREAKER =
            ABILITY.register("wind_breaker", WindBreakerAbility::new);
    public static final DeferredHolder<Ability, MudWallAbility> MUD_WALL =
            ABILITY.register("mud_wall", MudWallAbility::new);
    public static final DeferredHolder<Ability, EarthDragonBulletAbility> EARTH_DRAGON_BULLET =
            ABILITY.register("earth_dragon_bullet", EarthDragonBulletAbility::new);
    public static final DeferredHolder<Ability, VacuumSpheresAbility> VACUUM_SPHERES =
            ABILITY.register("vacuum_spheres", VacuumSpheresAbility::new);
    public static final DeferredHolder<Ability, StoneSpikesAbility> STONE_SPIKES =
            ABILITY.register("stone_spikes", StoneSpikesAbility::new);
    public static final DeferredHolder<Ability, WaterDragonAbility> WATER_DRAGON =
            ABILITY.register("water_dragon", WaterDragonAbility::new);
    public static final DeferredHolder<Ability, PhoenixFlowerAbility> PHOENIX_FLOWER =
            ABILITY.register("phoenix_flower", PhoenixFlowerAbility::new);
    public static final DeferredHolder<Ability, ChidoriStreamAbility> CHIDORI_STREAM =
            ABILITY.register("chidori_stream", ChidoriStreamAbility::new);
    public static final DeferredHolder<Ability, AshPileBurningAbility> ASH_PILE_BURNING =
            ABILITY.register("ash_pile_burning", AshPileBurningAbility::new);
    public static final DeferredHolder<Ability, WaterEncampmentWallAbility> WATER_ENCAMPMENT_WALL =
            ABILITY.register("water_encampment_wall", WaterEncampmentWallAbility::new);

    // --- Medical Ninjutsu (2) ---
    public static final DeferredHolder<Ability, MysticalPalmAbility> MYSTICAL_PALM =
            ABILITY.register("mystical_palm", MysticalPalmAbility::new);
    public static final DeferredHolder<Ability, ChakraScalpelAbility> CHAKRA_SCALPEL =
            ABILITY.register("chakra_scalpel", ChakraScalpelAbility::new);

    // --- Dōjutsu (2) ---
    public static final DeferredHolder<Ability, SharinganAbility> SHARINGAN =
            ABILITY.register("sharingan", SharinganAbility::new);
    public static final DeferredHolder<Ability, ByakuganAbility> BYAKUGAN =
            ABILITY.register("byakugan", ByakuganAbility::new);

    // --- Advanced / Forbidden Jutsus (15) ---
    public static final DeferredHolder<Ability, AmaterasuAbility> AMATERASU =
            ABILITY.register("amaterasu", AmaterasuAbility::new);
    public static final DeferredHolder<Ability, SusanooRibcageAbility> SUSANOO_RIBCAGE =
            ABILITY.register("susanoo_ribcage", SusanooRibcageAbility::new);
    public static final DeferredHolder<Ability, EightGatesAbility> EIGHT_GATES =
            ABILITY.register("eight_gates", EightGatesAbility::new);
    public static final DeferredHolder<Ability, EighthGateOfDeathAbility> EIGHT_GATES_DEATH =
            ABILITY.register("eight_gates_death", EighthGateOfDeathAbility::new);
    public static final DeferredHolder<Ability, KirinAbility> KIRIN =
            ABILITY.register("kirin", KirinAbility::new);
    public static final DeferredHolder<Ability, WoodPrisonAbility> WOOD_PRISON =
            ABILITY.register("wood_prison", WoodPrisonAbility::new);
    public static final DeferredHolder<Ability, BoneDanceAbility> BONE_DANCE =
            ABILITY.register("bone_dance", BoneDanceAbility::new);
    public static final DeferredHolder<Ability, ShadowPossessionAbility> SHADOW_POSSESSION =
            ABILITY.register("shadow_possession", ShadowPossessionAbility::new);
    public static final DeferredHolder<Ability, RasenshurikenAbility> RASENSHURIKEN =
            ABILITY.register("rasenshuriken", RasenshurikenAbility::new);
    public static final DeferredHolder<Ability, TsukuyomiAbility> TSUKUYOMI =
            ABILITY.register("tsukuyomi", TsukuyomiAbility::new);
    public static final DeferredHolder<Ability, HakkeKushoAbility> HAKKE_KUSHO =
            ABILITY.register("hakke_kusho", HakkeKushoAbility::new);
    public static final DeferredHolder<Ability, AdamantineChainsAbility> ADAMANTINE_CHAINS =
            ABILITY.register("adamantine_chains", AdamantineChainsAbility::new);
    public static final DeferredHolder<Ability, SummoningAbility> SUMMONING =
            ABILITY.register("summoning", SummoningAbility::new);
    public static final DeferredHolder<Ability, HiraishinAbility> HIRAISHIN =
            ABILITY.register("hiraishin", HiraishinAbility::new);
    public static final DeferredHolder<Ability, SageModeAbility> SAGE_MODE =
            ABILITY.register("sage_mode", SageModeAbility::new);

    // --- Clan / ANBU / Kage Jutsus (15) ---
    public static final DeferredHolder<Ability, HakkeKaitenAbility> HAKKE_KAITEN =
            ABILITY.register("hakke_kaiten", HakkeKaitenAbility::new);
    public static final DeferredHolder<Ability, EightTrigrams64PalmsAbility> EIGHT_TRIGRAMS_64_PALMS =
            ABILITY.register("eight_trigrams_64_palms", EightTrigrams64PalmsAbility::new);
    public static final DeferredHolder<Ability, ShadowStrangleAbility> SHADOW_STRANGLE =
            ABILITY.register("shadow_strangle", ShadowStrangleAbility::new);
    public static final DeferredHolder<Ability, ShadowSewingAbility> SHADOW_SEWING =
            ABILITY.register("shadow_sewing", ShadowSewingAbility::new);
    public static final DeferredHolder<Ability, DeepForestEmergenceAbility> DEEP_FOREST_EMERGENCE =
            ABILITY.register("deep_forest_emergence", DeepForestEmergenceAbility::new);
    public static final DeferredHolder<Ability, WoodGolemAbility> WOOD_GOLEM =
            ABILITY.register("wood_golem", WoodGolemAbility::new);
    public static final DeferredHolder<Ability, ChakraTransferAbility> CHAKRA_TRANSFER =
            ABILITY.register("chakra_transfer", ChakraTransferAbility::new);
    public static final DeferredHolder<Ability, FourVioletFlamesAbility> FOUR_VIOLET_FLAMES =
            ABILITY.register("four_violet_flames", FourVioletFlamesAbility::new);
    public static final DeferredHolder<Ability, DigitalShrapnelAbility> DIGITAL_SHRAPNEL =
            ABILITY.register("digital_shrapnel", DigitalShrapnelAbility::new);
    public static final DeferredHolder<Ability, BrackenDanceAbility> BRACKEN_DANCE =
            ABILITY.register("bracken_dance", BrackenDanceAbility::new);
    public static final DeferredHolder<Ability, HiraishinLevelTwoAbility> HIRAISHIN_LEVEL_TWO =
            ABILITY.register("hiraishin_level_two", HiraishinLevelTwoAbility::new);
    public static final DeferredHolder<Ability, ByakugoSealAbility> BYAKUGO_SEAL =
            ABILITY.register("byakugo_seal", ByakugoSealAbility::new);
    public static final DeferredHolder<Ability, ArmoredSusanooAbility> ARMORED_SUSANOO =
            ABILITY.register("armored_susanoo", ArmoredSusanooAbility::new);
    public static final DeferredHolder<Ability, ShinraTenseiAbility> SHINRA_TENSEI =
            ABILITY.register("shinra_tensei", ShinraTenseiAbility::new);
    public static final DeferredHolder<Ability, ShinraAbility> SHINRA =
            ABILITY.register("shinra", ShinraAbility::new);
    public static final DeferredHolder<Ability, BanshoTeninAbility> BANSHO_TENIN =
            ABILITY.register("bansho_tenin", BanshoTeninAbility::new);
    public static final DeferredHolder<Ability, ChibakuTenseiAbility> CHIBAKU_TENSEI =
            ABILITY.register("chibaku_tensei", ChibakuTenseiAbility::new);
    public static final DeferredHolder<Ability, RinneganAbility> RINNEGAN =
            ABILITY.register("rinnegan", RinneganAbility::new);

    private static volatile Map<Identifier, Ability> ABILITIES_BY_ID = Map.of();

    public static void register(IEventBus eventBus) {
        ABILITY.register(eventBus);
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(ShinobiAbilities::cacheAbilitiesById);
    }

    public static Collection<Identifier> getAllAbilityIds() {
        java.util.Set<Identifier> registryKeys = ShinobiRegistries.ABILITY.keySet();
        if (!registryKeys.isEmpty()) {
            return registryKeys;
        }
        List<Identifier> ids = new ArrayList<>();
        for (var entry : ABILITY.getEntries()) {
            ids.add(entry.getId());
        }
        return ids;
    }

    public static void cacheAbilitiesById() {
        Map<Identifier, Ability> map = new HashMap<>();
        for (var entry : ShinobiRegistries.ABILITY.entrySet()) {
            Identifier id = entry.getKey().identifier();
            Ability ability = entry.getValue();
            if (ability != null) {
                if (ability.getRegistryName() == null) {
                    ability.setRegistryName(id);
                }
                map.put(id, ability);
            }
        }
        for (var entry : ABILITY.getEntries()) {
            if (entry.isBound()) {
                Identifier id = entry.getId();
                Ability ability = entry.get();
                ability.setRegistryName(id);
                map.putIfAbsent(id, ability);
            }
        }
        ABILITIES_BY_ID = Collections.unmodifiableMap(map);
    }

    @Nullable
    public static Ability getAbility(@Nullable Identifier id) {
        if (id == null) {
            return null;
        }
        Map<Identifier, Ability> cache = ABILITIES_BY_ID;
        if (!cache.isEmpty()) {
            Ability cached = cache.get(id);
            if (cached != null) {
                return cached;
            }
        }
        Ability registryAbility = ShinobiRegistries.ABILITY.getValue(id);
        if (registryAbility != null) {
            if (registryAbility.getRegistryName() == null) {
                registryAbility.setRegistryName(id);
            }
            return registryAbility;
        }
        for (var entry : ABILITY.getEntries()) {
            if (id.equals(entry.getId()) && entry.isBound()) {
                Ability ability = entry.get();
                ability.setRegistryName(id);
                return ability;
            }
        }
        return null;
    }

    public static void triggerAbility(@Nullable Identifier ability) {
        if (ability != null && net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.hamzazengin.shinobi.client.ClientPacketHelper.sendToServer(new ServerAbilityActivatePacket(ability));
        }
    }

    public static void handleCharging(@Nullable Identifier ability,
                                      @Nullable ServerAbilityChannelPacket.ChannelStatus channelStatus) {
        if (ability != null && channelStatus != null
                && net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.hamzazengin.shinobi.client.ClientPacketHelper.sendToServer(new ServerAbilityChannelPacket(ability, channelStatus));
        }
    }

    // --- Dōjutsu Resolution & Cycling ---

    public static List<Identifier> getUnlockedDojutsusForPlayer(@Nullable INinjaData ninjaData) {
        Collection<Ability> candidates = ABILITIES_BY_ID.isEmpty()
                ? collectBoundAbilities()
                : ABILITIES_BY_ID.values();
        return getUnlockedDojutsusForPlayer(candidates, ninjaData);
    }

    public static List<Identifier> getUnlockedDojutsusForPlayer(@Nullable Collection<? extends Ability> candidates,
                                                                @Nullable INinjaData ninjaData) {
        if (candidates == null || ninjaData == null) {
            return List.of();
        }
        Identifier clanId = ninjaData.getClan();
        String playerClanPath = clanId != null ? clanId.getPath() : null;

        List<Ability> unlocked = new ArrayList<>();
        for (Ability candidate : candidates) {
            if (candidate == null || !candidate.isDojutsu()) {
                continue;
            }
            Identifier id = candidate.getRegistryName();
            if (id == null) {
                continue;
            }
            if (ninjaData.isAbilityUnlocked(candidate)) {
                unlocked.add(candidate);
            }
        }

        unlocked.sort(Comparator
                .comparingInt((Ability a) -> isClanBloodlineMatch(a, playerClanPath) ? 0 : 1)
                .thenComparingInt(a -> dojutsuPriorityRank(a.getRegistryName()))
                .thenComparing(a -> a.getRegistryName().toString()));

        List<Identifier> result = new ArrayList<>(unlocked.size());
        for (Ability a : unlocked) {
            result.add(a.getRegistryName());
        }
        return result;
    }

    @Nullable
    public static Identifier resolveDojutsuForPlayer(@Nullable INinjaData ninjaData) {
        Collection<Ability> candidates = ABILITIES_BY_ID.isEmpty()
                ? collectBoundAbilities()
                : ABILITIES_BY_ID.values();
        return resolveDojutsuForPlayer(candidates, ninjaData);
    }

    @Nullable
    public static Identifier resolveDojutsuForPlayer(@Nullable Collection<? extends Ability> candidates,
                                                     @Nullable INinjaData ninjaData) {
        List<Identifier> unlocked = getUnlockedDojutsusForPlayer(candidates, ninjaData);
        if (unlocked.isEmpty()) {
            return null;
        }
        var toggleData = ninjaData.getToggleAbilityData();
        if (toggleData != null) {
            for (Identifier id : unlocked) {
                if (toggleData.hasToggleAbility(id)) {
                    return id;
                }
            }
        }
        return unlocked.getFirst();
    }

    @Nullable
    public static Identifier resolveNextDojutsuForCycle(@Nullable INinjaData ninjaData) {
        Collection<Ability> candidates = ABILITIES_BY_ID.isEmpty()
                ? collectBoundAbilities()
                : ABILITIES_BY_ID.values();
        return resolveNextDojutsuForCycle(candidates, ninjaData);
    }

    @Nullable
    public static Identifier resolveNextDojutsuForCycle(@Nullable Collection<? extends Ability> candidates,
                                                        @Nullable INinjaData ninjaData) {
        List<Identifier> unlocked = getUnlockedDojutsusForPlayer(candidates, ninjaData);
        if (unlocked.isEmpty()) {
            return null;
        }
        var toggleData = ninjaData.getToggleAbilityData();
        int activeIndex = -1;
        if (toggleData != null) {
            for (int i = 0; i < unlocked.size(); i++) {
                if (toggleData.hasToggleAbility(unlocked.get(i))) {
                    activeIndex = i;
                    break;
                }
            }
        }
        if (activeIndex < 0) {
            return unlocked.getFirst();
        }
        if (activeIndex + 1 < unlocked.size()) {
            return unlocked.get(activeIndex + 1);
        }
        return unlocked.get(activeIndex);
    }

    private static Collection<Ability> collectBoundAbilities() {
        List<Ability> list = new ArrayList<>();
        for (var entry : ABILITY.getEntries()) {
            if (entry.isBound()) {
                Ability ability = entry.get();
                ability.setRegistryName(entry.getId());
                list.add(ability);
            }
        }
        return list;
    }

    private static boolean isClanBloodlineMatch(Ability ability, @Nullable String playerClanPath) {
        if (playerClanPath == null || playerClanPath.isBlank()) {
            return false;
        }
        String requiredClan = ability.getRequiredClanPath();
        return requiredClan != null && playerClanPath.equals(requiredClan);
    }

    private static int dojutsuPriorityRank(@Nullable Identifier id) {
        if (id == null) {
            return 3;
        }
        return switch (id.getPath()) {
            case "rinnegan" -> 0;
            case "sharingan" -> 1;
            case "byakugan" -> 2;
            default -> 3;
        };
    }
}
