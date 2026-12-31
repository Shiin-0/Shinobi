#!/usr/bin/env python3
"""
Add, update, or remove translation keys across all lang/*.json files in one command.

Avoids reading and editing 8 x ~1,240-line JSON files manually.

Examples:
  # Set a key with English default + Turkish override (other locales fall back to en_us):
  python3 scripts/tools/sync_lang_keys.py set key.shinobi.example "Example" --tr "Örnek"

  # Set per-locale values from a JSON object (stdin or --json):
  python3 scripts/tools/sync_lang_keys.py set key.shinobi.example --json '{"en_us":"Example","tr_tr":"Örnek","de_de":"Beispiel"}'

  # Remove a key from all 8 locale files:
  python3 scripts/tools/sync_lang_keys.py remove key.shinobi.old_key

  # Sync missing keys from en_us.json into all other locale files:
  python3 scripts/tools/sync_lang_keys.py sync-missing
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

LANG_DIR = Path(__file__).resolve().parent.parent.parent / "src/main/resources/assets/shinobi/lang"
LOCALES = ("en_us", "tr_tr", "de_de", "es_es", "fr_fr", "ja_jp", "pt_br", "ru_ru")


def load_locale(locale: str) -> dict[str, str]:
    path = LANG_DIR / f"{locale}.json"
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def save_locale(locale: str, data: dict[str, str]) -> None:
    path = LANG_DIR / f"{locale}.json"
    with path.open("w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def cmd_set(args: argparse.Namespace) -> int:
    values: dict[str, str] = {}
    if args.json:
        values = json.loads(args.json)
    if args.default is not None:
        values.setdefault("en_us", args.default)
    for loc in LOCALES:
        short = loc.split("_")[0]
        override = getattr(args, short, None)
        if override is not None:
            values[loc] = override

    if "en_us" not in values:
        print("Error: must provide a default value or 'en_us' in --json", file=sys.stderr)
        return 1

    fallback = values["en_us"]
    updated = 0
    for loc in LOCALES:
        data = load_locale(loc)
        new_val = values.get(loc, fallback)
        if data.get(args.key) != new_val:
            data[args.key] = new_val
            save_locale(loc, data)
            updated += 1
    print(f"Updated '{args.key}' in {updated}/{len(LOCALES)} locale files.")
    return 0


def cmd_remove(args: argparse.Namespace) -> int:
    removed = 0
    for loc in LOCALES:
        data = load_locale(loc)
        if args.key in data:
            del data[args.key]
            save_locale(loc, data)
            removed += 1
    print(f"Removed '{args.key}' from {removed}/{len(LOCALES)} locale files.")
    return 0


def cmd_sync_missing(_args: argparse.Namespace) -> int:
    en = load_locale("en_us")
    total_added = 0
    for loc in LOCALES:
        if loc == "en_us":
            continue
        data = load_locale(loc)
        added = 0
        for k, v in en.items():
            if k not in data:
                data[k] = v
                added += 1
        if added:
            save_locale(loc, data)
            total_added += added
            print(f"{loc}.json: added {added} missing key(s)")
    if total_added == 0:
        print("All locale files are already in sync with en_us.json.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Manage Shinobi lang/*.json keys across all locales.")
    sub = parser.add_subparsers(dest="command", required=True)

    p_set = sub.add_parser("set", help="Add or update a key across all 8 locale files")
    p_set.add_argument("key", help="Translation key")
    p_set.add_argument("default", nargs="?", help="Default (en_us) value")
    p_set.add_argument("--json", help="JSON object mapping locale codes (e.g. en_us, tr_tr) to values")
    for loc in LOCALES:
        short = loc.split("_")[0]
        p_set.add_argument(f"--{short}", dest=short, help=f"Override for {loc}.json")
    p_set.set_defaults(func=cmd_set)

    p_rm = sub.add_parser("remove", help="Remove a key from all 8 locale files")
    p_rm.add_argument("key", help="Translation key to remove")
    p_rm.set_defaults(func=cmd_remove)

    p_sync = sub.add_parser("sync-missing", help="Copy any keys missing from en_us.json into other locales")
    p_sync.set_defaults(func=cmd_sync_missing)

    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
