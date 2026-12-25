# Changelog

All notable changes to **Shinobi** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.1.0] - 2026-12-25

### Added
- **Stage 1–2 Gameplay, Balance & Clan Passives (#60, #61):**
  - Global per-player FIFO Shadow Clone cap enforcement via `ShadowCloneTracker` and clean player cache resets on login/logout/respawn.
  - Element affinity bonus consistency, rebalanced `0–700` jutsu mastery threshold curve, and full 48/48 Java ↔ JSON jutsu definition parity verified by `scripts/balance_report.py --check-parity`.
  - **Hyūga** Gentle Fist unarmed damage bonus, jutsu multiplier, and cooldown-gated chakra drain passive; **Nara** stamina regeneration & cooldown passives.
- **1.0.x Final QoL, Config & Movement Polish (#58, #59):**
  - Registered NeoForge's built-in `IConfigScreenFactory` (`ConfigurationScreen::new`) with full 8-language `shinobi.configuration.*` localization (116 config keys).
  - Added server balance multipliers (`jutsuDamageMultiplier`, `chakraRegenMultiplier`, `staminaRegenMultiplier`) and stamina-based mid-air **Double Jump** with edge-triggered `Space` and anti-kick grace.
  - Added compact `124×26 px` Mob Health HUD (`ShinobiTargetHudOverlay`) with Boss Bar avoidance and minimalist Water/Wall Walk status badges next to the Stamina bar.
  - Added `SimpleWaterloggedBlock` (`WATERLOGGED`) support across decorative blocks, organized creative tabs, and concise `ShinobiTooltipHandler` hints.
- **Phases 1–4B Content, Villages, Audio & 8-Language Guide (#21–#54):**
  - 11 traditional Japanese/shinobi architectural blocks, Suiton Water Bullet, 360° wall walking & wall jump/vault, toggleable **Twin Tantō**, 3D Chakra Metal ingot, revised Flash Bomb (Hikaridama), and dispenser support for all 8 throwable ninja items.
  - Persistent Squad system (`SquadSavedData`), shared missions, non-lethal 1v1 PvP & Chūnin Exam duels (`/shinobi duel`), synchronized clone combos, and `MissionBoardBlock` across all 5 hidden villages.
  - Re-synthesized all 54 mono 44.1 kHz OGG Vorbis sound effects via `scripts/sound_dsp.py` with 8-language subtitles.
  - Rewrote all 7 code-verified in-game guide chapters across all 8 languages (`assets/shinobi/guide/<lang>/`).
- **Stage 5 — Optional External Mod Compatibility (#65):**
  - Added lazy, zero-dependency `CuriosSlotBridge`, `AccessoriesSlotBridge`, and central `ShinobiEquipmentBridge` with fast-path early returns and category-level anti-stacking (at most 1 Kage Hat bonus, single `max` head regen bonus, and `IShouldHideNameplate` support across vanilla + extra slots).
  - Added optional `compileOnly` **JEI 26.3** plugin (`compat/jei/ShinobiJeiPlugin`) with 8-language info pages (`jei.shinobi.info.*`) for jutsu scrolls (blank + 9 named), Chakra Paper, Summoning Contract Scroll, Clan Rebirth Scroll, Twin Tantō, Sealed Ammo Scroll, Kage Hats, and boss drops, while hiding internal `twin_tanto_offhand`.

### Changed
- **Server Config Migration (#60):** Switched `SERVER_CONFIG` to `ModConfig.Type.SYNCED` (`shinobi-synced.toml`) so server multipliers and rules sync reliably to clients in multiplayer.
- **5-Village Topology & Kage Buildings (#41–#52):** Redesigned Konoha, Suna, Kiri, Kumo, and Iwa with unified road/gate topology, biome-matched placement, crust-piercing foundations, and monumental Kage offices.
- **Localization & Guide Parity:** Expanded all 8 locales (`en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) to exact `1089`-key parity.

### Fixed
- **Water→Wall Walking & Anti-Kick Hardening (#59, #60):** Side-isolated (`isClientSide`) state maps, shared `isWalkableWaterFluid`, wall-walk priority over water surface, ledge-vault/wall-base clearance (`0.35` blocks), stuck icon prevention, and server-authoritative anti-kick forgiveness.
- **World Protection & Structure Audits (#60, #62):** Fixed `WorldProtectionHelper` controller resolution and cleared all warnings across 67 structure `.nbt` files (`check_structures.py`: 0 errors, 0 warnings).
- Resolved `chakra_metal` model issue, Flash Bomb zero-effect bug, NPC water-walk surfacing, Twin Tantō combat handling, and `ClientSquadState` logout cleanup (#32, #34, #38).

### Compatibility
- Added all 5 Kage hats (`kage_hat`, `kazekage_hat`, `mizukage_hat`, `raikage_hat`, `tsuchikage_hat`) to `data/curios/tags/item/head.json` and `data/accessories/tags/item/hat.json` (34 head/hat entries, full parity).
- Confirmed optional compatibility for **Better Combat**, **JEI** (`26.3`, `31.17.0.107`), **Curios**, **Accessories**, **Jade**, and **WTHIT**. EMI is deferred pending an official NeoForge 26.3 release.

### Technical
- **NBT Schema Versioning (#62):** Added `dataVersion = 1` stamping and non-mutating legacy `v0 → v1` migration in `NinjaDataSerializer`.
- **Clean JAR Packaging (#62):** Excluded `datagen/`, `gametest/`, and legacy markdown artifacts from release JARs.
- **Stage 4A & 4B Architecture Refactors (#63, #64):** Zero-behavior-change decomposition of `PlayerEvents`, `WaterWalkAbility`, `ShadowCloneEntity`, `UchihaGuardianBossEntity`, and `SageTrialBossEntity` into focused package-private helpers with dedicated unit tests.

## [1.0.0] - 2026-12-08

### Added
- Initial clean-room release of **Shinobi** (`shinobi`) for Minecraft 26.3 NeoForge (Java 25).
- 48 data-driven jutsus with hand-seal combinations, chakra/stamina systems, and elemental progression.
- 7 ninja clan bloodlines (Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Wandering Shinobi).
- 3D OBJ/MTL shinobi weapons, tactical armors, headbands, ANBU masks, and decorative blocks.
- World generation for 5 hidden villages and 5 landmarks, plus rank-based missions and rogue shinobi/boss encounters.
- Complete 8-language localization, clean procedural assets, and automated unit/GameTest suites.

[Unreleased]: https://github.com/Shiin-0/Shinobi/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/Shiin-0/Shinobi/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Shiin-0/Shinobi/releases/tag/v1.0.0
