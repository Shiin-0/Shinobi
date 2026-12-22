#!/usr/bin/env python3
"""
Phase 3C-5 upgrade script (pure Python stdlib).

1. Caps all bare standalone vertical fence/wall lamp posts in village street,
   crossroad, plaza, bridge, courtyard, and pillar templates with a standing
   minecraft:lantern[hanging=false,waterlogged=false].
2. Applies Konoha's proven large-village topology to Suna, Kiri, Kumo, and Iwa:
   - Retargets west_up & east_up of suna_courtyard, kiri_canal_plaza,
     kumo_cloud_plaza, and iwa_pillars to shinobi:<village>_streets so they
     act as branching 4-way crossroads.
   - Clones suna_avenue, kiri_bridge, kumo_sky_bridge, and iwa_stone_bridge
     into <village>_entrance_street.nbt with north_up -> shinobi:<village>_gate_unique.
   - Retargets south_up of suna_dome, kiri_tower, kumo_peak_tower, and iwa_keep
     to shinobi:<village>_entrance_unique so every village deterministically spawns:
         <kage_center> -> <village>_entrance_street -> <village>_gate
"""

from __future__ import annotations

import copy
import pathlib
import sys

SCRIPT_DIR = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

from upgrade_phase3b_structures import (  # noqa: E402
    NBTCodec,
    TAG_COMPOUND,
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


def cap_bare_lamp_posts() -> int:
    total_capped = 0
    for path in sorted(STRUCT_DIR.glob("*.nbt")):
        if not any(k in path.name for k in ("street", "crossroad", "plaza", "avenue", "bridge", "courtyard", "pillars")):
            continue
        rn, root = NBTCodec.load(path)
        pal = root["palette"][1]
        idx_map = rebuild_index(pal)
        blocks = root["blocks"][1]
        sx, sy, sz = root["size"][1]
        grid = {tuple(b["pos"][1]): b for b in blocks}

        lantern_idx = ensure_state(pal, idx_map, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
        capped = 0
        for (x, y, z), b in list(grid.items()):
            nm = pal[b["state"][1]]["Name"][1]
            if not (nm.endswith("_fence") or nm.endswith("_wall")):
                continue
            if y + 1 >= sy:
                continue
            above = grid.get((x, y + 1, z))
            below = grid.get((x, y - 1, z))
            if below is None or pal[below["state"][1]]["Name"][1] != nm:
                continue
            if above is not None and pal[above["state"][1]]["Name"][1] != "minecraft:air":
                continue
            # Standalone vertical post (no horizontal solid/fence/wall neighbors at y)
            h_nb = sum(
                1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                if (x + dx, y, z + dz) in grid and pal[grid[(x + dx, y, z + dz)]["state"][1]]["Name"][1] != "minecraft:air"
            )
            if h_nb != 0:
                continue
            if above is not None:
                above["state"] = (TAG_INT, lantern_idx)
            else:
                blocks.append({
                    "pos": (TAG_LIST, TypedList(TAG_INT, [x, y + 1, z])),
                    "state": (TAG_INT, lantern_idx),
                })
                grid[(x, y + 1, z)] = blocks[-1]
            capped += 1

        if capped > 0:
            NBTCodec.save(path, rn, root)
            print(f"[LAMP] {path.name:28s} capped={capped} bare posts with standing lantern")
            total_capped += capped
    return total_capped


def upgrade_village_topology(village: str, center_nbt: str, street_nbt: str, crossroad_nbt: str) -> None:
    # 1. Make crossroad/courtyard/plaza/pillars branch on west_up & east_up
    cross_path = STRUCT_DIR / crossroad_nbt
    rn, root = NBTCodec.load(cross_path)
    pal = root["palette"][1]
    blocks = root["blocks"][1]
    branched = 0
    for b in blocks:
        st = pal[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient in ("west_up", "east_up"):
                old = b["nbt"][1]["pool"][1]
                b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_streets")
                print(f"[CROSSROAD] {crossroad_nbt} {orient}: {old} -> shinobi:{village}_streets")
                branched += 1
    assert branched == 2, f"Expected 2 branching updates in {crossroad_nbt}, got {branched}"
    NBTCodec.save(cross_path, rn, root)

    # 2. Clone street -> <village>_entrance_street.nbt with north_up -> shinobi:<village>_gate_unique
    src = STRUCT_DIR / street_nbt
    dst = STRUCT_DIR / f"{village}_entrance_street.nbt"
    rn2, root2 = NBTCodec.load(src)
    root_copy = copy.deepcopy(root2)
    pal2 = root_copy["palette"][1]
    blocks2 = root_copy["blocks"][1]
    updated = 0
    for b in blocks2:
        st = pal2[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient == "north_up":
                b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_gate_unique")
                updated += 1
    assert updated == 1, f"Expected 1 north_up jigsaw in {dst.name}, got {updated}"
    # Ensure full explicit minecraft:air coverage for y >= 1 (StructureNbtAirCoverageTest)
    idx_map2 = rebuild_index(pal2)
    air_idx2 = ensure_state(pal2, idx_map2, "minecraft:air")
    sx2, sy2, sz2 = root_copy["size"][1]
    present2 = {tuple(b["pos"][1]) for b in blocks2}
    padded = 0
    for y in range(1, sy2):
        for z in range(sz2):
            for x in range(sx2):
                if (x, y, z) not in present2:
                    blocks2.append({
                        "pos": (TAG_LIST, TypedList(TAG_INT, [x, y, z])),
                        "state": (TAG_INT, air_idx2),
                    })
                    padded += 1
    NBTCodec.save(dst, rn2, root_copy)
    print(f"[BOULEVARD] Created {dst.name} (north_up -> shinobi:{village}_gate_unique, air_padded={padded})")

    # 3. Retarget Kage center south_up -> shinobi:<village>_entrance_unique
    cpath = STRUCT_DIR / center_nbt
    rn3, root3 = NBTCodec.load(cpath)
    pal3 = root3["palette"][1]
    blocks3 = root3["blocks"][1]
    retargeted = 0
    for b in blocks3:
        st = pal3[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            orient = get_props(st).get("orientation", "")
            if orient == "south_up":
                old = b["nbt"][1]["pool"][1]
                b["nbt"][1]["pool"] = (TAG_STRING, f"shinobi:{village}_entrance_unique")
                print(f"[CENTER] {center_nbt} south_up: {old} -> shinobi:{village}_entrance_unique")
                retargeted += 1
    assert retargeted == 1, f"Expected 1 south_up jigsaw in {center_nbt}, got {retargeted}"
    NBTCodec.save(cpath, rn3, root3)


def main() -> int:
    print("=== Phase 3C-5 Step 1: Capping All Bare Street Lamp Posts ===")
    total = cap_bare_lamp_posts()
    print(f"Total lamp posts capped: {total}\n")

    print("=== Phase 3C-5 Step 2: Applying Konoha Large-Village Topology to 4 Villages ===")
    for village, center, street, cross in (
        ("suna", "suna_dome.nbt", "suna_avenue.nbt", "suna_courtyard.nbt"),
        ("kiri", "kiri_tower.nbt", "kiri_bridge.nbt", "kiri_canal_plaza.nbt"),
        ("kumo", "kumo_peak_tower.nbt", "kumo_sky_bridge.nbt", "kumo_cloud_plaza.nbt"),
        ("iwa", "iwa_keep.nbt", "iwa_stone_bridge.nbt", "iwa_pillars.nbt"),
    ):
        upgrade_village_topology(village, center, street, cross)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
