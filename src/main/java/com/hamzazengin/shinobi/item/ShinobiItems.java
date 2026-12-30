package com.hamzazengin.shinobi.item;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.block.ShinobiBlocks;
import com.hamzazengin.shinobi.entity.ShinobiEntities;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorItem;
import com.hamzazengin.shinobi.item.armor.ShinobiArmorMaterial;
import com.hamzazengin.shinobi.item.weapons.AnbuTantoItem;
import com.hamzazengin.shinobi.item.weapons.BoneSwordItem;
import com.hamzazengin.shinobi.item.weapons.ExplosiveKunaiItem;
import com.hamzazengin.shinobi.item.weapons.FlashBombItem;
import com.hamzazengin.shinobi.item.weapons.FumaShurikenItem;
import com.hamzazengin.shinobi.item.weapons.GunbaiUchiwaItem;
import com.hamzazengin.shinobi.item.weapons.HiraishinKunaiItem;
import com.hamzazengin.shinobi.item.weapons.KubikiribochoItem;
import com.hamzazengin.shinobi.item.weapons.KunaiItem;
import com.hamzazengin.shinobi.item.weapons.KusanagiSwordItem;
import com.hamzazengin.shinobi.item.weapons.SamehadaItem;
import com.hamzazengin.shinobi.item.weapons.SenbonItem;
import com.hamzazengin.shinobi.item.weapons.ShurikenItem;
import com.hamzazengin.shinobi.item.weapons.SmokeBombItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoItem;
import com.hamzazengin.shinobi.item.weapons.TwinTantoOffhandItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Central NeoForge registry for all retained Shinobi weapons, consumables, scrolls,
 * spawn eggs, shinobi armor sets, 24 village headbands, and 4 custom creative mode tabs.
 */
public class ShinobiItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinobiMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ShinobiMod.MOD_ID);

    // --- Weapons, Tools, Consumables & Materials (19) ---
    public static final DeferredItem<Item> KUNAI = ITEMS.registerItem("kunai", KunaiItem::new);
    public static final DeferredItem<Item> SENBON = ITEMS.registerItem("senbon", SenbonItem::new);
    public static final DeferredItem<Item> EXPLOSIVE_KUNAI = ITEMS.registerItem(
            "explosive_kunai", props -> new ExplosiveKunaiItem(props.stacksTo(16)));
    public static final DeferredItem<Item> HIRAISHIN_KUNAI = ITEMS.registerItem(
            "hiraishin_kunai", props -> new HiraishinKunaiItem(props.stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> SHURIKEN = ITEMS.registerItem("shuriken", ShurikenItem::new);
    public static final DeferredItem<Item> FUMA_SHURIKEN = ITEMS.registerItem("fuma_shuriken", FumaShurikenItem::new);
    public static final DeferredItem<Item> KUSANAGI_SWORD = ITEMS.registerItem("kusanagi_sword", KusanagiSwordItem::new);
    public static final DeferredItem<Item> SAMEHADA = ITEMS.registerItem("samehada", SamehadaItem::new);
    public static final DeferredItem<Item> KUBIKIRIBOCHO = ITEMS.registerItem("kubikiribocho", KubikiribochoItem::new);
    public static final DeferredItem<Item> BONE_SWORD = ITEMS.registerItem("bone_sword", BoneSwordItem::new);
    public static final DeferredItem<Item> ANBU_TANTO = ITEMS.registerItem("anbu_tanto", AnbuTantoItem::new);
    public static final DeferredItem<Item> TWIN_TANTO = ITEMS.registerItem("twin_tanto", TwinTantoItem::new);
    public static final DeferredItem<Item> TWIN_TANTO_OFFHAND = ITEMS.registerItem("twin_tanto_offhand", TwinTantoOffhandItem::new);
    public static final DeferredItem<Item> GUNBAI_UCHIWA = ITEMS.registerItem("gunbai_uchiwa", GunbaiUchiwaItem::new);
    public static final DeferredItem<Item> CHAKRA_RECEIVER_ROD = ITEMS.registerItem(
            "chakra_receiver_rod", com.hamzazengin.shinobi.item.weapons.ChakraReceiverRodItem::new);
    public static final DeferredItem<Item> SMOKE_BOMB = ITEMS.registerItem(
            "smoke_bomb", props -> new SmokeBombItem(props.stacksTo(16)));
    public static final DeferredItem<Item> FLASH_BOMB = ITEMS.registerItem(
            "flash_bomb", props -> new FlashBombItem(props.stacksTo(16)));
    public static final DeferredItem<Item> MILITARY_RATIONS_PILL = ITEMS.registerItem(
            "military_rations_pill", props -> new MilitaryRationsPillItem(props.stacksTo(16)));
    public static final DeferredItem<Item> MEDICAL_POUCH = ITEMS.registerItem("medical_pouch", MedicalPouchItem::new);
    public static final DeferredItem<Item> ICHIRAKU_RAMEN = ITEMS.registerItem("ichiraku_ramen", IchirakuRamenItem::new);
    public static final DeferredItem<Item> CHAKRA_METAL = ITEMS.registerSimpleItem(
            "chakra_metal", props -> props.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RAW_CHAKRA_METAL = ITEMS.registerSimpleItem(
            "raw_chakra_metal", props -> props.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CHAKRA_RELIC_CORE = ITEMS.registerItem(
            "chakra_relic_core",
            props -> new TooltipSimpleItem(
                    props.rarity(Rarity.RARE),
                    "item.shinobi.chakra_relic_core.desc",
                    "item.shinobi.chakra_relic_core.hint"));
    public static final DeferredItem<Item> CRIMSON_SEAL_FRAGMENT = ITEMS.registerItem(
            "crimson_seal_fragment",
            props -> new TooltipSimpleItem(
                    props.stacksTo(16).rarity(Rarity.RARE),
                    "item.shinobi.crimson_seal_fragment.desc",
                    "item.shinobi.crimson_seal_fragment.hint"));
    public static final DeferredItem<Item> CRIMSON_SUMMONING_SEAL = ITEMS.registerItem(
            "crimson_summoning_seal",
            props -> new CrimsonSummoningSealItem(props.stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> VALLEY_SEAL_MAP = ITEMS.registerItem(
            "valley_seal_map",
            props -> new ValleySealMapItem(props.stacksTo(1).rarity(Rarity.RARE)));

    // --- Jutsu Scrolls & Utility Books (16) ---
    public static final DeferredItem<Item> SCROLL_RASENGAN = registerJutsuScroll("scroll_rasengan", "rasengan", Rarity.RARE);
    public static final DeferredItem<Item> SCROLL_CHIDORI = registerJutsuScroll("scroll_chidori", "chidori", Rarity.RARE);
    public static final DeferredItem<Item> SCROLL_SHADOW_CLONE = registerJutsuScroll("scroll_shadow_clone", "shadow_clone", Rarity.RARE);
    public static final DeferredItem<Item> SCROLL_KIRIN = registerJutsuScroll("scroll_kirin", "kirin", Rarity.EPIC);
    public static final DeferredItem<Item> SCROLL_EIGHT_GATES = registerJutsuScroll("scroll_eight_gates", "eight_gates", Rarity.EPIC);
    public static final DeferredItem<Item> SCROLL_RASENSHURIKEN = registerJutsuScroll("scroll_rasenshuriken", "rasenshuriken", Rarity.EPIC);
    public static final DeferredItem<Item> SCROLL_STONE_SPIKES = registerJutsuScroll("scroll_stone_spikes", "stone_spikes", Rarity.RARE);
    public static final DeferredItem<Item> SCROLL_WATER_DRAGON = registerJutsuScroll("scroll_water_dragon", "water_dragon", Rarity.RARE);
    public static final DeferredItem<Item> SCROLL_CHIDORI_STREAM = registerJutsuScroll("scroll_chidori_stream", "chidori_stream", Rarity.RARE);

    public static final DeferredItem<Item> SEALED_AMMO_SCROLL = ITEMS.registerItem(
            "sealed_ammo_scroll", SealedAmmoScrollItem::new);
    public static final DeferredItem<Item> BLANK_JUTSU_SCROLL = ITEMS.registerItem(
            "blank_jutsu_scroll", props -> new BlankJutsuScrollItem(props.stacksTo(4)));
    public static final DeferredItem<Item> CLAN_REBIRTH_SCROLL = ITEMS.registerItem(
            "clan_rebirth_scroll", props -> new ClanRebirthScrollItem(props.rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> SHINOBI_TRACKER_SCROLL = ITEMS.registerItem(
            "shinobi_tracker_scroll", props -> new ShinobiTrackerScrollItem(props.stacksTo(8)));
    public static final DeferredItem<Item> SUMMONING_CONTRACT_SCROLL = ITEMS.registerItem(
            "summoning_contract_scroll", props -> new SummoningContractScrollItem(props.stacksTo(4).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CHAKRA_PAPER = ITEMS.registerItem(
            "chakra_paper", props -> new ChakraPaperItem(props.stacksTo(64)));
    public static final DeferredItem<Item> BINGO_BOOK = ITEMS.registerItem(
            "bingo_book", props -> new BingoBookItem(props.stacksTo(1)));

    // --- Spawn Eggs (17) ---
    public static final DeferredItem<Item> ROGUE_NINJA_SPAWN_EGG = registerSpawnEgg("rogue_ninja_spawn_egg", ShinobiEntities.ROGUE_NINJA);
    public static final DeferredItem<Item> AKATSUKI_NINJA_SPAWN_EGG = registerSpawnEgg("akatsuki_ninja_spawn_egg", ShinobiEntities.AKATSUKI_NINJA);
    public static final DeferredItem<Item> CHUNIN_CHAMPION_SPAWN_EGG = registerSpawnEgg("chunin_champion_spawn_egg", ShinobiEntities.CHUNIN_CHAMPION);
    public static final DeferredItem<Item> SAGE_TRIAL_BOSS_SPAWN_EGG = registerSpawnEgg("sage_trial_boss_spawn_egg", ShinobiEntities.SAGE_TRIAL_BOSS);
    public static final DeferredItem<Item> UCHIHA_BOSS_SPAWN_EGG = registerSpawnEgg("uchiha_boss_spawn_egg", ShinobiEntities.UCHIHA_BOSS);
    public static final DeferredItem<Item> AKATSUKI_LEADER_SPAWN_EGG = registerSpawnEgg("akatsuki_leader_spawn_egg", ShinobiEntities.AKATSUKI_LEADER_BOSS);
    public static final DeferredItem<Item> CHAKRA_WOLF_SPAWN_EGG = registerSpawnEgg("chakra_wolf_spawn_egg", ShinobiEntities.CHAKRA_WOLF);
    public static final DeferredItem<Item> VILLAGE_NINJA_SPAWN_EGG = registerSpawnEgg("village_ninja_spawn_egg", ShinobiEntities.VILLAGE_NINJA);
    public static final DeferredItem<Item> KONOHA_NINJA_SPAWN_EGG = registerSpawnEgg("konoha_ninja_spawn_egg", ShinobiEntities.KONOHA_NINJA);
    public static final DeferredItem<Item> SUNA_NINJA_SPAWN_EGG = registerSpawnEgg("suna_ninja_spawn_egg", ShinobiEntities.SUNA_NINJA);
    public static final DeferredItem<Item> KIRI_NINJA_SPAWN_EGG = registerSpawnEgg("kiri_ninja_spawn_egg", ShinobiEntities.KIRI_NINJA);
    public static final DeferredItem<Item> KUMO_NINJA_SPAWN_EGG = registerSpawnEgg("kumo_ninja_spawn_egg", ShinobiEntities.KUMO_NINJA);
    public static final DeferredItem<Item> IWA_NINJA_SPAWN_EGG = registerSpawnEgg("iwa_ninja_spawn_egg", ShinobiEntities.IWA_NINJA);
    public static final DeferredItem<Item> KONOHA_VILLAGER_SPAWN_EGG = registerSpawnEgg("konoha_villager_spawn_egg", ShinobiEntities.KONOHA_VILLAGER);
    public static final DeferredItem<Item> SUNA_VILLAGER_SPAWN_EGG = registerSpawnEgg("suna_villager_spawn_egg", ShinobiEntities.SUNA_VILLAGER);
    public static final DeferredItem<Item> KIRI_VILLAGER_SPAWN_EGG = registerSpawnEgg("kiri_villager_spawn_egg", ShinobiEntities.KIRI_VILLAGER);
    public static final DeferredItem<Item> KUMO_VILLAGER_SPAWN_EGG = registerSpawnEgg("kumo_villager_spawn_egg", ShinobiEntities.KUMO_VILLAGER);
    public static final DeferredItem<Item> IWA_VILLAGER_SPAWN_EGG = registerSpawnEgg("iwa_villager_spawn_egg", ShinobiEntities.IWA_VILLAGER);
    public static final DeferredItem<Item> VILLAGE_SENSEI_SPAWN_EGG = registerSpawnEgg("village_sensei_spawn_egg", ShinobiEntities.VILLAGE_SENSEI);

    // --- ANBU Masks, Chest Armor, Leggings, Boots & Kage Hats (26) ---
    public static final DeferredItem<Item> RED_ANBU_MASK = createAnbuMask("red_anbu_mask");
    public static final DeferredItem<Item> YELLOW_ANBU_MASK = createAnbuMask("yellow_anbu_mask");
    public static final DeferredItem<Item> GREEN_ANBU_MASK = createAnbuMask("green_anbu_mask");
    public static final DeferredItem<Item> BLUE_ANBU_MASK = createAnbuMask("blue_anbu_mask");
    public static final DeferredItem<Item> MIST_ANBU_MASK = createAnbuMask("mist_anbu_mask");

    public static final DeferredItem<Item> CHUNIN_VEST = registerArmor(
            "chunin_vest", ShinobiArmorMaterial.CHUNIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.chunin_vest.desc"));
    public static final DeferredItem<Item> ANBU_ARMOR = registerArmor(
            "anbu_armor", ShinobiArmorMaterial.ANBU_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.anbu_armor.desc"));
    public static final DeferredItem<Item> AKATSUKI_CLOAK = registerArmor(
            "akatsuki_cloak", ShinobiArmorMaterial.AKATSUKI_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.akatsuki_cloak.desc"));
    public static final DeferredItem<Item> AKATSUKI_LEADER_CLOAK = ITEMS.registerItem(
            "akatsuki_leader_cloak", com.hamzazengin.shinobi.item.armor.AkatsukiLeaderCloakItem::new);
    public static final DeferredItem<Item> JONIN_VEST = registerArmor(
            "jonin_vest", ShinobiArmorMaterial.JONIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.jonin_vest.desc"));
    public static final DeferredItem<Item> SAND_JONIN_VEST = registerArmor(
            "sand_jonin_vest", ShinobiArmorMaterial.JONIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.sand_jonin_vest.desc"));
    public static final DeferredItem<Item> MIST_JONIN_VEST = registerArmor(
            "mist_jonin_vest", ShinobiArmorMaterial.JONIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.mist_jonin_vest.desc"));
    public static final DeferredItem<Item> CLOUD_JONIN_VEST = registerArmor(
            "cloud_jonin_vest", ShinobiArmorMaterial.JONIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.cloud_jonin_vest.desc"));
    public static final DeferredItem<Item> ROCK_JONIN_VEST = registerArmor(
            "rock_jonin_vest", ShinobiArmorMaterial.JONIN_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.rock_jonin_vest.desc"));
    public static final DeferredItem<Item> SAGE_CLOAK = registerArmor(
            "sage_cloak", ShinobiArmorMaterial.SAGE_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.sage_cloak.desc"));
    public static final DeferredItem<Item> WARRING_STATES_ARMOR = registerArmor(
            "warring_states_armor", ShinobiArmorMaterial.WARRING_STATES_MAT, ArmorType.CHESTPLATE,
            armor -> armor.setTooltipKey("item.shinobi.warring_states_armor.desc"));

    public static final DeferredItem<Item> SHINOBI_LEGGINGS = registerArmor(
            "shinobi_leggings", ShinobiArmorMaterial.CHUNIN_MAT, ArmorType.LEGGINGS,
            armor -> armor.setStaminaRegenBonus(0.10F)
                    .setTooltipKey("item.shinobi.shinobi_leggings.desc"));
    public static final DeferredItem<Item> SHINOBI_SANDALS = registerArmor(
            "shinobi_sandals", ShinobiArmorMaterial.CHUNIN_MAT, ArmorType.BOOTS,
            armor -> armor.setMovementSpeedBonus(0.04F)
                    .setFallDamageReduction(0.20F)
                    .setTooltipKey("item.shinobi.shinobi_sandals.desc"));
    public static final DeferredItem<Item> ANBU_LEGGINGS = registerArmor(
            "anbu_leggings", ShinobiArmorMaterial.ANBU_MAT, ArmorType.LEGGINGS,
            armor -> armor.setChakraRegenBonus(0.10F)
                    .setStaminaRegenBonus(0.10F)
                    .setTooltipKey("item.shinobi.anbu_leggings.desc"));
    public static final DeferredItem<Item> ANBU_BOOTS = registerArmor(
            "anbu_boots", ShinobiArmorMaterial.ANBU_MAT, ArmorType.BOOTS,
            armor -> armor.setStealthSpeedBonus(0.15F)
                    .setFallDamageReduction(0.15F)
                    .setAnbuStealthSynergy(true)
                    .setTooltipKey("item.shinobi.anbu_boots.desc"));
    public static final DeferredItem<Item> WARRING_STATES_LEGGINGS = registerArmor(
            "warring_states_leggings", ShinobiArmorMaterial.WARRING_STATES_MAT, ArmorType.LEGGINGS,
            armor -> armor.setJutsuDamageReduction(0.10F)
                    .setTooltipKey("item.shinobi.warring_states_leggings.desc"));
    public static final DeferredItem<Item> WARRING_STATES_BOOTS = registerArmor(
            "warring_states_boots", ShinobiArmorMaterial.WARRING_STATES_MAT, ArmorType.BOOTS,
            armor -> armor.setKnockbackResistanceBonus(0.20F)
                    .setTooltipKey("item.shinobi.warring_states_boots.desc"));

    public static final DeferredItem<Item> KAGE_HAT = registerArmor(
            "kage_hat", ShinobiArmorMaterial.KAGE_MAT, ArmorType.HELMET,
            armor -> armor.setTooltipKey("item.shinobi.kage_hat.desc"));
    public static final DeferredItem<Item> KAZEKAGE_HAT = registerArmor(
            "kazekage_hat", ShinobiArmorMaterial.KAGE_MAT, ArmorType.HELMET,
            armor -> armor.setTooltipKey("item.shinobi.kazekage_hat.desc"));
    public static final DeferredItem<Item> MIZUKAGE_HAT = registerArmor(
            "mizukage_hat", ShinobiArmorMaterial.KAGE_MAT, ArmorType.HELMET,
            armor -> armor.setTooltipKey("item.shinobi.mizukage_hat.desc"));
    public static final DeferredItem<Item> RAIKAGE_HAT = registerArmor(
            "raikage_hat", ShinobiArmorMaterial.KAGE_MAT, ArmorType.HELMET,
            armor -> armor.setTooltipKey("item.shinobi.raikage_hat.desc"));
    public static final DeferredItem<Item> TSUCHIKAGE_HAT = registerArmor(
            "tsuchikage_hat", ShinobiArmorMaterial.KAGE_MAT, ArmorType.HELMET,
            armor -> armor.setTooltipKey("item.shinobi.tsuchikage_hat.desc"));

    // --- Retained Village Headbands (24) ---
    public static final DeferredItem<Item> HEADBAND_BLUE = createHeadband("headband_blue");
    public static final DeferredItem<Item> HEADBAND_BLACK = createHeadband("headband_black");
    public static final DeferredItem<Item> HEADBAND_RED = createHeadband("headband_red");
    public static final DeferredItem<Item> HEADBAND_LEAF = createHeadband("headband_leaf");
    public static final DeferredItem<Item> HEADBAND_LEAF_SCRATCHED = createHeadband("headband_leaf_scratched");
    public static final DeferredItem<Item> HEADBAND_LEAF_BLACK = createHeadband("headband_leaf_black");
    public static final DeferredItem<Item> HEADBAND_LEAF_BLACK_SCRATCHED = createHeadband("headband_leaf_black_scratched");
    public static final DeferredItem<Item> HEADBAND_ROCK = createHeadband("headband_rock");
    public static final DeferredItem<Item> HEADBAND_ROCK_SCRATCHED = createHeadband("headband_rock_scratched");
    public static final DeferredItem<Item> HEADBAND_SAND = createHeadband("headband_sand");
    public static final DeferredItem<Item> HEADBAND_SAND_SCRATCHED = createHeadband("headband_sand_scratched");
    public static final DeferredItem<Item> HEADBAND_SOUND = createHeadband("headband_sound");
    public static final DeferredItem<Item> HEADBAND_SOUND_SCRATCHED = createHeadband("headband_sound_scratched");
    public static final DeferredItem<Item> HEADBAND_MIST = createHeadband("headband_mist");
    public static final DeferredItem<Item> HEADBAND_MIST_SCRATCHED = createHeadband("headband_mist_scratched");
    public static final DeferredItem<Item> HEADBAND_WATERFALL = createHeadband("headband_waterfall");
    public static final DeferredItem<Item> HEADBAND_WATERFALL_SCRATCHED = createHeadband("headband_waterfall_scratched");
    public static final DeferredItem<Item> HEADBAND_CLOUD = createHeadband("headband_cloud");
    public static final DeferredItem<Item> HEADBAND_CLOUD_SCRATCHED = createHeadband("headband_cloud_scratched");
    public static final DeferredItem<Item> HEADBAND_RAIN = createHeadband("headband_rain");
    public static final DeferredItem<Item> HEADBAND_RAIN_SCRATCHED = createHeadband("headband_rain_scratched");
    public static final DeferredItem<Item> HEADBAND_GRASS = createHeadband("headband_grass");
    public static final DeferredItem<Item> HEADBAND_GRASS_SCRATCHED = createHeadband("headband_grass_scratched");
    public static final DeferredItem<Item> HEADBAND_LAVA = createHeadband("headband_lava");

    // --- Creative Mode Tabs (4) ---
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NINJA_WEAPONS_TAB = CREATIVE_MODE_TABS.register(
            "ninja_weapons",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.shinobi_weapons"))
                    .icon(() -> new ItemStack(KUNAI.get()))
                    .displayItems((params, output) -> {
                        // Core Materials & Guide
                        output.accept(BINGO_BOOK.get());
                        output.accept(CHAKRA_METAL.get());
                        output.accept(RAW_CHAKRA_METAL.get());
                        output.accept(CHAKRA_RELIC_CORE.get());
                        output.accept(CRIMSON_SEAL_FRAGMENT.get());
                        output.accept(CRIMSON_SUMMONING_SEAL.get());
                        output.accept(VALLEY_SEAL_MAP.get());
                        output.accept(com.hamzazengin.shinobi.block.ShinobiBlocks.ITEM_VALLEY_ALTAR.get());
                        output.accept(CHAKRA_PAPER.get());
                        // Melee Weapons
                        output.accept(ANBU_TANTO.get());
                        output.accept(TWIN_TANTO.get());
                        output.accept(KUSANAGI_SWORD.get());
                        output.accept(SAMEHADA.get());
                        output.accept(KUBIKIRIBOCHO.get());
                        output.accept(BONE_SWORD.get());
                        output.accept(GUNBAI_UCHIWA.get());
                        output.accept(CHAKRA_RECEIVER_ROD.get());
                        // Throwables & Tactical Tools
                        output.accept(KUNAI.get());
                        output.accept(EXPLOSIVE_KUNAI.get());
                        output.accept(HIRAISHIN_KUNAI.get());
                        output.accept(SENBON.get());
                        output.accept(SHURIKEN.get());
                        output.accept(FUMA_SHURIKEN.get());
                        output.accept(ShinobiBlocks.ITEM_PAPER_BOMB.get());
                        output.accept(SMOKE_BOMB.get());
                        output.accept(FLASH_BOMB.get());
                        // Supplies & Consumables
                        output.accept(MILITARY_RATIONS_PILL.get());
                        output.accept(MEDICAL_POUCH.get());
                        output.accept(ICHIRAKU_RAMEN.get());
                        // Jutsu & Special Scrolls
                        output.accept(SCROLL_RASENGAN.get());
                        output.accept(SCROLL_CHIDORI.get());
                        output.accept(SCROLL_SHADOW_CLONE.get());
                        output.accept(SCROLL_KIRIN.get());
                        output.accept(SCROLL_EIGHT_GATES.get());
                        output.accept(SCROLL_RASENSHURIKEN.get());
                        output.accept(SCROLL_STONE_SPIKES.get());
                        output.accept(SCROLL_WATER_DRAGON.get());
                        output.accept(SCROLL_CHIDORI_STREAM.get());
                        output.accept(SEALED_AMMO_SCROLL.get());
                        output.accept(BLANK_JUTSU_SCROLL.get());
                        output.accept(CLAN_REBIRTH_SCROLL.get());
                        output.accept(SHINOBI_TRACKER_SCROLL.get());
                        output.accept(SUMMONING_CONTRACT_SCROLL.get());
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NARUTO_BLOCKS_TAB = CREATIVE_MODE_TABS.register(
            "naruto_blocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.shinobi_blocks"))
                    .icon(() -> new ItemStack(ShinobiBlocks.ITEM_BONSAI_TREE.get()))
                    .displayItems((params, output) -> {
                        // Ores & Chakra Metal
                        output.accept(ShinobiBlocks.ITEM_CHAKRA_METAL_ORE.get());
                        output.accept(ShinobiBlocks.ITEM_DEEPSLATE_CHAKRA_METAL_ORE.get());
                        output.accept(ShinobiBlocks.ITEM_CHAKRA_METAL_BLOCK.get());
                        // Traditional Building Blocks
                        output.accept(ShinobiBlocks.ITEM_KAWARA_TILES.get());
                        output.accept(ShinobiBlocks.ITEM_KAWARA_STAIRS.get());
                        output.accept(ShinobiBlocks.ITEM_KAWARA_SLAB.get());
                        output.accept(ShinobiBlocks.ITEM_SHIKKUI_PLASTER.get());
                        output.accept(ShinobiBlocks.ITEM_SHIKKUI_TIMBER_WALL.get());
                        output.accept(ShinobiBlocks.ITEM_SHOJI_DOOR.get());
                        output.accept(ShinobiBlocks.ITEM_SHOJI_PANEL.get());
                        output.accept(ShinobiBlocks.ITEM_TATAMI.get());
                        output.accept(ShinobiBlocks.ITEM_TATAMI_SLAB.get());
                        // Furniture, Lanterns & Interactive Blocks
                        output.accept(ShinobiBlocks.ITEM_CHABUDAI_TABLE.get());
                        output.accept(ShinobiBlocks.ITEM_ZABUTON_CUSHION.get());
                        output.accept(ShinobiBlocks.ITEM_SCROLL_SHELF.get());
                        output.accept(ShinobiBlocks.ITEM_NOREN_CURTAIN.get());
                        output.accept(ShinobiBlocks.ITEM_BONSAI_TREE.get());
                        output.accept(ShinobiBlocks.ITEM_PAPER_LANTERN.get());
                        output.accept(ShinobiBlocks.ITEM_STONE_LANTERN.get());
                        output.accept(ShinobiBlocks.ITEM_WEAPON_RACK.get());
                        output.accept(ShinobiBlocks.ITEM_TRAINING_DUMMY.get());
                        output.accept(ShinobiBlocks.ITEM_MISSION_BOARD.get());
                        // Tactical Traps
                        output.accept(ShinobiBlocks.ITEM_MAKIBISHI.get());
                        output.accept(ShinobiBlocks.ITEM_WIRE_TRAP.get());
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NINJA_ARMOR_TAB = CREATIVE_MODE_TABS.register(
            "ninja_armor",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.shinobi_armor"))
                    .icon(() -> new ItemStack(RED_ANBU_MASK.get()))
                    .displayItems((params, output) -> {
                        output.accept(RED_ANBU_MASK.get());
                        output.accept(YELLOW_ANBU_MASK.get());
                        output.accept(GREEN_ANBU_MASK.get());
                        output.accept(BLUE_ANBU_MASK.get());
                        output.accept(MIST_ANBU_MASK.get());
                        output.accept(CHUNIN_VEST.get());
                        output.accept(ANBU_ARMOR.get());
                        output.accept(AKATSUKI_CLOAK.get());
                        output.accept(AKATSUKI_LEADER_CLOAK.get());
                        output.accept(JONIN_VEST.get());
                        output.accept(SAND_JONIN_VEST.get());
                        output.accept(MIST_JONIN_VEST.get());
                        output.accept(CLOUD_JONIN_VEST.get());
                        output.accept(ROCK_JONIN_VEST.get());
                        output.accept(SAGE_CLOAK.get());
                        output.accept(WARRING_STATES_ARMOR.get());
                        output.accept(SHINOBI_LEGGINGS.get());
                        output.accept(SHINOBI_SANDALS.get());
                        output.accept(ANBU_LEGGINGS.get());
                        output.accept(ANBU_BOOTS.get());
                        output.accept(WARRING_STATES_LEGGINGS.get());
                        output.accept(WARRING_STATES_BOOTS.get());
                        output.accept(KAGE_HAT.get());
                        output.accept(KAZEKAGE_HAT.get());
                        output.accept(MIZUKAGE_HAT.get());
                        output.accept(RAIKAGE_HAT.get());
                        output.accept(TSUCHIKAGE_HAT.get());
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HEADBANDS_TAB = CREATIVE_MODE_TABS.register(
            "headbands",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.shinobi_headbands"))
                    .icon(() -> new ItemStack(HEADBAND_LEAF.get()))
                    .displayItems((params, output) -> {
                        output.accept(HEADBAND_BLUE.get());
                        output.accept(HEADBAND_BLACK.get());
                        output.accept(HEADBAND_RED.get());
                        output.accept(HEADBAND_LEAF.get());
                        output.accept(HEADBAND_LEAF_SCRATCHED.get());
                        output.accept(HEADBAND_LEAF_BLACK.get());
                        output.accept(HEADBAND_LEAF_BLACK_SCRATCHED.get());
                        output.accept(HEADBAND_ROCK.get());
                        output.accept(HEADBAND_ROCK_SCRATCHED.get());
                        output.accept(HEADBAND_SAND.get());
                        output.accept(HEADBAND_SAND_SCRATCHED.get());
                        output.accept(HEADBAND_SOUND.get());
                        output.accept(HEADBAND_SOUND_SCRATCHED.get());
                        output.accept(HEADBAND_MIST.get());
                        output.accept(HEADBAND_MIST_SCRATCHED.get());
                        output.accept(HEADBAND_WATERFALL.get());
                        output.accept(HEADBAND_WATERFALL_SCRATCHED.get());
                        output.accept(HEADBAND_CLOUD.get());
                        output.accept(HEADBAND_CLOUD_SCRATCHED.get());
                        output.accept(HEADBAND_RAIN.get());
                        output.accept(HEADBAND_RAIN_SCRATCHED.get());
                        output.accept(HEADBAND_GRASS.get());
                        output.accept(HEADBAND_GRASS_SCRATCHED.get());
                        output.accept(HEADBAND_LAVA.get());
                    })
                    .build()
    );

    private static DeferredItem<Item> registerJutsuScroll(String itemName, String jutsuPath, Rarity rarity) {
        Identifier jutsuId = Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, jutsuPath);
        return ITEMS.registerItem(itemName, props -> new JutsuScrollItem(props.stacksTo(1).rarity(rarity), jutsuId));
    }

    private static <T extends Mob> DeferredItem<Item> registerSpawnEgg(String name, Supplier<EntityType<T>> entityType) {
        return ITEMS.registerItem(name, props -> new SpawnEggItem(props.spawnEgg(entityType.get())));
    }

    private static DeferredItem<Item> createAnbuMask(String name) {
        return registerArmor(name, ShinobiArmorMaterial.ANBU_MAT, ArmorType.HELMET,
                armor -> armor.setShouldHideNameplate(true));
    }

    private static DeferredItem<Item> createHeadband(String name) {
        return registerArmor(name, ShinobiArmorMaterial.HEADBAND, ArmorType.HELMET, armor -> {});
    }

    private static DeferredItem<Item> registerArmor(
            String name,
            ArmorMaterial material,
            ArmorType type,
            Consumer<ShinobiArmorItem> configurator
    ) {
        return ITEMS.registerItem(name, props -> {
            ShinobiArmorItem item = new ShinobiArmorItem(material, type, props);
            configurator.accept(item);
            return item;
        });
    }

    public static void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ROGUE_NINJA_SPAWN_EGG.get());
            event.accept(AKATSUKI_NINJA_SPAWN_EGG.get());
            event.accept(CHUNIN_CHAMPION_SPAWN_EGG.get());
            event.accept(SAGE_TRIAL_BOSS_SPAWN_EGG.get());
            event.accept(UCHIHA_BOSS_SPAWN_EGG.get());
            event.accept(AKATSUKI_LEADER_SPAWN_EGG.get());
            event.accept(CHAKRA_WOLF_SPAWN_EGG.get());
            event.accept(VILLAGE_NINJA_SPAWN_EGG.get());
            event.accept(KONOHA_NINJA_SPAWN_EGG.get());
            event.accept(SUNA_NINJA_SPAWN_EGG.get());
            event.accept(KIRI_NINJA_SPAWN_EGG.get());
            event.accept(KUMO_NINJA_SPAWN_EGG.get());
            event.accept(IWA_NINJA_SPAWN_EGG.get());
            event.accept(KONOHA_VILLAGER_SPAWN_EGG.get());
            event.accept(SUNA_VILLAGER_SPAWN_EGG.get());
            event.accept(KIRI_VILLAGER_SPAWN_EGG.get());
            event.accept(KUMO_VILLAGER_SPAWN_EGG.get());
            event.accept(IWA_VILLAGER_SPAWN_EGG.get());
            event.accept(VILLAGE_SENSEI_SPAWN_EGG.get());
        }
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
