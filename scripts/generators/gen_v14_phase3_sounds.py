#!/usr/bin/env python3
"""
Generate original layered mono 44.1 kHz OGG Vorbis audio assets for Shinobi v1.4 Phase 3:
  1. src/main/resources/assets/shinobi/sounds/jutsu/bracken_dance.ogg
     - Deep ground-splitting sub-bass + staggered sharp bone eruptions/cracks + crisp bone resonance.
  2. src/main/resources/assets/shinobi/sounds/jutsu/guiding_thunder.ogg
     - Sharp Hiraishin dimensional tear + harmonic gold-seal hum + crisp electric snap discharge.
"""

from pathlib import Path
import math
import sys

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from sound_dsp import (
    SAMPLE_RATE as SR,
    LEVEL_ULTIMATE,
    biquad_filter,
    brown_noise,
    early_reflections,
    encode_ogg,
    env_ar,
    master_sound,
    mix,
    pink_noise,
    white_noise,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "src" / "main" / "resources" / "assets" / "shinobi" / "sounds" / "jutsu"


def synth_bracken_dance() -> list[float]:
    dur = 2.25
    n = int(SR * dur)

    # Layer 1: Ground fracture sub-bass rumble
    rumble_src = biquad_filter(brown_noise(n, 7101), "lowpass", 170.0, q=0.85)
    earth = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.03, 1.45)
        sub = math.sin(2.0 * math.pi * (44.0 + 36.0 * math.exp(-t * 4.2)) * t)
        earth[i] = (sub * 0.78 + rumble_src[i] * 0.62) * e

    # Layer 2: Staggered sharp bone spike eruptions & dry bone cracks
    crack_src = biquad_filter(white_noise(n, 7102), "bandpass", 1450.0, q=2.6)
    bones = [0.0] * n
    for idx, t0 in enumerate((0.04, 0.14, 0.26, 0.39, 0.54, 0.72, 0.94)):
        start = int(t0 * SR)
        seg = int(0.24 * SR)
        pitch = 320.0 + idx * 45.0
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            snap = crack_src[pos] * math.exp(-dt * 34.0) * 0.95
            knock = math.sin(2.0 * math.pi * (pitch * (1.0 + 0.65 * math.exp(-dt * 28.0))) * dt) * math.exp(-dt * 18.0) * 0.58
            bones[pos] += (snap + knock) * (0.76 + idx * 0.05)

    # Layer 3: Cold crystalline bone echo tail
    shimmer = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.12, 1.8)
        shimmer[i] = (
            0.46 * math.sin(2.0 * math.pi * 698.5 * t)
            + 0.30 * math.sin(2.0 * math.pi * 1046.5 * t)
            + 0.24 * math.sin(2.0 * math.pi * 1396.9 * t)
        ) * e

    combined = mix(earth, bones, shimmer, weights=[0.90, 1.00, 0.22])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.01, fade_out_s=0.16)


def synth_guiding_thunder() -> list[float]:
    dur = 2.05
    n = int(SR * dur)

    # Layer 1: Sharp Hiraishin dimensional tear (sweeping bandpass burst)
    tear_noise = biquad_filter(white_noise(n, 7201), "bandpass", 1900.0, q=1.4)
    tear = [0.0] * n
    for i in range(n):
        t = i / SR
        e = math.exp(-t * 6.5) * env_ar(t, dur, 0.008, 0.9)
        zip_tone = math.sin(2.0 * math.pi * (180.0 + 1320.0 * math.exp(-t * 8.5)) * t)
        tear[i] = (tear_noise[i] * 0.80 + zip_tone * 0.72) * e

    # Layer 2: Harmonic gold-seal humming barrier
    hum_noise = biquad_filter(pink_noise(n, 7202), "bandpass", 620.0, q=1.6)
    hum = [0.0] * n
    for i in range(n):
        t = i / SR
        e = env_ar(t, dur, 0.14, 1.35)
        mod = 0.78 + 0.22 * math.sin(2.0 * math.pi * 7.5 * t)
        chord = (
            0.46 * math.sin(2.0 * math.pi * 440.0 * t)
            + 0.34 * math.sin(2.0 * math.pi * 659.25 * t)
            + 0.20 * math.sin(2.0 * math.pi * 880.0 * t)
        )
        hum[i] = (chord * 0.65 + hum_noise[i] * 0.45) * e * mod

    # Layer 3: Crisp electric snap crackles
    crackle_src = biquad_filter(white_noise(n, 7203), "highpass", 2400.0, q=1.0)
    snap = [0.0] * n
    for t0 in (0.02, 0.22, 0.52, 0.96, 1.34):
        start = int(t0 * SR)
        seg = int(0.09 * SR)
        for k in range(seg):
            pos = start + k
            if pos >= n:
                break
            dt = k / SR
            snap[pos] += crackle_src[pos] * math.exp(-dt * 42.0) * 0.75

    combined = mix(tear, hum, snap, weights=[0.95, 0.68, 0.62])
    combined = early_reflections(combined)
    return master_sound(combined, target_peak_db=LEVEL_ULTIMATE, fade_in_s=0.008, fade_out_s=0.14)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    p1 = OUT_DIR / "bracken_dance.ogg"
    p2 = OUT_DIR / "guiding_thunder.ogg"
    encode_ogg(synth_bracken_dance(), p1)
    encode_ogg(synth_guiding_thunder(), p2)
    print(f"Generated: {p1.relative_to(REPO_ROOT)} ({p1.stat().st_size} bytes)")
    print(f"Generated: {p2.relative_to(REPO_ROOT)} ({p2.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
