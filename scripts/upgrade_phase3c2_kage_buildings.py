#!/usr/bin/env python3
"""
Phase 3C-2 Monumental Kage Building Generator (pure Python stdlib).

Rebuilds all 5 village center Kage buildings while preserving:
  - Exact horizontal footprints (29x29 Konoha/Suna/Iwa, 27x27 Kiri/Kumo)
  - All 4 minecraft:jigsaw blocks (including south_up -> shinobi:<village>_gate_unique)
  - All existing entities (NPCs/villagers) from each original .nbt
  - Each village loot chest (shinobi:chests/<village>_village)
  - Clear open north courtyard for VillageMissionBoardPostProcessor
  - Strict Phase 3B/3C architectural rules:
      * Solid-backed interior stairs with 3-block headroom (y+1..y+3) and guard railings
      * 2-wide paired double shoji_door or 3+ wide open arched gateways (no single doors)
      * shinobi:paper_lantern indoors only; shinobi:stone_lantern outdoors only
      * Explicit minecraft:air padding throughout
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
    get_props,
    make_palette_entry,
)

REPO_ROOT = SCRIPT_DIR.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"

TAG_LIST = 9
SHJOI_EW = {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"}
SHOJI_NS = {"east": "false", "west": "false", "north": "true", "south": "true", "waterlogged": "false"}


def load_preserved_metadata(filename: str):
    """Extracts original jigsaws and entities from an existing Kage building NBT."""
    path = STRUCT_DIR / filename
    _, root = NBTCodec.load(path)
    palette = root["palette"][1]
    blocks = root["blocks"][1]
    jigsaws = []
    for b in blocks:
        st = palette[b["state"][1]]
        if st["Name"][1] == "minecraft:jigsaw":
            pos = tuple(b["pos"][1])
            props = get_props(st)
            nbt = b["nbt"][1]
            jigsaws.append((pos, props, nbt))
    entities = root.get("entities", (TAG_LIST, TypedList(TAG_COMPOUND)))[1]
    return jigsaws, entities


class KageBuilder:
    def __init__(self, filename: str, sx: int, sy: int, sz: int, village: str):
        self.filename = filename
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.village = village
        self.grid: dict[tuple[int, int, int], tuple[str, dict[str, str]]] = {}
        self.chest_blocks: dict[tuple[int, int, int], tuple[dict[str, str], dict]] = {}
        self.jigsaws, self.entities = load_preserved_metadata(filename)
        self.clear(0, 0, 0, sx - 1, sy - 1, sz - 1)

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

    def pillars(self, xs, zs, y1: int, y2: int, name: str, props: dict[str, str] | None = None):
        for x in xs:
            for z in zs:
                self.fill(x, y1, z, x, y2, z, name, props)

    def paper_lantern(self, x: int, y: int, z: int, face: str = "ceiling", facing: str = "south"):
        self.set(x, y, z, "shinobi:paper_lantern", {"face": face, "facing": facing, "waterlogged": "false"})

    def stone_lantern(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:stone_lantern", {"facing": facing})

    def scroll_shelf(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:scroll_shelf", {"facing": facing})

    def chabudai(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:chabudai_table", {"facing": facing})

    def zabuton(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:zabuton_cushion", {"facing": facing})

    def bonsai(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:bonsai_tree", {"facing": facing})

    def weapon_rack(self, x: int, y: int, z: int, facing: str = "east"):
        self.set(x, y, z, "shinobi:weapon_rack", {"facing": facing})

    def noren(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:noren_curtain", {"facing": facing})

    def shoji_ew(self, x: int, y: int, z: int):
        self.set(x, y, z, "shinobi:shoji_panel", SHJOI_EW)

    def shoji_ns(self, x: int, y: int, z: int):
        self.set(x, y, z, "shinobi:shoji_panel", SHOJI_NS)

    def double_shoji_door(self, x_left: int, y: int, z: int, facing: str = "south"):
        self.set(x_left, y, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "lower", "hinge": "left", "open": "false", "powered": "false"})
        self.set(x_left, y + 1, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "upper", "hinge": "left", "open": "false", "powered": "false"})
        self.set(x_left + 1, y, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "lower", "hinge": "right", "open": "false", "powered": "false"})
        self.set(x_left + 1, y + 1, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "upper", "hinge": "right", "open": "false", "powered": "false"})

    def loot_chest(self, x: int, y: int, z: int, facing: str = "south"):
        props = {"facing": facing, "type": "single", "waterlogged": "false"}
        nbt = {
            "id": (TAG_STRING, "minecraft:chest"),
            "LootTable": (TAG_STRING, f"shinobi:chests/{self.village}_village"),
        }
        self.chest_blocks[(x, y, z)] = (props, nbt)

    def solid_stair_run_north(self, x1: int, x2: int, y_start: int, y_floor_top: int,
                              z_start: int, stair_block: str, body_block: str, railing_x: int | None = None,
                              railing_block: str = "minecraft:dark_oak_fence"):
        """Builds a solid-backed north-ascending staircase ending flush at y_floor_top (no jump) with L-railing."""
        steps = (y_floor_top - y_start) + 1
        for i in range(steps):
            y = y_start + i
            z = z_start - i
            for x in range(x1, x2 + 1):
                for fy in range(y_start, y):
                    self.set(x, fy, z, body_block)
                self.set(x, y, z, stair_block, {"facing": "north", "half": "bottom"})
                self.clear(x, y + 1, z, x, min(self.sy - 1, y + 3), z)
        # Clear floor opening above ascending steps (leave north exit at z_start - steps open)
        self.clear(x1, y_floor_top, z_start - steps + 2, x2, min(self.sy - 1, y_floor_top + 3), z_start)
        if railing_x is not None:
            for z in range(z_start - steps + 2, z_start + 2):
                self.set(railing_x, y_floor_top + 1, z, railing_block)
            for x in range(min(x1, railing_x), max(x2, railing_x) + 1):
                self.set(x, y_floor_top + 1, z_start + 1, railing_block)

    def save(self):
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
                            "pos": (TAG_LIST, TypedList(TAG_INT, [x, y, z])),
                            "state": (TAG_INT, st_idx),
                            "nbt": (TAG_COMPOUND, nbt),
                        })
                    elif pos in self.chest_blocks:
                        props, nbt = self.chest_blocks[pos]
                        st_idx = get_idx("minecraft:chest", props)
                        blocks_list.append({
                            "pos": (TAG_LIST, TypedList(TAG_INT, [x, y, z])),
                            "state": (TAG_INT, st_idx),
                            "nbt": (TAG_COMPOUND, nbt),
                        })
                    else:
                        name, props = self.grid.get(pos, ("minecraft:air", {}))
                        st_idx = get_idx(name, props)
                        blocks_list.append({
                            "pos": (TAG_LIST, TypedList(TAG_INT, [x, y, z])),
                            "state": (TAG_INT, st_idx),
                        })

        root = {
            "size": (TAG_LIST, TypedList(TAG_INT, [self.sx, self.sy, self.sz])),
            "entities": (TAG_LIST, self.entities),
            "blocks": (TAG_LIST, blocks_list),
            "palette": (TAG_LIST, TypedList(TAG_COMPOUND, palette_entries)),
            "DataVersion": (TAG_INT, 4189),
        }
        out_path = STRUCT_DIR / self.filename
        NBTCodec.save(out_path, "", root)
        print(f"[KAGE] {self.filename:22s} size={[self.sx, self.sy, self.sz]} palette={len(palette_entries)} blocks={len(blocks_list)} jigsaws={len(self.jigsaws)}")


# ---------------------------------------------------------------------------
# 1. Konoha — Hokage Residence (29 x 24 x 29, 2 stories)
# ---------------------------------------------------------------------------
def build_konoha_plaza():
    b = KageBuilder("konoha_plaza.nbt", 29, 24, 29, "konoha")

    # Open village plaza apron (keeps MissionBoard clear at (18, 2, 5))
    b.fill(0, 0, 0, 28, 0, 28, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 28, 1, 28, "minecraft:polished_andesite")
    # Clean stone cross-roads to all 4 jigsaws
    b.fill(12, 1, 0, 16, 1, 28, "minecraft:stone_bricks")
    b.fill(0, 1, 12, 28, 1, 16, "minecraft:stone_bricks")
    # Framed courtyard planters flanking south entrance
    for px in (4, 22):
        b.fill(px, 1, 23, px + 2, 1, 25, "minecraft:grass_block")
        b.set(px + 1, 2, 24, "shinobi:bonsai_tree", {"facing": "south"})

    # Monumental Hokage Mansion Footprint (x=6..22, z=7..21)
    b.fill(6, 1, 7, 22, 1, 21, "minecraft:stone_bricks")
    b.fill(7, 1, 8, 21, 1, 20, "shinobi:tatami")

    # 1st Floor (y=2..7): White shikkui_plaster + dark shikkui_timber_wall framing
    b.ring(6, 7, 22, 21, 2, 2, "minecraft:stone_bricks")
    b.ring(6, 7, 22, 21, 3, 6, "shinobi:shikkui_plaster")
    b.ring(6, 7, 22, 21, 7, 7, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([6, 10, 18, 22], [7, 21], 2, 7, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([6, 22], [11, 17], 2, 7, "shinobi:shikkui_timber_wall", {"axis": "y"})

    # Wide 3+ arched main entrances (south main + east/west/north cross-axis)
    b.clear(12, 2, 21, 16, 5, 21)  # 5-wide south grand entrance
    b.set(12, 5, 21, "minecraft:dark_oak_stairs", {"facing": "east", "half": "top"})
    b.set(16, 5, 21, "minecraft:dark_oak_stairs", {"facing": "west", "half": "top"})
    b.clear(13, 2, 7, 15, 4, 7)    # 3-wide north plaza exit (toward Mission Board)
    b.clear(6, 2, 13, 6, 4, 15)    # 3-wide west avenue link
    b.clear(22, 2, 13, 22, 4, 15)  # 3-wide east avenue link

    # Front outdoor stone_lantern pedestals
    for lx in (10, 18):
        b.set(lx, 2, 23, "minecraft:stone_bricks")
        b.stone_lantern(lx, 3, 23, facing="south")
        b.set(lx, 2, 6, "minecraft:stone_bricks")
        b.stone_lantern(lx, 3, 6, facing="north")

    # 1st floor windows (2-high shoji_panel)
    for x in (8, 20):
        for z in (7, 21):
            b.set(x, 3, z, "minecraft:stone_bricks")
            b.shoji_ew(x, 4, z)
            b.shoji_ew(x, 5, z)
    for z in (9, 19):
        for x in (6, 22):
            if x == 6 and z == 19:
                continue  # Keep wall behind west stair solid
            b.set(x, 3, z, "minecraft:stone_bricks")
            b.shoji_ns(x, 4, z)
            b.shoji_ns(x, 5, z)

    # 1st Floor Interior: Reception hall, tatami waiting corner, archives, loot chest
    b.scroll_shelf(11, 2, 8, facing="south")
    b.scroll_shelf(12, 2, 8, facing="south")
    b.scroll_shelf(16, 2, 8, facing="south")
    b.scroll_shelf(17, 2, 8, facing="south")
    b.chabudai(19, 2, 18, facing="west")
    b.zabuton(18, 2, 18, facing="east")
    b.zabuton(20, 2, 18, facing="west")
    b.set(20, 2, 10, "minecraft:dark_oak_planks")
    b.bonsai(20, 3, 10, facing="west")
    b.loot_chest(19, 2, 8, facing="south")
    b.paper_lantern(11, 7, 11, face="ceiling")
    b.paper_lantern(17, 7, 11, face="ceiling")
    b.paper_lantern(11, 7, 18, face="ceiling")
    b.paper_lantern(17, 7, 18, face="ceiling")

    # Second Floor Slab (y=8) + Sweeping lower kawara eaves (y=8)
    b.fill(6, 8, 7, 22, 8, 21, "minecraft:dark_oak_planks")
    b.fill(8, 8, 9, 20, 8, 19, "shinobi:tatami")
    for x in range(4, 25):
        b.set(x, 8, 5, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 8, 6, "shinobi:kawara_tiles")
        b.set(x, 8, 22, "shinobi:kawara_tiles")
        b.set(x, 8, 23, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(6, 23):
        b.set(4, 8, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(5, 8, z, "shinobi:kawara_tiles")
        b.set(23, 8, z, "shinobi:kawara_tiles")
        b.set(24, 8, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})

    # Solid-backed 2-wide stairs along inner west wall (x=7..8, y=2..7, z=17..12)
    b.solid_stair_run_north(8, 9, 2, 8, 17, "minecraft:dark_oak_stairs", "minecraft:dark_oak_planks",
                            railing_x=10, railing_block="minecraft:dark_oak_fence")

    # 2nd Floor (y=9..14): Iconic Red Terracotta Hokage Mansion body
    b.ring(7, 8, 21, 20, 9, 13, "minecraft:red_terracotta")
    b.ring(7, 8, 21, 20, 14, 14, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([7, 21], [8, 20], 9, 14, "minecraft:red_nether_bricks")
    # Iconic wide Hokage Office front windows overlooking the plaza
    for x in (11, 12, 13, 15, 16, 17):
        b.set(x, 9, 20, "minecraft:red_nether_bricks")
        b.shoji_ew(x, 10, 20)
        b.shoji_ew(x, 11, 20)
        b.shoji_ew(x, 12, 20)
    # Side & rear windows
    for z in (11, 14, 17):
        for x in (7, 21):
            b.shoji_ns(x, 10, z)
            b.shoji_ns(x, 11, z)
    for x in range(9, 20):
        b.shoji_ew(x, 10, 8)
        b.shoji_ew(x, 11, 8)

    # 2nd Floor Interior: Hokage Office (desk, high-backed chair, scroll shelves, meeting corner)
    b.fill(12, 9, 12, 16, 9, 12, "minecraft:dark_oak_planks")  # Hokage desk
    b.set(14, 9, 10, "minecraft:red_nether_brick_stairs", {"facing": "south", "half": "bottom"})  # Chair
    for sx in (11, 12, 13, 15, 16, 17):
        b.scroll_shelf(sx, 9, 9, facing="south")
    b.chabudai(18, 9, 16, facing="west")
    b.zabuton(17, 9, 16, facing="east")
    b.zabuton(19, 9, 16, facing="west")
    b.set(19, 9, 10, "minecraft:dark_oak_planks")
    b.bonsai(19, 10, 10, facing="south")
    b.paper_lantern(11, 14, 11, face="ceiling")
    b.paper_lantern(17, 14, 11, face="ceiling")
    b.paper_lantern(11, 14, 17, face="ceiling")
    b.paper_lantern(17, 14, 17, face="ceiling")

    # Ceiling (y=15) & Grand Sweeping Kawara Crown Roof with Red/Gold Accent Ridge (y=15..22)
    b.fill(7, 15, 8, 21, 15, 20, "minecraft:red_terracotta")
    for step in range(5):
        y = 15 + step
        ox1, ox2 = 5 + step, 23 - step
        oz1, oz2 = 6 + step, 22 - step
        b.fill(ox1, y, oz1, ox2, y, oz2, "shinobi:kawara_tiles")
        for x in range(ox1, ox2 + 1):
            b.set(x, y, oz1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
            b.set(x, y, oz2, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
        for z in range(oz1, oz2 + 1):
            b.set(ox1, y, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
            b.set(ox2, y, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})
    # Red & gold ridge crown (y=20..21)
    b.fill(10, 20, 11, 18, 20, 17, "minecraft:red_nether_bricks")
    b.fill(11, 21, 13, 17, 21, 15, "shinobi:kawara_slab", {"type": "bottom"})
    b.set(14, 21, 14, "minecraft:gold_block")
    b.set(14, 22, 14, "minecraft:ochre_froglight")

    b.save()


# ---------------------------------------------------------------------------
# 2. Suna — Kazekage Dome (29 x 25 x 29, 2 stories + true stepped dome)
# ---------------------------------------------------------------------------
def build_suna_dome():
    b = KageBuilder("suna_dome.nbt", 29, 25, 29, "suna")

    b.fill(0, 0, 0, 28, 0, 28, "minecraft:sandstone")
    b.fill(0, 1, 0, 28, 1, 28, "minecraft:smooth_sandstone")
    b.fill(12, 1, 0, 16, 1, 28, "minecraft:cut_sandstone")
    b.fill(0, 1, 12, 28, 1, 16, "minecraft:cut_sandstone")

    # Wide octagonal/square sandstone base (x=6..22, z=7..21)
    b.fill(6, 1, 7, 22, 1, 21, "minecraft:cut_sandstone")
    b.fill(8, 1, 9, 20, 1, 19, "shinobi:tatami")

    # 1st Floor (y=2..7): Buttressed sandstone walls + terracotta trim
    b.ring(6, 7, 22, 21, 2, 2, "minecraft:cut_sandstone")
    b.ring(6, 7, 22, 21, 3, 6, "minecraft:sandstone")
    b.ring(6, 7, 22, 21, 7, 7, "minecraft:terracotta")
    b.pillars([6, 22], [7, 21], 2, 7, "minecraft:chiseled_sandstone")
    # Projecting corner buttresses
    for bx in (5, 23):
        for bz in (7, 21):
            b.fill(bx, 2, bz, bx, 6, bz, "minecraft:cut_sandstone")
            b.set(bx, 7, bz, "minecraft:sandstone_stairs",
                  {"facing": "east" if bx == 5 else "west", "half": "bottom"})

    # Wide arched entrances on all 4 axes
    b.clear(12, 2, 21, 16, 5, 21)
    b.set(12, 5, 21, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
    b.set(16, 5, 21, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
    for nx in (13, 14, 15):
        b.noren(nx, 4, 21, facing="south")
    b.clear(13, 2, 7, 15, 4, 7)
    # Keep west wall solid behind stair (no side doorway colliding with stair body)
    b.clear(22, 2, 13, 22, 4, 15)

    for lx in (10, 18):
        b.set(lx, 2, 23, "minecraft:cut_sandstone")
        b.stone_lantern(lx, 3, 23, facing="south")
        b.set(lx, 2, 6, "minecraft:cut_sandstone")
        b.stone_lantern(lx, 3, 6, facing="north")

    # 1st Floor Interior: cool shikkui_plaster inner lining, archives & waiting corner
    b.scroll_shelf(11, 2, 8, facing="south")
    b.scroll_shelf(12, 2, 8, facing="south")
    b.scroll_shelf(16, 2, 8, facing="south")
    b.scroll_shelf(17, 2, 8, facing="south")
    b.chabudai(19, 2, 18, facing="west")
    b.zabuton(18, 2, 18, facing="east")
    b.zabuton(20, 2, 18, facing="west")
    b.loot_chest(19, 2, 8, facing="south")
    b.set(20, 2, 10, "minecraft:cut_sandstone")
    b.bonsai(20, 3, 10, facing="west")
    b.paper_lantern(11, 7, 11, face="ceiling")
    b.paper_lantern(17, 7, 11, face="ceiling")
    b.paper_lantern(11, 7, 18, face="ceiling")
    b.paper_lantern(17, 7, 18, face="ceiling")

    # 2nd Floor Slab (y=8) + Solid-backed stairs on west wall
    b.fill(6, 8, 7, 22, 8, 21, "minecraft:smooth_sandstone")
    b.solid_stair_run_north(8, 9, 2, 8, 17, "minecraft:sandstone_stairs", "minecraft:cut_sandstone",
                            railing_x=10, railing_block="minecraft:sandstone_wall")

    # 2nd Floor (y=9..13): Kazekage Office Drum
    b.ring(7, 8, 21, 20, 9, 12, "minecraft:sandstone")
    b.ring(7, 8, 21, 20, 13, 13, "minecraft:terracotta")
    b.pillars([7, 21], [8, 20], 9, 13, "minecraft:chiseled_sandstone")
    # Arched office windows & south viewing balcony
    b.clear(13, 9, 20, 15, 11, 20)  # Open onto small balcony
    for x in (12, 13, 14, 15, 16):
        b.set(x, 9, 21, "minecraft:sandstone_wall")
    for x in (9, 10, 18, 19):
        b.shoji_ew(x, 10, 20)
        b.shoji_ew(x, 11, 20)
    for x in range(9, 20):
        b.shoji_ew(x, 10, 8)
        b.shoji_ew(x, 11, 8)
    for z in (11, 14, 17):
        b.shoji_ns(7, 10, z)
        b.shoji_ns(7, 11, z)
        b.shoji_ns(21, 10, z)
        b.shoji_ns(21, 11, z)

    # 2nd Floor Interior: Kazekage Office
    b.fill(12, 9, 12, 16, 9, 12, "minecraft:cut_sandstone")
    b.set(14, 9, 10, "minecraft:sandstone_stairs", {"facing": "south", "half": "bottom"})
    for sx in (11, 12, 13, 15, 16, 17):
        b.scroll_shelf(sx, 9, 9, facing="south")
    b.chabudai(18, 9, 16, facing="west")
    b.zabuton(17, 9, 16, facing="east")
    b.zabuton(19, 9, 16, facing="west")
    b.set(19, 9, 10, "minecraft:cut_sandstone")
    b.bonsai(19, 10, 10, facing="south")
    b.paper_lantern(11, 13, 11, face="ceiling")
    b.paper_lantern(17, 13, 11, face="ceiling")
    b.paper_lantern(11, 13, 17, face="ceiling")
    b.paper_lantern(17, 13, 17, face="ceiling")

    # True Multi-Tiered Circular Sandstone & Terracotta Dome (y=14..23)
    cx, cz = 14, 14
    dome_layers = [
        (14, 7.2, "minecraft:cut_sandstone"),
        (15, 6.8, "minecraft:sandstone"),
        (16, 6.3, "minecraft:terracotta"),
        (17, 5.7, "minecraft:sandstone"),
        (18, 5.0, "minecraft:smooth_sandstone"),
        (19, 4.1, "minecraft:terracotta"),
        (20, 3.1, "minecraft:smooth_sandstone"),
        (21, 2.0, "minecraft:cut_sandstone"),
        (22, 1.0, "minecraft:ochre_froglight"),
    ]
    for y, radius, mat in dome_layers:
        r2 = radius * radius
        for x in range(cx - 8, cx + 9):
            for z in range(cz - 8, cz + 9):
                d2 = (x - cx) ** 2 + (z - cz) ** 2
                if d2 <= r2:
                    if y == 14 or d2 >= (radius - 1.2) ** 2 or y >= 21:
                        b.set(x, y, z, mat)
    b.set(14, 23, 14, "minecraft:sandstone_wall")
    b.set(14, 24, 14, "minecraft:lightning_rod", {"facing": "up"})

    b.save()


# ---------------------------------------------------------------------------
# 3. Kiri — Mizukage Tower (27 x 26 x 27, 3 stories + pagoda eaves)
# ---------------------------------------------------------------------------
def build_kiri_tower():
    b = KageBuilder("kiri_tower.nbt", 27, 26, 27, "kiri")

    b.fill(0, 0, 0, 26, 0, 26, "minecraft:dark_prismarine")
    b.fill(0, 1, 0, 26, 1, 26, "minecraft:stone_bricks")
    b.fill(11, 1, 0, 15, 1, 26, "minecraft:prismarine_bricks")
    b.fill(0, 1, 11, 26, 1, 15, "minecraft:prismarine_bricks")
    # Framed corner mist canal basins (strictly inside boundaries)
    for bx in (2, 22):
        for bz in (2, 22):
            b.fill(bx, 1, bz, bx + 2, 1, bz + 2, "minecraft:water")

    # 3-Story Pagoda Base Footprint (x=6..20, z=6..20)
    b.fill(6, 1, 6, 20, 1, 20, "minecraft:dark_prismarine")
    b.fill(7, 1, 7, 19, 1, 19, "shinobi:tatami")

    # Floor 1 (y=2..6): Dark prismarine & stone-brick canal entrance hall
    b.ring(6, 6, 20, 20, 2, 5, "minecraft:dark_prismarine")
    b.ring(6, 6, 20, 20, 6, 6, "minecraft:prismarine_bricks")
    b.pillars([6, 20], [6, 20], 2, 6, "minecraft:stone_bricks")
    b.clear(11, 2, 20, 15, 4, 20)
    b.clear(12, 2, 6, 14, 4, 6)
    b.clear(20, 2, 12, 20, 4, 14)
    for lx in (9, 17):
        b.set(lx, 2, 22, "minecraft:dark_prismarine")
        b.stone_lantern(lx, 3, 22, facing="south")
        b.set(lx, 2, 5, "minecraft:dark_prismarine")
        b.stone_lantern(lx, 3, 5, facing="north")
    b.weapon_rack(9, 2, 7, facing="south")
    b.weapon_rack(17, 2, 7, facing="south")
    b.scroll_shelf(11, 2, 7, facing="south")
    b.scroll_shelf(15, 2, 7, facing="south")
    b.loot_chest(18, 2, 8, facing="west")
    b.paper_lantern(10, 6, 10, face="ceiling")
    b.paper_lantern(16, 6, 10, face="ceiling")
    b.paper_lantern(10, 6, 16, face="ceiling")
    b.paper_lantern(16, 6, 16, face="ceiling")

    # Floor 2 Slab (y=7) + Sweeping kawara eaves + Stair 1->2
    b.fill(6, 7, 6, 20, 7, 20, "minecraft:dark_prismarine")
    b.fill(8, 7, 8, 18, 7, 18, "shinobi:tatami")
    for x in range(4, 23):
        b.set(x, 7, 4, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 7, 5, "shinobi:kawara_tiles")
        b.set(x, 7, 21, "shinobi:kawara_tiles")
        b.set(x, 7, 22, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(5, 22):
        b.set(4, 7, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(5, 7, z, "shinobi:kawara_tiles")
        b.set(21, 7, z, "shinobi:kawara_tiles")
        b.set(22, 7, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})

    b.solid_stair_run_north(8, 9, 2, 7, 16, "minecraft:dark_prismarine_stairs", "minecraft:dark_prismarine",
                            railing_x=10, railing_block="minecraft:stone_brick_wall")

    # Floor 2 (y=8..12): Tea & Council Room
    b.ring(7, 7, 19, 19, 8, 11, "shinobi:shikkui_plaster")
    b.ring(7, 7, 19, 19, 12, 12, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([7, 19], [7, 19], 8, 12, "shinobi:shikkui_timber_wall", {"axis": "y"})
    for x in (10, 13, 16):
        b.shoji_ew(x, 9, 19); b.shoji_ew(x, 10, 19)
        b.shoji_ew(x, 9, 7); b.shoji_ew(x, 10, 7)
    for z in (10, 13, 16):
        if z != 16:
            b.shoji_ns(7, 9, z); b.shoji_ns(7, 10, z)
        b.shoji_ns(19, 9, z); b.shoji_ns(19, 10, z)
    b.chabudai(13, 8, 13, facing="south")
    b.zabuton(12, 8, 13, facing="east")
    b.zabuton(14, 8, 13, facing="west")
    b.scroll_shelf(12, 8, 8, facing="south")
    b.scroll_shelf(14, 8, 8, facing="south")
    b.set(15, 8, 8, "minecraft:dark_prismarine")
    b.bonsai(15, 9, 8, facing="south")
    b.paper_lantern(10, 12, 10, face="ceiling")
    b.paper_lantern(16, 12, 10, face="ceiling")
    b.paper_lantern(10, 12, 16, face="ceiling")
    b.paper_lantern(16, 12, 16, face="ceiling")

    # Floor 3 Slab (y=13) + Eaves + Stair 2->3 (east side)
    b.fill(7, 13, 7, 19, 13, 19, "minecraft:dark_prismarine")
    b.fill(9, 13, 9, 17, 13, 17, "shinobi:tatami")
    for x in range(5, 22):
        b.set(x, 13, 5, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 13, 6, "shinobi:kawara_tiles")
        b.set(x, 13, 20, "shinobi:kawara_tiles")
        b.set(x, 13, 21, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(6, 21):
        b.set(5, 13, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(6, 13, z, "shinobi:kawara_tiles")
        b.set(20, 13, z, "shinobi:kawara_tiles")
        b.set(21, 13, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})

    b.solid_stair_run_north(16, 17, 8, 13, 16, "minecraft:dark_prismarine_stairs", "minecraft:dark_prismarine",
                            railing_x=15, railing_block="minecraft:stone_brick_wall")

    # Floor 3 (y=14..18): Mizukage Office
    b.ring(8, 8, 18, 18, 14, 17, "shinobi:shikkui_plaster")
    b.ring(8, 8, 18, 18, 18, 18, "minecraft:dark_prismarine")
    b.pillars([8, 18], [8, 18], 14, 18, "shinobi:shikkui_timber_wall", {"axis": "y"})
    for x in range(10, 17):
        b.shoji_ew(x, 15, 18); b.shoji_ew(x, 16, 18)
        b.shoji_ew(x, 15, 8); b.shoji_ew(x, 16, 8)
    for z in range(10, 17):
        b.shoji_ns(8, 15, z); b.shoji_ns(8, 16, z)
        b.shoji_ns(18, 15, z); b.shoji_ns(18, 16, z)
    b.fill(11, 14, 12, 15, 14, 12, "minecraft:dark_prismarine")
    b.set(13, 14, 10, "minecraft:dark_prismarine_stairs", {"facing": "south", "half": "bottom"})
    b.scroll_shelf(12, 14, 9, facing="south")
    b.scroll_shelf(14, 14, 9, facing="south")
    b.set(10, 14, 9, "minecraft:dark_prismarine")
    b.bonsai(10, 15, 9, facing="south")
    b.paper_lantern(11, 18, 11, face="ceiling")
    b.paper_lantern(15, 18, 11, face="ceiling")
    b.paper_lantern(11, 18, 15, face="ceiling")
    b.paper_lantern(15, 18, 15, face="ceiling")

    # Pagoda Roof Crown (y=19..24) with embedded sea_lantern spire
    for step in range(5):
        y = 19 + step
        ox1, ox2 = 6 + step, 20 - step
        oz1, oz2 = 6 + step, 20 - step
        b.fill(ox1, y, oz1, ox2, y, oz2, "shinobi:kawara_tiles")
        for x in range(ox1, ox2 + 1):
            b.set(x, y, oz1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
            b.set(x, y, oz2, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
        for z in range(oz1, oz2 + 1):
            b.set(ox1, y, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
            b.set(ox2, y, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})
    b.fill(11, 23, 11, 15, 23, 15, "shinobi:kawara_slab", {"type": "bottom"})
    b.set(13, 23, 13, "minecraft:sea_lantern")
    b.set(13, 24, 13, "minecraft:lightning_rod", {"facing": "up"})

    b.save()


# ---------------------------------------------------------------------------
# 4. Kumo — Raikage Peak Tower (27 x 27 x 27, 3 stories, high snow contrast)
# ---------------------------------------------------------------------------
def build_kumo_peak_tower():
    b = KageBuilder("kumo_peak_tower.nbt", 27, 27, 27, "kumo")

    b.fill(0, 0, 0, 26, 0, 26, "minecraft:deepslate_bricks")
    b.fill(0, 1, 0, 26, 1, 26, "minecraft:polished_diorite")
    b.fill(11, 1, 0, 15, 1, 26, "minecraft:quartz_bricks")
    b.fill(0, 1, 11, 26, 1, 15, "minecraft:quartz_bricks")
    # Dark deepslate curb borders for high snow contrast
    for i in range(0, 27):
        b.set(i, 1, 11, "minecraft:deepslate_bricks")
        b.set(i, 1, 15, "minecraft:deepslate_bricks")
        b.set(11, 1, i, "minecraft:deepslate_bricks")
        b.set(15, 1, i, "minecraft:deepslate_bricks")

    # 3-Story Tower Base (x=6..20, z=6..20)
    b.fill(6, 1, 6, 20, 1, 20, "minecraft:deepslate_bricks")
    b.fill(7, 1, 7, 19, 1, 19, "shinobi:tatami")

    # Floor 1 (y=2..6): High-contrast deepslate base + white shikkui + dark timber
    b.ring(6, 6, 20, 20, 2, 3, "minecraft:deepslate_bricks")
    b.ring(6, 6, 20, 20, 4, 5, "shinobi:shikkui_plaster")
    b.ring(6, 6, 20, 20, 6, 6, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([6, 20], [6, 20], 2, 6, "minecraft:deepslate_bricks")
    b.clear(11, 2, 20, 15, 4, 20)
    b.clear(12, 2, 6, 14, 4, 6)
    b.clear(20, 2, 12, 20, 4, 14)
    for lx in (9, 17):
        b.set(lx, 2, 22, "minecraft:deepslate_bricks")
        b.stone_lantern(lx, 3, 22, facing="south")
        b.set(lx, 2, 5, "minecraft:deepslate_bricks")
        b.stone_lantern(lx, 3, 5, facing="north")
    b.weapon_rack(9, 2, 7, facing="south")
    b.weapon_rack(17, 2, 7, facing="south")
    b.scroll_shelf(11, 2, 7, facing="south")
    b.scroll_shelf(15, 2, 7, facing="south")
    b.loot_chest(18, 2, 8, facing="west")
    b.paper_lantern(10, 6, 10, face="ceiling")
    b.paper_lantern(16, 6, 10, face="ceiling")
    b.paper_lantern(10, 6, 16, face="ceiling")
    b.paper_lantern(16, 6, 16, face="ceiling")

    # Floor 2 Slab (y=7) + Kawara eaves + Stair 1->2
    b.fill(6, 7, 6, 20, 7, 20, "minecraft:quartz_bricks")
    b.fill(8, 7, 8, 18, 7, 18, "shinobi:tatami")
    for x in range(4, 23):
        b.set(x, 7, 4, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 7, 5, "shinobi:kawara_tiles")
        b.set(x, 7, 21, "shinobi:kawara_tiles")
        b.set(x, 7, 22, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(5, 22):
        b.set(4, 7, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(5, 7, z, "shinobi:kawara_tiles")
        b.set(21, 7, z, "shinobi:kawara_tiles")
        b.set(22, 7, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})

    b.solid_stair_run_north(8, 9, 2, 7, 16, "minecraft:deepslate_brick_stairs", "minecraft:deepslate_bricks",
                            railing_x=10, railing_block="minecraft:deepslate_brick_wall")

    # Floor 2 (y=8..12): Strategy & Archive Room
    b.ring(7, 7, 19, 19, 8, 11, "shinobi:shikkui_plaster")
    b.ring(7, 7, 19, 19, 12, 12, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([7, 19], [7, 19], 8, 12, "shinobi:shikkui_timber_wall", {"axis": "y"})
    for x in (10, 13, 16):
        b.shoji_ew(x, 9, 19); b.shoji_ew(x, 10, 19)
        b.shoji_ew(x, 9, 7); b.shoji_ew(x, 10, 7)
    for z in (10, 13, 16):
        if z != 16:
            b.shoji_ns(7, 9, z); b.shoji_ns(7, 10, z)
        b.shoji_ns(19, 9, z); b.shoji_ns(19, 10, z)
    b.chabudai(13, 8, 13, facing="south")
    b.zabuton(12, 8, 13, facing="east")
    b.zabuton(14, 8, 13, facing="west")
    b.scroll_shelf(11, 8, 8, facing="south")
    b.scroll_shelf(12, 8, 8, facing="south")
    b.scroll_shelf(14, 8, 8, facing="south")
    b.scroll_shelf(15, 8, 8, facing="south")
    b.paper_lantern(10, 12, 10, face="ceiling")
    b.paper_lantern(16, 12, 10, face="ceiling")
    b.paper_lantern(10, 12, 16, face="ceiling")
    b.paper_lantern(16, 12, 16, face="ceiling")

    # Floor 3 Slab (y=13) + Eaves + Stair 2->3
    b.fill(7, 13, 7, 19, 13, 19, "minecraft:quartz_bricks")
    b.fill(9, 13, 9, 17, 13, 17, "shinobi:tatami")
    for x in range(5, 22):
        b.set(x, 13, 5, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 13, 6, "shinobi:kawara_tiles")
        b.set(x, 13, 20, "shinobi:kawara_tiles")
        b.set(x, 13, 21, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(6, 21):
        b.set(5, 13, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(6, 13, z, "shinobi:kawara_tiles")
        b.set(20, 13, z, "shinobi:kawara_tiles")
        b.set(21, 13, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})

    b.solid_stair_run_north(16, 17, 8, 13, 16, "minecraft:deepslate_brick_stairs", "minecraft:deepslate_bricks",
                            railing_x=15, railing_block="minecraft:deepslate_brick_wall")

    # Floor 3 (y=14..18): Raikage Office
    b.ring(8, 8, 18, 18, 14, 17, "shinobi:shikkui_plaster")
    b.ring(8, 8, 18, 18, 18, 18, "minecraft:blue_terracotta")
    b.pillars([8, 18], [8, 18], 14, 18, "minecraft:deepslate_bricks")
    for x in range(10, 17):
        b.shoji_ew(x, 15, 18); b.shoji_ew(x, 16, 18)
        b.shoji_ew(x, 15, 8); b.shoji_ew(x, 16, 8)
    for z in range(10, 17):
        b.shoji_ns(8, 15, z); b.shoji_ns(8, 16, z)
        b.shoji_ns(18, 15, z); b.shoji_ns(18, 16, z)
    b.fill(11, 14, 12, 15, 14, 12, "minecraft:deepslate_bricks")
    b.set(13, 14, 10, "minecraft:deepslate_brick_stairs", {"facing": "south", "half": "bottom"})
    b.scroll_shelf(12, 14, 9, facing="south")
    b.scroll_shelf(14, 14, 9, facing="south")
    b.set(10, 14, 9, "minecraft:deepslate_bricks")
    b.bonsai(10, 15, 9, facing="south")
    b.paper_lantern(11, 18, 11, face="ceiling")
    b.paper_lantern(15, 18, 11, face="ceiling")
    b.paper_lantern(11, 18, 15, face="ceiling")
    b.paper_lantern(15, 18, 15, face="ceiling")

    # Sharp Kawara Crown Roof + Lightning Spire (y=19..26)
    for step in range(5):
        y = 19 + step
        ox1, ox2 = 6 + step, 20 - step
        oz1, oz2 = 6 + step, 20 - step
        b.fill(ox1, y, oz1, ox2, y, oz2, "shinobi:kawara_tiles")
        for x in range(ox1, ox2 + 1):
            b.set(x, y, oz1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
            b.set(x, y, oz2, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
        for z in range(oz1, oz2 + 1):
            b.set(ox1, y, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
            b.set(ox2, y, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})
    b.fill(11, 23, 11, 15, 23, 15, "shinobi:kawara_slab", {"type": "bottom"})
    b.set(13, 23, 13, "minecraft:gold_block")
    b.set(13, 24, 13, "minecraft:lightning_rod", {"facing": "up"})
    b.set(13, 25, 13, "minecraft:lightning_rod", {"facing": "up"})

    b.save()


# ---------------------------------------------------------------------------
# 5. Iwa — Tsuchikage Keep (29 x 26 x 29, 3-tier fortress keep)
# ---------------------------------------------------------------------------
def build_iwa_keep():
    b = KageBuilder("iwa_keep.nbt", 29, 26, 29, "iwa")

    b.fill(0, 0, 0, 28, 0, 28, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 28, 1, 28, "minecraft:polished_granite")
    b.fill(12, 1, 0, 16, 1, 28, "minecraft:stone_bricks")
    b.fill(0, 1, 12, 28, 1, 16, "minecraft:stone_bricks")

    # Tier 1 Footprint (x=4..24, z=6..22 -> 21x17, leaves z=0..5 open for MissionBoard at (18,2,4))
    b.fill(4, 1, 6, 24, 1, 22, "minecraft:stone_bricks")
    b.fill(5, 1, 7, 23, 1, 21, "minecraft:polished_granite")

    # Tier 1 (y=2..6): Monumental War/Command Hall
    b.ring(4, 6, 24, 22, 2, 2, "minecraft:stone_bricks")
    b.ring(4, 6, 24, 22, 3, 5, "minecraft:red_terracotta")
    b.ring(4, 6, 24, 22, 6, 6, "minecraft:polished_granite")
    for bx in (4, 23):
        for bz in (6, 21):
            b.fill(bx, 2, bz, bx + 1, 6, bz + 1, "minecraft:stone_bricks")
    b.clear(12, 2, 22, 16, 4, 22)
    b.set(12, 4, 22, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
    b.set(16, 4, 22, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
    b.clear(13, 2, 6, 15, 4, 6)
    # Keep west wall solid behind 1->2 stair
    b.clear(24, 2, 13, 24, 4, 15)
    for lx in (10, 18):
        b.set(lx, 2, 24, "minecraft:polished_granite")
        b.stone_lantern(lx, 3, 24, facing="south")
        b.set(lx, 2, 5, "minecraft:polished_granite")
        b.stone_lantern(lx, 3, 5, facing="north")
    b.weapon_rack(9, 2, 7, facing="south")
    b.weapon_rack(19, 2, 7, facing="south")
    b.scroll_shelf(11, 2, 7, facing="south")
    b.scroll_shelf(17, 2, 7, facing="south")
    b.chabudai(14, 2, 14, facing="south")
    b.zabuton(13, 2, 14, facing="east")
    b.zabuton(15, 2, 14, facing="west")
    b.paper_lantern(10, 6, 11, face="ceiling")
    b.paper_lantern(18, 6, 11, face="ceiling")
    b.paper_lantern(10, 6, 18, face="ceiling")
    b.paper_lantern(18, 6, 18, face="ceiling")

    # Tier 2 Slab (y=7) + Lower Battlements + Stair 1->2
    b.fill(4, 7, 6, 24, 7, 22, "minecraft:stone_bricks")
    for x in range(4, 25):
        b.set(x, 8, 6, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
        b.set(x, 8, 22, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
    for z in range(7, 22):
        b.set(4, 8, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
        b.set(24, 8, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")

    b.fill(6, 7, 8, 22, 7, 20, "shinobi:tatami")
    b.solid_stair_run_north(7, 8, 2, 7, 17, "minecraft:polished_granite_stairs", "minecraft:stone_bricks",
                            railing_x=9, railing_block="minecraft:stone_brick_wall")

    # Tier 2 (y=8..12): Spacious 19x15 Rest & Archive Level (x=5..23, z=7..21)
    b.ring(5, 7, 23, 21, 8, 11, "minecraft:red_terracotta")
    b.ring(5, 7, 23, 21, 12, 12, "minecraft:polished_granite")
    b.pillars([5, 23], [7, 21], 8, 12, "minecraft:stone_bricks")
    b.set(11, 8, 21, "minecraft:polished_granite"); b.shoji_ew(11, 9, 21); b.shoji_ew(11, 10, 21)
    b.clear(14, 8, 21, 14, 9, 21); b.shoji_ew(14, 10, 21)
    b.set(17, 8, 21, "minecraft:polished_granite"); b.shoji_ew(17, 9, 21); b.shoji_ew(17, 10, 21)
    b.chabudai(13, 8, 14, facing="south")
    b.zabuton(12, 8, 14, facing="east")
    b.zabuton(14, 8, 14, facing="west")
    b.scroll_shelf(11, 8, 8, facing="south")
    b.scroll_shelf(17, 8, 8, facing="south")
    b.loot_chest(14, 8, 8, facing="south")
    b.set(10, 8, 8, "minecraft:polished_granite")
    b.bonsai(10, 9, 8, facing="south")
    b.paper_lantern(11, 12, 11, face="ceiling")
    b.paper_lantern(15, 12, 11, face="ceiling")
    b.paper_lantern(11, 12, 17, face="ceiling")
    b.paper_lantern(15, 12, 17, face="ceiling")

    # Tier 3 Slab (y=13) with 2-block-wide crenellated terrace walk around 13x13 upper keep (x=8..20, z=8..20)
    b.fill(5, 13, 7, 23, 13, 21, "minecraft:stone_bricks")
    b.fill(10, 13, 10, 18, 13, 18, "shinobi:tatami")
    for x in range(5, 24):
        b.set(x, 14, 7, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
        b.set(x, 14, 21, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
    for z in range(8, 21):
        b.set(5, 14, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
        b.set(23, 14, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")

    # 2->3 flush no-jump stair on east side (x=17..18, z=17..12 -> opens onto 3x2 landing z=9..11)
    b.solid_stair_run_north(17, 18, 8, 13, 17, "minecraft:polished_granite_stairs", "minecraft:stone_bricks",
                            railing_x=16, railing_block="minecraft:stone_brick_wall")

    # Tier 3 (y=14..19): Expanded 13x13 outer (11x11 interior) Tsuchikage Command Office
    b.ring(8, 8, 20, 20, 14, 18, "minecraft:red_terracotta")
    b.ring(8, 8, 20, 20, 19, 19, "minecraft:polished_granite")
    b.pillars([8, 20], [8, 20], 14, 19, "minecraft:stone_bricks")
    # Symmetric front balcony doorway + transom + flanking panoramic windows
    for x in (10, 11, 12, 16, 17, 18):
        b.set(x, 14, 20, "minecraft:polished_granite")
        b.shoji_ew(x, 15, 20); b.shoji_ew(x, 16, 20)
    b.clear(14, 14, 20, 14, 15, 20); b.shoji_ew(14, 16, 20)
    # Panoramic rear & side shoji windows
    for x in range(11, 18):
        b.shoji_ew(x, 15, 8); b.shoji_ew(x, 16, 8)
    for z in range(11, 18):
        b.shoji_ns(8, 15, z); b.shoji_ns(8, 16, z)
        b.shoji_ns(20, 15, z); b.shoji_ns(20, 16, z)

    # Spacious Tsuchikage Office interior: 3-wide desk clear of L-railing, chair + 2-block rear aisle
    b.fill(11, 14, 13, 13, 14, 13, "minecraft:polished_granite")
    b.set(12, 14, 11, "minecraft:polished_granite_stairs", {"facing": "south", "half": "bottom"})
    # Symmetric 2-high scroll shelves in both rear corners + bonsai pedestal
    for sy_sh in (14, 15):
        b.scroll_shelf(9, sy_sh, 9, facing="south")
        b.scroll_shelf(19, sy_sh, 9, facing="south")
    b.set(10, 14, 9, "minecraft:polished_granite")
    b.bonsai(10, 15, 9, facing="south")
    b.paper_lantern(11, 18, 11, face="ceiling")
    b.paper_lantern(17, 18, 11, face="ceiling")
    b.paper_lantern(11, 18, 17, face="ceiling")
    b.paper_lantern(17, 18, 17, face="ceiling")

    # Crown Fortress Roof & Crenellated Battlements (y=20..22)
    b.fill(8, 20, 8, 20, 20, 20, "minecraft:stone_bricks")
    for x in range(8, 21):
        b.set(x, 21, 8, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
        b.set(x, 21, 20, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
    for z in range(9, 20):
        b.set(8, 21, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
        b.set(20, 21, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
    b.fill(11, 21, 11, 17, 21, 17, "minecraft:red_terracotta")
    b.fill(12, 22, 12, 16, 22, 16, "minecraft:polished_granite_slab", {"type": "bottom"})
    b.set(14, 22, 14, "minecraft:ochre_froglight")

    b.save()


def main() -> int:
    print("=== Phase 3C-2: Rebuilding 5 Monumental Kage Buildings ===")
    build_konoha_plaza()
    build_suna_dome()
    build_kiri_tower()
    build_kumo_peak_tower()
    build_iwa_keep()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
