#!/usr/bin/env python3
"""
Comprehensive structure template auditor for Shinobi Mod.
Scans all src/main/resources/data/shinobi/structure/*.nbt files using only
the Python standard library.

Checks:
  1. Palette & BlockState integrity for all shinobi:* blocks against
     assets/shinobi/blockstates/*.json (valid ID, valid property names/values).
  2. Half-missing 2-part doors (*_door) and beds (*_bed).
  3. Floating / unsupported blocks (torches, lanterns, paper_lantern, stone_lantern,
     carpets, beds, flower pots, bonsai_tree, chabudai_table, zabuton_cushion).
  4. Misplaced noren_curtain sitting directly on solid floor instead of above a doorway.
  5. Blocked doors (both front & back sides blocked by solid full cubes).
  6. Stair headroom (< 2 passable blocks directly above interior stairs) and
     stairs ascending directly into a solid wall.
  7. Dark interior pockets (covered walkable floor far from any light source).
  8. Jigsaw block inventory (printed with --jigsaws or verified via --json).
"""

from __future__ import annotations

import argparse
import gzip
import io
import json
import pathlib
import struct
import sys
from collections import defaultdict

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

REPO_ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"
BLOCKSTATES_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "blockstates"

PASSABLE_BLOCKS = {
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:void_air",
    "minecraft:structure_void",
    "minecraft:water",
    "minecraft:lava",
    "minecraft:bubble_column",
    "minecraft:torch",
    "minecraft:wall_torch",
    "minecraft:soul_torch",
    "minecraft:soul_wall_torch",
    "minecraft:redstone_torch",
    "minecraft:redstone_wall_torch",
    "minecraft:lantern",
    "minecraft:soul_lantern",
    "minecraft:vine",
    "minecraft:short_grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:dead_bush",
    "minecraft:ladder",
    "minecraft:rail",
    "minecraft:painting",
    "minecraft:item_frame",
    "minecraft:banner",
    "minecraft:lever",
    "minecraft:tripwire",
    "minecraft:string",
    "minecraft:light",
    "shinobi:noren_curtain",
    "shinobi:paper_lantern",
    "shinobi:paper_bomb",
    "shinobi:makibishi",
    "shinobi:wire_trap",
}

NON_SUPPORT_BLOCKS = {
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:void_air",
    "minecraft:structure_void",
    "minecraft:water",
    "minecraft:lava",
    "minecraft:bubble_column",
    "minecraft:torch",
    "minecraft:wall_torch",
    "minecraft:soul_torch",
    "minecraft:soul_wall_torch",
    "minecraft:lantern",
    "minecraft:soul_lantern",
    "minecraft:vine",
    "minecraft:short_grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:light",
    "shinobi:noren_curtain",
}

LIGHT_SOURCES = {
    "minecraft:torch",
    "minecraft:wall_torch",
    "minecraft:soul_torch",
    "minecraft:soul_wall_torch",
    "minecraft:lantern",
    "minecraft:soul_lantern",
    "minecraft:glowstone",
    "minecraft:shroomlight",
    "minecraft:sea_lantern",
    "minecraft:redstone_lamp",
    "minecraft:campfire",
    "minecraft:soul_campfire",
    "minecraft:magma_block",
    "minecraft:jack_o_lantern",
    "minecraft:end_rod",
    "minecraft:light",
    "minecraft:lava",
    "minecraft:ochre_froglight",
    "minecraft:verdant_froglight",
    "minecraft:pearlescent_froglight",
    "minecraft:crying_obsidian",
    "minecraft:enchanting_table",
    "minecraft:candle",
    "minecraft:white_candle",
    "minecraft:orange_candle",
    "minecraft:yellow_candle",
    "minecraft:red_candle",
    "minecraft:fire",
    "minecraft:soul_fire",
    "shinobi:paper_lantern",
    "shinobi:stone_lantern",
    "shinobi:chakra_metal_block",
}

FLOOR_DEPENDENT_BLOCKS = {
    "minecraft:flower_pot",
    "minecraft:potted_bamboo",
    "minecraft:potted_oak_sapling",
    "minecraft:potted_spruce_sapling",
    "minecraft:potted_birch_sapling",
    "minecraft:potted_cherry_sapling",
    "minecraft:potted_azalea_bush",
    "minecraft:potted_poppy",
    "minecraft:potted_dandelion",
    "minecraft:potted_fern",
    "minecraft:potted_dead_bush",
    "minecraft:potted_cactus",
    "minecraft:potted_red_tulip",
    "minecraft:potted_white_tulip",
    "minecraft:potted_oxeye_daisy",
    "minecraft:potted_cornflower",
    "minecraft:potted_red_mushroom",
    "minecraft:potted_brown_mushroom",
    "shinobi:bonsai_tree",
    "shinobi:chabudai_table",
    "shinobi:zabuton_cushion",
    "shinobi:stone_lantern",
}

EXCLUDED_INTERIOR_LIGHT_FILES = {
    "empty.nbt",
    "kumo_sky_bridge.nbt",
    "kiri_bridge.nbt",
    "iwa_stone_bridge.nbt",
    "konoha_main_street.nbt",
    "konoha_crossroad.nbt",
    "suna_avenue.nbt",
    "valley_waterfall.nbt",
    "valley_hashirama_statue.nbt",
    "valley_madara_statue.nbt",
    "valley_lower_river.nbt",
    "valley_canyon_walls.nbt",
    "valley_shore.nbt",
    "chunin_arena_floor.nbt",
    "akatsuki_canyon.nbt",
    "myobokuzan_torii.nbt",
    "iwa_pillars.nbt",
    "konoha_gate.nbt",
    "suna_gate.nbt",
    "kiri_gate.nbt",
    "kumo_gate.nbt",
    "iwa_gate.nbt",
    "konoha_training_ground.nbt",
    "konoha_plaza.nbt",
    "kiri_canal_plaza.nbt",
    "kumo_cloud_plaza.nbt",
    "suna_courtyard.nbt",
    "uchiha_courtyard.nbt",
}

FACING_DELTA = {
    "north": (0, 0, -1),
    "south": (0, 0, 1),
    "east": (1, 0, 0),
    "west": (-1, 0, 0),
    "up": (0, 1, 0),
    "down": (0, -1, 0),
}


class NBTReader:
    def __init__(self, data: bytes):
        self.buf = io.BytesIO(data)

    def read_u8(self) -> int:
        return struct.unpack(">B", self.buf.read(1))[0]

    def read_i8(self) -> int:
        return struct.unpack(">b", self.buf.read(1))[0]

    def read_i16(self) -> int:
        return struct.unpack(">h", self.buf.read(2))[0]

    def read_u16(self) -> int:
        return struct.unpack(">H", self.buf.read(2))[0]

    def read_i32(self) -> int:
        return struct.unpack(">i", self.buf.read(4))[0]

    def read_i64(self) -> int:
        return struct.unpack(">q", self.buf.read(8))[0]

    def read_f32(self) -> float:
        return struct.unpack(">f", self.buf.read(4))[0]

    def read_f64(self) -> float:
        return struct.unpack(">d", self.buf.read(8))[0]

    def read_string(self) -> str:
        length = self.read_u16()
        return self.buf.read(length).decode("utf-8", errors="replace")

    def read_tag_payload(self, tag_type: int):
        if tag_type == TAG_BYTE:
            return self.read_i8()
        if tag_type == TAG_SHORT:
            return self.read_i16()
        if tag_type == TAG_INT:
            return self.read_i32()
        if tag_type == TAG_LONG:
            return self.read_i64()
        if tag_type == TAG_FLOAT:
            return self.read_f32()
        if tag_type == TAG_DOUBLE:
            return self.read_f64()
        if tag_type == TAG_BYTE_ARRAY:
            length = self.read_i32()
            return list(struct.unpack(f">{length}b", self.buf.read(length)))
        if tag_type == TAG_STRING:
            return self.read_string()
        if tag_type == TAG_LIST:
            elem_type = self.read_u8()
            length = self.read_i32()
            return [self.read_tag_payload(elem_type) for _ in range(length)]
        if tag_type == TAG_COMPOUND:
            result = {}
            while True:
                t = self.read_u8()
                if t == TAG_END:
                    break
                name = self.read_string()
                result[name] = self.read_tag_payload(t)
            return result
        if tag_type == TAG_INT_ARRAY:
            length = self.read_i32()
            return list(struct.unpack(f">{length}i", self.buf.read(length * 4)))
        if tag_type == TAG_LONG_ARRAY:
            length = self.read_i32()
            return list(struct.unpack(f">{length}q", self.buf.read(length * 8)))
        raise ValueError(f"Unknown NBT tag type: {tag_type}")

    def read_root(self) -> dict:
        t = self.read_u8()
        if t != TAG_COMPOUND:
            raise ValueError(f"Expected root TAG_Compound, got {t}")
        _name = self.read_string()
        return self.read_tag_payload(TAG_COMPOUND)


def load_shinobi_blockstates() -> dict[str, dict[str, set[str]]]:
    """Return { 'shinobi:name': { 'prop': {'val1', 'val2'} } } from blockstate JSONs."""
    specs: dict[str, dict[str, set[str]]] = {}
    if not BLOCKSTATES_DIR.is_dir():
        return specs
    for p in sorted(BLOCKSTATES_DIR.glob("*.json")):
        block_id = f"shinobi:{p.stem}"
        data = json.loads(p.read_text(encoding="utf-8"))
        prop_map: dict[str, set[str]] = defaultdict(set)
        if "variants" in data:
            for key in data["variants"]:
                if not key:
                    continue
                for part in key.split(","):
                    if "=" in part:
                        k, v = part.split("=", 1)
                        prop_map[k].add(v)
        elif "multipart" in data:
            for entry in data["multipart"]:
                when = entry.get("when", {})
                if isinstance(when, dict):
                    for k, v in when.items():
                        if k in ("OR", "AND"):
                            for sub in v:
                                if isinstance(sub, dict):
                                    for sk, sv in sub.items():
                                        for item in str(sv).split("|"):
                                            prop_map[sk].add(item)
                        else:
                            for item in str(v).split("|"):
                                prop_map[k].add(item)
        # Allow standard implicit waterlogged/powered properties where applicable
        if p.stem in ("kawara_slab", "tatami_slab", "kawara_stairs", "paper_lantern", "shoji_panel"):
            prop_map["waterlogged"].update({"true", "false"})
        if p.stem == "shoji_door":
            prop_map["powered"].update({"true", "false"})
        specs[block_id] = {k: set(v) for k, v in prop_map.items()}
    return specs


def is_solid_full(name: str) -> bool:
    if name in PASSABLE_BLOCKS:
        return False
    if name.endswith(("_carpet", "_pressure_plate", "_button", "_sign", "_wall_sign",
                      "_hanging_sign", "_wall_hanging_sign", "_banner", "_wall_banner",
                      "_pane", "_bars", "_fence", "_fence_gate", "_wall", "_slab",
                      "_stairs", "_door", "_trapdoor", "_bed", "_rail", "_pot",
                      "_leaves", "_head", "_skull", "_candle")):
        return False
    if name in ("minecraft:iron_bars", "minecraft:chain", "minecraft:iron_chain",
                "minecraft:flower_pot", "minecraft:campfire", "minecraft:soul_campfire",
                "minecraft:lantern", "minecraft:soul_lantern", "minecraft:torch",
                "minecraft:wall_torch", "minecraft:lectern", "minecraft:grindstone",
                "minecraft:anvil", "minecraft:stonecutter", "minecraft:brewing_stand",
                "minecraft:cauldron", "minecraft:bell", "minecraft:chain",
                "shinobi:bonsai_tree", "shinobi:chabudai_table", "shinobi:zabuton_cushion",
                "shinobi:stone_lantern", "shinobi:paper_lantern", "shinobi:shoji_panel",
                "shinobi:noren_curtain", "shinobi:weapon_rack", "shinobi:training_dummy",
                "shinobi:mission_board", "shinobi:tatami_slab"):
        return False
    return True


def is_passable_for_player(name: str, props: dict[str, str]) -> bool:
    if name in PASSABLE_BLOCKS:
        return True
    if name.endswith("_carpet") or name.endswith("_pressure_plate") or name.endswith("_button"):
        return True
    if name.endswith("_door"):
        return True
    if name.endswith("_banner") or name.endswith("_sign"):
        return True
    if name in ("minecraft:iron_chain", "minecraft:chain", "minecraft:flower_pot",
                "shinobi:zabuton_cushion"):
        return True
    return False


def is_supportive(name: str) -> bool:
    return name not in NON_SUPPORT_BLOCKS


def is_stair_walkable_space(name: str, props: dict[str, str]) -> bool:
    if name in PASSABLE_BLOCKS:
        return True
    if name.endswith(("_carpet", "_sign", "_wall_sign", "_banner", "_wall_banner", "_door")):
        return True
    if name.endswith("_trapdoor") and props.get("open") == "true":
        return True
    return False


def audit_structure(
    path: pathlib.Path,
    blockstate_specs: dict[str, dict[str, set[str]]],
    check_lights: bool = True,
    light_radius: int = 10,
) -> tuple[list[dict], list[dict], int]:
    """Return (errors, warnings, jigsaw_count)."""
    with gzip.open(path, "rb") as gz:
        root = NBTReader(gz.read()).read_root()

    size = root.get("size", [0, 0, 0])
    sx, sy, sz = size[0], size[1], size[2]
    palette = root.get("palette", [])
    blocks = root.get("blocks", [])

    errors: list[dict] = []
    warnings: list[dict] = []

    grid: dict[tuple[int, int, int], tuple[str, dict[str, str]]] = {}
    jigsaw_count = 0
    jigsaw_pools: dict[tuple[int, int, int], str] = {}
    lights: list[tuple[int, int, int]] = []

    # 1. Palette & BlockState integrity
    for idx, entry in enumerate(palette):
        bname = entry.get("Name", "")
        props = entry.get("Properties", {}) or {}
        if bname.startswith("shinobi:"):
            if bname not in blockstate_specs:
                errors.append({
                    "kind": "invalid_block",
                    "pos": None,
                    "msg": f"Unknown shinobi block in palette[{idx}]: {bname}",
                })
            else:
                valid_props = blockstate_specs[bname]
                for pk, pv in props.items():
                    if pk not in valid_props:
                        errors.append({
                            "kind": "invalid_property",
                            "pos": None,
                            "msg": f"Invalid property '{pk}' on {bname} (palette[{idx}])",
                        })
                    elif pv not in valid_props[pk]:
                        errors.append({
                            "kind": "invalid_property_value",
                            "pos": None,
                            "msg": f"Invalid value '{pk}={pv}' on {bname} (valid: {sorted(valid_props[pk])})",
                        })

    for b in blocks:
        pos = tuple(b["pos"])
        state_idx = b["state"]
        entry = palette[state_idx]
        bname = entry.get("Name", "")
        props = {k: str(v) for k, v in (entry.get("Properties", {}) or {}).items()}
        grid[pos] = (bname, props)
        if bname == "minecraft:jigsaw":
            jigsaw_count += 1
            jigsaw_pools[pos] = (b.get("nbt") or {}).get("pool", "")
        if bname in LIGHT_SOURCES:
            lights.append(pos)

    def get_block(pos: tuple[int, int, int]) -> tuple[str, dict[str, str]]:
        return grid.get(pos, ("minecraft:air", {}))

    # 2. Block placement checks
    for (x, y, z), (bname, props) in grid.items():
        if bname in ("minecraft:air", "minecraft:structure_void", "minecraft:cave_air"):
            continue

        # 2a. Two-half doors
        if bname.endswith("_door"):
            half = props.get("half", "lower")
            if half == "lower":
                oname, oprops = get_block((x, y + 1, z))
                if oname != bname or oprops.get("half") != "upper":
                    errors.append({
                        "kind": "broken_door",
                        "pos": (x, y, z),
                        "msg": f"{bname} lower half missing matching upper half (found {oname})",
                    })
                # Check if BOTH sides of the door are blocked by solid cubes
                facing = props.get("facing", "north")
                dx, _, dz = FACING_DELTA.get(facing, (0, 0, -1))
                front_b, _ = get_block((x + dx, y, z + dz))
                back_b, _ = get_block((x - dx, y, z - dz))
                front_h, _ = get_block((x + dx, y + 1, z + dz))
                back_h, _ = get_block((x - dx, y + 1, z - dz))
                if (is_solid_full(front_b) or is_solid_full(front_h)) and (is_solid_full(back_b) or is_solid_full(back_h)):
                    errors.append({
                        "kind": "blocked_door",
                        "pos": (x, y, z),
                        "msg": f"{bname} blocked on both sides (front={front_b}/{front_h}, back={back_b}/{back_h})",
                    })
                elif is_solid_full(front_b) or is_solid_full(back_b):
                    warnings.append({
                        "kind": "door_side_blocked",
                        "pos": (x, y, z),
                        "msg": f"{bname} has solid block adjacent at feet level (front={front_b}, back={back_b})",
                    })
                # Phase 3B-2 rule: door entrances must be paired double doors (width == 2, opposite hinge, same facing)
                side_deltas = [(1, 0), (-1, 0)] if facing in ("north", "south") else [(0, 1), (0, -1)]
                paired = False
                for sdx, sdz in side_deltas:
                    sname, sprops = get_block((x + sdx, y, z + sdz))
                    if (sname == bname
                            and sprops.get("half") == "lower"
                            and sprops.get("facing", "north") == facing
                            and sprops.get("hinge", "left") != props.get("hinge", "left")):
                        paired = True
                        break
                if not paired:
                    errors.append({
                        "kind": "single_door",
                        "pos": (x, y, z),
                        "msg": f"{bname} (facing={facing}, hinge={props.get('hinge', 'left')}) is a single door (must be paired double door or open 3+ passage)",
                    })
            elif half == "upper":
                oname, oprops = get_block((x, y - 1, z))
                if oname != bname or oprops.get("half") != "lower":
                    errors.append({
                        "kind": "broken_door",
                        "pos": (x, y, z),
                        "msg": f"{bname} upper half missing matching lower half (found {oname})",
                    })

        # 2a-ii. Phase 3B-2 rule: shinobi:stone_lantern is exterior-only
        if bname == "shinobi:stone_lantern":
            has_roof = any(is_solid_full(get_block((x, yy, z))[0]) for yy in range(y + 2, sy))
            if has_roof:
                walls = 0
                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    for dist in range(1, 8):
                        nb, _ = get_block((x + dx * dist, y, z + dz * dist))
                        if is_solid_full(nb):
                            walls += 1
                            break
                if walls >= 3:
                    errors.append({
                        "kind": "interior_stone_lantern",
                        "pos": (x, y, z),
                        "msg": "shinobi:stone_lantern placed inside enclosed interior room (use paper_lantern indoors)",
                    })

        # 2b. Two-part beds
        if bname.endswith("_bed"):
            part = props.get("part", "foot")
            facing = props.get("facing", "north")
            dx, _, dz = FACING_DELTA.get(facing, (0, 0, -1))
            if part == "foot":
                oname, oprops = get_block((x + dx, y, z + dz))
                if oname != bname or oprops.get("part") != "head":
                    errors.append({
                        "kind": "broken_bed",
                        "pos": (x, y, z),
                        "msg": f"{bname} foot missing matching head (found {oname})",
                    })
            elif part == "head":
                oname, oprops = get_block((x - dx, y, z - dz))
                if oname != bname or oprops.get("part") != "foot":
                    errors.append({
                        "kind": "broken_bed",
                        "pos": (x, y, z),
                        "msg": f"{bname} head missing matching foot (found {oname})",
                    })
            below, _ = get_block((x, y - 1, z))
            if y > 0 and not is_supportive(below):
                errors.append({
                    "kind": "floating_block",
                    "pos": (x, y, z),
                    "msg": f"{bname} floating over {below}",
                })

        # 2c. Floor-dependent decorative blocks
        if bname in FLOOR_DEPENDENT_BLOCKS or bname.endswith("_carpet"):
            if y > 0:
                below, _ = get_block((x, y - 1, z))
                if not is_supportive(below):
                    errors.append({
                        "kind": "floating_block",
                        "pos": (x, y, z),
                        "msg": f"{bname} floating over {below}",
                    })

        # 2d. Vanilla torches & lanterns
        if bname in ("minecraft:torch", "minecraft:soul_torch", "minecraft:redstone_torch"):
            below, _ = get_block((x, y - 1, z))
            if y > 0 and not is_supportive(below):
                errors.append({
                    "kind": "floating_block",
                    "pos": (x, y, z),
                    "msg": f"{bname} floating over {below}",
                })
        elif bname in ("minecraft:wall_torch", "minecraft:soul_wall_torch", "minecraft:redstone_wall_torch"):
            facing = props.get("facing", "north")
            dx, _, dz = FACING_DELTA.get(facing, (0, 0, -1))
            # Wall torch attaches to block behind it (opposite facing)
            behind, _ = get_block((x - dx, y, z - dz))
            if not is_supportive(behind):
                errors.append({
                    "kind": "floating_block",
                    "pos": (x, y, z),
                    "msg": f"{bname} (facing={facing}) not attached to solid block (behind={behind})",
                })
        elif bname in ("minecraft:lantern", "minecraft:soul_lantern"):
            hanging = props.get("hanging", "false") == "true"
            if hanging:
                above, _ = get_block((x, y + 1, z))
                if y + 1 < sy and not is_supportive(above):
                    errors.append({
                        "kind": "floating_block",
                        "pos": (x, y, z),
                        "msg": f"hanging {bname} has unsupported block above ({above})",
                    })
            else:
                below, _ = get_block((x, y - 1, z))
                if y > 0 and not is_supportive(below):
                    errors.append({
                        "kind": "floating_block",
                        "pos": (x, y, z),
                        "msg": f"standing {bname} floating over {below}",
                    })

        # 2e. Noren curtain placement check (must sit above a walkable opening, not blocking floor)
        if bname == "shinobi:noren_curtain":
            below, _ = get_block((x, y - 1, z))
            if y > 0 and is_solid_full(below):
                warnings.append({
                    "kind": "noren_on_floor",
                    "pos": (x, y, z),
                    "msg": f"shinobi:noren_curtain sits directly on solid block {below}",
                })

        # 2e2. Phase 3B-3: floating bonsai shelf / unsupported shoji_panel
        if bname == "shinobi:bonsai_tree" and y > 0:
            below, bprops = get_block((x, y - 1, z))
            if below.endswith("_slab") and bprops.get("type") == "top":
                errors.append({
                    "kind": "floating_shelf",
                    "pos": (x, y, z),
                    "msg": f"shinobi:bonsai_tree rests on floating top slab {below} (use full floor-seated pedestal)",
                })
        if bname == "shinobi:shoji_panel" and y > 0:
            below, _ = get_block((x, y - 1, z))
            if not is_supportive(below):
                above, _ = get_block((x, y + 1, z))
                ew_supported = is_solid_full(get_block((x - 1, y, z))[0]) and is_solid_full(get_block((x + 1, y, z))[0])
                ns_supported = is_solid_full(get_block((x, y, z - 1))[0]) and is_solid_full(get_block((x, y, z + 1))[0])
                if not (is_solid_full(above) and (ew_supported or ns_supported)):
                    errors.append({
                        "kind": "floating_shoji",
                        "pos": (x, y, z),
                        "msg": f"shinobi:shoji_panel floating over {below}",
                    })

        # 2f. Stair headroom check (only for bottom-half stairs that look like walkable indoor steps)
        if bname.endswith("_stairs") and props.get("half", "bottom") == "bottom":
            above1, a1p = get_block((x, y + 1, z))
            above2, a2p = get_block((x, y + 2, z))
            above3, a3p = get_block((x, y + 3, z))
            facing = props.get("facing", "north")
            dx, _, dz = FACING_DELTA.get(facing, (0, 0, -1))
            has_ceiling = any(is_solid_full(get_block((x, yy, z))[0]) for yy in range(y + 1, sy))
            if has_ceiling:
                behind_floor, _ = get_block((x - dx, y - 1, z - dz))
                behind_has_support = (
                    is_solid_full(behind_floor)
                    or behind_floor.endswith("_stairs")
                    or behind_floor.endswith("_slab")
                )
                behind_has_ceiling = any(
                    is_solid_full(get_block((x - dx, yy, z - dz))[0]) for yy in range(y + 1, sy)
                )
                behind_ok = (
                    behind_has_support
                    and behind_has_ceiling
                    and is_stair_walkable_space(get_block((x - dx, y, z - dz))[0], {})
                    and is_stair_walkable_space(get_block((x - dx, y + 1, z - dz))[0], {})
                )
                if not is_stair_walkable_space(above1, a1p):
                    if behind_ok:
                        warnings.append({
                            "kind": "stair_headroom",
                            "pos": (x, y, z),
                            "msg": f"{bname} (facing={facing}) has low headroom (y+1={above1}, y+2={above2})",
                        })
                elif not is_stair_walkable_space(above2, a2p):
                    if behind_ok:
                        warnings.append({
                            "kind": "stair_headroom",
                            "pos": (x, y, z),
                            "msg": f"{bname} (facing={facing}) has only 1 block headroom (y+2={above2})",
                        })
                elif not is_stair_walkable_space(above3, a3p):
                    # Verify this is part of an ascending staircase (next step up is stairs or solid landing)
                    next_up, _ = get_block((x + dx, y + 1, z + dz))
                    if behind_ok and next_up.endswith("_stairs"):
                        errors.append({
                            "kind": "stair_headroom_3",
                            "pos": (x, y, z),
                            "msg": f"{bname} (facing={facing}) lacks 3-block headroom (y+3={above3})",
                        })
                # Phase 3C-3: Check flush no-jump top step on Kage buildings
                if path.name in ("konoha_plaza.nbt", "suna_dome.nbt", "kiri_tower.nbt", "kumo_peak_tower.nbt", "iwa_keep.nbt"):
                    next_up, _ = get_block((x + dx, y + 1, z + dz))
                    next_same, _ = get_block((x + dx, y, z + dz))
                    if is_solid_full(next_up) and not next_up.endswith("_stairs") and is_solid_full(next_same):
                        # Only flag if the block above next_up is open (meaning a walkable upper floor edge forcing a 1-block jump)
                        if is_stair_walkable_space(*get_block((x + dx, y + 2, z + dz))):
                            errors.append({
                                "kind": "stair_top_jump",
                                "pos": (x, y, z),
                                "msg": f"{bname} top step requires jumping onto full block {next_up} at ({x + dx},{y + 1},{z + dz})",
                            })
                    # Warn if a shoji_panel window directly touches the stair step side/back
                    for ox, oz in ((-dz, dx), (dz, -dx)):
                        side_blk, _ = get_block((x + ox, y + 1, z + oz))
                        if side_blk == "shinobi:shoji_panel":
                            warnings.append({
                                "kind": "stair_window_clash",
                                "pos": (x, y, z),
                                "msg": f"{bname} crosses beside shoji_panel at ({x + ox},{y + 1},{z + oz})",
                            })

    # 3. Interior dark pocket check (heuristic: covered walkable floor cells far from any light)
    if check_lights and path.name not in EXCLUDED_INTERIOR_LIGHT_FILES:
        dark_cells: list[tuple[int, int, int]] = []
        for (x, y, z), (bname, props) in grid.items():
            if not is_solid_full(bname):
                continue
            head1, h1p = get_block((x, y + 1, z))
            head2, h2p = get_block((x, y + 2, z))
            if not (is_passable_for_player(head1, h1p) and is_passable_for_player(head2, h2p)):
                continue
            # Require roof above AND at least 3 surrounding horizontal walls within 8 blocks
            if not any(is_solid_full(get_block((x, yy, z))[0]) for yy in range(y + 3, sy)):
                continue
            walls = 0
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dist in range(1, 9):
                    nb, _ = get_block((x + dx * dist, y + 1, z + dz * dist))
                    if is_solid_full(nb):
                        walls += 1
                        break
            if walls < 3:
                continue
            if not lights:
                dark_cells.append((x, y + 1, z))
            else:
                min_dist = min(abs(x - lx) + abs((y + 1) - ly) + abs(z - lz) for lx, ly, lz in lights)
                if min_dist > light_radius:
                    dark_cells.append((x, y + 1, z))
        if dark_cells:
            warnings.append({
                "kind": "dark_interior",
                "pos": dark_cells[0],
                "msg": f"{len(dark_cells)} covered walkable cells > {light_radius} blocks from any light source (sample={dark_cells[0]})",
            })

    # 4. Phase 3B-2 rule: Kumo templates must carry explicit minecraft:air clearing volume
    if path.name.startswith("kumo_"):
        air_blocks = sum(1 for (bn, _) in grid.values() if bn == "minecraft:air")
        total_vol = sx * sy * sz
        if total_vol > 0 and air_blocks < int(total_vol * 0.4):
            errors.append({
                "kind": "kumo_missing_air",
                "pos": None,
                "msg": f"{path.name} has only {air_blocks}/{total_vol} explicit minecraft:air blocks (< 40%) — mountain terrain may clip inside!",
            })

    # 5. Phase 3C-1 rule: pitched kawara roofs must not be clipped open to the sky at y == sy - 1
    if path.name.startswith(("konoha_house", "kiri_house", "kumo_house")):
        top_stairs = [
            ((x, z), props.get("facing", ""))
            for (x, y, z), (bn, props) in grid.items()
            if y == sy - 1 and bn == "shinobi:kawara_stairs"
        ]
        if top_stairs:
            open_ridge = False
            for (x, z), facing in top_stairs:
                dx, _, dz = FACING_DELTA.get(facing, (0, 0, -1))
                inward, _ = get_block((x + dx, sy - 1, z + dz))
                if inward == "minecraft:air":
                    # Only flag if the gap is actually over an enclosed interior (solid ceiling/wall on both perpendicular sides)
                    perp_l, _ = get_block((x + dx + dz, sy - 1, z + dz + dx))
                    perp_r, _ = get_block((x + dx - dz, sy - 1, z + dz - dx))
                    if is_solid_full(perp_l) and is_solid_full(perp_r):
                        open_ridge = True
                        break
            if open_ridge:
                errors.append({
                    "kind": "clipped_roof_ridge",
                    "pos": None,
                    "msg": f"{path.name} roof appears clipped open at y={sy - 1} (kawara_stairs open to air without closing ridge cap)",
                })

    # 6. Phase 3C-4 rule: street addon jigsaws must have an unobstructed 3x3x3 entrance apron
    if any(k in path.name for k in ("_main_street", "_entrance_street", "_crossroad", "_avenue", "_bridge", "_stone_bridge")):
        inward = {"west_up": (1, 0), "east_up": (-1, 0), "north_up": (0, 1), "south_up": (0, -1)}
        obstruct = ("wool", "carpet", "fence", "crafting_table", "barrel", "_log", "leaves")
        for (x, y, z), (bn, pr) in grid.items():
            if bn != "minecraft:jigsaw":
                continue
            pool_name = jigsaw_pools.get((x, y, z), "")
            if not (pool_name.endswith("_village_addons") or pool_name.endswith("_unique")):
                continue
            orient = pr.get("orientation", "")
            if orient not in inward:
                continue
            dx, dz = inward[orient]
            px, pz = -dz, dx
            for depth in range(0, 3):
                for width in range(-1, 2):
                    for dy in range(0, 3):
                        nb, _ = get_block((x + dx * depth + px * width, y + dy, z + dz * depth + pz * width))
                        if any(tok in nb for tok in obstruct):
                            errors.append({
                                "kind": "entrance_obstruction",
                                "pos": (x + dx * depth + px * width, y + dy, z + dz * depth + pz * width),
                                "msg": f"Street entrance obstructed by {nb} in front of {orient} jigsaw ({x},{y},{z})",
                            })

    # 7. Phase 3C-5 rule: standalone vertical street fence/wall lamp posts must carry a light above
    if any(k in path.name for k in ("street", "crossroad", "plaza", "avenue", "bridge", "courtyard", "pillars")):
        for (x, y, z), (bn, _) in grid.items():
            if not (bn.endswith("_fence") or bn.endswith("_wall")) or y + 1 >= sy:
                continue
            below, _ = get_block((x, y - 1, z))
            above, _ = get_block((x, y + 1, z))
            if below == bn and above == "minecraft:air":
                h_nb = sum(1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if get_block((x + dx, y, z + dz))[0] != "minecraft:air")
                if h_nb == 0:
                    errors.append({
                        "kind": "bare_lamp_post",
                        "pos": (x, y, z),
                        "msg": f"Standalone {bn} lamp post has no lantern/light on top at ({x},{y + 1},{z})",
                    })

    # 8. Phase 3C-6 rule: village gate jigsaws must sit centered on the inner road edge facing south_up
    if path.name in ("konoha_gate.nbt", "suna_gate.nbt", "kiri_gate.nbt", "kumo_gate.nbt", "iwa_gate.nbt"):
        gate_jigsaws = [
            ((x, y, z), pr.get("orientation", ""))
            for (x, y, z), (bn, pr) in grid.items()
            if bn == "minecraft:jigsaw"
        ]
        expected_pos = (sx // 2, 2, sz - 1)
        if len(gate_jigsaws) != 1 or gate_jigsaws[0][0] != expected_pos or gate_jigsaws[0][1] != "south_up":
            errors.append({
                "kind": "gate_jigsaw_misaligned",
                "pos": gate_jigsaws[0][0] if gate_jigsaws else None,
                "msg": f"{path.name} jigsaw must be single at {expected_pos} facing south_up (found {gate_jigsaws})",
            })

    # 9. Phase 3C-7 rule: Kage office chair stair backrest must face away from the desk
    if path.name in ("konoha_plaza.nbt", "suna_dome.nbt", "kiri_tower.nbt", "kumo_peak_tower.nbt", "iwa_keep.nbt"):
        for (x, y, z), (bn, pr) in grid.items():
            if not bn.endswith("_stairs") or pr.get("half", "bottom") != "bottom" or y < 9:
                continue
            facing = pr.get("facing", "")
            if facing not in FACING_DELTA:
                continue
            # Isolated chair: no adjacent stair blocks on same Y level
            adj_stairs = any(
                get_block((x + ox, y, z + oz))[0].endswith("_stairs")
                for ox, oz in ((1, 0), (-1, 0), (0, 1), (0, -1))
            )
            if adj_stairs:
                continue
            dx, _, dz = FACING_DELTA[facing]
            front1, _ = get_block((x + dx, y, z + dz))
            front2, _ = get_block((x + dx * 2, y, z + dz * 2))
            front2_above, _ = get_block((x + dx * 2, y + 1, z + dz * 2))
            if front1 == "minecraft:air" and is_solid_full(front2) and front2_above == "minecraft:air":
                # Also verify the desk block is wide (>= 2 blocks perpendicular) so it's not a pillar
                px, pz = -dz, dx
                if is_solid_full(get_block((x + dx * 2 + px, y, z + dz * 2 + pz))[0]) or is_solid_full(get_block((x + dx * 2 - px, y, z + dz * 2 - pz))[0]):
                    errors.append({
                        "kind": "kage_chair_backwards",
                        "pos": (x, y, z),
                        "msg": f"Kage chair {bn} (facing={facing}) backrest faces toward desk at ({x + dx * 2},{y},{z + dz * 2})",
                    })

    return errors, warnings, jigsaw_count


def audit_unique_gate_pools() -> list[str]:
    pool_dir = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "worldgen" / "template_pool"
    errs: list[str] = []
    pools: dict[str, list[str]] = {}
    for p in sorted(pool_dir.glob("*.json")):
        data = json.loads(p.read_text(encoding="utf-8"))
        locs = [el.get("element", {}).get("location", "") for el in data.get("elements", [])]
        pools[f"shinobi:{p.stem}"] = locs
        if p.name.endswith("_village_addons.json") or p.name.endswith("_streets.json"):
            for loc in locs:
                if loc.endswith("_gate"):
                    errs.append(f"{p.name} must not contain gate template '{loc}' (use *_gate_unique.json instead)")
    for v in ("konoha", "suna", "kiri", "kumo", "iwa"):
        up = pool_dir / f"{v}_gate_unique.json"
        if not up.is_file():
            errs.append(f"Missing unique gate template pool: {up.name}")
            continue
        # BFS reachability & boulevard segment depth from shinobi:<v>_village start_pool -> shinobi:<v>_gate
        target_gate = f"shinobi:{v}_gate"
        visited_pools: set[str] = set()
        queue: list[tuple[str, int]] = [(f"shinobi:{v}_village", 0)]
        found_depth: int | None = None
        while queue and found_depth is None:
            cur, depth = queue.pop(0)
            if cur in visited_pools:
                continue
            visited_pools.add(cur)
            for loc in pools.get(cur, []):
                if loc == target_gate:
                    found_depth = depth
                    break
                if loc.startswith("shinobi:"):
                    nbt_path = STRUCT_DIR / (loc.split(":", 1)[1] + ".nbt")
                    if nbt_path.is_file():
                        root = NBTReader(gzip.decompress(nbt_path.read_bytes())).read_root()
                        pal = root["palette"]
                        for b in root["blocks"]:
                            if pal[b["state"]]["Name"] == "minecraft:jigsaw":
                                nxt = b.get("nbt", {}).get("pool", "")
                                if nxt.startswith("shinobi:") and nxt not in visited_pools:
                                    queue.append((nxt, depth + 1))
        if found_depth is None:
            errs.append(f"Gate '{target_gate}' is unreachable from start_pool 'shinobi:{v}_village'")
        elif v in ("suna", "kiri", "kumo", "iwa") and found_depth < 3:
            errs.append(
                f"gate_too_close_to_center: Gate '{target_gate}' is at pool depth {found_depth} "
                f"(requires >= 3: plaza -> entrance_1 -> entrance_2 -> gate)"
            )
    return errs


def main() -> int:
    parser = argparse.ArgumentParser(description="Audit all Shinobi structure .nbt files.")
    parser.add_argument("--no-lights", action="store_true", help="Skip interior light distance heuristic.")
    parser.add_argument("--light-radius", type=int, default=10, help="Max Manhattan distance to a light source (default: 10).")
    parser.add_argument("--json", action="store_true", help="Emit machine-readable JSON summary.")
    parser.add_argument("--strict-warnings", action="store_true", help="Fail if warnings are present too.")
    args = parser.parse_args()

    blockstate_specs = load_shinobi_blockstates()
    nbt_files = sorted(STRUCT_DIR.glob("*.nbt"))
    if not nbt_files:
        print(f"No .nbt files found in {STRUCT_DIR}", file=sys.stderr)
        return 1

    total_errors = 0
    total_warnings = 0
    total_jigsaws = 0
    report = {}

    pool_errors = audit_unique_gate_pools()
    for pe in pool_errors:
        print(f"ERROR   unique_gate_pool: {pe}", file=sys.stderr)
    total_errors += len(pool_errors)

    for path in nbt_files:
        errs, warns, jigsaws = audit_structure(
            path,
            blockstate_specs,
            check_lights=not args.no_lights,
            light_radius=args.light_radius,
        )
        total_errors += len(errs)
        total_warnings += len(warns)
        total_jigsaws += jigsaws
        if errs or warns:
            report[path.name] = {"errors": errs, "warnings": warns, "jigsaws": jigsaws}

    if args.json:
        print(json.dumps({
            "files": len(nbt_files),
            "total_errors": total_errors,
            "total_warnings": total_warnings,
            "total_jigsaws": total_jigsaws,
            "report": report,
        }, indent=2))
    else:
        print(f"Audited {len(nbt_files)} structure .nbt files ({total_jigsaws} total jigsaws).")
        for fname, info in sorted(report.items()):
            print(f"\n[{fname}] ({len(info['errors'])} errors, {len(info['warnings'])} warnings, {info['jigsaws']} jigsaws)")
            for e in info["errors"][:15]:
                print(f"  ERROR   {e['kind']} {e['pos']}: {e['msg']}")
            if len(info["errors"]) > 15:
                print(f"  ... +{len(info['errors']) - 15} more errors")
            for w in info["warnings"][:10]:
                print(f"  WARNING {w['kind']} {w['pos']}: {w['msg']}")
            if len(info["warnings"]) > 10:
                print(f"  ... +{len(info['warnings']) - 10} more warnings")
        print(f"\nSummary: {total_errors} errors, {total_warnings} warnings across {len(nbt_files)} structures.")

    if total_errors > 0 or (args.strict_warnings and total_warnings > 0):
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
