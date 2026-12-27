#!/usr/bin/env python3
"""
Clean-room procedural generator for all 8 minimalist modern-shinobi HUD chakra/stamina bar textures.
Produces metadata-free 100x44 RGBA PNGs under:
  src/main/resources/assets/shinobi/textures/gui/chakrabars/*.png

Layout (matched to ChakraAndStaminaGUI.java and BarDesigns.java):
  - Top half    (y =  0..21): grayscale fill strip tinted red (chakra) or green (stamina)
  - Bottom half (y = 22..43): semi-transparent minimalist frame + theme-specific end silhouettes
"""

from pathlib import Path
from PIL import Image, ImageDraw, PngImagePlugin

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
OUT_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/textures/gui/chakrabars"

W, H = 100, 44
HALF = 22

# Palette (modern-shinobi minimalist: 1px crisp dark outline, semi-transparent channel, subtle accents)
OUTLINE = (12, 14, 20, 255)
CHANNEL_BG = (16, 19, 28, 192)
CHANNEL_TOP = (10, 12, 18, 215)
STEEL_DARK = (56, 63, 78, 255)
STEEL_MID = (108, 118, 136, 255)
STEEL_HI = (176, 186, 202, 255)
WOOD_DARK = (74, 46, 28, 255)
WOOD_MID = (122, 78, 46, 255)
WOOD_HI = (168, 114, 70, 255)
GOLD_DARK = (122, 92, 34, 255)
GOLD_MID = (196, 154, 62, 255)
GOLD_HI = (238, 208, 118, 255)
CRIMSON_DARK = (112, 28, 36, 255)
CRIMSON_MID = (176, 48, 56, 255)
PAPER_MID = (214, 204, 182, 230)
PAPER_HI = (236, 228, 210, 240)

BAR_SPECS = [
    ("defaultbar", 86, 8),
    ("katana", 94, 1),
    ("kubi", 86, 11),
    ("kunai", 86, 9),
    ("lampshade", 86, 8),
    ("scepter", 86, 9),
    ("scroll", 86, 8),
    ("unnamedbar", 74, 23),
]


def save_clean_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    # Empty PngInfo ensures zero tEXt/zTXt/iTXt/eXIf/iCCP/tIME chunks
    img.convert("RGBA").save(path, format="PNG", pnginfo=PngImagePlugin.PngInfo(), optimize=True)


def draw_fill_strip(img: Image.Image, offset: int, width: int, y_top: int = 7, y_bot: int = 14) -> None:
    """Draws the grayscale-white tintable fill layer in the top half (y=0..21)."""
    px = img.load()
    x0 = max(0, offset)
    x1 = min(W - 1, offset + width - 1)
    for y in range(y_top, y_bot + 1):
        if y == y_top:
            col = (255, 255, 255, 250)
        elif y == y_top + 1:
            col = (242, 246, 252, 245)
        elif y == y_bot:
            col = (168, 176, 192, 245)
        elif y == y_bot - 1:
            col = (202, 210, 224, 245)
        else:
            col = (228, 234, 244, 242)
        for x in range(x0, x1 + 1):
            # Subtle 10% tick notches for crisp readability
            rel = x - x0
            if width >= 40 and rel > 0 and rel % max(8, width // 10) == 0 and y in (y_top, y_bot):
                px[x, y] = (145, 152, 168, 220)
            else:
                px[x, y] = col


def draw_base_channel(d: ImageDraw.ImageDraw, x0: int, x1: int, y_top: int = 7, y_bot: int = 14,
                      rim_col=STEEL_MID, hi_col=STEEL_HI) -> None:
    """Draws a crisp minimalist 1px-outlined bar channel in the bottom half (y=22..43)."""
    by0 = HALF + y_top
    by1 = HALF + y_bot
    # Outer 1px crisp dark outline
    d.rectangle([x0 - 2, by0 - 2, x1 + 2, by1 + 2], fill=OUTLINE)
    # 1px metallic/wood rim
    d.rectangle([x0 - 1, by0 - 1, x1 + 1, by1 + 1], fill=rim_col)
    # Subtle top rim highlight
    d.line([(x0 - 1, by0 - 1), (x1 + 1, by0 - 1)], fill=hi_col)
    # Semi-transparent inner channel
    d.rectangle([x0, by0, x1, by1], fill=CHANNEL_BG)
    d.line([(x0, by0), (x1, by0)], fill=CHANNEL_TOP)


def decorate_default(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    draw_base_channel(d, x0, x1, rim_col=STEEL_MID, hi_col=STEEL_HI)
    # Minimalist chamfered steel end-caps
    for cx in (x0 - 4, x1 + 3):
        d.rectangle([cx - 1, HALF + 6, cx + 2, HALF + 15], fill=OUTLINE)
        d.rectangle([cx, HALF + 7, cx + 1, HALF + 14], fill=STEEL_MID)
        d.point((cx, HALF + 7), fill=STEEL_HI)
    # Subtle crimson shinobi rivet ticks on both sides
    d.rectangle([x0 - 3, HALF + 10, x0 - 3, HALF + 11], fill=CRIMSON_MID)
    d.rectangle([x1 + 3, HALF + 10, x1 + 3, HALF + 11], fill=CRIMSON_MID)


def decorate_katana(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Slim sleek blade channel
    draw_base_channel(d, x0, x1, y_top=8, y_bot=13, rim_col=STEEL_MID, hi_col=STEEL_HI)
    # Subtle katana tsuba (guard) on right end
    gx = min(W - 4, x1 + 1)
    d.rectangle([gx - 1, HALF + 3, gx + 1, HALF + 18], fill=OUTLINE)
    d.line([(gx, HALF + 4), (gx, HALF + 17)], fill=GOLD_MID)
    d.point((gx, HALF + 4), fill=GOLD_HI)
    # Short tsuka (wrapped hilt) tail at very right edge
    if gx + 2 < W:
        d.rectangle([gx + 2, HALF + 8, W - 1, HALF + 13], fill=OUTLINE)
        d.line([(gx + 2, HALF + 9), (W - 1, HALF + 9)], fill=CRIMSON_MID)
        d.line([(gx + 2, HALF + 12), (W - 1, HALF + 12)], fill=CRIMSON_DARK)
    # Tapered kissaki (blade tip) accent at left edge
    d.point((0, HALF + 8), fill=STEEL_HI)
    d.point((0, HALF + 13), fill=STEEL_DARK)


def decorate_kubi(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Heavy broad-blade channel (Kubikiribocho silhouette)
    draw_base_channel(d, x0, x1, y_top=6, y_bot=15, rim_col=STEEL_DARK, hi_col=STEEL_MID)
    # Left handle grip + pommel cap
    d.rectangle([1, HALF + 8, x0 - 2, HALF + 13], fill=OUTLINE)
    d.rectangle([2, HALF + 9, x0 - 3, HALF + 12], fill=WOOD_MID)
    for wx in range(3, x0 - 3, 2):
        d.line([(wx, HALF + 9), (wx, HALF + 12)], fill=WOOD_DARK)
    # Minimalist steel collar
    d.rectangle([x0 - 3, HALF + 6, x0 - 2, HALF + 15], fill=STEEL_HI)
    # Signature semicircular notch hint at upper-right tip
    d.rectangle([x1 + 1, HALF + 5, W - 1, HALF + 16], fill=OUTLINE)
    d.rectangle([x1 + 2, HALF + 6, W - 2, HALF + 15], fill=STEEL_MID)
    d.point((W - 2, HALF + 10), fill=OUTLINE)
    d.point((W - 2, HALF + 11), fill=OUTLINE)


def decorate_kunai(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    draw_base_channel(d, x0, x1, y_top=7, y_bot=14, rim_col=STEEL_MID, hi_col=STEEL_HI)
    # Left kunai finger ring
    d.ellipse([1, HALF + 7, 7, HALF + 14], outline=OUTLINE, fill=STEEL_MID)
    d.ellipse([3, HALF + 9, 5, HALF + 12], fill=(0, 0, 0, 0))
    d.point((3, HALF + 8), fill=STEEL_HI)
    # Right tapered kunai tip
    d.polygon([(x1 + 2, HALF + 6), (W - 1, HALF + 10), (W - 1, HALF + 11), (x1 + 2, HALF + 15)],
              fill=STEEL_MID, outline=OUTLINE)
    d.line([(x1 + 3, HALF + 8), (W - 2, HALF + 10)], fill=STEEL_HI)


def decorate_lampshade(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Warm paper-lantern minimalist frame with dark wood caps
    draw_base_channel(d, x0, x1, y_top=7, y_bot=14, rim_col=WOOD_MID, hi_col=WOOD_HI)
    # Subtle paper glow corners
    for cx in (x0 - 5, x1 + 3):
        d.rectangle([cx, HALF + 5, cx + 3, HALF + 16], fill=OUTLINE)
        d.rectangle([cx + 1, HALF + 6, cx + 2, HALF + 15], fill=WOOD_DARK)
        d.rectangle([cx + 1, HALF + 8, cx + 2, HALF + 13], fill=PAPER_MID)
        d.point((cx + 1, HALF + 8), fill=PAPER_HI)


def decorate_scepter(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Gold-accented sage staff / shakujo frame
    draw_base_channel(d, x0, x1, y_top=7, y_bot=14, rim_col=GOLD_DARK, hi_col=GOLD_HI)
    # Left finial ring
    d.ellipse([1, HALF + 6, 8, HALF + 15], outline=OUTLINE, fill=GOLD_MID)
    d.ellipse([3, HALF + 8, 6, HALF + 13], fill=CHANNEL_BG)
    d.point((4, HALF + 7), fill=GOLD_HI)
    # Right staff ferrule
    d.rectangle([x1 + 2, HALF + 7, W - 2, HALF + 14], fill=OUTLINE)
    d.rectangle([x1 + 3, HALF + 8, W - 3, HALF + 13], fill=GOLD_MID)
    d.line([(x1 + 3, HALF + 8), (W - 3, HALF + 8)], fill=GOLD_HI)


def decorate_scroll(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Parchment-rimmed channel flanked by wooden scroll rollers
    draw_base_channel(d, x0, x1, y_top=7, y_bot=14, rim_col=PAPER_MID, hi_col=PAPER_HI)
    for rx in (2, W - 6):
        d.rectangle([rx, HALF + 4, rx + 4, HALF + 17], fill=OUTLINE)
        d.rectangle([rx + 1, HALF + 5, rx + 3, HALF + 16], fill=WOOD_MID)
        d.line([(rx + 1, HALF + 5), (rx + 1, HALF + 16)], fill=WOOD_HI)
        # Gold roller end caps
        d.rectangle([rx + 1, HALF + 4, rx + 3, HALF + 5], fill=GOLD_MID)
        d.rectangle([rx + 1, HALF + 16, rx + 3, HALF + 17], fill=GOLD_DARK)


def decorate_unnamed(d: ImageDraw.ImageDraw, offset: int, width: int) -> None:
    x0, x1 = offset, offset + width - 1
    # Compact modern bar with dedicated left shinobi crest badge (x=2..19)
    draw_base_channel(d, x0, x1, y_top=7, y_bot=14, rim_col=STEEL_MID, hi_col=STEEL_HI)
    # Hexagonal / diamond minimalist emblem on the left
    cx, cy = 11, HALF + 11
    d.polygon([(cx, cy - 8), (cx + 8, cy), (cx, cy + 8), (cx - 8, cy)],
              fill=STEEL_DARK, outline=OUTLINE)
    d.polygon([(cx, cy - 6), (cx + 6, cy), (cx, cy + 6), (cx - 6, cy)],
              fill=CHANNEL_BG, outline=STEEL_HI)
    # Inner crimson core diamond
    d.polygon([(cx, cy - 3), (cx + 3, cy), (cx, cy + 3), (cx - 3, cy)],
              fill=CRIMSON_MID, outline=CRIMSON_DARK)
    d.point((cx, cy - 1), fill=(242, 128, 134, 255))
    # Connector bar from crest to channel
    d.rectangle([19, HALF + 9, x0 - 2, HALF + 12], fill=OUTLINE)
    d.line([(19, HALF + 10), (x0 - 2, HALF + 10)], fill=STEEL_HI)


DECORATORS = {
    "defaultbar": (decorate_default, 7, 14),
    "katana": (decorate_katana, 8, 13),
    "kubi": (decorate_kubi, 6, 15),
    "kunai": (decorate_kunai, 7, 14),
    "lampshade": (decorate_lampshade, 7, 14),
    "scepter": (decorate_scepter, 7, 14),
    "scroll": (decorate_scroll, 7, 14),
    "unnamedbar": (decorate_unnamed, 7, 14),
}


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for name, width, offset in BAR_SPECS:
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        fn, y_top, y_bot = DECORATORS[name]
        draw_fill_strip(img, offset, width, y_top=y_top, y_bot=y_bot)
        fn(d, offset, width)
        out_path = OUT_DIR / f"{name}.png"
        save_clean_png(img, out_path)
        print(f"Generated HUD bar: {out_path.relative_to(REPO_ROOT)} ({W}x{H}, fill=[{offset}..{offset + width}])")


if __name__ == "__main__":
    main()
