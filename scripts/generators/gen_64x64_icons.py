#!/usr/bin/env python3
"""
Generates all 117 modern cel-shaded / vector-minimalist 64x64 RGBA inventory icons
for Shinobi under src/main/resources/assets/shinobi/textures/item/
(excluding *_3d.png which remain untouched), rendered at 256x256 (4x supersampling)
and downsampled with LANCZOS, plus a 2x-upscaled (128x128 per cell) labeled contact sheet.
"""

import math
import os
from PIL import Image, ImageChops, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX_ITEM = os.path.join(ROOT, "src", "main", "resources", "assets", "shinobi", "textures", "item")
CONTACT_SHEET_PATH = (
    "/home/antigravity/.gemini/jetski/brain/v1/default/"
    "jetski_remote_agents_3p_devbox/03395055-9e04-48c3-ab70-c35d106cc174/"
    "scratch/icon_contact_sheet_64.png"
)

CANVAS = 256
OUT_SIZE = 64
OUTLINE_W = 8  # 8px on 256x256 -> 2px final on 64x64
TRANSPARENT = (0, 0, 0, 0)


def rgba(hex_str, alpha=255):
    h = hex_str.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def new_canvas():
    return Image.new("RGBA", (CANVAS, CANVAS), TRANSPARENT)


def downsample_64(img256):
    out = img256.resize((OUT_SIZE, OUT_SIZE), Image.Resampling.LANCZOS)
    # Clean near-zero alpha halo specks while preserving smooth anti-aliased edges
    px = out.load()
    for y in range(OUT_SIZE):
        for x in range(OUT_SIZE):
            r, g, b, a = px[x, y]
            if a < 10:
                px[x, y] = (0, 0, 0, 0)
            elif a > 246:
                px[x, y] = (r, g, b, 255)
    return out


# ---------------------------------------------------------------------------
# VECTOR GEOMETRY & CEL-SHADING PRIMITIVES (256x256 canvas)
# ---------------------------------------------------------------------------
def rot_pt(pt, cx, cy, deg):
    rad = math.radians(deg)
    ca, sa = math.cos(rad), math.sin(rad)
    dx, dy = pt[0] - cx, pt[1] - cy
    return (cx + dx * ca - dy * sa, cy + dx * sa + dy * ca)


def rot_pts(pts, cx, cy, deg):
    return [rot_pt(p, cx, cy, deg) for p in pts]


def cubic_bezier(p0, p1, p2, p3, steps=36):
    pts = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        x = mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0]
        y = mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1]
        pts.append((x, y))
    return pts


def quad_bezier(p0, p1, p2, steps=28):
    pts = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        x = mt**2 * p0[0] + 2 * mt * t * p1[0] + t**2 * p2[0]
        y = mt**2 * p0[1] + 2 * mt * t * p1[1] + t**2 * p2[1]
        pts.append((x, y))
    return pts


def rounded_rect_pts(x0, y0, x1, y1, r, arc_steps=10):
    r = min(r, (x1 - x0) / 2.0, (y1 - y0) / 2.0)
    pts = []
    corners = [
        (x1 - r, y0 + r, -90, 0),
        (x1 - r, y1 - r, 0, 90),
        (x0 + r, y1 - r, 90, 180),
        (x0 + r, y0 + r, 180, 270),
    ]
    for cx, cy, a0, a1 in corners:
        for i in range(arc_steps + 1):
            ang = math.radians(a0 + (a1 - a0) * i / arc_steps)
            pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    return pts


def stroke_smooth(draw, pts, width, fill, closed=False):
    if len(pts) < 2:
        return
    r = width / 2.0
    p_list = list(pts)
    if closed:
        p_list.append(p_list[0])
    for i in range(len(p_list) - 1):
        x0, y0 = p_list[i]
        x1, y1 = p_list[i + 1]
        draw.line([(x0, y0), (x1, y1)], fill=fill, width=int(round(width)))
    for x, y in p_list:
        draw.ellipse([x - r, y - r, x + r, y + r], fill=fill)


def draw_cel_shape(canvas, pts, base_col, outline_col, outline_w=OUTLINE_W,
                   hi_polys=None, sh_polys=None, hi_col=None, sh_col=None,
                   extra_fn=None):
    """
    Renders a crisp cel-shaded polygon onto `canvas`:
      1. Builds an interior mask from `pts`.
      2. Fills `base_col`, clips `sh_polys` and `hi_polys` (and optional `extra_fn(draw)`)
         strictly inside the interior mask so there is zero color bleed.
      3. Composites onto `canvas`, then strokes `outline_col` cleanly around `pts`.
    """
    layer = new_canvas()
    ldraw = ImageDraw.Draw(layer)
    ldraw.polygon(pts, fill=base_col)

    if sh_polys and sh_col:
        for sp in sh_polys:
            ldraw.polygon(sp, fill=sh_col)
    if hi_polys and hi_col:
        for hp in hi_polys:
            ldraw.polygon(hp, fill=hi_col)
    if extra_fn is not None:
        extra_fn(ldraw)

    # Clip strictly to polygon alpha mask
    mask = Image.new("L", (CANVAS, CANVAS), 0)
    ImageDraw.Draw(mask).polygon(pts, fill=255)
    r, g, b, a = layer.split()
    a = ImageChops.darker(a, mask)
    clipped = Image.merge("RGBA", (r, g, b, a))
    canvas.alpha_composite(clipped)

    if outline_col and outline_w > 0:
        stroke_smooth(ImageDraw.Draw(canvas), pts, outline_w, outline_col, closed=True)


def draw_cel_ellipse(canvas, bbox, base_col, outline_col, outline_w=OUTLINE_W,
                     hi_col=None, sh_col=None, extra_fn=None):
    x0, y0, x1, y1 = bbox
    layer = new_canvas()
    ldraw = ImageDraw.Draw(layer)
    ldraw.ellipse(bbox, fill=base_col)

    if sh_col:
        w, h = x1 - x0, y1 - y0
        ldraw.ellipse([x0 + w * 0.14, y0 + h * 0.18, x1 + w * 0.16, y1 + h * 0.16], fill=sh_col)
        ldraw.ellipse([x0 - w * 0.04, y0 - h * 0.04, x1 - w * 0.14, y1 - h * 0.14], fill=base_col)
    if hi_col:
        w, h = x1 - x0, y1 - y0
        ldraw.ellipse([x0 + w * 0.14, y0 + h * 0.12, x0 + w * 0.56, y0 + h * 0.44], fill=hi_col)
    if extra_fn is not None:
        extra_fn(ldraw)

    mask = Image.new("L", (CANVAS, CANVAS), 0)
    ImageDraw.Draw(mask).ellipse(bbox, fill=255)
    r, g, b, a = layer.split()
    a = ImageChops.darker(a, mask)
    canvas.alpha_composite(Image.merge("RGBA", (r, g, b, a)))

    if outline_col and outline_w > 0:
        ImageDraw.Draw(canvas).ellipse(bbox, outline=outline_col, width=outline_w)


def draw_cel_capsule(canvas, p0, p1, radius, base_col, outline_col, outline_w=OUTLINE_W,
                     hi_col=None, sh_col=None):
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    length = math.hypot(dx, dy) or 1.0
    nx, ny = -dy / length, dx / length
    ang = math.degrees(math.atan2(dy, dx))
    pts = []
    for i in range(13):
        a = math.radians(ang + 90 + 180 * i / 12)
        pts.append((p0[0] + radius * math.cos(a), p0[1] + radius * math.sin(a)))
    for i in range(13):
        a = math.radians(ang - 90 + 180 * i / 12)
        pts.append((p1[0] + radius * math.cos(a), p1[1] + radius * math.sin(a)))
    hi_poly = None
    sh_poly = None
    if hi_col:
        hi_poly = [[
            (p0[0] - nx * radius, p0[1] - ny * radius),
            (p1[0] - nx * radius, p1[1] - ny * radius),
            (p1[0] - nx * radius * 0.15, p1[1] - ny * radius * 0.15),
            (p0[0] - nx * radius * 0.15, p0[1] - ny * radius * 0.15),
        ]]
    if sh_col:
        sh_poly = [[
            (p0[0] + nx * radius * 0.25, p0[1] + ny * radius * 0.25),
            (p1[0] + nx * radius * 0.25, p1[1] + ny * radius * 0.25),
            (p1[0] + nx * radius * 1.1, p1[1] + ny * radius * 1.1),
            (p0[0] + nx * radius * 1.1, p0[1] + ny * radius * 1.1),
        ]]
    draw_cel_shape(canvas, pts, base_col, outline_col, outline_w,
                   hi_polys=hi_poly, sh_polys=sh_poly, hi_col=hi_col, sh_col=sh_col)


# ---------------------------------------------------------------------------
# 1. HEADBANDS (25 icons)
# ---------------------------------------------------------------------------
CLOTH_BLUE = (rgba("#0c1836"), rgba("#3e70d2"), rgba("#244998"), rgba("#162d64"))
CLOTH_BLACK = (rgba("#0c0d12"), rgba("#444a5a"), rgba("#272b36"), rgba("#161920"))
CLOTH_RED = (rgba("#34080c"), rgba("#e0343c"), rgba("#ac1e24"), rgba("#741216"))


def draw_village_emblem(canvas, symbol):
    eng = rgba("#1e2532")
    eng_soft = rgba("#394356")
    d = ImageDraw.Draw(canvas)
    cx, cy = 128, 128

    if symbol == "blank":
        # Subtle clean diagonal sheen already handled on plate
        return

    elif symbol == "leaf":
        # Konoha spiral + right leaf tip + bottom-left stem
        # Outer spiral turning inward clockwise/counter-clockwise
        spiral_pts = []
        turns = 1.68
        steps = 64
        for i in range(steps + 1):
            t = i / steps
            ang = math.radians(35 + t * 360 * turns)
            rad = 22.0 * (1.0 - 0.78 * t) + 1.5
            spiral_pts.append((cx - 2 + rad * math.cos(ang), cy + rad * math.sin(ang)))
        stroke_smooth(d, spiral_pts, 6.2, eng)
        # Sharp triangular leaf wing on right
        wing = [(cx + 15, cy - 11), (cx + 35, cy - 3), (cx + 17, cy + 5)]
        d.polygon(wing, fill=eng)
        # Curved stem at bottom-left
        stem = quad_bezier((cx - 17, cy + 12), (cx - 25, cy + 20), (cx - 34, cy + 19), steps=18)
        stroke_smooth(d, stem, 6.0, eng)

    elif symbol == "sand":
        # Sunagakure hourglass / gourd emblem
        top_bulb = [(cx - 20, cy - 23), (cx + 20, cy - 23), (cx + 5, cy - 2), (cx - 5, cy - 2)]
        bot_bulb = [(cx - 5, cy + 2), (cx + 5, cy + 2), (cx + 20, cy + 23), (cx - 20, cy + 23)]
        # Smooth curves
        left_curve = cubic_bezier((cx - 19, cy - 22), (cx - 23, cy - 8), (cx - 6, cy - 4), (cx - 5, cy))
        left_curve2 = cubic_bezier((cx - 5, cy), (cx - 6, cy + 4), (cx - 23, cy + 8), (cx - 19, cy + 22))
        right_curve = cubic_bezier((cx + 19, cy + 22), (cx + 23, cy + 8), (cx + 6, cy + 4), (cx + 5, cy))
        right_curve2 = cubic_bezier((cx + 5, cy), (cx + 6, cy - 4), (cx + 23, cy - 8), (cx + 19, cy - 22))
        stroke_smooth(d, left_curve + left_curve2, 5.8, eng)
        stroke_smooth(d, right_curve + right_curve2, 5.8, eng)
        stroke_smooth(d, [(cx - 20, cy - 22), (cx + 20, cy - 22)], 5.8, eng)
        stroke_smooth(d, [(cx - 20, cy + 22), (cx + 20, cy + 22)], 5.8, eng)
        # Small center sand dot
        d.ellipse([cx - 3.5, cy - 3.5, cx + 3.5, cy + 3.5], fill=eng)

    elif symbol == "mist":
        # Kirigakure 4 sleek parallel S-wave bands
        for ox, oy in [(-18, -10), (14, -10), (-14, 10), (18, 10)]:
            w = cubic_bezier(
                (cx + ox - 11, cy + oy - 9),
                (cx + ox - 2, cy + oy - 13),
                (cx + ox + 2, cy + oy + 13),
                (cx + ox + 11, cy + oy + 9),
                steps=20,
            )
            stroke_smooth(d, w, 5.6, eng)

    elif symbol == "cloud":
        # Kumogakure twin interlocking stylized cloud puffs
        for sign in (-1, 1):
            px = cx + sign * 15
            loop = []
            for i in range(44):
                t = i / 43.0
                ang = math.radians(sign * (-60 + 310 * t) + (180 if sign < 0 else 0))
                r = 16.0 - 9.0 * t
                loop.append((px + r * math.cos(ang), cy + r * math.sin(ang)))
            stroke_smooth(d, loop, 5.5, eng)
        stroke_smooth(d, [(cx - 10, cy - 16), (cx + 10, cy - 16)], 5.2, eng)

    elif symbol == "rock":
        # Iwagakure twin stacked angular stones
        top_stone = [(cx - 14, cy - 5), (cx - 8, cy - 22), (cx + 10, cy - 22), (cx + 16, cy - 5)]
        bot_stone = [(cx - 27, cy + 22), (cx - 19, cy + 1), (cx + 19, cy + 1), (cx + 27, cy + 22)]
        stroke_smooth(d, top_stone, 5.6, eng, closed=True)
        stroke_smooth(d, bot_stone, 5.8, eng, closed=True)

    elif symbol == "sound":
        # Otogakure eighth musical note
        # Tilted oval notehead
        head = []
        for i in range(25):
            a = math.radians(i * 15)
            hx = 12 * math.cos(a)
            hy = 8.5 * math.sin(a)
            rx, ry = rot_pt((hx, hy), 0, 0, -25)
            head.append((cx - 9 + rx, cy + 13 + ry))
        d.polygon(head, fill=eng)
        # Stem & curved double flag
        stroke_smooth(d, [(cx + 1, cy + 10), (cx + 1, cy - 22)], 6.0, eng)
        flag1 = cubic_bezier((cx + 1, cy - 22), (cx + 16, cy - 19), (cx + 26, cy - 10), (cx + 20, cy + 1))
        flag2 = cubic_bezier((cx + 1, cy - 11), (cx + 12, cy - 9), (cx + 20, cy - 2), (cx + 15, cy + 7))
        stroke_smooth(d, flag1, 5.6, eng)
        stroke_smooth(d, flag2, 5.0, eng)

    elif symbol == "rain":
        # Amegakure 4 clean vertical rain drops/bars
        for xoff in (-22, -7.5, 7.5, 22):
            stroke_smooth(d, [(cx + xoff, cy - 20), (cx + xoff, cy + 20)], 6.2, eng)

    elif symbol == "grass":
        # Kusagakure 3 graceful grass blades from curved base
        base = quad_bezier((cx - 26, cy + 20), (cx, cy + 24), (cx + 26, cy + 20))
        stroke_smooth(d, base, 5.6, eng)
        b_mid = quad_bezier((cx, cy + 20), (cx - 2, cy - 2), (cx + 2, cy - 23))
        b_left = quad_bezier((cx - 10, cy + 20), (cx - 18, cy + 2), (cx - 24, cy - 14))
        b_right = quad_bezier((cx + 10, cy + 20), (cx + 18, cy + 2), (cx + 24, cy - 14))
        for b in (b_mid, b_left, b_right):
            stroke_smooth(d, b, 5.6, eng)

    elif symbol == "waterfall":
        # Takigakure cascading water swirl
        outer = cubic_bezier((cx - 22, cy - 16), (cx + 10, cy - 28), (cx + 30, cy - 4), (cx + 8, cy + 18))
        tail = quad_bezier((cx + 8, cy + 18), (cx - 6, cy + 25), (cx - 20, cy + 16))
        inner = cubic_bezier((cx - 10, cy - 4), (cx + 8, cy - 10), (cx + 14, cy + 4), (cx - 2, cy + 10))
        stroke_smooth(d, outer + tail, 6.0, eng)
        stroke_smooth(d, inner, 5.4, eng)

    elif symbol == "lava":
        # Volcanic mountain triangle with glowing magma drop center
        tri = [(cx, cy - 23), (cx + 25, cy + 21), (cx - 25, cy + 21)]
        stroke_smooth(d, tri, 5.8, eng, closed=True)
        magma = [(cx, cy - 8), (cx + 10, cy + 13), (cx - 10, cy + 13)]
        d.polygon(magma, fill=rgba("#eb5a1c"))
        d.ellipse([cx - 5, cy + 2, cx + 5, cy + 12], fill=rgba("#ff9838"))

    elif symbol == "youtube":
        badge = rounded_rect_pts(cx - 34, cy - 22, cx + 34, cy + 22, 11)
        draw_cel_shape(canvas, badge, rgba("#d01f26"), rgba("#6e1014"), outline_w=4,
                       hi_polys=[[(cx - 34, cy - 22), (cx + 34, cy - 22), (cx + 34, cy - 6), (cx - 34, cy - 6)]],
                       hi_col=rgba("#e83840"))
        play = [(cx - 10, cy - 11), (cx + 15, cy), (cx - 10, cy + 11)]
        ImageDraw.Draw(canvas).polygon(play, fill=rgba("#ffffff"))
        return

    # Subtle lower bevel highlight on engraved symbol
    if symbol != "blank":
        # Tiny inner gleam on plate corner
        _ = eng_soft


def make_headband(cloth_pal, symbol=None, scratched=False):
    c_out, c_hi, c_mid, c_sh = cloth_pal
    img = new_canvas()

    # 1. Trailing cloth ties behind/bottom-right
    tie1 = [
        (168, 148), (222, 186), (236, 206), (206, 212), (156, 168)
    ]
    tie2 = [
        (152, 160), (192, 212), (174, 230), (152, 206), (138, 170)
    ]
    draw_cel_shape(img, tie2, c_sh, c_out, OUTLINE_W,
                   hi_polys=[[(152, 160), (178, 194), (160, 202), (138, 170)]], hi_col=c_mid)
    draw_cel_shape(img, tie1, c_mid, c_out, OUTLINE_W,
                   hi_polys=[[(168, 148), (222, 186), (214, 198), (162, 160)]], hi_col=c_hi,
                   sh_polys=[[(156, 168), (236, 206), (206, 212), (146, 176)]], sh_col=c_sh)

    # 2. Curved cloth headband loop (top arch + sides)
    top_arch = cubic_bezier((22, 118), (34, 34), (222, 34), (234, 118), steps=36)
    bot_arch = cubic_bezier((234, 152), (222, 186), (34, 186), (22, 152), steps=36)
    cloth_pts = top_arch + [(238, 136)] + bot_arch + [(18, 136)]
    draw_cel_shape(
        img, cloth_pts, c_mid, c_out, OUTLINE_W,
        hi_polys=[[(16, 36), (240, 36), (240, 86), (16, 86)]], hi_col=c_hi,
        sh_polys=[[(16, 146), (240, 146), (240, 196), (16, 196)]], sh_col=c_sh,
    )

    # 3. Brushed steel plate centered cleanly
    plate_pts = rounded_rect_pts(42, 82, 214, 174, 14)
    p_out = rgba("#1b212d")
    p_hi = rgba("#eef4fc")
    p_mid = rgba("#c2ccd9")
    p_sh = rgba("#8894a8")

    def plate_extras(d):
        # Diagonal subtle specular sheen across metal plate
        d.polygon([(74, 82), (112, 82), (76, 174), (42, 174)], fill=rgba("#dde6f4"))
        d.polygon([(126, 82), (142, 82), (106, 174), (90, 174)], fill=rgba("#eef4fc"))

    draw_cel_shape(
        img, plate_pts, p_mid, p_out, OUTLINE_W,
        hi_polys=[[(40, 80), (216, 80), (216, 98), (40, 98)]], hi_col=p_hi,
        sh_polys=[[(40, 156), (216, 156), (216, 176), (40, 176)], [(194, 80), (216, 80), (216, 176), (194, 176)]],
        sh_col=p_sh,
        extra_fn=plate_extras,
    )

    # Corner rivets (6 clean rivets: 3 left, 3 right)
    d = ImageDraw.Draw(img)
    rv_dark = rgba("#475162")
    rv_hi = rgba("#dce5f2")
    for rx in (58, 198):
        for ry in (100, 128, 156):
            d.ellipse([rx - 4.5, ry - 4.5, rx + 4.5, ry + 4.5], fill=rv_dark)
            d.ellipse([rx - 3.5, ry - 3.5, rx + 1.5, ry + 1.5], fill=rv_hi)

    # 4. Village symbol
    draw_village_emblem(img, symbol)

    # 5. Rogue ninja horizontal gash if scratched
    if scratched:
        gash = [(56, 128), (200, 128)]
        # Bright upper metallic scratch lip
        stroke_smooth(d, [(58, 123), (198, 123)], 4.5, rgba("#f8fbff"))
        # Deep dark gash
        stroke_smooth(d, gash, 8.0, rgba("#101319"))

    return downsample_64(img)


# ---------------------------------------------------------------------------
# 2. WEAPONS & CONSUMABLES (21 icons)
# ---------------------------------------------------------------------------
def make_kunai(variant="normal"):
    img = new_canvas()
    # Build upright along x=128 from bottom to top, then rotate +45° (bottom-left -> top-right)
    cx, cy = 128, 128
    rot = 45.0

    # Pommel ring (bottom at y=222)
    ring_c = rot_pt((128, 222), cx, cy, rot)
    ring_col = rgba("#ebc034") if variant == "hiraishin" else rgba("#7e8a9c")
    ring_out = rgba("#151922")
    d = ImageDraw.Draw(img)
    d.ellipse([ring_c[0] - 20, ring_c[1] - 20, ring_c[0] + 20, ring_c[1] + 20],
              outline=ring_out, width=16)
    d.ellipse([ring_c[0] - 16, ring_c[1] - 16, ring_c[0] + 16, ring_c[1] + 16],
              outline=ring_col, width=7)

    # Hanging explosive tag (behind handle if explosive)
    if variant == "explosive":
        tag_pts = rot_pts([(134, 174), (168, 186), (156, 240), (122, 228)], cx, cy, 20)
        draw_cel_shape(
            img, tag_pts, rgba("#efe2be"), rgba("#2a1b14"), 7,
            sh_polys=[rot_pts([(148, 174), (170, 174), (170, 244), (144, 244)], cx, cy, 20)],
            sh_col=rgba("#d4c298"),
        )
        # Crisp crimson seal stripe & inner glyph on tag
        td = ImageDraw.Draw(img)
        t_c = rot_pt((144, 208), cx, cy, 20)
        box = rot_pts([(132, 188), (158, 188), (158, 228), (132, 228)], cx, cy, 20)
        stroke_smooth(td, box, 4, rgba("#c81e24"), closed=True)
        stroke_smooth(td, [rot_pt((138, 200), cx, cy, 20), rot_pt((152, 200), cx, cy, 20)], 4, rgba("#c81e24"))
        stroke_smooth(td, [rot_pt((145, 194), cx, cy, 20), rot_pt((145, 220), cx, cy, 20)], 4, rgba("#c81e24"))

    # Handle wrap
    grip_pts = rot_pts(rounded_rect_pts(119, 146, 137, 206, 5), cx, cy, rot)
    if variant == "explosive":
        g_mid, g_hi, g_sh = rgba("#b82428"), rgba("#dc3a3e"), rgba("#7c1418")
    elif variant == "hiraishin":
        g_mid, g_hi, g_sh = rgba("#e4b82c"), rgba("#ffe066"), rgba("#a67c14")
    else:
        g_mid, g_hi, g_sh = rgba("#8c4a2e"), rgba("#b46440"), rgba("#5e2e1a")

    draw_cel_shape(
        img, grip_pts, g_mid, ring_out, OUTLINE_W,
        hi_polys=[rot_pts([(118, 146), (127, 146), (127, 206), (118, 206)], cx, cy, rot)], hi_col=g_hi,
        sh_polys=[rot_pts([(130, 146), (138, 146), (138, 206), (130, 206)], cx, cy, rot)], sh_col=g_sh,
    )

    # Handle collar guard
    collar = rot_pts(rounded_rect_pts(112, 138, 144, 150, 4), cx, cy, rot)
    draw_cel_shape(img, collar, rgba("#7c889b"), ring_out, 7,
                   hi_polys=[rot_pts([(112, 138), (128, 138), (128, 150), (112, 150)], cx, cy, rot)],
                   hi_col=rgba("#b4c2d4"))

    # Blade
    if variant == "hiraishin":
        # 3-pronged Minato blade
        prong_l = rot_pts([(116, 140), (96, 108), (94, 62), (112, 92)], cx, cy, rot)
        prong_r = rot_pts([(140, 140), (160, 108), (162, 62), (144, 92)], cx, cy, rot)
        for pr, col in ((prong_l, rgba("#dce6f2")), (prong_r, rgba("#8694a8"))):
            draw_cel_shape(img, pr, col, ring_out, 7)
        blade = rot_pts([(128, 16), (150, 96), (138, 140), (118, 140), (106, 96)], cx, cy, rot)
    else:
        blade = rot_pts([(128, 16), (160, 94), (140, 140), (116, 140), (96, 94)], cx, cy, rot)

    draw_cel_shape(
        img, blade, rgba("#b0bece"), ring_out, OUTLINE_W,
        hi_polys=[rot_pts([(128, 14), (128, 142), (94, 142), (94, 14)], cx, cy, rot)],
        hi_col=rgba("#eef5fc"),
        sh_polys=[rot_pts([(128, 14), (164, 14), (164, 142), (128, 142)], cx, cy, rot)],
        sh_col=rgba("#6e7b8e"),
    )
    # Crisp center bevel ridge
    stroke_smooth(ImageDraw.Draw(img), rot_pts([(128, 22), (128, 136)], cx, cy, rot), 4, rgba("#3e4858"))
    return downsample_64(img)


def make_shuriken():
    img = new_canvas()
    cx, cy = 128, 128
    out_col = rgba("#141820")
    hi_col = rgba("#eef5fc")
    mid_col = rgba("#9fb0c4")
    sh_col = rgba("#5e6c80")

    # 4 concave star points rotated 12° for crisp dynamic silhouette
    pts = []
    rot = 12.0
    for i in range(4):
        a0 = i * 90 + rot
        pts.append(rot_pt((cx, cy - 104), cx, cy, a0))
        pts.extend(quad_bezier(
            rot_pt((cx + 12, cy - 52), cx, cy, a0),
            rot_pt((cx + 26, cy - 26), cx, cy, a0),
            rot_pt((cx + 52, cy - 12), cx, cy, a0),
            steps=10,
        ))
    # Actually let's compute exact 4-arm star cleanly:
    star_pts = []
    for i in range(4):
        base_a = i * 90 + rot
        tip = rot_pt((cx, cy - 102), cx, cy, base_a)
        right_arm = quad_bezier(
            tip,
            rot_pt((cx + 22, cy - 42), cx, cy, base_a),
            rot_pt((cx + 28, cy - 28), cx, cy, base_a),
            steps=12,
        )
        star_pts.extend(right_arm)

    # Faceted shading per arm
    def shuriken_facets(d):
        for i in range(4):
            ba = i * 90 + rot
            tip = rot_pt((cx, cy - 102), cx, cy, ba)
            mid_v = rot_pt((cx + 28, cy - 28), cx, cy, ba)
            d.polygon([tip, (cx, cy), mid_v], fill=sh_col if i in (1, 2) else mid_col)
            mid_l = rot_pt((cx - 28, cy - 28), cx, cy, ba)
            d.polygon([tip, (cx, cy), mid_l], fill=hi_col if i in (0, 3) else mid_col)

    draw_cel_shape(img, star_pts, mid_col, out_col, OUTLINE_W, extra_fn=shuriken_facets)

    # Cutout center hole cleanly
    mask = Image.new("L", (CANVAS, CANVAS), 255)
    ImageDraw.Draw(mask).ellipse([cx - 20, cy - 20, cx + 20, cy + 20], fill=0)
    r, g, b, a = img.split()
    a = ImageChops.darker(a, mask)
    img = Image.merge("RGBA", (r, g, b, a))
    ImageDraw.Draw(img).ellipse([cx - 22, cy - 22, cx + 22, cy + 22], outline=out_col, width=OUTLINE_W)
    return downsample_64(img)


def make_fuma_shuriken():
    img = new_canvas()
    cx, cy = 128, 128
    out_col = rgba("#12151c")
    hi_col = rgba("#eef5fc")
    mid_col = rgba("#a4b4c8")
    sh_col = rgba("#5b687c")

    # 4 hooked curved scythe blades around central hub
    for i in range(4):
        ba = i * 90 + 18
        outer = cubic_bezier((cx - 10, cy - 30), (cx - 12, cy - 78), (cx + 16, cy - 110), (cx + 68, cy - 88), steps=20)
        inner = cubic_bezier((cx + 68, cy - 88), (cx + 28, cy - 74), (cx + 16, cy - 52), (cx + 18, cy - 28), steps=20)
        blade = rot_pts(outer + inner, cx, cy, ba)
        draw_cel_shape(
            img, blade, mid_col, out_col, OUTLINE_W,
            hi_polys=[rot_pts(outer + [(cx + 20, cy - 68), (cx, cy - 30)], cx, cy, ba)],
            hi_col=hi_col,
            sh_polys=[rot_pts([(cx + 8, cy - 52), (cx + 68, cy - 88)] + inner, cx, cy, ba)],
            sh_col=sh_col,
        )

    # Central bronze-gold ring hub
    d = ImageDraw.Draw(img)
    d.ellipse([cx - 38, cy - 38, cx + 38, cy + 38], fill=rgba("#8492a6"), outline=out_col, width=OUTLINE_W)
    d.ellipse([cx - 30, cy - 30, cx + 30, cy + 30], fill=rgba("#d8a828"), outline=out_col, width=6)
    # 4 tiny rivets on ring
    for i in range(4):
        rx, ry = rot_pt((cx, cy - 22), cx, cy, i * 90 + 45)
        d.ellipse([rx - 3.5, ry - 3.5, rx + 3.5, ry + 3.5], fill=rgba("#523a10"))
    # Cutout center hole
    mask = Image.new("L", (CANVAS, CANVAS), 255)
    ImageDraw.Draw(mask).ellipse([cx - 14, cy - 14, cx + 14, cy + 14], fill=0)
    r, g, b, a = img.split()
    a = ImageChops.darker(a, mask)
    img = Image.merge("RGBA", (r, g, b, a))
    ImageDraw.Draw(img).ellipse([cx - 16, cy - 16, cx + 16, cy + 16], outline=out_col, width=6)
    return downsample_64(img)


def make_senbon():
    img = new_canvas()
    cx, cy = 128, 128
    out_col = rgba("#151a22")
    for offset in (-34, 0, 34):
        pts = rot_pts([
            (cx + offset, cy - 102),
            (cx + offset + 7, cy - 58),
            (cx + offset + 6, cy + 88),
            (cx + offset, cy + 98),
            (cx + offset - 6, cy + 88),
            (cx + offset - 7, cy - 58),
        ], cx, cy, 45)
        draw_cel_shape(
            img, pts, rgba("#a4b4c8"), out_col, 7,
            hi_polys=[rot_pts([(cx + offset - 8, cy - 104), (cx + offset, cy - 104),
                               (cx + offset, cy + 100), (cx + offset - 8, cy + 100)], cx, cy, 45)],
            hi_col=rgba("#eef6ff"),
        )
        # Small eyelet ring at pommel end
        ep = rot_pt((cx + offset, cy + 96), cx, cy, 45)
        d = ImageDraw.Draw(img)
        d.ellipse([ep[0] - 9, ep[1] - 9, ep[0] + 9, ep[1] + 9], fill=rgba("#8c98aa"), outline=out_col, width=6)
        d.ellipse([ep[0] - 3, ep[1] - 3, ep[0] + 3, ep[1] + 3], fill=out_col)
    return downsample_64(img)


def make_anbu_tanto():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#12141a")

    # Sleek straight-back curved-edge tanto blade
    blade = rot_pts([
        (124, 18), (138, 42), (138, 152), (118, 152), (118, 36)
    ], cx, cy, rot)
    draw_cel_shape(
        img, blade, rgba("#b4c2d4"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(128, 16), (140, 16), (140, 152), (128, 152)], cx, cy, rot)],
        hi_col=rgba("#eef4fc"),
        sh_polys=[rot_pts([(116, 16), (128, 16), (128, 152), (116, 152)], cx, cy, rot)],
        sh_col=rgba("#6e7c90"),
    )
    # Tsuba guard
    tsuba = rot_pts(rounded_rect_pts(106, 148, 150, 160, 4), cx, cy, rot)
    draw_cel_shape(img, tsuba, rgba("#485060"), out_col, 7,
                   hi_polys=[rot_pts([(106, 148), (150, 148), (150, 154), (106, 154)], cx, cy, rot)],
                   hi_col=rgba("#788498"))
    # Crimson diamond-wrapped hilt
    hilt = rot_pts(rounded_rect_pts(119, 160, 137, 224, 5), cx, cy, rot)
    def hilt_wrap(d):
        for y in range(168, 218, 14):
            diam = rot_pts([(128, y - 5), (134, y), (128, y + 5), (122, y)], cx, cy, rot)
            d.polygon(diam, fill=rgba("#9c2028"))
    draw_cel_shape(img, hilt, rgba("#252934"), out_col, OUTLINE_W, extra_fn=hilt_wrap)
    return downsample_64(img)


def make_bone_sword():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#2a2018")
    # Organic scalloped bone sword
    left_edge = [(128, 16)]
    right_edge = []
    for i, y in enumerate(range(46, 198, 24)):
        w = 18 - i * 0.8
        left_edge.extend([(128 - w, y), (128 - w * 0.68, y + 12)])
        right_edge.insert(0, (128 + w, y))
        right_edge.insert(0, (128 + w * 0.68, y + 12))
    pommel = [(112, 206), (114, 224), (128, 220), (142, 224), (144, 206)]
    pts = rot_pts(left_edge + pommel + right_edge, cx, cy, rot)
    draw_cel_shape(
        img, pts, rgba("#e6dcc6"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(104, 14), (128, 14), (128, 226), (104, 226)], cx, cy, rot)],
        hi_col=rgba("#faf6ec"),
        sh_polys=[rot_pts([(132, 14), (154, 14), (154, 226), (132, 226)], cx, cy, rot)],
        sh_col=rgba("#b8ab92"),
    )
    # Vertebral ridge markings
    d = ImageDraw.Draw(img)
    for y in range(58, 190, 24):
        stroke_smooth(d, rot_pts([(121, y), (135, y)], cx, cy, rot), 4, rgba("#9a8c74"))
    return downsample_64(img)


def make_chakra_blades():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#101822")

    # Glowing cyan chakra outer energy edge
    aura = rot_pts([(134, 14), (168, 86), (154, 148), (124, 148), (124, 48)], cx, cy, rot)
    draw_cel_shape(img, aura, rgba("#48e4ff"), rgba("#166886"), 6,
                   hi_polys=[rot_pts([(136, 18), (164, 86), (152, 134), (136, 134)], cx, cy, rot)],
                   hi_col=rgba("#c6fbff"))

    # Steel trench blade core
    blade = rot_pts([(128, 32), (148, 88), (142, 148), (114, 148), (114, 72)], cx, cy, rot)
    draw_cel_shape(img, blade, rgba("#a4b4c8"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(128, 32), (150, 32), (150, 148), (128, 148)], cx, cy, rot)],
                   hi_col=rgba("#e8f4fc"),
                   sh_polys=[rot_pts([(112, 32), (128, 32), (128, 148), (112, 148)], cx, cy, rot)],
                   sh_col=rgba("#627084"))

    # Brass knuckle trench guard
    guard = rot_pts(rounded_rect_pts(100, 146, 146, 220, 14), cx, cy, rot)
    draw_cel_shape(img, guard, rgba("#d4a438"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(100, 146), (122, 146), (122, 220), (100, 220)], cx, cy, rot)],
                   hi_col=rgba("#f4d060"))
    # Knuckle finger cutouts
    mask = Image.new("L", (CANVAS, CANVAS), 255)
    md = ImageDraw.Draw(mask)
    for fy in (164, 184, 204):
        fp = rot_pt((116, fy), cx, cy, rot)
        md.ellipse([fp[0] - 6, fp[1] - 6, fp[0] + 6, fp[1] + 6], fill=0)
    r, g, b, a = img.split()
    img = Image.merge("RGBA", (r, g, b, ImageChops.darker(a, mask)))
    d = ImageDraw.Draw(img)
    for fy in (164, 184, 204):
        fp = rot_pt((116, fy), cx, cy, rot)
        d.ellipse([fp[0] - 7, fp[1] - 7, fp[0] + 7, fp[1] + 7], outline=out_col, width=5)
    return downsample_64(img)


def make_kubikiribocho():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#12141a")

    # Handle (crimson wrapped)
    hilt = rot_pts(rounded_rect_pts(119, 160, 137, 228, 5), cx, cy, rot)
    draw_cel_shape(img, hilt, rgba("#8c2026"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(118, 160), (128, 160), (128, 228), (118, 228)], cx, cy, rot)],
                   hi_col=rgba("#be3038"))

    # Giant cleaver blade with top-right slant & bottom-left semicircular notch
    blade = rot_pts([
        (104, 20), (154, 48), (154, 164), (104, 164)
    ], cx, cy, rot)
    draw_cel_shape(
        img, blade, rgba("#96a4b8"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(102, 18), (132, 18), (132, 164), (102, 164)], cx, cy, rot)],
        hi_col=rgba("#dce6f2"),
        sh_polys=[rot_pts([(136, 18), (156, 18), (156, 164), (136, 164)], cx, cy, rot)],
        sh_col=rgba("#566274"),
    )

    # Cutout circular hole near top and half-circle spine notch
    mask = Image.new("L", (CANVAS, CANVAS), 255)
    md = ImageDraw.Draw(mask)
    hole = rot_pt((128, 66), cx, cy, rot)
    notch = rot_pt((154, 122), cx, cy, rot)
    md.ellipse([hole[0] - 13, hole[1] - 13, hole[0] + 13, hole[1] + 13], fill=0)
    md.ellipse([notch[0] - 15, notch[1] - 15, notch[0] + 15, notch[1] + 15], fill=0)
    r, g, b, a = img.split()
    img = Image.merge("RGBA", (r, g, b, ImageChops.darker(a, mask)))
    d = ImageDraw.Draw(img)
    d.ellipse([hole[0] - 14, hole[1] - 14, hole[0] + 14, hole[1] + 14], outline=out_col, width=7)
    # Crisp dark outline arc around semicircular spine notch (facing outward toward top-right)
    d.arc([notch[0] - 16, notch[1] - 16, notch[0] + 16, notch[1] + 16], start=130, end=320, fill=out_col, width=7)
    return downsample_64(img)


def make_kusanagi_sword():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#12151e")

    blade = rot_pts([(128, 14), (137, 36), (137, 158), (119, 158), (119, 36)], cx, cy, rot)
    draw_cel_shape(
        img, blade, rgba("#b8c6da"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(118, 14), (128, 14), (128, 158), (118, 158)], cx, cy, rot)],
        hi_col=rgba("#f4f8ff"),
        sh_polys=[rot_pts([(130, 14), (138, 14), (138, 158), (130, 158)], cx, cy, rot)],
        sh_col=rgba("#707e94"),
    )
    # Gold collar habaki + hilt
    collar = rot_pts(rounded_rect_pts(115, 154, 141, 166, 3), cx, cy, rot)
    draw_cel_shape(img, collar, rgba("#d8a838"), out_col, 7,
                   hi_polys=[rot_pts([(115, 154), (128, 154), (128, 166), (115, 166)], cx, cy, rot)],
                   hi_col=rgba("#f8d668"))
    hilt = rot_pts(rounded_rect_pts(119, 166, 137, 228, 5), cx, cy, rot)
    draw_cel_shape(img, hilt, rgba("#e4e8f0"), out_col, OUTLINE_W,
                   sh_polys=[rot_pts([(130, 166), (138, 166), (138, 228), (130, 228)], cx, cy, rot)],
                   sh_col=rgba("#aeb8c8"))
    return downsample_64(img)


def make_samehada():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 45.0
    out_col = rgba("#121622")

    # Purple demon-mouth pommel & grip
    hilt = rot_pts(rounded_rect_pts(118, 166, 138, 228, 6), cx, cy, rot)
    draw_cel_shape(img, hilt, rgba("#7a3c9c"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(118, 166), (128, 166), (128, 228), (118, 228)], cx, cy, rot)],
                   hi_col=rgba("#a25ac8"))

    # Serrated sharkskin body (top half blue scales, bottom half white bandages)
    left_pts = [(128, 16)]
    right_pts = []
    for y in range(36, 170, 22):
        w = 24 if y < 120 else 20
        left_pts.extend([(128 - w - 6, y), (128 - w + 4, y + 11)])
        right_pts.insert(0, (128 + w + 6, y))
        right_pts.insert(0, (128 + w - 4, y + 11))
    body_pts = rot_pts(left_pts + [(128, 174)] + right_pts, cx, cy, rot)

    def samehada_wrap(d):
        # White bandage wrap over lower half (y=98..172)
        band = rot_pts([(96, 98), (160, 98), (156, 172), (100, 172)], cx, cy, rot)
        d.polygon(band, fill=rgba("#eae4d6"))
        for wy in range(106, 168, 16):
            stroke_smooth(d, rot_pts([(96, wy), (160, wy + 8)], cx, cy, rot), 5, rgba("#9a9284"))

    draw_cel_shape(
        img, body_pts, rgba("#4c6ea0"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(96, 16), (128, 16), (128, 100), (96, 100)], cx, cy, rot)],
        hi_col=rgba("#6e94ca"),
        sh_polys=[rot_pts([(132, 16), (162, 16), (162, 176), (132, 176)], cx, cy, rot)],
        sh_col=rgba("#2b4266"),
        extra_fn=samehada_wrap,
    )
    return downsample_64(img)


def make_gunbai_uchiwa():
    img = new_canvas()
    cx, cy = 128, 128
    rot = 36.0
    out_col = rgba("#242220")

    # Cream cylindrical handle with recessed bottom slot
    handle = rot_pts(rounded_rect_pts(121, 154, 135, 236, 5), cx, cy, rot)
    draw_cel_shape(img, handle, rgba("#e5e0cc"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(121, 154), (127, 154), (127, 236), (121, 236)], cx, cy, rot)],
                   hi_col=rgba("#f2eee0"),
                   sh_polys=[rot_pts([(130, 154), (135, 154), (135, 236), (130, 236)], cx, cy, rot)],
                   sh_col=rgba("#c9c2ab"))
    # Recessed dark oval slot near bottom of handle
    slot = rot_pts(rounded_rect_pts(125, 206, 131, 230, 3), cx, cy, rot)
    d = ImageDraw.Draw(img)
    d.polygon(slot, fill=rgba("#242220"))

    # Gourd-shaped war fan body (figure-8 silhouette, larger upper lobe)
    fan_local = (
        cubic_bezier((128, 18), (186, 18), (188, 72), (160, 96))
        + cubic_bezier((160, 96), (184, 120), (176, 166), (128, 166))
        + cubic_bezier((128, 166), (80, 166), (72, 120), (96, 96))
        + cubic_bezier((96, 96), (68, 72), (70, 18), (128, 18))
    )
    fan_pts = rot_pts(fan_local, cx, cy, rot)
    draw_cel_shape(img, fan_pts, rgba("#4c4944"), out_col, OUTLINE_W,
                   hi_polys=[rot_pts([(64, 16), (128, 16), (128, 168), (64, 168)], cx, cy, rot)],
                   hi_col=rgba("#5e5a54"))

    # Inner warm cream face
    inner_local = [((p[0] - 128) * 0.78 + 128, (p[1] - 92) * 0.78 + 92) for p in fan_local]
    inner_pts = rot_pts(inner_local, cx, cy, rot)
    draw_cel_shape(img, inner_pts, rgba("#e5e0cc"), out_col, 4,
                   sh_polys=[rot_pts([(136, 22), (184, 22), (184, 162), (136, 162)], cx, cy, rot)],
                   sh_col=rgba("#d4ceb8"))

    # Full-length central cream spine rib
    spine = rot_pts([(124, 20), (132, 20), (132, 164), (124, 164)], cx, cy, rot)
    draw_cel_shape(img, spine, rgba("#ded8c2"), out_col, 3)

    # Six crisp crimson tomoe (3 left, 3 right in upper lobe)
    d = ImageDraw.Draw(img)
    tomoe_coords = [
        (100, 46), (112, 62), (96, 76),
        (156, 46), (144, 62), (160, 76),
    ]
    for tx, ty in tomoe_coords:
        tp = rot_pt((tx, ty), cx, cy, rot)
        d.ellipse([tp[0] - 6, tp[1] - 6, tp[0] + 6, tp[1] + 6], fill=rgba("#c93a2b"), outline=out_col, width=2)
    return downsample_64(img)


def make_paperbomb():
    img = new_canvas()
    cx, cy = 128, 128
    rot = -8.0
    out_col = rgba("#261a14")
    pts = rot_pts(rounded_rect_pts(58, 26, 198, 230, 10), cx, cy, rot)
    draw_cel_shape(
        img, pts, rgba("#f2e4c4"), out_col, OUTLINE_W,
        hi_polys=[rot_pts([(56, 24), (104, 24), (104, 232), (56, 232)], cx, cy, rot)],
        hi_col=rgba("#faf2dc"),
        sh_polys=[rot_pts([(156, 24), (200, 24), (200, 232), (156, 232)], cx, cy, rot)],
        sh_col=rgba("#cbb892"),
    )
    d = ImageDraw.Draw(img)
    red = rgba("#c41e24")
    # Crisp crimson outer border frame
    frame = rot_pts(rounded_rect_pts(76, 44, 180, 212, 4), cx, cy, rot)
    stroke_smooth(d, frame, 7, red, closed=True)
    # Stylized geometric '爆' explosive seal motif
    stroke_smooth(d, rot_pts([(96, 80), (160, 80)], cx, cy, rot), 7, red)
    stroke_smooth(d, rot_pts([(104, 62), (104, 108)], cx, cy, rot), 6, red)
    stroke_smooth(d, rot_pts([(152, 62), (152, 108)], cx, cy, rot), 6, red)
    stroke_smooth(d, rot_pts([(92, 124), (164, 124)], cx, cy, rot), 7, red)
    stroke_smooth(d, rot_pts([(128, 58), (128, 196)], cx, cy, rot), 7, red)
    stroke_smooth(d, rot_pts([(96, 152), (160, 152)], cx, cy, rot), 6, red)
    stroke_smooth(d, rot_pts([(94, 192), (128, 156), (162, 192)], cx, cy, rot), 7, red)
    return downsample_64(img)


def make_smoke_bomb():
    img = new_canvas()
    out_col = rgba("#161520")
    d = ImageDraw.Draw(img)
    # Curved white fuse + tiny puff
    fuse = quad_bezier((128, 72), (132, 40), (154, 30))
    stroke_smooth(d, fuse, 14, out_col)
    stroke_smooth(d, fuse, 7, rgba("#e4e6ee"))
    d.ellipse([148, 18, 174, 44], fill=rgba("#d8dce6"), outline=out_col, width=6)

    # Metallic neck collar
    collar = rounded_rect_pts(100, 66, 156, 88, 6)
    draw_cel_shape(img, collar, rgba("#7a8090"), out_col, OUTLINE_W,
                   hi_polys=[[(100, 66), (126, 66), (126, 88), (100, 88)]], hi_col=rgba("#a6aebf"))

    # Glossy purple spherical body
    draw_cel_ellipse(
        img, [50, 82, 206, 238], rgba("#52446c"), out_col, OUTLINE_W,
        hi_col=rgba("#8a7aae"), sh_col=rgba("#322744"),
    )
    # Subtle crisp crescent highlight dot
    d.ellipse([78, 106, 100, 122], fill=rgba("#beb2e0"))
    return downsample_64(img)


def make_flash_bomb():
    img = new_canvas()
    out_col = rgba("#1c1812")
    d = ImageDraw.Draw(img)
    # Golden fuse pin
    fuse = quad_bezier((128, 70), (128, 42), (148, 30))
    stroke_smooth(d, fuse, 14, out_col)
    stroke_smooth(d, fuse, 7, rgba("#f4c838"))

    collar = rounded_rect_pts(102, 64, 154, 86, 6)
    draw_cel_shape(img, collar, rgba("#8a94a4"), out_col, OUTLINE_W,
                   hi_polys=[[(102, 64), (128, 64), (128, 86), (102, 86)]], hi_col=rgba("#b8c4d4"))

    draw_cel_ellipse(
        img, [50, 80, 206, 236], rgba("#8892a4"), out_col, OUTLINE_W,
        hi_col=rgba("#b4c0d2"), sh_col=rgba("#525c6c"),
    )
    # Luminous glowing amber-gold core lens
    draw_cel_ellipse(
        img, [84, 114, 172, 202], rgba("#f5c838"), out_col, 7,
        hi_col=rgba("#fff8cc"), sh_col=rgba("#d49618"),
    )
    d.ellipse([104, 132, 128, 152], fill=rgba("#ffffff"))
    return downsample_64(img)


def make_ichiraku_ramen():
    img = new_canvas()
    out_col = rgba("#201412")
    d = ImageDraw.Draw(img)

    # Chopsticks resting cleanly across top-right
    for dy in (-14, 0):
        stick = [(74, 52 + dy), (218, 36 + dy * 0.4)]
        stroke_smooth(d, stick, 13, out_col)
        stroke_smooth(d, stick, 6, rgba("#c89858"))

    # Noodle dome (golden broth + noodles)
    draw_cel_ellipse(img, [34, 72, 222, 162], rgba("#f2c846"), out_col, OUTLINE_W,
                     hi_col=rgba("#fae07c"), sh_col=rgba("#d4a028"))
    # Clean wavy noodle lines
    for ny in (96, 112):
        w = quad_bezier((58, ny), (92, ny - 10), (128, ny)) + quad_bezier((128, ny), (164, ny + 10), (198, ny))
        stroke_smooth(d, w, 4.5, rgba("#c69022"))

    # Nori seaweed sheet (back-left)
    nori = [(52, 64), (88, 56), (94, 108), (58, 114)]
    draw_cel_shape(img, nori, rgba("#283e26"), out_col, 6,
                   hi_polys=[[(52, 64), (72, 58), (74, 112), (56, 114)]], hi_col=rgba("#3b5a38"))

    # Chashu braised pork slice (right)
    draw_cel_ellipse(img, [142, 74, 202, 124], rgba("#9e5432"), out_col, 6,
                     hi_col=rgba("#c4724a"), sh_col=rgba("#6e361c"))

    # Iconic Narutomaki fishcake with pink spiral (center)
    draw_cel_ellipse(img, [92, 74, 148, 128], rgba("#faf6ee"), out_col, 6,
                     sh_col=rgba("#dcd4c4"))
    swirl = []
    for i in range(36):
        t = i / 35.0
        a = math.radians(t * 520)
        r = 16 * (1 - 0.78 * t)
        swirl.append((120 + r * math.cos(a), 101 + r * math.sin(a)))
    stroke_smooth(d, swirl, 5.5, rgba("#ee6a84"))

    # Lacquer red & dark-charcoal ramen bowl
    bowl = (
        [(24, 114), (232, 114)]
        + cubic_bezier((232, 114), (230, 178), (190, 212), (170, 218))
        + [(170, 232), (86, 232), (86, 218)]
        + cubic_bezier((86, 218), (66, 212), (26, 178), (24, 114))
    )
    draw_cel_shape(
        img, bowl, rgba("#2b262a"), out_col, OUTLINE_W,
        hi_polys=[[(22, 114), (234, 114), (234, 140), (22, 140)]], hi_col=rgba("#cc2628"),
        sh_polys=[[(152, 114), (234, 114), (234, 234), (152, 234)]], sh_col=rgba("#1c181b"),
    )
    # Red rim highlight stripe
    stroke_smooth(d, [(32, 124), (224, 124)], 8, rgba("#e43c3e"))
    return downsample_64(img)


def make_medical_pouch():
    img = new_canvas()
    out_col = rgba("#141e16")

    # Main olive-green pouch body
    body = rounded_rect_pts(36, 62, 220, 214, 24)
    draw_cel_shape(
        img, body, rgba("#3c5c34"), out_col, OUTLINE_W,
        sh_polys=[[(34, 176), (222, 176), (222, 218), (34, 218)]], sh_col=rgba("#273e22"),
    )
    # Top rounded flap
    flap = rounded_rect_pts(36, 46, 220, 116, 22)
    draw_cel_shape(
        img, flap, rgba("#4e7644"), out_col, OUTLINE_W,
        hi_polys=[[(36, 46), (220, 46), (220, 74), (36, 74)]], hi_col=rgba("#649258"),
    )
    # Crisp white badge with bold red cross
    badge = rounded_rect_pts(86, 118, 170, 198, 14)
    draw_cel_shape(img, badge, rgba("#f4f2ec"), out_col, 6,
                   sh_polys=[[(140, 118), (170, 118), (170, 198), (140, 198)]], sh_col=rgba("#dcd8ce"))
    d = ImageDraw.Draw(img)
    red = rgba("#d42428")
    d.rectangle([118, 132, 138, 184], fill=red)
    d.rectangle([102, 148, 154, 168], fill=red)
    return downsample_64(img)


def make_military_rations_pill():
    img = new_canvas()
    out_col = rgba("#161d12")
    d = ImageDraw.Draw(img)
    for (px0, py0, px1, py1) in [(106, 36, 218, 148), (38, 110, 150, 222)]:
        draw_cel_ellipse(img, [px0, py0, px1, py1], rgba("#547832"), out_col, OUTLINE_W,
                         hi_col=rgba("#90b858"), sh_col=rgba("#324a1c"))
        d.ellipse([px0 + 24, py0 + 20, px0 + 44, py0 + 36], fill=rgba("#c6e88a"))
    return downsample_64(img)


def make_ingot(c_hi, c_mid, c_sh, c_out):
    img = new_canvas()
    # Clean isometric Minecraft-style ingot centered nicely
    top = [(98, 58), (218, 86), (158, 148), (38, 118)]
    left = [(38, 118), (158, 148), (158, 198), (38, 166)]
    right = [(158, 148), (218, 86), (218, 138), (158, 198)]
    all_pts = [(98, 58), (218, 86), (218, 138), (158, 198), (38, 166), (38, 118)]

    def ingot_faces(d):
        d.polygon(top, fill=c_hi)
        d.polygon(left, fill=c_mid)
        d.polygon(right, fill=c_sh)
        # Specular shine stripe across top face
        d.polygon([(74, 86), (112, 64), (144, 72), (106, 94)], fill=rgba("#dcfcff"))
        # Crisp ridge lines
        stroke_smooth(d, [(38, 118), (158, 148), (218, 86)], 5, c_out)
        stroke_smooth(d, [(158, 148), (158, 198)], 5, c_out)

    draw_cel_shape(img, all_pts, c_mid, c_out, OUTLINE_W, extra_fn=ingot_faces)
    return downsample_64(img)


def make_raw_chakra_metal():
    img = new_canvas()
    out_col = rgba("#141e28")
    # Dark stone base chunk
    rock = [(46, 138), (74, 82), (142, 68), (204, 102), (214, 164), (152, 206), (72, 194)]
    draw_cel_shape(img, rock, rgba("#5a6270"), out_col, OUTLINE_W,
                   hi_polys=[[(46, 80), (138, 68), (138, 140), (46, 140)]], hi_col=rgba("#788294"),
                   sh_polys=[[(138, 120), (218, 120), (218, 210), (138, 210)]], sh_col=rgba("#383e48"))
    # Sharp cyan chakra crystals jutting cleanly out
    crystals = [
        [(108, 42), (136, 56), (134, 116), (92, 116), (92, 68)],
        [(154, 62), (192, 74), (194, 132), (152, 142), (142, 98)],
        [(62, 112), (96, 120), (98, 168), (58, 166)],
    ]
    for cr in crystals:
        draw_cel_shape(img, cr, rgba("#4ad4ec"), out_col, 7,
                       hi_polys=[[(cr[0][0] - 4, cr[0][1]), (cr[0][0] + 10, cr[0][1]),
                                  (cr[0][0] + 10, cr[2][1]), (cr[0][0] - 4, cr[2][1])]],
                       hi_col=rgba("#b2f6ff"))
    return downsample_64(img)


# ---------------------------------------------------------------------------
# 3. ARMOR, MASKS, HATS, VESTS (26 icons)
# ---------------------------------------------------------------------------
def make_cloak(c_out, c_hi, c_mid, c_sh, pattern=None):
    img = new_canvas()
    # Sleek symmetrical shinobi cloak with high upturned collar & wide sleeves
    cloak_pts = [
        (86, 26), (108, 34), (128, 44), (148, 34), (170, 26),
        (224, 82), (212, 128), (180, 114),
        (194, 224), (62, 224),
        (76, 114), (44, 128), (32, 82),
    ]
    draw_cel_shape(
        img, cloak_pts, c_mid, c_out, OUTLINE_W,
        hi_polys=[[(30, 24), (128, 24), (128, 120), (30, 120)]], hi_col=c_hi,
        sh_polys=[[(136, 24), (228, 24), (228, 228), (136, 228)]], sh_col=c_sh,
    )
    d = ImageDraw.Draw(img)
    # Center cloak zipper / seam
    stroke_smooth(d, [(128, 72), (128, 220)], 6, c_out)

    if pattern == "akatsuki":
        # Crimson inner high collar
        collar = [(92, 34), (128, 66), (164, 34), (154, 72), (128, 86), (102, 72)]
        d.polygon(collar, fill=rgba("#cc1e24"))
        stroke_smooth(d, collar, 5, c_out, closed=True)
        # Iconic crisp Akatsuki clouds (red with white border) tucked cleanly inside cloak
        for cx, cy, sc in [(98, 122, 0.85), (156, 154, 0.85), (104, 188, 0.85)]:
            for rad_pad, col in [(4, rgba("#f4f4f6")), (0, rgba("#d81c24"))]:
                d.ellipse([cx - 18 * sc - rad_pad, cy - 8 * sc - rad_pad,
                           cx + 18 * sc + rad_pad, cy + 10 * sc + rad_pad], fill=col)
                d.ellipse([cx - 10 * sc - rad_pad, cy - 16 * sc - rad_pad,
                           cx + 10 * sc + rad_pad, cy + 4 * sc + rad_pad], fill=col)

    elif pattern == "sage":
        # White & gold collar clasp ties
        stroke_smooth(d, [(96, 40), (128, 76), (160, 40)], 10, rgba("#f2ead8"))
        stroke_smooth(d, [(128, 76), (116, 108)], 7, rgba("#f2ead8"))
        stroke_smooth(d, [(128, 76), (140, 108)], 7, rgba("#f2ead8"))
        # Iconic black flame hem along bottom edge
        flames = [(64, 222)]
        for fx in range(74, 192, 20):
            flames.extend([(fx, 184), (fx + 10, 212)])
        flames.append((192, 222))
        d.polygon(flames, fill=rgba("#16151c"))
        stroke_smooth(d, [(64, 222), (192, 222)], 6, c_out)

    return downsample_64(img)


def make_vest(c_out, c_hi, c_mid, c_sh, c_under, emblem_col=None, diagonal_strap=None,
              pocket_col=None):
    img = new_canvas()
    # Dark undershirt V-neck behind vest
    under = [(82, 34), (174, 34), (174, 118), (82, 118)]
    draw_cel_shape(img, under, c_under, c_out, OUTLINE_W)

    # Classic shinobi flak vest silhouette
    vest_pts = [
        (56, 32), (104, 32), (128, 76), (152, 32), (200, 32),
        (220, 88), (192, 106), (188, 220), (68, 220), (64, 106), (36, 88),
    ]
    def vest_details(d):
        if diagonal_strap:
            d.polygon([(148, 32), (174, 32), (96, 220), (72, 220)], fill=diagonal_strap)
        # Center zipper seam
        stroke_smooth(d, [(128, 76), (128, 220)], 5, c_out)
        # Clean twin lower utility pouches
        pcol = pocket_col if pocket_col else c_sh
        for px0, px1 in [(80, 114), (142, 176)]:
            p_rect = rounded_rect_pts(px0, 134, px1, 176, 6)
            d.polygon(p_rect, fill=pcol)
            stroke_smooth(d, p_rect, 4.5, c_out, closed=True)
            stroke_smooth(d, [(px0 + 2, 148), (px1 - 2, 148)], 4, c_out)
        if emblem_col:
            # Crisp circular village/clan shoulder swirl on left chest/arm
            d.ellipse([162, 54, 186, 78], fill=emblem_col, outline=c_out, width=4)

    draw_cel_shape(
        img, vest_pts, c_mid, c_out, OUTLINE_W,
        hi_polys=[[(34, 30), (126, 30), (126, 98), (34, 98)]], hi_col=c_hi,
        sh_polys=[[(132, 30), (224, 30), (224, 224), (132, 224)]], sh_col=c_sh,
        extra_fn=vest_details,
    )
    return downsample_64(img)


def make_leggings(c_out, c_hi, c_mid, c_sh, accent_type=None, accent_col=None):
    img = new_canvas()
    pts = [
        (56, 34), (200, 34), (206, 222), (146, 222),
        (134, 114), (122, 114), (110, 222), (50, 222),
    ]
    def leg_details(d):
        stroke_smooth(d, [(56, 56), (200, 56)], 6, c_out)
        if accent_type == "holster" and accent_col:
            # Thigh kunai bandage wrap
            d.polygon([(52, 112), (118, 112), (115, 144), (50, 144)], fill=accent_col)
            stroke_smooth(d, [(50, 112), (118, 112)], 5, c_out)
            stroke_smooth(d, [(50, 144), (115, 144)], 5, c_out)
        elif accent_type == "straps" and accent_col:
            for sx in (52, 148):
                d.polygon([(sx, 118), (sx + 56, 118), (sx + 56, 136), (sx, 136)], fill=accent_col)
        elif accent_type == "tassets" and accent_col:
            for tx0, tx1 in [(52, 114), (142, 204)]:
                d.polygon([(tx0, 58), (tx1, 58), (tx1, 108), (tx0, 108)], fill=accent_col)
                stroke_smooth(d, [(tx0, 82), (tx1, 82)], 5, c_out)

    draw_cel_shape(
        img, pts, c_mid, c_out, OUTLINE_W,
        hi_polys=[[(50, 32), (128, 32), (128, 92), (50, 92)]], hi_col=c_hi,
        sh_polys=[[(132, 32), (210, 32), (210, 226), (132, 226)]], sh_col=c_sh,
        extra_fn=leg_details,
    )
    return downsample_64(img)


def make_boots(c_out, c_hi, c_mid, c_sh, strap_col=None):
    img = new_canvas()
    # Paired left & right shinobi boots
    left_boot = [(56, 90), (104, 90), (104, 210), (26, 210), (26, 174), (56, 160)]
    right_boot = [(152, 90), (200, 90), (200, 160), (230, 174), (230, 210), (152, 210)]

    def boot_details(d):
        if strap_col:
            d.polygon([(26, 186), (104, 186), (104, 210), (26, 210)], fill=strap_col)
            d.polygon([(152, 186), (230, 186), (230, 210), (152, 210)], fill=strap_col)
            d.polygon([(56, 126), (104, 126), (104, 142), (56, 142)], fill=strap_col)
            d.polygon([(152, 126), (200, 126), (200, 142), (152, 142)], fill=strap_col)

    draw_cel_shape(img, left_boot, c_mid, c_out, OUTLINE_W,
                   hi_polys=[[(54, 88), (84, 88), (84, 210), (24, 210)]], hi_col=c_hi,
                   sh_polys=[[(24, 192), (106, 192), (106, 212), (24, 212)]], sh_col=c_sh,
                   extra_fn=boot_details)
    draw_cel_shape(img, right_boot, c_mid, c_out, OUTLINE_W,
                   hi_polys=[[(150, 88), (180, 88), (180, 210), (150, 210)]], hi_col=c_hi,
                   sh_polys=[[(150, 192), (232, 192), (232, 212), (150, 212)]], sh_col=c_sh,
                   extra_fn=boot_details)
    return downsample_64(img)


def make_kage_hat(crown_hi, crown_mid, crown_sh, brim_hi, brim_mid, front_col, glyph="fire"):
    img = new_canvas()
    out_col = rgba("#1c181a")

    # Hanging white cloth veil behind brim
    veil = [(44, 126), (212, 126), (216, 214), (168, 214), (154, 178), (102, 178), (88, 214), (40, 214)]
    draw_cel_shape(img, veil, rgba("#f0f0f4"), out_col, OUTLINE_W,
                   sh_polys=[[(136, 126), (218, 126), (218, 218), (136, 218)]], sh_col=rgba("#d2d4de"))

    # Wide conical kasa brim
    brim = [(18, 126), (82, 86), (174, 86), (238, 126), (222, 144), (34, 144)]
    draw_cel_shape(img, brim, brim_mid, out_col, OUTLINE_W,
                   hi_polys=[[(18, 86), (174, 86), (174, 114), (18, 114)]], hi_col=brim_hi)

    # Colored Kage crown cone
    crown = [(128, 28), (190, 96), (66, 96)]
    draw_cel_shape(img, crown, crown_mid, out_col, OUTLINE_W,
                   hi_polys=[[(64, 28), (128, 28), (128, 98), (64, 98)]], hi_col=crown_hi,
                   sh_polys=[[(136, 28), (192, 28), (192, 98), (136, 98)]], sh_col=crown_sh)

    # Front diamond crest badge
    badge = [(128, 92), (160, 122), (128, 152), (96, 122)]
    draw_cel_shape(img, badge, front_col, out_col, 7)
    # Distinct geometric kanji-inspired emblem per Kage
    d = ImageDraw.Draw(img)
    ink = rgba("#f8f4e8")
    if glyph == "fire":
        # 火-inspired flame strokes
        stroke_smooth(d, [(128, 106), (122, 128), (114, 136)], 4.5, ink)
        stroke_smooth(d, [(128, 122), (140, 136)], 4.5, ink)
        d.ellipse([114, 114, 120, 120], fill=ink)
        d.ellipse([136, 114, 142, 120], fill=ink)
    elif glyph == "wind":
        # 風-inspired arch + inner cross
        stroke_smooth(d, [(116, 134), (116, 110), (140, 110), (142, 134)], 4, ink)
        stroke_smooth(d, [(122, 122), (134, 122)], 4, ink)
        stroke_smooth(d, [(128, 114), (128, 134)], 4, ink)
    elif glyph == "water":
        # 水-inspired center line + side branches
        stroke_smooth(d, [(128, 106), (128, 138)], 4.5, ink)
        stroke_smooth(d, [(114, 120), (122, 120), (114, 132)], 4, ink)
        stroke_smooth(d, [(140, 116), (132, 124), (142, 134)], 4, ink)
    elif glyph == "lightning":
        # 雷-inspired top bar + grid
        stroke_smooth(d, [(114, 112), (142, 112)], 4, ink)
        stroke_smooth(d, [(118, 120), (138, 120), (138, 134), (118, 134)], 4, ink, closed=True)
        stroke_smooth(d, [(128, 112), (128, 134)], 4, ink)
    else:
        # 土-inspired earth cross + wide base
        stroke_smooth(d, [(118, 118), (138, 118)], 4.5, ink)
        stroke_smooth(d, [(128, 107), (128, 134)], 4.5, ink)
        stroke_smooth(d, [(112, 134), (144, 134)], 4.5, ink)
    return downsample_64(img)


def make_anbu_mask(mark_col, mist_style=False):
    img = new_canvas()
    out_col = rgba("#1a1c24")
    white = rgba("#f4f4f6")
    sh = rgba("#cfd3dc")

    if mist_style:
        mask_pts = (
            cubic_bezier((128, 30), (188, 30), (208, 78), (198, 136))
            + cubic_bezier((198, 136), (190, 190), (160, 224), (128, 226))
            + cubic_bezier((128, 226), (96, 224), (66, 190), (58, 136))
            + cubic_bezier((58, 136), (48, 78), (68, 30), (128, 30))
        )
    else:
        # Cat/Fox ANBU mask with crisp pointed ears
        mask_pts = (
            [(54, 28), (94, 58), (128, 52), (162, 58), (202, 28), (206, 98)]
            + cubic_bezier((206, 98), (200, 174), (166, 222), (128, 226))
            + cubic_bezier((128, 226), (90, 222), (56, 174), (50, 98))
        )

    def mask_details(d):
        # Painted clan/animal markings
        if mist_style:
            # Forehead Mist crest + cheek crimson streaks
            d.polygon([(108, 58), (148, 58), (142, 86), (114, 86)], fill=mark_col)
            stroke_smooth(d, [(114, 68), (142, 68)], 4, rgba("#1e222a"))
            for sx in (-1, 1):
                d.polygon([(128 + sx * 42, 134), (128 + sx * 58, 142),
                           (128 + sx * 46, 176), (128 + sx * 30, 168)], fill=mark_col)
        else:
            # Classic ANBU curved cheek stripes + nose/mouth mark
            for sx in (-1, 1):
                stripe = quad_bezier((128 + sx * 30, 88), (128 + sx * 48, 92), (128 + sx * 54, 114))
                stroke_smooth(d, stripe, 8, mark_col)
                cheek = quad_bezier((128 + sx * 32, 136), (128 + sx * 46, 152), (128 + sx * 34, 174))
                stroke_smooth(d, cheek, 9, mark_col)
            # Nose/mouth triangle
            d.polygon([(120, 164), (136, 164), (128, 178)], fill=mark_col)

        # Almond dark eye slits
        for sx in (-1, 1):
            ex = 128 + sx * 34
            eye = [(ex - 16, 114), (ex, 105), (ex + 16, 114), (ex, 123)]
            d.polygon(eye, fill=out_col)

    draw_cel_shape(
        img, mask_pts, white, out_col, OUTLINE_W,
        sh_polys=[[(146, 26), (210, 26), (210, 228), (146, 228)]], sh_col=sh,
        extra_fn=mask_details,
    )
    return downsample_64(img)


# ---------------------------------------------------------------------------
# 4. BLOCKS (13 icons)
# ---------------------------------------------------------------------------
def make_iso_block(top_hi, top_mid, left_mid, left_sh, right_mid, right_sh, out_col,
                   details_fn=None, height_ratio=1.0):
    img = new_canvas()
    cx = 128
    # Classic centered isometric projection (height_ratio=1.0 for full block, 0.5 for slab)
    y_top = 24 if height_ratio == 1.0 else 72
    dx = 92
    dy_iso = 46
    h = int(108 * height_ratio)

    p_top = (cx, y_top)
    p_left = (cx - dx, y_top + dy_iso)
    p_right = (cx + dx, y_top + dy_iso)
    p_mid = (cx, y_top + 2 * dy_iso)
    p_bot_l = (cx - dx, y_top + dy_iso + h)
    p_bot_r = (cx + dx, y_top + dy_iso + h)
    p_bot = (cx, y_top + 2 * dy_iso + h)

    outer = [p_top, p_right, p_bot_r, p_bot, p_bot_l, p_left]

    def block_faces(d):
        d.polygon([p_top, p_right, p_mid, p_left], fill=top_mid)
        d.polygon([p_top, (cx + dx * 0.45, y_top + dy_iso * 0.45), (cx - dx * 0.1, y_top + dy_iso * 1.1), p_left], fill=top_hi)
        d.polygon([p_left, p_mid, p_bot, p_bot_l], fill=left_mid)
        d.polygon([p_left, (cx, y_top + 2 * dy_iso + h * 0.65), p_bot, p_bot_l], fill=left_sh)
        d.polygon([p_mid, p_right, p_bot_r, p_bot], fill=right_mid)
        d.polygon([(cx, y_top + 2 * dy_iso + h * 0.5), p_bot_r, p_bot], fill=right_sh)
        if details_fn:
            details_fn(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r)
        # Subtle crisp inner ridge lines
        stroke_smooth(d, [p_left, p_mid, p_right], 4, rgba("#1a1e24", 110))
        stroke_smooth(d, [p_mid, p_bot], 4, rgba("#1a1e24", 120))

    draw_cel_shape(img, outer, top_mid, out_col, OUTLINE_W, extra_fn=block_faces)
    return downsample_64(img)


def make_bonsai_tree():
    img = new_canvas()
    out_col = rgba("#182214")
    # Ceramic bonsai pot
    pot = [(66, 178), (190, 178), (178, 222), (78, 222)]
    draw_cel_shape(img, pot, rgba("#3c6082"), out_col, OUTLINE_W,
                   hi_polys=[[(64, 178), (192, 178), (192, 192), (64, 192)]], hi_col=rgba("#5280aa"),
                   sh_polys=[[(140, 178), (192, 178), (192, 224), (140, 224)]], sh_col=rgba("#243a4e"))

    # Twisted trunk
    trunk = [(114, 178), (104, 134), (124, 92), (142, 92), (128, 132), (144, 178)]
    branch = [(120, 136), (176, 118), (180, 132), (126, 150)]
    draw_cel_shape(img, branch, rgba("#6e4426"), out_col, 7)
    draw_cel_shape(img, trunk, rgba("#6e4426"), out_col, OUTLINE_W,
                   hi_polys=[[(102, 92), (124, 92), (124, 180), (102, 180)]], hi_col=rgba("#925e38"))

    # Lush cel-shaded foliage pads
    for bbox in ([140, 96, 224, 144], [34, 42, 176, 108]):
        draw_cel_ellipse(img, bbox, rgba("#348a2c"), out_col, OUTLINE_W,
                         hi_col=rgba("#5ac04a"), sh_col=rgba("#205c1c"))
    return downsample_64(img)


def make_makibishi():
    img = new_canvas()
    out_col = rgba("#141820")
    # Back-left and back-right spikes
    for sp in ([(128, 132), (42, 194), (94, 176)], [(128, 132), (214, 194), (162, 176)]):
        draw_cel_shape(img, sp, rgba("#5a6678"), out_col, OUTLINE_W,
                       hi_polys=[[sp[0], sp[1], (128, 162)]], hi_col=rgba("#98a8be"))
    # Tall center spike + front-bottom spike
    top_sp = [(128, 30), (160, 160), (96, 160)]
    draw_cel_shape(img, top_sp, rgba("#7e8ca0"), out_col, OUTLINE_W,
                   hi_polys=[[(94, 28), (128, 28), (128, 162), (94, 162)]], hi_col=rgba("#d4e2f2"),
                   sh_polys=[[(132, 28), (162, 28), (162, 162), (132, 162)]], sh_col=rgba("#465060"))
    # Cyan glint on sharp tip
    ImageDraw.Draw(img).polygon([(128, 38), (136, 68), (120, 68)], fill=rgba("#a6f0ff"))
    return downsample_64(img)


def make_mission_board():
    img = new_canvas()
    out_col = rgba("#24180e")
    # Two wooden legs
    for lx in (56, 180):
        draw_cel_shape(img, rounded_rect_pts(lx, 174, lx + 20, 228, 4), rgba("#744a26"), out_col, OUTLINE_W)
    # Main wooden frame
    board = rounded_rect_pts(28, 38, 228, 180, 10)
    def board_papers(d):
        d.polygon(rounded_rect_pts(44, 54, 212, 164, 4), fill=rgba("#5c3a1e"))
        for px0, py0, px1, py1, seal in [
            (54, 62, 102, 114, rgba("#c82428")),
            (114, 66, 160, 118, rgba("#3060a8")),
            (168, 60, 204, 106, rgba("#c82428")),
            (66, 122, 120, 156, rgba("#e0a424")),
            (132, 124, 192, 158, rgba("#c82428")),
        ]:
            d.polygon(rounded_rect_pts(px0, py0, px1, py1, 3), fill=rgba("#eee2c4"))
            d.ellipse([(px0 + px1) / 2 - 6, py0 + 6, (px0 + px1) / 2 + 6, py0 + 18], fill=seal)

    draw_cel_shape(img, board, rgba("#8a5c34"), out_col, OUTLINE_W,
                   hi_polys=[[(28, 38), (228, 38), (228, 54), (28, 54)]], hi_col=rgba("#a67244"),
                   extra_fn=board_papers)
    return downsample_64(img)


def make_shoji_panel():
    img = new_canvas()
    out_col = rgba("#22160c")
    frame = rounded_rect_pts(42, 26, 214, 230, 6)
    def lattice(d):
        # Washi paper inner
        d.rectangle([58, 42, 198, 180], fill=rgba("#efe6d2"))
        # Warm right-side paper shade
        d.rectangle([156, 42, 198, 180], fill=rgba("#ded2b8"))
        # Solid lower wood kick-panel
        d.rectangle([56, 180, 200, 214], fill=rgba("#523218"))
        # Crisp Kumiko lattice bars
        for x in (104, 152):
            d.rectangle([x - 4, 42, x + 4, 180], fill=rgba("#6e4626"))
        for y in (88, 134):
            d.rectangle([56, y - 4, 200, y + 4], fill=rgba("#6e4626"))

    draw_cel_shape(img, frame, rgba("#6e4626"), out_col, OUTLINE_W, extra_fn=lattice)
    return downsample_64(img)


def make_stone_lantern():
    img = new_canvas()
    out_col = rgba("#1a1c20")
    # Base plinth & post
    draw_cel_shape(img, rounded_rect_pts(64, 200, 192, 228, 6), rgba("#6c7078"), out_col, OUTLINE_W,
                   sh_polys=[[(146, 200), (192, 200), (192, 228), (146, 228)]], sh_col=rgba("#4a4e56"))
    draw_cel_shape(img, rounded_rect_pts(104, 146, 152, 202, 4), rgba("#7a7e86"), out_col, OUTLINE_W,
                   sh_polys=[[(134, 146), (154, 146), (154, 202), (134, 202)]], sh_col=rgba("#4e525a"))
    # Glowing amber firebox
    draw_cel_shape(img, rounded_rect_pts(86, 94, 170, 148, 4), rgba("#4c5058"), out_col, OUTLINE_W)
    ImageDraw.Draw(img).rectangle([104, 106, 152, 138], fill=rgba("#ffba38"), outline=out_col, width=5)
    ImageDraw.Draw(img).rectangle([112, 112, 136, 132], fill=rgba("#ffe888"))
    # Flared pagoda stone roof + jewel finial
    roof = [(128, 38), (212, 86), (196, 102), (60, 102), (44, 86)]
    draw_cel_shape(img, roof, rgba("#888c94"), out_col, OUTLINE_W,
                   hi_polys=[[(42, 38), (128, 38), (128, 86), (42, 86)]], hi_col=rgba("#aeb2ba"),
                   sh_polys=[[(140, 38), (214, 38), (214, 104), (140, 104)]], sh_col=rgba("#52565e"))
    draw_cel_ellipse(img, [112, 22, 144, 52], rgba("#787c84"), out_col, 7, hi_col=rgba("#aab0b8"))
    return downsample_64(img)


def make_tatami(is_slab=False):
    def tatami_trim(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r):
        # Dark green woven border cloth flush along back-right and front-left top edges
        v_tl = (p_left[0] - p_top[0], p_left[1] - p_top[1])
        v_tr = (p_right[0] - p_top[0], p_right[1] - p_top[1])
        f = 0.16
        d.polygon([
            p_top, p_right,
            (p_right[0] + v_tl[0] * f, p_right[1] + v_tl[1] * f),
            (p_top[0] + v_tl[0] * f, p_top[1] + v_tl[1] * f),
        ], fill=rgba("#284e2a"))
        d.polygon([
            p_left, p_mid,
            (p_mid[0] - v_tl[0] * f, p_mid[1] - v_tl[1] * f),
            (p_left[0] - v_tl[0] * f, p_left[1] - v_tl[1] * f),
        ], fill=rgba("#284e2a"))
        # Subtle parallel rush reed ribs
        for t in (0.34, 0.50, 0.66):
            a = (p_top[0] + v_tl[0] * t, p_top[1] + v_tl[1] * t)
            b = (p_right[0] + v_tl[0] * t, p_right[1] + v_tl[1] * t)
            stroke_smooth(d, [a, b], 3, rgba("#968e50"))

    return make_iso_block(
        rgba("#d2ca84"), rgba("#b4ac68"),
        rgba("#8e864c"), rgba("#686134"),
        rgba("#a29a58"), rgba("#78713e"),
        rgba("#222618"),
        details_fn=tatami_trim,
        height_ratio=0.45 if is_slab else 1.0,
    )


def make_training_dummy():
    img = new_canvas()
    out_col = rgba("#22160e")
    # Base & center post
    draw_cel_shape(img, rounded_rect_pts(64, 206, 192, 228, 6), rgba("#6e4422"), out_col, OUTLINE_W)
    draw_cel_shape(img, rounded_rect_pts(114, 150, 142, 210, 4), rgba("#7a4d28"), out_col, OUTLINE_W)
    # Crossbar arms
    draw_cel_shape(img, rounded_rect_pts(44, 102, 212, 126, 8), rgba("#885830"), out_col, OUTLINE_W)
    # Straw torso & head
    draw_cel_shape(img, rounded_rect_pts(96, 86, 160, 162, 10), rgba("#bfa470"), out_col, OUTLINE_W,
                   hi_polys=[[(96, 86), (124, 86), (124, 162), (96, 162)]], hi_col=rgba("#e0ca96"),
                   sh_polys=[[(138, 86), (160, 86), (160, 162), (138, 162)]], sh_col=rgba("#8c7246"))
    draw_cel_ellipse(img, [98, 28, 158, 88], rgba("#d6bc86"), out_col, OUTLINE_W,
                     hi_col=rgba("#ecd8a6"), sh_col=rgba("#9c8254"))
    # Crimson bullseye target
    d = ImageDraw.Draw(img)
    d.ellipse([112, 108, 144, 140], fill=rgba("#f4eee0"), outline=rgba("#b82428"), width=6)
    d.ellipse([122, 118, 134, 130], fill=rgba("#b82428"))
    return downsample_64(img)


def make_weapon_rack():
    img = new_canvas()
    out_col = rgba("#20140c")
    # Base & vertical posts
    draw_cel_shape(img, rounded_rect_pts(42, 200, 214, 224, 6), rgba("#6e4624"), out_col, OUTLINE_W)
    for lx in (62, 174):
        draw_cel_shape(img, rounded_rect_pts(lx, 50, lx + 20, 204, 6), rgba("#8a5c32"), out_col, OUTLINE_W)
    # Two horizontal swords resting cleanly across brackets
    for y, blade_col, aura in [(84, rgba("#dce6f4"), False), (146, rgba("#66e4fc"), True)]:
        if aura:
            stroke_smooth(ImageDraw.Draw(img), [(28, y), (228, y)], 18, rgba("#1e6e88"))
        draw_cel_shape(img, [(26, y - 9), (222, y - 9), (234, y), (222, y + 9), (26, y + 9)],
                       blade_col, out_col, 7,
                       hi_polys=[[(26, y - 9), (234, y - 9), (234, y), (26, y)]],
                       hi_col=rgba("#ffffff") if not aura else rgba("#c8fbff"))
        draw_cel_shape(img, rounded_rect_pts(58, y - 16, 68, y + 16, 3), rgba("#d4a438"), out_col, 5)
    return downsample_64(img)


def make_wire_trap():
    img = new_canvas()
    out_col = rgba("#18161a")
    d = ImageDraw.Draw(img)
    # Taut steel tripwire + center tension ring
    stroke_smooth(d, [(48, 116), (208, 116)], 12, out_col)
    stroke_smooth(d, [(48, 116), (208, 116)], 5, rgba("#cad6e6"))
    d.ellipse([114, 102, 142, 130], fill=rgba("#78869a"), outline=out_col, width=7)
    d.ellipse([122, 110, 134, 122], fill=out_col)
    # Twin wooden stakes
    for sx in (36, 196):
        stake = [(sx, 80), (sx + 24, 80), (sx + 24, 186), (sx + 12, 202), (sx, 186)]
        draw_cel_shape(img, stake, rgba("#8a5c34"), out_col, OUTLINE_W,
                       sh_polys=[[(sx + 14, 80), (sx + 26, 80), (sx + 26, 204), (sx + 14, 204)]],
                       sh_col=rgba("#5c3a1e"))
    return downsample_64(img)


# ---------------------------------------------------------------------------
# 5. SCROLLS (14 icons)
# ---------------------------------------------------------------------------
def make_scroll(band_hi, band_mid, band_sh, emblem_fn=None, dark_parchment=False):
    img = new_canvas()
    if dark_parchment:
        out_col = rgba("#201410")
        w_hi, w_sh = rgba("#8e562c"), rgba("#522e14")
        p_hi, p_mid, p_sh = rgba("#e4cfa2"), rgba("#cfb480"), rgba("#a48858")
        seal_bg = rgba("#18141c")
    else:
        out_col = rgba("#281b12")
        w_hi, w_sh = rgba("#9e6638"), rgba("#60381a")
        p_hi, p_mid, p_sh = rgba("#faf0d6"), rgba("#ead8b2"), rgba("#c4ad82")
        seal_bg = rgba("#1e222e")

    # Top & bottom wooden roller bars + end caps
    for ry, is_top in [(42, True), (214, False)]:
        bar = rounded_rect_pts(30, ry - 14, 226, ry + 14, 10)
        draw_cel_shape(img, bar, w_hi, out_col, OUTLINE_W,
                       sh_polys=[[(30, ry + 2), (226, ry + 2), (226, ry + 14), (30, ry + 14)]], sh_col=w_sh)
        # Gold end-pins
        d = ImageDraw.Draw(img)
        for ex in (40, 216):
            d.ellipse([ex - 6, ry - 6, ex + 6, ry + 6], fill=rgba("#e2b440"), outline=out_col, width=4)

    # Smooth rolled parchment body
    parch = rounded_rect_pts(56, 48, 200, 208, 8)
    draw_cel_shape(
        img, parch, p_mid, out_col, OUTLINE_W,
        hi_polys=[[(56, 48), (94, 48), (94, 208), (56, 208)]], hi_col=p_hi,
        sh_polys=[[(164, 48), (200, 48), (200, 208), (164, 208)]], sh_col=p_sh,
    )

    # Color-coded silk band wrapped horizontally around center
    band = rounded_rect_pts(52, 86, 204, 170, 6)
    draw_cel_shape(
        img, band, band_mid, out_col, 7,
        hi_polys=[[(52, 86), (204, 86), (204, 108), (52, 108)]], hi_col=band_hi,
        sh_polys=[[(52, 148), (204, 148), (204, 170), (52, 170)]], sh_col=band_sh,
    )

    # Crisp dark circular seal medallion centered on band
    draw_cel_ellipse(img, [88, 88, 168, 168], seal_bg, out_col, 7,
                     hi_col=None, sh_col=None)
    ImageDraw.Draw(img).ellipse([94, 94, 162, 162], outline=band_hi, width=3)

    if emblem_fn:
        emblem_fn(img)

    return downsample_64(img)


def emblem_blank(img):
    d = ImageDraw.Draw(img)
    diam = [(128, 110), (146, 128), (128, 146), (110, 128)]
    stroke_smooth(d, diam, 5, rgba("#dcd2ba"), closed=True)


def emblem_lightning(img):
    d = ImageDraw.Draw(img)
    bolt = [(134, 100), (110, 130), (128, 130), (120, 156), (146, 124), (128, 124)]
    d.polygon(bolt, fill=rgba("#fff688"))


def emblem_chidori_stream(img):
    d = ImageDraw.Draw(img)
    col = rgba("#a6f6ff")
    for ang in (0, 60, 120, 180, 240, 300):
        pts = rot_pts([(128, 128), (134, 114), (124, 104)], 128, 128, ang)
        stroke_smooth(d, pts, 4.5, col)
    d.ellipse([119, 119, 137, 137], fill=rgba("#ffffff"))


def emblem_eight_gates(img):
    d = ImageDraw.Draw(img)
    d.ellipse([104, 104, 152, 152], outline=rgba("#ff5040"), width=6)
    d.ellipse([116, 116, 140, 140], fill=rgba("#64f47c"))


def emblem_kirin(img):
    d = ImageDraw.Draw(img)
    zig = [(142, 100), (114, 118), (138, 128), (114, 154)]
    stroke_smooth(d, zig, 7, rgba("#6cf0ff"))
    d.ellipse([134, 98, 148, 112], fill=rgba("#ffe858"))


def emblem_rasengan(img):
    d = ImageDraw.Draw(img)
    pts = []
    for i in range(40):
        t = i / 39.0
        a = math.radians(t * 620)
        r = 22 * (1 - 0.85 * t)
        pts.append((128 + r * math.cos(a), 128 + r * math.sin(a)))
    stroke_smooth(d, pts, 5.5, rgba("#9cf4ff"))
    d.ellipse([122, 122, 134, 134], fill=rgba("#ffffff"))


def emblem_rasenshuriken(img):
    d = ImageDraw.Draw(img)
    for ang in (0, 90, 180, 270):
        wing = rot_pts([(128, 100), (140, 116), (128, 128), (118, 116)], 128, 128, ang + 20)
        d.polygon(wing, fill=rgba("#ffffff"))
    d.ellipse([118, 118, 138, 138], fill=rgba("#5ceeff"))


def emblem_shadow_clone(img):
    d = ImageDraw.Draw(img)
    for dx, col in [(-11, rgba("#f4d68c")), (11, rgba("#fff8e4"))]:
        d.ellipse([128 + dx - 8, 104, 128 + dx + 8, 120], fill=col)
        d.polygon([(128 + dx - 10, 124), (128 + dx + 10, 124), (128 + dx + 12, 150), (128 + dx - 12, 150)], fill=col)


def emblem_stone_spikes(img):
    d = ImageDraw.Draw(img)
    for pts, col in [
        ([(104, 150), (112, 118), (122, 150)], rgba("#c6a472")),
        ([(134, 150), (144, 118), (152, 150)], rgba("#c6a472")),
        ([(116, 150), (128, 102), (140, 150)], rgba("#f0d8a8")),
    ]:
        d.polygon(pts, fill=col)


def emblem_water_dragon(img):
    d = ImageDraw.Draw(img)
    wave = cubic_bezier((104, 144), (102, 110), (138, 98), (148, 116)) + quad_bezier((148, 116), (134, 116), (128, 126))
    stroke_smooth(d, wave, 7, rgba("#8ceeff"))
    stroke_smooth(d, [(106, 148), (150, 148)], 5, rgba("#ffffff"))


def emblem_sealed_ammo(img):
    d = ImageDraw.Draw(img)
    box = rounded_rect_pts(108, 108, 148, 148, 4)
    stroke_smooth(d, box, 5, rgba("#f2e4c4"), closed=True)
    stroke_smooth(d, [(116, 116), (140, 140)], 5, rgba("#f2e4c4"))
    stroke_smooth(d, [(140, 116), (116, 140)], 5, rgba("#f2e4c4"))


def emblem_clan_rebirth(img):
    d = ImageDraw.Draw(img)
    d.ellipse([104, 104, 152, 152], outline=rgba("#ffe058"), width=5)
    d.polygon([(128, 110), (142, 128), (128, 146), (114, 128)], fill=rgba("#dc2638"))


def emblem_tracker(img):
    d = ImageDraw.Draw(img)
    col = rgba("#a8ffe0")
    d.ellipse([106, 106, 150, 150], outline=col, width=5)
    for p0, p1 in [((128, 98), (128, 116)), ((128, 140), (128, 158)),
                   ((98, 128), (116, 128)), ((140, 128), (158, 128))]:
        stroke_smooth(d, [p0, p1], 5, col)
    d.ellipse([121, 121, 135, 135], fill=rgba("#ff4848"))


def emblem_summoning(img):
    d = ImageDraw.Draw(img)
    d.ellipse([106, 106, 150, 150], outline=rgba("#f2d04c"), width=5)
    stroke_smooth(d, [(116, 128), (140, 128)], 5, rgba("#f2d04c"))
    stroke_smooth(d, [(128, 114), (128, 142)], 5, rgba("#f2d04c"))


# ---------------------------------------------------------------------------
# 6. SPAWN EGGS (17 icons) & MUSIC DISC (1 icon)
# ---------------------------------------------------------------------------
def make_spawn_egg(base_hi, base_mid, base_sh, accent_col, stripe_col=None,
                   out_col=None, uchiha_crest=False):
    if out_col is None:
        out_col = rgba("#161820")
    img = new_canvas()
    cx, cy = 128, 132

    # Smooth mathematical egg silhouette (narrower rounded top, fuller rounded bottom)
    egg_pts = []
    steps = 72
    for i in range(steps):
        t = 2.0 * math.pi * i / steps
        # Classic balanced egg formula
        x = cx + 76 * math.sin(t) * (1.0 - 0.16 * math.cos(t))
        y = cy - 96 * math.cos(t)
        egg_pts.append((x, y))

    def egg_details(d):
        # Clean organic spots
        for sx, sy, rx, ry in [
            (90, 110, 14, 18),
            (164, 134, 13, 17),
            (86, 166, 12, 13),
            (150, 188, 14, 11),
            (126, 156, 10, 10),
        ]:
            d.ellipse([sx - rx, sy - ry, sx + rx, sy + ry], fill=accent_col)

        # Ninja headband stripe across upper brow
        if stripe_col:
            d.polygon([(40, 68), (216, 68), (216, 94), (40, 94)], fill=stripe_col)
            stroke_smooth(d, [(40, 68), (216, 68)], 4, out_col)
            stroke_smooth(d, [(40, 94), (216, 94)], 4, out_col)
            # Crisp brushed-steel plate centered on headband
            plate = rounded_rect_pts(98, 70, 158, 92, 5)
            d.polygon(plate, fill=rgba("#d8e2f0"))
            stroke_smooth(d, plate, 4, out_col, closed=True)
            stroke_smooth(d, [(112, 81), (144, 81)], 3, rgba("#485264"))

        # Uchiha Boss crimson fan / Mangekyo accent on upper front
        if uchiha_crest:
            # Crimson Mangekyo / Uchiha fan crest centered on upper chest of egg
            ux, uy = 128, 104
            # White/crimson Uchiha uchiwa fan silhouette
            d.ellipse([ux - 22, uy - 24, ux + 22, uy + 14], fill=rgba("#d81e28"), outline=rgba("#140b10"), width=4)
            d.chord([ux - 22, uy - 24, ux + 22, uy + 14], start=0, end=180, fill=rgba("#f2ecf0"))
            d.rectangle([ux - 4, uy + 12, ux + 4, uy + 24], fill=rgba("#d81e28"))
            # Subtle sharingan 3-tomoe / Mangekyo eye ring
            d.ellipse([ux - 8, uy - 16, ux + 8, uy], fill=rgba("#140b10"))
            d.ellipse([ux - 3, uy - 11, ux + 3, uy - 5], fill=rgba("#ff3038"))

    draw_cel_shape(
        img, egg_pts, base_mid, out_col, OUTLINE_W,
        hi_polys=[[(48, 30), (124, 30), (112, 126), (48, 126)]], hi_col=base_hi,
        sh_polys=[[(136, 30), (210, 30), (210, 232), (80, 232), (148, 180)]], sh_col=base_sh,
        extra_fn=egg_details,
    )
    # Crisp glossy crescent highlight on upper-left shoulder
    ImageDraw.Draw(img).ellipse([78, 56, 98, 76], fill=rgba("#ffffff", 95))
    return downsample_64(img)


# ---------------------------------------------------------------------------
# BUILD ALL 115 TEXTURES
# ---------------------------------------------------------------------------
def build_all_icons():
    icons = {}  # rel_path -> (category, Image)

    # --- Headbands (24) ---
    hb_specs = [
        ("headband_black_blank", CLOTH_BLACK, "blank", False),
        ("headband_blue_blank", CLOTH_BLUE, "blank", False),
        ("headband_red_blank", CLOTH_RED, "blank", False),
        ("headband_lava", CLOTH_RED, "lava", False),
        ("headband_leaf", CLOTH_BLUE, "leaf", False),
        ("headband_leaf_scratched", CLOTH_BLUE, "leaf", True),
        ("headband_leaf_black", CLOTH_BLACK, "leaf", False),
        ("headband_leaf_black_scratched", CLOTH_BLACK, "leaf", True),
        ("headband_rock", CLOTH_BLACK, "rock", False),
        ("headband_rock_scratched", CLOTH_BLACK, "rock", True),
        ("headband_sand", CLOTH_BLACK, "sand", False),
        ("headband_sand_scratched", CLOTH_BLACK, "sand", True),
        ("headband_sound", CLOTH_BLACK, "sound", False),
        ("headband_sound_scratched", CLOTH_BLACK, "sound", True),
        ("headband_cloud", CLOTH_BLACK, "cloud", False),
        ("headband_cloud_scratched", CLOTH_BLACK, "cloud", True),
        ("headband_grass", CLOTH_BLACK, "grass", False),
        ("headband_grass_scratched", CLOTH_BLACK, "grass", True),
        ("headband_mist", CLOTH_BLACK, "mist", False),
        ("headband_mist_scratched", CLOTH_BLACK, "mist", True),
        ("headband_rain", CLOTH_BLACK, "rain", False),
        ("headband_rain_scratched", CLOTH_BLACK, "rain", True),
        ("headband_waterfall", CLOTH_BLACK, "waterfall", False),
        ("headband_waterfall_scratched", CLOTH_BLACK, "waterfall", True),
    ]
    for name, cpal, sym, scr in hb_specs:
        icons[f"armor/headbands/{name}.png"] = ("Headbands", make_headband(cpal, sym, scr))

    # --- Consumables, Paper Bomb & Materials (6; 14 3D weapon GUI icons are rendered by scripts/generators/render_weapon_icons.py) ---
    weapons = {
        "paperbomb": make_paperbomb(),
        "ichiraku_ramen": make_ichiraku_ramen(),
        "medical_pouch": make_medical_pouch(),
        "military_rations_pill": make_military_rations_pill(),
        "chakra_metal": make_ingot(rgba("#96f2ff"), rgba("#3ca8c8"), rgba("#215d74"), rgba("#122634")),
        "raw_chakra_metal": make_raw_chakra_metal(),
    }
    for name, img in weapons.items():
        icons[f"weapons/{name}.png"] = ("Weapons", img)

    # --- Armor, Masks, Hats, Vests (26) ---
    armor = {
        "akatsuki_cloak": make_cloak(rgba("#0b0c10"), rgba("#2a2d38"), rgba("#181a22"), rgba("#0e1016"), "akatsuki"),
        "sage_cloak": make_cloak(rgba("#32080a"), rgba("#d62830"), rgba("#a61920"), rgba("#6e1014"), "sage"),
        "anbu_armor": make_vest(rgba("#101218"), rgba("#7c8696"), rgba("#5e6672"), rgba("#3d444e"), rgba("#1c1f26"),
                                pocket_col=rgba("#343a44")),
        "warring_states_armor": make_vest(rgba("#1c1012"), rgba("#c4282e"), rgba("#941a20"), rgba("#5c0e12"), rgba("#242226"),
                                          pocket_col=rgba("#2a262c")),
        "chunin_vest": make_vest(rgba("#141c12"), rgba("#587648"), rgba("#3c5430"), rgba("#273820"), rgba("#182034"),
                                 emblem_col=rgba("#c32424")),
        "jonin_vest": make_vest(rgba("#141a12"), rgba("#4a6440"), rgba("#32442c"), rgba("#1f2c1a"), rgba("#1a2236"),
                                emblem_col=rgba("#c32424")),
        "cloud_jonin_vest": make_vest(rgba("#161a24"), rgba("#eef4fc"), rgba("#ccd4e0"), rgba("#94a0b2"), rgba("#1c223e"),
                                      diagonal_strap=rgba("#3a4464")),
        "mist_jonin_vest": make_vest(rgba("#12161c"), rgba("#5a6676"), rgba("#3d4652"), rgba("#272e38"), rgba("#181e26"),
                                     pocket_col=rgba("#6e7c8e")),
        "rock_jonin_vest": make_vest(rgba("#241210"), rgba("#b44c3c"), rgba("#8c382c"), rgba("#5c241c"), rgba("#4e382a"),
                                     pocket_col=rgba("#3a281e")),
        "sand_jonin_vest": make_vest(rgba("#241d16"), rgba("#d2b682"), rgba("#a68c5e"), rgba("#766240"), rgba("#3a2e28"),
                                     pocket_col=rgba("#665236")),
        "shinobi_leggings": make_leggings(rgba("#121622"), rgba("#3a4866"), rgba("#26324a"), rgba("#182032"),
                                          "holster", rgba("#e6e4dc")),
        "anbu_leggings": make_leggings(rgba("#0e1014"), rgba("#4a525e"), rgba("#2c303a"), rgba("#1a1d24"),
                                       "straps", rgba("#6e7684")),
        "warring_states_leggings": make_leggings(rgba("#161216"), rgba("#444048"), rgba("#2a262c"), rgba("#1a181c"),
                                                 "tassets", rgba("#941a1e")),
        "shinobi_sandals": make_boots(rgba("#101622"), rgba("#3c4c6e"), rgba("#273450"), rgba("#182034"),
                                      rgba("#d8c2a4")),
        "anbu_boots": make_boots(rgba("#0e1014"), rgba("#5a6270"), rgba("#383e48"), rgba("#20242c"),
                                 rgba("#788292")),
        "warring_states_boots": make_boots(rgba("#181214"), rgba("#a41e22"), rgba("#741418"), rgba("#2a262c"),
                                           rgba("#242226")),
        "kage_hat": make_kage_hat(rgba("#d82830"), rgba("#b01c22"), rgba("#7a1016"), rgba("#e4c884"), rgba("#c4a460"), rgba("#b01c22"), "fire"),
        "kazekage_hat": make_kage_hat(rgba("#30b8a8"), rgba("#20988a"), rgba("#146c62"), rgba("#ead290"), rgba("#caa868"), rgba("#20988a"), "wind"),
        "mizukage_hat": make_kage_hat(rgba("#3878d0"), rgba("#2462b8"), rgba("#184488"), rgba("#d8e6f6"), rgba("#a6bcd6"), rgba("#2462b8"), "water"),
        "raikage_hat": make_kage_hat(rgba("#5c58c0"), rgba("#4440a4"), rgba("#2c2874"), rgba("#f4d87c"), rgba("#d0b052"), rgba("#4440a4"), "lightning"),
        "tsuchikage_hat": make_kage_hat(rgba("#c47832"), rgba("#a86224"), rgba("#784418"), rgba("#e8c87e"), rgba("#bc9a54"), rgba("#a86224"), "earth"),
        "red_anbu_mask": make_anbu_mask(rgba("#dc242a")),
        "blue_anbu_mask": make_anbu_mask(rgba("#2464d8")),
        "green_anbu_mask": make_anbu_mask(rgba("#249644")),
        "yellow_anbu_mask": make_anbu_mask(rgba("#e8c424")),
        "mist_anbu_mask": make_anbu_mask(rgba("#d82830"), mist_style=True),
    }
    for name, img in armor.items():
        icons[f"armor/{name}.png"] = ("Armor", img)

    # --- Blocks (13) ---
    def draw_ore_veins(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r):
        vein = rgba("#48dcf2")
        hi = rgba("#b4f9ff")
        shards = [
            [(108, 56), (132, 64), (124, 80), (100, 72)],
            [(146, 74), (166, 66), (160, 82)],
            [(64, 118), (92, 134), (86, 152), (58, 136)],
            [(88, 168), (110, 180), (104, 198), (82, 184)],
            [(156, 134), (188, 116), (192, 136), (160, 152)],
            [(148, 174), (174, 162), (170, 180), (144, 192)],
        ]
        for sh in shards:
            d.polygon(sh, fill=vein)
            d.polygon([sh[0], sh[1], ((sh[0][0] + sh[2][0]) / 2, (sh[0][1] + sh[2][1]) / 2)], fill=hi)

    def draw_deepslate_veins(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r):
        # Horizontal deepslate strata
        for dy in (32, 68):
            stroke_smooth(d, [(p_left[0] + 6, p_left[1] + dy), (p_mid[0] - 4, p_mid[1] + dy)], 4, rgba("#202026"))
            stroke_smooth(d, [(p_mid[0] + 4, p_mid[1] + dy), (p_right[0] - 6, p_right[1] + dy)], 4, rgba("#1a1a20"))
        draw_ore_veins(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r)

    def draw_chakra_metal_shine(d, p_top, p_left, p_mid, p_right, p_bot_l, p_bot, p_bot_r):
        d.polygon([(94, 58), (128, 42), (144, 50), (110, 66)], fill=rgba("#ccfaff"))
        stroke_smooth(d, [(54, 108), (106, 136)], 6, rgba("#96f2ff"))

    blocks = {
        "bonsai_tree": make_bonsai_tree(),
        "chakra_metal_block": make_iso_block(
            rgba("#80f2ff"), rgba("#42b8d4"),
            rgba("#328ea8"), rgba("#226074"),
            rgba("#28748c"), rgba("#1b4c5e"),
            rgba("#122c38"),
            details_fn=draw_chakra_metal_shine,
        ),
        "chakra_metal_ore": make_iso_block(
            rgba("#9e9ea4"), rgba("#7e7e84"),
            rgba("#6e6e74"), rgba("#56565c"),
            rgba("#5e5e64"), rgba("#48484e"),
            rgba("#28282c"),
            details_fn=draw_ore_veins,
        ),
        "deepslate_chakra_metal_ore": make_iso_block(
            rgba("#6a6a72"), rgba("#4e4e56"),
            rgba("#42424a"), rgba("#2e2e36"),
            rgba("#36363e"), rgba("#24242a"),
            rgba("#16161c"),
            details_fn=draw_deepslate_veins,
        ),
        "makibishi": make_makibishi(),
        "mission_board": make_mission_board(),
        "shoji_panel": make_shoji_panel(),
        "stone_lantern": make_stone_lantern(),
        "tatami": make_tatami(is_slab=False),
        "tatami_slab": make_tatami(is_slab=True),
        "training_dummy": make_training_dummy(),
        "weapon_rack": make_weapon_rack(),
        "wire_trap": make_wire_trap(),
    }
    for name, img in blocks.items():
        icons[f"blocks/{name}.png"] = ("Blocks", img)

    # --- Scrolls (14) ---
    scrolls_sub = {
        "blank_jutsu_scroll": make_scroll(rgba("#969aa4"), rgba("#747882"), rgba("#50545e"), emblem_blank),
        "scroll_chidori": make_scroll(rgba("#5ce0ff"), rgba("#2898d8"), rgba("#185e96"), emblem_lightning),
        "scroll_chidori_stream": make_scroll(rgba("#78ecff"), rgba("#1e6cc4"), rgba("#124284"), emblem_chidori_stream),
        "scroll_eight_gates": make_scroll(rgba("#f25c48"), rgba("#b82428"), rgba("#781216"), emblem_eight_gates),
        "scroll_kirin": make_scroll(rgba("#7898ff"), rgba("#3c50c4"), rgba("#222e84"), emblem_kirin),
        "scroll_rasengan": make_scroll(rgba("#88e8ff"), rgba("#30a4e8"), rgba("#1a669e"), emblem_rasengan),
        "scroll_rasenshuriken": make_scroll(rgba("#96f6e8"), rgba("#2eb8a8"), rgba("#18766c"), emblem_rasenshuriken),
        "scroll_shadow_clone": make_scroll(rgba("#ffc854"), rgba("#dc8220"), rgba("#965010"), emblem_shadow_clone),
        "scroll_stone_spikes": make_scroll(rgba("#c28e54"), rgba("#8c5c2c"), rgba("#5c3a18"), emblem_stone_spikes),
        "scroll_water_dragon": make_scroll(rgba("#64c8f8"), rgba("#2274c4"), rgba("#144884"), emblem_water_dragon),
        "sealed_ammo_scroll": make_scroll(rgba("#c83838"), rgba("#8a1c20"), rgba("#540e12"), emblem_sealed_ammo),
    }
    for name, img in scrolls_sub.items():
        icons[f"scrolls/{name}.png"] = ("Scrolls", img)

    scrolls_root = {
        "clan_rebirth_scroll": make_scroll(rgba("#b858e8"), rgba("#7828b0"), rgba("#4a1474"), emblem_clan_rebirth, dark_parchment=True),
        "shinobi_tracker_scroll": make_scroll(rgba("#4ae2a4"), rgba("#1c9868"), rgba("#105e40"), emblem_tracker),
        "summoning_contract_scroll": make_scroll(rgba("#dc3238"), rgba("#9a181e"), rgba("#5c0c10"), emblem_summoning, dark_parchment=True),
    }
    for name, img in scrolls_root.items():
        icons[f"{name}.png"] = ("Scrolls", img)

    # --- Spawn Eggs (17 including NEW uchiha_boss_spawn_egg) & Music Disc (1) ---
    eggs = {
        "konoha_ninja_spawn_egg": make_spawn_egg(
            rgba("#56804a"), rgba("#3a5a32"), rgba("#243a1e"), rgba("#c82828"), stripe_col=rgba("#253449")),
        "konoha_villager_spawn_egg": make_spawn_egg(
            rgba("#6c9a68"), rgba("#4a7648"), rgba("#2e4e2c"), rgba("#e2c694")),
        "suna_ninja_spawn_egg": make_spawn_egg(
            rgba("#d8b882"), rgba("#b29462"), rgba("#7a623e"), rgba("#483628"), stripe_col=rgba("#282a30")),
        "suna_villager_spawn_egg": make_spawn_egg(
            rgba("#f0d69e"), rgba("#d4b87e"), rgba("#967a4c"), rgba("#6e5234")),
        "kiri_ninja_spawn_egg": make_spawn_egg(
            rgba("#427288"), rgba("#264e60"), rgba("#163240"), rgba("#a6c4d0"), stripe_col=rgba("#202834")),
        "kiri_villager_spawn_egg": make_spawn_egg(
            rgba("#66a0aa"), rgba("#487c8a"), rgba("#2c525e"), rgba("#c4d8e0")),
        "kumo_ninja_spawn_egg": make_spawn_egg(
            rgba("#466498"), rgba("#294068"), rgba("#1a2844"), rgba("#dce4f0"), stripe_col=rgba("#242834")),
        "kumo_villager_spawn_egg": make_spawn_egg(
            rgba("#7692c6"), rgba("#5872a2"), rgba("#384a6e"), rgba("#e8d49c")),
        "iwa_ninja_spawn_egg": make_spawn_egg(
            rgba("#a04a3e"), rgba("#6f3027"), rgba("#461e18"), rgba("#c49e7c"), stripe_col=rgba("#282428")),
        "iwa_villager_spawn_egg": make_spawn_egg(
            rgba("#be7460"), rgba("#9c5644"), rgba("#663428"), rgba("#e2be9c")),
        "akatsuki_ninja_spawn_egg": make_spawn_egg(
            rgba("#2a2e3c"), rgba("#181c26"), rgba("#0e1016"), rgba("#dc2028")),
        "rogue_ninja_spawn_egg": make_spawn_egg(
            rgba("#404a5e"), rgba("#27303f"), rgba("#161a24"), rgba("#c8262c"), stripe_col=rgba("#181c24")),
        "village_ninja_spawn_egg": make_spawn_egg(
            rgba("#364678"), rgba("#212c50"), rgba("#141a34"), rgba("#9cb0cc"), stripe_col=rgba("#263044")),
        "chunin_champion_spawn_egg": make_spawn_egg(
            rgba("#6ea24e"), rgba("#447430"), rgba("#284a1c"), rgba("#ffd838"), stripe_col=rgba("#e8b020")),
        "sage_trial_boss_spawn_egg": make_spawn_egg(
            rgba("#c8523a"), rgba("#8e2a1e"), rgba("#581610"), rgba("#f4c838"), stripe_col=rgba("#e08a24")),
        "chakra_wolf_spawn_egg": make_spawn_egg(
            rgba("#404a5c"), rgba("#262b36"), rgba("#141820"), rgba("#48d8f8")),
        "uchiha_boss_spawn_egg": make_spawn_egg(
            rgba("#2e3040"), rgba("#161722"), rgba("#0a0b12"), rgba("#d81e28"),
            out_col=rgba("#0a080c"), uchiha_crest=True),
    }
    for name, img in eggs.items():
        icons[f"{name}.png"] = ("Spawn Eggs & Disc", img)

    return icons


def write_contact_sheet(icons, out_path):
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    scale = 2
    icon_px = OUT_SIZE * scale  # 128px per cell
    cols = 8
    cell_w = 188
    cell_h = 160

    cat_order = ["Headbands", "Weapons", "Armor", "Blocks", "Scrolls", "Spawn Eggs & Disc"]
    grouped = {c: [] for c in cat_order}
    for rel, (cat, img) in sorted(icons.items()):
        grouped[cat].append((rel, img))

    font = ImageFont.load_default()
    header_h = 34
    total_h = 16
    for cat in cat_order:
        items = grouped[cat]
        rows = (len(items) + cols - 1) // cols
        total_h += header_h + rows * cell_h + 14

    sheet_w = cols * cell_w + 32
    sheet = Image.new("RGBA", (sheet_w, total_h), (26, 28, 36, 255))
    draw = ImageDraw.Draw(sheet)

    y_cursor = 16
    for cat in cat_order:
        items = grouped[cat]
        draw.rectangle([16, y_cursor, sheet_w - 16, y_cursor + 26], fill=(44, 48, 60, 255))
        draw.text((26, y_cursor + 7), f"{cat} ({len(items)})", fill=(235, 240, 250, 255), font=font)
        y_cursor += header_h

        for idx, (rel, img) in enumerate(items):
            r = idx // cols
            c = idx % cols
            cx = 16 + c * cell_w
            cy = y_cursor + r * cell_h

            box_x = cx + (cell_w - icon_px) // 2
            box_y = cy + 4
            draw.rectangle([box_x - 3, box_y - 3, box_x + icon_px + 2, box_y + icon_px + 2],
                           fill=(46, 50, 62, 255), outline=(72, 78, 94, 255))
            up = img.resize((icon_px, icon_px), Image.Resampling.NEAREST)
            sheet.paste(up, (box_x, box_y), up)

            label = os.path.splitext(os.path.basename(rel))[0]
            if len(label) > 25:
                label = label[:23] + ".."
            draw.text((cx + 8, box_y + icon_px + 8), label, fill=(210, 216, 228, 255), font=font)

        rows = (len(items) + cols - 1) // cols
        y_cursor += rows * cell_h + 14

    sheet.save(out_path, "PNG")


def main():
    icons = build_all_icons()
    assert len(icons) == 117, f"Expected 117 icons, got {len(icons)}"
    for rel, (_, img) in sorted(icons.items()):
        assert img.size == (OUT_SIZE, OUT_SIZE) and img.mode == "RGBA", f"Bad icon {rel}: {img.size} {img.mode}"
        out_file = os.path.join(TEX_ITEM, rel)
        os.makedirs(os.path.dirname(out_file), exist_ok=True)
        img.save(out_file, "PNG")

    write_contact_sheet(icons, CONTACT_SHEET_PATH)
    print(f"Generated {len(icons)} crisp {OUT_SIZE}x{OUT_SIZE} RGBA icons.")
    print(f"Saved 2x labeled contact sheet to {CONTACT_SHEET_PATH}")


if __name__ == "__main__":
    main()
