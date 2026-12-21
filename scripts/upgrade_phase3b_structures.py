#!/usr/bin/env python3
"""
Deterministic, idempotent Phase 3B upgrader for standalone village .nbt templates
and minimal lighting fixes on dark interior pockets.

Guarantees:
  - Preserves every minecraft:jigsaw block, entity, and block-entity NBT (including
    chest LootTable tags) verbatim.
  - Only uses valid Phase 3A & existing blockstates.
  - Does NOT redesign the 4 Kage buildings (only adds minimal ceiling paper_lanterns
    for dark cells flagged by check_structures.py).
"""

from __future__ import annotations

import gzip
import io
import pathlib
import struct
import sys

REPO_ROOT = pathlib.Path(__file__).resolve().parent.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class TypedList(list):
    def __init__(self, elem_tag: int, items=()):
        super().__init__(items)
        self.elem_tag = elem_tag


class NBTCodec:
    """Lossless reader/writer preserving exact NBT tag types."""

    def __init__(self, data: bytes):
        self.buf = io.BytesIO(data)

    def read_u8(self): return struct.unpack(">B", self.buf.read(1))[0]
    def read_i32(self): return struct.unpack(">i", self.buf.read(4))[0]
    def read_u16(self): return struct.unpack(">H", self.buf.read(2))[0]

    def read_string(self) -> str:
        return self.buf.read(self.read_u16()).decode("utf-8")

    def read_payload(self, t: int):
        if t == TAG_BYTE: return (TAG_BYTE, struct.unpack(">b", self.buf.read(1))[0])
        if t == TAG_SHORT: return (TAG_SHORT, struct.unpack(">h", self.buf.read(2))[0])
        if t == TAG_INT: return (TAG_INT, struct.unpack(">i", self.buf.read(4))[0])
        if t == TAG_LONG: return (TAG_LONG, struct.unpack(">q", self.buf.read(8))[0])
        if t == TAG_FLOAT: return (TAG_FLOAT, struct.unpack(">f", self.buf.read(4))[0])
        if t == TAG_DOUBLE: return (TAG_DOUBLE, struct.unpack(">d", self.buf.read(8))[0])
        if t == TAG_BYTE_ARRAY:
            n = self.read_i32()
            return (TAG_BYTE_ARRAY, self.buf.read(n))
        if t == TAG_STRING:
            return (TAG_STRING, self.read_string())
        if t == TAG_LIST:
            et = self.read_u8()
            n = self.read_i32()
            items = [self.read_payload(et)[1] for _ in range(n)]
            return (TAG_LIST, TypedList(et, items))
        if t == TAG_COMPOUND:
            d = {}
            while True:
                ct = self.read_u8()
                if ct == TAG_END:
                    break
                k = self.read_string()
                d[k] = self.read_payload(ct)
            return (TAG_COMPOUND, d)
        if t == TAG_INT_ARRAY:
            n = self.read_i32()
            return (TAG_INT_ARRAY, list(struct.unpack(f">{n}i", self.buf.read(n * 4))))
        if t == TAG_LONG_ARRAY:
            n = self.read_i32()
            return (TAG_LONG_ARRAY, list(struct.unpack(f">{n}q", self.buf.read(n * 8))))
        raise ValueError(f"Unknown NBT tag {t}")

    @classmethod
    def load(cls, path: pathlib.Path) -> tuple[str, dict]:
        with gzip.open(path, "rb") as gz:
            codec = cls(gz.read())
        t = codec.read_u8()
        if t != TAG_COMPOUND:
            raise ValueError(f"Expected root compound in {path}")
        name = codec.read_string()
        return name, codec.read_payload(TAG_COMPOUND)[1]

    @classmethod
    def write_str(cls, buf: io.BytesIO, s: str):
        raw = s.encode("utf-8")
        buf.write(struct.pack(">H", len(raw)))
        buf.write(raw)

    @classmethod
    def write_payload(cls, buf: io.BytesIO, t: int, val):
        if t == TAG_BYTE: buf.write(struct.pack(">b", val))
        elif t == TAG_SHORT: buf.write(struct.pack(">h", val))
        elif t == TAG_INT: buf.write(struct.pack(">i", val))
        elif t == TAG_LONG: buf.write(struct.pack(">q", val))
        elif t == TAG_FLOAT: buf.write(struct.pack(">f", val))
        elif t == TAG_DOUBLE: buf.write(struct.pack(">d", val))
        elif t == TAG_BYTE_ARRAY:
            buf.write(struct.pack(">i", len(val)))
            buf.write(val)
        elif t == TAG_STRING:
            cls.write_str(buf, val)
        elif t == TAG_LIST:
            assert isinstance(val, TypedList)
            buf.write(struct.pack(">Bi", val.elem_tag, len(val)))
            for item in val:
                cls.write_payload(buf, val.elem_tag, item)
        elif t == TAG_COMPOUND:
            for k, (vt, vv) in val.items():
                buf.write(struct.pack(">B", vt))
                cls.write_str(buf, k)
                cls.write_payload(buf, vt, vv)
            buf.write(struct.pack(">B", TAG_END))
        elif t == TAG_INT_ARRAY:
            buf.write(struct.pack(">i", len(val)))
            if val:
                buf.write(struct.pack(f">{len(val)}i", *val))
        elif t == TAG_LONG_ARRAY:
            buf.write(struct.pack(">i", len(val)))
            if val:
                buf.write(struct.pack(f">{len(val)}q", *val))
        else:
            raise ValueError(f"Unknown NBT tag {t}")

    @classmethod
    def save(cls, path: pathlib.Path, root_name: str, root: dict):
        buf = io.BytesIO()
        buf.write(struct.pack(">B", TAG_COMPOUND))
        cls.write_str(buf, root_name)
        cls.write_payload(buf, TAG_COMPOUND, root)
        with gzip.open(path, "wb") as gz:
            gz.write(buf.getvalue())


def get_props(entry: dict) -> dict[str, str]:
    p = entry.get("Properties")
    if not p:
        return {}
    return {k: str(v[1]) for k, v in p[1].items()}


def make_palette_entry(name: str, props: dict[str, str] | None = None) -> dict:
    entry = {"Name": (TAG_STRING, name)}
    if props:
        entry["Properties"] = (TAG_COMPOUND, {k: (TAG_STRING, str(v)) for k, v in sorted(props.items())})
    return entry


def palette_key(entry: dict) -> tuple[str, tuple[tuple[str, str], ...]]:
    return (entry["Name"][1], tuple(sorted(get_props(entry).items())))


def ensure_state(palette: TypedList, index_map: dict, name: str, props: dict[str, str] | None = None) -> int:
    entry = make_palette_entry(name, props)
    key = palette_key(entry)
    if key not in index_map:
        index_map[key] = len(palette)
        palette.append(entry)
    return index_map[key]


def build_grid(root: dict):
    palette: TypedList = root["palette"][1]
    blocks: TypedList = root["blocks"][1]
    grid = {}
    for b in blocks:
        pos = tuple(b["pos"][1])
        st = b["state"][1]
        grid[pos] = (st, b)
    return palette, blocks, grid


def rebuild_index(palette: TypedList) -> dict:
    return {palette_key(entry): idx for idx, entry in enumerate(palette)}


def swap_palette(root: dict, rules: dict[str, tuple[str, str]]):
    """
    Swap palette entries cleanly while preserving exact properties for stairs/slabs.
    rules: { old_name: (new_name, mode) }
      mode == 'same_props' -> keep all existing properties verbatim
      mode == 'scroll_shelf' -> {'facing': 'south'}
      mode == 'paper_lantern_from_lantern' -> face=ceiling if hanging else floor
    """
    palette: TypedList = root["palette"][1]
    changed = 0
    for idx, entry in enumerate(palette):
        name = entry["Name"][1]
        if name not in rules:
            continue
        new_name, mode = rules[name]
        old_props = get_props(entry)
        if mode == "same_props":
            palette[idx] = make_palette_entry(new_name, old_props if old_props else None)
        elif mode == "scroll_shelf":
            palette[idx] = make_palette_entry(new_name, {"facing": "south"})
        elif mode == "paper_lantern_from_lantern":
            face = "ceiling" if old_props.get("hanging", "false") == "true" else "floor"
            palette[idx] = make_palette_entry(new_name, {"face": face, "facing": "south", "waterlogged": "false"})
        changed += 1
    return changed


def is_air_like(palette: TypedList, grid: dict, pos: tuple[int, int, int]) -> bool:
    if pos not in grid:
        return True
    st = grid[pos][0]
    name = palette[st]["Name"][1]
    return name in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air")


def is_solid_floor(palette: TypedList, grid: dict, pos: tuple[int, int, int]) -> bool:
    if pos not in grid:
        return False
    name = palette[grid[pos][0]]["Name"][1]
    if name in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:water", "minecraft:lava"):
        return False
    if name.endswith(("_stairs", "_slab", "_carpet", "_door", "_trapdoor", "_fence", "_wall",
                      "_pane", "_bars", "_bed", "_lantern", "_torch", "_sign", "_banner")):
        return False
    if name.startswith("shinobi:") and name not in ("shinobi:tatami", "shinobi:kawara_tiles", "shinobi:shikkui_plaster", "shinobi:shikkui_timber_wall", "shinobi:scroll_shelf"):
        return False
    return True


def place_block(palette: TypedList, index_map: dict, blocks: TypedList, grid: dict, pos: tuple[int, int, int], name: str, props: dict[str, str] | None = None):
    st = ensure_state(palette, index_map, name, props)
    if pos in grid:
        grid[pos][1]["state"] = (TAG_INT, st)
        grid[pos] = (st, grid[pos][1])
    else:
        b = {
            "pos": (TAG_LIST, TypedList(TAG_INT, list(pos))),
            "state": (TAG_INT, st),
        }
        blocks.append(b)
        grid[pos] = (st, b)


def has_entity_at(root: dict, pos: tuple[int, int, int]) -> bool:
    ents = root.get("entities")
    if not ents:
        return False
    for e in ents[1]:
        bp = e.get("blockPos")
        if bp and tuple(bp[1]) == pos:
            return True
    return False


def has_block_named(palette: TypedList, grid: dict, name: str) -> bool:
    for st, _ in grid.values():
        if palette[st]["Name"][1] == name:
            return True
    return False


def find_tea_corner(root: dict, sx: int, sy: int, sz: int) -> tuple[int, int, int] | None:
    """Find a safe 3x1x3 interior spot on solid floor with >= 3 air headroom and no entity/jigsaw collision."""
    palette, _, grid = build_grid(root)
    cx, cz = sx // 2, sz // 2
    candidates = []
    for y in range(1, min(sy - 3, 5)):
        for x in range(3, sx - 3):
            for z in range(3, sz - 3):
                # Require solid floor under (x,y,z), (x-1,y,z), (x+1,y,z)
                if not all(is_solid_floor(palette, grid, (x + dx, y - 1, z)) for dx in (-1, 0, 1)):
                    continue
                # Require roof somewhere above center so it's truly interior
                if not any(is_solid_floor(palette, grid, (x, yy, z)) for yy in range(y + 3, sy)):
                    continue
                # Require clear 3x2x3 airspace around table
                clear = True
                for dx in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        for dy in (0, 1):
                            p = (x + dx, y + dy, z + dz)
                            if not is_air_like(palette, grid, p) or has_entity_at(root, p):
                                clear = False
                                break
                        if not clear:
                            break
                    if not clear:
                        break
                if clear:
                    dist = abs(x - cx) + abs(z - cz)
                    candidates.append((dist, y, x, z))
    if not candidates:
        return None
    candidates.sort()
    _, y, x, z = candidates[0]
    return (x, y, z)


def find_corner_prop_spot(root: dict, sx: int, sy: int, sz: int) -> tuple[int, int, int] | None:
    """Find a single interior floor cell adjacent to a wall for weapon_rack / scroll_shelf / bonsai_tree."""
    palette, _, grid = build_grid(root)
    for y in range(1, min(sy - 3, 5)):
        for x in range(2, sx - 2):
            for z in range(2, sz - 2):
                if not is_solid_floor(palette, grid, (x, y - 1, z)):
                    continue
                if not (is_air_like(palette, grid, (x, y, z)) and is_air_like(palette, grid, (x, y + 1, z))):
                    continue
                if has_entity_at(root, (x, y, z)):
                    continue
                if not any(is_solid_floor(palette, grid, (x, yy, z)) for yy in range(y + 3, sy)):
                    continue
                # Prefer against north wall with south side open
                if is_solid_floor(palette, grid, (x, y, z - 1)) and is_air_like(palette, grid, (x, y, z + 1)):
                    return (x, y, z)
    return None


def add_minimal_lights_for_dark_cells(root: dict, light_radius: int = 8) -> int:
    """Add ceiling/floor shinobi:paper_lantern lights strictly where dark walkable interior cells exist."""
    sys.path.insert(0, str(REPO_ROOT / "scripts"))
    from check_structures import LIGHT_SOURCES, is_passable_for_player, is_solid_full

    sx, sy, sz = root["size"][1]
    palette, blocks, grid = build_grid(root)
    index_map = rebuild_index(palette)

    lights = [pos for pos, (st, _) in grid.items() if palette[st]["Name"][1] in LIGHT_SOURCES]
    added = 0

    for _ in range(12):
        dark = []
        for (x, y, z), (st, _) in grid.items():
            bname = palette[st]["Name"][1]
            if not is_solid_full(bname):
                continue
            h1 = palette[grid[(x, y + 1, z)][0]]["Name"][1] if (x, y + 1, z) in grid else "minecraft:air"
            h2 = palette[grid[(x, y + 2, z)][0]]["Name"][1] if (x, y + 2, z) in grid else "minecraft:air"
            if not (is_passable_for_player(h1, {}) and is_passable_for_player(h2, {})):
                continue
            if not any(
                (x, yy, z) in grid and is_solid_full(palette[grid[(x, yy, z)][0]]["Name"][1])
                for yy in range(y + 3, sy)
            ):
                continue
            walls = 0
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dist in range(1, 9):
                    np = (x + dx * dist, y + 1, z + dz * dist)
                    if np in grid and is_solid_full(palette[grid[np][0]]["Name"][1]):
                        walls += 1
                        break
            if walls < 3:
                continue
            if not lights or min(abs(x - lx) + abs((y + 1) - ly) + abs(z - lz) for lx, ly, lz in lights) > light_radius:
                dark.append((x, y, z))
        if not dark:
            break
        # Pick the first dark cell and hang a paper lantern right under the ceiling above it (or floor if none).
        dx, dy, dz = dark[placed := 0]
        target = (dx, dy + 2, dz)
        placed_at = None
        for yy in range(dy + 2, sy - 1):
            if (dx, yy + 1, dz) in grid and is_solid_full(palette[grid[(dx, yy + 1, dz)][0]]["Name"][1]) and is_air_like(palette, grid, (dx, yy, dz)):
                placed_at = (dx, yy, dz)
                break
        if placed_at is not None:
            place_block(palette, index_map, blocks, grid, placed_at, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south", "waterlogged": "false"})
            lights.append(placed_at)
            added += 1
        elif is_air_like(palette, grid, target):
            place_block(palette, index_map, blocks, grid, target, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south", "waterlogged": "false"})
            lights.append(target)
            added += 1
        else:
            break
    return added


def main() -> int:
    configs = {
        "konoha_house.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:dark_oak_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:dark_oak_stairs": ("shinobi:kawara_stairs", "same_props"),
                "minecraft:white_terracotta": ("shinobi:shikkui_plaster", "same_props"),
            },
            "tea": True,
            "props": [("shinobi:bonsai_tree", {"facing": "south"})],
        },
        "konoha_ichiraku_house.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:white_terracotta": ("shinobi:shikkui_plaster", "same_props"),
            },
            "tea": True,
            "props": [("shinobi:scroll_shelf", {"facing": "south"})],
        },
        "konoha_dojo.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:dark_oak_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:dark_oak_stairs": ("shinobi:kawara_stairs", "same_props"),
                "minecraft:white_terracotta": ("shinobi:shikkui_plaster", "same_props"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:bonsai_tree", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
            ],
        },
        "suna_barracks.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
            ],
        },
        "suna_workshop.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
            ],
        },
        "kiri_harbor_house.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:soul_lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:dark_prismarine_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:dark_prismarine_stairs": ("shinobi:kawara_stairs", "same_props"),
            },
            "tea": True,
            "props": [("shinobi:scroll_shelf", {"facing": "south"})],
        },
        "kiri_armory.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:soul_lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:dark_prismarine_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:dark_prismarine_stairs": ("shinobi:kawara_stairs", "same_props"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
            ],
        },
        "kumo_pavilion.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:quartz_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:quartz_stairs": ("shinobi:kawara_stairs", "same_props"),
            },
            "tea": True,
            "props": [("shinobi:bonsai_tree", {"facing": "south"})],
        },
        "kumo_thunder_dojo.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
                "minecraft:quartz_slab": ("shinobi:kawara_slab", "same_props"),
                "minecraft:quartz_stairs": ("shinobi:kawara_stairs", "same_props"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
                ("shinobi:bonsai_tree", {"facing": "south"}),
            ],
        },
        "iwa_dwelling.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
            },
            "tea": True,
            "props": [
                ("shinobi:scroll_shelf", {"facing": "south"}),
                ("shinobi:bonsai_tree", {"facing": "south"}),
            ],
        },
        "iwa_forge.nbt": {
            "swaps": {
                "minecraft:bookshelf": ("shinobi:scroll_shelf", "scroll_shelf"),
                "minecraft:lantern": ("shinobi:paper_lantern", "paper_lantern_from_lantern"),
            },
            "tea": False,
            "props": [
                ("shinobi:weapon_rack", {"facing": "south"}),
                ("shinobi:scroll_shelf", {"facing": "south"}),
            ],
        },
    }

    for fname, cfg in configs.items():
        path = STRUCT_DIR / fname
        root_name, root = NBTCodec.load(path)
        sx, sy, sz = root["size"][1]
        swapped = swap_palette(root, cfg["swaps"])
        palette, blocks, grid = build_grid(root)
        index_map = rebuild_index(palette)
        added_props = 0

        if cfg["tea"] and not has_block_named(palette, grid, "shinobi:chabudai_table"):
            spot = find_tea_corner(root, sx, sy, sz)
            if spot:
                x, y, z = spot
                place_block(palette, index_map, blocks, grid, (x, y, z), "shinobi:chabudai_table", {"facing": "south"})
                place_block(palette, index_map, blocks, grid, (x - 1, y, z), "shinobi:zabuton_cushion", {"facing": "east"})
                place_block(palette, index_map, blocks, grid, (x + 1, y, z), "shinobi:zabuton_cushion", {"facing": "west"})
                added_props += 3

        for prop_name, prop_props in cfg["props"]:
            if not has_block_named(palette, grid, prop_name):
                spot = find_corner_prop_spot(root, sx, sy, sz)
                if spot:
                    place_block(palette, index_map, blocks, grid, spot, prop_name, prop_props)
                    added_props += 1

        NBTCodec.save(path, root_name, root)
        print(f"[UPGRADED] {fname:26s} palette_swaps={swapped} added_props={added_props}")

    # Minimal lighting fixes only (no architecture changes) for dark pockets flagged by check_structures.py
    for fname in ("chunin_kage_box.nbt", "chunin_stands.nbt", "iwa_keep.nbt", "kumo_peak_tower.nbt"):
        path = STRUCT_DIR / fname
        root_name, root = NBTCodec.load(path)
        lights_added = add_minimal_lights_for_dark_cells(root, light_radius=8)
        if lights_added:
            NBTCodec.save(path, root_name, root)
        print(f"[LIGHTFIX] {fname:26s} added_paper_lanterns={lights_added}")

    return 0


if __name__ == "__main__":
    sys.exit(main())
