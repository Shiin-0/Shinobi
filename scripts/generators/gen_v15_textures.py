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


if __name__ == "__main__":
    generate_crimson_seal_fragment()
    generate_crimson_summoning_seal()
