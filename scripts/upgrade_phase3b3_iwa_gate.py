#!/usr/bin/env python3
"""
Rebuilds src/main/resources/data/shinobi/structure/iwa_gate.nbt into a layered
Stone Village fortress gatehouse while preserving exact dimensions (25x18x15)
and the minecraft:jigsaw entry block at (12, 2, 14).

Uses only the Python standard library via NBTCodec from upgrade_phase3b_structures.py.
"""

from __future__ import annotations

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
    make_palette_entry,
)

REPO_ROOT = SCRIPT_DIR.parent
OUT_PATH = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure" / "iwa_gate.nbt"


class GateBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.grid: dict[tuple[int, int, int], tuple[str, dict[str, str]]] = {}
        self.jigsaws: list[tuple[tuple[int, int, int], dict[str, str], dict]] = []

    def set(self, x: int, y: int, z: int, name: str, props: dict[str, str] | None = None):
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            self.grid[(x, y, z)] = (name, dict(props) if props else {})

    def clear(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, "minecraft:air")

    def fill(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int,
             name: str, props: dict[str, str] | None = None):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, name, props)

    def ring(self, x1: int, z1: int, x2: int, z2: int, y1: int, y2: int,
             name: str, props: dict[str, str] | None = None):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, z1, name, props)
                self.set(x, y, z2, name, props)
            for z in range(z1, z2 + 1):
                self.set(x1, y, z, name, props)
                self.set(x2, y, z, name, props)

    def jigsaw(self, x: int, y: int, z: int, orientation: str, name: str, target: str,
               pool: str, final_state: str, joint: str):
        props = {"orientation": orientation}
        nbt = {
            "id": (TAG_STRING, "minecraft:jigsaw"),
            "name": (TAG_STRING, name),
            "target": (TAG_STRING, target),
            "pool": (TAG_STRING, pool),
            "final_state": (TAG_STRING, final_state),
            "joint": (TAG_STRING, joint),
        }
        self.jigsaws.append(((x, y, z), props, nbt))

    def save(self, path: pathlib.Path):
        palette_entries = []
        index_map: dict[tuple[str, tuple[tuple[str, str], ...]], int] = {}

        def get_idx(name: str, props: dict[str, str]) -> int:
            key = (name, tuple(sorted(props.items())))
            if key not in index_map:
                index_map[key] = len(palette_entries)
                palette_entries.append(make_palette_entry(name, props))
            return index_map[key]

        get_idx("minecraft:air", {})
        jigsaw_map = {pos: (props, nbt) for pos, props, nbt in self.jigsaws}

        blocks_list = TypedList(TAG_COMPOUND)
        for z in range(self.sz):
            for y in range(self.sy):
                for x in range(self.sx):
                    pos = (x, y, z)
                    if pos in jigsaw_map:
                        props, nbt = jigsaw_map[pos]
                        st_idx = get_idx("minecraft:jigsaw", props)
                        blocks_list.append({
                            "pos": (9, TypedList(TAG_INT, [x, y, z])),
                            "state": (TAG_INT, st_idx),
                            "nbt": (TAG_COMPOUND, nbt),
                        })
                    else:
                        name, props = self.grid.get(pos, ("minecraft:air", {}))
                        st_idx = get_idx(name, props)
                        blocks_list.append({
                            "pos": (9, TypedList(TAG_INT, [x, y, z])),
                            "state": (TAG_INT, st_idx),
                        })

        root = {
            "size": (9, TypedList(TAG_INT, [self.sx, self.sy, self.sz])),
            "entities": (9, TypedList(TAG_COMPOUND)),
            "blocks": (9, blocks_list),
            "palette": (9, TypedList(TAG_COMPOUND, palette_entries)),
            "DataVersion": (TAG_INT, 4189),
        }
        NBTCodec.save(path, "", root)
        print(f"[IWA_GATE] Saved {path.name}: size={[self.sx, self.sy, self.sz]} palette={len(palette_entries)} blocks={len(blocks_list)}")


def build_iwa_gate():
    g = GateBuilder(25, 18, 15)

    # Clear entire volume first to ensure explicit air around archway
    g.clear(0, 0, 0, 24, 17, 14)

    # Solid foundation & courtyard bedding (y=0..1)
    g.fill(0, 0, 0, 24, 0, 14, "minecraft:stone_bricks")
    g.fill(0, 1, 0, 24, 1, 14, "minecraft:terracotta")
    # Clean central granite & stone-brick roadway through the gate
    g.fill(9, 1, 0, 15, 1, 14, "minecraft:stone_bricks")
    g.fill(10, 1, 0, 14, 1, 14, "minecraft:polished_granite")
    # Threshold kerb stones flanking the road
    for z in range(0, 15):
        g.set(9, 1, z, "minecraft:polished_granite" if z % 2 == 0 else "minecraft:stone_bricks")
        g.set(15, 1, z, "minecraft:polished_granite" if z % 2 == 0 else "minecraft:stone_bricks")

    # Twin projecting watchtowers: West (x=1..7), East (x=17..23), z=2..11
    for tx1, tx2 in ((1, 7), (17, 23)):
        # Battered stone-brick plinth base (y=2..4)
        g.fill(tx1, 2, 2, tx2, 4, 11, "minecraft:stone_bricks")
        g.clear(tx1 + 1, 2, 3, tx2 - 1, 4, 10)  # Hollow interior base
        # Corner projecting buttresses (y=2..11)
        for bx in (tx1, tx2):
            for bz in (2, 11):
                g.fill(bx, 2, bz, bx, 11, bz, "minecraft:stone_bricks")
                # Extra outward depth foot at bottom y=2..3
                out_z = bz - 1 if bz == 2 else bz + 1
                g.fill(bx, 2, out_z, bx, 3, out_z, "minecraft:stone_bricks")
                g.set(bx, 4, out_z, "minecraft:polished_granite_stairs",
                      {"facing": "south" if bz == 2 else "north", "half": "bottom"})

        # Terracotta & red terracotta mid-tower walls (y=5..10)
        g.ring(tx1, 2, tx2, 11, 5, 10, "minecraft:red_terracotta")
        # Warm stone-brick & granite horizontal stringcourses
        g.ring(tx1, 2, tx2, 11, 4, 4, "minecraft:polished_granite")
        g.ring(tx1, 2, tx2, 11, 8, 8, "minecraft:polished_granite")
        g.ring(tx1, 2, tx2, 11, 11, 11, "minecraft:stone_bricks")
        # Tower floor & roof decks
        g.fill(tx1 + 1, 5, 3, tx2 - 1, 5, 10, "minecraft:stone_bricks")
        g.fill(tx1 + 1, 11, 3, tx2 - 1, 11, 10, "minecraft:stone_bricks")
        g.fill(tx1 + 1, 12, 3, tx2 - 1, 12, 10, "minecraft:terracotta")

        # Recessed vertical arrow-slit windows with sills on front (z=11) & rear (z=2)
        mid_x = (tx1 + tx2) // 2
        for wz in (2, 11):
            g.set(mid_x, 6, wz, "minecraft:stone_brick_wall")
            g.set(mid_x, 7, wz, "minecraft:stone_brick_wall")
            g.set(mid_x, 9, wz, "minecraft:glass")
            g.set(mid_x, 10, wz, "minecraft:glass")
            # Warm recessed interior paper lantern behind upper slit
            in_z = wz + 1 if wz == 2 else wz - 1
            g.set(mid_x, 10, in_z, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

        # Overhanging battlement crown (y=12..13) with alternating granite merlons & walls
        for x in range(tx1 - 1, tx2 + 2):
            for z in (1, 12):
                if 0 <= x < 25 and 0 <= z < 15:
                    g.set(x, 12, z, "minecraft:polished_granite")
                    g.set(x, 13, z, "minecraft:polished_granite" if x % 2 == 1 else "minecraft:stone_brick_wall")
        for z in range(2, 12):
            for x in (tx1 - 1, tx2 + 1):
                if 0 <= x < 25 and 0 <= z < 15:
                    g.set(x, 12, z, "minecraft:polished_granite")
                    g.set(x, 13, z, "minecraft:stone_brick_wall" if z % 2 == 0 else "minecraft:polished_granite")

        # Turret corner finials (y=14..15)
        for bx in (tx1, tx2):
            for bz in (2, 11):
                g.set(bx, 13, bz, "minecraft:stone_bricks")
                g.set(bx, 14, bz, "minecraft:stone_brick_wall")
                g.set(bx, 15, bz, "minecraft:polished_granite_slab", {"type": "bottom"})

    # Central Arched Gatehouse Wall & Barrel Vault (x=8..16, z=3..10)
    g.fill(8, 2, 3, 16, 11, 10, "minecraft:stone_bricks")
    # Decorative red terracotta frieze band across the upper bridge
    g.fill(8, 9, 3, 16, 10, 3, "minecraft:red_terracotta")
    g.fill(8, 9, 10, 16, 10, 10, "minecraft:red_terracotta")
    # Polished granite cornice & upper walkway deck (y=11)
    g.fill(8, 11, 2, 16, 11, 11, "minecraft:polished_granite")
    g.fill(8, 11, 4, 16, 11, 9, "minecraft:stone_bricks")
    # Crenellated bridge battlements (y=12) on both front (z=11) and rear (z=2)
    for x in range(8, 17):
        g.set(x, 12, 2, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
        g.set(x, 12, 11, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
    # Central village emblem / keystone banner above the arch
    g.fill(11, 9, 10, 13, 10, 10, "minecraft:red_terracotta")
    g.set(12, 10, 10, "minecraft:ochre_froglight")
    g.fill(11, 9, 3, 13, 10, 3, "minecraft:red_terracotta")
    g.set(12, 10, 3, "minecraft:ochre_froglight")

    # Carve wide 5-wide, 6-high arched passage (x=10..14, y=2..7, z=3..10)
    g.clear(10, 2, 3, 14, 6, 10)
    g.clear(11, 7, 3, 13, 7, 10)
    # Curved granite archivolts at front (z=10), rear (z=3), and center ribs (z=6..7)
    for az in (3, 6, 7, 10):
        g.set(10, 6, az, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
        g.set(14, 6, az, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
        g.set(11, 7, az, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
        g.set(13, 7, az, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
        g.set(12, 7, az, "minecraft:polished_granite_slab", {"type": "top"})
    # Archway ceiling paper lanterns
    g.set(12, 7, 5, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})
    g.set(12, 7, 8, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

    # Flanking front stone_lantern pedestals (solid stone bases, outdoors)
    for lx in (8, 16):
        g.set(lx, 2, 12, "minecraft:polished_granite")
        g.set(lx, 3, 12, "shinobi:stone_lantern", {"facing": "south"})

    # Rear stone_lantern pedestals (facing north into the village)
    for lx in (8, 16):
        g.set(lx, 2, 1, "minecraft:polished_granite")
        g.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": "north"})

    # Preserve EXACT jigsaw entry block at (12, 2, 14)
    g.jigsaw(12, 2, 14, "south_up", "shinobi:entry", "shinobi:entry",
             "minecraft:empty", "minecraft:air", "rollable")

    g.save(OUT_PATH)


def main() -> int:
    build_iwa_gate()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
