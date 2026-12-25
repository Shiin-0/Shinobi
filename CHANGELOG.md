# Changelog

All notable changes to **Shinobi** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Fixed
- **Water→Wall Walking Transition, Stuck Icon & Reverse Wall-Jump:**
  - Reordered `WaterWalkAbility.applyMovementPhysics` so Wall Walking takes priority over Water Walking, allowing players standing on the water surface (`y ≈ 0.875–0.95`) to cling and climb 2+ block shore walls directly without `isInWater()` or `vy = 0` clamp blocking them.
  - Guaranteed `ACTIVELY_CLINGING_WALL` is cleared immediately when no valid wall is present (even over open water) and returned `null` from `getActiveWaterSurfaceY` while clinging so the 3D water ring and mini water icon never overlap with the wall icon.
  - Added `WaterWalkAbility.isEligibleForWallJump` / `isAboveSupportingSurface` (`0.35` block clearance) in both `DodgeInputHandler` and `ServerWallJumpPacket` so jumping at the base of a wall on ground or water climbs normally instead of firing a reverse wall-jump.
- **In-Game Config Screen 8-Language Translations:**
  - Added all 109 missing `shinobi.configuration.*` keys (screen title, client/server `.toml` sections, 14 category titles & tooltips, and 74 setting labels) across all 8 language files (`968` → `1077` keys exact parity).
  - Extended `scripts/check_lang.py` to automatically verify every `NarutoConfig.java` category and setting key exists in all 8 locales.

### Added
- **1.0.x Final QoL, Config & Compatibility Audit:**
  - Registered NeoForge's built-in `IConfigScreenFactory` (`ConfigurationScreen::new`) in `ShinobiClientMod` so `Mods → Shinobi → Config` opens in-game with localized labels.
  - Added server balance multipliers to `NarutoConfig.SERVER_CONFIG`: `jutsuDamageMultiplier` (`1.0`, `0.1–5.0`), `chakraRegenMultiplier` (`1.0`, `0.1–5.0`), and `staminaRegenMultiplier` (`1.0`, `0.1–5.0`), wired into `Ability.getDamage` and `ChakraStaminaLogic.tickRegen`.
  - Implemented `SimpleWaterloggedBlock` (`WATERLOGGED`) on `RotatableDecorativeBlock` (covering `ZabutonCushionBlock`, `Chabudai`, `Bonsai`, `Stone Lantern`, `Weapon Rack`, `Training Dummy`, `Mission Board` with per-part placement sync).
  - Organized `NINJA_WEAPONS_TAB` and `NARUTO_BLOCKS_TAB` into clear logical groups without dropping any registered item or block.
  - Added client-only `ShinobiTooltipHandler` (`ItemTooltipEvent`) with concise 1-line `tooltip.shinobi.*` hints for 9 interactive blocks/items across all 8 languages (`968` keys exact parity).
  - Cleared transient `DoubleJumpHelper`, `WaterWalkAbility`, `ShinobiWarningHud`, and `ShinobiTargetHudOverlay` state on death/respawn/logout.
  - Extended `scripts/check_data_json.py` with recipe → recipe-advancement parity verification (`102/102`) and added `FinalQolAndAuditTest`.
- **1.0.x Movement, HUD & Client Config Polish:**
  - Added stamina-based mid-air **Double Jump** (`DoubleJumpHelper`, `ServerDoubleJumpPacket`, configurable `doubleJumpEnabled` / `doubleJumpStaminaCost = 16.0`), edge-triggered `Space`, dedicated-server anti-kick grace, cloud puff + balanced leap sound, and ~0.5s flashing Stamina bar warning when low on stamina.
  - Added **Client Config** options in `NarutoConfig.CLIENT_CONFIG`: `mobHealthHudEnabled` (default `true`), `mobHealthHudPosition` (`TOP_LEFT` default / `TOP_CENTER`), and `movementStatusIconsEnabled` (default `true`).
  - Upgraded `ShinobiTargetHudOverlay` to a compact `124×26 px` Mob Health HUD supporting all `LivingEntity` targets within 16 blocks (block-occluded raycast, 0.3s fade-out, green→yellow→red bar), defaulting to `TOP_LEFT` with zero Boss Bar overlap and dynamic Boss Bar avoidance in `TOP_CENTER`.
  - Added two minimalist `14×14 px` movement status badges (Water Walk & Wall Walk) next to the Stamina bar when the toggle is active, highlighting the actively engaged surface.
  - Updated all 8 language files (`955` keys exact parity) and all 8 `02-movement-and-clones.md` in-game guide chapters.
- **Phase 4B — Multilingual In-Game Guide (8 Languages):**
  - Expanded `GuideRepository` to support all 8 locales (`en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) with auto-detection and cycling (#54).
  - Improved `ShinobiGuideScreen` with pixel-width truncation, adaptive sidebar height for GUI Scale 2/3/4, wrapped code blocks, clamped table widths, 8-locale toggle with tooltip (`naruto.gui.guide.lang_tooltip`), and live `{{key:...}}` keybind resolution (#54).
  - Rewrote and localized all 7 code-verified guide chapters across all 8 languages (`assets/shinobi/guide/<lang>/`, 952 translation keys parity) (#54).
- **Phase 3A — Japanese/Shinobi Building & Interior Blocks Palette:**
  - Added 11 pure vanilla-JSON architectural blocks (`kawara_tiles`, `kawara_stairs`, `kawara_slab`, `shikkui_plaster`, `shikkui_timber_wall` with X/Y/Z axes, `shoji_door`, `paper_lantern` ceiling/wall/floor waterloggable light 14, `chabudai_table`, sittable `zabuton_cushion`, `scroll_shelf`, and walk-through `noren_curtain`) with textures, 64×64 icons, recipes, advancements, loot tables, tags, 8-language keys, and GameTests (#39, #40).
- **Phase 2 — Suiton, Movement & Twin Tantō:**
  - Added Suiton Water Bullet projectile/ability, always-active NPC/clone water-walk surfacing, 360° wall walking, and single-item toggleable **Twin Tantō** with linked offhand combat (#37, #38).
- **Phase 1 — Weapons, Tactical Tools & Dispensers:**
  - Added 3D **Chakra Metal** ingot model, revised **Flash Bomb (Hikaridama)** with temporary light and 2-second blind overlay, fixed village headband emblems, and added Dispenser support for all 8 throwable ninja items (#33, #34, #35, #36).
- **Multiplayer, Combat & Ecosystem (PR #21–#32):**
  - Better Combat `weapon_attributes` for all 10 melee-capable weapons, `ShinobiCompat` optional-mod guard, Curios/Accessories tags, and privacy-safe `ShinobiTargetHudOverlay` (auto-hides with Jade/WTHIT) (#22, #31).
  - Persistent Squad system (`SquadSavedData`), `SquadTab`, friendly-fire toggle, and proximity-based shared missions (#31, #32).
  - Non-lethal 1v1 PvP duels & multiplayer Chūnin Exam duels (`/shinobi duel`) with arena boundary particle ring (#31, #32).
  - Shadow Clone parity, innate water walking, Strider-style water-surface pathfinding, Full-Eye Rinnegan refinement, stamina double-tap dodge (160 ms configurable), elemental synergies, wall jump/vault, synchronized clone combos, rank-scaled ambushes, tactical AI upgrades, village rations/ramen, and `MissionBoardBlock` in all 5 villages (#21–#30).
- **Documentation & Community Files:**
  - Added GitHub issue/PR templates, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, Dependabot, release note categories, and refreshed `README.md` / `README.tr.md`.

### Changed
- **Phase 3B & 3C — 5-Village Topology, Gates & Monumental Kage Buildings:**
  - Redesigned all 5 hidden villages (Konoha, Suna, Kiri, Kumo, Iwa) with unified road/gate topology, unique gate pools, monumental Kage buildings, biome-matched placement, crust-piercing foundations, trench bridging, flush no-jump stairs, L-railings, panoramic Kage offices, flipped Kage chair stairs, expanded `iwa_keep` 3rd floor, and bare street lamp post fixes (#41–#48, #51, #52).
- Updated `neoforge.mods.toml` description to reflect Phases 1–4B content.

### Audio & Localization
- **Phase 4A — Anime-Authentic & Realistic Foley Sound Overhaul:**
  - Created zero-dependency pure-Python DSP engine (`scripts/sound_dsp.py`) with white/pink/brown noise, static & swept biquad filters, Karplus-Strong & modal physical resonators, deterministic granular micro-transients, early reflections, equal-power seamless loops, and `-1.0 dBFS` Vorbis true-peak mastering (#53).
  - Re-synthesized all 54 mono 44.1 kHz OGG Vorbis (`-q 5`) files across `abilities/`, `weapons/`, `jutsu/`, and `boss/` (including original `chidori`, `rasengan`, and `clone_poof`) (#53).
  - Registered 5 new `NarutoSounds` events (`jutsu.water_bullet.cast`, `jutsu.water_bullet.impact`, `twin_tanto_draw`, `twin_tanto_sheathe`, `flash_bomb_detonate`) with server-side 3D playback, hybrid `sounds.json` variations, and 8-language subtitles (#53).
- Hardened `scripts/check_sounds.py` (bidirectional parity, orphan detection, mono Vorbis header validation, 8-lang subtitle coverage) and extended `scripts/check_lang.py` (BOM-free UTF-8, placeholder parity, guide UI & chapter parity) (#53, #54).

### Fixed
- Resolved `chakra_metal` mixed-atlas missing model and Flash Bomb zero-effect bugs (#34).
- Fixed always-active NPC water-walk surfacing and Twin Tantō OBJ/combat handling (#38).
- Cleared `ClientSquadState` on client logout to prevent stale squad UI across worlds/servers (#32).
- Completed native translations across all 8 languages (`en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) to exact 952-key parity (#32, #53, #54).
- Removed deleted `docs/banner.png` references from README files (#49, #50).
- Repository links now point to `Shiin-0/Shinobi`.

## [1.0.0] - 2026-12-08

### Added
- Initial clean-room release of **Shinobi** (`shinobi`) for Minecraft 26.3 NeoForge (Java 25).
- 48 data-driven jutsus with hand-seal combinations, chakra/stamina systems, and elemental progression.
- 7 ninja clan bloodlines (Uchiha, Hyūga, Uzumaki, Senju, Nara, Kaguya, Wandering Shinobi).
- 3D OBJ/MTL shinobi weapons, tactical armors, headbands, ANBU masks, and decorative blocks.
- World generation for 5 hidden villages and 5 landmarks, plus rank-based missions and rogue shinobi/boss encounters.
- Complete 8-language localization, clean procedural assets, and automated unit/GameTest suites.

[Unreleased]: https://github.com/Shiin-0/Shinobi/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/Shiin-0/Shinobi/releases/tag/v1.0.0
