#!/usr/bin/env python3
"""
Validates JSON syntax for all data and asset JSON files in the Shinobi repository.
"""
import json
import os
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TARGET_DIRS = [
    os.path.join(REPO_ROOT, "src/main/resources/data"),
    os.path.join(REPO_ROOT, "src/main/resources/assets"),
]

errors = []
checked = 0

for base_dir in TARGET_DIRS:
    if not os.path.isdir(base_dir):
        continue
    for root, _, files in os.walk(base_dir):
        for fname in sorted(files):
            if not fname.endswith(".json"):
                continue
            path = os.path.join(root, fname)
            checked += 1
            try:
                with open(path, "r", encoding="utf-8") as f:
                    json.load(f)
            except Exception as exc:
                rel = os.path.relpath(path, REPO_ROOT)
                errors.append(f"{rel}: {exc}")

RECIPE_DIR = os.path.join(REPO_ROOT, "src/main/resources/data/shinobi/recipe")
RECIPE_ADV_DIR = os.path.join(REPO_ROOT, "src/main/resources/data/shinobi/advancement/recipes")
recipe_checked = 0
if os.path.isdir(RECIPE_DIR) and os.path.isdir(RECIPE_ADV_DIR):
    recipe_adv_ids = set()
    for root, _, files in os.walk(RECIPE_ADV_DIR):
        for fname in files:
            if not fname.endswith(".json"):
                continue
            path = os.path.join(root, fname)
            try:
                with open(path, "r", encoding="utf-8") as f:
                    data = json.load(f)
                rewards = data.get("rewards", {}) if isinstance(data, dict) else {}
                for rec in rewards.get("recipes", []):
                    if isinstance(rec, str):
                        recipe_adv_ids.add(rec)
            except Exception:
                pass
    for root, _, files in os.walk(RECIPE_DIR):
        for fname in sorted(files):
            if not fname.endswith(".json"):
                continue
            recipe_checked += 1
            rel_no_ext = os.path.splitext(os.path.relpath(os.path.join(root, fname), RECIPE_DIR))[0].replace(os.sep, "/")
            recipe_id = f"shinobi:{rel_no_ext}"
            if recipe_id not in recipe_adv_ids:
                errors.append(f"Missing recipe book advancement for {recipe_id}")

if errors:
    print(f"FAILED: Found {len(errors)} validation errors (JSON checked: {checked}, recipes checked: {recipe_checked}):")
    for err in errors:
        print(f"  {err}")
    sys.exit(1)

print(f"SUCCESS: Validated {checked} data/asset JSON files and {recipe_checked} recipe advancements with 0 errors.")
sys.exit(0)
