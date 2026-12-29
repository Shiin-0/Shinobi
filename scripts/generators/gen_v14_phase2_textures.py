#!/usr/bin/env python3
"""
Generate crisp high-resolution RGBA textures for Shinobi v1.4 Phase 2 jutsus:
  1. assets/shinobi/textures/entity/wood_golem_armor.png (128x128)
     - Rich dark cedar/oak bark grain (#3B2314, #5A3720, #7B5030), moss recesses
       (#366334), and sharp luminous jade-emerald chakra veins/eyes (#59FFA8 / #1BC47D).
  2. assets/shinobi/textures/entity/jutsu/four_violet_flames.png (256x256)
     - Dark amethyst-obsidian pillar stonework (#180A2B, #2C124D), vibrant violet/magenta
       flame bands (#9D4EDD, #C77DFF, #F3D9FF), and crisp geometric Uzumaki seal runes.

Uses only Python stdlib (math, struct, zlib).
"""

from pathlib import Path
import math
import struct
import zlib

REPO_ROOT = Path(__file__).resolve().parents[2]
ENTITY_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "textures" / "entity"
JUTSU_DIR = ENTITY_DIR / "jutsu"


def write_png(path: Path, width: int, height: int, rgba_bytes: bytearray) -> None:
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)
        raw.extend(rgba_bytes[y * stride:(y + 1) * stride])

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def clamp01(v: float) -> float:
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def smoothstep(e0: float, e1: float, x: float) -> float:
    t = clamp01((x - e0) / (e1 - e0))
    return t * t * (3.0 - 2.0 * t)


def set_px(buf: bytearray, w: int, x: int, y: int, r: float, g: float, b: float, a: float) -> None:
    i = (y * w + x) * 4
    buf[i] = int(clamp01(r) * 255.0 + 0.5)
    buf[i + 1] = int(clamp01(g) * 255.0 + 0.5)
    buf[i + 2] = int(clamp01(b) * 255.0 + 0.5)
    buf[i + 3] = int(clamp01(a) * 255.0 + 0.5)


def generate_wood_golem_texture() -> Path:
    size = 128
    buf = bytearray(size * size * 4)

    for y in range(size):
        v = y / (size - 1)
        for x in range(size):
            u = x / (size - 1)

            # Vertical organic bark grain using deterministic layered harmonics
            grain = (
                0.50
                + 0.24 * math.sin(u * 46.0 + math.sin(v * 14.0) * 1.4)
                + 0.14 * math.sin(u * 108.0 + v * 12.0)
                + 0.12 * math.cos(v * 28.0 + math.sin(u * 22.0))
            )
            grain = clamp01(grain)

            # Dark cedar -> medium oak -> warm highlight
            r = 0.23 + grain * 0.25
            g = 0.14 + grain * 0.17
            b = 0.08 + grain * 0.11

            # Subtle moss crevices along low grain valleys
            moss = clamp01((0.32 - grain) * 3.0) * (0.45 + 0.55 * math.sin(v * 19.0 + u * 11.0))
            if moss > 0.05:
                r = r * (1.0 - moss * 0.55) + 0.21 * moss * 0.55
                g = g * (1.0 - moss * 0.55) + 0.39 * moss * 0.55
                b = b * (1.0 - moss * 0.55) + 0.20 * moss * 0.55

            # Carved armor seam bevel lines
            seam_x = min((u * 8.0) % 1.0, 1.0 - (u * 8.0) % 1.0)
            seam_y = min((v * 8.0) % 1.0, 1.0 - (v * 8.0) % 1.0)
            if seam_x < 0.04 or seam_y < 0.04:
                r *= 0.62
                g *= 0.62
                b *= 0.62

            # Glowing jade-emerald chakra veins running diagonally & along core strips
            vein_wave = abs(math.sin((u * 6.0 + math.sin(v * 9.0) * 0.35) * math.pi))
            if vein_wave < 0.095 and (0.12 <= v <= 0.88):
                glow = 1.0 - smoothstep(0.025, 0.095, vein_wave)
                r = r * (1.0 - glow) + 0.35 * glow
                g = g * (1.0 - glow) + 1.00 * glow
                b = b * (1.0 - glow) + 0.66 * glow

            # Upper-left region reserved for bright jade golem eyes/core crest
            if 0.05 <= u <= 0.25 and 0.05 <= v <= 0.20:
                eye_d = math.hypot((u - 0.15) / 0.08, (v - 0.125) / 0.055)
                if eye_d < 1.0:
                    eg = 1.0 - smoothstep(0.35, 1.0, eye_d)
                    r = r * (1.0 - eg) + 0.35 * eg
                    g = g * (1.0 - eg) + 1.00 * eg
                    b = b * (1.0 - eg) + 0.66 * eg

            set_px(buf, size, x, y, r, g, b, 0.96)

    out = ENTITY_DIR / "wood_golem_armor.png"
    write_png(out, size, size, buf)
    return out


def generate_four_violet_flames_texture() -> Path:
    size = 256
    buf = bytearray(size * size * 4)

    for y in range(size):
        v = y / (size - 1)
        for x in range(size):
            u = x / (size - 1)

            # Quadrant/strip layout: crisp translucent amethyst barrier + runic lines
            # Base dark amethyst stone/energy tone
            swirl = 0.5 + 0.5 * math.sin(u * 26.0 + math.sin(v * 18.0) * 1.8)
            flame = 0.5 + 0.5 * math.cos(v * 34.0 - math.sin(u * 20.0) * 1.2)

            r = 0.17 + 0.44 * swirl * 0.65 + 0.22 * flame
            g = 0.07 + 0.24 * swirl * 0.55 + 0.18 * flame
            b = 0.30 + 0.55 * swirl * 0.72 + 0.28 * flame
            a = 0.58 + 0.22 * flame

            # Border & runic lattice bands (vibrant magenta/violet edge highlights)
            edge_u = min(u, 1.0 - u)
            edge_v = min(v, 1.0 - v)
            if edge_u < 0.055 or edge_v < 0.055:
                band = 1.0 - smoothstep(0.015, 0.055, min(edge_u, edge_v))
                r = r * (1.0 - band) + 0.95 * band
                g = g * (1.0 - band) + 0.85 * band
                b = b * (1.0 - band) + 1.00 * band
                a = max(a, 0.88)

            # Crisp geometric Uzumaki seal rings centered in the texture
            dx = (u - 0.5) * 2.0
            dy = (v - 0.5) * 2.0
            rad = math.hypot(dx, dy)
            theta = math.atan2(dy, dx)
            for ring_r in (0.34, 0.62, 0.84):
                dr = abs(rad - ring_r)
                if dr < 0.032:
                    cov = 1.0 - smoothstep(0.010, 0.032, dr)
                    r = r * (1.0 - cov) + 0.78 * cov
                    g = g * (1.0 - cov) + 0.49 * cov
                    b = b * (1.0 - cov) + 1.00 * cov
                    a = max(a, 0.92 * cov + a * (1.0 - cov))

            # Spiral rune arms inside the center seal
            if 0.08 <= rad <= 0.60:
                sp = abs(math.sin(theta * 2.0 + rad * 10.5))
                if sp < 0.16:
                    cov = 1.0 - smoothstep(0.04, 0.16, sp)
                    r = r * (1.0 - cov * 0.85) + 0.95 * cov * 0.85
                    g = g * (1.0 - cov * 0.85) + 0.85 * cov * 0.85
                    b = b * (1.0 - cov * 0.85) + 1.00 * cov * 0.85
                    a = max(a, 0.85 * cov)

            set_px(buf, size, x, y, r, g, b, a)

    out = JUTSU_DIR / "four_violet_flames.png"
    write_png(out, size, size, buf)
    return out


def main() -> None:
    p1 = generate_wood_golem_texture()
    p2 = generate_four_violet_flames_texture()
    print(f"Generated: {p1.relative_to(REPO_ROOT)} (128x128)")
    print(f"Generated: {p2.relative_to(REPO_ROOT)} (256x256)")


if __name__ == "__main__":
    main()
