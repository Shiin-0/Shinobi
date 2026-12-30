#!/usr/bin/env python3
"""
Generates 3 original mono 44.1 kHz OGG Vorbis boss sounds for Shinobi v1.5 Phase 3:
- assets/shinobi/sounds/boss/akatsuki_leader_summon.ogg
- assets/shinobi/sounds/boss/akatsuki_leader_gravity_pull.ogg
- assets/shinobi/sounds/boss/akatsuki_leader_chibaku.ogg
"""
from __future__ import annotations

import math
import random
from pathlib import Path

from sound_dsp import (
    LEVEL_STANDARD,
    LEVEL_ULTIMATE,
    SAMPLE_RATE,
    brown_noise,
    early_reflections,
    encode_ogg,
    env_ar,
    master_sound,
    pink_noise,
    swept_biquad,
)

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
OUT_DIR = REPO_ROOT / "src/main/resources/assets/shinobi/sounds/boss"


def gen_summon() -> list[float]:
    dur = 2.6
    n = int(dur * SAMPLE_RATE)
    brown = brown_noise(n, 15031)
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        env = env_ar(t, 0.08, 2.2, dur)
        gong = (
            0.48 * math.sin(2.0 * math.pi * 65.4 * t)
            + 0.28 * math.sin(2.0 * math.pi * 130.8 * t + 0.4 * math.sin(2.0 * math.pi * 1.6 * t))
            + 0.16 * math.sin(2.0 * math.pi * 196.0 * t)
            + 0.10 * math.sin(2.0 * math.pi * 246.9 * t) * math.exp(-t * 1.6)
        )
        swell = 0.25 * math.sin(2.0 * math.pi * (42.0 + 18.0 * (t / dur)) * t)
        out[i] = (gong + swell + 0.22 * brown[i]) * env
    out = early_reflections(out, [(0.05, 0.22), (0.11, 0.16), (0.21, 0.10)])
    return master_sound(out, LEVEL_ULTIMATE)


def gen_gravity_pull() -> list[float]:
    dur = 1.6
    n = int(dur * SAMPLE_RATE)
    noise = pink_noise(n, 15032)
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        p = t / dur
        env = math.sin(math.pi * min(1.0, p / 0.85)) if p < 0.85 else max(0.0, 1.0 - (p - 0.85) / 0.15)
        freq = 190.0 * (1.0 - 0.72 * p)
        sub = 0.52 * math.sin(2.0 * math.pi * freq * t)
        wobble = 0.22 * math.sin(2.0 * math.pi * (freq * 1.5) * t)
        out[i] = (sub + wobble + 0.34 * noise[i]) * env
    out = swept_biquad(out, "bandpass", lambda t, u: 900.0 - 720.0 * u, q=2.2)
    return master_sound(out, LEVEL_STANDARD)


def gen_chibaku() -> list[float]:
    dur = 3.2
    n = int(dur * SAMPLE_RATE)
    noise = brown_noise(n, 15033)
    crackle_src = pink_noise(n, 15034)
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        p = t / dur
        env = env_ar(t, 0.15, 2.7, dur)
        drone = (
            0.46 * math.sin(2.0 * math.pi * (48.0 + 22.0 * math.sin(math.pi * p)) * t)
            + 0.24 * math.sin(2.0 * math.pi * (96.0 + 12.0 * p) * t)
            + 0.15 * math.sin(2.0 * math.pi * 144.0 * t) * (0.4 + 0.6 * math.sin(2.0 * math.pi * 3.0 * t))
        )
        crack = 0.28 * crackle_src[i] if (math.sin(t * 27.0) > 0.92) else 0.0
        out[i] = (drone + 0.35 * noise[i] + crack) * env
    out = early_reflections(out, [(0.06, 0.25), (0.14, 0.18), (0.28, 0.12)])
    return master_sound(out, LEVEL_ULTIMATE)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for name, fn in (
        ("akatsuki_leader_summon.ogg", gen_summon),
        ("akatsuki_leader_gravity_pull.ogg", gen_gravity_pull),
        ("akatsuki_leader_chibaku.ogg", gen_chibaku),
    ):
        samples = fn()
        dest = OUT_DIR / name
        encode_ogg(samples, dest)
        print(f"Wrote {dest.relative_to(REPO_ROOT)} ({len(samples)} samples)")


if __name__ == "__main__":
    main()
