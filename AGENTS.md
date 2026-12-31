# Shinobi — Agent Guide

Minecraft NeoForge mod (`modid: shinobi`, Java 25, Minecraft `26.3`, NeoForge `26.3.0.83`).
Root package: `com.hamzazengin.shinobi` (`src/main/java/com/hamzazengin/shinobi/`).

## Token-Saving Rules (Important)
- **Do not scan or read 3D models / assets** (`*.obj`, `*.mtl`, `src/main/resources/assets/shinobi/models/**`) unless the task is explicitly about models. `.rgignore` excludes them from default `rg` searches.
- **Do not read entire large files** when a targeted `rg` + line-range read suffices. Largest files:
  - `entity/ShadowCloneEntity.java` (~700 lines)
  - `client/gui/ShinobiGuideScreen.java` (~670 lines)
  - `entity/mob/UchihaGuardianBossEntity.java` (~660 lines)
  - `entity/ShinobiSummonEntity.java` (~650 lines)
  - `entity/mob/SageTrialBossEntity.java` (~640 lines)
- **Never edit all 8 `lang/*.json` files manually** (each is ~1,240 lines). Use `python3 scripts/tools/sync_lang_keys.py` and verify with `python3 scripts/checks/check_lang.py`.
- **Keep Gradle output quiet and targeted** using `--console=plain -q` and `--tests`.

## Build & Verification Commands
```bash
# Run a single unit test class (preferred)
./gradlew test --tests "*ClassName*" --console=plain -q

# Run all unit tests
./gradlew test --console=plain -q

# Compile without running tests
./gradlew compileJava compileTestJava --console=plain -q

# Asset / data validation scripts (fast, no Gradle needed)
python3 scripts/checks/check_lang.py
python3 scripts/checks/check_data_json.py
python3 scripts/checks/check_item_models.py
python3 scripts/checks/check_sounds.py
python3 scripts/checks/check_structures.py
```

## Package Map (`src/main/java/com/hamzazengin/shinobi/`)
- `abilities/` — `Ability.java` base, `jutsus/`, `utility/`
- `capabilities/` — `NinjaData.java`, `data/`, `toggleabilitydata/`
- `registries/` — Deferred registers for items, blocks, entities, abilities, sounds, etc.
- `entity/` — `mob/`, `jutsuprojectile/`, `projectile/`, `ai/`, `item/`, summons & clones
- `item/` — `weapons/`, `armor/`, `interfaces/`
- `block/` — Custom blocks & `weapons/`
- `client/` — `gui/` (e.g. `tabs/JutsuTab.java`, `ShinobiGuideScreen.java`), `renderer/`, `model/`, `keybinds/`, `events/`, `guide/`, `squad/`
- `combat/`, `damagesource/`, `clans/`, `squad/`, `village/` — Core gameplay systems
- `network/` — `c2s/`, `s2c/`, `sync/`
- `worldgen/` — `AnchoredJigsawStructure.java`, `StructureFoundationBuilder.java`
- `events/`, `commands/`, `config/`, `gamerules/`, `loot/`, `mixin/`, `datagen/`, `compat/jei/`

## Resources & Scripts
- `src/main/resources/assets/shinobi/lang/` — 8 locales: `en_us`, `tr_tr`, `de_de`, `es_es`, `fr_fr`, `ja_jp`, `pt_br`, `ru_ru`
- `scripts/checks/` — Fast Python audit scripts for lang, JSON data, models, sounds, structures, balance
- `scripts/generators/` — Asset/structure generator scripts
- `scripts/tools/sync_lang_keys.py` — Add/update/sync translation keys across all 8 lang files
- `docs/` — User guides (`docs/guide/`) and `docs/JUTSU_BALANCE.md`

## Workflow & Facade Notes
- **PR & CI:** `main` requires the `build` GitHub Actions check (`checkAllAssets`, `test`, `runGameTestServer`, `assemble`). Use a feature branch + PR instead of pushing code directly to `main`.
- **No one-off scripts:** Do not commit versioned/phase-scoped generator scripts (`gen_vXX_*`, `upgrade_phase*`, `*_fix_*.py`). Put reusable logic in the permanent generator and delete one-off scripts before opening the PR (git history is the archive; do not create `archive/`).
- **Permanent naming:** Do not use temporary `Phase*` or `vXX` prefixes on Java classes, test files, or permanent scripts.
- **Static state lifecycle:** Every new static manager/tracker holding player, world, or entity caches must be wired into `PlayerEvents.clearAllPlayerCaches()` / `onPlayerLoggedOut()` and covered by a unit test in the same PR.
- **CI check lock:** Every new validation script added under `scripts/checks/` must be wired into `build.gradle`'s `checkAllAssets` task in the same PR.
- **Thin facades (edit the helpers, keep public API intact):**
  - `NinjaData` → `NinjaSyncState`, `NinjaSyncedFields`, `capabilities/data/*`
  - `JutsuTab` → `client/gui/tabs/jutsu/*` (`JutsuTabCanvasRenderer`, `JutsuTabDetailPanel`, `JutsuTabLoadoutController`)
  - `StructureFoundationBuilder` / `AnchoredJigsawStructure` → `FoundationTerrainSampler`, `FoundationPillarPlacer`, `AnchoredJigsawPlacementHelper`
  - `VillageDefenseManager` → `DefenseSessionState`, `DefenseWaveSpawner`, `DefenseHudAndRewards`
  - `BingoHuntManager` → `BingoHuntState`, `BingoCompassHelper`, `BingoEncounterHelper`
  - `JutsuVisualEffectRenderer` → `ElementalVisualSubRenderer`, `ClanAndSealVisualSubRenderer`, `RinneganGravityVisualSubRenderer`, `ChibakuCoreVisualSubRenderer`

