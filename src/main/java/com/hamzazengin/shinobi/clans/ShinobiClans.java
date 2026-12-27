package com.hamzazengin.shinobi.clans;

import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.hamzazengin.shinobi.ShinobiMod.MOD_ID;

public class ShinobiClans {

    public static final DeferredRegister<Clan> CLANS = DeferredRegister.create(ShinobiRegistries.CLANS_KEY, MOD_ID);
    public static final Map<Identifier, Clan> CLAN_MAP = new ConcurrentHashMap<>();
    private static volatile boolean clansCached = false;

    public static final DeferredHolder<Clan, Clan> SHINOBI = registerClan("shinobi",
            () -> new Clan(Component.translatable("clan.shinobi.shinobi"), Component.translatable("clan.shinobi.shinobi.desc")));

    public static final DeferredHolder<Clan, Clan> UCHIHA = registerClan("uchiha",
            () -> new Clan(Component.translatable("clan.shinobi.uchiha"), Component.translatable("clan.shinobi.uchiha.desc")));

    public static final DeferredHolder<Clan, Clan> HYUGA = registerClan("hyuga",
            () -> new Clan(Component.translatable("clan.shinobi.hyuga"), Component.translatable("clan.shinobi.hyuga.desc")));

    public static final DeferredHolder<Clan, Clan> UZUMAKI = registerClan("uzumaki",
            () -> new Clan(Component.translatable("clan.shinobi.uzumaki"), Component.translatable("clan.shinobi.uzumaki.desc")));

    public static final DeferredHolder<Clan, Clan> NARA = registerClan("nara",
            () -> new Clan(Component.translatable("clan.shinobi.nara"), Component.translatable("clan.shinobi.nara.desc")));

    public static final DeferredHolder<Clan, Clan> SENJU = registerClan("senju",
            () -> new Clan(Component.translatable("clan.shinobi.senju"), Component.translatable("clan.shinobi.senju.desc")));

    public static final DeferredHolder<Clan, Clan> KAGUYA = registerClan("kaguya",
            () -> new Clan(Component.translatable("clan.shinobi.kaguya"), Component.translatable("clan.shinobi.kaguya.desc")));

    private static <T extends Clan> DeferredHolder<Clan, T> registerClan(String name, java.util.function.Supplier<T> clanSupplier) {
        return CLANS.register(name, clanSupplier);
    }

    public static void register(IEventBus eventBus) {
        CLANS.register(eventBus);
    }

    public static java.util.Collection<Identifier> getAllClanIds() {
        java.util.Set<Identifier> registryKeys = ShinobiRegistries.CLANS.keySet();
        if (!registryKeys.isEmpty()) {
            return registryKeys;
        }
        java.util.List<Identifier> ids = new java.util.ArrayList<>();
        for (DeferredHolder<Clan, ? extends Clan> entry : CLANS.getEntries()) {
            ids.add(entry.getId());
        }
        return ids;
    }

    public static Clan getClan(Identifier location) {
        if (location == null) return null;
        Clan registryClan = ShinobiRegistries.CLANS.getValue(location);
        if (registryClan != null) {
            if (registryClan.getRegistryName() == null) {
                registryClan.setRegistryName(location);
            }
            CLAN_MAP.putIfAbsent(location, registryClan);
            return registryClan;
        }
        Clan cached = CLAN_MAP.get(location);
        if (cached != null) {
            return cached;
        }
        if (clansCached) {
            return null;
        }
        var entries = CLANS.getEntries();
        boolean allBound = !entries.isEmpty();
        for (DeferredHolder<Clan, ? extends Clan> entry : entries) {
            if (entry.isBound()) {
                Clan bound = entry.get();
                if (bound != null && bound.getRegistryName() == null) {
                    bound.setRegistryName(entry.getId());
                }
                CLAN_MAP.putIfAbsent(entry.getId(), bound);
            } else {
                allBound = false;
            }
        }
        if (allBound) {
            clansCached = true;
        }
        cached = CLAN_MAP.get(location);
        if (cached != null || clansCached) {
            return cached;
        }
        for (DeferredHolder<Clan, ? extends Clan> entry : entries) {
            if (entry.getId().equals(location) && entry.isBound()) {
                Clan clan = entry.get();
                if (clan != null) {
                    if (clan.getRegistryName() == null) {
                        clan.setRegistryName(location);
                    }
                    CLAN_MAP.putIfAbsent(location, clan);
                }
                return clan;
            }
        }
        return null;
    }
}
