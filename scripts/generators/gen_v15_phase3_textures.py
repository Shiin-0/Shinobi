#!/usr/bin/env python3
"""
Generates Phase 3 entity, Chibaku core, and spawn egg textures:
- assets/shinobi/textures/entity/akatsuki_leader_boss.png (128x128 RGBA)
- assets/shinobi/textures/entity/path_echo.png (64x64 RGBA)
- assets/shinobi/textures/entity/chibaku_core.png (256x256 RGBA)
- assets/shinobi/textures/item/akatsuki_leader_spawn_egg.png (64x64 RGBA)
"""
import math
import os
import struct
import zlib

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ENTITY_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/entity")
ITEM_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/item")


def write_png(path: str, width: int, height: int, pixels: list[bytearray]) -> None:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    raw = bytearray()
    for row in pixels:
        raw.append(0)
        raw.extend(row)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print(f"Wrote {os.path.relpath(path, REPO_ROOT)} ({width}x{height})")


def new_canvas(w: int, h: int, color=(0, 0, 0, 0)) -> list[bytearray]:
    r, g, b, a = color
    row = bytes((r, g, b, a)) * w
    return [bytearray(row) for _ in range(h)]


def fill_rect(px: list[bytearray], x0: int, y0: int, x1: int, y1: int, color: tuple[int, int, int, int]) -> None:
    h = len(px)
    w = len(px[0]) // 4
    r, g, b, a = color
    for y in range(max(0, y0), min(h, y1)):
        for x in range(max(0, x0), min(w, x1)):
            i = x * 4
            px[y][i:i + 4] = bytes((r, g, b, a))


def gen_akatsuki_leader_boss() -> None:
    w, h = 128, 128
    px = new_canvas(w, h, (20, 20, 26, 255))
    # Skin / face region (vanilla humanoid UV scaled 2x inside 128x128)
    fill_rect(px, 16, 16, 32, 32, (226, 192, 162, 255))
    # Spiky orange-rust hair crown
    fill_rect(px, 0, 0, 64, 16, (198, 92, 34, 255))
    fill_rect(px, 16, 16, 32, 20, (182, 78, 28, 255))
    # Rinnegan eyes (violet ringed iris)
    for ex in (18, 26):
        fill_rect(px, ex, 22, ex + 4, 26, (176, 128, 228, 255))
        fill_rect(px, ex + 1, 23, ex + 3, 25, (68, 36, 108, 255))
    # Nose bridge piercing details
    fill_rect(px, 23, 24, 25, 27, (44, 44, 54, 255))
    fill_rect(px, 19, 28, 21, 29, (44, 44, 54, 255))
    fill_rect(px, 27, 28, 29, 29, (44, 44, 54, 255))
    # Cloak collar / lining crimson accent
    fill_rect(px, 64, 0, 104, 14, (148, 22, 34, 255))
    fill_rect(px, 64, 0, 104, 4, (24, 24, 30, 255))
    # Cloak skirt with red Akatsuki clouds
    fill_rect(px, 64, 16, 100, 32, (18, 18, 24, 255))
    for cx, cy in ((72, 22), (88, 26), (36, 46), (52, 54)):
        fill_rect(px, cx - 4, cy - 2, cx + 4, cy + 2, (238, 238, 242, 255))
        fill_rect(px, cx - 3, cy - 1, cx + 3, cy + 1, (198, 28, 36, 255))
    # Black chakra receiver rod UV
    fill_rect(px, 96, 0, 128, 22, (28, 24, 36, 255))
    fill_rect(px, 100, 2, 124, 6, (120, 60, 190, 255))
    # Gravity orbs UV (64, 34)
    fill_rect(px, 64, 34, 88, 52, (98, 32, 148, 255))
    fill_rect(px, 68, 38, 84, 48, (196, 52, 76, 255))
    write_png(os.path.join(ENTITY_DIR, "akatsuki_leader_boss.png"), w, h, px)


def gen_path_echo() -> None:
    w, h = 64, 64
    px = new_canvas(w, h, (38, 30, 52, 220))
    # Spectral cloak trim
    fill_rect(px, 16, 20, 40, 32, (48, 38, 66, 235))
    fill_rect(px, 8, 8, 16, 16, (162, 154, 182, 240))
    # Glowing pale Rinnegan eyes
    for ex in (9, 13):
        fill_rect(px, ex, 11, ex + 2, 13, (220, 186, 255, 255))
    write_png(os.path.join(ENTITY_DIR, "path_echo.png"), w, h, px)


def gen_chibaku_core() -> None:
    w, h = 256, 256
    px = new_canvas(w, h, (34, 28, 42, 255))
    for y in range(h):
        for x in range(w):
            wave = math.sin(x * 0.14) * math.cos(y * 0.11) + math.sin((x + y) * 0.07)
            crater = math.sin(x * 0.25 - y * 0.19)
            i = x * 4
            if y >= 64 and y < 120:
                # Gravity ring UV bands: violet-crimson glow
                pulse = 0.5 + 0.5 * math.sin(x * 0.12)
                r = int(145 + 95 * pulse)
                g = int(34 + 36 * pulse)
                b = int(185 + 65 * pulse)
                px[y][i:i + 4] = bytes((r, g, b, 235))
            elif wave > 0.92 or (crater > 0.85 and wave > 0.4):
                # Glowing energy fissures inside cracked basalt
                px[y][i:i + 4] = bytes((216, 72, 198, 255))
            else:
                shade = int(max(0, min(255, 42 + wave * 18)))
                px[y][i:i + 4] = bytes((shade, shade - 4 if shade > 4 else 0, shade + 10 if shade < 245 else 255, 255))
    write_png(os.path.join(ENTITY_DIR, "chibaku_core.png"), w, h, px)


def gen_spawn_egg() -> None:
    # 16x16 scaled 4x -> 64x64 RGBA
    palette = {
        ".": (0, 0, 0, 0),
        "o": (22, 14, 28, 255),
        "d": (38, 26, 52, 255),
        "p": (78, 38, 118, 255),
        "r": (196, 36, 48, 255),
        "b": (248, 86, 82, 255),
        "v": (192, 128, 246, 255),
    }
    grid = [
        "................",
        "......oooo......",
        "....ooddddoo....",
        "...odppppdddo...",
        "..odppvvppdddo..",
        "..odpvrrvpdddo..",
        ".odppvbrvppdddo.",
        ".odppprrpppdddo.",
        ".odddpddpprrdoo.",
        ".odddppppprbdoo.",
        "..oddddddprrdo..",
        "..odpprrpdddo...",
        "...odprrpddo....",
        "....oodddoo.....",
        "......oooo......",
        "................",
    ]
    px = []
    for line in grid:
        row = bytearray()
        for ch in line:
            rgba = bytes(palette[ch])
            for _ in range(4):
                row.extend(rgba)
        for _ in range(4):
            px.append(bytearray(row))
    write_png(os.path.join(ITEM_DIR, "akatsuki_leader_spawn_egg.png"), 64, 64, px)


if __name__ == "__main__":
    gen_akatsuki_leader_boss()
    gen_path_echo()
    gen_chibaku_core()
    gen_spawn_egg()
