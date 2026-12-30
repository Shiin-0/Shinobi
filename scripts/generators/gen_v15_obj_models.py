#!/usr/bin/env python3
"""
Generates a single-piece sleek dark obsidian-metallic OBJ model for chakra_receiver_rod:
- assets/shinobi/models/item/weapons/chakra_receiver_rod.obj
- assets/shinobi/models/item/weapons/chakra_receiver_rod.mtl
- assets/shinobi/textures/item/weapons/chakra_receiver_rod_3d.png (64x64 RGBA)
"""
import math
import os
import struct
import zlib

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MODELS_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/models/item/weapons")
TEX_DIR = os.path.join(REPO_ROOT, "src/main/resources/assets/shinobi/textures/item/weapons")


def write_png(path: str, w: int, h: int, rows: list[bytearray]) -> None:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    raw = bytearray()
    for row in rows:
        raw.append(0)
        raw.extend(row)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print(f"Wrote {os.path.relpath(path, REPO_ROOT)} ({w}x{h})")


def gen_texture() -> None:
    w, h = 64, 64
    rows = []
    for y in range(h):
        row = bytearray()
        v = y / float(h - 1)
        for x in range(w):
            u = x / float(w - 1)
            # Subtle brushed dark obsidian-metallic gradient with a crisp dark violet-crimson grip seam
            brushed = math.sin(u * math.pi * 6.0) * 6.0
            if 0.24 <= v <= 0.30:
                # Grip ring accent (very subtle dark crimson-violet)
                r, g, b = 88, 28, 72
            elif v < 0.24:
                # Matte dark grip
                r = int(max(12, min(255, 24 + brushed * 0.5)))
                g = int(max(12, min(255, 22 + brushed * 0.5)))
                b = int(max(16, min(255, 30 + brushed * 0.6)))
            else:
                # Sleek dark gunmetal-obsidian shaft & sharp tip sheen
                tip_sheen = max(0.0, (v - 0.72) / 0.28) * 32.0
                r = int(max(18, min(255, 34 + brushed + tip_sheen)))
                g = int(max(18, min(255, 32 + brushed + tip_sheen)))
                b = int(max(24, min(255, 44 + brushed + tip_sheen * 1.1)))
            row.extend((r, g, b, 255))
        rows.append(row)
    write_png(os.path.join(TEX_DIR, "chakra_receiver_rod_3d.png"), w, h, rows)


def gen_obj_and_mtl() -> None:
    os.makedirs(MODELS_DIR, exist_ok=True)
    mtl_path = os.path.join(MODELS_DIR, "chakra_receiver_rod.mtl")
    with open(mtl_path, "w", encoding="utf-8") as f:
        f.write("# Single-piece Chakra Receiver Rod material\n")
        f.write("newmtl chakra_receiver_rod_mat\n")
        f.write("Ka 1.000 1.000 1.000\n")
        f.write("Kd 1.000 1.000 1.000\n")
        f.write("Ks 0.250 0.250 0.300\n")
        f.write("Ns 32.0\n")
        f.write("d 1.0\n")
        f.write("illum 2\n")
        f.write("map_Kd shinobi:item/weapons/chakra_receiver_rod_3d\n")
    print(f"Wrote {os.path.relpath(mtl_path, REPO_ROOT)}")

    # Profile: (y, radius, v_tex) along single-piece 10-sided tapered rod
    sides = 10
    profile = [
        (-0.34, 0.012, 0.00),  # pommel cap bottom
        (-0.30, 0.022, 0.06),  # pommel bevel
        (-0.08, 0.020, 0.22),  # grip end
        (-0.04, 0.030, 0.27),  # subtle collar ring
        (0.00, 0.021, 0.31),   # collar taper
        (0.55, 0.019, 0.72),   # slim shaft
        (0.88, 0.012, 0.90),   # needle taper
        (1.06, 0.001, 1.00),   # sharp tip
    ]

    verts = []
    uvs = []
    norms = []
    faces = []

    for y, radius, v in profile:
        for i in range(sides):
            theta = (2.0 * math.pi * i) / sides
            cx = math.cos(theta)
            cz = math.sin(theta)
            verts.append((cx * radius, y, cz * radius))
            uvs.append((i / float(sides), v))
            norms.append((cx, 0.08, cz))

    # Build side quads (single watertight piece)
    for ring in range(len(profile) - 1):
        base0 = ring * sides
        base1 = (ring + 1) * sides
        for i in range(sides):
            ni = (i + 1) % sides
            v00 = base0 + i + 1
            v01 = base0 + ni + 1
            v11 = base1 + ni + 1
            v10 = base1 + i + 1
            faces.append((v00, v01, v11, v10))

    # Bottom cap fan
    bottom_center_idx = len(verts) + 1
    verts.append((0.0, profile[0][0], 0.0))
    uvs.append((0.5, 0.0))
    norms.append((0.0, -1.0, 0.0))
    for i in range(sides):
        ni = (i + 1) % sides
        faces.append((bottom_center_idx, ni + 1, i + 1))

    obj_path = os.path.join(MODELS_DIR, "chakra_receiver_rod.obj")
    with open(obj_path, "w", encoding="utf-8") as f:
        f.write("# Single-piece sleek Chakra Receiver Rod OBJ\n")
        f.write("mtllib chakra_receiver_rod.mtl\n")
        f.write("o chakra_receiver_rod\n")
        f.write("usemtl chakra_receiver_rod_mat\n")
        for vx, vy, vz in verts:
            f.write(f"v {vx:.5f} {vy:.5f} {vz:.5f}\n")
        for tu, tv in uvs:
            f.write(f"vt {tu:.5f} {tv:.5f}\n")
        for nx, ny, nz in norms:
            l = math.sqrt(nx * nx + ny * ny + nz * nz)
            f.write(f"vn {nx / l:.5f} {ny / l:.5f} {nz / l:.5f}\n")
        for face in faces:
            parts = " ".join(f"{idx}/{idx}/{idx}" for idx in face)
            f.write(f"f {parts}\n")
    print(f"Wrote {os.path.relpath(obj_path, REPO_ROOT)} ({len(verts)} verts, {len(faces)} faces)")


if __name__ == "__main__":
    gen_texture()
    gen_obj_and_mtl()
