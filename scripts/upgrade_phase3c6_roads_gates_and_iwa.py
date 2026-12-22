#!/usr/bin/env python3
"""
Phase 3C-6 (Phase 3 Final) road/gate alignment & Iwa road strip upgrade script.
Uses pure Python stdlib via NBTCodec.

1. Anti-spam crossroads (Suna, Kiri, Kumo, Iwa):
   - Retargets west_up & east_up of suna_courtyard, kiri_canal_plaza,
     kumo_cloud_plaza, and iwa_pillars to shinobi:<v>_straight_streets so two
     crossroads never spawn back-to-back.
2. 2-segment entrance boulevard -> unique gate chain (Suna, Kiri, Kumo, Iwa):
   - Retargets <v>_entrance_street.nbt north_up -> shinobi:<v>_entrance_2_unique
   - Clones <v>_entrance_street.nbt -> <v>_entrance_street_2.nbt (with full y>=1
     explicit minecraft:air coverage) with north_up -> shinobi:<v>_gate_unique.
3. Iwa dead_bush-proof road strips:
   - Replaces y=1 terracotta / red_terracotta road surface blocks on
     iwa_stone_bridge, iwa_entrance_street, iwa_entrance_street_2, and
     iwa_pillars with minecraft:polished_granite / minecraft:bricks.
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
    TypedList,
    ensure_state,
    get_props,
    rebuild_index,
)

REPO_ROOT = SCRIPT_DIR.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"
TAG_LIST = 9


def pad_air_above_y0(root: dict) -> int:
    pal = root["palette"][1]
    idx_map = rebuild_index(pal)
    air_idx = ensure_state(pal, idx_map, "minecraft:air")
    blocks = root["blocks"][1]
    sx, sy, sz = root["size"][1]
    present = {tuple(b["pos"][1]) for b in blocks}
    added = 0
    for y in range(1, sy):
        for z in range(sz):
            for x in range(sx):
                if (x, y, z) not in present:
                    blocks.append({
                        "pos": (TAG_LIST, TypedList(TAG_INT, [x, y, z])),
                        "state": (TAG_INT, air_idx),
                    })
                    added += 1
    return added


def upgrade_village_roads_and_gate_chain(village: str, crossroad_nbt: str) -> None:
    # 1. Crossroad west_up / east_up -> <village>_straight_streets
    cp = STRUCT_DIR / crossroad_nbt
    rn, root = NBTCodec.load(cp)
    pal = root["palette"][1]
    blocks = root["blocks"][1]
    updated = 0
    for b in blocks:
        st = pal[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient in ("west_up", "east_up"):
                old = b["nbt"][1]["pool"][1]
                b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_straight_streets")
                print(f"[ANTI-SPAM] {crossroad_nbt} {orient}: {old} -> shinobi:{village}_straight_streets")
                updated += 1
    assert updated == 2, f"Expected 2 updates in {crossroad_nbt}, got {updated}"
    NBTCodec.save(cp, rn, root)

    # 2. Segment 1: <v>_entrance_street.nbt north_up -> <v>_entrance_2_unique
    s1 = STRUCT_DIR / f"{village}_entrance_street.nbt"
    rn1, root1 = NBTCodec.load(s1)
    root2 = copy.deepcopy(root1)

    pal1 = root1["palette"][1]
    b1_updated = 0
    for b in root1["blocks"][1]:
        st = pal1[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw" and get_props(st).get("orientation") == "north_up":
            b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_entrance_2_unique")
            b1_updated += 1
    assert b1_updated == 1, f"Expected 1 north_up in {s1.name}, got {b1_updated}"
    pad_air_above_y0(root1)
    NBTCodec.save(s1, rn1, root1)

    # 3. Segment 2: <v>_entrance_street_2.nbt north_up -> <v>_gate_unique
    s2 = STRUCT_DIR / f"{village}_entrance_street_2.nbt"
    pal2 = root2["palette"][1]
    b2_updated = 0
    for b in root2["blocks"][1]:
        st = pal2[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw" and get_props(st).get("orientation") == "north_up":
            b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_gate_unique")
            b2_updated += 1
    assert b2_updated == 1, f"Expected 1 north_up in {s2.name}, got {b2_updated}"
    padded = pad_air_above_y0(root2)
    NBTCodec.save(s2, rn1, root2)
    print(f"[BOULEVARD-2] {s1.name} -> {s2.name} -> shinobi:{village}_gate_unique (air_padded={padded})")


def replace_iwa_road_terracotta() -> None:
    """Replace y=1 terracotta/red_terracotta road strips on Iwa streets with bricks/polished_granite."""
    for fname in (
        "iwa_stone_bridge.nbt",
        "iwa_entrance_street.nbt",
        "iwa_entrance_street_2.nbt",
        "iwa_pillars.nbt",
    ):
        p = STRUCT_DIR / fname
        rn, root = NBTCodec.load(p)
        pal = root["palette"][1]
        idx_map = rebuild_index(pal)
        granite_idx = ensure_state(pal, idx_map, "minecraft:polished_granite")
        bricks_idx = ensure_state(pal, idx_map, "minecraft:bricks")
        swapped = 0
        for b in root["blocks"][1]:
            x, y, z = b["pos"][1]
            if y != 1:
                continue
            nm = pal[b["state"][1]]["Name"][1]
            if nm == "minecraft:red_terracotta":
                b["state"] = (TAG_INT, bricks_idx)
                swapped += 1
            elif nm == "minecraft:terracotta":
                b["state"] = (TAG_INT, granite_idx)
                swapped += 1
        NBTCodec.save(p, rn, root)
        print(f"[IWA-ROAD] {fname:28s} terracotta->bricks/polished_granite: {swapped} blocks")


def main() -> int:
    print("=== Phase 3C-6 Step 1: 4-Village Straight-Street Anti-Spam & 2-Segment Gate Chains ===")
    for v, cross in (
        ("suna", "suna_courtyard.nbt"),
        ("kiri", "kiri_canal_plaza.nbt"),
        ("kumo", "kumo_cloud_plaza.nbt"),
        ("iwa", "iwa_pillars.nbt"),
    ):
        upgrade_village_roads_and_gate_chain(v, cross)

    print("\n=== Phase 3C-6 Step 2: Replacing Iwa Road Terracotta (dead_bush Prevention) ===")
    replace_iwa_road_terracotta()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
