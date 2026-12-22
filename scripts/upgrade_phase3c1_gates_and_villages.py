#!/usr/bin/env python3
"""
Phase 3C-1 structure generator & patcher (pure Python stdlib).

1. Retargets the south ('south_up') minecraft:jigsaw block of all 5 village center
   templates (konoha_plaza, suna_dome, kiri_tower, kumo_peak_tower, iwa_keep) to
   their dedicated unique gate pool: shinobi:<village>_gate_unique.
2. Rebuilds konoha_gate.nbt, kiri_gate.nbt, kumo_gate.nbt, and suna_gate.nbt with
   layered Shinobi architecture while preserving exact dimensions and jigsaw blocks.
3. Polishes Kumo street contrast (deepslate_bricks border + sparser lantern posts),
   Suna avenue arches, Kiri canal bridge arches, and Konoha street stall density.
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
    ensure_state,
    get_props,
    make_palette_entry,
    rebuild_index,
)
from upgrade_phase3b3_iwa_gate import GateBuilder  # noqa: E402

REPO_ROOT = SCRIPT_DIR.parent
STRUCT_DIR = REPO_ROOT / "src" / "main" / "resources" / "data" / "shinobi" / "structure"


def retarget_center_south_jigsaw(filename: str, village: str) -> None:
    path = STRUCT_DIR / filename
    root_name, root = NBTCodec.load(path)
    palette = root["palette"][1]
    blocks = root["blocks"][1]
    target_pool = f"shinobi:{village}_gate_unique"
    changed = 0
    for b in blocks:
        st_idx = b["state"][1]
        entry = palette[st_idx]
        if entry["Name"][1] == "minecraft:jigsaw":
            props = get_props(entry)
            if props.get("orientation") == "south_up":
                nbt = b["nbt"][1]
                old_pool = nbt["pool"][1]
                nbt["pool"] = (TAG_STRING, target_pool)
                print(f"[JIGSAW] {filename} south_up: {old_pool} -> {target_pool}")
                changed += 1
    if changed != 1:
        raise RuntimeError(f"Expected exactly 1 south_up jigsaw in {filename}, found {changed}")
    NBTCodec.save(path, root_name, root)


def build_konoha_gate() -> None:
    # Exact size [25, 18, 15], jigsaw at [12, 2, 14]
    g = GateBuilder(25, 18, 15)
    g.clear(0, 0, 0, 24, 17, 14)

    # Stone brick & grass base + clean stone road
    g.fill(0, 0, 0, 24, 0, 14, "minecraft:stone_bricks")
    g.fill(0, 1, 0, 24, 1, 14, "minecraft:grass_block")
    g.fill(9, 1, 0, 15, 1, 14, "minecraft:stone_bricks")
    g.fill(10, 1, 0, 14, 1, 14, "minecraft:polished_andesite")

    # Side curtain walls (x=0..6 and x=18..24, z=5..8) with stone base, green accent & kawara coping
    for wx1, wx2 in ((0, 6), (18, 24)):
        g.fill(wx1, 2, 5, wx2, 3, 8, "minecraft:stone_bricks")
        g.fill(wx1, 4, 5, wx2, 8, 8, "minecraft:green_terracotta")
        g.fill(wx1, 8, 5, wx2, 8, 8, "minecraft:dark_oak_planks")
        g.fill(wx1, 9, 4, wx2, 9, 9, "shinobi:kawara_slab", {"type": "bottom"})

    # Twin Konoha timber-framed watchtowers (x=4..8 and x=16..20, z=2..11)
    for tx1, tx2 in ((4, 8), (16, 20)):
        g.fill(tx1, 2, 2, tx2, 4, 11, "minecraft:stone_bricks")
        g.ring(tx1, 2, tx2, 11, 5, 11, "minecraft:green_terracotta")
        # Dark oak & shikkui timber framing corners
        for cx in (tx1, tx2):
            for cz in (2, 11):
                g.fill(cx, 2, cz, cx, 12, cz, "minecraft:dark_oak_log", {"axis": "y"})
        # Upper plaster panel & recessed windows
        g.ring(tx1, 2, tx2, 11, 9, 11, "shinobi:shikkui_plaster")
        mid_x = (tx1 + tx2) // 2
        g.set(mid_x, 9, 11, "shinobi:shoji_panel", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
        g.set(mid_x, 10, 11, "shinobi:shoji_panel", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
        g.set(mid_x, 9, 2, "shinobi:shoji_panel", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
        g.set(mid_x, 10, 2, "shinobi:shoji_panel", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
        # Tower floor/ceiling
        g.fill(tx1 + 1, 12, 3, tx2 - 1, 12, 10, "minecraft:dark_oak_planks")
        # Stepped kawara hipped tower roof (y=13..15)
        g.fill(tx1 - 1, 13, 1, tx2 + 1, 13, 12, "shinobi:kawara_tiles")
        g.fill(tx1, 14, 2, tx2, 14, 11, "shinobi:kawara_tiles")
        g.fill(tx1 + 1, 15, 3, tx2 - 1, 15, 10, "shinobi:kawara_slab", {"type": "bottom"})

    # Central gatehouse lintel & stepped kawara roof (x=9..15, z=3..10)
    g.fill(9, 8, 3, 15, 11, 10, "minecraft:dark_oak_planks")
    g.fill(9, 9, 3, 15, 10, 3, "minecraft:green_terracotta")
    g.fill(9, 9, 10, 15, 10, 10, "minecraft:green_terracotta")
    g.set(12, 10, 10, "minecraft:ochre_froglight")
    g.set(12, 10, 3, "minecraft:ochre_froglight")
    # Grand layered kawara roof crown spanning archway (y=12..15)
    g.fill(8, 12, 2, 16, 12, 11, "shinobi:kawara_tiles")
    for x in range(8, 17):
        g.set(x, 12, 1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        g.set(x, 12, 12, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    g.fill(8, 13, 3, 16, 13, 10, "shinobi:kawara_tiles")
    g.fill(9, 14, 4, 15, 14, 9, "shinobi:kawara_tiles")
    g.fill(9, 15, 5, 15, 15, 8, "shinobi:kawara_slab", {"type": "bottom"})

    # Clear wide 7-wide arched entrance passage (x=9..15, y=2..7, z=3..10)
    g.clear(9, 2, 3, 15, 7, 10)
    for az in (3, 10):
        g.set(9, 7, az, "minecraft:dark_oak_stairs", {"facing": "east", "half": "top"})
        g.set(15, 7, az, "minecraft:dark_oak_stairs", {"facing": "west", "half": "top"})
    g.set(12, 7, 5, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})
    g.set(12, 7, 8, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

    # Flanking outdoor stone_lantern pedestals
    for lx in (8, 16):
        g.set(lx, 2, 12, "minecraft:stone_bricks")
        g.set(lx, 3, 12, "shinobi:stone_lantern", {"facing": "south"})
        g.set(lx, 2, 1, "minecraft:stone_bricks")
        g.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": "north"})

    g.jigsaw(12, 2, 14, "south_up", "shinobi:entry", "shinobi:entry",
             "minecraft:empty", "minecraft:air", "rollable")
    g.save(STRUCT_DIR / "konoha_gate.nbt")


def build_kiri_gate() -> None:
    # Exact size [23, 17, 15], jigsaw at [11, 2, 14]
    g = GateBuilder(23, 17, 15)
    g.clear(0, 0, 0, 22, 16, 14)

    g.fill(0, 0, 0, 22, 0, 14, "minecraft:dark_prismarine")
    g.fill(0, 1, 0, 22, 1, 14, "minecraft:stone_bricks")
    g.fill(8, 1, 0, 14, 1, 14, "minecraft:prismarine_bricks")
    # Framed Mist Village canal basins flanking the front gate approach (never touching boundary edges)
    g.fill(1, 1, 10, 2, 1, 12, "minecraft:water")
    g.fill(20, 1, 10, 21, 1, 12, "minecraft:water")

    # Flanking layered walls (x=0..4, x=18..22)
    for wx1, wx2 in ((0, 4), (18, 22)):
        g.fill(wx1, 2, 5, wx2, 4, 8, "minecraft:stone_bricks")
        g.fill(wx1, 5, 5, wx2, 8, 8, "minecraft:dark_prismarine")
        g.fill(wx1, 9, 4, wx2, 9, 9, "shinobi:kawara_slab", {"type": "bottom"})

    # Twin dark prismarine & stone-brick towers (x=3..7 and x=15..19, z=2..11)
    for tx1, tx2 in ((3, 7), (15, 19)):
        g.fill(tx1, 2, 2, tx2, 4, 11, "minecraft:stone_bricks")
        g.ring(tx1, 2, tx2, 11, 5, 10, "minecraft:dark_prismarine")
        g.ring(tx1, 2, tx2, 11, 7, 7, "minecraft:prismarine_bricks")
        for cx in (tx1, tx2):
            for cz in (2, 11):
                g.fill(cx, 2, cz, cx, 10, cz, "minecraft:stone_bricks")
        mid_x = (tx1 + tx2) // 2
        for wz in (2, 11):
            g.set(mid_x, 8, wz, "minecraft:sea_lantern")
            g.set(mid_x, 9, wz, "minecraft:glass")
        g.fill(tx1 + 1, 11, 3, tx2 - 1, 11, 10, "minecraft:dark_prismarine")
        # Pitched kawara eaves crown
        g.fill(tx1 - 1, 12, 1, tx2 + 1, 12, 12, "shinobi:kawara_tiles")
        g.fill(tx1, 13, 2, tx2, 13, 11, "shinobi:kawara_tiles")
        g.fill(tx1 + 1, 14, 4, tx2 - 1, 14, 9, "shinobi:kawara_slab", {"type": "bottom"})

    # Central stepped arch bridge + kawara roof (x=8..14, z=3..10)
    g.fill(8, 2, 3, 14, 10, 10, "minecraft:dark_prismarine")
    g.fill(8, 9, 3, 14, 9, 3, "minecraft:prismarine_bricks")
    g.fill(8, 9, 10, 14, 9, 10, "minecraft:prismarine_bricks")
    g.set(11, 9, 10, "minecraft:sea_lantern")
    g.set(11, 9, 3, "minecraft:sea_lantern")
    g.fill(7, 11, 2, 15, 11, 11, "shinobi:kawara_tiles")
    for x in range(7, 16):
        g.set(x, 11, 1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        g.set(x, 11, 12, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    g.fill(8, 12, 3, 14, 12, 10, "shinobi:kawara_tiles")
    g.fill(9, 13, 5, 13, 13, 8, "shinobi:kawara_slab", {"type": "bottom"})

    # Carve 5-wide arched canal-village gateway (x=9..13, y=2..7, z=3..10)
    g.clear(9, 2, 3, 13, 6, 10)
    g.clear(10, 7, 3, 12, 7, 10)
    for az in (3, 6, 7, 10):
        g.set(9, 6, az, "minecraft:dark_prismarine_stairs", {"facing": "east", "half": "top"})
        g.set(13, 6, az, "minecraft:dark_prismarine_stairs", {"facing": "west", "half": "top"})
        g.set(10, 7, az, "minecraft:dark_prismarine_stairs", {"facing": "east", "half": "top"})
        g.set(12, 7, az, "minecraft:dark_prismarine_stairs", {"facing": "west", "half": "top"})
    g.set(11, 7, 5, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})
    g.set(11, 7, 8, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

    for lx in (7, 15):
        g.set(lx, 2, 12, "minecraft:dark_prismarine")
        g.set(lx, 3, 12, "shinobi:stone_lantern", {"facing": "south"})
        g.set(lx, 2, 1, "minecraft:dark_prismarine")
        g.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": "north"})

    g.jigsaw(11, 2, 14, "south_up", "shinobi:entry", "shinobi:entry",
             "minecraft:empty", "minecraft:air", "rollable")
    g.save(STRUCT_DIR / "kiri_gate.nbt")


def build_kumo_gate() -> None:
    # Exact size [23, 18, 15], jigsaw at [11, 2, 14]
    g = GateBuilder(23, 18, 15)
    g.clear(0, 0, 0, 22, 17, 14)

    g.fill(0, 0, 0, 22, 0, 14, "minecraft:deepslate_bricks")
    g.fill(0, 1, 0, 22, 1, 14, "minecraft:polished_diorite")
    g.fill(8, 1, 0, 14, 1, 14, "minecraft:quartz_bricks")
    for z in range(0, 15):
        g.set(8, 1, z, "minecraft:deepslate_bricks")
        g.set(14, 1, z, "minecraft:deepslate_bricks")

    # Side curtain walls with dark base + kawara coping
    for wx1, wx2 in ((0, 4), (18, 22)):
        g.fill(wx1, 2, 5, wx2, 3, 8, "minecraft:deepslate_bricks")
        g.fill(wx1, 4, 5, wx2, 8, 8, "minecraft:quartz_bricks")
        g.fill(wx1, 9, 4, wx2, 9, 9, "shinobi:kawara_slab", {"type": "bottom"})

    # Twin high-contrast white & dark timber towers (x=3..7 and x=15..19, z=2..11)
    for tx1, tx2 in ((3, 7), (15, 19)):
        g.fill(tx1, 2, 2, tx2, 4, 11, "minecraft:deepslate_bricks")
        g.ring(tx1, 2, tx2, 11, 5, 10, "minecraft:quartz_bricks")
        g.ring(tx1, 2, tx2, 11, 8, 8, "shinobi:shikkui_timber_wall", {"axis": "y"})
        for cx in (tx1, tx2):
            for cz in (2, 11):
                g.fill(cx, 2, cz, cx, 11, cz, "shinobi:shikkui_timber_wall", {"axis": "y"})
        mid_x = (tx1 + tx2) // 2
        for wz in (2, 11):
            g.set(mid_x, 6, wz, "minecraft:blue_terracotta")
            g.set(mid_x, 9, wz, "minecraft:glass")
        g.fill(tx1 + 1, 11, 3, tx2 - 1, 11, 10, "minecraft:blue_terracotta")
        # Kawara tiled mountain roof + lightning rods
        g.fill(tx1 - 1, 12, 1, tx2 + 1, 12, 12, "shinobi:kawara_tiles")
        g.fill(tx1, 13, 2, tx2, 13, 11, "shinobi:kawara_tiles")
        g.fill(tx1 + 1, 14, 4, tx2 - 1, 14, 9, "shinobi:kawara_slab", {"type": "bottom"})
        g.set(mid_x, 15, 6, "minecraft:lightning_rod", {"facing": "up"})

    # Central deep-set archway & kawara crown
    g.fill(8, 2, 3, 14, 11, 10, "minecraft:quartz_bricks")
    g.fill(8, 9, 3, 14, 10, 3, "minecraft:blue_terracotta")
    g.fill(8, 9, 10, 14, 10, 10, "minecraft:blue_terracotta")
    g.fill(7, 12, 2, 15, 12, 11, "shinobi:kawara_tiles")
    for x in range(7, 16):
        g.set(x, 12, 1, "shinobi:kawara_stairs", {"facing": "south", "half": "bottom"})
        g.set(x, 12, 12, "shinobi:kawara_stairs", {"facing": "north", "half": "bottom"})
    g.fill(8, 13, 3, 14, 13, 10, "shinobi:kawara_tiles")
    g.fill(9, 14, 5, 13, 14, 8, "shinobi:kawara_slab", {"type": "bottom"})
    g.set(11, 15, 6, "minecraft:lightning_rod", {"facing": "up"})

    # Carve 5-wide deep arch (x=9..13, y=2..7, z=3..10)
    g.clear(9, 2, 3, 13, 6, 10)
    g.clear(10, 7, 3, 12, 7, 10)
    for az in (3, 6, 7, 10):
        g.set(9, 6, az, "minecraft:deepslate_brick_stairs", {"facing": "east", "half": "top"})
        g.set(13, 6, az, "minecraft:deepslate_brick_stairs", {"facing": "west", "half": "top"})
        g.set(10, 7, az, "minecraft:deepslate_brick_stairs", {"facing": "east", "half": "top"})
        g.set(12, 7, az, "minecraft:deepslate_brick_stairs", {"facing": "west", "half": "top"})
    g.set(11, 7, 5, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})
    g.set(11, 7, 8, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

    for lx in (7, 15):
        g.set(lx, 2, 12, "minecraft:deepslate_bricks")
        g.set(lx, 3, 12, "shinobi:stone_lantern", {"facing": "south"})
        g.set(lx, 2, 1, "minecraft:deepslate_bricks")
        g.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": "north"})

    g.jigsaw(11, 2, 14, "south_up", "shinobi:entry", "shinobi:entry",
             "minecraft:empty", "minecraft:air", "rollable")
    g.save(STRUCT_DIR / "kumo_gate.nbt")


def build_suna_gate() -> None:
    # Exact size [25, 19, 15], jigsaw at [12, 2, 14]
    g = GateBuilder(25, 19, 15)
    g.clear(0, 0, 0, 24, 18, 14)

    g.fill(0, 0, 0, 24, 0, 14, "minecraft:sandstone")
    g.fill(0, 1, 0, 24, 1, 14, "minecraft:smooth_sandstone")
    g.fill(9, 1, 0, 15, 1, 14, "minecraft:cut_sandstone")

    # Flanking canyon fortress buttressed walls
    for wx1, wx2 in ((0, 4), (20, 24)):
        g.fill(wx1, 2, 5, wx2, 4, 8, "minecraft:cut_sandstone")
        g.fill(wx1, 5, 5, wx2, 9, 8, "minecraft:sandstone")
        g.fill(wx1, 9, 5, wx2, 9, 8, "minecraft:terracotta")
        for x in range(wx1, wx2 + 1):
            if x % 2 == 0:
                g.set(x, 10, 5, "minecraft:cut_sandstone")
                g.set(x, 10, 8, "minecraft:cut_sandstone")

    # Twin projecting desert watchtowers (x=2..7 and x=17..22, z=2..11)
    for tx1, tx2 in ((2, 7), (17, 22)):
        g.fill(tx1, 2, 2, tx2, 5, 11, "minecraft:cut_sandstone")
        g.ring(tx1, 2, tx2, 11, 6, 12, "minecraft:sandstone")
        g.ring(tx1, 2, tx2, 11, 8, 8, "minecraft:terracotta")
        g.ring(tx1, 2, tx2, 11, 11, 11, "minecraft:chiseled_sandstone")
        # Projecting corner buttresses
        for bx in (tx1, tx2):
            for bz in (2, 11):
                g.fill(bx, 2, bz, bx, 12, bz, "minecraft:cut_sandstone")
                out_z = bz - 1 if bz == 2 else bz + 1
                g.fill(bx, 2, out_z, bx, 4, out_z, "minecraft:cut_sandstone")
                g.set(bx, 5, out_z, "minecraft:sandstone_stairs",
                      {"facing": "south" if bz == 2 else "north", "half": "bottom"})
        mid_x = (tx1 + tx2) // 2
        for wz in (2, 11):
            g.set(mid_x, 9, wz, "minecraft:ochre_froglight")
            g.set(mid_x, 10, wz, "minecraft:sandstone_wall")
        g.fill(tx1 + 1, 13, 3, tx2 - 1, 13, 10, "minecraft:smooth_sandstone")
        # Crenellated sandstone & terracotta battlements
        for x in range(tx1, tx2 + 1):
            g.set(x, 14, 2, "minecraft:terracotta" if x % 2 == 0 else "minecraft:sandstone_wall")
            g.set(x, 14, 11, "minecraft:terracotta" if x % 2 == 0 else "minecraft:sandstone_wall")
        for z in range(3, 11):
            g.set(tx1, 14, z, "minecraft:sandstone_wall" if z % 2 == 1 else "minecraft:terracotta")
            g.set(tx2, 14, z, "minecraft:sandstone_wall" if z % 2 == 1 else "minecraft:terracotta")

    # Central fortress bridge & curved sandstone arch (x=8..16, z=3..10)
    g.fill(8, 2, 3, 16, 11, 10, "minecraft:sandstone")
    g.fill(8, 9, 3, 16, 10, 3, "minecraft:terracotta")
    g.fill(8, 9, 10, 16, 10, 10, "minecraft:terracotta")
    g.fill(8, 11, 2, 16, 11, 11, "minecraft:cut_sandstone")
    g.set(12, 10, 10, "minecraft:ochre_froglight")
    g.set(12, 10, 3, "minecraft:ochre_froglight")
    for x in range(8, 17):
        g.set(x, 12, 2, "minecraft:terracotta" if x % 2 == 0 else "minecraft:sandstone_wall")
        g.set(x, 12, 11, "minecraft:terracotta" if x % 2 == 0 else "minecraft:sandstone_wall")

    # Wide 5-wide, 6-high curved sandstone archway (x=10..14, y=2..7, z=3..10)
    g.clear(10, 2, 3, 14, 6, 10)
    g.clear(11, 7, 3, 13, 7, 10)
    for az in (3, 6, 7, 10):
        g.set(10, 6, az, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
        g.set(14, 6, az, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
        g.set(11, 7, az, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
        g.set(13, 7, az, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
        g.set(12, 7, az, "minecraft:sandstone_slab", {"type": "top"})
    g.set(12, 7, 5, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})
    g.set(12, 7, 8, "shinobi:paper_lantern", {"face": "ceiling", "facing": "south"})

    for lx in (8, 16):
        g.set(lx, 2, 12, "minecraft:cut_sandstone")
        g.set(lx, 3, 12, "shinobi:stone_lantern", {"facing": "south"})
        g.set(lx, 2, 1, "minecraft:cut_sandstone")
        g.set(lx, 3, 1, "shinobi:stone_lantern", {"facing": "north"})

    g.jigsaw(12, 2, 14, "south_up", "shinobi:entry", "shinobi:entry",
             "minecraft:empty", "minecraft:air", "rollable")
    g.save(STRUCT_DIR / "suna_gate.nbt")


def polish_kumo_streets() -> None:
    """Add dark deepslate_bricks curb contrast and thin out dense white lightning-rod posts."""
    for fname in ("kumo_sky_bridge.nbt", "kumo_cloud_plaza.nbt"):
        path = STRUCT_DIR / fname
        root_name, root = NBTCodec.load(path)
        palette = root["palette"][1]
        index_map = rebuild_index(palette)
        blocks = root["blocks"][1]
        grid = {tuple(b["pos"][1]): b for b in blocks}
        sx, sy, sz = root["size"][1]

        ds_idx = ensure_state(palette, index_map, "minecraft:deepslate_bricks")
        air_idx = ensure_state(palette, index_map, "minecraft:air")
        curb_changes = 0
        post_removed = 0

        for pos, b in list(grid.items()):
            x, y, z = pos
            nm = palette[b["state"][1]]["Name"][1]
            # Add dark deepslate curb border along road edges at floor level y=1
            if y == 1 and nm in ("minecraft:polished_diorite", "minecraft:quartz_bricks"):
                if fname == "kumo_sky_bridge.nbt" and x in (4, 10) and z % 2 == 0:
                    b["state"] = (TAG_INT, ds_idx)
                    curb_changes += 1
                elif fname == "kumo_cloud_plaza.nbt" and (x in (3, sx - 4) or z in (3, sz - 4)):
                    b["state"] = (TAG_INT, ds_idx)
                    curb_changes += 1
            # Thin out middle lightning-rod lantern posts at z=12 (spacing 6 -> 12 blocks)
            if fname == "kumo_sky_bridge.nbt" and z == 12 and x in (3, 4, 10, 11) and y >= 2:
                if nm in ("minecraft:quartz_pillar", "minecraft:lightning_rod", "minecraft:lantern", "minecraft:quartz_slab"):
                    b["state"] = (TAG_INT, air_idx)
                    post_removed += 1

        NBTCodec.save(path, root_name, root)
        print(f"[POLISH] {fname}: curb_changes={curb_changes}, post_removed={post_removed}")


def polish_suna_and_kiri_arches() -> None:
    """Soften Suna avenue arches with sandstone stairs and Kiri bridge arches with kawara coping."""
    suna_path = STRUCT_DIR / "suna_avenue.nbt"
    rn, root = NBTCodec.load(suna_path)
    pal = root["palette"][1]
    idx_map = rebuild_index(pal)
    blocks = root["blocks"][1]
    grid = {tuple(b["pos"][1]): b for b in blocks}
    e_stair = ensure_state(pal, idx_map, "minecraft:sandstone_stairs", {"facing": "east", "half": "top"})
    w_stair = ensure_state(pal, idx_map, "minecraft:sandstone_stairs", {"facing": "west", "half": "top"})
    changed = 0
    for z in (6, 12, 18):
        for x, st_idx in ((4, e_stair), (10, w_stair)):
            target = grid.get((x, 6, z))
            if target and pal[target["state"][1]]["Name"][1] in ("minecraft:air", "minecraft:chain"):
                target["state"] = (TAG_INT, st_idx)
                changed += 1
    NBTCodec.save(suna_path, rn, root)
    print(f"[POLISH] suna_avenue.nbt: arch_softened={changed}")

    for fname in ("kiri_bridge.nbt", "kiri_canal_plaza.nbt"):
        p = STRUCT_DIR / fname
        rn, root = NBTCodec.load(p)
        pal = root["palette"][1]
        idx_map = rebuild_index(pal)
        blocks = root["blocks"][1]
        grid = {tuple(b["pos"][1]): b for b in blocks}
        k_slab = ensure_state(pal, idx_map, "shinobi:kawara_slab", {"type": "bottom"})
        dp_e = ensure_state(pal, idx_map, "minecraft:dark_prismarine_stairs", {"facing": "east", "half": "top"})
        dp_w = ensure_state(pal, idx_map, "minecraft:dark_prismarine_stairs", {"facing": "west", "half": "top"})
        changed = 0
        for (x, y, z), b in grid.items():
            nm = pal[b["state"][1]]["Name"][1]
            if nm == "minecraft:cyan_terracotta" and y == 7:
                above = grid.get((x, y + 1, z))
                if above and pal[above["state"][1]]["Name"][1] == "minecraft:air":
                    above["state"] = (TAG_INT, k_slab)
                    changed += 1
            if fname == "kiri_bridge.nbt" and y == 6 and z in (6, 12, 18):
                if x == 5 and nm == "minecraft:air":
                    b["state"] = (TAG_INT, dp_e)
                    changed += 1
                elif x == 9 and nm == "minecraft:air":
                    b["state"] = (TAG_INT, dp_w)
                    changed += 1
        NBTCodec.save(p, rn, root)
        print(f"[POLISH] {fname}: kawara_coping_and_curves={changed}")


def polish_konoha_street_stalls() -> None:
    """Thin out duplicate red/green wool market stalls on konoha_main_street so doorways stay open."""
    path = STRUCT_DIR / "konoha_main_street.nbt"
    rn, root = NBTCodec.load(path)
    pal = root["palette"][1]
    idx_map = rebuild_index(pal)
    blocks = root["blocks"][1]
    air_idx = ensure_state(pal, idx_map, "minecraft:air")
    removed = 0
    for b in blocks:
        x, y, z = b["pos"][1]
        nm = pal[b["state"][1]]["Name"][1]
        # Clear stalls near the side addon entries (z=10..14) and reduce density along south end
        if y >= 2 and z in (10, 11, 12, 13, 14) and x in (1, 2, 3, 11, 12, 13):
            if "wool" in nm or "carpet" in nm or nm in ("minecraft:oak_fence", "minecraft:spruce_fence", "minecraft:lantern"):
                b["state"] = (TAG_INT, air_idx)
                removed += 1
    NBTCodec.save(path, rn, root)
    print(f"[POLISH] konoha_main_street.nbt: stall_blocks_cleared={removed}")


def main() -> int:
    print("=== Step 1: Retargeting 5 village center south_up jigsaws to unique gate pools ===")
    for fname, village in (
        ("konoha_plaza.nbt", "konoha"),
        ("suna_dome.nbt", "suna"),
        ("kiri_tower.nbt", "kiri"),
        ("kumo_peak_tower.nbt", "kumo"),
        ("iwa_keep.nbt", "iwa"),
    ):
        retarget_center_south_jigsaw(fname, village)

    print("\n=== Step 2: Rebuilding 4 village gates ===")
    build_konoha_gate()
    build_kiri_gate()
    build_kumo_gate()
    build_suna_gate()

    print("\n=== Step 3: Polishing village streets & arches ===")
    polish_kumo_streets()
    polish_suna_and_kiri_arches()
    polish_konoha_street_stalls()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
