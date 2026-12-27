#!/usr/bin/env python3
"""
Clean-room procedural 2D texture generator for Shinobi (Phase 4).
Style: Crisp anime-shinobi pixel art (high-contrast 3-4 tone cel-shading,
tinted dark outlines, zero EXIF/XMP/iCCP/tEXt metadata).

Generates:
  - 24 headband armor textures (512x256 RGBA, mapped to HeadbandModel.java 64x32 x8)
  -  5 ANBU mask armor textures (64x32 RGBA, mapped to AnbuMaskModel.java 64x32)
  -  3 block textures (bonsaitree.png 64x32, paperbomb.png & paperbomb_trans.png 16x16)
  -  3 projectile textures (kunai, explosive_kunai, senbon 32x32 RGBA)
  - 14 3D weapon material atlases (textures/item/weapons/*_3d.png 64x64 RGBA)
  -  2 original branding graphics (src/main/resources/shinobi_logo.png, docs/banner.png)
"""

import math
from pathlib import Path
from PIL import Image, ImageDraw, PngImagePlugin

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
TEX_ROOT = REPO_ROOT / "src/main/resources/assets/shinobi/textures"


def rgba(hex_str: str, alpha: int = 255) -> tuple[int, int, int, int]:
    h = hex_str.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def save_clean_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGBA").save(path, format="PNG", pnginfo=PngImagePlugin.PngInfo(), optimize=True)


# ---------------------------------------------------------------------------
# 1. HEADBAND ARMOR TEXTURES (24 files, 512x256 RGBA)
# ---------------------------------------------------------------------------
CLOTH_PALETTES = {
    "black": (rgba("#181b24"), rgba("#262b38"), rgba("#384052"), rgba("#101218")),
    "blue":  (rgba("#162848"), rgba("#223e72"), rgba("#355c9e"), rgba("#0e1930")),
    "red":   (rgba("#4c161e"), rgba("#7c222e"), rgba("#a63242"), rgba("#2c0c12")),
}

HEADBAND_SPECS = [
    ("headband_black_blank", "black", "blank", False),
    ("headband_blue_blank", "blue", "blank", False),
    ("headband_red_blank", "red", "blank", False),
    ("headband_cloudblack", "black", "cloud", False),
    ("headband_cloudblack_scratched", "black", "cloud", True),
    ("headband_grassblack", "black", "grass", False),
    ("headband_grassblack_scratched", "black", "grass", True),
    ("headband_lavavillage", "red", "lava", False),
    ("headband_leafvillage", "blue", "leaf", False),
    ("headband_leafvillage_scratched", "blue", "leaf", True),
    ("headband_leafvillage_black", "black", "leaf", False),
    ("headband_leafvillage_black_scratched", "black", "leaf", True),
    ("headband_mistblack", "black", "mist", False),
    ("headband_mistblack_scratched", "black", "mist", True),
    ("headband_rainblack", "black", "rain", False),
    ("headband_rainblack_scratched", "black", "rain", True),
    ("headband_rock", "black", "rock", False),
    ("headband_rock_scratched", "black", "rock", True),
    ("headband_sandblack", "black", "sand", False),
    ("headband_sandblack_scratched", "black", "sand", True),
    ("headband_soundvillage", "black", "sound", False),
    ("headband_soundvillage_scratched", "black", "sound", True),
    ("headband_waterfallblack", "black", "waterfall", False),
    ("headband_waterfallblack_scratched", "black", "waterfall", True),
]


def _draw_emblem_canvas(emblem: str, w: int, h: int) -> Image.Image:
    """Draw a crisp, high-contrast, centered village emblem on a 4x supersampled RGBA canvas."""
    S = 4
    cw, ch = w * S, h * S
    canvas = Image.new("RGBA", (cw, ch), (0, 0, 0, 0))
    if emblem == "blank":
        return canvas.resize((w, h), Image.Resampling.LANCZOS)

    d = ImageDraw.Draw(canvas)
    cx, cy = cw // 2, ch // 2
    ink = rgba("#10141c")
    # Use thick strokes (roughly 1.5–1.8 px after 4x downsample) for razor-sharp readability at 12px height.
    sw = 7

    def cubic(p0, p1, p2, p3, steps=24):
        pts = []
        for i in range(steps + 1):
            t = i / steps
            mt = 1.0 - t
            x = mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0]
            y = mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1]
            pts.append((x, y))
        return pts

    def stroke(pts, width=sw, col=ink, closed=False):
        if closed:
            pts = list(pts) + [pts[0]]
        d.line(pts, fill=col, width=width, joint="curve")
        r = width / 2.0
        for px, py in (pts[0], pts[-1]):
            d.ellipse([px - r, py - r, px + r, py + r], fill=col)

    if emblem == "leaf":
        # Konohagakure: canonical inward spiral + right triangular beak + lower-left stem
        spiral = []
        for i in range(60):
            t = i / 59.0
            ang = math.radians(15 + 470 * t)
            rad = 18.0 * (1.0 - 0.72 * t)
            spiral.append((cx - 4 + rad * math.cos(ang), cy + 1 + rad * math.sin(ang)))
        stroke(spiral, width=6)
        # Triangular leaf tip on top-right
        d.polygon([(cx + 10, cy - 10), (cx + 28, cy - 4), (cx + 12, cy + 2)], fill=ink)
        # Lower-left tail stem
        stroke([(cx - 18, cy + 10), (cx - 28, cy + 15)], width=6)

    elif emblem == "sand":
        # Sunagakure: clean hourglass silhouette
        top_bar = [(cx - 20, cy - 16), (cx + 20, cy - 16)]
        bot_bar = [(cx - 20, cy + 16), (cx + 20, cy + 16)]
        left_s = cubic((cx - 18, cy - 15), (cx - 20, cy - 4), (cx - 5, cy - 3), (cx - 5, cy))
        left_s2 = cubic((cx - 5, cy), (cx - 5, cy + 3), (cx - 20, cy + 4), (cx - 18, cy + 15))
        right_s = cubic((cx + 18, cy - 15), (cx + 20, cy - 4), (cx + 5, cy - 3), (cx + 5, cy))
        right_s2 = cubic((cx + 5, cy), (cx + 5, cy + 3), (cx + 20, cy + 4), (cx + 18, cy + 15))
        stroke(top_bar, width=6)
        stroke(bot_bar, width=6)
        stroke(left_s + left_s2, width=6)
        stroke(right_s + right_s2, width=6)

    elif emblem == "mist":
        # Kirigakure: 4 clean diagonal wave slashes in 2x2 layout
        for ox, oy in [(-20, -8), (12, -8), (-12, 8), (20, 8)]:
            pts = cubic(
                (cx + ox - 10, cy + oy + 5),
                (cx + ox - 2, cy + oy + 7),
                (cx + ox + 2, cy + oy - 7),
                (cx + ox + 10, cy + oy - 5),
                steps=16,
            )
            stroke(pts, width=6)

    elif emblem == "cloud":
        # Kumogakure: twin interlocking coiled cloud loops with flat bridge
        left_loop = []
        for i in range(40):
            t = i / 39.0
            ang = math.radians(150 + 300 * t)
            r = 14.0 - 7.5 * t
            left_loop.append((cx - 14 + r * math.cos(ang), cy + 1 + r * math.sin(ang)))
        right_loop = []
        for i in range(40):
            t = i / 39.0
            ang = math.radians(30 - 300 * t)
            r = 14.0 - 7.5 * t
            right_loop.append((cx + 14 + r * math.cos(ang), cy + 1 + r * math.sin(ang)))
        stroke(left_loop, width=6)
        stroke(right_loop, width=6)
        stroke([(cx - 16, cy - 13), (cx + 16, cy - 13)], width=6)
        stroke([(cx - 18, cy + 14), (cx + 18, cy + 14)], width=5)

    elif emblem == "rock":
        # Iwagakure: twin stacked angular boulder outlines
        top_stone = [(cx - 14, cy - 2), (cx - 8, cy - 16), (cx + 10, cy - 16), (cx + 16, cy - 2)]
        bot_stone = [(cx - 26, cy + 16), (cx - 18, cy + 2), (cx + 18, cy + 2), (cx + 26, cy + 16)]
        stroke(top_stone, width=6, closed=True)
        stroke(bot_stone, width=6, closed=True)

    elif emblem == "rain":
        # Amegakure: 4 evenly spaced crisp vertical pillars
        for xoff in (-22, -7, 7, 22):
            stroke([(cx + xoff, cy - 16), (cx + xoff, cy + 16)], width=7)

    elif emblem == "grass":
        # Kusagakure: 3 curved grass blades rising from curved base
        base = [(cx - 24, cy + 15), (cx, cy + 17), (cx + 24, cy + 15)]
        stroke(base, width=6)
        stroke(cubic((cx, cy + 15), (cx - 2, cy), (cx + 2, cy - 8), (cx, cy - 17), 16), width=6)
        stroke(cubic((cx - 10, cy + 15), (cx - 15, cy + 4), (cx - 20, cy - 6), (cx - 26, cy - 13), 16), width=6)
        stroke(cubic((cx + 10, cy + 15), (cx + 15, cy + 4), (cx + 20, cy - 6), (cx + 26, cy - 13), 16), width=6)

    elif emblem == "waterfall":
        # Takigakure: cascading swirling water crest
        outer = cubic((cx - 22, cy - 10), (cx + 6, cy - 22), (cx + 30, cy - 2), (cx + 10, cy + 14), 20)
        tail = cubic((cx + 10, cy + 14), (cx - 4, cy + 20), (cx - 16, cy + 16), (cx - 22, cy + 11), 12)
        inner = cubic((cx - 10, cy - 2), (cx + 8, cy - 7), (cx + 12, cy + 4), (cx - 2, cy + 8), 16)
        stroke(outer + tail, width=6)
        stroke(inner, width=5)

    elif emblem == "sound":
        # Otogakure: crisp eighth musical note with double flag
        d.ellipse([cx - 22, cy + 2, cx - 2, cy + 16], fill=ink)
        stroke([(cx - 4, cy + 9), (cx - 4, cy - 16)], width=6)
        stroke(cubic((cx - 4, cy - 16), (cx + 12, cy - 14), (cx + 24, cy - 7), (cx + 18, cy + 2), 16), width=6)
        stroke(cubic((cx - 4, cy - 7), (cx + 10, cy - 5), (cx + 18, cy + 1), (cx + 12, cy + 8), 16), width=5)

    elif emblem == "lava":
        # Volcanic triangle peak with bright magma core
        tri = [(cx, cy - 16), (cx + 24, cy + 15), (cx - 24, cy + 15)]
        stroke(tri, width=6, closed=True)
        magma = [(cx, cy - 5), (cx + 10, cy + 11), (cx - 10, cy + 11)]
        d.polygon(magma, fill=rgba("#e04e16"))
        d.ellipse([cx - 4, cy + 2, cx + 4, cy + 10], fill=rgba("#ff9e38"))

    # Downsample to plate resolution with crisp contrast boost
    small = canvas.resize((w, h), Image.Resampling.LANCZOS)
    px = small.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a < 55:
                px[x, y] = (0, 0, 0, 0)
            else:
                # Sharpen alpha for clean engraved look against bright steel
                na = min(255, int(a * 1.45))
                px[x, y] = (r, g, b, na)
    return small


def generate_headband(name: str, cloth_key: str, emblem: str, scratched: bool) -> Image.Image:
    W, H = 512, 256
    dark, mid, hi, out = CLOTH_PALETTES[cloth_key]
    img = Image.new("RGBA", (W, H), mid)
    d = ImageDraw.Draw(img)

    # Subtle anime cel-shaded cloth weave & horizontal seam bands across cloth UV area
    for y in range(0, H, 4):
        shade = dark if (y % 16 == 0) else (hi if (y % 16 == 4) else mid)
        d.line([(0, y), (W - 1, y)], fill=shade)
    # Crisp stitched hem borders on cloth regions (HeadbandModel 64x32 scaled x8)
    for band_y in (4, 24, 36, 56, 72, 92):
        d.line([(0, band_y), (W - 1, band_y)], fill=out, width=2)
        d.line([(0, band_y + 2), (W - 1, band_y + 2)], fill=hi, width=1)

    # Knot & trailing ties UV area (texOffs 34,0 & 34,4 & 40,4 -> x=[272..400], y=[0..96])
    d.rectangle([272, 0, 396, 96], fill=mid)
    for y in range(4, 96, 8):
        d.line([(272, y), (396, y)], fill=dark, width=2)
    d.rectangle([272, 0, 396, 96], outline=out, width=2)

    # Metal plate full box UV area: texOffs(20,0), size(5.2, 1.8, 0.5) -> x=[160..249], y=[0..18]
    plate_bg = rgba("#bcc8d8")
    plate_hi = rgba("#e8f0f8")
    plate_sh = rgba("#707e94")
    plate_out = rgba("#1b212d")

    d.rectangle([160, 0, 251, 22], fill=plate_bg)
    # Brushed steel horizontal sheen on side/top/bottom faces
    d.rectangle([160, 0, 251, 3], fill=plate_hi)
    d.rectangle([160, 18, 251, 22], fill=plate_sh)

    # Front face of metal_plate: u=[20.5..25.7]*8=[164..205.6], v=[0.5..2.3]*8=[4..18.4]
    # Keep inclusive border strictly inside [164..204, 4..17] (41x14 px) so zero UV overflow occurs.
    fx0, fy0, fx1, fy1 = 164, 4, 204, 17
    d.rectangle([fx0, fy0, fx1, fy1], fill=plate_bg, outline=plate_out, width=1)
    # Subtle diagonal specular sheen stripe (soft so emblem stays high-contrast)
    d.line([(fx0 + 4, fy0 + 1), (fx0 + 10, fy1 - 1)], fill=plate_hi, width=2)
    d.line([(fx0 + 13, fy0 + 1), (fx0 + 16, fy1 - 1)], fill=rgba("#f4f8ff"), width=1)

    # 6 corner rivets (3 left, 3 right) placed inside the 1px frame margin
    for rx in (fx0 + 2, fx1 - 2):
        for ry in (fy0 + 2, (fy0 + fy1) // 2, fy1 - 2):
            d.point((rx, ry), fill=plate_sh)
            d.point((rx, ry - 1 if ry == fy1 - 2 else ry + 1), fill=rgba("#8f9cb0"))

    # Village emblem centered strictly inside the inner safe area (leaving >= 1px frame + rivets clear)
    emb_x0, emb_y0 = fx0 + 5, fy0 + 1
    emb_w = (fx1 - 5) - emb_x0 + 1   # 31 px
    emb_h = (fy1 - 1) - emb_y0 + 1   # 12 px
    if emblem != "blank":
        emblem_img = _draw_emblem_canvas(emblem, emb_w, emb_h)
        img.alpha_composite(emblem_img, (emb_x0, emb_y0))

    # Rogue-nin crisp single horizontal scratch straight across the emblem center
    if scratched:
        cy = (fy0 + fy1) // 2
        d.line([(fx0 + 4, cy), (fx1 - 4, cy)], fill=rgba("#0b0d12"), width=1)
        d.line([(fx0 + 5, cy + 1), (fx1 - 5, cy + 1)], fill=rgba("#f2f6fc"), width=1)

    return img


# ---------------------------------------------------------------------------
# 2. ANBU MASK TEXTURES (5 files, 64x32 RGBA, mapped to AnbuMaskModel.java)
# ---------------------------------------------------------------------------
ANBU_SPECS = [
    ("red_anbu_mask",    rgba("#c82832"), rgba("#7c141c"), True,  "cat"),
    ("blue_anbu_mask",   rgba("#2858b8"), rgba("#16326e"), True,  "fox"),
    ("green_anbu_mask",  rgba("#288a4e"), rgba("#14522c"), False, "hound"),
    ("mist_anbu_mask",   rgba("#2e7e8c"), rgba("#164852"), False, "hunter"),
    ("yellow_anbu_mask", rgba("#d89c22"), rgba("#885c10"), False, "hawk"),
]


def generate_anbu_mask(accent, accent_dark, has_ears: bool, motif: str) -> Image.Image:
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    porcelain = rgba("#edf0f4")
    porcelain_hi = rgba("#ffffff")
    porcelain_sh = rgba("#c4ccd8")
    outline = rgba("#1c202a")
    eye_dark = rgba("#12141c")
    strap_mid = rgba("#262b38")
    strap_dark = rgba("#161a22")

    # Main mask cube texOffs(0,0), size(8,8,1) -> full box [0..18, 0..9]
    d.rectangle([0, 0, 17, 9], fill=porcelain_sh)
    # Front face [1..8, 1..8]
    d.rectangle([1, 1, 8, 8], fill=porcelain)
    d.line([(1, 1), (8, 1)], fill=porcelain_hi)
    d.line([(1, 8), (8, 8)], fill=porcelain_sh)
    # Crisp dark almond eye slits
    d.rectangle([2, 3, 3, 4], fill=eye_dark)
    d.rectangle([6, 3, 7, 4], fill=eye_dark)

    # Variant painted anime markings on front face
    if motif == "cat":
        d.line([(2, 2), (3, 2)], fill=accent)
        d.line([(6, 2), (7, 2)], fill=accent)
        d.line([(1, 5), (2, 6)], fill=accent)
        d.line([(8, 5), (7, 6)], fill=accent)
        d.point((4, 2), fill=accent_dark)
        d.point((5, 2), fill=accent_dark)
    elif motif == "fox":
        d.line([(2, 2), (4, 1)], fill=accent)
        d.line([(7, 2), (5, 1)], fill=accent)
        d.point((2, 5), fill=accent)
        d.point((7, 5), fill=accent)
        d.line([(4, 6), (5, 6)], fill=accent_dark)
    elif motif == "hound":
        d.line([(4, 1), (5, 1)], fill=accent)
        d.line([(4, 2), (5, 2)], fill=accent_dark)
        d.line([(2, 5), (2, 7)], fill=accent)
        d.line([(7, 5), (7, 7)], fill=accent)
    elif motif == "hunter":
        # Mist hunter-nin diagonal wave stripes
        d.line([(1, 2), (8, 2)], fill=accent)
        d.line([(2, 6), (7, 6)], fill=accent)
        d.point((4, 5), fill=accent_dark)
        d.point((5, 5), fill=accent_dark)
    elif motif == "hawk":
        d.line([(1, 2), (3, 2)], fill=accent)
        d.line([(6, 2), (8, 2)], fill=accent)
        d.line([(4, 4), (5, 4)], fill=accent)
        d.line([(4, 5), (5, 5)], fill=accent_dark)

    # Brow ridge texOffs(18,0), nose texOffs(18,3), mouth texOffs(18,7)
    d.rectangle([18, 0, 33, 2], fill=porcelain)
    d.line([(19, 1), (25, 1)], fill=accent)
    d.rectangle([18, 3, 24, 6], fill=porcelain_hi)
    d.rectangle([18, 7, 30, 9], fill=porcelain_sh)
    d.line([(20, 8), (23, 8)], fill=outline)

    # Headband straps: left(0,10), right(18,10), back(0,20)
    for rx0, ry0, rx1, ry1 in [(0, 10, 17, 19), (18, 10, 35, 19), (0, 20, 18, 23)]:
        d.rectangle([rx0, ry0, rx1, ry1], fill=strap_mid)
        d.line([(rx0, ry0), (rx1, ry0)], fill=strap_dark)
        d.line([(rx0, ry1), (rx1, ry1)], fill=strap_dark)

    # Animal ears: left_ear(36,0), right_ear(44,0)
    if has_ears:
        for ex in (36, 44):
            d.rectangle([ex, 0, ex + 7, 4], fill=porcelain)
            d.rectangle([ex + 1, 1, ex + 3, 3], fill=porcelain_hi)
            d.point((ex + 2, 2), fill=accent)
            d.point((ex + 2, 3), fill=accent_dark)

    return img


# ---------------------------------------------------------------------------
# 3. BLOCK TEXTURES (bonsaitree.png 64x64, paperbomb*.png 64x64)
# ---------------------------------------------------------------------------
def generate_bonsai_texture() -> Image.Image:
    """
    64x64 modern 4-quadrant tile atlas matched to models/block/bonsai_tree.json:
      TL [ 0..31,  0..31] (uv 0..8, 0..8):  Matte anthracite ceramic pot + subtle rim highlight
      TR [32..63,  0..31] (uv 8..16,0..8):  Textured dark bonsai soil + moss flecks
      BL [ 0..31, 32..63] (uv 0..8, 8..16): Warm gnarled wood bark
      BR [32..63, 32..63] (uv 8..16,8..16): Layered pine foliage (4 green tones)
    """
    img = Image.new("RGBA", (64, 64), rgba("#252830"))
    d = ImageDraw.Draw(img)

    # TL: Matte anthracite / dark ceramic pot [0..31, 0..31]
    d.rectangle([0, 0, 31, 31], fill=rgba("#2b2f38"))
    d.rectangle([0, 0, 31, 4], fill=rgba("#434956"))
    d.line([(0, 5), (31, 5)], fill=rgba("#363b46"))
    d.line([(0, 8), (31, 8)], fill=rgba("#525866"))
    d.rectangle([0, 26, 31, 31], fill=rgba("#1d2027"))
    d.line([(0, 25), (31, 25)], fill=rgba("#22252d"))
    for py in range(6, 25, 3):
        for px in range(1, 31, 4):
            v = (px * 5 + py * 11) % 7
            if v == 0:
                d.point((px, py), fill=rgba("#353a45"))
            elif v == 1:
                d.point((px + 1, py), fill=rgba("#22252d"))

    # TR: Textured dark soil + subtle moss [32..63, 0..31]
    d.rectangle([32, 0, 63, 31], fill=rgba("#3c281a"))
    for sy in range(0, 32, 2):
        for sx in range(32, 64, 2):
            v = (sx * 13 + sy * 7) % 13
            if v < 3:
                d.rectangle([sx, sy, sx + 1, sy + 1], fill=rgba("#2b1c12"))
            elif v == 3 or v == 4:
                d.rectangle([sx, sy, sx + 1, sy + 1], fill=rgba("#4f3624"))
            elif v == 5:
                d.point((sx, sy), fill=rgba("#62442e"))
            elif v == 11:
                d.rectangle([sx, sy, sx + 1, sy + 1], fill=rgba("#447434"))

    # BL: Warm gnarled wood bark [0..31, 32..63]
    d.rectangle([0, 32, 31, 63], fill=rgba("#6a442a"))
    for bx in range(0, 32, 4):
        d.line([(bx, 32), (bx, 63)], fill=rgba("#4a2d1a"))
        d.line([(bx + 1, 32), (bx + 1, 63)], fill=rgba("#7d5235"))
        d.line([(bx + 2, 34), (bx + 2, 61)], fill=rgba("#8c6040"))
        for by in range(34, 62, 6):
            off = (bx * 3 + by) % 3
            d.line([(bx + off, by), (bx + off, by + 2)], fill=rgba("#3b2213"))

    # BR: Layered 4-tone pine foliage [32..63, 32..63]
    d.rectangle([32, 32, 63, 63], fill=rgba("#2c6e35"))
    for fy in range(32, 64, 2):
        for fx in range(32, 64, 2):
            v = (fx * 11 + fy * 17 + (fx ^ fy) * 3) % 16
            if v < 4:
                d.rectangle([fx, fy, fx + 1, fy + 1], fill=rgba("#1d4c25"))
            elif v < 9:
                d.rectangle([fx, fy, fx + 1, fy + 1], fill=rgba("#2f7638"))
            elif v < 13:
                d.rectangle([fx, fy, fx + 1, fy + 1], fill=rgba("#489c4a"))
            else:
                d.rectangle([fx, fy, fx + 1, fy + 1], fill=rgba("#72c262"))
    # Crisp darker cluster underside accents
    for fy in range(35, 63, 6):
        for fx in range(34, 62, 6):
            d.point((fx, fy), fill=rgba("#153a1c"))
            d.point((fx + 1, fy), fill=rgba("#153a1c"))

    return img


def generate_paperbomb_texture(translucent: bool = False) -> Image.Image:
    """
    64x64 RGBA explosive tag texture:
      - Warm aged parchment background with subtle edge shading
      - Fine ink frame, corner ornaments, and seal bars
      - Crisp centered '爆' (Baku) calligraphy + crimson hanko stamp
      - Translucent hidden variant at ~20% opacity (alpha=51) with muted contrast
    """
    alpha = 51 if translucent else 255  # 51/255 = 20.0% opacity (within 18%-22%)

    def tone(hex_col: str) -> tuple[int, int, int, int]:
        r, g, b, _ = rgba(hex_col)
        if translucent:
            # Lower contrast by blending 35% toward muted parchment midtone
            mr, mg, mb = 206, 196, 172
            r = int(r * 0.65 + mr * 0.35)
            g = int(g * 0.65 + mg * 0.35)
            b = int(b * 0.65 + mb * 0.35)
        return (r, g, b, alpha)

    img = Image.new("RGBA", (64, 64), tone("#e8d9b2"))
    d = ImageDraw.Draw(img)

    # Warm parchment base with subtle aged edge vignette
    d.rectangle([0, 0, 63, 63], fill=tone("#dfd0a6"))
    d.rectangle([2, 2, 61, 61], fill=tone("#ecdfb9"))
    d.rectangle([5, 5, 58, 58], fill=tone("#f4ead0"))

    # Fine paper fiber speckles
    for py in range(4, 60, 4):
        for px in range(4, 60, 5):
            if (px * 7 + py * 13) % 5 == 0:
                d.point((px, py), fill=tone("#e3d3a8"))
            elif (px * 11 + py * 3) % 7 == 0:
                d.point((px, py), fill=tone("#faf3e0"))

    ink = tone("#1c181b")
    ink_soft = tone("#383136")
    seal_red = tone("#b5262e")

    # Outer & inner ink frame
    d.rectangle([3, 3, 60, 60], outline=ink, width=2)
    d.rectangle([7, 7, 56, 56], outline=ink_soft, width=1)

    # Corner ornaments (clean geometric L-accents)
    for cx, cy, dx, dy in [(7, 7, 1, 1), (56, 7, -1, 1), (7, 56, 1, -1), (56, 56, -1, -1)]:
        d.line([(cx, cy), (cx + dx * 5, cy)], fill=ink, width=2)
        d.line([(cx, cy), (cx, cy + dy * 5)], fill=ink, width=2)
        rx0, rx1 = sorted((cx + dx * 2, cx + dx * 3))
        ry0, ry1 = sorted((cy + dy * 2, cy + dy * 3))
        d.rectangle([rx0, ry0, rx1, ry1], fill=ink)

    # Decorative top & bottom seal marks
    d.line([(20, 11), (43, 11)], fill=ink, width=2)
    d.line([(20, 52), (43, 52)], fill=ink, width=2)
    d.rectangle([13, 11, 16, 12], fill=ink_soft)
    d.rectangle([47, 11, 50, 12], fill=ink_soft)
    d.rectangle([13, 51, 16, 52], fill=ink_soft)
    d.rectangle([47, 51, 50, 52], fill=ink_soft)

    # Crisp centered '爆' (Baku) calligraphy inside [14..49, 16..48]
    # Left radical: 火 (Fire) [14..25, 18..46]
    d.line([(20, 18), (20, 36)], fill=ink, width=2)       # central stem
    d.line([(20, 35), (15, 45)], fill=ink, width=2)       # left sweep
    d.line([(20, 36), (25, 44)], fill=ink, width=2)       # right kick
    d.line([(15, 25), (17, 30)], fill=ink, width=2)       # left spark
    d.line([(24, 24), (22, 29)], fill=ink, width=2)       # right spark

    # Right component: 暴 [28..49, 17..46]
    # Top 日 (Sun) [30..47, 17..26]
    d.rectangle([30, 17, 47, 26], outline=ink, width=2)
    d.line([(31, 21), (46, 21)], fill=ink, width=2)

    # Middle 共 [28..49, 29..36]
    d.line([(30, 31), (47, 31)], fill=ink, width=2)       # upper bar
    d.line([(34, 28), (34, 35)], fill=ink, width=2)       # left vertical
    d.line([(43, 28), (43, 35)], fill=ink, width=2)       # right vertical
    d.line([(28, 35), (49, 35)], fill=ink, width=2)       # wide lower bar

    # Bottom 氺 (Water/burst) [29..49, 36..46]
    d.line([(38, 36), (38, 46)], fill=ink, width=2)       # vertical hook stem
    d.line([(36, 45), (38, 46)], fill=ink, width=2)       # hook tip
    d.line([(35, 36), (29, 41)], fill=ink, width=2)       # left flare
    d.line([(42, 36), (48, 41)], fill=ink, width=2)       # right flare
    d.line([(32, 43), (35, 41)], fill=ink, width=2)       # lower-left dot
    d.line([(42, 41), (46, 44)], fill=ink, width=2)       # lower-right stroke

    # Small crimson hanko stamp in lower-right corner
    d.rectangle([48, 44, 54, 50], outline=seal_red, width=1)
    d.line([(50, 46), (52, 46)], fill=seal_red)
    d.line([(51, 46), (51, 49)], fill=seal_red)

    return img


# ---------------------------------------------------------------------------
# 4. PROJECTILE FALLBACK TEXTURES (3 files, 32x32 RGBA)
# ---------------------------------------------------------------------------
def generate_projectile_texture(kind: str) -> Image.Image:
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    out = rgba("#12151e")
    steel = rgba("#b8c4d4")
    steel_hi = rgba("#e6eef8")
    steel_sh = rgba("#687488")
    wrap = rgba("#e4e0d4")

    if kind in ("kunai", "explosive_kunai"):
        # Horizontal dart sprite centered at y=16
        d.polygon([(3, 16), (11, 11), (18, 14), (18, 18), (11, 21)], fill=steel, outline=out)
        d.line([(5, 15), (17, 15)], fill=steel_hi)
        d.line([(5, 17), (17, 17)], fill=steel_sh)
        # Wrapped grip
        d.rectangle([18, 14, 25, 18], fill=wrap, outline=out)
        for wx in (20, 22, 24):
            d.line([(wx, 15), (wx, 17)], fill=rgba("#9e988a"))
        # Pommel ring
        d.ellipse([25, 13, 30, 19], outline=out, fill=steel_sh)
        d.ellipse([27, 15, 28, 17], fill=(0, 0, 0, 0))
        if kind == "explosive_kunai":
            # Crimson paper bomb tag wrapped around grip
            d.rectangle([19, 12, 24, 21], fill=rgba("#f0e4c4"), outline=rgba("#a6242c"))
            d.line([(21, 14), (22, 19)], fill=rgba("#1e1a20"))
    elif kind == "senbon":
        # Sleek metallic throwing needle
        d.line([(2, 16), (29, 16)], fill=out, width=3)
        d.line([(3, 16), (28, 16)], fill=steel, width=1)
        d.line([(5, 15), (24, 15)], fill=steel_hi, width=1)
        # Center grip band
        d.rectangle([13, 15, 18, 17], fill=rgba("#384254"), outline=out)

    return img


# 5. 3D weapon *_3d.png textures are author-created assets preserved under
#    textures/item/weapons/ and are intentionally not generated here.


# ---------------------------------------------------------------------------
# 6. ORIGINAL BRANDING GRAPHICS (shinobi_logo.png & docs/banner.png)
# ---------------------------------------------------------------------------
def draw_shuriken_emblem(d: ImageDraw.ImageDraw, cx: int, cy: int, r_outer: int, r_inner: int,
                         fill, hi, outline) -> None:
    pts = []
    for i in range(8):
        ang = math.radians(i * 45 - 22.5)
        r = r_outer if i % 2 == 0 else r_inner
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    d.polygon(pts, fill=fill, outline=outline)
    # Inner specular cross
    d.line([(cx - r_outer * 0.65, cy), (cx + r_outer * 0.65, cy)], fill=hi, width=2)
    d.line([(cx, cy - r_outer * 0.65), (cx, cy + r_outer * 0.65)], fill=hi, width=2)
    # Center ring
    cr = max(4, r_inner // 2)
    d.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=outline, outline=hi, width=2)


# Minimalist 5x7 geometric pixel font for crisp procedural branding titles
PIXEL_FONT = {
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    "I": ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "B": ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    "M": ["10001", "11011", "10101", "10001", "10001", "10001", "10001"],
    "D": ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "V": ["10001", "10001", "10001", "10001", "10001", "01010", "00100"],
    "2": ["01110", "10001", "00001", "00110", "01000", "10000", "11111"],
    "6": ["01110", "10000", "11110", "10001", "10001", "10001", "01110"],
    "3": ["11110", "00001", "00001", "01110", "00001", "00001", "11110"],
    ".": ["00000", "00000", "00000", "00000", "00000", "00100", "00100"],
    "-": ["00000", "00000", "00000", "11111", "00000", "00000", "00000"],
    " ": ["00000", "00000", "00000", "00000", "00000", "00000", "00000"],
}


def draw_pixel_text(d: ImageDraw.ImageDraw, x: int, y: int, text: str, scale: int,
                    fill, shadow=None) -> None:
    cursor_x = x
    for ch in text.upper():
        glyph = PIXEL_FONT.get(ch, PIXEL_FONT[" "])
        for row_idx, row in enumerate(glyph):
            for col_idx, bit in enumerate(row):
                if bit == "1":
                    px = cursor_x + col_idx * scale
                    py = y + row_idx * scale
                    if shadow:
                        d.rectangle([px + scale // 2, py + scale // 2,
                                     px + scale + scale // 2 - 1, py + scale + scale // 2 - 1],
                                    fill=shadow)
                    d.rectangle([px, py, px + scale - 1, py + scale - 1], fill=fill)
        cursor_x += 6 * scale


def generate_mod_logo() -> Image.Image:
    W, H = 400, 125
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Sleek dark shinobi plaque with crimson & gold trim
    d.rounded_rectangle([6, 10, W - 7, H - 11], radius=12, fill=rgba("#141824", 242),
                        outline=rgba("#c82c38"), width=3)
    d.rounded_rectangle([12, 16, W - 13, H - 17], radius=8, outline=rgba("#e4b448", 180), width=1)

    # Left minimalist 4-point shuriken crest
    draw_shuriken_emblem(d, 64, H // 2, 30, 12,
                         fill=rgba("#b8c4d4"), hi=rgba("#edf4fc"), outline=rgba("#10121a"))

    # Crisp geometric pixel typography
    draw_pixel_text(d, 114, 34, "SHINOBI", scale=6, fill=rgba("#f4f6fa"), shadow=rgba("#0a0c12"))
    draw_pixel_text(d, 116, 86, "NARUTO-MOD 26.3", scale=2, fill=rgba("#e8b848"))
    return img


def generate_readme_banner() -> Image.Image:
    W, H = 1200, 320
    img = Image.new("RGBA", (W, H), rgba("#101420"))
    d = ImageDraw.Draw(img)

    # Subtle horizontal slate-indigo gradient bands
    for y in range(H):
        t = y / (H - 1)
        r = int(16 + 14 * (1.0 - abs(t - 0.5) * 2))
        g = int(20 + 18 * (1.0 - abs(t - 0.5) * 2))
        b = int(32 + 28 * (1.0 - abs(t - 0.5) * 2))
        d.line([(0, y), (W - 1, y)], fill=(r, g, b, 255))

    # Diagonal crimson shinobi slash accents
    d.polygon([(0, 0), (260, 0), (140, H), (0, H)], fill=rgba("#7c1c26", 120))
    d.polygon([(W - 220, 0), (W, 0), (W, H), (W - 340, H)], fill=rgba("#1a263e", 160))
    d.line([(260, 0), (140, H)], fill=rgba("#d8323e"), width=4)
    d.line([(272, 0), (152, H)], fill=rgba("#e8b848"), width=2)

    # Crisp border frame
    d.rectangle([12, 12, W - 13, H - 13], outline=rgba("#38445c"), width=2)
    d.rectangle([18, 18, W - 19, H - 19], outline=rgba("#c82c38", 160), width=1)

    # Left shuriken crest
    draw_shuriken_emblem(d, 175, H // 2, 68, 26,
                         fill=rgba("#b8c6d8"), hi=rgba("#f0f6fc"), outline=rgba("#0e1018"))

    # Right subtle concentric chakra rings
    for rad, col in [(88, rgba("#c82c38", 110)), (62, rgba("#e8b848", 140)), (36, rgba("#48a8e8", 150))]:
        d.ellipse([W - 180 - rad, H // 2 - rad, W - 180 + rad, H // 2 + rad], outline=col, width=3)

    # Title & subtitle
    draw_pixel_text(d, 310, 86, "NARUTO-MOD", scale=10, fill=rgba("#f4f6fa"), shadow=rgba("#080a10"))
    draw_pixel_text(d, 314, 184, "SHINOBI UNIVERSE", scale=4, fill=rgba("#e8b848"), shadow=rgba("#0a0c12"))
    draw_pixel_text(d, 314, 232, "MINECRAFT 26.3", scale=3, fill=rgba("#a8b8d0"))

    return img


def generate_chakra_metal_3d_texture() -> Image.Image:
    """Clean 32x32 RGBA 1:1 texel-density texture for the minimal 3-element chakra_metal 3D ingot.
    UV space (0..16 -> 0..32 px):
      - [0..14, 0..24]  (UV [0..7, 0..12]): main_body & bottom_bevel top/bottom metal surface
      - [16..27, 0..21] (UV [8..13.5, 0..10.5]): top_bevel crown with subtle inlaid cyan chakra vein
      - [0..24, 24..28] (UV [0..12, 12..14]): main_body side bevel gradient
      - [0..21, 28..30] (UV [0..10.5, 14..15]): top_bevel side highlight strip
      - [0..22, 31..32] (UV [0..11, 15.5..16]): bottom_bevel dark underside rim
    """
    W, H = 32, 32
    # Palette derived directly from 2D chakra_metal.png (brushed steel-blue + subtle cyan vein)
    steel_deep = rgba("#1e4356")
    steel_dark = rgba("#26566c")
    steel_mid = rgba("#327894")
    steel_light = rgba("#4da4be")
    steel_hi = rgba("#7ed4e6")
    bevel_edge = rgba("#b4f0fc")
    vein_glow = rgba("#62e2f6")
    vein_core = rgba("#a6f6ff")

    img = Image.new("RGBA", (W, H), steel_mid)
    d = ImageDraw.Draw(img)

    # 1. Main body / underside surface [0..13, 0..23] (14x24 px = 7x12 UV)
    d.rectangle([0, 0, 13, 23], fill=steel_mid)
    for y in range(0, 24):
        if y % 4 == 0:
            d.line([(0, y), (13, y)], fill=steel_light)
        elif y % 4 == 2:
            d.line([(0, y), (13, y)], fill=steel_dark)
    # Subtle metallic rim highlight along the exposed bevel lip
    d.rectangle([0, 0, 13, 23], outline=steel_hi, width=1)

    # 2. Top crown surface [16..26, 0..20] (11x21 px = 5.5x10.5 UV)
    d.rectangle([16, 0, 26, 20], fill=steel_light)
    # Soft diagonal brushed-metal sheen (no heavy black borders)
    for offset in (-4, 4, 12):
        d.line([(16, offset), (26, offset + 7)], fill=steel_hi, width=1)
    # Clean bright metallic highlight around the bevel crown edge
    d.rectangle([16, 0, 26, 20], outline=steel_hi, width=1)
    d.line([(16, 0), (26, 0)], fill=bevel_edge)
    d.line([(16, 0), (16, 20)], fill=bevel_edge)
    # Refined inlaid turquoise/cyan chakra vein along center (x=21, y=3..17)
    d.line([(20, 4), (20, 16)], fill=steel_mid)
    d.line([(22, 4), (22, 16)], fill=steel_mid)
    d.line([(21, 3), (21, 17)], fill=vein_glow)
    d.line([(21, 5), (21, 15)], fill=vein_core)

    # 3. Main body sides [0..23, 24..27] (24x4 px = 12x2 UV)
    d.line([(0, 24), (23, 24)], fill=steel_hi)
    d.line([(0, 25), (23, 25)], fill=steel_light)
    d.line([(0, 26), (23, 26)], fill=steel_mid)
    d.line([(0, 27), (23, 27)], fill=steel_dark)

    # 4. Top bevel sides [0..20, 28..29] (21x2 px = 10.5x1 UV)
    d.line([(0, 28), (20, 28)], fill=bevel_edge)
    d.line([(0, 29), (20, 29)], fill=steel_hi)

    # 5. Bottom bevel sides [0..21, 31..31] (22x1 px = 11x0.5 UV)
    d.line([(0, 30), (21, 30)], fill=steel_dark)
    d.line([(0, 31), (21, 31)], fill=steel_deep)

    return img


def generate_twin_tanto_3d_texture() -> Image.Image:
    """Clean 32x32 RGBA 1:1 texel-density texture for the minimal Twin Tanto 3D models.
    UV space (0..16 -> 0..32 px):
      - [0..16, 0..16]  (UV [0..8, 0..8]): matte dark ebony lacquer wood grain
      - [16..32, 0..8]  (UV [8..16, 0..4]): brushed gold/brass habaki collar
      - [16..32, 8..16] (UV [8..16, 4..8]): central gold/steel seam joint band
      - [0..32, 16..32] (UV [0..16, 8..16]): bright satin silver-steel blade + hamon
    """
    W, H = 32, 32
    ebony_deep = rgba("#141519")
    ebony_dark = rgba("#1b1d23")
    ebony_mid = rgba("#23262e")
    ebony_hi = rgba("#303440")

    gold_dark = rgba("#8e6c24")
    gold_mid = rgba("#c49a3a")
    gold_hi = rgba("#e6c968")
    gold_edge = rgba("#f5e396")

    steel_dark = rgba("#7f8998")
    steel_mid = rgba("#b4becb")
    steel_hi = rgba("#d8e0ea")
    steel_hamon = rgba("#edf2f7")
    steel_edge = rgba("#ffffff")

    img = Image.new("RGBA", (W, H), ebony_dark)
    d = ImageDraw.Draw(img)

    # 1. Matte ebony wood / scabbard lacquer [0..15, 0..15]
    d.rectangle([0, 0, 15, 15], fill=ebony_dark)
    for x in range(0, 16):
        if x % 3 == 0:
            d.line([(x, 0), (x, 15)], fill=ebony_deep)
        elif x % 5 == 1:
            d.line([(x, 0), (x, 15)], fill=ebony_mid)
    # Soft matte sheen along edge
    d.line([(0, 0), (0, 15)], fill=ebony_hi)
    d.line([(15, 0), (15, 15)], fill=ebony_deep)

    # 2. Gold/brass habaki collar [16..31, 0..7]
    d.rectangle([16, 0, 31, 7], fill=gold_mid)
    d.line([(16, 0), (31, 0)], fill=gold_edge)
    d.line([(16, 1), (31, 1)], fill=gold_hi)
    d.line([(16, 6), (31, 6)], fill=gold_dark)
    d.line([(16, 7), (31, 7)], fill=gold_dark)
    for x in range(18, 32, 4):
        d.line([(x, 1), (x, 5)], fill=gold_hi)

    # 3. Unified scabbard center seam band [16..31, 8..15]
    d.rectangle([16, 8, 31, 15], fill=gold_mid)
    d.line([(16, 8), (31, 8)], fill=gold_edge)
    d.line([(16, 9), (31, 9)], fill=gold_hi)
    d.line([(16, 10), (31, 10)], fill=ebony_deep)
    d.line([(16, 11), (31, 11)], fill=steel_edge)  # crisp thin steel join line
    d.line([(16, 12), (31, 12)], fill=ebony_deep)
    d.line([(16, 13), (31, 13)], fill=gold_hi)
    d.line([(16, 14), (31, 14)], fill=gold_dark)
    d.line([(16, 15), (31, 15)], fill=gold_dark)

    # 4. Silver-steel blade [0..31, 16..31]
    d.rectangle([0, 16, 31, 31], fill=steel_mid)
    d.rectangle([0, 16, 31, 19], fill=steel_dark)
    d.rectangle([0, 20, 31, 25], fill=steel_hi)
    # Subtle wavy hamon temper line
    for x in range(0, 32):
        wy = 25 + (1 if (x // 3) % 2 == 0 else 0)
        d.point((x, wy), fill=steel_hamon)
    d.rectangle([0, 27, 31, 29], fill=steel_hamon)
    d.rectangle([0, 30, 31, 31], fill=steel_edge)
    # Fine diagonal polish glint
    d.line([(4, 16), (12, 31)], fill=steel_hi)
    d.line([(18, 16), (26, 31)], fill=steel_hamon)

    return img


def generate_twin_tanto_icon(variant: str) -> Image.Image:
    """Clean 64x64 RGBA GUI icons for twin_tanto (sheathed / drawn / offhand)."""
    S = 64
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    outline = rgba("#0d0e12")
    ebony_dark = rgba("#1a1c22")
    ebony_mid = rgba("#262a33")
    ebony_hi = rgba("#3c414f")
    gold_dark = rgba("#8e6c24")
    gold_mid = rgba("#c9a03d")
    gold_hi = rgba("#f2db82")
    steel_dark = rgba("#788394")
    steel_mid = rgba("#aeb9c8")
    steel_hi = rgba("#dce4ee")
    steel_edge = rgba("#ffffff")

    def draw_rotated_blade(cx: float, cy: float, angle_deg: float, blade_len: float, handle_len: float,
                           curved: bool = False) -> None:
        rad = math.radians(angle_deg)
        dx, dy = math.cos(rad), math.sin(rad)
        nx, ny = -dy, dx

        def pt(along: float, across: float) -> tuple[float, float]:
            curve_off = (0.012 * max(0.0, along - 2.0) ** 2) if curved else 0.0
            return (cx + dx * along + nx * (across + curve_off),
                    cy + dy * along + ny * (across + curve_off))

        # Handle (ebony)
        h_poly = [pt(-handle_len, -3.5), pt(-2.0, -3.5), pt(-2.0, 3.5), pt(-handle_len, 3.5)]
        d.polygon(h_poly, fill=ebony_dark, outline=outline)
        d.line([pt(-handle_len + 1.5, -1.5), pt(-3.0, -1.5)], fill=ebony_hi, width=2)
        d.line([pt(-handle_len + 1.5, 1.5), pt(-3.0, 1.5)], fill=ebony_mid, width=1)

        # Habaki collar (gold)
        c_poly = [pt(-2.0, -4.0), pt(2.0, -4.0), pt(2.0, 4.0), pt(-2.0, 4.0)]
        d.polygon(c_poly, fill=gold_mid, outline=outline)
        d.line([pt(-1.0, -2.5), pt(1.0, -2.5)], fill=gold_hi, width=2)
        d.line([pt(-1.0, 2.5), pt(1.0, 2.5)], fill=gold_dark, width=1)

        # Steel blade + tanto tip
        b_poly = [
            pt(2.0, -3.2),
            pt(blade_len - 5.0, -3.0),
            pt(blade_len, -1.2),
            pt(blade_len - 1.5, 2.6),
            pt(2.0, 3.2),
        ]
        d.polygon(b_poly, fill=steel_mid, outline=outline)
        d.line([pt(3.0, -1.6), pt(blade_len - 3.5, -1.4)], fill=steel_dark, width=2)
        d.line([pt(3.0, 1.2), pt(blade_len - 2.0, 1.2)], fill=steel_hi, width=2)
        d.line([pt(3.0, 2.2), pt(blade_len - 1.8, 2.0)], fill=steel_edge, width=1)

    if variant == "sheathed":
        # Unified hilt-to-hilt black shirasaya cylinder on clean 45° diagonal
        cx, cy = 32.0, 32.0
        rad = math.radians(-45.0)
        dx, dy = math.cos(rad), math.sin(rad)
        nx, ny = -dy, dx

        def pt(along: float, across: float) -> tuple[float, float]:
            return (cx + dx * along + nx * across, cy + dy * along + ny * across)

        body = [pt(-26.0, -4.5), pt(26.0, -4.5), pt(26.0, 4.5), pt(-26.0, 4.5)]
        d.polygon(body, fill=ebony_dark, outline=outline)
        d.line([pt(-24.5, -2.0), pt(24.5, -2.0)], fill=ebony_hi, width=2)
        d.line([pt(-24.5, 1.8), pt(24.5, 1.8)], fill=ebony_mid, width=2)
        # End caps
        d.polygon([pt(-27.0, -4.0), pt(-24.5, -4.5), pt(-24.5, 4.5), pt(-27.0, 4.0)], fill=ebony_mid, outline=outline)
        d.polygon([pt(24.5, -4.5), pt(27.0, -4.0), pt(27.0, 4.0), pt(24.5, 4.5)], fill=ebony_mid, outline=outline)
        # Central gold & steel seam ring
        seam = [pt(-3.0, -5.2), pt(3.0, -5.2), pt(3.0, 5.2), pt(-3.0, 5.2)]
        d.polygon(seam, fill=gold_mid, outline=outline)
        d.line([pt(-1.8, -3.5), pt(-1.8, 3.5)], fill=gold_hi, width=2)
        d.line([pt(1.8, -3.5), pt(1.8, 3.5)], fill=gold_dark, width=1)
        d.line([pt(0.0, -4.5), pt(0.0, 4.5)], fill=steel_edge, width=2)
    elif variant == "drawn":
        # Crossed twin tanto blades indicating dual-wield active state
        draw_rotated_blade(36.0, 36.0, -135.0, 26.0, 14.0, curved=True)
        draw_rotated_blade(28.0, 36.0, -45.0, 28.0, 14.0, curved=False)
    else:  # offhand
        draw_rotated_blade(24.0, 41.0, -45.0, 29.0, 15.0, curved=True)

    return img


def main() -> None:
    count = 0
    # 1. 24 Headbands
    hb_dir = TEX_ROOT / "models/armor/headband"
    for fname, cloth_key, emblem, scratched in HEADBAND_SPECS:
        save_clean_png(generate_headband(fname, cloth_key, emblem, scratched), hb_dir / f"{fname}.png")
        count += 1

    # 2. 5 ANBU Masks
    armor_dir = TEX_ROOT / "models/armor"
    for fname, accent, accent_dark, has_ears, motif in ANBU_SPECS:
        save_clean_png(generate_anbu_mask(accent, accent_dark, has_ears, motif), armor_dir / f"{fname}.png")
        count += 1

    # 3. 3 Block textures
    save_clean_png(generate_bonsai_texture(), TEX_ROOT / "block/deco/bonsaitree.png")
    save_clean_png(generate_paperbomb_texture(False), TEX_ROOT / "block/weapons/paperbomb.png")
    save_clean_png(generate_paperbomb_texture(True), TEX_ROOT / "block/weapons/paperbomb_trans.png")
    count += 3

    # 4. 3 Projectile textures
    proj_dir = TEX_ROOT / "entity/projectiles"
    for kind in ("kunai", "explosive_kunai", "senbon"):
        save_clean_png(generate_projectile_texture(kind), proj_dir / f"{kind}.png")
        count += 1

    # 5. 3D chakra_metal ingot texture & Twin Tanto 64x64 GUI icons
    # (twin_tanto_3d.png 64x64 OBJ texture is generated by scripts/generators/gen_twin_tanto_models.py)
    save_clean_png(generate_chakra_metal_3d_texture(), TEX_ROOT / "item/weapons/chakra_metal_3d.png")
    save_clean_png(generate_twin_tanto_icon("sheathed"), TEX_ROOT / "item/weapons/twin_tanto.png")
    save_clean_png(generate_twin_tanto_icon("drawn"), TEX_ROOT / "item/weapons/twin_tanto_drawn.png")
    save_clean_png(generate_twin_tanto_icon("offhand"), TEX_ROOT / "item/weapons/twin_tanto_offhand.png")
    count += 4

    # 6. 2 Brand images
    save_clean_png(generate_mod_logo(), REPO_ROOT / "src/main/resources/shinobi_logo.png")
    save_clean_png(generate_readme_banner(), REPO_ROOT / "docs/banner.png")
    count += 2

    print(f"Generated {count} clean-room metadata-free PNG textures successfully.")


if __name__ == "__main__":
    main()
