#!/usr/bin/env python3
"""
Generates the rebuilt monumental Akatsuki Hideout (39x28x39) and Akatsuki Canyon
(29x18x25) NBT structures, plus an annotated architectural preview PNG.

Invariants enforced:
  - akatsuki_hideout.nbt: size=[39, 28, 39], jigsaw 'shinobi:out' at [19, 2, 0]
    (north_up -> shinobi:entry, pool=shinobi:akatsuki_hideout_addons)
  - akatsuki_canyon.nbt: size=[29, 18, 25], jigsaw 'shinobi:entry' at [14, 2, 24]
    (south_up -> shinobi:entry, pool=minecraft:empty)
  - Full y=0 solid foundation under every y=1 non-air column
  - Full explicit minecraft:air padding for every empty voxel at y >= 1
  - Zero glass_pane blocks anywhere
  - Valid lantern / soul_lantern / stone_lantern support
  - Exact 1 shinobi:akatsuki_ninja (NO Archetype tag, PersistenceRequired=1b)
    + exact 5 shinobi:rogue_ninja (PersistenceRequired=1b) in akatsuki_hideout.nbt
  - 3 loot chests referencing shinobi:chests/akatsuki_hideout in the rear vault

Usage:
    python3 scripts/generators/gen_akatsuki_hideout.py
"""
from __future__ import annotations

import math
import os
import sys

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
REPO_ROOT = os.path.dirname(os.path.dirname(SCRIPT_DIR))
if SCRIPT_DIR not in sys.path:
    sys.path.insert(0, SCRIPT_DIR)

import pad_structure_air as psa  # noqa: E402
from pad_structure_air import Compound, Int, List, String, nbtlib  # noqa: E402

if hasattr(psa, "Byte"):
    Byte = psa.Byte
    Float = psa.Float
    Double = psa.Double
else:
    from nbtlib.tag import Byte, Double, Float  # type: ignore # noqa: E402

STRUCT_DIR = os.path.join(REPO_ROOT, "src", "main", "resources", "data", "shinobi", "structure")
PREVIEW_PATH = (
    "/home/antigravity/.gemini/jetski/brain/v1/default/"
    "jetski_remote_agents_3p_devbox/03395055-9e04-48c3-ab70-c35d106cc174/"
    "scratch/akatsuki_hideout_preview.png"
)
DATA_VERSION = 3465


def make_jigsaw_nbt(
    name: str,
    target: str,
    pool: str,
    final_state: str = "minecraft:air",
    joint: str = "rollable",
) -> Compound:
    return Compound({
        "id": String("minecraft:jigsaw"),
        "name": String(name),
        "target": String(target),
        "pool": String(pool),
        "final_state": String(final_state),
        "joint": String(joint),
    })


def make_chest_nbt(loot_table: str) -> Compound:
    return Compound({
        "id": String("minecraft:chest"),
        "LootTable": String(loot_table),
    })


def make_entity_nbt(
    entity_id: str,
    x: float,
    y: float,
    z: float,
    yaw: float = 180.0,
    pitch: float = 0.0,
) -> Compound:
    return Compound({
        "blockPos": List[Int]([Int(int(math.floor(x))), Int(int(math.floor(y))), Int(int(math.floor(z)))]),
        "pos": List[Double]([Double(x), Double(y), Double(z)]),
        "nbt": Compound({
            "id": String(entity_id),
            "PersistenceRequired": Byte(1),
            "Rotation": List[Float]([Float(yaw), Float(pitch)]),
        }),
    })


class StructureBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.blocks: dict[tuple[int, int, int], tuple[str, dict[str, str], Compound | None]] = {}
        self.entities: list[Compound] = []

    def in_bounds(self, x: int, y: int, z: int) -> bool:
        return 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz

    def set(
        self,
        x: int,
        y: int,
        z: int,
        name: str,
        props: dict[str, str] | None = None,
        nbt: Compound | None = None,
    ):
        if not self.in_bounds(x, y, z):
            raise ValueError(f"Out of bounds ({x}, {y}, {z}) for size ({self.sx}, {self.sy}, {self.sz})")
        self.blocks[(x, y, z)] = (name, dict(props) if props else {}, nbt)

    def clear(self, x: int, y: int, z: int):
        if not self.in_bounds(x, y, z):
            raise ValueError(f"Out of bounds ({x}, {y}, {z}) for size ({self.sx}, {self.sy}, {self.sz})")
        self.blocks.pop((x, y, z), None)

    def get_name(self, x: int, y: int, z: int) -> str:
        entry = self.blocks.get((x, y, z))
        return entry[0] if entry else "minecraft:air"

    def get_props(self, x: int, y: int, z: int) -> dict[str, str]:
        entry = self.blocks.get((x, y, z))
        return entry[1] if entry else {}

    def fill(
        self,
        x1: int,
        y1: int,
        z1: int,
        x2: int,
        y2: int,
        z2: int,
        name: str,
        props: dict[str, str] | None = None,
    ):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    if name == "minecraft:air":
                        self.clear(x, y, z)
                    else:
                        self.set(x, y, z, name, props)

    def add_entity(self, entity: Compound):
        self.entities.append(entity)

    def build_nbt(self) -> Compound:
        palette_map: dict[tuple[str, tuple[tuple[str, str], ...]], int] = {}
        palette_list: list[Compound] = []

        def get_state_idx(name: str, props: dict[str, str]) -> int:
            key = (name, tuple(sorted(props.items())))
            if key in palette_map:
                return palette_map[key]
            idx = len(palette_list)
            entry = Compound({"Name": String(name)})
            if props:
                entry["Properties"] = Compound({String(k): String(v) for k, v in sorted(props.items())})
            palette_list.append(entry)
            palette_map[key] = idx
            return idx

        air_idx = get_state_idx("minecraft:air", {})
        block_tags: list[Compound] = []

        for x in range(self.sx):
            for y in range(self.sy):
                for z in range(self.sz):
                    entry = self.blocks.get((x, y, z))
                    if entry is None:
                        if y >= 1:
                            block_tags.append(Compound({
                                "pos": List[Int]([Int(x), Int(y), Int(z)]),
                                "state": Int(air_idx),
                            }))
                        continue
                    name, props, nbt = entry
                    idx = get_state_idx(name, props)
                    b = Compound({
                        "pos": List[Int]([Int(x), Int(y), Int(z)]),
                        "state": Int(idx),
                    })
                    if nbt is not None:
                        b["nbt"] = nbt
                    block_tags.append(b)

        return Compound({
            "DataVersion": Int(DATA_VERSION),
            "size": List[Int]([Int(self.sx), Int(self.sy), Int(self.sz)]),
            "palette": List[Compound](palette_list),
            "blocks": List[Compound](block_tags),
            "entities": List[Compound](self.entities),
        })


def crag_noise(x: int, z: int, seed: int = 0) -> int:
    """Deterministic integer rock relief in [-2, 2] for organic mountain sculpting."""
    v = (
        math.sin(x * 0.43 + z * 0.31 + seed * 1.7)
        + math.cos(x * 0.27 - z * 0.51 + seed * 0.9) * 0.8
        + math.sin((x + z) * 0.67 + seed * 2.3) * 0.5
    )
    return int(round(v * 0.9))


def pick_cavern_stone(x: int, y: int, z: int, interior: bool = False) -> tuple[str, dict[str, str]]:
    """Selects dark volcanic/mountain rock strata without messy randomness."""
    h = (x * 73856093 ^ y * 19349663 ^ z * 83492791) & 0xFF
    if interior:
        if y <= 3:
            return ("minecraft:polished_blackstone_bricks", {}) if h % 5 == 0 else ("minecraft:deepslate_bricks", {})
        if h % 11 == 0:
            return ("minecraft:blackstone", {})
        if h % 7 == 0:
            return ("minecraft:basalt", {"axis": "y"})
        if h % 4 == 0:
            return ("minecraft:cobbled_deepslate", {})
        return ("minecraft:deepslate", {"axis": "y"})
    # Exterior mountain peak strata
    if y >= 20:
        if h % 4 == 0:
            return ("minecraft:basalt", {"axis": "y"})
        if h % 5 == 0:
            return ("minecraft:blackstone", {})
        return ("minecraft:deepslate", {"axis": "y"})
    if y >= 10:
        if h % 6 == 0:
            return ("minecraft:smooth_basalt", {})
        if h % 4 == 0:
            return ("minecraft:cobbled_deepslate", {})
        return ("minecraft:deepslate", {"axis": "y"})
    if h % 5 == 0:
        return ("minecraft:deepslate_bricks", {})
    if h % 3 == 0:
        return ("minecraft:cobbled_deepslate", {})
    return ("minecraft:deepslate", {"axis": "y"})


def place_red_cloud_banner_z(sb: StructureBuilder, x: int, bottom_y: int, center_z: int):
    """
    Places a 5-wide (along Z) x 6-tall Akatsuki Red-Cloud banner on a side wall at x.
    """
    rows = [
        "BBBBB",  # dy=0
        "BWWWB",  # dy=1
        "BWRWB",  # dy=2
        "WRRRW",  # dy=3
        "BWRRB",  # dy=4
        "BBBBB",  # dy=5
    ]
    pal = {
        "B": "minecraft:black_concrete",
        "W": "minecraft:white_concrete",
        "R": "minecraft:red_concrete",
    }
    for dy, pattern in enumerate(rows):
        for dz_idx, ch in enumerate(pattern):
            z = center_z - 2 + dz_idx
            sb.set(x, bottom_y + dy, z, pal[ch])


def place_five_seal_portal(sb: StructureBuilder):
    """
    Builds the monumental Five-Seal Barrier Entrance at z=1..6 centered on x=19.
    Portal passage x=16..22, y=2..6 stays clear and walkable; talisman crest
    frames x=15..23, y=2..12 with red_concrete, gold_block, and black_concrete.
    """
    # Clear walkway throat z=0..6, x=16..22, y=2..6
    sb.fill(16, 2, 0, 22, 6, 6, "minecraft:air")
    # Vaulted entrance throat inside z=3..6 up to y=9
    sb.fill(17, 7, 4, 21, 9, 6, "minecraft:air")

    # Side portal jambs (x=14..15 and x=23..24, z=1..5)
    for z in range(1, 6):
        for px in (14, 24):
            sb.fill(px, 2, z, px, 9, z, "minecraft:polished_blackstone_bricks")
        for px in (15, 23):
            sb.fill(px, 2, z, px, 7, z, "minecraft:deepslate_bricks")
            # Seal pilaster inlays at z=2 (front) and z=5 (inner)
            if z in (2, 5):
                sb.set(px, 3, z, "minecraft:red_concrete")
                sb.set(px, 4, z, "minecraft:gold_block")
                sb.set(px, 5, z, "minecraft:black_concrete")
                sb.set(px, 6, z, "minecraft:red_concrete")

    # Monumental Portal Lintel & Five-Seal Talisman Crest (z=2..3, x=15..23, y=7..12)
    sb.fill(14, 7, 2, 24, 12, 4, "minecraft:polished_blackstone_bricks")
    # Re-open portal throat beneath lintel (x=16..22, y=2..6)
    sb.fill(16, 2, 2, 22, 6, 5, "minecraft:air")
    # Arch chamfer corners at y=6
    sb.set(16, 6, 2, "minecraft:polished_blackstone_brick_stairs",
           {"facing": "west", "half": "top", "shape": "straight", "waterlogged": "false"})
    sb.set(22, 6, 2, "minecraft:polished_blackstone_brick_stairs",
           {"facing": "east", "half": "top", "shape": "straight", "waterlogged": "false"})

    # Talisman crest on north face (z=2) & matching inner face (z=4) at x=16..22, y=7..11
    crest_rows = [
        "BBBBBBB",  # y=7 (seal base bar)
        "BRGBGRB",  # y=8 (five-seal talisman)
        "BBRGRBB",  # y=9
        " BBRBB ",  # y=10
        "  BGB  ",  # y=11 (golden finial)
    ]
    crest_pal = {
        "B": "minecraft:black_concrete",
        "R": "minecraft:red_concrete",
        "G": "minecraft:gold_block",
    }
    for dy, row in enumerate(crest_rows):
        for idx, ch in enumerate(row):
            if ch != " ":
                x = 16 + idx
                y = 7 + dy
                sb.set(x, y, 2, crest_pal[ch])
                sb.set(x, y, 4, crest_pal[ch])

    # Central glowing seal core on top of portal crest (z=1..2)
    sb.set(19, 8, 2, "minecraft:ochre_froglight", {"axis": "z"})
    sb.set(19, 8, 4, "minecraft:ochre_froglight", {"axis": "z"})
    sb.set(19, 12, 2, "minecraft:gold_block")

    # Sentry stone lanterns flanking portal mouth on solid pedestals at z=1
    for lx, facing in [(13, "east"), (25, "west")]:
        sb.fill(lx, 1, 1, lx, 2, 1, "minecraft:polished_blackstone_bricks")
        sb.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": facing})
    # Inner portal hanging soul lanterns at z=4, y=6
    for lx in (17, 21):
        sb.set(lx, 7, 4, "minecraft:polished_blackstone_bricks")
        sb.set(lx, 6, 4, "minecraft:soul_lantern", {"hanging": "true", "waterlogged": "false"})


def place_gedo_mazo_statue(sb: StructureBuilder):
    """
    Sculpts the towering Gedō Mazō silhouette statue at the south sanctum (z=27..33, x=13..25)
    with open palm dais, crying_obsidian binding chains, 9 glowing eyes, horned crown,
    and giant back spikes. Leaves x=11..12 and x=26..27 open for rear vault passages!
    """
    # 1. Open Palm & Wrist Dais (z=27..29, x=15..23, y=2..3)
    # Approach steps at z=27 (y=2)
    for x in range(16, 23):
        sb.set(x, 2, 27, "minecraft:polished_blackstone_brick_stairs",
               {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    # Palm platform at z=28..29 (y=2..3)
    sb.fill(16, 2, 28, 22, 2, 29, "minecraft:deepslate_bricks")
    sb.fill(17, 3, 28, 21, 3, 29, "minecraft:polished_blackstone_bricks")
    sb.set(19, 3, 28, "minecraft:chiseled_deepslate")
    # Thumb & finger-curl accents on palm edges
    for fx in (16, 22):
        sb.set(fx, 3, 28, "minecraft:smooth_basalt")
        sb.set(fx, 3, 29, "minecraft:polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})
    # Wrist shackle pillars with soul_lanterns
    for wx in (15, 23):
        sb.set(wx, 2, 28, "minecraft:crying_obsidian")
        sb.set(wx, 3, 28, "minecraft:crying_obsidian")
        sb.set(wx, 4, 28, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})

    # 2. Seated Legs & Heavy Torso (z=30..33, x=14..24, y=2..12)
    # Lower seated base (y=2..5)
    sb.fill(14, 2, 30, 24, 5, 33, "minecraft:deepslate_bricks")
    sb.fill(15, 2, 30, 23, 4, 30, "minecraft:smooth_basalt")
    # Carve central hollow niche beneath ribs at y=2..3? No, solid statue silhouette is cleaner,
    # with crying_obsidian binding belt at y=5
    for x in range(15, 24):
        sb.set(x, 5, 30, "minecraft:crying_obsidian")
    # Upper torso (y=6..12)
    sb.fill(15, 6, 30, 23, 12, 32, "minecraft:smooth_basalt")
    sb.fill(16, 6, 33, 22, 12, 33, "minecraft:deepslate_bricks")
    # Rib/chest binding bands & glowing seal core
    for x in range(16, 23):
        sb.set(x, 8, 30, "minecraft:crying_obsidian")
        sb.set(x, 11, 30, "minecraft:polished_blackstone_bricks")
    sb.set(19, 9, 30, "minecraft:chiseled_deepslate")
    sb.set(19, 10, 30, "minecraft:crying_obsidian")

    # 3. Massive Shoulders, Arms & Hanging Chains (x=13..15 & 23..25)
    for sx_arm in (13, 14):
        sb.fill(sx_arm, 9, 30, sx_arm, 13, 32, "minecraft:deepslate_bricks")
    for sx_arm in (24, 25):
        sb.fill(sx_arm, 9, 30, sx_arm, 13, 32, "minecraft:deepslate_bricks")
    # Forearms descending toward wrist shackles
    for ax in (14, 24):
        sb.fill(ax, 5, 29, ax, 9, 30, "minecraft:smooth_basalt")
        sb.set(ax, 13, 29, "minecraft:crying_obsidian")
        # Hanging iron chains from shoulder to wrist
        for cy in range(6, 13):
            sb.set(ax, cy, 29, "minecraft:iron_bars" if False else "minecraft:chain", {"axis": "y", "waterlogged": "false"})
        # Wait: let's check if chain is supported / valid: yes, 1.20+ minecraft:chain has axis, waterlogged!
    # Shoulder pads
    for sx_pad in (13, 14, 24, 25):
        sb.set(sx_pad, 13, 30, "minecraft:polished_blackstone_bricks")

    # 4. Sculpted Head, Horns & 9 Glowing Eyes (z=29..32, x=15..23, y=13..20)
    # Neck
    sb.fill(17, 12, 30, 21, 13, 32, "minecraft:deepslate_bricks")
    # Head cranium
    sb.fill(16, 13, 29, 22, 17, 32, "minecraft:smooth_basalt")
    # Jaw / mouth snarl at y=13, z=29
    sb.fill(17, 13, 29, 21, 13, 29, "minecraft:chiseled_deepslate")
    sb.set(19, 13, 29, "minecraft:black_concrete")

    # Brow eyelids & 9 glowing eyes (z=29)
    for ex in (16, 17, 18, 19, 20, 21, 22):
        sb.set(ex, 15, 29, "minecraft:deepslate_tiles")
        sb.set(ex, 17, 29, "minecraft:polished_blackstone_bricks")
    # 9 distinct glowing eyes (4 lower @ y=14, 4 upper @ y=16, 1 central @ y=15)
    for ex in (16, 18, 20, 22):
        sb.set(ex, 14, 29, "minecraft:ochre_froglight", {"axis": "z"})
        sb.set(ex, 16, 29, "minecraft:ochre_froglight", {"axis": "z"})
    sb.set(19, 15, 29, "minecraft:shroomlight")

    # Horned Crown & Cheek Ridges (y=18..20)
    for hx in (15, 23):
        sb.set(hx, 15, 30, "minecraft:cobbled_deepslate")
        sb.set(hx, 16, 30, "minecraft:cobbled_deepslate")
        sb.set(hx, 17, 30, "minecraft:polished_blackstone_bricks")
        sb.set(hx, 18, 30, "minecraft:polished_blackstone_bricks")
        sb.set(hx, 19, 31, "minecraft:deepslate_brick_wall")
    sb.set(19, 18, 30, "minecraft:crying_obsidian")
    sb.set(19, 19, 30, "minecraft:polished_blackstone_bricks")
    sb.set(19, 20, 31, "minecraft:deepslate_brick_wall")

    # 5. Back Spikes rising behind shoulders (z=33, y=13..20)
    spike_heights = [(14, 17), (16, 19), (18, 20), (20, 20), (22, 19), (24, 17)]
    for sx_sp, top_y in spike_heights:
        for y in range(13, top_y):
            sb.set(sx_sp, y, 33, "minecraft:deepslate_bricks")
        sb.set(sx_sp, top_y, 33, "minecraft:deepslate_brick_wall")


def build_akatsuki_hideout() -> Compound:
    """
    Akatsuki Mountain Cavern & Gedō Mazō Council Fortress (39 x 28 x 39)
    - North jigsaw 'shinobi:out' at [19, 2, 0] (north_up) -> akatsuki_hideout_addons
    - 100% solid y=0 deepslate foundation
    - Sculpted dark mountain peak exterior + vaulted cavernous hall interior
    - Five-Seal Barrier Entrance, 10 Akatsuki finger-pillars, 4 Red-Cloud banners,
      towering Gedō Mazō statue with 9 glowing eyes, and 3-chest secret rear vault.
    """
    sx, sy, sz = 39, 28, 39
    sb = StructureBuilder(sx, sy, sz)

    # 1. Foundation y=0 (100% solid)
    for x in range(sx):
        for z in range(sz):
            if x <= 2 or x >= sx - 3 or z <= 2 or z >= sz - 3:
                sb.set(x, 0, z, "minecraft:cobbled_deepslate")
            else:
                sb.set(x, 0, z, "minecraft:deepslate_bricks")

    # 2. Compute Mountain Shell & Interior Cavern Envelope
    def outer_height(x: int, z: int) -> int:
        dx = abs(x - 19) / 19.0
        # Ridge peaks slightly south of center over main hall & statue
        dz = abs(z - 22) / 18.0
        base = 26.5 - 15.0 * (dx ** 1.75) - 10.0 * (dz ** 1.85)
        if z < 5:
            # Taper front cliff face down toward north canyon mouth (z=0..4)
            base -= (5 - z) * 2.4
        h = int(round(base)) + crag_noise(x, z, seed=11)
        # Ensure solid mountain cliff brow rises cleanly behind portal (z=5..7)
        if 5 <= z <= 7 and abs(x - 19) <= 13:
            brow = 23 - int(round((abs(x - 19) / 13.0) ** 1.6 * 9.0)) - (7 - z) * 2
            h = max(h, brow)
        return max(4, min(27, h))

    def cavern_half_width(z: int) -> int:
        if z <= 6:
            return 3  # entrance throat x=16..22
        if z <= 11:
            return 7 + int(round((z - 6) * 1.4))  # smoothly flares to 14
        if z <= 27:
            return 14  # x=5..33
        if z <= 33:
            return 13  # x=6..32
        return 0

    def inner_ceiling(x: int, z: int) -> int:
        hw = cavern_half_width(z)
        if hw == 0:
            return 0
        dx = abs(x - 19) / float(hw)
        if z <= 5:
            return 6 if z <= 2 else 8
        if z == 6:
            return 11
        if z == 7:
            return max(8, int(round(16.0 - 7.0 * (dx ** 1.6))))
        arch = 20.5 - 10.5 * (dx ** 1.7)
        if 27 <= z <= 33 and abs(x - 19) <= 7:
            arch = max(arch, 22.5 - 3.0 * (abs(x - 19) / 7.0))
        return max(8, int(round(arch)))

    # First build the solid mountain mass from y=1..outer_h, then carve the cavern & vault
    for x in range(sx):
        for z in range(sz):
            oh = outer_height(x, z)
            # Ensure solid mountain cover (>= 2 blocks thick) above & beside every cavern interior column
            max_adj_ih = 0
            for nx in range(max(0, x - 1), min(sx, x + 2)):
                for nz in range(max(4, z - 1), min(35, z + 2)):
                    nhw = cavern_half_width(nz)
                    if nhw > 0 and abs(nx - 19) <= nhw:
                        max_adj_ih = max(max_adj_ih, inner_ceiling(nx, nz))
            if max_adj_ih > 0:
                oh = max(oh, min(27, max_adj_ih + 2))
            if 34 <= z <= 37 and 11 <= x <= 27:
                oh = max(oh, 10)
            for y in range(1, oh + 1):
                blk, props = pick_cavern_stone(x, y, z, interior=False)
                sb.set(x, y, z, blk, props)

    # Clear north approach apron (z=0..1, x=15..23, y=2..12) so canyon joins cleanly
    sb.fill(15, 2, 0, 23, 12, 1, "minecraft:air")
    # Also ensure outer corners at z=0 have clean stepped mountain cliff skirts (no overhangs over air)
    for x in range(sx):
        if abs(x - 19) <= 4:
            sb.fill(x, 2, 0, x, 10, 0, "minecraft:air")

    # Carve main cavern interior (z=7..33)
    for z in range(7, 34):
        hw = cavern_half_width(z)
        for x in range(19 - hw, 19 + hw + 1):
            ih = inner_ceiling(x, z)
            # Slight organic cavern edge at outermost column (except banner walls)
            is_banner_zone = (12 <= z <= 18 or 20 <= z <= 26) and abs(x - 19) == hw
            if not is_banner_zone and abs(x - 19) == hw and (z + x) % 3 == 0:
                continue
            sb.fill(x, 2, z, x, ih, z, "minecraft:air")
            # Line ceiling skin with interior dark stone
            if ih + 1 <= 27:
                blk, props = pick_cavern_stone(x, ih + 1, z, interior=True)
                sb.set(x, ih + 1, z, blk, props)

    # Carve two rear vault flank passages (x=11..12 and x=26..27, z=29..36, y=2..5)
    for px1, px2 in [(11, 12), (26, 27)]:
        sb.fill(px1, 2, 29, px2, 5, 36, "minecraft:air")
        sb.fill(px1, 1, 29, px2, 1, 36, "minecraft:polished_blackstone_bricks")

    # Carve Secret Rear Vault Chamber (x=13..25, z=35..37, y=2..6)
    sb.fill(13, 2, 35, 25, 6, 37, "minecraft:air")
    sb.fill(13, 1, 35, 25, 1, 37, "minecraft:polished_blackstone_bricks")
    # Vault rear wall & ceiling trim
    sb.fill(12, 7, 34, 26, 7, 37, "minecraft:deepslate_bricks")
    sb.fill(12, 2, 38, 26, 7, 38, "minecraft:deepslate_bricks")

    # 3. Cavern & Entrance Floor (y=1, walkable y=2)
    # Entrance floor (x=16..22, z=0..6)
    sb.fill(16, 1, 0, 22, 1, 6, "minecraft:polished_blackstone_bricks")
    for z in range(0, 7):
        sb.set(19, 1, z, "minecraft:red_nether_bricks")
        if z % 2 == 0:
            sb.set(17, 1, z, "minecraft:deepslate_tiles")
            sb.set(21, 1, z, "minecraft:deepslate_tiles")

    # Main Hall floor (z=7..33, within cavern footprint)
    for z in range(7, 34):
        hw = cavern_half_width(z)
        for x in range(19 - hw, 19 + hw + 1):
            dist = math.hypot(x - 19, z - 20)
            if 5.2 <= dist <= 6.3 or 9.6 <= dist <= 10.7:
                # Crimson ritual ring channels (safe solid inlaid red_nether_bricks + crying_obsidian)
                if (x + z) % 4 == 0:
                    sb.set(x, 1, z, "minecraft:crying_obsidian")
                else:
                    sb.set(x, 1, z, "minecraft:red_nether_bricks")
            elif abs(x - 19) == 0 and 7 <= z <= 27:
                sb.set(x, 1, z, "minecraft:red_nether_bricks")
            elif (x + z) % 3 == 0:
                sb.set(x, 1, z, "minecraft:deepslate_tiles")
            elif (x * 3 + z) % 7 == 0:
                sb.set(x, 1, z, "minecraft:basalt", {"axis": "y"})
            else:
                sb.set(x, 1, z, "minecraft:polished_blackstone_bricks")

    # 4. Grand Arched Interior Rib Vaults (z=11, 17, 23, 29)
    for rz in (11, 17, 23, 29):
        hw = cavern_half_width(rz)
        for x in range(19 - hw, 19 + hw + 1):
            ih = inner_ceiling(x, rz)
            sb.set(x, ih, rz, "minecraft:polished_blackstone_bricks")
            if ih - 1 >= 10 and (abs(x - 19) >= hw - 3 or abs(x - 19) <= 2):
                sb.set(x, ih - 1, rz, "minecraft:deepslate_bricks")
            if x == 19:
                sb.set(x, ih, rz, "minecraft:crying_obsidian")
                # Hanging chandelier soul_lantern under rib keystone
                sb.set(x, ih - 1, rz, "minecraft:soul_lantern", {"hanging": "true", "waterlogged": "false"})

    # 5. Natural Cavern Stalactites (high ceiling >= y=16, away from arena/statue/ribs)
    for z in range(10, 32):
        if z in (11, 17, 23, 29):
            continue
        hw = cavern_half_width(z)
        for x in range(19 - hw + 2, 19 + hw - 1):
            if 15 <= x <= 23 and 16 <= z <= 33:
                continue
            ih = inner_ceiling(x, z)
            if ih < 16:
                continue
            h = (x * 31 + z * 97) % 19
            if h == 0:
                sb.set(x, ih, z, "minecraft:deepslate", {"axis": "y"})
                sb.set(x, ih - 1, z, "minecraft:cobbled_deepslate")
                sb.set(x, ih - 2, z, "minecraft:pointed_dripstone",
                       {"thickness": "tip", "vertical_direction": "down", "waterlogged": "false"})
            elif h == 7:
                sb.set(x, ih, z, "minecraft:cobbled_deepslate")
                sb.set(x, ih - 1, z, "minecraft:pointed_dripstone",
                       {"thickness": "tip", "vertical_direction": "down", "waterlogged": "false"})

    # 6. Five-Seal Barrier Entrance (z=1..6)
    place_five_seal_portal(sb)

    # 7. Ceremonial Council Dais (center x=19, z=20, walkable y=3)
    for x in range(16, 23):
        for z in range(17, 24):
            dist = max(abs(x - 19), abs(z - 20))
            if dist <= 2:
                sb.set(x, 2, z, "minecraft:polished_blackstone_bricks")
            elif abs(x - 19) + abs(z - 20) <= 5:
                # Stepped outer rim
                if x == 16:
                    props = {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"}
                elif x == 22:
                    props = {"facing": "west", "half": "bottom", "shape": "straight", "waterlogged": "false"}
                elif z == 17:
                    props = {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"}
                else:
                    props = {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"}
                sb.set(x, 2, z, "minecraft:polished_blackstone_brick_stairs", props)
    # Inlaid Akatsuki seal pattern on dais surface (y=2)
    for dx, dz in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
        sb.set(19 + dx, 2, 20 + dz, "minecraft:red_nether_bricks")
    sb.set(19, 2, 20, "minecraft:chiseled_deepslate")
    # Corner dais soul_lanterns on small pedestals (y=2 base, y=3 lantern)
    for cx, cz in [(17, 18), (21, 18), (17, 22), (21, 22)]:
        sb.set(cx, 2, cz, "minecraft:chiseled_deepslate")
        sb.set(cx, 3, cz, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})

    # 8. Ring of 10 Elevated Akatsuki Finger-Pillars around the Council Arena
    finger_pillars = [
        (14, 11, 5), (24, 11, 5),
        (10, 14, 6), (28, 14, 6),
        (9, 19, 7),  (29, 19, 7),
        (10, 24, 6), (28, 24, 6),
        (14, 27, 7), (24, 27, 7),
    ]
    for fx, fz, top_y in finger_pillars:
        sb.set(fx, 1, fz, "minecraft:polished_blackstone_bricks")
        sb.set(fx, 2, fz, "minecraft:polished_blackstone_bricks")
        sb.set(fx, 3, fz, "minecraft:chiseled_deepslate")
        for y in range(4, top_y - 1):
            sb.set(fx, y, fz, "minecraft:deepslate_brick_wall")
        sb.set(fx, top_y - 1, fz, "minecraft:polished_blackstone_bricks")
        sb.set(fx, top_y, fz, "minecraft:ochre_froglight", {"axis": "y"})
        sb.set(fx, top_y + 1, fz, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})

    # 9. Flanking Akatsuki Red-Cloud Banners (West x=5, East x=33)
    for bz in (14, 23):
        # West wall backing & pilasters
        sb.fill(4, 3, bz - 3, 4, 10, bz + 3, "minecraft:deepslate_bricks")
        sb.fill(5, 3, bz - 3, 5, 10, bz - 3, "minecraft:polished_blackstone_bricks")
        sb.fill(5, 3, bz + 3, 5, 10, bz + 3, "minecraft:polished_blackstone_bricks")
        place_red_cloud_banner_z(sb, 5, 4, bz)
        sb.set(6, 3, bz - 3, "minecraft:chiseled_deepslate")
        sb.set(6, 4, bz - 3, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
        sb.set(6, 3, bz + 3, "minecraft:chiseled_deepslate")
        sb.set(6, 4, bz + 3, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})

        # East wall backing & pilasters
        sb.fill(34, 3, bz - 3, 34, 10, bz + 3, "minecraft:deepslate_bricks")
        sb.fill(33, 3, bz - 3, 33, 10, bz - 3, "minecraft:polished_blackstone_bricks")
        sb.fill(33, 3, bz + 3, 33, 10, bz + 3, "minecraft:polished_blackstone_bricks")
        place_red_cloud_banner_z(sb, 33, 4, bz)
        sb.set(32, 3, bz - 3, "minecraft:chiseled_deepslate")
        sb.set(32, 4, bz - 3, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
        sb.set(32, 3, bz + 3, "minecraft:chiseled_deepslate")
        sb.set(32, 4, bz + 3, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})

    # 10. Sculpted Gedō Mazō Silhouette Statue (z=27..33, x=13..25)
    place_gedo_mazo_statue(sb)

    # 11. Secret Rear Vault (z=34..37, x=13..25) with 3 Akatsuki Loot Chests
    # Vault framing pillars & iron_bars alcove wings (leaving open walkable doorways at x=13..15 & 23..25)
    for vx in (15, 23):
        sb.fill(vx, 2, 35, vx, 5, 35, "minecraft:polished_blackstone_bricks")
        sb.set(vx, 3, 34, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
        sb.set(vx, 2, 34, "minecraft:chiseled_deepslate")
    # Decorative iron bars flanking the central treasure shelf (z=35)
    for ibx in (16, 22):
        for iby in (2, 3, 4):
            sb.set(ibx, iby, 35, "minecraft:iron_bars",
                   {"east": "false", "north": "false", "south": "false", "west": "false", "waterlogged": "false"})
    # Vault ceiling warm lanterns
    for lx in (14, 19, 24):
        sb.set(lx, 6, 36, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
    # 3 Loot Chests referencing shinobi:chests/akatsuki_hideout
    for cx in (17, 19, 21):
        sb.set(
            cx, 2, 36,
            "minecraft:chest",
            {"facing": "north", "type": "single", "waterlogged": "false"},
            make_chest_nbt("shinobi:chests/akatsuki_hideout"),
        )
        sb.set(cx, 2, 37, "minecraft:red_nether_bricks")
        sb.set(cx, 3, 37, "minecraft:crying_obsidian")

    # 12. Jigsaw block at [19, 2, 0] -> shinobi:akatsuki_hideout_addons
    sb.set(
        19, 2, 0,
        "minecraft:jigsaw",
        {"orientation": "north_up"},
        make_jigsaw_nbt("shinobi:out", "shinobi:entry", "shinobi:akatsuki_hideout_addons"),
    )

    # 13. Entities: Exact 1 akatsuki_ninja (NO Archetype) + Exact 5 rogue_ninja
    sb.add_entity(make_entity_nbt("shinobi:akatsuki_ninja", 19.5, 3.0, 20.5, yaw=180.0))
    for rx, ry, rz in [
        (19.5, 2.0, 7.5),
        (12.5, 2.0, 13.5),
        (26.5, 2.0, 13.5),
        (12.5, 2.0, 25.5),
        (26.5, 2.0, 25.5),
    ]:
        sb.add_entity(make_entity_nbt("shinobi:rogue_ninja", rx, ry, rz, yaw=180.0))

    return sb


def build_akatsuki_canyon() -> Compound:
    """
    Akatsuki Canyon Gorge Approach (29 x 18 x 25)
    - South jigsaw 'shinobi:entry' at [14, 2, 24] (south_up) -> minecraft:empty
    - 100% solid y=0 deepslate foundation
    - Dramatic dark basalt/deepslate canyon cliffs flanking a 7-wide stone gorge path (x=11..17)
    - Akatsuki stone-lantern sentry posts & mid-canyon weathered red-cloud banner arch
    """
    sx, sy, sz = 29, 18, 25
    sb = StructureBuilder(sx, sy, sz)

    # 1. Foundation y=0 (100% solid) & Base y=1 (100% solid)
    for x in range(sx):
        for z in range(sz):
            sb.set(x, 0, z, "minecraft:cobbled_deepslate" if (x <= 2 or x >= sx - 3) else "minecraft:deepslate_bricks")
            sb.set(x, 1, z, "minecraft:deepslate", {"axis": "y"})

    # 2. Towering Canyon Cliffs (x=0..9 and x=19..28)
    for x in range(sx):
        dist_from_center = abs(x - 14)
        if dist_from_center <= 3:
            continue  # x=11..17 is open gorge pathway
        for z in range(sz):
            if dist_from_center == 4:
                # Curb & sentry ledge x=10 and x=18 (y=1..2 base, occasional low rock spurs)
                h = 2 if (z in (2, 7, 15, 20)) else 1
            elif dist_from_center == 5:
                # Lower cliff wall x=9 and x=19
                h = 5 + (crag_noise(x, z, seed=3) + 2) // 2
            else:
                # Steep rising canyon walls outward toward x=0 and x=28
                t = (dist_from_center - 5) / 9.0
                base = 6.5 + 9.5 * (t ** 0.85)
                # Slightly lower at north mouth z=0..2 so it blends into mountain terrain
                if z <= 2:
                    base -= (3 - z) * 1.3
                h = int(round(base)) + crag_noise(x, z, seed=7)
            h = max(2, min(17, h))
            for y in range(2, h + 1):
                blk, props = pick_cavern_stone(x, y, z, interior=False)
                sb.set(x, y, z, blk, props)

    # 3. Gorge Stone Pathway (x=11..17, z=0..24, floor at y=1, walkable y=2)
    for z in range(sz):
        for x in range(11, 18):
            if x in (11, 17):
                sb.set(x, 1, z, "minecraft:polished_blackstone_bricks")
            elif x == 14:
                sb.set(x, 1, z, "minecraft:red_nether_bricks" if z % 2 == 0 else "minecraft:polished_blackstone_bricks")
            elif (x + z) % 3 == 0:
                sb.set(x, 1, z, "minecraft:deepslate_tiles")
            else:
                sb.set(x, 1, z, "minecraft:basalt", {"axis": "y"})

    # Subtle curb border walls at x=10 and x=18 along gorge edges
    for z in range(1, 24):
        if z not in (4, 11, 12, 18, 22):
            for cx in (10, 18):
                if sb.get_name(cx, 2, z) == "minecraft:air":
                    sb.set(cx, 2, z, "minecraft:deepslate_brick_wall")

    # 4. Akatsuki Stone-Lantern Sentry Posts along Gorge (x=10 and x=18)
    for lz in (4, 11, 18, 22):
        for lx, facing in [(10, "east"), (18, "west")]:
            sb.set(lx, 2, lz, "minecraft:polished_blackstone_bricks")
            sb.set(lx, 3, lz, "shinobi:stone_lantern", {"facing": facing})
            sb.set(lx, 4, lz, "minecraft:air")

    # Cliff-ledge soul_lantern watch posts (x=8 and x=20 at z=7, 15)
    for lz in (7, 15):
        for lx in (8, 20):
            # Find cliff top at (lx, lz) and cap cleanly with pedestal + soul_lantern
            top_y = 2
            for y in range(2, 14):
                if sb.get_name(lx, y, lz) != "minecraft:air":
                    top_y = y
            cap_y = min(14, top_y + 1)
            sb.set(lx, cap_y - 1, lz, "minecraft:polished_blackstone_bricks")
            sb.set(lx, cap_y, lz, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
            sb.fill(lx, cap_y + 1, lz, lx, 17, lz, "minecraft:air")

    # 5. Mid-Canyon Sentry Arch & Weathered Akatsuki Banners (z=12)
    for px in (9, 19):
        sb.fill(px, 2, 12, px, 11, 12, "minecraft:polished_blackstone_bricks")
        sb.set(px, 12, 12, "minecraft:red_nether_bricks")
    # High crossbeam spanning gorge x=8..20 at y=10..11 (leaves y=2..9 clear!)
    sb.fill(8, 10, 12, 20, 10, 12, "minecraft:polished_blackstone_bricks")
    sb.fill(9, 11, 12, 19, 11, 12, "minecraft:red_nether_bricks")
    sb.set(14, 10, 12, "minecraft:gold_block")
    sb.set(14, 11, 12, "minecraft:red_concrete")
    sb.set(14, 12, 12, "minecraft:black_concrete")
    # Hanging soul lanterns beneath the crossbeam
    for lx in (11, 17):
        sb.set(lx, 9, 12, "minecraft:soul_lantern", {"hanging": "true", "waterlogged": "false"})
    # Weathered vertical banners hanging on outer arch flanks (x=10 and x=18, y=5..9, z=12)
    for bx in (10, 18):
        sb.set(bx, 9, 12, "minecraft:black_concrete")
        sb.set(bx, 8, 12, "minecraft:white_concrete")
        sb.set(bx, 7, 12, "minecraft:red_concrete")
        sb.set(bx, 6, 12, "minecraft:red_concrete")
        sb.set(bx, 5, 12, "minecraft:black_concrete")

    # 6. Jigsaw block at [14, 2, 24] -> minecraft:empty
    sb.set(
        14, 2, 24,
        "minecraft:jigsaw",
        {"orientation": "south_up"},
        make_jigsaw_nbt("shinobi:entry", "shinobi:entry", "minecraft:empty"),
    )

    return sb


def validate_builder(name: str, sb: StructureBuilder, expect_akatsuki: int, expect_rogue: int, expect_chests: int):
    # 1. y=0 foundation check under every y=1 non-air
    for x in range(sb.sx):
        for z in range(sb.sz):
            y1_name = sb.get_name(x, 1, z)
            y0_name = sb.get_name(x, 0, z)
            if y1_name != "minecraft:air" and y0_name == "minecraft:air":
                raise AssertionError(f"{name}: missing y=0 foundation under ({x}, 1, {z}) [{y1_name}]")

    # 2. Zero glass_pane & lantern support check
    non_support = {
        "minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void",
        "minecraft:water", "minecraft:lava", "minecraft:lantern", "minecraft:soul_lantern",
        "minecraft:torch", "minecraft:wall_torch", "minecraft:soul_torch",
    }
    chest_count = 0
    for (x, y, z), (bname, props, nbt) in sb.blocks.items():
        if "glass_pane" in bname:
            raise AssertionError(f"{name}: forbidden glass_pane {bname} at ({x}, {y}, {z})")
        if bname in ("minecraft:lantern", "minecraft:soul_lantern"):
            hanging = props.get("hanging", "false") == "true"
            if hanging:
                sup = sb.get_name(x, y + 1, z) if y + 1 < sb.sy else "minecraft:air"
                if sup in non_support:
                    raise AssertionError(f"{name}: hanging {bname} at ({x},{y},{z}) invalid support above: {sup}")
            else:
                sup = sb.get_name(x, y - 1, z) if y - 1 >= 0 else "minecraft:air"
                if sup in non_support:
                    raise AssertionError(f"{name}: standing {bname} at ({x},{y},{z}) invalid support below: {sup}")
        elif bname in ("shinobi:stone_lantern", "minecraft:sea_lantern"):
            sup = sb.get_name(x, y - 1, z) if y - 1 >= 0 else "minecraft:air"
            if sup in non_support:
                raise AssertionError(f"{name}: {bname} at ({x},{y},{z}) invalid support below: {sup}")
        elif bname == "minecraft:chest":
            chest_count += 1
            if nbt is None or str(nbt.get("LootTable", "")) != "shinobi:chests/akatsuki_hideout":
                raise AssertionError(f"{name}: chest at ({x},{y},{z}) missing expected LootTable")

    if chest_count != expect_chests:
        raise AssertionError(f"{name}: expected {expect_chests} chests, got {chest_count}")

    # 3. Entity counts & Archetype check
    ak_count = 0
    rogue_count = 0
    for ent in sb.entities:
        ent_nbt = ent["nbt"]
        eid = str(ent_nbt["id"])
        if "Archetype" in ent_nbt:
            raise AssertionError(f"{name}: entity {eid} must NOT have Archetype tag")
        if int(ent_nbt.get("PersistenceRequired", 0)) != 1:
            raise AssertionError(f"{name}: entity {eid} missing PersistenceRequired=1b")
        bx, by, bz = (int(v) for v in ent["blockPos"])
        if sb.get_name(bx, by, bz) != "minecraft:air" or sb.get_name(bx, by + 1, bz) != "minecraft:air":
            raise AssertionError(f"{name}: entity {eid} at ({bx},{by},{bz}) lacks 2-block air clearance")
        if sb.get_name(bx, by - 1, bz) == "minecraft:air":
            raise AssertionError(f"{name}: entity {eid} at ({bx},{by},{bz}) has air underfoot")
        if eid == "shinobi:akatsuki_ninja":
            ak_count += 1
        elif eid == "shinobi:rogue_ninja":
            rogue_count += 1

    if ak_count != expect_akatsuki or rogue_count != expect_rogue:
        raise AssertionError(
            f"{name}: entity count mismatch: akatsuki={ak_count} (exp {expect_akatsuki}), "
            f"rogue={rogue_count} (exp {expect_rogue})"
        )

    # 4. For akatsuki_hideout, verify 3D cavern enclosure (air from interior only exits through north portal mouth z<=2)
    if name == "akatsuki_hideout":
        from collections import deque
        passable = {"minecraft:air", "minecraft:jigsaw", "minecraft:soul_lantern", "minecraft:lantern", "minecraft:pointed_dripstone"}
        visited = set()
        q = deque([(19, 3, 20)])
        visited.add((19, 3, 20))
        while q:
            cx, cy, cz = q.popleft()
            if cy == sb.sy - 1 or cx == 0 or cx == sb.sx - 1 or cz == sb.sz - 1:
                raise AssertionError(f"{name}: cavern air leaked to outer boundary at ({cx}, {cy}, {cz})")
            if cz <= 2 and not (cz == 2 and 16 <= cx <= 22 and 2 <= cy <= 6):
                raise AssertionError(f"{name}: cavern air leaked outside portal mouth at ({cx}, {cy}, {cz})")
            for dx, dy, dz in ((1,0,0), (-1,0,0), (0,1,0), (0,-1,0), (0,0,1), (0,0,-1)):
                nx, ny, nz = cx + dx, cy + dy, cz + dz
                if not sb.in_bounds(nx, ny, nz) or (nx, ny, nz) in visited:
                    continue
                if nz == 1 and 16 <= nx <= 22 and 2 <= ny <= 6:
                    continue  # intentional portal exit at z=2 -> z=1 apron
                if sb.get_name(nx, ny, nz) in passable:
                    visited.add((nx, ny, nz))
                    q.append((nx, ny, nz))


def render_preview(hideout: StructureBuilder, canyon: StructureBuilder, out_path: str):
    """Renders an annotated 3-panel PNG preview (Plan View, Cross-Section, Gedō Mazō Elevation)."""
    from PIL import Image, ImageDraw, ImageFont

    COLOR_MAP = {
        "minecraft:air": (18, 18, 24),
        "minecraft:deepslate": (54, 57, 64),
        "minecraft:cobbled_deepslate": (68, 71, 80),
        "minecraft:deepslate_bricks": (46, 48, 56),
        "minecraft:deepslate_tiles": (39, 41, 48),
        "minecraft:deepslate_brick_wall": (62, 65, 76),
        "minecraft:polished_blackstone_bricks": (40, 36, 44),
        "minecraft:polished_blackstone_brick_stairs": (52, 46, 58),
        "minecraft:polished_blackstone_brick_slab": (58, 52, 64),
        "minecraft:chiseled_deepslate": (76, 80, 92),
        "minecraft:basalt": (72, 70, 76),
        "minecraft:smooth_basalt": (62, 60, 66),
        "minecraft:blackstone": (34, 30, 38),
        "minecraft:red_nether_bricks": (118, 28, 34),
        "minecraft:crying_obsidian": (116, 42, 198),
        "minecraft:red_concrete": (190, 32, 32),
        "minecraft:black_concrete": (20, 20, 24),
        "minecraft:white_concrete": (228, 228, 232),
        "minecraft:gold_block": (240, 196, 46),
        "minecraft:ochre_froglight": (255, 224, 120),
        "minecraft:shroomlight": (255, 194, 92),
        "minecraft:soul_lantern": (78, 226, 236),
        "minecraft:lantern": (255, 186, 72),
        "shinobi:stone_lantern": (245, 210, 110),
        "minecraft:chest": (198, 134, 48),
        "minecraft:iron_bars": (150, 160, 172),
        "minecraft:chain": (132, 142, 155),
        "minecraft:pointed_dripstone": (115, 96, 84),
        "minecraft:jigsaw": (195, 70, 215),
    }

    def color_for(bname: str) -> tuple[int, int, int]:
        return COLOR_MAP.get(bname, (120, 120, 120))

    scale = 12
    # Panel 1 (Left): Joined top-down interior plan (Canyon z=0..24 + Hideout z=0..38)
    # Canyon width=29 centered on Hideout width=39 (x offset = +5)
    plan_w = 39 * scale
    plan_h = (25 + 39) * scale

    # Panel 2 (Top Right): Longitudinal Cross-Section at center X (Canyon x=14 + Hideout x=19)
    sec_w = (25 + 39) * scale
    sec_h = 28 * scale

    # Panel 3 (Bottom Right): Gedō Mazō & Rear Vault Front Elevation (looking south z=27..33, x=5..33, y=0..25)
    elev_w = 39 * scale
    elev_h = 28 * scale

    margin = 28
    header = 34
    img_w = margin * 3 + plan_w + max(sec_w, elev_w)
    img_h = margin * 2 + header + max(plan_h, sec_h + margin + elev_h + header)

    img = Image.new("RGB", (img_w, img_h), (14, 14, 20))
    draw = ImageDraw.Draw(img)
    font = ImageFont.load_default()

    # Title
    draw.text((margin, 10), "AKATSUKI HIDEOUT (39x28x39) + AKATSUKI CANYON (29x18x25) ARCHITECTURAL PREVIEW", fill=(235, 235, 245), font=font)

    # --- Panel 1: Top-Down Plan View ---
    px0, py0 = margin, margin + header
    draw.text((px0, py0 - 16), "TOP-DOWN PLAN (FLOOR y=1 + FEATURES y=2..8)", fill=(200, 200, 215), font=font)

    # Canyon top-down (z=0..24)
    for x in range(canyon.sx):
        for z in range(canyon.sz):
            # Show floor / walls up to y=4 (or highest feature up to y=17 shaded by height)
            top_name = canyon.get_name(x, 1, z)
            shade = 1.0
            for y in range(2, canyon.sy):
                bn = canyon.get_name(x, y, z)
                if bn != "minecraft:air":
                    top_name = bn
                    if y >= 5:
                        shade = 0.72 + 0.02 * min(y, 17)
            col = tuple(min(255, int(c * shade)) for c in color_for(top_name))
            rx = px0 + (x + 5) * scale
            rz = py0 + z * scale
            draw.rectangle([rx, rz, rx + scale - 1, rz + scale - 1], fill=col)

    # Hideout interior top-down (z=0..38, slice y=1..6 + key tall highlights like pillars/statue)
    for x in range(hideout.sx):
        for z in range(hideout.sz):
            top_name = hideout.get_name(x, 1, z)
            for y in range(2, 16):
                bn = hideout.get_name(x, y, z)
                if bn != "minecraft:air":
                    # Stop before ceiling shell so interior remains visible
                    if y <= 7 or bn in ("minecraft:ochre_froglight", "minecraft:shroomlight", "minecraft:soul_lantern", "minecraft:lantern"):
                        top_name = bn
            col = color_for(top_name)
            rx = px0 + x * scale
            rz = py0 + (25 + z) * scale
            draw.rectangle([rx, rz, rx + scale - 1, rz + scale - 1], fill=col)

    # Mark entities in Plan View
    for ent in hideout.entities:
        bx, by, bz = (int(v) for v in ent["blockPos"])
        eid = str(ent["nbt"]["id"])
        ex = px0 + bx * scale + scale // 2
        ez = py0 + (25 + bz) * scale + scale // 2
        r = 4 if "akatsuki" in eid else 3
        ecol = (255, 60, 80) if "akatsuki" in eid else (255, 190, 50)
        draw.ellipse([ex - r, ez - r, ex + r, ez + r], fill=ecol, outline=(255, 255, 255))

    # Jigsaw seam highlight
    seam_y = py0 + 25 * scale
    draw.line([(px0, seam_y), (px0 + plan_w, seam_y)], fill=(210, 90, 240), width=2)
    draw.text((px0 + 4, seam_y + 3), "JIGSAW SEAM (out[19,2,0] <-> entry[14,2,24])", fill=(235, 160, 255), font=font)

    # --- Panel 2: Longitudinal Cross-Section ---
    sx0 = margin * 2 + plan_w
    sy0 = margin + header
    draw.text((sx0, sy0 - 16), "LONGITUDINAL SECTION (x=14 Canyon | x=19 Hideout)", fill=(200, 200, 215), font=font)

    for z in range(canyon.sz):
        for y in range(canyon.sy):
            bn = canyon.get_name(14, y, z)
            rx = sx0 + z * scale
            ry = sy0 + (27 - y) * scale
            draw.rectangle([rx, ry, rx + scale - 1, ry + scale - 1], fill=color_for(bn))

    for z in range(hideout.sz):
        for y in range(hideout.sy):
            bn = hideout.get_name(19, y, z)
            rx = sx0 + (25 + z) * scale
            ry = sy0 + (27 - y) * scale
            draw.rectangle([rx, ry, rx + scale - 1, ry + scale - 1], fill=color_for(bn))

    draw.line([(sx0 + 25 * scale, sy0), (sx0 + 25 * scale, sy0 + sec_h)], fill=(210, 90, 240), width=2)

    # --- Panel 3: Gedō Mazō Front Elevation (looking south z=27..33) ---
    ex0 = sx0
    ey0 = sy0 + sec_h + margin + header
    draw.text((ex0, ey0 - 16), "GEDO MAZO SANCTUM ELEVATION (looking south, z=27..33)", fill=(200, 200, 215), font=font)

    for x in range(hideout.sx):
        for y in range(hideout.sy):
            # Raycast south from z=26..33 to show statue, pillars, and cavern vault
            bn = "minecraft:air"
            depth_fade = 1.0
            for z in range(26, 34):
                cand = hideout.get_name(x, y, z)
                if cand != "minecraft:air":
                    bn = cand
                    depth_fade = 1.0 - (z - 26) * 0.04
                    break
            col = tuple(max(0, min(255, int(c * depth_fade))) for c in color_for(bn))
            rx = ex0 + x * scale
            ry = ey0 + (27 - y) * scale
            draw.rectangle([rx, ry, rx + scale - 1, ry + scale - 1], fill=col)

    # Legend box at bottom right next to elevation
    lx0 = ex0 + elev_w + 16
    ly0 = ey0
    legend = [
        ("Akatsuki Ninja (Boss)", (255, 60, 80)),
        ("Rogue Ninja Guard (x5)", (255, 190, 50)),
        ("9 Glowing Eyes / Froglight", (255, 224, 120)),
        ("Soul Lantern", (78, 226, 236)),
        ("Red-Cloud / Seal Crimson", (190, 32, 32)),
        ("Crying Obsidian / Chains", (116, 42, 198)),
        ("Loot Chest (x3)", (198, 134, 48)),
        ("Jigsaw Seam", (210, 90, 240)),
    ]
    draw.text((lx0, ly0), "LEGEND", fill=(230, 230, 240), font=font)
    for idx, (label, col) in enumerate(legend):
        yy = ly0 + 18 + idx * 20
        draw.rectangle([lx0, yy, lx0 + 12, yy + 12], fill=col)
        draw.text((lx0 + 18, yy + 1), label, fill=(210, 210, 220), font=font)

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    img.save(out_path)
    print(f"Saved preview image to {out_path}")


def main() -> int:
    os.makedirs(STRUCT_DIR, exist_ok=True)

    hideout_sb = build_akatsuki_hideout()
    validate_builder("akatsuki_hideout", hideout_sb, expect_akatsuki=1, expect_rogue=5, expect_chests=3)
    hideout_nbt = hideout_sb.build_nbt()
    hideout_path = os.path.join(STRUCT_DIR, "akatsuki_hideout.nbt")
    nbtlib.File(hideout_nbt).save(hideout_path, gzipped=True)
    print(
        f"Wrote {hideout_path}: size={list(hideout_nbt['size'])}, "
        f"palette={len(hideout_nbt['palette'])}, blocks={len(hideout_nbt['blocks'])}, "
        f"entities={len(hideout_nbt['entities'])}"
    )

    canyon_sb = build_akatsuki_canyon()
    validate_builder("akatsuki_canyon", canyon_sb, expect_akatsuki=0, expect_rogue=0, expect_chests=0)
    canyon_nbt = canyon_sb.build_nbt()
    canyon_path = os.path.join(STRUCT_DIR, "akatsuki_canyon.nbt")
    nbtlib.File(canyon_nbt).save(canyon_path, gzipped=True)
    print(
        f"Wrote {canyon_path}: size={list(canyon_nbt['size'])}, "
        f"palette={len(canyon_nbt['palette'])}, blocks={len(canyon_nbt['blocks'])}, "
        f"entities={len(canyon_nbt['entities'])}"
    )

    render_preview(hideout_sb, canyon_sb, PREVIEW_PATH)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
