#!/usr/bin/env python3
"""
Generate crisp 256x256 RGBA texture for Shinobi v1.4 Phase 3 jutsu:
  - assets/shinobi/textures/entity/jutsu/bracken_dance.png (256x256)
    Organic ivory bone striations (#F4F0E6, #D8CFBE, #9C9282) with crisp ridge
    shading and dark crimson marrow/crack accents (#7A1E2A) near the base.

Uses only Python stdlib (math, struct, zlib).
"""

from pathlib import Path
import math
import struct
import zlib

REPO_ROOT = Path(__file__).resolve().parents[2]
JUTSU_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "textures" / "entity" / "jutsu"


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


def generate_bracken_dance_texture() -> Path:
    size = 256
    buf = bytearray(size * size * 4)

    for y in range(size):
        v = y / (size - 1)  # 0 = tip/top, 1 = base/bottom
        for x in range(size):
            u = x / (size - 1)

            # Vertical fibrous ivory bone striations + subtle growth ridges
            grain = (
                0.52
                + 0.20 * math.sin(u * 68.0 + math.sin(v * 18.0) * 1.1)
                + 0.14 * math.cos(u * 140.0 + v * 10.0)
                + 0.14 * math.sin(v * 42.0 + math.cos(u * 26.0))
            )
            grain = clamp01(grain)

            # Edge bevel highlights for crisp faceted spire silhouette
            center_dist = abs((u * 2.0) - 1.0)
            ridge = 1.0 - smoothstep(0.02, 0.24, abs(center_dist - 0.08))
            shade = clamp01(0.58 + 0.34 * grain + 0.16 * ridge - 0.24 * center_dist)

            # Ivory bone palette (#F4F0E6 -> #D8CFBE -> #9C9282)
            r = 0.61 + shade * 0.35
            g = 0.57 + shade * 0.37
            b = 0.51 + shade * 0.39

            # Subtle marrow/crack veins concentrated near base
            marrow_zone = smoothstep(0.58, 0.96, v)
            crack_wave = abs(math.sin(u * 34.0 + v * 22.0 + math.sin(u * 12.0) * 1.8))
            crack = (1.0 - smoothstep(0.02, 0.11, crack_wave)) * marrow_zone
            # Dark crimson marrow accent (#7A1E2A)
            r = r * (1.0 - crack * 0.70) + 0.48 * (crack * 0.70)
            g = g * (1.0 - crack * 0.82) + 0.12 * (crack * 0.82)
            b = b * (1.0 - crack * 0.76) + 0.16 * (crack * 0.76)

            # Fine base ground-fracture darkening
            base_dark = smoothstep(0.84, 1.0, v) * 0.32
            r *= 1.0 - base_dark
            g *= 1.0 - base_dark
            b *= 1.0 - base_dark

            set_px(buf, size, x, y, r, g, b, 1.0)

    out = JUTSU_DIR / "bracken_dance.png"
    write_png(out, size, size, buf)
    return out


def main() -> None:
    p1 = generate_bracken_dance_texture()
    print(f"Generated: {p1.relative_to(REPO_ROOT)} ({p1.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
