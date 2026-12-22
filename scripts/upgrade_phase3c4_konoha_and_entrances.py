#!/usr/bin/env python3
"""
Phase 3C-4 structure upgrade script (pure Python stdlib).

1. Clears unobstructed 5-wide x 4-deep x 4-high house entrance zones in front of
   every *_village_addons / konoha_ichiraku_unique jigsaw across all 5 villages'
   street templates so stalls, fences, workbenches, and trees never block doorways.
2. Upgrades konoha_crossroad.nbt so west_up & east_up branch into shinobi:konoha_streets
   instead of dead-ending as addon leaves.
3. Creates konoha_entrance_street.nbt (clean entrance boulevard cloned from the
   cleared konoha_main_street.nbt) with north_up -> shinobi:konoha_gate_unique.
4. Retargets konoha_plaza.nbt south_up -> shinobi:konoha_entrance_unique so every
   Konoha village deterministically generates:
       konoha_plaza -> konoha_entrance_street -> konoha_gate
5. Replaces red_nether_bricks / red_terracotta on konoha_dojo.nbt roof with
   shinobi:kawara_tiles so the red-gold crown belongs solely to Hokage Mansion.
"""

from __future__ import annotations

import copy
import pathlib
import sys

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

from upgrade_phase3b_structures import (  # noqa: E402
    NBTCodec,
    TAG_INT,
    TAG_STRING,
    ensure_state,
    get_props,
    rebuild_index,
)

REPO_ROOT = SCRIPT_DIR.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"

# Inward offset (toward street center) from an edge jigsaw orientation
INWARD_DELTA = {
    "west_up": (1, 0),
    "east_up": (-1, 0),
    "north_up": (0, 1),
    "south_up": (0, -1),
}

OBSTRUCTION_TOKENS = (
    "wool",
    "carpet",
    "fence",
    "crafting_table",
    "barrel",
    "chest",
    "_log",
    "leaves",
    "lantern",
    "chain",
    "sign",
)


def is_obstruction(name: str) -> bool:
    if name in ("minecraft:air", "minecraft:jigsaw"):
        return False
    return any(tok in name for tok in OBSTRUCTION_TOKENS)


def clear_street_entrances(filename: str) -> int:
    path = STRUCT_DIR / filename
    rn, root = NBTCodec.load(path)
    pal = root["palette"][1]
    idx_map = rebuild_index(pal)
    blocks = root["blocks"][1]
    sx, sy, sz = root["size"][1]
    grid = {tuple(b["pos"][1]): b for b in blocks}
    air_idx = ensure_state(pal, idx_map, "minecraft:air")

    # Also locate addon jigsaws to clear 5-wide x 4-deep x 4-high apron
    addon_jigsaws = []
    for b in blocks:
        st = pal[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            pool = b["nbt"][1]["pool"][1]
            if pool.endswith("_village_addons") or pool.endswith("_unique"):
                orient = get_props(st).get("orientation", "")
                if orient in INWARD_DELTA:
                    addon_jigsaws.append((tuple(b["pos"][1]), orient, pool))

    cleared = 0
    for (jx, jy, jz), orient, _pool in addon_jigsaws:
        dx, dz = INWARD_DELTA[orient]
        # Perpendicular direction
        px, pz = -dz, dx
        for depth in range(0, 4):
            for width in range(-2, 3):
                for dy in range(0, 4):
                    tx = jx + dx * depth + px * width
                    ty = jy + dy
                    tz = jz + dz * depth + pz * width
                    if not (0 <= tx < sx and 0 <= ty < sy and 0 <= tz < sz):
                        continue
                    b = grid.get((tx, ty, tz))
                    if b is None:
                        continue
                    nm = pal[b["state"][1]]["Name"][1]
                    if is_obstruction(nm):
                        b["state"] = (TAG_INT, air_idx)
                        cleared += 1

    # On Konoha streets, also clear hanging stalls/trees within 2 blocks of road edge
    if filename in ("konoha_main_street.nbt", "konoha_crossroad.nbt"):
        for (x, y, z), b in list(grid.items()):
            if y < 2:
                continue
            nm = pal[b["state"][1]]["Name"][1]
            # Remove any hanging lantern left unsupported after clearing fences/logs
            if nm == "minecraft:lantern":
                above = grid.get((x, y + 1, z))
                if above is None or pal[above["state"][1]]["Name"][1] == "minecraft:air":
                    b["state"] = (TAG_INT, air_idx)
                    cleared += 1

    NBTCodec.save(path, rn, root)
    print(f"[ENTRANCE] {filename:26s} addon_jigsaws={len(addon_jigsaws)} cleared_blocks={cleared}")
    return cleared


def upgrade_konoha_crossroad() -> None:
    path = STRUCT_DIR / "konoha_crossroad.nbt"
    rn, root = NBTCodec.load(path)
    pal = root["palette"][1]
    blocks = root["blocks"][1]
    changed = 0
    for b in blocks:
        st = pal[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient in ("west_up", "east_up"):
                old = b["nbt"][1]["pool"][1]
                b["nbt"][1]["pool"] = (TAG_STRING, "shinobi:konoha_streets")
                print(f"[CROSSROAD] konoha_crossroad.nbt {orient}: {old} -> shinobi:konoha_streets")
                changed += 1
    assert changed == 2, f"Expected 2 crossroad updates, got {changed}"
    NBTCodec.save(path, rn, root)


def build_konoha_entrance_street_and_retarget_plaza() -> None:
    # Clone cleaned konoha_main_street.nbt -> konoha_entrance_street.nbt
    src = STRUCT_DIR / "konoha_main_street.nbt"
    dst = STRUCT_DIR / "konoha_entrance_street.nbt"
    rn, root = NBTCodec.load(src)
    root_copy = copy.deepcopy(root)
    pal = root_copy["palette"][1]
    blocks = root_copy["blocks"][1]
    updated = 0
    for b in blocks:
        st = pal[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient == "north_up":
                b["nbt"][1]["pool"] = (TAG_STRING, "shinobi:konoha_gate_unique")
                updated += 1
    assert updated == 1, f"Expected 1 north_up jigsaw in konoha_entrance_street, got {updated}"
    NBTCodec.save(dst, rn, root_copy)
    print(f"[BOULEVARD] Created {dst.name} (north_up -> shinobi:konoha_gate_unique)")

    # Retarget konoha_plaza.nbt south_up -> shinobi:konoha_entrance_unique
    plaza_path = STRUCT_DIR / "konoha_plaza.nbt"
    rn2, root2 = NBTCodec.load(plaza_path)
    pal2 = root2["palette"][1]
    blocks2 = root2["blocks"][1]
    retargeted = 0
    for b in blocks2:
        st = pal2[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient == "south_up":
                old = b["nbt"][1]["pool"][1]
                b["nbt"][1]["pool"] = (TAG_STRING, "shinobi:konoha_entrance_unique")
                print(f"[PLAZA] konoha_plaza.nbt south_up: {old} -> shinobi:konoha_entrance_unique")
                retargeted += 1
    assert retargeted == 1, f"Expected 1 south_up jigsaw in konoha_plaza, got {retargeted}"
    NBTCodec.save(plaza_path, rn2, root2)


def refine_konoha_dojo_roof() -> None:
    """Replace red roof accents on konoha_dojo.nbt with kawara_tiles so only Hokage Mansion wears red."""
    path = STRUCT_DIR / "konoha_dojo.nbt"
    rn, root = NBTCodec.load(path)
    pal = root["palette"][1]
    idx_map = rebuild_index(pal)
    blocks = root["blocks"][1]
    kawara_idx = ensure_state(pal, idx_map, "shinobi:kawara_tiles")
    swapped = 0
    for b in blocks:
        x, y, z = b["pos"][1]
        if y >= 8:
            nm = pal[b["state"][1]]["Name"][1]
            if nm in ("minecraft:red_nether_bricks", "minecraft:red_terracotta"):
                b["state"] = (TAG_INT, kawara_idx)
                swapped += 1
    NBTCodec.save(path, rn, root)
    print(f"[DOJO] konoha_dojo.nbt roof red->kawara_tiles: {swapped} blocks")


def main() -> int:
    print("=== Phase 3C-4: Clearing Street Entrances Across All 5 Villages ===")
    for fname in (
        "konoha_main_street.nbt",
        "konoha_crossroad.nbt",
        "suna_avenue.nbt",
        "kiri_bridge.nbt",
        "kumo_sky_bridge.nbt",
        "iwa_stone_bridge.nbt",
    ):
        clear_street_entrances(fname)

    print("\n=== Upgrading Konoha Crossroad & Entrance Boulevard -> Gate Chain ===")
    upgrade_konoha_crossroad()
    build_konoha_entrance_street_and_retarget_plaza()

    print("\n=== Refining Konoha Dojo Roof Signature ===")
    refine_konoha_dojo_roof()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
