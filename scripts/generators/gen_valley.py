#!/usr/bin/env python3
"""
Procedural 2x-scale NBT structure generator for the Valley of the End
(data/shinobi/structure/valley_*.nbt) using nbtlib.

Pieces generated:
  - valley_waterfall.nbt        (59x60x59) Multi-tier waterfall & plunge basin
  - valley_hashirama_statue.nbt (49x58x49) Light-stone Senju obelisk monument + wood/leaf motifs
  - valley_madara_statue.nbt    (49x58x49) Dark-stone Uchiha obelisk monument + red/white fan crown
  - valley_lower_river.nbt      (53x28x49) Broad canyon river gorge & layered cliffs
  - valley_canyon_walls.nbt     (49x46x41) Terraced canyon walls with moss, vines & stone arch
  - valley_shore.nbt            (49x22x37) Riverside pebble/moss shore with torii arch & lanterns
"""
import argparse
import gzip
import io
import math
import os
import random
import struct
import sys

try:
    import nbtlib
    from nbtlib.tag import Compound, Int, List, String
except ImportError:
    class _NBTList(list):
        _elem_tag = 0

    class _ListMeta:
        def __getitem__(self, item_cls):
            class TypedList(_NBTList):
                _elem_tag = getattr(item_cls, "_tag_id", 10)
            return TypedList

    class Int(int):
        _tag_id = 3

    class String(str):
        _tag_id = 8

    class Compound(dict):
        _tag_id = 10

    List = _ListMeta()

    def _tag_id_of(val) -> int:
        if hasattr(val, "_tag_id"):
            return val._tag_id
        if isinstance(val, _NBTList):
            return 9
        if isinstance(val, dict):
            return 10
        if isinstance(val, list):
            return 9
        if isinstance(val, str):
            return 8
        if isinstance(val, bool):
            return 1
        if isinstance(val, int):
            return 3
        raise TypeError(f"Unsupported NBT value type: {type(val)}")

    def _write_str(buf: io.BytesIO, s: str):
        raw = s.encode("utf-8")
        buf.write(struct.pack(">H", len(raw)))
        buf.write(raw)

    def _write_payload(buf: io.BytesIO, tag_id: int, val):
        if tag_id == 1:
            buf.write(struct.pack(">b", int(val)))
        elif tag_id == 3:
            buf.write(struct.pack(">i", int(val)))
        elif tag_id == 8:
            _write_str(buf, str(val))
        elif tag_id == 9:
            elem_tag = getattr(val, "_elem_tag", 0)
            if elem_tag == 0 and val:
                elem_tag = _tag_id_of(val[0])
            buf.write(struct.pack(">Bi", elem_tag, len(val)))
            for item in val:
                _write_payload(buf, elem_tag, item)
        elif tag_id == 10:
            for k, v in val.items():
                tid = _tag_id_of(v)
                buf.write(struct.pack(">B", tid))
                _write_str(buf, str(k))
                _write_payload(buf, tid, v)
            buf.write(b"\x00")
        else:
            raise ValueError(f"Unsupported NBT write tag_id={tag_id}")

    class _NBTReader:
        def __init__(self, data: bytes):
            self.buf = io.BytesIO(data)

        def _u8(self) -> int:
            return struct.unpack(">B", self.buf.read(1))[0]

        def _u16(self) -> int:
            return struct.unpack(">H", self.buf.read(2))[0]

        def _i32(self) -> int:
            return struct.unpack(">i", self.buf.read(4))[0]

        def _str(self) -> str:
            return String(self.buf.read(self._u16()).decode("utf-8", errors="replace"))

        def _payload(self, tid: int):
            if tid == 1:
                return struct.unpack(">b", self.buf.read(1))[0]
            if tid == 2:
                return struct.unpack(">h", self.buf.read(2))[0]
            if tid == 3:
                return Int(self._i32())
            if tid == 4:
                return struct.unpack(">q", self.buf.read(8))[0]
            if tid == 5:
                return struct.unpack(">f", self.buf.read(4))[0]
            if tid == 6:
                return struct.unpack(">d", self.buf.read(8))[0]
            if tid == 7:
                n = self._i32()
                return list(struct.unpack(f">{n}b", self.buf.read(n)))
            if tid == 8:
                return self._str()
            if tid == 9:
                et = self._u8()
                n = self._i32()
                lst = _NBTList(self._payload(et) for _ in range(n))
                lst._elem_tag = et
                return lst
            if tid == 10:
                res = Compound()
                while True:
                    t = self._u8()
                    if t == 0:
                        break
                    k = self._str()
                    res[k] = self._payload(t)
                return res
            if tid == 11:
                n = self._i32()
                return list(struct.unpack(f">{n}i", self.buf.read(n * 4)))
            if tid == 12:
                n = self._i32()
                return list(struct.unpack(f">{n}q", self.buf.read(n * 8)))
            raise ValueError(f"Unknown NBT tag type: {tid}")

        def read_root(self) -> Compound:
            rt = self._u8()
            if rt == 0:
                return Compound()
            _ = self._str()
            return self._payload(rt)

    class _File(Compound):
        def __init__(self, root: Compound):
            super().__init__(root)
            self.root = root

        def save(self, path: str, gzipped: bool = True):
            buf = io.BytesIO()
            buf.write(b"\x0a\x00\x00")
            _write_payload(buf, 10, self.root)
            raw = buf.getvalue()
            if gzipped:
                with gzip.open(path, "wb") as f:
                    f.write(raw)
            else:
                with open(path, "wb") as f:
                    f.write(raw)

    class _NbtLibShim:
        File = _File

        @staticmethod
        def load(path: str) -> Compound:
            with open(path, "rb") as f:
                raw = f.read()
            if raw[:2] == b"\x1f\x8b":
                raw = gzip.decompress(raw)
            return _NBTReader(raw).read_root()

    nbtlib = _NbtLibShim()

STRUCT_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
    "src", "main", "resources", "data", "shinobi", "structure",
)
DATA_VERSION = 3465

NON_SOLID_BLOCKS = {
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:void_air",
    "minecraft:water",
    "minecraft:vine",
    "minecraft:lantern",
    "minecraft:soul_lantern",
    "minecraft:jigsaw",
    "minecraft:oak_leaves",
    "minecraft:jungle_leaves",
}


class StructureBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.blocks = {}  # (x, y, z) -> (name, props_tuple, nbt_compound_or_None)

    def in_bounds(self, x: int, y: int, z: int) -> bool:
        return 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz

    def set(self, x: int, y: int, z: int, name: str, props=None, nbt=None):
        if not self.in_bounds(x, y, z):
            return
        pt = tuple(sorted((props or {}).items()))
        self.blocks[(x, y, z)] = (name, pt, nbt)

    def clear(self, x: int, y: int, z: int):
        self.blocks.pop((x, y, z), None)

    def fill(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, name: str, props=None):
        xa, xb = min(x0, x1), max(x0, x1)
        ya, yb = min(y0, y1), max(y0, y1)
        za, zb = min(z0, z1), max(z0, z1)
        for x in range(xa, xb + 1):
            for y in range(ya, yb + 1):
                for z in range(za, zb + 1):
                    self.set(x, y, z, name, props)

    def fill_air(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int):
        xa, xb = min(x0, x1), max(x0, x1)
        ya, yb = min(y0, y1), max(y0, y1)
        za, zb = min(z0, z1), max(z0, z1)
        for x in range(xa, xb + 1):
            for y in range(ya, yb + 1):
                for z in range(za, zb + 1):
                    self.clear(x, y, z)

    def add_jigsaw(self, x: int, y: int, z: int, orientation: str, name: str, target: str, pool: str,
                   final_state: str = "minecraft:air", joint: str = "rollable"):
        nbt = Compound({
            "id": String("minecraft:jigsaw"),
            "name": String(name),
            "target": String(target),
            "pool": String(pool),
            "final_state": String(final_state),
            "joint": String(joint),
        })
        self.set(x, y, z, "minecraft:jigsaw", {"orientation": orientation}, nbt)

    def add_chest(self, x: int, y: int, z: int, facing: str = "north",
                  loot_table: str = "shinobi:chests/valley_of_the_end"):
        nbt = Compound({
            "id": String("minecraft:chest"),
            "LootTable": String(loot_table),
        })
        self.set(x, y, z, "minecraft:chest", {
            "facing": facing,
            "type": "single",
            "waterlogged": "false",
        }, nbt)

    def add_arch_x(self, cx: int, y0: int, z0: int, z1: int, half_w: int, height: int,
                   pillar_mat: str, arch_mat: str, lantern_block: str = "minecraft:lantern"):
        """Builds a stone arch spanning X around cx from z0..z1."""
        for z in range(z0, z1 + 1):
            self.fill(cx - half_w, y0, z, cx - half_w, y0 + height - 2, z, pillar_mat)
            self.fill(cx + half_w, y0, z, cx + half_w, y0 + height - 2, z, pillar_mat)
            self.fill(cx - half_w, y0 + height, z, cx + half_w, y0 + height, z, arch_mat)
            for dx in (-half_w + 1, half_w - 1):
                self.set(cx + dx, y0 + height - 1, z, arch_mat)
        self.set(cx, y0 + height - 1, (z0 + z1) // 2, lantern_block, {"hanging": "true"})

    def add_arch_z(self, x0: int, x1: int, y0: int, cz: int, half_w: int, height: int,
                   pillar_mat: str, arch_mat: str, lantern_block: str = "minecraft:lantern"):
        """Builds a stone arch spanning Z around cz from x0..x1."""
        for x in range(x0, x1 + 1):
            self.fill(x, y0, cz - half_w, x, y0 + height - 2, cz - half_w, pillar_mat)
            self.fill(x, y0, cz + half_w, x, y0 + height - 2, cz + half_w, pillar_mat)
            self.fill(x, y0 + height, cz - half_w, x, y0 + height, cz + half_w, arch_mat)
            for dz in (-half_w + 1, half_w - 1):
                self.set(x, y0 + height - 1, cz + dz, arch_mat)
        self.set((x0 + x1) // 2, y0 + height - 1, cz, lantern_block, {"hanging": "true"})

    def add_lantern_post(self, x: int, y: int, z: int, wall_mat: str, lantern_mat: str = "minecraft:lantern"):
        self.set(x, y, z, wall_mat)
        self.set(x, y + 1, z, wall_mat)
        self.set(x, y + 2, z, lantern_mat, {"hanging": "false"})

    def apply_buried_foundation(self, depth: int = 4, dark_theme: bool = False):
        if depth <= 0 or not self.blocks:
            return
        shifted = {}
        footprint = set()
        for (x, y, z), val in self.blocks.items():
            shifted[(x, y + depth, z)] = val
            if y <= 1 and val[0] not in ("minecraft:air", "minecraft:vine"):
                footprint.add((x, z))
        self.sy += depth
        self.blocks = shifted

        rng = random.Random(707 + (1 if dark_theme else 0))
        for (x, z) in sorted(footprint):
            base_name = self.blocks.get((x, depth, z), ("minecraft:stone", (), None))[0]
            for fy in range(depth):
                if dark_theme:
                    mat = "minecraft:deepslate" if fy < depth - 1 else ("minecraft:cobbled_deepslate" if rng.random() < 0.45 else "minecraft:deepslate")
                elif base_name == "minecraft:cobblestone":
                    mat = "minecraft:stone" if fy < depth - 2 else ("minecraft:mossy_cobblestone" if rng.random() < 0.2 else "minecraft:cobblestone")
                else:
                    mat = "minecraft:deepslate" if fy == 0 and rng.random() < 0.35 else ("minecraft:cobblestone" if fy == depth - 1 and rng.random() < 0.3 else "minecraft:stone")
                self.set(x, fy, z, mat)

    def save(self, filename: str):
        self.apply_buried_foundation(depth=4, dark_theme=("madara" in filename))
        palette_list = []
        palette_map = {}

        def get_state(name, props_tuple):
            key = (name, props_tuple)
            if key not in palette_map:
                idx = len(palette_list)
                palette_map[key] = idx
                entry = Compound({"Name": String(name)})
                if props_tuple:
                    entry["Properties"] = Compound({k: String(v) for k, v in props_tuple})
                palette_list.append(entry)
            return palette_map[key]

        # Reserve index 0 for air
        get_state("minecraft:air", ())

        block_tags = []
        for (x, y, z), (name, props_tuple, nbt) in sorted(self.blocks.items()):
            state_idx = get_state(name, props_tuple)
            b = Compound({
                "pos": List[Int]([Int(x), Int(y), Int(z)]),
                "state": Int(state_idx),
            })
            if nbt is not None:
                b["nbt"] = nbt
            block_tags.append(b)

        root = Compound({
            "DataVersion": Int(DATA_VERSION),
            "size": List[Int]([Int(self.sx), Int(self.sy), Int(self.sz)]),
            "palette": List[Compound](palette_list),
            "blocks": List[Compound](block_tags),
            "entities": List[Compound]([]),
        })
        nbt_file = nbtlib.File(root)
        out_path = os.path.join(STRUCT_DIR, filename)
        nbt_file.save(out_path, gzipped=True)
        print(f"Generated {filename}: size=[{self.sx},{self.sy},{self.sz}] blocks={len(block_tags)} palette={len(palette_list)}")


def stratified_rock(y: int, rng: random.Random) -> str:
    r = rng.random()
    if y < 12:
        if r < 0.35:
            return "minecraft:deepslate"
        if r < 0.65:
            return "minecraft:cobblestone"
        return "minecraft:stone"
    if y < 28:
        if r < 0.28:
            return "minecraft:andesite"
        if r < 0.45:
            return "minecraft:cobblestone"
        if r < 0.58:
            return "minecraft:mossy_stone_bricks"
        return "minecraft:stone"
    if r < 0.32:
        return "minecraft:andesite"
    if r < 0.48:
        return "minecraft:stone_bricks"
    return "minecraft:stone"


def smoothstep(edge0: float, edge1: float, x: float) -> float:
    if edge1 <= edge0:
        return 1.0 if x >= edge1 else 0.0
    t = max(0.0, min(1.0, (x - edge0) / (edge1 - edge0)))
    return t * t * (3.0 - 2.0 * t)


def organic_noise(x: int, z: int) -> float:
    return 0.5 + 0.3 * math.sin(x * 0.29 + z * 0.17) + 0.2 * math.cos(x * 0.13 - z * 0.34)


def containment_stone(x: int, y: int, z: int) -> str:
    h = (x * 7 + y * 13 + z * 19) % 7
    if h < 2:
        return "minecraft:cobblestone"
    if h < 4:
        return "minecraft:andesite"
    return "minecraft:stone"


def apply_water_containment_pass(sb: StructureBuilder, open_mouths=None, is_waterfall_drop=None):
    """
    Ensures every water block has solid or water blocks on all 4 horizontal neighbors (±x, ±z)
    and below (-y), except for intentional waterfall drop faces and real Jigsaw river mouths.
    """
    for _ in range(6):
        changed = False
        water_coords = [pos for pos, val in sb.blocks.items() if val[0] == "minecraft:water"]
        for x, y, z in water_coords:
            if sb.blocks.get((x, y, z), (None,))[0] != "minecraft:water":
                continue

            # 1. Check bottom (-y)
            if y == 0:
                sb.set(x, 0, z, containment_stone(x, 0, z))
                changed = True
                continue
            below = sb.blocks.get((x, y - 1, z))
            if below is None or (below[0] != "minecraft:water" and below[0] in NON_SOLID_BLOCKS):
                if below is None or below[0] != "minecraft:jigsaw":
                    sb.set(x, y - 1, z, containment_stone(x, y - 1, z))
                    changed = True

            # 2. Check 4 horizontal neighbors (±x, ±z)
            for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                if is_waterfall_drop is not None and is_waterfall_drop(x, y, z, dx, dz):
                    continue
                nx, nz = x + dx, z + dz
                if not sb.in_bounds(nx, y, nz):
                    if open_mouths is not None and open_mouths(x, y, z, dx, dz):
                        continue
                    # Boundary water not at a real Jigsaw mouth: seal the boundary cell itself
                    sb.set(x, y, z, containment_stone(x, y, z))
                    changed = True
                    break
                nb = sb.blocks.get((nx, y, nz))
                if nb is not None and nb[0] == "minecraft:jigsaw":
                    continue
                if nb is None or (nb[0] != "minecraft:water" and nb[0] in NON_SOLID_BLOCKS):
                    sb.set(nx, y, nz, containment_stone(nx, y, nz))
                    # Support containment block down to y=0 or existing solid
                    for sy_fill in range(y - 1, -1, -1):
                        sub = sb.blocks.get((nx, sy_fill, nz))
                        if sub is not None and sub[0] not in NON_SOLID_BLOCKS:
                            break
                        if sub is not None and sub[0] in ("minecraft:water", "minecraft:jigsaw"):
                            break
                        sb.set(nx, sy_fill, nz, containment_stone(nx, sy_fill, nz))
                    changed = True
        if not changed:
            break


def decorate_cliff_foliage(sb: StructureBuilder, x: int, top_y: int, z: int, rng: random.Random, is_outer: bool = False):
    if is_outer or top_y <= 3:
        sb.set(x, top_y, z, "minecraft:moss_block" if (x + z) % 3 == 0 else "minecraft:grass_block")
    else:
        sb.set(x, top_y, z, "minecraft:moss_block")

    leaf_prob = 0.36 if is_outer else 0.26
    if rng.random() < leaf_prob:
        h = rng.randint(1, 2)
        leaf_type = "minecraft:jungle_leaves" if rng.random() < 0.65 else "minecraft:oak_leaves"
        for dy in range(1, h + 1):
            sb.set(x, top_y + dy, z, leaf_type, {"persistent": "true"})

    if top_y >= 6 and rng.random() < 0.18:
        for dy in range(1, rng.randint(3, 7)):
            if (x, top_y - dy, z - 1) not in sb.blocks:
                sb.set(x, top_y - dy, z - 1, "minecraft:vine", {"south": "true"})


def build_valley_waterfall():
    sx, sy, sz = 59, 60, 59
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(101)

    # Organic plunge basin & tapered canyon rim
    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            # Connector zones stay intact for seamless jigsaw attachment
            west_conn = x <= 14 and 18 <= z <= 34
            east_conn = x >= 44 and 18 <= z <= 34
            north_conn = z <= 14 and 10 <= x <= 48

            # Organic outer mask: trim corners outside rounded valley silhouette
            dx_n = abs(x - 29) / 29.0
            dz_n = abs(z - 29) / 29.0
            radial = math.sqrt(dx_n * dx_n + dz_n * dz_n)
            if not (west_conn or east_conn or north_conn) and radial > 1.12 + (noise - 0.5) * 0.18:
                continue

            floor_mat = "minecraft:cobblestone" if (x + z) % 5 == 0 else ("minecraft:andesite" if (x * 3 + z) % 7 == 0 else "minecraft:stone")
            sb.set(x, 0, z, floor_mat)
            if (10 <= x <= 48 and 0 <= z <= 38) or (west_conn and 20 <= z <= 32) or (east_conn and 20 <= z <= 32):
                sb.fill(x, 1, z, x, 2, z, "minecraft:water")

    # Recessed underwater glow ring near splash impact
    for x in range(20, 39, 3):
        sb.set(x, 0, 34, "minecraft:sea_lantern")
        sb.set(x, 0, 26, "minecraft:sea_lantern")
    for z in range(28, 37, 4):
        sb.set(22, 0, z, "minecraft:sea_lantern")
        sb.set(36, 0, z, "minecraft:sea_lantern")

    # Organic flanking & rear canyon cliffs (smoothed with organic_noise & terraced transitions)
    for x in range(sx):
        for z in range(sz):
            if (x, 0, z) not in sb.blocks:
                continue
            noise = organic_noise(x, z)
            shore_z = 39 if 21 <= x <= 37 else 39 + int((organic_noise(x, 39) - 0.5) * 4.5)
            west_edge = 11 + int((organic_noise(11, z) - 0.5) * 3.5)
            east_edge = 47 + int((organic_noise(47, z) - 0.5) * 3.5)

            in_west_wing = x < west_edge and (z > 34 or z < 18)
            in_east_wing = x > east_edge and (z > 34 or z < 18)
            in_south_cliff = z >= shore_z
            if not (in_south_cliff or in_west_wing or in_east_wing):
                continue

            # Outer slope factor tapers height smoothly down to 1..3 near exterior boundary
            t_west = smoothstep(0.0, 9.0, x) if x < 12 else 1.0
            t_east = smoothstep(0.0, 9.0, sx - 1 - x) if x > sx - 13 else 1.0
            t_north = smoothstep(0.0, 8.0, z) if (z < 10 and (x < 12 or x > 46)) else 1.0
            t_south = smoothstep(0.0, 9.0, sz - 1 - z) if z > 48 else 1.0
            outer_taper = min(t_west, t_east, t_north, t_south)

            if in_south_cliff:
                depth = max(0, z - shore_z)
                # Stepped canyon terrace + organic undulation
                terrace = (depth // 3) * 5 + int(smoothstep(0.0, 14.0, depth) * 14)
                base_h = 14 + min(42, terrace + int((noise - 0.5) * 8.0))
                if 21 <= x <= 37:
                    if z <= 42:
                        base_h = 4
                    elif z <= 46:
                        base_h = 18
                    elif z <= 50:
                        base_h = 34
                    elif z <= 53:
                        base_h = 48
                    else:
                        base_h = 56
                else:
                    # Smooth transition between flanking cliffs and waterfall chute
                    chute_dist = min(abs(x - 21), abs(x - 37))
                    blend = smoothstep(0.0, 5.0, chute_dist)
                    chute_h = 4 if z <= 42 else (18 if z <= 46 else (34 if z <= 50 else (48 if z <= 53 else 56)))
                    base_h = int(chute_h * (1.0 - blend) + base_h * blend)

                if not (22 <= x <= 36 and 46 <= z <= 55):
                    base_h = int(2 + (base_h - 2) * outer_taper + noise * 2.5)
                else:
                    rear_t = smoothstep(0.0, 4.0, sz - 1 - z) if z >= 55 else 1.0
                    base_h = int(4 + (base_h - 4) * rear_t)
            else:
                edge_dist = (west_edge - x) if x < west_edge else (x - east_edge)
                raw_h = 6 + min(26, edge_dist * 3 + int(3 * math.sin(z * 0.2)) + (z // 6))
                base_h = int(2 + (raw_h - 2) * outer_taper + noise * 2.5)

            top_y = min(sy - 2, max(1, base_h))
            for y in range(1, top_y + 1):
                sb.set(x, y, z, stratified_rock(y, rng))
            decorate_cliff_foliage(sb, x, top_y, z, rng, is_outer=(outer_taper < 0.55))

    # Multi-tier Waterfall Flow & Foam Ledges (x=23..35)
    sb.fill(23, 49, 52, 35, 52, 55, "minecraft:water")
    sb.fill(23, 35, 50, 35, 51, 51, "minecraft:water")
    sb.fill(22, 33, 47, 36, 34, 50, "minecraft:mossy_stone_bricks")
    sb.fill(23, 35, 47, 35, 35, 49, "minecraft:water")
    sb.fill(28, 34, 48, 30, 37, 50, "minecraft:moss_block")
    sb.fill(23, 19, 45, 35, 34, 46, "minecraft:water")
    sb.fill(22, 17, 42, 36, 18, 45, "minecraft:stone_bricks")
    sb.fill(23, 19, 42, 35, 19, 44, "minecraft:water")
    sb.fill(23, 2, 39, 35, 18, 41, "minecraft:water")
    for x in range(23, 36, 2):
        sb.set(x, 2, 38, "minecraft:white_stained_glass")
        sb.set(x, 3, 39, "minecraft:white_stained_glass")

    # Flanking riverside stone terraces & shrine lanterns
    for side_x in (11, 47):
        sb.fill(side_x - 2, 1, 32, side_x + 2, 4, 37, "minecraft:stone_bricks")
        sb.add_lantern_post(side_x, 5, 34, "minecraft:stone_brick_wall", "minecraft:soul_lantern")
        sb.fill(side_x - 1, 1, 15, side_x + 1, 4, 17, "minecraft:stone_bricks")
        sb.add_lantern_post(side_x, 5, 16, "minecraft:stone_brick_wall", "minecraft:lantern")

    # Leak-free water containment pass (preserving waterfall drop face & 3 Jigsaw river mouths)
    def waterfall_open_mouths(x, y, z, dx, dz):
        if x == 0 and dx == -1 and 20 <= z <= 32 and 1 <= y <= 2:
            return True
        if x == sx - 1 and dx == 1 and 20 <= z <= 32 and 1 <= y <= 2:
            return True
        if z == 0 and dz == -1 and 18 <= x <= 40 and 1 <= y <= 2:
            return True
        return False

    def waterfall_drop_face(x, y, z, dx, dz):
        return dx == 0 and dz == -1 and 23 <= x <= 35 and y >= 3 and 39 <= z <= 52

    apply_water_containment_pass(sb, open_mouths=waterfall_open_mouths, is_waterfall_drop=waterfall_drop_face)

    # 3 Outgoing Jigsaws (aligned at y=2, water surface final_state prevents air gaps)
    sb.add_jigsaw(0, 2, 26, "west_up", "shinobi:out", "shinobi:entry", "shinobi:valley_hashirama_pool",
                  final_state="minecraft:water")
    sb.add_jigsaw(29, 2, 0, "north_up", "shinobi:out", "shinobi:entry", "shinobi:valley_river_pool",
                  final_state="minecraft:water")
    sb.add_jigsaw(58, 2, 26, "east_up", "shinobi:out", "shinobi:entry", "shinobi:valley_madara_pool",
                  final_state="minecraft:water")

    sb.save("valley_waterfall.nbt")


def build_valley_hashirama_monument():
    """Senju Obelisk with Warring States armor/wood/stone palette & large 3D Senju Clan crest (y=40..56)."""
    sx, sy, sz = 49, 58, 49
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(202)

    # Organic base footprint (keeps East waterfall connector & North path connector flush)
    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            east_conn = x >= 34 and 14 <= z <= 36
            north_conn = z <= 14 and 18 <= x <= 32
            dx_n = max(0.0, (12 - x) / 12.0)
            dz_n = abs(z - 24) / 24.0
            if not (east_conn or north_conn) and (dx_n * dx_n + dz_n * dz_n > 1.15 + (noise - 0.5) * 0.2):
                continue

            sb.set(x, 0, z, "minecraft:stone")
            if x >= 38:
                sb.fill(x, 1, z, x, 2, z, "minecraft:water")
            elif x >= 34:
                sb.fill(x, 1, z, x, 2, z, "minecraft:stone_bricks")
            else:
                sb.fill(x, 1, z, x, 2, z, "minecraft:stone")
                if not (x >= 11 and 10 <= z <= 38):
                    sb.set(x, 2, z, "minecraft:moss_block" if (x + z) % 3 == 0 else "minecraft:grass_block")

    # Quay walkway (x=34..37)
    sb.fill(34, 3, 4, 37, 3, 44, "minecraft:polished_andesite")
    for z in range(6, 44, 8):
        sb.add_lantern_post(37, 4, z, "minecraft:stone_brick_wall", "minecraft:lantern")

    # Ceremonial Staircase
    for step in range(7):
        sx_pos = 34 - step
        y_pos = 3 + step
        sb.fill(sx_pos, 3, 19, sx_pos, y_pos, 29, "minecraft:stone_bricks")
        for z in range(19, 30):
            sb.set(sx_pos, y_pos, z, "minecraft:stone_brick_stairs", {"facing": "west", "half": "bottom", "shape": "straight"})
        sb.fill(sx_pos, y_pos + 1, 18, sx_pos, y_pos + 1, 18, "minecraft:polished_andesite")
        sb.fill(sx_pos, y_pos + 1, 30, sx_pos, y_pos + 1, 30, "minecraft:polished_andesite")

    # Grand Stepped Pedestal / Plinth (y=3..11, symmetric with Madara)
    sb.fill(11, 3, 15, 29, 7, 33, "minecraft:stone_bricks")
    sb.fill(12, 8, 16, 28, 10, 32, "minecraft:polished_andesite")
    for x in range(12, 29):
        sb.set(x, 10, 16, "minecraft:chiseled_stone_bricks")
        sb.set(x, 10, 32, "minecraft:chiseled_stone_bricks")
    for z in range(16, 33):
        sb.set(12, 10, z, "minecraft:chiseled_stone_bricks")
        sb.set(28, 10, z, "minecraft:chiseled_stone_bricks")
    sb.fill(13, 11, 17, 27, 11, 31, "minecraft:smooth_stone")
    for lx in (13, 27):
        for lz in (17, 31):
            sb.add_lantern_post(lx, 12, lz, "minecraft:stone_brick_wall", "minecraft:lantern")

    # Visible, well-lit shrine altar chest at top of ceremonial staircase
    sb.add_chest(26, 12, 24, facing="east", loot_table="shinobi:chests/valley_of_the_end")
    for lz in (21, 27):
        sb.set(26, 12, lz, "minecraft:chiseled_stone_bricks")
        sb.set(26, 13, lz, "minecraft:lantern", {"hanging": "false"})

    # Ceremonial Archway & leaf garlands
    sb.add_arch_z(31, 33, 4, 24, 6, 8, "minecraft:dark_oak_wood", "minecraft:polished_andesite", "minecraft:lantern")
    for z in range(18, 31):
        sb.set(32, 13, z, "minecraft:oak_leaves", {"persistent": "true"})
        if z % 3 == 0:
            sb.set(31, 12, z, "minecraft:jungle_leaves", {"persistent": "true"})

    # Minimalist Senju Obelisk Shaft (y=12..40, clean stone & Mokuton dark-oak framing)
    cx, cz = 20, 24
    tiers = [(12, 20, 5), (21, 29, 4), (30, 36, 3), (37, 40, 2)]
    for y0, y1, r in tiers:
        for y in range(y0, y1 + 1):
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    is_corner = abs(dx) == r and abs(dz) == r
                    is_edge = abs(dx) == r or abs(dz) == r
                    if is_corner:
                        mat = "minecraft:stripped_dark_oak_log" if (y == y0 or y == y1) else "minecraft:dark_oak_wood"
                    elif y == y0 or y == y1:
                        mat = "minecraft:chiseled_stone_bricks" if (dx == 0 or dz == 0) else "minecraft:polished_andesite"
                    elif y in (16, 25, 33):
                        mat = "minecraft:chiseled_stone_bricks" if is_edge else "minecraft:smooth_stone"
                    elif dx == 0 or dz == 0:
                        mat = "minecraft:smooth_stone"
                    elif y <= 15 and (dx + dz + y) % 7 == 0 and is_edge:
                        mat = "minecraft:mossy_stone_bricks"
                    elif abs(dx) == 1 or abs(dz) == 1:
                        mat = "minecraft:polished_andesite"
                    else:
                        mat = "minecraft:stone_bricks"
                    sb.set(cx + dx, y, cz + dz, mat)

        # Subtle lower-plinth moss trim only on tier 0
        if y0 == 12:
            for dx in range(-r - 1, r + 2):
                for dz in (-r - 1, r + 1):
                    if (dx + dz) % 2 == 0 and rng.random() < 0.5:
                        sb.set(cx + dx, y0, cz + dz, "minecraft:moss_block")

    # Minimalist Senju Clan Emblem inlay on East face (+x, facing river/Madara)
    for dy in range(-3, 4):
        for dz in range(-3, 4):
            if abs(dy) + abs(dz) <= 4:
                if abs(dy) + abs(dz) == 4:
                    mat = "minecraft:dark_oak_wood"
                elif dz == 0 and abs(dy) <= 3:
                    mat = "minecraft:smooth_quartz"
                elif abs(dz) == 2 and -1 <= dy <= 2:
                    mat = "minecraft:smooth_quartz"
                else:
                    mat = "minecraft:chiseled_stone_bricks"
                sb.set(cx + 4, 25 + dy, cz + dz, mat)

    # Minimalist 3D Senju Clan Logo Crown (y=40..56, symmetric scale with Madara's Uchiha Fan)
    sb.fill(cx - 1, 40, cz - 1, cx + 1, 40, cz + 1, "minecraft:polished_andesite")
    for dx in (-1, 1):
        for dz in (-1, 1):
            sb.set(cx + dx, 40, cz + dz, "minecraft:dark_oak_wood")
    sb.fill(cx - 1, 41, cz - 1, cx + 1, 42, cz + 1, "minecraft:stripped_dark_oak_log")
    sb.set(cx + 1, 42, cz, "minecraft:smooth_stone")
    sb.set(cx - 1, 42, cz, "minecraft:smooth_stone")

    # Symmetrical 3-winged diamond-centered Senju Crest (y=43..55, dz=-5..+5)
    senju_crest_rows = {
        55: [(0, "minecraft:quartz_bricks")],
        54: [(-3, "minecraft:dark_oak_wood"), (0, "minecraft:quartz_bricks"), (3, "minecraft:dark_oak_wood")],
        53: [(-4, "minecraft:dark_oak_wood"), (-3, "minecraft:quartz_bricks"), (-2, "minecraft:dark_oak_wood"),
             (0, "minecraft:quartz_bricks"),
             (2, "minecraft:dark_oak_wood"), (3, "minecraft:quartz_bricks"), (4, "minecraft:dark_oak_wood")],
        52: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:chiseled_stone_bricks"), (-3, "minecraft:dark_oak_wood"),
             (-1, "minecraft:dark_oak_wood"), (0, "minecraft:quartz_bricks"), (1, "minecraft:dark_oak_wood"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:chiseled_stone_bricks"), (5, "minecraft:dark_oak_wood")],
        51: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:smooth_stone"), (-3, "minecraft:dark_oak_wood"),
             (-1, "minecraft:chiseled_stone_bricks"), (0, "minecraft:smooth_quartz"), (1, "minecraft:chiseled_stone_bricks"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:smooth_stone"), (5, "minecraft:dark_oak_wood")],
        50: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:quartz_bricks"), (-3, "minecraft:dark_oak_wood"),
             (-2, "minecraft:dark_oak_wood"), (-1, "minecraft:chiseled_stone_bricks"), (0, "minecraft:smooth_quartz"),
             (1, "minecraft:chiseled_stone_bricks"), (2, "minecraft:dark_oak_wood"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:quartz_bricks"), (5, "minecraft:dark_oak_wood")],
        49: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:quartz_bricks"), (-3, "minecraft:dark_oak_wood"),
             (-2, "minecraft:chiseled_stone_bricks"), (-1, "minecraft:smooth_quartz"), (0, "minecraft:chiseled_stone_bricks"),
             (1, "minecraft:smooth_quartz"), (2, "minecraft:chiseled_stone_bricks"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:quartz_bricks"), (5, "minecraft:dark_oak_wood")],
        48: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:smooth_stone"), (-3, "minecraft:dark_oak_wood"),
             (-2, "minecraft:dark_oak_wood"), (-1, "minecraft:chiseled_stone_bricks"), (0, "minecraft:smooth_quartz"),
             (1, "minecraft:chiseled_stone_bricks"), (2, "minecraft:dark_oak_wood"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:smooth_stone"), (5, "minecraft:dark_oak_wood")],
        47: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:chiseled_stone_bricks"), (-3, "minecraft:dark_oak_wood"),
             (-1, "minecraft:smooth_stone"), (0, "minecraft:quartz_bricks"), (1, "minecraft:smooth_stone"),
             (3, "minecraft:dark_oak_wood"), (4, "minecraft:chiseled_stone_bricks"), (5, "minecraft:dark_oak_wood")],
        46: [(-5, "minecraft:dark_oak_wood"), (-4, "minecraft:smooth_stone"), (-3, "minecraft:chiseled_stone_bricks"),
             (-2, "minecraft:dark_oak_wood"), (0, "minecraft:quartz_bricks"), (2, "minecraft:dark_oak_wood"),
             (3, "minecraft:chiseled_stone_bricks"), (4, "minecraft:smooth_stone"), (5, "minecraft:dark_oak_wood")],
        45: [(-4, "minecraft:dark_oak_wood"), (-3, "minecraft:smooth_stone"), (-2, "minecraft:chiseled_stone_bricks"),
             (-1, "minecraft:smooth_stone"), (0, "minecraft:quartz_bricks"), (1, "minecraft:smooth_stone"),
             (2, "minecraft:chiseled_stone_bricks"), (3, "minecraft:smooth_stone"), (4, "minecraft:dark_oak_wood")],
        44: [(-3, "minecraft:dark_oak_wood"), (-2, "minecraft:dark_oak_wood"), (-1, "minecraft:chiseled_stone_bricks"),
             (0, "minecraft:quartz_bricks"), (1, "minecraft:chiseled_stone_bricks"),
             (2, "minecraft:dark_oak_wood"), (3, "minecraft:dark_oak_wood")],
        43: [(-2, "minecraft:dark_oak_wood"), (-1, "minecraft:dark_oak_wood"), (0, "minecraft:quartz_bricks"),
             (1, "minecraft:dark_oak_wood"), (2, "minecraft:dark_oak_wood")],
    }
    for y, cells in senju_crest_rows.items():
        for dz, mat in cells:
            sb.fill(cx - 1, y, cz + dz, cx + 1, y, cz + dz, mat)

    sb.set(cx, 56, cz, "minecraft:lantern", {"hanging": "false"})

    # Organic backing ridge along x=0..11 (smoothed edge with organic_noise & terraced slope)
    for z in range(sz):
        ridge_max_x = 10 + int((organic_noise(10, z) - 0.5) * 3.0)
        if 14 <= z <= 34:
            ridge_max_x = min(ridge_max_x, 10)
        for x in range(0, ridge_max_x + 1):
            if (x, 0, z) not in sb.blocks:
                continue
            noise = organic_noise(x, z)
            t_west = smoothstep(0.0, 6.0, x)
            t_z = min(smoothstep(0.0, 9.0, z), smoothstep(0.0, 9.0, sz - 1 - z))
            t_inner = smoothstep(0.0, 3.5, ridge_max_x - x + 1)
            taper = min(t_west, t_z)
            peak_h = 28 - abs(x - 7) * 2 + int(3 * math.cos(z * 0.25))
            h = int(2 + (peak_h - 2) * taper * (0.35 + 0.65 * t_inner) + noise * 2.0)
            top_y = min(sy - 3, max(2, h))
            for y in range(1, top_y + 1):
                sb.set(x, y, z, stratified_rock(y, rng))
            decorate_cliff_foliage(sb, x, top_y, z, rng, is_outer=(taper < 0.55))

    # North approach path
    sb.fill(21, 3, 0, 27, 3, 14, "minecraft:mossy_stone_bricks")

    # Leak-free water containment pass (only East Jigsaw river mouth at x=48, z=18..30 stays open)
    def hashirama_open_mouths(x, y, z, dx, dz):
        return x == sx - 1 and dx == 1 and 18 <= z <= 30 and 1 <= y <= 2

    apply_water_containment_pass(sb, open_mouths=hashirama_open_mouths)

    # Jigsaws
    sb.add_jigsaw(48, 2, 24, "east_up", "shinobi:entry", "shinobi:entry", "minecraft:empty",
                  final_state="minecraft:water")
    sb.add_jigsaw(24, 2, 0, "north_up", "shinobi:out", "shinobi:entry", "shinobi:valley_of_the_end_addons")

    sb.save("valley_hashirama_statue.nbt")


def build_valley_madara_monument():
    """Dark-stone Uchiha Obelisk crowned with Red/White Uchiha Fan, organic jungle slope."""
    sx, sy, sz = 49, 58, 49
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(303)

    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            west_conn = x <= 14 and 14 <= z <= 36
            north_conn = z <= 14 and 18 <= x <= 32
            dx_n = max(0.0, (x - 36) / 12.0)
            dz_n = abs(z - 24) / 24.0
            if not (west_conn or north_conn) and (dx_n * dx_n + dz_n * dz_n > 1.15 + (noise - 0.5) * 0.2):
                continue

            sb.set(x, 0, z, "minecraft:deepslate")
            if x <= 10:
                sb.fill(x, 1, z, x, 2, z, "minecraft:water")
            elif x <= 14:
                sb.fill(x, 1, z, x, 2, z, "minecraft:polished_blackstone_bricks")
            else:
                sb.fill(x, 1, z, x, 2, z, "minecraft:deepslate")
                if not (x <= 37 and 10 <= z <= 38):
                    sb.set(x, 2, z, "minecraft:moss_block" if (x + z) % 3 == 0 else "minecraft:grass_block")

    sb.fill(11, 3, 4, 14, 3, 44, "minecraft:polished_blackstone")
    for z in range(6, 44, 8):
        sb.add_lantern_post(11, 4, z, "minecraft:polished_blackstone_wall", "minecraft:soul_lantern")

    for step in range(7):
        sx_pos = 14 + step
        y_pos = 3 + step
        sb.fill(sx_pos, 3, 19, sx_pos, y_pos, 29, "minecraft:polished_blackstone_bricks")
        for z in range(19, 30):
            sb.set(sx_pos, y_pos, z, "minecraft:polished_blackstone_brick_stairs",
                   {"facing": "east", "half": "bottom", "shape": "straight"})
        sb.set(sx_pos, y_pos + 1, 18, "minecraft:polished_blackstone")
        sb.set(sx_pos, y_pos + 1, 30, "minecraft:polished_blackstone")

    sb.fill(19, 3, 15, 37, 7, 33, "minecraft:deepslate_bricks")
    sb.fill(20, 8, 16, 36, 10, 32, "minecraft:polished_blackstone_bricks")
    sb.fill(21, 11, 17, 35, 11, 31, "minecraft:deepslate_tiles")
    for lx in (21, 35):
        for lz in (17, 31):
            sb.add_lantern_post(lx, 12, lz, "minecraft:polished_blackstone_wall", "minecraft:soul_lantern")

    # Visible, well-lit shrine altar chest at top of ceremonial staircase
    sb.add_chest(22, 12, 24, facing="west", loot_table="shinobi:chests/valley_of_the_end")
    for lz in (21, 27):
        sb.set(22, 12, lz, "minecraft:deepslate_tiles")
        sb.set(22, 13, lz, "minecraft:soul_lantern", {"hanging": "false"})

    sb.add_arch_z(15, 17, 4, 24, 6, 8, "minecraft:polished_blackstone_bricks", "minecraft:deepslate_tiles", "minecraft:soul_lantern")

    cx, cz = 28, 24
    tiers = [(12, 20, 5), (21, 29, 4), (30, 36, 3), (37, 40, 2)]
    for y0, y1, r in tiers:
        for y in range(y0, y1 + 1):
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    is_corner = abs(dx) == r and abs(dz) == r
                    if is_corner:
                        mat = "minecraft:crying_obsidian" if y % 4 == 0 else "minecraft:polished_blackstone"
                    elif y == y0 or y == y1:
                        mat = "minecraft:deepslate_tiles"
                    elif (dx + dz + y) % 5 == 0:
                        mat = "minecraft:cracked_polished_blackstone_bricks"
                    else:
                        mat = "minecraft:polished_blackstone_bricks"
                    sb.set(cx + dx, y, cz + dz, mat)

    for dy in range(-3, 4):
        for dz in range(-3, 4):
            dist = dy * dy + dz * dz
            if dist <= 10:
                mat = "minecraft:red_terracotta" if dy >= 0 else "minecraft:white_concrete"
                if dist >= 7:
                    mat = "minecraft:blackstone"
                sb.set(cx - 4, 25 + dy, cz + dz, mat)

    sb.fill(cx - 1, 41, cz - 1, cx + 1, 44, cz + 1, "minecraft:white_concrete")
    sb.fill(cx - 1, 40, cz - 1, cx + 1, 40, cz + 1, "minecraft:gold_block")
    fan_cy, fan_r = 50, 5.6
    for dy in range(-6, 7):
        for dz in range(-6, 7):
            dist = math.sqrt(dy * dy + dz * dz)
            if dist <= fan_r:
                if dist >= fan_r - 1.15:
                    mat = "minecraft:obsidian"
                elif dy >= 0:
                    mat = "minecraft:red_concrete"
                else:
                    mat = "minecraft:white_concrete"
                sb.fill(cx - 1, fan_cy + dy, cz + dz, cx + 1, fan_cy + dy, cz + dz, mat)
    sb.set(cx, 56, cz, "minecraft:soul_lantern", {"hanging": "false"})

    # Organic backing ridge along x=38..48
    for x in range(38, sx):
        for z in range(sz):
            if (x, 0, z) not in sb.blocks:
                continue
            noise = organic_noise(x, z)
            t_east = smoothstep(0.0, 6.0, sx - 1 - x)
            t_z = min(smoothstep(0.0, 9.0, z), smoothstep(0.0, 9.0, sz - 1 - z))
            taper = min(t_east, t_z)
            peak_h = 28 - abs(x - 40) * 2 + int(3 * math.sin(z * 0.25))
            h = int(2 + (peak_h - 2) * taper + noise * 2.0)
            top_y = min(sy - 3, max(2, h))
            for y in range(1, top_y + 1):
                sb.set(x, y, z, "minecraft:deepslate" if y < 18 else stratified_rock(y, rng))
            decorate_cliff_foliage(sb, x, top_y, z, rng, is_outer=(taper < 0.55))

    sb.fill(21, 3, 0, 27, 3, 14, "minecraft:deepslate_tiles")

    # Leak-free water containment pass (only West Jigsaw river mouth at x=0, z=18..30 stays open)
    def madara_open_mouths(x, y, z, dx, dz):
        return x == 0 and dx == -1 and 18 <= z <= 30 and 1 <= y <= 2

    apply_water_containment_pass(sb, open_mouths=madara_open_mouths)

    sb.add_jigsaw(0, 2, 24, "west_up", "shinobi:entry", "shinobi:entry", "minecraft:empty",
                  final_state="minecraft:water")
    sb.add_jigsaw(24, 2, 0, "north_up", "shinobi:out", "shinobi:entry", "shinobi:valley_of_the_end_addons")

    sb.save("valley_madara_statue.nbt")


def build_valley_lower_river():
    sx, sy, sz = 53, 28, 45
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(404)

    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            meander = int(2.5 * math.sin(z * 0.14))
            # Keep south jigsaw mouth (z=44) aligned at river_half=11; vary organically inside
            mouth_blend = smoothstep(0.0, 5.0, min(z, sz - 1 - z))
            river_half = 11.0 + (noise - 0.5) * 2.4 * mouth_blend
            bank_width = 3.0 + (organic_noise(x + 7, z + 11) - 0.5) * 1.6
            dist_from_center = abs(x - (26 + meander))

            # Feather extreme outer x margins organically
            outer_taper = min(smoothstep(0.0, 8.0, x), smoothstep(0.0, 8.0, sx - 1 - x))
            if dist_from_center > 22 + (noise - 0.5) * 4.0 and (z < 6 or z > sz - 7):
                continue

            sb.set(x, 0, z, "minecraft:cobblestone" if (x + z) % 3 == 0 else "minecraft:stone")
            if dist_from_center <= river_half:
                sb.fill(x, 1, z, x, 2, z, "minecraft:water")
            elif dist_from_center <= river_half + bank_width:
                sb.set(x, 1, z, "minecraft:stone_bricks" if (x + z) % 2 == 0 else "minecraft:cobblestone")
                sb.set(x, 2, z, "minecraft:moss_block" if rng.random() < 0.5 else "minecraft:grass_block")
            else:
                cliff_d = dist_from_center - (river_half + bank_width)
                terrace = (int(cliff_d) // 2) * 3 + int(smoothstep(0.0, 10.0, cliff_d) * 10)
                raw_h = 3 + min(21, terrace + int(2 * math.cos(z * 0.3)))
                h = int(2 + (raw_h - 2) * outer_taper + noise * 2.0)
                top_y = min(sy - 2, max(2, h))
                for y in range(1, top_y + 1):
                    sb.set(x, y, z, stratified_rock(y, rng))
                decorate_cliff_foliage(sb, x, top_y, z, rng, is_outer=(outer_taper < 0.55))

    # West quay & supported riverside lantern posts
    sb.fill(11, 1, 18, 15, 3, 26, "minecraft:stone_bricks")
    sb.add_lantern_post(14, 4, 19, "minecraft:stone_brick_wall", "minecraft:lantern")
    sb.add_lantern_post(14, 4, 25, "minecraft:stone_brick_wall", "minecraft:lantern")
    for lz in (14, 30):
        sb.fill(38, 1, lz - 1, 40, 3, lz + 1, "minecraft:stone_bricks")
        sb.fill_air(38, 4, lz - 1, 40, 8, lz + 1)
        sb.add_lantern_post(39, 4, lz, "minecraft:stone_brick_wall", "minecraft:soul_lantern")

    # Central octagonal Valley Altar island for boss rituals (surrounded by shallow Water Walk combat river)
    altar_cx, altar_cz = 26, 22
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            manh = abs(dx) + abs(dz)
            dist_sq = dx * dx + dz * dz
            ax, az = altar_cx + dx, altar_cz + dz
            if dist_sq <= 16 and manh <= 6:
                sb.set(ax, 1, az, "minecraft:deepslate_bricks" if manh % 2 == 0 else "minecraft:polished_deepslate")
                sb.set(ax, 2, az, "minecraft:polished_deepslate" if dist_sq <= 9 else "minecraft:chiseled_deepslate")
            if dist_sq <= 5 and manh <= 3:
                sb.set(ax, 3, az, "minecraft:deepslate_tiles" if (dx + dz) % 2 == 0 else "minecraft:polished_deepslate")
    sb.fill_air(altar_cx - 2, 4, altar_cz - 2, altar_cx + 2, 8, altar_cz + 2)
    sb.set(altar_cx, 4, altar_cz, "shinobi:valley_altar", {"active": "false"})

    # Leak-free water containment pass (only South Jigsaw river mouth at z=44, x=15..37 stays open)
    def lower_river_open_mouths(x, y, z, dx, dz):
        return z == sz - 1 and dz == 1 and 15 <= x <= 37 and 1 <= y <= 2

    apply_water_containment_pass(sb, open_mouths=lower_river_open_mouths)

    sb.add_jigsaw(26, 2, 44, "south_up", "shinobi:entry", "shinobi:entry", "minecraft:empty",
                  final_state="minecraft:water")
    sb.add_jigsaw(26, 2, 0, "north_up", "shinobi:out", "shinobi:entry", "shinobi:valley_of_the_end_addons")

    sb.save("valley_lower_river.nbt")


def build_valley_canyon_walls():
    sx, sy, sz = 49, 46, 41
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(505)

    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            south_conn = z >= 31 and 18 <= x <= 30
            dx_n = abs(x - 24) / 24.0
            dz_n = max(0.0, (24 - z) / 24.0)
            if not south_conn and (dx_n * dx_n + dz_n * dz_n > 1.12 + (noise - 0.5) * 0.2):
                continue

            sb.set(x, 0, z, "minecraft:stone")
            t_x = min(smoothstep(0.0, 9.0, x), smoothstep(0.0, 9.0, sx - 1 - x))
            t_z = smoothstep(0.0, 9.0, z) if z < 26 else 1.0
            outer_taper = min(t_x, t_z)

            if z > 32 and 18 <= x <= 30:
                sb.fill(x, 1, z, x, 2, z, "minecraft:stone_bricks")
            else:
                radial_edge = math.sqrt(max(0, 16 - z) ** 2 + max(0, abs(x - 24) - 9) ** 2)
                terrace = (int(radial_edge) // 3) * 4 + int(smoothstep(0.0, 16.0, radial_edge) * 18)
                raw_h = 4 + min(35, terrace + int((noise - 0.5) * 6.0))
                h = int(2 + (raw_h - 2) * outer_taper + noise * 2.0)
                top_y = min(sy - 3, max(2, h))
                for y in range(1, top_y + 1):
                    sb.set(x, y, z, stratified_rock(y, rng))
                decorate_cliff_foliage(sb, x, top_y, z, rng, is_outer=(outer_taper < 0.55))

    sb.fill(19, 1, 25, 29, 3, 33, "minecraft:stone_bricks")
    sb.add_arch_x(24, 4, 27, 29, 4, 6, "minecraft:mossy_stone_bricks", "minecraft:stone_bricks", "minecraft:lantern")
    sb.add_lantern_post(20, 4, 32, "minecraft:stone_brick_wall", "minecraft:lantern")
    sb.add_lantern_post(28, 4, 32, "minecraft:stone_brick_wall", "minecraft:lantern")

    sb.add_jigsaw(24, 2, 40, "south_up", "shinobi:entry", "shinobi:entry", "minecraft:empty")
    sb.save("valley_canyon_walls.nbt")


def build_valley_shore():
    sx, sy, sz = 49, 22, 37
    sb = StructureBuilder(sx, sy, sz)
    rng = random.Random(606)

    for x in range(sx):
        for z in range(sz):
            noise = organic_noise(x, z)
            south_conn = z >= 26 and 18 <= x <= 30
            dx_n = abs(x - 24) / 24.0
            dz_n = max(0.0, (24 - z) / 24.0)
            if not south_conn and (dx_n * dx_n + dz_n * dz_n > 1.08 + (noise - 0.5) * 0.22):
                continue

            sb.set(x, 0, z, "minecraft:cobblestone")
            if z >= 26:
                if 19 <= x <= 29:
                    sb.fill(x, 1, z, x, 2, z, "minecraft:stone_bricks")
                else:
                    sb.set(x, 1, z, "minecraft:cobblestone")
                    sb.set(x, 2, z, "minecraft:moss_block" if (x + z) % 2 == 0 else "minecraft:grass_block")
            else:
                t_edge = min(smoothstep(0.0, 8.0, x), smoothstep(0.0, 8.0, sx - 1 - x), smoothstep(0.0, 8.0, z))
                radial = math.sqrt(((x - 24) * 0.5) ** 2 + max(0, 25 - z) ** 2)
                slope = smoothstep(0.0, 22.0, radial) * 5.5
                raw_h = 2 + min(6, int(slope + (noise - 0.5) * 2.0 + (1 if rng.random() < 0.2 else 0)))
                h = int(1 + (raw_h - 1) * t_edge + noise * 1.2)
                for y in range(1, max(2, h)):
                    sb.set(x, y, z, "minecraft:stone" if y < h - 1 else "minecraft:cobblestone")
                sb.set(x, max(1, h), z, "minecraft:moss_block" if (x + z) % 3 == 0 else "minecraft:grass_block")

    sb.fill(18, 1, 20, 30, 3, 32, "minecraft:stone_bricks")
    sb.add_arch_x(24, 4, 22, 24, 4, 7, "minecraft:chiseled_stone_bricks", "minecraft:stone_bricks", "minecraft:lantern")
    for tx, tz in ((12, 14), (36, 15)):
        sb.fill(tx, 3, tz, tx, 8, tz, "minecraft:oak_log")
        sb.fill(tx - 2, 7, tz - 2, tx + 2, 10, tz + 2, "minecraft:jungle_leaves", {"persistent": "true"})

    sb.add_lantern_post(19, 4, 28, "minecraft:stone_brick_wall", "minecraft:lantern")
    sb.add_lantern_post(29, 4, 28, "minecraft:stone_brick_wall", "minecraft:lantern")
    sb.add_jigsaw(24, 2, 36, "south_up", "shinobi:entry", "shinobi:entry", "minecraft:empty")

    sb.save("valley_shore.nbt")


def verify_all() -> int:
    """
    Verifies all generated valley_*.nbt files:
      1. No open-edged or unsupported water blocks (excluding intentional waterfall drop & Jigsaw river mouths).
      2. All expected Jigsaw blocks are preserved with valid NBT.
      3. All lanterns / soul_lanterns are properly supported.
    Returns total error count.
    """
    expected_jigsaws = {
        "valley_waterfall.nbt": 3,
        "valley_hashirama_statue.nbt": 2,
        "valley_madara_statue.nbt": 2,
        "valley_lower_river.nbt": 2,
        "valley_canyon_walls.nbt": 1,
        "valley_shore.nbt": 1,
    }
    depth = 4  # buried foundation offset applied in save()
    total_errors = 0

    for filename, exp_jigsaw_count in expected_jigsaws.items():
        path = os.path.join(STRUCT_DIR, filename)
        if not os.path.exists(path):
            print(f"[FAIL] {filename}: file not found at {path}")
            total_errors += 1
            continue

        nbt_file = nbtlib.load(path)
        sx, sy, sz = [int(v) for v in nbt_file["size"]]
        palette = nbt_file["palette"]
        blocks = {}
        jigsaws = []
        lanterns = []
        chests = []
        y0_cols = set()
        y1_cols = set()

        for b in nbt_file["blocks"]:
            x, y, z = [int(v) for v in b["pos"]]
            state_idx = int(b["state"])
            entry = palette[state_idx]
            name = str(entry["Name"])
            props = {str(k): str(v) for k, v in entry.get("Properties", {}).items()}
            blocks[(x, y, z)] = (name, props)
            if name not in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air"):
                if y == 0:
                    y0_cols.add((x, z))
                elif y == 1:
                    y1_cols.add((x, z))
            if name == "minecraft:jigsaw":
                jigsaws.append((x, y, z, b.get("nbt")))
            elif name in ("minecraft:lantern", "minecraft:soul_lantern"):
                lanterns.append((x, y, z, name, props))
            elif name == "minecraft:chest":
                chests.append((x, y, z, b.get("nbt")))

        file_errors = []

        # 0. Verify y=0 foundation support for all y=1 blocks
        unsupported_base = y1_cols - y0_cols
        if unsupported_base:
            file_errors.append(f"{len(unsupported_base)} column(s) have y=1 blocks lacking y=0 support")

        # 1. Verify Jigsaws
        if len(jigsaws) != exp_jigsaw_count:
            file_errors.append(f"Expected {exp_jigsaw_count} jigsaws, found {len(jigsaws)}")
        for jx, jy, jz, jnbt in jigsaws:
            if not jnbt or str(jnbt.get("id", "")) != "minecraft:jigsaw":
                file_errors.append(f"Jigsaw at ({jx},{jy},{jz}) missing valid jigsaw NBT")

        # 2. Verify Lanterns
        for lx, ly, lz, lname, lprops in lanterns:
            hanging = lprops.get("hanging", "false") == "true"
            sup_pos = (lx, ly + 1, lz) if hanging else (lx, ly - 1, lz)
            sup = blocks.get(sup_pos)
            if sup is None or sup[0] in NON_SOLID_BLOCKS:
                file_errors.append(f"Unsupported {lname} (hanging={hanging}) at ({lx},{ly},{lz})")

        # 2b. Verify Monument Chests & Minimalist Senju Palette
        if filename in ("valley_hashirama_statue.nbt", "valley_madara_statue.nbt"):
            if not chests:
                file_errors.append(f"Expected visible loot chest in {filename}")
            for cx_b, cy_b, cz_b, cnbt in chests:
                if not cnbt or str(cnbt.get("LootTable", "")) != "shinobi:chests/valley_of_the_end":
                    file_errors.append(f"Chest at ({cx_b},{cy_b},{cz_b}) missing LootTable shinobi:chests/valley_of_the_end")
                above = blocks.get((cx_b, cy_b + 1, cz_b))
                if above is not None and above[0] not in ("minecraft:air", "minecraft:cave_air"):
                    file_errors.append(f"Chest at ({cx_b},{cy_b},{cz_b}) blocked above by {above[0]}")
        if filename == "valley_hashirama_statue.nbt":
            banned = {"minecraft:gold_block", "minecraft:emerald_block", "minecraft:copper_block"}
            found_banned = {str(e["Name"]) for e in palette if str(e["Name"]) in banned}
            if found_banned:
                file_errors.append(f"Minimalist Hashirama monument must not use {sorted(found_banned)}")

        # 3. Verify Water Containment
        def is_allowed_mouth(x, y, z, dx, dz):
            orig_y = y - depth
            if filename == "valley_waterfall.nbt":
                if x == 0 and dx == -1 and 20 <= z <= 32 and 1 <= orig_y <= 2:
                    return True
                if x == sx - 1 and dx == 1 and 20 <= z <= 32 and 1 <= orig_y <= 2:
                    return True
                if z == 0 and dz == -1 and 18 <= x <= 40 and 1 <= orig_y <= 2:
                    return True
            elif filename == "valley_hashirama_statue.nbt":
                if x == sx - 1 and dx == 1 and 18 <= z <= 30 and 1 <= orig_y <= 2:
                    return True
            elif filename == "valley_madara_statue.nbt":
                if x == 0 and dx == -1 and 18 <= z <= 30 and 1 <= orig_y <= 2:
                    return True
            elif filename == "valley_lower_river.nbt":
                if z == sz - 1 and dz == 1 and 15 <= x <= 37 and 1 <= orig_y <= 2:
                    return True
            return False

        def is_allowed_drop(x, y, z, dx, dz):
            orig_y = y - depth
            return (
                filename == "valley_waterfall.nbt"
                and dx == 0 and dz == -1
                and 23 <= x <= 35 and orig_y >= 3 and 39 <= z <= 52
            )

        for (x, y, z), (name, _) in blocks.items():
            if name != "minecraft:water":
                continue
            below = blocks.get((x, y - 1, z))
            if below is None or (below[0] != "minecraft:water" and below[0] in NON_SOLID_BLOCKS):
                file_errors.append(f"Unsupported water bottom at ({x},{y},{z})")
            for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                if is_allowed_drop(x, y, z, dx, dz):
                    continue
                nx, nz = x + dx, z + dz
                if not (0 <= nx < sx and 0 <= nz < sz):
                    if is_allowed_mouth(x, y, z, dx, dz):
                        continue
                    file_errors.append(f"Water leaks out of bounds at ({x},{y},{z}) dir=({dx},{dz})")
                    continue
                nb = blocks.get((nx, y, nz))
                if nb is not None and nb[0] == "minecraft:jigsaw":
                    continue
                if nb is None or (nb[0] != "minecraft:water" and nb[0] in NON_SOLID_BLOCKS):
                    file_errors.append(f"Open-edged water at ({x},{y},{z}) toward ({nx},{y},{nz}) [{nb[0] if nb else 'air'}]")

        if file_errors:
            print(f"[FAIL] {filename}: {len(file_errors)} error(s)")
            for err in file_errors[:10]:
                print(f"  - {err}")
            if len(file_errors) > 10:
                print(f"  ... and {len(file_errors) - 10} more")
            total_errors += len(file_errors)
        else:
            print(f"[PASS] {filename}: size=[{sx},{sy},{sz}] jigsaws={len(jigsaws)} lanterns={len(lanterns)} errors=0")

    return total_errors


def main():
    parser = argparse.ArgumentParser(description="Generate and verify Valley of the End NBT structures.")
    parser.add_argument("--verify", action="store_true", help="Verify generated valley_*.nbt files without regenerating.")
    args = parser.parse_args()

    if args.verify:
        errors = verify_all()
        sys.exit(1 if errors > 0 else 0)

    build_valley_waterfall()
    build_valley_hashirama_monument()
    build_valley_madara_monument()
    build_valley_lower_river()
    build_valley_canyon_walls()
    build_valley_shore()


if __name__ == "__main__":
    main()
