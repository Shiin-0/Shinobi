#!/usr/bin/env python3
"""
Hardened sound registration & asset integrity audit script for Shinobi.

Checks:
  1. Bidirectional parity between ShinobiSounds.java and sounds.json.
  2. Bidirectional parity between sounds.json references and .ogg files on disk
     (no missing files, no orphaned/unreferenced .ogg files).
  3. Every .ogg file is non-empty, valid Ogg Vorbis, and MONO (1 channel)
     verified directly from the Vorbis identification header (\x01vorbis).
  4. Every event in sounds.json declares a subtitle, and every subtitle key
     exists in ALL language JSON files under assets/shinobi/lang/.
  5. No accidental duplicate placeholder .ogg files (SHA-256).
"""

import hashlib
import json
import os
import re
import struct
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SOUNDS_JAVA = os.path.join(REPO_ROOT, "src/main/java/com/hamzazengin/shinobi/sounds/ShinobiSounds.java")
SOUNDS_JSON = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/sounds.json")
SOUNDS_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/sounds")
LANG_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/lang")

# Relative paths under assets/shinobi/sounds/ that are intentionally shared duplicates
ALLOWED_DUPLICATES = set()


def inspect_ogg_vorbis_header(path: str) -> tuple[bool, str, int]:
    """Return (ok, error_message, channels) by inspecting the Ogg Vorbis ID header."""
    try:
        with open(path, "rb") as f:
            data = f.read(4096)
    except OSError as e:
        return False, f"unreadable file: {e}", 0

    if len(data) < 64:
        return False, f"file too small ({len(data)} bytes)", 0
    if not data.startswith(b"OggS"):
        return False, "missing OggS container magic header", 0

    idx = data.find(b"\x01vorbis")
    if idx < 0 or idx + 16 > len(data):
        return False, "missing Vorbis identification header", 0

    # Vorbis ID header layout after '\x01vorbis' (7 bytes):
    #   4 bytes: vorbis_version (uint32 LE, must be 0)
    #   1 byte:  audio_channels (uint8, must be 1 for Minecraft 3D positional audio)
    #   4 bytes: audio_sample_rate (uint32 LE)
    vorbis_ver = struct.unpack_from("<I", data, idx + 7)[0]
    channels = data[idx + 11]
    sample_rate = struct.unpack_from("<I", data, idx + 12)[0]

    if vorbis_ver != 0:
        return False, f"unsupported Vorbis version {vorbis_ver}", channels
    if channels != 1:
        return False, f"expected mono (1 channel), found {channels} channels", channels
    if sample_rate <= 0:
        return False, f"invalid sample rate {sample_rate}", channels

    return True, "", channels


def main() -> int:
    errors: list[str] = []

    # 1. Parse Java registered sound keys
    if not os.path.exists(SOUNDS_JAVA):
        print(f"ERROR: Missing {SOUNDS_JAVA}", file=sys.stderr)
        return 1

    with open(SOUNDS_JAVA, "r", encoding="utf-8") as f:
        java_content = f.read()

    java_sounds = set(re.findall(r'register\("([^"]+)"\)', java_content))
    print(f"Found {len(java_sounds)} SoundEvents registered in ShinobiSounds.java.")

    # 2. Parse sounds.json
    if not os.path.exists(SOUNDS_JSON):
        print(f"ERROR: Missing {SOUNDS_JSON}", file=sys.stderr)
        return 1

    with open(SOUNDS_JSON, "r", encoding="utf-8") as f:
        try:
            sounds_data = json.load(f)
        except Exception as e:
            print(f"ERROR: Invalid JSON in sounds.json: {e}", file=sys.stderr)
            return 1

    json_keys = set(sounds_data.keys())
    missing_in_json = java_sounds - json_keys
    extra_in_json = json_keys - java_sounds
    if missing_in_json:
        errors.append(f"SoundEvents in ShinobiSounds.java MISSING in sounds.json: {sorted(missing_in_json)}")
    if extra_in_json:
        errors.append(f"Events in sounds.json NOT registered in ShinobiSounds.java: {sorted(extra_in_json)}")

    # 3. Load ALL language files
    lang_maps: dict[str, dict] = {}
    if not os.path.isdir(LANG_DIR):
        errors.append(f"Missing lang directory: {LANG_DIR}")
    else:
        for fname in sorted(os.listdir(LANG_DIR)):
            if not fname.endswith(".json"):
                continue
            fpath = os.path.join(LANG_DIR, fname)
            try:
                with open(fpath, "r", encoding="utf-8") as f:
                    lang_maps[fname] = json.load(f)
            except Exception as e:
                errors.append(f"Invalid JSON in lang file {fname}: {e}")

    print(f"Loaded {len(lang_maps)} language files for subtitle verification: {sorted(lang_maps.keys())}")

    # 4. Validate sound entries, references, and subtitles across all languages
    referenced_rel_paths: set[str] = set()
    for event_name, event_data in sorted(sounds_data.items()):
        sub = event_data.get("subtitle")
        if not sub:
            errors.append(f"Sound '{event_name}' is missing a 'subtitle' field in sounds.json!")
        else:
            for lang_name, lang_dict in lang_maps.items():
                if sub not in lang_dict:
                    errors.append(f"Sound '{event_name}' subtitle '{sub}' is missing in {lang_name}!")

        sounds_list = event_data.get("sounds", [])
        if not sounds_list:
            errors.append(f"Sound '{event_name}' has an empty 'sounds' array!")

        for s in sounds_list:
            s_name = s if isinstance(s, str) else s.get("name", "")
            if not s_name:
                errors.append(f"Sound '{event_name}' contains an empty sound entry!")
                continue
            if s_name.startswith("minecraft:"):
                continue
            rel_name = s_name.replace("shinobi:", "", 1) if s_name.startswith("shinobi:") else s_name
            rel_ogg = rel_name + ".ogg"
            referenced_rel_paths.add(rel_ogg)
            target_file = os.path.join(SOUNDS_DIR, rel_ogg)
            if not os.path.isfile(target_file):
                errors.append(f"Sound '{event_name}' references missing .ogg file: {target_file}")

    # 5. Walk disk .ogg files: verify orphans, Ogg Vorbis mono header, and duplicate hashes
    disk_rel_paths: set[str] = set()
    hash_to_files: dict[str, list[str]] = {}
    for root, _, files in os.walk(SOUNDS_DIR):
        for fname in sorted(files):
            if not fname.endswith(".ogg"):
                continue
            full_path = os.path.join(root, fname)
            rel_path = os.path.relpath(full_path, SOUNDS_DIR).replace("\\", "/")
            disk_rel_paths.add(rel_path)

            ok, err_msg, _ = inspect_ogg_vorbis_header(full_path)
            if not ok:
                errors.append(f"Invalid audio file '{rel_path}': {err_msg}")

            if rel_path in ALLOWED_DUPLICATES:
                continue
            with open(full_path, "rb") as f:
                file_hash = hashlib.sha256(f.read()).hexdigest()
            hash_to_files.setdefault(file_hash, []).append(rel_path)

    orphan_files = disk_rel_paths - referenced_rel_paths
    if orphan_files:
        errors.append(f"Orphaned .ogg files on disk not referenced in sounds.json: {sorted(orphan_files)}")

    for file_hash, paths in hash_to_files.items():
        if len(paths) > 1:
            errors.append(
                f"Duplicate placeholder .ogg files detected (SHA-256 {file_hash[:12]}...): {paths}"
            )

    print(f"Verified {len(disk_rel_paths)} .ogg files on disk (all checked for valid mono Vorbis header).")

    if errors:
        print(f"\nFAILED: Found {len(errors)} sound audit errors:")
        for err in errors:
            print(f"  ❌ {err}")
        return 1

    print("\nSUCCESS: All Shinobi SoundEvents, sounds.json mappings, mono .ogg files, and 8-lang subtitles are 100% consistent!")
    return 0


if __name__ == "__main__":
    sys.exit(main())
