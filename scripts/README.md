# Scripts

Maintenance and asset tooling for **Shinobi**, run from the repository root (`python3 scripts/...`).

## `checks/`
Read-only validation and reporting scripts executed by `./gradlew checkAllAssets` and CI:
- `balance_report.py` — jutsu balance report and Java ↔ JSON parity check (`--check-parity`)
- `check_data_json.py`, `check_item_models.py`, `check_lang.py`, `check_model_parts.py`
- `check_sounds.py`, `check_structure_lanterns.py`, `check_structures.py`, `check_unused_textures.py`

## `generators/`
Asset generation scripts and shared helpers (`sound_dsp.py`, `foundation.py`, `pad_structure_air.py`, `render_weapon_icons.py`, `gen_*.py`).
Only run these when intentionally regenerating textures, models, audio, advancements, or structures.

## `tools/`
Maintenance utilities run manually from the repository root:
- `sync_lang_keys.py` — add, update, remove, or sync translation keys across all 8 `lang/*.json` files (`python3 scripts/tools/sync_lang_keys.py --help`)
