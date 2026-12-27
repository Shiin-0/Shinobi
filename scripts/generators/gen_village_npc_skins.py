#!/usr/bin/env python3
"""
Deterministic 64x64 Minecraft humanoid skin generator for the five Great Shinobi Villages.

Produces 21 PNGs under src/main/resources/assets/shinobi/textures/entity/mob/:
  - 5x <village>_villager.png         (daily tunic / civilian & supplier base)
  - 5x <village>_villager_artisan.png (apron, tool-belt, sash & craftsman details)
  - 5x <village>_ninja.png            (Chunin patrol vest, village headband & wraps)
  - 5x <village>_ninja_jonin.png      (Jonin high-collar vest, shoulder guards & emblem)
  - 1x village_ninja.png              (refreshed generic guard fallback)
"""

from pathlib import Path
from PIL import Image

OUT_DIR = Path("src/main/resources/assets/shinobi/textures/entity/mob")


def hex_rgba(h: str, a: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c: tuple[int, int, int, int], factor: float) -> tuple[int, int, int, int]:
    return (
        max(0, min(255, int(round(c[0] * factor)))),
        max(0, min(255, int(round(c[1] * factor)))),
        max(0, min(255, int(round(c[2] * factor)))),
        c[3],
    )


def rect(img: Image.Image, x: int, y: int, w: int, h: int, color: tuple[int, int, int, int]) -> None:
    for dy in range(h):
        for dx in range(w):
            img.putpixel((x + dx, y + dy), color)


def fill_box(img: Image.Image, x: int, y: int, w: int, h: int, d: int,
             base: tuple[int, int, int, int]) -> None:
    """Fills a standard Minecraft UV box with subtle directional shading."""
    top = shade(base, 1.12)
    bottom = shade(base, 0.72)
    front = base
    back = shade(base, 0.88)
    right = shade(base, 0.82)
    left = shade(base, 0.94)
    rect(img, x + d, y, w, d, top)
    rect(img, x + d + w, y, w, d, bottom)
    rect(img, x, y + d, d, h, right)
    rect(img, x + d, y + d, w, h, front)
    rect(img, x + d + w, y + d, d, h, left)
    rect(img, x + d + w + d, y + d, w, h, back)


def noise_shade(img: Image.Image, x: int, y: int, w: int, h: int, seed: int) -> None:
    """Adds subtle pixel-art fabric/shading variation inside a UV rectangle."""
    for dy in range(h):
        for dx in range(w):
            r, g, b, a = img.getpixel((x + dx, y + dy))
            if a == 0:
                continue
            v = ((dx * 37 + dy * 17 + seed * 13) % 7) - 3
            if v != 0:
                delta = v * 3
                img.putpixel((x + dx, y + dy), (
                    max(0, min(255, r + delta)),
                    max(0, min(255, g + delta)),
                    max(0, min(255, b + delta)),
                    a,
                ))


PALETTES = {
    "konoha": {
        "skin": hex_rgba("#E8BE9E"),
        "hair": hex_rgba("#2B2320"),
        "eyes": hex_rgba("#1E293B"),
        "vest": hex_rgba("#3D5B39"),
        "under": hex_rgba("#1E293B"),
        "accent": hex_rgba("#B91C1C"),
        "cloth": hex_rgba("#4A6B46"),
        "sash": hex_rgba("#854D0E"),
        "apron": hex_rgba("#D6C7A9"),
        "plate": hex_rgba("#CBD5E1"),
        "trim": hex_rgba("#F59E0B"),
        "sandal": hex_rgba("#1F2937"),
        "wrap": hex_rgba("#E2E8F0"),
        "seed": 11,
    },
    "suna": {
        "skin": hex_rgba("#D9A87E"),
        "hair": hex_rgba("#3B281E"),
        "eyes": hex_rgba("#3F2E21"),
        "vest": hex_rgba("#8A734C"),
        "under": hex_rgba("#3D3528"),
        "accent": hex_rgba("#B45309"),
        "cloth": hex_rgba("#C2A878"),
        "sash": hex_rgba("#9A3412"),
        "apron": hex_rgba("#E7D8B8"),
        "plate": hex_rgba("#CBD5E1"),
        "trim": hex_rgba("#D97706"),
        "sandal": hex_rgba("#2C241B"),
        "wrap": hex_rgba("#EFE5CF"),
        "seed": 23,
    },
    "kiri": {
        "skin": hex_rgba("#E2C6B0"),
        "hair": hex_rgba("#1F2937"),
        "eyes": hex_rgba("#0F172A"),
        "vest": hex_rgba("#334E5E"),
        "under": hex_rgba("#1B2832"),
        "accent": hex_rgba("#38BDF8"),
        "cloth": hex_rgba("#4B6777"),
        "sash": hex_rgba("#0E7490"),
        "apron": hex_rgba("#CBD5E1"),
        "plate": hex_rgba("#B8C6D1"),
        "trim": hex_rgba("#67E8F9"),
        "sandal": hex_rgba("#111827"),
        "wrap": hex_rgba("#DCE6ED"),
        "seed": 37,
    },
    "kumo": {
        "skin": hex_rgba("#9C6F4D"),
        "hair": hex_rgba("#E2E8F0"),
        "eyes": hex_rgba("#1E1B4B"),
        "vest": hex_rgba("#CBD5E1"),
        "under": hex_rgba("#2A2E38"),
        "accent": hex_rgba("#EAB308"),
        "cloth": hex_rgba("#475569"),
        "sash": hex_rgba("#CA8A04"),
        "apron": hex_rgba("#F1F5F9"),
        "plate": hex_rgba("#D4DCE3"),
        "trim": hex_rgba("#FACC15"),
        "sandal": hex_rgba("#18181B"),
        "wrap": hex_rgba("#E5E7EB"),
        "seed": 53,
    },
    "iwa": {
        "skin": hex_rgba("#DFB493"),
        "hair": hex_rgba("#2D2118"),
        "eyes": hex_rgba("#27272A"),
        "vest": hex_rgba("#7F2F28"),
        "under": hex_rgba("#3C2F28"),
        "accent": hex_rgba("#A16207"),
        "cloth": hex_rgba("#6B4239"),
        "sash": hex_rgba("#57534E"),
        "apron": hex_rgba("#D6C2AA"),
        "plate": hex_rgba("#A8A29E"),
        "trim": hex_rgba("#D97706"),
        "sandal": hex_rgba("#292524"),
        "wrap": hex_rgba("#D6D3D1"),
        "seed": 71,
    },
}


def paint_head_and_hair(img: Image.Image, p: dict, is_ninja: bool, is_jonin: bool) -> None:
    skin = p["skin"]
    hair = p["hair"]
    eyes = p["eyes"]
    fill_box(img, 0, 0, 8, 8, 8, skin)
    noise_shade(img, 8, 8, 8, 8, p["seed"])

    # Hair crown & sides
    rect(img, 8, 0, 8, 8, hair)
    rect(img, 8, 8, 8, 2, hair)
    rect(img, 0, 8, 8, 5, hair)
    rect(img, 16, 8, 8, 5, hair)
    rect(img, 24, 8, 8, 7, hair)
    # Front bangs framing eyes
    rect(img, 8, 10, 1, 2, shade(hair, 0.85))
    rect(img, 15, 10, 1, 2, shade(hair, 0.85))
    rect(img, 11, 10, 2, 1, shade(hair, 1.15))

    # Crisp eyes & subtle brow / mouth
    rect(img, 9, 12, 2, 1, hex_rgba("#FFFFFF"))
    rect(img, 10, 12, 1, 1, eyes)
    rect(img, 13, 12, 2, 1, hex_rgba("#FFFFFF"))
    rect(img, 14, 12, 1, 1, eyes)
    rect(img, 9, 11, 2, 1, shade(hair, 0.78))
    rect(img, 13, 11, 2, 1, shade(hair, 0.78))
    rect(img, 11, 14, 2, 1, shade(skin, 0.82))

    # Second-layer hair depth / Jonin headband tails
    if is_ninja:
        band = p["accent"] if is_jonin else p["under"]
        plate = p["plate"]
        # Headband around hat layer
        rect(img, 32, 9, 32, 2, band)
        # Metal forehead plate with crisp highlight
        rect(img, 41, 9, 6, 2, plate)
        rect(img, 41, 9, 6, 1, shade(plate, 1.16))
        rect(img, 43, 9, 2, 2, shade(plate, 0.68))
        if is_jonin:
            # Small golden trim & back knot ribbon
            rect(img, 41, 11, 6, 1, p["trim"])
            rect(img, 58, 11, 2, 4, band)
            rect(img, 60, 12, 1, 3, shade(band, 0.85))


def paint_villager(p: dict, artisan: bool) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    paint_head_and_hair(img, p, is_ninja=False, is_jonin=False)

    cloth = p["cloth"]
    sash = p["sash"]
    under = p["under"]
    apron = p["apron"]
    skin = p["skin"]
    sandal = p["sandal"]

    # Torso tunic
    fill_box(img, 16, 16, 8, 12, 4, cloth)
    noise_shade(img, 20, 20, 8, 12, p["seed"] + 3)
    # Kimono collar V-neck
    rect(img, 22, 20, 4, 2, p["wrap"])
    rect(img, 23, 22, 2, 2, shade(skin, 0.96))
    # Waist sash
    rect(img, 16, 28, 24, 2, sash)
    rect(img, 23, 28, 2, 2, p["accent"])

    if artisan:
        # Craftsman apron on outer torso layer
        rect(img, 20, 23, 8, 9, apron)
        rect(img, 21, 21, 1, 2, shade(apron, 0.85))
        rect(img, 26, 21, 1, 2, shade(apron, 0.85))
        # Tool belt & pouch
        rect(img, 20, 28, 8, 1, hex_rgba("#5C3A21"))
        rect(img, 21, 29, 2, 2, hex_rgba("#784824"))
        rect(img, 25, 29, 2, 2, p["trim"])

    # Arms (right 40,16; left 32,48)
    for ax, ay in ((40, 16), (32, 48)):
        fill_box(img, ax, ay, 4, 12, 4, cloth)
        rect(img, ax, ay + 12, 16, 4, skin)
        rect(img, ax, ay + 11, 16, 1, shade(cloth, 0.78))
        noise_shade(img, ax + 4, ay + 4, 4, 8, p["seed"] + 9)

    # Legs (right 0,16; left 16,48)
    for lx, ly in ((0, 16), (16, 48)):
        fill_box(img, lx, ly, 4, 12, 4, under)
        rect(img, lx, ly + 13, 16, 3, sandal)
        rect(img, lx + 4, ly + 12, 4, 1, p["wrap"])

    return img


def paint_ninja(p: dict, jonin: bool) -> Image.Image:
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    paint_head_and_hair(img, p, is_ninja=True, is_jonin=jonin)

    vest = p["vest"]
    under = p["under"]
    accent = p["accent"]
    trim = p["trim"]
    skin = p["skin"]
    sandal = p["sandal"]
    wrap = p["wrap"]

    # Torso: dark under-shirt + flak vest
    fill_box(img, 16, 16, 8, 12, 4, under)
    rect(img, 20, 20, 8, 9, vest)
    rect(img, 32, 20, 8, 9, shade(vest, 0.90))
    rect(img, 16, 20, 4, 9, shade(vest, 0.84))
    rect(img, 28, 20, 4, 9, shade(vest, 0.94))
    # Chest pouches
    rect(img, 21, 24, 2, 3, shade(vest, 0.74))
    rect(img, 25, 24, 2, 3, shade(vest, 0.74))
    # Zipper / center seam
    rect(img, 23, 20, 2, 9, shade(under, 0.85))
    # Village back emblem
    rect(img, 35, 23, 2, 2, accent)
    rect(img, 34, 24, 1, 1, accent)
    rect(img, 37, 24, 1, 1, accent)
    # Waist belt & kunai pouch
    rect(img, 16, 29, 24, 1, hex_rgba("#3F2E21"))
    rect(img, 26, 29, 2, 2, wrap)

    if jonin:
        # High collar & layered shoulder guards on outer torso layer
        rect(img, 20, 36, 8, 1, trim)
        rect(img, 20, 37, 2, 2, shade(vest, 1.08))
        rect(img, 26, 37, 2, 2, shade(vest, 1.08))
        # Subtle gold sash trim at bottom of vest
        rect(img, 20, 44, 8, 1, trim)
        rect(img, 32, 44, 8, 1, shade(trim, 0.85))

    # Arms
    for ax, ay in ((40, 16), (32, 48)):
        fill_box(img, ax, ay, 4, 12, 4, under)
        if jonin:
            # Shoulder guard pad
            rect(img, ax, ay + 4, 16, 3, vest)
            rect(img, ax, ay + 6, 16, 1, accent)
        else:
            rect(img, ax, ay + 4, 16, 2, shade(under, 1.12))
        # Forearm bandage wraps + fingerless gloves
        rect(img, ax, ay + 10, 16, 3, wrap)
        rect(img, ax, ay + 13, 16, 3, shade(skin, 0.96))
        rect(img, ax, ay + 13, 16, 1, hex_rgba("#1F2937"))

    # Legs
    for lx, ly in ((0, 16), (16, 48)):
        fill_box(img, lx, ly, 4, 12, 4, under)
        # Shinobi thigh strap & bandage wrap
        rect(img, lx, ly + 6, 16, 2, wrap)
        if jonin:
            rect(img, lx + 4, ly + 7, 2, 1, accent)
        rect(img, lx, ly + 11, 16, 2, wrap)
        # Open-toed shinobi sandals
        rect(img, lx, ly + 13, 16, 3, sandal)
        rect(img, lx + 5, ly + 15, 2, 1, skin)

    return img


def paint_sensei(p: dict) -> Image.Image:
    """Senior village Sensei skin with layered master coat, shoulder armor, sash, and distinctive headband."""
    img = paint_ninja(p, jonin=True)
    vest = p["vest"]
    under = p["under"]
    accent = p["accent"]
    trim = p["trim"]
    plate = p["plate"]

    # Distinguished silver/dark-tinted forehead band with brighter master trim
    rect(img, 32, 9, 32, 2, shade(under, 0.85))
    rect(img, 41, 9, 6, 2, shade(plate, 1.12))
    rect(img, 43, 9, 2, 2, shade(accent, 1.05))
    rect(img, 41, 11, 6, 1, trim)

    # Long master haori trim & chest emblem on torso
    rect(img, 20, 20, 8, 1, trim)
    rect(img, 20, 29, 8, 2, shade(vest, 0.92))
    rect(img, 20, 30, 8, 1, trim)
    rect(img, 32, 29, 8, 2, shade(vest, 0.86))
    rect(img, 32, 30, 8, 1, trim)
    # Prominent back master crest
    rect(img, 34, 22, 4, 4, accent)
    rect(img, 35, 23, 2, 2, trim)

    # Outer-layer scarf / high collar
    rect(img, 20, 36, 8, 2, accent)
    rect(img, 21, 38, 6, 1, trim)
    return img


def paint_sensei_spawn_egg() -> Image.Image:
    """16x16 spawn egg icon matching Shinobi's clean dark-gold Sensei palette."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    base = hex_rgba("#2E4A36")
    dark = hex_rgba("#1C2D21")
    gold = hex_rgba("#F59E0B")
    cream = hex_rgba("#E2E8F0")
    spots = hex_rgba("#B91C1C")
    rows = [
        (6, 10, 2),
        (5, 11, 3),
        (4, 12, 4),
        (4, 12, 5),
        (3, 13, 6),
        (3, 13, 7),
        (3, 13, 8),
        (3, 13, 9),
        (3, 13, 10),
        (3, 13, 11),
        (4, 12, 12),
        (5, 11, 13),
        (6, 10, 14),
    ]
    for x0, x1, y in rows:
        for x in range(x0, x1):
            c = dark if (x == x0 or x == x1 - 1 or y == 14) else base
            if x == x0 + 1 and y in (5, 6, 7):
                c = cream
            img.putpixel((x, y), c)
    # Master headband band & emblem spots
    for x in range(4, 12):
        img.putpixel((x, 7), gold if x in (7, 8) else hex_rgba("#1E293B"))
    for (sx, sy) in ((6, 10), (9, 9), (10, 11), (6, 12), (8, 12)):
        img.putpixel((sx, sy), spots)
    return img.resize((64, 64), Image.Resampling.NEAREST)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    egg_dir = Path("src/main/resources/assets/shinobi/textures/item")
    egg_dir.mkdir(parents=True, exist_ok=True)
    generated = 0
    for village, palette in PALETTES.items():
        targets = [
            (f"{village}_villager.png", paint_villager(palette, artisan=False)),
            (f"{village}_villager_artisan.png", paint_villager(palette, artisan=True)),
            (f"{village}_ninja.png", paint_ninja(palette, jonin=False)),
            (f"{village}_ninja_jonin.png", paint_ninja(palette, jonin=True)),
            (f"{village}_sensei.png", paint_sensei(palette)),
        ]
        for filename, image in targets:
            image.save(OUT_DIR / filename, "PNG")
            generated += 1

    # Generic fallback ninja texture matches Konoha Chunin style
    paint_ninja(PALETTES["konoha"], jonin=False).save(OUT_DIR / "village_ninja.png", "PNG")
    generated += 1
    paint_sensei_spawn_egg().save(egg_dir / "village_sensei_spawn_egg.png", "PNG")
    print(f"Generated {generated} 64x64 village NPC skins in {OUT_DIR} and village_sensei_spawn_egg.png")


if __name__ == "__main__":
    main()
