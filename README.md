![Shinobi](src/main/resources/shinobi_logo.png)

# Shinobi

[![Build](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml/badge.svg)](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml) [![License: MIT](https://img.shields.io/github/license/Shiin-0/Shinobi)](LICENSE) [![Release](https://img.shields.io/github/v/release/Shiin-0/Shinobi?include_prereleases)](https://github.com/Shiin-0/Shinobi/releases) ![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-62b47a) ![NeoForge](https://img.shields.io/badge/NeoForge-26.3.0.83%2B-orange) ![Java 25](https://img.shields.io/badge/Java-25-blue)

[Türkçe README](README.tr.md) | [Changelog](CHANGELOG.md) | [Docs](docs/README.md) | [Jutsu Balance](docs/JUTSU_BALANCE.md)

**Shinobi** is a standalone, clean-room Minecraft **26.3 NeoForge** mod featuring data-driven jutsus, ninja clans and dojutsu, 3D shinobi weapons, redesigned hidden villages with monumental Kage buildings, traditional Japanese building blocks, original mono 3D audio, and full 8-language localization with an in-game guide.

## Features

### Combat, Jutsu & Progression
- **56 data-driven jutsus** (`data/shinobi/jutsus/`) with hand-seal combinations, chakra and stamina costs, elemental affinities, **`0–700` mastery tiers**, and **56/56** Java ↔ JSON parity + T1–T5 mastery scaling.
- **v1.5.0 Endgame Pinnacle:** Active Bingo Hunts (`BingoBookItem`, 6 S-Rank targets, `crimson_summoning_seal`), Stronghold-rarity **Valley of the End** monument (`concentric_rings 32/3/128`), the 3-phase **Akatsuki Leader** boss (`chakra_receiver_rod` OBJ weapon, `akatsuki_leader_cloak`, `+100` 5-village reputation), Rinnegan Deva Path jutsus (`shinra`, `bansho_tenin`, `chibaku_tensei` hybrid real-block meteor), and 5 new endgame advancements.
- **v1.4.0 Clan Endgame Parity:** 5 new non-Uchiha Kage jutsus (`eight_trigrams_64_palms`, `shadow_sewing`, `wood_golem`, `four_violet_flames`, `bracken_dance`) with custom 3D models and mono audio, 5-tier apex balance with PvP soft-cap scaling, and free 2D pan/zoom in the visual Jutsu Tree.
- **7 ninja clans** (Uchiha, **Hyūga** Gentle Fist passive & chakra drain, Uzumaki, Senju, **Nara** stamina/cooldown passives, Kaguya, Wandering Shinobi), dojutsu progression, ninja ranks, and mission boards placed in all 5 hidden villages.
- **Shadow Clone tactical commands**, global per-player clone caps, synchronized clone combos, rank-scaled ambushes, persistent multiplayer **Squad** system with shared missions, and non-lethal 1v1 **PvP & Chūnin Exam duels** (`/shinobi duel`).

### Movement & Configuration
- Chakra leap, stamina-based mid-air **Double Jump**, and double-tap dodge (configurable 160 ms window).
- Water walking for both players and shinobi NPCs/clones, plus 360° wall walking and wall jump/vault with server-authoritative anti-kick protection.
- Synced server configuration (`shinobi-synced.toml` via `ModConfig.Type.SYNCED`) and full in-game Config Screen (`Mods → Shinobi → Config`) localized in 8 languages.

### Weapons & Tactical Tools
- **Chakra Metal** (3D ingot model), single-item toggleable **Twin Tantō**, Kunai, Shuriken, Fūma Shuriken, Hiraishin Kunai, Explosive Kunai, Explosive Paper, Senbon, Samehada, Kusanagi, Kubikiribōchō, Gunbai Uchiwa, and ANBU Tantō.
- **Flash Bomb (Hikaridama)** with temporary light and 2-second blinding flash overlay.
- Dispenser support for all 8 throwable ninja items, 5 village headbands, 5 Kage hats, ANBU masks, and tactical armors.

### Optional Mod Compatibility
- **Better Combat** (`weapon_attributes` for melee weapons), **JEI** (`26.3`, 8-language info pages & hidden internal items), **Curios** & **Accessories** (data tags + lazy zero-dependency soft-bridge with category-level anti-stacking), and **Jade** / **WTHIT** (auto-hiding built-in target HUD).

### World Generation & Architecture
- **5 redesigned hidden villages** (Konoha, Suna, Kiri, Kumo, Iwa) with biome-matched placement, unified road/gate topology, and monumental Kage buildings.
- **5 landmarks**, boss encounters (Uchiha Guardian, Toad Sage, Akatsuki, Chūnin Champion), and rogue shinobi.
- **11 Japanese/shinobi building & decoration blocks**: `kawara_tiles`, `kawara_stairs`, `kawara_slab`, `shikkui_plaster`, `shikkui_timber_wall` (X/Y/Z axes), `shoji_door`, `paper_lantern` (ceiling/wall/floor, waterloggable, light 14), `chabudai_table`, `zabuton_cushion` (sittable), `scroll_shelf`, and `noren_curtain` (walk-through).

### Audio, Localization & In-Game Guide
- **62 original mono 44.1 kHz OGG Vorbis** sound effects (`57` `SoundEvent`s via `scripts/generators/sound_dsp.py`) covering hand seals, Chidori, Rasengan, Sharingan, Shinra Tensei, Suiton Water Bullet, Twin Tantō draw/sheathe, Flash Bomb, and bosses, with `sounds.json` variations and subtitles across all 8 languages.
- **8 languages** at exact key parity (**1353 keys**): `en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`.
- **In-game guide** (7 code-verified chapters in all 8 languages, canonical source at `assets/shinobi/guide/`) with auto-detected locale, language switcher, and live `{{key:...}}` keybind display. Press **`H`** (`key.shinobi.guide`) or click the guide button in the Ninja Menu. (The standalone Markdown player guide under [`docs/guide/`](docs/guide/README.md) is currently available in Turkish.)

## Requirements & Installation

- **Minecraft:** `26.3` (`[26.3,26.4)`)
- **Mod Loader:** NeoForge `26.3.0.83+` (`[26.3.0,26.4)`)
- **Java:** Java `25`
- **Dependencies:** None (standalone — requires only NeoForge and Minecraft).

1. Install [NeoForge](https://neoforged.net/) for Minecraft `26.3`.
2. Download `shinobi-1.5.0.jar` from [Releases](https://github.com/Shiin-0/Shinobi/releases).
3. Place the JAR in `.minecraft/mods/` and launch the game.
4. In-game, press **`H`** to open the Shinobi Guide.

## Building & Validation

```bash
./gradlew clean build
```

The playable JAR is written to `build/libs/shinobi-<version>.jar`.

Validation scripts (also run via `./gradlew checkAllAssets`):

```bash
python3 scripts/checks/balance_report.py --check-parity
python3 scripts/checks/check_structures.py
python3 scripts/checks/check_structure_lanterns.py
python3 scripts/checks/check_sounds.py
python3 scripts/checks/check_lang.py
python3 scripts/checks/check_data_json.py
python3 scripts/checks/check_item_models.py
python3 scripts/checks/check_model_parts.py
python3 scripts/checks/check_unused_textures.py
```

## Architecture & Tooling

- **Server-side C2S validation:** `ServerSecurityValidator` enforces tick-based rate limiting (`20` packets / `20` ticks), live/non-spectator state checks, and ability unlock/chakra/cooldown/progression checks before packet handlers mutate server state.
- **Modular config & compatibility:** Configuration is split across `ShinobiConfig`, `ClientConfigSection`, `ServerPlayerConfigSection`, `ServerCombatWorldConfigSection`, and `ServerSocialConfigSection`. Optional mod integrations live under `compat/` (`ShinobiCompat`, `ShinobiEquipmentBridge`, `CuriosSlotBridge`, `AccessoriesSlotBridge`, `ShinobiJeiPlugin`).
- **Data generation & in-game guide:** `datagen/` providers (`ShinobiDataGenerators`, `ShinobiBlockStateProvider`, `ShinobiItemModelProvider`, `ShinobiGlobalLootModifierProvider`, `RecipeGen`) generate structured resources, while `GuideRepository` loads and caches the bundled Markdown chapters under `assets/shinobi/guide/`.
- **Procedural audio tooling:** `scripts/generators/sound_dsp.py` synthesizes mono 44.1 kHz OGG Vorbis sound effects, verified for `sounds.json` parity and subtitles by `scripts/checks/check_sounds.py`.
- **Automated quality gate:** 9 Python scripts under `scripts/checks/` (invoked by `./gradlew checkAllAssets`), unit tests (`./gradlew test`), and in-game `ShinobiModGameTests` run in GitHub Actions CI.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md), [Code of Conduct](CODE_OF_CONDUCT.md), and [Security Policy](SECURITY.md). Report bugs or feature requests via [Issues](https://github.com/Shiin-0/Shinobi/issues/new/choose).

## License

Licensed under the [MIT License](LICENSE) — Copyright (c) 2026 Hamza Zengin.

> **Non-Affiliation IP Disclaimer:** Naruto, all Naruto characters, names, jutsu terminology, clans, and related intellectual property belong to Masashi Kishimoto, Shueisha, and Studio Pierrot. This fan-made Minecraft modification is not affiliated with, endorsed by, or sponsored by the original copyright holders, Mojang Studios, or Microsoft.
