#!/usr/bin/env python3
"""
Refines crisp 64x64 RGBA item icons (16x16 grid scaled 4x nearest-neighbor) for:
- assets/shinobi/textures/item/akatsuki_leader_cloak.png
- assets/shinobi/textures/item/chakra_receiver_rod.png
"""
import os
import struct
import zlib

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ITEM_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/item")


def write_icon_64(filename: str, grid: list[str], palette: dict[str, tuple[int, int, int, int]]) -> None:
    assert len(grid) == 16 and all(len(row) == 16 for row in grid), f"Invalid 16x16 grid for {filename}"
    raw = bytearray()
    for line in grid:
        row = bytearray()
        for ch in line:
            row.extend(bytes(palette[ch]) * 4)
        for _ in range(4):
            raw.append(0)
            raw.extend(row)

    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", 64, 64, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path = os.path.join(ITEM_DIR, filename)
    with open(path, "wb") as f:
        f.write(png)
    print(f"Wrote {os.path.relpath(path, REPO_ROOT)} (64x64)")


def gen_akatsuki_leader_cloak_icon() -> None:
    palette = {
        ".": (0, 0, 0, 0),
        "o": (10, 10, 14, 255),
        "k": (24, 24, 32, 255),
        "h": (42, 42, 54, 255),
        "r": (176, 26, 38, 255),
        "c": (214, 38, 48, 255),
        "w": (238, 236, 240, 255),
        "g": (152, 92, 212, 255),
    }
    grid = [
        "....ooo..ooo....",
        "...orrok.orro...",
        "...okrrkkrrko...",
        "..ookkkrrkkkoo..",
        ".okkkkhrrhhhhko.",
        ".okkkkkrrkkkkko.",
        ".okkkwwwkkkkkko.",
        "..okkwccwkkkkko.",
        "..okkkwwwkkkkko.",
        "..okkkkkkkkkkko.",
        "..okkkkwwwkkkko.",
        "..okkkwccwkkkko.",
        "..okkkkwwwkkkko.",
        "..okkhhkkhhkkko.",
        "..okkkkookkkkko.",
        "...oooo..ooooo..",
    ]
    write_icon_64("akatsuki_leader_cloak.png", grid, palette)


def gen_chakra_receiver_rod_icon() -> None:
    palette = {
        ".": (0, 0, 0, 0),
        "o": (12, 10, 16, 255),
        "b": (28, 26, 36, 255),
        "s": (58, 54, 72, 255),
        "m": (98, 94, 118, 255),
        "v": (126, 46, 158, 255),
        "r": (176, 42, 72, 255),
    }
    # Diagonal thin sharp obsidian-metallic chakra receiver rod (lower-left grip -> upper-right tip)
    grid = [
        "..............om",
        ".............osm",
        "............osbo",
        "...........osbo.",
        "..........osbo..",
        ".........osbo...",
        "........osbo....",
        ".......osbo.....",
        "......osbo......",
        ".....osbo.......",
        "....orvo........",
        "...osbo.........",
        "..obbo..........",
        ".obbo...........",
        ".obo............",
        "..o.............",
    ]
    write_icon_64("chakra_receiver_rod.png", grid, palette)


if __name__ == "__main__":
    gen_akatsuki_leader_cloak_icon()
    gen_chakra_receiver_rod_icon()
