#!/usr/bin/env python3
"""
Reproducible 16x16 RGBA pixel-art texture generator for Shinobi v1.5 Phase 1 items:
- crimson_seal_fragment.png (broken obsidian-crimson glowing seal shard)
- crimson_summoning_seal.png (gold-framed crimson summoning seal medallion)
"""
import os
import struct
import zlib

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/item")


def write_png(path: str, width: int, height: int, rows: list[list[tuple[int, int, int, int]]]) -> None:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    raw = bytearray()
    for row in rows:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r, g, b, a))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def render_grid(grid: list[str], palette: dict[str, tuple[int, int, int, int]], scale: int = 4) -> list[list[tuple[int, int, int, int]]]:
    assert len(grid) == 16
    rows = []
    for line in grid:
        assert len(line) == 16, f"Expected 16 chars, got {len(line)}: {line}"
        scaled_row = []
        for ch in line:
            px = palette[ch]
            for _ in range(scale):
                scaled_row.append(px)
        for _ in range(scale):
            rows.append(scaled_row)
    return rows


def generate_crimson_seal_fragment() -> None:
    palette = {
        ".": (0, 0, 0, 0),
        "o": (26, 14, 18, 255),     # dark obsidian outline
        "d": (56, 22, 30, 255),     # deep obsidian body
        "m": (118, 24, 34, 255),    # dark crimson edge
        "r": (196, 36, 46, 255),    # crimson core
        "b": (245, 78, 72, 255),    # bright crimson glow
        "g": (255, 190, 120, 255),  # hot rune highlight
    }
    grid = [
        "................",
        ".......oo.......",
        "......oddo......",
        ".....odrrdo.....",
        "....odrgbrdo....",
        "....odmbbmdo....",
        "...odmrgrmddo...",
        "...odrbbbrmdo...",
        "..odmrbgrbrdo...",
        "..oddrrmrrmdo...",
        "...odmmrrmddo...",
        "....oddmrdoo....",
        ".....odmmdo.....",
        "......oddo......",
        ".......oo.......",
        "................",
    ]
    out = os.path.join(OUT_DIR, "crimson_seal_fragment.png")
    write_png(out, 64, 64, render_grid(grid, palette))
    print(f"Wrote {os.path.relpath(out, REPO_ROOT)}")


def generate_crimson_summoning_seal() -> None:
    palette = {
        ".": (0, 0, 0, 0),
        "k": (36, 18, 12, 255),     # dark border
        "G": (212, 162, 62, 255),   # gold frame
        "Y": (248, 214, 118, 255),  # gold highlight
        "A": (146, 102, 34, 255),   # antique gold shadow
        "d": (74, 14, 22, 255),     # deep crimson inner
        "m": (132, 22, 34, 255),    # crimson mid
        "r": (208, 38, 48, 255),    # bright crimson
        "b": (252, 92, 82, 255),    # glowing core
        "w": (255, 228, 196, 255),  # pale gold-white spark
    }
    grid = [
        "......kkkk......",
        "....kkGYYGkk....",
        "...kGYdmmYGk....",
        "..kGYdrmmrYGk...",
        ".kGYdrmbbmrYGk..",
        ".kGddrbwwbrddGk.",
        "kGYdrbwwwwbrdYGk",
        "kGdmrbwbbwbrmdGk",
        "kGdmrbwbbwbrmdGk",
        "kGYdrbwwwwbrdYGk",
        ".kGddrbwwbrddGk.",
        ".kGAdrmbbmrdAGk.",
        "..kGAdrmmrdAGk..",
        "...kGAdmmdAGk...",
        "....kkGAAGkk....",
        "......kkkk......",
    ]
    out = os.path.join(OUT_DIR, "crimson_summoning_seal.png")
    write_png(out, 64, 64, render_grid(grid, palette))
    print(f"Wrote {os.path.relpath(out, REPO_ROOT)}")


BLOCK_OUT_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/block")


def generate_valley_altar_textures() -> None:
    top_palette = {
        "o": (22, 22, 28, 255),
        "d": (38, 38, 48, 255),
        "s": (58, 58, 70, 255),
        "e": (78, 78, 92, 255),
        "m": (126, 24, 34, 255),
        "r": (206, 38, 48, 255),
        "b": (252, 92, 82, 255),
        "g": (236, 186, 86, 255),
    }
    top_grid = [
        "oooooooooooooooo",
        "oeeeeeeeeeeeeeeo",
        "oesddddddddddseo",
        "oesdmmmmmmmmmdso",
        "oesdmrrrrrrrmdso",
        "oesdmrddddgrmdso",
        "oesdmrdmmmdrmdso",
        "oesdmrdmbmdrmdso",
        "oesdmrdmbmdrmdso",
        "oesdmrdmmmdrmdso",
        "oesdmrgddddrmdso",
        "oesdmrrrrrrrmdso",
        "oesdmmmmmmmmmdso",
        "oesddddddddddseo",
        "oeeeeeeeeeeeeeeo",
        "oooooooooooooooo",
    ]
    top_out = os.path.join(BLOCK_OUT_DIR, "valley_altar_top.png")
    write_png(top_out, 16, 16, render_grid(top_grid, top_palette, scale=1))
    print(f"Wrote {os.path.relpath(top_out, REPO_ROOT)}")

    side_palette = {
        "o": (20, 20, 26, 255),
        "d": (36, 36, 46, 255),
        "s": (56, 56, 68, 255),
        "e": (78, 78, 92, 255),
        "r": (196, 36, 46, 255),
        "b": (244, 84, 76, 255),
    }
    side_grid = [
        "oooooooooooooooo",
        "eeeeeeeeeeeeeeee",
        "ossddddddddddoso",
        "osddddddddddddso",
        "osddssssssssddso",
        "osddsddddddssddo",
        "osddsdrbrrdsddso",
        "osddsdrrrrdsddso",
        "osddsdrbrrdsddso",
        "osddsddddddssddo",
        "osddssssssssddso",
        "osddddddddddddso",
        "ossddddddddddoso",
        "eeeeeeeeeeeeeeee",
        "dddddddddddddddd",
        "oooooooooooooooo",
    ]
    side_out = os.path.join(BLOCK_OUT_DIR, "valley_altar_side.png")
    write_png(side_out, 16, 16, render_grid(side_grid, side_palette, scale=1))
    print(f"Wrote {os.path.relpath(side_out, REPO_ROOT)}")

    bottom_grid = [
        "oooooooooooooooo",
        "oddddddddddddddo",
        "odssssssssssssdo",
        "odsddddddddddsco".replace("c", "d"),
        "odsddddddddddsdo",
        "odsddssssssddsdo",
        "odsddsddddsddsdo",
        "odsddsddddsddsdo",
        "odsddsddddsddsdo",
        "odsddsddddsddsdo",
        "odsddssssssddsdo",
        "odsddddddddddsdo",
        "odsddddddddddsco".replace("c", "d"),
        "odssssssssssssdo",
        "oddddddddddddddo",
        "oooooooooooooooo",
    ]
    bottom_out = os.path.join(BLOCK_OUT_DIR, "valley_altar_bottom.png")
    write_png(bottom_out, 16, 16, render_grid(bottom_grid, side_palette, scale=1))
    print(f"Wrote {os.path.relpath(bottom_out, REPO_ROOT)}")


def generate_valley_seal_map() -> None:
    palette = {
        ".": (0, 0, 0, 0),
        "k": (54, 36, 22, 255),
        "p": (222, 202, 160, 255),
        "l": (240, 224, 188, 255),
        "s": (184, 160, 118, 255),
        "w": (76, 146, 198, 255),
        "b": (106, 178, 224, 255),
        "r": (208, 38, 48, 255),
        "x": (252, 86, 78, 255),
    }
    grid = [
        "................",
        "...kkkkkkkkkk...",
        "..kplllllllspk..",
        "..kplplwblpspk..",
        "..kplpwbblpspk..",
        "..kplpwwblpspk..",
        "..kplpwrxrpspk..",
        "..kplpwxrxpspk..",
        "..kplpwrxrpspk..",
        "..kplpwwblpspk..",
        "..kplpwbblpspk..",
        "..kplpwwblpspk..",
        "..kpsssssssspk..",
        "...kkkkkkkkkk...",
        "................",
        "................",
    ]
    out = os.path.join(OUT_DIR, "valley_seal_map.png")
    write_png(out, 64, 64, render_grid(grid, palette, scale=4))
    print(f"Wrote {os.path.relpath(out, REPO_ROOT)}")


if __name__ == "__main__":
    generate_crimson_seal_fragment()
    generate_crimson_summoning_seal()
    generate_valley_altar_textures()
    generate_valley_seal_map()
