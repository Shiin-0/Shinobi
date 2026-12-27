#!/usr/bin/env python3
"""
Generates the 64x64 Warring States Uchiha Shrine Guardian skin texture:
  src/main/resources/assets/shinobi/textures/entity/mob/uchiha_boss.png

Design:
- Deep charcoal-indigo Uchiha high-collar haori & hakama with subtle cloth shading
- Layered crimson samurai armor plates (chest cuirass, shoulder sode, thigh kusazuri)
  trimmed in dark gunmetal with silver rivets
- Distinct red-and-white Uchiha uchiwa fan crest centered on the back
- Pale stern Uchiha face with crisp sclera & dark crimson iris pixels aligned
  precisely with SharinganEyesLayer iris quads (front face x=1..2 and x=5..6, y=4)
- Voluminous spiky Madara-style dark blue-black hair in both base head and 3D hat overlay,
  leaving the eye/brow region completely unobstructed.
"""

from pathlib import Path
import argparse
from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parent.parent.parent
OUT_SKIN = ROOT / "src/main/resources/assets/shinobi/textures/entity/mob/uchiha_boss.png"

# Palette (RGBA)
TRANSPARENT = (0, 0, 0, 0)

# Hair: deep midnight blue-black with subtle cool indigo highlights
HAIR_SHADOW = (14, 15, 22, 255)
HAIR_BASE = (21, 23, 34, 255)
HAIR_MID = (29, 32, 46, 255)
HAIR_HIGHLIGHT = (42, 46, 66, 255)

# Pale Uchiha skin
SKIN_HIGHLIGHT = (232, 208, 192, 255)
SKIN_BASE = (221, 194, 177, 255)
SKIN_SHADE = (202, 172, 154, 255)
SKIN_DEEP = (176, 144, 128, 255)
MOUTH_LINE = (146, 108, 98, 255)
SCLERA = (244, 245, 250, 255)
IRIS_CRIMSON = (128, 14, 22, 255)

# Dark indigo-charcoal Uchiha haori / hakama
ROBE_DEEP = (17, 19, 28, 255)
ROBE_BASE = (25, 28, 41, 255)
ROBE_MID = (34, 38, 55, 255)
ROBE_LIGHT = (45, 50, 72, 255)

# Warring States crimson samurai armor plates
ARMOR_DEEP = (92, 14, 22, 255)
ARMOR_BASE = (146, 22, 32, 255)
ARMOR_MID = (176, 30, 42, 255)
ARMOR_HIGHLIGHT = (206, 46, 56, 255)

# Gunmetal trim, sash, leather, silver rivets, Uchiha crest white
TRIM_DARK = (32, 35, 44, 255)
TRIM_MID = (52, 57, 70, 255)
RIVET_SILVER = (182, 192, 208, 255)
SASH_CORD = (164, 28, 38, 255)
CREST_RED = (204, 30, 38, 255)
CREST_WHITE = (240, 240, 244, 255)
BOOT_SOLE = (14, 15, 20, 255)
BOOT_BODY = (26, 29, 38, 255)
BOOT_CAP = (68, 74, 88, 255)


def put(img: Image.Image, x: int, y: int, color: tuple[int, int, int, int]) -> None:
    if 0 <= x < 64 and 0 <= y < 64:
        img.putpixel((x, y), color)


def fill_rect(img: Image.Image, x0: int, y0: int, w: int, h: int, color: tuple[int, int, int, int]) -> None:
    for yy in range(y0, y0 + h):
        for xx in range(x0, x0 + w):
            put(img, xx, yy, color)


def fill_hair_block(img: Image.Image, x0: int, y0: int, w: int, h: int, seed_offset: int = 0) -> None:
    # Organic vertical hair strands with subtle crown highlights (no noisy checkerboard)
    for dy in range(h):
        for dx in range(w):
            strand = (dx + seed_offset) % 3
            if dy <= 1:
                c = HAIR_MID if strand == 1 else HAIR_BASE
            elif dy == 2 and strand == 2:
                c = HAIR_HIGHLIGHT
            elif dy >= h - 2:
                c = HAIR_SHADOW if (dx + seed_offset) % 2 == 0 else HAIR_BASE
            else:
                c = HAIR_SHADOW if strand == 0 else (HAIR_MID if (dy == 3 and strand == 1) else HAIR_BASE)
            put(img, x0 + dx, y0 + dy, c)


def paint_head(img: Image.Image) -> None:
    # Base Head cube (8x8x8 at texOffs(0, 0))
    # Top (8,0)..(16,8), Bottom (16,0)..(24,8)
    fill_hair_block(img, 8, 0, 8, 8, seed_offset=1)
    fill_rect(img, 16, 0, 8, 8, SKIN_SHADE)
    # Neck shadow & back hair on bottom of head
    fill_rect(img, 16, 5, 8, 3, HAIR_BASE)

    # Right (0,8)..(8,16), Left (16,8)..(24,16), Back (24,8)..(32,16)
    fill_hair_block(img, 0, 8, 8, 8, seed_offset=3)
    fill_hair_block(img, 16, 8, 8, 8, seed_offset=5)
    fill_hair_block(img, 24, 8, 8, 8, seed_offset=7)
    # Back spiky hair silhouette highlights
    for bx in (25, 28, 30):
        put(img, bx, 10, HAIR_HIGHLIGHT)
        put(img, bx, 13, HAIR_MID)

    # Sideburns / cheek skin showing at front edges of Right and Left sides
    for y in range(11, 15):
        put(img, 6, y, SKIN_SHADE)
        put(img, 7, y, SKIN_BASE)
        put(img, 16, y, SKIN_BASE)
        put(img, 17, y, SKIN_SHADE)
    put(img, 7, 15, SKIN_DEEP)
    put(img, 16, 15, SKIN_DEEP)

    # Front Face (8,8)..(16,16)
    fill_rect(img, 8, 8, 8, 8, SKIN_BASE)
    # Subtle forehead & jaw shading
    fill_rect(img, 8, 10, 8, 1, SKIN_HIGHLIGHT)
    fill_rect(img, 8, 15, 8, 1, SKIN_SHADE)
    put(img, 8, 15, SKIN_DEEP)
    put(img, 15, 15, SKIN_DEEP)

    # Hairline & framing bangs on base head
    fill_hair_block(img, 8, 8, 8, 2, seed_offset=2)
    put(img, 8, 10, HAIR_BASE)
    put(img, 15, 10, HAIR_BASE)
    put(img, 11, 10, HAIR_SHADOW)
    put(img, 12, 10, HAIR_MID)

    # Stern slanted eyebrows (y=11)
    put(img, 9, 11, HAIR_SHADOW)
    put(img, 10, 11, HAIR_BASE)
    put(img, 13, 11, HAIR_BASE)
    put(img, 14, 11, HAIR_SHADOW)
    put(img, 11, 11, SKIN_SHADE)
    put(img, 12, 11, SKIN_SHADE)

    # Eye row (y=12) — Iris at x=10 and x=13 matches SharinganEyesLayer!
    put(img, 8, 12, SKIN_SHADE)
    put(img, 9, 12, SCLERA)
    put(img, 10, 12, IRIS_CRIMSON)
    put(img, 11, 12, SKIN_HIGHLIGHT)
    put(img, 12, 12, SKIN_HIGHLIGHT)
    put(img, 13, 12, IRIS_CRIMSON)
    put(img, 14, 12, SCLERA)
    put(img, 15, 12, SKIN_SHADE)

    # Cheek & Uchiha tear-trough / nose bridge (y=13)
    put(img, 8, 13, SKIN_SHADE)
    put(img, 9, 13, SKIN_SHADE)
    put(img, 10, 13, SKIN_BASE)
    put(img, 11, 13, SKIN_SHADE)
    put(img, 12, 13, SKIN_SHADE)
    put(img, 13, 13, SKIN_BASE)
    put(img, 14, 13, SKIN_SHADE)
    put(img, 15, 13, SKIN_SHADE)

    # Stern mouth (y=14)
    put(img, 8, 14, SKIN_SHADE)
    put(img, 10, 14, SKIN_SHADE)
    put(img, 11, 14, MOUTH_LINE)
    put(img, 12, 14, MOUTH_LINE)
    put(img, 13, 14, SKIN_SHADE)
    put(img, 15, 14, SKIN_SHADE)

    # Hat / Outer Hair Layer (8x8x8 at texOffs(32, 0))
    # Top (40,0)..(48,8): voluminous spiky crown
    fill_hair_block(img, 40, 0, 8, 8, seed_offset=9)
    for cx, cy in [(40, 0), (47, 0), (40, 7), (47, 7)]:
        put(img, cx, cy, TRANSPARENT)

    # Front (40,8)..(48,16): spiky forehead bangs + temple locks, KEEPING EYES/BROWS CLEAR!
    fill_hair_block(img, 40, 8, 8, 2, seed_offset=4)
    put(img, 40, 10, HAIR_BASE)
    put(img, 41, 10, HAIR_SHADOW)
    put(img, 43, 10, HAIR_MID)
    put(img, 44, 10, HAIR_BASE)
    put(img, 46, 10, HAIR_SHADOW)
    put(img, 47, 10, HAIR_BASE)
    # Framing side locks only on outer edges (40 and 47) below y=10
    for y in range(11, 15):
        put(img, 40, y, HAIR_SHADOW if y % 2 else HAIR_BASE)
        put(img, 47, y, HAIR_SHADOW if y % 2 else HAIR_BASE)
    put(img, 40, 15, HAIR_MID)
    put(img, 47, 15, HAIR_MID)

    # Right side (32,8)..(40,16): layered spiky sweeps toward back
    fill_hair_block(img, 32, 8, 8, 7, seed_offset=6)
    for x in range(35, 40):
        for y in range(11, 16):
            put(img, x, y, TRANSPARENT)
    put(img, 38, 11, HAIR_BASE)
    put(img, 39, 11, HAIR_MID)
    put(img, 39, 12, HAIR_SHADOW)
    put(img, 32, 15, HAIR_MID)
    put(img, 33, 15, HAIR_BASE)
    put(img, 34, 15, HAIR_SHADOW)

    # Left side (48,8)..(56,16): mirrored layered spiky sweeps toward back
    fill_hair_block(img, 48, 8, 8, 7, seed_offset=8)
    for x in range(48, 53):
        for y in range(11, 16):
            put(img, x, y, TRANSPARENT)
    put(img, 48, 11, HAIR_MID)
    put(img, 49, 11, HAIR_BASE)
    put(img, 48, 12, HAIR_SHADOW)
    put(img, 53, 15, HAIR_SHADOW)
    put(img, 54, 15, HAIR_BASE)
    put(img, 55, 15, HAIR_MID)

    # Back (56,8)..(64,16): wild long spiky mane
    fill_hair_block(img, 56, 8, 8, 8, seed_offset=10)
    put(img, 57, 15, HAIR_HIGHLIGHT)
    put(img, 60, 15, HAIR_HIGHLIGHT)
    put(img, 62, 15, HAIR_HIGHLIGHT)


def paint_torso(img: Image.Image) -> None:
    # Body base (8x12x4 at texOffs(16, 16))
    # Top (20,16)..(28,20), Bottom (28,16)..(36,20)
    fill_rect(img, 20, 16, 8, 4, ROBE_BASE)
    fill_rect(img, 22, 16, 4, 3, SKIN_SHADE)
    fill_rect(img, 28, 16, 8, 4, ROBE_DEEP)

    # Right side (16,20)..(20,32) & Left side (28,20)..(32,32)
    for side_x in (16, 28):
        fill_rect(img, side_x, 20, 4, 12, ROBE_BASE)
        fill_rect(img, side_x, 21, 4, 2, ARMOR_DEEP)
        fill_rect(img, side_x, 23, 4, 2, ARMOR_BASE)
        fill_rect(img, side_x, 25, 4, 2, ARMOR_DEEP)
        fill_rect(img, side_x, 27, 4, 1, TRIM_DARK)
        fill_rect(img, side_x, 29, 4, 2, TRIM_MID)
        put(img, side_x + 1, 29, SASH_CORD)
        put(img, side_x + 2, 29, SASH_CORD)

    # Front (20,20)..(28,32)
    fill_rect(img, 20, 20, 8, 12, ROBE_BASE)
    # High-collar Uchiha V-neck & chest plates
    put(img, 23, 20, SKIN_BASE)
    put(img, 24, 20, SKIN_BASE)
    put(img, 23, 21, SKIN_SHADE)
    put(img, 24, 21, SKIN_SHADE)
    put(img, 22, 20, ROBE_LIGHT)
    put(img, 25, 20, ROBE_LIGHT)
    put(img, 22, 21, ROBE_MID)
    put(img, 25, 21, ROBE_MID)

    # Warring States layered crimson chest cuirass (y=21..27)
    fill_rect(img, 20, 21, 2, 2, ARMOR_BASE)
    fill_rect(img, 26, 21, 2, 2, ARMOR_BASE)
    put(img, 20, 21, TRIM_MID)
    put(img, 27, 21, TRIM_MID)
    # Tier 1 chest plate (y=22..23)
    fill_rect(img, 21, 22, 6, 1, ARMOR_HIGHLIGHT)
    fill_rect(img, 20, 23, 8, 1, ARMOR_BASE)
    put(img, 23, 22, TRIM_DARK)
    put(img, 24, 22, TRIM_DARK)
    put(img, 21, 22, RIVET_SILVER)
    put(img, 26, 22, RIVET_SILVER)
    # Tier 2 plate (y=24..25)
    fill_rect(img, 20, 24, 8, 1, ARMOR_MID)
    fill_rect(img, 20, 25, 8, 1, ARMOR_DEEP)
    put(img, 20, 24, TRIM_DARK)
    put(img, 27, 24, TRIM_DARK)
    put(img, 23, 24, TRIM_MID)
    put(img, 24, 24, TRIM_MID)
    # Tier 3 plate (y=26..27)
    fill_rect(img, 20, 26, 8, 1, ARMOR_BASE)
    fill_rect(img, 20, 27, 8, 1, ARMOR_DEEP)
    put(img, 21, 26, RIVET_SILVER)
    put(img, 26, 26, RIVET_SILVER)
    # Gunmetal belt & crimson sash knot (y=28..30)
    fill_rect(img, 20, 28, 8, 1, TRIM_DARK)
    fill_rect(img, 20, 29, 8, 2, ROBE_MID)
    put(img, 23, 28, RIVET_SILVER)
    put(img, 24, 28, RIVET_SILVER)
    put(img, 23, 29, SASH_CORD)
    put(img, 24, 29, SASH_CORD)
    put(img, 23, 30, SASH_CORD)
    put(img, 24, 30, SASH_CORD)
    # Skirt hem (y=31)
    fill_rect(img, 20, 31, 8, 1, ROBE_DEEP)
    put(img, 22, 31, ARMOR_DEEP)
    put(img, 25, 31, ARMOR_DEEP)

    # Back (32,20)..(40,32): dark haori with crisp centered Uchiha uchiwa crest!
    fill_rect(img, 32, 20, 8, 12, ROBE_BASE)
    for y in range(20, 29):
        put(img, 32, y, ROBE_DEEP)
        put(img, 39, y, ROBE_DEEP)
    fill_rect(img, 33, 20, 6, 1, ROBE_LIGHT)
    # Uchiha Fan Crest centered at x=33..38, y=21..27 (6px rounded bowl + 2px handle)
    fill_rect(img, 34, 21, 4, 1, CREST_RED)
    fill_rect(img, 33, 22, 6, 2, CREST_RED)
    fill_rect(img, 33, 24, 6, 1, CREST_WHITE)
    fill_rect(img, 34, 25, 4, 1, CREST_WHITE)
    fill_rect(img, 35, 26, 2, 2, CREST_WHITE)
    # Sash & back waist armor plate (y=28..31)
    fill_rect(img, 32, 28, 8, 1, TRIM_DARK)
    fill_rect(img, 32, 29, 8, 2, ROBE_MID)
    fill_rect(img, 34, 29, 4, 1, SASH_CORD)
    fill_rect(img, 32, 31, 8, 1, ARMOR_DEEP)
    fill_rect(img, 33, 31, 6, 1, ARMOR_BASE)

    # Jacket Overlay (8x12x4 at texOffs(16, 32))
    fill_rect(img, 20, 36, 2, 2, ROBE_MID)
    fill_rect(img, 26, 36, 2, 2, ROBE_MID)
    put(img, 20, 36, ROBE_LIGHT)
    put(img, 27, 36, ROBE_LIGHT)
    fill_rect(img, 20, 45, 8, 1, TRIM_DARK)
    fill_rect(img, 21, 46, 6, 1, ARMOR_BASE)
    put(img, 23, 46, SASH_CORD)
    put(img, 24, 46, SASH_CORD)
    for sx in (16, 28):
        fill_rect(img, sx, 36, 4, 2, ROBE_MID)
        fill_rect(img, sx, 45, 4, 2, ARMOR_DEEP)
    fill_rect(img, 32, 36, 8, 2, ROBE_MID)
    fill_rect(img, 33, 36, 6, 1, ROBE_LIGHT)
    fill_rect(img, 32, 45, 8, 1, TRIM_DARK)
    fill_rect(img, 33, 46, 6, 1, ARMOR_BASE)


def paint_arm(img: Image.Image, base_x: int, base_y: int, sleeve_x: int, sleeve_y: int, is_left: bool) -> None:
    # Arm box 4x12x4:
    # Top (x+4, y)..(x+8, y+4), Bottom (x+8, y)..(x+12, y+4)
    fill_rect(img, base_x + 4, base_y, 4, 4, ARMOR_MID)
    fill_rect(img, base_x + 8, base_y, 4, 4, SKIN_BASE)
    # Finger tips
    fill_rect(img, base_x + 8, base_y + 1, 4, 2, SKIN_SHADE)

    # Sides strip at y+4..y+16: (x, x+4, x+8, x+12)
    for col_idx in range(4):
        cx = base_x + col_idx * 4
        # Upper shoulder armor (0..4)
        fill_rect(img, cx, base_y + 4, 4, 1, TRIM_MID)
        fill_rect(img, cx, base_y + 5, 4, 1, ARMOR_HIGHLIGHT)
        fill_rect(img, cx, base_y + 6, 4, 1, ARMOR_BASE)
        fill_rect(img, cx, base_y + 7, 4, 1, ARMOR_MID)
        fill_rect(img, cx, base_y + 8, 4, 1, ARMOR_DEEP)
        put(img, cx + 1, base_y + 5, RIVET_SILVER)
        # Indigo sleeve (5..6)
        fill_rect(img, cx, base_y + 9, 4, 2, ROBE_BASE)
        put(img, cx, base_y + 9, ROBE_DEEP)
        # Armored bracer (7..9)
        fill_rect(img, cx, base_y + 11, 4, 3, TRIM_DARK)
        fill_rect(img, cx + 1, base_y + 11, 2, 2, ARMOR_BASE)
        put(img, cx + 1, base_y + 13, TRIM_MID)
        # Fingerless shinobi glove + hand (10..11)
        fill_rect(img, cx, base_y + 14, 4, 1, ROBE_DEEP)
        fill_rect(img, cx, base_y + 15, 4, 1, SKIN_BASE)

    # Outer face highlight (Right arm outer is col 0; Left arm outer is col 2)
    outer_col = 2 if is_left else 0
    ox = base_x + outer_col * 4
    put(img, ox + 2, base_y + 7, RIVET_SILVER)
    put(img, ox + 1, base_y + 12, RIVET_SILVER)

    # Sleeve Overlay: 3D layered samurai sode pauldron & gauntlet cuff
    for col_idx in range(4):
        sx = sleeve_x + col_idx * 4
        fill_rect(img, sx, sleeve_y + 4, 4, 1, ARMOR_HIGHLIGHT)
        fill_rect(img, sx, sleeve_y + 5, 4, 1, ARMOR_BASE)
        fill_rect(img, sx, sleeve_y + 6, 4, 1, TRIM_DARK)
        fill_rect(img, sx, sleeve_y + 7, 4, 1, ARMOR_MID)
        put(img, sx + 1, sleeve_y + 4, RIVET_SILVER)
        # Gauntlet cuff
        fill_rect(img, sx, sleeve_y + 11, 4, 2, TRIM_MID)
        put(img, sx + 1, sleeve_y + 11, ARMOR_BASE)


def paint_leg(img: Image.Image, base_x: int, base_y: int, pants_x: int, pants_y: int) -> None:
    # Leg box 4x12x4:
    fill_rect(img, base_x + 4, base_y, 4, 4, ROBE_BASE)
    fill_rect(img, base_x + 8, base_y, 4, 4, BOOT_SOLE)

    for col_idx in range(4):
        cx = base_x + col_idx * 4
        # Thigh hakama + crimson kusazuri tasset (0..4)
        fill_rect(img, cx, base_y + 4, 4, 2, ARMOR_BASE)
        fill_rect(img, cx, base_y + 6, 4, 1, ARMOR_DEEP)
        fill_rect(img, cx, base_y + 7, 4, 2, ROBE_BASE)
        put(img, cx, base_y + 7, ROBE_DEEP)
        # Knee & armored greave suneate (5..9)
        fill_rect(img, cx, base_y + 9, 4, 1, TRIM_MID)
        fill_rect(img, cx, base_y + 10, 4, 3, BOOT_BODY)
        put(img, cx + 1, base_y + 10, ARMOR_BASE)
        put(img, cx + 2, base_y + 10, ARMOR_BASE)
        put(img, cx + 1, base_y + 12, SASH_CORD)
        # Boot (10..11)
        fill_rect(img, cx, base_y + 13, 4, 2, BOOT_BODY)
        fill_rect(img, cx, base_y + 15, 4, 1, BOOT_SOLE)
    # Front toe cap highlight (col 1 = front)
    put(img, base_x + 5, base_y + 14, BOOT_CAP)
    put(img, base_x + 6, base_y + 14, BOOT_CAP)

    # Pants Overlay: 3D thigh tasset skirt & knee guard
    for col_idx in range(4):
        px = pants_x + col_idx * 4
        fill_rect(img, px, pants_y + 4, 4, 1, TRIM_DARK)
        fill_rect(img, px, pants_y + 5, 4, 1, ARMOR_HIGHLIGHT)
        fill_rect(img, px, pants_y + 6, 4, 1, ARMOR_BASE)
        put(img, px + 1, pants_y + 5, RIVET_SILVER)
        # Knee plate on front face
        if col_idx == 1:
            fill_rect(img, px + 1, pants_y + 9, 2, 2, TRIM_MID)
            put(img, px + 1, pants_y + 9, ARMOR_HIGHLIGHT)


def generate_skin(out_path: Path) -> Image.Image:
    img = Image.new("RGBA", (64, 64), TRANSPARENT)
    paint_head(img)
    paint_torso(img)
    # Right Arm (40,16) + Right Sleeve (40,32)
    paint_arm(img, 40, 16, 40, 32, is_left=False)
    # Left Arm (32,48) + Left Sleeve (48,48)
    paint_arm(img, 32, 48, 48, 48, is_left=True)
    # Right Leg (0,16) + Right Pants (0,32)
    paint_leg(img, 0, 16, 0, 32)
    # Left Leg (16,48) + Left Pants (0,48)
    paint_leg(img, 16, 48, 0, 48)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    img.save(out_path)
    return img


def composite_layer(base_crop: Image.Image, overlay_crop: Image.Image) -> Image.Image:
    out = base_crop.copy()
    out.alpha_composite(overlay_crop)
    return out


def render_preview(skin: Image.Image, preview_path: Path) -> None:
    scale = 8
    sheet_w = 64 * scale
    sheet_h = 64 * scale
    canvas = Image.new("RGBA", (sheet_w + 380, sheet_h + 60), (24, 26, 34, 255))

    # Left: 8x nearest-neighbor texture sheet with faint grid
    sheet = skin.resize((sheet_w, sheet_h), Image.Resampling.NEAREST)
    canvas.paste(sheet, (20, 40), sheet)
    draw = ImageDraw.Draw(canvas)
    draw.text((20, 14), "uchiha_boss.png (64x64 @ 8x)", fill=(235, 238, 245, 255))

    # Right: Simulated Front & Back 2D character renders (composite base + outer layer)
    def build_pose(front: bool) -> Image.Image:
        pose = Image.new("RGBA", (16, 32), TRANSPARENT)
        if front:
            head = composite_layer(skin.crop((8, 8, 16, 16)), skin.crop((40, 8, 48, 16)))
            body = composite_layer(skin.crop((20, 20, 28, 32)), skin.crop((20, 36, 28, 48)))
            r_arm = composite_layer(skin.crop((44, 20, 48, 32)), skin.crop((44, 36, 48, 48)))
            l_arm = composite_layer(skin.crop((36, 52, 40, 64)), skin.crop((52, 52, 56, 64)))
            r_leg = composite_layer(skin.crop((4, 20, 8, 32)), skin.crop((4, 36, 8, 48)))
            l_leg = composite_layer(skin.crop((20, 52, 24, 64)), skin.crop((4, 52, 8, 64)))
        else:
            head = composite_layer(skin.crop((24, 8, 32, 16)), skin.crop((56, 8, 64, 16)))
            body = composite_layer(skin.crop((32, 20, 40, 32)), skin.crop((32, 36, 40, 48)))
            l_arm = composite_layer(skin.crop((52, 20, 56, 32)), skin.crop((52, 36, 56, 48)))
            r_arm = composite_layer(skin.crop((44, 52, 48, 64)), skin.crop((60, 52, 64, 64)))
            l_leg = composite_layer(skin.crop((12, 20, 16, 32)), skin.crop((12, 36, 16, 48)))
            r_leg = composite_layer(skin.crop((28, 52, 32, 64)), skin.crop((12, 52, 16, 64)))
        pose.paste(head, (4, 0), head)
        pose.paste(body, (4, 8), body)
        pose.paste(r_arm, (0, 8), r_arm)
        pose.paste(l_arm, (12, 8), l_arm)
        pose.paste(r_leg, (4, 20), r_leg)
        pose.paste(l_leg, (8, 20), l_leg)
        return pose.resize((16 * 8, 32 * 8), Image.Resampling.NEAREST)

    front_img = build_pose(front=True)
    back_img = build_pose(front=False)
    draw.text((sheet_w + 55, 60), "Front View", fill=(235, 238, 245, 255))
    canvas.paste(front_img, (sheet_w + 45, 85), front_img)
    draw.text((sheet_w + 215, 60), "Back View (Crest)", fill=(235, 238, 245, 255))
    canvas.paste(back_img, (sheet_w + 205, 85), back_img)

    preview_path.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(preview_path)


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate Warring States Uchiha Boss 64x64 skin.")
    parser.add_argument("--out", type=Path, default=OUT_SKIN, help="Output 64x64 PNG path")
    parser.add_argument("--preview", type=Path, default=None, help="Optional preview sheet PNG path")
    args = parser.parse_args()

    skin = generate_skin(args.out)
    print(f"Generated {args.out} ({skin.size[0]}x{skin.size[1]})")
    if args.preview:
        render_preview(skin, args.preview)
        print(f"Generated preview {args.preview}")


if __name__ == "__main__":
    main()
