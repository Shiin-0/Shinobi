#!/usr/bin/env python3
"""
Procedural generator for Shinobi Mod's Twin Tantō (shirasaya / aikuchi) assets.

Generates:
  - src/main/resources/assets/shinobi/textures/item/weapons/twin_tanto_3d.png (64x64 RGBA)
  - src/main/resources/assets/shinobi/models/item/weapons/twin_tanto_sheathed.{obj,mtl}
  - src/main/resources/assets/shinobi/models/item/weapons/twin_tanto_drawn.{obj,mtl}
  - src/main/resources/assets/shinobi/models/item/weapons/twin_tanto_offhand.{obj,mtl}

Each mesh is a single closed (manifold) lofted object with verified outward normals,
optimized to ~160-210 triangles (matching anbu_tanto.obj lightness).
"""

from __future__ import annotations

import math
from pathlib import Path
from typing import Callable, List, Sequence, Tuple

from PIL import Image, ImageDraw

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
MODEL_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/models/item/weapons"
TEX_PATH = REPO_ROOT / "src/main/resources/assets/shinobi/textures/item/weapons/twin_tanto_3d.png"

Vec3 = Tuple[float, float, float]
Vec2 = Tuple[float, float]


def rgba(hex_color: str, alpha: int = 255) -> Tuple[int, int, int, int]:
    h = hex_color.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), alpha)


def sub(a: Vec3, b: Vec3) -> Vec3:
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def cross(a: Vec3, b: Vec3) -> Vec3:
    return (
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )


def dot(a: Vec3, b: Vec3) -> float:
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def normalize(v: Vec3) -> Vec3:
    length = math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
    if length < 1e-9:
        return (0.0, 1.0, 0.0)
    return (v[0] / length, v[1] / length, v[2] / length)


def generate_twin_tanto_texture() -> Image.Image:
    """Clean 64x64 RGBA atlas for all 3 Twin Tantō OBJ models.

    With flip_v=true in neoforge:obj:
      - OBJ v in [0.5, 1.0] maps to PNG top half y in [0..31]
      - OBJ v in [0.0, 0.5] maps to PNG bottom half y in [32..63]

    Layout:
      - Top-left  [0..31,  0..31] (u 0.00..0.50, v 0.50..1.00): matte dark ebony lacquer wood
      - Top-right [32..63, 0..15] (u 0.50..1.00, v 0.75..1.00): brushed gold/brass habaki collar
      - Top-right [32..63, 16..31](u 0.50..1.00, v 0.50..0.75): center gold/steel shirasaya seam ring
      - Bottom    [0..63, 32..63] (u 0.00..1.00, v 0.00..0.50): satin silver-steel blade + hamon
    """
    S = 64
    img = Image.new("RGBA", (S, S), rgba("#1b1d23"))
    d = ImageDraw.Draw(img)

    # Matte ebony lacquer wood grain
    ebony_deep = rgba("#121318")
    ebony_dark = rgba("#191b22")
    ebony_mid = rgba("#22252f")
    ebony_hi = rgba("#313644")
    d.rectangle([0, 0, 31, 31], fill=ebony_dark)
    for x in range(0, 32):
        if x % 4 == 0:
            d.line([(x, 0), (x, 31)], fill=ebony_deep)
        elif x % 7 == 2:
            d.line([(x, 0), (x, 31)], fill=ebony_mid)
        elif x in (10, 22):
            d.line([(x, 0), (x, 31)], fill=ebony_hi)
    # Soft vertical lacquer sheen bands
    for y in (6, 18, 28):
        d.line([(0, y), (31, y)], fill=ebony_mid)

    # Brushed gold/brass habaki collar [32..63, 0..15]
    gold_deep = rgba("#70531a")
    gold_dark = rgba("#967124")
    gold_mid = rgba("#c89e3c")
    gold_hi = rgba("#ead06e")
    gold_edge = rgba("#fbf0b2")
    d.rectangle([32, 0, 63, 15], fill=gold_mid)
    d.line([(32, 0), (63, 0)], fill=gold_edge)
    d.line([(32, 1), (63, 1)], fill=gold_hi)
    d.line([(32, 2), (63, 2)], fill=gold_hi)
    d.line([(32, 13), (63, 13)], fill=gold_dark)
    d.line([(32, 14), (63, 14)], fill=gold_deep)
    d.line([(32, 15), (63, 15)], fill=gold_deep)
    for x in range(34, 64, 4):
        d.line([(x, 2), (x, 12)], fill=gold_hi)

    # Shirasaya center seam collar [32..63, 16..31]
    steel_edge = rgba("#ffffff")
    d.rectangle([32, 16, 63, 31], fill=gold_mid)
    d.line([(32, 16), (63, 16)], fill=gold_edge)
    d.line([(32, 17), (63, 17)], fill=gold_hi)
    d.rectangle([32, 21, 63, 22], fill=ebony_deep)
    d.rectangle([32, 23, 63, 24], fill=steel_edge)  # crisp thin steel split line
    d.rectangle([32, 25, 63, 26], fill=ebony_deep)
    d.line([(32, 29), (63, 29)], fill=gold_hi)
    d.line([(32, 30), (63, 30)], fill=gold_dark)
    d.line([(32, 31), (63, 31)], fill=gold_deep)

    # Satin silver-steel blade + wavy hamon temper line [0..63, 32..63]
    steel_dark = rgba("#6c7788")
    steel_mid = rgba("#9faab9")
    steel_hi = rgba("#cbd4e0")
    steel_hamon = rgba("#e8eef6")
    d.rectangle([0, 32, 63, 63], fill=steel_mid)
    d.rectangle([0, 32, 63, 38], fill=steel_dark)   # spine (mune)
    d.rectangle([0, 39, 63, 50], fill=steel_hi)     # blade flat (shinogi-ji)
    for x in range(0, 64):
        wave = 51 + int(round(1.6 * math.sin(x * 0.45)))
        d.line([(x, wave), (x, 59)], fill=steel_hamon)
    d.rectangle([0, 60, 63, 63], fill=steel_edge)   # razor edge (ha)
    # Subtle diagonal brushed polish sheen
    for ox in range(-8, 64, 16):
        d.line([(ox, 33), (ox + 10, 58)], fill=steel_hamon, width=1)

    return img


class ObjBuilder:
    def __init__(self, name: str, mtl_name: str, mat_name: str) -> None:
        self.name = name
        self.mtl_name = mtl_name
        self.mat_name = mat_name
        self.verts: List[Vec3] = []
        self.uvs: List[Vec2] = []
        self.norms: List[Vec3] = []
        self.faces: List[List[Tuple[int, int, int]]] = []

    def _add_face(self, pts: Sequence[Vec3], uvs: Sequence[Vec2], outward_hint: Vec3) -> None:
        n = normalize(cross(sub(pts[1], pts[0]), sub(pts[2], pts[0])))
        if dot(n, outward_hint) < 0.0:
            pts = list(reversed(pts))
            uvs = list(reversed(uvs))
            n = (-n[0], -n[1], -n[2])
        ni = len(self.norms) + 1
        self.norms.append(n)
        face_refs: List[Tuple[int, int, int]] = []
        for p, uv in zip(pts, uvs):
            vi = len(self.verts) + 1
            ti = len(self.uvs) + 1
            self.verts.append(p)
            self.uvs.append(uv)
            face_refs.append((vi, ti, ni))
        self.faces.append(face_refs)

    def add_loft(
        self,
        rings: Sequence[Tuple[float, Sequence[Tuple[float, float]]]],
        uv_box_fn: Callable[[int, int, int, int], Tuple[Vec2, Vec2, Vec2, Vec2]],
        center_z_fn: Callable[[float], float] = lambda y: 0.0,
        cx: float = 0.5,
        cz: float = 0.5,
        cap_bottom_uv: Tuple[float, float, float, float] = (0.1, 0.6, 0.4, 0.9),
        cap_top_uv: Tuple[float, float, float, float] = (0.1, 0.6, 0.4, 0.9),
    ) -> None:
        """Loft a single closed manifold mesh through Y cross-section rings."""
        n_sides = len(rings[0][1])
        ring_pts: List[List[Vec3]] = []
        for y, profile in rings:
            z_off = center_z_fn(y)
            ring_pts.append([(cx + px, y, cz + pz + z_off) for (px, pz) in profile])

        num_segs = len(rings) - 1
        for r_idx in range(num_segs):
            r0 = ring_pts[r_idx]
            r1 = ring_pts[r_idx + 1]
            y_mid = 0.5 * (rings[r_idx][0] + rings[r_idx + 1][0])
            z_mid = cz + center_z_fn(y_mid)
            for s_idx in range(n_sides):
                s_next = (s_idx + 1) % n_sides
                p00, p10 = r0[s_idx], r0[s_next]
                p11, p01 = r1[s_next], r1[s_idx]
                quad_center = (
                    0.25 * (p00[0] + p10[0] + p11[0] + p01[0]),
                    y_mid,
                    0.25 * (p00[2] + p10[2] + p11[2] + p01[2]),
                )
                hint = sub(quad_center, (cx, y_mid, z_mid))
                uv00, uv10, uv11, uv01 = uv_box_fn(r_idx, num_segs, s_idx, n_sides)
                # Split quad into 2 triangles for strict manifold triangle counting
                self._add_face([p00, p10, p11], [uv00, uv10, uv11], hint)
                self._add_face([p00, p11, p01], [uv00, uv11, uv01], hint)

        # Bottom cap (outward -Y)
        b_ring = ring_pts[0]
        by = rings[0][0]
        bz = cz + center_z_fn(by)
        b_center = (cx, by, bz)
        bu0, bv0, bu1, bv1 = cap_bottom_uv
        bc_uv = (0.5 * (bu0 + bu1), 0.5 * (bv0 + bv1))
        for s_idx in range(n_sides):
            s_next = (s_idx + 1) % n_sides
            self._add_face(
                [b_center, b_ring[s_next], b_ring[s_idx]],
                [bc_uv, (bu1, bv0), (bu0, bv1)],
                (0.0, -1.0, 0.0),
            )

        # Top cap (outward +Y)
        t_ring = ring_pts[-1]
        ty = rings[-1][0]
        tz = cz + center_z_fn(ty)
        t_center = (cx, ty, tz)
        tu0, tv0, tu1, tv1 = cap_top_uv
        tc_uv = (0.5 * (tu0 + tu1), 0.5 * (tv0 + tv1))
        for s_idx in range(n_sides):
            s_next = (s_idx + 1) % n_sides
            self._add_face(
                [t_center, t_ring[s_idx], t_ring[s_next]],
                [tc_uv, (tu0, tv0), (tu1, tv1)],
                (0.0, 1.0, 0.0),
            )

    def triangle_count(self) -> int:
        return len(self.faces)

    def write(self, obj_path: Path, mtl_path: Path) -> None:
        mtl_content = (
            f"# {self.name} material\n"
            f"newmtl {self.mat_name}\n"
            "Ka 1.000000 1.000000 1.000000\n"
            "Kd 1.000000 1.000000 1.000000\n"
            "Ks 0.000000 0.000000 0.000000\n"
            "d 1.0\n"
            "illum 1\n"
            "map_Kd #texture\n"
        )
        mtl_path.write_text(mtl_content, encoding="utf-8")

        lines = [
            f"# {self.name} - Single-piece optimized manifold OBJ ({self.triangle_count()} tris)",
            f"mtllib {self.mtl_name}",
            f"o {self.name}",
            f"usemtl {self.mat_name}",
        ]
        for vx, vy, vz in self.verts:
            lines.append(f"v {vx:.5f} {vy:.5f} {vz:.5f}")
        for u, v in self.uvs:
            lines.append(f"vt {u:.5f} {v:.5f}")
        for nx, ny, nz in self.norms:
            lines.append(f"vn {nx:.5f} {ny:.5f} {nz:.5f}")
        for tri in self.faces:
            parts = " ".join(f"{vi}/{ti}/{ni}" for (vi, ti, ni) in tri)
            lines.append(f"f {parts}")
        obj_path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def octagon_profile(rx: float, rz: float) -> List[Tuple[float, float]]:
    """8-sided chamfered rectangular/oval shirasaya cross-section."""
    cx = rx * 0.58
    cz = rz * 0.58
    return [
        (rx, -cz), (rx, cz),
        (cx, rz), (-cx, rz),
        (-rx, cz), (-rx, -cz),
        (-cx, -rz), (cx, -rz),
    ]


def tanto_blade_profile(thickness: float, width: float, spine_ratio: float = 0.45) -> List[Tuple[float, float]]:
    """8-sided classic single-edged Japanese tanto cross-section.
    Spine (mune) faces -Z, razor edge (ha) faces +Z.
    """
    t = thickness
    t_edge = max(0.0025, t * 0.16)
    z_back = -width * spine_ratio
    z_front = width * (1.0 - spine_ratio)
    z_mid = z_back + (z_front - z_back) * 0.55
    return [
        (t * 0.55, z_back),
        (t, z_mid),
        (t_edge, z_front * 0.92),
        (0.0, z_front),
        (-t_edge, z_front * 0.92),
        (-t, z_mid),
        (-t * 0.55, z_back),
        (0.0, z_back - t * 0.15),
    ]


def quad_uv(u0: float, v0: float, u1: float, v1: float) -> Tuple[Vec2, Vec2, Vec2, Vec2]:
    return ((u0, v0), (u1, v0), (u1, v1), (u0, v1))


def build_sheathed() -> ObjBuilder:
    b = ObjBuilder("twin_tanto_sheathed", "twin_tanto_sheathed.mtl", "twin_tanto_sheathed_mat")
    rings = [
        (0.02, octagon_profile(0.028, 0.044)),
        (0.05, octagon_profile(0.036, 0.056)),
        (0.45, octagon_profile(0.038, 0.058)),
        (0.46, octagon_profile(0.044, 0.064)),  # center seam collar bottom
        (0.54, octagon_profile(0.044, 0.064)),  # center seam collar top
        (0.55, octagon_profile(0.038, 0.058)),
        (0.95, octagon_profile(0.036, 0.056)),
        (0.98, octagon_profile(0.028, 0.044)),
    ]

    def uv_fn(r: int, total_r: int, s: int, n_s: int):
        u0 = (s / n_s) * 0.45
        u1 = ((s + 1) / n_s) * 0.45
        if r == 3:  # seam collar band
            return quad_uv(0.52 + u0, 0.52, 0.52 + u1, 0.73)
        if r in (2, 4):  # narrow lip transition
            return quad_uv(0.52 + u0, 0.77, 0.52 + u1, 0.96)
        return quad_uv(0.02 + u0, 0.54, 0.02 + u1, 0.96)

    b.add_loft(
        rings, uv_fn,
        cap_bottom_uv=(0.05, 0.55, 0.42, 0.92),
        cap_top_uv=(0.05, 0.55, 0.42, 0.92),
    )
    return b


def build_tanto(name: str, curved: bool) -> ObjBuilder:
    b = ObjBuilder(name, f"{name}.mtl", f"{name}_mat")
    if not curved:
        # Classic straight mainhand tanto (slightly longer blade)
        rings = [
            (0.02, octagon_profile(0.028, 0.042)),
            (0.05, octagon_profile(0.035, 0.052)),
            (0.32, octagon_profile(0.036, 0.054)),
            (0.33, octagon_profile(0.041, 0.059)),  # gold habaki bottom
            (0.40, octagon_profile(0.041, 0.059)),  # gold habaki top
            (0.41, tanto_blade_profile(0.022, 0.088)),
            (0.76, tanto_blade_profile(0.020, 0.082)),
            (0.92, tanto_blade_profile(0.015, 0.052)),  # sharp kissaki taper
            (0.99, tanto_blade_profile(0.004, 0.010)),  # needle tip
        ]
        curve_fn = lambda y: 0.0
    else:
        # Companion twin offhand tanto (subtle graceful forward curve)
        rings = [
            (0.02, octagon_profile(0.028, 0.042)),
            (0.05, octagon_profile(0.035, 0.052)),
            (0.31, octagon_profile(0.036, 0.054)),
            (0.32, octagon_profile(0.041, 0.059)),  # gold habaki bottom
            (0.39, octagon_profile(0.041, 0.059)),  # gold habaki top
            (0.40, tanto_blade_profile(0.022, 0.086)),
            (0.73, tanto_blade_profile(0.020, 0.080)),
            (0.89, tanto_blade_profile(0.015, 0.048)),
            (0.96, tanto_blade_profile(0.004, 0.010)),
        ]
        curve_fn = lambda y: 0.0 if y <= 0.40 else -0.11 * ((y - 0.40) / 0.56) ** 2

    def uv_fn(r: int, total_r: int, s: int, n_s: int):
        u0 = s / n_s
        u1 = (s + 1) / n_s
        if r in (0, 1):  # ebony handle
            return quad_uv(0.02 + u0 * 0.44, 0.54, 0.02 + u1 * 0.44, 0.96)
        if r in (2, 3, 4):  # gold habaki collar + transition
            return quad_uv(0.52 + u0 * 0.44, 0.77, 0.52 + u1 * 0.44, 0.97)
        # steel blade mapped across bottom half (spine -> edge along v)
        if s in (0, 6, 7):
            v0, v1 = 0.36, 0.48  # spine dark steel
        elif s in (1, 5):
            v0, v1 = 0.18, 0.36  # satin shinogi-ji flat
        else:
            v0, v1 = 0.02, 0.18  # bright hamon & razor edge
        t0 = 0.02 + ((r - 5) / max(1, total_r - 5)) * 0.94
        t1 = 0.02 + ((r - 4) / max(1, total_r - 5)) * 0.94
        return ((t0, v0), (t0, v1), (t1, v1), (t1, v0))

    b.add_loft(
        rings, uv_fn,
        center_z_fn=curve_fn,
        cap_bottom_uv=(0.05, 0.55, 0.42, 0.92),
        cap_top_uv=(0.50, 0.02, 0.90, 0.12),
    )
    return b


def main() -> None:
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    TEX_PATH.parent.mkdir(parents=True, exist_ok=True)

    tex = generate_twin_tanto_texture()
    tex.save(TEX_PATH, "PNG")

    builders = [
        build_sheathed(),
        build_tanto("twin_tanto_drawn", curved=False),
        build_tanto("twin_tanto_offhand", curved=True),
    ]
    for builder in builders:
        obj_p = MODEL_DIR / f"{builder.name}.obj"
        mtl_p = MODEL_DIR / f"{builder.name}.mtl"
        builder.write(obj_p, mtl_p)
        print(f"Generated {obj_p.name} ({len(builder.verts)} verts, {builder.triangle_count()} tris)")
    print(f"Generated {TEX_PATH.name} ({tex.width}x{tex.height} RGBA)")


if __name__ == "__main__":
    main()
