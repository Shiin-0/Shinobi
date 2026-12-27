# Changelog

All notable changes to **Shinobi** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.1.1] - 2026-12-27

### Security & Multiplayer
- **Phase 1 — Multiplayer Security, Mixin Hardening & Persistence (#68):**
  - Enforced `ServerSecurityValidator.validateBasePacket(...)` in `ServerSquadActionPacket` so dead, spectator, or invalid players cannot execute squad actions.
  - Added server-wide `maxGlobalActiveClones` config (`default: 64`, `range: 8..512`, 8-locale i18n) with deterministic global FIFO eviction in `ShadowCloneTracker` (preserving decoy clone exemption and shutdown/logout cleanup).
  - Tracked Paper Bomb placer UUIDs via `PaperBombOwnerSavedData` (`NinjaCapabilityHandler.PAPER_BOMB_OWNERS`) and wired `TraceableEntity` resolution into `TripWireBlockMixin` / `PaperBombEntity` so claim/world-protection checks no longer pass a `null` actor.
  - Narrowed `ServerGamePacketListenerImplMixin#forceSendPlayerSupportBlocks` cancellation to active water/wall-walk support states only, and added vertical-rise/duration envelopes to Double Jump (30t) and Kawarimi (15t) anti-kick grace windows.
  - Tightened `LiquidBlockWalkMixin` and `LivingEntityWaterWalkMixin` entry guards around dive hold ticks (`DIVE_SHIFT_HOLD_TICKS`), depth thresholds, and `WaterWalkStateTracker` transitions.
  - Persisted `DynamicAmbushHandler` per-player cooldowns across restarts (`shinobi_last_ambush_tick` + `playerClone` copy + rollback-safe checks) and wired `PvpDuelManager.onServerStopping` into `ShinobiMod#onServerStopping`.

### Fixed
- **Phase 2 — Gameplay Rules, Rank Parity & Data-Driven Loot (#69):**
  - Enforced `canAccept()` rank checks in `SharedMissionHelper` when sharing missions (notifying skipped members across all 8 locales) and extended shared progress propagation across all `NinjaMission.TargetType` goals within `squadMissionShareRange` (64 blocks) without double-counting.
  - Aligned `NinjaRank.canRankUp()` with `getMissingRequirements()` for Academy → Genin stamina (`>= 100`).
  - Migrated `ChuninChampionEntity` and `AkatsukiNinjaEntity` drops from hardcoded `dropCustomDeathLoot` to data-driven JSON loot tables (`data/shinobi/loot_table/entities/chunin_champion.json`, `akatsuki_ninja.json`).
  - Added `sage_mode` to `JutsuUnlockRules` scroll-required set and aligned `SusanooRibcageAbility` Java fallback (`1.0f` → `0.35f`) with JSON parity.
- **Phase 3 — Client Guide, Reload Cache & Target HUD (#70):**
  - Enabled clickable Markdown links with viewport-clipped hitboxes, hover highlights, and `SoundEvents.UI_BUTTON_CLICK` in `ShinobiGuideScreen` backed by `GuideRepository.resolveChapterIndexByLink(...)`.
  - Wired `GuideRepository.clearCache()` into `NarutoRenderer#onResourceManagerReload` (F3+T / language switch).
  - Removed all vanilla boss bar reflection from `ShinobiTargetHudOverlay`, switching to official NeoForge 26.3 `RenderGuiEvent.Pre` and `CustomizeGuiOverlayEvent.BossEventProgress` events.
  - Removed the unused `ShinobiCompat.isEmiLoaded()` check and dead `EMI` constant (no official NeoForge 26.3 EMI artifact available).

### Changed & Balanced
- **Phase 4 — Jutsu Tuning, Legendary Economy & PvE Disruption (#71):**
  - Balanced `amaterasu` (`base_damage: 38.0 → 28.0`, effective `57.0 → 42.0`, `cooldown_ticks: 180 → 200`, `6.33 → 4.20 DPS`) in both JSON and Java fallback, updated `docs/JUTSU_BALANCE.md`, and added a rank-aware floor to `NinjaMasteryHelper` death penalty (`max(starting*, previousRank.required * 0.60)`).
  - Tightened `ore_chakra_metal` worldgen (`size: 7 → 5`, `count: 8 → 4`, `maxY: 112 → 64`).
  - Added non-craftable `shinobi:chakra_relic_core` catalyst (64×64 icon + 8-locale i18n) dropped by bosses (`uchiha_boss` / `sage_trial_boss` 100%, `chunin_champion` 50%, `akatsuki_ninja` 15%) and 5 landmark chests (20%), now required by 9 legendary weapon/armor recipes.
  - Added lightweight PvE chakra disruption (`applyChakraDisruption(+30t, 80t)`, cap `120t`, resist `20t`, damage multiplier `0.82f`) to `NinjaJutsuCooldowns` / `NinjaJutsuUser`, triggered by `SamehadaItem` hits and Hyūga unarmed passive.
  - Added `ClanLateGameScaling` for non-Uchiha ANBU/Kage bridge scaling (`nara` CD reduction, `shinobi`/`hyuga` cost discount, `hyuga` unarmed scaling, `kaguya` damage reduction).

### Refactored & Docs
- **Phase 5 — Modularization, Docs Sync & Hygiene (#72):**
  - Split `NarutoCommandHandlers` (`668 → 219` lines) into `ResourceProgressCommandHandlers`, `JutsuCommandHandlers`, and `MissionCommandHandlers`.
  - Modularized `NarutoConfig` (`697 → 233` lines) into `ServerPlayerConfigSection`, `ServerCombatWorldConfigSection`, `ServerSocialConfigSection`, and `ClientConfigSection` with full backward compatibility; updated `scripts/check_lang.py` to scan all `config/*.java` files.
  - Extracted `capabilities/data/TrackedMasteryMap` from `NinjaData` (`1351 → 1202` lines) and delegated remaining `resetData()` fields to sub-data helpers.
  - Extracted shared `AbstractShinobiBossEntity` base class for `UchihaGuardianBossEntity` (`749 → 657`) and `SageTrialBossEntity` (`730 → 639`).
  - Synced `docs/guide/06-komutlar-ayarlar-ve-sss.md` (`autoHideHud = false`, `hudFadeDelayTicks = 100`, `/shinobi mission abandon`, OP vs public commands, `maxGlobalActiveClones`), fixed stale Javadoc/comments in `KirinAbility`, `JutsuVisualEffectRenderer`, `NarutoRenderEvents`, and `RankExamDuelManager`, and added `LOGGER.warn(...)` to `Squad.fromNbt` UUID parse `catch` blocks.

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

[Unreleased]: https://github.com/Shiin-0/Shinobi/compare/v1.1.1...HEAD
[1.1.1]: https://github.com/Shiin-0/Shinobi/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/Shiin-0/Shinobi/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Shiin-0/Shinobi/releases/tag/v1.0.0
