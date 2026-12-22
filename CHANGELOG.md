# Changelog

All notable changes to **Shinobi** will be documented in this file.

## [Unreleased]

### Added
- **Phase 4A Anime-Authentic & Realistic Foley Sound Overhaul:**
  - Created shared zero-dependency pure-Python DSP engine (`scripts/sound_dsp.py`) with white/pink/brown noise, static & swept biquad filters, Karplus-Strong & modal physical resonators, deterministic granular micro-transients, early reflections, equal-power seamless loop builder, and `-1.0 dBFS` brickwall mastering.
  - Re-synthesized all 54 mono 44.1 kHz OGG Vorbis (`-q 5`) audio files across `abilities/`, `weapons/`, `jutsu/`, and `boss/` via `scripts/gen_core_sounds.py` and `scripts/gen_boss_sounds.py`, including original anime audio for `chidori`, `rasengan`, and `clone_poof`.
  - Added 5 new `NarutoSounds` events (`jutsu.water_bullet.cast`, `jutsu.water_bullet.impact`, `twin_tanto_draw`, `twin_tanto_sheathe`, `flash_bomb_detonate`) wired server-side into `WaterBulletAbility`, `WaterDragonAbility`, `WaterBulletEntity`, `NinjaJutsuAttackGoal`, `CloneComboCoordinator`, `TwinTantoItem`, and `FlashBombEntity`.
  - Added hybrid `.ogg` + pitch/volume variations in `sounds.json`, complete 8-language `shinobi.subtitle.*` translations, hardened `scripts/check_sounds.py` (bidirectional parity, orphan detection, mono Vorbis header validation, 8-lang subtitle parity), and unit/GameTest coverage.
- **Phase 3A Building & Interior Blocks Palette:**
  - Added 11 pure vanilla-JSON Japanese/shinobi architectural blocks (zero `BlockEntity`, zero `.obj`): `kawara_tiles`, `kawara_stairs`, `kawara_slab`, `shikkui_plaster`, `shikkui_timber_wall`, `shoji_door`, `paper_lantern` (ceiling/wall/floor + waterloggable, light 14), `chabudai_table`, `zabuton_cushion`, `scroll_shelf`, and `noren_curtain` (walk-through, no collision).
  - Added cohesive 16×16 textures, 64×64 GUI icons (`scripts/gen_phase3a_textures.py`), NeoForge 26.3 hybrid item models, survival crafting/stonecutting recipes, recipe advancements, loot tables, block/item tags (including `wooden_doors`/`doors` for NPC navigation), 8-language translations, and GameTest coverage.
- **Mod Ecosystem Compatibility:**
  - Better Combat `weapon_attributes` support for all 10 melee-capable shinobi weapons (#22).
  - Central optional-mod guard (`ShinobiCompat`) with zero external compile dependencies (#31).
  - Data-driven Curios/Accessories item tags (`head`/`hat` for 5 ANBU masks + 24 headbands, `belt` for 4 utility items) with `replace: false` (#31).
  - Built-in privacy-safe `ShinobiTargetHudOverlay` (auto-hides when Jade or WTHIT is loaded) (#31).
- **Multiplayer Squad System & Shared Missions:**
  - Persistent compressed-NBT Squad storage (`SquadSavedData`), `SquadManager`, `ServerSquadActionPacket`/`ClientSquadSyncPacket` (protocol version `3`), `SquadHudOverlay`, and 5th `SquadTab` in `NinjaMenuScreen` (#31).
  - In-GUI player invite `EditBox` + **Invite** button and per-member **Kick (`✕`)** buttons for squad leaders.
  - Squad friendly-fire protection covering direct attacks, projectiles, `OwnableEntity`, and `ShadowCloneEntity` (overridden during active PvP duels; toggleable by leader) (#31).
  - Proximity-based shared mission progress (`squadMissionShareRange`, default 64 blocks) with per-player cooldowns and **Share w/ Squad** button in `MissionsTab` (#31).
- **PvP & Multiplayer Chūnin Exam Duels:**
  - Non-lethal 1v1 arena duels (`/shinobi duel challenge|accept|decline|forfeit`) ending at 1 HP with no item loss, countdown, arena radius enforcement, and timeout HP% winner (#31).
  - Multiplayer Genin vs. Genin Chūnin Exam duels (`/shinobi duel exam <player>`) with solo NPC fallback preserved (#31).
  - Visual per-duelist particle ring marking the PvP duel arena boundary (gold; turns red within 4 blocks of the edge or out of bounds).
- **Gameplay, AI & Visuals (PR #21–#30):**
  - Shadow Clone parity, innate water walking, Strider-style water-surface pathfinding, and Sage particle parity (#21, #24, #26).
  - Full-Eye Rinnegan rendering refinement (#21, #23, #25).
  - In-game Mod Guide (`ShinobiGuideScreen`) bundling TR/EN Markdown docs (#21).
  - Stamina-based double-tap dodge (160ms configurable window), elemental synergies, wall jump/vault, and combat juice (#27, #28).
  - Synchronized clone combos, rank-scaled ambushes, promotion exam duels, village rations/ramen (#28).
  - Tactical clone & mob AI upgrades with predictive lead aiming, windup strafing, and ally line-of-fire checks (#29).
  - `MissionBoardBlock` placed in all 5 hidden villages, persisted ration cooldown, and updated ramen tooltips (#30).
- GitHub issue/PR templates, CONTRIBUTING, Code of Conduct, Dependabot, release note categories, and English quick guide.

### Fixed
- Cleared `ClientSquadState` on client logout to prevent stale squad HUD/UI cache across worlds and servers.
- Completed native translations for all 64 `shinobi.target.*`, `shinobi.squad.*`, and `shinobi.duel.*` localization keys across `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, and `ru_ru` (929 keys exact parity across all 8 languages).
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
