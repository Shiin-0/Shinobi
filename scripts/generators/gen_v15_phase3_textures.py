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


def draw_akatsuki_cloud(px: list[bytearray], cx: int, cy: int, scale: int = 1) -> None:
    """Draws a crisp crimson Akatsuki cloud with a white outline."""
    # Simple iconic Akatsuki cloud mask (7x4 base)
    outline = [
        (cx - 2 * scale, cy - 1 * scale),
        (cx - 1 * scale, cy - 2 * scale),
        (cx, cy - 2 * scale),
        (cx + 1 * scale, cy - 1 * scale),
        (cx + 2 * scale, cy - 1 * scale),
        (cx + 3 * scale, cy),
        (cx + 2 * scale, cy + 1 * scale),
        (cx + 1 * scale, cy + 1 * scale),
        (cx, cy + 1 * scale),
        (cx - 1 * scale, cy + 1 * scale),
        (cx - 2 * scale, cy + 1 * scale),
        (cx - 3 * scale, cy),
    ]
    core = [
        (cx - 1 * scale, cy - 1 * scale),
        (cx, cy - 1 * scale),
        (cx - 2 * scale, cy),
        (cx - 1 * scale, cy),
        (cx, cy),
        (cx + 1 * scale, cy),
        (cx + 2 * scale, cy),
    ]
    for x, y in outline:
        fill_rect(px, x, y, x + scale, y + scale, (238, 236, 240, 255))
    for x, y in core:
        fill_rect(px, x, y, x + scale, y + scale, (196, 28, 38, 255))


def draw_tiny_cloud(px: list[bytearray], x0: int, y0: int) -> None:
    """Compact 5x3 white-rimmed crimson Akatsuki cloud for 64x64 humanoid body faces."""
    white = (238, 236, 240, 255)
    red = (198, 28, 38, 255)
    fill_rect(px, x0 + 1, y0, x0 + 4, y0 + 1, white)
    fill_rect(px, x0, y0 + 1, x0 + 5, y0 + 2, white)
    fill_rect(px, x0 + 1, y0 + 2, x0 + 4, y0 + 3, white)
    fill_rect(px, x0 + 1, y0 + 1, x0 + 4, y0 + 2, red)
    fill_rect(px, x0 + 2, y0, x0 + 3, y0 + 1, red)


def gen_akatsuki_leader_boss() -> None:
    w, h = 128, 128
    px = new_canvas(w, h, (0, 0, 0, 0))

    # Palette
    skin = (224, 190, 162, 255)
    skin_shade = (202, 166, 138, 255)
    hair = (202, 92, 32, 255)
    hair_hi = (224, 114, 46, 255)
    hair_lo = (158, 64, 22, 255)
    rinne_outer = (178, 132, 232, 255)
    rinne_ring = (102, 62, 152, 255)
    rinne_pupil = (36, 18, 62, 255)
    piercing = (46, 46, 56, 255)
    cloak = (22, 22, 28, 255)
    cloak_hi = (34, 34, 44, 255)
    cloak_lo = (14, 14, 18, 255)
    crimson = (164, 24, 36, 255)
    crimson_lo = (118, 16, 26, 255)
    band = (44, 44, 52, 255)
    metal = (176, 182, 194, 255)
    sandal = (28, 32, 46, 255)

    # 1. HEAD (HumanoidModel texOffs 0,0 -> 8x8x8)
    # Top (8..16, 0..8), Bottom (16..24, 0..8), Right (0..8, 8..16), Front (8..16, 8..16), Left (16..24, 8..16), Back (24..32, 8..16)
    fill_rect(px, 8, 0, 16, 8, hair)
    fill_rect(px, 10, 2, 14, 6, hair_hi)
    fill_rect(px, 16, 0, 24, 8, skin_shade)
    fill_rect(px, 0, 8, 8, 16, hair)
    fill_rect(px, 16, 8, 24, 16, hair)
    fill_rect(px, 24, 8, 32, 16, hair_lo)
    # Sideburns / ears peeking under hair
    fill_rect(px, 5, 12, 8, 16, skin_shade)
    fill_rect(px, 16, 12, 19, 16, skin_shade)
    # Front face (8..16, 8..16)
    fill_rect(px, 8, 8, 16, 16, skin)
    fill_rect(px, 8, 8, 16, 10, hair)
    fill_rect(px, 8, 10, 9, 12, hair_lo)
    fill_rect(px, 15, 10, 16, 12, hair_lo)
    # Rinnegan eyes (left: 9..11, right: 13..15, y: 11..13)
    for ex in (9, 13):
        fill_rect(px, ex, 11, ex + 2, 13, rinne_outer)
        px[11][ex * 4:ex * 4 + 4] = bytes(rinne_ring)
        px[12][(ex + 1) * 4:(ex + 1) * 4 + 4] = bytes(rinne_pupil)
    # Subtle metallic chakra receiver piercings (nose bridge + cheeks)
    px[13][11 * 4:11 * 4 + 4] = bytes(piercing)
    px[13][12 * 4:12 * 4 + 4] = bytes(piercing)
    px[14][10 * 4:10 * 4 + 4] = bytes(piercing)
    px[14][13 * 4:13 * 4 + 4] = bytes(piercing)
    px[15][11 * 4:11 * 4 + 4] = bytes(skin_shade)
    px[15][12 * 4:12 * 4 + 4] = bytes(skin_shade)

    # 2. HAT / HAIR + HEADBAND LAYER (texOffs 32,0)
    fill_rect(px, 40, 0, 48, 8, hair_hi)
    # Spiky hair fringe on hat front (40..48, 8..16)
    fill_rect(px, 40, 8, 48, 10, hair)
    fill_rect(px, 40, 10, 42, 12, hair_lo)
    fill_rect(px, 46, 10, 48, 12, hair_lo)
    # Scratched Rain village headband band across forehead
    fill_rect(px, 32, 9, 64, 11, band)
    fill_rect(px, 41, 9, 47, 11, metal)
    fill_rect(px, 42, 10, 46, 11, (90, 96, 108, 255))

    # 3. BODY (texOffs 16,16 -> 8x12x4)
    # Top (20..28, 16..20), Bottom (28..36, 16..20), Right (16..20, 20..32), Front (20..28, 20..32), Left (28..32, 20..32), Back (32..40, 20..32)
    fill_rect(px, 20, 16, 28, 20, crimson)
    fill_rect(px, 28, 16, 36, 20, cloak_lo)
    fill_rect(px, 16, 20, 40, 32, cloak)
    # Subtle fabric vertical shading folds
    fill_rect(px, 21, 20, 22, 32, cloak_hi)
    fill_rect(px, 26, 20, 27, 32, cloak_hi)
    fill_rect(px, 35, 20, 37, 32, cloak_hi)
    # Red zipper/seam trim down front center
    fill_rect(px, 23, 20, 25, 22, crimson)
    # Crisp Akatsuki clouds on body front and back
    draw_tiny_cloud(px, 20, 24)
    draw_tiny_cloud(px, 23, 28)
    draw_tiny_cloud(px, 33, 23)

    # 4. ARMS (texOffs 40,16 -> 4x12x4, shared mirrored for right & left)
    fill_rect(px, 44, 16, 48, 20, cloak_hi)
    fill_rect(px, 48, 16, 52, 20, cloak_lo)
    fill_rect(px, 40, 20, 56, 32, cloak)
    # Crimson sleeve cuff inner trim
    fill_rect(px, 40, 29, 56, 30, crimson_lo)
    # Hand at bottom of sleeve (y: 30..32)
    fill_rect(px, 40, 30, 56, 32, skin_shade)
    fill_rect(px, 44, 30, 48, 32, skin)

    # 5. LEGS (texOffs 0,16 -> 4x12x4, continuous down to sandals)
    fill_rect(px, 4, 16, 8, 20, cloak_lo)
    fill_rect(px, 8, 16, 12, 20, sandal)
    fill_rect(px, 0, 20, 16, 28, cloak)
    fill_rect(px, 0, 24, 16, 25, cloak_lo)
    # Wrapped lower shin / bandages + dark shinobi sandals
    fill_rect(px, 0, 28, 16, 30, (68, 70, 82, 255))
    fill_rect(px, 0, 30, 16, 32, sandal)
    fill_rect(px, 4, 30, 8, 31, (48, 52, 72, 255))

    # 6. CUSTOM CLOAK COLLAR (texOffs 64,0 -> 10x5x8: x=64..100, y=0..13)
    fill_rect(px, 72, 0, 92, 8, crimson)
    fill_rect(px, 64, 8, 100, 13, cloak)
    fill_rect(px, 64, 8, 100, 9, cloak_hi)
    # Crimson inner lining visible along top front edge
    fill_rect(px, 73, 8, 81, 10, crimson)
    fill_rect(px, 74, 10, 80, 11, crimson_lo)

    # 7. CUSTOM CLOAK SKIRT (texOffs 64,16 -> 9x10x5: x=64..92, y=16..31)
    fill_rect(px, 69, 16, 87, 21, cloak_lo)
    fill_rect(px, 64, 21, 92, 31, cloak)
    fill_rect(px, 64, 30, 92, 31, cloak_lo)
    # Vertical shading pleats
    fill_rect(px, 71, 21, 72, 31, cloak_hi)
    fill_rect(px, 76, 21, 77, 31, cloak_hi)
    fill_rect(px, 85, 21, 86, 31, cloak_hi)
    # Crisp white-outlined crimson Akatsuki clouds on skirt front & back
    draw_tiny_cloud(px, 70, 24)
    draw_tiny_cloud(px, 84, 25)

    # 8. CHAKRA RECEIVER ROD (texOffs 96,0 -> 1x1x14: x=96..126, y=0..15)
    fill_rect(px, 96, 0, 126, 15, (24, 22, 30, 255))
    fill_rect(px, 96, 0, 126, 3, (56, 48, 72, 255))
    fill_rect(px, 96, 12, 126, 14, (108, 42, 146, 255))

    # 9. ORBITING GRAVITY ORBS (texOffs 64,34 -> 4x4x4: x=64..80, y=34..42)
    fill_rect(px, 64, 34, 80, 42, (92, 28, 138, 255))
    fill_rect(px, 68, 38, 76, 42, (196, 52, 82, 255))
    fill_rect(px, 69, 39, 71, 41, (246, 168, 255, 255))

    write_png(os.path.join(ENTITY_DIR, "akatsuki_leader_boss.png"), w, h, px)


def gen_path_echo() -> None:
    w, h = 64, 64
    px = new_canvas(w, h, (0, 0, 0, 0))
    skin = (158, 148, 178, 238)
    hair = (72, 54, 96, 238)
    cloak = (36, 28, 52, 235)
    cloak_hi = (54, 42, 76, 235)
    crimson_echo = (152, 48, 92, 225)
    eye = (224, 188, 255, 255)
    pupil = (88, 42, 148, 255)
    sandal = (24, 20, 36, 240)

    # Head (8x8x8 at 0,0)
    fill_rect(px, 8, 0, 16, 8, hair)
    fill_rect(px, 0, 8, 8, 16, hair)
    fill_rect(px, 16, 8, 24, 16, hair)
    fill_rect(px, 24, 8, 32, 16, hair)
    fill_rect(px, 8, 8, 16, 16, skin)
    fill_rect(px, 8, 8, 16, 10, hair)
    for ex in (9, 13):
        fill_rect(px, ex, 11, ex + 2, 13, eye)
        px[12][(ex + 1) * 4:(ex + 1) * 4 + 4] = bytes(pupil)

    # Body (8x12x4 at 16,16)
    fill_rect(px, 20, 16, 28, 20, crimson_echo)
    fill_rect(px, 16, 20, 40, 32, cloak)
    fill_rect(px, 21, 20, 23, 32, cloak_hi)
    fill_rect(px, 25, 20, 27, 32, cloak_hi)
    fill_rect(px, 22, 24, 26, 26, crimson_echo)

    # Arms (4x12x4 at 40,16)
    fill_rect(px, 44, 16, 52, 20, cloak_hi)
    fill_rect(px, 40, 20, 56, 30, cloak)
    fill_rect(px, 40, 30, 56, 32, skin)

    # Legs (4x12x4 at 0,16)
    fill_rect(px, 4, 16, 12, 20, cloak)
    fill_rect(px, 0, 20, 16, 30, cloak)
    fill_rect(px, 0, 30, 16, 32, sandal)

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
