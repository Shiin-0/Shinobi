#!/usr/bin/env python3
"""
Generates the rebuilt Grand Uchiha Shrine (37x28x37) and Uchiha Courtyard (29x20x25)
NBT structure files with full y=0 solid foundation, full y>=1 air padding, valid
lantern/torch support, zero glass_pane, and compatible jigsaw wiring.

Usage:
    python3 scripts/generators/gen_uchiha_shrine.py
"""
import os
import sys

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
REPO_ROOT = os.path.dirname(os.path.dirname(SCRIPT_DIR))
if SCRIPT_DIR not in sys.path:
    sys.path.insert(0, SCRIPT_DIR)

from pad_structure_air import Byte, Compound, Int, List, String, nbtlib  # noqa: E402

STRUCT_DIR = os.path.join(REPO_ROOT, "src", "main", "resources", "data", "shinobi", "structure")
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


class StructureBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.blocks: dict[tuple[int, int, int], tuple[str, dict[str, str], Compound | None]] = {}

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

    def get_name(self, x: int, y: int, z: int) -> str:
        entry = self.blocks.get((x, y, z))
        return entry[0] if entry else "minecraft:air"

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
                    self.set(x, y, z, name, props)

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

        # Ensure minecraft:air is palette index 0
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
            "entities": List[Compound]([]),
        })


def place_uchiha_crest_wall(sb: StructureBuilder, cx: int, bottom_y: int, z: int, height: int = 11):
    """
    Places a sharp, high-contrast vertical Uchiha clan fan (uchiwa) crest centered at cx.
    Uses unbroken 1-block black_concrete outer border, vivid red_concrete upper dome,
    generous white_concrete lower fan bowl, and crisp white_concrete handle.
    - height=11: 9 wide x 11 tall (2-block handle at dy=1..2, fan circle dy=3..9, base/top dy=0,10)
    """
    if height == 11:
        rows = [
            "   BBB   ",  # dy=0 (handle base cap)
            "   BWB   ",  # dy=1 (white handle)
            "   BWB   ",  # dy=2 (white handle)
            "  BWWWB  ",  # dy=3 (white uchiwa collar)
            " BWWWWWB ",  # dy=4 (white lower fan)
            "BWWWWWWWB",  # dy=5 (white lower fan)
            "BRRRRRRRB",  # dy=6 (red dome)
            "BRRRRRRRB",  # dy=7 (red dome)
            " BRRRRRB ",  # dy=8 (red dome)
            "  BRRRB  ",  # dy=9 (red dome)
            "   BBB   ",  # dy=10 (top black ring)
        ]
    else:
        raise ValueError(f"Unsupported vertical crest height: {height}")

    palette = {
        "B": "minecraft:black_concrete",
        "R": "minecraft:red_concrete",
        "W": "minecraft:white_concrete",
    }
    for dy, pattern in enumerate(rows):
        for idx, ch in enumerate(pattern):
            if ch != " ":
                dx = idx - 4
                sb.set(cx + dx, bottom_y + dy, z, palette[ch])


def place_shoji_span(sb: StructureBuilder, x1: int, z1: int, x2: int, z2: int, y1: int, y2: int):
    """Places connected shinobi:shoji_panel blocks along an X-aligned or Z-aligned span."""
    if z1 == z2:
        # Horizontal along X (connect east-west)
        props = {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"}
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                sb.set(x, y, z1, "shinobi:shoji_panel", props)
    elif x1 == x2:
        # Horizontal along Z (connect north-south)
        props = {"east": "false", "west": "false", "north": "true", "south": "true", "waterlogged": "false"}
        for z in range(min(z1, z2), max(z1, z2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                sb.set(x1, y, z, "shinobi:shoji_panel", props)
    else:
        raise ValueError("place_shoji_span requires axis-aligned span")


def place_cherry_tree(sb: StructureBuilder, cx: int, base_y: int, cz: int):
    """Places a sculpted Japanese cherry blossom tree with trunk and layered canopy."""
    for dy in range(4):
        sb.set(cx, base_y + dy, cz, "minecraft:cherry_log", {"axis": "y"})
    leaves = {"persistent": "true", "distance": "1", "waterlogged": "false"}
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if abs(dx) == 2 and abs(dz) == 2:
                continue
            sb.set(cx + dx, base_y + 3, cz + dz, "minecraft:cherry_leaves", leaves)
            sb.set(cx + dx, base_y + 4, cz + dz, "minecraft:cherry_leaves", leaves)
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            sb.set(cx + dx, base_y + 5, cz + dz, "minecraft:cherry_leaves", leaves)
    sb.set(cx, base_y + 4, cz, "minecraft:cherry_log", {"axis": "y"})


def build_uchiha_shrine() -> Compound:
    """
    Grand Uchiha Shrine (37 x 28 x 37)
    - North jigsaw 'shinobi:out' at [18, 6, 0] (north_up) -> uchiha_shrine_addons
    - Solid y=0..5 stone-terrace plinth with underground Naka Stone Tablet Sanctum (y=0..4)
    - Main dueling hall at y=6 with tatami + inlaid Uchiha crest, weapon_rack side corridors,
      shoji_panel screens, grand facade + rear Uchiha crest wall, and multi-tiered pagoda roof.
    """
    sx, sy, sz = 37, 28, 37
    sb = StructureBuilder(sx, sy, sz)

    # 1. Foundation y=0 (100% solid) & Stone Terrace Plinth y=1..5
    sb.fill(0, 0, 0, 36, 0, 36, "minecraft:deepslate_bricks")
    sb.fill(0, 1, 0, 36, 4, 36, "minecraft:stone_bricks")

    # Tapered battered stone-brick rim on y=4 outer edge, polished blackstone terrace coping on y=5
    sb.fill(1, 5, 2, 35, 5, 35, "minecraft:polished_blackstone_bricks")
    sb.fill(2, 5, 3, 34, 5, 34, "minecraft:dark_oak_planks")

    # Outer stone terrace stair/curb detail around perimeter at y=4..5
    for x in range(1, 36):
        sb.set(x, 4, 1, "minecraft:deepslate_bricks")
        sb.set(x, 4, 35, "minecraft:deepslate_bricks")
    for z in range(1, 36):
        sb.set(1, 4, z, "minecraft:deepslate_bricks")
        sb.set(35, 4, z, "minecraft:deepslate_bricks")

    # North ceremonial entrance bridge (x=14..22, z=0..5) connecting to jigsaw [18, 6, 0]
    sb.fill(14, 5, 0, 22, 5, 5, "minecraft:polished_blackstone_bricks")
    sb.fill(15, 5, 0, 21, 5, 5, "minecraft:polished_andesite")
    sb.set(13, 5, 1, "minecraft:polished_blackstone_bricks")
    sb.set(23, 5, 1, "minecraft:polished_blackstone_bricks")
    for z in range(0, 5):
        sb.set(18, 5, z, "minecraft:stone_bricks")

    # 2. Central Dueling Hall Floor (y=5, walkable surface y=6)
    sb.fill(9, 5, 8, 27, 5, 25, "shinobi:tatami")
    # Border framing around tatami arena
    for x in range(8, 29):
        sb.set(x, 5, 7, "minecraft:polished_blackstone_bricks")
        sb.set(x, 5, 26, "minecraft:polished_blackstone_bricks")
    for z in range(7, 27):
        sb.set(8, 5, z, "minecraft:polished_blackstone_bricks")
        sb.set(28, 5, z, "minecraft:polished_blackstone_bricks")

    # Inlaid 11x15 Uchiha Fan Crest Mosaic centered at (x=18, z=15) inside tatami hall (x=13..23, z=8..22) — flush at y=5
    floor_crest_rows = [
        "   BBBBB   ",  # z=8  (dz=-7, north top ring)
        "  BRRRRRB  ",  # z=9  (dz=-6, 5 red)
        " BRRRRRRRB ",  # z=10 (dz=-5, 7 red)
        "BRRRRRRRRRB",  # z=11 (dz=-4, 9 red)
        "BRRRRRRRRRB",  # z=12 (dz=-3, 9 red)
        "BRRRRRRRRRB",  # z=13 (dz=-2, 9 red)
        "BWWWWWWWWWB",  # z=14 (dz=-1, 9 white)
        "BWWWWWWWWWB",  # z=15 (dz=+0, 9 white)
        " BWWWWWWWB ",  # z=16 (dz=+1, 7 white)
        "  BWWWWWB  ",  # z=17 (dz=+2, 5 white)
        "   BWWWB   ",  # z=18 (dz=+3, 3 white collar)
        "   BBWBB   ",  # z=19 (dz=+4, 1 white handle)
        "    BWB    ",  # z=20 (dz=+5, 1 white handle)
        "    BWB    ",  # z=21 (dz=+6, 1 white handle)
        "    BBB    ",  # z=22 (dz=+7, south handle cap)
    ]
    floor_crest_palette = {
        "B": "minecraft:black_concrete",
        "R": "minecraft:red_concrete",
        "W": "minecraft:white_concrete",
    }
    for dz_idx, pattern in enumerate(floor_crest_rows):
        for dx_idx, ch in enumerate(pattern):
            if ch != " ":
                sb.set(13 + dx_idx, 5, 8 + dz_idx, floor_crest_palette[ch])

    # 3. Underground Naka Stone Tablet Sanctum Chamber (floor y=0, interior y=1..4, ceiling y=5)
    # Walls around chamber (x=12..24, z=14..26)
    sb.fill(12, 0, 14, 24, 4, 26, "minecraft:deepslate_bricks")
    sb.fill(13, 0, 15, 23, 0, 25, "minecraft:polished_blackstone_bricks")
    sb.fill(13, 1, 15, 23, 4, 25, "minecraft:air")

    # Descending Staircase in SE wing (x=27..29, z=20..25) + connecting corridor (x=24..26, z=22..25)
    # Clear stairwell & corridor
    sb.fill(27, 1, 20, 29, 5, 25, "minecraft:air")
    sb.fill(24, 1, 22, 26, 4, 25, "minecraft:air")
    sb.fill(24, 0, 22, 29, 0, 25, "minecraft:polished_blackstone_bricks")
    # Walls enclosing staircase shaft cleanly
    for z in range(19, 27):
        for y in range(1, 5):
            sb.set(26, y, z, "minecraft:deepslate_bricks")
            sb.set(30, y, z, "minecraft:deepslate_bricks")
    for x in range(26, 31):
        for y in range(1, 5):
            sb.set(x, y, 26, "minecraft:deepslate_bricks")
    # Cut doorway arch from staircase bottom into corridor (x=26, z=22..25, y=1..4)
    sb.fill(26, 1, 22, 26, 4, 25, "minecraft:air")
    sb.fill(24, 1, 22, 24, 4, 25, "minecraft:air")

    # Solid support under steps + stairs descending south (high at z=20, low at z=24)
    stair_props = {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"}
    for step_idx, z_step in enumerate([20, 21, 22, 23, 24]):
        y_step = 5 - step_idx  # 5, 4, 3, 2, 1
        for x in range(27, 30):
            if y_step > 1:
                sb.fill(x, 1, z_step, x, y_step - 1, z_step, "minecraft:deepslate_bricks")
            sb.set(x, y_step, z_step, "minecraft:polished_blackstone_brick_stairs", stair_props)

    # Flush blackstone threshold at north mouth (x=26..30, z=19, y=5) + clean curb under balustrade
    sb.fill(26, 5, 19, 30, 5, 19, "minecraft:polished_blackstone_bricks")
    for z in range(20, 27):
        sb.set(26, 5, z, "minecraft:polished_blackstone_bricks")
        sb.set(30, 5, z, "minecraft:polished_blackstone_bricks")
    sb.fill(26, 5, 26, 30, 5, 26, "minecraft:polished_blackstone_bricks")

    # Stairwell safety balustrade strictly on left (x=26), back (z=26), and right (x=30)
    # North entry edge (x=27..29, z=19) remains completely open and flanked by stone lanterns
    for z in range(20, 27):
        sb.set(26, 6, z, "minecraft:stone_brick_wall")
        sb.set(30, 6, z, "minecraft:stone_brick_wall")
    for x in range(26, 31):
        sb.set(x, 6, 26, "minecraft:stone_brick_wall")
    sb.set(26, 6, 19, "shinobi:stone_lantern", {"facing": "north"})
    sb.set(30, 6, 19, "shinobi:stone_lantern", {"facing": "north"})
    sb.set(26, 7, 26, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})
    sb.set(30, 7, 26, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})

    # Naka Stone Tablet Altar inside Sanctum Chamber (north end z=16..18, centered x=18)
    sb.fill(16, 1, 16, 20, 1, 18, "minecraft:polished_blackstone_bricks")
    sb.set(18, 1, 17, "minecraft:crying_obsidian")
    sb.set(18, 2, 16, "minecraft:chiseled_deepslate")
    sb.set(18, 3, 16, "minecraft:chiseled_deepslate")
    sb.set(17, 2, 16, "minecraft:crying_obsidian")
    sb.set(17, 3, 16, "minecraft:crying_obsidian")
    sb.set(19, 2, 16, "minecraft:crying_obsidian")
    sb.set(19, 3, 16, "minecraft:crying_obsidian")
    sb.set(16, 2, 17, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    sb.set(20, 2, 17, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})

    # Bookshelf archives & soul_lantern lighting in Sanctum Chamber + stairwell bottom landing
    for bx in (14, 15, 21, 22):
        sb.set(bx, 1, 15, "minecraft:bookshelf")
        sb.set(bx, 2, 15, "minecraft:bookshelf")
    for lx, lz in [(14, 21), (22, 21), (18, 24), (25, 23), (26, 23)]:
        sb.set(lx, 4, lz, "minecraft:soul_lantern", {"hanging": "true", "waterlogged": "false"})

    # 2 Loot Chests in Sanctum Chamber (rest on solid y=0)
    sb.set(14, 1, 17, "minecraft:chest",
           {"facing": "east", "type": "single", "waterlogged": "false"},
           make_chest_nbt("shinobi:chests/uchiha_shrine"))
    sb.set(22, 1, 17, "minecraft:chest",
           {"facing": "west", "type": "single", "waterlogged": "false"},
           make_chest_nbt("shinobi:chests/uchiha_shrine"))

    # 4. Main Shrine Hall Outer Walls, Pillars & Side Corridors (y=6..12)
    # Outer wall perimeter: x=3..33, z=6..32
    # North facade wall at z=6, Rear wall at z=32, West wall at x=3, East wall at x=33
    for x in range(3, 34):
        # North facade (z=6): portal opening at x=15..21, y=6..10
        if not (15 <= x <= 21):
            sb.set(x, 6, 6, "minecraft:deepslate_bricks")
            if x in (3, 7, 11, 14, 22, 25, 29, 33):
                sb.fill(x, 6, 6, x, 11, 6, "minecraft:dark_oak_log", {"axis": "y"})
            else:
                sb.set(x, 10, 6, "minecraft:dark_oak_planks")
                sb.set(x, 11, 6, "minecraft:red_nether_bricks")
        else:
            sb.set(x, 11, 6, "minecraft:red_nether_bricks")
        # South rear wall (z=32)
        sb.set(x, 6, 32, "minecraft:deepslate_bricks")
        if x in (3, 7, 11, 15, 21, 25, 29, 33):
            sb.fill(x, 6, 32, x, 11, 32, "minecraft:dark_oak_log", {"axis": "y"})
        else:
            sb.fill(x, 7, 32, x, 10, 32, "minecraft:dark_oak_planks")
            sb.set(x, 11, 32, "minecraft:red_nether_bricks")

    # Shoji windows in north facade flanking bays
    place_shoji_span(sb, 4, 6, 6, 6, 7, 9)
    place_shoji_span(sb, 8, 6, 10, 6, 7, 9)
    place_shoji_span(sb, 12, 6, 13, 6, 7, 9)
    place_shoji_span(sb, 23, 6, 24, 6, 7, 9)
    place_shoji_span(sb, 26, 6, 28, 6, 7, 9)
    place_shoji_span(sb, 30, 6, 32, 6, 7, 9)

    # West & East outer walls (x=3 and x=33, z=7..31)
    for z in range(7, 32):
        for wx in (3, 33):
            sb.set(wx, 6, z, "minecraft:deepslate_bricks")
            if z in (10, 14, 18, 22, 26, 30):
                sb.fill(wx, 6, z, wx, 11, z, "minecraft:dark_oak_log", {"axis": "y"})
            else:
                sb.set(wx, 10, z, "minecraft:dark_oak_planks")
                sb.set(wx, 11, z, "minecraft:red_nether_bricks")
    for z_start, z_end in [(7, 9), (11, 13), (15, 17), (19, 21), (23, 25), (27, 29), (31, 31)]:
        place_shoji_span(sb, 3, z_start, 3, z_end, 7, 9)
        place_shoji_span(sb, 33, z_start, 33, z_end, 7, 9)

    # Inner colonnade dividing side corridors (x=8 full length z=8..25; x=28 stops at z=16
    # so the entire SE staircase approach & shaft x=27..29, z=17..25 is 100% open and pillar-free!)
    for z in range(8, 26):
        if z in (8, 12, 16, 20, 24):
            sb.fill(8, 6, z, 8, 11, z, "minecraft:dark_oak_log", {"axis": "y"})
        else:
            sb.set(8, 10, z, "minecraft:dark_oak_planks")
            sb.set(8, 11, z, "minecraft:polished_blackstone_bricks")
            if z in (13, 14, 15, 17, 18, 19):
                sb.set(8, 6, z, "minecraft:polished_blackstone_bricks")
                place_shoji_span(sb, 8, z, 8, z, 7, 9)
        if z <= 16:
            if z in (8, 12, 16):
                sb.fill(28, 6, z, 28, 11, z, "minecraft:dark_oak_log", {"axis": "y"})
            else:
                sb.set(28, 10, z, "minecraft:dark_oak_planks")
                sb.set(28, 11, z, "minecraft:polished_blackstone_bricks")
                if z in (13, 14, 15):
                    sb.set(28, 6, z, "minecraft:polished_blackstone_bricks")
                    place_shoji_span(sb, 28, z, 28, z, 7, 9)

    # Side corridor weapon racks & decorative accents (x=5 west, x=31 east)
    for wz in (11, 15, 27):
        sb.set(5, 6, wz, "shinobi:weapon_rack", {"facing": "east"})
        sb.set(31, 6, wz, "shinobi:weapon_rack", {"facing": "west"})
    for bz in (9, 23):
        sb.set(5, 6, bz, "minecraft:dark_oak_planks")
        sb.set(5, 7, bz, "shinobi:bonsai_tree", {"facing": "east"})
        sb.set(31, 6, bz, "minecraft:dark_oak_planks")
        sb.set(31, 7, bz, "shinobi:bonsai_tree", {"facing": "west"})

    # Front porch stone lanterns, veranda lanterns & interior hall corner lanterns
    for lx, lz, facing in [
        (13, 1, "south"), (23, 1, "south"),
        (13, 4, "south"), (23, 4, "south"),
        (2, 3, "north"), (34, 3, "north"),
        (2, 34, "south"), (34, 34, "south"),
        (10, 9, "south"), (26, 9, "south"),
        (10, 24, "north"),
    ]:
        if 10 <= lx <= 26 and 9 <= lz <= 24:
            sb.set(lx, 5, lz, "minecraft:polished_blackstone_bricks")
        sb.set(lx, 6, lz, "shinobi:stone_lantern", {"facing": facing})

    # Rear Interior Uchiha Altar & Fan Crest Backdrop (z=28..31, x=13..23)
    sb.fill(15, 6, 28, 21, 6, 30, "minecraft:polished_blackstone_bricks")
    # Flanking soul lantern pedestals + warm lanterns on rear altar
    for px in (13, 23):
        sb.set(px, 6, 29, "minecraft:chiseled_deepslate")
        sb.set(px, 7, 29, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})
    for px in (15, 21):
        sb.set(px, 7, 28, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})

    # 5. Tier 1 Sweeping Traditional Japanese Roof & Gable (y=12..16)
    # Flat wooden eaves soffit & ceiling border around outer hall
    for x in range(2, 35):
        for z in range(5, 34):
            # Keep central hall (x=9..27, z=8..25) open up to y=16+!
            if 9 <= x <= 27 and 8 <= z <= 25:
                continue
            # Keep rear Uchiha altar alcove open up to y=18 so 9x11 crest (y=7..17) is fully visible!
            if 13 <= x <= 23 and 26 <= z <= 30:
                continue
            sb.set(x, 12, z, "minecraft:dark_oak_planks")

    # Warm hanging lanterns along both side corridors under y=12 soffit
    for cx in (5, 31):
        for cz in (10, 16, 22, 28):
            sb.set(cx, 11, cz, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})

    # Pitched Tier 1 roof slopes (y=12..16) stepping inward from outer eaves (x=1..35, z=4..34)
    for step in range(5):  # step 0..4 -> y=12..16
        y = 12 + step
        x_min = 1 + step * 2
        x_max = 35 - step * 2
        z_min = 4 + step
        z_max = 34 - step
        # North & South slopes
        for x in range(x_min, x_max + 1):
            sb.set(x, y, z_min, "minecraft:deepslate_brick_stairs",
                   {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            sb.set(x, y, z_max, "minecraft:deepslate_brick_stairs",
                   {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        # West & East slopes
        for z in range(z_min + 1, z_max):
            sb.set(x_min, y, z, "minecraft:deepslate_brick_stairs",
                   {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            sb.set(x_max, y, z, "minecraft:deepslate_brick_stairs",
                   {"facing": "west", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            if x_min + 1 <= 8:
                sb.set(x_min + 1, y, z, "minecraft:polished_blackstone_bricks")
            if x_max - 1 >= 28:
                sb.set(x_max - 1, y, z, "minecraft:polished_blackstone_bricks")
        # Red nether brick fascia under corner eaves + hanging lanterns on step 0
        sb.set(x_min, y, z_min, "minecraft:red_nether_bricks")
        sb.set(x_max, y, z_min, "minecraft:red_nether_bricks")
        sb.set(x_min, y, z_max, "minecraft:red_nether_bricks")
        sb.set(x_max, y, z_max, "minecraft:red_nether_bricks")

    # Upturned Tier 1 corner roof horns & hanging corner lanterns
    for cx, cz in [(1, 4), (35, 4), (1, 34), (35, 34)]:
        sb.set(cx, 13, cz, "minecraft:polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})
        sb.set(cx, 11, cz, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})

    # Clear Tier 1 eaves across the central gable bay (x=14..22, z=4..5, y=12..13) so the full 9x11 crest is unobstructed
    sb.fill(14, 12, 4, 22, 13, 5, "minecraft:air")

    # 6. Tier 2 Upper Shrine Clerestory & Pagoda Roof (x=8..28, z=8..27, y=16..26)
    # Clerestory walls (y=16..18)
    for x in range(9, 28):
        # North clerestory (z=8)
        if x in (9, 14, 18, 22, 27):
            sb.fill(x, 16, 8, x, 19, 8, "minecraft:dark_oak_log", {"axis": "y"})
        else:
            sb.set(x, 16, 8, "minecraft:red_nether_bricks")
            sb.set(x, 19, 8, "minecraft:dark_oak_planks")
            place_shoji_span(sb, x, 8, x, 8, 17, 18)
        # South clerestory (z=27): leave x=14..22 y=16..18 open for the 9x11 rear altar crest!
        if x in (9, 13, 23, 27):
            sb.fill(x, 16, 27, x, 19, 27, "minecraft:dark_oak_log", {"axis": "y"})
        elif 14 <= x <= 22:
            sb.set(x, 19, 27, "minecraft:dark_oak_planks")
        else:
            sb.set(x, 16, 27, "minecraft:red_nether_bricks")
            sb.set(x, 19, 27, "minecraft:dark_oak_planks")
            place_shoji_span(sb, x, 27, x, 27, 17, 18)
    for z in range(9, 27):
        for wx in (9, 27):
            if z in (12, 18, 23):
                sb.fill(wx, 16, z, wx, 19, z, "minecraft:dark_oak_log", {"axis": "y"})
            else:
                sb.set(wx, 16, z, "minecraft:red_nether_bricks")
                sb.set(wx, 19, z, "minecraft:dark_oak_planks")
                place_shoji_span(sb, wx, z, wx, z, 17, 18)

    # Interior rafters & hanging hall lanterns at y=16 (high above dueling arena!)
    for lz in (12, 18, 23):
        for x in range(10, 27):
            sb.set(x, 19, lz, "minecraft:dark_oak_planks")
        sb.set(13, 18, lz, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})
        sb.set(23, 18, lz, "minecraft:lantern", {"hanging": "true", "waterlogged": "false"})

    # Tier 2 Roof (y=19..25): eaves overhang x=7..29, z=7..28 rising to ridge at z=17..18
    for step in range(6):  # y=19..24
        y = 19 + step
        z_north = 7 + step * 2 if 7 + step * 2 <= 17 else 17
        z_south = 28 - step * 2 if 28 - step * 2 >= 18 else 18
        x_min = 7 + step
        x_max = 29 - step
        for x in range(x_min, x_max + 1):
            sb.set(x, y, z_north, "minecraft:polished_blackstone_brick_stairs",
                   {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            sb.set(x, y, z_south, "minecraft:polished_blackstone_brick_stairs",
                   {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})
            if z_north + 1 < z_south:
                sb.set(x, y, z_north + 1, "minecraft:deepslate_bricks")
                sb.set(x, y, z_south - 1, "minecraft:deepslate_bricks")
        # Gable end fill at x_min and x_max
        for z in range(z_north + 1, z_south):
            sb.set(x_min, y, z, "minecraft:red_nether_bricks")
            sb.set(x_max, y, z, "minecraft:red_nether_bricks")

    # Tier 2 Ridge Beam (y=25) & Gold/Lightning Rod Finials
    for x in range(8, 29):
        sb.set(x, 25, 17, "minecraft:red_nether_bricks")
        sb.set(x, 25, 18, "minecraft:red_nether_bricks")
    sb.set(8, 26, 17, "minecraft:gold_block")
    sb.set(8, 26, 18, "minecraft:gold_block")
    sb.set(28, 26, 17, "minecraft:gold_block")
    sb.set(28, 26, 18, "minecraft:gold_block")
    sb.set(18, 26, 17, "minecraft:gold_block")
    sb.set(18, 27, 17, "minecraft:lightning_rod", {"facing": "up", "powered": "false", "waterlogged": "false"})

    # 6b. North Facade Grand Gable (z=6, x=13..23, y=12..23) with unobstructed 9x11 Uchiha Fan Crest!
    # Placed after Tier 2 roof so solid deepslate_bricks backing at z=7 is preserved behind every crest voxel.
    for i in range(6):
        top_y = 20 + i // 2
        sb.fill(13 + i, 12, 6, 13 + i, top_y, 7, "minecraft:deepslate_bricks")
        sb.fill(23 - i, 12, 6, 23 - i, top_y, 7, "minecraft:deepslate_bricks")
    sb.fill(18, 12, 6, 18, 23, 7, "minecraft:deepslate_bricks")
    sb.fill(14, 11, 5, 22, 11, 5, "minecraft:red_nether_bricks")
    place_uchiha_crest_wall(sb, 18, 12, 6, height=11)
    # Gable pediment roof cap (above crest y=12..22, zero obstruction)
    for i in range(5):
        sb.set(13 + i, 21 + i // 2, 5, "minecraft:polished_blackstone_brick_stairs",
               {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        sb.set(23 - i, 21 + i // 2, 5, "minecraft:polished_blackstone_brick_stairs",
               {"facing": "west", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    sb.set(18, 23, 5, "minecraft:polished_blackstone_bricks")
    sb.set(18, 24, 5, "minecraft:gold_block")

    # 6c. Rear Interior Altar Backdrop & Unobstructed 9x11 Uchiha Fan Crest (z=30, x=14..22, y=7..17)
    sb.fill(13, 6, 31, 23, 18, 31, "minecraft:deepslate_bricks")
    sb.fill(13, 7, 30, 23, 18, 30, "minecraft:deepslate_bricks")
    sb.fill(13, 6, 30, 14, 6, 30, "minecraft:deepslate_bricks")
    sb.fill(22, 6, 30, 23, 6, 30, "minecraft:deepslate_bricks")
    # Seal alcove side cheeks & ceiling cleanly above y=17
    sb.fill(13, 16, 28, 13, 18, 30, "minecraft:deepslate_bricks")
    sb.fill(23, 16, 28, 23, 18, 30, "minecraft:deepslate_bricks")
    sb.fill(14, 18, 28, 22, 18, 29, "minecraft:dark_oak_planks")
    sb.fill(13, 19, 29, 23, 19, 31, "minecraft:polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})
    # Ensure unobstructed air in front of the entire 9x11 rear crest (x=14..22, z=27..29, y=8..17)
    sb.fill(14, 8, 27, 22, 17, 29, "minecraft:air")
    place_uchiha_crest_wall(sb, 18, 7, 30, height=11)

    # 7. Jigsaw block at [18, 6, 0] -> shinobi:uchiha_shrine_addons
    sb.set(
        18, 6, 0,
        "minecraft:jigsaw",
        {"orientation": "north_up"},
        make_jigsaw_nbt("shinobi:out", "shinobi:entry", "shinobi:uchiha_shrine_addons"),
    )

    # Verify staircase entrance & shaft clearance invariant (x=27..29, z=18..25, y=6..11)
    for x in range(27, 30):
        for z in range(18, 26):
            for y in range(6, 12):
                name = sb.get_name(x, y, z)
                if name != "minecraft:air":
                    raise AssertionError(f"Staircase clearance blocked at ({x}, {y}, {z}): {name}")

    return sb.build_nbt()


def build_uchiha_courtyard() -> Compound:
    """
    Uchiha Ceremonial Courtyard (29 x 20 x 25)
    - South jigsaw 'shinobi:entry' at [14, 6, 24] (south_up) -> minecraft:empty
    - Solid y=0..5 stone-terrace plinth with wide ceremonial north steps
    - Imposing crimson/blackstone Torii gate, symmetrical stone_lantern walkways,
      cherry trees, and zen rock garden corners.
    """
    sx, sy, sz = 29, 20, 25
    sb = StructureBuilder(sx, sy, sz)

    # 1. Foundation y=0 (100% solid) & Stone Terrace Plinth y=1..5
    sb.fill(0, 0, 0, 28, 0, 24, "minecraft:deepslate_bricks")
    sb.fill(0, 1, 0, 28, 4, 24, "minecraft:stone_bricks")

    # Courtyard surface y=5
    sb.fill(0, 5, 0, 28, 5, 24, "minecraft:stone_bricks")
    sb.fill(1, 5, 2, 27, 5, 23, "minecraft:grass_block")

    # Wide Ceremonial North Steps (x=11..17, z=0..4) rising from y=1 up to y=6
    stair_props = {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"}
    for step_idx, z_step in enumerate([0, 1, 2, 3, 4]):
        y_step = 1 + step_idx  # 1, 2, 3, 4, 5
        for x in range(11, 18):
            for y_clr in range(y_step + 1, 6):
                sb.set(x, y_clr, z_step, "minecraft:air")
            sb.set(x, y_step, z_step, "minecraft:polished_blackstone_brick_stairs", stair_props)
        # Flanking stair cheek walls
        sb.fill(10, 1, z_step, 10, 5, z_step, "minecraft:polished_blackstone_bricks")
        sb.fill(18, 1, z_step, 18, 5, z_step, "minecraft:polished_blackstone_bricks")

    # Central Ceremonial Walkway (x=11..17, z=5..24) at y=5
    sb.fill(11, 5, 5, 17, 5, 24, "minecraft:polished_andesite")
    for z in range(5, 25):
        sb.set(11, 5, z, "minecraft:polished_blackstone_bricks")
        sb.set(17, 5, z, "minecraft:polished_blackstone_bricks")
        if z % 3 == 0:
            sb.set(14, 5, z, "minecraft:stone_bricks")

    # Courtyard Perimeter Parapet Walls (y=6)
    for x in range(1, 28):
        if not (11 <= x <= 17):
            sb.set(x, 6, 2, "minecraft:deepslate_brick_wall")
            sb.set(x, 6, 23, "minecraft:deepslate_brick_wall")
    for z in range(2, 24):
        sb.set(1, 6, z, "minecraft:deepslate_brick_wall")
        sb.set(27, 6, z, "minecraft:deepslate_brick_wall")

    # Corner pillars with lanterns on perimeter walls
    for px, pz in [(1, 2), (27, 2), (1, 23), (27, 23)]:
        sb.set(px, 6, pz, "minecraft:polished_blackstone_bricks")
        sb.set(px, 7, pz, "minecraft:polished_blackstone_bricks")
        sb.set(px, 8, pz, "minecraft:lantern", {"hanging": "false", "waterlogged": "false"})

    # 2. Imposing Dark-Oak/Blackstone Torii Gate (z=12, pillars at x=10 and x=18)
    for px in (10, 18):
        sb.fill(px, 6, 12, px, 7, 12, "minecraft:polished_blackstone_bricks")
        sb.fill(px, 8, 12, px, 12, 12, "minecraft:dark_oak_log", {"axis": "y"})
        # Stabilizing plinth blocks beside pillars
        sb.set(px, 6, 11, "minecraft:polished_blackstone_brick_stairs",
               {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
        sb.set(px, 6, 13, "minecraft:polished_blackstone_brick_stairs",
               {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})

    # Lower crossbeam (Nuki) at y=11, x=8..20 + central plaque
    sb.fill(8, 11, 12, 20, 11, 12, "minecraft:red_nether_bricks")
    sb.set(14, 11, 12, "minecraft:chiseled_deepslate")
    sb.set(14, 12, 12, "minecraft:gold_block")

    # Upper double lintel (Shimaki + Kasagi) at y=13..15
    sb.fill(7, 13, 12, 21, 13, 12, "minecraft:red_nether_bricks")
    sb.fill(6, 14, 12, 22, 14, 12, "minecraft:polished_blackstone_bricks")
    sb.set(6, 15, 12, "minecraft:polished_blackstone_brick_stairs",
           {"facing": "east", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    sb.set(7, 15, 12, "minecraft:polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})
    sb.set(22, 15, 12, "minecraft:polished_blackstone_brick_stairs",
           {"facing": "west", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    sb.set(21, 15, 12, "minecraft:polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})

    # 3. Symmetrical Stone Lantern Walkways
    for lx, facing in [(10, "east"), (18, "west")]:
        for lz in (6, 17, 21):
            sb.set(lx, 5, lz, "minecraft:polished_blackstone_bricks")
            sb.set(lx, 6, lz, "shinobi:stone_lantern", {"facing": facing})

    # 4. Cherry Blossom Trees (North garden corners)
    place_cherry_tree(sb, 5, 6, 7)
    place_cherry_tree(sb, 23, 6, 7)

    # 5. Zen Rock Garden Corners (South garden corners)
    for base_x in (3, 20):
        sb.fill(base_x, 5, 15, base_x + 5, 5, 20, "minecraft:gravel")
        sb.set(base_x + 2, 6, 17, "minecraft:andesite")
        sb.set(base_x + 3, 6, 17, "minecraft:polished_andesite")
        sb.set(base_x + 2, 7, 17, "minecraft:stone_brick_wall")
        sb.set(base_x + 1, 6, 19, "minecraft:cobblestone")
        sb.set(base_x + 4, 6, 19, "shinobi:bonsai_tree", {"facing": "north"})
        sb.set(base_x + 1, 6, 16, "minecraft:soul_lantern", {"hanging": "false", "waterlogged": "false"})

    # 6. Jigsaw block at [14, 6, 24] -> minecraft:empty
    sb.set(
        14, 6, 24,
        "minecraft:jigsaw",
        {"orientation": "south_up"},
        make_jigsaw_nbt("shinobi:entry", "shinobi:entry", "minecraft:empty"),
    )

    return sb.build_nbt()


def main() -> int:
    os.makedirs(STRUCT_DIR, exist_ok=True)
    shrine_path = os.path.join(STRUCT_DIR, "uchiha_shrine.nbt")
    courtyard_path = os.path.join(STRUCT_DIR, "uchiha_courtyard.nbt")

    shrine_nbt = build_uchiha_shrine()
    nbtlib.File(shrine_nbt).save(shrine_path, gzipped=True)
    print(f"Wrote {shrine_path}: size={list(shrine_nbt['size'])}, palette={len(shrine_nbt['palette'])}, blocks={len(shrine_nbt['blocks'])}")

    courtyard_nbt = build_uchiha_courtyard()
    nbtlib.File(courtyard_nbt).save(courtyard_path, gzipped=True)
    print(f"Wrote {courtyard_path}: size={list(courtyard_nbt['size'])}, palette={len(courtyard_nbt['palette'])}, blocks={len(courtyard_nbt['blocks'])}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
