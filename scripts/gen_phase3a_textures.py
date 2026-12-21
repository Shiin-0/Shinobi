#!/usr/bin/env python3
"""
Generate cohesive 16x16 block textures (assets/shinobi/textures/block/deco/)
and 64x64 GUI inventory icons (assets/shinobi/textures/item/blocks/) for
Shinobi Mod Phase 3A building & interior blocks.

Palette matches existing shoji_panel.png & tatami_side.png:
  - Dark cedar frame:   (56, 37, 23)
  - Warm cedar wood:    (102, 70, 44)
  - Highlight cedar:    (128, 90, 58)
  - Warm shoji paper:   (241, 234, 219) / (248, 241, 226)
  - Kawara slate tiles: (44, 51, 64) .. (72, 82, 99)
  - Shikkui plaster:    (229, 221, 206) .. (242, 236, 224)
  - Indigo fabric:      (34, 49, 79) .. (58, 79, 118)
"""

from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageDraw

REPO_ROOT = Path(__file__).resolve().parent.parent
BLOCK_TEX_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "textures" / "block" / "deco"
ITEM_ICON_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "textures" / "item" / "blocks"

# Shared cohesive palette
WOOD_DARK = (56, 37, 23, 255)
WOOD_MID = (86, 58, 36, 255)
WOOD_WARM = (108, 74, 47, 255)
WOOD_LIGHT = (130, 92, 60, 255)
WOOD_DEEP = (40, 26, 16, 255)

PAPER_BASE = (241, 234, 219, 255)
PAPER_LIGHT = (248, 241, 226, 255)
PAPER_SHADE = (224, 214, 194, 255)

# Warm glowing chochin amber-cream
LANTERN_CORE = (252, 232, 182, 255)
LANTERN_MID = (244, 212, 150, 255)
LANTERN_SHADE = (222, 180, 116, 255)
LANTERN_RIB = (158, 118, 70, 255)

# Kawara ceramic slate
KAWARA_DEEP = (34, 40, 52, 255)
KAWARA_DARK = (46, 53, 67, 255)
KAWARA_MID = (58, 67, 83, 255)
KAWARA_LIGHT = (74, 85, 104, 255)
KAWARA_RIM = (90, 102, 122, 255)

# Shikkui lime plaster
PLASTER_DARK = (214, 206, 191, 255)
PLASTER_MID = (229, 221, 206, 255)
PLASTER_BASE = (237, 230, 217, 255)
PLASTER_LIGHT = (244, 239, 228, 255)

# Indigo fabric (zabuton / noren)
INDIGO_DEEP = (27, 39, 64, 255)
INDIGO_DARK = (37, 53, 84, 255)
INDIGO_MID = (48, 68, 106, 255)
INDIGO_LIGHT = (64, 88, 130, 255)
STITCH = (196, 188, 168, 255)


def new_16() -> Image.Image:
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def gen_kawara_tiles() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        row_phase = y % 4
        row_idx = y // 4
        x_shift = 2 if (row_idx % 2 == 1) else 0
        for x in range(16):
            col_phase = (x + x_shift) % 4
            if row_phase == 3:
                # Shadow overlap lip of each tile row
                c = KAWARA_DEEP if col_phase in (0, 3) else KAWARA_DARK
            elif row_phase == 0:
                # Subtle top highlight curve of wavy tile
                c = KAWARA_LIGHT if col_phase == 1 else (KAWARA_RIM if col_phase == 2 else KAWARA_DARK)
            else:
                if col_phase == 0:
                    c = KAWARA_DARK
                elif col_phase == 1:
                    c = KAWARA_MID
                elif col_phase == 2:
                    c = KAWARA_LIGHT if row_phase == 1 else KAWARA_MID
                else:
                    c = KAWARA_DARK
            px[x, y] = c
    return img


def gen_shikkui_plaster() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            h = (x * 37 + y * 17 + (x ^ y) * 13) % 19
            if h == 0:
                px[x, y] = PLASTER_DARK
            elif h in (1, 2, 3, 4):
                px[x, y] = PLASTER_MID
            elif h in (5, 6, 7):
                px[x, y] = PLASTER_LIGHT
            else:
                px[x, y] = PLASTER_BASE
    return img


def gen_shikkui_timber_wall_side() -> Image.Image:
    img = gen_shikkui_plaster()
    px = img.load()
    for y in range(16):
        for x in range(16):
            # Outer cedar timber frame + center vertical post + subtle mid horizontal rail
            if x in (0, 15) or y in (0, 15):
                px[x, y] = WOOD_DARK
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = WOOD_WARM if (x + y) % 3 != 0 else WOOD_MID
            elif x in (7, 8):
                px[x, y] = WOOD_DARK if x == 7 else WOOD_MID
            elif y == 8:
                px[x, y] = WOOD_MID
            elif y == 7:
                px[x, y] = WOOD_DARK
    return img


def gen_shoji_door_bottom() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            # Outer frame
            if x in (0, 15) or y in (0, 15):
                px[x, y] = WOOD_DARK
            elif x in (1, 14) or y == 14:
                px[x, y] = WOOD_WARM
            elif y >= 7:
                # Solid cedar wainscoting (lower kick panel)
                if y == 7:
                    px[x, y] = WOOD_DARK
                elif y == 8:
                    px[x, y] = WOOD_LIGHT
                else:
                    grain = (x * 7 + y * 3) % 11
                    if x % 4 == 0:
                        px[x, y] = WOOD_DARK
                    elif grain < 2:
                        px[x, y] = WOOD_MID
                    elif grain > 8:
                        px[x, y] = WOOD_LIGHT
                    else:
                        px[x, y] = WOOD_WARM
            else:
                # Upper lattice matching shoji_panel
                if x in (5, 10) or y == 3:
                    px[x, y] = WOOD_WARM if (x + y) % 2 == 0 else WOOD_MID
                else:
                    px[x, y] = PAPER_LIGHT if (x + y) % 4 == 0 else PAPER_BASE
    return img


def gen_shoji_door_top() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = WOOD_DARK
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = WOOD_WARM
            elif x in (5, 10) or y in (5, 10):
                px[x, y] = WOOD_WARM if (x + y) % 2 == 0 else WOOD_MID
            else:
                # Translucent shoji paper feel matching shoji_panel
                if (x + y) % 5 == 0:
                    px[x, y] = PAPER_LIGHT
                elif (x * 3 + y * 5) % 13 == 0:
                    px[x, y] = PAPER_SHADE
                else:
                    px[x, y] = PAPER_BASE
    return img


def gen_paper_lantern() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            # Rows 0..1: dark wood cap / rim, rows 2..13: glowing paper body with bamboo ribs, rows 14..15: wood base
            if y in (0, 1, 14, 15):
                px[x, y] = WOOD_DARK if (y in (0, 15) or x in (0, 15)) else WOOD_WARM
            elif y in (4, 8, 11):
                px[x, y] = LANTERN_RIB
            else:
                dist = abs(x - 7.5)
                if dist < 2.5 and 5 <= y <= 10:
                    px[x, y] = LANTERN_CORE
                elif dist < 5.0:
                    px[x, y] = LANTERN_MID
                else:
                    px[x, y] = LANTERN_SHADE
    return img


def gen_chabudai_top() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = WOOD_DEEP
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = WOOD_DARK
            else:
                # Subtle horizontal lacquered wood grain
                if y in (5, 10):
                    px[x, y] = WOOD_DARK
                elif (x + y * 3) % 9 == 0:
                    px[x, y] = WOOD_LIGHT
                elif (x * 2 + y * 5) % 7 == 0:
                    px[x, y] = WOOD_MID
                else:
                    px[x, y] = WOOD_WARM
    return img


def gen_chabudai_wood() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x % 4 == 0:
                px[x, y] = WOOD_DARK
            elif (x + y) % 6 == 0:
                px[x, y] = WOOD_MID
            else:
                px[x, y] = WOOD_WARM
    return img


def gen_zabuton_top() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = INDIGO_DEEP
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = INDIGO_DARK
            elif x in (7, 8) and y in (7, 8):
                # Classic center tuft button
                px[x, y] = INDIGO_DEEP if (x + y) % 2 == 0 else STITCH
            elif (x in (2, 13) and y in (2, 13)):
                px[x, y] = STITCH
            else:
                weave = (x + y) % 2
                if weave == 0:
                    px[x, y] = INDIGO_MID
                else:
                    px[x, y] = INDIGO_LIGHT if (x * 3 + y) % 11 == 0 else INDIGO_DARK
    return img


def gen_zabuton_side() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y in (0, 15):
                px[x, y] = INDIGO_DEEP
            elif y == 7 or y == 8:
                px[x, y] = INDIGO_LIGHT if x % 2 == 0 else INDIGO_MID
            else:
                px[x, y] = INDIGO_DARK if (x + y) % 2 == 0 else INDIGO_MID
    return img


def gen_scroll_shelf_front() -> Image.Image:
    img = new_16()
    px = img.load()
    # Dark wood cabinet frame with 3 shelf rows holding rolled shinobi scrolls
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 5, 10, 15):
                px[x, y] = WOOD_DARK
            elif x in (1, 14):
                px[x, y] = WOOD_MID
            else:
                px[x, y] = WOOD_DEEP

    scroll_rows = [
        (1, 4, [(2, 4, PAPER_BASE, PAPER_LIGHT), (5, 7, (148, 56, 52, 255), (178, 74, 68, 255)), (9, 11, INDIGO_MID, INDIGO_LIGHT), (12, 13, PAPER_SHADE, PAPER_BASE)]),
        (6, 9, [(2, 3, (64, 96, 62, 255), (84, 120, 78, 255)), (4, 6, PAPER_BASE, PAPER_LIGHT), (8, 10, PAPER_SHADE, PAPER_BASE), (11, 13, (148, 56, 52, 255), (178, 74, 68, 255))]),
        (11, 14, [(2, 4, INDIGO_MID, INDIGO_LIGHT), (5, 7, PAPER_BASE, PAPER_LIGHT), (8, 10, (166, 128, 68, 255), (196, 156, 90, 255)), (12, 13, (64, 96, 62, 255), (84, 120, 78, 255))]),
    ]
    for y0, y1, scrolls in scroll_rows:
        for x0, x1, body, cap in scrolls:
            for y in range(y0, y1 + 1):
                for x in range(x0, x1 + 1):
                    if y in (y0, y1):
                        px[x, y] = cap if x != x1 else body
                    elif x == x1:
                        px[x, y] = body
                    else:
                        px[x, y] = cap if x == x0 else body
    return img


def gen_scroll_shelf_side() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = WOOD_DARK
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = WOOD_MID
            else:
                if x % 4 == 0:
                    px[x, y] = WOOD_DARK
                elif (x + y * 2) % 8 == 0:
                    px[x, y] = WOOD_LIGHT
                else:
                    px[x, y] = WOOD_WARM
    return img


def gen_noren_curtain() -> Image.Image:
    img = new_16()
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y in (0, 1):
                px[x, y] = WOOD_DARK if y == 0 else WOOD_WARM
            elif y in (2, 15):
                px[x, y] = INDIGO_DEEP
            elif y == 14:
                px[x, y] = STITCH if x % 2 == 0 else INDIGO_MID
            else:
                weave = (x + y) % 3
                if weave == 0:
                    px[x, y] = INDIGO_MID
                elif weave == 1:
                    px[x, y] = INDIGO_DARK
                else:
                    px[x, y] = INDIGO_LIGHT if y in (5, 6) else INDIGO_MID
    return img


# ---------- 64x64 GUI Icon Helpers ----------

def shade_color(c: tuple[int, int, int, int], factor: float) -> tuple[int, int, int, int]:
    return (
        max(0, min(255, int(c[0] * factor))),
        max(0, min(255, int(c[1] * factor))),
        max(0, min(255, int(c[2] * factor))),
        c[3],
    )


def draw_iso_box(
    img: Image.Image,
    top_tex: Image.Image,
    left_tex: Image.Image,
    right_tex: Image.Image,
    cx: float = 32.0,
    top_y: float = 8.0,
    half_w: float = 22.0,
    top_h: float = 12.0,
    side_h: float = 26.0,
    outline: tuple[int, int, int, int] = (28, 22, 18, 255),
) -> None:
    """Draws a crisp pixel-art isometric textured box onto a 64x64 RGBA image."""
    p_top = (cx, top_y)
    p_right = (cx + half_w, top_y + top_h)
    p_mid = (cx, top_y + top_h * 2)
    p_left = (cx - half_w, top_y + top_h)
    p_bot_l = (p_left[0], p_left[1] + side_h)
    p_bot = (p_mid[0], p_mid[1] + side_h)
    p_bot_r = (p_right[0], p_right[1] + side_h)

    px = img.load()
    t_px = top_tex.load()
    l_px = left_tex.load()
    r_px = right_tex.load()

    def sample_bilinear_nearest(tex_px, u: float, v: float):
        tx = max(0, min(15, int(u * 16)))
        ty = max(0, min(15, int(v * 16)))
        return tex_px[tx, ty]

    # Top face
    for y in range(64):
        for x in range(64):
            dx = x - cx
            dy = y - (top_y + top_h)
            u = 0.5 + (dx / (2 * half_w)) + (dy / (2 * top_h))
            v = 0.5 - (dx / (2 * half_w)) + (dy / (2 * top_h))
            if 0.0 <= u < 1.0 and 0.0 <= v < 1.0:
                c = sample_bilinear_nearest(t_px, u, v)
                if c[3] > 0:
                    px[x, y] = shade_color(c, 1.06)

    # Left face
    for x in range(int(p_left[0]), int(p_mid[0])):
        u = (x - p_left[0]) / max(1.0, p_mid[0] - p_left[0])
        y0 = p_left[1] + u * (p_mid[1] - p_left[1])
        for y in range(int(y0), int(y0 + side_h) + 1):
            if 0 <= x < 64 and 0 <= y < 64:
                v = (y - y0) / max(1.0, side_h)
                if 0.0 <= v < 1.0:
                    c = sample_bilinear_nearest(l_px, u, v)
                    if c[3] > 0:
                        px[x, y] = shade_color(c, 0.86)

    # Right face
    for x in range(int(p_mid[0]), int(p_right[0]) + 1):
        u = (x - p_mid[0]) / max(1.0, p_right[0] - p_mid[0])
        y0 = p_mid[1] + u * (p_right[1] - p_mid[1])
        for y in range(int(y0), int(y0 + side_h) + 1):
            if 0 <= x < 64 and 0 <= y < 64:
                v = (y - y0) / max(1.0, side_h)
                if 0.0 <= v < 1.0:
                    c = sample_bilinear_nearest(r_px, u, v)
                    if c[3] > 0:
                        px[x, y] = shade_color(c, 0.72)

    d = ImageDraw.Draw(img)
    d.line([p_top, p_right, p_bot_r, p_bot, p_bot_l, p_left, p_top], fill=outline, width=2)


def make_door_icon(top_tex: Image.Image, bot_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    # Front tall shoji door icon centered nicely in 64x64
    top_scaled = top_tex.resize((26, 26), Image.NEAREST)
    bot_scaled = bot_tex.resize((26, 26), Image.NEAREST)
    img.paste(top_scaled, (19, 6))
    img.paste(bot_scaled, (19, 32))
    d = ImageDraw.Draw(img)
    d.rectangle([18, 5, 45, 58], outline=(28, 22, 18, 255), width=2)
    # Side thickness edge
    d.polygon([(45, 5), (49, 8), (49, 55), (45, 58)], fill=WOOD_DARK, outline=(28, 22, 18, 255))
    return img


def make_paper_lantern_icon(lantern_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Hanging string
    d.rectangle([30, 5, 33, 14], fill=WOOD_DARK)
    # Top cap
    d.rectangle([21, 13, 42, 19], fill=WOOD_DARK, outline=(24, 18, 14, 255), width=2)
    # Glowing body
    body = lantern_tex.crop((0, 2, 16, 14)).resize((28, 30), Image.NEAREST)
    img.paste(body, (18, 19))
    d.rectangle([17, 18, 46, 49], outline=(40, 28, 18, 255), width=2)
    # Bottom cap
    d.rectangle([21, 49, 42, 55], fill=WOOD_DARK, outline=(24, 18, 14, 255), width=2)
    # Tassel hint
    d.rectangle([31, 55, 32, 59], fill=(168, 58, 48, 255))
    return img


def make_chabudai_icon(top_tex: Image.Image, wood_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Back/side legs
    d.rectangle([14, 34, 19, 50], fill=WOOD_DARK, outline=(24, 18, 14, 255))
    d.rectangle([45, 34, 50, 50], fill=WOOD_DARK, outline=(24, 18, 14, 255))
    d.rectangle([29, 42, 35, 56], fill=WOOD_MID, outline=(24, 18, 14, 255))
    # Tabletop iso slab
    draw_iso_box(img, top_tex, wood_tex, wood_tex, cx=32, top_y=18, half_w=24, top_h=11, side_h=6)
    return img


def make_zabuton_icon(top_tex: Image.Image, side_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(img, top_tex, side_tex, side_tex, cx=32, top_y=24, half_w=22, top_h=11, side_h=9)
    return img


def make_noren_icon(noren_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Wooden rod across top
    d.rectangle([5, 11, 58, 17], fill=WOOD_WARM, outline=(28, 22, 18, 255), width=2)
    # 3 hanging split panels
    panel = noren_tex.crop((0, 2, 16, 16)).resize((14, 34), Image.NEAREST)
    for x in (9, 25, 41):
        img.paste(panel, (x, 17))
        d.rectangle([x - 1, 16, x + 14, 51], outline=(20, 26, 40, 255), width=2)
    return img


def make_kawara_stairs_icon(kawara_tex: Image.Image) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    # Lower half step + upper back step
    draw_iso_box(img, kawara_tex, kawara_tex, kawara_tex, cx=32, top_y=21, half_w=22, top_h=11, side_h=14)
    draw_iso_box(img, kawara_tex, kawara_tex, kawara_tex, cx=25, top_y=11, half_w=13, top_h=7, side_h=13)
    return img


def main() -> None:
    BLOCK_TEX_DIR.mkdir(parents=True, exist_ok=True)
    ITEM_ICON_DIR.mkdir(parents=True, exist_ok=True)

    block_textures = {
        "kawara_tiles": gen_kawara_tiles(),
        "shikkui_plaster": gen_shikkui_plaster(),
        "shikkui_timber_wall_side": gen_shikkui_timber_wall_side(),
        "shoji_door_bottom": gen_shoji_door_bottom(),
        "shoji_door_top": gen_shoji_door_top(),
        "paper_lantern": gen_paper_lantern(),
        "chabudai_top": gen_chabudai_top(),
        "chabudai_wood": gen_chabudai_wood(),
        "zabuton_top": gen_zabuton_top(),
        "zabuton_side": gen_zabuton_side(),
        "scroll_shelf_front": gen_scroll_shelf_front(),
        "scroll_shelf_side": gen_scroll_shelf_side(),
        "noren_curtain": gen_noren_curtain(),
    }

    for name, img in block_textures.items():
        out = BLOCK_TEX_DIR / f"{name}.png"
        img.save(out)
        print(f"Saved block texture: {out.relative_to(REPO_ROOT)} ({img.size[0]}x{img.size[1]})")

    # 64x64 GUI icons
    kawara = block_textures["kawara_tiles"]
    plaster = block_textures["shikkui_plaster"]
    timber_side = block_textures["shikkui_timber_wall_side"]
    shelf_front = block_textures["scroll_shelf_front"]
    shelf_side = block_textures["scroll_shelf_side"]

    icon_kawara_tiles = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(icon_kawara_tiles, kawara, kawara, kawara)

    icon_kawara_slab = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(icon_kawara_slab, kawara, kawara, kawara, top_y=21, side_h=13)

    icon_plaster = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(icon_plaster, plaster, plaster, plaster)

    icon_timber = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(icon_timber, plaster, timber_side, timber_side)

    icon_scroll_shelf = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    draw_iso_box(icon_scroll_shelf, shelf_side, shelf_front, shelf_side)

    icons = {
        "kawara_tiles": icon_kawara_tiles,
        "kawara_stairs": make_kawara_stairs_icon(kawara),
        "kawara_slab": icon_kawara_slab,
        "shikkui_plaster": icon_plaster,
        "shikkui_timber_wall": icon_timber,
        "shoji_door": make_door_icon(block_textures["shoji_door_top"], block_textures["shoji_door_bottom"]),
        "paper_lantern": make_paper_lantern_icon(block_textures["paper_lantern"]),
        "chabudai_table": make_chabudai_icon(block_textures["chabudai_top"], block_textures["chabudai_wood"]),
        "zabuton_cushion": make_zabuton_icon(block_textures["zabuton_top"], block_textures["zabuton_side"]),
        "scroll_shelf": icon_scroll_shelf,
        "noren_curtain": make_noren_icon(block_textures["noren_curtain"]),
    }

    for name, img in icons.items():
        assert img.size == (64, 64), f"{name} icon must be 64x64"
        out = ITEM_ICON_DIR / f"{name}.png"
        img.save(out)
        print(f"Saved 64x64 icon: {out.relative_to(REPO_ROOT)}")

    print("Done generating Phase 3A textures and icons.")


if __name__ == "__main__":
    main()
