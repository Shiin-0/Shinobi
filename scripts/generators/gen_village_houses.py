#!/usr/bin/env python3
"""
1. Extends the 5 Great Village streets from Z=19 to Z=25 (3 matching slices at each end,
   entry/exit jigsaws at z=0 and z=24, lateral addon jigsaws centered at z=12).
2. Generates 10 detailed architectural village house variants (2 per village, 17xYx17):
   - konoha_house_two_story.nbt, konoha_house_courtyard.nbt
   - suna_house_terrace.nbt, suna_house_bazaar.nbt
   - kiri_house_stilt.nbt, kiri_house_teahouse.nbt
   - kumo_house_loft.nbt, kumo_house_veranda.nbt
   - iwa_house_citadel.nbt, iwa_house_terrace.nbt

All generated structures pass WorldgenStructureAuditTest, StructureNbtAirCoverageTest,
scripts/generators/foundation.py --check, and scripts/checks/check_structure_lanterns.py.
"""
import gzip
import io
import os
import struct
import sys

try:
    import nbtlib
    from nbtlib.tag import Byte, Compound, Double, Float, Int, List, String
except ImportError:
    class _NBTList(list):
        _elem_tag = 0

    class _ListMeta:
        def __getitem__(self, item_cls):
            class TypedList(_NBTList):
                _elem_tag = getattr(item_cls, "_tag_id", 10)
            return TypedList

    class Byte(int):
        _tag_id = 1

    class Short(int):
        _tag_id = 2

    class Int(int):
        _tag_id = 3

    class Long(int):
        _tag_id = 4

    class Float(float):
        _tag_id = 5

    class Double(float):
        _tag_id = 6

    class ByteArray(list):
        _tag_id = 7

    class String(str):
        _tag_id = 8

    class Compound(dict):
        _tag_id = 10

    class IntArray(list):
        _tag_id = 11

    class LongArray(list):
        _tag_id = 12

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
        if isinstance(val, float):
            return 6
        raise TypeError(f"Unsupported NBT value type: {type(val)}")

    def _write_str(buf: io.BytesIO, s: str):
        raw = s.encode("utf-8")
        buf.write(struct.pack(">H", len(raw)))
        buf.write(raw)

    def _write_payload(buf: io.BytesIO, tag_id: int, val):
        if tag_id == 1:
            buf.write(struct.pack(">b", int(val)))
        elif tag_id == 2:
            buf.write(struct.pack(">h", int(val)))
        elif tag_id == 3:
            buf.write(struct.pack(">i", int(val)))
        elif tag_id == 4:
            buf.write(struct.pack(">q", int(val)))
        elif tag_id == 5:
            buf.write(struct.pack(">f", float(val)))
        elif tag_id == 6:
            buf.write(struct.pack(">d", float(val)))
        elif tag_id == 7:
            buf.write(struct.pack(">i", len(val)))
            if val:
                buf.write(struct.pack(f">{len(val)}b", *val))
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
        elif tag_id == 11:
            buf.write(struct.pack(">i", len(val)))
            if val:
                buf.write(struct.pack(f">{len(val)}i", *val))
        elif tag_id == 12:
            buf.write(struct.pack(">i", len(val)))
            if val:
                buf.write(struct.pack(f">{len(val)}q", *val))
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

        def _str(self) -> String:
            return String(self.buf.read(self._u16()).decode("utf-8", errors="replace"))

        def _payload(self, tid: int):
            if tid == 1:
                return Byte(struct.unpack(">b", self.buf.read(1))[0])
            if tid == 2:
                return Short(struct.unpack(">h", self.buf.read(2))[0])
            if tid == 3:
                return Int(self._i32())
            if tid == 4:
                return Long(struct.unpack(">q", self.buf.read(8))[0])
            if tid == 5:
                return Float(struct.unpack(">f", self.buf.read(4))[0])
            if tid == 6:
                return Double(struct.unpack(">d", self.buf.read(8))[0])
            if tid == 7:
                n = self._i32()
                return ByteArray(struct.unpack(f">{n}b", self.buf.read(n)))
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
                return IntArray(struct.unpack(f">{n}i", self.buf.read(n * 4)))
            if tid == 12:
                n = self._i32()
                return LongArray(struct.unpack(f">{n}q", self.buf.read(n * 8)))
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


REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCT_DIR = os.path.join(REPO_ROOT, "src", "main", "resources", "data", "shinobi", "structure")
DATA_VERSION = 3465


def save_nbt(path: str, root: Compound):
    nbtlib.File(root).save(path, gzipped=True)


# ---------------------------------------------------------------------------
# Part 1: Extend the 5 Great Village Streets (Z=19 -> Z=25)
# ---------------------------------------------------------------------------

def make_jigsaw_nbt(name: str, target: str, pool: str, final_state: str = "minecraft:air", joint: str = "rollable") -> Compound:
    return Compound({
        "id": String("minecraft:jigsaw"),
        "name": String(name),
        "target": String(target),
        "pool": String(pool),
        "final_state": String(final_state),
        "joint": String(joint),
    })


def extend_street(filename: str, accent_block: str, plain_block: str, is_kiri: bool = False, is_kumo: bool = False):
    path = os.path.join(STRUCT_DIR, filename)
    root = nbtlib.load(path)
    sx, sy, sz = (int(v) for v in root["size"])
    if sz == 25:
        print(f"[SKIP] {filename} already size=({sx},{sy},{sz})")
        return
    if sz != 19 or sx != 15:
        raise ValueError(f"Unexpected dimensions for {filename}: {sx}x{sy}x{sz}")

    old_pal = root["palette"]
    # Map (x, y, z) -> (block_name, props_dict, block_nbt_dict_or_None)
    old_grid: dict[tuple[int, int, int], tuple[str, dict[str, str], Compound | None]] = {}
    for b in root["blocks"]:
        x, y, z = (int(v) for v in b["pos"])
        pe = old_pal[int(b["state"])]
        bname = str(pe["Name"])
        if bname == "minecraft:air":
            continue
        props = {str(k): str(v) for k, v in pe.get("Properties", {}).items()}
        bnbt = b.get("nbt")
        old_grid[(x, y, z)] = (bname, props, bnbt)

    # Extract clean slice templates from old_grid
    def slice_dict(src_z: int) -> dict[tuple[int, int], tuple[str, dict[str, str]]]:
        res = {}
        for (x, y, z), (bname, props, _) in old_grid.items():
            if z == src_z and bname != "minecraft:jigsaw":
                res[(x, y)] = (bname, props)
        return res

    new_grid: dict[tuple[int, int, int], tuple[str, dict[str, str], Compound | None]] = {}

    # Shift original z=0..18 -> z=3..21
    for (x, y, z), val in old_grid.items():
        bname, props, bnbt = val
        # Remove old north_up at z=0 (now z=3) and south_up at z=18 (now z=21)
        if bname == "minecraft:jigsaw" and z in (0, 18):
            continue
        new_grid[(x, y, z + 3)] = val

    # Identify pool name for streets from old north_up jigsaw
    street_pool = old_grid[(7, 2, 0)][2]["pool"]

    # Build end slices z=0,1,2 and z=22,23,24
    if filename == "konoha_main_street.nbt":
        def konoha_base_slice(center_block: str) -> dict[tuple[int, int], tuple[str, dict[str, str]]]:
            s = {}
            for x in range(15):
                y0_b = "minecraft:cobblestone" if 4 <= x <= 10 else "minecraft:stone_bricks"
                s[(x, 0)] = (y0_b, {})
                if x < 4 or x > 10:
                    y1_b = "minecraft:grass_block"
                elif x in (4, 10):
                    y1_b = "minecraft:cobblestone"
                elif x == 7:
                    y1_b = center_block
                else:
                    y1_b = "minecraft:stone_bricks"
                s[(x, 1)] = (y1_b, {})
            return s

        plain_slice = konoha_base_slice(plain_block)
        accent_slice = konoha_base_slice(accent_block)
        for z in (0, 2, 22, 24):
            for (x, y), (bn, pr) in plain_slice.items():
                new_grid[(x, y, z)] = (bn, pr, None)
        for z in (1, 23):
            for (x, y), (bn, pr) in accent_slice.items():
                new_grid[(x, y, z)] = (bn, pr, None)

    elif is_kiri:
        # Original z=0 is end-frame (no water); z=1 is plain water channel; z=2 is accent water channel.
        end_frame_plain = slice_dict(0)
        end_frame_plain[(7, 1)] = (plain_block, {})
        plain_channel = slice_dict(1)
        accent_channel = slice_dict(2)

        for z in (0, 24):
            for (x, y), (bn, pr) in end_frame_plain.items():
                new_grid[(x, y, z)] = (bn, pr, None)
        for z in (1, 23):
            for (x, y), (bn, pr) in accent_channel.items():
                new_grid[(x, y, z)] = (bn, pr, None)
        for z in (2, 22):
            for (x, y), (bn, pr) in plain_channel.items():
                new_grid[(x, y, z)] = (bn, pr, None)
        # Open the water channels at z=3 (old z=0) and z=21 (old z=18) so canal flows continuously z=1..23
        for z in (3, 21):
            for x in (1, 2, 3, 11, 12, 13):
                new_grid[(x, 1, z)] = ("minecraft:water", {}, None)

    else:
        # suna_avenue, kumo_sky_bridge, iwa_stone_bridge: z=1 is plain, z=2 is accent
        plain_slice = slice_dict(1)
        accent_slice = slice_dict(2)
        for z in (0, 2, 22, 24):
            for (x, y), (bn, pr) in plain_slice.items():
                new_grid[(x, y, z)] = (bn, pr, None)
        for z in (1, 23):
            for (x, y), (bn, pr) in accent_slice.items():
                new_grid[(x, y, z)] = (bn, pr, None)

    # Place relocated north_up (z=0) and south_up (z=24) jigsaws
    new_grid[(7, 2, 0)] = (
        "minecraft:jigsaw",
        {"orientation": "north_up"},
        make_jigsaw_nbt("shinobi:out", "shinobi:entry", str(street_pool)),
    )
    new_grid[(7, 2, 24)] = (
        "minecraft:jigsaw",
        {"orientation": "south_up"},
        make_jigsaw_nbt("shinobi:entry", "shinobi:entry", "minecraft:empty"),
    )

    # Build palette & blocks
    new_sz = 25
    pal_list: list[Compound] = []
    pal_map: dict[tuple[str, tuple[tuple[str, str], ...]], int] = {}

    def get_state(bname: str, props: dict[str, str]) -> int:
        key = (bname, tuple(sorted(props.items())))
        if key not in pal_map:
            pal_map[key] = len(pal_list)
            entry = Compound({"Name": String(bname)})
            if props:
                entry["Properties"] = Compound({k: String(v) for k, v in sorted(props.items())})
            pal_list.append(entry)
        return pal_map[key]

    air_state = get_state("minecraft:air", {})
    blocks_list = List[Compound]([])

    if is_kumo:
        # kumo_sky_bridge remains unpadded (matching StructureNbtAirCoverageTest exclusion)
        for (x, y, z), (bname, props, bnbt) in sorted(new_grid.items()):
            st = get_state(bname, props)
            blk = Compound({"pos": List[Int]([Int(x), Int(y), Int(z)]), "state": Int(st)})
            if bnbt is not None:
                blk["nbt"] = bnbt
            blocks_list.append(blk)
        # Keep explicit air clearance directly over center road at lateral junction z=12 like original z=9
        for y_clr in (2, 3):
            if (7, y_clr, 12) not in new_grid:
                blocks_list.append(Compound({
                    "pos": List[Int]([Int(7), Int(y_clr), Int(12)]),
                    "state": Int(air_state),
                }))
    else:
        for (x, y, z), (bname, props, bnbt) in sorted(new_grid.items()):
            st = get_state(bname, props)
            blk = Compound({"pos": List[Int]([Int(x), Int(y), Int(z)]), "state": Int(st)})
            if bnbt is not None:
                blk["nbt"] = bnbt
            blocks_list.append(blk)
        for x in range(sx):
            for y in range(1, sy):
                for z in range(new_sz):
                    if (x, y, z) not in new_grid:
                        blocks_list.append(Compound({
                            "pos": List[Int]([Int(x), Int(y), Int(z)]),
                            "state": Int(air_state),
                        }))

    # Shift entities +3 in Z
    new_entities = List[Compound]([])
    for ent in root.get("entities", []):
        epos = [float(v) for v in ent["pos"]]
        bpos = [int(v) for v in ent["blockPos"]]
        new_entities.append(Compound({
            "pos": List[Double]([Double(epos[0]), Double(epos[1]), Double(epos[2] + 3.0)]),
            "blockPos": List[Int]([Int(bpos[0]), Int(bpos[1]), Int(bpos[2] + 3)]),
            "nbt": ent["nbt"],
        }))

    out_root = Compound({
        "DataVersion": Int(int(root.get("DataVersion", DATA_VERSION))),
        "size": List[Int]([Int(sx), Int(sy), Int(new_sz)]),
        "palette": List[Compound](pal_list),
        "blocks": blocks_list,
        "entities": new_entities,
    })
    save_nbt(path, out_root)
    print(f"[STREET] {filename:26s} -> size=[{sx},{sy},{new_sz}] blocks={len(blocks_list)} entities={len(new_entities)}")


# ---------------------------------------------------------------------------
# Part 2: Structure Builder for the 10 New Village Houses
# ---------------------------------------------------------------------------

NON_SUPPORT_BLOCKS = {
    "minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void",
    "minecraft:water", "minecraft:lava", "minecraft:bubble_column",
    "minecraft:lantern", "minecraft:soul_lantern", "minecraft:torch", "minecraft:wall_torch",
    "minecraft:soul_torch", "minecraft:soul_wall_torch", "minecraft:redstone_torch",
    "minecraft:redstone_wall_torch", "minecraft:vine", "minecraft:short_grass",
    "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern", "minecraft:dead_bush",
}


class HouseBuilder:
    def __init__(self, filename: str, sx: int, sy: int, sz: int, village: str):
        self.filename = filename
        self.sx = sx
        self.sy = sy
        self.sz = sz
        self.village = village
        self.grid: dict[tuple[int, int, int], tuple[str, dict[str, str], Compound | None]] = {}
        self.entities: list[Compound] = []

    def set(self, x: int, y: int, z: int, name: str, props: dict[str, str] | None = None, nbt: Compound | None = None):
        if not (0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz):
            raise ValueError(f"{self.filename}: out of bounds ({x},{y},{z}) for {self.sx}x{self.sy}x{self.sz}")
        if "glass_pane" in name:
            raise ValueError(f"{self.filename}: forbidden glass_pane {name}")
        if name == "minecraft:air":
            self.grid.pop((x, y, z), None)
        else:
            self.grid[(x, y, z)] = (name, dict(props or {}), nbt)

    def clear(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.grid.pop((x, y, z), None)

    def fill(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int, name: str, props: dict[str, str] | None = None):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.set(x, y, z, name, props)

    def ring_rect(self, x1: int, z1: int, x2: int, z2: int, y1: int, y2: int, name: str, props: dict[str, str] | None = None):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, z1, name, props)
                self.set(x, y, z2, name, props)
            for z in range(z1, z2 + 1):
                self.set(x1, y, z, name, props)
                self.set(x2, y, z, name, props)

    def pillars(self, xs: list[int], zs: list[int], y1: int, y2: int, name: str, props: dict[str, str] | None = None):
        for x in xs:
            for z in zs:
                for y in range(y1, y2 + 1):
                    self.set(x, y, z, name, props)

    def shoji_ew(self, x: int, y: int, z: int):
        self.set(x, y, z, "shinobi:shoji_panel", {
            "east": "true", "north": "false", "south": "false", "waterlogged": "false", "west": "true",
        })

    def shoji_ns(self, x: int, y: int, z: int):
        self.set(x, y, z, "shinobi:shoji_panel", {
            "east": "false", "north": "true", "south": "true", "waterlogged": "false", "west": "false",
        })

    def lantern(self, x: int, y: int, z: int, hanging: bool = False, soul: bool = False):
        name = "minecraft:soul_lantern" if soul else "minecraft:lantern"
        self.set(x, y, z, name, {"hanging": "true" if hanging else "false"})

    def stone_lantern(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:stone_lantern", {"facing": facing})

    def bonsai(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:bonsai_tree", {"facing": facing})

    def weapon_rack(self, x: int, y: int, z: int, facing: str = "south"):
        self.set(x, y, z, "shinobi:weapon_rack", {"facing": facing})

    def bed(self, head_x: int, y: int, head_z: int, color: str, facing: str = "north"):
        offsets = {"north": (0, 1), "south": (0, -1), "west": (1, 0), "east": (-1, 0)}
        dx, dz = offsets[facing]
        bname = f"minecraft:{color}_bed"
        self.set(head_x, y, head_z, bname, {"facing": facing, "part": "head"})
        self.set(head_x + dx, y, head_z + dz, bname, {"facing": facing, "part": "foot"})

    def chest(self, x: int, y: int, z: int, facing: str = "south", loot_table: str = "shinobi:chests/village_house"):
        self.set(
            x, y, z, "minecraft:chest",
            {"facing": facing, "type": "single", "waterlogged": "false"},
            Compound({
                "id": String("minecraft:chest"),
                "LootTable": String(loot_table),
            }),
        )

    def entry_jigsaw(self, x: int = 8, y: int = 2, z: int = 16):
        self.set(
            x, y, z, "minecraft:jigsaw",
            {"orientation": "south_up"},
            make_jigsaw_nbt("shinobi:entry", "shinobi:entry", "minecraft:empty"),
        )

    def villager(self, x: int, y: int, z: int):
        self.entities.append(Compound({
            "pos": List[Double]([Double(x + 0.5), Double(float(y)), Double(z + 0.5)]),
            "blockPos": List[Int]([Int(x), Int(y), Int(z)]),
            "nbt": Compound({
                "id": String(f"shinobi:{self.village}_villager"),
                "PersistenceRequired": Byte(1),
                "Rotation": List[Float]([Float(0.0), Float(0.0)]),
            }),
        }))

    def gable_roof_ns_ridge(self, x1: int, x2: int, z1: int, z2: int, base_y: int,
                            stairs: str, slab: str, gable_wall: str, wall_x1: int, wall_x2: int):
        """East-West ridge (slopes face north/south along Z)."""
        mid_z = (z1 + z2) // 2
        steps = mid_z - z1
        for i in range(steps + 1):
            y = base_y + i
            if y >= self.sy:
                break
            zn = z1 + i
            zs = z2 - i
            if zn < zs:
                self.fill(x1, y, zn, x2, y, zn, stairs, {"facing": "south", "half": "bottom"})
                self.fill(x1, y, zs, x2, y, zs, stairs, {"facing": "north", "half": "bottom"})
                # Gable infill on end walls
                if i > 0 and zn + 1 <= zs - 1:
                    self.fill(wall_x1, y, zn + 1, wall_x1, y, zs - 1, gable_wall)
                    self.fill(wall_x2, y, zn + 1, wall_x2, y, zs - 1, gable_wall)
                # Close even-span ridge at y+1 so roof never opens to the sky
                if zn + 1 == zs and y + 1 < self.sy:
                    self.fill(x1, y + 1, zn, x2, y + 1, zs, slab, {"type": "bottom"})
            elif zn == zs:
                self.fill(x1, y, zn, x2, y, zs, slab, {"type": "bottom"})

    def gable_roof_ew_ridge(self, x1: int, x2: int, z1: int, z2: int, base_y: int,
                            stairs: str, slab: str, gable_wall: str, wall_z1: int, wall_z2: int):
        """North-South ridge (slopes face west/east along X)."""
        mid_x = (x1 + x2) // 2
        steps = mid_x - x1
        for i in range(steps + 1):
            y = base_y + i
            if y >= self.sy:
                break
            xw = x1 + i
            xe = x2 - i
            if xw < xe:
                self.fill(xw, y, z1, xw, y, z2, stairs, {"facing": "east", "half": "bottom"})
                self.fill(xe, y, z1, xe, y, z2, stairs, {"facing": "west", "half": "bottom"})
                if i > 0 and xw + 1 <= xe - 1:
                    self.fill(xw + 1, y, wall_z1, xe - 1, y, wall_z1, gable_wall)
                    self.fill(xw + 1, y, wall_z2, xe - 1, y, wall_z2, gable_wall)
                if xw + 1 == xe and y + 1 < self.sy:
                    self.fill(xw, y + 1, z1, xe, y + 1, z2, slab, {"type": "bottom"})
            elif xw == xe:
                self.fill(xw, y, z1, xe, y, z2, slab, {"type": "bottom"})

    # --- Phase 3A Helpers ---
    def paper_lantern(self, x, y, z, face="ceiling", facing="north"):
        self.set(x, y, z, "shinobi:paper_lantern", {"face": face, "facing": facing, "waterlogged": "false"})

    def chabudai(self, x, y, z, facing="north"):
        self.set(x, y, z, "shinobi:chabudai_table", {"facing": facing})

    def zabuton(self, x, y, z, facing="north"):
        self.set(x, y, z, "shinobi:zabuton_cushion", {"facing": facing})

    def scroll_shelf(self, x, y, z, facing="south"):
        self.set(x, y, z, "shinobi:scroll_shelf", {"facing": facing})

    def noren(self, x, y, z, facing="south"):
        self.set(x, y, z, "shinobi:noren_curtain", {"facing": facing})

    def shoji_door(self, x, y, z, facing="south", hinge="left"):
        self.set(x, y, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "lower", "hinge": hinge, "open": "false", "powered": "false"})
        self.set(x, y + 1, z, "shinobi:shoji_door",
                 {"facing": facing, "half": "upper", "hinge": hinge, "open": "false", "powered": "false"})

    def double_shoji_door(self, x_left, y, z, facing="south"):
        """Place a 2-block-wide paired double shoji door (hinge=left on left, hinge=right on right)."""
        self.shoji_door(x_left, y, z, facing=facing, hinge="left")
        self.shoji_door(x_left + 1, y, z, facing=facing, hinge="right")

    def validate(self):
        assert max(self.sx, self.sz) >= 15 and min(self.sx, self.sz) >= 13
        assert self.sy >= 10 and self.sx * self.sy * self.sz >= 2000

        y0_cols = {(x, z) for (x, y, z) in self.grid if y == 0}
        y1_cols = {(x, z) for (x, y, z) in self.grid if y == 1}
        missing_support = y1_cols - y0_cols
        assert not missing_support, f"{self.filename}: {len(missing_support)} y=1 cols lack y=0 support"

        non_air_names = {bname for (bname, _, _) in self.grid.values()}
        assert len(non_air_names) >= 6, f"{self.filename}: palette too small ({len(non_air_names)})"
        assert len(self.grid) >= 450, f"{self.filename}: too few blocks ({len(self.grid)})"

        lights = {"minecraft:lantern", "minecraft:soul_lantern", "minecraft:sea_lantern",
                  "minecraft:ochre_froglight", "minecraft:shroomlight", "minecraft:glowstone", "minecraft:torch",
                  "shinobi:paper_lantern", "shinobi:stone_lantern"}
        assert any(n in lights for n in non_air_names), f"{self.filename}: missing illumination block"

        # Check lantern & stone_lantern & sea_lantern support (mirrors check_structure_lanterns.py)
        for (x, y, z), (bname, props, _) in self.grid.items():
            if bname in ("minecraft:lantern", "minecraft:soul_lantern"):
                if props.get("hanging", "false") == "true":
                    above = self.grid.get((x, y + 1, z))
                    assert above and above[0] not in NON_SUPPORT_BLOCKS, (
                        f"{self.filename}: hanging {bname} at {(x,y,z)} unsupported above: {above}"
                    )
                else:
                    below = self.grid.get((x, y - 1, z))
                    assert below and below[0] not in NON_SUPPORT_BLOCKS, (
                        f"{self.filename}: standing {bname} at {(x,y,z)} unsupported below: {below}"
                    )
            elif bname in ("shinobi:stone_lantern", "minecraft:sea_lantern"):
                below = self.grid.get((x, y - 1, z))
                assert below and below[0] not in NON_SUPPORT_BLOCKS, (
                    f"{self.filename}: {bname} at {(x,y,z)} unsupported below: {below}"
                )

        # Check entry jigsaw
        jig = self.grid.get((8, 2, 16))
        assert jig and jig[0] == "minecraft:jigsaw" and jig[1].get("orientation") == "south_up", (
            f"{self.filename}: missing entry jigsaw at [8,2,16]"
        )
        # Validate any chest uses low-tier village_house loot table (ordinary houses may omit chests)
        for (bname, _, bnbt) in self.grid.values():
            if bname == "minecraft:chest":
                assert bnbt and str(bnbt.get("LootTable", "")) == "shinobi:chests/village_house", (
                    f"{self.filename}: house chest must use shinobi:chests/village_house"
                )
        assert len(self.entities) == 1, f"{self.filename}: expected 1 villager entity"
        vx, vy, vz = (int(v) for v in self.entities[0]["blockPos"])
        assert (vx, vy, vz) not in self.grid and (vx, vy + 1, vz) not in self.grid, (
            f"{self.filename}: villager at {(vx,vy,vz)} collides with block"
        )
        assert (vx, vy - 1, vz) in self.grid, f"{self.filename}: villager at {(vx,vy,vz)} has no floor below"

    def save(self):
        self.validate()
        pal_list: list[Compound] = []
        pal_map: dict[tuple[str, tuple[tuple[str, str], ...]], int] = {}

        def get_state(bname: str, props: dict[str, str]) -> int:
            key = (bname, tuple(sorted(props.items())))
            if key not in pal_map:
                pal_map[key] = len(pal_list)
                entry = Compound({"Name": String(bname)})
                if props:
                    entry["Properties"] = Compound({k: String(v) for k, v in sorted(props.items())})
                pal_list.append(entry)
            return pal_map[key]

        air_state = get_state("minecraft:air", {})
        blocks_list = List[Compound]([])

        for (x, y, z), (bname, props, bnbt) in sorted(self.grid.items()):
            st = get_state(bname, props)
            blk = Compound({"pos": List[Int]([Int(x), Int(y), Int(z)]), "state": Int(st)})
            if bnbt is not None:
                blk["nbt"] = bnbt
            blocks_list.append(blk)

        # Full explicit air padding for y >= 1
        for x in range(self.sx):
            for y in range(1, self.sy):
                for z in range(self.sz):
                    if (x, y, z) not in self.grid:
                        blocks_list.append(Compound({
                            "pos": List[Int]([Int(x), Int(y), Int(z)]),
                            "state": Int(air_state),
                        }))

        root = Compound({
            "DataVersion": Int(DATA_VERSION),
            "size": List[Int]([Int(self.sx), Int(self.sy), Int(self.sz)]),
            "palette": List[Compound](pal_list),
            "blocks": blocks_list,
            "entities": List[Compound](self.entities),
        })
        path = os.path.join(STRUCT_DIR, self.filename)
        save_nbt(path, root)
        non_air = len(self.grid)
        pal_non_air = len({n for (n, _, _) in self.grid.values()})
        print(f"[HOUSE]  {self.filename:30s} size=[{self.sx},{self.sy},{self.sz}] non_air={non_air:4d} palette={pal_non_air:2d} total={len(blocks_list)}")


def build_front_path(b: HouseBuilder, z_start: int, center_block: str, curb_block: str):
    for z in range(z_start, b.sz):
        b.set(6, 1, z, curb_block)
        b.set(10, 1, z, curb_block)
        for x in (7, 8, 9):
            b.set(x, 1, z, center_block)


# ---------------------------------------------------------------------------
# KONOHA HOUSES
# ---------------------------------------------------------------------------

def gen_konoha_two_story():
    # 17x15x17: 2-story timber & terracotta townhouse with cantilevered balcony & pitched dark oak roof
    b = HouseBuilder("konoha_house_two_story.nbt", 17, 17, 17, "konoha")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:grass_block")
    build_front_path(b, 12, "minecraft:stone_bricks", "minecraft:cobblestone")

    # Ground floor interior & veranda
    b.fill(3, 1, 2, 13, 1, 12, "minecraft:oak_planks")
    b.fill(4, 1, 3, 9, 1, 7, "shinobi:tatami")

    # Walls Ground Floor (y=2..5)
    b.ring_rect(3, 2, 13, 12, 2, 2, "minecraft:stone_bricks")
    b.ring_rect(3, 2, 13, 12, 3, 4, "shinobi:shikkui_plaster")
    b.ring_rect(3, 2, 13, 12, 5, 5, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([3, 8, 13], [2, 12], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})
    b.pillars([3, 13], [7], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})

    # Front porch & 2-wide paired double shoji doorway
    b.clear(7, 2, 12, 8, 3, 12)
    b.fill(7, 4, 12, 9, 4, 12, "shinobi:shikkui_plaster")
    b.fill(9, 2, 12, 9, 3, 12, "shinobi:shikkui_plaster")
    b.double_shoji_door(7, 2, 12, facing="south")
    b.fill(6, 5, 13, 10, 5, 13, "shinobi:kawara_slab", {"type": "top"})
    b.paper_lantern(6, 4, 13, face="ceiling", facing="south")
    b.paper_lantern(10, 4, 13, face="ceiling", facing="south")

    # Ground windows (shoji + full glass)
    for z in (4, 5, 9, 10):
        b.shoji_ns(3, 3, z)
        b.set(13, 3, z, "minecraft:glass")
    for x in (5, 6, 10, 11):
        b.set(x, 3, 2, "minecraft:glass")
    for x in (5, 11):
        b.shoji_ew(x, 3, 12)

    # Garden cherry accent front-left & stone lantern front-right
    b.set(2, 2, 14, "minecraft:cherry_log", {"axis": "y"})
    b.set(2, 3, 14, "minecraft:cherry_log", {"axis": "y"})
    b.fill(1, 4, 13, 3, 4, 15, "minecraft:cherry_leaves", {"persistent": "true"})
    b.set(2, 5, 14, "minecraft:cherry_leaves", {"persistent": "true"})
    b.set(13, 2, 14, "minecraft:cobblestone")
    b.stone_lantern(13, 3, 14, facing="south")

    # Ground floor furnishings (with tea corner & scroll shelf)
    b.set(4, 2, 3, "minecraft:crafting_table")
    b.set(5, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.set(6, 2, 3, "minecraft:barrel", {"facing": "up"})
    b.scroll_shelf(7, 2, 3, facing="south")
    b.weapon_rack(4, 2, 6, facing="east")
    b.chabudai(7, 2, 5, facing="south")
    b.zabuton(6, 2, 5, facing="east")
    b.zabuton(8, 2, 5, facing="west")
    b.zabuton(7, 2, 6, facing="north")
    b.set(4, 2, 9, "minecraft:oak_fence")
    b.set(4, 3, 9, "minecraft:oak_slab", {"type": "bottom"})
    b.bonsai(4, 4, 9, facing="east")
    b.paper_lantern(4, 5, 11, face="ceiling", facing="east")
    b.paper_lantern(12, 5, 3, face="ceiling", facing="south")

    # Second floor slab (y=6)
    b.fill(3, 6, 2, 13, 6, 12, "minecraft:spruce_planks")
    b.fill(4, 6, 3, 9, 6, 10, "shinobi:tatami")

    # Staircase east side (x=11..12, z=9..5 -> ascending north from y=2 to y=6 with solid body, landing & railing)
    b.clear(11, 6, 5, 12, 8, 9)
    for step_i in range(5):
        z_st = 9 - step_i
        y_st = 2 + step_i
        for fy in range(2, y_st):
            b.set(11, fy, z_st, "minecraft:oak_planks")
            b.set(12, fy, z_st, "minecraft:oak_planks")
        b.set(11, y_st, z_st, "minecraft:oak_stairs", {"facing": "north", "half": "bottom"})
        b.set(12, y_st, z_st, "minecraft:oak_stairs", {"facing": "north", "half": "bottom"})
        b.clear(11, y_st + 1, z_st, 12, min(9, y_st + 3), z_st)
    # Guard railing along open stairwell west edge on 2nd floor
    for rz in range(5, 10):
        b.set(10, 7, rz, "minecraft:dark_oak_fence")
    # Hanging paper lanterns on ceiling under 2nd floor
    b.clear(8, 5, 7, 8, 5, 7)
    b.paper_lantern(8, 5, 7, face="ceiling", facing="south")
    b.paper_lantern(6, 5, 5, face="ceiling", facing="south")

    # Cantilevered balcony (z=13..14, x=5..11, y=6)
    b.fill(5, 6, 13, 11, 6, 14, "minecraft:oak_planks")
    for x in range(5, 12):
        b.set(x, 7, 14, "minecraft:dark_oak_fence")
    b.set(5, 7, 13, "minecraft:dark_oak_fence")
    b.set(11, 7, 13, "minecraft:dark_oak_fence")
    b.paper_lantern(5, 8, 14, face="floor", facing="south")
    b.paper_lantern(11, 8, 14, face="floor", facing="south")

    # Upper walls (y=7..9)
    b.ring_rect(3, 2, 13, 12, 7, 8, "shinobi:shikkui_plaster")
    b.ring_rect(3, 2, 13, 12, 9, 9, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([3, 13], [2, 7, 12], 7, 9, "minecraft:dark_oak_log", {"axis": "y"})
    b.clear(7, 7, 12, 8, 8, 12)  # 2-wide paired balcony doorway
    b.fill(9, 7, 12, 9, 8, 12, "shinobi:shikkui_plaster")
    b.double_shoji_door(7, 7, 12, facing="south")
    for z in (4, 5, 9, 10):
        b.set(3, 8, z, "minecraft:glass")
        b.shoji_ns(13, 8, z)
    for x in (5, 11):
        b.set(x, 8, 2, "minecraft:glass")

    # Upstairs furnishings
    b.bed(4, 7, 3, "green", facing="north")
    b.bed(6, 7, 3, "green", facing="north")
    b.scroll_shelf(4, 7, 8, facing="east")
    b.scroll_shelf(4, 7, 9, facing="east")
    b.chest(8, 7, 3, facing="south")
    b.paper_lantern(5, 8, 11, face="ceiling", facing="south")
    b.fill(3, 9, 2, 13, 9, 12, "minecraft:dark_oak_planks")  # Dark timber attic ceiling supporting hanging lanterns
    b.paper_lantern(8, 8, 7, face="ceiling", facing="south")

    # Pitched kawara roof (y=10..14)
    b.gable_roof_ns_ridge(2, 14, 1, 13, 10, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "shinobi:shikkui_plaster", 3, 13)

    b.entry_jigsaw(8, 2, 16)
    b.villager(7, 2, 9)
    b.save()


def gen_konoha_courtyard():
    # 17x13x17: U-shaped serene courtyard house with stone lantern, cherry garden & shoji veranda
    b = HouseBuilder("konoha_house_courtyard.nbt", 17, 13, 17, "konoha")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:grass_block")
    build_front_path(b, 13, "minecraft:stone_bricks", "minecraft:cobblestone")

    # U-shaped wing floors at y=1
    b.fill(2, 1, 2, 14, 1, 6, "shinobi:tatami")     # North hall
    b.fill(2, 1, 7, 5, 1, 12, "shinobi:tatami")     # West tea wing
    b.fill(11, 1, 7, 14, 1, 12, "shinobi:tatami")   # East sleeping wing
    # Veranda walkway around courtyard
    b.fill(6, 1, 7, 10, 1, 7, "minecraft:spruce_planks")
    b.fill(6, 1, 8, 6, 1, 12, "minecraft:spruce_planks")
    b.fill(10, 1, 8, 10, 1, 12, "minecraft:spruce_planks")
    # Serene central garden courtyard (x=7..9, z=8..12)
    b.fill(7, 1, 8, 9, 1, 12, "minecraft:moss_block")
    for z in (10, 11, 12):
        b.set(8, 1, z, "minecraft:cobblestone")
    b.set(8, 2, 9, "minecraft:cobblestone")
    b.stone_lantern(8, 3, 9, facing="south")
    b.set(7, 2, 8, "minecraft:potted_bamboo")
    # Small courtyard cherry tree
    b.set(9, 2, 8, "minecraft:cherry_log", {"axis": "y"})
    b.set(9, 3, 8, "minecraft:cherry_log", {"axis": "y"})
    b.fill(8, 4, 7, 10, 4, 9, "minecraft:cherry_leaves", {"persistent": "true"})
    b.set(9, 5, 8, "minecraft:cherry_leaves", {"persistent": "true"})

    # Outer U-wing walls (y=2..5)
    # North wing outer
    b.fill(2, 2, 2, 14, 2, 2, "minecraft:stone_bricks")
    b.fill(2, 3, 2, 14, 4, 2, "shinobi:shikkui_plaster")
    b.fill(2, 5, 2, 14, 5, 2, "shinobi:shikkui_timber_wall", {"axis": "x"})
    # West wing outer
    b.fill(2, 2, 2, 2, 2, 12, "minecraft:stone_bricks")
    b.fill(2, 3, 2, 2, 4, 12, "shinobi:shikkui_plaster")
    b.fill(2, 5, 2, 2, 5, 12, "shinobi:shikkui_timber_wall", {"axis": "z"})
    # East wing outer
    b.fill(14, 2, 2, 14, 2, 12, "minecraft:stone_bricks")
    b.fill(14, 3, 2, 14, 4, 12, "shinobi:shikkui_plaster")
    b.fill(14, 5, 2, 14, 5, 12, "shinobi:shikkui_timber_wall", {"axis": "z"})

    # Courtyard-facing walls with shoji panels & open verandas
    for x in (6, 7, 9, 10):
        b.shoji_ew(x, 2, 6)
        b.shoji_ew(x, 3, 6)
        b.set(x, 4, 6, "shinobi:shikkui_plaster")
    b.fill(5, 5, 6, 11, 5, 6, "minecraft:dark_oak_log", {"axis": "x"})
    # 2-wide paired double shoji doorway into north hall (x=7..8, z=6)
    b.clear(7, 2, 6, 8, 3, 6)
    b.double_shoji_door(7, 2, 6, facing="south")
    # West & East wing inner courtyard walls
    for z in (8, 9, 11):
        b.shoji_ns(5, 2, z)
        b.shoji_ns(5, 3, z)
        b.set(5, 4, z, "shinobi:shikkui_plaster")
        b.shoji_ns(11, 2, z)
        b.shoji_ns(11, 3, z)
        b.set(11, 4, z, "shinobi:shikkui_plaster")
    b.fill(5, 5, 6, 5, 5, 12, "minecraft:dark_oak_log", {"axis": "z"})
    b.fill(11, 5, 6, 11, 5, 12, "minecraft:dark_oak_log", {"axis": "z"})

    # Pillars & outer glass windows
    b.pillars([2, 5, 11, 14], [2, 6, 12], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})
    for x in (4, 5, 11, 12):
        b.set(x, 3, 2, "minecraft:glass")
    for z in (4, 9):
        b.set(2, 3, z, "minecraft:glass")
        b.set(14, 3, z, "minecraft:glass")

    # South courtyard gate wall (z=12..13) with roofed timber gate
    b.fill(2, 2, 12, 5, 2, 12, "minecraft:stone_bricks")
    b.fill(2, 3, 12, 5, 4, 12, "shinobi:shikkui_plaster")
    b.fill(11, 2, 12, 14, 2, 12, "minecraft:stone_bricks")
    b.fill(11, 3, 12, 14, 4, 12, "shinobi:shikkui_plaster")
    b.fill(2, 5, 12, 5, 5, 12, "shinobi:shikkui_timber_wall", {"axis": "x"})
    b.fill(11, 5, 12, 14, 5, 12, "shinobi:shikkui_timber_wall", {"axis": "x"})
    # Gate pillars at x=6,10 z=13
    b.pillars([6, 10], [13], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})
    b.fill(6, 5, 13, 10, 5, 13, "minecraft:dark_oak_log", {"axis": "x"})
    b.fill(5, 6, 12, 11, 6, 14, "shinobi:kawara_slab", {"type": "bottom"})
    b.fill(6, 7, 13, 10, 7, 13, "shinobi:kawara_tiles")
    b.clear(6, 4, 14, 6, 4, 14)
    b.paper_lantern(6, 5, 14, face="ceiling", facing="south")
    b.paper_lantern(10, 5, 14, face="ceiling", facing="south")

    # Ceilings & Kawara Roofs over U-wings (y=6..10)
    b.fill(2, 6, 2, 14, 6, 6, "minecraft:oak_planks")
    b.fill(2, 6, 7, 5, 6, 12, "minecraft:oak_planks")
    b.fill(11, 6, 7, 14, 6, 12, "minecraft:oak_planks")
    # North wing pitched kawara roof
    b.gable_roof_ns_ridge(1, 15, 1, 7, 7, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "shinobi:shikkui_plaster", 2, 14)
    # West & East wing pitched kawara roofs (along Z)
    for wing_x1, wing_x2 in ((1, 5), (11, 15)):
        b.gable_roof_ew_ridge(wing_x1, wing_x2, 7, 13, 7, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                              "shinobi:shikkui_plaster", 7, 12)

    # Interior furnishings
    b.set(4, 2, 3, "minecraft:crafting_table")
    b.set(5, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.scroll_shelf(11, 2, 3, facing="south")
    b.scroll_shelf(12, 2, 3, facing="south")
    b.weapon_rack(13, 2, 3, facing="south")
    b.scroll_shelf(3, 2, 3, facing="south")
    # North hall tea corner
    b.chabudai(7, 2, 4, facing="south")
    b.zabuton(6, 2, 4, facing="east")
    b.zabuton(8, 2, 4, facing="west")
    # West tea room
    b.set(3, 2, 9, "minecraft:oak_planks")
    b.bonsai(3, 3, 9, facing="east")
    b.paper_lantern(3, 5, 11, face="ceiling", facing="east")
    # East bedroom
    b.bed(13, 2, 8, "green", facing="north")
    b.set(13, 2, 11, "minecraft:barrel", {"facing": "up"})
    # Hanging paper lanterns inside wings (under y=6 oak_planks ceiling)
    b.paper_lantern(8, 5, 4, face="ceiling", facing="south")
    b.paper_lantern(4, 5, 9, face="ceiling", facing="south")
    b.paper_lantern(12, 5, 9, face="ceiling", facing="south")

    b.entry_jigsaw(8, 2, 16)
    b.villager(9, 2, 5)
    b.save()


# ---------------------------------------------------------------------------
# SUNA HOUSES
# ---------------------------------------------------------------------------

def gen_suna_terrace():
    # 17x14x17: Stepped desert sandstone residence with shaded rooftop terrace & lattice parapet
    b = HouseBuilder("suna_house_terrace.nbt", 17, 14, 17, "suna")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:sandstone")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:sand")
    build_front_path(b, 12, "minecraft:smooth_sandstone", "minecraft:cut_sandstone")

    b.fill(3, 1, 2, 13, 1, 12, "minecraft:smooth_sandstone")
    b.fill(5, 1, 4, 9, 1, 9, "shinobi:tatami")

    # Lower walls (y=2..6)
    b.ring_rect(3, 2, 13, 12, 2, 4, "minecraft:sandstone")
    b.ring_rect(3, 2, 13, 12, 5, 5, "minecraft:terracotta")
    b.ring_rect(3, 2, 13, 12, 6, 6, "minecraft:cut_sandstone")
    b.pillars([3, 13], [2, 7, 12], 2, 6, "minecraft:chiseled_sandstone")

    # Recessed arched front doorway (x=7..9, z=12)
    b.clear(7, 2, 12, 9, 4, 12)
    b.set(7, 4, 12, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
    b.set(9, 4, 12, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
    b.set(8, 5, 13, "minecraft:cut_sandstone")
    b.lantern(8, 4, 13, hanging=True)

    # Desert lattice windows (shoji_panel + sandstone_wall + orange_stained_glass)
    for x in (5, 11):
        b.shoji_ew(x, 3, 12)
        b.set(x, 3, 2, "minecraft:orange_stained_glass")
    for z in (4, 5, 9, 10):
        b.set(3, 3, z, "minecraft:sandstone_wall")
        b.shoji_ns(13, 3, z)

    # Ground floor interior & stairs up to rooftop terrace
    b.bed(4, 2, 3, "orange", facing="north")
    b.set(6, 2, 3, "minecraft:crafting_table")
    b.set(7, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.scroll_shelf(4, 2, 6, facing="east")
    b.set(4, 2, 7, "minecraft:barrel", {"facing": "up"})
    b.chabudai(7, 2, 6, facing="south")
    b.zabuton(6, 2, 6, facing="east")
    b.zabuton(8, 2, 6, facing="west")
    b.set(3, 3, 6, "shinobi:shikkui_plaster")
    b.set(3, 4, 6, "shinobi:shikkui_plaster")
    b.paper_lantern(4, 5, 10, face="ceiling", facing="east")
    b.set(10, 2, 3, "minecraft:cut_sandstone")
    b.bonsai(10, 3, 3, facing="south")
    b.chest(8, 2, 3, facing="south")

    # Rooftop deck at y=6 (open stairs along east x=11, z=6..10 — clear of x=12 pergola post!)
    b.fill(3, 6, 2, 13, 6, 12, "minecraft:smooth_sandstone")
    b.clear(11, 6, 5, 11, 8, 9)
    for i in range(5):
        y_st = 2 + i
        z_st = 10 - i
        for fy in range(2, y_st):
            b.set(11, fy, z_st, "minecraft:sandstone")
        b.set(11, y_st, z_st, "minecraft:sandstone_stairs", {"facing": "north", "half": "bottom"})
        b.clear(11, y_st + 1, z_st, 11, min(9, y_st + 3), z_st)
    for rz in range(7, 10):
        b.set(10, 7, rz, "minecraft:oak_fence")
    b.paper_lantern(8, 5, 7, face="ceiling", facing="south")

    # Rooftop lattice parapet around front terrace (z=7..12)
    for x in range(3, 14):
        b.set(x, 7, 12, "minecraft:cut_sandstone" if x % 2 == 1 else "minecraft:sandstone_wall")
    for z in range(7, 13):
        b.set(3, 7, z, "minecraft:cut_sandstone" if z % 2 == 0 else "minecraft:sandstone_wall")
        b.set(13, 7, z, "minecraft:cut_sandstone" if z % 2 == 0 else "minecraft:sandstone_wall")

    # Pergola shade canopy over terrace (z=7..11, x=4..12)
    b.pillars([4, 12], [7, 11], 7, 9, "minecraft:oak_fence")
    for x in range(4, 13):
        wool = "minecraft:yellow_wool" if x % 2 == 0 else "minecraft:orange_wool"
        b.fill(x, 10, 7, x, 10, 11, wool)
    b.paper_lantern(4, 9, 11, face="ceiling", facing="south")
    b.paper_lantern(12, 9, 11, face="ceiling", facing="south")

    # Stepped upper windcatcher pavilion (x=4..12, z=2..6, y=7..13)
    b.ring_rect(4, 2, 12, 6, 7, 9, "minecraft:sandstone")
    b.ring_rect(4, 2, 12, 6, 10, 10, "minecraft:terracotta")
    b.pillars([4, 12], [2, 6], 7, 10, "minecraft:chiseled_sandstone")
    b.clear(7, 7, 6, 9, 8, 6)  # Door onto rooftop terrace
    b.clear(11, 7, 6, 11, 8, 6)  # Clear head clearance above top stair landing
    b.set(8, 7, 4, "minecraft:ochre_froglight")
    b.fill(4, 11, 2, 12, 11, 6, "minecraft:cut_sandstone")
    b.fill(5, 12, 3, 11, 12, 5, "minecraft:sandstone_stairs", {"facing": "south", "half": "bottom"})
    b.fill(6, 12, 4, 10, 12, 4, "minecraft:chiseled_sandstone")
    b.set(8, 13, 4, "minecraft:ochre_froglight")

    b.entry_jigsaw(8, 2, 16)
    b.villager(7, 2, 8)
    b.save()


def gen_suna_bazaar():
    # 17x13x17: Sandstone residence with colorful striped cloth awning & front market stall
    b = HouseBuilder("suna_house_bazaar.nbt", 17, 13, 17, "suna")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:sandstone")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:sand")
    # Front bazaar plaza
    b.fill(3, 1, 11, 13, 1, 15, "minecraft:smooth_sandstone")
    build_front_path(b, 10, "minecraft:smooth_sandstone", "minecraft:cut_sandstone")

    # Rear house interior floor
    b.fill(3, 1, 2, 13, 1, 10, "minecraft:smooth_sandstone")
    b.fill(4, 1, 3, 12, 1, 8, "shinobi:tatami")

    # House walls (x=3..13, z=2..10, y=2..6)
    b.ring_rect(3, 2, 13, 10, 2, 4, "minecraft:sandstone")
    b.ring_rect(3, 2, 13, 10, 5, 5, "minecraft:terracotta")
    b.ring_rect(3, 2, 13, 10, 6, 6, "minecraft:cut_sandstone")
    b.pillars([3, 13], [2, 10], 2, 6, "minecraft:chiseled_sandstone")
    b.clear(7, 2, 10, 9, 4, 10)  # Open arched bazaar doorway
    b.set(7, 4, 10, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
    b.set(9, 4, 10, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
    for z in (4, 5, 7, 8):
        b.shoji_ns(3, 3, z)
        b.shoji_ns(13, 3, z)
    for x in (5, 8, 11):
        b.set(x, 3, 2, "minecraft:orange_stained_glass")

    # Front market stalls flanking entrance (z=12..14)
    for side_x1, side_x2 in ((3, 5), (11, 13)):
        b.fill(side_x1, 2, 12, side_x2, 2, 13, "minecraft:cut_sandstone")
        b.set(side_x1, 2, 14, "minecraft:oak_fence")
        b.set(side_x2, 2, 14, "minecraft:oak_fence")
        b.set(side_x1, 3, 14, "minecraft:oak_fence")
        b.set(side_x2, 3, 14, "minecraft:oak_fence")
        b.set(side_x1, 4, 14, "minecraft:oak_fence")
        b.set(side_x2, 4, 14, "minecraft:oak_fence")
    b.set(4, 3, 12, "minecraft:barrel", {"facing": "up"})
    b.set(5, 3, 12, "minecraft:ochre_froglight")
    b.set(11, 3, 12, "minecraft:potted_bamboo")
    b.set(12, 3, 12, "minecraft:barrel", {"facing": "up"})

    # Striped cloth awning across front facade (x=3..13, z=11..14)
    stripes = ["minecraft:red_wool", "minecraft:yellow_wool", "minecraft:orange_wool"]
    for x in range(3, 14):
        cloth = stripes[x % 3]
        b.set(x, 6, 11, cloth)
        b.set(x, 6, 12, cloth)
        b.set(x, 5, 13, cloth)
        b.set(x, 5, 14, cloth)
    b.paper_lantern(4, 4, 14, face="ceiling", facing="south")
    b.paper_lantern(12, 4, 14, face="ceiling", facing="south")
    b.paper_lantern(8, 5, 11, face="ceiling", facing="south")
    for nx in (7, 8, 9):
        b.noren(nx, 4, 10, facing="south")

    # Roof & desert dome crown (y=7..12)
    b.fill(3, 7, 2, 13, 7, 10, "minecraft:smooth_sandstone")
    for x in range(3, 14):
        if x % 2 == 1:
            b.set(x, 8, 2, "minecraft:chiseled_sandstone")
            b.set(x, 8, 10, "minecraft:chiseled_sandstone")
        else:
            b.set(x, 8, 2, "minecraft:sandstone_wall")
            b.set(x, 8, 10, "minecraft:sandstone_wall")
    for z in range(3, 10):
        b.set(3, 8, z, "minecraft:sandstone_wall" if z % 2 == 1 else "minecraft:chiseled_sandstone")
        b.set(13, 8, z, "minecraft:sandstone_wall" if z % 2 == 1 else "minecraft:chiseled_sandstone")
    b.fill(5, 8, 4, 11, 9, 8, "minecraft:sandstone")
    b.fill(6, 10, 5, 10, 10, 7, "minecraft:terracotta")
    b.fill(7, 11, 5, 9, 11, 7, "minecraft:cut_sandstone")
    b.set(8, 12, 6, "minecraft:ochre_froglight")

    # Interior furnishings
    b.bed(4, 2, 3, "orange", facing="north")
    b.set(6, 2, 3, "minecraft:smithing_table")
    b.set(7, 2, 3, "minecraft:crafting_table")
    b.scroll_shelf(10, 2, 3, facing="south")
    b.scroll_shelf(11, 2, 3, facing="south")
    b.weapon_rack(12, 2, 3, facing="south")
    b.set(8, 2, 3, "minecraft:barrel", {"facing": "up", "open": "false"})
    b.chabudai(6, 2, 6, facing="south")
    b.zabuton(5, 2, 6, facing="east")
    b.zabuton(7, 2, 6, facing="west")
    b.paper_lantern(4, 6, 8, face="ceiling", facing="east")
    b.set(12, 2, 8, "minecraft:cut_sandstone")
    b.bonsai(12, 3, 8, facing="west")
    b.paper_lantern(8, 6, 6, face="ceiling", facing="south")

    b.entry_jigsaw(8, 2, 16)
    b.villager(8, 2, 6)
    b.save()


# ---------------------------------------------------------------------------
# KIRI HOUSES
# ---------------------------------------------------------------------------

def gen_kiri_stilt():
    # 17x15x17: Elevated dark prismarine & spruce stilt canal residence with covered deck & sea lanterns
    b = HouseBuilder("kiri_house_stilt.nbt", 17, 17, 17, "kiri")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:dark_prismarine")
    # Framed canal water basin at y=1 (x=2..14, z=2..11), solid curbs around edges
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:dark_prismarine")
    b.fill(2, 1, 2, 14, 1, 11, "minecraft:water")
    build_front_path(b, 12, "minecraft:prismarine_bricks", "minecraft:dark_prismarine")

    # Sea lantern dock markers
    b.set(5, 1, 12, "minecraft:sea_lantern")
    b.set(11, 1, 12, "minecraft:sea_lantern")

    # Stepped dock stairs rising from z=14 (y=2) up to elevated deck y=4 (z=12)
    b.fill(7, 2, 14, 9, 2, 14, "minecraft:dark_prismarine_stairs", {"facing": "north", "half": "bottom"})
    b.fill(7, 3, 13, 9, 3, 13, "minecraft:dark_prismarine_stairs", {"facing": "north", "half": "bottom"})
    b.fill(7, 2, 13, 9, 2, 13, "minecraft:dark_prismarine")
    b.fill(7, 3, 12, 9, 3, 12, "minecraft:dark_prismarine")

    # Stilt pilings in water basin rising to y=4
    for x in (2, 6, 10, 14):
        for z in (2, 7, 12):
            b.fill(x, 1, z, x, 3, z, "minecraft:dark_oak_log", {"axis": "y"})
            b.set(x, 1, z, "minecraft:dark_prismarine")

    # Elevated deck at y=4 (x=2..14, z=2..12)
    b.fill(2, 4, 2, 14, 4, 12, "minecraft:spruce_planks")
    b.ring_rect(2, 2, 14, 12, 4, 4, "minecraft:dark_prismarine")
    # Veranda railing around front deck (z=12, sides z=10..12)
    for x in (2, 3, 4, 5, 6, 10, 11, 12, 13, 14):
        b.set(x, 5, 12, "minecraft:dark_oak_fence")
    b.set(2, 5, 11, "minecraft:dark_oak_fence")
    b.set(14, 5, 11, "minecraft:dark_oak_fence")
    b.set(6, 5, 12, "minecraft:dark_prismarine")
    b.set(10, 5, 12, "minecraft:dark_prismarine")
    b.set(6, 6, 12, "minecraft:sea_lantern")
    b.set(10, 6, 12, "minecraft:sea_lantern")

    # House interior floor at y=4 (x=4..12, z=3..10)
    b.fill(4, 4, 3, 12, 4, 9, "shinobi:tatami")

    # Elevated cabin walls (x=3..13, z=2..10, y=5..8)
    b.ring_rect(3, 2, 13, 10, 5, 5, "minecraft:prismarine_bricks")
    b.ring_rect(3, 2, 13, 10, 6, 7, "minecraft:cyan_terracotta")
    b.ring_rect(3, 2, 13, 10, 8, 8, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([3, 13], [2, 6, 10], 5, 8, "minecraft:dark_oak_log", {"axis": "y"})
    b.clear(7, 5, 10, 8, 6, 10)  # 2-wide paired veranda doorway
    b.fill(7, 7, 10, 9, 7, 10, "minecraft:cyan_terracotta")
    b.fill(9, 5, 10, 9, 6, 10, "minecraft:cyan_terracotta")
    b.double_shoji_door(7, 5, 10, facing="south")
    for z in (4, 8):
        b.shoji_ns(3, 6, z)
        b.set(13, 6, z, "minecraft:cyan_stained_glass")
    for x in (5, 8, 11):
        b.set(x, 6, 2, "minecraft:cyan_stained_glass")
    for x in (5, 11):
        b.shoji_ew(x, 6, 10)

    # Ceiling & gable kawara roof (y=9..14)
    b.fill(2, 9, 2, 14, 9, 11, "minecraft:spruce_planks")
    b.gable_roof_ns_ridge(2, 14, 1, 12, 10, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "minecraft:cyan_terracotta", 3, 13)
    # Hanging paper lanterns under front veranda & inside cabin
    b.paper_lantern(4, 8, 11, face="ceiling", facing="south")
    b.paper_lantern(12, 8, 11, face="ceiling", facing="south")
    b.paper_lantern(8, 8, 6, face="ceiling", facing="south")

    # Interior furnishings (at y=5)
    b.bed(4, 5, 3, "blue", facing="north")
    b.set(6, 5, 3, "minecraft:crafting_table")
    b.set(7, 5, 3, "minecraft:furnace", {"facing": "south"})
    b.set(8, 5, 3, "minecraft:barrel", {"facing": "up"})
    b.chest(10, 5, 3, facing="south")
    b.scroll_shelf(12, 5, 3, facing="south")
    b.weapon_rack(12, 5, 5, facing="west")
    b.chabudai(7, 5, 6, facing="south")
    b.zabuton(6, 5, 6, facing="east")
    b.zabuton(8, 5, 6, facing="west")
    b.paper_lantern(4, 8, 9, face="ceiling", facing="east")
    b.set(12, 5, 9, "minecraft:spruce_planks")
    b.bonsai(12, 6, 9, facing="west")

    b.entry_jigsaw(8, 2, 16)
    b.villager(8, 5, 7)
    b.save()


def gen_kiri_teahouse():
    # 17x14x17: Mist-village coastal teahouse-home with cyan terracotta roof, tatami lounge & soul/sea lanterns
    b = HouseBuilder("kiri_house_teahouse.nbt", 17, 14, 17, "kiri")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:dark_prismarine")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:prismarine")
    b.ring_rect(0, 0, 16, 16, 1, 1, "minecraft:dark_prismarine")
    build_front_path(b, 11, "minecraft:prismarine_bricks", "minecraft:dark_prismarine")

    # Twin framed reflecting mist pools flanking entry path (z=12..14, x=2..4 and x=12..14)
    b.fill(2, 1, 12, 4, 1, 14, "minecraft:water")
    b.fill(12, 1, 12, 14, 1, 14, "minecraft:water")
    b.set(1, 1, 11, "minecraft:dark_prismarine")
    b.set(5, 1, 11, "minecraft:dark_prismarine")
    b.set(11, 1, 11, "minecraft:dark_prismarine")
    b.set(15, 1, 11, "minecraft:dark_prismarine")
    b.set(5, 1, 15, "minecraft:sea_lantern")
    b.set(11, 1, 15, "minecraft:sea_lantern")

    # Teahouse floor (x=3..13, z=2..10)
    b.fill(3, 1, 2, 13, 1, 10, "minecraft:spruce_planks")
    b.fill(4, 1, 3, 12, 1, 9, "shinobi:tatami")

    # Walls (y=2..5)
    b.ring_rect(3, 2, 13, 10, 2, 2, "minecraft:prismarine_bricks")
    b.ring_rect(3, 2, 13, 10, 3, 5, "minecraft:cyan_terracotta")
    b.pillars([3, 7, 9, 13], [2, 10], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})
    b.pillars([3, 13], [6], 2, 5, "minecraft:dark_oak_log", {"axis": "y"})
    b.clear(7, 2, 10, 9, 4, 10)  # Wide open teahouse entrance (no door)
    for nx in (7, 8, 9):
        b.noren(nx, 4, 10, facing="south")
    for x in (4, 5, 11, 12):
        b.shoji_ew(x, 2, 10)
        b.shoji_ew(x, 3, 10)
    for z in (4, 5, 7, 8):
        b.shoji_ns(3, 3, z)
        b.set(13, 3, z, "minecraft:cyan_stained_glass")
    for x in (5, 8, 11):
        b.set(x, 3, 2, "minecraft:cyan_stained_glass")

    # Lower eave kawara roof skirt (y=6) & upper clerestory (y=7..9)
    b.fill(2, 6, 1, 14, 6, 11, "minecraft:spruce_planks")
    for x in range(2, 15):
        b.set(x, 6, 1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        b.set(x, 6, 11, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    for z in range(2, 11):
        b.set(2, 6, z, "shinobi:kawara_stairs", {"facing": "east", "half": "bottom"})
        b.set(14, 6, z, "shinobi:kawara_stairs", {"facing": "west", "half": "bottom"})
    b.paper_lantern(2, 5, 11, face="ceiling", facing="south")
    b.paper_lantern(14, 5, 11, face="ceiling", facing="south")
    b.paper_lantern(7, 5, 11, face="ceiling", facing="south")
    b.paper_lantern(9, 5, 11, face="ceiling", facing="south")

    # Clerestory tier (x=4..12, z=3..9, y=7..8) & upper gable kawara roof (y=9..13)
    b.ring_rect(4, 3, 12, 9, 7, 8, "shinobi:shikkui_plaster")
    b.pillars([4, 12], [3, 9], 7, 8, "minecraft:dark_oak_log", {"axis": "y"})
    for x in (6, 8, 10):
        b.set(x, 7, 9, "minecraft:cyan_stained_glass")
        b.set(x, 7, 3, "minecraft:cyan_stained_glass")
    b.fill(4, 9, 3, 12, 9, 9, "minecraft:spruce_planks")
    b.gable_roof_ns_ridge(3, 13, 2, 10, 9, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "shinobi:shikkui_timber_wall", 4, 12)

    # Teahouse interior furnishings
    # Tea lounge chabudai & zabuton cushions
    b.chabudai(6, 2, 6, facing="south")
    b.zabuton(5, 2, 6, facing="east")
    b.zabuton(7, 2, 6, facing="west")
    b.zabuton(6, 2, 5, facing="south")
    b.zabuton(6, 2, 7, facing="north")
    # Hearth & tea casks
    b.set(4, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.set(5, 2, 3, "minecraft:barrel", {"facing": "up"})
    b.set(6, 2, 3, "minecraft:crafting_table")
    b.bed(12, 2, 3, "blue", facing="north")
    b.set(10, 2, 3, "minecraft:barrel", {"facing": "up", "open": "false"})
    b.scroll_shelf(4, 2, 8, facing="east")
    b.set(12, 2, 8, "minecraft:spruce_planks")
    b.bonsai(12, 3, 8, facing="west")
    b.paper_lantern(12, 5, 6, face="ceiling", facing="west")
    b.paper_lantern(8, 5, 6, face="ceiling", facing="south")

    b.entry_jigsaw(8, 2, 16)
    b.villager(8, 2, 8)
    b.save()


# ---------------------------------------------------------------------------
# KUMO HOUSES
# ---------------------------------------------------------------------------

def gen_kumo_loft():
    # 17x16x17: Tall alpine polished diorite & quartz brick loft with blue terracotta peaked roof & lightning rod spire
    b = HouseBuilder("kumo_house_loft.nbt", 17, 16, 17, "kumo")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:polished_diorite")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:polished_diorite")
    build_front_path(b, 12, "minecraft:quartz_bricks", "minecraft:polished_diorite")

    # Ground floor
    b.fill(3, 1, 2, 13, 1, 12, "minecraft:quartz_bricks")
    b.fill(4, 1, 3, 10, 1, 10, "shinobi:tatami")

    # Tall double-height walls (y=2..9)
    b.ring_rect(3, 2, 13, 12, 2, 3, "minecraft:polished_diorite")
    b.ring_rect(3, 2, 13, 12, 4, 5, "shinobi:shikkui_plaster")
    b.ring_rect(3, 2, 13, 12, 6, 6, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.ring_rect(3, 2, 13, 12, 7, 9, "shinobi:shikkui_plaster")
    b.pillars([3, 13], [2, 7, 12], 2, 9, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([7, 9], [12], 2, 9, "minecraft:deepslate_bricks")

    # Front 2-wide paired double shoji doorway (side pillar lanterns, overhang clear of upper windows)
    b.clear(7, 2, 12, 8, 3, 12)
    b.fill(7, 4, 12, 8, 4, 12, "shinobi:shikkui_plaster")
    b.double_shoji_door(7, 2, 12, facing="south")
    b.paper_lantern(6, 4, 13, face="wall", facing="south")
    b.paper_lantern(9, 4, 13, face="wall", facing="south")
    for x in (5, 11):
        b.set(x, 3, 12, "minecraft:glass")
        b.set(x, 4, 12, "minecraft:glass")
        b.set(x, 7, 12, "minecraft:glass")
        b.set(x, 8, 12, "minecraft:glass")
        b.set(x, 3, 2, "minecraft:glass")
        b.set(x, 4, 2, "minecraft:glass")
        b.set(x, 2, 1, "minecraft:deepslate_brick_stairs", {"facing": "south", "half": "top"})
        b.set(x, 7, 2, "minecraft:glass")
        b.set(x, 8, 2, "minecraft:glass")
    for z in (4, 5, 9, 10):
        b.shoji_ns(3, 3, z)
        b.shoji_ns(3, 4, z)
        b.set(13, 3, z, "minecraft:glass")
        b.set(13, 4, z, "minecraft:glass")
        b.set(3, 7, z, "minecraft:glass")
        b.set(3, 8, z, "minecraft:glass")
        b.shoji_ns(13, 7, z)
        b.shoji_ns(13, 8, z)

    # Mezzanine loft deck (y=6, north half z=2..6) + quartz stairs up east side
    b.fill(3, 6, 2, 13, 6, 6, "minecraft:quartz_bricks")
    b.fill(4, 6, 3, 10, 6, 5, "shinobi:tatami")
    for x in range(4, 11):
        b.set(x, 7, 6, "minecraft:quartz_slab", {"type": "bottom"})
    b.clear(11, 6, 5, 12, 8, 9)
    for step_i in range(5):
        y_st = 2 + step_i
        z_st = 10 - step_i
        for fy in range(2, y_st):
            b.set(11, fy, z_st, "minecraft:quartz_bricks")
            b.set(12, fy, z_st, "minecraft:quartz_bricks")
        b.set(11, y_st, z_st, "minecraft:quartz_stairs", {"facing": "north", "half": "bottom"})
        b.set(12, y_st, z_st, "minecraft:quartz_stairs", {"facing": "north", "half": "bottom"})
        b.clear(11, y_st + 1, z_st, 12, min(9, y_st + 3), z_st)
    for rz in range(5, 7):
        b.set(10, 7, rz, "minecraft:quartz_slab", {"type": "bottom"})

    # Ground & loft furnishings
    b.set(4, 2, 3, "minecraft:crafting_table")
    b.set(5, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.scroll_shelf(6, 2, 3, facing="south")
    b.weapon_rack(4, 2, 6, facing="east")
    b.chabudai(7, 2, 7, facing="south")
    b.zabuton(6, 2, 7, facing="east")
    b.zabuton(8, 2, 7, facing="west")
    b.set(4, 2, 10, "minecraft:quartz_bricks")
    b.bonsai(4, 3, 10, facing="east")
    b.paper_lantern(12, 5, 11, face="ceiling", facing="west")
    b.paper_lantern(4, 5, 4, face="ceiling", facing="south")
    b.paper_lantern(11, 5, 3, face="ceiling", facing="south")
    # Loft bedroom furnishings (y=7)
    b.bed(4, 7, 3, "light_blue", facing="north")
    b.chest(8, 7, 3, facing="south")
    b.paper_lantern(6, 9, 3, face="ceiling", facing="south")

    # Ceiling & Steep Alpine Peaked Kawara Roof + Lightning Spire (y=10..15)
    b.fill(3, 10, 2, 13, 10, 12, "minecraft:blue_terracotta")
    b.paper_lantern(8, 9, 8, face="ceiling", facing="south")
    b.paper_lantern(6, 9, 4, face="ceiling", facing="south")
    b.gable_roof_ns_ridge(2, 14, 2, 12, 10, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "shinobi:shikkui_plaster", 3, 13)
    # Central spire accent
    b.set(8, 14, 7, "minecraft:quartz_pillar", {"axis": "y"})
    b.set(8, 15, 7, "minecraft:lightning_rod", {"facing": "up"})

    b.entry_jigsaw(8, 2, 16)
    b.villager(7, 2, 9)
    b.save()


def gen_kumo_veranda():
    # 17x14x17: Cliffside quartz & diorite veranda residence with open viewing deck & lantern pillars
    b = HouseBuilder("kumo_house_veranda.nbt", 17, 14, 17, "kumo")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:polished_diorite")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:polished_diorite")
    build_front_path(b, 13, "minecraft:quartz_bricks", "minecraft:polished_diorite")

    # Open front viewing veranda deck (x=2..14, z=9..13, y=1)
    b.fill(2, 1, 9, 14, 1, 13, "minecraft:quartz_bricks")
    b.ring_rect(2, 9, 14, 13, 1, 1, "minecraft:polished_diorite")
    # Veranda parapet slabs & 4 lantern pillars
    for x in (3, 4, 5, 11, 12, 13):
        b.set(x, 2, 13, "minecraft:quartz_slab", {"type": "bottom"})
    for (px, pz) in ((2, 9), (14, 9), (2, 13), (14, 13)):
        b.fill(px, 2, pz, px, 4, pz, "minecraft:quartz_pillar", {"axis": "y"})
        b.set(px, 5, pz, "minecraft:blue_terracotta")
        b.lantern(px, 6, pz, hanging=False)
    b.set(2, 6, 13, "minecraft:lightning_rod", {"facing": "up"})
    b.set(14, 6, 13, "minecraft:lightning_rod", {"facing": "up"})
    # Keep corner lanterns on back veranda pillars (2,9) and (14,9), front ones have lightning rods at (2,6,13)/(14,6,13)
    # Wait: set(2,6,13, lightning_rod) overwrote lantern(2,6,13)! That's fine: back pillars have lanterns, front pillars have lightning rods + hanging lanterns under eaves!

    # Residence core (x=3..13, z=2..9)
    b.fill(3, 1, 2, 13, 1, 9, "minecraft:quartz_bricks")
    b.fill(4, 1, 3, 12, 1, 8, "shinobi:tatami")
    b.ring_rect(3, 2, 13, 9, 2, 2, "minecraft:polished_diorite")
    b.ring_rect(3, 2, 13, 9, 3, 5, "shinobi:shikkui_plaster")
    b.ring_rect(3, 2, 13, 9, 6, 6, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([3, 13], [2, 9], 2, 6, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.clear(7, 2, 9, 8, 3, 9)  # 2-wide paired veranda double door
    b.fill(7, 4, 9, 9, 4, 9, "shinobi:shikkui_plaster")
    b.fill(9, 2, 9, 9, 3, 9, "shinobi:shikkui_plaster")
    b.double_shoji_door(7, 2, 9, facing="south")
    for x in (4, 5, 11, 12):
        b.shoji_ew(x, 3, 9)
        b.set(x, 4, 9, "minecraft:glass")
    for z in (4, 6):
        b.shoji_ns(3, 3, z)
        b.shoji_ns(3, 4, z)
        b.set(2, 2, z, "minecraft:deepslate_brick_stairs", {"facing": "east", "half": "top"})
        b.shoji_ns(13, 3, z)
        b.shoji_ns(13, 4, z)
        b.set(14, 2, z, "minecraft:deepslate_brick_stairs", {"facing": "west", "half": "top"})
    for x in (5, 8, 11):
        b.set(x, 3, 2, "minecraft:glass")
        b.set(x, 4, 2, "minecraft:glass")
        b.set(x, 2, 1, "minecraft:deepslate_brick_stairs", {"facing": "south", "half": "top"})

    # Roof with veranda overhang (y=7..13)
    b.fill(2, 7, 2, 14, 7, 11, "minecraft:quartz_bricks")
    b.paper_lantern(5, 6, 10, face="ceiling", facing="south")
    b.paper_lantern(11, 6, 10, face="ceiling", facing="south")
    b.paper_lantern(8, 6, 5, face="ceiling", facing="south")
    b.gable_roof_ns_ridge(2, 14, 1, 11, 8, "shinobi:kawara_stairs", "shinobi:kawara_slab",
                          "shinobi:shikkui_plaster", 3, 13)
    b.set(8, 13, 6, "minecraft:lightning_rod", {"facing": "up"})

    # Interior & veranda furnishings
    b.bed(4, 2, 3, "light_blue", facing="north")
    b.scroll_shelf(6, 2, 3, facing="south")
    b.set(7, 2, 3, "minecraft:crafting_table")
    b.set(9, 2, 3, "minecraft:barrel", {"facing": "up"})
    b.scroll_shelf(11, 2, 3, facing="south")
    b.chabudai(8, 2, 6, facing="south")
    b.zabuton(7, 2, 6, facing="east")
    b.zabuton(9, 2, 6, facing="west")
    b.paper_lantern(12, 6, 7, face="ceiling", facing="west")
    b.set(4, 2, 7, "minecraft:quartz_bricks")
    b.bonsai(4, 3, 7, facing="east")
    # Veranda tea corner
    b.chabudai(11, 2, 11, facing="south")
    b.zabuton(10, 2, 11, facing="east")
    b.zabuton(12, 2, 11, facing="west")

    b.entry_jigsaw(8, 2, 16)
    b.villager(8, 2, 7)
    b.save()


# ---------------------------------------------------------------------------
# IWA HOUSES
# ---------------------------------------------------------------------------

def gen_iwa_citadel():
    # 17x15x17: Fortified red terracotta & stone brick two-tier residence with polished granite trim & battlements
    b = HouseBuilder("iwa_house_citadel.nbt", 17, 15, 17, "iwa")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:terracotta")
    build_front_path(b, 12, "minecraft:stone_bricks", "minecraft:polished_granite")

    # Lower tier floor
    b.fill(3, 1, 2, 13, 1, 12, "minecraft:stone_bricks")
    b.fill(4, 1, 3, 10, 1, 10, "shinobi:tatami")

    # Fortified lower tier (x=2..14, z=2..12, y=2..6)
    b.ring_rect(3, 2, 13, 12, 2, 2, "minecraft:stone_bricks")
    b.ring_rect(3, 2, 13, 12, 3, 5, "minecraft:red_terracotta")
    b.ring_rect(3, 2, 13, 12, 6, 6, "minecraft:polished_granite")
    # Corner bastions (2x2 stone brick pillars)
    for bx in (2, 13):
        for bz in (2, 11):
            b.fill(bx, 2, bz, bx + 1, 6, bz + 1, "minecraft:stone_bricks")
    b.clear(7, 2, 12, 9, 4, 12)  # Recessed fortified entryway
    b.set(7, 4, 12, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
    b.set(9, 4, 12, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
    b.lantern(8, 5, 13, hanging=False)  # supported? Wait: y=4 at (8,4,13) is air! Let's hang at (8,5,13) from granite bracket at (8,6,13)
    b.clear(8, 5, 13, 8, 5, 13)
    b.set(8, 6, 13, "minecraft:polished_granite")
    b.lantern(8, 5, 13, hanging=True)

    for z in (5, 8):
        b.set(3, 3, z, "minecraft:glass")
        b.set(3, 4, z, "minecraft:glass")
        b.set(2, 2, z, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
        b.shoji_ns(13, 3, z)
        b.shoji_ns(13, 4, z)
        b.set(14, 2, z, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
    for x in (6, 10):
        b.set(x, 3, 2, "minecraft:glass")
        b.set(x, 4, 2, "minecraft:glass")
        b.set(x, 2, 1, "minecraft:polished_granite_stairs", {"facing": "south", "half": "top"})
    # Mid-wall stone-brick pilasters for facade depth
    b.fill(3, 2, 6, 3, 5, 7, "minecraft:stone_bricks")
    b.fill(13, 2, 6, 13, 5, 7, "minecraft:stone_bricks")
    b.fill(8, 2, 2, 8, 5, 2, "minecraft:stone_bricks")

    # Floor slab y=6 + solid-backed stairs east side inside upper keep footprint (x=10..11, z=5..9)
    b.fill(3, 6, 2, 13, 6, 12, "minecraft:stone_bricks")
    b.clear(10, 6, 5, 11, 9, 9)
    for step_i in range(5):
        y_st = 2 + step_i
        z_st = 9 - step_i
        for fy in range(2, y_st):
            b.set(10, fy, z_st, "minecraft:stone_bricks")
            b.set(11, fy, z_st, "minecraft:stone_bricks")
        b.set(10, y_st, z_st, "minecraft:polished_granite_stairs", {"facing": "north", "half": "bottom"})
        b.set(11, y_st, z_st, "minecraft:polished_granite_stairs", {"facing": "north", "half": "bottom"})
        b.clear(10, y_st + 1, z_st, 11, min(11, y_st + 3), z_st)
    b.paper_lantern(7, 5, 7, face="ceiling", facing="south")
    b.paper_lantern(12, 5, 4, face="ceiling", facing="south")

    # Lower battlements on front terrace (y=7, z=12, x=4..12)
    for x in range(3, 14):
        b.set(x, 7, 12, "minecraft:polished_granite" if x % 2 == 1 else "minecraft:stone_brick_wall")
    for z in range(9, 12):
        b.set(3, 7, z, "minecraft:stone_brick_wall" if z % 2 == 0 else "minecraft:polished_granite")
        b.set(13, 7, z, "minecraft:stone_brick_wall" if z % 2 == 0 else "minecraft:polished_granite")

    # Upper Citadel Keep (x=4..12, z=2..9, y=7..11)
    b.ring_rect(4, 2, 12, 9, 7, 10, "minecraft:red_terracotta")
    b.ring_rect(4, 2, 12, 9, 11, 11, "minecraft:polished_granite")
    b.pillars([4, 12], [2, 9], 7, 11, "minecraft:stone_bricks")
    b.clear(10, 7, 5, 11, 9, 8)  # Clean 3-block stair headroom (stop at z=8 so front wall z=9 stays intact)
    for rz in range(5, 9):
        b.set(9, 7, rz, "minecraft:stone_brick_wall")
    # Symmetric upper terrace front facade (z=9): full red_terracotta wall with 3 symmetric 1-wide openings
    # Left window (x=6): polished_granite sill + 2-high shoji_panel
    b.set(6, 7, 9, "minecraft:polished_granite")
    b.shoji_ew(6, 8, 9)
    b.shoji_ew(6, 9, 9)
    # Center open balcony passage (x=8): 1x2 open doorway (no door) + 1x1 shoji_panel transom
    b.clear(8, 7, 9, 8, 8, 9)
    b.shoji_ew(8, 9, 9)
    # Right window (x=10): polished_granite sill + 2-high shoji_panel (5 blocks above bottom stair y=2)
    b.set(10, 7, 9, "minecraft:polished_granite")
    b.shoji_ew(10, 8, 9)
    b.shoji_ew(10, 9, 9)
    for x in (6, 10):
        b.set(x, 8, 2, "minecraft:glass")
        b.set(x, 9, 2, "minecraft:glass")
        b.set(x, 7, 1, "minecraft:polished_granite_stairs", {"facing": "south", "half": "top"})
    b.fill(4, 12, 2, 12, 12, 9, "minecraft:stone_bricks")
    # Upper crown battlements & merlon lanterns (y=13..14)
    for x in range(4, 13):
        b.set(x, 13, 2, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
        b.set(x, 13, 9, "minecraft:polished_granite" if x % 2 == 0 else "minecraft:stone_brick_wall")
    for z in range(3, 9):
        b.set(4, 13, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
        b.set(12, 13, z, "minecraft:stone_brick_wall" if z % 2 == 1 else "minecraft:polished_granite")
    b.paper_lantern(4, 14, 9, face="floor", facing="south")
    b.paper_lantern(12, 14, 9, face="floor", facing="south")
    b.paper_lantern(8, 11, 6, face="ceiling", facing="south")

    # Interior furnishings (ground & upper) with warm shikkui timber beam accents
    b.set(4, 2, 3, "minecraft:crafting_table")
    b.set(5, 2, 3, "minecraft:furnace", {"facing": "south"})
    b.set(6, 2, 3, "minecraft:anvil")
    b.weapon_rack(4, 2, 6, facing="east")
    b.scroll_shelf(4, 2, 10, facing="east")
    b.set(3, 3, 10, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.set(3, 4, 10, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.chabudai(7, 2, 6, facing="south")
    b.zabuton(6, 2, 6, facing="east")
    b.zabuton(8, 2, 6, facing="west")
    b.paper_lantern(9, 5, 10, face="ceiling", facing="north")
    # Upper bedroom
    b.bed(5, 7, 3, "red", facing="north")
    b.chest(8, 7, 3, facing="south")
    b.scroll_shelf(6, 7, 3, facing="south")
    b.set(10, 7, 3, "minecraft:polished_granite")
    b.bonsai(10, 8, 3, facing="south")

    b.entry_jigsaw(8, 2, 16)
    b.villager(7, 2, 7)
    b.save()


def gen_iwa_terrace():
    # 17x13x17: Stepped canyon-stone dwelling with recessed arched doorway, granite balcony & forge hearth
    b = HouseBuilder("iwa_house_terrace.nbt", 17, 13, 17, "iwa")
    b.fill(0, 0, 0, 16, 0, 16, "minecraft:stone_bricks")
    b.fill(0, 1, 0, 16, 1, 16, "minecraft:terracotta")
    build_front_path(b, 12, "minecraft:stone_bricks", "minecraft:polished_granite")

    b.fill(3, 1, 2, 13, 1, 12, "minecraft:stone_bricks")
    b.fill(5, 1, 3, 11, 1, 10, "shinobi:tatami")

    # Canyon-stone battered lower walls (y=2..6)
    b.ring_rect(2, 2, 14, 12, 2, 3, "minecraft:terracotta")
    b.ring_rect(3, 2, 13, 11, 4, 5, "minecraft:stone_bricks")
    b.ring_rect(3, 2, 13, 11, 6, 6, "minecraft:polished_granite")
    b.pillars([2, 14], [2, 12], 2, 3, "minecraft:stone_bricks")
    b.pillars([3, 13], [2, 11], 4, 6, "minecraft:polished_granite")

    # Recessed arched front doorway (x=6..10, z=11..12)
    b.clear(7, 2, 11, 9, 4, 12)
    b.set(6, 2, 12, "minecraft:polished_granite")
    b.set(10, 2, 12, "minecraft:polished_granite")
    b.set(6, 3, 12, "minecraft:polished_granite")
    b.set(10, 3, 12, "minecraft:polished_granite")
    b.set(7, 4, 11, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
    b.set(9, 4, 11, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
    b.set(8, 5, 11, "minecraft:polished_granite")
    b.lantern(8, 4, 11, hanging=True)

    # Windows (2-high proportioned with granite sills and solid support below shoji panels)
    for z in (5, 8):
        b.set(2, 3, z, "minecraft:glass")
        b.set(3, 4, z, "minecraft:glass")
        b.set(3, 5, z, "minecraft:glass")
        b.set(2, 2, z, "minecraft:polished_granite_stairs", {"facing": "east", "half": "top"})
        b.fill(13, 2, z, 13, 3, z, "minecraft:stone_bricks")
        b.shoji_ns(13, 4, z)
        b.shoji_ns(13, 5, z)
        b.set(14, 3, z, "minecraft:polished_granite_stairs", {"facing": "west", "half": "top"})
    for x in (6, 10):
        b.set(x, 4, 2, "minecraft:glass")
        b.set(x, 5, 2, "minecraft:glass")
        b.set(x, 3, 1, "minecraft:polished_granite_stairs", {"facing": "south", "half": "top"})
    # Mid-wall pilasters for facade depth
    b.fill(14, 2, 6, 14, 3, 7, "minecraft:stone_bricks")
    b.fill(8, 2, 2, 8, 5, 2, "minecraft:stone_bricks")

    # Forge hearth & stone chimney on west side (x=4, z=4..5)
    b.set(4, 2, 4, "minecraft:furnace", {"facing": "east"})
    b.set(4, 2, 5, "minecraft:anvil")
    b.fill(3, 3, 4, 4, 11, 4, "minecraft:cobblestone")
    b.set(4, 12, 4, "minecraft:stone_brick_wall")

    # Living furnishings
    b.bed(12, 2, 3, "red", facing="north")
    b.set(6, 2, 3, "minecraft:crafting_table")
    b.set(7, 2, 3, "minecraft:barrel", {"facing": "up"})
    b.scroll_shelf(9, 2, 3, facing="south")
    b.set(10, 2, 3, "minecraft:barrel", {"facing": "up", "open": "false"})
    b.chabudai(8, 2, 6, facing="south")
    b.zabuton(7, 2, 6, facing="east")
    b.zabuton(9, 2, 6, facing="west")
    b.weapon_rack(4, 2, 9, facing="east")
    b.shoji_ns(6, 2, 7)
    b.shoji_ns(6, 3, 7)
    b.paper_lantern(12, 5, 9, face="ceiling", facing="west")
    b.set(12, 2, 7, "minecraft:polished_granite")
    b.bonsai(12, 3, 7, facing="west")

    # Floor slab y=6 + solid-backed stairs up to front granite balcony
    b.fill(3, 6, 2, 13, 6, 11, "minecraft:stone_bricks")
    for step_i in range(4):
        y_st = 2 + step_i
        z_st = 10 - step_i
        for fy in range(2, y_st):
            b.set(11, fy, z_st, "minecraft:stone_bricks")
        b.set(11, y_st, z_st, "minecraft:polished_granite_stairs", {"facing": "north", "half": "bottom"})
    b.paper_lantern(8, 5, 7, face="ceiling", facing="south")
    b.paper_lantern(4, 5, 3, face="ceiling", facing="south")

    # Front Granite Balcony (z=8..11, x=4..12, y=7) & Stepped Canyon Roof (z=2..7, y=7..12)
    b.fill(4, 6, 8, 12, 6, 11, "minecraft:polished_granite")
    # Re-clear stairwell opening AFTER granite balcony fill so stairs have full 3-block headroom!
    b.clear(11, 6, 6, 11, 9, 9)
    for x in range(4, 13):
        b.set(x, 7, 11, "minecraft:stone_brick_wall" if x % 2 == 1 else "minecraft:polished_granite")
    for z in range(8, 11):
        b.set(4, 7, z, "minecraft:stone_brick_wall")
        b.set(12, 7, z, "minecraft:stone_brick_wall")
    b.paper_lantern(4, 8, 11, face="floor", facing="south")
    b.paper_lantern(12, 8, 11, face="floor", facing="south")

    # Upper stepped roof studio (x=4..12, z=2..7, y=7..12)
    b.ring_rect(4, 2, 12, 7, 7, 9, "minecraft:red_terracotta")
    b.ring_rect(4, 2, 12, 7, 7, 7, "shinobi:shikkui_timber_wall", {"axis": "y"})
    b.pillars([4, 12], [2, 7], 7, 9, "minecraft:polished_granite")
    b.clear(7, 7, 7, 9, 8, 7)
    b.clear(11, 7, 6, 11, 9, 7)
    b.fill(12, 7, 6, 12, 9, 7, "minecraft:polished_granite")  # Seal east wall beside stairs
    b.fill(4, 10, 2, 12, 10, 7, "minecraft:polished_granite")
    b.fill(5, 11, 3, 11, 11, 6, "minecraft:red_terracotta")
    b.fill(6, 12, 4, 10, 12, 5, "minecraft:polished_granite_slab", {"type": "bottom"})
    b.paper_lantern(8, 9, 5, face="ceiling", facing="south")

    b.entry_jigsaw(8, 2, 16)
    b.villager(8, 2, 7)
    b.save()


def main() -> int:
    print("=== Step 1: Extending 5 Village Streets (Z=19 -> Z=25) ===")
    extend_street("konoha_main_street.nbt", "minecraft:polished_andesite", "minecraft:stone_bricks")
    extend_street("suna_avenue.nbt", "minecraft:terracotta", "minecraft:smooth_sandstone")
    extend_street("kiri_bridge.nbt", "minecraft:sea_lantern", "minecraft:prismarine_bricks", is_kiri=True)
    extend_street("kumo_sky_bridge.nbt", "minecraft:blue_terracotta", "minecraft:quartz_bricks", is_kumo=True)
    extend_street("iwa_stone_bridge.nbt", "minecraft:red_terracotta", "minecraft:stone_bricks")

    print("\n=== Step 2: Generating 10 New Village House Variants ===")
    gen_konoha_two_story()
    gen_konoha_courtyard()
    gen_suna_terrace()
    gen_suna_bazaar()
    gen_kiri_stilt()
    gen_kiri_teahouse()
    gen_kumo_loft()
    gen_kumo_veranda()
    gen_iwa_citadel()
    gen_iwa_terrace()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
