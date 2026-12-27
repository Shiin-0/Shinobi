#!/usr/bin/env python3
"""
3D->2D Orthographic Software Rasterizer for Shinobi Weapon GUI Icons.

Reads the author-created 3D weapon models (models/item/weapons/*.obj) and their
3D material atlases (textures/item/weapons/*_3d.png) strictly read-only, renders
each weapon at 256x256 (4x supersampling) using a z-buffered orthographic
rasterizer with soft upper-left directional lighting, downscales via LANCZOS to
a crisp 64x64 RGBA icon with a subtle 1px modern dark outline, validates canvas
fill (75%-85%), and writes metadata-free PNGs (IHDR/IDAT/IEND only).
"""

import math
from pathlib import Path
import numpy as np
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
WEAPON_MODEL_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/models/item/weapons"
WEAPON_TEX_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/textures/item/weapons"

RENDER_SIZE = 256
OUT_SIZE = 64
TARGET_FILL = 0.78  # Before 1px outline (+2px/64 ~= +3.1% -> ~81% final fill, inside [75%, 85%])

# Iconic per-weapon Euler angles (rx, ry, rz) in degrees.
# Models have primary length along +Y and front face along +Z.
# rz = -45 rotates +Y to top-right (+X, +Y) so handle is bottom-left and tip is top-right.
WEAPON_POSES: dict[str, tuple[float, float, float]] = {
    # Swords, Kunai & Senbon: 45-degree diagonal with subtle 3D depth bevel reveal
    "kunai":           (12.0, -18.0, -45.0),
    "explosive_kunai": (12.0, -18.0, -45.0),
    "hiraishin_kunai": (10.0, -14.0, -45.0),
    "senbon":          (10.0, -16.0, -45.0),
    "anbu_tanto":      (12.0, -18.0, -45.0),
    "bone_sword":      (12.0, -18.0, -45.0),
    "kusanagi_sword":  (12.0, -18.0, -45.0),
    "kubikiribocho":   (10.0, -16.0, -45.0),
    "samehada":        (12.0, -20.0, -45.0),
    # Shuriken, Fuma Shuriken & Gunbai: crisp face-on / slight iconic tilt
    "shuriken":        (10.0, -10.0, -12.0),
    "fuma_shuriken":   (10.0, -10.0, -12.0),
    "gunbai_uchiwa":   (10.0, -14.0, -25.0),
    # Tactical bombs: light isometric 3D sphere view
    "smoke_bomb":      (22.0, -28.0, -10.0),
    "flash_bomb":      (22.0, -28.0, -10.0),
}


def rotation_matrix(rx_deg: float, ry_deg: float, rz_deg: float) -> np.ndarray:
    rx, ry, rz = map(math.radians, (rx_deg, ry_deg, rz_deg))
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)

    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]], dtype=np.float64)
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]], dtype=np.float64)
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]], dtype=np.float64)
    return Rz @ Rx @ Ry


def load_obj_triangles(obj_path: Path):
    """Parse OBJ into arrays of triangulated vertex positions, UVs, and normals."""
    verts = []
    uvs = []
    norms = []
    tri_v = []
    tri_vt = []
    tri_vn = []

    for raw in obj_path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        parts = line.split()
        cmd = parts[0]
        if cmd == "v" and len(parts) >= 4:
            verts.append((float(parts[1]), float(parts[2]), float(parts[3])))
        elif cmd == "vt" and len(parts) >= 3:
            uvs.append((float(parts[1]), float(parts[2])))
        elif cmd == "vn" and len(parts) >= 4:
            norms.append((float(parts[1]), float(parts[2]), float(parts[3])))
        elif cmd == "f" and len(parts) >= 4:
            face = []
            for tok in parts[1:]:
                comps = tok.split("/")
                vi = int(comps[0])
                vi = vi - 1 if vi > 0 else len(verts) + vi
                vti = int(comps[1]) if len(comps) > 1 and comps[1] else 0
                vti = (vti - 1 if vti > 0 else len(uvs) + vti) if vti != 0 else -1
                vni = int(comps[2]) if len(comps) > 2 and comps[2] else 0
                vni = (vni - 1 if vni > 0 else len(norms) + vni) if vni != 0 else -1
                face.append((vi, vti, vni))
            for i in range(1, len(face) - 1):
                tri = (face[0], face[i], face[i + 1])
                tri_v.append([verts[t[0]] for t in tri])
                tri_vt.append([uvs[t[1]] if t[1] >= 0 else (0.0, 0.0) for t in tri])
                tri_vn.append([norms[t[2]] if t[2] >= 0 else (0.0, 0.0, 1.0) for t in tri])

    return (
        np.array(tri_v, dtype=np.float64),
        np.array(tri_vt, dtype=np.float64),
        np.array(tri_vn, dtype=np.float64),
    )


def save_clean_png(img: Image.Image, path: Path) -> None:
    """Save RGBA PNG with strictly IHDR/IDAT/IEND chunks (zero metadata)."""
    rgba = img.convert("RGBA")
    clean = Image.new("RGBA", rgba.size)
    clean.putdata(list(rgba.getdata()))
    clean.save(path, format="PNG", optimize=True)


def add_modern_outline(img: Image.Image, outline_rgb=(20, 22, 30), alpha_thresh=48) -> Image.Image:
    """Add a crisp 1px modern dark outline around opaque pixels of the 64x64 icon."""
    arr = np.array(img.convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape
    alpha = arr[:, :, 3]
    opaque = alpha >= alpha_thresh

    # 4-connected + soft diagonal dilation for clean 1px pixel-art border
    dilated = opaque.copy()
    dilated[1:, :] |= opaque[:-1, :]
    dilated[:-1, :] |= opaque[1:, :]
    dilated[:, 1:] |= opaque[:, :-1]
    dilated[:, :-1] |= opaque[:, 1:]

    border = dilated & (~opaque)
    out = arr.copy()
    # Keep subtle anti-aliased fringe blended with dark outline
    out[border, 0] = outline_rgb[0]
    out[border, 1] = outline_rgb[1]
    out[border, 2] = outline_rgb[2]
    out[border, 3] = np.maximum(out[border, 3], 225)
    # Clean near-zero alpha noise outside border
    outside = ~dilated
    out[outside] = 0
    return Image.fromarray(out, mode="RGBA")


def render_weapon_icon(weapon: str) -> Image.Image:
    obj_path = WEAPON_MODEL_DIR / f"{weapon}.obj"
    tex_path = WEAPON_TEX_DIR / f"{weapon}_3d.png"

    tri_v, tri_vt, _ = load_obj_triangles(obj_path)
    tex_img = Image.open(tex_path).convert("RGBA")
    tex_arr = np.array(tex_img, dtype=np.float64) / 255.0
    th, tw, _ = tex_arr.shape

    # Center vertices around bounding-box midpoint before rotating
    flat_v = tri_v.reshape(-1, 3)
    center = 0.5 * (flat_v.min(axis=0) + flat_v.max(axis=0))
    v_centered = tri_v - center

    R = rotation_matrix(*WEAPON_POSES[weapon])
    v_rot = v_centered @ R.T

    # Compute geometric flat normal per triangle (two-sided lighting for robustness)
    e1 = v_rot[:, 1] - v_rot[:, 0]
    e2 = v_rot[:, 2] - v_rot[:, 0]
    n_tri = np.cross(e1, e2)
    n_len = np.linalg.norm(n_tri, axis=1, keepdims=True)
    n_tri = np.where(n_len > 1e-12, n_tri / np.maximum(n_len, 1e-12), np.array([0.0, 0.0, 1.0]))
    # Flip normal toward camera (+Z) so any double-sided or thin geometry lights smoothly
    n_tri = np.where(n_tri[:, 2:3] < 0.0, -n_tri, n_tri)

    # Soft upper-left directional light + ambient + subtle specular
    light_dir = np.array([-0.42, 0.68, 0.60], dtype=np.float64)
    light_dir /= np.linalg.norm(light_dir)
    view_dir = np.array([0.0, 0.0, 1.0], dtype=np.float64)
    half_dir = light_dir + view_dir
    half_dir /= np.linalg.norm(half_dir)

    ndotl = np.clip(np.sum(n_tri * light_dir, axis=1), 0.0, 1.0)
    ndoth = np.clip(np.sum(n_tri * half_dir, axis=1), 0.0, 1.0)
    shade = 0.58 + 0.44 * ndotl
    spec = 0.14 * (ndoth ** 14)

    # Orthographic projection: fit projected XY bbox into TARGET_FILL of RENDER_SIZE
    all_xy = v_rot[:, :, :2].reshape(-1, 2)
    min_xy = all_xy.min(axis=0)
    max_xy = all_xy.max(axis=0)
    span_xy = max_xy - min_xy
    max_span = max(float(span_xy[0]), float(span_xy[1]), 1e-6)
    mid_xy = 0.5 * (min_xy + max_xy)

    scale = (RENDER_SIZE * TARGET_FILL) / max_span
    px = (v_rot[:, :, 0] - mid_xy[0]) * scale + (RENDER_SIZE * 0.5)
    # Screen Y is inverted relative to world +Y
    py = (RENDER_SIZE * 0.5) - (v_rot[:, :, 1] - mid_xy[1]) * scale
    pz = v_rot[:, :, 2]

    color_buf = np.zeros((RENDER_SIZE, RENDER_SIZE, 4), dtype=np.float64)
    z_buf = np.full((RENDER_SIZE, RENDER_SIZE), -1e9, dtype=np.float64)

    for idx in range(len(tri_v)):
        x0, x1, x2 = px[idx, 0], px[idx, 1], px[idx, 2]
        y0, y1, y2 = py[idx, 0], py[idx, 1], py[idx, 2]
        z0, z1, z2 = pz[idx, 0], pz[idx, 1], pz[idx, 2]

        area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if abs(area) < 1e-6:
            continue

        min_x = max(0, int(math.floor(min(x0, x1, x2))))
        max_x = min(RENDER_SIZE - 1, int(math.ceil(max(x0, x1, x2))))
        min_y = max(0, int(math.floor(min(y0, y1, y2))))
        max_y = min(RENDER_SIZE - 1, int(math.ceil(max(y0, y1, y2))))
        if min_x > max_x or min_y > max_y:
            continue

        xs = np.arange(min_x, max_x + 1, dtype=np.float64) + 0.5
        ys = np.arange(min_y, max_y + 1, dtype=np.float64) + 0.5
        gx, gy = np.meshgrid(xs, ys)

        inv_area = 1.0 / area
        w0 = ((x1 - gx) * (y2 - gy) - (x2 - gx) * (y1 - gy)) * inv_area
        w1 = ((x2 - gx) * (y0 - gy) - (x0 - gx) * (y2 - gy)) * inv_area
        w2 = 1.0 - w0 - w1

        inside = (w0 >= -1e-4) & (w1 >= -1e-4) & (w2 >= -1e-4)
        if not np.any(inside):
            continue

        z_val = w0 * z0 + w1 * z1 + w2 * z2
        z_sub = z_buf[min_y:max_y + 1, min_x:max_x + 1]
        mask = inside & (z_val > z_sub)
        if not np.any(mask):
            continue

        # Interpolate UV with flip_v: true (v_png = 1 - v_obj)
        u0, v0 = tri_vt[idx, 0]
        u1, v1 = tri_vt[idx, 1]
        u2, v2 = tri_vt[idx, 2]
        u_interp = (w0[mask] * u0 + w1[mask] * u1 + w2[mask] * u2) % 1.0
        v_interp = (1.0 - (w0[mask] * v0 + w1[mask] * v1 + w2[mask] * v2)) % 1.0

        tx = np.clip((u_interp * tw).astype(np.int32), 0, tw - 1)
        ty = np.clip((v_interp * th).astype(np.int32), 0, th - 1)
        sampled = tex_arr[ty, tx]

        # Skip fully transparent texels
        vis = sampled[:, 3] > 0.05
        if not np.any(vis):
            continue

        rgb = np.clip(sampled[vis, :3] * shade[idx] + spec[idx], 0.0, 1.0)
        alpha = sampled[vis, 3:4]

        my, mx = np.nonzero(mask)
        my = my[vis] + min_y
        mx = mx[vis] + min_x
        z_buf[my, mx] = z_val[mask][vis]
        color_buf[my, mx, :3] = rgb
        color_buf[my, mx, 3:4] = alpha

    hi_res = Image.fromarray(np.clip(color_buf * 255.0 + 0.5, 0, 255).astype(np.uint8), mode="RGBA")
    downscaled = hi_res.resize((OUT_SIZE, OUT_SIZE), Image.Resampling.LANCZOS)
    return add_modern_outline(downscaled)


def validate_fill(weapon: str, img: Image.Image) -> tuple[float, tuple[int, int, int, int]]:
    arr = np.array(img.convert("RGBA"))
    ys, xs = np.nonzero(arr[:, :, 3] > 16)
    if len(xs) == 0:
        raise RuntimeError(f"{weapon}: rendered icon is empty!")
    x0, x1 = int(xs.min()), int(xs.max())
    y0, y1 = int(ys.min()), int(ys.max())
    bw = x1 - x0 + 1
    bh = y1 - y0 + 1
    fill = max(bw, bh) / float(OUT_SIZE)
    if not (0.75 <= fill <= 0.85):
        raise RuntimeError(f"{weapon}: canvas fill {fill*100:.1f}% outside [75%, 85%] (bbox={x0},{y0}..{x1},{y1})")
    if x0 < 2 or y0 < 2 or x1 > OUT_SIZE - 3 or y1 > OUT_SIZE - 3:
        raise RuntimeError(f"{weapon}: icon touches canvas edge (bbox={x0},{y0}..{x1},{y1})")
    return fill, (x0, y0, x1, y1)


def main() -> None:
    for weapon in sorted(WEAPON_POSES.keys()):
        icon = render_weapon_icon(weapon)
        fill, bbox = validate_fill(weapon, icon)
        out_path = WEAPON_TEX_DIR / f"{weapon}.png"
        save_clean_png(icon, out_path)
        print(f"Rendered {weapon:16s} -> {out_path.name:20s} 64x64 fill={fill*100:5.1f}% bbox={bbox}")
    print(f"Successfully rendered and validated {len(WEAPON_POSES)} weapon 2D GUI icons.")


if __name__ == "__main__":
    main()
