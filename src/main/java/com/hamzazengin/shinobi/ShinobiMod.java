package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.block.ShinobiBlockEntities;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.capabilities.HiraishinMarkerTracker;
import com.hamzazengin.shinobi.capabilities.MissionDataManager;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.clans.ShinobiClans;
import com.hamzazengin.shinobi.commands.ShinobiCommands;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.entity.ShinobiDataSerialisers;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.events.JutsuLightManager;
import com.hamzazengin.shinobi.events.PlayerEvents;
import com.hamzazengin.shinobi.gamerules.ShinobiGameRules;
import com.hamzazengin.shinobi.item.ShinobiDataComponents;
import com.hamzazengin.shinobi.item.ShinobiItems;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import com.hamzazengin.shinobi.util.TemporaryLightManager;
import com.hamzazengin.shinobi.worldgen.ShinobiStructures;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;

/**
 * Main NeoForge entrypoint for Shinobi.
 * Wires all registries, configuration, network payloads, game tests,
 * and server lifecycle cleanup.
 */
@Mod(ShinobiMod.MOD_ID)
public class ShinobiMod {

    public static final String MOD_ID = "shinobi";
    public static final Logger LOGGER = LogManager.getLogger("ShinobiMod");

    public ShinobiMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SYNCED, ShinobiConfig.SERVER_CONFIG);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ShinobiConfig.CLIENT_CONFIG);

        modEventBus.addListener(PacketHandler::registerPayloads);
        modEventBus.addListener(ShinobiRegistries::init);
        modEventBus.addListener(ShinobiConfig::onLoad);
        modEventBus.addListener(ShinobiConfig::onReload);
        modEventBus.addListener(ShinobiConfig::onUnload);
        modEventBus.addListener(ShinobiEntities::entityAttributes);
        modEventBus.addListener(ShinobiEntities::registerSpawnPlacements);
        modEventBus.addListener(ShinobiItems::addCreativeTabContents);
        modEventBus.addListener(ShinobiMod::onCommonSetup);

        ShinobiRegistries.register(modEventBus);
        ShinobiDataSerialisers.register(modEventBus);
        ShinobiSounds.register(modEventBus);
        ShinobiDataComponents.register(modEventBus);
        ShinobiEntities.register(modEventBus);
        ShinobiAbilities.register(modEventBus);
        ShinobiClans.register(modEventBus);
        ShinobiBlocks.register(modEventBus);
        ShinobiBlockEntities.register(modEventBus);
        ShinobiItems.register(modEventBus);
        ShinobiGameRules.register(modEventBus);
        ShinobiStructures.register(modEventBus);
        NinjaCapabilityHandler.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(ShinobiCommands::register);
        NeoForge.EVENT_BUS.addListener(MissionDataManager::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(MissionDataManager::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(com.hamzazengin.shinobi.village.VillagerTradeDataManager::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(com.hamzazengin.shinobi.village.SenseiTradeDataManager::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(com.hamzazengin.shinobi.bingo.BingoTargetDataManager::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(ShinobiMod::onServerStarting);
        NeoForge.EVENT_BUS.addListener(ShinobiMod::onServerStopping);
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ShinobiMod::registerDispenserBehaviors);
    }

    public static void registerDispenserBehaviors() {
        DispenserBlock.registerProjectileBehavior(ShinobiItems.KUNAI.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.EXPLOSIVE_KUNAI.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.HIRAISHIN_KUNAI.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.SHURIKEN.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.FUMA_SHURIKEN.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.SENBON.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.SMOKE_BOMB.get());
        DispenserBlock.registerProjectileBehavior(ShinobiItems.FLASH_BOMB.get());
    }

    public static void onServerStarting(@Nullable ServerStartingEvent event) {
        HiraishinMarkerTracker.clearAll();
        ServerSecurityValidator.resetRateLimits();
        PlayerEvents.clearAllPlayerCaches();
        TemporaryLightManager.clearAll();
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearAll();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllState();
        com.hamzazengin.shinobi.bingo.BingoHuntManager.ensureDefenseHooksRegistered();
        com.hamzazengin.shinobi.endgame.ValleyArenaManager.registerSummonHandler(
                com.hamzazengin.shinobi.entity.mob.AkatsukiLeaderBossEntity::summonFromAltar);
    }

    public static void onServerStopping(@Nullable ServerStoppingEvent event) {
        MinecraftServer server = event != null ? event.getServer() : null;
        HiraishinMarkerTracker.clearAll();
        ServerSecurityValidator.resetRateLimits();
        PlayerEvents.clearAllPlayerCaches();
        TemporaryLightManager.clearAll(server);
        com.hamzazengin.shinobi.entity.ShadowCloneTracker.clearAll();
        com.hamzazengin.shinobi.abilities.utility.WaterWalkAbility.clearAllState();
        com.hamzazengin.shinobi.events.PvpDuelManager.onServerStopping(server);
        com.hamzazengin.shinobi.events.ElementalComboRewards.clearAll();
        com.hamzazengin.shinobi.village.VillageReputationService.clearAll();
        com.hamzazengin.shinobi.village.VillagePopulationManager.clearAll();
        com.hamzazengin.shinobi.village.VillageSenseiAnchorHelper.clearAll();
        com.hamzazengin.shinobi.village.VillageDefenseManager.onServerStopping(server);
        com.hamzazengin.shinobi.bingo.BingoHuntManager.onServerStopping(server);
        com.hamzazengin.shinobi.abilities.jutsus.BanshoTeninAbility.clearActivePulls();
        com.hamzazengin.shinobi.abilities.jutsus.ChibakuTenseiAbility.clearActiveCasts();
        com.hamzazengin.shinobi.endgame.ValleyArenaManager.onServerStopping(server);
        com.hamzazengin.shinobi.entity.SummonSynergyHelper.clearAll();
        com.hamzazengin.shinobi.worldgen.AnchoredJigsawStructure.clearSkyBridgeCache();
        com.hamzazengin.shinobi.worldgen.StructureFoundationBuilder.clearCache();
        if (event != null) {
            JutsuLightManager.onServerStopping(event);
        }
    }
}
