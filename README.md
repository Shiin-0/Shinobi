![Shinobi](src/main/resources/shinobi_logo.png)

# Shinobi

A NeoForge Minecraft mod featuring chakra/jutsu combat, living villages, bingo hunts, procedural audio, and automated validation.

English · [Türkçe](README.tr.md)

[![Build](https://img.shields.io/github/actions/workflow/status/Shiin-0/Shinobi/gradle.yml?branch=main&style=flat-square&color=2f363d&labelColor=1b1f23&label=build)](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml)
[![Release](https://img.shields.io/github/v/release/Shiin-0/Shinobi?style=flat-square&color=2f363d&labelColor=1b1f23&label=release)](https://github.com/Shiin-0/Shinobi/releases)
[![Minecraft / NeoForge](https://img.shields.io/badge/MC%2026.3-NeoForge%2026.3.0.83%2B-2f363d?style=flat-square&labelColor=1b1f23)](https://neoforged.net/)
[![Java 25](https://img.shields.io/badge/Java-25-2f363d?style=flat-square&labelColor=1b1f23)](https://adoptium.net/)
[![License](https://img.shields.io/github/license/Shiin-0/Shinobi?style=flat-square&color=2f363d&labelColor=1b1f23&label=license)](LICENSE)

## Overview

| Area | Details |
| --- | --- |
| Platform | Minecraft `26.3` · NeoForge `26.3.0.83+` · Java `25` |
| Content | `56` data-driven jutsus · `7` clans · `5` hidden villages · `62` mono OGG sounds |
| Localization | `8` languages (`en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) · `1353` keys |
| Automated Tests | `144` JUnit 5 test classes (`694` `@Test`) · `7` GameTest classes (`10` registered tests) |
| Quality Gate | `9` Python validators (`./gradlew checkAllAssets`) · GitHub Actions CI (`gradle.yml`) |

> [!NOTE]
> The bundled in-game guide (`H` / `key.shinobi.guide`) is available in all 8 languages from `assets/shinobi/guide/`. The standalone 6-chapter Markdown guide under [`docs/guide/`](docs/guide/README.md) is currently written in Turkish.

## Architecture

```mermaid
flowchart LR
    A["Client Render & HUD<br/>(JutsuVisualEffectRenderer, ShinobiModelLayers)"] --> B["C2S Network Gate<br/>(ServerSecurityValidator)"]
    B --> C["Jutsu & Clan Engine<br/>(56 Data-Driven Abilities)"]
    C --> D["Bingo Hunt Facade<br/>(State / Compass / Encounter)"]
    C --> E["Living Villages & Defense<br/>(Reputation / Wave Spawner)"]
    C --> F["Valley Arena & Bosses<br/>(ValleyArenaManager)"]
    D & E & F --> G["Lifecycle & CI Gate<br/>(clearAllPlayerCaches, JUnit, GameTest, 9 Checks)"]
```

<details>
<summary>Systems & Feature Summary</summary>

- **Combat, Jutsus & Clans:** `56` data-driven jutsus (`data/shinobi/jutsus/`) with `0–700` mastery scaling, `7` clans (Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Wandering Shinobi), dojutsu progression, squads, shadow clone commands, and non-lethal PvP/Chūnin exam duels.
- **Living Villages & Worldgen:** `5` biome-matched hidden villages (Konoha, Suna, Kiri, Kumo, Iwa) with monumental Kage buildings, reputation/defense waves, `5` landmarks, and `11` Japanese architectural blocks.
- **Bingo Hunts & Endgame:** Active Bingo contracts (`6` S-Rank targets, `crimson_summoning_seal`), **Valley of the End** arena monument, 3-phase **Akatsuki Leader** boss (`chakra_receiver_rod`, `akatsuki_leader_cloak`), and Rinnegan Deva Path jutsus (`shinra`, `bansho_tenin`, `chibaku_tensei`).
- **Movement & Gear:** Double jump, double-tap dodge, water walking (players & NPCs/clones), 360° wall walking with server-authoritative anti-kick guards, toggleable Twin Tantō, Flash Bomb, and dispenser support for all `8` throwables.
- **Optional Compatibility:** Better Combat, JEI (`26.3`), Curios & Accessories (soft-bridge with anti-stacking), and Jade / WTHIT.

</details>

<details>
<summary>Installation, Local Build & Validation</summary>

Install [NeoForge](https://neoforged.net/) for Minecraft `26.3`, download `shinobi-1.5.1.jar` from [Releases](https://github.com/Shiin-0/Shinobi/releases), place it in `.minecraft/mods/`, and launch. Press **`H`** in-game to open the Shinobi Guide.

```bash
# Asset, data JSON, lang, structure, and balance parity checks
./gradlew checkAllAssets

# Unit tests, in-game GameTest server, and packaging
./gradlew test
./gradlew runGameTestServer
./gradlew assemble

# Add or sync translation keys across all 8 locales
python3 scripts/tools/sync_lang_keys.py --help
```

</details>

<details>
<summary>Project Structure</summary>

```text
src/main/java/com/hamzazengin/shinobi/
  abilities/     jutsus, utility abilities, mastery & chakra elements
  bingo/         BingoHuntManager facade, State, Compass & Encounter helpers
  client/        modular renderers, ShinobiModelLayers, HUD, Jutsu Tree, guide
  endgame/       ValleyArenaManager and altar ritual protection
  events/        PlayerEvents lifecycle cleanup, combat, duels
  gametest/      ShinobiModGameTests registrar + 6 domain GameTest classes
  network/       C2S/S2C packets and ServerSecurityValidator
  village/       reputation, population, VillageDefenseManager
scripts/
  checks/        9 read-only Python validators executed by checkAllAssets
  generators/    reusable procedural audio, texture, and structure generators
  tools/         sync_lang_keys.py
```

</details>

## Documentation

- [Documentation Index](docs/README.md) · [Player Guide (TR)](docs/guide/README.md) · [Jutsu Balance](docs/JUTSU_BALANCE.md)
- [Changelog](CHANGELOG.md) · [Scripts Reference](scripts/README.md)
- [Contributing](CONTRIBUTING.md) · [Code of Conduct](CODE_OF_CONDUCT.md) · [Security Policy](SECURITY.md)

## License

Licensed under the [MIT License](LICENSE) — Copyright (c) 2026 Hamza Zengin.

> **Non-Affiliation IP Disclaimer:** Naruto, all Naruto characters, names, jutsu terminology, clans, and related intellectual property belong to Masashi Kishimoto, Shueisha, and Studio Pierrot. This fan-made Minecraft modification is not affiliated with, endorsed by, or sponsored by the original copyright holders, Mojang Studios, or Microsoft.
