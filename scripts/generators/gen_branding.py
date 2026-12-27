#!/usr/bin/env python3
"""
Generates Shinobi's minimalist dark-theme branding assets with 4x supersampling:
  - src/main/resources/pack.png         (512x512 RGBA icon, no text)
  - src/main/resources/shinobi_logo.png (1024x256 RGBA 4:1 banner)

Palette:
  - Matte dark obsidian/anthracite: #0E1117 / #151A22
  - Crisp silver/steel lines:       #E2E8F0
  - Controlled crimson accent:      #C83737
"""

from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
RESOURCES_DIR = REPO_ROOT / "src" / "main" / "resources"

BG_DARK = (14, 17, 23, 255)        # #0E1117
BG_PANEL = (21, 26, 34, 255)       # #151A22
BORDER_SUBTLE = (36, 43, 54, 255)  # #242B36
SILVER = (226, 232, 240, 255)      # #E2E8F0
SILVER_DIM = (148, 163, 184, 180)  # subtle seal ring accent
CRIMSON = (200, 55, 55, 255)       # #C83737

SS = 4  # 4x supersampling for razor-sharp anti-aliased edges


def draw_emblem(draw: ImageDraw.ImageDraw, cx: float, cy: float, radius: float) -> None:
    """Draws the minimalist 4-point geometric shuriken + thin circular seal ring + crimson core."""
    # Outer thin circular seal ring
    ring_r = radius * 0.94
    ring_w = max(2, int(round(radius * 0.045)))
    draw.ellipse(
        [cx - ring_r, cy - ring_r, cx + ring_r, cy + ring_r],
        outline=SILVER_DIM,
        width=ring_w,
    )

    # 4 cardinal tick marks on the seal ring
    tick_inner = ring_r - radius * 0.09
    tick_outer = ring_r + radius * 0.03
    tick_w = max(2, int(round(radius * 0.035)))
    for angle_deg in (45, 135, 225, 315):
        rad = math.radians(angle_deg)
        x0 = cx + math.cos(rad) * tick_inner
        y0 = cy + math.sin(rad) * tick_inner
        x1 = cx + math.cos(rad) * tick_outer
        y1 = cy + math.sin(rad) * tick_outer
        draw.line([(x0, y0), (x1, y1)], fill=SILVER_DIM, width=tick_w)

    # Sharp 4-point shuriken blades (slightly faceted/asymmetric bevel feel via 8-point star)
    outer_r = radius * 0.78
    inner_r = radius * 0.23
    pts: list[tuple[float, float]] = []
    for i in range(8):
        angle = math.radians(i * 45 - 90)
        r = outer_r if i % 2 == 0 else inner_r
        pts.append((cx + math.cos(angle) * r, cy + math.sin(angle) * r))
    draw.polygon(pts, fill=SILVER)

    # Dark inner cutout ring to create crisp negative space around the center
    cut_r = radius * 0.21
    draw.ellipse(
        [cx - cut_r, cy - cut_r, cx + cut_r, cy + cut_r],
        fill=BG_PANEL,
    )

    # Controlled crimson center seal ring & core dot
    crimson_ring_r = radius * 0.145
    crimson_w = max(2, int(round(radius * 0.045)))
    draw.ellipse(
        [cx - crimson_ring_r, cy - crimson_ring_r, cx + crimson_ring_r, cy + crimson_ring_r],
        outline=CRIMSON,
        width=crimson_w,
    )
    dot_r = radius * 0.055
    draw.ellipse(
        [cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r],
        fill=CRIMSON,
    )


def draw_letter(draw: ImageDraw.ImageDraw, ch: str, x: float, y: float, w: float, h: float, t: float) -> None:
    """Draws clean, sharp geometric uppercase letters for 'SHINOBI' without relying on system fonts."""
    t = max(2.0, t)
    x0, y0, x1, y1 = x, y, x + w, y + h
    ym = y + h * 0.5
    if ch == "S":
        draw.rectangle([x0, y0, x1, y0 + t], fill=SILVER)
        draw.rectangle([x0, y0, x0 + t, ym + t * 0.5], fill=SILVER)
        draw.rectangle([x0, ym - t * 0.5, x1, ym + t * 0.5], fill=SILVER)
        draw.rectangle([x1 - t, ym - t * 0.5, x1, y1], fill=SILVER)
        draw.rectangle([x0, y1 - t, x1, y1], fill=SILVER)
    elif ch == "H":
        draw.rectangle([x0, y0, x0 + t, y1], fill=SILVER)
        draw.rectangle([x1 - t, y0, x1, y1], fill=SILVER)
        draw.rectangle([x0, ym - t * 0.5, x1, ym + t * 0.5], fill=SILVER)
    elif ch == "I":
        cx = x + w * 0.5
        draw.rectangle([cx - t * 0.5, y0, cx + t * 0.5, y1], fill=SILVER)
    elif ch == "N":
        draw.rectangle([x0, y0, x0 + t, y1], fill=SILVER)
        draw.rectangle([x1 - t, y0, x1, y1], fill=SILVER)
        draw.polygon(
            [(x0, y0), (x0 + t, y0), (x1, y1), (x1 - t, y1)],
            fill=SILVER,
        )
    elif ch == "O":
        draw.rectangle([x0, y0, x1, y0 + t], fill=SILVER)
        draw.rectangle([x0, y1 - t, x1, y1], fill=SILVER)
        draw.rectangle([x0, y0, x0 + t, y1], fill=SILVER)
        draw.rectangle([x1 - t, y0, x1, y1], fill=SILVER)
    elif ch == "B":
        # Geometric sharp B with subtle right-edge indent
        draw.rectangle([x0, y0, x0 + t, y1], fill=SILVER)
        draw.rectangle([x0, y0, x1 - t * 0.4, y0 + t], fill=SILVER)
        draw.rectangle([x0, ym - t * 0.5, x1 - t * 0.2, ym + t * 0.5], fill=SILVER)
        draw.rectangle([x0, y1 - t, x1 - t * 0.2, y1], fill=SILVER)
        draw.rectangle([x1 - t * 1.15, y0, x1 - t * 0.15, ym + t * 0.1], fill=SILVER)
        draw.rectangle([x1 - t, ym - t * 0.1, x1, y1], fill=SILVER)


def generate_pack_icon() -> Image.Image:
    size = 512 * SS
    img = Image.new("RGBA", (size, size), BG_DARK)
    draw = ImageDraw.Draw(img)

    pad = int(size * 0.05)
    radius = int(size * 0.14)
    draw.rounded_rectangle(
        [pad, pad, size - pad, size - pad],
        radius=radius,
        fill=BG_PANEL,
        outline=BORDER_SUBTLE,
        width=max(2, int(size * 0.008)),
    )

    draw_emblem(draw, size * 0.5, size * 0.5, size * 0.34)
    return img.resize((512, 512), Image.Resampling.LANCZOS)


def generate_banner() -> Image.Image:
    w, h = 1024 * SS, 256 * SS
    img = Image.new("RGBA", (w, h), BG_DARK)
    draw = ImageDraw.Draw(img)

    # Safe-padded inner panel
    pad_x = int(w * 0.025)
    pad_y = int(h * 0.08)
    draw.rounded_rectangle(
        [pad_x, pad_y, w - pad_x, h - pad_y],
        radius=int(h * 0.10),
        fill=BG_PANEL,
        outline=BORDER_SUBTLE,
        width=max(2, int(h * 0.012)),
    )

    # Left minimalist emblem
    emblem_cx = w * 0.175
    emblem_cy = h * 0.50
    emblem_r = h * 0.30
    draw_emblem(draw, emblem_cx, emblem_cy, emblem_r)

    # Subtle vertical divider
    div_x = w * 0.295
    draw.line(
        [(div_x, h * 0.26), (div_x, h * 0.74)],
        fill=BORDER_SUBTLE,
        width=max(2, int(h * 0.010)),
    )

    # Wide-tracked geometric "SHINOBI" wordmark on the right
    word = "SHINOBI"
    letter_h = h * 0.30
    stroke = letter_h * 0.145
    letter_widths = {
        "S": letter_h * 0.68,
        "H": letter_h * 0.72,
        "I": letter_h * 0.24,
        "N": letter_h * 0.74,
        "O": letter_h * 0.74,
        "B": letter_h * 0.70,
    }
    tracking = letter_h * 0.34
    total_w = sum(letter_widths[c] for c in word) + tracking * (len(word) - 1)

    right_area_start = w * 0.335
    right_area_end = w * 0.945
    start_x = right_area_start + (right_area_end - right_area_start - total_w) * 0.5
    text_y = h * 0.31

    cursor = start_x
    for ch in word:
        lw = letter_widths[ch]
        draw_letter(draw, ch, cursor, text_y, lw, letter_h, stroke)
        cursor += lw + tracking

    # Thin crimson accent underline beneath wordmark
    underline_y = text_y + letter_h + h * 0.095
    accent_w = total_w * 0.26
    draw.rectangle(
        [start_x, underline_y, start_x + accent_w, underline_y + max(2, int(h * 0.016))],
        fill=CRIMSON,
    )
    draw.rectangle(
        [start_x + accent_w + h * 0.04, underline_y + max(1, int(h * 0.004)),
         start_x + total_w, underline_y + max(2, int(h * 0.012))],
        fill=BORDER_SUBTLE,
    )

    return img.resize((1024, 256), Image.Resampling.LANCZOS)


def main() -> None:
    pack_path = RESOURCES_DIR / "pack.png"
    logo_path = RESOURCES_DIR / "shinobi_logo.png"

    pack_img = generate_pack_icon()
    pack_img.save(pack_path, format="PNG", optimize=True)
    print(f"Generated {pack_path.relative_to(REPO_ROOT)}: {pack_img.size} {pack_img.mode}")

    banner_img = generate_banner()
    banner_img.save(logo_path, format="PNG", optimize=True)
    print(f"Generated {logo_path.relative_to(REPO_ROOT)}: {banner_img.size} {banner_img.mode}")


if __name__ == "__main__":
    main()
