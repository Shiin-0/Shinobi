# Changelog

All notable changes to **Shinobi** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.5.1] - 2026-12-31

### Bug Fixes & Gameplay UX
- **Chakra Paper Randomness & Elemental Feedback (#124):** Fixed `ChakraNatureLogic` so first-time Chakra Paper discovery assigns uniformly across all 5 base elements (`FIRE`, `WATER`, `WIND`, `EARTH`, `LIGHTNING`, 20% each) instead of deterministically hashing UUIDs, while preserving existing clan/re-test behavior. Added distinct vanilla particle and sound feedback for each element on server use.
- **Shift-Collapsible Tooltips (#124):** Centralized `[Shift]` detail folding in `ShinobiTooltipHandler` for items with 3+ detail lines while leaving compact 1–2 line tooltips untouched.
- **First-Join Onboarding Hint (#124):** Added a one-time single-line login hint using dynamic `Component.keybind` references and a save-compatible `onboardingHintShown` flag (legacy progressed saves default to `true`).
- **Concise System Messaging & Per-Key 3s Throttle (#125):** Added `NotificationCategory` (`CRITICAL`, `ROUTINE_ACTION_BAR`, `AMBIENT_HINT`), `NotificationThrottle` (independent per-player, per-key `3000 ms` suppression with `CRITICAL` bypass), and dedicated-server-safe `ClientConfigSection` `MessageVerbosity` (`NORMAL` / `MINIMAL`, filtered client-side in `ClientPayloadHandler`). Routed routine jutsu/validation/clan-lock alerts to `ShinobiWarningHud` via `ShinobiWarningSender.sendRoutine(...)`, shortened verbose warning keys across all 8 locales (`1355 → 1356` keys, preserving all `%s` placeholders), and wired throttle cache cleanup into logout and server-stop hooks.

### Performance & Stability
- **Static Cache Lifecycle Cleanup (#119, #125):** Wired `ValleyArenaManager`, `RankExamDuelManager`, `TwinTantoLifecycleHandler`, `ChakraReceiverRodItem`, and `NotificationThrottle` static caches into centralized logout and server-stop cleanup (`PlayerEvents.clearAllPlayerCaches()` / `onPlayerLoggedOut()` / `ShinobiClientMod.onClientLoggingOut()`).
- **Anti-Kick & Mixin Hardening (#119):** Tightened `WaterWalkAbility` and `ServerGamePacketListenerImplMixin` fly-kick reset guards against edge-case states.
- **Modular Render Layer & Allocation Reduction (#120):** Split `JutsuVisualEffectRenderer` into 4 focused sub-renderers with O(1) dispatch (`955 → 337` lines), extracted `ShinobiModelLayers`, removed no-op `playerRenderEvent`, and eliminated redundant per-frame allocations.

### Architecture, Tests & Tooling
- **Bingo Hunt Decomposition & Deeper GameTests (#121):** Split `BingoHuntManager` into `BingoHuntState`, `BingoCompassHelper`, and `BingoEncounterHelper` (`877 → 387` lines) while keeping public API and tick interval intact; moved and deepened 4 deterministic GameTests into `EndgameAndBingoGameTests`.
- **CI Lock & Test Coverage (#119, #121, #124, #125):** Locked `scripts/checks/check_structures.py` into `build.gradle`'s `checkAllAssets` task and added unit tests covering lifecycle cleanup, notification throttling, and localization parity.
- **Repository Hygiene & Process Locks (#122):** Removed 11 one-off `gen_v14_*`/`gen_v15_*` generator scripts, moved `sync_lang_keys.py` into `scripts/tools/`, moved `AkatsukiLeaderModel` into `client/model/entity/`, renamed `Phase1StabilityLifecycleTest` to `StabilityLifecycleTest`, cleaned legacy `Naruto` Javadoc comments, and updated `CONTRIBUTING.md`, `SECURITY.md`, `scripts/README.md`, and `AGENTS.md`.
- **Minimalist README Showcase (#123):** Redesigned `README.md` and `README.tr.md` with compact badges, a Mermaid architecture diagram, and collapsible `<details>` sections.

## [1.5.0] - 2026-12-31

### Added
- **Active Bingo Hunt System (`BingoHuntManager`, `BingoTargetDefinition`, `BingoTargetDataManager`, #105):**
  - Added 6 data-driven S-Rank rogue targets (`data/shinobi/bingo_targets/*.json`) spanning `JONIN`, `ANBU`, and `KAGE` tiers with TPS-friendly lazy proximity spawning (`180–320` blocks), `BingoBookItem` 8-direction compass pulse (`40t` anti-spam), `24000t` timeout cleanup, squad contribution sharing (`>= 20.0F` damage or final hit within `64m`), and OP Level 2 `/shinobi bingo <status|assign|clear|complete>`.
  - Connected the v1.3 `DEFEND_VILLAGE` Wave 3 leader hook to grant bonus intel (`+6000t` hunt time + coordinate hint) to active Bingo hunters.
  - Added `shinobi:crimson_seal_fragment` and `shinobi:crimson_summoning_seal` with sharp `16×16` RGBA textures, MC 26.3 item models, and 8-locale tooltips (plus a localized tooltip for `shinobi:chakra_relic_core`).
- **Valley of the End Monument & Arena (`valley_of_the_end`, `ValleyAltarBlock`, `ValleyArenaManager`, #106, #110, #111):**
  - Added the modular `valley_of_the_end` monument with twin carved stone shinobi statues, rear waterfall cliff, seamless `minecraft:water[level=0]` battle river, indestructible `shinobi:valley_altar` summoning altar (`ACTIVE` light `7 → 14`), `±48m` arena anti-grief protection, `6000t` arena cooldown, and OP Level 2 `/shinobi arena <status|reset>`.
  - Matched `valley_of_the_end` placement to vanilla Stronghold rarity (`minecraft:concentric_rings`: `distance: 32`, `spread: 3`, `count: 128`) and rebalanced `shinobi_villages` (`46/20`) and `shinobi_landmarks` (`52/22`).
  - Added `shinobi:valley_seal_map` (`HONORED+` Sensei trade, `200`-chunk search radius) turning into a marked `FILLED_MAP`.
- **3-Phase Akatsuki Leader Boss (`AkatsukiLeaderBossEntity`, #107, #108, #109, #111, #114):**
  - `1000..1750` scaled HP, `12.0` Armor, `6.0` Toughness, `0.85` Knockback Resistance, `135.0` single-hit cap, forced `66%/33%` phase locks (`40t` shield), active water walking, deterministic stuck recovery, zero block griefing, arena leash/reset, high-contrast `ServerBossEvent` bar, and 3 original mono 44.1 kHz `.ogg` boss sounds (`57` `SoundEvent`s / `62` `.ogg` files).
  - Phase 1: Chakra rod volley + telegraphed `Shinra` push (`14t` telegraph). Phase 2: Direct guided `Banshō Ten'in` pull combos + 5-rod fan volley. Phase 3: Interruptible `Chibaku Tensei` planetary collapse (`>= 90` total damage on either boss or airborne core cancels slam and stuns `40t`).
  - Guaranteed loot table (`1× chakra_relic_core`, `50/50` `chakra_receiver_rod` or `akatsuki_leader_cloak`, emeralds & `chakra_metal`) plus anti-AFK (`>= 50.0F` damage or final hit within `64m`) **`+100` reputation across all 5 villages**.
- **Endgame Signature Rewards (#108, #109, #111):**
  - **`shinobi:chakra_receiver_rod`:** Single-piece `neoforge:obj` S-Rank weapon with Better Combat katana preset and chakra-disrupting passive (`-14 CP` + `Slowness I` on PvP, `Weakness I` + `Slowness I` on PvE, `40t` target CD); strictly forbidden in villager/Sensei trades.
  - **`shinobi:akatsuki_leader_cloak`:** Endgame cloak with valid MC 26.3 `EquipmentAsset` humanoid texture (`+12%` max chakra, `+15%` knockback resistance, `-6%` jutsu CP efficiency); strictly forbidden in villager/Sensei trades.
- **3 New Rinnegan Deva Path Player Jutsus (`53 → 56` abilities, #112, #113, #114, #115, #116, #117):**
  - **`shinra`:** Non-destructive tactical repulsion (`7.5 → 11.5m`, `10.0` base damage, `1.35 → 1.85` push speed, `1.25× → 1.65×` enemy projectile reflection, `45 CP / 5 SP / 140t` CD) with smooth shock ring and ultra-translucent air dome.
  - **`bansho_tenin`:** Guided `10`-tick pull (`22 → 34m`, `2 → 4` secondary targets within `3 → 5m`, `14.0` base damage, `Slowness II` / `Weakness I` `30 → 48t`, `55 CP / 8 SP / 160t` CD) with axis-aligned tapering indigo pull rings (no bowling ball sphere).
  - **`chibaku_tensei`:** Kage ultimate (`160 CP / 25 SP / 580t` CD, `78.0` base damage = `3×8.0 + 54.0`) with a massive hybrid T1–T5 real-block meteor (`3.0m → 7.5m` radius = `6m → 15m` diameter, `+12m → +16m` rise), synced `138t` lifecycle (exact `t=110` impact + `ClientCameraShakePacket` + `28t` eased burst fade), optional `chibakuBreakBlocks` server config (`default: false`; boss never breaks blocks), contiguous radial Stage 2 peel, and 360° 4-quadrant symmetric 5-shell crater (`6m → 14m` radius, `4 → 9` depth, flag `18` inner shells, zero `ItemEntity` drops).
  - Enforced `100t` (`5s`) shared Deva Path lockout (`DevaPathLockoutHelper`) across `shinra`, `bansho_tenin`, `shinra_tensei`, and `chibaku_tensei`, and strict post-Rinnegan prerequisite ladder: `KAGE` + `rinnegan` → (`shinra`, `bansho_tenin`) → `shinra_tensei` → `chibaku_tensei`.
- **5 New Advancements & Full 8-Locale Parity:** Added `bingo_hunt_complete`, `craft_crimson_summoning_seal`, `discover_valley_of_the_end`, `defeat_akatsuki_leader`, and `interrupt_chibaku`; synced all 8 locales (`1353` keys) and 8 in-game guide chapters.

### Changed
- **Full `56/56` T1–T5 Mastery Scaling (#115):** Added monotonic mastery scaling helpers to the new Deva Path jutsus and previously fixed-stat abilities (`BrackenDanceAbility`, `FourVioletFlamesAbility`, `ShadowSewingAbility`, `EightTrigrams64PalmsAbility`, `ByakuganAbility`, `WoodGolemAbility`).
- **Naming Standardization (#114):** Standardized standalone `"Chibaku"` strings across all 8 locales to **`"Chibaku Tensei"`** and replaced raw `shinobi:...` IDs in `JutsuCommandHandlers` with localized `Component.translatable(...)`.
- **Removed `PathEcho` (#114):** Completely removed `PathEchoEntity`, `PathEchoRenderer`, `path_echo.png`, `entity.shinobi.path_echo`, and generator/doc residue in favor of direct Phase II gravity combos.

### Fixed
- **Push/Pull Physics (#114):** Applied damage before velocity with `needsSync = true` and ground-friction lift so `Shinra`, `Banshō Ten'in`, and `Chibaku Tensei` reliably move targets.
- **Boss Visuals, Water Walk & Arena Lake (#109, #111):** Fixed `AkatsukiLeaderModel` UV alignment, lowered collar, natural rod grip, smooth orbiting spheres, water walk, stuck recovery, missing `akatsuki_leader_cloak` equipment texture, and Valley lake jigsaw `final_state="minecraft:water"`.
- **Chibaku Tensei Polish & Daylight Shading (#116, #117):** Fixed half-circle crater cutoff, checkerboard `1×1` holes, `0.5s` early disappearance, floating crater grass/flowers/snow (cleared silently with flag `18`), widened debris camera cull (`2.0m / 3.0m`), switched inner meteor sphere to neutral rock texture `TEX_STONE_SPIKES` with natural daylight biome tones and directional sunlit top / shaded bottom vertex shading (`SmoothMeshHelper.renderDirectionalSphere`).

### Performance
- **Zero-Allocation Chibaku Renderer & Shell Carving (#116):** Replaced per-frame allocations with precomputed static `float[]` tables, capped real `BlockState` draw calls (`32` shell + `24` spiral debris), sampled biome surface palette once at cast time, and carved crater shells across 5 ticks using `Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE` (flag `18`) with zero `ItemEntity` drops.

## [1.4.0] - 2026-12-30

### Added
- **Clan Endgame Parity — 5 New Non-Uchiha Kage Jutsus (48 → 53 abilities):**
  - **Hyūga — `eight_trigrams_64_palms` (*Hakke Rokujūyon Shō*, #94, #97):** 6-wave rhythmic Gentle Fist sequence (`~2.9s`, `8.0m` radius, `52.0` base piercing damage, `85 CP` PvP chakra burn, `130 CP / 20 SP / 440t` CD) with a multi-layered 3D Bagua circle (`256×256` texture) and expanding shock rings.
  - **Nara — `shadow_sewing` (*Kage Nui*, #94, #97):** 2-stage piercing shadow execution (`20.0m`, up to `8` targets, `28.0 + 22.0 = 50.0` base damage, `×1.30` combo finisher on slowed/possessed targets using a pre-cast snapshot, `120 CP / 400t` CD) with branching 3D shadow needles (`64×64` texture).
  - **Senju — `wood_golem` (*Mokujin*, #99):** Kage `TOGGLE` armor shell (`135 CP / 15 SP`, `1.35 CP/t` drain, `480t` CD) with `6.0m` awakening shock (`14.0`), `Resistance II` + `+20%` mitigation + `+0.80` knockback resistance, `+6.5` melee bonus with `25t` sustain cooldown (`+1.5 HP`), periodic `55t` root pulse (`12.0`), Susanoo mutual exclusion, and 3D `WoodGolemLayer` (`128×128` texture).
  - **Uzumaki — `four_violet_flames` (*Shishienjin*, #99):** 10-second `±8.0m` 3-stage bidirectional seal barrier (`140 CP / 15 SP / 520t` CD, `12.0 + 7×4.0 + 16.0 = 56.0` base damage, `15t` wall-bounce cooldown, `×1.60` ally passive chakra regen sanctuary) with ornate 4-pillar 3D `FourVioletFlamesModel` (`256×256` texture).
  - **Kaguya — `bracken_dance` (*Sawarabi no Mai*, #101, #102):** 6-second `9.0m` 3-stage bone forest (`135 CP / 20 SP / 460t` CD, `22.0 + 5×4.5 + 13.5 = 58.0` base damage, owner `Speed II` + `+5.0` `BoneSword` / Kaguya melee synergy) with 3-stage tapered 3D bone spires (`256×256` texture).
- **Audio & Localization:** Added 5 original mono 44.1 kHz `.ogg` jutsu sounds (`54` `SoundEvent`s / `59` `.ogg` files) and brought all 8 locales (`en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`) to **`1248`-key parity**.
- **Developer Tooling:** Added `AGENTS.md`, `.rgignore`, and `scripts/sync_lang_keys.py` to streamline maintenance and lang synchronization.

### Changed & Improved
- **5-Tier Apex Jutsu Rebalance & PvP Scaling (#98):** Standardized Elit Jonin, ANBU, Kage, apex `TOGGLE`, and Forbidden (`eight_gates_death`) power budgets with centralized `JutsuCombatHelper.scalePvpDamage` soft-caps (PvE 100%) and `resetInvulnerableTime` multi-hit fixes; updated `docs/JUTSU_BALANCE.md`.
- **Chakra Metal Ore Moved to Diamond Depth (#103):** Updated `ore_chakra_metal` worldgen to `Y = -64..16` (triangle distribution in deepslate, `count: 6`, `discard_chance_on_air_exposure: 0.5`, verified `mineable/pickaxe`, `needs_iron_tool`, `Silk Touch` + `Fortune` loot tables) and synced `04-weapons-equipment-crafting.md` across all 8 in-game guide locales.
- **Architectural Refactors (#95, #96):** Split `NinjaData`, `JutsuTab`, `StructureFoundationBuilder`, `AnchoredJigsawStructure`, `VillageDefenseManager`, and large worldgen audit tests into focused helper classes while keeping public facades intact.

### Fixed
- **Wide-Area 3D Frustum Culling & Model Polish (#100, #102):** Overrode `JutsuVisualEffectRenderer#getBoundingBoxForCulling(entity, partialTick)` with expanded AABBs for `FourVioletFlames` (`±9.5m`), `EightTrigrams64Palms` (`±9.0m`), `ShadowSewing` (caster-target union), and `BrackenDance` (`±10.5m`); added barrier collapse shrink/fade, pillar base plinths, roof center seal, and `WoodGolemModel` silhouette polish.
- **`BrackenDance` Inverted Y-Axis (#102):** Fixed missing X/Y sign inversion in `JutsuVisualEffectRenderer` so bone spires rise skyward (`+Y`) instead of growing underground; cleanly removed experimental `guiding_thunder` (zero residue).
- **`ShadowSewing` Chakra Refund Exploit (#103):** Fixed over-refunding undiscounted base cost (`120 CP`) instead of actual deducted `getFinalChakraCost(...)` on empty casts via `Ability.refundActualChakraCost`, and added creative-mode (`instabuild`) refund guards across `ShadowSewing`, `Kawarimi`, and `Hiraishin`.
- **Jutsu Tree Free 2D Pan & Sensei Unlock Checks (#93, #103):** Enabled both left-click drag (`>= 5 px` threshold; `< 5 px` selects node) and immediate middle-click (`button == 2`) drag panning in `JutsuTab` / `JutsuTreeViewport`, fixed drag delta consistency, added `NinjaMenuScreen.removed()` cleanup, and fixed Sensei training unlock checks.

## [1.3.0] - 2026-12-28

### Added
- **Phase 1 — 5-Village Reputation System, Region Detection & Entry Banner (#82):**
  - Added single-source-of-truth `ShinobiVillage` (`KONOHA`, `SUNA`, `KIRI`, `KUMO`, `IWA`) and 5-tier `VillageReputationTier` (`HOSTILE`, `OUTSIDER`, `ALLY`, `HONORED`, `HERO`) with persistent `-100..+1000` player scores (without altering `NinjaData` 33-bit/5-bit sync masks or `dataVersion = 1`).
  - Added `VillageRegionHelper` (`StructureManager` + 32-block defense buffer), anti-farm `VillageReputationTracker` (6000t defense-kill cap `+60`, 40t attack debounce, Rogue/Akatsuki recovery path), self-only `ClientVillageReputationSyncPacket` & `ClientVillageEntryPacket`, minimalist `VillageEntryBannerHud` with `showVillageEntryBanner` client config (`default: true`), `ProfileTab` village standing strip, and OP Level 2 `/shinobi reputation <player> <village> <get|set|add> [amount]`.
- **Phase 3 — `VillageSenseiEntity`, 5 Village Skins & Legacy World Support (#84):**
  - Added `VillageSenseiEntity` (`shinobi:village_sensei`) and `village_sensei_spawn_egg` with 5 unique 64×64 Sensei skins, plaza anchoring (`homeRadius = 12`), elemental jutsu defense with zero block griefing, `-25`/`-80` reputation penalties, `VillageMissionBoardPostProcessor` placement in all 5 newly generated villages, and `VillageSenseiAnchorHelper` safe recovery for legacy worlds.
- **Phase 4 — Custom `SenseiScreen`, Data-Driven Trades & Elemental Mastery Training (#85):**
  - Added dark-minimalist 2-tab `SenseiScreen` (Supply + Training) driven by reloadable `data/shinobi/sensei_trades/{konoha,suna,kiri,kumo,iwa}.json` with strict forbidden-item guards (no legendary weapons/armor, Kage hats, `clan_rebirth_scroll`, S-rank boss scrolls, or boss catalysts).
  - Added `SenseiTrainingHelper` with game-day capped (`2` sessions per `24000t`) diminishing-return mastery XP, **`+25%` village element synergy**, and server-authoritative `ClientOpenSenseiScreenPacket` / `ServerSenseiActionPacket`.
- **Phase 5 — 3-Wave `DEFEND_VILLAGE` Event & Squad Sharing (#86):**
  - Added `NinjaMission.TargetType.DEFEND_VILLAGE` and `data/shinobi/missions/c_rank_village_defense.json` (C-Rank, `GENIN+`, `150` XP, `8× emerald` + `1× ichiraku_ramen`).
  - Added `VillageDefenseManager` with participant- and rank-scaled 3-wave raids (Wave 3: Rogue Captain or `JONIN+` Akatsuki vanguard), `ServerBossEvent` progress bar, `Glowing` hint on last 2 raiders, `18000t` village cooldown, `6000t` wave timeout, 15s out-of-range abort, anti-AFK contribution threshold (`>= 1` kill or `>= 20.0F` damage), `+65`/`+90` victory reputation, Sensei/guard/civilian coordination, `WorldProtectionHelper` raider anti-grief, `ServerSenseiActionPacket.Action.START_DEFENSE`, and a v1.5 `DefenseLeaderSpawnListener` hook.
- **OP Level 2 Admin Utility Commands (#90):**
  - Added `AdminUtilityCommandHandlers` providing `/shinobi nature <player> <get|set|reset> [element]`, `/shinobi contract <player> <get|set|reset> [ninken|toad|snake|slug]`, `/shinobi cooldown clear <player> [all|jutsu|mission|ambush|training]`, and `/shinobi defense <status|stop|clearcooldown> [village]`.

### Changed & Improved
- **Phase 2 — Village NPC Visuals, Data-Driven Trades & Living Routines (#83):**
  - Regenerated 21 crisp 64×64 village NPC skins (`VariantShinobiMobRenderer`), added `VillagerRole` (`SUPPLIER`, `ARTISAN`, `CIVILIAN`) and `NinjaRankVariant` (`CHUNIN`, `JONIN`) with visible weapons (`0.0F` drop chance).
  - Migrated villager trades to reloadable `data/shinobi/villager_trades/*.json` (`VillagerTradeDataManager`) with reputation discounts (`HONORED` `-10%`, `HERO` `-20%`, `HOSTILE` refused).
  - Added `homePos`/`homeRadius` anchoring, cooldown-gated `VillagePopulationManager` (`8–12` villagers, `4–6` ninjas), `VillageNpcRoutineGoals` (daytime `TrainingDummyBlock` practice, nighttime indoor shelter), 28m Guard Alert, village elemental jutsu profiles, and village anti-grief.
- **Phase 6 — Visual/Audio Polish, HUD Stacking & 8-Language Guide (#87):**
  - Added element-specific 12-particle synergy ring + `ShinobiSounds.SEAL_A` on Sensei synergy training, polished reputation tier-up / `HOSTILE` tier-down audio cues, and added boss-bar-aware stacking helpers in `ElementalComboHud` and `VillageEntryBannerHud`.
  - Updated `05-world-villages-bosses.md` and `07-tips-and-audio.md` across all 8 in-game guide locales (preserving 7 chapters with zero orphan `.md` files) plus `docs/guide/05-dunya-yapilar-ve-bosslar.md` and `docs/guide/06-komutlar-ayarlar-ve-sss.md`.
  - Expanded all 8 language files to **`1231`-key parity** (`120` config keys) and `16` mission JSON definitions.
- **`JutsuTab` Tree Zoom & Free 2D Pan (#91):**
  - Added pure `JutsuTreeViewport` helper with cursor-anchored multiplicative scroll zoom (`×1.12`, `50%–165%`), free left-click-drag 2D pan (`5px` click-vs-drag threshold), 60px edge margins, and compact bottom-right `[- | 100% | +]` reset controls.

### Fixed
- **Leap & Kawarimi First-Person Orb (#89):** Removed stray `RasenganSphereModel` orb rendering for hand-seal rhythm in `FirstPersonJutsuRenderer`, normalized namespaced ability IDs in `HandSealRhythmProfile`, and guarded `hand_seal_spark` packets in `ServerAbilityActivatePacket`.
- **`/shinobi` Command Audit (#90):** Added `RANK_SUGGESTIONS` and dynamic `MISSION_SUGGESTIONS` tab-completion, full cleanup in `/shinobi reset` (5-village reputation + S2C sync, Sensei training, ambush cooldown, clones, Hiraishin markers, full sync), `clanLocked` sync and equipped-slot cleanup on clan/jutsu lock, max chakra/stamina clamping, mission village source tracking, and `PvpDuelManager` dead/spectator + active village defense guards.
- **Village Reputation Sync & NPC Interaction (#91):** Cleared active guard/Sensei aggro immediately when reputation becomes non-hostile (`VillageReputationService#clearVillageAggroForPlayer`), added `MAIN_HAND` guard + stale `tradingPlayer` cleanup + `SUCCESS_SERVER` return in `ShinobiVillagerEntity`, and restored `VillageAssigned` + region fallback in `VillageSenseiEntity`.

## [1.2.0] - 2026-12-27

### Added
- **Phase 1 — Data-Driven Visual Jutsu Tree in `JutsuTab` (#77):**
  - Replaced the flat paginated jutsu list with a minimalist dark-themed visual node tree covering 100% of registered abilities (`48/48`) across 3 categories (`Elemental`, `Clan`, `Core & Special`).
  - Added pure, headless-testable tree model & DAG layout (`JutsuTreeCategory`, `JutsuTreeNode`, `JutsuTreeEdge`, `JutsuTreeLayout`, `JutsuTreeModel`, `NodeVisualState`) with non-overlapping placement, scissor clipping, drag-pan/scroll, prerequisite edges (`M150`/`MS`), T1–T5 mastery indicators, clan filter (`My Clan / All Clans`), and 8-slot quick loadout assignment/removal.
  - Exposed read-only metadata helpers in `JutsuUnlockRules` (`getEffectiveRequiredClanPath`, `isEffectivelyScrollRequired`) without changing unlock runtime behavior.
  - Added `JutsuTreeLayoutTest` verifying full coverage, DAG acyclicity, zero overlap, clan ordering/filtering, node visual states, and viewport hitbox clamping.
- **Phase 2 — Elemental Combo HUD Feedback, Effects & Anti-Farm Rewards (#78):**
  - Unified all 8 elemental synergies (`ELECTROCUTION`, `GROUNDING`, `FLAME_TEMPEST`, `MOLTEN_IMPACT`, `STEAM_BURST`, `GALE_SURGE`, `MUD_QUAGMIRE`, `ASH_DETONATION`) under `ElementalComboType`.
  - Added `ElementalComboRewards` with an 80-tick (4s) per-player/per-combo anti-farm cooldown: enemy hits grant `+5.0F` Chakra XP and `+2` mastery; environmental triggers grant `+1.5F` Chakra XP only. Cleaned up on logout and server stop.
  - Added S2C `ClientElementalComboPacket` (`PROTOCOL_VERSION = "3"` preserved), minimalist top-center `ElementalComboHud` (monotonic `System.nanoTime()` fade, `TOP_CENTER` target HUD avoidance, replaces redundant actionbar combo text), combo-specific particle bursts & layered existing sounds, and `showElementalComboHud` client config (`default: true`).
  - Added `ElementalComboFeedbackTest` covering catalog integrity, anti-farm cooldowns, codec round-trips, and HUD lifecycle.
- **Phase 3 — Tactical Synergy Passives for All 4 Summoning Contracts (#79):**
  - Added leak-safe `SummonSynergyHelper` centralizing durations, caps, owner isolation, non-stacking duration refresh, and entity/player/server cleanup.
  - **Toad (`toad`):** Toad Slam applies `TOAD_OIL` (120t); consumed once by owner's fire attacks for `+25%` bonus damage (capped at `+8.0F`) + `60t` ignition.
  - **Snake (`snake`):** Venomous Strike applies `SNAKE_VENOM` (100t); owner's direct melee/weapon hits deal `×1.18`.
  - **Slug (`slug`):** Heal Pulse restores `+8.0F` Chakra to owner (`+5.0F` nearby squad allies) and grants `80t` of `×1.25` passive chakra regen via `ChakraStaminaLogic`.
  - **Ninken (`ninken`):** Strikes apply `NINKEN_MARK` (120t) + `MobEffects.GLOWING` (120t) for `×1.15` damage from owner/clones/summons.
  - Added `SummonSynergyTest` covering all 4 synergies, caps, ownership isolation, expiry, and cleanup.
- **Phase 4 — Zero-Lag Hand-Seal Rhythm Pulse & Client Setting (#80):**
  - Added pure `HandSealRhythmProfile` mapping abilities deterministically to 0 (`leap`/`water_walk`), 1 (`kawarimi`, basic dōjutsu, channels), 2 (standard Genin/Chunin), or 3 (Jonin–Kage signatures) beats with smart fallback for future abilities.
  - Reused `HandSealRhythmProfile` inside `ServerAbilityActivatePacket#playQuickHandSealSequence` (eliminating duplicate seal sounds) and added monotonic `HandSealRhythmManager` driving a subtle non-obstructing chakra pulse in `FirstPersonJutsuRenderer` via existing `hand_seal_spark` (`PROTOCOL_VERSION = "3"` preserved).
  - Added `enableHandSealRhythm` client config (`default: true`) and `HandSealRhythmTest`.

### Changed & Improved
- Expanded all 8 language files (`de_de`, `en_us`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`, `tr_tr`) to exact **`1130`-key parity** (`119` config i18n keys), including all tree labels, combo HUD/effect keys, summon synergy tooltips on `SummoningContractScrollItem`, and new client config options.
- Updated `03-clans-dojutsu-jutsus.md` and `07-tips-and-audio.md` across all 8 in-game guide locales (preserving the 7-chapter structure with zero orphan `.md` files) and synced `docs/guide/03-jutsular-ve-savas.md` and `docs/guide/06-komutlar-ayarlar-ve-sss.md` (#80).

### Refactored & Chore
- Reorganized repository scripts and cleaned up repo hygiene (#74).
- Standardized remaining `Naruto*` class names to `Shinobi*` and documented architecture (#75).
- Split `ShinobiModGameTests` into domain-focused GameTest classes (#76).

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

[Unreleased]: https://github.com/Shiin-0/Shinobi/compare/v1.5.1...HEAD
[1.5.1]: https://github.com/Shiin-0/Shinobi/compare/v1.5.0...v1.5.1
[1.5.0]: https://github.com/Shiin-0/Shinobi/compare/v1.4.0...v1.5.0
[1.4.0]: https://github.com/Shiin-0/Shinobi/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/Shiin-0/Shinobi/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/Shiin-0/Shinobi/compare/v1.1.1...v1.2.0
[1.1.1]: https://github.com/Shiin-0/Shinobi/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/Shiin-0/Shinobi/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Shiin-0/Shinobi/releases/tag/v1.0.0
