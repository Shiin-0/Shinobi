# Shinobi


[![Build](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml/badge.svg)](https://github.com/Shiin-0/Shinobi/actions/workflows/gradle.yml) [![License: MIT](https://img.shields.io/github/license/Shiin-0/Shinobi)](LICENSE) [![Release](https://img.shields.io/github/v/release/Shiin-0/Shinobi?include_prereleases)](https://github.com/Shiin-0/Shinobi/releases) ![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-62b47a) ![NeoForge](https://img.shields.io/badge/NeoForge-26.3.0.83%2B-orange) ![Java 25](https://img.shields.io/badge/Java-25-blue)

[Türkçe README](README.tr.md) | [Changelog](CHANGELOG.md) | [Gameplay Guide (TR)](docs/guide/README.md) | [Jutsu Balance](docs/JUTSU_BALANCE.md)

**Shinobi** is a standalone, clean-room Minecraft **26.3 NeoForge** modification featuring data-driven jutsus, ninja clan bloodlines, 3D shinobi weapons, tactical armors, custom worldgen villages & landmarks, missions, and chakra progression.

## Highlights

- **48 Data-Driven Jutsus** — Hand-seal combos, chakra & stamina mechanics, elemental affinities, and customizable JSON balance definitions (`data/shinobi/jutsus/`).
- **7 Ninja Clan Bloodlines** — Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, and Wandering Shinobi.
- **3D Weapons & Tactical Gear** — Kunai, Shuriken, Fūma Shuriken, Hiraishin Kunai, Explosive Kunai, Samehada, Kusanagi, Kubikiribōchō, Gunbai Uchiwa, ANBU Tantō, headbands, and tactical armors.
- **World Generation & Missions** — 5 hidden villages, 5 iconic landmarks, rogue shinobi & boss encounters, and rank-based mission progression.
- **Zero External Mod Dependencies** — Built directly on NeoForge 26.3 with Java 25.

## Requirements

- **Minecraft:** `26.3`
- **Mod Loader:** NeoForge `26.3.0.83+`
- **Java:** Java `25`

## Installation

1. Install [NeoForge](https://neoforged.net/) for Minecraft 26.3.
2. Download `shinobi-1.0.0.jar` from [Releases](https://github.com/Shiin-0/Shinobi/releases).
3. Place the JAR file in your `.minecraft/mods/` folder and launch the game.

## Building from Source

```bash
./gradlew clean build test runGameTestServer --no-daemon
```

The playable JAR is generated in `build/libs/shinobi-<version>.jar`.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md), [Code of Conduct](CODE_OF_CONDUCT.md) and [Security Policy](SECURITY.md). Report bugs via [Issues](https://github.com/Shiin-0/Shinobi/issues/new/choose).

## License

Licensed under the [MIT License](LICENSE) — Copyright (c) 2026 Hamza Zengin.

> **Non-Affiliation IP Disclaimer:** Naruto, all Naruto characters, names, jutsu terminology, clans, and related intellectual property belong to Masashi Kishimoto, Shueisha, and Studio Pierrot. This fan-made Minecraft modification is not affiliated with, endorsed by, or sponsored by the original copyright holders, Mojang Studios, or Microsoft.
