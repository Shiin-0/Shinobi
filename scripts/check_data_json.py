#!/usr/bin/env python3
"""
Validates JSON syntax for all data and asset JSON files in the Shinobi repository.
"""
import json
import os
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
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

if errors:
    print(f"FAILED: Found {len(errors)} invalid JSON files (out of {checked}):")
    for err in errors:
        print(f"  {err}")
    sys.exit(1)

print(f"SUCCESS: Validated {checked} data/asset JSON files with 0 syntax errors.")
sys.exit(0)
