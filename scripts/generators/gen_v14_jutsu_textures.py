#!/usr/bin/env python3
"""
Generate high-resolution geometric RGBA textures for Shinobi v1.4 Phase 1 jutsus:
  1. assets/shinobi/textures/entity/jutsu/eight_trigrams_bagua.png (256x256)
     - Crisp concentric Bagua rings, 8 symmetric trigram blocks (broken/solid bars),
       radial dividers, and luminous cyan-white chakra core (#E8FFFF / #5EE7FF / #1D9BF0).
  2. assets/shinobi/textures/entity/jutsu/shadow_sewing_needle.png (64x64)
     - Deep matte ink-black core (#09090F), razor-sharp bevel shading, and subtle
       indigo/violet chakra edge highlights (#4C2E85 / #7C4DFF).

Uses only Python stdlib (math, struct, zlib) so it runs identically in any environment.
"""

from pathlib import Path
import math
import struct
import zlib

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "textures" / "entity" / "jutsu"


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


def smoothstep(edge0: float, edge1: float, x: float) -> float:
    t = clamp01((x - edge0) / (edge1 - edge0))
    return t * t * (3.0 - 2.0 * t)


def blend_pixel(buf: bytearray, w: int, x: int, y: int, r: float, g: float, b: float, a: float) -> None:
    idx = (y * w + x) * 4
    sr, sg, sb, sa = r, g, b, clamp01(a)
    dr = buf[idx] / 255.0
    dg = buf[idx + 1] / 255.0
    db = buf[idx + 2] / 255.0
    da = buf[idx + 3] / 255.0

    out_a = sa + da * (1.0 - sa)
    if out_a > 1e-6:
        out_r = (sr * sa + dr * da * (1.0 - sa)) / out_a
        out_g = (sg * sa + dg * da * (1.0 - sa)) / out_a
        out_b = (sb * sa + db * da * (1.0 - sa)) / out_a
    else:
        out_r = out_g = out_b = 0.0

    buf[idx] = int(clamp01(out_r) * 255.0 + 0.5)
    buf[idx + 1] = int(clamp01(out_g) * 255.0 + 0.5)
    buf[idx + 2] = int(clamp01(out_b) * 255.0 + 0.5)
    buf[idx + 3] = int(clamp01(out_a) * 255.0 + 0.5)


def generate_bagua_texture() -> Path:
    size = 256
    buf = bytearray(size * size * 4)
    cx = (size - 1) * 0.5
    cy = (size - 1) * 0.5
    max_r = size * 0.485

    # Eight Bagua trigram patterns (inner -> outer: True = solid, False = broken)
    trigrams = [
        (True, True, True),
        (False, False, False),
        (True, False, False),
        (False, True, True),
        (False, True, False),
        (True, False, True),
        (False, False, True),
        (True, True, False),
    ]

    for y in range(size):
        for x in range(size):
            dx = (x - cx) / max_r
            dy = (y - cy) / max_r
            r = math.hypot(dx, dy)
            theta = math.atan2(dy, dx)
            if theta < 0.0:
                theta += 2.0 * math.pi

            # Soft radial chakra field backing inside outer ring
            if r <= 0.99:
                field = (1.0 - smoothstep(0.0, 0.99, r)) * 0.24
                blend_pixel(buf, size, x, y, 0.11, 0.61, 0.94, field)

            # Concentric crisp rings: outer double border, mid trigram bounds, inner core ring
            for ring_r, half_w, col, alpha in (
                (0.955, 0.022, (0.91, 1.00, 1.00), 0.98),
                (0.900, 0.011, (0.37, 0.91, 1.00), 0.90),
                (0.840, 0.012, (0.11, 0.61, 0.94), 0.85),
                (0.560, 0.015, (0.91, 1.00, 1.00), 0.95),
                (0.505, 0.010, (0.37, 0.91, 1.00), 0.82),
                (0.295, 0.016, (0.91, 1.00, 1.00), 0.96),
                (0.235, 0.009, (0.37, 0.91, 1.00), 0.80),
            ):
                dist = abs(r - ring_r)
                if dist < half_w + 0.012:
                    cov = 1.0 - smoothstep(half_w * 0.55, half_w + 0.012, dist)
                    blend_pixel(buf, size, x, y, col[0], col[1], col[2], cov * alpha)

            # 8 radial trigram dividers (thin geometric spokes)
            sector_angle = (2.0 * math.pi) / 8.0
            rel_ang = (theta + sector_angle * 0.5) % sector_angle
            edge_dist_rad = min(rel_ang, sector_angle - rel_ang) * r
            if 0.29 <= r <= 0.95 and edge_dist_rad < 0.016:
                cov = 1.0 - smoothstep(0.005, 0.016, edge_dist_rad)
                blend_pixel(buf, size, x, y, 0.72, 0.96, 1.00, cov * 0.82)

            # 8 Bagua trigram bar stacks between r=0.605 and r=0.795
            sector_idx = int(((theta + sector_angle * 0.5) % (2.0 * math.pi)) / sector_angle) % 8
            sector_center = sector_idx * sector_angle
            d_ang = math.atan2(math.sin(theta - sector_center), math.cos(theta - sector_center))
            tang = d_ang * r  # local tangential distance

            if 0.585 <= r <= 0.825 and abs(tang) <= 0.165:
                pattern = trigrams[sector_idx]
                for bar_idx, is_solid in enumerate(pattern):
                    bar_r = 0.625 + bar_idx * 0.075
                    dr_bar = abs(r - bar_r)
                    if dr_bar <= 0.025:
                        gap_ok = True if is_solid else abs(tang) >= 0.028
                        if gap_ok and abs(tang) <= 0.145:
                            edge_r = 1.0 - smoothstep(0.016, 0.025, dr_bar)
                            edge_t = 1.0 - smoothstep(0.130, 0.145, abs(tang))
                            cov = edge_r * edge_t
                            if not is_solid:
                                cov *= smoothstep(0.022, 0.036, abs(tang))
                            blend_pixel(buf, size, x, y, 0.92, 1.00, 1.00, cov * 0.98)

            # Bright center chakra core seal
            if r <= 0.21:
                core_glow = (1.0 - smoothstep(0.0, 0.21, r))
                blend_pixel(buf, size, x, y, 0.91, 1.00, 1.00, core_glow * 0.95)
                if r <= 0.11:
                    blend_pixel(buf, size, x, y, 1.0, 1.0, 1.0, (1.0 - smoothstep(0.0, 0.11, r)) * 0.95)

            # Yin-yang style inner swirl arcs inside r=[0.14, 0.28]
            if 0.13 <= r <= 0.27:
                swirl = math.sin(theta * 2.0 + r * 14.0)
                if swirl > 0.55:
                    blend_pixel(buf, size, x, y, 0.37, 0.91, 1.00, (swirl - 0.55) / 0.45 * 0.72)

            # Subtle outer halo fade so edges never clip hard
            if r > 0.96:
                halo = (1.0 - smoothstep(0.96, 1.02, r)) * 0.35
                blend_pixel(buf, size, x, y, 0.11, 0.61, 0.94, halo)

    out_path = OUT_DIR / "eight_trigrams_bagua.png"
    write_png(out_path, size, size, buf)
    return out_path


def generate_shadow_needle_texture() -> Path:
    size = 64
    buf = bytearray(size * size * 4)

    for y in range(size):
        v = y / (size - 1)
        for x in range(size):
            u = x / (size - 1)
            edge_dist = min(u, 1.0 - u)

            # Deep matte ink-black shadow core (#09090F)
            r = 0.035
            g = 0.035
            b = 0.059
            a = 0.98

            # Razor bevel shading along centerline
            spine = 1.0 - smoothstep(0.0, 0.18, abs(u - 0.5))
            r += spine * 0.06
            g += spine * 0.05
            b += spine * 0.11

            # Subtle dark violet/indigo chakra edge accent (#4C2E85 -> #7C4DFF)
            if edge_dist < 0.20:
                rim = 1.0 - smoothstep(0.02, 0.20, edge_dist)
                pulse = 0.65 + 0.35 * math.sin(v * math.pi * 6.0)
                r = r * (1.0 - rim * 0.7) + 0.486 * rim * 0.7 * pulse
                g = g * (1.0 - rim * 0.7) + 0.302 * rim * 0.7 * pulse
                b = b * (1.0 - rim * 0.7) + 1.000 * rim * 0.7 * pulse

            # Tip brightening toward top edge for crisp piercing read
            tip = smoothstep(0.70, 1.0, v)
            r += tip * 0.22
            g += tip * 0.12
            b += tip * 0.36

            blend_pixel(buf, size, x, y, r, g, b, a)

    out_path = OUT_DIR / "shadow_sewing_needle.png"
    write_png(out_path, size, size, buf)
    return out_path


def main() -> None:
    p1 = generate_bagua_texture()
    p2 = generate_shadow_needle_texture()
    print(f"Generated: {p1.relative_to(REPO_ROOT)} (256x256)")
    print(f"Generated: {p2.relative_to(REPO_ROOT)} (64x64)")


if __name__ == "__main__":
    main()
